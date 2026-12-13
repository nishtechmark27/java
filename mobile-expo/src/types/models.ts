export interface Category {
  id: string;
  name: string;
  depositMultiplier: number;
}

export interface Vehicle {
  id: string;
  title: string;
  categoryId: string;
  categoryName: string;
  dailyRate: number;
  securityDeposit: number;
  transmission: string;
  fuelType: string;
  seats: number;
  licensePlate: string;
  location: string;
  status: 'available' | 'rented' | 'maintenance';
  rating: number;
  imageUrl: string;
  description: string;
  features: string[];
}

export interface BookedSlot {
  bookingId: string;
  pickupDateMs: number;
  returnDateMs: number;
  status: string;
}

export interface BookingQuote {
  rentalDays: number;
  dailyRate: number;
  subtotal: number;
  discountAmount: number;
  taxRate: number;
  taxAmount: number;
  securityDeposit: number;
  totalAmount: number;
}

export interface Booking {
  id: string;
  bookingCode: string;
  vehicleId: string;
  vehicleTitle: string;
  pickupLocation: string;
  returnLocation: string;
  pickupDateMs: number;
  returnDateMs: number;
  rentalDays: number;
  subtotal: number;
  discountAmount: number;
  taxAmount: number;
  securityDeposit: number;
  totalAmount: number;
  status: 'pending' | 'confirmed' | 'active' | 'completed' | 'cancelled' | 'rejected';
  paymentStatus: string;
  notes?: string;
}

export interface AppNotification {
  id: string;
  title: string;
  body: string;
  createdAtMs: number;
  read: boolean;
  relatedBookingId?: string;
}

export interface UserProfile {
  uid: string;
  fullName: string;
  email: string;
  phone: string;
  address: string;
  city: string;
  district: string;
  state: string;
  pinCode: string;
  preferredCurrency: 'INR';
  timezone: 'Asia/Kolkata';
  locale: 'en-IN';
  driverLicenseNumber: string;
  driverLicenseExpiry: string;
  licenseVerified: boolean;
}
