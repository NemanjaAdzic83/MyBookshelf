# PROJECT_PROGRESS.md – MyBookshelf

Posljednje ažuriranje: 2026-12-12

## Završeno

- Faze 1–3 iz `PROJECT_PLAN.md` (osnova, funkcije, redizajn) – posljednji commit `f9179b3` (baza v5)
- Napravljen `demo-backup.zip` sa 20 knjiga za screenshotove (van repozitorija)
- Napravljeni `CLAUDE.md`, `PROJECT_PLAN.md`, `PROJECT_PROGRESS.md`
- 4.1 – Tamne ikonice statusne i navigacione trake (commit `cbc470c`), provjereno na emulatoru
- 4.2 – Screenshotovi u `docs/screenshots/` i sekcija "Screenshots" u README-u (commit `5eb720d`)
- 4.3 – README: nove funkcije, "Known limitations" bez "No backup/export", sekcija "Data and covers", JDK 17 or newer
- 4.4 – Gradle wrapper 8.2 (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar`), `assembleDebug` prolazi iz terminala
- **Faza 4 završena** (osim `git push`, čeka odobrenje)
- Analiza koda, prijedlog dizajna i funkcija (2026-12-02); odobrena paleta "Paper & Ink" (mockup)
- Plan redizajna: `docs/plans/2026-12-02-redesign-paper-ink.md` (faza 5; testovi su sada faza 6, ograničenja faza 7)

### Faza 5 – Redizajn "Paper & Ink" (grana `redesign-paper-ink`, svaki zadatak provjeren na emulatoru)

| Zadatak | Commit |
|---|---|
| Plan redizajna | `ffc038a` Add Paper & Ink redesign plan |
| 5.1 + 5.2 – tokeni boja, Material 3 tema | `3c5b02b` Switch to Material 3 theme with Paper & Ink color tokens |
| 5.3 – font Literata za naslove | `56d1424` Add Literata serif font for book titles |
| 5.4 – tamna tema | `543f45c` Add dark theme |
| 5.5 + 5.6 – navigacija i Home | `9614c0e` Redesign floating navigation and Home screen |
| 5.7 – Library i Wishlist | `71daa77` Redesign Library and Wishlist screens |
| 5.8 – detalji knjige | `79343ae` Redesign book detail screen |
| 5.9 – Add/Edit, pretraga, skeniranje | `0d71da7` Restyle add/edit, search and scan dialogs |
| 5.10 – čišćenje (grupa A) i dokumentacija | `afec9fd` Clean up old colors and update docs for redesign |
| 5.13 – čišćenje resursa nekorištenih i prije redizajna (grupa B) | `c565ef4` Remove resources unused before the redesign |
| Merge u `main` (pushovano na GitHub) | `cc1606d` Merge branch 'redesign-paper-ink': Paper & Ink redesign |
| Ispravka: prazna naslovnica na Add book (tekst preko crteža, tamni sloj) | Fix cover hint overlapping placeholder on Add book screen |
| 5.12 – novi screenshotovi (6 svijetla + 3 tamna tema), README | Update screenshots for Paper & Ink redesign |

Odluke u 5.10: brišu se samo ostaci redizajna (grupa A); resursi nekorišteni i prije redizajna (grupa B)
idu u zadatak 5.13. Ikonica aplikacije ostaje PNG ilustracija; pozadina adaptivne ikone je papir `#FAF7F2`.
Poslije 5.13 u projektu nema nijednog nekorištenog drawable-a, layouta, boje, stringa ni dimenzije.

Faza 5 završena i pushovana (`bc32bd4`); 5.11 ostaje opciono.

### Faza 6.1 – Unit testovi za čistu logiku (2026-12-05 – 2026-12-08, na `main`; završeno i pushovano)

Odobreni plan (korak po korak, stati poslije svakog):

| Korak | Šta | Stanje |
|---|---|---|
| 6.1.1 | `testImplementation 'junit:junit:4.13.2'` + `GenreConstantsTest` (3 testa, čuva redoslijed žanrova zbog migracije) | ✅ korisnik vidio i test koji pada |
| 6.1.2 | `normalizeForSearch` premješten iz `BookRepository` u novu `utils/BookMatcher` + `BookMatcherTest` (5 testova) | ✅ pretraga provjerena na emulatoru |
| 6.1.3 | `models/BookTest` – `getFullAuthorName()` i `getAuthorLastFirst()` | ✅ korisnik napisao (10 testova); izazov "prezime `null`" otkrio `"Ivo null"` → popravljeno preko `joinNames()` |
| 6.1.4 | ISBN: `GoogleBooksApiClient.alternateForm()` i `ScannerViewModel.extractIsbn()` | ✅ `GoogleBooksApiClientTest` (7), `ScannerViewModelTest` (6) |
| 6.1.4b | TDD popravka `extractIsbn()`: URL sa drugim ciframa davao pogrešan ISBN, tekst sa "x" davao `"X"` | ✅ regex traži prvi ISBN (+2 testa) |
| 6.1.5 | TDD: provjera duplikata u `BookMatcher`, koriste je `BookRepository` i `BackupManager` (sada dupla privatna logika) | ✅ `isSameBook` + `isSameAuthor` ("More by this author"), `BookMatcherDuplicateTest` (9) |
| 6.1.5b | Bug sa emulatora: "Andric" nije prepoznat kao duplikat od "Andrić" (`equalsIgnoreCase` ne zanemaruje dijakritike). Opcija A: `sameText` koristi `normalizeForSearch` | ✅ +2 testa (TDD) |
| – | Bug sa emulatora: naslov u traci detalja knjige se pri skrolovanju (mali ekran) crtao preko naslovnice. `app:titleCollapseMode="fade"` – naslov se pojavljuje zajedno sa pozadinom trake | ✅ provjereno na emulatoru |
| 6.1.6 | Dokumentacija (`CLAUDE.md` sekcija "Testovi", README "Running tests", plan, progress) | ✅ |

Odluka u 6.1.2: `BookRepository` se ne može učitati u JVM testu (`static Handler(Looper.getMainLooper())`
→ "Method ... not mocked"). Izabrana opcija A: čistu logiku izdvojiti u klasu bez Android zavisnosti.
Odbijeno: `unitTests.returnDefaultValues = true` (krije probleme) i Robolectric (prevelika zavisnost).

Commitovi: "Add JUnit and GenreConstants unit tests" (6.1.1), "Extract search normalization into BookMatcher with tests" (6.1.2), "Add Book author name tests and handle missing last name" (6.1.3, `4dbb718`), "Add unit tests for ISBN conversion and extraction" (6.1.4, `752e5dd`),
"Fix ISBN extraction from URLs and text without an ISBN" (6.1.4b, `735d436`),
"Move duplicate and same-author checks into BookMatcher with tests" (6.1.5, `6bcf01a`),
"Ignore diacritics in duplicate and same-author checks" (6.1.5b), "Fix collapsed title overlapping the cover on book detail",
"Document unit tests and update project progress" (6.1.6).
Stanje: 44 testa zeleno, `assembleDebug` prolazi, korisnik potvrdio na emulatoru (2026-12-08).

Odluka u 6.1.3: prezime u aplikaciji nikad nije `null` (obavezno u formi, import preskače, API daje "Unknown author"),
ali je `Book` ipak popravljen (opcija A) da metode ne zavise od toga odakle podaci dolaze.

### Faza 6.2 – Instrumented testovi za `BookDao` (2026-12-08, na `main`; završeno i pushovano)

| Korak | Šta | Stanje / commit |
|---|---|---|
| 6.2.1 | `AndroidJUnitRunner`, `androidx.test.ext:junit:1.1.5`, `androidx.test:runner:1.5.2`; `BookDaoTest` na in-memory bazi + prvi test | ✅ `331c949` |
| – | **Incident:** prvo pokretanje `connectedDebugAndroidTest` deinstaliralo aplikaciju sa emulatora → izbrisane knjige (demo podaci, vraćaju se importom `demo-backup.zip`). Zaštita: `android.injected.androidTest.leaveApksInstalledAfterRun=true` u `gradle.properties`, provjereno (probni fajl preživio drugo pokretanje) | ✅ `331c949` |
| 6.2.2 | Biblioteka / wishlist: nedavne (max 12, najnovije prve), wishlist, brojači, prazna baza | ✅ `c715e47` |
| 6.2.3 | `moveToLibrary` / `moveToWishlist` (briše `is_read` i `read_date`, mijenja samo tu knjigu) | ✅ `c715e47` |
| 6.2.4 | Žanrovi: `getAllGenres` (bez wishliste, `null`/`""`, `DISTINCT`, sortirano), `getLibraryBooksByGenre` | ✅ `c715e47` (korisnik odlučio da testove piše Claude) |
| 6.2.5 | `setRead`, `getReadCount`, `setReadDate`, `updateBook`, `deleteBook`, `REPLACE`, SQL sortiranje | ✅ `c715e47` |
| 6.2.6 | Dokumentacija | ✅ |

Stanje: 22 instrumented testa + 44 unit testa zeleno. Svi upiti `BookDao` pokriveni, nijedan test nije našao grešku u SQL-u.

Nalazi koji čekaju odluku (upisani u `PROJECT_PLAN.md`):
- **Žanr pri importu se ne provjerava** (`BackupManager:255`) – tuđi/izmijenjeni backup može unijeti `" "` ili `"Roman"`,
  suprotno pravilu iz `CLAUDE.md`. Prijedlog: žanr koji nije u `ALL_GENRES` → `null`, uz unit test (uz 6.4).
  → **Riješeno u 6.4.4** (`cae3256`, `GenreConstants.normalize()`).
- **Srpsko sortiranje** (`BookRepository.sortByAuthor`, `Collator` "sr") nije testirano – SQL sortira binarno ("Č" iza "Z").
  Prijedlog: izdvojiti komparator u čistu klasu + unit test.

### Faza 6.3 – Testovi migracija baze (2026-12-08, na `main`; završeno i pushovano)

Odluka: opcija A – stara baza se pravi običnim SQL-om (bez `room-testing` / `MigrationTestHelper`), jer šeme v1–v4
nikad nisu bile izvezene. v3/v4 iz Gita (`8b919c7`, `d97fcc6`), v1/v2 rekonstruisane iz `MIGRATION_1_2`.

| Korak | Šta | Stanje / commit |
|---|---|---|
| 6.3.1 | `exportSchema = true`, `room.schemaLocation` → `app/schemas/.../5.json` u Gitu | ✅ `511ee05` |
| 6.3.2 | `AppDatabase.build(ctx, fileName)` (migracije + `migrateGenres`), `getInstance()` ga koristi; `DATABASE_NAME` | ✅ `87579b9`, korisnik provjerio na emulatoru (import 20 knjiga) |
| 6.3.3 | `MigrationTest`: 1→5, 2→5, 3→5, 4→5, novi `id` poslije migracije. Provjereno da test pada kad se vrati greška K2 (ime indeksa) | ✅ `e508eeb` |
| 6.3.4 | `migrateGenres`: svih 24 stara naziva, nepoznat/`null` netaknut, radi i na v5 bazi | ✅ `e508eeb` |
| 6.3.5 | Dokumentacija (`CLAUDE.md` pravilo za novu migraciju, README, plan, progress) | ✅ |

Stanje: 30 instrumented (22 `BookDaoTest` + 8 `MigrationTest`) + 44 unit testa zeleno. Nijedna migracija nije imala grešku.
Napomena: import starog backupa sa srpskim žanrom (npr. "Poezija") popravlja se pri sljedećem otvaranju baze;
nalaz o importu ostaje samo za vrijednosti kojih nema ni u staroj ni u novoj listi (`" "`, `"Horror"`).

### Faza 6.4 – Testovi backupa (2026-12-08, na `main`; završeno i pushovano)

Odluke: jezgro `BackupManager` izdvojeno (`writeBackup` / `readBackup` sa bazom, folderom i streamom kao parametrima);
žanrovi – opcija A: `GenreConstants.normalize()` (stari srpski nazivi se prevode, nepoznat/prazan → `null`, knjiga se ipak uvozi).

| Korak | Šta | Stanje / commit |
|---|---|---|
| 6.4.1 | Refaktorisanje `BackupManager` – javni API isti | ✅ `1938e3a`, korisnik provjerio export/import na emulatoru |
| 6.4.2 | `BackupManagerTest`: round-trip svih polja, lokalna naslovnica bajt po bajt, `books.json` prvi u ZIP-u, prazna biblioteka | ✅ `55a03b6` |
| 6.4.3 | Pravila importa: duplikati (u bazi, u fajlu, drugi import), wishlist nije pročitana, bez naslova/prezimena, neispravan fajl bez ostataka, novija verzija, zip slip | ✅ `55a03b6` |
| 6.4.4 | TDD `GenreConstants.normalize()` (7 unit testova), stari nazivi premješteni iz `AppDatabase`, import ih koristi (+1 instrumented, provjereno da pada bez izmjene) | ✅ `cae3256` |
| 6.4.5 | Dokumentacija | ✅ |

Napomena: prva verzija testa koristila `java.nio.file.Files` (API 26) – zamijenjeno, jer je `minSdk 24`.
Stanje: 45 instrumented (22 `BookDaoTest` + 8 `MigrationTest` + 15 `BackupManagerTest`) + 51 unit test zeleno.
`BackupManager` nije imao grešku; jedini nalaz (žanr pri importu) je riješen u 6.4.4.

### Faza 9.1 – Bilješke uz knjigu (2026-12-08, na `main`)

Dizajn `docs/plans/2026-12-08-book-notes-design.md` (`29c08e1`), plan `docs/plans/2026-12-08-book-notes-plan.md` (`84d5f9b`).
Odluke: spisak zapisa (korisnik piše tokom čitanja), nova tabela `notes` sa stranim ključem i CASCADE (opcija A),
v6 samo za bilješke (ISBN ostaje za 7.1); `insertBook` više ne koristi REPLACE (opcija A, jer bi CASCADE brisao bilješke).

| Zadatak | Šta | Stanje / commit |
|---|---|---|
| 1 | `Note`, `NoteDao`, baza v6, `MIGRATION_5_6` (SQL iz `6.json`), `MigrationTest` 5→6 i `XTo6` | ✅ `eb76cdb`, prava baza na emulatoru v6 sa svih 20 knjiga |
| 2 | `NoteDaoTest` (10); test otkrio da REPLACE + CASCADE briše bilješke → `insertBook` običan `@Insert` | ✅ `2d52f39` |
| 3 | TDD `NoteInput` (tekst, strana), 6 unit testova | ✅ `ea55b99` |
| 4 | Repozitorij, ViewModel, sekcija "Notes" na detaljima, `BookDates.formatInstant` | ✅ `0accf79`, provjereno na emulatoru |
| 5 | `NoteSheet` (BottomSheetDialogFragment): dodavanje, izmjena, brisanje uz potvrdu, zaštita nesačuvanog teksta, rotacija | ✅ `1f50104`, provjereno na emulatoru |
| 6 | Backup `version: 3` sa nizom `notes`; 5 novih testova u `BackupManagerTest` | ✅ `0b22e60` |
| 7 | Dokumentacija | ✅ `aa65b24` |

Stanje: 61 instrumented (22 `BookDaoTest` + 10 `NoteDaoTest` + 9 `MigrationTest` + 20 `BackupManagerTest`) + 57 unit testova zeleno.

Pregled cijele funkcije (2026-12-08, svježi agent-recenzent, `84d5f9b..aa65b24`): "spremno uz ispravke", bez kritičnih nalaza.
- Važan nalaz ✅ `762314c`: zastarjeli ekran detalja (knjiga obrisana u drugoj kopiji ekrana) → "+ Add" rušio aplikaciju
  (strani ključ baca `SQLiteConstraintException` na pozadinskoj niti). Ispravka: `BookDetailActivity.onRestart()` ponovo učitava
  knjigu (obrisana → ekran se zatvara), `BookRepository.addNote` hvata izuzetak (-1); test `insertNoteForMissingBook_throws`.
  Provjereno na emulatoru. Stanje: 62 instrumented + 57 unit zeleno.
- Sitni nalazi – ispravljeni 2026-12-09, provjereno na emulatoru:
  2. ✅ `63a7776` dupli brzi klik na Save upisivao bilješku dvaput → `NoteSheet.save` isključi dugme poslije validacije
  5. ✅ `63a7776` "No notes yet" kratko bljesne → `tv_notes_empty` `gone` u XML-u, `bindNotes` odlučuje
  6. ✅ `63a7776` čitač ekrana ne razlikuje citat → znak ❝ ima `contentDescription` "Quote" (kod obične bilješke je
     `INVISIBLE`, pa ga TalkBack preskače); samo XML (`item_note`), bez izmjene u `bindNotes`
  7. ✅ `0b5a9f4` backup: `"text": null` postajao bilješka "null" → `o.isNull("text")` u `BackupManager.addNotes`;
     TDD test `import_nullNoteText_isSkipped` (prvo pao `expected:<1> but was:<2>`, pa prošao)
  4, 9. ✅ dokumentacija: pravilo za destruktivno dugme i `NoteDao` u `CLAUDE.md`, prazan red u `PROJECT_PLAN.md`
  Stanje: 63 instrumented (21 `BackupManagerTest`) + 57 unit. Unit testovi i `BackupManagerTest` pokrenuti poslije
  ispravki i zeleni; ostale instrumented klase nisu ponovo pokretane (ispravke ih ne diraju).
- Ostavljeno (poznato, sitno): potvrda brisanja bilješke nestane pri rotaciji (isto u cijeloj aplikaciji); dvije bilješke sa istom
  milisekundom mogu zamijeniti mjesta poslije importa. Ideja za kasnije: dijalog za brisanje knjige da kaže da se brišu i bilješke.

### Faza 9.2 – Kalendar i statistika (2026-12-09 – 2026-12-12, na `main`)

Dizajn `docs/plans/2026-12-09-calendar-stats-design.md` (`102d3aa`), plan `docs/plans/2026-12-09-calendar-stats-plan.md` (`1b07274`).
Odluke iz razgovora 2026-12-09 (mijenjaju prvobitni dogovor od 2026-12-08):
- Podaci: **sve knjige biblioteke jednom** (`BookRepository.getAllLibraryBooks`) + grupisanje u čistoj klasi `utils/BookCalendar`
  (opcija 2) – nema novog upita u `BookDao`.
- "Purchased" samo sa **pravim** `purchase_date` (opcija A), bez zamjene `date_added`; ispod stubaca "N books without purchase date".
  "Read" = samo pročitane knjige; pročitane bez datuma → "N read books without a date".
- Boja stubaca (opcija B): Purchased = `text_primary` (tamno), Read = `primary` (teal) – kao brojevi na Home kartici
  (terakota bi se kosila sa pravilom: terakota = wishlist).
- Datumi se grupišu u **UTC** (ponoć UTC), sedmica počinje ponedjeljkom, nazivi mjeseci/dana iz jezika telefona.

| Zadatak | Šta | Stanje / commit |
|---|---|---|
| 1 | `utils/BookCalendar` (TDD): po danu/mjesecu u UTC, bez datuma, prazne ćelije; 13 unit testova | ✅ `f50bfba` |
| 2 | `CalendarViewModel`, `CalendarActivity` (prekidač, `‹ mjesec ›`, red bez datuma), klik na Library/Read na Home | ✅ `74b02df`, emulator |
| 3 | Mreža: `CalendarDayAdapter`, `item_calendar_day` (2:3), naslovnice, "+N", današnji dan; `CoverLoader.clear()` | ✅ `b06f189`, emulator (jan 2026 = baza) |
| 4 | `DayBooksSheet`: spisak knjiga dana (postojeći `BookListAdapter`), knjige iz ViewModela aktivnosti; rotacija | ✅ `7fd5f41`, emulator |
| 5 | `views/MonthBarsView` (`onDraw`), ukupno za godinu, klik na stubac → mjesec | ✅ `7420d9b`, emulator (2026: 14 kupljenih / 9 pročitanih, jan 2027 samo linija, tamna tema) |
| 6 | `onRestart` → `reload()`, dokumentacija (README, `CLAUDE.md` paket `views`, `PROJECT_PLAN` 9.2 ✅) | ✅ `cbab3fd`, emulator: "Mark as unread" na detaljima → povratak → 8 pročitanih, avgust 0 |

Odstupanja od plana (ledger u `.superpowers/sdd/2026-12-09-calendar-stats-plan/progress.md`, nije u Gitu):
`CalendarDayAdapter.submit(year, month, byDay, today)` i `onDayClick(long dayUtcMillis, List<Book>)` (adapteru treba datum
za TalkBack i spisak dana); prekidač koristi Material `OutlinedButton` (ne `Widget.App.Button.Outlined` – zakucan teal tekst);
`DayBooksSheet` se otvara cijeli (`STATE_EXPANDED`, kao `NoteSheet`).
Stanje poslije zadatka 6: 70 unit testova zeleno (57 + 13 `BookCalendarTest`); instrumented nisu mijenjani ni pokretani.
Odluka u zadatku 5 (opcija A): `MonthBarsView` je za TalkBack jedan element sa opisom svih mjeseci; mjesec se bira
strelicama `‹ ›` (bez `ExploreByTouchHelper`).
Zapažanje: u položenom ekranu ćelije kalendara su vrlo visoke (široke kolone × 2:3) – moguća dorada na kraju.
Provjera na emulatoru: dodiri preko `adb shell input tap` po koordinatama su nepouzdani dok se ekran učitava – tapkati
po `resource-id` iz `uiautomator dump`. Paket aplikacije na uređaju je `com.example.mybookshelf` (`applicationId`);
`com.personallibrary` na emulatoru je stara, posebna aplikacija (ćirilica) – ne mijenjati je.
Smrt procesa na emulatoru: ekran otvoriti, Home, `adb shell am kill com.example.mybookshelf`, pa ponovo pokrenuti aplikaciju.

Pregled cijele funkcije (2026-12-12, svježi agent-recenzent, `1b07274..cbab3fd`): "spremno", bez kritičnih i važnih nalaza.
Sitni nalazi – ispravljeni 2026-12-12, svaki provjeren na emulatoru:
  4. ✅ `a4380cd` logika mjeseci u Android klasama → `BookCalendar.addMonths` / `utcMidnight` / `utcDate` (TDD, +5 testova;
     `floorDiv`/`floorMod`), koriste ih `CalendarViewModel`, `CalendarDayAdapter`, `DayBooksSheet` – nema više tri kopije UTC koda
  1. ✅ `0f67349` smrt procesa vraćala tekući mjesec → `SavedStateHandle` (godina, mjesec, režim) + polje `started`;
     `lifecycle-viewmodel-savedstate:2.7.0` naveden izričito (već je bio tranzitivno). Greška prvo reprodukovana (`am kill`)
  3, 2, 6. ✅ `75360b6` stubac: mjesec samo ako je prst podignut u koloni gdje je spušten (`ACTION_CANCEL` pri skrolu);
     stupci bez `setClickable` (TalkBack ne nudi klik koji ne radi), opis počinje sa "2026 · 9 books read: …";
     Home kolone: TalkBack akcija "open calendar" (`replaceAccessibilityAction`) – natpis nije provjeren (emulator nema TalkBack)
  5. Odloženo: engleski plurali na telefonu na srpskom ("21 book") – cijela aplikacija, zadatak 7.4 u `PROJECT_PLAN.md`.
Stanje: 75 unit testova zeleno (57 + 18 `BookCalendarTest`), `assembleDebug` prolazi; instrumented nisu mijenjani ni pokretani.

## Trenutni zadatak

**Faza 9.2 završena** na `main` (`f50bfba`..`75360b6` + ova dokumentacija), pregled urađen i nalazi ispravljeni.
Zadaci 1–4 pushovani 2026-12-12 (`c502d8a`); zadaci 5–6 i ispravke čekaju push uz odobrenje.

## Naredni koraci

1. Push 9.2 uz odobrenje; moguća dorada: visoke ćelije kalendara u položenom ekranu
2. Greška UTP kod connected testova (vidi Napomene) – odloženo 2026-12-09
3. 6.5 (srpsko sortiranje u čistu klasu + unit test)
4. 5.11 (opciono) – animacija "pročitano" i bolja prazna stanja
5. Faza 7 – poznata ograničenja (ISBN u bazi, duplikat pri skeniranju, ćirilica ↔ latinica, plurali na srpskom telefonu)

## Napomene

- **Otvoreno (2026-12-09):** `connectedDebugAndroidTest` (pokrenut samo za `BackupManagerTest`) završava sa
  `Failed to receive the UTP test results` i `BUILD FAILED`, iako svi testovi na emulatoru prođu. Rezultat je u
  `app/build/outputs/androidTest-results/connected/debug/<uređaj>/test-result.textproto`. Uzrok nepoznat; kandidati:
  `leaveApksInstalledAfterRun` ili folder sa rezultatima zaključan drugim procesom. Do tada rezultat čitati iz tog fajla.

- Android Studio zna sam izmijeniti Gradle fajlove ("Configure Kotlin", "Upgrade AGP" na 9.x) i time pokvari build.
  Takve ponude zatvoriti; nadogradnja AGP/Gradle je poseban zadatak. Kad build iznenada padne: prvo `git status` / `git diff`.

- Screenshotovi: svijetla tema (6) + tamna tema (3, treći red tabele u README-u).
- Moguća mala ispravka: pilula "Wishlist" na karticama na Wishlist ekranu je suvišna.

- Naslovnice u screenshotovima ostaju; u README-u se navodi izvor (Open Library) i da prava pripadaju izdavačima.
- Pomoćna skripta za nalaženje nekorištenih resursa nije u repozitoriju (bila je privremena); logika:
  za svaki resurs tražiti `R.tip.ime` u Javi, `@tip/ime` u XML-u i `ImeLayoutaBinding` za layoute.
