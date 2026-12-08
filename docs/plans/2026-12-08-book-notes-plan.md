# Bilješke uz knjigu – plan implementacije

> **Za izvršioca:** radi se korak po korak (`superpowers:executing-plans`, u ovoj sesiji), uz pravila iz globalnog
> `CLAUDE.md`: poslije **svakog zadatka** stati, objasniti urađeno i čekati odobrenje korisnika; commit tek uz odobrenje.

**Cilj:** spisak bilješki (zapažanja i citati) uz svaku knjigu – prikaz, dodavanje, izmjena, brisanje, backup.

**Arhitektura:** nova Room tabela `notes` (strani ključ na `books`, `ON DELETE CASCADE`), baza v6. Tok kao za knjige:
`BookDetailActivity` → `BookDetailViewModel` → `BookRepository` → `NoteDao`. Pravila unosa u čistoj klasi `utils/NoteInput`.
Backup format `version: 3` sa nizom `notes` po knjizi.

**Tehnologije:** Java (nivo 17, API `minSdk 24`), Room 2.6.1, XML + ViewBinding, Material `BottomSheetDialog`, JUnit 4, AndroidJUnitRunner.

**Dizajn:** `docs/plans/2026-12-08-book-notes-design.md`

## Globalna ograničenja

- Bez novih biblioteka. Bez Kotlina. Bez `fallbackToDestructiveMigration`.
- Tekst za korisnika na engleskom u `res/values/strings.xml`; boje samo semantički tokeni; dugmad i tipografija po `CLAUDE.md`.
- Testovi nikad ne otvaraju `personal_library.db`; in-memory baza ili `migration-test.db`.
- `created_at` = `System.currentTimeMillis()` pri kreiranju; izmjena ga ne mijenja. `page` 0 = nije unesena.
- Spisak: `created_at DESC, id DESC`.
- Prije `connectedDebugAndroidTest` podsjetiti korisnika na backup (zaštita u `gradle.properties` postoji).

## Fokus pregleda (ono što bi korisnika najviše pogodilo)

1. Nadogradnja postojeće baze v5 sa knjigama → v6 bez gubitka (Zadatak 1: `migrate5To6`; ručno: instalacija preko postojeće aplikacije).
2. Brisanje knjige ostavi bilješke-siročad (Zadatak 2: `deleteBook_deletesItsNotes`).
3. `insertBook` (REPLACE) sa postojećim `id`-jem tiho obriše bilješke (Zadatak 2: `insertBookWithExistingId_...` – utvrditi i prijaviti).
4. Import duplikata zakači bilješke na postojeću knjigu (Zadatak 6: `import_duplicateBook_getsNoNotes`).
5. Tekst sa više redova, ćirilicom, navodnicima i emotikonom se pokvari kroz backup (Zadatak 6: `notesRoundTrip_keepsEveryField` koristi takav tekst).

---

### Zadatak 1: Entitet `Note`, `NoteDao`, baza v6 i migracija 5→6

**Fajlovi:**
- Create: `app/src/main/java/com/personallibrary/models/Note.java`
- Create: `app/src/main/java/com/personallibrary/database/NoteDao.java`
- Modify: `app/src/main/java/com/personallibrary/database/AppDatabase.java` (entities, version, `noteDao()`, `MIGRATION_5_6`, `build()`, javadoc istorije)
- Create (generiše Room): `app/schemas/com.personallibrary.database.AppDatabase/6.json`
- Test: `app/src/androidTest/java/com/personallibrary/database/MigrationTest.java`

**Interfejsi (koriste ih kasniji zadaci):**
- `Note` (`@Entity(tableName = "notes", foreignKeys = @ForeignKey(entity = Book.class, parentColumns = "id", childColumns = "book_id", onDelete = ForeignKey.CASCADE), indices = @Index("book_id"))`):
  `int id` (PK autoGenerate), `int bookId` (`book_id`), `@NonNull String text` (`text`), `int page` (`page`, `defaultValue = "0"`),
  `boolean quote` (`is_quote`, `defaultValue = "0"`), `long createdAt` (`created_at`); prazan konstruktor + getteri/setteri
  `getId/setId, getBookId/setBookId, getText/setText, getPage/setPage, isQuote/setQuote, getCreatedAt/setCreatedAt`.
