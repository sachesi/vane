# Security

Please report a vulnerability privately rather than in a public issue: through
[a private advisory](https://github.com/sachesi/vane/security/advisories/new) on GitHub,
or by mail to sachesi <xsachesi@pm.me>. Include what you found, how to reproduce it, and
which version you ran; a fix is worked out with you before anything is published.

Only the latest release gets fixes.

## What counts

Vane is an offline Android TV home launcher. It declares only `QUERY_ALL_PACKAGES` and
`ACCESS_NETWORK_STATE`, with no `INTERNET` permission, no analytics, and no background
services. The parts where a mistake matters most:

- The offline and storage boundary. Vane keeps its configuration and cached artwork in
  app-private storage with backup disabled (`android:allowBackup="false"`). Any path that
  exposes local configuration, installed package lists, or arbitrary app-private files to
  another app or over the network is a vulnerability.
- Imported configuration files. Layout backups are imported as JSON through the Storage
  Access Framework, capped at 512 KiB in `MainActivity` and bounded in
  `LauncherConfigCodec` (row counts, package counts, string lengths, and control or BiDi
  character filtering). A crafted JSON file that crashes or locks up the home launcher
  across restarts is a vulnerability.
- Imported local wallpapers. `InternalWallpaperStore` restricts wallpaper imports to
  `content://` URIs and `WallpaperBounds` validates source dimensions and pixel counts
  before decoding. A crafted image or URI that triggers an out-of-memory crash, an
  infinite loop, or a local file read outside SAF is a vulnerability.
- Third-party APK metadata and artwork. `AppDeduplicator` sanitizes and bounds app labels
  and `AppArtCache` guards drawable rendering against malformed icons and banners. A
  sideloaded package that breaks launcher startup or UI rendering is a vulnerability.

Flaws in Android TV itself, in third-party apps launched from Vane, or in debug-signed
local `benchmark` builds are outside this scope.
