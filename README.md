# Expect/Actual Switcher

Android Studio plugin that adds a gutter icon to top-level Kotlin Multiplatform `actual` declarations
(classes, objects, typealiases, functions, properties). Click it to jump directly to another platform's
actual.

- Install: *Settings > Plugins > ⚙ > Install Plugin from Disk*, then pick the zip in `build/distributions`.
- Build: `./gradlew buildPlugin`
- Try in a sandbox IDE: `./gradlew runIde`
- Check: `./gradlew test verifyPlugin`

Building needs JDK 25 (Android Studio's bundled JBR works) and a local Android Studio 2026.2; set its
location with `-PstudioPath=...`. Expect/actual resolution uses Kotlin plugin internals, so the plugin is
limited to 262.* builds. Rerun the checks before raising `untilBuild` in `build.gradle.kts`.
