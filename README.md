# FinTrack — личные финансы

FinTrack is an Android personal finance tracker with a premium dark interface, built using Kotlin, Jetpack Compose and Material 3.

## Features

- Track income and expenses in euros.
- View balance and recent transactions.
- Review expense breakdown by category.
- Filter and delete transactions.
- Store entries locally on the device.

## Build APK

Every push to `main` starts the **Android APK** GitHub Actions workflow. You can also start it manually from **Actions → Android APK → Run workflow**.

After a successful run, download the **Android-debug-apk** artifact.

## Technology

- Kotlin 2.0.21
- Android Gradle Plugin 8.7.3
- JDK 17
- Jetpack Compose and Material 3
- Android SDK 35
- Minimum Android version: 6.0 (API 23)

## Application ID

- Namespace: `com.example.androidapp`
- Application ID: `com.example.fintrack`
- Debug application ID: `com.example.fintrack.debug`

The project includes adaptive launcher icon resources and a GitHub Actions workflow for building the debug APK.
