# LorMusic 1.8.2 BETA-2

Android versionCode: **86**. Release APK, signed with the existing LorMusic certificate.

- Dedicated Liquid Glass settings section with live navigation preview and 90% default strength.
- Archive-based bottom navigation with elastic movement, optical magnification and persistent glass after release.
- Original green liquid switches, press deformation and refraction.
- Glass action/sort menus with the original opening morph and a persistent glass body.
- Fixed glass disappearing after changing its settings: aligned Compose/Kotlin/toolchain with the supplied library sample, restored native layer recording and updated capture ownership.
- Navigation captions follow the existing optional setting; active-tab captions are no longer forced.
- Restored the original music playback sliders, squiggly seek bar and wavy play/pause button.
- Preserved the startup crash fix, SoundCloud repairs and Pulse/Minimalism icons.

## Validation

`assembleRelease` and all **21 JVM unit tests** (`testDebugUnitTest` on AGP 9.3.3) passed. The new renderer was installed on the connected phone; the user manually changed the setting and confirmed that the effect now works correctly. Minimum Android SDK 26 and target SDK 35 are preserved. Build uses compile SDK 37, Compose UI 1.12.1, Kotlin 2.4.20 and Gradle 9.8.0.

Upstream attribution, original licenses and integration details are included with the sources and APK assets.
