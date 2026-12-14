# AOLyrics

Synced lyrics on your lock screen while music plays. Works with most music apps, needs Android 13 or newer.

There are two versions. The Play Store one only gets lyrics from LRCLIB. The one in Releases here also uses LyricsPlus and has animated covers, and it has a different package name so you can have both installed.

To build it run ./gradlew assembleRelease. assembleGithub and bundleStore make the other two. The store bundle is signed with keystore.properties in the root folder if it's there, otherwise with the debug key.

Fonts and code from others: Google Sans Flex (OFL), Material shapes from AndroidX and Kuromoji with the IPADIC dictionary (both Apache 2.0). Their licences are in app/src/main/assets.

All rights reserved, see LICENSE. Privacy policy is in PRIVACY.md.
