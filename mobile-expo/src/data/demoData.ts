import { AppNotification, BookedSlot, Booking, Category, UserProfile, Vehicle } from '../types/models';

export const PICKUP_HUBS = [
  'Sullia Town Hub (KVG Circle), Karnataka 574239',
  'Puttur Bus Stand Hub, Dakshina Kannada',
  'Kukke Subrahmanya Road Hub, Dakshina Kannada',
  'Mangaluru International Airport (IXE), Karnataka',
  'Bengaluru Koramangala Hub, Karnataka',
];

export const INITIAL_CATEGORIES: Category[] = [
  { id: 'hatchback', name: 'Hatchback', depositMultiplier: 1.0 },
  { id: 'sedan', name: 'Sedan', depositMultiplier: 1.0 },
  { id: 'suv', name: 'SUV & MUV', depositMultiplier: 1.2 },
  { id: 'electric', name: 'Electric', depositMultiplier: 1.1 },
  { id: 'van', name: 'MPV & Van', depositMultiplier: 1.25 },
];

export const INITIAL_VEHICLES: Vehicle[] = [
  {
    id: 'veh-tata-nexon-ev-2025',
    title: '2025 Tata Nexon.ev Empowered LR',
    categoryId: 'electric',
    categoryName: 'Electric',
    dailyRate: 3200,
    securityDeposit: 6000,
    transmission: 'Automatic',
    fuelType: 'Electric',
    seats: 5,
    licensePlate: 'KA-21-EV-9042',
    location: 'Sullia Town Hub (KVG Circle), Karnataka 574239',
    status: 'available',
    rating: 4.9,
    imageUrl: 'https://images.unsplash.com/photo-1560958089-b8a1929cea89?auto=format&fit=crop&w=900&q=80',
    description: '465 km ARAI range electric compact SUV ideal for Sullia–Mangaluru and Western Ghats drives.',
    features: ['360 Camera', 'Ventilated Seats', 'Fast Charging', 'Hill Hold'],
  },
  {
    id: 'veh-mahindra-xuv700-2025',
    title: '2025 Mahindra XUV700 AX7L AWD',
    categoryId: 'suv',
    categoryName: 'SUV & MUV',
    dailyRate: 4800,
    securityDeposit: 10000,
    transmission: 'Automatic',
    fuelType: 'Diesel',
    seats: 7,
    licensePlate: 'KA-21-MC-4418',
    location: 'Sullia Town Hub (KVG Circle), Karnataka 574239',
    status: 'available',
    rating: 4.8,
    imageUrl: 'https://images.unsplash.com/photo-1555215695-3004980ad54e?auto=format&fit=crop&w=900&q=80',
    description: '7-seater flagship AWD SUV built for Sampaje Ghat, Coorg, and Kukke Subrahmanya drives.',
    features: ['AWD', 'ADAS Level 2', 'Panoramic Skyroof', 'Dual HD Screens'],
  },
  {
    id: 'veh-honda-city-hybrid-2025',
    title: '2025 Honda City e:HEV ZX',
    categoryId: 'sedan',
    categoryName: 'Sedan',
    dailyRate: 2800,
    securityDeposit: 5000,
    transmission: 'Automatic',
    fuelType: 'Hybrid',
    seats: 5,
    licensePlate: 'KA-19-MD-1189',
    location: 'Puttur Bus Stand Hub, Dakshina Kannada',
    status: 'available',
    rating: 4.8,
    imageUrl: 'https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb?auto=format&fit=crop&w=900&q=80',
    description: 'Strong-hybrid executive sedan delivering 27 km/l mileage across Dakshina Kannada.',
    features: ['27 km/l Hybrid', 'Honda Sensing', 'LaneWatch Camera'],
  },
  {
    id: 'veh-maruti-swift-2025',
    title: '2025 Maruti Suzuki Swift ZXi+ AMT',
    categoryId: 'hatchback',
    categoryName: 'Hatchback',
    dailyRate: 1650,
    securityDeposit: 3000,
    transmission: 'Automatic',
    fuelType: 'Petrol',
    seats: 5,
    licensePlate: 'KA-21-MA-7701',
    location: 'Sullia Town Hub (KVG Circle), Karnataka 574239',
    status: 'available',
    rating: 4.7,
    imageUrl: 'https://images.unsplash.com/photo-1549317661-bd32c8ce0db2?auto=format&fit=crop&w=900&q=80',
    description: 'Nimble and economical hatchback for daily Sullia town commutes and local trips.',
    features: ['6 Airbags', 'Cruise Control', 'Rear Camera'],
  },
  {
    id: 'veh-toyota-innova-hycross-2025',
    title: '2025 Toyota Innova Hycross ZX(O)',
    categoryId: 'van',
    categoryName: 'MPV & Van',
    dailyRate: 4500,
    securityDeposit: 9000,
    transmission: 'Automatic',
    fuelType: 'Hybrid',
    seats: 7,
    licensePlate: 'KA-19-MG-3088',
    location: 'Mangaluru International Airport (IXE), Karnataka',
    status: 'available',
    rating: 4.9,
    imageUrl: 'https://images.unsplash.com/photo-1519641471654-76ce0107ad1b?auto=format&fit=crop&w=900&q=80',
    description: '7-seater hybrid MPV with Ottoman captain seats for Subrahmanya, Coorg, and IXE transfers.',
    features: ['7 Seats Ottoman', 'Strong Hybrid', 'Dual Zone AC', 'JBL Audio'],
  },
];

