const admin = require("firebase-admin");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { onDocumentWritten } = require("firebase-functions/v2/firestore");
const {
  calculateQuote,
  datesOverlap,
  calculateCancellationFee,
  canTransitionStatus,
  roundCurrency
} = require("./pricing");
const {
  assertActiveAdmin,
  generateBookingCode,
  writeAuditLog,
  sendUserNotification,
  loadSettings
} = require("./helpers");

admin.initializeApp();
const db = admin.firestore();
const messaging = admin.messaging();
const { FieldValue, Timestamp } = admin.firestore;

function parseEpochMs(value, label) {
  const num = Number(value);
  if (!Number.isFinite(num) || num <= 0) {
    throw new HttpsError("invalid-argument", `Invalid ${label}.`);
  }
  return num;
}

/**
 * Authoritative quote calculation for a vehicle and rental window.
 */
exports.calculateBookingQuote = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Sign in required to calculate a quote.");
  }

  const { vehicleId, pickupDateMs, returnDateMs } = request.data || {};
  if (!vehicleId || typeof vehicleId !== "string") {
    throw new HttpsError("invalid-argument", "vehicleId is required.");
  }

  const pickupMs = parseEpochMs(pickupDateMs, "pickupDateMs");
  const returnMs = parseEpochMs(returnDateMs, "returnDateMs");

  const [vehicleSnap, settings] = await Promise.all([
    db.collection("vehicles").doc(vehicleId).get(),
    loadSettings(db)
  ]);

  if (!vehicleSnap.exists || vehicleSnap.data()?.archived === true) {
    throw new HttpsError("not-found", "Vehicle not found.");
  }
  const vehicle = vehicleSnap.data();

  let depositMultiplier = 1.0;
  if (vehicle.categoryId) {
    const catSnap = await db.collection("categories").doc(vehicle.categoryId).get();
    if (catSnap.exists && typeof catSnap.data()?.depositMultiplier === "number") {
      depositMultiplier = catSnap.data().depositMultiplier;
    }
  }

  try {
    const quote = calculateQuote({
      dailyRate: vehicle.dailyRate,
      vehicleSecurityDeposit: vehicle.securityDeposit,
      pickupMs,
      returnMs,
      taxRate: settings.taxRate,
      weeklyDiscountPercent: settings.weeklyDiscountPercent,
      depositMultiplier,
      maxRentalDays: settings.maxRentalDays
    });
    return {
      ...quote,
      currency: settings.currency,
      autoConfirmBookings: settings.autoConfirmBookings,
      freeCancellationHours: settings.freeCancellationHours,
      lateCancellationFeePercent: settings.lateCancellationFeePercent
    };
  } catch (err) {
    throw new HttpsError("invalid-argument", err.message);
  }
});

/**
 * Creates a booking inside a Firestore transaction with server-side pricing
 * and overlapping booking prevention.
 */
