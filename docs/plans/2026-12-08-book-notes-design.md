# Dizajn: bilješke uz knjigu ("Notes")

Datum: 2026-12-08 · Stanje: čeka odobrenje · Sljedeći korak: plan (`docs/plans/`), pa implementacija korak po korak.

## Namjera i zašto

Korisnik **dok čita** knjigu zapisuje zapažanja i citate, jedan po jedan, u različite dane.
Zato bilješke nisu jedan tekst, nego **spisak zapisa** – svaki sa datumom, opciono stranom, i oznakom da li je citat.
Zapisi se gledaju i dodaju na ekranu detalja knjige.

## Ciljevi

- Na detaljima knjige sekcija **"Notes"**: spisak zapisa, najnoviji na vrhu, dugme **"+ Add"**.
- Zapis: **tekst** (obavezan, više redova), **strana** (opciono), **"Quote"** (prekidač), **datum** (automatski, dan kreiranja).
- Dodavanje, izmjena i brisanje (uz potvrdu) jednog zapisa.
- Bilješke imaju i knjige iz biblioteke i iz wishliste; premještanje knjige ih ne mijenja.
- Brisanje knjige briše i njene bilješke.
- Backup (export/import) čuva bilješke.

## Van opsega (sada)

- Pretraga po bilješkama, spisak svih citata iz svih knjiga, dijeljenje citata, slike u bilješkama.
- Čuvanje ISBN-a (zadatak 7.1) – **ne spaja se** sa ovom migracijom (odluka korisnika: v6 = samo bilješke).

## Anti-ciljevi (neuspjeh i kad "radi")

- Gubitak knjiga ili bilješki pri nadogradnji baze ili importu.
- Bilješke koje ostanu u bazi poslije brisanja knjige ("siročad").
- Zapis koji se izgubi jer je korisnik slučajno zatvorio prozor za unos dok je kucao (vidi "Ostavljeno graditelju").

## Izgled (dogovoreno)

Detalji knjige, ispod tabele podataka (`info_container`), iznad "More by this author" (`more_section`):

```
┌ Notes (3)                    + Add ┐
│ ❝ „Gdje je trava pokošena...“      │   citat: znak ❝ i kurziv
│   p. 45 · 12 Mar 2026              │
│ ─────────────────────────────────  │
│   Sjajan opis mosta                │
│   p. 12 · 10 Mar 2026              │
│ ─────────────────────────────────  │
│   Pročitati opet ljeti             │   bez strane: samo datum
│   2 Feb 2026                       │
└────────────────────────────────────┘
```

Bez zapisa: kratak tekst "No notes yet" i dugme "+ Add".
Prozor za unos/izmjenu izlazi odozdo (`BottomSheetDialog`):

```
┌ New note ──────────────────────────┐   (izmjena: "Edit note" + dugme Delete)
│ [ tekst, više redova             ] │
│ Page [   ]          Quote  ( o)    │
│                 [Cancel] [ Save ]  │
└────────────────────────────────────┘
```

Sav tekst za korisnika na engleskom, u `strings.xml` (pravilo projekta). Boje samo semantički tokeni
(`values/colors.xml`), dugmad i tipografija po pravilima iz `CLAUDE.md`.

## Pristupi koji su razmatrani

| | Pristup | Odluka |
|---|---|---|
| **A** | Nova tabela `notes`, strani ključ na `books` sa `ON DELETE CASCADE`, novi `NoteDao` | **Izabrano** – pravi relacioni model, jedan red = jedan zapis, lako dodavanje/izmjena/brisanje, kasnije pretraga |
| B | Svi zapisi kao JSON tekst u novoj koloni `books.notes` | Odbačeno – izmjena jednog zapisa prepisuje sve, SQL ne vidi zapise |
| – | Jedno polje teksta po knjizi | Odbačeno nakon što je korisnik rekao da piše tokom čitanja (trebaju datum i strana po zapisu) |

