const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const CHARLIE_UID = "charlie_789";
const SUPER_ADMIN_UID = "admin_super_1";
const SUPER_ADMIN_EMAIL = "adityagamer1007@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function futureTime(msAhead = 60000) {
  return new Date(Date.now() + msAhead);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

// 1. Unauthenticated access must fail everywhere
test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("user_profiles").get());
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("app_config").doc("main").get());
  await assertFails(
    unauthDb.collection("usernames").doc("alice").set({
      username: "alice",
      uid: ALICE_UID,
      createdAt: pastTime(),
    })
  );
});

// 2. Usernames uniqueness & anti-impersonation
test("Username uniqueness enforces atomic lock and rejects impersonation/collisions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("usernames").doc("alice_dev").set({
      username: "alice_dev",
      uid: ALICE_UID,
      createdAt: pastTime(),
    })
  );

  // Bob cannot claim Alice's already-taken username
  await assertFails(
    bobDb.collection("usernames").doc("alice_dev").set({
      username: "alice_dev",
      uid: BOB_UID,
      createdAt: pastTime(),
    })
  );

  // Bob cannot claim a username on Alice's behalf
  await assertFails(
    bobDb.collection("usernames").doc("bob_spoof").set({
      username: "bob_spoof",
      uid: ALICE_UID,
      createdAt: pastTime(),
    })
  );

  // Invalid uppercase/characters rejected
  await assertFails(
    bobDb.collection("usernames").doc("Bob!").set({
      username: "Bob!",
      uid: BOB_UID,
      createdAt: pastTime(),
    })
  );

  // Listing all usernames is forbidden (anti-enumeration)
  await assertFails(bobDb.collection("usernames").get());
});

// 3. PII isolation, consent requirement, shadow update & mobile verification reset
test("PII isolation, consent gate, mobile verification reset, and shadow update protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTime(5000);

  // Registration requires privacyConsentAccepted == true
  await assertFails(
    aliceDb.collection("users_private").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      emailVerified: true,
      mobileNumber: "+911234567890",
      mobileStatus: "not_verified",
      privacyConsentAccepted: false,
      passwordResetRequested: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid private registration succeeds
  await assertSucceeds(
    aliceDb.collection("users_private").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      emailVerified: true,
      mobileNumber: "+911234567890",
      mobileStatus: "not_verified",
      privacyConsentAccepted: true,
      privacyConsentAtMillis: Date.now() - 5000,
      passwordResetRequested: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read Alice's PII
  await assertFails(bobDb.collection("users_private").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users_private").get());

  // Alice cannot self-mark mobileStatus as verified
  await assertFails(
    aliceDb.collection("users_private").doc(ALICE_UID).update({
      mobileStatus: "verified",
      updatedAt: pastTime(1000),
    })
  );

  // Shadow update with ghost field rejected
  await assertFails(
    aliceDb.collection("users_private").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTime(1000),
    })
  );

  // Simulate backend/admin verifying Alice's phone, then Alice changing phone number
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users_private").doc(ALICE_UID).update({
      mobileStatus: "verified",
    });
  });

  // Changing verified mobileNumber while keeping mobileStatus == "verified" MUST fail
  await assertFails(
    aliceDb.collection("users_private").doc(ALICE_UID).update({
      mobileNumber: "+919999999999",
      mobileStatus: "verified",
      updatedAt: pastTime(500),
    })
  );

  // Changing mobileNumber and resetting mobileStatus to "not_verified" succeeds
  await assertSucceeds(
    aliceDb.collection("users_private").doc(ALICE_UID).update({
      mobileNumber: "+919999999999",
      mobileStatus: "not_verified",
      updatedAt: pastTime(400),
    })
  );
});

