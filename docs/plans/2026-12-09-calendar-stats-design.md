# Faza 9.2 – Kalendar kupljenih i pročitanih knjiga + statistika (dizajn)

Datum: 2026-12-09. Dogovor iz razgovora 2026-12-08 i 2026-12-09. Skice (privremene, nisu u Gitu):
`C:\Users\Nemanja\AppData\Local\Temp\claude\s\427897383165\scratchpad\kalendar-skice.html` (1A, 2A).

## Namjera

Korisnik želi da vidi **kada** je kupovao i čitao knjige: koje knjige su kupljene / pročitane kog dana i koliko po mjesecima
u godini. Podaci već postoje (`purchase_date`, `read_date`), ali se vide samo na detaljima pojedinačne knjige.

## Ciljevi

- Novi ekran `CalendarActivity`: mjesečni kalendar sa naslovnicama + stupci po mjesecima za godinu, na istom ekranu.
- Prekidač **"Purchased" | "Read"** bira koji datum se prikazuje (i u kalendaru i u stupcima).
- Otvara se klikom na broj **"Library"** (→ Purchased) ili **"Read"** (→ Read) na Home kartici.
- Klik na dan → detalji knjige, ili spisak knjiga tog dana (više knjiga).

## Nije cilj (non-goals)

- Unos ili izmjena datuma sa kalendara (datumi se mijenjaju kao do sada, na detaljima / izmjeni knjige).
- Wishlist knjige (ne računaju se ni u jednom prikazu).
- Promjena donje navigacije (pill navigacija ostaje Home / Library / Wishlist).
- Nove biblioteke za kalendar ili grafikone.
- Promjena šeme baze ili backup formata.

## Anti-ciljevi (šta bi bio neuspjeh i kad radi)

- **Kalendar koji "laže":** knjiga bez datuma kupovine se NE prikazuje na nekom zamjenskom datumu (`date_added` se ne koristi).
- Knjiga pomjerena za jedan dan (datumi su "ponoć UTC" – grupisanje u lokalnoj zoni bi pomjerilo knjigu na prethodni dan).
- Boje koje se kose sa pravilom "Paper & Ink" (terakota = wishlist).

## Ograničenja

Sva pravila iz `CLAUDE.md`: Java, `minSdk 24` (`java.time` nije dostupan → `java.util.Calendar` u UTC), XML + ViewBinding,
MVVM (ViewModel + LiveData), `BookRepository` + `Callback<T>`, naslovnice samo preko `CoverLoader`, semantičke boje,
`bg_pill`, stilovi iz `type.xml`, tekst za korisnika na engleskom u `strings.xml`. Bez Hilt-a, Compose-a, Kotlina, Robolectric-a.

## Razmotreni pristupi

**Izvor podataka** (izabrano: 2):

1. *Upit po godini* – novi upiti u `BookDao` (`purchase_date BETWEEN :from AND :to`, isto za `read_date`, brojanje bez datuma);
   novi poziv bazi pri svakoj promjeni godine / prekidača. Manje podataka u memoriji, ali 3–4 nova upita + testovi, kašnjenje
   pri prebacivanju i granice godine u UTC milisekundama kao mjesto za grešku.
2. **Sve knjige biblioteke jednom, grupisanje u memoriji** – postojeći `getAllLibraryBooks` (`BookRepository`), a čista klasa
   `utils/BookCalendar` grupiše po danu / mjesecu i broji knjige bez datuma. Nema novog upita; sva logika pokrivena unit
   testovima; prebacivanje trenutno. Cijena: cijela biblioteka u memoriji (stotine redova, naslovnice su samo putanje).
   Ako jednom zatreba, izvor se može zamijeniti upitom, a `BookCalendar` ostaje isti.

**Zamjenski datum kupovine** (izabrano: A): A) samo pravi `purchase_date`; B) bez njega `date_added` – odbačeno, jer bi
"kupljeno" značilo i "uneseno u aplikaciju" (import = sve knjige istog dana).

**Boja stubaca** (izabrano: B): A) oba teal; **B) Purchased = `text_primary` (tamno), Read = `primary` (teal)** – isto kao brojevi
"Library" i "Read" na Home kartici; C) teal / terakota (prvobitna skica) – odbačeno, terakota znači wishlist.

**Izgled kalendara** (dogovoreno 2026-12-08): vlastita mreža `RecyclerView` + `GridLayoutManager(7)` (bez biblioteke);
stupci = vlastiti `View` sa `onDraw()`.

## Pravila podataka (`utils/BookCalendar`, bez Android zavisnosti)

- U obzir dolaze samo knjige iz biblioteke (`inWishlist == false`).
- **Purchased:** knjiga ima datum ako `purchaseDate > 0`; inače se broji u "bez datuma".
- **Read:** samo pročitane knjige (`isRead()`); datum ako `readDate > 0`, inače broji se u "bez datuma".
  Nepročitana knjiga se ne prikazuje i ne broji.
