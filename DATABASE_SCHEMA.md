# Database Schema

Database schemas are defined in `/firebase-blueprint.json` (Cloud Firestore) and `com.example.data.local.StudyEntities` (local Room SQLite).

## Cloud Firestore Collections (Named Database: `ai-studio-android-studycir-e2dc7a91-a744-4c27-8341-7a3bf43ce8e5`)
- `usernames/{username}` — Atomic username uniqueness lock (`username`, `uid`, `createdAt`); owner may release on self-service account deletion.
- `user_profiles/{uid}` — Public-within-community profile (`userId`, `username`, `displayName`, `bio`, `avatarData`, `online`, `lastSeenMillis`, `accountStatus`). Zero PII (`email`, `mobileNumber`, `pinHash`, `fcmToken`). Owner may delete on account deletion.
- `users_private/{uid}` — Strictly private account/security/notification preferences (`email`, `emailVerified`, `mobileNumber`, `mobileStatus`, `privacyConsentAccepted`, `privacyConsentAtMillis`, `pinHash`, `biometricEnabled`, `screenPrivacyEnabled`, `notify*`, `fcmToken`, `passwordResetRequested`, `otpRequestCount`, `lastOtpRequestMillis`). Owner may delete on account deletion.
- `admins/{uid}` — Optional delegated admin role markers (alongside hard-coded verified super-admin email claim `adityagamer1007@gmail.com` in rules).
- `app_config/main` — Dynamic system & release config (`appName`, `logoEmoji`, `logoData`, `maintenanceMode`, `maintenanceMessage`, `stunUrl`, `turnUrl`, `otpProviderConfigured`, `latestVersionName`, `apkDownloadUrl`, `apkSha256`, `inviteBaseUrl`).
- `users/{uid}/notes|tasks|timetable|flashcards|saved_formulas/{id}` — Owner-scoped synced study data.
- `users/{uid}/saved_posts/{postId}` — Owner-scoped social post bookmarks (`postId`, `authorUid`, `savedAtMillis`).
- `conversations/{conversationId}` + subcollection `messages/{messageId}` — 1:1 & group chats (`participantUids`, `adminUids`, `disappearingSeconds`, `pinnedMessageId`, `typingUids`, `wallpaperTheme`; messages hold `text`, `type`, `mediaData` <= 440 KB, `reactions`, `deliveredTo`, `seenBy`, `expiresAtMillis`).
- `posts/{postId}` + subcollections `comments/{commentId}`, `likes/{uid}` — Social feed (`visibility`: `public` | `friends` | `close_friends`, `visibleToUids`).
- `stories/{storyId}` — 24h stories (`expiresAtMillis`, `visibleToUids`, `viewerUids`).
- `collections/{collectionId}` — Pinterest-style boards (`visibility`: `public` | `private`, `postIds`).
- `follows/{followId}` — Asymmetric follower graph (`{followerUid}_{targetUid}`, `followerUid`, `targetUid`, `createdAtMillis`).
- `announcements/{announcementId}` — Admin-authored community notices (`title`, `body`, `pinned`, `authorUid`, `createdAtMillis`).
- `friend_requests/{id}`, `friendships/{id}`, `user_blocks/{id}` — Social graph & close friends.
- `call_sessions/{callId}` + subcollection `candidates/{candidateId}` — WebRTC SDP & ICE signaling.
- `notifications/{id}`, `reports/{id}`, `admin_logs/{id}` (append-only), `security_logs/{id}` (append-only).

## Local Room Tables (`studycircle_local.db`)
- `local_notes`, `local_tasks`, `local_timetable`, `local_flashcards`, `local_pdfs`, `local_pdf_bookmarks`, `local_formula_bookmarks`, `sync_queue`.
