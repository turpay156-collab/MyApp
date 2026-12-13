# AndroidApp — Android project starter

Modern Android starter built with Kotlin, Jetpack Compose and Material 3.

## Build APK

Every push to `main` starts GitHub Actions. You can also start a build manually from **Actions → Android APK → Run workflow**.

After a successful build, download **Android-debug-apk** from the workflow run's Artifacts section.

## Stack

- Kotlin 2.0.21
- Android Gradle Plugin 8.7.3
- Gradle 8.9
- JDK 17
- Jetpack Compose / Material 3
- Navigation Compose
- DataStore Preferences
- Android SDK 35
- Minimum Android 6.0 (API 23)

## Package identity

The starter uses `com.example.androidapp`. Change both `namespace` and `applicationId` in `app/build.gradle.kts` before publishing a distinct app.


## FinTrack

A premium dark personal finance tracker for Android. Track income and expenses, review recent transactions, and explore category spending analytics. All entries are stored locally on the device.
