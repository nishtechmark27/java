/**
 * Idempotent Firestore & Auth seed script for DriveRent (India / Sullia, Dakshina Kannada, Karnataka).
 * Works with Firebase Emulator Suite (FIRESTORE_EMULATOR_HOST / FIREBASE_AUTH_EMULATOR_HOST)
 * or a live project via GOOGLE_APPLICATION_CREDENTIALS.
 *
 * Usage:
 *   cd firebase/functions && node ../scripts/seed-database.js
 */
const admin = require("../functions/node_modules/firebase-admin");

if (!admin.apps.length) {
  admin.initializeApp({
    projectId: process.env.GCLOUD_PROJECT || process.env.FIREBASE_PROJECT_ID || "driverent-dev"
  });
}

const db = admin.firestore();
const { FieldValue } = admin.firestore;

async function seed() {
  console.log("Seeding DriveRent settings (INR / Sullia, Karnataka, India), categories, and fleet...");

  // 1. Settings
  await db.collection("settings").doc("pricing").set({
    taxRate: 0.18,
    defaultDepositRate: 0.25,
    weeklyDiscountPercent: 10,
    currency: "INR",
    updatedAt: FieldValue.serverTimestamp()
  }, { merge: true });

  await db.collection("settings").doc("bookingPolicy").set({
    autoConfirmBookings: false,
    freeCancellationHours: 24,
    lateCancellationFeePercent: 20,
    minRentalHours: 24,
    maxRentalDays: 60,
    requireLicenseVerification: false,
    updatedAt: FieldValue.serverTimestamp()
  }, { merge: true });

  await db.collection("settings").doc("company").set({
    companyName: "DriveRent India",
    supportEmail: "support@driverent.in",
    supportPhone: "+91 8257 230199",
    defaultCity: "Sullia",
    defaultDistrict: "Dakshina Kannada",
    defaultState: "Karnataka",
    defaultCountry: "India",
    defaultPinCode: "574239",
    countryCode: "+91",
    timezone: "Asia/Kolkata",
    dateFormat: "DD/MM/YYYY",
    locale: "en-IN",
    pickupLocations: [
      "Sullia Town Hub (KVG Circle), Karnataka 574239",
      "Puttur Bus Stand Hub, Dakshina Kannada",
      "Kukke Subrahmanya Road Hub, Dakshina Kannada",
      "Mangaluru International Airport (IXE), Karnataka",
      "Bengaluru Koramangala Hub, Karnataka"
    ],
    termsVersion: "2026.1-IN",
    updatedAt: FieldValue.serverTimestamp()
  }, { merge: true });

  // 2. Categories
  const categories = [
    { id: "hatchback", name: "Hatchback", description: "Compact city & highway hatchbacks", iconName: "directions_car", sortOrder: 1, depositMultiplier: 1.0, active: true },
    { id: "sedan", name: "Sedan", description: "Executive & family sedans", iconName: "directions_car", sortOrder: 2, depositMultiplier: 1.0, active: true },
    { id: "suv", name: "SUV & MUV", description: "Ghat-ready SUVs & hill-drive crossovers", iconName: "suv", sortOrder: 3, depositMultiplier: 1.2, active: true },
    { id: "electric", name: "Electric", description: "Zero-emission EVs", iconName: "bolt", sortOrder: 4, depositMultiplier: 1.1, active: true },
    { id: "van", name: "MPV & Van", description: "7–9 seater group & pilgrimage travel", iconName: "airport_shuttle", sortOrder: 5, depositMultiplier: 1.25, active: true }
  ];

  for (const cat of categories) {
    await db.collection("categories").doc(cat.id).set({
      ...cat,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp()
    }, { merge: true });
  }

  // 3. Initial Fleet (INR rates, Karnataka KA-21 / KA-19 plates, Dakshina Kannada hubs)
  const vehicles = [
    {
      id: "veh-tata-nexon-ev-2025",
      make: "Tata",
      model: "Nexon.ev Empowered LR",
      year: 2025,
      title: "2025 Tata Nexon.ev Empowered LR",
      categoryId: "electric",
      categoryName: "Electric",
      dailyRate: 3200,
      securityDeposit: 6000,
      transmission: "Automatic",
      fuelType: "Electric",
      seats: 5,
      doors: 5,
      luggageCapacity: 3,
      mileageKm: 6420,
      licensePlate: "KA-21-EV-9042",
      color: "Pristine White",
      location: "Sullia Town Hub (KVG Circle), Karnataka 574239",
      description: "465 km ARAI range electric compact SUV ideal for Sullia–Mangaluru and Western Ghats drives with regen braking.",
      features: ["360 Camera", "Ventilated Seats", "Fast Charging", "Apple CarPlay", "Hill Hold"],
      imageUrls: [
        "https://images.unsplash.com/photo-1560958089-b8a1929cea89?auto=format&fit=crop&w=1200&q=80"
      ],
      status: "available",
      rating: 4.9,
      reviewCount: 42,
      archived: false
    },
    {
      id: "veh-mahindra-xuv700-2025",
      make: "Mahindra",
      model: "XUV700 AX7L AWD",
      year: 2025,
      title: "2025 Mahindra XUV700 AX7L AWD",
      categoryId: "suv",
      categoryName: "SUV & MUV",
      dailyRate: 4800,
      securityDeposit: 10000,
      transmission: "Automatic",
      fuelType: "Diesel",
      seats: 7,
      doors: 5,
      luggageCapacity: 5,
      mileageKm: 11200,
      licensePlate: "KA-21-MC-4418",
      color: "Everest White",
      location: "Sullia Town Hub (KVG Circle), Karnataka 574239",
      description: "7-seater flagship AWD SUV built effortlessly for Sampaje Ghat, Coorg, Subrahmanya, and family highway trips.",
      features: ["AWD", "ADAS Level 2", "Panoramic Skyroof", "Dual HD Screens", "Sony 3D Audio"],
      imageUrls: [
        "https://images.unsplash.com/photo-1555215695-3004980ad54e?auto=format&fit=crop&w=1200&q=80"
      ],
      status: "available",
      rating: 4.8,
      reviewCount: 37,
      archived: false
    },
    {
      id: "veh-honda-city-hybrid-2025",
      make: "Honda",
      model: "City e:HEV ZX",
      year: 2025,
      title: "2025 Honda City e:HEV ZX",
      categoryId: "sedan",
      categoryName: "Sedan",
      dailyRate: 2800,
      securityDeposit: 5000,
      transmission: "Automatic",
      fuelType: "Hybrid",
      seats: 5,
      doors: 4,
      luggageCapacity: 3,
      mileageKm: 9850,
      licensePlate: "KA-19-MD-1189",
      color: "Lunar Silver",
      location: "Puttur Bus Stand Hub, Dakshina Kannada",
      description: "Ultra-quiet strong-hybrid executive sedan delivering 27 km/l mileage between Sullia, Puttur, and Mangaluru.",
      features: ["27 km/l Hybrid", "Honda Sensing", "LaneWatch Camera", "Wireless CarPlay"],
      imageUrls: [
        "https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb?auto=format&fit=crop&w=1200&q=80"
      ],
      status: "available",
      rating: 4.8,
      reviewCount: 54,
      archived: false
    },
    {
      id: "veh-maruti-swift-2025",
      make: "Maruti Suzuki",
      model: "Swift ZXi+ AMT",
      year: 2025,
      title: "2025 Maruti Suzuki Swift ZXi+ AMT",
      categoryId: "hatchback",
      categoryName: "Hatchback",
      dailyRate: 1650,
      securityDeposit: 3000,
      transmission: "Automatic",
      fuelType: "Petrol",
      seats: 5,
      doors: 5,
      luggageCapacity: 2,
      mileageKm: 7300,
      licensePlate: "KA-21-MA-7701",
      color: "Pearl Arctic White",
      location: "Sullia Town Hub (KVG Circle), Karnataka 574239",
      description: "Nimble and economical hatchback for daily Sullia town commutes, college visits, and Dakshina Kannada errands.",
      features: ["6 Airbags", "9-inch SmartPlay", "Cruise Control", "Rear Camera", "Keyless Entry"],
      imageUrls: [
        "https://images.unsplash.com/photo-1549317661-bd32c8ce0db2?auto=format&fit=crop&w=1200&q=80"
      ],
      status: "available",
      rating: 4.7,
      reviewCount: 63,
      archived: false
    },
    {
      id: "veh-toyota-innova-hycross-2025",
      make: "Toyota",
      model: "Innova Hycross ZX(O)",
      year: 2025,
      title: "2025 Toyota Innova Hycross ZX(O)",
      categoryId: "van",
      categoryName: "MPV & Van",
      dailyRate: 4500,
      securityDeposit: 9000,
      transmission: "Automatic",
      fuelType: "Hybrid",
      seats: 7,
      doors: 5,
      luggageCapacity: 6,
      mileageKm: 14100,
      licensePlate: "KA-19-MG-3088",
      color: "Super White",
      location: "Mangaluru International Airport (IXE), Karnataka",
      description: "Premium 7-seater hybrid MPV with Ottoman captain seats, ideal for Kukke Subrahmanya, Coorg, and airport transfers.",
      features: ["7 Seats Ottoman", "Strong Hybrid", "Dual Zone AC", "JBL Audio", "Powered Tailgate"],
      imageUrls: [
        "https://images.unsplash.com/photo-1519641471654-76ce0107ad1b?auto=format&fit=crop&w=1200&q=80"
      ],
      status: "available",
      rating: 4.9,
      reviewCount: 29,
      archived: false
    }
  ];

  for (const veh of vehicles) {
    await db.collection("vehicles").doc(veh.id).set({
      ...veh,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp()
    }, { merge: true });
  }

  console.log("DriveRent India seed completed successfully.");
}

seed().catch((err) => {
  console.error("Seed failed:", err);
  process.exit(1);
});
