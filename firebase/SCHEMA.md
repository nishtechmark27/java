# DriveRent — Cloud Firestore Schema & Architecture

## Overview
Both the **Customer Android App** and the **Admin Desktop App** connect to a single shared Firebase project using Cloud Firestore (Standard/Native mode), Firebase Authentication, Firebase Storage, Firebase Cloud Messaging (FCM), Firebase App Check, and Cloud Functions for Firebase (v2).

---

## Collections

### 1. `users/{uid}`
Customer profile and account metadata. Document ID matches Firebase Auth `uid`.

| Field | Type | Required | Access / Notes |
|---|---|---|---|
| `uid` | `string` | Yes | Must equal document ID |
| `email` | `string` | Yes | Validated email |
| `fullName` | `string` | Yes | 2–100 chars |
| `phone` | `string` | No | Phone number (`+91` default) |
| `address` | `string` | No | Indian street/locality address |
| `city` | `string` | No | Default `Sullia` (editable by user) |
| `district` | `string` | No | Default `Dakshina Kannada` (editable by user) |
| `state` | `string` | No | Default `Karnataka` (editable by user) |
| `pinCode` | `string` | No | 6-digit Indian PIN code (default `574239`) |
| `preferredCurrency` | `string` | No | Default `INR` |
| `timezone` | `string` | No | Default `Asia/Kolkata` |
| `locale` | `string` | No | Default `en-IN` |
| `driverLicenseNumber` | `string` | No | Masked/stored for rental verification |
| `driverLicenseExpiry` | `string` | No | `YYYY-MM-DD` |
| `licenseVerified` | `boolean` | Yes | Server/Admin managed (`false` on self-create) |
| `accountStatus` | `string` | Yes | `active` \| `suspended` (Admin-only change) |
| `avatarUrl` | `string` | No | Firebase Storage download URL |
| `fcmTokens` | `array<string>` | No | Active device FCM registration tokens |
| `totalBookings` | `number` | Yes | Server-maintained counter (`0` on create) |
| `totalSpent` | `number` | Yes | Server-maintained total (`0` on create) |
| `createdAt` | `timestamp` | Yes | `FieldValue.serverTimestamp()` |
| `updatedAt` | `timestamp` | Yes | `FieldValue.serverTimestamp()` |

---

### 2. `admins/{uid}`
Authoritative administrator roster checked by Security Rules and Cloud Functions alongside custom token claim `admin == true`.

| Field | Type | Required | Access / Notes |
|---|---|---|---|
| `uid` | `string` | Yes | Must equal Firebase Auth `uid` |
| `email` | `string` | Yes | Admin email |
| `displayName` | `string` | Yes | Admin display name |
| `role` | `string` | Yes | `super_admin` \| `fleet_manager` \| `support_admin` |
| `active` | `boolean` | Yes | Must be `true` for privileged operations |
| `lastLoginAt` | `timestamp` | No | Updated on admin login |
| `createdAt` | `timestamp` | Yes | Server timestamp |
| `updatedAt` | `timestamp` | Yes | Server timestamp |

---

### 3. `categories/{categoryId}`
Vehicle categories displayed in Explore filter chips and Fleet forms.

| Field | Type | Required | Access / Notes |
|---|---|---|---|
| `id` | `string` | Yes | Slug ID e.g. `sedan`, `suv`, `electric`, `luxury`, `van` |
| `name` | `string` | Yes | Display name (e.g. `"SUV & Crossover"`) |
| `description` | `string` | No | Short subtitle |
| `iconName` | `string` | No | UI icon key |
| `sortOrder` | `number` | Yes | Ascending display order |
| `depositMultiplier` | `number` | Yes | Multiplier >= 0.5 and <= 5.0 |
| `active` | `boolean` | Yes | Visible to customers if `true` |
| `createdAt` | `timestamp` | Yes | Server timestamp |
| `updatedAt` | `timestamp` | Yes | Server timestamp |

---

### 4. `vehicles/{vehicleId}`
Fleet inventory managed by Admins; read by Customers (except `archived` vehicles).

