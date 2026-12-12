# CLAUDE.md – MyBookshelf

Pravila i tehničke informacije o projektu. Opšta pravila rada (jezik, mentorski pristup,
odobrenje prije izmjena, Git) su u globalnom `~/.claude/CLAUDE.md` i važe i ovdje.

## O aplikaciji

Lična Android aplikacija za vođenje biblioteke: knjige koje imam (Library) i koje želim (Wishlist).
Knjige se dodaju skeniranjem ISBN barkoda (Google Books, pa Open Library kao rezerva) ili ručno.
Sve se čuva lokalno (offline-first), internet treba samo za pretragu po ISBN-u i naslovnice sa weba.

## Tehnologije

- **Jezik:** Java, nivo jezika 17 (`compileOptions` u `app/build.gradle`), bez Kotlina.
  Dostupne klase/metode određuje `minSdk 24`, ne verzija Jave (npr. `List.of()` nije dozvoljen).
- **Build:** Gradle 8.2, AGP 8.2.2 (Groovy `build.gradle`), `compileSdk 34`, `targetSdk 34`, `minSdk 24`.
  Gradle se pokreće na JDK 21 iz Android Studija (`D:\Android Studio\jbr`).
  AGP 8.2.0 ne radi sa JDK 21 + Java 17 (greška u `jlink`) – ne vraćati na 8.2.0.
- **Mreža na razvojnom računaru:** Avast HTTPS scanning mora biti isključen, inače Gradle ne može
  preuzeti biblioteke (`PKIX path building failed`).
- **UI:** XML layouti + ViewBinding, ConstraintLayout, Material 3 (`Theme.Material3.DayNight`, svijetla + tamna tema)
- **Arhitektura:** MVVM – ViewModel + LiveData
- **Baza:** Room (SQLite), trenutno **verzija 6**, `exportSchema = true` – šema svake verzije u `app/schemas/` (ide u Git;
  stare v1–v4 nisu sačuvane jer je ranije bilo `false`)
- **Mreža:** OkHttp (Google Books API, Open Library)
- **Slike:** Glide (preko `utils/CoverLoader`)
- **Skeniranje:** ZXing (`zxing-android-embedded`)
- **Nema:** Hilt/DI, Retrofit, Coroutines, Compose, Navigation Component

## Struktura paketa (`com.personallibrary`)

| Paket | Odgovornost |
|---|---|
| `activities` | `MainActivity` (drži fragmente + pill navigaciju), `AddBookActivity`, `BookDetailActivity`, `SearchActivity`, `BarcodeScannerActivity`, `CalendarActivity` (kalendar kupljenih/pročitanih, otvara se sa Home kartice) |
| `fragments` | `HomeFragment` (dashboard + backup meni), `LibraryFragment`, `WishlistFragment`, `NoteSheet` (prozor za bilješku), `DayBooksSheet` (knjige jednog dana u kalendaru) |
| `viewmodel` | Po jedan ViewModel za svaki ekran |
| `repository` | `BookRepository` – jedini ulaz u bazu za ViewModele; pozadinski rad na single-thread `ExecutorService`, rezultat kroz `Callback<T>` |
| `database` | `AppDatabase` (singleton + migracije 1→6), `BookDao`, `NoteDao` |
| `models` | `Book` (tabela `books`), `Note` (tabela `notes`, bilješka uz knjigu), `BookInfo` (rezultat ISBN pretrage) |
| `adapters` | RecyclerView adapteri (grid, lista, grupisano po autoru, "more by author", `CalendarDayAdapter` – ćelije kalendara) |
| `utils` | `BackupManager`, `BookCalendar` (knjige po danu/mjesecu u UTC), `CoverLoader`, `CoverDrawable`, `CoverStorage`, `GenreConstants`, `GoogleBooksApiClient`, `BookDates`, `BookMatcher`, `NoteInput`, `ScanResultDialog` |
| `views` | `PillNavigationView` – plutajuća donja navigacija, `MonthBarsView` – stupci po mjesecima u kalendaru (crta se u `onDraw`) |

Tok podataka: **Activity/Fragment → ViewModel → BookRepository → BookDao / NoteDao → Room**.
Navigacija između glavnih ekrana: `MainActivity.load()` radi `replace` fragmenta u `fragment_container`.

## Posebna pravila i konvencije

- **Tekst za korisnika** je na engleskom i ide u `res/values/strings.xml`. Nazivi žanrova su u `GenreConstants.ALL_GENRES`.
- **Žanr** u bazi mora biti tačno jedna vrijednost iz `GenreConstants.ALL_GENRES` ili `null`. Pravilo je
  `GenreConstants.normalize()` (trenutni ili stari srpski naziv → `ALL_GENRES`, ostalo → `null`); koristi ga import,
  a `migrateGenres` pri otvaranju baze mapira stare nazive (`OLD_LATIN_GENRES`, `OLD_CYRILLIC_GENRES`, po poziciji).