- Dan / mjesec / godina se računaju iz milisekundi **u UTC** (`Calendar` sa `TimeZone "UTC"`), isto kao `BookDates.format`.
- Izlaz (za izabrani prikaz):
  - knjige po danu za dati mjesec (dan 1–31 → lista knjiga, redoslijed: po naslovu ili kako dođu – poziv graditelja);
  - broj knjiga po mjesecu za datu godinu (niz od 12) i ukupno za godinu;
  - broj knjiga bez datuma (ne zavisi od godine).
- Unit testovi (`app/src/test/.../utils/BookCalendarTest`): wishlist isključen, nepročitane isključene iz Read, `0` = bez datuma,
  ponoć UTC ostaje isti dan (npr. 1. mart), više knjiga isti dan, granice godine (31. dec / 1. jan), prestupna godina (29. feb).

## Ekran `CalendarActivity`

```
 ←  Calendar
 [ Purchased | Read ]                ← prekidač (MaterialButtonToggleGroup)
 ‹      March 2026      ›            ← strelice mijenjaju mjesec
 Mo Tu We Th Fr Sa Su
  .  .  .  .  .  1  2
  3 [▓] 5  6 [▓+2] 8  9              ← dan sa knjigom = naslovnica; više = prva + "+N"
 ...
 ───────────────────────────
 2026 · 23 books purchased           ← ukupno za godinu
  ▆  ▃  █  ▂  ▅  ▁  ...               ← 12 stupaca, broj iznad stupca
  J  F  M  A  M  J  ...
 4 books without purchase date       ← samo ako je N > 0
```

- **Otvaranje:** `Intent` extra `EXTRA_MODE` (`purchased` / `read`); početni mjesec = trenutni mjesec.
- **Prekidač** mijenja prikaz; mjesec ostaje isti.
- **Kalendar:** 7 kolona, sedmica počinje ponedjeljkom; prazne ćelije prije 1. u mjesecu. Dan bez knjige = broj dana.
  Dan sa knjigom = naslovnica preko `CoverLoader.load(iv, path, title)` (knjiga bez naslovnice dobija generisanu, kao svuda);
  više knjiga = naslovnica prve + oznaka "+N" (`bg_pill`). Današnji dan je istaknut.
- **Klik:** jedna knjiga → `BookDetailActivity` (`EXTRA_BOOK_ID`); više knjiga → bottom sheet sa spiskom knjiga tog dana
  (naslov, autor, mala naslovnica) → klik → detalji.
- **Stupci:** vlastiti `View` (`views/MonthBarsView`, `onDraw()`), 12 stupaca, visina proporcionalna najvećem mjesecu,
  broj iznad stupca koji nije 0, inicijali mjeseci ispod. Boja: Purchased `text_primary`, Read `primary`.
  Godina stubaca = godina mjeseca prikazanog u kalendaru (prelazak decembar → januar mijenja i stupce).
- **Red "bez datuma":** "N books without purchase date" / "N read books without a date"; sakriven kad je N = 0.
- **Povratak sa detalja** (`onRestart`) ponovo učitava knjige (datum je mogao biti promijenjen ili knjiga obrisana).
- **Rotacija:** ViewModel čuva prikaz, mjesec i učitane knjige.
- Svijetla i tamna tema preko semantičkih boja; bez zakucanih hex vrijednosti.

## Home kartica

- Kolone "Library" i "Read" u `card_stats` (`fragment_home.xml`) postaju zasebne klikabilne površine
  (`selectableItemBackground`, minimalno 48dp) koje otvaraju `CalendarActivity` sa odgovarajućim prikazom.
- Kolona "Wishlist" ostaje kakva jeste.

## Nove i izmijenjene klase

| Klasa | Uloga |
|---|---|
| `utils/BookCalendar` (nova) | Pravila podataka iznad; čista Java, unit testovi |
| `viewmodel/CalendarViewModel` (nova) | Učitava knjige preko `BookRepository.getAllLibraryBooks`, čuva prikaz i mjesec, daje LiveData za ekran |
| `activities/CalendarActivity` (nova) | Ekran: prekidač, navigacija mjesecima, mreža, stupci, red bez datuma; registracija u `AndroidManifest.xml` |
| `adapters/CalendarDayAdapter` (nova) | Ćelije mreže (prazna / broj dana / naslovnica / "+N") |
| `views/MonthBarsView` (nova) | Stupci po mjesecima (`onDraw`) |
| bottom sheet za dan (nova, npr. `fragments/DayBooksSheet`) | Spisak knjiga jednog dana |
| `fragments/HomeFragment` + `fragment_home.xml` | Klik na "Library" / "Read" |

Bez promjene: `BookDao`, `AppDatabase`, `Book`, `BackupManager`.

## Ostavljeno graditelju (sitne odluke, korisnik ih vidi u planu)

- Tačan redoslijed knjiga u ćeliji / spisku dana (prijedlog: kako dođu iz repozitorija, tj. po autoru).
- Da li klik na stubac skače na taj mjesec u kalendaru (prijedlog: da, ako je jednostavno).
- Granice navigacije mjesecima (prijedlog: bez ograničenja).
- Natpis i `contentDescription` za `MonthBarsView` (prijedlog: "March: 3 books" po stupcu u opisu cijelog View-a).
- Inicijali mjeseci i nazivi dana iz `Locale` ili iz `strings.xml` (tekst je na engleskom).
