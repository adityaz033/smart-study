# Repository & Engine API Documentation

## `AuthAndProfileRepository`
- `checkUsernameAvailable(rawUsername): Result<Boolean>` — Normalizes (`a-z0-9_`) and checks `/usernames/{username}`.
- `completeRegistration(rawUsername, displayName, mobileNumber, email, avatarBase64, privacyConsentAccepted, pinHash): Result<Unit>` — Atomic Firestore transaction claiming username, writing `user_profiles/{uid}` and `users_private/{uid}` (enforcing affirmative privacy consent).
- `syncFcmToken()` — Retrieves the current `FirebaseMessaging` token and writes it to `users_private/{uid}.fcmToken` when authenticated.
- `updateMobileNumber(newMobileNumber)` / `requestOptionalMobileOtpCheck(currentPrivate, appConfig)` — Resets verification on number edit, enforces 60s cooldown, surfaces honest provider configuration status.
- `deleteMyAccountAndData(username): Result<Unit>` — Deletes owner's Firestore `user_profiles/{uid}`, `users_private/{uid}`, and `usernames/{username}` documents and revokes Google Sign-In/Firebase session.

## `StudySyncRepository`
- `saveNote`, `deleteNote`, `saveTask`, `deleteTask`, `saveTimetableSlot`, `deleteTimetableSlot`, `saveFlashcard`, `deleteFlashcard`, `toggleFormulaBookmark` — Writes immediately to Room + `sync_queue` and flushes to `users/{uid}/...` when online.
- `pullFromCloud(uid)` / `flushSyncQueue(uid)` — Bidirectional offline-first sync.
- `clearLocalUserData(uid)` — Removes all local Room tables, DataStore preferences, and offline synced records for account deletion cleanup.

## `MessagingRepository` & `CallRepository`
- `getOrCreateDirectConversation`, `createGroupConversation`, `observeMessages(conversationId, limitCount)`, `sendMessage`, `editMessage`, `deleteMessageForEveryone`, `toggleReaction`, `markMessagesDeliveredAndSeen`, `setTypingIndicator`, `updateConversationSettings`, `blockUser`, `unblockUser`, `submitReport`.
- `startCallSession`, `acceptCall`, `updateCallStatus`, `addIceCandidate`, `observeMyCalls`, `observeCall`, `observeIceCandidates`.

## `SocialRepository` & `AdminRepository`
- `createPost`, `togglePostLike`, `toggleSavedPost`, `observeSavedPostIds`, `addComment`, `createStory`, `markStoryViewed`, `deleteStory`, `createCollection`, `togglePostInCollection`, `sendFriendRequest`, `respondFriendRequest`, `toggleCloseFriend`, `toggleFollow`, `observeFollows`, `observeAnnouncements`.
- `inspectConversationMessagesWithAudit(conversationId)` — Writes immutable `DISCLOSED_CHAT_VIEWER_ACCESS` entry to `admin_logs` before returning messages.
- `setUserAccountStatus`, `initiateAdminPasswordReset`, `updateReportStatus`, `publishAnnouncement`, `updateAppConfig`.

## `MathEngine`
- `evaluateScientific(expression, degreeMode)`, `calculatePercentage(mode, a, b)`, `evaluateAlgebra(expression, xValue, yValue)`, `solveLinearEquation(a, b, c)`, `solveQuadraticEquation(a, b, c)`, `convertUnit(category, value, fromSymbol, toSymbol)`.