exports.createBooking = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Sign in required to book a vehicle.");
  }

  const uid = request.auth.uid;
  const {
    vehicleId,
    pickupDateMs,
    returnDateMs,
    pickupLocation,
    returnLocation,
    paymentMethod = "card",
    notes = ""
  } = request.data || {};

  if (!vehicleId || typeof vehicleId !== "string") {
    throw new HttpsError("invalid-argument", "vehicleId is required.");
  }

  const pickupMs = parseEpochMs(pickupDateMs, "pickupDateMs");
  const returnMs = parseEpochMs(returnDateMs, "returnDateMs");
  if (pickupMs < Date.now() - 15 * 60 * 1000) {
    throw new HttpsError("invalid-argument", "Pickup date cannot be in the past.");
  }

  const settings = await loadSettings(db);
  const userRef = db.collection("users").doc(uid);
  const vehicleRef = db.collection("vehicles").doc(vehicleId);
  const bookingRef = db.collection("bookings").doc();
  const paymentRef = db.collection("payments").doc();
  const slotRef = vehicleRef.collection("booked_slots").doc(bookingRef.id);
  const bookingCode = generateBookingCode();

  const result = await db.runTransaction(async (tx) => {
    const [userSnap, vehicleSnap] = await Promise.all([
      tx.get(userRef),
      tx.get(vehicleRef)
    ]);

    if (!userSnap.exists) {
      throw new HttpsError("failed-precondition", "Complete your profile before booking.");
    }
    const user = userSnap.data();
    if (user.accountStatus === "suspended") {
      throw new HttpsError("permission-denied", "Your account is currently suspended.");
    }
    if (settings.requireLicenseVerification && user.licenseVerified !== true) {
      throw new HttpsError("failed-precondition", "Driver license verification is required before booking.");
    }

    if (!vehicleSnap.exists || vehicleSnap.data()?.archived === true) {
      throw new HttpsError("not-found", "Vehicle not available.");
    }
    const vehicle = vehicleSnap.data();
    if (vehicle.status === "maintenance" || vehicle.status === "archived") {
      throw new HttpsError("failed-precondition", "Vehicle is currently unavailable for booking.");
    }

    let depositMultiplier = 1.0;
    if (vehicle.categoryId) {
      const catSnap = await tx.get(db.collection("categories").doc(vehicle.categoryId));
      if (catSnap.exists && typeof catSnap.data()?.depositMultiplier === "number") {
        depositMultiplier = catSnap.data().depositMultiplier;
      }
    }

    // Check overlapping active/confirmed/pending bookings for this vehicle
    const existingQuery = db.collection("bookings")
      .where("vehicleId", "==", vehicleId)
      .where("status", "in", ["pending", "confirmed", "active"]);
    const existingSnaps = await tx.get(existingQuery);

    for (const doc of existingSnaps.docs) {
      const b = doc.data();
      const bStart = b.pickupDate.toMillis();
      const bEnd = b.returnDate.toMillis();
      if (datesOverlap(pickupMs, returnMs, bStart, bEnd)) {
        throw new HttpsError(
          "already-exists",
          "Selected dates conflict with an existing reservation for this vehicle."
        );
      }
    }

    const quote = calculateQuote({
      dailyRate: vehicle.dailyRate,
      vehicleSecurityDeposit: vehicle.securityDeposit,
      pickupMs,
      returnMs,
      taxRate: settings.taxRate,
      weeklyDiscountPercent: settings.weeklyDiscountPercent,
      depositMultiplier,
      maxRentalDays: settings.maxRentalDays
    });

    const initialStatus = settings.autoConfirmBookings ? "confirmed" : "pending";
    const initialPaymentStatus = paymentMethod === "cash_at_pickup" ? "pending" : "authorized";
    const safePickupLoc = String(pickupLocation || vehicle.location || "Sullia Town Hub (KVG Circle), Karnataka 574239").slice(0, 120);
    const safeReturnLoc = String(returnLocation || safePickupLoc).slice(0, 120);

    const bookingDoc = {
      id: bookingRef.id,
      bookingCode,
      userId: uid,
      customerName: user.fullName || "Customer",
      customerEmail: user.email || request.auth.token.email || "",
      customerPhone: user.phone || "",
      vehicleId,
      vehicleTitle: vehicle.title || `${vehicle.year} ${vehicle.make} ${vehicle.model}`,
      vehicleImageUrl: Array.isArray(vehicle.imageUrls) && vehicle.imageUrls.length > 0 ? vehicle.imageUrls[0] : "",
      pickupLocation: safePickupLoc,
      returnLocation: safeReturnLoc,
      pickupDate: Timestamp.fromMillis(pickupMs),
      returnDate: Timestamp.fromMillis(returnMs),
      rentalDays: quote.rentalDays,
      dailyRate: quote.dailyRate,
      subtotal: quote.subtotal,
      discountAmount: quote.discountAmount,
      taxRate: quote.taxRate,
      taxAmount: quote.taxAmount,
      securityDeposit: quote.securityDeposit,
      totalAmount: quote.totalAmount,
      status: initialStatus,
      paymentStatus: initialPaymentStatus,
      notes: String(notes || "").slice(0, 500),
      rejectionReason: "",
      cancellationReason: "",
      cancellationFee: 0,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp()
    };

    const paymentDoc = {
      id: paymentRef.id,
      bookingId: bookingRef.id,
      bookingCode,
      userId: uid,
      customerName: bookingDoc.customerName,
      amount: roundCurrency(quote.subtotal - quote.discountAmount + quote.taxAmount),
      depositAmount: quote.securityDeposit,
      refundedAmount: 0,
      currency: settings.currency,
      method: ["card", "bank_transfer", "cash_at_pickup"].includes(paymentMethod) ? paymentMethod : "card",
      status: initialPaymentStatus,
      depositStatus: initialPaymentStatus === "authorized" ? "held" : "pending",
      transactionRef: `TXN-${bookingCode}`,
      refundReason: "",
      processedBy: "system",
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp()
    };

    tx.set(bookingRef, bookingDoc);
    tx.set(paymentRef, paymentDoc);
    tx.set(slotRef, {
      bookingId: bookingRef.id,
      pickupDate: Timestamp.fromMillis(pickupMs),
      returnDate: Timestamp.fromMillis(returnMs),
      status: initialStatus,
      updatedAt: FieldValue.serverTimestamp()
    });
    tx.update(userRef, {
      totalBookings: FieldValue.increment(1),
      updatedAt: FieldValue.serverTimestamp()
    });

    return {
      bookingId: bookingRef.id,
      bookingCode,
      status: initialStatus,
      paymentStatus: initialPaymentStatus,
      quote,
      vehicleTitle: bookingDoc.vehicleTitle
    };
  });

  await Promise.all([
    sendUserNotification(db, messaging, FieldValue, {
      userId: uid,
      title: result.status === "confirmed" ? "Booking Confirmed" : "Booking Submitted",
      body: result.status === "confirmed"
        ? `Your reservation ${result.bookingCode} for ${result.vehicleTitle} is confirmed.`
        : `Your reservation ${result.bookingCode} for ${result.vehicleTitle} is pending admin review.`,
      type: "booking_update",
      relatedBookingId: result.bookingId
    }),
    writeAuditLog(db, FieldValue, {
      actorUid: uid,
      actorEmail: request.auth.token.email || "",
      actorRole: "customer",
      action: "BOOKING_CREATED",
      entityType: "booking",
      entityId: result.bookingId,
      summary: `Booking ${result.bookingCode} created (${result.status}) for ${result.vehicleTitle}`,
      metadata: { totalAmount: result.quote.totalAmount }
    })
  ]);

  return result;
});