- **Duplikat knjige** = isti naslov + isto prezime autora, bez obzira na velika/mala slova, razmake na krajevima i dijakritike
  ("Andrić" = "Andric"), isto pravilo kao pretraga. Važi za ručni unos, izmjenu i import (`BookMatcher.isSameBook`).
- **Knjiga u wishlisti ne može biti pročitana** (`is_read = 0`, `read_date = 0`).
- **Bilješke (`notes`)** su vezane za knjigu stranim ključem sa `ON DELETE CASCADE`: brisanje knjige briše i bilješke.
  Zato `BookDao.insertBook` ostaje običan `@Insert` (ABORT), samo za nove knjige (`id = 0`); izmjena ide kroz `updateBook`.
  Nikad `OnConflictStrategy.REPLACE` na `books` – REPLACE briše stari red, pa CASCADE tiho briše sve bilješke knjige.
  Tekst i strana bilješke: pravila su u `NoteInput` (prozor i import ih dijele). `created_at` je trenutak (ms, lokalna zona
  za prikaz: `BookDates.formatInstant`), ne "ponoć UTC" kao datumi knjige; izmjena bilješke ga ne mijenja.
- **Promjena šeme baze:** povećati `version` u `AppDatabase`, napisati novu `Migration` i dodati je u `addMigrations(...)`
  unutar `AppDatabase.build()`. Novi `app/schemas/.../N.json` commitovati, a u `MigrationTest` dodati `CREATE_V<N-1>`
  (prepisati `createSql` iz prethodnog JSON-a) i test `migrate<N-1>To<N>`; postojeći testovi `migrateXTo6` postaju `XToN`.
  Nikad `fallbackToDestructiveMigration` – korisnik bi izgubio knjige. Ako se mijenja `Book` ili `Note`, ažurirati i `BackupManager` (export + import).
- **Testovi nikad ne otvaraju `personal_library.db`** (`AppDatabase.getInstance()` / `DATABASE_NAME`) – to su knjige korisnika.
  Migracije se testiraju na `migration-test.db` preko `AppDatabase.build(ctx, fileName)`, upiti na in-memory bazi.
- **Backup format:** ZIP sa `books.json` (`format: "MyBookshelfBackup"`, `version: 3`) i `covers/N.jpg`.
  Svaka knjiga nosi niz `notes` (`text`, `page`, `quote`, `createdAt`); bilješke se uvoze samo uz novu knjigu, ne uz duplikat.
  Backup `version: 2` (bez bilješki) se i dalje uvozi.
  Import samo dodaje knjige, nikad ne briše ni ne prepisuje. Imena fajlova iz ZIP-a se ne koriste kao putanje (zip slip).
  Logika je u `BackupManager.writeBackup` / `readBackup` (baza, folder naslovnica i stream kao parametri);
  `exportTo` / `importFrom` im daju pravu bazu i `filesDir/covers`. Promjena formata = novi test u `BackupManagerTest`.
- **Naslovnice:** uvijek učitavati preko `CoverLoader` (otkazuje stare Glide zahtjeve u recikliranim redovima);
  reciklirani red bez knjige zove `CoverLoader.clear(iv)`, da zakašnjela slika ne stigne na pogrešno mjesto.
  Web naslovnice moraju biti `https` – `usesCleartextTraffic="false"`.
- **Google Books API ključ** je u `local.properties` (`GOOGLE_BOOKS_API_KEY`), nikad u Git-u.
- **Boje ("Paper & Ink"):** samo semantički tokeni iz `values/colors.xml` (`primary`, `surface`, `text_secondary`…),
  tamne vrijednosti istih imena u `values-night/colors.xml`. Nikad zakucan hex u layoutu – izuzetak su elementi
  preko naslovnice (npr. `ic_read_stamp`), jer slika izgleda isto u obje teme, ekran skenera (uvijek taman)
  i ikonica aplikacije. Terakota (`tertiary`) samo za ikone i brojeve ≥ 24sp, za tekst `on_tertiary_container`.
  Značenje boja: teal (`primary*`) = biblioteka/akcija/pročitano, terakota (`tertiary*`) = wishlist,
  siva (`surface_variant`) = neutralno (žanr, nova knjiga). Nema privremenih alias boja – ne uvoditi nove.
- **Pilule i oznake:** jedan oblik `drawable/bg_pill.xml`, boja preko `android:backgroundTint` u layoutu
  ili `setBackgroundTintList(...)` u kodu. Ne praviti novi drawable za svaku boju.
- **Dugmad:** glavna akcija = filled (`primary` / `on_primary`), sporedna = tonal (`*_container` / `on_*_container`)
  ili `Widget.App.Button.Outlined`. Visina 52dp, radijus 16dp, `insetTop/insetBottom="0dp"`.
  Destruktivna sporedna akcija (npr. Delete u `NoteSheet`) = text dugme (`Widget.Material3.Button.TextButton`)
  sa `textColor="@color/error"`; brisanje uvijek uz dijalog za potvrdu.
