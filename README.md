<p align="center">
  <img src="docs/icon/ic.jpeg" alt="Icon">
</p>

# B-72

**One app for notes, bookmarks, drawings and collections, kept privately on your Android phone.**

<p align="center">
  <img src="docs/screenshots/editor.jpg" width="23%" alt="Editor">
  <img src="docs/screenshots/canvas.jpg" width="23%" alt="Canvas">
  <img src="docs/screenshots/library.jpg" width="23%" alt="Library">
  <img src="docs/screenshots/artifacts.jpg" width="23%" alt="Artifacts">
</p>

B-72 keeps things in the shape they arrived in. A thought is a note. A recipe is a card with its photo. A film, a book or a song is a card with its cover and details. A link is a bookmark that shows what it points to. A sketch stays editable. A photo of an object becomes a sticker you can place on a board. There is no account to create, and nothing leaves the phone unless you choose to send it.

It is a native Android app built with Jetpack Compose and Material 3 Expressive: flexible type, springy shapes and motion, and colours that follow your wallpaper and the photos you save.

<!-- Screenshots: add docs/screens/home.png, docs/screens/note.png, docs/screens/canvas.png and show them here. -->

## Who it is for

Anyone who wants one calm place for what they want to remember: everyday notes and to-do lists, a journal, reading and watch lists, recipes, trip plans, receipts, sketches, or a scrapbook of things worth keeping. Separate **profiles** keep different parts of life apart, for instance personal, work and study.

## Install

1. Open the [Releases](../../releases) page and download the latest `B-72-v….apk`.
2. Open the file on the phone and, when Android asks, allow installs from your browser or file manager.
3. Requires Android 9 (API 28) or newer.

Updates install over the previous version and keep your data. Before a large update it is wise to make a backup first.

## A first look

- Tap **+** to add text, a checklist, a photo, a voice note, a drawing, a link or a card. Everything lands in the same note.
- Tap a note and start typing. There is no separate edit mode.
- Use the side rail to move between Notes, the Library, Screens, Artifacts and Canvases, and to switch profile.
- Search has its own page, with filters and recent searches.

## What it does