| Field | Type | Required | Access / Notes |
|---|---|---|---|
| `id` | `string` | Yes | Document ID |
| `make` | `string` | Yes | e.g. `"Tesla"`, `"Toyota"` |
| `model` | `string` | Yes | e.g. `"Model 3"`, `"Camry"` |
| `year` | `number` | Yes | 1995–2030 |
| `title` | `string` | Yes | Display title e.g. `"2025 Tesla Model 3"` |
| `categoryId` | `string` | Yes | Foreign key -> `categories/{categoryId}` |
| `categoryName` | `string` | Yes | Denormalized for fast display |
| `dailyRate` | `number` | Yes | Base price per day (`> 0`) |
| `securityDeposit` | `number` | Yes | Refundable deposit (`>= 0`) |
| `transmission` | `string` | Yes | `Automatic` \| `Manual` |
| `fuelType` | `string` | Yes | `Electric` \| `Hybrid` \| `Petrol` \| `Diesel` |
| `seats` | `number` | Yes | 2–15 |
| `doors` | `number` | Yes | 2–6 |
| `luggageCapacity` | `number` | No | Bags count |
| `mileageKm` | `number` | Yes | Current odometer in km |
| `licensePlate` | `string` | Yes | Registration plate |
| `vin` | `string` | No | Vehicle Identification Number |
| `color` | `string` | No | Exterior color |
| `location` | `string` | Yes | Primary pickup hub e.g. `"Downtown Hub"` |
| `description` | `string` | No | Rich overview |
| `features` | `array<string>` | No | e.g. `["Apple CarPlay", "Autopilot", "360 Camera"]` |
| `imageUrls` | `array<string>` | Yes | Firebase Storage HTTPS URLs (first is cover) |
| `status` | `string` | Yes | `available` \| `rented` \| `maintenance` \| `archived` |
| `rating` | `number` | Yes | 0.0–5.0 |
| `reviewCount` | `number` | Yes | `>= 0` |
| `archived` | `boolean` | Yes | Soft delete flag |
| `createdAt` | `timestamp` | Yes | Server timestamp |
| `updatedAt` | `timestamp` | Yes | Server timestamp |

#### Subcollection: `vehicles/{vehicleId}/booked_slots/{bookingId}`
Privacy-safe availability slots maintained exclusively by Cloud Functions (`createBooking`, `updateBookingStatus`) so the customer app can render the availability calendar without reading other users' `bookings` documents or PII.

| Field | Type | Required | Access / Notes |
|---|---|---|---|
| `bookingId` | `string` | Yes | Matches parent booking ID |
| `pickupDate` | `timestamp` | Yes | Start UTC timestamp |
| `returnDate` | `timestamp` | Yes | End UTC timestamp |
| `status` | `string` | Yes | `pending` \| `confirmed` \| `active` |
| `updatedAt` | `timestamp` | Yes | Server timestamp |

---

### 5. `bookings/{bookingId}`
Rental reservations created exclusively through Cloud Function `createBooking` (or admin transaction) with server-verified pricing and overlap prevention.

| Field | Type | Required | Access / Notes |
|---|---|---|---|
| `id` | `string` | Yes | Document ID |
| `bookingCode` | `string` | Yes | Human-readable e.g. `DR-2026-8F4A12` |
| `userId` | `string` | Yes | Foreign key -> `users/{uid}` |
| `customerName` | `string` | Yes | Snapshot of customer name |
| `customerEmail` | `string` | Yes | Snapshot of customer email |
| `customerPhone` | `string` | No | Snapshot of phone |
| `vehicleId` | `string` | Yes | Foreign key -> `vehicles/{vehicleId}` |
| `vehicleTitle` | `string` | Yes | Snapshot e.g. `"2025 Tesla Model 3"` |
| `vehicleImageUrl` | `string` | No | Primary cover image |
| `pickupLocation` | `string` | Yes | Hub or address |
| `returnLocation` | `string` | Yes | Hub or address |
| `pickupDate` | `timestamp` | Yes | Rental start UTC timestamp |
| `returnDate` | `timestamp` | Yes | Rental end UTC timestamp (`> pickupDate`) |
| `rentalDays` | `number` | Yes | Server-computed integer days (`>= 1`) |
| `dailyRate` | `number` | Yes | Server-fetched rate snapshot |
| `subtotal` | `number` | Yes | `dailyRate * rentalDays` |
| `discountAmount` | `number` | Yes | Weekly/multi-day discount (`>= 0`) |
| `taxRate` | `number` | Yes | e.g. `0.10` (10%) |
| `taxAmount` | `number` | Yes | Server-computed tax |
| `securityDeposit` | `number` | Yes | Server-computed deposit |
| `totalAmount` | `number` | Yes | `subtotal - discountAmount + taxAmount + securityDeposit` |
| `status` | `string` | Yes | `pending` \| `confirmed` \| `active` \| `completed` \| `cancelled` \| `rejected` |
| `paymentStatus` | `string` | Yes | `pending` \| `authorized` \| `paid` \| `partially_refunded` \| `refunded` \| `failed` |
| `notes` | `string` | No | Customer special requests |
| `rejectionReason` | `string` | No | Required when `status == "rejected"` |
| `cancellationReason` | `string` | No | Reason when cancelled |
| `cancellationFee` | `number` | No | Computed fee if cancelled late |
| `reviewedBy` | `string` | No | Admin UID |
| `reviewedAt` | `timestamp` | No | Server timestamp |
| `createdAt` | `timestamp` | Yes | Server timestamp |
| `updatedAt` | `timestamp` | Yes | Server timestamp |

