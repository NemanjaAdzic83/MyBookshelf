package com.personallibrary.utils;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.personallibrary.database.AppDatabase;
import com.personallibrary.models.Book;
import com.personallibrary.models.Note;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Backup export -> import, run on the device with two in-memory databases ("phone A" and "phone B")
 * and two temp cover folders in cacheDir. The app's own books and covers are never touched.
 */
@RunWith(AndroidJUnit4.class)
public class BackupManagerTest {

    private static final String WEB_COVER = "https://covers.openlibrary.org/b/id/12345-L.jpg";
    private static final byte[] COVER_BYTES = {(byte) 0xFF, (byte) 0xD8, 1, 2, 3, 4, 5, (byte) 0xFF, (byte) 0xD9};

    private Context context;
    private AppDatabase dbA;
    private AppDatabase dbB;
    private File coversA;
    private File coversB;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        dbA = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).allowMainThreadQueries().build();
        dbB = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).allowMainThreadQueries().build();
        coversA = new File(context.getCacheDir(), "backup-test-covers-a");
        coversB = new File(context.getCacheDir(), "backup-test-covers-b");
        deleteFolder(coversA);
        deleteFolder(coversB);
        assertTrue(coversA.mkdirs());
    }

    @After
    public void tearDown() {
        dbA.close();
        dbB.close();
        deleteFolder(coversA);
        deleteFolder(coversB);
    }

    // ---------- helpers ----------

    private static void deleteFolder(File dir) {
        File[] files = dir.listFiles();
        if (files != null) for (File f : files) //noinspection ResultOfMethodCallIgnored
            f.delete();
        //noinspection ResultOfMethodCallIgnored
        dir.delete();
    }

    /** Reads a whole file (java.nio.file.Files needs API 26, the app supports API 24). */
    private static byte[] readFile(File file) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    private byte[] export(AppDatabase db, File coverDir) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        BackupManager.writeBackup(db, coverDir, out);
        return out.toByteArray();
    }

    private BackupManager.Result importInto(AppDatabase db, File coverDir, byte[] zip) throws Exception {
        return BackupManager.readBackup(db, coverDir, new ByteArrayInputStream(zip));
    }

    private static Book findByTitle(AppDatabase db, String title) {
        for (Book b : db.bookDao().getAllBooks()) if (title.equals(b.getTitle())) return b;
        return null;
    }

    /** Library book with every field set and a local cover photo. */
    private void addFullLibraryBook() throws IOException {
        File cover = new File(coversA, "own-photo.jpg");
        try (FileOutputStream os = new FileOutputStream(cover)) {
            os.write(COVER_BYTES);
        }
        Book b = new Book();
        b.setTitle("Na Drini ćuprija");
        b.setAuthorFirstName("Ivo");
        b.setAuthorLastName("Andrić");
        b.setGenre("Novel");
        b.setInWishlist(false);
        b.setRead(true);
        b.setReadDate(5_000L);
        b.setPublisher("Laguna");
        b.setSeries("Sabrana djela");
        b.setPurchaseDate(3_000L);
        b.setDateAdded(1_000L);
        b.setCoverImagePath(cover.getAbsolutePath());
        dbA.bookDao().insertBook(b);
    }

    /** Wishlist book with a web cover and no genre. */
    private void addWishlistBookWithWebCover() {
        Book b = new Book();
        b.setTitle("Dune");
        b.setAuthorFirstName("Frank");
        b.setAuthorLastName("Herbert");
        b.setInWishlist(true);
        b.setDateAdded(2_000L);
        b.setCoverImagePath(WEB_COVER);
        dbA.bookDao().insertBook(b);
    }

    /** Library book with only the required fields. */
    private void addMinimalBook() {
        Book b = new Book();
        b.setTitle("Minimal");
        b.setAuthorLastName("Author");
        b.setDateAdded(4_000L);
        dbA.bookDao().insertBook(b);
    }

    // ---------- 6.4.2: round trip ----------

    @Test
    public void exportThenImport_restoresEveryField() throws Exception {
        addFullLibraryBook();
        addWishlistBookWithWebCover();
        addMinimalBook();

        byte[] zip = export(dbA, coversA);
        BackupManager.Result result = importInto(dbB, coversB, zip);

        assertTrue(result.ok);
        assertEquals(3, result.count);
        assertEquals(0, result.skipped);
        assertEquals(2, dbB.bookDao().getLibraryCount());
        assertEquals(1, dbB.bookDao().getWishlistCount());

        Book full = findByTitle(dbB, "Na Drini ćuprija");
        assertNotNull(full);
        assertEquals("Ivo", full.getAuthorFirstName());
        assertEquals("Andrić", full.getAuthorLastName());
        assertEquals("Novel", full.getGenre());
        assertFalse(full.isInWishlist());
        assertTrue(full.isRead());
        assertEquals(5_000L, full.getReadDate());
        assertEquals("Laguna", full.getPublisher());
        assertEquals("Sabrana djela", full.getSeries());
        assertEquals(3_000L, full.getPurchaseDate());
        assertEquals(1_000L, full.getDateAdded());

        Book wish = findByTitle(dbB, "Dune");
        assertNotNull(wish);
        assertTrue(wish.isInWishlist());
        assertNull(wish.getGenre());
        assertEquals(WEB_COVER, wish.getCoverImagePath());     // web cover: the link is kept

        Book minimal = findByTitle(dbB, "Minimal");
        assertNotNull(minimal);
        assertEquals("", minimal.getAuthorFirstName());
        assertNull(minimal.getCoverImagePath());
        assertNull(minimal.getPublisher());
        assertNull(minimal.getSeries());
        assertEquals(0L, minimal.getPurchaseDate());
        assertEquals(0L, minimal.getReadDate());
    }

    @Test
    public void exportThenImport_copiesLocalCoverIntoTheNewFolder() throws Exception {
        addFullLibraryBook();

        importInto(dbB, coversB, export(dbA, coversA));

        File restored = new File(findByTitle(dbB, "Na Drini ćuprija").getCoverImagePath());
        assertEquals(coversB, restored.getParentFile());                   // the new phone's folder
        assertArrayEquals(COVER_BYTES, readFile(restored));   // same picture, byte for byte
    }

    @Test
    public void export_writesBooksJsonFirstThenCovers() throws Exception {
        // the importer reads the ZIP in one forward pass, so books.json must be the first entry
        addFullLibraryBook();
        addWishlistBookWithWebCover();

        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(export(dbA, coversA)))) {
            ZipEntry first = zip.getNextEntry();
            ZipEntry second = zip.getNextEntry();
            assertEquals("books.json", first.getName());
            assertEquals("covers/0.jpg", second.getName());                  // only the local cover is packed
            assertNull(zip.getNextEntry());
        }
    }

    @Test
    public void exportThenImport_emptyLibrary_givesEmptyResult() throws Exception {
        BackupManager.Result result = importInto(dbB, coversB, export(dbA, coversA));

        assertTrue(result.ok);
        assertEquals(0, result.count);
        assertTrue(dbB.bookDao().getAllBooks().isEmpty());
    }

    // ---------- 6.4.3: import rules (hand-made backup files) ----------

    /** One book as it appears in books.json. */
    private static JSONObject entry(String title, String lastName) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("title", title);
        o.put("authorFirstName", "");
        o.put("authorLastName", lastName);
        return o;
    }

    private static String backupJson(JSONObject... books) throws JSONException {
        JSONArray array = new JSONArray();
        for (JSONObject b : books) array.put(b);
        JSONObject root = new JSONObject();
        root.put("format", "MyBookshelfBackup");
        root.put("version", 2);
        root.put("books", array);
        return root.toString();
    }

    /** A ZIP with books.json (if json != null) followed by one small picture per cover entry name. */
    private static byte[] zipOf(String json, String... coverEntries) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            if (json != null) {
                zip.putNextEntry(new ZipEntry("books.json"));
                zip.write(json.getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
            for (String name : coverEntries) {
                zip.putNextEntry(new ZipEntry(name));
                zip.write(COVER_BYTES);
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }

    private int coverFilesIn(File dir) {
        File[] files = dir.listFiles();
        return files == null ? 0 : files.length;
    }

    /** Import must fail with this message, add no book and leave no cover file behind. */
    private void assertImportFails(byte[] zip, String expectedMessage) {
        try {
            importInto(dbB, coversB, zip);
            fail("import should have failed");
        } catch (Exception e) {
            assertEquals(expectedMessage, e.getMessage());
        }
        assertTrue(dbB.bookDao().getAllBooks().isEmpty());
        assertEquals(0, coverFilesIn(coversB));
    }

    @Test
    public void import_skipsBooksThatAlreadyExist() throws Exception {
        Book existing = new Book();
        existing.setTitle("Na Drini cuprija");      // typed without diacritics: still the same book
        existing.setAuthorLastName("Andric");
        dbB.bookDao().insertBook(existing);

        BackupManager.Result result = importInto(dbB, coversB, zipOf(backupJson(
                entry("Na Drini ćuprija", "Andrić"),
                entry("Dune", "Herbert"))));

        assertEquals(1, result.count);
        assertEquals(1, result.skipped);
        assertEquals(2, dbB.bookDao().getAllBooks().size());
    }

    @Test
    public void importSameBackupTwice_secondTimeSkipsEverythingAndKeepsNoExtraCovers() throws Exception {
        addFullLibraryBook();
        addWishlistBookWithWebCover();
        byte[] zip = export(dbA, coversA);

        importInto(dbB, coversB, zip);
        BackupManager.Result second = importInto(dbB, coversB, zip);

        assertEquals(0, second.count);
        assertEquals(2, second.skipped);
        assertEquals(2, dbB.bookDao().getAllBooks().size());
        assertEquals(1, coverFilesIn(coversB));     // the second copy of the cover was deleted
    }

    @Test
    public void import_duplicateInsideTheFile_isAddedOnce() throws Exception {
        BackupManager.Result result = importInto(dbB, coversB, zipOf(backupJson(
                entry("Dune", "Herbert"),
                entry("DUNE", "herbert"))));

        assertEquals(1, result.count);
        assertEquals(1, result.skipped);
    }

    @Test
    public void import_wishlistBookMarkedRead_isNotRead() throws Exception {
        // rule: a wishlist book can never be read, even if a (hand-edited) file says so
        JSONObject wish = entry("Dune", "Herbert");
        wish.put("inWishlist", true);
        wish.put("read", true);
        wish.put("readDate", 5_000L);

        importInto(dbB, coversB, zipOf(backupJson(wish)));

        Book book = findByTitle(dbB, "Dune");
        assertTrue(book.isInWishlist());
        assertFalse(book.isRead());
        assertEquals(0L, book.getReadDate());
    }

    @Test
    public void import_bookWithoutTitleOrLastName_isSkippedAndItsCoverDeleted() throws Exception {
        JSONObject noTitle = entry("  ", "Herbert");
        noTitle.put("coverFile", "covers/0.jpg");
        JSONObject noLastName = entry("Dune", "");

        BackupManager.Result result = importInto(dbB, coversB, zipOf(
                backupJson(noTitle, noLastName, entry("Valid", "Author")), "covers/0.jpg"));

        assertEquals(1, result.count);
        assertEquals(2, result.skipped);
        assertEquals(0, coverFilesIn(coversB));
    }

    @Test
    public void import_fileWithoutBooksJson_failsAndLeavesNoFiles() throws Exception {
        // the cover is copied before the importer notices books.json is missing; it must be removed again
        assertImportFails(zipOf(null, "covers/0.jpg"), "This file is not a MyBookshelf backup");
    }

    @Test
    public void import_otherFormatOrBrokenJson_fails() throws Exception {
        JSONObject other = new JSONObject();
        other.put("format", "SomeOtherApp");
        other.put("books", new JSONArray());

        assertImportFails(zipOf(other.toString(), "covers/0.jpg"), "This file is not a MyBookshelf backup");
        assertImportFails(zipOf("{ not json", "covers/0.jpg"), "This file is not a MyBookshelf backup");
    }

    @Test
    public void import_notAZipAtAll_fails() {
        assertImportFails("just some text".getBytes(StandardCharsets.UTF_8), "This file is not a MyBookshelf backup");
    }

    @Test
    public void import_backupFromNewerAppVersion_fails() throws Exception {
        JSONObject root = new JSONObject(backupJson(entry("Dune", "Herbert")));
        root.put("version", 4);              // this app writes version 3

        assertImportFails(zipOf(root.toString(), "covers/0.jpg"),
                "This backup was made by a newer version of the app");
    }

    @Test
    public void import_storesOnlyKnownGenres() throws Exception {
        // rule: a stored genre is always one of GenreConstants.ALL_GENRES (or none)
        JSONObject blank = entry("Blank genre", "A");
        blank.put("genre", " ");
        JSONObject unknown = entry("Unknown genre", "B");
        unknown.put("genre", "Horror");
        JSONObject oldName = entry("Old Serbian name", "C");
        oldName.put("genre", "Poezija");
        JSONObject sloppy = entry("Lowercase with spaces", "D");
        sloppy.put("genre", " fantasy ");

        BackupManager.Result result = importInto(dbB, coversB, zipOf(backupJson(blank, unknown, oldName, sloppy)));

        assertEquals(4, result.count);                       // the books are imported, only bad genres are dropped
        assertNull(findByTitle(dbB, "Blank genre").getGenre());
        assertNull(findByTitle(dbB, "Unknown genre").getGenre());
        assertEquals("Poetry", findByTitle(dbB, "Old Serbian name").getGenre());
        assertEquals("Fantasy", findByTitle(dbB, "Lowercase with spaces").getGenre());
        assertEquals(Arrays.asList("Fantasy", "Poetry"), dbB.bookDao().getAllGenres());   // no blank chip
    }

    @Test
    public void import_zipSlipEntryName_staysInsideTheCoverFolder() throws Exception {
        // a malicious entry name tries to climb out of the covers folder
        String evil = "covers/../../zip-slip-test.jpg";
        JSONObject book = entry("Dune", "Herbert");
        book.put("coverFile", evil);

        importInto(dbB, coversB, zipOf(backupJson(book), evil));

        File cover = new File(findByTitle(dbB, "Dune").getCoverImagePath());
        assertEquals(coversB, cover.getParentFile());
        assertFalse(new File(coversB, "../../zip-slip-test.jpg").exists());
        assertFalse(new File(context.getFilesDir(), "zip-slip-test.jpg").exists());
    }

    // ---------- book notes (backup format version 3) ----------

    private static final String TRICKY_TEXT = "Line 1\n„Citat“ – Ђорђе ć 😀";

    private void addNote(AppDatabase db, int bookId, String text, int page, boolean quote, long createdAt) {
        Note note = new Note();
        note.setBookId(bookId);
        note.setText(text);
        note.setPage(page);
        note.setQuote(quote);
        note.setCreatedAt(createdAt);
        db.noteDao().insert(note);
    }

    private static JSONObject noteJson(String text, long createdAt) throws JSONException {
        JSONObject n = new JSONObject();
        n.put("text", text);
        n.put("createdAt", createdAt);
        return n;
    }

    private static JSONObject withNotes(JSONObject book, JSONObject... notes) throws JSONException {
        JSONArray array = new JSONArray();
        for (JSONObject n : notes) array.put(n);
        book.put("notes", array);
        return book;
    }

    @Test
    public void notesRoundTrip_keepsEveryField() throws Exception {
        addFullLibraryBook();
        int bookId = findByTitle(dbA, "Na Drini ćuprija").getId();
        addNote(dbA, bookId, TRICKY_TEXT, 45, true, 1_000L);
        addNote(dbA, bookId, "No page", 0, false, 2_000L);

        importInto(dbB, coversB, export(dbA, coversA));

        List<Note> notes = dbB.noteDao().getNotesForBook(findByTitle(dbB, "Na Drini ćuprija").getId());
        assertEquals(2, notes.size());
        Note newest = notes.get(0);                   // same order as on phone A: newest first
        assertEquals("No page", newest.getText());
        assertEquals(0, newest.getPage());
        assertFalse(newest.isQuote());
        assertEquals(2_000L, newest.getCreatedAt());
        Note quote = notes.get(1);
        assertEquals(TRICKY_TEXT, quote.getText());
        assertEquals(45, quote.getPage());
        assertTrue(quote.isQuote());
        assertEquals(1_000L, quote.getCreatedAt());
    }

    @Test
    public void export_bookWithoutNotes_hasNoNotesArray() throws Exception {
        addMinimalBook();

        byte[] zip = export(dbA, coversA);

        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            in.getNextEntry();                        // books.json is the first entry
            ByteArrayOutputStream json = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) json.write(buf, 0, n);
            JSONObject root = new JSONObject(new String(json.toByteArray(), StandardCharsets.UTF_8));
            assertEquals(3, root.getInt("version"));
            assertFalse(root.getJSONArray("books").getJSONObject(0).has("notes"));
        }
    }

    @Test
    public void import_duplicateBook_getsNoNotes() throws Exception {
        Book existing = new Book();
        existing.setTitle("Dune");
        existing.setAuthorLastName("Herbert");
        int existingId = (int) dbB.bookDao().insertBook(existing);

        BackupManager.Result result = importInto(dbB, coversB, zipOf(backupJson(
                withNotes(entry("Dune", "Herbert"), noteJson("from the backup", 1_000L)))));

        assertEquals(1, result.skipped);
        assertTrue(dbB.noteDao().getNotesForBook(existingId).isEmpty());
    }

    @Test
    public void import_version2BackupWithoutNotes_stillWorks() throws Exception {
        // backupJson() writes "version": 2 and no "notes", like backups made before notes existed
        BackupManager.Result result = importInto(dbB, coversB, zipOf(backupJson(entry("Dune", "Herbert"))));

        assertEquals(1, result.count);
        assertTrue(dbB.noteDao().getNotesForBook(findByTitle(dbB, "Dune").getId()).isEmpty());
    }

    @Test
    public void import_blankNoteText_isSkipped() throws Exception {
        JSONObject book = withNotes(entry("Dune", "Herbert"),
                noteJson("   ", 1_000L),
                noteJson("  Kept, trimmed  ", 2_000L));

        importInto(dbB, coversB, zipOf(backupJson(book)));

        List<Note> notes = dbB.noteDao().getNotesForBook(findByTitle(dbB, "Dune").getId());
        assertEquals(1, notes.size());
        assertEquals("Kept, trimmed", notes.get(0).getText());
    }

    @Test
    public void import_nullNoteText_isSkipped() throws Exception {
        // JSON null (not the word "null"); put("text", null) would remove the key instead
        JSONObject nullText = new JSONObject();
        nullText.put("text", JSONObject.NULL);
        nullText.put("createdAt", 1_000L);
        JSONObject book = withNotes(entry("Dune", "Herbert"),
                nullText,
                noteJson("Kept", 2_000L));

        importInto(dbB, coversB, zipOf(backupJson(book)));

        List<Note> notes = dbB.noteDao().getNotesForBook(findByTitle(dbB, "Dune").getId());
        assertEquals(1, notes.size());
        assertEquals("Kept", notes.get(0).getText());
    }
}