const now = Date.now();
const DAY = 24 * 60 * 60 * 1000;

export const INITIAL_SLOTS: Record<string, BookedSlot[]> = {
  'veh-tata-nexon-ev-2025': [
    {
      bookingId: 'demo-slot-1',
      pickupDateMs: now + 10 * DAY,
      returnDateMs: now + 12 * DAY,
      status: 'confirmed',
    },
  ],
};

export const INITIAL_BOOKINGS: Booking[] = [
  {
    id: 'demo-bk-101',
    bookingCode: 'DR-2026-KA4109',
    vehicleId: 'veh-honda-city-hybrid-2025',
    vehicleTitle: '2025 Honda City e:HEV ZX',
    pickupLocation: 'Sullia Town Hub (KVG Circle), Karnataka 574239',
    returnLocation: 'Sullia Town Hub (KVG Circle), Karnataka 574239',
    pickupDateMs: now + 3 * DAY,
    returnDateMs: now + 6 * DAY,
    rentalDays: 3,
    subtotal: 8400,
    discountAmount: 0,
    taxAmount: 1512,
    securityDeposit: 5000,
    totalAmount: 14912,
    status: 'confirmed',
    paymentStatus: 'authorized',
  },
];

export const INITIAL_NOTIFICATIONS: AppNotification[] = [
  {
    id: 'demo-n-1',
    title: 'Booking Confirmed',
    body: 'Reservation DR-2026-KA4109 for 2025 Honda City e:HEV ZX at Sullia Town Hub is confirmed.',
    createdAtMs: now - 3600_000,
    read: false,
    relatedBookingId: 'demo-bk-101',
  },
];

export const INITIAL_PROFILE: UserProfile = {
  uid: 'demo-customer',
  fullName: 'Karthik Gowda',
  email: 'karthik.gowda@example.in',
  phone: '+91 94480 12345',
  address: 'Main Road, Near KVG Medical College',
  city: 'Sullia',
  district: 'Dakshina Kannada',
  state: 'Karnataka',
  pinCode: '574239',
  preferredCurrency: 'INR',
  timezone: 'Asia/Kolkata',
  locale: 'en-IN',
  driverLicenseNumber: 'KA21-20220088392',
  driverLicenseExpiry: '30/09/2032',
  licenseVerified: true,
};
