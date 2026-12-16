# Smart Study

**Learn • Connect • Grow**

Created by **Aditya Zingade** — Instagram: [@its_adi_x03](https://www.instagram.com/its_adi_x03/)

Smart Study is an Android-only study, productivity, community, and private communication application built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, Firebase Auth (Google Sign-In via Credential Manager), Cloud Firestore, Firebase Cloud Messaging, and WebRTC (`io.getstream:stream-webrtc-android`).

## Core Capabilities
- **Study & Productivity Suite (Offline-First via Room + Cloud Sync):**
  - **Notes:** Folders, categories, search, pin/bookmark, and bidirectional offline sync queue (`StudySyncRepository`).
  - **5-in-1 Math Suite (`MathEngine`):** Scientific Calculator with calculation history, Percentage Calculator, Algebra Evaluator, Linear/Quadratic Equation Solver, and Unit Converter.
  - **Formula Book:** Mathematics, Physics, Chemistry, and Computer Science formulas with search, subject filter, and bookmarks.
  - **Weekly Timetable:** Day filters and class reminder toggles.
  - **Daily Tasks:** Priorities, due dates, and completion tracking.
  - **Flashcards:** Interactive flip-study mode and mastery tracking.
  - **Offline PDF Notes Viewer:** Android SAF (`OpenDocument`) + `android.graphics.pdf.PdfRenderer` with page bookmarks.
- **Discreet Private Messaging (`Study Vault`) — No Bottom-Nav Chat Tab:**
  - Accessed intentionally via the **Study Vault** tile in Study Dashboard, lock icon in Notes, or lock icon / `1337+1337=` shortcut in Calculator.
  - 1:1 & Group chats, text, compressed photos (`PickVisualMedia` <= 200 KB), voice notes (`MediaRecorder`, `RECORD_AUDIO` runtime permission), documents (<= 280 KB inline), reply, forward, edit, delete for everyone, emoji reactions, typing indicator, delivered/seen receipts, pinned messages, disappearing message timer with capture-risk notice, wallpapers, individual chat PIN lock, block/unblock, content reporting, and `"Load older messages"` pagination.
- **Disclosed Admin Chat Access & Security:**
  - Affirmative (unchecked by default) consent required at registration acknowledging HTTPS/TLS transport (no E2EE claim) and Admin inspection via the Disclosed Admin Chat Viewer.
  - App Lock PIN (PBKDF2-HMAC-SHA256 salted hash + 5-attempt 30s lockout), BiometricPrompt (`FragmentActivity`), dynamic Screen Privacy (`FLAG_SECURE`), Security Logs, Role-Based Access Control, and self-service Account & Data Deletion.
- **Social Community & Explore:**
  - 24h Stories (Friends / Close Friends) with viewer counts, Posts (Public / Friends / Close Friends), likes, comments, saved bookmarks (`users/{uid}/saved_posts`), Pinterest-style Collections, Friends/Close Friends requests, User Follow/Unfollow (`follows`), Announcements banner, and Public-only Explore.
- **1:1 Voice Calling (WebRTC):**
  - WebRTC PeerConnection audio calls (`stun:stun.l.google.com:19302` + configurable TURN) signaled via Firestore (`call_sessions` + `candidates`).
- **Invite & APK Sharing + About Smart Study:**
  - Native Android Share Sheet, WhatsApp share, Clipboard invite copy, Admin-configured release version/URL/SHA-256 verification display, local APK sharing via `FileProvider`, Privacy Policy, Terms of Service, Open Source Notices, and clickable official creator credit.
- **Separate Admin Panel:**
  - Fresh Google Sign-In re-authentication gate, live stats & inline storage monitor, user block/suspend/restore/PIN reset, Disclosed Admin Chat Viewer with immutable `admin_logs`, report moderation, community announcements publisher, maintenance mode, and dynamic branding/release configuration.

## Package & Project Identifiers
- `applicationId`: `com.aistudio.studycircle.qwxzkm`
- `namespace`: `com.example`
- Firebase Project ID: `gen-lang-client-0579399977`
- Named Firestore Database ID: `ai-studio-android-studycir-e2dc7a91-a744-4c27-8341-7a3bf43ce8e5`
