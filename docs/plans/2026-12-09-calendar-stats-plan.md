# Kalendar i statistika (9.2) – plan implementacije

> **Za izvršioca:** zadatak po zadatak (superpowers:executing-plans), uz globalna pravila: poslije svakog zadatka
> stati, objasniti urađeno i čekati odobrenje; commit tek uz odobrenje. Koraci imaju `- [ ]` za praćenje.

**Cilj:** ekran `CalendarActivity` sa mjesečnim kalendarom naslovnica i stupcima po mjesecima, za datum kupovine ili čitanja.

**Arhitektura:** `CalendarViewModel` jednom učita sve knjige biblioteke (`BookRepository.getAllLibraryBooks`), a čista klasa
`utils/BookCalendar` ih grupiše po danu / mjesecu u UTC. Ekran crta mrežu (`RecyclerView` + `GridLayoutManager(7)`)
i vlastiti `views/MonthBarsView`. Bez promjene baze.

**Tehnologije:** Java 17 / `minSdk 24`, XML + ViewBinding, MVVM (ViewModel + LiveData), Material 3, Glide preko `CoverLoader`.

**Dizajn:** `docs/plans/2026-12-09-calendar-stats-design.md` (commit `102d3aa`) – čitati uz plan.

## Globalna ograničenja

- `minSdk 24`: bez `java.time`, bez `List.of()`; datumi preko `java.util.Calendar` sa `TimeZone.getTimeZone("UTC")`.
- Datumi knjiga su "ponoć UTC" u ms; `0` = nije uneseno. Zamjenski datum (`date_added`) se **ne** koristi.
- Samo knjige iz biblioteke (`!isInWishlist()`); "Read" = samo `isRead()`.
- Boje: Purchased = `@color/text_primary`, Read = `@color/primary`; samo semantički tokeni, bez hex-a; svijetla + tamna tema.
- Tekst za korisnika na engleskom u `strings.xml`; nazivi mjeseci i dana iz `Locale.getDefault()` (kao `BookDates`).
- Naslovnice samo preko `CoverLoader.load(iv, path, title)`; oznake preko `bg_pill` + `backgroundTint`.
- Bez novih biblioteka, bez Kotlina, bez Robolectric-a. Sedmica počinje ponedjeljkom.

## Fokus pregleda (slučajevi koje lako promaknu)

1. Knjiga kupljena 1. u mjesecu (ponoć UTC) na telefonu u zoni UTC+1/UTC−5 mora ostati 1. – test `dateAtMidnightUtc_staysOnSameDay` (zadatak 1).
2. Mjesec koji počinje nedjeljom (npr. mart 2026) mora imati 6 praznih ćelija – test `leadingBlanks_mondayFirst` (zadatak 1).
3. Godina bez ijedne knjige: stupci ne smiju dijeliti sa nulom (najveći mjesec = 0) – `MonthBarsView` crta samo osnovnu liniju (zadatak 5).
4. Knjiga obrisana ili datum promijenjen na detaljima → poslije povratka kalendar je ažuran – `onRestart` (zadatak 6).
5. Prelaz decembar → januar mijenja godinu stubaca i ukupni broj – ručna provjera u zadatku 5.

---

### Zadatak 1: `BookCalendar` (TDD, unit testovi)

**Fajlovi:**
- Novo: `app/src/main/java/com/personallibrary/utils/BookCalendar.java`
- Test: `app/src/test/java/com/personallibrary/utils/BookCalendarTest.java`

**Interfejsi (koriste ih zadaci 2–5):**
```java
public final class BookCalendar {
    public enum Mode { PURCHASED, READ }
    public BookCalendar(List<Book> books, Mode mode)   // books može biti null → prazno
    public Mode getMode()
    /** Ključ = dan u mjesecu (1–31), vrijednost = knjige tog dana (redoslijed kao u ulaznoj listi). month = 1–12. */
    public Map<Integer, List<Book>> booksByDay(int year, int month)
    /** Niz dužine 12, indeks 0 = januar. */
    public int[] countsByMonth(int year)
    public int yearTotal(int year)
    /** Knjige koje bi se računale u ovom prikazu, a nemaju datum (ne zavisi od godine). */
    public int undatedCount()
    /** Broj praznih ćelija prije 1. u mjesecu, sedmica od ponedjeljka (0–6). */
    public static int leadingBlanks(int year, int month)
    public static int daysInMonth(int year, int month)
}
```

