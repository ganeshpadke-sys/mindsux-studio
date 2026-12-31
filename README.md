# MindSuX Studio (`com.mindsux.studio`)

Native Kotlin + Jetpack Compose + Media3 Android video editor optimized for **9:16 YouTube Shorts** and motivational video creation (including entry-level 4GB RAM devices such as Redmi 12C).

## Build Instructions

```bash
cd /home/antigravity/MindSuXStudio

# Run unit tests
./gradlew testDebugUnitTest

# Build Debug APK
./gradlew assembleDebug

# Build Signed Release APK (R8 minified & shrunk)
./gradlew assembleRelease
```

### Output APKs
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK: `app/build/outputs/apk/release/app-release.apk`

## Installation Instructions

### Via ADB (USB Debugging enabled)
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
# or for release:
adb install -r app/build/outputs/apk/release/app-release.apk
```

### Directly on Android Phone
1. Copy `app-release.apk` (or `app-debug.apk`) to your Android device.
2. Tap the APK in your File Manager and allow **Install unknown apps** if prompted.
3. Launch **MindSuX Studio** and grant Microphone / Media permissions when recording voiceovers or importing media.
