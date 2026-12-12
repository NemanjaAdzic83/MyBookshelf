# PROJECT_PLAN.md – MyBookshelf

Plan razvoja po fazama. Faze 1–3 su urađene (rekonstruisano iz Git istorije).
Faze 4 i dalje su **prijedlog** – redoslijed i obim treba potvrditi prije početka.

## Faza 1 – Osnova aplikacije ✅

1. Room baza, `Book` entitet, DAO, repository, MVVM ekrani
2. Library i Wishlist, prebacivanje iz wishliste u biblioteku (i nazad)
3. Skeniranje ISBN-a, pretraga Google Books → Open Library
4. Ručni unos i izmjena knjige, naslovnica iz galerije
5. Pretraga bez dijakritika, filter po žanru, grupisanje po autoru
6. Formatiranje naslova i imena (veliko početno slovo)

## Faza 2 – Funkcije za korisnika ✅

1. Oznaka "pročitano" + filter read/unread + broj pročitanih na Home
2. Backup export/import (ZIP sa JSON-om i naslovnicama)
3. Generisane naslovnice za knjige bez slike
4. Izdavač, serija, datum kupovine i datum čitanja (baza v5)

## Faza 3 – Redizajn interfejsa ✅

1. Home dashboard sa karticama i gridom nedavno dodanih
2. Plutajuća pill navigacija umjesto bottom navigation
3. Search bar sa ikonom barkoda u Library i Wishlist
4. Sortiranje biblioteke (autor, naslov, najnovije, najstarije)
5. Novi ekran detalja knjige (hero naslovnica, tabela podataka, "more by author", donja traka akcija)

## Faza 4 – Priprema za GitHub (u toku)