- [ ] **Korak 1: napisati testove koji padaju.** Pomoćna metoda `utc(int y, int m, int d)` vraća ponoć UTC u ms;
  `book(title, wishlist, read, purchaseDate, readDate)`. Testovi:
  - `purchased_groupsByDayOfPurchaseDate` – knjige 3. i 3. i 10. marta 2026 → `booksByDay(2026, 3)` ima ključeve {3, 10}, dan 3 ima 2 knjige.
  - `purchased_ignoresWishlistBooks` – wishlist knjiga sa datumom kupovine se ne pojavljuje i ne broji u `undatedCount()`.
  - `purchased_zeroDate_countsAsUndated` – `purchaseDate = 0` → nije ni u jednom danu, `undatedCount() == 1`.
  - `read_onlyReadBooks` – nepročitana knjiga sa `readDate > 0` (ne bi smjela postojati) se ignoriše; pročitana sa `readDate = 0` → `undatedCount() == 1`.
  - `dateAtMidnightUtc_staysOnSameDay` – postaviti `TimeZone.setDefault` na `America/New_York`, knjiga `utc(2026,3,1)` → dan 1 u martu, ne 28. februar (vratiti zonu u `@After`).
  - `countsByMonth_yearBoundaries` – 31.12.2025 i 1.1.2026 → `countsByMonth(2025)[11] == 1`, `countsByMonth(2026)[0] == 1`, `yearTotal(2026) == 1`.
  - `leapDay` – `utc(2024,2,29)` → `booksByDay(2024, 2)` ima ključ 29; `daysInMonth(2024,2) == 29`, `daysInMonth(2025,2) == 28`.
  - `leadingBlanks_mondayFirst` – mart 2026 (počinje nedjeljom) → 6; jun 2026 (ponedjeljak) → 0; januar 2026 (četvrtak) → 3.
  - `nullList_isEmpty` – `new BookCalendar(null, PURCHASED)`: prazna mapa, nule, `undatedCount() == 0`.
- [ ] **Korak 2:** `.\gradlew.bat testDebugUnitTest --tests "com.personallibrary.utils.BookCalendarTest"` → ne kompajlira se / pada.
- [ ] **Korak 3:** napisati `BookCalendar`. Jedan privatni `Calendar` u UTC; za svaku knjigu `dateOf(book)` (0 = ne računa se /
  bez datuma) pa `get(YEAR / MONTH / DAY_OF_MONTH)`. `leadingBlanks` = `(DAY_OF_WEEK + 5) % 7` za 1. u mjesecu.
- [ ] **Korak 4:** isti test → PASS; zatim svi unit testovi (`testDebugUnitTest`) → PASS.
- [ ] **Korak 5:** commit `Add BookCalendar to group books by purchase or read date` (uz odobrenje).

### Zadatak 2: ViewModel + osnovni ekran (prekidač, mjesec, red bez datuma) + ulaz sa Home

**Fajlovi:**
- Novo: `viewmodel/CalendarViewModel.java`, `activities/CalendarActivity.java`, `res/layout/activity_calendar.xml`
- Izmjena: `AndroidManifest.xml` (nova `<activity android:exported="false"/>`), `res/values/strings.xml`,
  `fragments/HomeFragment.java` (`onViewCreated`, uz postojeće `setOnClickListener`), `res/layout/fragment_home.xml`
  (dvije kolone u `card_stats` dobijaju `android:id="@+id/col_library"` / `col_read`, `selectableItemBackground`, `minHeight 48dp`)

**Interfejsi:**
- Koristi: `BookCalendar` (zadatak 1), `BookRepository.getAllLibraryBooks(Callback<List<Book>>)`.
- Daje:
```java
// CalendarActivity
public static final String EXTRA_MODE = "calendar_mode";        // vrijednost: BookCalendar.Mode.name()
public static Intent intent(Context ctx, BookCalendar.Mode mode)
// CalendarViewModel (AndroidViewModel)
public LiveData<BookCalendar> getCalendar()   // novi objekat pri svakom učitavanju ili promjeni prikaza
public LiveData<int[]> getShownMonth()        // {year, month 1–12}
public void start(BookCalendar.Mode mode)     // samo prvi put (rotacija ne resetuje); početni mjesec = današnji u lokalnoj zoni
public void setMode(BookCalendar.Mode mode)
public void showPreviousMonth() / showNextMonth()
public void showMonth(int year, int month)
public void reload()                          // ponovo učita knjige
```