// 4. Admin RBAC, Custom Claims & Email Spoofing Test
test("Admin RBAC blocks privilege escalation, unverified email spoofing, and client role writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  // Second normal Gmail user must NOT receive admin access just for signing in with Google/Gmail
  const secondGmailDb = testEnv.authenticatedContext("second_gmail_1", {
    email: "seconduser@gmail.com",
    email_verified: true,
  }).firestore();

  // Spoof attack: matching super admin email but email_verified == false
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_1", {
    email: SUPER_ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  const realSuperAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Normal user & second Gmail user cannot grant self admin or write /admins
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      role: "super_admin",
      grantedBy: ALICE_UID,
      createdAt: pastTime(),
    })
  );
  await assertFails(
    secondGmailDb.collection("admins").doc("second_gmail_1").set({
      uid: "second_gmail_1",
      email: "seconduser@gmail.com",
      role: "super_admin",
      grantedBy: "second_gmail_1",
      createdAt: pastTime(),
    })
  );
  // Even a client authenticated as Super Admin cannot directly mutate /admins via Android client SDK
  await assertFails(
    realSuperAdminDb.collection("admins").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      role: "admin",
      grantedBy: SUPER_ADMIN_UID,
      createdAt: pastTime(),
    })
  );

  // Second normal Gmail user is blocked from Admin collections & direct admin writes
  await assertFails(secondGmailDb.collection("admins").get());
  await assertFails(secondGmailDb.collection("admin_logs").get());
  await assertFails(secondGmailDb.collection("users_private").get());
  await assertFails(secondGmailDb.collection("conversations").get());
  await assertFails(secondGmailDb.collection("reports").get());
  await assertFails(
    secondGmailDb.collection("app_config").doc("main").set({
      appName: "Hijacked",
      maintenanceMode: true,
      updatedBy: "second_gmail_1",
      updatedAt: pastTime(),
    })
  );

  // Unverified spoofed admin email cannot write app_config or read admin_logs
  await assertFails(
    spoofedAdminDb.collection("app_config").doc("main").set({
      appName: "HackedApp",
      maintenanceMode: true,
      updatedBy: "spoof_1",
      updatedAt: pastTime(),
    })
  );
  await assertFails(spoofedAdminDb.collection("admin_logs").get());

  // Verified Super Admin succeeds
  await assertSucceeds(
    realSuperAdminDb.collection("app_config").doc("main").set({
      appName: "Smart Study",
      logoEmoji: "📘",
      latestVersionName: "1.0",
      apkDownloadUrl: "https://github.com/adityazingade/smart-study/releases",
      apkSha256: "e3b0c44298fc1c149afbf4c8996fb924",
      inviteBaseUrl: "https://github.com/adityazingade/smart-study/releases",
      maintenanceMode: false,
      updatedBy: SUPER_ADMIN_UID,
      updatedAt: pastTime(),
    })
  );

  await assertSucceeds(
    realSuperAdminDb.collection("admin_logs").doc("log_1").set({
      adminUid: SUPER_ADMIN_UID,
      adminEmail: SUPER_ADMIN_EMAIL,
      action: "VIEW_CONVERSATION",
      targetType: "conversation",
      targetId: "conv_1",
      details: "Moderation review",
      createdAt: pastTime(),
    })
  );

  // Admin logs are immutable (cannot be updated or deleted even by Super Admin)
  await assertFails(
    realSuperAdminDb.collection("admin_logs").doc("log_1").update({
      details: "Tampered",
    })
  );
  await assertFails(realSuperAdminDb.collection("admin_logs").doc("log_1").delete());
});

// 4b. Server-managed Custom Claims & Role Doc Verification
test("Server-managed SUPER_ADMIN custom claim and /admins role doc grant authorized access only when verified", async () => {
  const claimedSuperAdminDb = testEnv.authenticatedContext("uid_claimed_sa", {
    email: "AdityaGamer1007@gmail.com",
    email_verified: true,
    role: "SUPER_ADMIN",
    super_admin: true,
  }).firestore();

  const claimedCustomOnlyDb = testEnv.authenticatedContext("uid_custom_claim", {
    email: "ops@smartstudy.internal",
    email_verified: true,
    role: "SUPER_ADMIN",
    super_admin: true,
  }).firestore();

  // Invalid / missing role in /admins doc does NOT grant admin access
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc("uid_invalid_role").set({
      uid: "uid_invalid_role",
      email: "invalid@gmail.com",
      role: "NORMAL_USER",
      grantedBy: "server",
      createdAt: pastTime(),
    });
  });

  const invalidRoleDb = testEnv.authenticatedContext("uid_invalid_role", {
    email: "invalid@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(claimedSuperAdminDb.collection("admin_logs").get());
  await assertSucceeds(claimedCustomOnlyDb.collection("admin_logs").get());
  await assertFails(invalidRoleDb.collection("admin_logs").get());
});

