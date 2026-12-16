# Privacy Policy — Smart Study

**App:** Smart Study (`Learn • Connect • Grow`)  
**Creator:** Aditya Zingade ([@its_adi_x03](https://www.instagram.com/its_adi_x03/))

## 1. Account & Authentication Data
- Smart Study uses Google Sign-In via Android Credential Manager to authenticate your identity.
- Your public profile (`user_profiles/{uid}`) stores only your username, display name, bio, optional avatar, online presence status, and account status. Email addresses, optional mobile numbers, PIN hashes, Social Terms acceptance records, and FCM tokens are isolated inside owner/Admin-restricted private documents (`users_private/{uid}`).

## 2. Optional Mobile Number Verification
- Providing or verifying a mobile number is optional. Changing your mobile number automatically resets verification status to **Not Verified** until verified through a configured OTP provider.

## 3. Transport Encryption & Disclosed Admin Moderation Access
- All cloud traffic uses HTTPS/TLS and WebRTC voice calls use DTLS/SRTP.
- Stored messages, Memories (photos/notes), and social media in Cloud Firestore are **not** end-to-end encrypted. Authorized Admins can review reported content, stored conversations (via the **Disclosed Admin Chat Viewer**), or stored Memories (via **Disclosed Memories Safety Review**) for safety, legal, and moderation purposes, and every inspection writes an immutable entry to `admin_logs`.
- Accessing the Social Experience requires explicit, versioned acceptance (`v2026.12.1`) of these Terms & Safety disclosures.

## 4. Device Permissions & OS Capabilities
- `CAMERA`: Requested at runtime only when you choose to take a photo in Feed Posts or Memories.
- `RECORD_AUDIO`: Requested at runtime only for 1:1 WebRTC voice calls and voice note recording when triggered by you.
- `POST_NOTIFICATIONS` (Android 13+): Used for chat, call, social, and study notifications.
- `DETECT_SCREEN_CAPTURE` (Android 14+ / API 34+): Used only inside active private chats to emit a visible screenshot notice when enabled in platform configuration and when user Screen Privacy (`FLAG_SECURE`) is off. Android versions below API 34 and external cameras cannot be detected by this OS callback.
- Gallery media and PDFs are selected through zero-permission Android system pickers (`PickVisualMedia` / `OpenDocument`), without requesting broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, or `READ_MEDIA_VIDEO`).

## 5. Self-Service Account Deletion
- You may permanently delete your Smart Study account profile, private record, username claim, and offline synced local study cache at any time from **Settings -> Delete Account & Data**.
