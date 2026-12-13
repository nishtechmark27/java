const crypto = require("crypto");
const { HttpsError } = require("firebase-functions/v2/https");

/**
 * Verifies that the caller is authenticated and is an active admin in BOTH
 * custom claims and Firestore `admins/{uid}` (defense in depth).
 */
async function assertActiveAdmin(db, auth) {
  if (!auth || !auth.uid) {
    throw new HttpsError("unauthenticated", "Authentication is required.");
  }
  if (auth.token?.admin !== true) {
    throw new HttpsError("permission-denied", "Administrator claim required.");
  }
  const adminSnap = await db.collection("admins").doc(auth.uid).get();
  if (!adminSnap.exists || adminSnap.data()?.active !== true) {
    throw new HttpsError("permission-denied", "Active administrator record not found.");
  }
  return {
    uid: auth.uid,
    email: auth.token.email || adminSnap.data().email || "",
    role: adminSnap.data().role || "fleet_manager"
  };
}

function generateBookingCode() {
  const year = new Date().getUTCFullYear();
  const suffix = crypto.randomBytes(3).toString("hex").toUpperCase();
  return `DR-${year}-${suffix}`;
}

async function writeAuditLog(db, FieldValue, {
  actorUid,
  actorEmail = "",
  actorRole,
  action,
  entityType,
  entityId,
  summary,
  metadata = {}
}) {
  const ref = db.collection("audit_logs").doc();
  await ref.set({
    id: ref.id,
    actorUid,
    actorEmail,
    actorRole,
    action,
    entityType,
    entityId,
    summary,
    metadata,
    createdAt: FieldValue.serverTimestamp()
  });
}

async function sendUserNotification(db, messaging, FieldValue, {
  userId,
  title,
  body,
  type = "booking_update",
  relatedBookingId = "",
  createdBy = "system"
}) {
  const notifRef = db.collection("notifications").doc();
  await notifRef.set({
    id: notifRef.id,
    userId,
    title,
    body,
    type,
    relatedBookingId,
    read: false,
    createdBy,
    createdAt: FieldValue.serverTimestamp()
  });

  if (!userId || userId === "ALL") {
    return;
  }

  try {
    const userSnap = await db.collection("users").doc(userId).get();
    const tokens = userSnap.exists ? userSnap.data()?.fcmTokens : null;
    if (Array.isArray(tokens) && tokens.length > 0 && messaging) {
      await messaging.sendEachForMulticast({
        tokens: tokens.slice(0, 500),
        notification: { title, body },
        data: {
          type: String(type),
          relatedBookingId: String(relatedBookingId || ""),
          notificationId: notifRef.id
        }
      });
    }
  } catch (err) {
    // Non-fatal: Firestore notification is already persisted
    console.warn("FCM push failed:", err?.message || err);
  }
}

async function loadSettings(db) {
  const [pricingSnap, policySnap] = await Promise.all([
    db.collection("settings").doc("pricing").get(),
    db.collection("settings").doc("bookingPolicy").get()
  ]);

  const pricing = pricingSnap.exists ? pricingSnap.data() : {};
  const policy = policySnap.exists ? policySnap.data() : {};

  return {
    taxRate: typeof pricing.taxRate === "number" ? pricing.taxRate : 0.18,
    weeklyDiscountPercent: typeof pricing.weeklyDiscountPercent === "number" ? pricing.weeklyDiscountPercent : 10,
    currency: pricing.currency || "INR",
    autoConfirmBookings: policy.autoConfirmBookings === true,
    freeCancellationHours: typeof policy.freeCancellationHours === "number" ? policy.freeCancellationHours : 24,
    lateCancellationFeePercent: typeof policy.lateCancellationFeePercent === "number" ? policy.lateCancellationFeePercent : 20,
    maxRentalDays: typeof policy.maxRentalDays === "number" ? policy.maxRentalDays : 60,
    requireLicenseVerification: policy.requireLicenseVerification === true
  };
}

module.exports = {
  assertActiveAdmin,
  generateBookingCode,
  writeAuditLog,
  sendUserNotification,
  loadSettings
};
