# Security Rules Documentation

Firestore security rules live in `/firestore.rules`, are validated locally by `/firestore.test.js` (9/9 passing under Firebase Emulator), and are deployed to project `gen-lang-client-0579399977` via `DeployRules`.

## Key Enforcements
1. **Default Deny & Authentication Gate:** Every collection requires `request.auth != null`. Unauthenticated reads/writes are rejected.
2. **PII Separation & Device Token Isolation:** `users_private/{uid}` (which stores `email`, `mobileNumber`, `pinHash`, and `fcmToken`) is readable/writable only by `uid == request.auth.uid` or verified Admin. Sensitive fields (`mobileStatus`, `emailVerified`) cannot be self-escalated by clients (`mobileNumber` edits reset `mobileStatus` to `not_verified`).
3. **Privacy Consent Gate:** Creating `users_private/{uid}` requires `privacyConsentAccepted == true`.
4. **Atomic Username Lock & Self-Service Account Deletion:** `usernames/{username}` enforces `^[a-z0-9_]{3,24}$`, prevents arbitrary overwrites, and allows deletion only by the owning UID (`resource.data.uid == request.auth.uid`) or Admin. Similarly, owners can delete their own `user_profiles/{uid}` and `users_private/{uid}` records during self-service account deletion.
5. **Admin RBAC (`isSuperAdmin()` & `admins` collection):** Super admin requires `request.auth.token.get('email_verified', false) == true && request.auth.token.get('email', '') == 'adityagamer1007@gmail.com'`. Unverified email tokens cannot escalate privilege.
6. **Immutable Audit & Security Logs:** `admin_logs` and `security_logs` allow `create` only and explicitly deny `update` and `delete`.
7. **Participant & Audience Isolation:**
   - Conversations & messages strictly check `request.auth.uid in resource.data.participantUids` (or verified Admin for Disclosed Admin Chat Viewer).
   - Call sessions & ICE candidates restrict read/write strictly to `participantUids`.
   - Public Explore queries (`visibility == 'public'`) never expose `friends` or `close_friends` posts or `private` collections.
   - `follows/{followId}` requires `followerUid == request.auth.uid` on create/delete; `users/{uid}/saved_posts/{postId}` restricts read/write strictly to `uid == request.auth.uid`; `announcements/{announcementId}` allows authenticated read and restricts create/update/delete exclusively to verified Admins.
8. **Payload & Rate Bounds:** Enforces string/list length limits and a 60-second cooldown between OTP verification check updates (`lastOtpRequestMillis`).
