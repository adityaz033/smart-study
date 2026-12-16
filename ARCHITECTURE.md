# System Architecture

## Architectural Pattern
Smart Study follows **MVVM + Repository** architecture with unidirectional state flow (`StateFlow` / `collectAsStateWithLifecycle`) and Jetpack Compose UI.

## Layer Breakdown
1. **UI Layer (`com.example.ui.*`):**
   - `components/PremiumComponents.kt`: Smart Study brand palette (`DeepNavyBg`, `ElectricBlue`, `BrandPurple`, `BrandGold`), `GlassCard`, `BrandLogoBadge`, `SimplifiedIconBadge`, `OfficialCreatorCreditCard`, and `CreatorCreditFooter`.
   - `auth/AuthAndLockScreens.kt`: `AuthGateScreen` (Credential Manager Google Sign-In), `CommunityRegistrationScreen` (username lock + explicit consent), `AppPinLockScreen` (Biometric + 5-attempt lockout).
   - `study/*`: `StudyDashboardScreen` (with announcement banner, Invite/About quick links), `NotesScreen`, `TasksScreen`, `CalculatorScreen` (with persisted calculation history), `FormulaBookScreen`, `TimetableScreen`, `FlashcardsScreen`, `PdfViewerScreen`.
   - `messaging/*`: `ChatListScreen`, `GroupInfoScreen`, `ChatRoomScreen` (offline notice + `"Load older messages"` pagination), `VoiceCallScreen`, `IncomingCallBanner`.
   - `social/*`: `SocialFeedScreen` (saved bookmarks + announcements), `ExploreAndCollectionsScreens` (follow/unfollow + saved bookmarks + boards), `ProfileAndSettingsScreens` (Settings -> About Smart Study, Invite Friends, Saved Bookmarks, Self-Service Account Deletion), `AboutAndInviteScreens.kt` (About App, Legal dialogs, Invite & `FileProvider` local APK sharing).
   - `admin/AdminPanelScreen.kt`: Fresh re-auth gate + Overview, Users, Disclosed Chat Viewer, Reports, Announcements, Logs, Branding & Release Config.
   - `navigation/AppNavigation.kt`: `SmartStudyMainShell` using type-safe `@Serializable` Navigation Compose graph (`AboutSmartStudyRoute`, `InviteFriendsRoute`, etc.) with 4 bottom tabs (`Study`, `Feed`, `Explore`, `Profile`) and notification deep-link routing (`pendingConversationId`).
2. **Notifications (`com.example.notifications.*`):**
   - `SmartStudyMessagingService`: `FirebaseMessagingService` handling `onNewToken` persistence (`users_private/{uid}.fcmToken`) and rendering incoming `RemoteMessage` notifications with chat deep-link `PendingIntent` extras and monochrome `ic_notification`.
3. **ViewModel Layer (`com.example.ui.viewmodel.*`):**
   - Scoped per authenticated UID via `key(uid)` and `viewModel(key = ..., factory = viewModelFactory { ... })`.
   - `AuthAndSessionViewModel`, `StudyViewModel`, `CommunityViewModel`, `VoiceCallViewModel`.
4. **Domain Layer (`com.example.domain.math.*`, `com.example.webrtc.*`):**
   - `MathEngine`: Recursive-descent scientific & algebraic expression parser, percentage calculator, linear/quadratic solver, and unit converter.
   - `VoiceCallManager`: WebRTC `PeerConnectionFactory`, audio track management, ICE candidate exchange, mute & speaker routing.
5. **Data Layer (`com.example.data.*`):**
   - **Local (`data/local/`):** Room database (`AppDatabase` v1, 8 entities, `StudyDao`), `AppPreferences` (DataStore), `CryptoKeyManager` (PBKDF2-HMAC-SHA256 PIN hashing + Android Keystore AES-GCM helper).
   - **Remote (`data/remote/`):** `AuthAndProfileRepository`, `StudySyncRepository`, `MessagingRepository`, `SocialRepository`, `CallRepository`, `AdminRepository`, `MediaCompressionHelper`, `FirestoreErrorHandler`.
   - Every Firestore repository strictly initializes via `FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))`.