- `NoteDao`: `@Insert long insert(Note note)`, `@Update void update(Note note)`, `@Delete void delete(Note note)`,
  `@Query("SELECT * FROM notes WHERE book_id = :bookId ORDER BY created_at DESC, id DESC") List<Note> getNotesForBook(int bookId)`.
- `AppDatabase`: `public abstract NoteDao noteDao();`, `version = 6`, `static final Migration MIGRATION_5_6`.

- [ ] **Korak 1:** U `MigrationTest` preimenovati `migrate1To5_*`…`migrate4To5_*` u `*To6_*` i `openMigrated()` da očekuje verziju **6**;
  dodati `CREATE_V5` (prepisan `createSql` iz `5.json`, sa `is_read`/`purchase_date`/`read_date` `DEFAULT 0`) i test:
  ```java
  @Test public void migrate5To6_keepsBooksAndAddsEmptyNotesTable()
  // stara baza v5 sa knjigom id=1 ("Dune", is_read=1, publisher "Ace", purchase_date=3000)
  // poslije: getBookById(1) ima ista polja; db.noteDao().getNotesForBook(1) je prazan;
  // insert Note(bookId=1, text="First", createdAt=10) → getNotesForBook(1).size() == 1
  ```
- [ ] **Korak 2:** `connectedDebugAndroidTest` → očekivano: kompajliranje pada (`Note`/`noteDao` ne postoje).
- [ ] **Korak 3:** Napraviti `Note`, `NoteDao`, izmjene u `AppDatabase`. Build generiše `6.json`;
  `MIGRATION_5_6` = `CREATE TABLE` i `CREATE INDEX` **prepisani iz `6.json`** (zamijeniti `${TABLE_NAME}` sa `notes`).
- [ ] **Korak 4:** `connectedDebugAndroidTest` → svi zeleni (uključujući 4 stara migraciona testa sada `XTo6` i genre testove).
  Provjeriti `personal_library.db` na emulatoru: broj knjiga isti kao prije.
- [ ] **Korak 5:** Stati, objasniti, čekati odobrenje. Commit: `Add notes table (database v6) with migration 5 to 6`
  (fajlovi gore + `6.json`).

### Zadatak 2: `NoteDaoTest` – upiti, CASCADE i REPLACE

**Fajlovi:**
- Create: `app/src/androidTest/java/com/personallibrary/database/NoteDaoTest.java` (in-memory, kao `BookDaoTest`)

**Interfejsi:** Koristi `NoteDao`, `BookDao` iz Zadatka 1. Ne proizvodi ništa novo.

- [ ] **Korak 1:** Napisati testove:
  - `insertThenGetNotesForBook_returnsSameFields` (text sa `\n`, page 45, quote true, createdAt 1000)
  - `getNotesForBook_newestFirst_thenHigherIdFirst` (createdAt 100, 300, 300 → redoslijed: 300 (veći id), 300, 100)
  - `getNotesForBook_returnsOnlyThatBooksNotes`
  - `update_changesTextPageAndQuote_keepsCreatedAt`
  - `delete_removesOnlyThatNote`
  - `deleteBook_deletesItsNotes` (CASCADE; bilješke druge knjige ostaju)
  - `moveBookToLibraryAndBack_keepsNotes`
  - `insertBookWithExistingId_…` – zapisati **stvarno** ponašanje (ime testa prema rezultatu, npr. `_deletesNotes` ili `_keepsNotes`)
- [ ] **Korak 2:** `connectedDebugAndroidTest` → svi zeleni osim, eventualno, REPLACE testa koji tek utvrđuje ponašanje.
- [ ] **Korak 3:** Ako REPLACE briše bilješke: **stati i prodiskutovati sa korisnikom** (opcije: pravilo u `CLAUDE.md`
  "`insertBook` samo za nove knjige" ili promjena strategije u `ABORT`/`@Upsert`). Ne mijenjati `BookDao` bez odobrenja.
- [ ] **Korak 4:** Stati, objasniti, čekati odobrenje. Commit: `Add NoteDao instrumented tests`.

### Zadatak 3: Pravila unosa `NoteInput` (TDD, unit)

**Fajlovi:**
- Create: `app/src/main/java/com/personallibrary/utils/NoteInput.java` (`final`, privatni konstruktor, bez Android zavisnosti)
- Test: `app/src/test/java/com/personallibrary/utils/NoteInputTest.java`

