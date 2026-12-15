package com.driverent.admin.service;

import com.driverent.admin.config.SupabaseConfig;
import com.driverent.admin.model.*;
import com.driverent.admin.supabase.*;

import java.io.File;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static com.driverent.admin.supabase.SupabaseRestClient.*;

/**
 * Unified service layer for DriveRent Admin Desktop.
 * Routes all operations to live Supabase (GoTrue Auth, PostgREST, Storage, PostgreSQL RPCs)
 * when authenticated, or to the clearly labeled Demo Preview store.
 */
public class DriveRentService {
    private final SupabaseConfig config;
    private final SupabaseAuthClient authClient;
    private final SupabaseRestClient restClient;
    private final SupabaseStorageClient storageClient;
    private final DemoDataStore demoStore = new DemoDataStore();
    private final ExecutorService executor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "driverent-worker");
        t.setDaemon(true);
        return t;
    });

    private volatile AdminUser currentAdmin;

    public DriveRentService(SupabaseConfig config) {
        this.config = config;
        this.authClient = new SupabaseAuthClient(config);
        this.restClient = new SupabaseRestClient(config, authClient);
        this.storageClient = new SupabaseStorageClient(config, authClient);
    }

    public AdminUser getCurrentAdmin() { return currentAdmin; }
    public boolean isDemoMode() { return currentAdmin == null || currentAdmin.isDemoMode(); }
    public SupabaseConfig getConfig() { return config; }

    public CompletableFuture<AdminUser> signIn(String email, String password) {
        return CompletableFuture.supplyAsync(() -> {
            if (!config.isConfigured()) {
                throw new IllegalStateException("Supabase URL & Publishable Key are not configured yet.");
            }
            AdminUser admin = authClient.signInAndVerifyAdmin(email, password);
            this.currentAdmin = admin;
            return admin;
        }, executor);
    }

    public AdminUser enterDemoPreview() {
        AdminUser demo = new AdminUser();
        demo.setUid("demo-admin");
        demo.setEmail("admin@driverent.in");
        demo.setDisplayName("Alex Morgan (Demo)");
        demo.setRole("super_admin");
        demo.setActive(true);
        demo.setDemoMode(true);
        this.currentAdmin = demo;
        return demo;
    }

    public void signOut() {
        this.currentAdmin = null;
    }

    public CompletableFuture<Void> sendPasswordReset(String email) {
        return CompletableFuture.runAsync(() -> authClient.sendPasswordResetEmail(email), executor);
    }

    // ==================== VEHICLES ====================
    public CompletableFuture<List<Vehicle>> listVehicles() {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) return new ArrayList<>(demoStore.vehicles);
            return restClient.selectTable("vehicles", "order=title.asc", currentAdmin).stream()
                    .map(DriveRentService::mapVehicle)
                    .toList();
        }, executor);
    }

    public CompletableFuture<Void> saveVehicle(Vehicle v, boolean isCreate) {
        return CompletableFuture.runAsync(() -> {
            if (v.getId() == null || v.getId().isBlank()) {
                v.setId("veh-" + UUID.randomUUID().toString().substring(0, 8));
            }
            if (v.getTitle() == null || v.getTitle().isBlank()) {
                v.setTitle(v.getYear() + " " + v.getMake() + " " + v.getModel());
            }
            if (isDemoMode()) {
                demoStore.vehicles.removeIf(x -> x.getId().equals(v.getId()));
                v.setUpdatedAt(Instant.now());
                if (v.getCreatedAt() == null) v.setCreatedAt(Instant.now());
                demoStore.vehicles.add(0, v);
                addDemoAudit(isCreate ? "VEHICLE_CREATED" : "VEHICLE_UPDATED", "vehicle", v.getId(),
                        (isCreate ? "Added " : "Updated ") + v.getTitle());
                return;
            }
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("id", v.getId());
            data.put("make", v.getMake());
            data.put("model", v.getModel());
            data.put("year", v.getYear());
            data.put("title", v.getTitle());
            data.put("category_id", v.getCategoryId());
            data.put("category_name", v.getCategoryName());
            data.put("daily_rate", v.getDailyRate());
            data.put("security_deposit", v.getSecurityDeposit());
            data.put("transmission", v.getTransmission());
            data.put("fuel_type", v.getFuelType());
            data.put("seats", v.getSeats());
            data.put("doors", v.getDoors());
            data.put("luggage_capacity", v.getLuggageCapacity());
            data.put("mileage_km", v.getMileageKm());
            data.put("license_plate", v.getLicensePlate());
            data.put("vin", v.getVin() != null ? v.getVin() : "");
            data.put("color", v.getColor() != null ? v.getColor() : "");
            data.put("location", v.getLocation());
            data.put("description", v.getDescription() != null ? v.getDescription() : "");
            data.put("features", v.getFeatures());
            data.put("image_urls", v.getImageUrls());
            data.put("status", v.getStatus());
            data.put("rating", v.getRating());
            data.put("review_count", v.getReviewCount());
            data.put("archived", v.isArchived());
            data.put("updated_at", Instant.now().toString());
            restClient.upsertRow("vehicles", data, currentAdmin);
        }, executor);
    }

    public CompletableFuture<Void> archiveVehicle(Vehicle v, boolean archive) {
        v.setArchived(archive);
        v.setStatus(archive ? "archived" : "available");
        return saveVehicle(v, false);
    }

    public CompletableFuture<Void> deleteVehicle(String vehicleId) {
        return CompletableFuture.runAsync(() -> {
            if (isDemoMode()) {
                boolean hasActive = demoStore.bookings.stream().anyMatch(b ->
                        b.getVehicleId().equals(vehicleId) &&
                        List.of("pending", "confirmed", "active").contains(b.getStatus()));
                if (hasActive) {
                    throw new IllegalStateException("Cannot delete vehicle with pending, confirmed, or active bookings. Archive it instead.");
                }
                demoStore.vehicles.removeIf(v -> v.getId().equals(vehicleId));
                addDemoAudit("VEHICLE_DELETED", "vehicle", vehicleId, "Deleted vehicle " + vehicleId);
                return;
            }
            restClient.deleteById("vehicles", vehicleId, currentAdmin);
        }, executor);
    }

    public CompletableFuture<String> uploadVehicleImage(File file, String vehicleId) {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) {
                return file.toURI().toString();
            }
            return storageClient.uploadVehicleImage(file, vehicleId, currentAdmin);
        }, executor);
    }

    // ==================== CATEGORIES ====================
    public CompletableFuture<List<Category>> listCategories() {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) return new ArrayList<>(demoStore.categories);
            return restClient.selectTable("categories", "order=sort_order.asc", currentAdmin).stream()
                    .map(DriveRentService::mapCategory)
                    .toList();
        }, executor);
    }

    public CompletableFuture<Void> saveCategory(Category c, boolean isCreate) {
        return CompletableFuture.runAsync(() -> {
            if (c.getId() == null || c.getId().isBlank()) {
                c.setId(c.getName().toLowerCase().replaceAll("[^a-z0-9]+", "-"));
            }
            if (isDemoMode()) {
                demoStore.categories.removeIf(x -> x.getId().equals(c.getId()));
                demoStore.categories.add(c);
                demoStore.categories.sort(Comparator.comparingInt(Category::getSortOrder));
                addDemoAudit(isCreate ? "CATEGORY_CREATED" : "CATEGORY_UPDATED", "category", c.getId(), "Saved category " + c.getName());
                return;
            }
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("id", c.getId());
            data.put("name", c.getName());
            data.put("description", c.getDescription() != null ? c.getDescription() : "");
            data.put("icon_name", c.getIconName() != null ? c.getIconName() : "directions_car");
            data.put("sort_order", c.getSortOrder());
            data.put("deposit_multiplier", c.getDepositMultiplier());
            data.put("active", c.isActive());
            data.put("updated_at", Instant.now().toString());
            restClient.upsertRow("categories", data, currentAdmin);
        }, executor);
    }

    // ==================== BOOKINGS ====================
    public CompletableFuture<List<Booking>> listBookings() {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) return new ArrayList<>(demoStore.bookings);
            return restClient.selectTable("bookings", "order=created_at.desc", currentAdmin).stream()
                    .map(DriveRentService::mapBooking)
                    .toList();
        }, executor);
    }

    public CompletableFuture<Void> updateBookingStatus(String bookingId, String nextStatus, String reason) {
        return CompletableFuture.runAsync(() -> {
            if (isDemoMode()) {
                Booking b = demoStore.bookings.stream().filter(x -> x.getId().equals(bookingId)).findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
                b.setStatus(nextStatus);
                b.setUpdatedAt(Instant.now());
                if ("rejected".equals(nextStatus)) b.setRejectionReason(reason);
                if ("cancelled".equals(nextStatus)) b.setCancellationReason(reason);
                demoStore.vehicles.stream().filter(v -> v.getId().equals(b.getVehicleId())).findFirst().ifPresent(v -> {
                    if ("active".equals(nextStatus)) v.setStatus("rented");
                    else if ("completed".equals(nextStatus) || "cancelled".equals(nextStatus)) v.setStatus("available");
                });
                addDemoAudit("BOOKING_" + nextStatus.toUpperCase(), "booking", bookingId,
                        "Booking " + b.getBookingCode() + " -> " + nextStatus);
                return;
            }
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("p_booking_id", bookingId);
            payload.put("p_next_status", nextStatus);
            payload.put("p_reason", reason != null ? reason : "");
            restClient.callRpc("update_booking_status", payload, currentAdmin);
        }, executor);
    }

    // ==================== PAYMENTS ====================
    public CompletableFuture<List<PaymentRecord>> listPayments() {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) return new ArrayList<>(demoStore.payments);
            return restClient.selectTable("payments", "order=created_at.desc", currentAdmin).stream()
                    .map(DriveRentService::mapPayment)
                    .toList();
        }, executor);
    }

    public CompletableFuture<Void> processPaymentAction(String paymentId, String action, double refundAmount, String reason, String txRef) {
        return CompletableFuture.runAsync(() -> {
            if (isDemoMode()) {
                PaymentRecord p = demoStore.payments.stream().filter(x -> x.getId().equals(paymentId)).findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
                switch (action) {
                    case "mark_paid" -> { p.setStatus("paid"); p.setDepositStatus("held"); if (txRef != null && !txRef.isBlank()) p.setTransactionRef(txRef); }
                    case "refund" -> {
                        double nextRef = p.getRefundedAmount() + refundAmount;
                        if (refundAmount <= 0 || nextRef > p.getAmount()) throw new IllegalArgumentException("Invalid refund amount.");
                        p.setRefundedAmount(nextRef);
                        p.setStatus(nextRef >= p.getAmount() ? "refunded" : "partially_refunded");
                        p.setRefundReason(reason);
                    }
                    case "release_deposit" -> p.setDepositStatus("released");
                    case "forfeit_deposit" -> { p.setDepositStatus("forfeited"); p.setRefundReason(reason); }
                }
                demoStore.bookings.stream().filter(b -> b.getId().equals(p.getBookingId())).findFirst()
                        .ifPresent(b -> b.setPaymentStatus(p.getStatus()));
                addDemoAudit("PAYMENT_" + action.toUpperCase(), "payment", paymentId, "Payment " + p.getBookingCode() + " -> " + action);
                return;
            }
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("p_payment_id", paymentId);
            payload.put("p_action", action);
            payload.put("p_refund_amount", refundAmount);
            payload.put("p_reason", reason != null ? reason : "");
            payload.put("p_transaction_ref", txRef != null ? txRef : "");
            restClient.callRpc("record_payment_or_refund", payload, currentAdmin);
        }, executor);
    }

    // ==================== MAINTENANCE ====================
    public CompletableFuture<List<MaintenanceRecord>> listMaintenance() {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) return new ArrayList<>(demoStore.maintenance);
            return restClient.selectTable("maintenance", "order=scheduled_date.desc", currentAdmin).stream()
                    .map(DriveRentService::mapMaintenance)
                    .toList();
        }, executor);
    }

    public CompletableFuture<Void> saveMaintenance(MaintenanceRecord m, boolean isCreate) {
        return CompletableFuture.runAsync(() -> {
            if (m.getId() == null || m.getId().isBlank()) {
                m.setId("mnt-" + UUID.randomUUID().toString().substring(0, 8));
            }
            if (isDemoMode()) {
                demoStore.maintenance.removeIf(x -> x.getId().equals(m.getId()));
                m.setCreatedBy(currentAdmin.getUid());
                if (m.getCreatedAt() == null) m.setCreatedAt(Instant.now());
                m.setUpdatedAt(Instant.now());
                demoStore.maintenance.add(0, m);
                demoStore.vehicles.stream().filter(v -> v.getId().equals(m.getVehicleId())).findFirst().ifPresent(v -> {
                    if ("in_progress".equals(m.getStatus())) v.setStatus("maintenance");
                    else if ("completed".equals(m.getStatus()) && "maintenance".equals(v.getStatus())) v.setStatus("available");
                });
                addDemoAudit("MAINTENANCE_SAVED", "maintenance", m.getId(), m.getServiceType() + " for " + m.getVehicleTitle());
                return;
            }
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("id", m.getId());
            data.put("vehicle_id", m.getVehicleId());
            data.put("vehicle_title", m.getVehicleTitle());
            data.put("service_type", m.getServiceType());
            data.put("description", m.getDescription());
            data.put("vendor", m.getVendor() != null ? m.getVendor() : "");
            data.put("cost", m.getCost());
            data.put("scheduled_date", (m.getScheduledDate() != null ? m.getScheduledDate() : Instant.now()).toString());
            if (m.getCompletedDate() != null) data.put("completed_date", m.getCompletedDate().toString());
            data.put("status", m.getStatus());
            if (isCreate) data.put("created_by", currentAdmin.getUid());
            data.put("updated_at", Instant.now().toString());
            restClient.upsertRow("maintenance", data, currentAdmin);
        }, executor);
    }

    // ==================== CUSTOMERS ====================
    public CompletableFuture<List<CustomerProfile>> listCustomers() {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) return new ArrayList<>(demoStore.customers);
            return restClient.selectTable("profiles", "order=created_at.desc", currentAdmin).stream()
                    .map(DriveRentService::mapCustomer)
                    .toList();
        }, executor);
    }

    public CompletableFuture<Void> updateCustomerAccess(String uid, boolean licenseVerified, String accountStatus) {
        return CompletableFuture.runAsync(() -> {
            if (isDemoMode()) {
                demoStore.customers.stream().filter(c -> c.getUid().equals(uid)).findFirst().ifPresent(c -> {
                    c.setLicenseVerified(licenseVerified);
                    c.setAccountStatus(accountStatus);
                });
                addDemoAudit("CUSTOMER_UPDATED", "user", uid, "Updated licenseVerified=" + licenseVerified + ", status=" + accountStatus);
                return;
            }
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("license_verified", licenseVerified);
            data.put("account_status", accountStatus);
            data.put("updated_at", Instant.now().toString());
            restClient.updateById("profiles", uid, data, currentAdmin);
        }, executor);
    }

    // ==================== NOTIFICATIONS & AUDIT LOGS ====================
    public CompletableFuture<List<AppNotification>> listNotifications() {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) return new ArrayList<>(demoStore.notifications);
            return restClient.selectTable("notifications", "order=created_at.desc&limit=100", currentAdmin).stream()
                    .map(DriveRentService::mapNotification)
                    .toList();
        }, executor);
    }

    public CompletableFuture<Void> sendNotification(String userId, String title, String body, String type) {
        return CompletableFuture.runAsync(() -> {
            if (isDemoMode()) {
                AppNotification n = new AppNotification();
                n.setId("notif-" + UUID.randomUUID().toString().substring(0, 8));
                n.setUserId(userId);
                n.setTitle(title);
                n.setBody(body);
                n.setType(type);
                n.setRead(false);
                n.setCreatedBy(currentAdmin.getUid());
                n.setCreatedAt(Instant.now());
                demoStore.notifications.add(0, n);
                addDemoAudit("NOTIFICATION_SENT", "notification", userId, "Sent \"" + title + "\" to " + userId);
                return;
            }
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("p_user_id", userId);
            payload.put("p_title", title);
            payload.put("p_body", body);
            payload.put("p_type", type);
            payload.put("p_related_booking_id", "");
            restClient.callRpc("send_admin_notification", payload, currentAdmin);
        }, executor);
    }

    public CompletableFuture<List<AuditLog>> listAuditLogs() {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) return new ArrayList<>(demoStore.auditLogs);
            return restClient.selectTable("audit_logs", "order=created_at.desc&limit=200", currentAdmin).stream()
                    .map(DriveRentService::mapAuditLog)
                    .toList();
        }, executor);
    }

    // ==================== SETTINGS ====================
    @SuppressWarnings("unchecked")
    public CompletableFuture<SystemSettings> loadSettings() {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) return demoStore.settings;
            SystemSettings s = new SystemSettings();
            List<Map<String, Object>> rows = restClient.selectTable("settings", "", currentAdmin);
            for (Map<String, Object> row : rows) {
                String id = str(row, "id");
                Object dataObj = row.get("data");
                if (!(dataObj instanceof Map<?, ?> rawMap)) continue;
                Map<String, Object> d = (Map<String, Object>) rawMap;
                switch (id) {
                    case "pricing" -> {
                        s.setTaxRate(dbl(d, "taxRate", 0.18));
                        s.setDefaultDepositRate(dbl(d, "defaultDepositRate", 0.25));
                        s.setWeeklyDiscountPercent(dbl(d, "weeklyDiscountPercent", 10.0));
                        if (!str(d, "currency").isBlank()) s.setCurrency(str(d, "currency"));
                    }
                    case "bookingPolicy" -> {
                        s.setAutoConfirmBookings(bool(d, "autoConfirmBookings", false));
                        s.setFreeCancellationHours(integer(d, "freeCancellationHours", 24));
                        s.setLateCancellationFeePercent(dbl(d, "lateCancellationFeePercent", 20.0));
                        s.setMinRentalHours(integer(d, "minRentalHours", 24));
                        s.setMaxRentalDays(integer(d, "maxRentalDays", 60));
                        s.setRequireLicenseVerification(bool(d, "requireLicenseVerification", false));
                    }
                    case "company" -> {
                        if (!str(d, "companyName").isBlank()) s.setCompanyName(str(d, "companyName"));
                        if (!str(d, "supportEmail").isBlank()) s.setSupportEmail(str(d, "supportEmail"));
                        if (!str(d, "supportPhone").isBlank()) s.setSupportPhone(str(d, "supportPhone"));
                        if (!str(d, "defaultCity").isBlank()) s.setDefaultCity(str(d, "defaultCity"));
                        if (!str(d, "defaultDistrict").isBlank()) s.setDefaultDistrict(str(d, "defaultDistrict"));
                        if (!str(d, "defaultState").isBlank()) s.setDefaultState(str(d, "defaultState"));
                        if (!str(d, "defaultCountry").isBlank()) s.setDefaultCountry(str(d, "defaultCountry"));
                        if (!str(d, "defaultPinCode").isBlank()) s.setDefaultPinCode(str(d, "defaultPinCode"));
                        if (!str(d, "countryCode").isBlank()) s.setCountryCode(str(d, "countryCode"));
                        if (!str(d, "timezone").isBlank()) s.setTimezone(str(d, "timezone"));
                        if (!str(d, "dateFormat").isBlank()) s.setDateFormat(str(d, "dateFormat"));
                        if (!str(d, "locale").isBlank()) s.setLocale(str(d, "locale"));
                        List<String> locs = stringList(d, "pickupLocations");
                        if (!locs.isEmpty()) s.setPickupLocations(locs);
                        if (!str(d, "termsVersion").isBlank()) s.setTermsVersion(str(d, "termsVersion"));
                    }
                }
            }
            return s;
        }, executor);
    }

    public CompletableFuture<Void> saveSettings(SystemSettings s) {
        return CompletableFuture.runAsync(() -> {
            if (isDemoMode()) {
                demoStore.settings.setTaxRate(s.getTaxRate());
                demoStore.settings.setWeeklyDiscountPercent(s.getWeeklyDiscountPercent());
                demoStore.settings.setCurrency(s.getCurrency());
                demoStore.settings.setAutoConfirmBookings(s.isAutoConfirmBookings());
                demoStore.settings.setFreeCancellationHours(s.getFreeCancellationHours());
                demoStore.settings.setLateCancellationFeePercent(s.getLateCancellationFeePercent());
                demoStore.settings.setMaxRentalDays(s.getMaxRentalDays());
                demoStore.settings.setRequireLicenseVerification(s.isRequireLicenseVerification());
                demoStore.settings.setCompanyName(s.getCompanyName());
                demoStore.settings.setSupportEmail(s.getSupportEmail());
                demoStore.settings.setSupportPhone(s.getSupportPhone());
                demoStore.settings.setDefaultCity(s.getDefaultCity());
                demoStore.settings.setDefaultDistrict(s.getDefaultDistrict());
                demoStore.settings.setDefaultState(s.getDefaultState());
                demoStore.settings.setDefaultPinCode(s.getDefaultPinCode());
                demoStore.settings.setCountryCode(s.getCountryCode());
                demoStore.settings.setTimezone(s.getTimezone());
                demoStore.settings.setDateFormat(s.getDateFormat());
                demoStore.settings.setLocale(s.getLocale());
                demoStore.settings.setPickupLocations(s.getPickupLocations());
                addDemoAudit("SETTINGS_UPDATED", "settings", "system", "Updated pricing, policy & company settings");
                return;
            }
            Map<String, Object> pricing = new LinkedHashMap<>();
            pricing.put("taxRate", s.getTaxRate());
            pricing.put("defaultDepositRate", s.getDefaultDepositRate());
            pricing.put("weeklyDiscountPercent", s.getWeeklyDiscountPercent());
            pricing.put("currency", s.getCurrency());
            restClient.upsertRow("settings", Map.of("id", "pricing", "data", pricing, "updated_at", Instant.now().toString()), currentAdmin);

            Map<String, Object> policy = new LinkedHashMap<>();
            policy.put("autoConfirmBookings", s.isAutoConfirmBookings());
            policy.put("freeCancellationHours", s.getFreeCancellationHours());
            policy.put("lateCancellationFeePercent", s.getLateCancellationFeePercent());
            policy.put("minRentalHours", s.getMinRentalHours());
            policy.put("maxRentalDays", s.getMaxRentalDays());
            policy.put("requireLicenseVerification", s.isRequireLicenseVerification());
            restClient.upsertRow("settings", Map.of("id", "bookingPolicy", "data", policy, "updated_at", Instant.now().toString()), currentAdmin);

            Map<String, Object> company = new LinkedHashMap<>();
            company.put("companyName", s.getCompanyName());
            company.put("supportEmail", s.getSupportEmail());
            company.put("supportPhone", s.getSupportPhone());
            company.put("defaultCity", s.getDefaultCity());
            company.put("defaultDistrict", s.getDefaultDistrict());
            company.put("defaultState", s.getDefaultState());
            company.put("defaultCountry", s.getDefaultCountry());
            company.put("defaultPinCode", s.getDefaultPinCode());
            company.put("countryCode", s.getCountryCode());
            company.put("timezone", s.getTimezone());
            company.put("dateFormat", s.getDateFormat());
            company.put("locale", s.getLocale());
            company.put("pickupLocations", s.getPickupLocations());
            company.put("termsVersion", s.getTermsVersion());
            restClient.upsertRow("settings", Map.of("id", "company", "data", company, "updated_at", Instant.now().toString()), currentAdmin);
        }, executor);
    }

    private void addDemoAudit(String action, String entityType, String entityId, String summary) {
        AuditLog log = new AuditLog();
        log.setId("demo-log-" + UUID.randomUUID().toString().substring(0, 6));
        log.setActorUid(currentAdmin != null ? currentAdmin.getUid() : "demo-admin");
        log.setActorEmail(currentAdmin != null ? currentAdmin.getEmail() : "admin@driverent.in");
        log.setActorRole("admin");
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setSummary(summary);
        log.setCreatedAt(Instant.now());
        demoStore.auditLogs.add(0, log);
    }

    // ==================== MAPPERS (PostgREST snake_case) ====================
    public static Vehicle mapVehicle(Map<String, Object> m) {
        Vehicle v = new Vehicle();
        v.setId(str(m, "id"));
        v.setMake(str(m, "make"));
        v.setModel(str(m, "model"));
        v.setYear(integer(m, "year", 2025));
        v.setTitle(str(m, "title"));
        v.setCategoryId(str(m, "category_id"));
        v.setCategoryName(str(m, "category_name"));
        v.setDailyRate(dbl(m, "daily_rate", 0));
        v.setSecurityDeposit(dbl(m, "security_deposit", 0));
        v.setTransmission(str(m, "transmission"));
        v.setFuelType(str(m, "fuel_type"));
        v.setSeats(integer(m, "seats", 5));
        v.setDoors(integer(m, "doors", 4));
        v.setLuggageCapacity(integer(m, "luggage_capacity", 2));
        v.setMileageKm(dbl(m, "mileage_km", 0));
        v.setLicensePlate(str(m, "license_plate"));
        v.setVin(str(m, "vin"));
        v.setColor(str(m, "color"));
        v.setLocation(str(m, "location"));
        v.setDescription(str(m, "description"));
        v.setFeatures(stringList(m, "features"));
        v.setImageUrls(stringList(m, "image_urls"));
        v.setStatus(str(m, "status").isBlank() ? "available" : str(m, "status"));
        v.setRating(dbl(m, "rating", 5.0));
        v.setReviewCount(integer(m, "review_count", 0));
        v.setArchived(bool(m, "archived", false));
        v.setCreatedAt(instant(m, "created_at"));
        v.setUpdatedAt(instant(m, "updated_at"));
        return v;
    }

    public static Category mapCategory(Map<String, Object> m) {
        Category c = new Category();
        c.setId(str(m, "id"));
        c.setName(str(m, "name"));
        c.setDescription(str(m, "description"));
        c.setIconName(str(m, "icon_name"));
        c.setSortOrder(integer(m, "sort_order", 1));
        c.setDepositMultiplier(dbl(m, "deposit_multiplier", 1.0));
        c.setActive(bool(m, "active", true));
        c.setCreatedAt(instant(m, "created_at"));
        c.setUpdatedAt(instant(m, "updated_at"));
        return c;
    }

    public static Booking mapBooking(Map<String, Object> m) {
        Booking b = new Booking();
        b.setId(str(m, "id"));
        b.setBookingCode(str(m, "booking_code"));
        b.setUserId(str(m, "user_id"));
        b.setCustomerName(str(m, "customer_name"));
        b.setCustomerEmail(str(m, "customer_email"));
        b.setCustomerPhone(str(m, "customer_phone"));
        b.setVehicleId(str(m, "vehicle_id"));
        b.setVehicleTitle(str(m, "vehicle_title"));
        b.setVehicleImageUrl(str(m, "vehicle_image_url"));
        b.setPickupLocation(str(m, "pickup_location"));
        b.setReturnLocation(str(m, "return_location"));
        b.setPickupDate(instant(m, "pickup_date"));
        b.setReturnDate(instant(m, "return_date"));
        b.setRentalDays(integer(m, "rental_days", 1));
        b.setDailyRate(dbl(m, "daily_rate", 0));
        b.setSubtotal(dbl(m, "subtotal", 0));
        b.setDiscountAmount(dbl(m, "discount_amount", 0));
        b.setTaxRate(dbl(m, "tax_rate", 0.18));
        b.setTaxAmount(dbl(m, "tax_amount", 0));
        b.setSecurityDeposit(dbl(m, "security_deposit", 0));
        b.setTotalAmount(dbl(m, "total_amount", 0));
        b.setStatus(str(m, "status"));
        b.setPaymentStatus(str(m, "payment_status"));
        b.setNotes(str(m, "notes"));
        b.setRejectionReason(str(m, "rejection_reason"));
        b.setCancellationReason(str(m, "cancellation_reason"));
        b.setCancellationFee(dbl(m, "cancellation_fee", 0));
        b.setReviewedBy(str(m, "reviewed_by"));
        b.setCreatedAt(instant(m, "created_at"));
        b.setUpdatedAt(instant(m, "updated_at"));
        return b;
    }

    public static PaymentRecord mapPayment(Map<String, Object> m) {
        PaymentRecord p = new PaymentRecord();
        p.setId(str(m, "id"));
        p.setBookingId(str(m, "booking_id"));
        p.setBookingCode(str(m, "booking_code"));
        p.setUserId(str(m, "user_id"));
        p.setCustomerName(str(m, "customer_name"));
        p.setAmount(dbl(m, "amount", 0));
        p.setDepositAmount(dbl(m, "deposit_amount", 0));
        p.setRefundedAmount(dbl(m, "refunded_amount", 0));
        p.setCurrency(str(m, "currency").isBlank() ? "INR" : str(m, "currency"));
        p.setMethod(str(m, "method"));
        p.setStatus(str(m, "status"));
        p.setDepositStatus(str(m, "deposit_status"));
        p.setTransactionRef(str(m, "transaction_ref"));
        p.setRefundReason(str(m, "refund_reason"));
        p.setProcessedBy(str(m, "processed_by"));
        p.setCreatedAt(instant(m, "created_at"));
        p.setUpdatedAt(instant(m, "updated_at"));
        return p;
    }

    public static MaintenanceRecord mapMaintenance(Map<String, Object> m) {
        MaintenanceRecord r = new MaintenanceRecord();
        r.setId(str(m, "id"));
        r.setVehicleId(str(m, "vehicle_id"));
        r.setVehicleTitle(str(m, "vehicle_title"));
        r.setServiceType(str(m, "service_type"));
        r.setDescription(str(m, "description"));
        r.setVendor(str(m, "vendor"));
        r.setCost(dbl(m, "cost", 0));
        r.setScheduledDate(instant(m, "scheduled_date"));
        r.setCompletedDate(instant(m, "completed_date"));
        r.setStatus(str(m, "status"));
        r.setCreatedBy(str(m, "created_by"));
        r.setCreatedAt(instant(m, "created_at"));
        r.setUpdatedAt(instant(m, "updated_at"));
        return r;
    }

    public static CustomerProfile mapCustomer(Map<String, Object> m) {
        CustomerProfile c = new CustomerProfile();
        c.setUid(str(m, "id"));
        c.setEmail(str(m, "email"));
        c.setFullName(str(m, "full_name"));
        c.setPhone(str(m, "phone"));
        c.setAddress(str(m, "address"));
        c.setCity(str(m, "city").isBlank() ? "Sullia" : str(m, "city"));
        c.setDistrict(str(m, "district").isBlank() ? "Dakshina Kannada" : str(m, "district"));
        c.setState(str(m, "state").isBlank() ? "Karnataka" : str(m, "state"));
        c.setPinCode(str(m, "pin_code").isBlank() ? "574239" : str(m, "pin_code"));
        c.setPreferredCurrency(str(m, "preferred_currency").isBlank() ? "INR" : str(m, "preferred_currency"));
        c.setTimezone(str(m, "timezone").isBlank() ? "Asia/Kolkata" : str(m, "timezone"));
        c.setLocale(str(m, "locale").isBlank() ? "en-IN" : str(m, "locale"));
        c.setDriverLicenseNumber(str(m, "driver_license_number"));
        c.setDriverLicenseExpiry(str(m, "driver_license_expiry"));
        c.setLicenseVerified(bool(m, "license_verified", false));
        c.setAccountStatus(str(m, "account_status").isBlank() ? "active" : str(m, "account_status"));
        c.setAvatarUrl(str(m, "avatar_url"));
        c.setTotalBookings(integer(m, "total_bookings", 0));
        c.setTotalSpent(dbl(m, "total_spent", 0));
        c.setCreatedAt(instant(m, "created_at"));
        c.setUpdatedAt(instant(m, "updated_at"));
        return c;
    }

    public static AppNotification mapNotification(Map<String, Object> m) {
        AppNotification n = new AppNotification();
        n.setId(str(m, "id"));
        n.setUserId(str(m, "user_id"));
        n.setTitle(str(m, "title"));
        n.setBody(str(m, "body"));
        n.setType(str(m, "type"));
        n.setRelatedBookingId(str(m, "related_booking_id"));
        n.setRead(bool(m, "read", false));
        n.setCreatedBy(str(m, "created_by"));
        n.setCreatedAt(instant(m, "created_at"));
        return n;
    }

    public static AuditLog mapAuditLog(Map<String, Object> m) {
        AuditLog l = new AuditLog();
        l.setId(str(m, "id"));
        l.setActorUid(str(m, "actor_uid"));
        l.setActorEmail(str(m, "actor_email"));
        l.setActorRole(str(m, "actor_role"));
        l.setAction(str(m, "action"));
        l.setEntityType(str(m, "entity_type"));
        l.setEntityId(str(m, "entity_id"));
        l.setSummary(str(m, "summary"));
        l.setCreatedAt(instant(m, "created_at"));
        return l;
    }
}
