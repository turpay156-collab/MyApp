# FinTrack — Android personal finance app

FinTrack is a premium dark-themed Android app for tracking income, expenses and spending categories. Data is stored locally on the device.

## Build and verification

The **Android CI** workflow runs automatically for pushes and pull requests to `main`. It:

1. Sets up JDK 17, Gradle 8.9 and Android SDK 35.
2. Runs JVM unit tests.
3. Runs Android Lint and fails on lint errors.
4. Builds both Debug and Release APK variants.
5. Publishes APKs and lint reports as workflow artifacts.

Open **GitHub → Actions → Android CI** to view the result and download artifacts.

## App configuration

- Application ID / namespace: `com.fintrack.app`
- Debug application ID: `com.fintrack.app.debug`
- Minimum Android: 6.0 (API 23)
- Compile / target SDK: 35
- Kotlin: 2.0.21
- Android Gradle Plugin: 8.7.3
- Gradle: 8.9
- JDK: 17
- UI: Jetpack Compose and Material 3

## Release signing (optional)

The workflow always builds a Release APK. Without signing secrets it is an **unsigned** APK, suitable for build verification but not direct installation.

To produce a signed Release APK, add these repository Actions secrets:

- `ANDROID_KEYSTORE_BASE64` — Base64-encoded keystore file.
- `ANDROID_KEYSTORE_PASSWORD` — keystore password.
- `ANDROID_KEY_ALIAS` — key alias.
- `ANDROID_KEY_PASSWORD` — key password.

Keep the keystore and passwords private. Never commit them to the repository. With all four secrets configured, the workflow signs the Release APK automatically.

## Project structure

- `app/src/main/java/com/fintrack/app` — application source code.
- `app/src/main/res` — launcher icons and Android resources.
- `app/src/test` — local JVM unit tests.
- `.github/workflows/android.yml` — CI, checks and APK builds.
- `.github/dependabot.yml` — dependency update configuration.