**Interfejsi:**
- `public static String cleanText(String raw)` → `trim`-ovan tekst, ili `null` ako je `null`/prazan/razmaci (unutrašnji `\n` ostaju).
- `public static final int PAGE_INVALID = -1;`
- `public static int parsePage(String raw)` → `0` za `null`/prazno/razmake; broj > 0 za ispravan unos (`" 45 "` → 45);
  `PAGE_INVALID` za `"0"`, `"-3"`, `"abc"`, `"12a"`, broj veći od `Integer.MAX_VALUE`.

- [ ] **Korak 1:** Testovi: `cleanText_trimsButKeepsInnerLineBreaks`, `cleanText_blankOrNull_returnsNull`,
  `parsePage_emptyMeansNotSet`, `parsePage_validNumber`, `parsePage_zeroNegativeOrText_isInvalid`, `parsePage_tooLarge_isInvalid`.
- [ ] **Korak 2:** `testDebugUnitTest` → pada (klasa ne postoji).
- [ ] **Korak 3:** Implementirati `NoteInput`.
- [ ] **Korak 4:** `testDebugUnitTest` → zeleno.
- [ ] **Korak 5:** Stati, objasniti, čekati odobrenje. Commit: `Add NoteInput rules for note text and page`.

### Zadatak 4: Repozitorij, ViewModel i sekcija "Notes" (samo prikaz)

**Fajlovi:**
- Modify: `repository/BookRepository.java` (polje `NoteDao noteDao`; metode ispod)
- Modify: `viewmodel/BookDetailViewModel.java`
- Modify: `res/layout/activity_book_detail.xml` (nova sekcija između `info_container` i `more_section`: naslov "Notes (N)", dugme "+ Add" (tonal ili text dugme), `LinearLayout` `notes_container`, tekst "No notes yet")
- Create: `res/layout/item_note.xml` (tekst; red "p. 45 · 12 Mar 2026"; citat: znak ❝ + kurziv)
- Modify: `activities/BookDetailActivity.java` (`bindNotes(List<Note>)`, inflate u `notes_container`)
- Modify: `res/values/strings.xml` (`notes_title` sa brojem, `notes_add`, `notes_empty`, `note_page` "p. %1$d", `note_meta` "%1$s · %2$s")

**Interfejsi:**
- `BookRepository`: `void getNotes(int bookId, Callback<List<Note>> cb)`, `void addNote(Note note, Callback<Long> cb)`,
  `void updateNote(Note note, Callback<Boolean> cb)`, `void deleteNote(Note note, Callback<Boolean> cb)` – sve preko `async(...)`.
- `BookDetailViewModel`: `LiveData<List<Note>> getNotes()`; `loadBook(id)` učitava i bilješke; `void saveNote(Note note)`
  (id == 0 → `addNote`, inače `updateNote`; poslije → ponovo učitati bilješke); `void deleteNote(Note note)` (poslije → ponovo učitati).
- Datum u redu: `DateFormat.getDateInstance(DateFormat.MEDIUM)` u **lokalnoj** zoni (`createdAt` je trenutak, ne ponoć UTC) –
  dodati `BookDates.formatInstant(long millis)` u `utils/BookDates.java`.

- [ ] **Korak 1:** Implementirati gore navedeno (prikaz bez dodavanja – dugme "+ Add" za sada bez akcije).
- [ ] **Korak 2:** `assembleDebug`, `testDebugUnitTest`, `connectedDebugAndroidTest` → zeleno.
- [ ] **Korak 3:** Ručno na emulatoru (korisnik): sekcija "Notes" sa "No notes yet" na knjizi iz biblioteke i iz wishliste,
  svijetla i tamna tema. Izgled reda sa bilješkom provjerava se u Zadatku 5 (bez ručnog upisa u bazu).
- [ ] **Korak 4:** Stati, objasniti, čekati odobrenje. Commit: `Show book notes on the detail screen`.

### Zadatak 5: Prozor za dodavanje, izmjenu i brisanje

**Fajlovi:**
- Create: `res/layout/sheet_note.xml` (naslov, `TextInputLayout` tekst više redova, polje "Page" (broj), `MaterialSwitch`/`SwitchMaterial` "Quote", dugmad Cancel/Save, u izmjeni i Delete)
- Create: `activities/NoteSheet.java` (ili metoda u `BookDetailActivity` – izvršilac bira; jedna odgovornost: prikaz i validacija prozora)
- Modify: `activities/BookDetailActivity.java` (+ Add → novi zapis; klik na red → izmjena)
- Modify: `res/values/strings.xml` (`note_new`, `note_edit`, `note_text_hint`, `note_page_hint`, `note_quote`, `note_error_text`, `note_error_page`, `note_delete_title`, `note_delete_message`)

