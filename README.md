# Zen Sudoku Daily Puzzles

Zen Sudoku Daily Puzzles is a distraction-free Android Sudoku app. It supports Classic, Killer, and Greater Than puzzle modes across seven difficulty levels.

The app includes daily challenges, step-by-step hints, custom themes, and local progress storage with Room and DataStore.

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
> Never commit `my-upload-key.jks`, `debug.keystore`, `.env`, or `local.properties`. All four are listed in `.gitignore`.

## GitHub Actions and F-Droid Notes

The workflow in `.github/workflows/release.yml` runs on tags that start with `v` (such as `v1.0`). It runs unit tests, builds the release APK, and publishes a GitHub Release.

To enable release signing in GitHub Actions, add three repository secrets: `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD`.

Official F-Droid builds apps from source instead of using pre-built APKs from GitHub Actions. Keep these points in mind when you prepare an F-Droid submission:

- `app/build.gradle.kts` applies the release signing config only when `STORE_PASSWORD` is set, so F-Droid can build without your keystore.
- `app/build.gradle.kts` sets `dependenciesInfo { includeInApk = false }` to omit encrypted dependency metadata.
- Match each Git tag (for example, `v1.0`) to `versionName` in `app/build.gradle.kts`, and add store text and screenshots under `fastlane/metadata/android/en-US/`.

## License

This project uses the GNU General Public License v3.0 or later (`GPL-3.0-or-later`). See [LICENSE](LICENSE) for the full text.
