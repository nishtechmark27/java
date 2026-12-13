# DriveRent — Vehicle Rental Management System

DriveRent is a complete, production-structured Vehicle Rental Management ecosystem built around a shared Firebase backend, comprising:

1. **`customer-android/`** — Customer mobile application built with **Java, XML, Material 3**, and Firebase Android SDKs.
2. **`admin-desktop/`** — Cross-platform (Windows & macOS) administrator console built with **Java 25, JavaFX 25, FXML, and CSS**, authenticated against Firebase REST & Cloud Functions APIs.
3. **`firebase/`** — Shared backend configuration: **Cloud Firestore Security Rules**, **Firebase Storage Rules**, **Firestore Composite Indexes**, **Cloud Functions for Firebase (v2)**, and database seed / admin bootstrap scripts.

---

## Architecture & Directory Structure

```text
java/
├── firebase/
│   ├── firebase.json                # Firestore, Storage, Functions, Auth, Emulator config
│   ├── .firebaserc.example          # Template for Firebase project binding
│   ├── firestore.rules              # Least-privilege role & schema security rules
│   ├── firestore.indexes.json       # Composite indexes for fleet, bookings, payments, logs
│   ├── storage.rules                # Image MIME/size & role-based access rules
│   ├── SCHEMA.md                    # Complete Firestore collections & relationships spec
│   ├── functions/                   # Cloud Functions v2 (Node.js) + unit tests
│   └── scripts/
│       ├── bootstrap-admin.js       # Grants super_admin custom claim + admins/{uid}
│       └── seed-database.js         # Seeds settings, categories, and initial fleet
├── customer-android/                # Android Studio project (Java + XML + Material 3)
│   └── app/
│       ├── google-services.json.example
│       └── src/main/java/com/driverent/customer/
│           ├── data/                # DriveRentRepository + DemoCustomerData fallback
│           ├── model/               # Vehicle, Booking, Category, UserProfile, Quote...
│           ├── service/             # DriveRentMessagingService (FCM)
│           ├── ui/                  # Onboarding, Auth, Explore, Detail, Checkout, Bookings, Alerts, Profile, Support, Legal
│           └── util/                # PricingCalculator (days, tax, discount, conflict, cancellation)
├── admin-desktop/                   # Gradle JavaFX Desktop project (Windows & macOS)
│   └── src/main/java/com/driverent/admin/
│       ├── config/                  # FirebaseConfig & AppContext
│       ├── firebase/                # Auth, Firestore REST, Storage REST, Cloud Functions clients
│       ├── model/                   # Domain POJOs
│       ├── service/                 # DriveRentService, AnalyticsCalculator, DemoDataStore
│       └── ui/                      # FXML Controllers + driverent.css light design system
└── docs/
    ├── FIREBASE_SETUP.md            # Step-by-step live Firebase & Emulator setup
    └── TESTING.md                   # Automated tests & build verification report
```

---

## Key Implemented Capabilities

### Shared Security & Booking Integrity
- **Server-Side Pricing & Overlap Prevention**: `calculateBookingQuote` and `createBooking` Cloud Functions compute rental days, weekly discounts, taxes, and deposits from Firestore `vehicles` + `settings` inside a **Firestore Transaction**, checking for overlapping `pending`/`confirmed`/`active` bookings before writing `bookings/{id}`, `payments/{id}`, `vehicles/{id}/booked_slots/{id}`, `notifications/{id}`, and `audit_logs/{id}`.
- **Dual-Factor Admin Verification**: Privileged rules and Cloud Functions verify **both** `request.auth.token.admin == true` **and** an active `admins/{uid}` document. No service account keys are embedded in either client application.
- **Privacy-Safe Availability**: Customers read `vehicles/{vehicleId}/booked_slots` (dates & status only, zero PII) while `bookings/{id}` remains private to the booking owner and active admins.

### Customer Android App (`customer-android/`)
- Onboarding flow, Email/Password Auth, registration (`users/{uid}` initialization), password reset, logout.
- Browse vehicles with search, category filter chips, sort/filter bottom sheet (price, transmission, fuel type, availability), pull-to-refresh, loading/empty/error states.
- Vehicle detail screen with `ViewPager2` image gallery, specs, feature chips, live `MaterialDatePicker` availability calendar blocking reserved dates, and instant quote preview.
- Booking checkout with hub selection, payment method, breakdown, cancellation policy display, and transactional submission.
- Booking history (`Upcoming`, `Active`, `Past`), booking detail timeline stepper, policy-aware cancellation, notifications inbox + FCM push service, profile & avatar upload to Firebase Storage, Help & Support ticket submission, and Terms/Privacy pages.

### Admin Desktop App (`admin-desktop/`)
- Clean light-mode sidebar workspace (`#F7F8FA` / `#FFFFFF` / `#2563EB` accents) compatible with Windows and macOS.
- Admin login with Firebase Auth + `admins/{uid}` verification, password reset, and inline Firebase connection configurator.
- Dashboard analytics (Net Revenue, Active Rentals, Fleet Utilization %, Pending Approvals, Revenue by Category bar chart, Fleet Status pie chart, quick Approve/Reject actions).
- Fleet CRUD, multi-image upload to Firebase Storage, archive/restore, guarded delete, Categories management, Maintenance records, Bookings review & state machine transitions, Customer directory (license verification & account suspension), Payments & Refunds ledger, CSV Reports, FCM/In-App Notifications broadcaster, immutable Audit Logs, and Business Policy Settings.

---

## Demo Preview vs Live Firebase Mode
Both applications are wired to Firebase SDKs / REST + Cloud Functions. When Firebase credentials (`google-services.json` on Android; `Project ID` + `Web API Key` in Admin Desktop Settings) are **not yet configured**, both apps allow entering a clearly labeled **Demo Preview Mode** (`DEMO PREVIEW` banner) so every screen and workflow can be evaluated safely without fabricating credentials.

See [docs/FIREBASE_SETUP.md](file:///c:/nischal/code/java/docs/FIREBASE_SETUP.md) for exact steps to connect your live Firebase project or run locally with the Firebase Emulator Suite.

---

## Building & Running Locally

### Prerequisites
- **JDK 25** (or Android Studio JBR; `JAVA_HOME` set accordingly)
- **Android SDK** (for `customer-android`, API 36/37)
- **Node.js 20+** (for Cloud Functions & seed scripts)

### 1. Cloud Functions Unit Tests
```powershell
cd firebase\functions
npm install
npm test
```

### 2. Admin Desktop (JavaFX — Windows / macOS)
```powershell
cd admin-desktop
.\gradlew.bat test run        # Windows
./gradlew test run            # macOS / Linux
```

### 3. Customer Android App
Open `customer-android/` in **Android Studio**, or build from CLI:
```powershell
cd customer-android
.\gradlew.bat testDebugUnitTest assembleDebug
```
