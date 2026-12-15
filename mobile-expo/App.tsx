import React, { useEffect, useState } from 'react';
import { SafeAreaView, StyleSheet, Text, TouchableOpacity, View } from 'react-native';
import { StatusBar } from 'expo-status-bar';
import {
  INITIAL_BOOKINGS,
  INITIAL_CATEGORIES,
  INITIAL_NOTIFICATIONS,
  INITIAL_PROFILE,
  INITIAL_SLOTS,
  INITIAL_VEHICLES,
} from './src/data/demoData';
import { fetchSupabaseFleet } from './src/services/supabase';
import { AppNotification, BookedSlot, Booking, BookingQuote, UserProfile, Vehicle } from './src/types/models';
import { hasDateConflict } from './src/utils/format';
import ExploreTab from './src/screens/ExploreTab';
import BookingsTab from './src/screens/BookingsTab';
import AlertsTab from './src/screens/AlertsTab';
import ProfileTab from './src/screens/ProfileTab';

type TabKey = 'explore' | 'bookings' | 'alerts' | 'profile';

export default function App() {
  const [tab, setTab] = useState<TabKey>('explore');
  const [vehicles, setVehicles] = useState<Vehicle[]>(INITIAL_VEHICLES);
  const [categories, setCategories] = useState(INITIAL_CATEGORIES);
  const [supabaseLive, setSupabaseLive] = useState(false);

  useEffect(() => {
    fetchSupabaseFleet().then((data) => {
      if (data && data.vehicles.length > 0) {
        setVehicles(data.vehicles);
        if (data.categories.length > 0) setCategories(data.categories);
        setSupabaseLive(true);
      }
    });
  }, []);
  const [bookedSlots, setBookedSlots] = useState<Record<string, BookedSlot[]>>(INITIAL_SLOTS);
  const [bookings, setBookings] = useState<Booking[]>(INITIAL_BOOKINGS);
  const [notifications, setNotifications] = useState<AppNotification[]>(INITIAL_NOTIFICATIONS);
  const [profile, setProfile] = useState<UserProfile>(INITIAL_PROFILE);

  const unreadCount = notifications.filter((n) => !n.read).length;

  const handleCreateBooking = ({
    vehicle,
    pickupMs,
    returnMs,
    pickupHub,
    returnHub,
    quote,
    notes,
  }: {
    vehicle: Vehicle;
    pickupMs: number;
    returnMs: number;
    pickupHub: string;
    returnHub: string;
    quote: BookingQuote;
    notes: string;
  }): string | null => {
    const existing = bookedSlots[vehicle.id] ?? [];
    if (hasDateConflict(pickupMs, returnMs, existing)) {
      return 'Selected dates conflict with an existing reservation.';
    }
    const id = `expo-bk-${Date.now()}`;
    const code = `DR-2026-${Math.random().toString(16).slice(2, 8).toUpperCase()}`;
    const newBooking: Booking = {
      id,
      bookingCode: code,
      vehicleId: vehicle.id,
      vehicleTitle: vehicle.title,
      pickupLocation: pickupHub,
      returnLocation: returnHub,
      pickupDateMs: pickupMs,
      returnDateMs: returnMs,
      rentalDays: quote.rentalDays,
      subtotal: quote.subtotal,
      discountAmount: quote.discountAmount,
      taxAmount: quote.taxAmount,
      securityDeposit: quote.securityDeposit,
      totalAmount: quote.totalAmount,
      status: 'pending',
      paymentStatus: 'authorized',
      notes,
    };

    setBookings((prev) => [newBooking, ...prev]);
    setBookedSlots((prev) => ({
      ...prev,
      [vehicle.id]: [...existing, { bookingId: id, pickupDateMs: pickupMs, returnDateMs: returnMs, status: 'pending' }],
    }));
    setNotifications((prev) => [
      {
        id: `n-${Date.now()}`,
        title: 'Booking Submitted',
        body: `Reservation ${code} for ${vehicle.title} is pending admin review.`,
        createdAtMs: Date.now(),
        read: false,
        relatedBookingId: id,
      },
      ...prev,
    ]);
    setTab('bookings');
    return null;
  };

  const handleCancelBooking = (bookingId: string) => {
    const target = bookings.find((b) => b.id === bookingId);
    if (!target) return;
    setBookings((prev) =>
      prev.map((b) => (b.id === bookingId ? { ...b, status: 'cancelled', paymentStatus: 'refunded' } : b))
    );
    setBookedSlots((prev) => ({
      ...prev,
      [target.vehicleId]: (prev[target.vehicleId] ?? []).filter((s) => s.bookingId !== bookingId),
    }));
  };

  return (
    <SafeAreaView style={styles.safe}>
      <StatusBar style="dark" />
      <View style={styles.banner}>
        <Text style={styles.bannerText}>
          {supabaseLive ? 'SUPABASE LIVE (Expo Go)' : 'DEMO PREVIEW (Expo Go)'} • {profile.city}, {profile.state} • INR (₹) • IST
        </Text>
      </View>

      <View style={{ flex: 1 }}>
        {tab === 'explore' && (
          <ExploreTab
            vehicles={vehicles}
            categories={categories}
            bookedSlots={bookedSlots}
            userCity={profile.city}
            onCreateBooking={handleCreateBooking}
          />
        )}
        {tab === 'bookings' && (
          <BookingsTab bookings={bookings} onCancelBooking={handleCancelBooking} />
        )}
        {tab === 'alerts' && (
          <AlertsTab
            notifications={notifications}
            onMarkRead={(id) =>
              setNotifications((prev) => prev.map((n) => (n.id === id ? { ...n, read: true } : n)))
            }
            onMarkAllRead={() =>
              setNotifications((prev) => prev.map((n) => ({ ...n, read: true })))
            }
          />
        )}
        {tab === 'profile' && (
          <ProfileTab profile={profile} onSaveProfile={(updated) => setProfile(updated)} />
        )}
      </View>

      <View style={styles.navBar}>
        {(
          [
            ['explore', 'Explore'],
            ['bookings', 'Bookings'],
            ['alerts', unreadCount > 0 ? `Alerts (${unreadCount})` : 'Alerts'],
            ['profile', 'Profile'],
          ] as [TabKey, string][]
        ).map(([key, label]) => (
          <TouchableOpacity key={key} style={styles.navItem} onPress={() => setTab(key)}>
            <Text style={[styles.navText, tab === key && styles.navTextActive]}>{label}</Text>
          </TouchableOpacity>
        ))}
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safe: { flex: 1, backgroundColor: '#FFFFFF' },
  banner: { backgroundColor: '#FFFBEB', paddingVertical: 6, paddingHorizontal: 10, borderBottomWidth: 1, borderBottomColor: '#FDE68A' },
  bannerText: { fontSize: 11, fontWeight: '700', color: '#B45309', textAlign: 'center' },
  navBar: {
    flexDirection: 'row',
    backgroundColor: '#FFFFFF',
    borderTopWidth: 1,
    borderTopColor: '#E5E7EB',
    paddingVertical: 10,
  },
  navItem: { flex: 1, alignItems: 'center' },
  navText: { fontSize: 12, fontWeight: '600', color: '#64748B' },
  navTextActive: { color: '#2563EB', fontWeight: '700' },
});
