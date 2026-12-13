/**
 * Grants super_admin role (custom claim + admins/{uid} doc) to an existing or newly created Firebase Auth user.
 * Usage:
 *   cd firebase/functions
 *   set GOOGLE_APPLICATION_CREDENTIALS=path\to\service-account.json
 *   node ../scripts/bootstrap-admin.js admin@driverent.app "StrongPassword123!" "Alex Morgan"
 */
const admin = require("../functions/node_modules/firebase-admin");

if (!admin.apps.length) {
  admin.initializeApp({
    projectId: process.env.GCLOUD_PROJECT || process.env.FIREBASE_PROJECT_ID || undefined
  });
}

async function run() {
  const [email, password, displayName = "DriveRent Super Admin"] = process.argv.slice(2);
  if (!email) {
    console.error("Usage: node bootstrap-admin.js <email> [password] [displayName]");
    process.exit(1);
  }

  let userRecord;
  try {
    userRecord = await admin.auth().getUserByEmail(email);
    console.log(`Found existing Auth user: ${userRecord.uid}`);
  } catch (err) {
    if (err.code === "auth/user-not-found") {
      if (!password || password.length < 8) {
        console.error("User not found; provide a password (>= 8 chars) to create it.");
        process.exit(1);
      }
      userRecord = await admin.auth().createUser({
        email,
        password,
        displayName,
        emailVerified: true
      });
      console.log(`Created Auth user: ${userRecord.uid}`);
    } else {
      throw err;
    }
  }

  await admin.auth().setCustomUserClaims(userRecord.uid, { admin: true });
  await admin.firestore().collection("admins").doc(userRecord.uid).set({
    uid: userRecord.uid,
    email,
    displayName,
    role: "super_admin",
    active: true,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
    updatedAt: admin.firestore.FieldValue.serverTimestamp()
  }, { merge: true });

  console.log(`Granted super_admin role to ${email} (uid: ${userRecord.uid}).`);
}

run().catch((err) => {
  console.error("Bootstrap admin failed:", err);
  process.exit(1);
});
