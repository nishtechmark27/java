# DriveRent India — Vehicle Rental Management System

DriveRent is a complete Vehicle Rental Management ecosystem localized for **Sullia, Dakshina Kannada, Karnataka, India** (**INR ₹** Indian numbering, **+91**, **DD/MM/YYYY**, **Asia/Kolkata** timezone) and powered by **Supabase**:

1. **`supabase/`** — PostgreSQL schema (`12` tables), GIST overlap-prevention constraint, Row-Level Security (RLS), `SECURITY DEFINER` RPCs (`calculate_booking_quote`, `create_booking`, `update_booking_status`, `record_payment_or_refund`, `send_admin_notification`), Storage buckets, seed data, and unit tests.
2. **`admin-desktop/`** — Windows & macOS administrator console built with **Java 25, JavaFX 25, FXML, CSS**, and Supabase REST/Auth/Storage/RPC clients.
3. **`customer-android/`** — Native Android customer app built with **Java, XML, Material 3**, OkHttp/Gson, and Supabase REST/Auth/Storage/RPC clients.
4. **`mobile-expo/`** — **Expo Go** React Native TypeScript mobile companion client wired to Supabase.
5. **`WEEBSITE/`** — **Next.js App Router + `@supabase/ssr` + `@supabase/supabase-js`** web portal, INR quote calculator, fleet showcase, live bookings, and APK/Windows installer downloads.

---

## Quick Start

### 1. Apply Supabase Database Schema
Run `supabase/migrations/202612150001_initial_schema.sql`, `supabase/seed.sql`, and `supabase/scripts/bootstrap-admin.sql` in your Supabase SQL Editor. See [docs/SUPABASE_SETUP.md](file:///c:/nischal/code/java/docs/SUPABASE_SETUP.md).

### 2. Run Applications Locally
- **Next.js Website:** `.\WEEBSITE\serve-website.ps1` (`http://localhost:8095/`)
- **Admin Desktop (Windows/macOS):** `.\run-admin.ps1` (or extract `dist/DriveRent-Admin-Windows.zip` and run `DriveRentAdmin.exe`)
- **Customer Android:** `.\run-mobile.ps1` (or install `dist/DriveRent-Customer.apk`)
- **Expo Go:** `cd mobile-expo; npx expo start`

See [docs/TESTING.md](file:///c:/nischal/code/java/docs/TESTING.md) for all automated test commands.