| # | Zadatak | Kako provjeriti |
|---|---|---|
| 4.1 | Tamne ikonice statusne i navigacione trake | Sat/baterija i dugmad vidljivi na svim ekranima; skener i dalje bijelo na crnom |
| 4.2 | Demo podaci (`demo-backup.zip`, 20 knjiga) i screenshotovi u `docs/screenshots/` | Import prolazi, sve naslovnice se učitaju |
| 4.3 | Ažurirati `README.md`: screenshotovi, nove funkcije (backup, pročitano, sortiranje, izdavač/serija), izvor podataka i naslovnica (Open Library, Google Books), ukloniti zastarjelu stavku "No backup/export" | README na GitHubu prikazuje slike i tačan opis |
| 4.4 | Dodati Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`) za Gradle 8.2 | `./gradlew assembleDebug` radi iz terminala na čistom klonu |

## Faza 5 – Redizajn "Paper & Ink" (5.1–5.10 urađeno na grani `redesign-paper-ink`)

Detaljan plan: `docs/plans/2026-12-02-redesign-paper-ink.md`. Mockup: https://claude.ai/artifact/Dj6K4HStyp8yCYm9gjSv3p

| # | Zadatak | Kako provjeriti |
|---|---|---|
| 5.1 | Paleta kao tokeni u `colors.xml`, stari nazivi kao aliasi | Build prolazi, cijela app u novim bojama |
| 5.2 | Material 3 tema (`Theme.Material3.Light`) i M3 stilovi widgeta | Svi ekrani i dijalozi rade, dugmad bez VELIKIH slova |
| 5.3 | Serifni font Literata za naslove knjiga, 4 stila teksta | Naslovi serifni, ćirilica i dijakritici ispravni |
| 5.4 | Tamna tema (`values-night`) | Svaki ekran čitljiv u obje teme |
| 5.5 | Svijetla plutajuća navigacija, FAB u `primary` | Animacija i rotacija rade kao prije |
| 5.6 | Home: jedna kartica napretka, red wishliste, karusel | Odgovara mockupu, prazno stanje radi |
| 5.7 | Library i Wishlist: ravan header, novi chipovi i kartice | Filteri i sortiranje rade kao prije |
| 5.8 | Detalji knjige: bez hero pozadine, bez duplih podataka, nova dugmad | Sve akcije rade kao prije |
| 5.9 | Add/Edit, pretraga, dijalozi skeniranja, skener | Svi tokovi dodavanja rade u obje teme |
| 5.10 | Čišćenje starih boja/drawable-a, ikonica app-a, dokumentacija | Nema nekorištenih resursa, README ažuran |
| 5.11 | (opciono) Animacija "pročitano" i bolja prazna stanja | Animacija ne blokira akciju |
| 5.12 | Novi screenshotovi za README (stari prikazuju dizajn prije redizajna) | README prikazuje Paper & Ink, svijetlu i tamnu temu |
| 5.13 | Obrisati resurse nekorištene i prije redizajna: `ic_delete`, `bg_bottom_nav`, `bg_cover_bottom_fade`, `bg_detail_sheet_top`, `color/nav_item_color` (+ aliasi `accent`, `nav_unselected`), boja `black`, 10 starih stringova, nekorištene dimenzije u `dimens.xml` | Skripta za nekorištene resurse ne nalazi ništa, build prolazi |

## Faza 6 – Testovi (prijedlog)

| # | Zadatak | Kako provjeriti |
|---|---|---|
| 6.1 | ✅ Unit testovi za čistu logiku (formatiranje imena, pretraga bez dijakritika, duplikati, `GenreConstants`, ISBN) | `./gradlew test` zelen |
| 6.2 | ✅ Instrumented testovi za `BookDao` (in-memory Room baza, 22 testa) | `./gradlew connectedDebugAndroidTest` zelen |
| 6.3 | ✅ Test migracija baze 1→5 (stara baza običnim SQL-om + `AppDatabase.build()`; `exportSchema = true` za buduće verzije) | Stara baza se otvara bez greške i bez gubitka podataka |
| 6.4 | ✅ Test backup round-trip (export pa import daje iste knjige) + import odbacuje žanr koji nije u `ALL_GENRES` (→ `null`) | Broj i podaci knjiga isti; nepoznat žanr ne ulazi u bazu |
| 6.5 | Srpsko sortiranje (`Collator` iz `BookRepository.sortByAuthor`) izdvojiti u čistu klasu + unit test | "Čapek" između "Cankar" i "Dickens" |

## Faza 7 – Poznata ograničenja iz README-a (prijedlog)

| # | Zadatak | Kako provjeriti |
|---|---|---|
| 7.1 | Čuvati ISBN uz knjigu (nova verzija baze + migracija + backup) | ISBN vidljiv na detaljima, preživi export/import |
| 7.2 | Upozorenje na duplikat pri skeniranju po ISBN-u | Skeniranje iste knjige dvaput javlja da već postoji |
| 7.3 | Pretraga koja povezuje ćirilicu i latinicu (`Андрић` ↔ `Andrić`) | Obje varijante nalaze istu knjigu |
| 7.4 | Engleski plurali (`<plurals>`) na telefonu na srpskom: Android bira oblik po jeziku telefona, pa 21 dobija "one" ("21 book"). Nalaz pregleda 9.2 (2026-12-12); važi za svih 7 plurala | Telefon na srpskom: 1 → "book", 21 i 2 → "books" |

Nove funkcije iz analize (2026-12-02), za kasnije: statistika čitanja, "trenutno čitam" + godišnji cilj,
pozajmljene knjige. (Bilješke/citati i statistika su u fazi 9; v6 sadrži samo bilješke – odluka 2026-12-08.)


## Faza 9 – Nove funkcije: bilješke i kalendar

Dizajn i planovi u `docs/plans/` (`2026-12-08-book-notes-design.md`, `2026-12-08-book-notes-plan.md`).

| # | Zadatak | Kako provjeriti |
|---|---|---|
| 9.1 | ✅ Bilješke uz knjigu: tabela `notes` (baza v6, CASCADE), prikaz na detaljima, dodavanje/izmjena/brisanje, backup `version: 3` | Bilješke preživljavaju nadogradnju, brisanje knjige ih briše, export/import ih vraća |
| 9.2 | ✅ Kalendar kupljenih/pročitanih knjiga + statistika po mjesecima (klik na "Library"/"Read" na Home); dizajn i plan u `docs/plans/2026-12-09-calendar-stats-*.md` | "Purchased"/"Read" iznad kalendara, dan = naslovnica + "+N", spisak dana odozdo, stupci ispod kalendara (vlastiti `View`), godina prati kalendar |

## Faza 8 – Moguće dalje učenje (otvoreno)

Ideje za kasnije, kad budeš htio da učiš nove tehnologije na postojećem projektu:
postepeni prelazak na Kotlin, Coroutines/Flow umjesto `ExecutorService` + `Callback`,
Retrofit umjesto ručnog OkHttp parsiranja, Hilt za dependency injection.
(Tamna tema je urađena u fazi 5.)
