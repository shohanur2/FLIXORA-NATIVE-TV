# FLIXORA Native TV
Independent native Kotlin/Compose Android TV app.
- One universal APK for Android Smart TVs, Android TV and Google TV (ARM64 + ARM32).
- Only the existing SparkBoxCore / MovieBox source used by FLIXORA Android Build #600.
- No WeFeed and no additional providers.
- In-app playback through AndroidX Media3.
- TV-first landscape layout with D-pad focusable navigation.
- Build #600 reference repository is read-only; never edit it.
- Old Flutter TV repository is not used.
- CI builds SparkBoxCore FFI for both ARM ABIs and verifies the universal APK.
- 9–10 MB is a measured target, not a guarantee; device testing remains required.