/**
 * Transitions booking status.
 * - Customers may cancel their own `pending` or `confirmed` bookings (subject to policy).
 * - Active admins may confirm, reject (with reason), activate, complete, or cancel.
 */
exports.updateBookingStatus = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }

  const { bookingId, nextStatus, reason = "" } = request.data || {};
  if (!bookingId || !nextStatus) {
    throw new HttpsError("invalid-argument", "bookingId and nextStatus are required.");
  }

  const uid = request.auth.uid;
  const bookingRef = db.collection("bookings").doc(bookingId);
  const settings = await loadSettings(db);

  let isAdminCaller = false;
  if (request.auth.token?.admin === true) {
    const adminSnap = await db.collection("admins").doc(uid).get();
    isAdminCaller = adminSnap.exists && adminSnap.data()?.active === true;
  }

  const outcome = await db.runTransaction(async (tx) => {
    const bookingSnap = await tx.get(bookingRef);
    if (!bookingSnap.exists) {
      throw new HttpsError("not-found", "Booking not found.");
    }
    const booking = bookingSnap.data();

    if (!isAdminCaller) {
      if (booking.userId !== uid) {
        throw new HttpsError("permission-denied", "You do not have access to this booking.");
      }
      if (nextStatus !== "cancelled") {
        throw new HttpsError("permission-denied", "Customers can only cancel bookings.");
      }
    }

    if (!canTransitionStatus(booking.status, nextStatus)) {
      throw new HttpsError(
        "failed-precondition",
        `Cannot transition booking from ${booking.status} to ${nextStatus}.`
      );
    }

    if (nextStatus === "rejected" && String(reason).trim().length < 3) {
      throw new HttpsError("invalid-argument", "A rejection reason is required.");
    }

    // Re-check date conflicts when moving pending -> confirmed
    if (nextStatus === "confirmed") {
      const conflictSnaps = await tx.get(
        db.collection("bookings")
          .where("vehicleId", "==", booking.vehicleId)
          .where("status", "in", ["confirmed", "active"])
      );
      const startA = booking.pickupDate.toMillis();
      const endA = booking.returnDate.toMillis();
      for (const doc of conflictSnaps.docs) {
        if (doc.id === bookingId) continue;
        const other = doc.data();
        if (datesOverlap(startA, endA, other.pickupDate.toMillis(), other.returnDate.toMillis())) {
          throw new HttpsError("already-exists", "Cannot confirm: overlapping confirmed/active booking exists.");
        }
      }
    }

    const vehicleRef = db.collection("vehicles").doc(booking.vehicleId);
    const slotRef = vehicleRef.collection("booked_slots").doc(bookingId);
    const paymentsSnap = await tx.get(
      db.collection("payments").where("bookingId", "==", bookingId).limit(1)
    );

    const updatePayload = {
      status: nextStatus,
      updatedAt: FieldValue.serverTimestamp()
    };

    if (isAdminCaller) {
      updatePayload.reviewedBy = uid;
      updatePayload.reviewedAt = FieldValue.serverTimestamp();
    }

    let cancellationFee = 0;
    if (nextStatus === "rejected") {
      updatePayload.rejectionReason = String(reason).trim().slice(0, 400);
    } else if (nextStatus === "cancelled") {
      updatePayload.cancellationReason = String(reason || "Cancelled by user").trim().slice(0, 400);
      if (!isAdminCaller) {
        const feeResult = calculateCancellationFee({
          nowMs: Date.now(),
          pickupMs: booking.pickupDate.toMillis(),
          subtotal: booking.subtotal,
          discountAmount: booking.discountAmount || 0,
          freeCancellationHours: settings.freeCancellationHours,
          lateCancellationFeePercent: settings.lateCancellationFeePercent
        });
        cancellationFee = feeResult.cancellationFee;
      }
      updatePayload.cancellationFee = cancellationFee;
    }

    tx.update(bookingRef, updatePayload);

    // Sync availability slot & vehicle status
    if (["cancelled", "rejected", "completed"].includes(nextStatus)) {
      tx.delete(slotRef);
    } else {
      tx.set(slotRef, {
        bookingId,
        pickupDate: booking.pickupDate,
        returnDate: booking.returnDate,
        status: nextStatus,
        updatedAt: FieldValue.serverTimestamp()
      });
    }

    if (nextStatus === "active") {
      tx.update(vehicleRef, { status: "rented", updatedAt: FieldValue.serverTimestamp() });
    } else if (["completed", "cancelled"].includes(nextStatus) && booking.status === "active") {
      tx.update(vehicleRef, { status: "available", updatedAt: FieldValue.serverTimestamp() });
    }

    if (nextStatus === "completed") {
      tx.update(db.collection("users").doc(booking.userId), {
        totalSpent: FieldValue.increment(roundCurrency(booking.subtotal - (booking.discountAmount || 0) + (booking.taxAmount || 0))),
        updatedAt: FieldValue.serverTimestamp()
      });
    }

    if (!paymentsSnap.empty) {
      const payDoc = paymentsSnap.docs[0];
      const payData = payDoc.data();
      if (nextStatus === "rejected" || nextStatus === "cancelled") {
        const refundStatus = payData.status === "paid"
          ? (cancellationFee > 0 ? "partially_refunded" : "refunded")
          : "refunded";
        tx.update(payDoc.ref, {
          status: payData.status === "pending" ? "failed" : refundStatus,
          depositStatus: "released",
          refundedAmount: payData.status === "paid" ? Math.max(0, roundCurrency(payData.amount - cancellationFee)) : 0,
          refundReason: nextStatus === "rejected" ? "Booking rejected" : "Booking cancelled",
          updatedAt: FieldValue.serverTimestamp()
        });
        tx.update(bookingRef, {
          paymentStatus: payData.status === "pending" ? "failed" : refundStatus
        });
      }
    }

    return {
      bookingId,
      bookingCode: booking.bookingCode,
      userId: booking.userId,
      vehicleTitle: booking.vehicleTitle,
      previousStatus: booking.status,
      nextStatus,
      cancellationFee
    };
  });

  const statusTitles = {
    confirmed: "Booking Confirmed",
    rejected: "Booking Declined",
    active: "Rental Started",
    completed: "Rental Completed",
    cancelled: "Booking Cancelled"
  };

  await Promise.all([
    sendUserNotification(db, messaging, FieldValue, {
      userId: outcome.userId,
      title: statusTitles[nextStatus] || "Booking Updated",
      body: nextStatus === "rejected"
        ? `Booking ${outcome.bookingCode} (${outcome.vehicleTitle}) was declined: ${reason}`
        : `Booking ${outcome.bookingCode} (${outcome.vehicleTitle}) is now ${nextStatus}.`,
      type: "booking_update",
      relatedBookingId: outcome.bookingId,
      createdBy: isAdminCaller ? uid : "system"
    }),
    writeAuditLog(db, FieldValue, {
      actorUid: uid,
      actorEmail: request.auth.token.email || "",
      actorRole: isAdminCaller ? "admin" : "customer",
      action: `BOOKING_${nextStatus.toUpperCase()}`,
      entityType: "booking",
      entityId: outcome.bookingId,
      summary: `Booking ${outcome.bookingCode} changed from ${outcome.previousStatus} to ${nextStatus}`,
      metadata: { reason, cancellationFee: outcome.cancellationFee }
    })
  ]);

  return outcome;
});

