# Known Limitations & Honest Technical Disclosures

1. **Two Isolated App Experiences:**
   - **Normal Smart Study** (light theme default, Daily Goals & Streak, Interactive Focus Timer, Today's Study Plan & Revision Planner, Subject Progress, Formula Shortcuts, Notes, Scientific Calculator, Formulas, Timetable, Tasks, Flashcards, PDF Reader, Study Profile, Settings, Admin Panel) and the **Social Experience** (Warm White `#FFFDF9`, Soft Cream `#FFF6EC`, Coral Red `#FF5C62`, Peach `#FFB58A`, Sunshine Yellow `#FFD95A`, Soft Pink `#FFE0E8`; Home Feed, Explore, Friends, centered Camera tab launching a dark full-screen Camera Studio, Media Preview & Editor, Chats, Stories, Social Profile, Memories, Social Notifications, Social Settings) use separate navigation graphs (`StudyNavigationGraph` and `SocialNavigationGraph`).
   - Social features remain completely hidden unless unlocked through the Calculator Secret Trigger -> PIN/Biometric Auth -> Social Terms consent flow.
2. **No End-to-End Encryption (E2EE):**
   - Data in transit uses HTTPS/TLS (Firestore) and DTLS/SRTP (WebRTC voice media).
   - Stored messages, Memories, and social media in Firestore are **not** end-to-end encrypted; authorized Admins can inspect stored chats and Memories through audited moderation tools as disclosed before entry in `SocialExperiencePolicyScreen`, `PRIVACY_POLICY.md`, and `TERMS_OF_SERVICE.md`.
3. **Android Screenshot Notifications (API 34+ Only):**
   - Chat screenshot alerts use Android's official `Activity.ScreenCaptureCallback` (`DETECT_SCREEN_CAPTURE`), which is supported only on **Android 14 (API 34) and higher** when Admin `screenshotNotificationsEnabled` is enabled and user `Screen Privacy (FLAG_SECURE)` is off.
   - Devices running Android 7–13 (API 24–33), external cameras, and modified OS builds cannot trigger screenshot callbacks; the app never fakes screenshot alerts.
4. **Short Video, Photos & Inline Firestore Limits (₹0 Spark Plan):**
   - Because media is stored inline in Cloud Firestore without paid Firebase Storage/Blaze billing, compressed JPEG images are capped at `<= 440 KB` and short video clips (`VideoCapture<Recorder>` / Photo Picker) are capped at `<= 280 KB` (`~380 KB` Base64 data URI). Longer/larger HD videos are rejected cleanly with a user-visible size limit message.
   - Memories soft-delete recovery (`Trash` / `Undo`) is session-scoped in-memory prior to permanent reload, and `Restore` re-creates the owner-scoped document via Firestore `create`.
5. **Camera Studio Lenses, AR Scope & Media Aspect Ratio:**
   - Features **47 built-in Lenses** (`1 Original + 46 effect Lenses`) across **16 curated categories**, a Snapchat-style centered circular Lens selection carousel (`72dp` selected center ring vs `52dp` neighbors, snap fling & auto-activate on swipe, Lens search/discovery modal, favorites & recent history), **separate** post-capture color filters (swipe left/right or select in editor) & post-capture graphic overlays, and strict preservation of normal rectangular media aspect ratios (circles apply **only** to carousel thumbnails).
   - **Hardware/OS scope:** Face & AR Lenses (`AR_CAT_WHISKERS`, `AR_BUNNY_EARS`, `AR_PIXEL_SHADES`, `AR_GOOFY_BLUSH`, `AR_STUDY_CROWN`, `AR_GLOW_HALO`) use throttled `ImageAnalysis` with Android's lightweight 2D `android.media.FaceDetector` rather than true 3D depth-mesh ARCore face tracking, and fall back gracefully to centered 2D framing on low-RAM / lightweight mode or when no face is detected. Live camera color grading previews apply full pixel-accurate `ColorMatrix` rendering on captured/exported photos, while live `PreviewView` uses translucent tone tinting + crisp vector/Canvas overlays (`PreviewView` does not attach a custom GLSL shader pipeline).
6. **Standalone Email/Password vs. Google Sign-In:**
   - Authentication uses **Google Sign-In via Android Credential Manager** (`GetSignInWithGoogleOption`). Standalone email+password login is not enabled.
7. **SMS / WhatsApp Mobile OTP Verification & FCM Push Dispatch:**
   - `otpProviderConfigured` defaults to `false`, and background FCM push dispatch when recipient apps are closed requires an external FCM HTTP v1 sender or Blaze Cloud Function (`FIREBASE_SETUP.md`).
8. **Hardware / Device Verification:**
   - WebRTC two-device audio calls, live Credential Manager Google Sign-In sheets, `BiometricPrompt`, hardware CameraX lens preview, `VideoCapture`, pinch-to-zoom, and physical Android 14+ screenshot capture callbacks require physical Android device testing.