Room `@Relation` (`BookWithNotes`) se ne koristi: ekran detalja već učitava knjigu posebno, bilješke se učitavaju posebnim pozivom.

## Baza – verzija 6

Novi entitet `models/Note`, tabela `notes`:

| Kolona | Tip | Značenje |
|---|---|---|
| `id` | INTEGER PK AUTOINCREMENT NOT NULL | |
| `book_id` | INTEGER NOT NULL | strani ključ → `books.id`, `ON DELETE CASCADE`, indeks `index_notes_book_id` |
| `text` | TEXT NOT NULL | tekst zapisa (u Javi `@NonNull`) |
| `page` | INTEGER NOT NULL DEFAULT 0 | 0 = strana nije unesena (isti dogovor kao datumi: 0 = "nije postavljeno") |
| `is_quote` | INTEGER NOT NULL DEFAULT 0 | citat ili zapažanje |
| `created_at` | INTEGER NOT NULL | milisekunde (trenutak kreiranja; za prikaz se formatira u datum) |

- `AppDatabase`: `entities = {Book.class, Note.class}`, `version = 6`, `MIGRATION_5_6` dodata u `build()`.
- `MIGRATION_5_6` pravi tabelu i indeks **tačno** kako ih Room očekuje – `CREATE TABLE` i `CREATE INDEX` prepisati
  iz generisanog `app/schemas/.../6.json` (pouka iz ispravke K2: pogrešno ime indeksa ruši aplikaciju pri nadogradnji).
- `6.json` se commituje; `5.json` ostaje.
- Room sam uključuje `PRAGMA foreign_keys = ON` za bazu sa stranim ključevima – CASCADE se provjerava testom.

`NoteDao` (minimalno): `insert`, `update`, `delete`, `getNotesForBook(bookId)` sortirano `created_at DESC, id DESC`
(isti dan → kasnije unesen gore).

**Rizik koji test mora pokriti:** `BookDao.insertBook` koristi `OnConflictStrategy.REPLACE`. REPLACE u SQLite-u **briše
pa ponovo upisuje** red, što može pokrenuti `ON DELETE CASCADE` i obrisati bilješke. Aplikacija danas nikad ne zove
`insertBook` sa postojećim `id`-jem (izmjena ide kroz `updateBook`), ali to mora ostati tako. Graditelj treba testom
utvrditi šta se dešava i, ako REPLACE briše bilješke, to zapisati kao pravilo u `CLAUDE.md` (ili promijeniti strategiju
uz odobrenje korisnika).

## Arhitektura (tok podataka kao i do sada)

`BookDetailActivity` → `BookDetailViewModel` → `BookRepository` → `NoteDao` → Room

- `BookRepository`: `getNotes(bookId, cb)`, `addNote(note, cb)`, `updateNote(note, cb)`, `deleteNote(note, cb)` –
  na postojećem pozadinskom `ExecutorService`, rezultat kroz `Callback<T>`.
- `BookDetailViewModel`: `LiveData<List<Note>> notes`, učitava se uz knjigu i ponovo poslije svake izmjene.
- `BookDetailActivity`: redovi zapisa se "naduvavaju" (inflate) u `LinearLayout` (kao postojeći `addInfoRow`),
  ne `RecyclerView` unutar `NestedScrollView`. Novi layout reda, npr. `item_note.xml`, i sadržaj prozora, npr. `sheet_note.xml`.
- Pravila unosa u čistoj klasi bez Android zavisnosti (npr. `utils/NoteInput`), da se testiraju na JVM-u:
  tekst se `trim`-uje i prazan se ne čuva; strana je cijeli broj > 0 ili "nije unesena" (prazno → 0; 0, negativno
  ili nije broj → greška u polju).

## Backup – format `version: 3`

