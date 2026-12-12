# MyBookshelf

A personal library manager for Android. Keep track of the books you own and the ones you want to buy,
add them by scanning the barcode, and browse your collection by author or genre.

> The interface is in **English**. All user-facing text lives in `app/src/main/res/values/strings.xml`
> (plus the genre names in `GenreConstants.java`), so adding another language is a small job.

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/home_screen.png" width="250" alt="Home screen"><br>Home</td>
    <td align="center"><img src="docs/screenshots/all_books_screen.png" width="250" alt="All books screen"><br>All books</td>
    <td align="center"><img src="docs/screenshots/wishlist_screen.png" width="250" alt="Wishlist screen"><br>Wishlist</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/book_details_screen.png" width="250" alt="Book details screen"><br>Book details</td>
    <td align="center"><img src="docs/screenshots/add_book_screen.png" width="250" alt="Add book screen"><br>Add book</td>
    <td align="center"><img src="docs/screenshots/edit_book_screen.png" width="250" alt="Edit book screen"><br>Edit book</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/home_dark_screen.png" width="250" alt="Home screen, dark theme"><br>Home (dark)</td>
    <td align="center"><img src="docs/screenshots/all_books_dark_screen.png" width="250" alt="All books screen, dark theme"><br>All books (dark)</td>
    <td align="center"><img src="docs/screenshots/wishlist_dark_screen.png" width="250" alt="Wishlist screen, dark theme"><br>Wishlist (dark)</td>
  </tr>
</table>

## Design

The app uses a calm "Paper & Ink" look: warm paper background, ink-colored text, one deep teal accent for
actions and terracotta only for the wishlist. Book titles are set in the serif font
[Literata](https://fonts.google.com/specimen/Literata); everything else uses the system font.
A **dark theme** follows the system setting automatically.

All colors are defined once as semantic tokens (`primary`, `surface`, `text_secondary`…) in
`res/values/colors.xml`, with dark values of the same names in `res/values-night/colors.xml`.

## Features

- **Light and dark theme** – follows the system setting
- **Library and wishlist** – two separate lists; one tap on **Bought** moves a book from the wishlist to the library
- **Home dashboard** – reading progress ring, number of books, read and wishlist counts,
  and a carousel of recently added books
- **Calendar** – tap **Library** or **Read** on the Home card to see a month of covers by purchase or read date
  (a day with several books opens their list) and bars with the number of books per month of the year
- **Barcode / QR scanning** – scan an ISBN and the title, author, publisher and cover are filled in automatically
- **Two lookup sources** – Google Books first, Open Library as an automatic fallback (no API key required)
- **Manual entry** – for books no database knows; optional cover picked from the gallery.
  Books without a cover get a generated one with the title and author
- **Book details** – large cover, publisher, series, purchase date, read date and other books by the same author
- **Edit a book** – fix any field or change the cover from the pencil icon on the details screen
- **Notes and quotes** – write observations and quotes while reading (optional page number), newest first on the
  details screen; deleting a book deletes its notes
- **Read tracking** – mark books as read (with the date) and filter the library by read / unread
- **Search** – by title or author, ignoring diacritics (`andric` finds `Andrić`)
- **Genre filter and sorting** – group by author or sort by title, newest or oldest
  (alphabetical order is also correct for Serbian letters)
- **Duplicate check** – a book with the same title and author is not added twice (case and diacritics are ignored)
- **Backup and restore** – export the whole library with covers and notes to a ZIP file and import it on another phone.
  Import only adds books; it never deletes or overwrites existing ones
- **Offline-first** – everything is stored locally in a Room (SQLite) database;
  internet is only needed for ISBN lookup and web covers

## Tech stack

Java · AndroidX · MVVM (ViewModel + LiveData) · Room · ViewBinding · ConstraintLayout · Material 3 (Material Components) ·
Glide · OkHttp · ZXing (`zxing-android-embedded`) · JUnit 4 (unit tests)

- `minSdk 24`, `targetSdk 34`
- Package layout: `activities`, `fragments`, `adapters`, `viewmodel`, `repository`, `database`, `models`, `utils`

## Getting started

Requirements: Android Studio (Hedgehog or newer), JDK 17 or newer (bundled with Android Studio), Android SDK 34.

1. Clone the repository and open the folder in Android Studio (**File > Open**).
2. Wait for **Gradle Sync** to finish.
3. Pick a device or emulator (API 24+) and press **Run**.

Scanning needs a camera; on an emulator enable the virtual camera (Device Manager > Edit > Show Advanced Settings).

### Running tests

Unit tests run on the JVM, no device needed:

```bash
./gradlew testDebugUnitTest        # Windows: .\gradlew.bat testDebugUnitTest
```

They cover the pure logic: search normalization, duplicate detection, author name formatting,
ISBN-10 ↔ ISBN-13 conversion, ISBN extraction from scanned text, genre names, the note input rules
and grouping books by day and month for the calendar.

Instrumented tests run on a device or emulator. They check every database query (on an empty in-memory
database, including notes and their deletion together with the book), every schema migration (a database
from each older app version, v1–v5, is opened with the current
code and must keep all books) and the backup: export then import restores every book, cover and note, and broken or
foreign files are rejected without leaving anything behind. The current schema is exported to `app/schemas/`.

```bash
./gradlew connectedDebugAndroidTest   # Windows: .\gradlew.bat connectedDebugAndroidTest
```

`gradle.properties` keeps the app installed after this task; without that setting Gradle uninstalls the app
and its books are deleted. Back up your library before running tests on a device you use.

### Optional: Google Books API key

Without a key Google Books may answer with HTTP 429 (too many requests); the app then falls back to Open Library.
To use your own key, create a file named `local.properties` in the project root (it is git-ignored) and add:

```properties
GOOGLE_BOOKS_API_KEY=your_key_here
```

Restrict the key to the **Books API** in Google Cloud Console. Do not set an "Android apps" application restriction –
the app does not send the package/certificate headers that restriction requires.
See `local.properties.example`.

## Known limitations

- Book data for some regional publishers is missing in free databases; use manual entry
  (the scanner offers a web search shortcut).
- Search does not match Cyrillic and Latin spellings of the same name.
- The ISBN is not stored with the book yet, so scanning the same book twice is only caught by title and author.

## Data and covers

Book data and cover images come from [Google Books](https://books.google.com) and
[Open Library](https://openlibrary.org). The covers shown in the screenshots were loaded from Open Library;
all rights to cover artwork belong to their respective publishers and artists.

The Literata font is licensed under the [SIL Open Font License 1.1](app/src/main/assets/licenses/literata_OFL.txt).

## License

[MIT](LICENSE)