/**
 * Admin-only privileged payment capture, refund, or security deposit release.
 */
exports.recordPaymentOrRefund = onCall(async (request) => {
  const adminActor = await assertActiveAdmin(db, request.auth);
  const {
    paymentId,
    action, // "mark_paid" | "refund" | "release_deposit" | "forfeit_deposit"
    refundAmount = 0,
    reason = "",
    transactionRef = ""
  } = request.data || {};

  if (!paymentId || !action) {
    throw new HttpsError("invalid-argument", "paymentId and action are required.");
  }

  const payRef = db.collection("payments").doc(paymentId);
  const outcome = await db.runTransaction(async (tx) => {
    const paySnap = await tx.get(payRef);
    if (!paySnap.exists) {
      throw new HttpsError("not-found", "Payment record not found.");
    }
    const payment = paySnap.data();
    const bookingRef = db.collection("bookings").doc(payment.bookingId);
    const updates = {
      processedBy: adminActor.uid,
      updatedAt: FieldValue.serverTimestamp()
    };
    let nextBookingPaymentStatus = null;

    if (action === "mark_paid") {
      updates.status = "paid";
      updates.depositStatus = "held";
      if (transactionRef) updates.transactionRef = String(transactionRef).slice(0, 80);
      nextBookingPaymentStatus = "paid";
    } else if (action === "refund") {
      const refAmt = roundCurrency(refundAmount);
      if (refAmt <= 0 || refAmt > payment.amount) {
        throw new HttpsError("invalid-argument", "Refund amount must be between 0 and payment amount.");
      }
      const totalRefunded = roundCurrency((payment.refundedAmount || 0) + refAmt);
      if (totalRefunded > payment.amount) {
        throw new HttpsError("invalid-argument", "Total refunded exceeds original amount.");
      }
      const full = totalRefunded >= payment.amount;
      updates.refundedAmount = totalRefunded;
      updates.status = full ? "refunded" : "partially_refunded";
      updates.refundReason = String(reason || "Admin refund").slice(0, 300);
      nextBookingPaymentStatus = updates.status;
    } else if (action === "release_deposit") {
      updates.depositStatus = "released";
    } else if (action === "forfeit_deposit") {
      updates.depositStatus = "forfeited";
      updates.refundReason = String(reason || "Deposit retained").slice(0, 300);
    } else {
      throw new HttpsError("invalid-argument", "Unsupported payment action.");
    }

    tx.update(payRef, updates);
    if (nextBookingPaymentStatus) {
      tx.update(bookingRef, {
        paymentStatus: nextBookingPaymentStatus,
        updatedAt: FieldValue.serverTimestamp()
      });
    }

    return {
      paymentId,
      bookingId: payment.bookingId,
      bookingCode: payment.bookingCode,
      userId: payment.userId,
      action,
      status: updates.status || payment.status,
      depositStatus: updates.depositStatus || payment.depositStatus
    };
  });

  await Promise.all([
    sendUserNotification(db, messaging, FieldValue, {
      userId: outcome.userId,
      title: "Payment Update",
      body: `Payment update for booking ${outcome.bookingCode}: ${outcome.action.replace("_", " ")}.`,
      type: "payment_update",
      relatedBookingId: outcome.bookingId,
      createdBy: adminActor.uid
    }),
    writeAuditLog(db, FieldValue, {
      actorUid: adminActor.uid,
      actorEmail: adminActor.email,
      actorRole: "admin",
      action: `PAYMENT_${action.toUpperCase()}`,
      entityType: "payment",
      entityId: paymentId,
      summary: `Payment ${paymentId} (${outcome.bookingCode}) action=${action}`,
      metadata: { refundAmount, reason }
    })
  ]);

  return outcome;
});