- Svaka knjiga u `books.json` dobija niz `notes`: `[{ "text", "page", "quote", "createdAt" }]`
  (`page` i `quote` se mogu izostaviti kad su 0/false). Knjiga bez bilješki – niz se izostavlja.
- Export: `writeBackup` čita bilješke za svaku knjigu.
- Import (`readBackup`): bilješke se dodaju **samo novoj knjizi** (dobija novi `id`, bilješke dobijaju taj `book_id`),
  u istoj transakciji; za knjigu preskočenu kao duplikat ne dodaje se ništa. Zapis sa praznim tekstom se preskače.
- `VERSION = 3`. Stari backupi (`version: 2`, bez `notes`) uvoze se kao i do sada; backup `version: 4+` se odbija
  postojećom porukom "newer version of the app".
- `CLAUDE.md`: ažurirati pravilo "Backup format" (`version: 3`, `notes`).

## Testovi

- **Unit (JVM):** pravila unosa (`NoteInput`): prazan/razmaci, strana prazno/broj/0/negativno/tekst.
- **Instrumented `NoteDaoTest`** (in-memory baza): upis i čitanje, redoslijed (najnoviji prvi), samo bilješke date knjige,
  izmjena, brisanje jednog zapisa, **brisanje knjige briše bilješke (CASCADE)**, premještanje knjige ih ne dira,
  ponašanje `insertBook` (REPLACE) sa postojećim `id`-jem.
- **`MigrationTest`:** postojeći `migrateXTo5` postaju `XTo6`; novi `migrate5To6` (knjige netaknute, tabela `notes`
  postoji i prazna je, nova bilješka se može upisati); `CREATE_V5` iz `5.json`.
- **`BackupManagerTest`:** round-trip bilješki (sva polja, redoslijed), duplikat ne dobija bilješke, `version: 2` bez
  `notes` se uvozi, `version: 4` se odbija.
- **Ručno na emulatoru:** dodati/izmijeniti/obrisati zapis, citat izgleda drugačije, brisanje knjige, premještanje
  wishlist ↔ biblioteka, export/import sa bilješkama, svijetla i tamna tema, nadogradnja sa postojećom bazom v5
  (instalirati preko postojeće aplikacije – knjige ostaju).

## Ostavljeno graditelju (sitne odluke, bez promjene funkcije)

- Tačna imena klasa/layouta i raspored koda; tipografija iz `type.xml`.
- **Zaštita teksta u prozoru:** prijedlog – prozor se ne zatvara povlačenjem nadolje ni dodirom van njega dok polje
  nije prazno (Cancel/Save su jedini izlaz), da se tekst ne izgubi slučajno.
- Ograničenje dužine teksta: nije potrebno (SQLite TEXT); polje raste do nekoliko redova pa se skroluje.
- Format datuma u redu: `BookDates.format(...)` ili ekvivalent za trenutak kreiranja u lokalnoj vremenskoj zoni.
- Prikaz "p. 45 · 12 Mar 2026" – oznaka strane kao string resurs.

## Odluke koje je donio Claude (korisnik ih provjerava pri čitanju)

- Izmjena zapisa **ne mijenja datum** – datum ostaje dan kad je zapis napravljen.
- Bilješke se dodaju i uvoze i za wishlist knjige (isto kao za biblioteku).
- `created_at` je trenutak (ms), ne "ponoć UTC" kao datumi kupovine/čitanja – potreban je i redoslijed unutar istog dana.
- Brisanje zapisa je dugme "Delete" u prozoru za izmjenu, uz potvrdu (nema brisanja prevlačenjem u spisku).

## Ograničenja projekta koja važe

Java (nivo 17, API iz `minSdk 24`), XML + ViewBinding, MVVM sa LiveData, Room, bez novih biblioteka.
Nikad `fallbackToDestructiveMigration`. Testovi nikad ne otvaraju `personal_library.db`.
Rad korak po korak uz odobrenje korisnika (globalni `CLAUDE.md`).
