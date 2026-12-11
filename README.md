# Vane

Vane is an offline Android TV home screen launcher written in Kotlin and Jetpack Compose
for TV. It declares only `QUERY_ALL_PACKAGES` and `ACCESS_NETWORK_STATE`, with no
`INTERNET` permission, no analytics, and no background services.

![Vane home screen](docs/screenshot.png)

## What it does

- Keep the home screen limited to pinned Favorites and custom rows, with live D-pad tile
  reordering across and within rows and Back-to-top-left focus reset.
- Browse all installed Leanback and standard launcher apps without duplicates in the All
  Apps grid, and hide apps you do not want shown.
- Long-press any app tile (or press Menu) for a side-sheet with launch, pin/unpin,
  reorder, hide, App Info, and uninstall actions.
- View the live clock, date, and network status in the top bar, switch HDMI inputs via
  `TvInputManager`, and open Android System Settings directly.
- Set a local wallpaper with an adjustable dim level, dynamic per-app ambient backdrop
  tinting, and three tile sizes.
- Export and import your layout and settings as JSON through the Storage Access Framework.
- Follow the system language, with English, Ukrainian, and Russian translations included.

## Requirements

- Android TV 8.0 (API 26) or newer.

To build from source:

- JDK 21
- Android SDK platform 37 (`platforms;android-37.0`) and Build Tools
- `just` (optional; every recipe wraps `./gradlew`, `zipalign`, and `apksigner`)

## Installing

Download `vane-<version>.apk` and `vane-<version>.apk.sha256` from the
[Releases](https://github.com/sachesi/vane/releases) page, verify the checksum, and
sideload over ADB:

```sh
sha256sum -c vane-1.0.0.apk.sha256
adb install vane-1.0.0.apk
```

To make Vane the default home launcher over ADB:

```sh
adb shell cmd package set-home-activity dev.vane.launcher/.MainActivity
```

## Building

```sh
just check            # Android Lint, debug APK, and R8 benchmark APK
just test             # JVM unit tests
just build-benchmark  # debug-signed R8 APK for local TV testing
```

`just apk-release` builds an unsigned release APK, runs 16 KB `zipalign`, signs and
verifies it with `apksigner`, copies the R8 mapping file, and writes a `.sha256` file. It
expects `ANDROID_KEYSTORE`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEYSTORE_PASSWORD` in the
environment:

```sh
ANDROID_KEYSTORE=/path/to/release.jks \
ANDROID_KEY_ALIAS=vane \
ANDROID_KEYSTORE_PASSWORD=... \
just apk-release
```

## License

GNU General Public License v3.0 or later (`GPL-3.0-or-later`). See [LICENSE](LICENSE).