/**
 * Admin-only notification broadcaster / direct sender with FCM delivery.
 */
exports.sendAdminNotification = onCall(async (request) => {
  const adminActor = await assertActiveAdmin(db, request.auth);
  const { userId = "ALL", title, body, type = "system", relatedBookingId = "" } = request.data || {};
  if (!title || !body) {
    throw new HttpsError("invalid-argument", "title and body are required.");
  }

  await sendUserNotification(db, messaging, FieldValue, {
    userId,
    title: String(title).slice(0, 120),
    body: String(body).slice(0, 500),
    type,
    relatedBookingId,
    createdBy: adminActor.uid
  });

  await writeAuditLog(db, FieldValue, {
    actorUid: adminActor.uid,
    actorEmail: adminActor.email,
    actorRole: "admin",
    action: "NOTIFICATION_SENT",
    entityType: "notification",
    entityId: userId,
    summary: `Sent notification "${title}" to ${userId}`
  });

  return { sent: true };
});

/**
 * Super-admin only: assigns or revokes admin role claim + admins/{uid} record.
 */
exports.setAdminRole = onCall(async (request) => {
  const caller = await assertActiveAdmin(db, request.auth);
  if (caller.role !== "super_admin") {
    throw new HttpsError("permission-denied", "Only super_admin can manage administrator roles.");
  }

  const { targetUid, active = true, role = "fleet_manager", displayName = "", email = "" } = request.data || {};
  if (!targetUid) {
    throw new HttpsError("invalid-argument", "targetUid is required.");
  }

  await admin.auth().setCustomUserClaims(targetUid, { admin: Boolean(active) });
  await db.collection("admins").doc(targetUid).set({
    uid: targetUid,
    email,
    displayName,
    role,
    active: Boolean(active),
    updatedAt: FieldValue.serverTimestamp(),
    createdAt: FieldValue.serverTimestamp()
  }, { merge: true });

  await writeAuditLog(db, FieldValue, {
    actorUid: caller.uid,
    actorEmail: caller.email,
    actorRole: "admin",
    action: active ? "ADMIN_GRANTED" : "ADMIN_REVOKED",
    entityType: "admin",
    entityId: targetUid,
    summary: `${active ? "Granted" : "Revoked"} ${role} role for ${targetUid}`
  });

  return { targetUid, active: Boolean(active), role };
});

/**
 * Keeps vehicle status synchronized when maintenance records become active or complete.
 */
exports.onMaintenanceWrite = onDocumentWritten("maintenance/{recordId}", async (event) => {
  const after = event.data?.after?.data();
  if (!after || !after.vehicleId) return;

  const vehicleRef = db.collection("vehicles").doc(after.vehicleId);
  const vehicleSnap = await vehicleRef.get();
  if (!vehicleSnap.exists) return;

  const currentStatus = vehicleSnap.data().status;
  if (after.status === "in_progress" && currentStatus === "available") {
    await vehicleRef.update({ status: "maintenance", updatedAt: FieldValue.serverTimestamp() });
  } else if (after.status === "completed" && currentStatus === "maintenance") {
    await vehicleRef.update({ status: "available", updatedAt: FieldValue.serverTimestamp() });
  }
});
