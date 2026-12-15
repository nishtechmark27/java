# DriveRent India — Supabase Setup & Deployment Guide

Follow these steps to connect **all DriveRent clients** (`WEEBSITE/`, `customer-android/`, `admin-desktop/`, and `mobile-expo/`) to your single Supabase project (`https://dzstfpcfhiygahcalkkc.supabase.co`).

---

## 1. Apply Database Schema, RLS, RPCs & Storage Buckets
1. Open your **Supabase Dashboard → SQL Editor**.
2. Paste and run **`supabase/migrations/202612150001_initial_schema.sql`** in full.
   - Creates 12 PostgreSQL tables (`profiles`, `admins`, `categories`, `vehicles`, `bookings`, `booked_slots`, `payments`, `maintenance`, `notifications`, `settings`, `audit_logs`, `support_tickets`).
   - Adds `bookings_no_overlap` GIST exclusion constraint to prevent overlapping vehicle bookings.
   - Enables Row-Level Security (RLS) on every table.
   - Creates `SECURITY DEFINER` RPCs: `calculate_booking_quote`, `create_booking`, `update_booking_status`, `record_payment_or_refund`, `send_admin_notification`.
   - Creates `vehicle-images` and `user-avatars` Storage buckets with policies.
3. Paste and run **`supabase/seed.sql`** to populate Sullia/Dakshina Kannada/Karnataka categories, settings (`INR`, `18%` GST, `Asia/Kolkata`, `DD/MM/YYYY`), and initial fleet.

---

## 2. Create First Administrator Account
1. In **Supabase Dashboard → Authentication → Users**, invite or create an admin user (e.g., `admin@driverent.in`).
2. Open **`supabase/scripts/bootstrap-admin.sql`**, ensure the email matches, and run it in the SQL Editor to insert the user into `public.admins` with `role = 'super_admin'` and `active = true`.

---

## 3. Configure & Run Each Application

### A. Next.js Web Portal (`WEEBSITE/`)
1. Copy `WEEBSITE/.env.example` to `WEEBSITE/.env.local` (already configured with your Supabase URL and Publishable Key; never commit `.env.local` or secret keys).
2. Start the website:
   ```powershell
   .\WEEBSITE\serve-website.ps1
   ```
   Open `http://localhost:8095/`.

### B. Admin Desktop Console (`admin-desktop/`)
1. Run `.\run-admin.ps1` (or unzip `dist/DriveRent-Admin-Windows.zip` and double-click `DriveRentAdmin.exe`).
2. Supabase URL and Publishable Key are pre-filled (editable under **Configure Supabase** or **Settings & Profile**, saved locally in `~/.driverent/desktop-supabase-config.json`).
3. Sign in with your bootstrapped `public.admins` account, or click **Enter Demo Preview Mode** to explore offline.

### C. Customer Android App (`customer-android/`)
1. Configured via `BuildConfig.SUPABASE_URL` and `BuildConfig.SUPABASE_PUBLISHABLE_KEY` in `customer-android/app/build.gradle.kts`.
2. Build & install: `.\run-mobile.ps1` or install `dist/DriveRent-Customer.apk` directly on your phone.

### D. Expo Go Client (`mobile-expo/`)
```powershell
cd mobile-expo
npx expo start
```
Scan the QR code with **Expo Go**.
