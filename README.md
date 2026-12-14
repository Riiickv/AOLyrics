# AOLyrics

Synced lyrics on the Android lock screen. AOLyrics follows whatever music app is
playing and draws the words in time, on the locked screen or in the app.

Android 13 and newer.

## Build

    ./gradlew assembleRelease

Build types:

- `release` - notification access, follows every player.
- `share` - the same without the notification listener; finds players through
  their media sessions.
- `store` - the Play Store build. LRCLIB is its only lyrics source and it has
  no animated covers: `app/src/store` replaces the code in `app/src/full`.

`-PlrclibOnly=true` builds with LRCLIB as the only lyrics source and without
animated covers.

The store build is signed from `keystore.properties` in the project root:

    storeFile=...
    storePassword=...
    keyAlias=...
    keyPassword=...

Without that file it falls back to the local debug key.

## Third party

- Google Sans Flex, SIL Open Font License 1.1 (`app/src/main/assets/flex-OFL.txt`)
- Material shapes from AndroidX, Apache License 2.0 (`app/src/main/assets/apache-2.0.txt`)
- Kuromoji (Atilika), Apache License 2.0, with the mecab-ipadic dictionary (`app/src/main/assets/ipadic-NOTICE.txt`)
- Lyrics from LRCLIB (https://lrclib.net) and LyricsPlus

## License

All rights reserved. See [LICENSE](LICENSE).

## Privacy

See [PRIVACY.md](PRIVACY.md).
