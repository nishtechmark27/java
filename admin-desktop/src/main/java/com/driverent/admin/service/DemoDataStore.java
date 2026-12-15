package com.driverent.admin.service;

import com.driverent.admin.model.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Clearly marked Demo Preview in-memory store used ONLY when Supabase is unavailable or demo mode is enabled.
 * Localized to Sullia, Dakshina Kannada, Karnataka, India (INR, +91, Asia/Kolkata).
 */
public class DemoDataStore {
    public final List<Category> categories = new ArrayList<>();
    public final List<Vehicle> vehicles = new ArrayList<>();
    public final List<CustomerProfile> customers = new ArrayList<>();
    public final List<Booking> bookings = new ArrayList<>();
    public final List<PaymentRecord> payments = new ArrayList<>();
    public final List<MaintenanceRecord> maintenance = new ArrayList<>();
    public final List<AppNotification> notifications = new ArrayList<>();
    public final List<AuditLog> auditLogs = new ArrayList<>();
    public final SystemSettings settings = new SystemSettings();

    public DemoDataStore() {
        seed();
    }

    private void seed() {
        Instant now = Instant.now();

        categories.add(cat("hatchback", "Hatchback", "Compact city & highway hatchbacks", 1, 1.0));
        categories.add(cat("sedan", "Sedan", "Executive & family sedans", 2, 1.0));
        categories.add(cat("suv", "SUV & MUV", "Ghat-ready SUVs & hill-drive crossovers", 3, 1.2));
        categories.add(cat("electric", "Electric", "Zero-emission EVs", 4, 1.1));
        categories.add(cat("van", "MPV & Van", "7-9 seater group & pilgrimage travel", 5, 1.25));

        vehicles.add(veh("veh-tata-nexon-ev-2025", "Tata", "Nexon.ev Empowered LR", 2025, "electric", "Electric", 3200, 6000,
                "Automatic", "Electric", 5, 5, 6420, "KA-21-EV-9042", "Sullia Town Hub (KVG Circle), Karnataka 574239", "available", 4.9, 42,
                "https://images.unsplash.com/photo-1560958089-b8a1929cea89?auto=format&fit=crop&w=900&q=80"));
        vehicles.add(veh("veh-mahindra-xuv700-2025", "Mahindra", "XUV700 AX7L AWD", 2025, "suv", "SUV & MUV", 4800, 10000,
                "Automatic", "Diesel", 7, 5, 11200, "KA-21-MC-4418", "Sullia Town Hub (KVG Circle), Karnataka 574239", "rented", 4.8, 37,
                "https://images.unsplash.com/photo-1555215695-3004980ad54e?auto=format&fit=crop&w=900&q=80"));
        vehicles.add(veh("veh-honda-city-hybrid-2025", "Honda", "City e:HEV ZX", 2025, "sedan", "Sedan", 2800, 5000,
                "Automatic", "Hybrid", 5, 4, 9850, "KA-19-MD-1189", "Puttur Bus Stand Hub, Dakshina Kannada", "available", 4.8, 54,
                "https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb?auto=format&fit=crop&w=900&q=80"));
        vehicles.add(veh("veh-maruti-swift-2025", "Maruti Suzuki", "Swift ZXi+ AMT", 2025, "hatchback", "Hatchback", 1650, 3000,
                "Automatic", "Petrol", 5, 5, 7300, "KA-21-MA-7701", "Sullia Town Hub (KVG Circle), Karnataka 574239", "available", 4.7, 63,
                "https://images.unsplash.com/photo-1549317661-bd32c8ce0db2?auto=format&fit=crop&w=900&q=80"));
        vehicles.add(veh("veh-toyota-innova-hycross-2025", "Toyota", "Innova Hycross ZX(O)", 2025, "van", "MPV & Van", 4500, 9000,
                "Automatic", "Hybrid", 7, 5, 14100, "KA-19-MG-3088", "Mangaluru International Airport (IXE), Karnataka", "maintenance", 4.9, 29,
                "https://images.unsplash.com/photo-1519641471654-76ce0107ad1b?auto=format&fit=crop&w=900&q=80"));

        CustomerProfile c1 = new CustomerProfile();
        c1.setUid("demo-cust-1");
        c1.setFullName("Karthik Gowda");
        c1.setEmail("karthik.gowda@example.in");
        c1.setPhone("+91 94480 12345");
        c1.setAddress("Main Road, Near KVG Medical College, Sullia");
        c1.setCity("Sullia");
        c1.setDistrict("Dakshina Kannada");
        c1.setState("Karnataka");
        c1.setPinCode("574239");
        c1.setDriverLicenseNumber("KA21-20220088392");
        c1.setDriverLicenseExpiry("2032-09-30");
        c1.setLicenseVerified(true);
        c1.setAccountStatus("active");
        c1.setTotalBookings(3);
        c1.setTotalSpent(42500.0);
        c1.setCreatedAt(now.minus(45, ChronoUnit.DAYS));

        CustomerProfile c2 = new CustomerProfile();
        c2.setUid("demo-cust-2");
        c2.setFullName("Ananya Bhat");
        c2.setEmail("ananya.bhat@example.in");
        c2.setPhone("+91 98451 67890");
        c2.setAddress("Court Road, Bolwar, Puttur");
        c2.setCity("Puttur");
        c2.setDistrict("Dakshina Kannada");
        c2.setState("Karnataka");
        c2.setPinCode("574201");
        c2.setDriverLicenseNumber("KA21-20240055201");
        c2.setDriverLicenseExpiry("2034-04-15");
        c2.setLicenseVerified(false);
        c2.setAccountStatus("active");
        c2.setTotalBookings(1);
        c2.setTotalSpent(0.0);
        c2.setCreatedAt(now.minus(10, ChronoUnit.DAYS));
        customers.addAll(List.of(c1, c2));

        Booking b1 = new Booking();
        b1.setId("demo-bk-1");
        b1.setBookingCode("DR-2026-KA1042");
        b1.setUserId(c1.getUid());
        b1.setCustomerName(c1.getFullName());
        b1.setCustomerEmail(c1.getEmail());
        b1.setCustomerPhone(c1.getPhone());
        b1.setVehicleId("veh-mahindra-xuv700-2025");
        b1.setVehicleTitle("2025 Mahindra XUV700 AX7L AWD");
        b1.setPickupLocation("Sullia Town Hub (KVG Circle), Karnataka 574239");
        b1.setReturnLocation("Mangaluru International Airport (IXE), Karnataka");
        b1.setPickupDate(now.minus(1, ChronoUnit.DAYS));
        b1.setReturnDate(now.plus(3, ChronoUnit.DAYS));
        b1.setRentalDays(4);
        b1.setDailyRate(4800);
        b1.setSubtotal(19200);
        b1.setTaxRate(0.18);
        b1.setTaxAmount(3456);
        b1.setSecurityDeposit(12000);
        b1.setTotalAmount(34656);
        b1.setStatus("active");
        b1.setPaymentStatus("paid");
        b1.setCreatedAt(now.minus(3, ChronoUnit.DAYS));

        Booking b2 = new Booking();
        b2.setId("demo-bk-2");
        b2.setBookingCode("DR-2026-KA8921");
        b2.setUserId(c2.getUid());
        b2.setCustomerName(c2.getFullName());
        b2.setCustomerEmail(c2.getEmail());
        b2.setCustomerPhone(c2.getPhone());
        b2.setVehicleId("veh-tata-nexon-ev-2025");
        b2.setVehicleTitle("2025 Tata Nexon.ev Empowered LR");
        b2.setPickupLocation("Sullia Town Hub (KVG Circle), Karnataka 574239");
        b2.setReturnLocation("Sullia Town Hub (KVG Circle), Karnataka 574239");
        b2.setPickupDate(now.plus(2, ChronoUnit.DAYS));
        b2.setReturnDate(now.plus(5, ChronoUnit.DAYS));
        b2.setRentalDays(3);
        b2.setDailyRate(3200);
        b2.setSubtotal(9600);
        b2.setTaxRate(0.18);
        b2.setTaxAmount(1728);
        b2.setSecurityDeposit(6600);
        b2.setTotalAmount(17928);
        b2.setStatus("pending");
        b2.setPaymentStatus("authorized");
        b2.setNotes("Need 95%+ battery for Sullia–Madikeri trip.");
        b2.setCreatedAt(now.minus(4, ChronoUnit.HOURS));

        Booking b3 = new Booking();
        b3.setId("demo-bk-3");
        b3.setBookingCode("DR-2026-KA3397");
        b3.setUserId(c1.getUid());
        b3.setCustomerName(c1.getFullName());
        b3.setCustomerEmail(c1.getEmail());
        b3.setVehicleId("veh-honda-city-hybrid-2025");
        b3.setVehicleTitle("2025 Honda City e:HEV ZX");
        b3.setPickupLocation("Puttur Bus Stand Hub, Dakshina Kannada");
        b3.setReturnLocation("Sullia Town Hub (KVG Circle), Karnataka 574239");
        b3.setPickupDate(now.minus(12, ChronoUnit.DAYS));
        b3.setReturnDate(now.minus(7, ChronoUnit.DAYS));
        b3.setRentalDays(5);
        b3.setDailyRate(2800);
        b3.setSubtotal(14000);
        b3.setTaxRate(0.18);
        b3.setTaxAmount(2520);
        b3.setSecurityDeposit(5000);
        b3.setTotalAmount(21520);
        b3.setStatus("completed");
        b3.setPaymentStatus("paid");
        b3.setCreatedAt(now.minus(14, ChronoUnit.DAYS));
        bookings.addAll(List.of(b2, b1, b3));

        PaymentRecord p1 = new PaymentRecord();
        p1.setId("demo-pay-1");
        p1.setBookingId(b1.getId());
        p1.setBookingCode(b1.getBookingCode());
        p1.setUserId(c1.getUid());
        p1.setCustomerName(c1.getFullName());
        p1.setAmount(22656);
        p1.setDepositAmount(12000);
        p1.setRefundedAmount(0);
        p1.setCurrency("INR");
        p1.setMethod("card");
        p1.setStatus("paid");
        p1.setDepositStatus("held");
        p1.setTransactionRef("TXN-DR-KA1042");
        p1.setCreatedAt(b1.getCreatedAt());

        PaymentRecord p2 = new PaymentRecord();
        p2.setId("demo-pay-2");
        p2.setBookingId(b2.getId());
        p2.setBookingCode(b2.getBookingCode());
        p2.setUserId(c2.getUid());
        p2.setCustomerName(c2.getFullName());
        p2.setAmount(11328);
        p2.setDepositAmount(6600);
        p2.setRefundedAmount(0);
        p2.setCurrency("INR");
        p2.setMethod("card");
        p2.setStatus("authorized");
        p2.setDepositStatus("held");
        p2.setTransactionRef("TXN-DR-KA8921");
        p2.setCreatedAt(b2.getCreatedAt());

        PaymentRecord p3 = new PaymentRecord();
        p3.setId("demo-pay-3");
        p3.setBookingId(b3.getId());
        p3.setBookingCode(b3.getBookingCode());
        p3.setUserId(c1.getUid());
        p3.setCustomerName(c1.getFullName());
        p3.setAmount(16520);
        p3.setDepositAmount(5000);
        p3.setRefundedAmount(0);
        p3.setCurrency("INR");
        p3.setMethod("card");
        p3.setStatus("paid");
        p3.setDepositStatus("released");
        p3.setTransactionRef("TXN-DR-KA3397");
        p3.setCreatedAt(b3.getCreatedAt());
        payments.addAll(List.of(p2, p1, p3));

        MaintenanceRecord m1 = new MaintenanceRecord();
        m1.setId("demo-mnt-1");
        m1.setVehicleId("veh-toyota-innova-hycross-2025");
        m1.setVehicleTitle("2025 Toyota Innova Hycross ZX(O)");
        m1.setServiceType("Routine Service");
        m1.setDescription("15,000 km inspection, brake pad check, and AC cabin filter replacement.");
        m1.setVendor("KVG Auto Care, Sullia");
        m1.setCost(6850.0);
        m1.setScheduledDate(now);
        m1.setStatus("in_progress");
        m1.setCreatedBy("demo-admin");
        m1.setCreatedAt(now.minus(1, ChronoUnit.DAYS));
        maintenance.add(m1);

        AuditLog al = new AuditLog();
        al.setId("demo-log-1");
        al.setActorUid("demo-admin");
        al.setActorEmail("admin@driverent.in");
        al.setActorRole("admin");
        al.setAction("DEMO_SESSION_STARTED");
        al.setEntityType("system");
        al.setEntityId("demo");
        al.setSummary("Demo Preview mode active (Sullia, Dakshina Kannada, Karnataka • INR ₹ • Asia/Kolkata).");
        al.setCreatedAt(now);
        auditLogs.add(al);
    }

