# Listening Shelf

A free podcast player for Android 8 and newer. Follow public RSS feeds, listen offline, and read chapters and transcripts. No account required.

## Download Listening Shelf 1.3

[**Download ARM64 APK · 45.7 MiB**](https://github.com/ksisodiya90/ListeningShelf/releases/download/v1.3/ListeningShelf-ARM64.apk) · [Universal APK · 55.1 MiB](https://github.com/ksisodiya90/ListeningShelf/releases/download/v1.3/ListeningShelf-Universal.apk)

Choose ARM64 for most recent Android phones. If you’re unsure which processor your device uses, choose Universal. Open the downloaded APK on your Android device to install it. Both builds include offline English transcription.

[Release notes](https://github.com/ksisodiya90/ListeningShelf/releases/tag/v1.3) · [SHA-256 checksums](https://github.com/ksisodiya90/ListeningShelf/releases/download/v1.3/SHA256SUMS.txt) · [Android project ZIP](https://github.com/ksisodiya90/ListeningShelf/releases/download/v1.3/ListeningShelf-source.zip)

## Screenshots

<img src="docs/01-home.png" width="32%" alt="Home with current episode and downloads"> <img src="docs/03-for-you.png" width="32%" alt="For you and more to explore"> <img src="docs/05-explore.png" width="32%" alt="Starter recommendations">

<img src="docs/06-find.png" width="32%" alt="Top charts in India"> <img src="docs/04-search.png" width="32%" alt="Combined podcast search"> <img src="docs/02-player.png" width="32%" alt="Full player">

## What’s new

**Home** shows the current episode, your shows, downloads and recommendations. For you prioritizes unplayed episodes from shows you like or listened to recently, skipping saved and queued episodes. When no eligible episodes are available, Shows to try offers a short list of public feeds. Recommendations run locally.

**Discover** searches Podverse, fyyd and Apple together or separately. Tap a topic or submit a search to query all three. Paste a public HTTPS feed to preview it directly.

- Top charts uses Apple Podcasts rankings for the selected country and filters out entries without public HTTPS feeds.
- Trending shows Podverse’s past-day ranking.
- New lists recent additions to fyyd. Original publication dates may be earlier.

Offline transcription now restores the bundled speech model if a saved copy fails to load.

The app needs no directory key or paid service. Catalog availability, publisher access and external service terms can change. Check the current terms before distribution.

[Privacy policy](src/main/assets/privacy.txt) · [Third-party notices](src/main/assets/NOTICE.txt)

## Rebuild

Use JDK 17 and install Android SDK platform 36 and build tools 35.0.0. Set ANDROID_HOME. Run `sh gradlew testDebugUnitTest assembleCompact connectedCompactAndroidTest` with a connected test emulator. Compact uses local debug signing for tests only.

For release set SHELF_KEY to the path of your upload keystore, with alias upload. Set SHELF_PASSWORD in a private shell to the store and key password. Run `sh gradlew bundleRelease assembleRelease`. Without these settings release files are unsigned. Keep private keys and passwords outside the project. Retain the upload key for future updates.

The model directory contains three checksum-verified pieces of Alpha Cephei's small English US model. The build reassembles it locally. See src/main/assets/NOTICE.txt and LICENSE-Apache-2.0.txt for dependency information. The Apache license copy is for third-party components and does not assign a license to the application itself.

Review the app name, artwork, sample narration and all dependency rights before commercial distribution.
