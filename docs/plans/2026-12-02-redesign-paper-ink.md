# Redizajn "Paper & Ink" – plan implementacije

> Radimo **zadatak po zadatak**: nakon svakog zadatka stop, objašnjenje, čekam odobrenje.
> Commit samo nakon pregleda izmjena i tvog odobrenja (vidi "Commitovi" na kraju).

**Cilj:** aplikacija dobija paletu "Paper & Ink", Material 3 temu, tamnu temu i serifni font za naslove,
a Home, navigacija i detalji knjige izgledaju kao u odobrenom mockupu.

**Arhitektura:** samo UI sloj (resursi, layouti, malo Java koda u Fragmentima/Activity-jima i `PillNavigationView`).
Baza, Repository i ViewModeli se **ne diraju**. Boje su semantički tokeni u `res/values/colors.xml`,
tamne vrijednosti istih tokena u `res/values-night/colors.xml` – Android sam bira pravu verziju.

**Tehnologije:** XML layouti + ViewBinding, Material Components 1.11.0 (Material 3 je već u toj biblioteci –
**nema nove zavisnosti**), font fajl u `res/font/`.

**Mockup:** https://claude.ai/artifact/Dj6K4HStyp8yCYm9gjSv3p (paleta, Home i Detail, svijetlo + tamno)

**Grana:** `redesign-paper-ink` (iz `main`, u istom direktorijumu `D:\AndroidProjects\MyBookshelf`, bez worktree-a).

## Globalna ograničenja

- `minSdk 24`, Java 17, bez Kotlina, bez novih biblioteka.
- Tekst za korisnika samo u `res/values/strings.xml` (engleski).
- Naslovnice i dalje samo preko `CoverLoader`; `CoverDrawable` boje ostaju (već su prigušene i pašu uz paletu).
- Ekran skenera ostaje taman (`Theme.PersonalLibrary.Scanner`).
- Razmaci na 8dp mreži (8/12/16/24/32), radijus kartica 20–24dp, maks. 4 veličine teksta: **28 / 20 / 16 / 13sp**, 2 težine (regular, medium/semibold).
- Kontrast teksta min. 4.5:1. Terakota `#C4663F` na bijelom ima ~3.9:1 → **samo za ikonice i brojeve ≥ 24sp**, nikad za sitan tekst (za tekst: `on_tertiary_container`).

## Tokeni boja (izvor istine)

| Token (`@color/…`) | Svijetlo | Tamno (`values-night`) |
|---|---|---|
| `background` | `#FAF7F2` | `#15130F` |
| `surface` | `#FFFFFF` | `#1E1B17` |
| `surface_variant` | `#F1ECE4` | `#2E2A24` |
| `outline` | `#E6DFD4` | `#3A342D` |
| `text_primary` | `#1F1B16` | `#EDE6DD` |
| `text_secondary` | `#5C5349` | `#B9AFA3` |
| `primary` | `#23565F` | `#8CC5CC` |
| `on_primary` | `#FFFFFF` | `#0B3238` |
| `primary_container` | `#D4E7E8` | `#1D4A52` |
| `on_primary_container` | `#0E3138` | `#CDEBEE` |
| `tertiary` | `#C4663F` | `#F0A27F` |
| `on_tertiary` | `#FFFFFF` | `#4A1E0C` |
| `tertiary_container` | `#F6E0D5` | `#3E2318` |
| `on_tertiary_container` | `#6B2E14` | `#FFD9C8` |
| `error` | `#B3261E` | `#F2B8B5` |
| `shadow_tint` | `#295C462D` | `#66000000` |

## Na šta posebno paziti (Review Focus)

