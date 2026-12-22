# Zen Sudoku Daily Puzzles

Zen Sudoku Daily Puzzles is a distraction-free Android Sudoku app. It supports Classic, Killer, and Greater Than puzzle modes across seven difficulty levels.

The app includes daily challenges, step-by-step hints, custom themes, and local progress storage with Room and DataStore.

## Download and Install

You can download the signed APK from [GitHub Releases](https://github.com/st93kl/Sudoku-Pure/releases).

1. Open the [Releases](https://github.com/st93kl/Sudoku-Pure/releases) page on your Android device.
2. Download `app-release.apk` from the latest release.
3. Open the downloaded file to install the app.

## Requirements

- Android SDK Platform 36 (`minSdk` 24, `targetSdk` 36)
- Java 11 or newer (Android Studio JBR or JDK 21)
- Gradle 9.3.1 (via the included Gradle wrapper)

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

This project distributes releases only through GitHub Releases. The workflow in `.github/workflows/release.yml` runs when you push a Git tag that starts with `v` (for example, `v1.0`).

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

Match each Git tag (for example, `v1.0`) to `versionName` in `app/build.gradle.kts`.

## License

This project uses the GNU General Public License v3.0 or later (`GPL-3.0-or-later`). See [LICENSE](LICENSE) for the full text.
