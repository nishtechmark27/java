package com.driverent.customer.data;

import android.net.Uri;

import com.driverent.customer.DriveRentApplication;
import com.driverent.customer.model.*;
import com.driverent.customer.util.PricingCalculator;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.*;
import com.google.firebase.functions.FirebaseFunctions;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.*;

/**
 * Unified Customer Repository connecting to Firebase Auth, Cloud Firestore,
 * Firebase Storage, Cloud Functions, and FCM — with a clearly labeled Demo Preview
 * fallback only when `google-services.json` is not yet provided.
 */
public class DriveRentRepository {
    private static DriveRentRepository instance;

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    private DriveRentRepository() {}

    public static synchronized DriveRentRepository get() {
        if (instance == null) {
            instance = new DriveRentRepository();
        }
        return instance;
    }

    public boolean isLiveFirebase() {
        return DriveRentApplication.isFirebaseAvailable();
    }

    public boolean isLoggedIn() {
        if (!isLiveFirebase()) {
            return DemoCustomerData.get().currentUser != null;
        }
        return FirebaseAuth.getInstance().getCurrentUser() != null;
    }

    public String currentUid() {
        if (!isLiveFirebase()) {
            return DemoCustomerData.get().currentUser != null ? DemoCustomerData.get().currentUser.getUid() : "demo-customer";
        }
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        return u != null ? u.getUid() : "";
    }