1. **Tamna tema + ikonice sa "zakucanom" bijelom bojom** (`ic_arrow_back`, `ic_edit`, `ic_more_vert`, `ic_add`) – na svijetloj pozadini postaju nevidljive. Provjera: svaki ekran u obje teme.
2. **Dugi naslovi i imena** (npr. "The Hitchhiker's Guide to the Galaxy", "Gabriel García Márquez") u karuselu i na detaljima – moraju se lijepo skratiti (`ellipsize`), ne smiju gurati dugmad.
3. **Prazna biblioteka / prazna wishlista** – prazna stanja moraju izgledati dobro i u novoj paleti.
4. **Veći font sistema (130%)** – kartica sa brojevima na Home-u ne smije se prelomiti ružno.
5. **Dijalozi i pickeri** (skeniranje, backup, `DatePicker` na detaljima) – Material 3 im mijenja izgled; svaki otvoriti bar jednom.

---

### Zadatak 5.1 – Paleta kao tokeni (aliasi za stare nazive)

**Fajlovi:** Izmjena: `app/src/main/res/values/colors.xml`

- [ ] Dodati sve tokene iz tabele (svijetle vrijednosti).
- [ ] Stare nazive **ne brisati**, nego ih preusmjeriti na nove tokene (alias: `<color name="accent">@color/primary</color>`). Mapiranje:
  `primary_dark, text_primary(stari) → text_primary`; `primary_variant, library_color → primary`;
  `primary_light, library_bg, shimmer_base, stat_chip_bg → surface_variant/primary_container`;
  `accent → primary`; `on_accent → on_primary`; `wishlist_color, wish_card_tile → tertiary`;
  `wishlist_bg, wish_card_bg → tertiary_container`; `wish_card_text → on_tertiary_container`;
  `success_color → primary`; `success_bg → primary_container`; `divider → outline`; `nav_unselected, text_hint → text_secondary`.
- [ ] Provjera: `.\gradlew.bat assembleDebug` prolazi; na emulatoru cijela aplikacija već ima nove boje (izgled još stari). Zapisati ekrane gdje nešto "štrči" – to rješavaju kasniji zadaci.

**Zašto aliasi:** jednom izmjenom cijela aplikacija prelazi na novu paletu i stalno se builda;
stare nazive gasimo postepeno (5.10), ekran po ekran.

### Zadatak 5.2 – Material 3 tema

**Fajlovi:** Izmjena: `res/values/themes.xml`, `activity_add_book.xml`, `dialog_scan_error.xml`, `dialog_scan_result.xml` (stilovi `Widget.MaterialComponents.*`)

- [ ] `Theme.PersonalLibrary` parent → `Theme.Material3.Light.NoActionBar`; mapirati uloge: `colorPrimary`, `colorOnPrimary`, `colorPrimaryContainer`, `colorOnPrimaryContainer`, `colorTertiary`, `colorOnTertiary`, `colorTertiaryContainer`, `colorOnTertiaryContainer`, `colorSurface`, `colorOnSurface` (= `text_primary`), `colorSurfaceVariant`, `colorOnSurfaceVariant` (= `text_secondary`), `colorOutline`, `colorError`, `android:colorBackground`.
- [ ] `Widget.App.Button.Outlined` parent → `Widget.Material3.Button.OutlinedButton`; `Widget.MaterialComponents.Button.TextButton` → `Widget.Material3.Button.TextButton`; `…TextInputLayout.OutlinedBox` → `Widget.Material3.TextInputLayout.OutlinedBox`.
- [ ] `Theme.PersonalLibrary.Scanner` parent → `Theme.Material3.Dark.NoActionBar`.
- [ ] Provjera: build; otvoriti svaki ekran i dijalog (skeniranje → rezultat/greška/nije nađeno, backup meni, sort meni, DatePicker "Read on"). Dugmad više nisu VELIKIM SLOVIMA.

### Zadatak 5.3 – Tipografija (serif za naslove knjiga)

**Fajlovi:** Novo: `res/font/literata_semibold.ttf`, `res/values/type.xml`. Izmjena: `item_book_grid.xml`, `item_book_list.xml`, `item_book_more.xml`, `item_book_search.xml`, `activity_book_detail.xml`, `fragment_home.xml`, `fragment_library.xml`, `fragment_wishlist.xml`

