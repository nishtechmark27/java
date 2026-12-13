# DriveRent — Testing & Verification Guide

## Automated Test Suites

### 1. Cloud Functions Unit Tests (`firebase/functions/test/pricing.test.js`)
Covers:
- Rental day calculation (exact days, 2-hour grace boundary, minimum 1 day, invalid dates).
- Authoritative quote math (subtotal, 7+ day weekly discount, tax calculation, category deposit multiplier, total).
- Overlapping booking date-range detection (`datesOverlap`), including back-to-back handovers (`return == nextPickup`).
- Cancellation fee calculation inside and outside the free cancellation window.
- Booking state machine transitions (`pending` -> `confirmed`/`rejected`/`cancelled`, `confirmed` -> `active`/`cancelled`, `active` -> `completed`).

Run:
```powershell
cd firebase\functions
npm test
```

### 2. Admin Desktop Unit Tests (`admin-desktop/src/test/java/com/driverent/admin/`)
- `FirestoreJsonCodecTest`: Bidirectional Firestore REST Value JSON encoding/decoding for strings, numbers, booleans, ISO timestamps, lists, and nested maps.
- `AnalyticsCalculatorTest`: KPI aggregation (`totalRevenue`, `activeRentals`, `pendingApprovals`, `fleetUtilizationPercent`), category revenue breakdown, fleet status counts, and RFC-4180 CSV escaping.
- `DriveRentServiceDemoTest`: Vehicle CRUD, delete protection against vehicles with active bookings, booking approval transition, and refund over-limit guard.

Run:
```powershell
cd admin-desktop
.\gradlew.bat test classes --no-daemon
```

### 3. Customer Android Unit Tests & Build (`customer-android/app/src/test/java/com/driverent/customer/`)
- `PricingCalculatorTest`: Quote calculation, weekly discount, booked-slot overlap checks (ignoring cancelled slots), and cancellation fee policy.
- Android Debug APK build (`assembleDebug`) verifying XML layouts, Material 3 resources, manifest, and Java compilation against Android SDK 37.

Run:
```powershell
cd customer-android
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```

---

## Live Firebase Verification Checklist (After Supplying Credentials)
Once your Firebase project is connected (`google-services.json` + desktop config):
1. Verify `firebase deploy --only firestore,storage,functions` succeeds without rules compilation errors.
2. Register a customer account in Android -> verify `users/{uid}` is created with `licenseVerified: false`.
3. Upload a vehicle image in Admin Desktop -> verify Storage URL is saved in `vehicles/{id}.imageUrls` and visible in Android Explore.
4. Submit a booking in Android -> verify `bookings/{id}`, `payments/{id}`, `vehicles/{id}/booked_slots/{id}`, `notifications/{id}`, and `audit_logs/{id}` are created atomically.
5. Attempt a second overlapping booking for the same vehicle and dates -> verify `already-exists` error is returned by `createBooking`.
6. Approve or reject the booking in Admin Desktop -> verify customer receives push/in-app notification and status updates.