    // ==================== AUTH ====================
    public void login(String email, String password, Callback<UserProfile> cb) {
        if (!isLiveFirebase()) {
            DemoCustomerData.get().currentUser.setEmail(email);
            cb.onSuccess(DemoCustomerData.get().currentUser);
            return;
        }
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(res -> {
                    syncFcmToken();
                    fetchCurrentUserProfile(cb);
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void register(String fullName, String email, String phone, String password, Callback<UserProfile> cb) {
        if (!isLiveFirebase()) {
            UserProfile u = DemoCustomerData.get().currentUser;
            u.setFullName(fullName);
            u.setEmail(email);
            u.setPhone(phone);
            cb.onSuccess(u);
            return;
        }
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(res -> {
                    FirebaseUser fbUser = res.getUser();
                    if (fbUser == null) {
                        cb.onError("Registration failed.");
                        return;
                    }
                    Map<String, Object> doc = new HashMap<>();
                    doc.put("uid", fbUser.getUid());
                    doc.put("email", email);
                    doc.put("fullName", fullName);
                    doc.put("phone", phone != null ? phone : "");
                    doc.put("address", "");
                    doc.put("city", "Sullia");
                    doc.put("district", "Dakshina Kannada");
                    doc.put("state", "Karnataka");
                    doc.put("pinCode", "574239");
                    doc.put("preferredCurrency", "INR");
                    doc.put("timezone", "Asia/Kolkata");
                    doc.put("locale", "en-IN");
                    doc.put("driverLicenseNumber", "");
                    doc.put("driverLicenseExpiry", "");
                    doc.put("licenseVerified", false);
                    doc.put("accountStatus", "active");
                    doc.put("avatarUrl", "");
                    doc.put("fcmTokens", new ArrayList<String>());
                    doc.put("totalBookings", 0);
                    doc.put("totalSpent", 0);
                    doc.put("createdAt", FieldValue.serverTimestamp());
                    doc.put("updatedAt", FieldValue.serverTimestamp());

                    FirebaseFirestore.getInstance().collection("users").document(fbUser.getUid())
                            .set(doc)
                            .addOnSuccessListener(v -> {
                                syncFcmToken();
                                fetchCurrentUserProfile(cb);
                            })
                            .addOnFailureListener(e -> cb.onError(e.getMessage()));
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void sendPasswordReset(String email, Callback<Void> cb) {
        if (!isLiveFirebase()) {
            cb.onError("Password reset requires a live Firebase project (google-services.json).");
            return;
        }
        FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void logout() {
        if (isLiveFirebase()) {
            FirebaseAuth.getInstance().signOut();
        }
    }

    public void syncFcmToken() {
        if (!isLiveFirebase()) return;
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u == null) return;
        FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token -> {
            if (token != null && !token.isEmpty()) {
                FirebaseFirestore.getInstance().collection("users").document(u.getUid())
                        .update("fcmTokens", FieldValue.arrayUnion(token),
                                "updatedAt", FieldValue.serverTimestamp());
            }
        });
    }

    // ==================== PROFILE ====================
    public void fetchCurrentUserProfile(Callback<UserProfile> cb) {
        if (!isLiveFirebase()) {
            cb.onSuccess(DemoCustomerData.get().currentUser);
            return;
        }
        FirebaseUser fbUser = FirebaseAuth.getInstance().getCurrentUser();
        if (fbUser == null) {
            cb.onError("Not signed in.");
            return;
        }
        FirebaseFirestore.getInstance().collection("users").document(fbUser.getUid())
                .get()
                .addOnSuccessListener(snap -> {
                    UserProfile p = snap.exists() ? mapUser(snap) : new UserProfile();
                    if (p.getUid() == null) p.setUid(fbUser.getUid());
                    if (p.getEmail() == null) p.setEmail(fbUser.getEmail());
                    cb.onSuccess(p);
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void updateUserProfile(UserProfile profile, Callback<Void> cb) {
        if (!isLiveFirebase()) {
            DemoCustomerData.get().currentUser = profile;
            cb.onSuccess(null);
            return;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("fullName", profile.getFullName());
        updates.put("phone", profile.getPhone() != null ? profile.getPhone() : "");
        updates.put("address", profile.getAddress() != null ? profile.getAddress() : "");
        updates.put("city", profile.getCity() != null ? profile.getCity() : "Sullia");
        updates.put("district", profile.getDistrict() != null ? profile.getDistrict() : "Dakshina Kannada");
        updates.put("state", profile.getState() != null ? profile.getState() : "Karnataka");
        updates.put("pinCode", profile.getPinCode() != null ? profile.getPinCode() : "574239");
        updates.put("preferredCurrency", profile.getPreferredCurrency() != null ? profile.getPreferredCurrency() : "INR");
        updates.put("timezone", profile.getTimezone() != null ? profile.getTimezone() : "Asia/Kolkata");
        updates.put("locale", profile.getLocale() != null ? profile.getLocale() : "en-IN");
        updates.put("driverLicenseNumber", profile.getDriverLicenseNumber() != null ? profile.getDriverLicenseNumber() : "");
        updates.put("driverLicenseExpiry", profile.getDriverLicenseExpiry() != null ? profile.getDriverLicenseExpiry() : "");
        updates.put("updatedAt", FieldValue.serverTimestamp());

        FirebaseFirestore.getInstance().collection("users").document(currentUid())
                .update(updates)
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void uploadAvatar(Uri imageUri, Callback<String> cb) {
        if (!isLiveFirebase()) {
            String local = imageUri.toString();
            DemoCustomerData.get().currentUser.setAvatarUrl(local);
            cb.onSuccess(local);
            return;
        }
        String uid = currentUid();
        StorageReference ref = FirebaseStorage.getInstance().getReference()
                .child("users/" + uid + "/avatar/profile_" + System.currentTimeMillis() + ".jpg");
        ref.putFile(imageUri)
                .continueWithTask(task -> {
                    if (!task.isSuccessful() && task.getException() != null) throw task.getException();
                    return ref.getDownloadUrl();
                })
                .addOnSuccessListener(uri -> {
                    String url = uri.toString();
                    FirebaseFirestore.getInstance().collection("users").document(uid)
                            .update("avatarUrl", url, "updatedAt", FieldValue.serverTimestamp())
                            .addOnSuccessListener(v -> cb.onSuccess(url))
                            .addOnFailureListener(e -> cb.onError(e.getMessage()));
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    // ==================== CATEGORIES & VEHICLES ====================
    public void fetchCategories(Callback<List<Category>> cb) {
        if (!isLiveFirebase()) {
            cb.onSuccess(new ArrayList<>(DemoCustomerData.get().categories));
            return;
        }
        FirebaseFirestore.getInstance().collection("categories")
                .whereEqualTo("active", true)
                .orderBy("sortOrder")
                .get()
                .addOnSuccessListener(qs -> {
                    List<Category> list = new ArrayList<>();
                    for (DocumentSnapshot d : qs.getDocuments()) {
                        Category c = new Category();
                        c.setId(d.getId());
                        c.setName(d.getString("name"));
                        c.setDescription(d.getString("description"));
                        Long so = d.getLong("sortOrder");
                        c.setSortOrder(so != null ? so.intValue() : 1);
                        Double dm = d.getDouble("depositMultiplier");
                        c.setDepositMultiplier(dm != null ? dm : 1.0);
                        c.setActive(Boolean.TRUE.equals(d.getBoolean("active")));
                        list.add(c);
                    }
                    cb.onSuccess(list);
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void fetchVehicles(Callback<List<Vehicle>> cb) {
        if (!isLiveFirebase()) {
            cb.onSuccess(new ArrayList<>(DemoCustomerData.get().vehicles));
            return;
        }
        FirebaseFirestore.getInstance().collection("vehicles")
                .whereEqualTo("archived", false)
                .get()
                .addOnSuccessListener(qs -> {
                    List<Vehicle> list = new ArrayList<>();
                    for (DocumentSnapshot d : qs.getDocuments()) {
                        list.add(mapVehicle(d));
                    }
                    cb.onSuccess(list);
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void fetchBookedSlots(String vehicleId, Callback<List<BookedSlot>> cb) {
        if (!isLiveFirebase()) {
            List<BookedSlot> slots = DemoCustomerData.get().bookedSlots.getOrDefault(vehicleId, new ArrayList<>());
            cb.onSuccess(new ArrayList<>(slots));
            return;
        }
        FirebaseFirestore.getInstance().collection("vehicles").document(vehicleId)
                .collection("booked_slots")
                .get()
                .addOnSuccessListener(qs -> {
                    List<BookedSlot> list = new ArrayList<>();
                    for (DocumentSnapshot d : qs.getDocuments()) {
                        Timestamp p = d.getTimestamp("pickupDate");
                        Timestamp r = d.getTimestamp("returnDate");
                        if (p != null && r != null) {
                            list.add(new BookedSlot(d.getId(), p.toDate().getTime(), r.toDate().getTime(), d.getString("status")));
                        }
                    }
                    cb.onSuccess(list);
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void fetchBookingPolicy(Callback<BookingPolicy> cb) {
        if (!isLiveFirebase()) {
            cb.onSuccess(DemoCustomerData.get().policy);
            return;
        }
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        BookingPolicy policy = new BookingPolicy();
        db.collection("settings").document("pricing").get().addOnSuccessListener(pSnap -> {
            if (pSnap.exists()) {
                Double tax = pSnap.getDouble("taxRate");
                Double disc = pSnap.getDouble("weeklyDiscountPercent");
                if (tax != null) policy.setTaxRate(tax);
                if (disc != null) policy.setWeeklyDiscountPercent(disc);
            }
            db.collection("settings").document("bookingPolicy").get().addOnSuccessListener(bSnap -> {
                if (bSnap.exists()) {
                    policy.setAutoConfirmBookings(Boolean.TRUE.equals(bSnap.getBoolean("autoConfirmBookings")));
                    Long fh = bSnap.getLong("freeCancellationHours");
                    Double lcf = bSnap.getDouble("lateCancellationFeePercent");
                    Long maxD = bSnap.getLong("maxRentalDays");
                    if (fh != null) policy.setFreeCancellationHours(fh.intValue());
                    if (lcf != null) policy.setLateCancellationFeePercent(lcf);
                    if (maxD != null) policy.setMaxRentalDays(maxD.intValue());
                }
                db.collection("settings").document("company").get().addOnSuccessListener(cSnap -> {
                    if (cSnap.exists()) {
                        Object locs = cSnap.get("pickupLocations");
                        if (locs instanceof List<?>) {
                            List<String> strLocs = new ArrayList<>();
                            for (Object o : (List<?>) locs) {
                                if (o != null) strLocs.add(o.toString());
                            }
                            policy.setPickupLocations(strLocs);
                        }
                    }
                    cb.onSuccess(policy);
                }).addOnFailureListener(e -> cb.onSuccess(policy));
            }).addOnFailureListener(e -> cb.onSuccess(policy));
        }).addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    // ==================== BOOKING QUOTE & SUBMISSION ====================
    public void calculateQuote(Vehicle v, long pickupMs, long returnMs, double depositMultiplier, Callback<BookingQuote> cb) {
        if (!isLiveFirebase()) {
            try {
                BookingQuote q = PricingCalculator.calculateQuote(
                        v.getDailyRate(), v.getSecurityDeposit(), pickupMs, returnMs,
                        DemoCustomerData.get().policy, depositMultiplier);
                cb.onSuccess(q);
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
            return;
        }
        Map<String, Object> data = new HashMap<>();
        data.put("vehicleId", v.getId());
        data.put("pickupDateMs", pickupMs);
        data.put("returnDateMs", returnMs);
        FirebaseFunctions.getInstance().getHttpsCallable("calculateBookingQuote")
                .call(data)
                .addOnSuccessListener(res -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> m = (Map<String, Object>) res.getData();
                    BookingQuote q = new BookingQuote();
                    q.setRentalDays(numInt(m, "rentalDays", 1));
                    q.setDailyRate(numDbl(m, "dailyRate", v.getDailyRate()));
                    q.setSubtotal(numDbl(m, "subtotal", 0));
                    q.setDiscountAmount(numDbl(m, "discountAmount", 0));
                    q.setTaxRate(numDbl(m, "taxRate", 0.1));
                    q.setTaxAmount(numDbl(m, "taxAmount", 0));
                    q.setSecurityDeposit(numDbl(m, "securityDeposit", 0));
                    q.setTotalAmount(numDbl(m, "totalAmount", 0));
                    q.setAutoConfirmBookings(Boolean.TRUE.equals(m.get("autoConfirmBookings")));
                    q.setFreeCancellationHours(numInt(m, "freeCancellationHours", 24));
                    q.setLateCancellationFeePercent(numDbl(m, "lateCancellationFeePercent", 20));
                    cb.onSuccess(q);
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void createBooking(
            Vehicle v,
            long pickupMs,
            long returnMs,
            String pickupLocation,
            String returnLocation,
            String paymentMethod,
            String notes,
            BookingQuote previewQuote,
            Callback<String> cb
    ) {
        if (!isLiveFirebase()) {
            List<BookedSlot> existing = DemoCustomerData.get().bookedSlots
                    .computeIfAbsent(v.getId(), k -> new ArrayList<>());
            if (PricingCalculator.hasConflict(pickupMs, returnMs, existing)) {
                cb.onError("Selected dates conflict with an existing reservation for this vehicle.");
                return;
            }
            String id = "demo-bk-" + UUID.randomUUID().toString().substring(0, 6);
            String code = "DR-2026-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.US);
            String initialStatus = DemoCustomerData.get().policy.isAutoConfirmBookings() ? "confirmed" : "pending";
            Booking b = new Booking();
            b.setId(id);
            b.setBookingCode(code);
            b.setUserId(currentUid());
            b.setCustomerName(DemoCustomerData.get().currentUser.getFullName());
            b.setCustomerEmail(DemoCustomerData.get().currentUser.getEmail());
            b.setVehicleId(v.getId());
            b.setVehicleTitle(v.getTitle());
            b.setVehicleImageUrl(v.getPrimaryImageUrl());
            b.setPickupLocation(pickupLocation);
            b.setReturnLocation(returnLocation);
            b.setPickupDateMs(pickupMs);
            b.setReturnDateMs(returnMs);
            b.setRentalDays(previewQuote.getRentalDays());
            b.setDailyRate(previewQuote.getDailyRate());
            b.setSubtotal(previewQuote.getSubtotal());
            b.setDiscountAmount(previewQuote.getDiscountAmount());
            b.setTaxRate(previewQuote.getTaxRate());
            b.setTaxAmount(previewQuote.getTaxAmount());
            b.setSecurityDeposit(previewQuote.getSecurityDeposit());
            b.setTotalAmount(previewQuote.getTotalAmount());
            b.setStatus(initialStatus);
            b.setPaymentStatus("cash_at_pickup".equals(paymentMethod) ? "pending" : "authorized");
            b.setNotes(notes);
            b.setCreatedAtMs(System.currentTimeMillis());

            DemoCustomerData.get().bookings.add(0, b);
            existing.add(new BookedSlot(id, pickupMs, returnMs, initialStatus));

            AppNotification n = new AppNotification();
            n.setId("demo-n-" + System.currentTimeMillis());
            n.setUserId(currentUid());
            n.setTitle("Booking Submitted");
            n.setBody("Reservation " + code + " for " + v.getTitle() + " is " + initialStatus + ".");
            n.setType("booking_update");
            n.setRelatedBookingId(id);
            n.setRead(false);
            n.setCreatedAtMs(System.currentTimeMillis());
            DemoCustomerData.get().notifications.add(0, n);

            cb.onSuccess(id);
            return;
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("vehicleId", v.getId());
        payload.put("pickupDateMs", pickupMs);
        payload.put("returnDateMs", returnMs);
        payload.put("pickupLocation", pickupLocation);
        payload.put("returnLocation", returnLocation);
        payload.put("paymentMethod", paymentMethod);
        payload.put("notes", notes != null ? notes : "");

        FirebaseFunctions.getInstance().getHttpsCallable("createBooking")
                .call(payload)
                .addOnSuccessListener(res -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> m = (Map<String, Object>) res.getData();
                    cb.onSuccess(String.valueOf(m.get("bookingId")));
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void fetchUserBookings(Callback<List<Booking>> cb) {
        if (!isLiveFirebase()) {
            cb.onSuccess(new ArrayList<>(DemoCustomerData.get().bookings));
            return;
        }
        FirebaseFirestore.getInstance().collection("bookings")
                .whereEqualTo("userId", currentUid())
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(qs -> {
                    List<Booking> list = new ArrayList<>();
                    for (DocumentSnapshot d : qs.getDocuments()) {
                        list.add(mapBooking(d));
                    }
                    cb.onSuccess(list);
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void fetchBookingById(String bookingId, Callback<Booking> cb) {
        if (!isLiveFirebase()) {
            for (Booking b : DemoCustomerData.get().bookings) {
                if (b.getId().equals(bookingId)) {
                    cb.onSuccess(b);
                    return;
                }
            }
            cb.onError("Booking not found");
            return;
        }
        FirebaseFirestore.getInstance().collection("bookings").document(bookingId)
                .get()
                .addOnSuccessListener(d -> {
                    if (!d.exists()) cb.onError("Booking not found");
                    else cb.onSuccess(mapBooking(d));
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void cancelBooking(String bookingId, String reason, Callback<Void> cb) {
        if (!isLiveFirebase()) {
            for (Booking b : DemoCustomerData.get().bookings) {
                if (b.getId().equals(bookingId)) {
                    double fee = PricingCalculator.calculateCancellationFee(
                            System.currentTimeMillis(), b.getPickupDateMs(),
                            b.getSubtotal(), b.getDiscountAmount(),
                            DemoCustomerData.get().policy.getFreeCancellationHours(),
                            DemoCustomerData.get().policy.getLateCancellationFeePercent());
                    b.setStatus("cancelled");
                    b.setCancellationReason(reason);
                    b.setCancellationFee(fee);
                    b.setPaymentStatus("refunded");
                    List<BookedSlot> slots = DemoCustomerData.get().bookedSlots.get(b.getVehicleId());
                    if (slots != null) slots.removeIf(s -> bookingId.equals(s.getBookingId()));
                    cb.onSuccess(null);
                    return;
                }
            }
            cb.onError("Booking not found.");
            return;
        }
        Map<String, Object> payload = new HashMap<>();
        payload.put("bookingId", bookingId);
        payload.put("nextStatus", "cancelled");
        payload.put("reason", reason != null ? reason : "Cancelled by customer");
        FirebaseFunctions.getInstance().getHttpsCallable("updateBookingStatus")
                .call(payload)
                .addOnSuccessListener(res -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    // ==================== NOTIFICATIONS & SUPPORT ====================
    public void fetchNotifications(Callback<List<AppNotification>> cb) {
        if (!isLiveFirebase()) {
            cb.onSuccess(new ArrayList<>(DemoCustomerData.get().notifications));
            return;
        }
        FirebaseFirestore.getInstance().collection("notifications")
                .whereIn("userId", Arrays.asList(currentUid(), "ALL"))
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .addOnSuccessListener(qs -> {
                    List<AppNotification> list = new ArrayList<>();
                    for (DocumentSnapshot d : qs.getDocuments()) {
                        AppNotification n = new AppNotification();
                        n.setId(d.getId());
                        n.setUserId(d.getString("userId"));
                        n.setTitle(d.getString("title"));
                        n.setBody(d.getString("body"));
                        n.setType(d.getString("type"));
                        n.setRelatedBookingId(d.getString("relatedBookingId"));
                        n.setRead(Boolean.TRUE.equals(d.getBoolean("read")));
                        Timestamp ts = d.getTimestamp("createdAt");
                        n.setCreatedAtMs(ts != null ? ts.toDate().getTime() : System.currentTimeMillis());
                        list.add(n);
                    }
                    cb.onSuccess(list);
                })
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void markNotificationRead(String notificationId) {
        if (!isLiveFirebase()) {
            for (AppNotification n : DemoCustomerData.get().notifications) {
                if (n.getId().equals(notificationId)) n.setRead(true);
            }
            return;
        }
        FirebaseFirestore.getInstance().collection("notifications").document(notificationId)
                .update("read", true);
    }

    public void submitSupportTicket(String subject, String message, String bookingCode, Callback<Void> cb) {
        if (!isLiveFirebase()) {
            cb.onSuccess(null);
            return;
        }
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u == null) {
            cb.onError("Please sign in first.");
            return;
        }
        DocumentReference ref = FirebaseFirestore.getInstance().collection("support_tickets").document();
        Map<String, Object> ticket = new HashMap<>();
        ticket.put("id", ref.getId());
        ticket.put("userId", u.getUid());
        ticket.put("userEmail", u.getEmail() != null ? u.getEmail() : "");
        ticket.put("subject", subject);
        ticket.put("message", message);
        ticket.put("bookingCode", bookingCode != null ? bookingCode : "");
        ticket.put("status", "open");
        ticket.put("createdAt", FieldValue.serverTimestamp());
        ref.set(ticket)
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    // ==================== MAPPERS ====================
    private UserProfile mapUser(DocumentSnapshot d) {
        UserProfile p = new UserProfile();
        p.setUid(d.getId());
        p.setEmail(d.getString("email"));
        p.setFullName(d.getString("fullName"));
        p.setPhone(d.getString("phone"));
        p.setAddress(d.getString("address"));
        if (d.getString("city") != null) p.setCity(d.getString("city"));
        if (d.getString("district") != null) p.setDistrict(d.getString("district"));
        if (d.getString("state") != null) p.setState(d.getString("state"));
        if (d.getString("pinCode") != null) p.setPinCode(d.getString("pinCode"));
        if (d.getString("preferredCurrency") != null) p.setPreferredCurrency(d.getString("preferredCurrency"));
        if (d.getString("timezone") != null) p.setTimezone(d.getString("timezone"));
        if (d.getString("locale") != null) p.setLocale(d.getString("locale"));
        p.setDriverLicenseNumber(d.getString("driverLicenseNumber"));
        p.setDriverLicenseExpiry(d.getString("driverLicenseExpiry"));
        p.setLicenseVerified(Boolean.TRUE.equals(d.getBoolean("licenseVerified")));
        p.setAccountStatus(d.getString("accountStatus"));
        p.setAvatarUrl(d.getString("avatarUrl"));
        Long tb = d.getLong("totalBookings");
        p.setTotalBookings(tb != null ? tb.intValue() : 0);
        Double ts = d.getDouble("totalSpent");
        p.setTotalSpent(ts != null ? ts : 0.0);
        return p;
    }

    private Vehicle mapVehicle(DocumentSnapshot d) {
        Vehicle v = new Vehicle();
        v.setId(d.getId());
        v.setMake(d.getString("make"));
        v.setModel(d.getString("model"));
        Long yr = d.getLong("year");
        v.setYear(yr != null ? yr.intValue() : 2025);
        v.setTitle(d.getString("title"));
        v.setCategoryId(d.getString("categoryId"));
        v.setCategoryName(d.getString("categoryName"));
        Double rate = d.getDouble("dailyRate");
        v.setDailyRate(rate != null ? rate : 0);
        Double dep = d.getDouble("securityDeposit");
        v.setSecurityDeposit(dep != null ? dep : 0);
        v.setTransmission(d.getString("transmission"));
        v.setFuelType(d.getString("fuelType"));
        Long seats = d.getLong("seats");
        v.setSeats(seats != null ? seats.intValue() : 5);
        Long doors = d.getLong("doors");
        v.setDoors(doors != null ? doors.intValue() : 4);
        Double mil = d.getDouble("mileageKm");
        v.setMileageKm(mil != null ? mil : 0);
        v.setLicensePlate(d.getString("licensePlate"));
        v.setColor(d.getString("color"));
        v.setLocation(d.getString("location"));
        v.setDescription(d.getString("description"));
        v.setStatus(d.getString("status"));
        Double rat = d.getDouble("rating");
        v.setRating(rat != null ? rat : 5.0);
        Long rev = d.getLong("reviewCount");
        v.setReviewCount(rev != null ? rev.intValue() : 0);
        v.setArchived(Boolean.TRUE.equals(d.getBoolean("archived")));
        v.setFeatures(readStrList(d.get("features")));
        v.setImageUrls(readStrList(d.get("imageUrls")));
        return v;
    }

    private Booking mapBooking(DocumentSnapshot d) {
        Booking b = new Booking();
        b.setId(d.getId());
        b.setBookingCode(d.getString("bookingCode"));
        b.setUserId(d.getString("userId"));
        b.setCustomerName(d.getString("customerName"));
        b.setCustomerEmail(d.getString("customerEmail"));
        b.setCustomerPhone(d.getString("customerPhone"));
        b.setVehicleId(d.getString("vehicleId"));
        b.setVehicleTitle(d.getString("vehicleTitle"));
        b.setVehicleImageUrl(d.getString("vehicleImageUrl"));
        b.setPickupLocation(d.getString("pickupLocation"));
        b.setReturnLocation(d.getString("returnLocation"));
        Timestamp pd = d.getTimestamp("pickupDate");
        Timestamp rd = d.getTimestamp("returnDate");
        Timestamp cd = d.getTimestamp("createdAt");
        b.setPickupDateMs(pd != null ? pd.toDate().getTime() : 0);
        b.setReturnDateMs(rd != null ? rd.toDate().getTime() : 0);
        b.setCreatedAtMs(cd != null ? cd.toDate().getTime() : 0);
        Long days = d.getLong("rentalDays");
        b.setRentalDays(days != null ? days.intValue() : 1);
        b.setDailyRate(dblOrZero(d.getDouble("dailyRate")));
        b.setSubtotal(dblOrZero(d.getDouble("subtotal")));
        b.setDiscountAmount(dblOrZero(d.getDouble("discountAmount")));
        b.setTaxRate(dblOrZero(d.getDouble("taxRate")));
        b.setTaxAmount(dblOrZero(d.getDouble("taxAmount")));
        b.setSecurityDeposit(dblOrZero(d.getDouble("securityDeposit")));
        b.setTotalAmount(dblOrZero(d.getDouble("totalAmount")));
        b.setStatus(d.getString("status"));
        b.setPaymentStatus(d.getString("paymentStatus"));
        b.setNotes(d.getString("notes"));
        b.setRejectionReason(d.getString("rejectionReason"));
        b.setCancellationReason(d.getString("cancellationReason"));
        b.setCancellationFee(dblOrZero(d.getDouble("cancellationFee")));
        return b;
    }

    private List<String> readStrList(Object raw) {
        List<String> out = new ArrayList<>();
        if (raw instanceof List<?>) {
            for (Object o : (List<?>) raw) {
                if (o != null) out.add(o.toString());
            }
        }
        return out;
    }

    private double dblOrZero(Double v) { return v != null ? v : 0.0; }
    private int numInt(Map<String, Object> m, String key, int def) {
        Object v = m.get(key);
        return v instanceof Number ? ((Number) v).intValue() : def;
    }
    private double numDbl(Map<String, Object> m, String key, double def) {
        Object v = m.get(key);
        return v instanceof Number ? ((Number) v).doubleValue() : def;
    }
}