- [ ] **Korak 1:** stringovi (tačan tekst):
  `calendar_title` "Calendar", `calendar_purchased` "Purchased", `calendar_read` "Read",
  `calendar_previous_month` "Previous month", `calendar_next_month` "Next month",
  plurals `calendar_undated_purchased` "%d book without purchase date" / "%d books without purchase date",
  plurals `calendar_undated_read` "%d read book without a date" / "%d read books without a date".
- [ ] **Korak 2:** `CalendarViewModel` i `CalendarActivity` sa layoutom: toolbar sa strelicom nazad i naslovom,
  `MaterialButtonToggleGroup` (`singleSelection`, `selectionRequired`), red `‹ March 2026 ›` (naslov mjeseca:
  `SimpleDateFormat("LLLL yyyy", Locale.getDefault())` u UTC), `tv_undated` (`gone` kad je 0), za sada bez mreže i stupaca.
- [ ] **Korak 3:** Home: klik na `col_library` → `CalendarActivity.intent(ctx, PURCHASED)`, `col_read` → `READ`.
- [ ] **Korak 4:** `assembleDebug` + `testDebugUnitTest` → PASS. Na emulatoru: oba ulaza sa Home otvaraju ispravan prikaz,
  strelice mijenjaju mjesec (i godinu preko decembra), prekidač mijenja red "bez datuma", rotacija čuva mjesec i prikaz,
  strelica nazad vraća na Home. Tamna tema.
- [ ] **Korak 5:** commit `Add calendar screen with mode switch and month navigation`.

### Zadatak 3: mreža kalendara sa naslovnicama

**Fajlovi:**
- Novo: `adapters/CalendarDayAdapter.java`, `res/layout/item_calendar_day.xml`
- Izmjena: `activity_calendar.xml` (red sa nazivima dana + `RecyclerView rv_calendar`), `CalendarActivity.java`, `strings.xml`,
  `utils/CoverLoader.java` (nova `public static void clear(ImageView target)`)

**Interfejsi:**
```java
public class CalendarDayAdapter extends RecyclerView.Adapter<...> {
    public interface OnDayClickListener { void onDayClick(int day, List<Book> books); }   // samo dani sa knjigama
    public CalendarDayAdapter(OnDayClickListener listener)
    /** blanks = BookCalendar.leadingBlanks, today = dan u mjesecu ili 0 ako danas nije u ovom mjesecu. */
    public void submit(int blanks, int daysInMonth, Map<Integer, List<Book>> byDay, int today)
}
```

- [ ] **Korak 1:** string `calendar_more` "+%1$d"; nazivi dana iz `DateFormatSymbols(Locale.getDefault()).getShortWeekdays()`
  redom pon–ned.
- [ ] **Korak 2:** `item_calendar_day`: kvadratna ćelija (širina iz mreže, visina = širina × 1.5 kao naslovnica), broj dana,
  `ImageView` naslovnice i oznaka "+N" (`bg_pill`, `surface_variant` / `text_primary`) u uglu. Današnji dan: broj u `primary`.
  Prazna ćelija bez sadržaja. Naslovnica preko `CoverLoader.load(iv, book.getCoverImagePath(), book.getTitle())`;
  ćelija bez knjige poziva novu `CoverLoader.clear(ImageView)` (`Glide.with(iv).clear(iv)`) i sakrije sliku, da reciklirana
  ćelija ne zadrži staru naslovnicu niti je zakašnjeli zahtjev prepiše (pravilo: Glide samo kroz `CoverLoader`).
  `contentDescription` ćelije sa knjigom: datum + naslovi.
- [ ] **Korak 3:** `CalendarActivity` povezuje adapter (`GridLayoutManager(7)`) sa `getCalendar()` + `getShownMonth()`.
  Klik: jedna knjiga → `BookDetailActivity` sa `EXTRA_BOOK_ID`; više knjiga → za sada otvara prvu (zadatak 4 to mijenja).
- [ ] **Korak 4:** `assembleDebug` → PASS. Na emulatoru: mart 2026 počinje u pravoj koloni, dan sa knjigom ima naslovnicu,
  dan sa više knjiga "+N", knjiga bez naslovnice dobija generisanu, današnji dan istaknut, brzo listanje mjeseci ne miješa slike.