- [ ] **Odluka (tvoje odobrenje):** Literata Semibold sa Google Fonts, licenca OFL (slobodna i za komercijalno), ~300 KB u APK-u. Fajl se pakuje u aplikaciju (radi offline), bez "downloadable fonts".
- [ ] `type.xml` – četiri stila: `TextAppearance.App.Headline` (Literata, 28sp), `TextAppearance.App.Title` (Literata, 20sp), `TextAppearance.App.Body` (16sp), `TextAppearance.App.Label` (13sp, `text_secondary`). Plus `TextAppearance.App.BookTitle` (Literata, 16sp) za naslove u listama.
- [ ] Naslovi knjiga i naslovi ekrana koriste ove stilove umjesto ručnog `textSize`/`textStyle="bold"`.
- [ ] Provjera: build; naslovi knjiga serifni na Home/Library/Wishlist/Search/Detail; ćirilica i dijakritici (Č, Ć, Đ, Андрић) se ispravno prikazuju.

### Zadatak 5.4 – Tamna tema

**Fajlovi:** Novo: `res/values-night/colors.xml`, `res/values-night/themes.xml`. Izmjena: `ic_arrow_back.xml`, `ic_edit.xml`, `ic_more_vert.xml`, `ic_add.xml`, `ic_calendar.xml`, `ic_book_placeholder.xml`, `CLAUDE.md` (pravilo o temi)

- [ ] `values-night/colors.xml` – samo tokeni (kolona "Tamno"); aliasi ostaju u `values/` i automatski prate tokene.
- [x] ~~`values-night/themes.xml`~~ → urađeno jednostavnije: parent `Theme.Material3.DayNight.NoActionBar` + `@bool/light_system_bars` (`values/bools.xml` = true, `values-night/bools.xml` = false). Jedna tema, nema dupliranja.
- [x] Stari header-i sa prelivom dobili sopstvene boje `header_gradient_start/end` (tamne u obje teme, bijeli tekst ostaje čitljiv) – nestaju u 5.6–5.8.
- [x] Bijele ikonice (`ic_arrow_back`, `ic_edit`, `ic_more_vert`) ostaju bijele dok su na tamnim header-ima; tint dobijaju u 5.6–5.8 kad header postane svijetao.
- [x] Chip tekst kad je odabran → `on_primary`; oznaka "pročitano" na naslovnici → fiksni teal (stoji na slici, ne na pozadini).
- [ ] `ic_book_placeholder.xml` – indigo nijanse → `surface_variant` / `outline` / `text_secondary`.
- [ ] Provjera: `adb shell cmd uimode night yes` pa `… night no`; svaki ekran u obje teme; ikonice statusne trake vidljive (svijetle u tamnoj temi, tamne u svijetloj).

### Zadatak 5.5 – Plutajuća navigacija i FAB

**Fajlovi:** Izmjena: `drawable/bg_pill_nav.xml`, `drawable/bg_pill_nav_selected.xml`, `views/PillNavigationView.java` (`applyState`, Javadoc), `color/nav_item_color.xml`, `activity_main.xml` (FAB)

- [ ] Traka: pozadina `surface`, radijus 32dp, elevacija 8dp (meka sjenka); odabrana stavka: `primary_container` pill, ikona + tekst `on_primary_container`; ostale ikone `text_secondary`.
- [ ] FAB: `primary` pozadina, `on_primary` ikona, radijus 20dp (postojeći `ShapeAppearance.App.Fab`).
- [ ] Javadoc "yellow pill" → opis nove boje.
- [ ] Provjera: prelaz Home ↔ Library ↔ Wishlist animira pill kao prije; rotacija ekrana čuva odabranu stavku; obje teme.

### Zadatak 5.6 – Home ekran

**Fajlovi:** Izmjena: `fragment_home.xml`, `fragments/HomeFragment.java`. Novo: `layout/item_book_carousel.xml`. (Ako treba: `adapters/BookGridAdapter.java` dobija layout kroz konstruktor.)

