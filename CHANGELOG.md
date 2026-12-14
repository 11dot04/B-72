# Changelog

The newest version is on top. The release workflow uses the section for the tag being released as the release notes.

## 1.0.0

**Canvas**
- An Arrange button at the top right of a canvas: out of it, a pan that starts on a stamp or a line of text moves the canvas, not the item (tap an item to move it); in it, every item can be dragged and shows its outline. Plain text now takes only the room its words do.
- Updates: the side menu has Check for updates. It reads the newest release on GitHub, downloads its APK, checks that Android will accept it as an update of the installed app (same key, newer version) and hands it to the system installer. The app also looks once a day on its own, which can be turned off in that sheet; the menu then says when an update is waiting.
- A canvas can be sent as a picture: More, then Share as image sends what the canvas shows, without the buttons.
- The text dialog starts with the font, Instrument Serif or Modak, shows the result as you type, and offers Modak's six looks only when Modak is chosen.
- Turning the phone no longer restarts the app. On a wide screen (landscape, a tablet) the notes grid fills with as many columns as fit, and the search bar and the canvas tools keep a sensible width.
- The ghost of a note's page that sometimes flickered when swiping the Library shelf, or turning the canvas wheel, right after closing one is gone.

**Release**
- Release builds are shrunk with R8 and their resources trimmed, so the APK is smaller; each release carries its mapping file for reading crash reports.

**Library and sharing**
- Books stand on the shelf as their covers, with a hinge, a block of pages and a shadow on the ledge; the book in the middle comes forward. Films are posters with a ticket stub (runtime and rating) that drops in beneath the one in front. Both now scroll and snap like the song and recipe shelves, and the old spine, fan and cube views are gone.
- Share as image has more looks: Poster, Paper, Object, Panel and Ticket join the reeded and frosted glass, and Auto picks glass only for colourful, soft artwork.

**Drawing and storage**
- Drawings can be reopened and edited: the strokes, paper, pattern and photo are saved with the picture. Draw over a photo, or trace it with the photo's opacity lowered.
- The full-screen drawing page has endless paper across the full width that grows as you pan or draw past the edge; pens (pen, marker, highlighter, eraser), six sizes, paper colours, patterns, copy text from handwriting, share as image. Its menu sections fold away.
- The pen follows pressure on a stylus and speed on a finger (faster is finer), with finer starts and ends; it can be turned off in the menu. The marker is solid with a flat tip and the highlighter see-through, so the three no longer look alike. Drawings saved before this still open unchanged.
- Notes are stored in a local SQLite database, imported safely from the previous files and verified before use.
- Navigation uses Navigation 3. A small illustration related to the note's subject sits at the end of a note.

**Safer**
- One repository for the whole process, so a rotation, theme change or lock can no longer cancel a save or drop what is in memory; saves are written in the order they were made, fsynced, and swapped in atomically.
- The app lock now holds after the system restarts the app, and unlocking returns you to the note you were in.
- Backups carry everything: archive, trash, stickers and canvas placements as well as the notes. Restoring merges all of it.
- Android's cloud backup no longer copies notes, photos, the assistant key or Spotify tokens.
- Reminders arrive on the minute when Alarms & reminders is allowed (asked once), and have a proper notification icon.
- A checklist item that begins with "x " no longer reads as ticked.
- Release builds can use a private signing key (see RELEASING.md).

**Nicer**
- Choose a colour for any note; select several notes with a long press to star, colour, archive or trash them together; drag a tile to arrange your own order ("My order" in Sort).
- Appearance settings: System, Light or Dark, and a switch for wallpaper colours.
- A canvas is now one palette: its dominant hue, as tonal containers, instead of a colour per photo.
- The Library tab row scrolls and keeps the chosen shelf in view; fixed the clipped "Links" tab.
- Ideas now read the note's own words and tags, and appear below them; previews show `[[links]]` as titles; one count of notes; settings title clear of the back button; dark launch no longer flashes white.