// 5. Study subcollections owner isolation
test("Study notes, tasks, timetable, and flashcards enforce owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTime();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      title: "Calculus Derivatives",
      content: "d/dx(x^n) = n*x^(n-1)",
      folder: "Math",
      category: "Calculus",
      pinned: true,
      bookmarked: false,
      updatedAtMillis: Date.now(),
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot list or read Alice's notes
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").get());

  // Alice's unfiltered subcollection list works (no existing() in allow list)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("notes").get());

  // Reject future tampered timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("t_bad").set({
      userId: ALICE_UID,
      title: "Bad Timestamp",
      priority: "high",
      completed: false,
      createdAt: futureTime(),
      updatedAt: futureTime(),
    })
  );
});

// 6. Messaging isolation & Admin Chat Viewer access
test("Conversations and messages isolate participants and allow disclosed Admin access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const superAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastTime(5000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_ab").set({
      type: "direct",
      participantUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID, BOB_UID],
      disappearingSeconds: 0,
      lastMessageText: "Hey Bob!",
      lastMessageSenderId: ALICE_UID,
      lastMessageAtMillis: Date.now() - 4000,
      createdBy: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_ab").collection("messages").doc("msg_1").set({
      conversationId: "conv_ab",
      participantUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      senderName: "Alice",
      type: "text",
      text: "Hey Bob, study session at 7?",
      edited: false,
      deleted: false,
      deliveredTo: [ALICE_UID],
      seenBy: [ALICE_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Participant query aligned with rules succeeds
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_ab").collection("messages")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );

  // Non-participant Charlie cannot read or query conversation or messages
  await assertFails(charlieDb.collection("conversations").doc("conv_ab").get());
  await assertFails(charlieDb.collection("conversations").get());
  await assertFails(
    charlieDb.collection("conversations").doc("conv_ab").collection("messages")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );

  // Disclosed Admin Chat Viewer can inspect stored messages
  await assertSucceeds(
    superAdminDb.collection("conversations").doc("conv_ab").collection("messages").get()
  );
});

// 7. Social Explore visibility & Private post protection
test("Explore never leaks private or friends-only posts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastTime(3000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_friends").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice_dev",
      caption: "Private study notes",
      mediaType: "text",
      visibility: "friends",
      visibleToUids: [ALICE_UID, BOB_UID],
      likesCount: 0,
      commentsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_public").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice_dev",
      caption: "Public formula sheet",
      mediaType: "text",
      visibility: "public",
      visibleToUids: [ALICE_UID],
      likesCount: 0,
      commentsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Charlie cannot read Alice's friends-only post
  await assertFails(charlieDb.collection("posts").doc("post_friends").get());
  // Charlie's Explore query (visibility == 'public') succeeds and only gets public posts
  await assertSucceeds(
    charlieDb.collection("posts").where("visibility", "==", "public").get()
  );
  // Charlie's unfiltered list query fails
  await assertFails(charlieDb.collection("posts").get());
});

