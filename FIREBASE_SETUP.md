# Firebase Setup Guide

## Provisioned Configuration
Firebase is provisioned for this project:
- **Project ID:** `gen-lang-client-0579399977`
- **Package Name (`applicationId`):** `com.aistudio.studycircle.qwxzkm`
- **Config Files:** `/app/google-services.json` and `/app/src/main/res/values/firebase_applet_config.xml`
- **Debug Keystore SHA-1 Registered:** `BA:06:8F:32:4E:D6:54:41:04:9F:2D:B0:43:B8:70:16:4C:4D:38:2F`
- **Firestore Rules:** Deployed from `/firestore.rules` (database `ai-studio-android-studycir-e2dc7a91-a744-4c27-8341-7a3bf43ce8e5`).

## Authentication Provider
- Android **Google Sign-In via Credential Manager** (`GetSignInWithGoogleOption` + `GetGoogleIdOption`) is configured and active.
- Anonymous auth (`signInAnonymously()`) and unprovisioned email/password calls are deliberately excluded per platform security invariants.

## Firebase Cloud Messaging (FCM)
- The app includes `com.example.notifications.SmartStudyMessagingService` (`firebase-messaging`) and automatically syncs each signed-in user's FCM token to `users_private/{uid}.fcmToken`, handling foreground/background `RemoteMessage` payloads and chat deep-link notifications (`pendingConversationId`).
- Because this project runs on the **Firebase Spark free plan** without Blaze Cloud Functions, client apps cannot invoke server-side FCM HTTP v1 push dispatches directly (server credentials / service account keys are never embedded in Android APKs). In-app notification feeds update in real time via Firestore listeners, and background/killed push triggers can be enabled anytime by deploying a trusted Cloud Function on Blaze or external server using the Admin SDK to send FCM HTTP v1 pushes to `users_private/{uid}.fcmToken`.

## Initial Super Admin Provisioning & Zero-Trust RBAC
- **Designated Initial Super Admin:** `adityagamer1007@gmail.com` ONLY.
- All other authenticated Google accounts receive the default `NORMAL_USER` role.
- `/admins/{uid}` is **strictly read-only for Android clients** (`allow create, update, delete: if false;` in `firestore.rules`); no Android client can write or self-assign Admin roles.
- Server-managed custom claims (`{ role: "SUPER_ADMIN", super_admin: true }`) + `/admins/{uid}` can be provisioned anytime via the trusted backend script `/scripts/provision_super_admin.mjs` using a Firebase Admin SDK service account (`GOOGLE_APPLICATION_CREDENTIALS`), without creating duplicate accounts:
  ```bash
  export GOOGLE_APPLICATION_CREDENTIALS=/path/to/service-account.json
  node scripts/provision_super_admin.mjs
  ```
- Note: Do NOT commit or bundle any service account JSON into `/app` or the APK. Inside the Android app, `AuthAndProfileRepository.resolveUserRole(uid, forceTokenRefresh = true)` calls `user.getIdToken(forceTokenRefresh)` so newly granted custom claims take effect cleanly without requiring re-registration.

## Optional Manual Console Steps (Only If Expanding Beyond ₹0 Scope)
1. **Release Signing SHA-1 / SHA-256:** When generating a release upload keystore, add its SHA-1 and SHA-256 fingerprints in Firebase Console -> Project Settings -> Your Apps (`com.aistudio.studycircle.qwxzkm`) so Google Sign-In works on release APKs.
2. **Firebase Storage (Optional >280 KB media):** Currently photos/audio/small docs are compressed inline in Firestore to stay on ₹0 Spark tier without Storage billing. If larger files are desired, enable Firebase Storage in Firebase Console and migrate `MediaCompressionHelper` uploads.
3. **SMS / WhatsApp OTP Provider (Optional):** Mobile verification defaults to `Not Verified` (`otpProviderConfigured = false`). To send real SMS/WhatsApp OTPs, enable Firebase Phone Auth or deploy a Cloud Function webhook (requires Blaze plan for outbound 3P SMS APIs).
4. **TURN Server for Strict Symmetric NATs:** Default WebRTC uses free Google STUN (`stun:stun.l.google.com:19302`). Set a TURN URL inside Admin Panel -> Config -> WebRTC TURN URL if peers behind restrictive carrier NATs cannot connect via STUN.
5. **Optional Indexes:** Current list queries sort in memory to avoid composite index setup failures. For larger scale, add Firestore composite indexes if shifting sorts server-side.