- [ ] **Korak 5:** commit `Show book covers in the calendar grid`.

### Zadatak 4: spisak knjiga jednog dana

**Fajlovi:**
- Novo: `fragments/DayBooksSheet.java` (BottomSheetDialogFragment), `res/layout/sheet_day_books.xml`
- Izmjena: `CalendarActivity.java` (klik na dan sa više knjiga), `strings.xml` ako treba

**Interfejsi:**
```java
public static void show(FragmentManager fm, long dayUtcMillis)   // naslov = BookDates.format(dayUtcMillis)
```
- Knjige dolaze iz `CalendarViewModel` aktivnosti (`requireActivity()`, kao `NoteSheet`) – preživljavaju rotaciju;
  sheet iz `getCalendar().getValue().booksByDay(...)` uzme dan. Spisak preko postojećeg `BookListAdapter(List<Book>, OnBookClickListener)`.
- [ ] **Korak 1:** sheet sa naslovom (datum) i `RecyclerView`; klik → `BookDetailActivity`, sheet se zatvara.
- [ ] **Korak 2:** `assembleDebug` → PASS. Emulator: dan sa 2+ knjige otvara spisak, klik otvara detalje, rotacija sa otvorenim spiskom ne ruši aplikaciju.
- [ ] **Korak 3:** commit `Open a list of books for days with several books`.

### Zadatak 5: stupci po mjesecima

**Fajlovi:**
- Novo: `views/MonthBarsView.java`
- Izmjena: `activity_calendar.xml` (ispod mreže: `tv_year_total`, `MonthBarsView`, pa `tv_undated`), `CalendarActivity.java`, `strings.xml`

**Interfejsi:**
```java
public class MonthBarsView extends View {
    public interface OnMonthClickListener { void onMonthClick(int month); }   // 1–12
    public void setData(int[] counts, @ColorInt int barColor)   // counts dužine 12
    public void setOnMonthClickListener(OnMonthClickListener l)
}
```
- [ ] **Korak 1:** stringovi: plurals `calendar_year_purchased` "%1$d · %2$d book purchased" / "%1$d · %2$d books purchased",
  plurals `calendar_year_read` "%1$d · %2$d book read" / "%1$d · %2$d books read" (prvi argument godina, količina = broj knjiga).
- [ ] **Korak 2:** `onDraw`: 12 jednakih kolona; visina stupca proporcionalna `max(counts)`; ako je `max == 0` crta se samo
  osnovna linija (`outline`), bez dijeljenja nulom. Broj iznad stupca koji nije 0 (`text_secondary`), prvo slovo
  `DateFormatSymbols.getShortMonths()[i]` ispod. Zaobljen vrh stupca. Boje iz `ContextCompat.getColor` (prate temu).
  `contentDescription` = svi mjeseci sa brojem ("January 2, February 0, …"). Dodir: `onTouchEvent` → kolona → listener.
- [ ] **Korak 3:** `CalendarActivity`: godina = godina prikazanog mjeseca; boja Purchased `text_primary`, Read `primary`;
  klik na stubac → `showMonth(year, month)`.
- [ ] **Korak 4:** `assembleDebug` → PASS. Emulator: brojevi stubaca odgovaraju kalendaru, prelaz dec → jan mijenja stupce
  i ukupno, prazna godina crta samo liniju, klik na stubac skače na mjesec, obje teme, TalkBack čita opis.
- [ ] **Korak 5:** commit `Add monthly bars to the calendar screen`.

### Zadatak 6: povratak sa detalja + dokumentacija

**Fajlovi:**
- Izmjena: `CalendarActivity.java` (`onRestart()` → `viewModel.reload()`), `CLAUDE.md` (tabela paketa, unit testovi:
  `BookCalendar`), `PROJECT_PROGRESS.md`, `PROJECT_PLAN.md` (9.2 ✅), `README.md` (funkcija u spisku).
- [ ] **Korak 1:** `onRestart` reload. Emulator: sa kalendara otvoriti knjigu, promijeniti datum čitanja / obrisati je,
  vratiti se → kalendar, stupci i red "bez datuma" ažurni.
- [ ] **Korak 2:** dokumentacija; `assembleDebug` + `testDebugUnitTest` → PASS.
- [ ] **Korak 3:** commit `Reload calendar on return and document calendar feature`.
