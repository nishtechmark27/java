package com.driverent.admin.service;

import com.driverent.admin.config.FirebaseConfig;
import com.driverent.admin.firebase.*;
import com.driverent.admin.model.*;

import java.io.File;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static com.driverent.admin.firebase.FirestoreJsonCodec.*;

/**
 * Unified service layer for DriveRent Admin Desktop.
 * Routes all operations to live Firebase REST + Cloud Functions when authenticated,
 * or to the clearly labeled Demo Preview store when Firebase credentials are absent.
 */
public class DriveRentService {
    private final FirebaseConfig config;
    private final FirebaseAuthClient authClient;
    private final FirestoreRestClient firestore;
    private final FirebaseStorageClient storageClient;
    private final CloudFunctionsClient functionsClient;
    private final DemoDataStore demoStore = new DemoDataStore();
    private final ExecutorService executor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "driverent-worker");
        t.setDaemon(true);
        return t;
    });

    private volatile AdminUser currentAdmin;

    public DriveRentService(FirebaseConfig config) {
        this.config = config;
        this.authClient = new FirebaseAuthClient(config);
        this.firestore = new FirestoreRestClient(config, authClient);
        this.storageClient = new FirebaseStorageClient(config, authClient);
        this.functionsClient = new CloudFunctionsClient(config, authClient);
    }

    public AdminUser getCurrentAdmin() { return currentAdmin; }
    public boolean isDemoMode() { return currentAdmin == null || currentAdmin.isDemoMode(); }
    public FirebaseConfig getConfig() { return config; }

    public CompletableFuture<AdminUser> signIn(String email, String password) {
        return CompletableFuture.supplyAsync(() -> {
            if (!config.isConfigured()) {
                throw new IllegalStateException("Firebase Project ID & Web API Key are not configured yet.");
            }
            AdminUser admin = authClient.signInAndVerifyAdmin(email, password, firestore);
            this.currentAdmin = admin;
            return admin;
        }, executor);
    }

    public AdminUser enterDemoPreview() {
        AdminUser demo = new AdminUser();
        demo.setUid("demo-admin");
        demo.setEmail("admin@driverent.app");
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
            return firestore.listCollection("vehicles", currentAdmin).stream()
                    .map(this::mapVehicle)
                    .sorted(Comparator.comparing(Vehicle::getTitle, String.CASE_INSENSITIVE_ORDER))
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
            data.put("categoryId", v.getCategoryId());
            data.put("categoryName", v.getCategoryName());
            data.put("dailyRate", v.getDailyRate());
            data.put("securityDeposit", v.getSecurityDeposit());
            data.put("transmission", v.getTransmission());
            data.put("fuelType", v.getFuelType());
            data.put("seats", v.getSeats());
            data.put("doors", v.getDoors());
            data.put("luggageCapacity", v.getLuggageCapacity());
            data.put("mileageKm", v.getMileageKm());
            data.put("licensePlate", v.getLicensePlate());
            data.put("vin", v.getVin() != null ? v.getVin() : "");
            data.put("color", v.getColor() != null ? v.getColor() : "");
            data.put("location", v.getLocation());
            data.put("description", v.getDescription() != null ? v.getDescription() : "");
            data.put("features", v.getFeatures());
            data.put("imageUrls", v.getImageUrls());
            data.put("status", v.getStatus());
            data.put("rating", v.getRating());
            data.put("reviewCount", v.getReviewCount());
            data.put("archived", v.isArchived());
            List<String> ts = isCreate ? List.of("createdAt", "updatedAt") : List.of("updatedAt");
            firestore.writeDocumentWithServerTimestamps("vehicles", v.getId(), data, ts, isCreate, currentAdmin);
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
            firestore.deleteDocument("vehicles", vehicleId, currentAdmin);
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
            return firestore.listCollection("categories", currentAdmin).stream()
                    .map(this::mapCategory)
                    .sorted(Comparator.comparingInt(Category::getSortOrder))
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
            data.put("iconName", c.getIconName() != null ? c.getIconName() : "directions_car");
            data.put("sortOrder", c.getSortOrder());
            data.put("depositMultiplier", c.getDepositMultiplier());
            data.put("active", c.isActive());
            List<String> ts = isCreate ? List.of("createdAt", "updatedAt") : List.of("updatedAt");
            firestore.writeDocumentWithServerTimestamps("categories", c.getId(), data, ts, isCreate, currentAdmin);
        }, executor);
    }

    // ==================== BOOKINGS ====================
    public CompletableFuture<List<Booking>> listBookings() {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) return new ArrayList<>(demoStore.bookings);
            return firestore.listCollection("bookings", currentAdmin).stream()
                    .map(this::mapBooking)
                    .sorted((a, b) -> {
                        Instant ta = a.getCreatedAt() != null ? a.getCreatedAt() : Instant.EPOCH;
                        Instant tb = b.getCreatedAt() != null ? b.getCreatedAt() : Instant.EPOCH;
                        return tb.compareTo(ta);
                    })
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
            payload.put("bookingId", bookingId);
            payload.put("nextStatus", nextStatus);
            payload.put("reason", reason != null ? reason : "");
            functionsClient.call("updateBookingStatus", payload, currentAdmin);
        }, executor);
    }

    // ==================== PAYMENTS ====================
    public CompletableFuture<List<PaymentRecord>> listPayments() {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) return new ArrayList<>(demoStore.payments);
            return firestore.listCollection("payments", currentAdmin).stream()
                    .map(this::mapPayment)
                    .sorted((a, b) -> {
                        Instant ta = a.getCreatedAt() != null ? a.getCreatedAt() : Instant.EPOCH;
                        Instant tb = b.getCreatedAt() != null ? b.getCreatedAt() : Instant.EPOCH;
                        return tb.compareTo(ta);
                    })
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
            payload.put("paymentId", paymentId);
            payload.put("action", action);
            payload.put("refundAmount", refundAmount);
            payload.put("reason", reason != null ? reason : "");
            payload.put("transactionRef", txRef != null ? txRef : "");
            functionsClient.call("recordPaymentOrRefund", payload, currentAdmin);
        }, executor);
    }

    // ==================== MAINTENANCE ====================
    public CompletableFuture<List<MaintenanceRecord>> listMaintenance() {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) return new ArrayList<>(demoStore.maintenance);
            return firestore.listCollection("maintenance", currentAdmin).stream()
                    .map(this::mapMaintenance)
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
            data.put("vehicleId", m.getVehicleId());
            data.put("vehicleTitle", m.getVehicleTitle());
            data.put("serviceType", m.getServiceType());
            data.put("description", m.getDescription());
            data.put("vendor", m.getVendor() != null ? m.getVendor() : "");
            data.put("cost", m.getCost());
            data.put("scheduledDate", m.getScheduledDate() != null ? m.getScheduledDate() : Instant.now());
            if (m.getCompletedDate() != null) data.put("completedDate", m.getCompletedDate());
            data.put("status", m.getStatus());
            if (isCreate) data.put("createdBy", currentAdmin.getUid());
            List<String> ts = isCreate ? List.of("createdAt", "updatedAt") : List.of("updatedAt");
            firestore.writeDocumentWithServerTimestamps("maintenance", m.getId(), data, ts, isCreate, currentAdmin);
        }, executor);
    }

    // ==================== CUSTOMERS ====================
    public CompletableFuture<List<CustomerProfile>> listCustomers() {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) return new ArrayList<>(demoStore.customers);
            return firestore.listCollection("users", currentAdmin).stream()
                    .map(this::mapCustomer)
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
            data.put("licenseVerified", licenseVerified);
            data.put("accountStatus", accountStatus);
            firestore.writeDocumentWithServerTimestamps("users", uid, data, List.of("updatedAt"), false, currentAdmin);
        }, executor);
    }

    // ==================== NOTIFICATIONS & AUDIT LOGS ====================
    public CompletableFuture<List<AppNotification>> listNotifications() {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) return new ArrayList<>(demoStore.notifications);
            return firestore.listCollection("notifications", currentAdmin).stream()
                    .map(this::mapNotification)
                    .sorted((a, b) -> {
                        Instant ta = a.getCreatedAt() != null ? a.getCreatedAt() : Instant.EPOCH;
                        Instant tb = b.getCreatedAt() != null ? b.getCreatedAt() : Instant.EPOCH;
                        return tb.compareTo(ta);
                    })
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
            payload.put("userId", userId);
            payload.put("title", title);
            payload.put("body", body);
            payload.put("type", type);
            functionsClient.call("sendAdminNotification", payload, currentAdmin);
        }, executor);
    }

    public CompletableFuture<List<AuditLog>> listAuditLogs() {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) return new ArrayList<>(demoStore.auditLogs);
            return firestore.listCollection("audit_logs", currentAdmin).stream()
                    .map(this::mapAuditLog)
                    .sorted((a, b) -> {
                        Instant ta = a.getCreatedAt() != null ? a.getCreatedAt() : Instant.EPOCH;
                        Instant tb = b.getCreatedAt() != null ? b.getCreatedAt() : Instant.EPOCH;
                        return tb.compareTo(ta);
                    })
                    .toList();
        }, executor);
    }

    // ==================== SETTINGS ====================
    public CompletableFuture<SystemSettings> loadSettings() {
        return CompletableFuture.supplyAsync(() -> {
            if (isDemoMode()) return demoStore.settings;
            SystemSettings s = new SystemSettings();
            Map<String, Object> pricing = firestore.getDocument("settings", "pricing", currentAdmin);
            if (pricing != null) {
                s.setTaxRate(dbl(pricing, "taxRate", 0.18));
                s.setDefaultDepositRate(dbl(pricing, "defaultDepositRate", 0.25));
                s.setWeeklyDiscountPercent(dbl(pricing, "weeklyDiscountPercent", 10.0));
                String cur = str(pricing, "currency");
                if (!cur.isBlank()) s.setCurrency(cur);
            }
            Map<String, Object> policy = firestore.getDocument("settings", "bookingPolicy", currentAdmin);
            if (policy != null) {
                s.setAutoConfirmBookings(bool(policy, "autoConfirmBookings", false));
                s.setFreeCancellationHours(integer(policy, "freeCancellationHours", 24));
                s.setLateCancellationFeePercent(dbl(policy, "lateCancellationFeePercent", 20.0));
                s.setMinRentalHours(integer(policy, "minRentalHours", 24));
                s.setMaxRentalDays(integer(policy, "maxRentalDays", 60));
                s.setRequireLicenseVerification(bool(policy, "requireLicenseVerification", false));
            }
            Map<String, Object> company = firestore.getDocument("settings", "company", currentAdmin);
            if (company != null) {
                if (!str(company, "companyName").isBlank()) s.setCompanyName(str(company, "companyName"));
                if (!str(company, "supportEmail").isBlank()) s.setSupportEmail(str(company, "supportEmail"));
                if (!str(company, "supportPhone").isBlank()) s.setSupportPhone(str(company, "supportPhone"));
                if (!str(company, "defaultCity").isBlank()) s.setDefaultCity(str(company, "defaultCity"));
                if (!str(company, "defaultDistrict").isBlank()) s.setDefaultDistrict(str(company, "defaultDistrict"));
                if (!str(company, "defaultState").isBlank()) s.setDefaultState(str(company, "defaultState"));
                if (!str(company, "defaultCountry").isBlank()) s.setDefaultCountry(str(company, "defaultCountry"));
                if (!str(company, "defaultPinCode").isBlank()) s.setDefaultPinCode(str(company, "defaultPinCode"));
                if (!str(company, "countryCode").isBlank()) s.setCountryCode(str(company, "countryCode"));
                if (!str(company, "timezone").isBlank()) s.setTimezone(str(company, "timezone"));
                if (!str(company, "dateFormat").isBlank()) s.setDateFormat(str(company, "dateFormat"));
                if (!str(company, "locale").isBlank()) s.setLocale(str(company, "locale"));
                List<String> locs = stringList(company, "pickupLocations");
                if (!locs.isEmpty()) s.setPickupLocations(locs);
                if (!str(company, "termsVersion").isBlank()) s.setTermsVersion(str(company, "termsVersion"));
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
            firestore.writeDocumentWithServerTimestamps("settings", "pricing", pricing, List.of("updatedAt"), true, currentAdmin);

            Map<String, Object> policy = new LinkedHashMap<>();
            policy.put("autoConfirmBookings", s.isAutoConfirmBookings());
            policy.put("freeCancellationHours", s.getFreeCancellationHours());
            policy.put("lateCancellationFeePercent", s.getLateCancellationFeePercent());
            policy.put("minRentalHours", s.getMinRentalHours());
            policy.put("maxRentalDays", s.getMaxRentalDays());
            policy.put("requireLicenseVerification", s.isRequireLicenseVerification());
            firestore.writeDocumentWithServerTimestamps("settings", "bookingPolicy", policy, List.of("updatedAt"), true, currentAdmin);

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
            firestore.writeDocumentWithServerTimestamps("settings", "company", company, List.of("updatedAt"), true, currentAdmin);
        }, executor);
    }

    private void addDemoAudit(String action, String entityType, String entityId, String summary) {
        AuditLog log = new AuditLog();
        log.setId("demo-log-" + UUID.randomUUID().toString().substring(0, 6));
        log.setActorUid(currentAdmin != null ? currentAdmin.getUid() : "demo-admin");
        log.setActorEmail(currentAdmin != null ? currentAdmin.getEmail() : "admin@driverent.app");
        log.setActorRole("admin");
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setSummary(summary);
        log.setCreatedAt(Instant.now());
        demoStore.auditLogs.add(0, log);
    }

    // ==================== MAPPERS ====================
    private Vehicle mapVehicle(Map<String, Object> m) {
        Vehicle v = new Vehicle();
        v.setId(str(m, "id").isBlank() ? str(m, "_docId") : str(m, "id"));
        v.setMake(str(m, "make"));
        v.setModel(str(m, "model"));
        v.setYear(integer(m, "year", 2025));
        v.setTitle(str(m, "title"));
        v.setCategoryId(str(m, "categoryId"));
        v.setCategoryName(str(m, "categoryName"));
        v.setDailyRate(dbl(m, "dailyRate", 0));
        v.setSecurityDeposit(dbl(m, "securityDeposit", 0));
        v.setTransmission(str(m, "transmission"));
        v.setFuelType(str(m, "fuelType"));
        v.setSeats(integer(m, "seats", 5));
        v.setDoors(integer(m, "doors", 4));
        v.setLuggageCapacity(integer(m, "luggageCapacity", 2));
        v.setMileageKm(dbl(m, "mileageKm", 0));
        v.setLicensePlate(str(m, "licensePlate"));
        v.setVin(str(m, "vin"));
        v.setColor(str(m, "color"));
        v.setLocation(str(m, "location"));
        v.setDescription(str(m, "description"));
        v.setFeatures(stringList(m, "features"));
        v.setImageUrls(stringList(m, "imageUrls"));
        v.setStatus(str(m, "status").isBlank() ? "available" : str(m, "status"));
        v.setRating(dbl(m, "rating", 5.0));
        v.setReviewCount(integer(m, "reviewCount", 0));
        v.setArchived(bool(m, "archived", false));
        v.setCreatedAt(instant(m, "createdAt"));
        v.setUpdatedAt(instant(m, "updatedAt"));
        return v;
    }

    private Category mapCategory(Map<String, Object> m) {
        Category c = new Category();
        c.setId(str(m, "id").isBlank() ? str(m, "_docId") : str(m, "id"));
        c.setName(str(m, "name"));
        c.setDescription(str(m, "description"));
        c.setIconName(str(m, "iconName"));
        c.setSortOrder(integer(m, "sortOrder", 1));
        c.setDepositMultiplier(dbl(m, "depositMultiplier", 1.0));
        c.setActive(bool(m, "active", true));
        c.setCreatedAt(instant(m, "createdAt"));
        c.setUpdatedAt(instant(m, "updatedAt"));
        return c;
    }

    private Booking mapBooking(Map<String, Object> m) {
        Booking b = new Booking();
        b.setId(str(m, "id").isBlank() ? str(m, "_docId") : str(m, "id"));
        b.setBookingCode(str(m, "bookingCode"));
        b.setUserId(str(m, "userId"));
        b.setCustomerName(str(m, "customerName"));
        b.setCustomerEmail(str(m, "customerEmail"));
        b.setCustomerPhone(str(m, "customerPhone"));
        b.setVehicleId(str(m, "vehicleId"));
        b.setVehicleTitle(str(m, "vehicleTitle"));
        b.setVehicleImageUrl(str(m, "vehicleImageUrl"));
        b.setPickupLocation(str(m, "pickupLocation"));
        b.setReturnLocation(str(m, "returnLocation"));
        b.setPickupDate(instant(m, "pickupDate"));
        b.setReturnDate(instant(m, "returnDate"));
        b.setRentalDays(integer(m, "rentalDays", 1));
        b.setDailyRate(dbl(m, "dailyRate", 0));
        b.setSubtotal(dbl(m, "subtotal", 0));
        b.setDiscountAmount(dbl(m, "discountAmount", 0));
        b.setTaxRate(dbl(m, "taxRate", 0.1));
        b.setTaxAmount(dbl(m, "taxAmount", 0));
        b.setSecurityDeposit(dbl(m, "securityDeposit", 0));
        b.setTotalAmount(dbl(m, "totalAmount", 0));
        b.setStatus(str(m, "status"));
        b.setPaymentStatus(str(m, "paymentStatus"));
        b.setNotes(str(m, "notes"));
        b.setRejectionReason(str(m, "rejectionReason"));
        b.setCancellationReason(str(m, "cancellationReason"));
        b.setCancellationFee(dbl(m, "cancellationFee", 0));
        b.setReviewedBy(str(m, "reviewedBy"));
        b.setCreatedAt(instant(m, "createdAt"));
        b.setUpdatedAt(instant(m, "updatedAt"));
        return b;
    }

    private PaymentRecord mapPayment(Map<String, Object> m) {
        PaymentRecord p = new PaymentRecord();
        p.setId(str(m, "id").isBlank() ? str(m, "_docId") : str(m, "id"));
        p.setBookingId(str(m, "bookingId"));
        p.setBookingCode(str(m, "bookingCode"));
        p.setUserId(str(m, "userId"));
        p.setCustomerName(str(m, "customerName"));
        p.setAmount(dbl(m, "amount", 0));
        p.setDepositAmount(dbl(m, "depositAmount", 0));
        p.setRefundedAmount(dbl(m, "refundedAmount", 0));
        p.setCurrency(str(m, "currency").isBlank() ? "INR" : str(m, "currency"));
        p.setMethod(str(m, "method"));
        p.setStatus(str(m, "status"));
        p.setDepositStatus(str(m, "depositStatus"));
        p.setTransactionRef(str(m, "transactionRef"));
        p.setRefundReason(str(m, "refundReason"));
        p.setProcessedBy(str(m, "processedBy"));
        p.setCreatedAt(instant(m, "createdAt"));
        p.setUpdatedAt(instant(m, "updatedAt"));
        return p;
    }

    private MaintenanceRecord mapMaintenance(Map<String, Object> m) {
        MaintenanceRecord r = new MaintenanceRecord();
        r.setId(str(m, "id").isBlank() ? str(m, "_docId") : str(m, "id"));
        r.setVehicleId(str(m, "vehicleId"));
        r.setVehicleTitle(str(m, "vehicleTitle"));
        r.setServiceType(str(m, "serviceType"));
        r.setDescription(str(m, "description"));
        r.setVendor(str(m, "vendor"));
        r.setCost(dbl(m, "cost", 0));
        r.setScheduledDate(instant(m, "scheduledDate"));
        r.setCompletedDate(instant(m, "completedDate"));
        r.setStatus(str(m, "status"));
        r.setCreatedBy(str(m, "createdBy"));
        r.setCreatedAt(instant(m, "createdAt"));
        r.setUpdatedAt(instant(m, "updatedAt"));
        return r;
    }

    private CustomerProfile mapCustomer(Map<String, Object> m) {
        CustomerProfile c = new CustomerProfile();
        c.setUid(str(m, "uid").isBlank() ? str(m, "_docId") : str(m, "uid"));
        c.setEmail(str(m, "email"));
        c.setFullName(str(m, "fullName"));
        c.setPhone(str(m, "phone"));
        c.setAddress(str(m, "address"));
        c.setCity(str(m, "city").isBlank() ? "Sullia" : str(m, "city"));
        c.setDistrict(str(m, "district").isBlank() ? "Dakshina Kannada" : str(m, "district"));
        c.setState(str(m, "state").isBlank() ? "Karnataka" : str(m, "state"));
        c.setPinCode(str(m, "pinCode").isBlank() ? "574239" : str(m, "pinCode"));
        c.setPreferredCurrency(str(m, "preferredCurrency").isBlank() ? "INR" : str(m, "preferredCurrency"));
        c.setTimezone(str(m, "timezone").isBlank() ? "Asia/Kolkata" : str(m, "timezone"));
        c.setLocale(str(m, "locale").isBlank() ? "en-IN" : str(m, "locale"));
        c.setDriverLicenseNumber(str(m, "driverLicenseNumber"));
        c.setDriverLicenseExpiry(str(m, "driverLicenseExpiry"));
        c.setLicenseVerified(bool(m, "licenseVerified", false));
        c.setAccountStatus(str(m, "accountStatus").isBlank() ? "active" : str(m, "accountStatus"));
        c.setAvatarUrl(str(m, "avatarUrl"));
        c.setTotalBookings(integer(m, "totalBookings", 0));
        c.setTotalSpent(dbl(m, "totalSpent", 0));
        c.setCreatedAt(instant(m, "createdAt"));
        c.setUpdatedAt(instant(m, "updatedAt"));
        return c;
    }

    private AppNotification mapNotification(Map<String, Object> m) {
        AppNotification n = new AppNotification();
        n.setId(str(m, "id").isBlank() ? str(m, "_docId") : str(m, "id"));
        n.setUserId(str(m, "userId"));
        n.setTitle(str(m, "title"));
        n.setBody(str(m, "body"));
        n.setType(str(m, "type"));
        n.setRelatedBookingId(str(m, "relatedBookingId"));
        n.setRead(bool(m, "read", false));
        n.setCreatedBy(str(m, "createdBy"));
        n.setCreatedAt(instant(m, "createdAt"));
        return n;
    }

    private AuditLog mapAuditLog(Map<String, Object> m) {
        AuditLog l = new AuditLog();
        l.setId(str(m, "id").isBlank() ? str(m, "_docId") : str(m, "id"));
        l.setActorUid(str(m, "actorUid"));
        l.setActorEmail(str(m, "actorEmail"));
        l.setActorRole(str(m, "actorRole"));
        l.setAction(str(m, "action"));
        l.setEntityType(str(m, "entityType"));
        l.setEntityId(str(m, "entityId"));
        l.setSummary(str(m, "summary"));
        l.setCreatedAt(instant(m, "createdAt"));
        return l;
    }
}