    private Category cat(String id, String name, String desc, int order, double mult) {
        Category c = new Category();
        c.setId(id);
        c.setName(name);
        c.setDescription(desc);
        c.setSortOrder(order);
        c.setDepositMultiplier(mult);
        c.setActive(true);
        c.setCreatedAt(Instant.now());
        c.setUpdatedAt(Instant.now());
        return c;
    }

    private Vehicle veh(String id, String make, String model, int year, String catId, String catName,
                        double rate, double deposit, String trans, String fuel, int seats, int doors,
                        double mileage, String plate, String loc, String status, double rating, int reviews, String img) {
        Vehicle v = new Vehicle();
        v.setId(id);
        v.setMake(make);
        v.setModel(model);
        v.setYear(year);
        v.setTitle(year + " " + make + " " + model);
        v.setCategoryId(catId);
        v.setCategoryName(catName);
        v.setDailyRate(rate);
        v.setSecurityDeposit(deposit);
        v.setTransmission(trans);
        v.setFuelType(fuel);
        v.setSeats(seats);
        v.setDoors(doors);
        v.setLuggageCapacity(3);
        v.setMileageKm(mileage);
        v.setLicensePlate(plate);
        v.setLocation(loc);
        v.setStatus(status);
        v.setRating(rating);
        v.setReviewCount(reviews);
        v.setImageUrls(new ArrayList<>(List.of(img)));
        v.setFeatures(new ArrayList<>(List.of("Bluetooth", "Backup Camera", "Cruise Control", "USB-C")));
        v.setDescription("Well-maintained " + v.getTitle() + " ready for seamless pickup at " + loc + ".");
        v.setCreatedAt(Instant.now());
        v.setUpdatedAt(Instant.now());
        return v;
    }
}
