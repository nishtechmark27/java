# DriveRent — Testing & Verification Guide

## Automated Test Suites

### 1. Supabase Pricing & Domain Logic Tests (`supabase/tests/pricing.test.js`)
```powershell
node --test supabase\tests\pricing.test.js
```
Verifies INR rental day calculation, 7+ day 10% weekly discount, 18% GST, security deposit multiplier, overlapping booking prevention, and cancellation fee policy.

### 2. Admin Desktop Unit Tests (`admin-desktop/`)
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :admin-desktop:test :admin-desktop:classes --no-daemon
```
Covers `AnalyticsCalculatorTest`, `DriveRentServiceDemoTest`, `SupabaseRestMapperTest`, and `UiHelperTest` (`₹` Indian numbering and `dd/MM/yyyy` IST formatting).

### 3. Customer Android Unit Tests & APK Build (`customer-android/`)
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
cd customer-android
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```
Covers `IndianFormatTest`, `PricingCalculatorTest`, and full Android Debug APK compilation.

### 4. Next.js Web Portal (`WEEBSITE/`) & Expo Go (`mobile-expo/`)
```powershell
cd WEEBSITE
npm run build

cd ..\mobile-expo
npx tsc --noEmit
```