**Conflict Prevention Rule:**
Two bookings for the same `vehicleId` conflict if both have `status` in `["pending", "confirmed", "active"]` and:
`existing.pickupDate < requested.returnDate && existing.returnDate > requested.pickupDate`.
Checked inside a Firestore Transaction on `createBooking` and before `confirm`/`approve` transitions.

---

### 6. `payments/{paymentId}`
Financial ledger for charges, deposits, and refunds. Protected: customers can read their own payments; only Cloud Functions / Admins can create or mutate payment status.

| Field | Type | Required | Access / Notes |
|---|---|---|---|
| `id` | `string` | Yes | Document ID |
| `bookingId` | `string` | Yes | Foreign key -> `bookings/{bookingId}` |
| `bookingCode` | `string` | Yes | Denormalized booking code |
| `userId` | `string` | Yes | Foreign key -> `users/{uid}` |
| `customerName` | `string` | No | Snapshot |
| `amount` | `number` | Yes | Rental + tax charged (`>= 0`) |
| `depositAmount` | `number` | Yes | Held deposit (`>= 0`) |
| `refundedAmount` | `number` | Yes | Total refunded (`>= 0`) |
| `currency` | `string` | Yes | Default `"INR"` |
| `method` | `string` | Yes | `card` \| `bank_transfer` \| `cash_at_pickup` |
| `status` | `string` | Yes | `pending` \| `authorized` \| `paid` \| `partially_refunded` \| `refunded` \| `failed` |
| `depositStatus` | `string` | Yes | `pending` \| `held` \| `released` \| `forfeited` |
| `transactionRef` | `string` | No | Gateway/receipt reference |
| `refundReason` | `string` | No | Admin note on refund |
| `processedBy` | `string` | No | Admin UID or `"system"` |
| `createdAt` | `timestamp` | Yes | Server timestamp |
| `updatedAt` | `timestamp` | Yes | Server timestamp |

---

### 7. `maintenance/{recordId}`
Vehicle servicing and inspection records (Admin-only).

| Field | Type | Required | Access / Notes |
|---|---|---|---|
| `id` | `string` | Yes | Document ID |
| `vehicleId` | `string` | Yes | Foreign key -> `vehicles/{vehicleId}` |
| `vehicleTitle` | `string` | Yes | Snapshot |
| `serviceType` | `string` | Yes | `Routine Service` \| `Tire Replacement` \| `Brake Inspection` \| `Body Repair` \| `Detailing` \| `Other` |
| `description` | `string` | Yes | Details of work |
| `vendor` | `string` | No | Service shop |
| `cost` | `number` | Yes | Cost (`>= 0`) |
| `scheduledDate` | `timestamp` | Yes | Start date |
| `completedDate` | `timestamp` | No | Completion date |
| `status` | `string` | Yes | `scheduled` \| `in_progress` \| `completed` \| `cancelled` |
| `createdBy` | `string` | Yes | Admin UID |
| `createdAt` | `timestamp` | Yes | Server timestamp |
| `updatedAt` | `timestamp` | Yes | Server timestamp |

---

### 8. `notifications/{notificationId}`
User and broadcast notifications pushed via FCM and displayed in-app.

