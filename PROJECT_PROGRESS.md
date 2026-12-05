# PROJECT_PROGRESS.md – MyBookshelf

Posljednje ažuriranje: 2026-12-05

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

### Faza 6.1 – Unit testovi za čistu logiku (počelo 2026-12-05, na `main`; 6.1.1–6.1.2 commitovano, nije pushovano)

Odobreni plan (korak po korak, stati poslije svakog):

| Korak | Šta | Stanje |
|---|---|---|
| 6.1.1 | `testImplementation 'junit:junit:4.13.2'` + `GenreConstantsTest` (3 testa, čuva redoslijed žanrova zbog migracije) | ✅ korisnik vidio i test koji pada |
| 6.1.2 | `normalizeForSearch` premješten iz `BookRepository` u novu `utils/BookMatcher` + `BookMatcherTest` (5 testova) | ✅ pretraga provjerena na emulatoru |
| 6.1.3 | `models/BookTest` – `getFullAuthorName()` i `getAuthorLastFirst()` | ⏳ **piše korisnik** (zadatak dat) |
| 6.1.4 | ISBN: `GoogleBooksApiClient.alternateForm()` i `ScannerViewModel.extractIsbn()` | – |
| 6.1.5 | TDD: provjera duplikata u `BookMatcher`, koriste je `BookRepository` i `BackupManager` (sada dupla privatna logika) | – |
| 6.1.6 | Dokumentacija (`CLAUDE.md` sekcija "Testovi", progress), commitovi | – |

Odluka u 6.1.2: `BookRepository` se ne može učitati u JVM testu (`static Handler(Looper.getMainLooper())`
→ "Method ... not mocked"). Izabrana opcija A: čistu logiku izdvojiti u klasu bez Android zavisnosti.
Odbijeno: `unitTests.returnDefaultValues = true` (krije probleme) i Robolectric (prevelika zavisnost).

Commitovi: "Add JUnit and GenreConstants unit tests" (6.1.1), "Extract search normalization into BookMatcher with tests" (6.1.2). Ostali testovi i dokumentacija u sljedećim commitovima.
Stanje: 8 testova zeleno, `assembleDebug` prolazi.

## Trenutni zadatak

**6.1.3** – korisnik piše `app/src/test/java/com/personallibrary/models/BookTest.java`:
4 slučaja × 2 metode (ime+prezime; ime `null`; ime `""`; oba `null`), plus opcioni izazov
"ime postoji, prezime `null`" – ako padne, ne mijenjati `Book.java` nego prodiskutovati.
Kad završi, Claude pregleda fajl.

## Naredni koraci

1. 6.1.3 pregled → 6.1.4 → 6.1.5 → 6.1.6
2. Faza 6.2–6.4 (instrumented testovi `BookDao`, migracije, backup)
3. 5.11 (opciono) – animacija "pročitano" i bolja prazna stanja
4. Faza 7 – poznata ograničenja (ISBN u bazi, duplikat pri skeniranju, ćirilica ↔ latinica)

## Napomene

- Screenshotovi: svijetla tema (6) + tamna tema (3, treći red tabele u README-u).
- Moguća mala ispravka: pilula "Wishlist" na karticama na Wishlist ekranu je suvišna.

- Naslovnice u screenshotovima ostaju; u README-u se navodi izvor (Open Library) i da prava pripadaju izdavačima.
- Pomoćna skripta za nalaženje nekorištenih resursa nije u repozitoriju (bila je privremena); logika:
  za svaki resurs tražiti `R.tip.ime` u Javi, `@tip/ime` u XML-u i `ImeLayoutaBinding` za layoute.