// 8. WebRTC Voice Call signaling isolation
test("Call sessions restrict signaling strictly to participants", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastTime(2000);

  await assertSucceeds(
    aliceDb.collection("call_sessions").doc("call_1").set({
      callerId: ALICE_UID,
      callerName: "Alice",
      calleeId: BOB_UID,
      calleeName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      status: "ringing",
      offerSdp: "v=0...",
      durationSeconds: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("call_sessions").doc("call_1").update({
      status: "accepted",
      answerSdp: "v=0...",
      startedAtMillis: Date.now(),
      updatedAt: pastTime(500),
    })
  );

  await assertFails(charlieDb.collection("call_sessions").doc("call_1").get());
  await assertFails(
    charlieDb.collection("call_sessions").doc("call_1").update({ status: "ended" })
  );
});

// 9. Follows, Saved Posts, Announcements, FCM Token & Self-Service Account Deletion
test("Follows, Saved Posts, Announcements, FCM token, and self-service account deletion enforce zero-trust rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const superAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastTime(3000);

  // Follow rules: Alice can follow Bob, Bob cannot spoof Alice following Charlie
  await assertSucceeds(
    aliceDb.collection("follows").doc(`${ALICE_UID}_${BOB_UID}`).set({
      followerId: ALICE_UID,
      targetId: BOB_UID,
      createdAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("follows").doc(`${ALICE_UID}_${CHARLIE_UID}`).set({
      followerId: ALICE_UID,
      targetId: CHARLIE_UID,
      createdAt: ts,
    })
  );
  await assertFails(bobDb.collection("follows").doc(`${ALICE_UID}_${BOB_UID}`).delete());
  await assertSucceeds(aliceDb.collection("follows").doc(`${ALICE_UID}_${BOB_UID}`).delete());

  // Saved posts owner isolation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_posts").doc("post_1").set({
      userId: ALICE_UID,
      postId: "post_1",
      createdAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_posts").get());

  // Announcements: Admin can create & delete, regular user can read only
  await assertFails(
    aliceDb.collection("announcements").doc("ann_1").set({
      title: "Fake",
      body: "Unauthorized",
      createdBy: ALICE_UID,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    superAdminDb.collection("announcements").doc("ann_1").set({
      title: "Exam Schedule Update",
      body: "Smart Study Timetable synced for all subjects.",
      createdBy: SUPER_ADMIN_UID,
      createdByEmail: SUPER_ADMIN_EMAIL,
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("announcements").get());

  // Self-service account deletion & fcmToken update
  await assertSucceeds(
    aliceDb.collection("user_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_dev",
      displayName: "Alice",
      accountStatus: "active",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users_private").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      emailVerified: true,
      mobileStatus: "not_verified",
      privacyConsentAccepted: true,
      passwordResetRequested: false,
      fcmToken: "sample_fcm_device_token_abc",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Bob cannot delete Alice's profile or private data
  await assertFails(bobDb.collection("user_profiles").doc(ALICE_UID).delete());
  await assertFails(bobDb.collection("users_private").doc(ALICE_UID).delete());
  // Alice can delete her own profile and private data
  await assertSucceeds(aliceDb.collection("user_profiles").doc(ALICE_UID).delete());
  await assertSucceeds(aliceDb.collection("users_private").doc(ALICE_UID).delete());
});

// 10. Social Experience Policy Version Consent, AppConfig Screenshot Alerts & screenshot_notice messages
test("Social Experience Policy acceptance, Admin config controls, and screenshot_notice chat alerts obey rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const superAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastTime(4000);

  // Super Admin sets requiredTermsVersion and screenshotNotificationsEnabled
  await assertSucceeds(
    superAdminDb.collection("app_config").doc("main").set({
      appName: "Smart Study",
      logoEmoji: "📘",
      maintenanceMode: false,
      requiredTermsVersion: "2026.12.2",
      screenshotNotificationsEnabled: true,
      updatedBy: SUPER_ADMIN_UID,
      updatedAt: ts,
    })
  );

  // Normal user cannot tamper with AppConfig screenshot toggle or terms version
  await assertFails(
    aliceDb.collection("app_config").doc("main").update({
      screenshotNotificationsEnabled: false,
      updatedBy: ALICE_UID,
      updatedAt: pastTime(500),
    })
  );

  // User accepts Social Experience policy version in users_private
  await assertSucceeds(
    aliceDb.collection("users_private").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      emailVerified: true,
      mobileStatus: "not_verified",
      privacyConsentAccepted: true,
      socialTermsVersionAccepted: "",
      socialTermsAcceptedAtMillis: 0,
      passwordResetRequested: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users_private").doc(ALICE_UID).update({
      socialTermsVersionAccepted: "2026.12.2",
      socialTermsAcceptedAtMillis: Date.now() - 1000,
      updatedAt: pastTime(500),
    })
  );

  // Conversation participant can post a screenshot_notice message
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_ss").set({
      type: "direct",
      participantUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID, BOB_UID],
      disappearingSeconds: 0,
      createdBy: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_ss").collection("messages").doc("msg_ss_1").set({
      conversationId: "conv_ss",
      participantUids: [ALICE_UID, BOB_UID],
      senderId: BOB_UID,
      senderName: "Bob",
      type: "screenshot_notice",
      text: "@bob_dev took a screenshot.",
      edited: false,
      deleted: false,
      deliveredTo: [BOB_UID],
      seenBy: [BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

// 11. Memories owner isolation, moderation immutability for owners, and disclosed Admin review
test("Memories enforce strict owner isolation while allowing verified Admin safety review", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const superAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastTime(3000);

  // Alice creates a valid Memory item matching SocialRepository.saveMemory()
  await assertSucceeds(
    aliceDb.collection("memories").doc("mem_1").set({
      ownerId: ALICE_UID,
      ownerUsername: "alice_dev",
      ownerDisplayName: "Alice",
      title: "Biology Diagram",
      caption: "Cell structure notes",
      mediaType: "image",
      mediaData: "data:image/jpeg;base64,/9j/4AAQ",
      collectionName: "Study Snapshots",
      moderationStatus: "active",
      moderationNote: "",
      flaggedForReview: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice can query her own memories; Bob cannot read, list unfiltered, spoof ownerId, or delete
  await assertSucceeds(
    aliceDb.collection("memories").where("ownerId", "==", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("memories").doc("mem_1").get());
  await assertFails(bobDb.collection("memories").get());
  await assertFails(bobDb.collection("memories").doc("mem_1").delete());
  await assertFails(
    bobDb.collection("memories").doc("mem_spoof").set({
      ownerId: ALICE_UID,
      ownerUsername: "alice_dev",
      ownerDisplayName: "Alice",
      title: "Spoofed",
      mediaType: "note",
      collectionName: "Personal",
      moderationStatus: "active",
      flaggedForReview: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin can inspect all memories & moderate status; logs must remain immutable
  await assertSucceeds(superAdminDb.collection("memories").get());
  await assertSucceeds(
    superAdminDb.collection("memories").doc("mem_1").update({
      moderationStatus: "restricted",
      moderationNote: "Flagged for safety review",
      flaggedForReview: true,
      updatedAt: pastTime(500),
    })
  );

  // Owner cannot self-clear restricted moderationStatus!
  await assertFails(
    aliceDb.collection("memories").doc("mem_1").update({
      moderationStatus: "active",
      flaggedForReview: false,
      updatedAt: pastTime(200),
    })
  );

  // Owner can still delete their own Memory
  await assertSucceeds(aliceDb.collection("memories").doc("mem_1").delete());
});

// 12. Spark Score, Streaks, Social Badges & Friendship Streaks rules
test("Spark Score, Streaks, Social Badges, and Friendship Streaks enforce owner/participant boundaries and non-negative validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastTime(3000);

  await assertSucceeds(
    aliceDb.collection("user_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_dev",
      displayName: "Alice",
      accountStatus: "active",
      sparkScore: 10,
      streakCount: 2,
      lastActiveDayKey: "2026-12-15",
      socialBadges: ["streak_starter"],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice can increment her own Spark Score & Streak
  await assertSucceeds(
    aliceDb.collection("user_profiles").doc(ALICE_UID).update({
      sparkScore: 25,
      streakCount: 3,
      socialBadges: ["streak_starter", "social_spark"],
      updatedAt: pastTime(500),
    })
  );

  // Bob cannot tamper with Alice's Spark Score; negative scores rejected
  await assertFails(
    bobDb.collection("user_profiles").doc(ALICE_UID).update({
      sparkScore: 9999,
      updatedAt: pastTime(400),
    })
  );
  await assertFails(
    aliceDb.collection("user_profiles").doc(ALICE_UID).update({
      sparkScore: -5,
      updatedAt: pastTime(300),
    })
  );

  // Friendship streak rules: participant allowed, outsider denied
  await assertSucceeds(
    aliceDb.collection("friendships").doc(`${ALICE_UID}_${BOB_UID}`).set({
      userIds: [ALICE_UID, BOB_UID],
      closeFriendUids: [BOB_UID],
      streakCount: 1,
      lastInteractionDayKey: "2026-12-15",
      lastInteractedBy: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("friendships").doc(`${ALICE_UID}_${BOB_UID}`).update({
      streakCount: 2,
      lastInteractionDayKey: "2026-12-16",
      lastInteractedBy: BOB_UID,
      updatedAt: pastTime(200),
    })
  );
  await assertFails(
    charlieDb.collection("friendships").doc(`${ALICE_UID}_${BOB_UID}`).update({
      streakCount: 100,
      updatedAt: pastTime(100),
    })
  );
});

// 13. Short video mediaType/type validation across Memories, Posts, Stories & Messages
test("Video mediaType/type is accepted across Memories, Posts, Stories, and Messages while invalid types fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastTime(3000);

  await assertSucceeds(
    aliceDb.collection("memories").doc("mem_vid").set({
      ownerId: ALICE_UID,
      ownerUsername: "alice_dev",
      ownerDisplayName: "Alice",
      title: "Lab Clip",
      mediaType: "video",
      mediaData: "data:video/mp4;base64,AAAAIGZ0eXBpc29t",
      collectionName: "Lab Clips",
      moderationStatus: "active",
      flaggedForReview: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("memories").doc("mem_bad_type").set({
      ownerId: ALICE_UID,
      ownerUsername: "alice_dev",
      ownerDisplayName: "Alice",
      title: "Bad",
      mediaType: "apk_binary",
      collectionName: "Other",
      moderationStatus: "active",
      flaggedForReview: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_vid").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice_dev",
      caption: "Chemistry reaction clip",
      mediaType: "video",
      mediaData: "data:video/mp4;base64,AAAAIGZ0eXBpc29t",
      visibility: "friends",
      visibleToUids: [ALICE_UID, BOB_UID],
      likesCount: 0,
      commentsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("stories").doc("story_vid").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice_dev",
      mediaType: "video",
      mediaData: "data:video/mp4;base64,AAAAIGZ0eXBpc29t",
      caption: "24h Lab Video",
      visibility: "friends",
      visibleToUids: [ALICE_UID, BOB_UID],
      viewerUids: [],
      expiresAtMillis: Date.now() + 86400000,
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_vid").set({
      type: "direct",
      participantUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID, BOB_UID],
      disappearingSeconds: 0,
      createdBy: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_vid").collection("messages").doc("msg_vid").set({
      conversationId: "conv_vid",
      participantUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      senderName: "Alice",
      type: "video",
      text: "Check this quick demo",
      mediaData: "data:video/mp4;base64,AAAAIGZ0eXBpc29t",
      mediaMimeType: "video/mp4",
      mediaName: "demo.mp4",
      mediaSizeBytes: 24,
      edited: false,
      deleted: false,
      deliveredTo: [ALICE_UID],
      seenBy: [ALICE_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

// 14. Dynamic Camera Filter rules: signed-in read, Admin-only write & validation
test("Camera filters allow signed-in read while restricting create, update, and delete strictly to verified Admins", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const superAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastTime(2000);

  // Regular user cannot create or modify camera filters
  await assertFails(
    aliceDb.collection("camera_filters").doc("custom_warm").set({
      key: "WARM",
      name: "Alice Warm",
      category: "professional",
      iconEmoji: "☀️",
      enabled: true,
      featured: true,
      requiresFaceTracking: false,
      supportsIntensity: true,
      version: 1,
      minApiLevel: 24,
      updatedBy: ALICE_UID,
      updatedAt: ts,
    })
  );

  // Admin invalid category fails validation
  await assertFails(
    superAdminDb.collection("camera_filters").doc("bad_cat").set({
      key: "WARM",
      name: "Bad Category",
      category: "invalid_cat",
      iconEmoji: "✨",
      enabled: true,
      featured: false,
      requiresFaceTracking: false,
      supportsIntensity: true,
      version: 1,
      minApiLevel: 24,
      updatedBy: SUPER_ADMIN_UID,
      updatedAt: ts,
    })
  );

  // Verified Super Admin creates valid filter
  await assertSucceeds(
    superAdminDb.collection("camera_filters").doc("custom_study_glow").set({
      key: "WARM",
      name: "Campus Sunset",
      category: "professional",
      iconEmoji: "🌅",
      enabled: true,
      featured: true,
      requiresFaceTracking: false,
      supportsIntensity: true,
      version: 1,
      minApiLevel: 24,
      compatibilityNote: "Works on all devices",
      updatedBy: SUPER_ADMIN_UID,
      updatedAt: ts,
    })
  );

  // Signed-in normal user can read and list camera filters
  await assertSucceeds(aliceDb.collection("camera_filters").get());
  await assertSucceeds(aliceDb.collection("camera_filters").doc("custom_study_glow").get());

  // Verified Super Admin can update & delete; normal user cannot
  await assertFails(
    aliceDb.collection("camera_filters").doc("custom_study_glow").update({
      enabled: false,
      updatedBy: ALICE_UID,
      updatedAt: pastTime(500),
    })
  );
  await assertFails(aliceDb.collection("camera_filters").doc("custom_study_glow").delete());

  await assertSucceeds(
    superAdminDb.collection("camera_filters").doc("custom_study_glow").update({
      enabled: false,
      version: 2,
      updatedBy: SUPER_ADMIN_UID,
      updatedAt: pastTime(500),
    })
  );
  await assertSucceeds(superAdminDb.collection("camera_filters").doc("custom_study_glow").delete());
});