| Field | Type | Required | Access / Notes |
|---|---|---|---|
| `id` | `string` | Yes | Document ID |
| `userId` | `string` | Yes | Target user UID or `"ALL"` for broadcast |
| `title` | `string` | Yes | Notification heading |
| `body` | `string` | Yes | Message body |
| `type` | `string` | Yes | `booking_update` \| `payment_update` \| `promo` \| `system` |
| `relatedBookingId` | `string` | No | Deep-link target |
| `read` | `boolean` | Yes | `false` initially; target user can set `true` |
| `createdBy` | `string` | No | `"system"` or Admin UID |
| `createdAt` | `timestamp` | Yes | Server timestamp |

---

### 9. `settings/{settingId}`
System-wide configuration documents (`pricing`, `bookingPolicy`, `company`). Readable by signed-in users (needed to display transparent tax/cancellation terms), writable only by Admins.

- **`settings/pricing`**:
  - `taxRate` (`number`, e.g. `0.18` GST)
  - `defaultDepositRate` (`number`, e.g. `0.25` or fixed per vehicle)
  - `weeklyDiscountPercent` (`number`, e.g. `10` for 7+ days)
  - `currency` (`string`, `"INR"`)
  - `updatedAt` (`timestamp`)
- **`settings/bookingPolicy`**:
  - `autoConfirmBookings` (`boolean`, default `false` — if `true`, new bookings start `confirmed`; if `false`, `pending` for admin review)
  - `freeCancellationHours` (`number`, default `24`)
  - `lateCancellationFeePercent` (`number`, default `20`)
  - `minRentalHours` (`number`, default `24`)
  - `maxRentalDays` (`number`, default `60`)
  - `requireLicenseVerification` (`boolean`, default `false`)
  - `updatedAt` (`timestamp`)
- **`settings/company`**:
  - `companyName` (`string`, `"DriveRent India"`)
  - `supportEmail` (`string`, `"support@driverent.in"`)
  - `supportPhone` (`string`, `"+91 8257 230199"`)
  - `defaultCity` (`string`, `"Sullia"`)
  - `defaultDistrict` (`string`, `"Dakshina Kannada"`)
  - `defaultState` (`string`, `"Karnataka"`)
  - `defaultCountry` (`string`, `"India"`)
  - `defaultPinCode` (`string`, `"574239"`)
  - `countryCode` (`string`, `"+91"`)
  - `timezone` (`string`, `"Asia/Kolkata"`)
  - `dateFormat` (`string`, `"DD/MM/YYYY"`)
  - `locale` (`string`, `"en-IN"`)
  - `pickupLocations` (`array<string>`)
  - `termsVersion` (`string`, `"2026.1-IN"`)
  - `updatedAt` (`timestamp`)

---

### 10. `audit_logs/{logId}`
Immutable audit trail written by Cloud Functions / Admin SDK (read-only for active Admins; clients cannot modify or delete).

| Field | Type | Required | Access / Notes |
|---|---|---|---|
| `id` | `string` | Yes | Document ID |
| `actorUid` | `string` | Yes | UID of user/admin or `"system"` |
| `actorEmail` | `string` | No | Email |
| `actorRole` | `string` | Yes | `admin` \| `customer` \| `system` |
| `action` | `string` | Yes | e.g. `BOOKING_CREATED`, `BOOKING_APPROVED`, `PAYMENT_REFUNDED`, `VEHICLE_UPDATED` |
| `entityType` | `string` | Yes | `booking` \| `vehicle` \| `payment` \| `user` \| `maintenance` \| `settings` \| `category` |
| `entityId` | `string` | Yes | Target document ID |
| `summary` | `string` | Yes | Human-readable summary |
| `metadata` | `map` | No | Extra structured diff/details |
| `createdAt` | `timestamp` | Yes | Server timestamp |

---

### 11. `support_tickets/{ticketId}` (Supporting Customer Help & Support)
Submitted by authenticated customers via Help & Support screen; readable by creator and active Admins.

| Field | Type | Required | Access / Notes |
|---|---|---|---|
| `id` | `string` | Yes | Document ID |
| `userId` | `string` | Yes | Creator UID |
| `userEmail` | `string` | Yes | Creator email |
| `subject` | `string` | Yes | 3–120 chars |
| `message` | `string` | Yes | 10–2000 chars |
| `bookingCode` | `string` | No | Optional related booking |
| `status` | `string` | Yes | `open` \| `resolved` |
| `createdAt` | `timestamp` | Yes | Server timestamp |
