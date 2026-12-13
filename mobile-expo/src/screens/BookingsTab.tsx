import React, { useState } from 'react';
import { ScrollView, StyleSheet, Text, TouchableOpacity, View } from 'react-native';
import { Booking } from '../types/models';
import { formatDateIST, formatInr } from '../utils/format';

interface Props {
  bookings: Booking[];
  onCancelBooking: (bookingId: string) => void;
}

export default function BookingsTab({ bookings, onCancelBooking }: Props) {
  const [tab, setTab] = useState<'upcoming' | 'active' | 'past'>('upcoming');

  const filtered = bookings.filter((b) => {
    if (tab === 'upcoming') return b.status === 'pending' || b.status === 'confirmed';
    if (tab === 'active') return b.status === 'active';
    return ['completed', 'cancelled', 'rejected'].includes(b.status);
  });

  return (
    <View style={styles.container}>
      <View style={styles.header}>
        <Text style={styles.heading}>My Bookings</Text>
        <View style={styles.tabRow}>
          {(['upcoming', 'active', 'past'] as const).map((t) => (
            <TouchableOpacity
              key={t}
              onPress={() => setTab(t)}
              style={[styles.tabBtn, tab === t && styles.tabBtnActive]}
            >
              <Text style={[styles.tabText, tab === t && styles.tabTextActive]}>
                {t.toUpperCase()}
              </Text>
            </TouchableOpacity>
          ))}
        </View>
      </View>

      <ScrollView contentContainerStyle={{ padding: 16 }}>
        {filtered.length === 0 ? (
          <Text style={styles.empty}>No bookings in {tab} yet.</Text>
        ) : (
          filtered.map((b) => (
            <View key={b.id} style={styles.card}>
              <View style={styles.rowBetween}>
                <Text style={styles.code}>{b.bookingCode}</Text>
                <Text style={styles.status}>{b.status.toUpperCase()}</Text>
              </View>
              <Text style={styles.vehicle}>{b.vehicleTitle}</Text>
              <Text style={styles.dates}>
                {formatDateIST(b.pickupDateMs)} → {formatDateIST(b.returnDateMs)} ({b.rentalDays}d)
              </Text>
              <Text style={styles.hub}>{b.pickupLocation}</Text>
              <View style={[styles.rowBetween, { marginTop: 10 }]}>
                <Text style={styles.payment}>Payment: {b.paymentStatus}</Text>
                <Text style={styles.total}>{formatInr(b.totalAmount)}</Text>
              </View>
              {(b.status === 'pending' || b.status === 'confirmed') && (
                <TouchableOpacity onPress={() => onCancelBooking(b.id)} style={styles.cancelBtn}>
                  <Text style={styles.cancelText}>Cancel Booking</Text>
                </TouchableOpacity>
              )}
            </View>
          ))
        )}
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#F7F8FA' },
  header: { backgroundColor: '#FFFFFF', padding: 16, borderBottomWidth: 1, borderBottomColor: '#E5E7EB' },
  heading: { fontSize: 20, fontWeight: '700', color: '#0F172A' },
  tabRow: { flexDirection: 'row', marginTop: 12, gap: 8 },
  tabBtn: { flex: 1, paddingVertical: 8, borderRadius: 10, backgroundColor: '#F1F5F9', alignItems: 'center' },
  tabBtnActive: { backgroundColor: '#EFF6FF' },
  tabText: { fontSize: 12, fontWeight: '700', color: '#64748B' },
  tabTextActive: { color: '#2563EB' },
  empty: { textAlign: 'center', color: '#64748B', marginTop: 40 },
  card: {
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    borderWidth: 1,
    borderColor: '#E5E7EB',
    padding: 16,
    marginBottom: 12,
  },
  rowBetween: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  code: { fontSize: 12, fontWeight: '700', color: '#64748B' },
  status: { fontSize: 11, fontWeight: '700', color: '#2563EB', backgroundColor: '#EFF6FF', paddingHorizontal: 10, paddingVertical: 3, borderRadius: 999 },
  vehicle: { fontSize: 16, fontWeight: '700', color: '#0F172A', marginTop: 6 },
  dates: { fontSize: 13, color: '#475569', marginTop: 4 },
  hub: { fontSize: 12, color: '#64748B', marginTop: 2 },
  payment: { fontSize: 12, color: '#64748B' },
  total: { fontSize: 16, fontWeight: '700', color: '#2563EB' },
  cancelBtn: { marginTop: 12, paddingVertical: 8, borderRadius: 10, borderWidth: 1, borderColor: '#FECACA', alignItems: 'center' },
  cancelText: { color: '#DC2626', fontWeight: '700', fontSize: 13 },
});
