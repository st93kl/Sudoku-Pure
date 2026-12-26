# Sudoku Pure

Sudoku Pure is a clean, offline, ad-free Android Sudoku app. It supports Classic, Killer, and Greater Than puzzle modes across seven difficulty levels.

The app includes step-by-step hints, interactive solving lessons, 10 paired light and dark themes, multiple saved games, and local progress storage with Room and DataStore.

## Screenshots

| Home | Game | Learn | Statistics | Settings |
| :---: | :---: | :---: | :---: | :---: |
| ![Home](fastlane/metadata/android/en-US/images/phoneScreenshots/1.png) | ![Game](fastlane/metadata/android/en-US/images/phoneScreenshots/2.png) | ![Learn](fastlane/metadata/android/en-US/images/phoneScreenshots/3.png) | ![Statistics](fastlane/metadata/android/en-US/images/phoneScreenshots/4.png) | ![Settings](fastlane/metadata/android/en-US/images/phoneScreenshots/5.png) |

## Latest Release (`v2.1.0`)

- **Exclusive Candidate Indicator**: Optional top-right keypad badge (off by default in **Settings**) shows how many 3×3 boxes still need user-placed notes for each digit.
- **Pin + Notes Hold Action**: Hold a cell when Pin and Notes modes are active to place the pinned digit directly.
- **Separate Auto Notes & Persistent Undo/Redo**: Auto-placed notes toggle independently of user notes, removed auto-notes stay removed, and full undo/redo history persists across auto-pauses and multiple started games.
- **Responsive Landscape Layout**: Height-fitted board, 3×3 keypad, and vertical right-side toolbar.
- **Themes, Learn & Stats**: Paired light/dark theme grid (`Ink Dusk`, `Sage Dark`, `Desert Dusk`, `Midnight`, `Rosewood Dusk`), interactive Quick Check drills, and expandable per-game history in Statistics.

## Download and Install

You can download the signed APK from [GitHub Releases](https://github.com/st93kl/Sudoku-Pure/releases) or install via **Komi Store**.

1. Open the [Releases](https://github.com/st93kl/Sudoku-Pure/releases) page on your Android device.
2. Download `app-release.apk` from the latest release.
3. Open the downloaded file to install the app.

## Requirements

- Android SDK Platform 36 (`minSdk` 24, `targetSdk` 36)
- Java 11 or newer (Android Studio JBR or JDK 21)
- Gradle 9.6.0 (via the included Gradle wrapper)

## Build a Debug APK

1. Create `local.properties` in the project root with your Android SDK path:
   ```properties
   sdk.dir=C\:\\Users\\<your-user>\\AppData\\Local\\Android\\Sdk
   ```
2. If `debug.keystore` does not exist in the project root, generate one:
   ```powershell
   keytool -genkeypair -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
   ```
3. Run the debug build:
   ```powershell
   ./gradlew assembleDebug --no-daemon
   ```
4. Find the output APK at `app/build/outputs/apk/debug/app-debug.apk`.

## Build a Signed Release APK

1. If you do not have a release keystore, create `my-upload-key.jks` with alias `upload`:
   ```powershell
   keytool -genkeypair -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
2. Set your signing environment variables in PowerShell:
   ```powershell
   $env:STORE_PASSWORD = 'your_keystore_password'
   $env:KEY_PASSWORD = 'your_key_password'
   ```
3. If your keystore is outside the project folder, set `KEYSTORE_PATH`:
   ```powershell
   $env:KEYSTORE_PATH = 'C:\path\to\my-upload-key.jks'
   ```
4. Run `assembleRelease` for an APK or `bundleRelease` for an Android App Bundle:
   ```powershell
   ./gradlew assembleRelease --no-daemon
   ```
5. Find the signed APK at `app/build/outputs/apk/release/app-release.apk`.

> [!IMPORTANT]
> Never commit `my-upload-key.jks`, `debug.keystore`, `.env`, or `local.properties`. The `.gitignore` file lists all four files.

## GitHub Release Workflow

This project uses Semantic Versioning (`MAJOR.MINOR.PATCH`, for example `2.1.0`). The workflow in `.github/workflows/release.yml` runs when you push a Git tag in `vMAJOR.MINOR.PATCH` format (for example, `v2.1.0`).

Before you tag a release, update `versionCode` and `versionName` (`MAJOR.MINOR.PATCH`) in `app/build.gradle.kts`, update **Latest Release** in `README.md`, and regenerate the screenshots:

```powershell
./gradlew testDebugUnitTest --tests "com.example.ScreenshotGeneratorTest"
```

The workflow performs these steps:

1. Check out the repository and set up JDK 21 and Gradle.
2. Run the unit tests with `./gradlew testDebugUnitTest --no-daemon`.
3. Decode the `KEYSTORE_BASE64` secret into `my-upload-key.jks`.
4. Build the signed release APK with `./gradlew assembleRelease --no-daemon`.
5. Delete the temporary keystore file after the build finishes.
6. Publish a GitHub Release with `app/build/outputs/apk/release/app-release.apk` and generated release notes.

Before you trigger a release, add these repository secrets in GitHub:

- `KEYSTORE_BASE64`: Base64-encoded contents of `my-upload-key.jks`
- `STORE_PASSWORD`: Password for the release keystore
- `KEY_PASSWORD`: Password for the `upload` key alias

Match each Git tag (`vMAJOR.MINOR.PATCH`, for example `v2.1.0`) to `versionName` in `app/build.gradle.kts`.

## License

This project uses the GNU General Public License v3.0 or later (`GPL-3.0-or-later`). See [LICENSE](LICENSE) for the full text.
