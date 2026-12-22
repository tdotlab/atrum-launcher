# Atrum Launcher

A small, text-first Android home launcher. This is an early prototype, originally built for a Galaxy A10e; it is not a finished release.

The existing app is still called **Home preview** on the device and uses the package ID `local.a10epreview`. This repository preserves that prototype rather than renaming the installed app.

## What it does

- A black home screen with editable, reorderable favorites.
- An app list with search and alphabetical or recently-used sorting. Recents count apps opened through the launcher.
- Refreshes its app index when apps change or the launcher resumes.
- Each icon is its own favorite, also when one app has several.
- No network permission or background service is declared in the app manifest.

The initial favorite list includes Termux, Tenrex, Tailscale and Settings when available; you can change it through Edit. This is prototype behavior, not a recommendation for every phone.

## Build

The current shell build script requires a JDK, `zip`, Android SDK platform 35 and Android build-tools 35.0.0. On a Unix-like system, set `ANDROID_SDK_ROOT` to the SDK directory, then run:

```sh
./build.sh
```

The script runs the small Java `AppIndexTest`, builds and signs `build/home-preview.apk` with a local debug key, then verifies its signature. Set `A10E_DEBUG_KEYSTORE` to choose the debug keystore path; otherwise it uses `~/.cache/a10e-android-build/preview-debug.keystore`. Never commit a keystore. A build signed with a different key cannot update an existing installation signed with the original key; uninstalling the existing app can remove its preferences. Keep another launcher installed as a fallback.

`gradle -p test/screen test` runs the screens themselves on a simulated Android; it needs only a JDK 21 and Gradle. Both run on GitHub for every pull request.

The minimum Android version declared is API 24 (Android 7.0). Device compatibility beyond the original A10e testing has not been established.

## Status

An early, usable starting point—not a release or a claim of complete launcher compatibility. Favorites, sorting, search, app refresh and Home navigation were tested on the A10e during development; broader device coverage, long-term reliability and resource comparisons remain to be tested.

## License

MIT; see [LICENSE](LICENSE).
