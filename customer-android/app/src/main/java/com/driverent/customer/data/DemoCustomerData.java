package com.driverent.customer.data;

import com.driverent.customer.model.*;

import java.util.*;

/**
 * Clearly marked Demo Preview dataset used ONLY when `google-services.json` is not yet configured.
 * Localized to Sullia, Dakshina Kannada, Karnataka, India (INR ₹, +91, Asia/Kolkata).
 */
public class DemoCustomerData {
    private static DemoCustomerData instance;

    public final List<Category> categories = new ArrayList<>();
    public final List<Vehicle> vehicles = new ArrayList<>();
    public final Map<String, List<BookedSlot>> bookedSlots = new HashMap<>();
    public final List<Booking> bookings = new ArrayList<>();
    public final List<AppNotification> notifications = new ArrayList<>();
    public final BookingPolicy policy = new BookingPolicy();
    public UserProfile currentUser;

    private DemoCustomerData() {
        seed();
    }

    public static synchronized DemoCustomerData get() {
        if (instance == null) {
            instance = new DemoCustomerData();
        }
        return instance;
    }

    private void seed() {
        categories.add(new Category("hatchback", "Hatchback", "Compact city & highway hatchbacks", 1, 1.0, true));
        categories.add(new Category("sedan", "Sedan", "Executive & family sedans", 2, 1.0, true));
        categories.add(new Category("suv", "SUV & MUV", "Ghat-ready SUVs & hill-drive crossovers", 3, 1.2, true));
        categories.add(new Category("electric", "Electric", "Zero-emission EVs", 4, 1.1, true));
        categories.add(new Category("van", "MPV & Van", "7-9 seater group & pilgrimage travel", 5, 1.25, true));

        vehicles.add(makeVehicle("veh-tata-nexon-ev-2025", "Tata", "Nexon.ev Empowered LR", 2025, "electric", "Electric",
                3200, 6000, "Automatic", "Electric", 5, 5, 6420, "KA-21-EV-9042",
                "Sullia Town Hub (KVG Circle), Karnataka 574239", "available", 4.9, 42,
                "465 km ARAI range electric compact SUV ideal for Sullia–Mangaluru and Western Ghats drives.",
                Arrays.asList("360 Camera", "Ventilated Seats", "Fast Charging", "Apple CarPlay"),
                Arrays.asList("https://images.unsplash.com/photo-1560958089-b8a1929cea89?auto=format&fit=crop&w=1000&q=80",
                        "https://images.unsplash.com/photo-1536700503339-1e4b06520771?auto=format&fit=crop&w=1000&q=80")));

        vehicles.add(makeVehicle("veh-mahindra-xuv700-2025", "Mahindra", "XUV700 AX7L AWD", 2025, "suv", "SUV & MUV",
                4800, 10000, "Automatic", "Diesel", 7, 5, 11200, "KA-21-MC-4418",
                "Sullia Town Hub (KVG Circle), Karnataka 574239", "available", 4.8, 37,
                "7-seater flagship AWD SUV built for Sampaje Ghat, Coorg, Subrahmanya, and family highway trips.",
                Arrays.asList("AWD", "ADAS Level 2", "Panoramic Skyroof", "Dual HD Screens"),
                Collections.singletonList("https://images.unsplash.com/photo-1555215695-3004980ad54e?auto=format&fit=crop&w=1000&q=80")));

        vehicles.add(makeVehicle("veh-honda-city-hybrid-2025", "Honda", "City e:HEV ZX", 2025, "sedan", "Sedan",
                2800, 5000, "Automatic", "Hybrid", 5, 4, 9850, "KA-19-MD-1189",
                "Puttur Bus Stand Hub, Dakshina Kannada", "available", 4.8, 54,
                "Ultra-quiet strong-hybrid executive sedan delivering 27 km/l mileage across Dakshina Kannada.",
                Arrays.asList("27 km/l Hybrid", "Honda Sensing", "LaneWatch Camera", "Wireless CarPlay"),
                Collections.singletonList("https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb?auto=format&fit=crop&w=1000&q=80")));

        vehicles.add(makeVehicle("veh-maruti-swift-2025", "Maruti Suzuki", "Swift ZXi+ AMT", 2025, "hatchback", "Hatchback",
                1650, 3000, "Automatic", "Petrol", 5, 5, 7300, "KA-21-MA-7701",
                "Sullia Town Hub (KVG Circle), Karnataka 574239", "available", 4.7, 63,
                "Nimble and economical hatchback for daily Sullia town commutes and Dakshina Kannada errands.",
                Arrays.asList("6 Airbags", "9-inch SmartPlay", "Cruise Control", "Rear Camera"),
                Collections.singletonList("https://images.unsplash.com/photo-1549317661-bd32c8ce0db2?auto=format&fit=crop&w=1000&q=80")));

        vehicles.add(makeVehicle("veh-toyota-innova-hycross-2025", "Toyota", "Innova Hycross ZX(O)", 2025, "van", "MPV & Van",
                4500, 9000, "Automatic", "Hybrid", 7, 5, 14100, "KA-19-MG-3088",
                "Mangaluru International Airport (IXE), Karnataka", "available", 4.9, 29,
                "Premium 7-seater hybrid MPV with Ottoman captain seats for Subrahmanya, Coorg, and airport runs.",
                Arrays.asList("7 Seats Ottoman", "Strong Hybrid", "Dual Zone AC", "JBL Audio"),
                Collections.singletonList("https://images.unsplash.com/photo-1519641471654-76ce0107ad1b?auto=format&fit=crop&w=1000&q=80")));

        long now = System.currentTimeMillis();
        long day = 24L * 60 * 60 * 1000;

        bookedSlots.put("veh-tata-nexon-ev-2025", new ArrayList<>(Collections.singletonList(
                new BookedSlot("demo-slot-1", now + 10 * day, now + 12 * day, "confirmed")
        )));

        UserProfile u = new UserProfile();
        u.setUid("demo-customer");
        u.setEmail("karthik.gowda@example.in");
        u.setFullName("Karthik Gowda");
        u.setPhone("+91 94480 12345");
        u.setAddress("Main Road, Near KVG Medical College, Sullia");
        u.setCity("Sullia");
        u.setDistrict("Dakshina Kannada");
        u.setState("Karnataka");
        u.setPinCode("574239");
        u.setPreferredCurrency("INR");
        u.setTimezone("Asia/Kolkata");
        u.setLocale("en-IN");
        u.setDriverLicenseNumber("KA21-20220088392");
        u.setDriverLicenseExpiry("2032-09-30");
        u.setLicenseVerified(true);
        u.setAccountStatus("active");
        u.setTotalBookings(1);
        currentUser = u;

        Booking sample = new Booking();
        sample.setId("demo-bk-101");
        sample.setBookingCode("DR-2026-KA4109");
        sample.setUserId(u.getUid());
        sample.setCustomerName(u.getFullName());
        sample.setCustomerEmail(u.getEmail());
        sample.setVehicleId("veh-honda-city-hybrid-2025");
        sample.setVehicleTitle("2025 Honda City e:HEV ZX");
        sample.setVehicleImageUrl(vehicles.get(2).getPrimaryImageUrl());
        sample.setPickupLocation("Sullia Town Hub (KVG Circle), Karnataka 574239");
        sample.setReturnLocation("Sullia Town Hub (KVG Circle), Karnataka 574239");
        sample.setPickupDateMs(now + 3 * day);
        sample.setReturnDateMs(now + 6 * day);
        sample.setRentalDays(3);
        sample.setDailyRate(2800);
        sample.setSubtotal(8400);
        sample.setTaxRate(0.18);
        sample.setTaxAmount(1512);
        sample.setSecurityDeposit(5000);
        sample.setTotalAmount(14912);
        sample.setStatus("confirmed");
        sample.setPaymentStatus("authorized");
        sample.setCreatedAtMs(now - 3600_000L);
        bookings.add(sample);

        AppNotification n = new AppNotification();
        n.setId("demo-n-1");
        n.setUserId(u.getUid());
        n.setTitle("Booking Confirmed");
        n.setBody("Your reservation DR-2026-KA4109 for 2025 Honda City e:HEV ZX at Sullia Town Hub is confirmed.");
        n.setType("booking_update");
        n.setRelatedBookingId(sample.getId());
        n.setRead(false);
        n.setCreatedAtMs(now - 3500_000L);
        notifications.add(n);
    }

    private Vehicle makeVehicle(String id, String make, String model, int year, String catId, String catName,
                                double rate, double dep, String trans, String fuel, int seats, int doors,
                                double mileage, String plate, String loc, String status, double rating, int reviews,
                                String desc, List<String> features, List<String> imgs) {
        Vehicle v = new Vehicle();
        v.setId(id);
        v.setMake(make);
        v.setModel(model);
        v.setYear(year);
        v.setTitle(year + " " + make + " " + model);
        v.setCategoryId(catId);
        v.setCategoryName(catName);
        v.setDailyRate(rate);
        v.setSecurityDeposit(dep);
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
        v.setDescription(desc);
        v.setFeatures(features);
        v.setImageUrls(imgs);
        return v;
    }
}
