-- ============================================================================
-- DriveRent India (Sullia, Dakshina Kannada, Karnataka) — Seed Data
-- Run after 202612150001_initial_schema.sql in Supabase SQL Editor.
-- ============================================================================

insert into public.settings (id, data) values
('pricing', '{
  "taxRate": 0.18,
  "defaultDepositRate": 0.25,
  "weeklyDiscountPercent": 10,
  "currency": "INR"
}'::jsonb),
('bookingPolicy', '{
  "autoConfirmBookings": false,
  "freeCancellationHours": 24,
  "lateCancellationFeePercent": 20,
  "minRentalHours": 24,
  "maxRentalDays": 60,
  "requireLicenseVerification": false
}'::jsonb),
('company', '{
  "companyName": "DriveRent India",
  "supportEmail": "support@driverent.in",
  "supportPhone": "+91 8257 230199",
  "defaultCity": "Sullia",
  "defaultDistrict": "Dakshina Kannada",
  "defaultState": "Karnataka",
  "defaultCountry": "India",
  "defaultPinCode": "574239",
  "countryCode": "+91",
  "timezone": "Asia/Kolkata",
  "dateFormat": "DD/MM/YYYY",
  "locale": "en-IN",
  "pickupLocations": [
    "Sullia Town Hub (KVG Circle), Karnataka 574239",
    "Puttur Bus Stand Hub, Dakshina Kannada",
    "Kukke Subrahmanya Road Hub, Dakshina Kannada",
    "Mangaluru International Airport (IXE), Karnataka",
    "Bengaluru Koramangala Hub, Karnataka"
  ],
  "termsVersion": "2026.1-IN"
}'::jsonb)
on conflict (id) do update set data = excluded.data, updated_at = now();

insert into public.categories (id, name, description, icon_name, sort_order, deposit_multiplier, active) values
('hatchback', 'Hatchback', 'Compact city & highway hatchbacks', 'directions_car', 1, 1.00, true),
('sedan', 'Sedan', 'Executive & family sedans', 'directions_car', 2, 1.00, true),
('suv', 'SUV & MUV', 'Ghat-ready SUVs & hill-drive crossovers', 'suv', 3, 1.20, true),
('electric', 'Electric', 'Zero-emission EVs', 'bolt', 4, 1.10, true),
('van', 'MPV & Van', '7-9 seater group & pilgrimage travel', 'airport_shuttle', 5, 1.25, true)
on conflict (id) do update set
  name = excluded.name,
  description = excluded.description,
  sort_order = excluded.sort_order,
  deposit_multiplier = excluded.deposit_multiplier,
  active = excluded.active,
  updated_at = now();

insert into public.vehicles (
  id, make, model, year, title, category_id, category_name, daily_rate, security_deposit,
  transmission, fuel_type, seats, doors, luggage_capacity, mileage_km, license_plate,
  color, location, description, features, image_urls, status, rating, review_count, archived
) values
(
  'veh-tata-nexon-ev-2025', 'Tata', 'Nexon.ev Empowered LR', 2025,
  '2025 Tata Nexon.ev Empowered LR', 'electric', 'Electric', 3200, 6000,
  'Automatic', 'Electric', 5, 5, 3, 6420, 'KA-21-EV-9042',
  'Pristine White', 'Sullia Town Hub (KVG Circle), Karnataka 574239',
  '465 km ARAI range electric compact SUV ideal for Sullia-Mangaluru and Western Ghats drives.',
  array['360 Camera', 'Ventilated Seats', 'Fast Charging', 'Apple CarPlay', 'Hill Hold'],
  array['https://images.unsplash.com/photo-1560958089-b8a1929cea89?auto=format&fit=crop&w=1200&q=80'],
  'available', 4.90, 42, false
),
(
  'veh-mahindra-xuv700-2025', 'Mahindra', 'XUV700 AX7L AWD', 2025,
  '2025 Mahindra XUV700 AX7L AWD', 'suv', 'SUV & MUV', 4800, 10000,
  'Automatic', 'Diesel', 7, 5, 5, 11200, 'KA-21-MC-4418',
  'Everest White', 'Sullia Town Hub (KVG Circle), Karnataka 574239',
  '7-seater flagship AWD SUV built effortlessly for Sampaje Ghat, Coorg, Subrahmanya, and family highway trips.',
  array['AWD', 'ADAS Level 2', 'Panoramic Skyroof', 'Dual HD Screens', 'Sony 3D Audio'],
  array['https://images.unsplash.com/photo-1555215695-3004980ad54e?auto=format&fit=crop&w=1200&q=80'],
  'available', 4.80, 37, false
),
(
  'veh-honda-city-hybrid-2025', 'Honda', 'City e:HEV ZX', 2025,
  '2025 Honda City e:HEV ZX', 'sedan', 'Sedan', 2800, 5000,
  'Automatic', 'Hybrid', 5, 4, 3, 9850, 'KA-19-MD-1189',
  'Lunar Silver', 'Puttur Bus Stand Hub, Dakshina Kannada',
  'Ultra-quiet strong-hybrid executive sedan delivering 27 km/l mileage between Sullia, Puttur, and Mangaluru.',
  array['27 km/l Hybrid', 'Honda Sensing', 'LaneWatch Camera', 'Wireless CarPlay'],
  array['https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb?auto=format&fit=crop&w=1200&q=80'],
  'available', 4.80, 54, false
),
(
  'veh-maruti-swift-2025', 'Maruti Suzuki', 'Swift ZXi+ AMT', 2025,
  '2025 Maruti Suzuki Swift ZXi+ AMT', 'hatchback', 'Hatchback', 1650, 3000,
  'Automatic', 'Petrol', 5, 5, 2, 7300, 'KA-21-MA-7701',
  'Pearl Arctic White', 'Sullia Town Hub (KVG Circle), Karnataka 574239',
  'Nimble and economical hatchback for daily Sullia town commutes, college visits, and Dakshina Kannada errands.',
  array['6 Airbags', '9-inch SmartPlay', 'Cruise Control', 'Rear Camera', 'Keyless Entry'],
  array['https://images.unsplash.com/photo-1549317661-bd32c8ce0db2?auto=format&fit=crop&w=1200&q=80'],
  'available', 4.70, 63, false
),
(
  'veh-toyota-innova-hycross-2025', 'Toyota', 'Innova Hycross ZX(O)', 2025,
  '2025 Toyota Innova Hycross ZX(O)', 'van', 'MPV & Van', 4500, 9000,
  'Automatic', 'Hybrid', 7, 5, 6, 14100, 'KA-19-MG-3088',
  'Super White', 'Mangaluru International Airport (IXE), Karnataka',
  'Premium 7-seater hybrid MPV with Ottoman captain seats for Kukke Subrahmanya, Coorg, and airport transfers.',
  array['7 Seats Ottoman', 'Strong Hybrid', 'Dual Zone AC', 'JBL Audio', 'Powered Tailgate'],
  array['https://images.unsplash.com/photo-1519641471654-76ce0107ad1b?auto=format&fit=crop&w=1200&q=80'],
  'available', 4.90, 29, false
)
on conflict (id) do update set
  title = excluded.title,
  daily_rate = excluded.daily_rate,
  security_deposit = excluded.security_deposit,
  location = excluded.location,
  updated_at = now();
