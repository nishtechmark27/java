import { AppNotification, BookedSlot, Booking, Category, UserProfile, Vehicle } from '../types/models';

export const SUPABASE_URL = 'https://dzstfpcfhiygahcalkkc.supabase.co';
export const SUPABASE_PUBLISHABLE_KEY = 'sb_publishable_Sk7NSgjbEuGSNxJacXaB2A_ByLrWeL3';

interface SessionState {
  accessToken: string;
  userId: string;
  email: string;
}

let session: SessionState | null = null;

function headers(extra: Record<string, string> = {}): Record<string, string> {
  return {
    apikey: SUPABASE_PUBLISHABLE_KEY,
    Authorization: `Bearer ${session?.accessToken ?? SUPABASE_PUBLISHABLE_KEY}`,
    'Content-Type': 'application/json',
    ...extra,
  };
}

export function isSupabaseSignedIn(): boolean {
  return session !== null;
}

export async function signInSupabase(email: string, password: string): Promise<SessionState> {
  const res = await fetch(`${SUPABASE_URL}/auth/v1/token?grant_type=password`, {
    method: 'POST',
    headers: headers(),
    body: JSON.stringify({ email, password }),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.msg || data.error_description || 'Sign in failed');
  session = { accessToken: data.access_token, userId: data.user.id, email: data.user.email };
  return session;
}

export function signOutSupabase() {
  session = null;
}

export async function fetchSupabaseFleet(): Promise<{ categories: Category[]; vehicles: Vehicle[] } | null> {
  try {
    const [catRes, vehRes] = await Promise.all([
      fetch(`${SUPABASE_URL}/rest/v1/categories?active=eq.true&order=sort_order.asc`, { headers: headers() }),
      fetch(`${SUPABASE_URL}/rest/v1/vehicles?archived=eq.false&order=title.asc`, { headers: headers() }),
    ]);
    if (!catRes.ok || !vehRes.ok) return null;
    const catRows = await catRes.json();
    const vehRows = await vehRes.json();
    if (!Array.isArray(vehRows) || vehRows.length === 0) return null;

    const categories: Category[] = catRows.map((c: any) => ({
      id: c.id,
      name: c.name,
      depositMultiplier: Number(c.deposit_multiplier ?? 1.0),
    }));

    const vehicles: Vehicle[] = vehRows.map((v: any) => ({
      id: v.id,
      title: v.title,
      categoryId: v.category_id,
      categoryName: v.category_name,
      dailyRate: Number(v.daily_rate),
      securityDeposit: Number(v.security_deposit),
      transmission: v.transmission,
      fuelType: v.fuel_type,
      seats: Number(v.seats),
      licensePlate: v.license_plate,
      location: v.location,
      status: v.status,
      rating: Number(v.rating ?? 5.0),
      imageUrl: Array.isArray(v.image_urls) && v.image_urls.length > 0 ? v.image_urls[0] : '',
      description: v.description ?? '',
      features: Array.isArray(v.features) ? v.features : [],
    }));
    return { categories, vehicles };
  } catch {
    return null;
  }
}

export async function fetchSupabaseBookedSlots(vehicleId: string): Promise<BookedSlot[]> {
  const res = await fetch(`${SUPABASE_URL}/rest/v1/booked_slots?vehicle_id=eq.${encodeURIComponent(vehicleId)}`, {
    headers: headers(),
  });
  if (!res.ok) return [];
  const rows = await res.json();
  return rows.map((r: any) => ({
    bookingId: r.booking_id,
    pickupDateMs: Date.parse(r.pickup_date),
    returnDateMs: Date.parse(r.return_date),
    status: r.status,
  }));
}

export async function updateSupabaseProfile(profile: UserProfile): Promise<void> {
  if (!session) return;
  await fetch(`${SUPABASE_URL}/rest/v1/profiles?id=eq.${session.userId}`, {
    method: 'PATCH',
    headers: headers({ Prefer: 'return=minimal' }),
    body: JSON.stringify({
      full_name: profile.fullName,
      phone: profile.phone,
      address: profile.address,
      city: profile.city,
      district: profile.district,
      state: profile.state,
      pin_code: profile.pinCode,
      driver_license_number: profile.driverLicenseNumber,
      driver_license_expiry: profile.driverLicenseExpiry,
    }),
  });
}

export async function fetchSupabaseBookings(): Promise<Booking[]> {
  if (!session) return [];
  const res = await fetch(`${SUPABASE_URL}/rest/v1/bookings?user_id=eq.${session.userId}&order=created_at.desc`, {
    headers: headers(),
  });
  if (!res.ok) return [];
  const rows = await res.json();
  return rows.map((b: any) => ({
    id: b.id,
    bookingCode: b.booking_code,
    vehicleId: b.vehicle_id,
    vehicleTitle: b.vehicle_title,
    pickupLocation: b.pickup_location,
    returnLocation: b.return_location,
    pickupDateMs: Date.parse(b.pickup_date),
    returnDateMs: Date.parse(b.return_date),
    rentalDays: b.rental_days,
    subtotal: Number(b.subtotal),
    discountAmount: Number(b.discount_amount),
    taxAmount: Number(b.tax_amount),
    securityDeposit: Number(b.security_deposit),
    totalAmount: Number(b.total_amount),
    status: b.status,
    paymentStatus: b.payment_status,
  }));
}

export async function fetchSupabaseNotifications(): Promise<AppNotification[]> {
  if (!session) return [];
  const res = await fetch(
    `${SUPABASE_URL}/rest/v1/notifications?or=(user_id.eq.${session.userId},user_id.eq.ALL)&order=created_at.desc`,
    { headers: headers() }
  );
  if (!res.ok) return [];
  const rows = await res.json();
  return rows.map((n: any) => ({
    id: n.id,
    title: n.title,
    body: n.body,
    createdAtMs: Date.parse(n.created_at),
    read: Boolean(n.read),
    relatedBookingId: n.related_booking_id,
  }));
}