- [ ] Header bez gradijenta: na `background`, mali natpis "Your library" (13sp) + "MyBookshelf" (Headline 28), dugme menija desno.
- [ ] Search polje: `surface`, ivica `outline`, radijus 16dp, visina 52dp; dugme za skener 40dp u `primary_container`.
- [ ] Jedna kartica napretka umjesto žute i roze: prsten (`CircularProgressIndicator`, boja `primary`, traka `surface_variant`) + tri broja Library / Read / Wishlist (28sp, labele 13sp). Broj wishliste u boji `tertiary`. ViewModel već daje sva tri broja.
- [ ] Red za wishlistu (72dp, `tertiary_container`, ikona srca u `tertiary` kvadratu, "**6 books** on your wishlist", chevron) – klik otvara Wishlist kao i sad.
- [ ] "Recently added" → horizontalni karusel (`LinearLayoutManager.HORIZONTAL`), stavka 112×168dp naslovnica + naslov u 2 reda; oznaka "pročitano" kao krug u `primary` boji.
- [ ] Nove string vrijednosti u `strings.xml` (`home_subtitle`, `stat_library`, `stat_read`, `stat_wishlist`, `home_wishlist_row` kao plural).
- [ ] Provjera: Home odgovara mockupu u obje teme; prazna biblioteka prikazuje prazno stanje; 0 knjiga → prsten 0% bez greške; font 130% ne lomi karticu; klik na knjigu, "See all", wishlist red, skener i pretraga rade kao prije.

### Zadatak 5.7 – Library i Wishlist

**Fajlovi:** Izmjena: `fragment_library.xml`, `fragment_wishlist.xml`, `view_search_bar.xml`, `item_book_list.xml`, `item_author_header.xml`, `color/chip_*_selector.xml`, `fragments/LibraryFragment.java` (boje chipova, linije 159–161)

- [ ] Ravan header na `background` (bez `bg_toolbar_gradient`), naslov Headline 28, broj knjiga kao mali `primary_container` chip.
- [ ] Search polje isto kao na Home-u (zajednički `view_search_bar.xml`).
- [ ] Chipovi: neodabran `surface` + ivica `outline`; odabran `primary_container` + `on_primary_container`. Redovi chipova se horizontalno skrolaju.
- [ ] Kartica knjige: `surface`, radijus 20dp, meka sjenka; naslov BookTitle; žanr chip `surface_variant`.
- [ ] Provjera: filteri žanr + pročitano + sortiranje rade kao prije; obje teme; prazna wishlista.

### Zadatak 5.8 – Detalji knjige

**Fajlovi:** Izmjena: `activity_book_detail.xml`, `item_info_row.xml`, `activities/BookDetailActivity.java` (`bindStatus` oko linija 120–132, `addInfoRow` pozivi 149–150), `drawable/bg_detail_bottom_bar.xml`, `bg_status_*.xml`

- [ ] Ukloniti tamnu "hero" pozadinu sa zamućenom naslovnicom (`bg_detail_hero` + `#99000000` sloj); naslovnica 152×228dp na `background`, sa jakom mekom sjenkom; gornje ikonice `colorOnSurface`.
- [ ] Naslov Headline 28 (Literata), autor 16sp `text_secondary`.
- [ ] Chipovi: žanr (`surface_variant`) + "Read" (`primary_container`, kvačica). Status chip se prikazuje **samo za wishlist** knjige ("On wishlist", `tertiary_container`); "In library" se više ne prikazuje.
- [ ] Tabela: izbaciti redove "Author" i "Genre" (već su iznad); ostaju Publisher, Series, Purchased, Read on.
- [ ] Donja traka: `surface`, gornji uglovi 24dp; filled dugme `primary` ("Mark as read"/"Mark as unread") + tonal `tertiary_container` ("Wishlist"/"Move to library"), visina 52dp, bez velikih slova.
- [ ] Provjera: knjiga iz biblioteke, knjiga iz wishliste, knjiga bez izdavača/datuma, bez naslovnice (CoverDrawable), dug naslov; mark read/unread, promjena datuma čitanja, premještanje, edit i brisanje rade kao prije.

### Zadatak 5.9 – Ostali ekrani i dijalozi

