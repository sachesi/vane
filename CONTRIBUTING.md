# Contributing

Bugs and ideas go to the [issue tracker](https://github.com/sachesi/vane/issues); security
problems do not, see [SECURITY.md](SECURITY.md).

Before a change goes in:

- `just check` and `just test` pass. Kotlin compiles with `-Werror`, Android Lint aborts
  on errors, and JVM unit tests cover domain and configuration logic.
- Commit messages follow [Conventional Commits](https://www.conventionalcommits.org/):
  `feat:`, `fix:`, `perf:`, `build:`, `docs:`, and so on, with an imperative subject
  stating what changed.
- Every visible string lives in XML string resources across `values`, `values-uk`, and
  `values-ru`, with no hardcoded UI copy.
- Keep the launcher offline and dependency-light: no `INTERNET` permission, no background
  services, and no third-party DI or image-loading libraries.

## Where things are

    app/src/main/java/dev/vane/launcher/
      model/    immutable data classes for apps, rows, config, and system status
      domain/   pure Kotlin logic: app deduplication, config codec and mutations,
                ambient color extraction, and wallpaper bounds validation
      data/     PackageManager catalog, memory and disk LRU artwork cache, atomic JSON
                config repository, wallpaper store, and clock/network/HDMI status
      di/       manual application container
      ui/       Compose for TV screens (home, allapps, settings, dialogs, components,
                theme) and LauncherViewModel
    app/src/main/res/
      drawable/ local vector icons
      values/   English strings (with values-uk and values-ru translations)
    app/src/test/
      JVM unit tests for domain logic and ViewModel mutations
    justfile    build, lint, test, ADB install, and release signing tasks

## Local builds and testing

Run checks and unit tests with `just` (or `./gradlew` directly):

    just check            # Android Lint plus debug and benchmark APKs
    just test             # JVM unit tests
    just build-debug      # debug APK
    just build-benchmark  # debug-signed R8 APK for profiling on hardware
    just install          # install an already-built APK over ADB

For local hardware testing, prefer `just build-benchmark` over debug builds because
Compose performance differs significantly before R8 optimization.