**Interfejsi:** Koristi `NoteInput.cleanText/parsePage/PAGE_INVALID`, `BookDetailViewModel.saveNote/deleteNote`.

- [ ] **Korak 1:** Implementirati: Save → `cleanText` null → greška na polju teksta; `parsePage == PAGE_INVALID` → greška na polju strane;
  inače `saveNote` (novi: `bookId`, `createdAt = System.currentTimeMillis()`; izmjena: `createdAt` nepromijenjen).
  Delete → potvrda (`MaterialAlertDialogBuilder`) → `deleteNote`. Dok polje teksta nije prazno, prozor se ne zatvara
  povlačenjem ni dodirom van njega (`setCancelable(false)` dok ima teksta, ili ekvivalent).
- [ ] **Korak 2:** Build i svi testovi → zeleno.
- [ ] **Korak 3:** Ručno na emulatoru (korisnik): dodaj zapažanje bez strane, citat sa stranom, izmijeni (datum isti), obriši uz potvrdu,
  prazan tekst i strana "0"/"abc" daju grešku, povlačenje prozora sa tekstom ga ne zatvara, obriši knjigu sa bilješkama,
  premjesti wishlist ↔ biblioteka, tamna tema.
- [ ] **Korak 4:** Stati, objasniti, čekati odobrenje. Commit: `Add, edit and delete book notes`.

### Zadatak 6: Backup `version: 3` sa bilješkama

**Fajlovi:**
- Modify: `utils/BackupManager.java` (`VERSION = 3`; export niza `notes`; import u istoj transakciji, samo za novu knjigu)
- Test: `app/src/androidTest/java/com/personallibrary/utils/BackupManagerTest.java`

**Interfejsi:** JSON po knjizi: `"notes": [{"text": String, "page": int (izostaviti ako 0), "quote": boolean (izostaviti ako false), "createdAt": long}]`;
niz se izostavlja ako knjiga nema bilješki. Import: tekst kroz `NoteInput.cleanText` (null → zapis se preskače),
`page < 0` → 0, `createdAt` nedostaje → `System.currentTimeMillis()`.

- [ ] **Korak 1:** Testovi:
  - `notesRoundTrip_keepsEveryField` (tekst `"Line 1\n„Citat“ – Ђорђе ć 😀"`, page 45, quote true, createdAt 1000; druga bilješka bez strane; redoslijed isti)
  - `import_duplicateBook_getsNoNotes` (knjiga već postoji u B → B nema nijednu bilješku)
  - `import_version2BackupWithoutNotes_stillWorks` (ručni JSON `version: 2`, bez `notes`)
  - `import_version4_isRejected` (postojeći test `import_backupFromNewerAppVersion_fails` prebaciti na `version: 4`)
  - `import_blankNoteText_isSkipped`
- [ ] **Korak 2:** `connectedDebugAndroidTest` → novi testovi padaju (bilješke se ne izvoze).
- [ ] **Korak 3:** Implementirati u `writeBackup`/`readBackup`.
- [ ] **Korak 4:** Svi testovi zeleni. Ručno (korisnik): export sa bilješkama → obrisati jednu knjigu → import → knjiga i bilješke vraćene.
- [ ] **Korak 5:** Stati, objasniti, čekati odobrenje. Commit: `Include notes in backup (format version 3)`.

### Zadatak 7: Dokumentacija i push

**Fajlovi:** `CLAUDE.md` (baza v6 i tabela `notes`; Backup format `version: 3` sa `notes`; pravilo o `insertBook`/REPLACE prema Zadatku 2;
`NoteDaoTest`, `NoteInput` u sekciji Testovi; struktura paketa), `README.md` (Features: Notes; testovi), `PROJECT_PLAN.md`
(bilješke završene, kalendar sljedeći), `PROJECT_PROGRESS.md`.

- [ ] **Korak 1:** Ažurirati dokumente.
- [ ] **Korak 2:** Stati, pokazati izmjene, čekati odobrenje. Commit: `Document book notes and update project progress`.
- [ ] **Korak 3:** Predložiti `git push` (tek uz izričito odobrenje).
