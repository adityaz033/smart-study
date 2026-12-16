# Testing Report

## Automated Checks Executed in Container

### 1. JVM Unit & Robolectric Compose UI Suite (`JAVA_TOOL_OPTIONS="-Duser.home=/home/appuser" ./gradlew :app:testDebugUnitTest :app:lintDebug --no-daemon`)
- **Result:** **68 / 68 passed (0 failed, 0 skipped)** — `:app:lintDebug` passed (`BUILD SUCCESSFUL`).
- **Suites:**
  - `TwoExperienceArchitectureTest` (18 tests, `@Config(sdk = [36])`): `NormalProfileScreen` study-only isolation, `SettingsScreen` excluding social notification toggles, `CalculatorScreen` first-time secret setup confirmation mismatch/save without auto-opening Social, per-UID dismiss preference, `NotificationsScreen` social category masking, warm light `SocialTheme` vs `SmartStudyTheme` palette distinction, `SocialFeedScreen` lock/exit + Explore/Memories quick-hubs, `SocialBottomNavigationBar` 5-tab center Camera placement (`Home | Friends | Camera | Chats | Profile`), `SocialSettingsScreen` notification & Camera preferences toggles, `ProfileAndFriendsScreen` Spark Score/Streaks/Badges, `SocialStoriesScreen`, `SocialMembersScreen` Friend Streaks, `SocialMemoriesScreen` (banner removed, Search, Favorite toggle, Trash/Undo restore), `StudyDashboardScreen` (Daily Goals & Streak, Interactive Focus Timer, Study Plan, Subject Progress, Formula Shortcuts, zero social labels), `ChatRoomScreen` internal settings menu (`Mute notifications`), `PhotoFilterPipeline` color matrices, and `SocialRepository` Spark Score/Streak/Badge math.
  - `CameraAndFilterRedesignTest` (11 tests, `@Config(sdk = [36])`): **47 built-in Camera Lenses** across **16 curated categories** (`For You`, `Trending`, `Recent`, `Favorites`, `Aesthetic`, `Beauty`, `Portrait`, `Funny & AR`, `Creative`, `Cinematic`, `Vintage`, `Date & Time`, `Holidays`, `Seasonal`, `Frames`, `Pro`), dynamic remote Admin merge/API compatibility, `LiveFilterClockFormatter` dynamic time/date formatting across timestamps and locales, intensity scaling + full photo pipeline crop/text/stickers export preserving rectangular aspect ratios, per-user favorite & recent lens + Camera preferences persistence, `FullScreenCameraScreen` lens search modal + circular carousel selection/favorite/shutter->editor/close flow, `MediaPreviewEditorScreen` independent post-capture color filters & graphic overlays + crop/text/sticker/reset/explicit share without auto-send, and `AdminFilterManagementTab` toggle/create controls.
  - `AdminRbacAndRoutingUnitTest` (5 tests): Exact `adityagamer1007@gmail.com` Super Admin email normalization, default `NORMAL_USER` isolation, Admin gate enforcement, dashboard routing.
  - `ExampleRobolectricTest` (13 tests, `@Config(sdk = [36])`): `Smart Study` branding, `AuthGateScreen` Google Sign-In & welcome onboarding, `CommunityRegistrationScreen` consent gating, `StudyDashboardScreen` Secret Chat hidden-label checks, `CalculatorScreen` math evaluation, `AboutSmartStudyScreen` creator credit (`Aditya Zingade` / `@its_adi_x03`), `InviteFriendsScreen` sharing, `AdminPanelScreen` RBAC isolation & Memories review tabs, and `SocialExperiencePolicyScreen` versioned terms acceptance & re-consent.
  - `SecretChatSecurityTest` (11 tests): Calculator simplified secret trigger (`12+34`, `2026+1`, `2026*7+9`) vs. normal math, trivial pattern rejection (`1+1`, `10*5`, `111111`), 4–6 digit PIN validation + non-blocking weak PIN warnings, `SecretChatAuthScreen` PIN/biometric & lockout enforcement, recovery question reset, per-UID session isolation, and screenshot notice formatting.
  - `MathEngineTest` (6 tests): Scientific precedence/trig/factorial, domain errors, percentage modes, algebra & root solver, unit conversions.
  - `StudyAndSecurityUnitTest` (3 tests): Username validation, PBKDF2-HMAC-SHA256 PIN hashing, Room `StudyDao` CRUD + `sync_queue`.
  - `ExampleUnitTest` (1 test): Baseline sanity test.

### 2. Firestore Security Rules Suite (`firestore.test.js`, unchanged `firestore.rules`)
- **Result (previously verified):** **15 / 15 passed (0 failed, 0 skipped)** covering unauthenticated denial, PII isolation, Admin RBAC, owner-only Memories update (`collectionName` Favorites toggle) & delete/restore, short video media types, and `camera_filters`.

### 3. Build Verification
- `compile_applet` & `./gradlew :app:testDebugUnitTest :app:lintDebug --no-daemon`: **BUILD SUCCESSFUL**.

## Hardware & Integration Checks Requiring Physical Android Devices
- Live Google Sign-In interactive Credential Manager dialog on a physical Android device.
- Two-device real-time 1:1 WebRTC voice call audio transmission & NAT traversal verification.
- Device hardware `BiometricPrompt`, CameraX live hardware preview, `VideoCapture`, live `android.media.FaceDetector` landmark tracking, pinch-to-zoom, and physical Android 14+ (`API 34+`) `DETECT_SCREEN_CAPTURE` screenshot detection callbacks.
