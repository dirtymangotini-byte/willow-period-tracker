# F-Droid readiness

Willow is prepared for F-Droid but not submitted yet. This file lists what F-Droid needs and
where it is in the repo.

## Listing metadata (fastlane)

F-Droid reads the fastlane metadata in `fastlane/metadata/android/en-US/`:

- `title.txt` – Willow Period Tracker (22 characters).
- `short_description.txt` – one line, 80 characters or fewer.
- `full_description.txt` – 4000 characters or fewer. It states that `INTERNET` is used only by
  the in-app updater (GitHub Releases check and APK download), and that Willow has no account,
  no server, no ads, no analytics and no cloud.
- `changelogs/15.txt` – changes for versionCode 15 (version 2.0.0). Add one file per new
  versionCode.
- `images/phoneScreenshots/` – the nine screenshots from `docs/screenshots/`.

F-Droid categories for the submission form: **Sports & Health** (primary). No other category
is needed.

## Licence and source

- Licence: GNU General Public License v3.0 (GPL-3.0), file `LICENSE` at the repo root.
- Source code: <https://github.com/dirtymangotini-byte/willow-period-tracker>
- Issue tracker: <https://github.com/dirtymangotini-byte/willow-period-tracker/issues>
- The app has no ads, no tracking, no anti-features and no non-free network services.
  `INTERNET` is used only to reach GitHub Releases for the updater, which the user starts
  or which runs once a day without blocking the app.

## Build

```bash
./gradlew assembleRelease     # signed release APK, app/build/outputs/apk/release/
./gradlew testDebugUnitTest   # unit tests, including the export file samples
```

- `versionName` is `2.0.0` and `versionCode` is `15`.
- `minSdk` 26, `targetSdk` 35, `compileSdk` 36. JDK 17.
- The release build is signed with the fixed project keystore (`app/willow-debug.keystore`),
  the same key as the GitHub release APK. F-Droid signs its own builds from source with its
  key, so existing GitHub installs and F-Droid installs have different signatures and need
  one uninstall between the two. Save a backup first.
- The GitHub Actions workflow builds both the debug APK (used by the in-app updater) and the
  signed release APK (`willow-<version>.apk`) for each versioned release.

## Dependencies

All runtime dependencies are open source and F-Droid-compatible. There is no Google Play
Services, no Firebase, no crash reporter, no analytics SDK and no ads library.

- AndroidX (Apache-2.0): core-ktx, activity-compose, lifecycle, navigation-compose, Compose UI,
  Material 3, Material icons, Room, DataStore, sqlite-ktx, biometric, Health Connect client.
- SQLCipher for Android `net.zetetic:sqlcipher-android` (BSD-style, open source).
- zip4j `net.lingala.zip4j:zip4j` (Apache-2.0) – unpacks Clue ZIP exports on the phone,
  including password-protected ZIP files.

## Privacy

Local only: encrypted SQLCipher database with a random key sealed in the Android keystore,
no account, no server, no cloud, no analytics, no ads. Optional Health Connect stays on the
device. No dark theme by choice. Health Connect client talks only to the on-device Health
Connect store.
