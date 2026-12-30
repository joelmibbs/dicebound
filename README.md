# Dicebound

A small kingdom-building dice strategy game for Android.

## Features

- Assign five rolled villagers to buildings each season
- Balance food, timber, and coins to survive winter
- Build up to two granaries to lower winter upkeep
- Send high dice to the Town Hall to earn renown
- Spend coins to buy extra rerolls
- Choose relics that change how buildings work
- Survive five seasons and reach 12 renown
- Portrait-first Jetpack Compose UI

## Build

Android Studio is not required. You need JDK 17 and the Android SDK command-line
tools. Set `ANDROID_HOME` to your SDK directory (or configure the SDK through
`local.properties`), then install the project SDK packages and accept the
licenses:

```bash
sdkmanager --install "platforms;android-35" "build-tools;35.0.0"
sdkmanager --licenses
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The
GitHub Actions workflow also builds this APK on pushes, pull requests, and
manual runs, and uploads it as an artifact.
