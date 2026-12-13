# DriveRent — Firebase Setup & Deployment Guide

Follow these steps to connect **both** the Customer Android App and the Admin Desktop Console to a single Firebase project.

---

## 1. Create & Configure Your Firebase Project
1. Go to the [Firebase Console](https://console.firebase.google.com/) and create a project (e.g., `driverent-prod`).
2. Enable the following services:
   - **Authentication**: Enable **Email/Password** sign-in provider.
   - **Cloud Firestore**: Create database in **Standard / Native mode**.
   - **Firebase Storage**: Enable default storage bucket.
   - **Cloud Functions**: Upgrade project to **Blaze** plan (required by Firebase for Cloud Functions v2 deployment).
   - **App Check**: Register your Android app with **Play Integrity** (and copy a debug token for local debug builds if enforcing App Check).

---

## 2. Deploy Rules, Indexes, and Cloud Functions
```powershell
cd firebase
Copy-Item .firebaserc.example .firebaserc
# Edit .firebaserc and replace YOUR_FIREBASE_PROJECT_ID with your actual project ID

cd functions
npm install
npm test
cd ..

npx -y firebase-tools@latest login
npx -y firebase-tools@latest deploy --only firestore,storage,functions,auth
```

---

## 3. Seed Initial Data & Create First Super Admin
1. Download a **temporary** Service Account key JSON in Firebase Console (`Project Settings > Service accounts > Generate new private key`) and save it **outside** the repository (never commit it).
2. Set `GOOGLE_APPLICATION_CREDENTIALS` and run the seed & admin bootstrap scripts:
   ```powershell
   $env:GOOGLE_APPLICATION_CREDENTIALS = "C:\secure\driverent-service-account.json"
   cd firebase\functions
   node ..\scripts\seed-database.js
   node ..\scripts\bootstrap-admin.js admin@yourdomain.com "StrongAdminPass123!" "Alex Morgan"
   ```

---

## 4. Connect Customer Android App (`customer-android/`)
1. In Firebase Console, add an **Android App** with package name `com.driverent.customer`.
2. Download `google-services.json` (or run `npx -y firebase-tools@latest apps:sdkconfig ANDROID <APP_ID> --project <PROJECT_ID>`).
3. Place it at:
   `customer-android/app/google-services.json` (gitignored).
4. Rebuild the Android app (`.\gradlew.bat assembleDebug`). The `com.google.gms.google-services` plugin activates automatically when `google-services.json` exists.

---

## 5. Connect Admin Desktop App (`admin-desktop/`)
1. In Firebase Console > **Project Settings > General**, copy:
   - **Project ID**
   - **Web API Key**
   - **Storage Bucket** (e.g., `<project-id>.firebasestorage.app`)
2. Launch `admin-desktop` (`.\gradlew.bat run`), click **Configure Firebase** on the Sign-In screen (or go to **Settings & Profile**), enter those values, and click **Save Config**.
   - Settings are persisted locally in `~/.driverent/desktop-config.json`.
   - No service account key is ever embedded in the desktop app; all operations use the signed-in admin's Firebase ID Token enforced by Security Rules and Cloud Functions.
3. Sign in with the admin email/password created in Step 3.

---

## 6. Running with Firebase Local Emulator Suite (Offline / Dev)
```powershell
cd firebase
npx -y firebase-tools@latest emulators:start
```
In another terminal, seed the emulator:
```powershell
$env:FIRESTORE_EMULATOR_HOST = "127.0.0.1:8080"
$env:FIREBASE_AUTH_EMULATOR_HOST = "127.0.0.1:9099"
cd firebase\functions
node ..\scripts\seed-database.js
node ..\scripts\bootstrap-admin.js admin@driverent.local "AdminPass123!" "Local Admin"
```
Then in Admin Desktop **Configure Firebase**, check **Use Local Firebase Emulator Suite (127.0.0.1)** and sign in with `admin@driverent.local`.
