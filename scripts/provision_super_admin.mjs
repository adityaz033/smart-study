#!/usr/bin/env node
/**
 * Smart Study — Trusted Backend Super Admin Provisioning Script
 *
 * Assigns server-managed custom claims (`role: "SUPER_ADMIN"`, `super_admin: true`)
 * and writes the server-verified `/admins/{uid}` role record for the sole initial
 * Super Admin account (`adityagamer1007@gmail.com`) without creating duplicate accounts.
 *
 * SECURITY:
 * - Run ONLY on a trusted backend / admin workstation / Google Cloud Shell.
 * - NEVER bundle this script's credentials (`GOOGLE_APPLICATION_CREDENTIALS`) in the APK.
 * - Firestore rules forbid all Android client writes to `/admins/{uid}`; only Admin SDK can write.
 *
 * Usage:
 *   export GOOGLE_APPLICATION_CREDENTIALS=/path/to/service-account.json
 *   npm install firebase-admin   # (outside APK, or in a separate ops directory)
 *   node scripts/provision_super_admin.mjs
 */

import { initializeApp, applicationDefault } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore, FieldValue } from "firebase-admin/firestore";

const PROJECT_ID = "gen-lang-client-0579399977";
const DATABASE_ID = "ai-studio-android-studycir-e2dc7a91-a744-4c27-8341-7a3bf43ce8e5";
const INITIAL_SUPER_ADMIN_EMAIL = "adityagamer1007@gmail.com";

async function main() {
  const app = initializeApp({
    credential: applicationDefault(),
    projectId: PROJECT_ID,
  });

  const auth = getAuth(app);
  const db = getFirestore(app, DATABASE_ID);

  // 1. Resolve the EXISTING authenticated Firebase user UID (never create a duplicate account)
  let userRecord;
  try {
    userRecord = await auth.getUserByEmail(INITIAL_SUPER_ADMIN_EMAIL);
  } catch (err) {
    console.error(
      `[ERROR] No existing Firebase Auth account found for ${INITIAL_SUPER_ADMIN_EMAIL}. ` +
      `Have the owner sign in with Google once in Smart Study before running provisioning.`
    );
    process.exit(1);
  }

  if (!userRecord.emailVerified) {
    console.error(
      `[ERROR] Account ${INITIAL_SUPER_ADMIN_EMAIL} (uid=${userRecord.uid}) does not have emailVerified=true. ` +
      `Refusing to grant SUPER_ADMIN privileges to an unverified email.`
    );
    process.exit(1);
  }

  // 2. Preserve existing custom claims (if any) and set server-managed SUPER_ADMIN claims
  const existingClaims = userRecord.customClaims || {};
  await auth.setCustomUserClaims(userRecord.uid, {
    ...existingClaims,
    role: "SUPER_ADMIN",
    super_admin: true,
    provisionedBy: "provision_super_admin.mjs",
  });

  // 3. Write server-managed /admins/{uid} document (client writes are blocked by firestore.rules)
  const adminDocRef = db.collection("admins").doc(userRecord.uid);
  const existingAdminDoc = await adminDocRef.get();
  if (!existingAdminDoc.exists) {
    await adminDocRef.set({
      uid: userRecord.uid,
      email: INITIAL_SUPER_ADMIN_EMAIL,
      role: "super_admin",
      grantedBy: "trusted-backend-provisioner",
      createdAt: FieldValue.serverTimestamp(),
    });
  } else {
    await adminDocRef.update({
      email: INITIAL_SUPER_ADMIN_EMAIL,
      role: "super_admin",
      grantedBy: "trusted-backend-provisioner",
    });
  }

  // 4. Audit /admins collection to ensure no unauthorized admin entries exist
  const allAdmins = await db.collection("admins").get();
  const unexpected = allAdmins.docs.filter((doc) => doc.id !== userRecord.uid);
  if (unexpected.length > 0) {
    console.warn(
      `[WARN] Found ${unexpected.length} additional /admins documents: ` +
      unexpected.map((d) => `${d.id} (${d.data().email || "unknown"})`).join(", ")
    );
  }

  // 5. Append immutable admin audit entry
  await db.collection("admin_logs").add({
    adminUid: userRecord.uid,
    adminEmail: INITIAL_SUPER_ADMIN_EMAIL,
    action: "SUPER_ADMIN_PROVISIONED",
    targetType: "admin",
    targetId: userRecord.uid,
    details: "Assigned server-managed SUPER_ADMIN custom claims and /admins role document",
    createdAt: FieldValue.serverTimestamp(),
  });

  console.log(
    `[OK] Verified SUPER_ADMIN provisioned for ${INITIAL_SUPER_ADMIN_EMAIL} (uid=${userRecord.uid}). ` +
    `Client app should refresh ID token (getIdToken(true)) on next check.`
  );
}

main().catch((err) => {
  console.error("[FATAL]", err);
  process.exit(1);
});
