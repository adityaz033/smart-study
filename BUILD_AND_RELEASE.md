# Build and Release Guide — Smart Study

## Debug APK (Verified Built)
- **Command:** `./gradlew :app:assembleDebug --no-daemon`
- **Output Path:** `app/build/outputs/apk/debug/app-debug.apk` (verified present: **71,583,828 bytes / ~68.3 MB**)
- **Signing:** Signed with `debug.keystore` (`BA:06:8F:32:...`), whose SHA-1 is registered in `app/google-services.json` for Google Sign-In testing.
- **Note on Size:** Includes `libjingle_peerconnection_so.so` native WebRTC binaries across ABIs (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`). Splitting ABIs or building an Android App Bundle (`.aab`) reduces per-device download size (~20–25 MB per ABI).

## Release APK / AAB Instructions
`app/build.gradle.kts` preserves the `release` `signingConfig` reading `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables (defaulting to `my-upload-key.jks`, alias `upload`). Note that Google AI Studio assists with source generation and debug builds; signed production APKs/AABs should be generated with Android Studio / local Gradle using your private upload keystore:
1. Generate a private upload keystore (keep offline and never commit to git):
   `keytool -genkey -v -keystore my-upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000`
2. Extract the release SHA-1 and SHA-256 and register both in Firebase Console -> Project Settings -> Android app `com.aistudio.studycircle.qwxzkm` (required for Credential Manager Google Sign-In in release builds).
3. Export environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and run:
   - `./gradlew :app:assembleRelease` -> `app/build/outputs/apk/release/app-release.apk`
   - `./gradlew :app:bundleRelease` -> `app/build/outputs/bundle/release/app-release.aab`

## Community Distribution & In-App Update Metadata
- Admins can configure `latestVersionName`, `apkDownloadUrl`, `apkSha256`, and `inviteBaseUrl` inside **Admin Panel -> Branding & Release**.
- Users can open **Invite & Share App** (from Dashboard, Settings, or About Smart Study) to share invite links, send via WhatsApp/Android Share Sheet, share a local APK via `FileProvider`, or inspect the official SHA-256 checksum and update instructions before sideloading an updated release APK.
