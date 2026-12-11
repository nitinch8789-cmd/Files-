# CYBER TV — Android TV File Manager

Premium dark glass-inspired file manager for Android TV, built with Kotlin and AndroidX DocumentFile.

## Features
- Android TV landscape interface with D-pad focus states.
- User-authorized internal/shared storage and USB folder access through Storage Access Framework.
- Browse folders and files; filter by folders, images, videos, audio and documents.
- Open files using installed Android apps.
- Copy, move, rename, delete and view item details.
- Folder-level file count and visible file-size summary.
- No broad all-files storage permission required.

## Build
Requirements: JDK 17, Android SDK platform 35, Gradle 8.7.

```bash
gradle --no-daemon assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## GitHub Actions
A workflow is included at `.github/workflows/android.yml`. Every push to main/master and manual workflow dispatch builds a debug APK and uploads it as the `CYBER-TV-debug-apk` artifact. Open the repository Actions tab, select the successful run, and download its artifact.

## Notes
- Storage access is granted by the user through Android's folder picker; the app does not silently scan private app data.
- Copy/move operations depend on the capabilities of the selected document provider. Moving is implemented as copy followed by delete.
- This source has not yet been verified on a physical Android TV device. Check the Actions build result before installing.
