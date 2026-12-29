# Glass Music

Native Android music player built with Kotlin, Jetpack Compose and AndroidX Media3.

## Build
GitHub Actions builds a debug APK on pushes to `main` and manual workflow dispatches. Download the `Glass-Music-debug` artifact from the Actions run.

## Current MVP
- Local audio library via Android MediaStore
- Search by title, artist and album
- Song / album / artist grouping
- Playback using AndroidX Media3
- Dark glass-inspired Compose interface

Target: Android 6.0+ (API 23), optimized for modest devices.
