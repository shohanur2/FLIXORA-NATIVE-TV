# FLIXORA Native TV

A new, independent Native Android TV application for Android-based Smart TVs, Android TV, and Google TV.

## Non-negotiable requirements

- Native Android with Kotlin and Jetpack Compose. No Flutter.
- One universal APK for supported Android-based TV devices.
- APK size target: 9–10 MB. This is a measured target, not a guarantee; every dependency and native ABI will be size-audited.
- Only three content sources: Sparkbox, MovieBox, and WeFeed.
- The app owns the playback UI and player experience.
- TV-first landscape UI with reliable D-pad and remote-control focus navigation.
- FLIXORA 2.0 Android Build #600 on `experiment/home-screen-ui` is a read-only reference for product behavior and visual direction.
- The Android reference repository must never be edited, committed to, or pushed to during this project.
- The previous Flutter TV repository is not a source of code, UI, assets, or architecture for this project.
- All implementation work belongs only in this repository.

## Reference

- Repository: `shohanur2/FLIXORA-2.0`
- Branch: `experiment/home-screen-ui`
- Reference build: `#600`
- Reference commit: `3ab4cc4060883893c87a7fb148a2297ffb3415ee`

## Development sequence

1. Establish and verify the Native TV build foundation.
2. Audit the three provider integrations and define clean provider interfaces.
3. Implement TV-first navigation, focus behavior, and screens based on the Android reference.
4. Implement provider-backed browsing, details, and search.
5. Integrate the app-owned player and validate remote controls.
6. Add only the required supporting features.
7. Test on Android TV / Google TV / Android-based Smart TV profiles and audit universal APK size.

## Initial baseline

This first commit establishes the Kotlin/Compose TV application shell and CI build. It does not yet claim that provider integration or playback is complete.