**Canvas, transitions and shelves**
- A page that opens from a list (a screenshot's page, for one) now covers the list's title, tabs and search instead of letting them ride over it.
- Cards on a canvas grow into their note and shrink back into the card, like a home tile.
- Canvas: the name keeps its capital and shrinks to fit; undo and redo appear only when there is something to undo; all five tools fit in view, no sideways scroll; the roles of a canvas's palette now sit a few degrees apart instead of a different colour (a brown board no longer gets a green toolbar).
- Canvas hub and Library: the page takes on the colour of the canvas, poster, cover or sleeve in the middle; the hub's top fade no longer lets names ghost through the title.
- Lyrics card: the artist has a line of its own, so long names wrap.
- Add sheet: "Clipboard" pastes a copied image into the note.

**Checklists and Keep import**
- Ticked items settle below the open ones (a setting, on by default, under Checklists); the empty "List item" row stays last among the open ones.
- Open items have a handle: drag to reorder. A task carries its subtasks; a subtask can land between any two rows.
- Note and checklist cards on a canvas have a serif title over the sans body.
- Importing from Keep keeps note colours (mapped to the nearest of the ten swatches) and files archived notes in the archive instead of the main list.

**Editor and transitions**
- The note editor now uses Compose's state-based text field, so a keyboard (Gboard's clipboard, stickers, GIFs) can send a picture straight into a note; it arrives as a photo. Formatting, lists, numbering and the @ helpers run the same rules as before.
- Lists and the canvas now blur progressively toward the top edge (the mirror of the bottom), and the canvas puts a soft wash of its ground colour under the title, so cards sliding up beneath it do not clash with it.
- A page settling back into a list is now clipped to the list's top edge, easing in as it shrinks, so it slips under the title and tabs of Artifacts and Screens like a scrolling item instead of riding over them.
- Settling back is quicker (a critically damped spring that is home in about a quarter of a second), so a tile is over before it can ride across the title and tabs.
- On a canvas, a card flying into its note keeps its tilt and its place in the stack: the other cards join it in the overlay in their own order, so it no longer lands on top of them and then slips behind and tilts a moment later.
- On a note page, the bottom bar is drawn above a related note settling back into the page (as the Home bar is above a tile), so the card passes under it instead of covering it.
- The Artifacts header floats with the chrome, like the Screens one; opening a related note no longer shows two toolbars at once.
- Canvas cards go back to a sans title (the serif was an experiment that crowded the preview).

**Search**
- Search ignores Latin accents (café finds cafe and the other way round), tolerates a slip in longer words (itinerery finds itinerary), and ranks what it finds: a word in the title first, then tags, then whole words in the text. Devanagari and other scripts are left as they are.

## 1.0.0

The first public release.

**Notes**
- Text, checklists, photos, voice recordings, drawings, quotes, links and cards in a single note, edited in place.
- Rich formatting in a floating vertical toolbar: bullet and numbered lists, quotes and pull quotes, block and first-line indents, alignment including justified, sub- and superscript, spaced capitals, two heading sizes, a centred break. Undo and redo for everything.
- Titles set to fill the page in Google Sans Flex or Roboto Flex through the fonts' own axes, with a style per note.
- A photo's single clear subject can pop out in front of the title; recipes with such a photo get a full-bleed header.
- Photos in a note are shown in a carousel; Related notes in another.
- Web addresses written in a note are saved as bookmarks in the Library; saved links can be added to any note.
- Search on its own page, with filters and recent searches.

**Profiles**
- Keep work and personal notes apart: each profile has its own notes, tags, library, canvases, artifacts, archive and trash, with a switcher at the top of the side rail. Notes can be moved between profiles from their menu. The notes you already have become the first profile.

**Library**
- Films, books, songs and albums as cards with covers and details; a stack of cards for films, a vinyl shelf for records.
- Links as bookmarks with site, kind of page, title, author, date, reading time, price and description.
- Places, trips (with a travel-day status), receipts and products.

**Screens and artifacts**
- Screenshots sorted with on-device text recognition, with swipe to keep or delete.
- Die-cut stickers from photos with one clear subject, stamps from the rest; names, palettes and label facts for foods and products; camera or gallery; save a copy to Pictures/B-72; a home-screen widget.

**Canvases**
- A board per tag with cards, artifacts, stamps, text and drawing. Shapes snap when they match and stay as drawn when they do not. Undo and redo, colours taken from the photos, light and dark.

**App**
- Material 3 Expressive throughout: container transforms between tiles, pages, search and boards; expanded navigation rail with a Settings page; expressive menus.
- Optional on-device assistant (Gemma 3n E2B); backup to your own Google Drive; import from Google Keep; app lock; share into the app; home-screen widgets.
- Everything is stored on the device. See PRIVACY.md.