- **Chipovi** iz koda koriste selektore iz `res/color/` (`chip_*_selector`) za pozadinu, tekst i ivicu.
- **Tema:** `windowLightStatusBar` / `windowLightNavigationBar` = `@bool/light_system_bars`
  (`true` u `values`, `false` u `values-night`). Ekran skenera ima posebnu tamnu temu `Theme.PersonalLibrary.Scanner`.
- **Tipografija:** stilovi iz `values/type.xml` (`TextAppearance.App.*`), Literata samo za naslove; bez `textStyle="bold"` na Literata tekstu.
- **Commit poruke** na engleskom, jedna logička cjelina po commitu.

## Pokretanje

Otvoriti projekat u Android Studiju, sačekati Gradle Sync, pokrenuti na uređaju/emulatoru API 24+.
Iz terminala: `./gradlew assembleDebug` (na Windowsu `.\gradlew.bat assembleDebug`, uz `JAVA_HOME=D:\Android Studio\jbr`).

## Testovi

- **Unit testovi (JVM, JUnit 4.13.2)** u `app/src/test/java/com/personallibrary/`, isti paket kao klasa koja se testira
  (potrebno za package-private metode). Pokretanje: `.\gradlew.bat testDebugUnitTest` ili zelena strelica u Android Studiju.
  Pokriveno: `GenreConstants` (lista, `normalize`), `BookMatcher` (pretraga, duplikat, isti autor), `Book` (ime autora),
  `GoogleBooksApiClient.alternateForm()`, `ScannerViewModel.extractIsbn()`, `NoteInput` (tekst i strana bilješke),
  `BookCalendar` (grupisanje po danu/mjesecu u UTC, knjige bez datuma, prazne ćelije od ponedjeljka,
  prelaz mjeseca `addMonths`, dan ↔ ponoć UTC `utcMidnight` / `utcDate`).
- **Pravilo:** logika koja se testira mora biti u klasi bez Android zavisnosti (npr. `utils/BookMatcher`).
  Klase sa `Handler(Looper.getMainLooper())` u `static` polju (`BookRepository`) ne mogu se učitati u JVM testu
  ("Method ... not mocked"). Ne uključivati `unitTests.returnDefaultValues` i ne dodavati Robolectric.
- **Pravila poređenja knjiga** su samo u `BookMatcher` (`isSameBook`, `isSameAuthor`, `normalizeForSearch`) –
  ne praviti privatne kopije u repozitoriju ili `BackupManager`-u.
- Novu ispravku greške raditi TDD-om: prvo test koji pada, pa izmjena.
- **Instrumented testovi (`app/src/androidTest`, AndroidJUnitRunner)** izvršavaju se na uređaju/emulatoru:
  `.\gradlew.bat connectedDebugAndroidTest`. `BookDao` se testira na `Room.inMemoryDatabaseBuilder` (nova prazna baza
  po testu), nikad na `AppDatabase.getInstance()`. Pokriveni su svi upiti `BookDao` (`database/BookDaoTest`).
  Novi upit u `BookDao` = novi test u `BookDaoTest`. SQL sortira binarno ("Č" iza "Z"); konačni redoslijed po autoru
  daje `BookRepository.sortByAuthor` (srpski `Collator`). `database/NoteDaoTest` pokriva `NoteDao`, CASCADE i to
  da `insertBook` sa postojećim `id`-jem baca grešku. Novi upit u `NoteDao` = novi test u `NoteDaoTest`.
- **`database/MigrationTest`** pravi staru bazu (v1–v5) običnim SQL-om i otvara je kroz `AppDatabase.build()`;
  Room pri otvaranju poredi šemu sa entitetima (`Book`, `Note`) i baca `Migration didn't properly handle` ako se razlikuju.
  Šeme v3/v4 su iz Gita, v5 iz `5.json`, v1/v2 rekonstruisane iz `MIGRATION_1_2`. Pokriveno i pretvaranje starih srpskih žanrova
  (`migrateGenres`, radi pri svakom otvaranju) – redoslijed `ALL_GENRES` se zato ne smije mijenjati.
- **`utils/BackupManagerTest`** simulira dva telefona: dvije in-memory baze i dva privremena foldera u `cacheDir`,
  ZIP u memoriji. Pokriva round-trip svih polja i naslovnica, duplikate, neispravne fajlove (bez ostataka), noviju verziju,
  žanrove, zip slip i bilješke (round-trip, duplikat, stari backup). U `androidTest` koristiti samo API dostupan na `minSdk 24` (npr. ne `java.nio.file.Files`).
- **Upozorenje – podaci na uređaju:** Gradle connected testovi bez opcije
  `android.injected.androidTest.leaveApksInstalledAfterRun=true` (u `gradle.properties`) na kraju **deinstaliraju
  aplikaciju i brišu sve njene knjige** (desilo se 2026-12-08). Opcija je interna – provjeriti je poslije nadogradnje AGP-a.
  Prije pokretanja na uređaju sa važnim podacima napraviti backup.
- Android Studio zna sam dodati Kotlin ili podići AGP na 9.x u Gradle fajlovima – to kvari build; ne prihvatati.
