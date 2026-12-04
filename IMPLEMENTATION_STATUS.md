# Implementation status — Crate Android

This is an incremental implementation of the supplied Poweramp-style product specification. It is **not yet a complete functional replacement**. The notes below describe code that is present; a visible menu item or roadmap entry is not counted as a completed feature.

## Implemented in this update

### Navigation and player interaction
- Reworked the primary navigation around Player, Library, Equalizer, Search and Menu, matching Poweramp's main navigation mental model more closely.
- Moved the existing converter into Menu rather than making it one of the four primary music-player destinations.
- Added a persistent mini-player on non-player destinations.
- Added artwork interactions: tap/swipe down opens Library; horizontal swipe changes tracks; long-press opens track actions; swipe up opens the lyrics availability surface.
- Added track information dialog, sleep timer that continues while navigating away from the player, visualizer visibility control, repeat/shuffle quick controls and long-press mode menus.
- Added Default, Alternative and Full cover layout preferences, dynamic artwork background and spectrum visibility preferences. These are initial layout/customisation options, not full skin parity.
- Added queue drag-to-reorder, remove controls and clear-queue action.

### Library and discovery
- Replaced the six-tab library strip with a category home page.
- Added Songs, Albums, Artists, Album artists, Genres, Composers, Years, Folders, Recently added, Recently played, Most played, Queue, Playlists and Crate categories.
- Extended MediaStore indexing to read album artist, composer and year fields where exposed by the device provider, and to resolve genre membership through Android's genre tables when available.
- Added persisted play counts, last-played timestamps and per-track like/dislike ratings, updated on media-item transitions or explicit rating actions.
- Added playlist rename and in-playlist move-up/move-down actions; playlist order remains stable rather than being alphabetically re-sorted.
- Added per-category search and separately persisted category sorting by name, artist, album, date added, duration and play count, including reverse order.
- Added a dedicated search destination across track, album, artist, album-artist, genre and composer metadata.
- Added queue drag reordering through Media3's player queue API. Duplicate queue entries are represented with distinct list keys.

## Existing foundations retained

- Jetpack Compose UI and the Crate design system.
- Media3 playback service and media-session integration.
- Local MediaStore library, embedded artwork loading and persistent queue restoration.
- User playlists with create/delete/add/remove and playback.
- Graphic EQ/DSP screen backed by Android audio effects where available.
- Converter workflow, conversion service, metadata matching, MP3 tagging and lyrics fetching.
- Playback notifications and lock-screen/media-session controls.

## Not yet implemented or not yet verified

- High-fidelity screenshot matching for all Poweramp screens, skins and screen sizes.
- Full Poweramp category playback semantics, category-next/previous controls, all repeat/shuffle modes and queue return-to-category behaviour.
- SAF folder-tree selection, persistent folder grants and true recursive folder browsing. Current folder grouping is based on MediaStore relative paths.
- M3U/M3U8 import/export, automatic playlist rules and multi-select editing.
- Full album/artist/genre/year detail pages with all related navigation and actions.
- Tag editing from the player library, rating system, artwork editing and metadata diagnostics.
- Lyrics loading/synchronisation in the player. The swipe-up surface currently communicates that lyrics are not loaded.
- Full Poweramp-level settings hierarchy, skin engine, fonts, gesture remapping, widgets and Android Auto.
- Parametric EQ, verified limiter/headroom, ReplayGain, crossfade and gapless guarantees.
- Accurate output-chain diagnostics, exclusive USB audio, verified Hi-Res, DSD or bit-perfect playback.
- Broad physical-device, Android-version, Bluetooth, headset and USB acceptance testing.

Unsupported capabilities must remain unadvertised until implemented and tested. The app must not display guessed output specifications or fake functional controls.

## Verification

- Kotlin structural static checker: run `python3 tests/kcheck.py app/src/main/java/com/musicconverter/app`.
- Java core tests: run `javac` against `app/src/main/java/com/musicconverter/app/core/*.java` and `tests/java/com/musicconverter/app/core/CoreTests.java`, then execute `com.musicconverter.app.core.CoreTests`.
- MP3 integration tests: run `bash tests/integration.sh` where FFmpeg and FFprobe are installed.
- A full Android Gradle build, APK installation and physical-device test have **not** been completed in this environment. The archive does not include a Gradle wrapper JAR and the environment has no Android SDK/Gradle installation. The static checker is not a Kotlin compiler.

## Next implementation phases

1. Complete library semantics: SAF folder tree, album/artist details, category playback context, queue return behaviour, playlists and M3U/M3U8.
2. Rebuild the Equalizer and audio settings around measured, device-supported controls and more complete visual parity.
3. Add lyrics, metadata/tag editing, ratings, artwork management and audio information.
4. Implement widgets, Android Auto, Bluetooth/headset edge cases and diagnostics, then verify on physical devices.
5. Continue screen-by-screen screenshot comparisons against public Poweramp references and the user's installed version where differences matter.
