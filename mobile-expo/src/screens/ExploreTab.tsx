import React, { useMemo, useState } from 'react';
import {
  Image,
  Modal,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  TouchableOpacity,
  View,
} from 'react-native';
import { BookedSlot, BookingQuote, Category, Vehicle } from '../types/models';
import { PICKUP_HUBS } from '../data/demoData';
import { calculateQuote, formatDateIST, formatInr, hasDateConflict } from '../utils/format';

interface Props {
  vehicles: Vehicle[];
  categories: Category[];
  bookedSlots: Record<string, BookedSlot[]>;
  userCity: string;
  onCreateBooking: (params: {
    vehicle: Vehicle;
    pickupMs: number;
    returnMs: number;
    pickupHub: string;
    returnHub: string;
    quote: BookingQuote;
    notes: string;
  }) => string | null;
}

export default function ExploreTab({
  vehicles,
  categories,
  bookedSlots,
  userCity,
  onCreateBooking,
}: Props) {
  const [search, setSearch] = useState('');
  const [selectedCat, setSelectedCat] = useState('ALL');
  const [selectedVehicle, setSelectedVehicle] = useState<Vehicle | null>(null);
  const [startOffsetDays, setStartOffsetDays] = useState(1);
  const [rentalDays, setRentalDays] = useState(3);
  const [pickupHub, setPickupHub] = useState(PICKUP_HUBS[0]);
  const [notes, setNotes] = useState('');
  const [bookingMsg, setBookingMsg] = useState<string | null>(null);

  const locationRank = (loc: string) => {
    const l = loc.toLowerCase();
    if (userCity && l.includes(userCity.toLowerCase())) return 0;
    if (l.includes('sullia')) return 1;
    if (l.includes('dakshina kannada') || l.includes('puttur') || l.includes('subrahmanya') || l.includes('mangaluru')) return 2;
    if (l.includes('karnataka')) return 3;
    return 4;
  };

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return vehicles
      .filter((v) => {
        const matchQ =
          !q ||
          v.title.toLowerCase().includes(q) ||
          v.location.toLowerCase().includes(q) ||
          v.categoryName.toLowerCase().includes(q);
        const matchCat = selectedCat === 'ALL' || v.categoryId === selectedCat;
        return matchQ && matchCat;
      })
      .sort((a, b) => locationRank(a.location) - locationRank(b.location));
  }, [vehicles, search, selectedCat, userCity]);

  const DAY = 24 * 60 * 60 * 1000;
  const pickupMs = Date.now() + startOffsetDays * DAY;
  const returnMs = pickupMs + rentalDays * DAY;

  const activeQuote = useMemo(() => {
    if (!selectedVehicle) return null;
    const cat = categories.find((c) => c.id === selectedVehicle.categoryId);
    return calculateQuote(
      selectedVehicle.dailyRate,
      selectedVehicle.securityDeposit,
      rentalDays,
      0.18,
      cat?.depositMultiplier ?? 1.0
    );
  }, [selectedVehicle, rentalDays, categories]);

  const conflict = useMemo(() => {
    if (!selectedVehicle) return false;
    return hasDateConflict(pickupMs, returnMs, bookedSlots[selectedVehicle.id] ?? []);
  }, [selectedVehicle, pickupMs, returnMs, bookedSlots]);

  const handleReserve = () => {
    if (!selectedVehicle || !activeQuote) return;
    const err = onCreateBooking({
      vehicle: selectedVehicle,
      pickupMs,
      returnMs,
      pickupHub,
      returnHub: pickupHub,
      quote: activeQuote,
      notes,
    });
    if (err) {
      setBookingMsg(err);
    } else {
      setBookingMsg(null);
      setSelectedVehicle(null);
      setNotes('');
    }
  };

  return (
    <View style={styles.container}>
      <View style={styles.header}>
        <Text style={styles.heading}>DriveRent • {userCity || 'Sullia'}, Karnataka</Text>
        <TextInput
          value={search}
          onChangeText={setSearch}
          placeholder="Search vehicle, hub in Sullia / Dakshina Kannada..."
          placeholderTextColor="#94A3B8"
          style={styles.searchInput}
        />
        <ScrollView horizontal showsHorizontalScrollIndicator={false} style={styles.chipsRow}>
          <TouchableOpacity
            onPress={() => setSelectedCat('ALL')}
            style={[styles.chip, selectedCat === 'ALL' && styles.chipActive]}
          >
            <Text style={[styles.chipText, selectedCat === 'ALL' && styles.chipTextActive]}>All</Text>
          </TouchableOpacity>
          {categories.map((c) => (
            <TouchableOpacity
              key={c.id}
              onPress={() => setSelectedCat(c.id)}
              style={[styles.chip, selectedCat === c.id && styles.chipActive]}
            >
              <Text style={[styles.chipText, selectedCat === c.id && styles.chipTextActive]}>
                {c.name}
              </Text>
            </TouchableOpacity>
          ))}
        </ScrollView>
      </View>

      <ScrollView contentContainerStyle={styles.list}>
        {filtered.map((v) => (
          <TouchableOpacity
            key={v.id}
            style={styles.card}
            activeOpacity={0.9}
            onPress={() => {
              setSelectedVehicle(v);
              setPickupHub(v.location);
              setBookingMsg(null);
            }}
          >
            <Image source={{ uri: v.imageUrl }} style={styles.cardImage} />
            <View style={styles.cardBody}>
              <View style={styles.rowBetween}>
                <Text style={styles.catLabel}>{v.categoryName.toUpperCase()}</Text>
                <Text style={styles.rating}>★ {v.rating.toFixed(1)}</Text>
              </View>
              <Text style={styles.title}>{v.title}</Text>
              <Text style={styles.location}>{v.location}</Text>
              <View style={[styles.rowBetween, { marginTop: 10 }]}>
                <Text style={styles.specs}>
                  {v.transmission} • {v.fuelType} • {v.seats} seats
                </Text>
                <Text style={styles.price}>{formatInr(v.dailyRate)}/day</Text>
              </View>
            </View>
          </TouchableOpacity>
        ))}
      </ScrollView>

      <Modal visible={!!selectedVehicle} animationType="slide" onRequestClose={() => setSelectedVehicle(null)}>
        {selectedVehicle && activeQuote && (
          <ScrollView style={styles.modalContainer} contentContainerStyle={{ padding: 20 }}>
            <TouchableOpacity onPress={() => setSelectedVehicle(null)}>
              <Text style={styles.backLink}>← Back to Fleet</Text>
            </TouchableOpacity>
            <Image source={{ uri: selectedVehicle.imageUrl }} style={styles.modalImage} />
            <Text style={styles.modalTitle}>{selectedVehicle.title}</Text>
            <Text style={styles.location}>{selectedVehicle.location} • {selectedVehicle.licensePlate}</Text>
            <Text style={styles.desc}>{selectedVehicle.description}</Text>

            <View style={styles.box}>
              <Text style={styles.boxTitle}>Select Rental Dates (IST • DD/MM/YYYY)</Text>
              <Text style={styles.dateInfo}>
                Pickup: {formatDateIST(pickupMs)} → Return: {formatDateIST(returnMs)} ({rentalDays} days)
              </Text>
              <View style={styles.stepperRow}>
                <TouchableOpacity style={styles.stepBtn} onPress={() => setStartOffsetDays(Math.max(1, startOffsetDays - 1))}>
                  <Text style={styles.stepBtnText}>Start -1d</Text>
                </TouchableOpacity>
                <TouchableOpacity style={styles.stepBtn} onPress={() => setStartOffsetDays(startOffsetDays + 1)}>
                  <Text style={styles.stepBtnText}>Start +1d</Text>
                </TouchableOpacity>
                <TouchableOpacity style={styles.stepBtn} onPress={() => setRentalDays(Math.max(1, rentalDays - 1))}>
                  <Text style={styles.stepBtnText}>Days -1</Text>
                </TouchableOpacity>
                <TouchableOpacity style={styles.stepBtn} onPress={() => setRentalDays(Math.min(30, rentalDays + 1))}>
                  <Text style={styles.stepBtnText}>Days +1</Text>
                </TouchableOpacity>
              </View>
              {conflict && (
                <Text style={styles.conflictText}>
                  Selected dates overlap an existing reservation for this vehicle.
                </Text>
              )}
            </View>

            <View style={styles.box}>
              <Text style={styles.boxTitle}>Pickup Hub</Text>
              {PICKUP_HUBS.slice(0, 3).map((hub) => (
                <TouchableOpacity
                  key={hub}
                  onPress={() => setPickupHub(hub)}
                  style={[styles.hubItem, pickupHub === hub && styles.hubItemActive]}
                >
                  <Text style={pickupHub === hub ? styles.hubTextActive : styles.hubText}>{hub}</Text>
                </TouchableOpacity>
              ))}
            </View>

            <View style={styles.box}>
              <Text style={styles.boxTitle}>Quote Summary (INR)</Text>
              <Text style={styles.quoteLine}>
                Rental ({activeQuote.rentalDays}d × {formatInr(activeQuote.dailyRate)}): {formatInr(activeQuote.subtotal)}
              </Text>
              {activeQuote.discountAmount > 0 && (
                <Text style={styles.quoteLine}>Weekly Discount: -{formatInr(activeQuote.discountAmount)}</Text>
              )}
              <Text style={styles.quoteLine}>GST (18%): {formatInr(activeQuote.taxAmount)}</Text>
              <Text style={styles.quoteLine}>Refundable Deposit: {formatInr(activeQuote.securityDeposit)}</Text>
              <Text style={styles.totalLine}>Total: {formatInr(activeQuote.totalAmount)}</Text>
            </View>

            <TextInput
              value={notes}
              onChangeText={setNotes}
              placeholder="Optional trip notes (e.g. Subrahmanya / Coorg drive)"
              style={styles.searchInput}
            />

            {bookingMsg && <Text style={styles.conflictText}>{bookingMsg}</Text>}

            <TouchableOpacity
              disabled={conflict}
              onPress={handleReserve}
              style={[styles.primaryBtn, conflict && { opacity: 0.45 }]}
            >
              <Text style={styles.primaryBtnText}>
                Confirm Booking ({formatInr(activeQuote.totalAmount)})
              </Text>
            </TouchableOpacity>
          </ScrollView>
        )}
      </Modal>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#F7F8FA' },
  header: { backgroundColor: '#FFFFFF', padding: 16, borderBottomWidth: 1, borderBottomColor: '#E5E7EB' },
  heading: { fontSize: 19, fontWeight: '700', color: '#0F172A', marginBottom: 10 },
  searchInput: {
    backgroundColor: '#EEF1F6',
    borderRadius: 12,
    paddingHorizontal: 14,
    paddingVertical: 10,
    color: '#0F172A',
    fontSize: 14,
  },
  chipsRow: { marginTop: 10 },
  chip: {
    paddingHorizontal: 14,
    paddingVertical: 7,
    borderRadius: 999,
    backgroundColor: '#F1F5F9',
    marginRight: 8,
  },
  chipActive: { backgroundColor: '#2563EB' },
  chipText: { fontSize: 12, fontWeight: '600', color: '#475569' },
  chipTextActive: { color: '#FFFFFF' },
  list: { padding: 16 },
  card: {
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    borderWidth: 1,
    borderColor: '#E5E7EB',
    marginBottom: 14,
    overflow: 'hidden',
  },
  cardImage: { width: '100%', height: 170, backgroundColor: '#EEF1F6' },
  cardBody: { padding: 14 },
  rowBetween: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  catLabel: { fontSize: 11, fontWeight: '700', color: '#2563EB' },
  rating: { fontSize: 12, fontWeight: '700', color: '#0F172A' },
  title: { fontSize: 16, fontWeight: '700', color: '#0F172A', marginTop: 4 },
  location: { fontSize: 12, color: '#64748B', marginTop: 3 },
  specs: { fontSize: 12, color: '#475569' },
  price: { fontSize: 16, fontWeight: '700', color: '#2563EB' },
  modalContainer: { flex: 1, backgroundColor: '#F7F8FA' },
  backLink: { color: '#2563EB', fontWeight: '700', fontSize: 15, marginBottom: 12 },
  modalImage: { width: '100%', height: 210, borderRadius: 14, backgroundColor: '#EEF1F6' },
  modalTitle: { fontSize: 20, fontWeight: '700', color: '#0F172A', marginTop: 12 },
  desc: { fontSize: 14, color: '#475569', marginTop: 8, lineHeight: 20 },
  box: {
    backgroundColor: '#FFFFFF',
    borderRadius: 14,
    borderWidth: 1,
    borderColor: '#E5E7EB',
    padding: 14,
    marginTop: 14,
  },
  boxTitle: { fontSize: 14, fontWeight: '700', color: '#0F172A', marginBottom: 6 },
  dateInfo: { fontSize: 13, color: '#2563EB', fontWeight: '600' },
  stepperRow: { flexDirection: 'row', justifyContent: 'space-between', marginTop: 10 },
  stepBtn: { backgroundColor: '#EFF6FF', paddingVertical: 8, paddingHorizontal: 10, borderRadius: 8 },
  stepBtnText: { color: '#2563EB', fontWeight: '700', fontSize: 12 },
  conflictText: { color: '#DC2626', fontSize: 12, fontWeight: '600', marginTop: 8 },
  hubItem: { padding: 10, borderRadius: 10, backgroundColor: '#F8FAFC', marginTop: 6 },
  hubItemActive: { backgroundColor: '#EFF6FF', borderWidth: 1, borderColor: '#2563EB' },
  hubText: { fontSize: 12, color: '#475569' },
  hubTextActive: { fontSize: 12, color: '#2563EB', fontWeight: '700' },
  quoteLine: { fontSize: 13, color: '#475569', marginTop: 3 },
  totalLine: { fontSize: 16, fontWeight: '700', color: '#0F172A', marginTop: 8 },
  primaryBtn: {
    backgroundColor: '#2563EB',
    borderRadius: 12,
    paddingVertical: 15,
    alignItems: 'center',
    marginTop: 16,
    marginBottom: 32,
  },
  primaryBtnText: { color: '#FFFFFF', fontWeight: '700', fontSize: 15 },
});