### Notes
- One kind of note holds text, checklists, photos, voice recordings, drawings, quotes, links and cards.
- Formatting that goes beyond bold and italic: bullet and numbered lists, quotes and pull quotes, indents, left, centre, right and justified alignment, sub- and superscript, spaced capitals, two heading sizes and a centred break. A floating toolbar sits beside the text. Undo and redo cover text, lists and formatting.
- Checklists support subtasks and drag-to-reorder, and ticked items can settle below the open ones.
- Each title is set to fill the page in a typeface personality chosen from the note itself (Google Sans Flex or Roboto Flex, using the fonts' own weight, width and contrast axes). A style can also be chosen by hand.
- A photo with one clear subject can be cut out and placed in front of the title. A recipe with such a photo gets a full-bleed header. Several photos appear in a carousel. At the end of a page, a small illustration related to the note's subject.
- Web addresses written in a note are also saved as bookmarks in the Library.
- Notes can be given a colour, starred, archived or trashed, selected several at a time, and arranged by hand.
- Related notes appear under a note, found by meaning as well as by words. Old notes resurface on quiet days.
- Search ignores accents, forgives small slips in longer words and ranks titles, then tags, then text.

### Drawing
- Draw with a finger or a stylus on a small sheet inside the Add menu, or open it full screen.
- The full-screen page has no edges: the paper runs the full width and keeps going as you pan or zoom, and the saved picture takes in everything drawn.
- Pen, marker, highlighter and eraser; six sizes; true colours that follow the paper automatically, so dark ink does not vanish on dark paper.
- Paper: theme, white, cream or dark; pattern: plain, grid, dotted or ruled.
- Draw over a photo, or trace it, with the photo's opacity adjustable.
- A drawing can be reopened and edited later. Handwriting is recognised on the device and becomes searchable text, which can also be copied.
- Share a drawing as an image. Two fingers pan and zoom; once a stylus is used, fingers only move the page, so a resting palm leaves no marks.

### Collections (the Library)
- **Films, books, songs and albums** become cards with a cover, a description and the details that matter: cast and runtime, author and publisher, track list, lyrics. Each kind has its own shelf.
- **Links** are kept as bookmarks showing the site, kind of page, title, author, date, reading time, price and description, with open, copy and share. The shelf can be filtered by site.
- **Places, trips and tickets**: trips carry a status for the day of travel, and receipts and product pages are read for their key details.

### Screens
Screenshots in one place, sorted with on-device text recognition. Keep or delete with a swipe. The text inside a screenshot is searchable without being placed on the page.

### Artifacts
- A photo with one clear subject becomes a die-cut sticker; a photo without one becomes a stamp, the whole picture cut to a shape.
- Each artifact gets a name, a colour palette and, for food and packaged products, the facts printed on the label.
- Camera or gallery. A copy can be saved to Pictures/B-72. A home-screen widget can show one artifact.

### Canvases
- A board for each tag: drag cards around, stick artifacts, stamps and text on it, and draw. Lines, circles, boxes and triangles snap into clean shapes; anything else stays as drawn.
- Stamps are printers' ornaments and symbols, set as text in the board's colours.
- Fifty steps of undo and redo. The board takes its colours from the photos on it, in light and dark mode.

### Profiles
Each profile has its own notes, tags, library, canvases, artifacts, archive and trash, with a switcher at the top of the side rail. Notes can be moved between profiles.

### Everything else
- An optional assistant that runs on the phone (Gemma 3n E2B through LiteRT-LM). It names things and answers questions about your notes.
- Backup to your own Google Drive, and import from Google Keep.
- An app lock that uses the phone's own screen lock.
- Share into B-72 from any other app.
- Home-screen widgets: what matters now, quick-add buttons, and an artifact.
- Material container transforms between tiles, pages, search and boards.
- Notes are stored in a local database on the phone, with checks that a save is complete before it replaces the old one.

## Privacy

B-72 has no account, no analytics and no server of its own. Notes, images and the assistant stay on the device. The few features that need the network (film and book lookups, lyrics, link previews, backup) are listed in [PRIVACY.md](PRIVACY.md).

## Build from source

You need JDK 17 and the Android SDK with platform 37. The CI workflow uses Gradle 9.6; locally, use your own Gradle. Fonts and models are not stored in the repository, so run `./scripts/fetch-assets.sh` first (see [CONTRIBUTING.md](CONTRIBUTING.md)).

```
gradle :app:assembleDebug
gradle :app:assembleRelease
```

The APKs land in `app/build/outputs/apk/`.

### Fonts

The CI workflow downloads the fonts into `app/src/main/res/font` before building:

| File | Font | Licence |
|---|---|---|
| `googlesansflex.ttf` | Google Sans Flex | SIL OFL 1.1 |
| `robotoflex.ttf` | Roboto Flex (optional; Google Sans Flex is used without it) | SIL OFL 1.1 |
| `instrumentserif_regular.ttf`, `instrumentserif_italic.ttf` | Instrument Serif | SIL OFL 1.1 |

To build on your own machine, download the same files from [google/fonts](https://github.com/google/fonts/tree/main/ofl) and save them under those names. Two further fonts, Playlist Script and Playlist Ornament, can be placed in `app/src/main/assets/fonts/` if you hold a licence; they are optional and ignored by git.

### Keys

Both are optional and are read from environment variables (or repository secrets in CI):

- `TMDB_KEY`: a free key from themoviedb.org, for film details.
- `SPOTIFY_CLIENT_ID`: for adding playlists and albums from Spotify.

Without them the rest of the app works as usual.

### Signing

Debug and release builds use the same sideload key in `keystore/`, so a release installs over a debug build and keeps its data. To publish somewhere that needs your own key, replace the `signingConfigs` block in `app/build.gradle.kts` and read [RELEASING.md](RELEASING.md).

## Contributing and releases

Contributions, bug reports and ideas are welcome: open an issue or a pull request. Pushing a tag that starts with `v` builds the APK and attaches it to a GitHub release; the steps are in [RELEASING.md](RELEASING.md). What changed in each version is in [CHANGELOG.md](CHANGELOG.md).

## Licence

[Apache 2.0](LICENSE). Fonts, libraries and models keep their own licences: see [THIRD_PARTY.md](THIRD_PARTY.md).
