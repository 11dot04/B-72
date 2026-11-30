# Contributing to B-72

Thank you for looking. A small change that fixes one thing is the best kind.

## Build it

```
git clone https://github.com/11dot04/B-72.git && cd B-72
./scripts/fetch-assets.sh        # the fonts and the sentence model (not stored in the repository)
gradle :app:assembleDebug        # or open the folder in Android Studio
```

You need JDK 17 and the Android SDK with platform 37. Optional keys (`TMDB_KEY`, `SPOTIFY_CLIENT_ID`) go in `local.properties` or the environment; without them those lookups are simply off.

## Where things live

- `data/` the notes, their storage (`Store`, `Repo`), backup, import, reminders and the assistant.
- `ui/` every screen. `Home.kt` is the grid, `NotePage.kt` a note, `Board.kt` a canvas, `Library.kt` the shelves.
- `ui/Theme.kt` the one place colour and dark mode are decided: use `isAppDark()` and `MaterialTheme.colorScheme`, never `isSystemInDarkTheme()` directly.

## Things that matter here

- **Never lose a note.** Saves go through `Repo.commit` and `Store.save` (ordered, atomic). Do not write `notes.json` any other way.
- **Material 3 Expressive.** Use the expressive components and `MaterialTheme.motionScheme`; colour comes from the scheme or a note's palette, not hard-coded values.
- Words shown to people are plain and short. No jargon in labels.

Open an issue first for anything bigger than a bug fix, so we agree on the direction before you spend the time.
