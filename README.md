# Expect/Actual Switcher

[![Download plugin](https://img.shields.io/badge/Download-plugin%20.zip-0B8A9E?style=for-the-badge)](https://github.com/zomanshivam27/expect-actual-switcher/releases/download/v1.0.0/expect-actual-switcher-1.0.0.zip)

Android Studio plugin that adds a gutter icon to top-level Kotlin Multiplatform `actual` declarations
(classes, objects, typealiases, functions, properties). Click it to jump directly to another platform's
actual.

<img src="docs/switch-popup.png" width="358" alt="Clicking the gutter icon on an iOS actual function opens a popup listing its androidMain and jvmMain actuals">

- Install: download the zip above (do not unzip it), then use *Settings > Plugins > ⚙ > Install Plugin from Disk*.
- Build: `./gradlew buildPlugin`
- Try in a sandbox IDE: `./gradlew runIde`
- Check: `./gradlew test verifyPlugin`

Building needs JDK 25 (Android Studio's bundled JBR works) and a local Android Studio 2026.2; set its
location with `-PstudioPath=...`. Expect/actual resolution uses Kotlin plugin internals, so the plugin is
limited to 262.* builds. Rerun the checks before raising `untilBuild` in `build.gradle.kts`.
