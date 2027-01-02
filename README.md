# ArchiveTune-EXTra (Extended Extra Edition)

A personal fork of [ArchiveTune Extended](https://github.com/S1LOnik/ArchiveTune-Extended), made to suit my own preferences and add a few features I wanted.

**Version 16.0.7**, currently based on ArchiveTune Extended 16.7.9.

## 🤖 AI disclaimer

I made changes in this fork with help from AI. It may contain mistakes, so please use it at your own discretion.

## 📦 Package names

| Icon | Edition | Package name |
|:---:|---|---|
| <img src="app/src/main/res/drawable-nodpi/extra_fire_preview.png" width="56" alt="Fire icon"> | EXTra Moe | `moe.moji.archivetune` |
| <img src="app/src/main/res/drawable-nodpi/extra_water_preview.png" width="56" alt="Water icon"> | EXTra Nya | `nya.moji.archivetune` |

There is currently no difference in features between the two, only the package name and default icon. Pick whichever you prefer, or install both to use multiple accounts. Each keeps its own data.

## ✨ Main features in EXTra

- **Downloads:** a queue you can open from the download notification, and a list of the songs that failed, with retry.
- **Multi-select:** pick several songs in albums and playlists, or albums and songs on artist pages, then download them or add them to a playlist.
- **Local files:** browse by folder, album or artist.
- **Channel search:** find regular YouTube channels too, or paste a channel link to open its page.
- **Disable device connections:** turn off Google Cast, Android Auto, Automotive and ArchiveTune Connect. Bluetooth keeps working.
- **Stream error recovery:** when YouTube blocks a song, the app saves your account and signs you back in by itself, with no login screen.
- **History switch on Home:** an incognito button to pause listen and search history.
- **Automatic DNS switching:** tries another DNS server when one fails.
- **Settings notes:** after restoring a backup or updating, see which settings are new, moved or changed.

For the full list of inherited features, see [ArchiveTune Extended](https://github.com/S1LOnik/ArchiveTune-Extended).

## 🛠️ Minor changes and fixes

- **Playback:** changes to reduce crackling audio, fixes for crossfade and Automix repeating, cutting songs off early or sounding rough (beats are now matched without time-stretching), and for “Now Playing” showing on other songs.
- **Search:** clear matches are listed first.
- **Library:** pinned Library chip, long-press menu for recently played songs, a local files switch for My Top playlists, fewer duplicate local albums, and no automatic scan the first time you open Local files.
- **Settings:** previously search-only pages (including App icon) are now listed, search entries that led nowhere were removed, and a restart prompt appears where needed.
- **Interface:** separate app and notification icons, a reorganized About page, see-through and edge-to-edge dialogs fixed, and a cleaner look for the screens added in EXTra.
- **Maintenance:** update checks point to this repository, sign-in loop and canvas background fixes, and diagnostics in Developer settings.

## 📥 Download

Get builds from this repository’s [Releases](../../releases) page.

## 🙏 Appreciation and Thanks

This project exists because of other people’s hard work. My sincere thanks to:

- **[rukamori](https://github.com/rukamori/ArchiveTune)**, the creator of ArchiveTune, for the original app, its design and its spirit.
- **[S1LOnik](https://github.com/S1LOnik/ArchiveTune-Extended)**, for ArchiveTune Extended, which this fork is built on and which provides most of what you see here.
- **[OuterTune](https://github.com/ddinjustices/OuterTune)** and **[ViMusic](https://github.com/vfsfitvnm/ViMusic)**, for the foundations of open-source music streaming on Android.
- **[librespot-java](https://github.com/librespot-org/librespot-java)** and **[NewPipe Extractor](https://github.com/TeamNewPipe/NewPipeExtractor)**, and every other contributor and library behind the app.

This fork is unofficial and is not endorsed by the original authors. Please report problems with it here, not to them.

## ⚖️ License

Licensed under the [GNU General Public License v3.0](LICENSE), the same as the projects it is based on. Original copyright and credit notices are kept.