**Fajlovi:** Izmjena: `activity_add_book.xml`, `activity_search.xml`, `item_book_search.xml`, `dialog_scan_result.xml`, `dialog_scan_error.xml`, `dialog_scan_not_found.xml`, `drawable/bg_dialog_card.xml`, `custom_barcode_scanner.xml`, `activity_barcode_scanner.xml`

- [ ] Add/Edit: polja `Widget.Material3.TextInputLayout.OutlinedBox` (radijus 12dp), žanr chipovi kao u 5.7, dugme za čuvanje filled `primary`.
- [ ] Dijalozi skeniranja: kartica `surface` radijus 24dp, akcije M3 dugmad.
- [ ] Skener: laser `#8CC5CC` (tamni `primary`), maska `#99000000` umjesto indigo.
- [ ] Provjera: dodavanje ručno, skeniranje (pronađena / nije pronađena / greška mreže), izmjena knjige, pretraga – obje teme.

### Zadatak 5.10 – Čišćenje i dokumentacija

**Fajlovi:** Izmjena: `colors.xml`, `ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `CLAUDE.md`, `README.md`, `PROJECT_PROGRESS.md`; screenshotovi u `docs/screenshots/`

- [ ] Ukloniti alias boje koje se više nigdje ne koriste (provjera: `grep` po `@color/<ime>` i `R.color.<ime>` = 0 pogodaka).
- [ ] **Odluka (tvoje odobrenje, jer je brisanje):** obrisati drawable fajlove koji više nisu u upotrebi (`bg_home_header`, `bg_toolbar_gradient`, `bg_stat_chip`, `bg_wish_tile`, `bg_detail_hero`, …) – lista se pravi grep-om, prikazujem je prije brisanja.
- [ ] Ikonica aplikacije: indigo/amber → teal/papir/terakota.
- [ ] `CLAUDE.md`: Material 3, `values-night`, pravilo o status baru (tamna tema = svijetle ikonice), tokeni boja. README: novi screenshotovi (svijetli + jedan tamni).
- [ ] Provjera: build bez upozorenja o nekorištenim resursima koje smo uveli; čist klon builda.

### Zadatak 5.11 – (opciono) "Peak moment" i prazna stanja

**Fajlovi:** `BookDetailActivity.java`, `fragment_home.xml`, `fragment_wishlist.xml`, `strings.xml`

- [ ] Označavanje "pročitano": kratka animacija kvačice (scale 0.6→1.1→1, 250 ms) + Snackbar "That's N books read this year!" (broj iz postojećeg `read_date`).
- [ ] Prazna stanja: ikonica u `primary_container` krugu umjesto emoji-ja, poruka i dugme "Scan your first book" / "Add to wishlist".
- [ ] Provjera: animacija ne blokira dugme; prazna stanja u obje teme.

---

## Testiranje

Ovo su izmjene izgleda – nema logike koju unit test može provjeriti (testovi su posebna faza).
Provjera svakog zadatka: `.\gradlew.bat assembleDebug` (uz `JAVA_HOME=D:\Android Studio\jbr`) + ručna provjera
na emulatoru po listi iz zadatka, u **svijetloj i tamnoj** temi, sa `demo-backup.zip` (20 knjiga).

## Commitovi (prijedlog – svaki tek nakon tvog odobrenja)

| Commit | Zadaci | Poruka |
|---|---|---|
| 1 | 5.1 + 5.2 | `Switch to Material 3 theme with Paper & Ink color tokens` |
| 2 | 5.3 | `Add Literata serif font for book titles` |
| 3 | 5.4 | `Add dark theme` |
| 4 | 5.5 + 5.6 | `Redesign floating navigation and Home screen` |
| 5 | 5.7 | `Redesign Library and Wishlist screens` |
| 6 | 5.8 | `Redesign book detail screen` |
| 7 | 5.9 | `Restyle add/edit, search and scan dialogs` |
| 8 | 5.10 (+5.11) | `Clean up old colors and update docs for redesign` |

Merge u `main` i `git push` samo uz tvoje izričito odobrenje.
