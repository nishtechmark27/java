package com.driverent.customer.data;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;

import com.driverent.customer.DriveRentApplication;
import com.driverent.customer.model.*;
import com.driverent.customer.util.PricingCalculator;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Unified Customer Repository connecting to Supabase Auth, PostgREST, Storage, and PostgreSQL RPCs,
 * with a clearly labeled Demo Preview fallback when operating offline / before SQL migrations are applied.
 */
public class DriveRentRepository {
    private static DriveRentRepository instance;
    private final SupabaseClient client = new SupabaseClient();
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private volatile boolean demoPreview = !DriveRentApplication.isSupabaseConfigured();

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

    public boolean isLiveSupabase() {
        return DriveRentApplication.isSupabaseConfigured() && !demoPreview;
    }

    public void setDemoPreview(boolean demo) {
        this.demoPreview = demo;
    }

    public boolean isLoggedIn() {
        if (!isLiveSupabase()) return DemoCustomerData.get().currentUser != null;
        return client.isSignedIn();
    }

    public String currentUid() {
        if (!isLiveSupabase()) {
            return DemoCustomerData.get().currentUser != null ? DemoCustomerData.get().currentUser.getUid() : "demo-customer";
        }
        return client.getUid();
    }

    // ==================== AUTH ====================
    public void login(String email, String password, Callback<UserProfile> cb) {
        executor.execute(() -> {
            try {
                demoPreview = false;
                client.signIn(email, password);
                fetchCurrentUserProfileSync(cb);
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
        });
    }

    public void register(String fullName, String email, String phone, String password, Callback<UserProfile> cb) {
        executor.execute(() -> {
            try {
                demoPreview = false;
                client.signUp(fullName, email, phone, password);
                fetchCurrentUserProfileSync(cb);
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
        });
    }

    public void sendPasswordReset(String email, Callback<Void> cb) {
        executor.execute(() -> {
            try {
                client.recoverPassword(email);
                cb.onSuccess(null);
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
        });
    }

    public void logout() {
        client.clearSession();
    }

    // ==================== PROFILE ====================
    public void fetchCurrentUserProfile(Callback<UserProfile> cb) {
        if (!isLiveSupabase()) {
            cb.onSuccess(DemoCustomerData.get().currentUser);
            return;
        }
        executor.execute(() -> fetchCurrentUserProfileSync(cb));
    }

    private void fetchCurrentUserProfileSync(Callback<UserProfile> cb) {
        try {
            List<Map<String, Object>> rows = client.select("profiles", "id=eq." + client.getUid() + "&limit=1");
            UserProfile p = rows.isEmpty() ? new UserProfile() : mapUser(rows.get(0));
            if (p.getUid() == null || p.getUid().isEmpty()) p.setUid(client.getUid());
            if (p.getEmail() == null || p.getEmail().isEmpty()) p.setEmail(client.getEmail());
            cb.onSuccess(p);
        } catch (Exception e) {
            cb.onError(e.getMessage());
        }
    }

    public void updateUserProfile(UserProfile profile, Callback<Void> cb) {
        if (!isLiveSupabase()) {
            DemoCustomerData.get().currentUser = profile;
            cb.onSuccess(null);
            return;
        }
        executor.execute(() -> {
            try {
                Map<String, Object> updates = new HashMap<>();
                updates.put("full_name", profile.getFullName());
                updates.put("phone", profile.getPhone() != null ? profile.getPhone() : "+91 ");
                updates.put("address", profile.getAddress() != null ? profile.getAddress() : "");
                updates.put("city", profile.getCity() != null ? profile.getCity() : "Sullia");
                updates.put("district", profile.getDistrict() != null ? profile.getDistrict() : "Dakshina Kannada");
                updates.put("state", profile.getState() != null ? profile.getState() : "Karnataka");
                updates.put("pin_code", profile.getPinCode() != null ? profile.getPinCode() : "574239");
                updates.put("preferred_currency", profile.getPreferredCurrency() != null ? profile.getPreferredCurrency() : "INR");
                updates.put("timezone", profile.getTimezone() != null ? profile.getTimezone() : "Asia/Kolkata");
                updates.put("locale", profile.getLocale() != null ? profile.getLocale() : "en-IN");
                updates.put("driver_license_number", profile.getDriverLicenseNumber() != null ? profile.getDriverLicenseNumber() : "");
                updates.put("driver_license_expiry", profile.getDriverLicenseExpiry() != null ? profile.getDriverLicenseExpiry() : "");
                updates.put("updated_at", Instant.now().toString());
                client.patch("profiles", "id=eq." + currentUid(), updates);
                cb.onSuccess(null);
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
        });
    }

    public void uploadAvatar(Uri imageUri, Callback<String> cb) {
        if (!isLiveSupabase()) {
            String local = imageUri.toString();
            DemoCustomerData.get().currentUser.setAvatarUrl(local);
            cb.onSuccess(local);
            return;
        }
        executor.execute(() -> {
            try {
                Context ctx = DriveRentApplication.getAppContext();
                if (ctx == null) throw new IllegalStateException("App context unavailable.");
                ContentResolver cr = ctx.getContentResolver();
                byte[] bytes;
                try (InputStream is = cr.openInputStream(imageUri);
                     ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
                    if (is == null) throw new IllegalStateException("Unable to read selected image.");
                    byte[] buf = new byte[8192];
                    int read;
                    while ((read = is.read(buf)) != -1) bos.write(buf, 0, read);
                    bytes = bos.toByteArray();
                }
                String path = currentUid() + "/avatar_" + System.currentTimeMillis() + ".jpg";
                String url = client.uploadBytes("user-avatars", path, bytes, "image/jpeg");
                client.patch("profiles", "id=eq." + currentUid(), Map.of("avatar_url", url, "updated_at", Instant.now().toString()));
                cb.onSuccess(url);
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
        });
    }

    // ==================== CATEGORIES & VEHICLES ====================
    public void fetchCategories(Callback<List<Category>> cb) {
        if (!isLiveSupabase()) {
            cb.onSuccess(new ArrayList<>(DemoCustomerData.get().categories));
            return;
        }
        executor.execute(() -> {
            try {
                List<Map<String, Object>> rows = client.select("categories", "active=eq.true&order=sort_order.asc");
                List<Category> list = new ArrayList<>();
                for (Map<String, Object> m : rows) {
                    Category c = new Category();
                    c.setId(str(m, "id"));
                    c.setName(str(m, "name"));
                    c.setDescription(str(m, "description"));
                    c.setSortOrder(intVal(m, "sort_order", 1));
                    c.setDepositMultiplier(dblVal(m, "deposit_multiplier", 1.0));
                    c.setActive(boolVal(m, "active", true));
                    list.add(c);
                }
                cb.onSuccess(list);
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
        });
    }

    public void fetchVehicles(Callback<List<Vehicle>> cb) {
        if (!isLiveSupabase()) {
            cb.onSuccess(new ArrayList<>(DemoCustomerData.get().vehicles));
            return;
        }
        executor.execute(() -> {
            try {
                List<Map<String, Object>> rows = client.select("vehicles", "archived=eq.false&order=title.asc");
                List<Vehicle> list = new ArrayList<>();
                for (Map<String, Object> m : rows) list.add(mapVehicle(m));
                cb.onSuccess(list);
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
        });
    }

    public void fetchBookedSlots(String vehicleId, Callback<List<BookedSlot>> cb) {
        if (!isLiveSupabase()) {
            List<BookedSlot> slots = DemoCustomerData.get().bookedSlots.getOrDefault(vehicleId, new ArrayList<>());
            cb.onSuccess(new ArrayList<>(slots));
            return;
        }
        executor.execute(() -> {
            try {
                List<Map<String, Object>> rows = client.select("booked_slots", "vehicle_id=eq." + vehicleId);
                List<BookedSlot> list = new ArrayList<>();
                for (Map<String, Object> m : rows) {
                    long p = parseIsoMs(str(m, "pickup_date"));
                    long r = parseIsoMs(str(m, "return_date"));
                    if (p > 0 && r > 0) {
                        list.add(new BookedSlot(str(m, "booking_id"), p, r, str(m, "status")));
                    }
                }
                cb.onSuccess(list);
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
        });
    }

    @SuppressWarnings("unchecked")
    public void fetchBookingPolicy(Callback<BookingPolicy> cb) {
        if (!isLiveSupabase()) {
            cb.onSuccess(DemoCustomerData.get().policy);
            return;
        }
        executor.execute(() -> {
            BookingPolicy policy = new BookingPolicy();
            try {
                List<Map<String, Object>> rows = client.select("settings", "");
                for (Map<String, Object> row : rows) {
                    String id = str(row, "id");
                    Object rawData = row.get("data");
                    if (!(rawData instanceof Map<?, ?>)) continue;
                    Map<String, Object> d = (Map<String, Object>) rawData;
                    if ("pricing".equals(id)) {
                        policy.setTaxRate(dblVal(d, "taxRate", 0.18));
                        policy.setWeeklyDiscountPercent(dblVal(d, "weeklyDiscountPercent", 10.0));
                        if (!str(d, "currency").isEmpty()) policy.setCurrency(str(d, "currency"));
                    } else if ("bookingPolicy".equals(id)) {
                        policy.setAutoConfirmBookings(boolVal(d, "autoConfirmBookings", false));
                        policy.setFreeCancellationHours(intVal(d, "freeCancellationHours", 24));
                        policy.setLateCancellationFeePercent(dblVal(d, "lateCancellationFeePercent", 20.0));
                        policy.setMaxRentalDays(intVal(d, "maxRentalDays", 60));
                    } else if ("company".equals(id)) {
                        List<String> locs = strList(d, "pickupLocations");
                        if (!locs.isEmpty()) policy.setPickupLocations(locs);
                    }
                }
                cb.onSuccess(policy);
            } catch (Exception e) {
                cb.onSuccess(policy);
            }
        });
    }

    // ==================== QUOTE & BOOKINGS ====================
    public void calculateQuote(Vehicle v, long pickupMs, long returnMs, double depositMultiplier, Callback<BookingQuote> cb) {
        if (!isLiveSupabase()) {
            try {
                cb.onSuccess(PricingCalculator.calculateQuote(
                        v.getDailyRate(), v.getSecurityDeposit(), pickupMs, returnMs,
                        DemoCustomerData.get().policy, depositMultiplier));
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
            return;
        }
        executor.execute(() -> {
            try {
                Map<String, Object> params = new HashMap<>();
                params.put("p_vehicle_id", v.getId());
                params.put("p_pickup_date", Instant.ofEpochMilli(pickupMs).toString());
                params.put("p_return_date", Instant.ofEpochMilli(returnMs).toString());
                Map<String, Object> m = client.rpc("calculate_booking_quote", params);

                BookingQuote q = new BookingQuote();
                q.setRentalDays(intVal(m, "rentalDays", 1));
                q.setDailyRate(dblVal(m, "dailyRate", v.getDailyRate()));
                q.setSubtotal(dblVal(m, "subtotal", 0));
                q.setDiscountAmount(dblVal(m, "discountAmount", 0));
                q.setTaxRate(dblVal(m, "taxRate", 0.18));
                q.setTaxAmount(dblVal(m, "taxAmount", 0));
                q.setSecurityDeposit(dblVal(m, "securityDeposit", 0));
                q.setTotalAmount(dblVal(m, "totalAmount", 0));
                q.setAutoConfirmBookings(boolVal(m, "autoConfirmBookings", false));
                q.setFreeCancellationHours(intVal(m, "freeCancellationHours", 24));
                q.setLateCancellationFeePercent(dblVal(m, "lateCancellationFeePercent", 20.0));
                cb.onSuccess(q);
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
        });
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
        if (!isLiveSupabase()) {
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
            cb.onSuccess(id);
            return;
        }

        executor.execute(() -> {
            try {
                Map<String, Object> params = new HashMap<>();
                params.put("p_vehicle_id", v.getId());
                params.put("p_pickup_date", Instant.ofEpochMilli(pickupMs).toString());
                params.put("p_return_date", Instant.ofEpochMilli(returnMs).toString());
                params.put("p_pickup_location", pickupLocation);
                params.put("p_return_location", returnLocation);
                params.put("p_payment_method", paymentMethod);
                params.put("p_notes", notes != null ? notes : "");
                Map<String, Object> res = client.rpc("create_booking", params);
                cb.onSuccess(str(res, "bookingId"));
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
        });
    }

    public void fetchUserBookings(Callback<List<Booking>> cb) {
        if (!isLiveSupabase()) {
            cb.onSuccess(new ArrayList<>(DemoCustomerData.get().bookings));
            return;
        }
        executor.execute(() -> {
            try {
                List<Map<String, Object>> rows = client.select(
                        "bookings", "user_id=eq." + currentUid() + "&order=created_at.desc");
                List<Booking> list = new ArrayList<>();
                for (Map<String, Object> m : rows) list.add(mapBooking(m));
                cb.onSuccess(list);
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
        });
    }

    public void fetchBookingById(String bookingId, Callback<Booking> cb) {
        if (!isLiveSupabase()) {
            for (Booking b : DemoCustomerData.get().bookings) {
                if (b.getId().equals(bookingId)) { cb.onSuccess(b); return; }
            }
            cb.onError("Booking not found");
            return;
        }
        executor.execute(() -> {
            try {
                List<Map<String, Object>> rows = client.select("bookings", "id=eq." + bookingId + "&limit=1");
                if (rows.isEmpty()) cb.onError("Booking not found");
                else cb.onSuccess(mapBooking(rows.get(0)));
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
        });
    }

    public void cancelBooking(String bookingId, String reason, Callback<Void> cb) {
        if (!isLiveSupabase()) {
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
        executor.execute(() -> {
            try {
                client.rpc("update_booking_status", Map.of(
                        "p_booking_id", bookingId,
                        "p_next_status", "cancelled",
                        "p_reason", reason != null ? reason : "Cancelled by customer"
                ));
                cb.onSuccess(null);
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
        });
    }

    // ==================== NOTIFICATIONS & SUPPORT ====================
    public void fetchNotifications(Callback<List<AppNotification>> cb) {
        if (!isLiveSupabase()) {
            cb.onSuccess(new ArrayList<>(DemoCustomerData.get().notifications));
            return;
        }
        executor.execute(() -> {
            try {
                List<Map<String, Object>> rows = client.select(
                        "notifications",
                        "or=(user_id.eq." + currentUid() + ",user_id.eq.ALL)&order=created_at.desc&limit=50");
                List<AppNotification> list = new ArrayList<>();
                for (Map<String, Object> m : rows) {
                    AppNotification n = new AppNotification();
                    n.setId(str(m, "id"));
                    n.setUserId(str(m, "user_id"));
                    n.setTitle(str(m, "title"));
                    n.setBody(str(m, "body"));
                    n.setType(str(m, "type"));
                    n.setRelatedBookingId(str(m, "related_booking_id"));
                    n.setRead(boolVal(m, "read", false));
                    n.setCreatedAtMs(parseIsoMs(str(m, "created_at")));
                    list.add(n);
                }
                cb.onSuccess(list);
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
        });
    }

    public void markNotificationRead(String notificationId) {
        if (!isLiveSupabase()) {
            for (AppNotification n : DemoCustomerData.get().notifications) {
                if (n.getId().equals(notificationId)) n.setRead(true);
            }
            return;
        }
        executor.execute(() -> {
            try {
                client.patch("notifications", "id=eq." + notificationId, Map.of("read", true));
            } catch (Exception ignored) {}
        });
    }

    public void submitSupportTicket(String subject, String message, String bookingCode, Callback<Void> cb) {
        if (!isLiveSupabase()) {
            cb.onSuccess(null);
            return;
        }
        executor.execute(() -> {
            try {
                if (!client.isSignedIn()) throw new IllegalStateException("Please sign in first.");
                Map<String, Object> ticket = new HashMap<>();
                ticket.put("user_id", currentUid());
                ticket.put("user_email", client.getEmail());
                ticket.put("subject", subject);
                ticket.put("message", message);
                ticket.put("booking_code", bookingCode != null ? bookingCode : "");
                ticket.put("status", "open");
                client.insert("support_tickets", ticket);
                cb.onSuccess(null);
            } catch (Exception e) {
                cb.onError(e.getMessage());
            }
        });
    }

    // ==================== MAPPERS ====================
    private UserProfile mapUser(Map<String, Object> d) {
        UserProfile p = new UserProfile();
        p.setUid(str(d, "id"));
        p.setEmail(str(d, "email"));
        p.setFullName(str(d, "full_name"));
        p.setPhone(str(d, "phone"));
        p.setAddress(str(d, "address"));
        if (!str(d, "city").isEmpty()) p.setCity(str(d, "city"));
        if (!str(d, "district").isEmpty()) p.setDistrict(str(d, "district"));
        if (!str(d, "state").isEmpty()) p.setState(str(d, "state"));
        if (!str(d, "pin_code").isEmpty()) p.setPinCode(str(d, "pin_code"));
        if (!str(d, "preferred_currency").isEmpty()) p.setPreferredCurrency(str(d, "preferred_currency"));
        if (!str(d, "timezone").isEmpty()) p.setTimezone(str(d, "timezone"));
        if (!str(d, "locale").isEmpty()) p.setLocale(str(d, "locale"));
        p.setDriverLicenseNumber(str(d, "driver_license_number"));
        p.setDriverLicenseExpiry(str(d, "driver_license_expiry"));
        p.setLicenseVerified(boolVal(d, "license_verified", false));
        p.setAccountStatus(str(d, "account_status"));
        p.setAvatarUrl(str(d, "avatar_url"));
        p.setTotalBookings(intVal(d, "total_bookings", 0));
        p.setTotalSpent(dblVal(d, "total_spent", 0));
        return p;
    }

    private Vehicle mapVehicle(Map<String, Object> d) {
        Vehicle v = new Vehicle();
        v.setId(str(d, "id"));
        v.setMake(str(d, "make"));
        v.setModel(str(d, "model"));
        v.setYear(intVal(d, "year", 2025));
        v.setTitle(str(d, "title"));
        v.setCategoryId(str(d, "category_id"));
        v.setCategoryName(str(d, "category_name"));
        v.setDailyRate(dblVal(d, "daily_rate", 0));
        v.setSecurityDeposit(dblVal(d, "security_deposit", 0));
        v.setTransmission(str(d, "transmission"));
        v.setFuelType(str(d, "fuel_type"));
        v.setSeats(intVal(d, "seats", 5));
        v.setDoors(intVal(d, "doors", 4));
        v.setMileageKm(dblVal(d, "mileage_km", 0));
        v.setLicensePlate(str(d, "license_plate"));
        v.setColor(str(d, "color"));
        v.setLocation(str(d, "location"));
        v.setDescription(str(d, "description"));
        v.setStatus(str(d, "status"));
        v.setRating(dblVal(d, "rating", 5.0));
        v.setReviewCount(intVal(d, "review_count", 0));
        v.setArchived(boolVal(d, "archived", false));
        v.setFeatures(strList(d, "features"));
        v.setImageUrls(strList(d, "image_urls"));
        return v;
    }

    private Booking mapBooking(Map<String, Object> d) {
        Booking b = new Booking();
        b.setId(str(d, "id"));
        b.setBookingCode(str(d, "booking_code"));
        b.setUserId(str(d, "user_id"));
        b.setCustomerName(str(d, "customer_name"));
        b.setCustomerEmail(str(d, "customer_email"));
        b.setCustomerPhone(str(d, "customer_phone"));
        b.setVehicleId(str(d, "vehicle_id"));
        b.setVehicleTitle(str(d, "vehicle_title"));
        b.setVehicleImageUrl(str(d, "vehicle_image_url"));
        b.setPickupLocation(str(d, "pickup_location"));
        b.setReturnLocation(str(d, "return_location"));
        b.setPickupDateMs(parseIsoMs(str(d, "pickup_date")));
        b.setReturnDateMs(parseIsoMs(str(d, "return_date")));
        b.setCreatedAtMs(parseIsoMs(str(d, "created_at")));
        b.setRentalDays(intVal(d, "rental_days", 1));
        b.setDailyRate(dblVal(d, "daily_rate", 0));
        b.setSubtotal(dblVal(d, "subtotal", 0));
        b.setDiscountAmount(dblVal(d, "discount_amount", 0));
        b.setTaxRate(dblVal(d, "tax_rate", 0.18));
        b.setTaxAmount(dblVal(d, "tax_amount", 0));
        b.setSecurityDeposit(dblVal(d, "security_deposit", 0));
        b.setTotalAmount(dblVal(d, "total_amount", 0));
        b.setStatus(str(d, "status"));
        b.setPaymentStatus(str(d, "payment_status"));
        b.setNotes(str(d, "notes"));
        b.setRejectionReason(str(d, "rejection_reason"));
        b.setCancellationReason(str(d, "cancellation_reason"));
        b.setCancellationFee(dblVal(d, "cancellation_fee", 0));
        return b;
    }

    private static String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v == null ? "" : String.valueOf(v);
    }

    private static int intVal(Map<String, Object> m, String key, int def) {
        Object v = m.get(key);
        return v instanceof Number ? ((Number) v).intValue() : def;
    }

    private static double dblVal(Map<String, Object> m, String key, double def) {
        Object v = m.get(key);
        return v instanceof Number ? ((Number) v).doubleValue() : def;
    }

    private static boolean boolVal(Map<String, Object> m, String key, boolean def) {
        Object v = m.get(key);
        return v instanceof Boolean ? (Boolean) v : def;
    }

    private static List<String> strList(Map<String, Object> m, String key) {
        List<String> out = new ArrayList<>();
        Object raw = m.get(key);
        if (raw instanceof List<?>) {
            for (Object o : (List<?>) raw) if (o != null) out.add(o.toString());
        }
        return out;
    }

    private static long parseIsoMs(String iso) {
        if (iso == null || iso.isEmpty()) return 0;
        try { return Instant.parse(iso).toEpochMilli(); } catch (Exception ignored) {}
        try { return java.time.OffsetDateTime.parse(iso).toInstant().toEpochMilli(); } catch (Exception ignored) {}
        return 0;
    }
}
