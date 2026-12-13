import React, { useState } from 'react';
import { ScrollView, StyleSheet, Text, TextInput, TouchableOpacity, View } from 'react-native';
import { UserProfile } from '../types/models';
import { isValidIndianPin } from '../utils/format';

interface Props {
  profile: UserProfile;
  onSaveProfile: (updated: UserProfile) => void;
}

export default function ProfileTab({ profile, onSaveProfile }: Props) {
  const [form, setForm] = useState<UserProfile>(profile);
  const [statusMsg, setStatusMsg] = useState<string | null>(null);

  const handleSave = () => {
    if (!form.fullName.trim()) {
      setStatusMsg('Full name is required.');
      return;
    }
    if (form.pinCode.trim() && !isValidIndianPin(form.pinCode)) {
      setStatusMsg('Enter a valid 6-digit Indian PIN code (e.g. 574239).');
      return;
    }
    onSaveProfile(form);
    setStatusMsg('Profile & regional preferences saved.');
  };

  return (
    <ScrollView style={styles.container} contentContainerStyle={{ padding: 16 }}>
      <View style={styles.card}>
        <Text style={styles.heading}>{form.fullName || 'DriveRent Customer'}</Text>
        <Text style={styles.sub}>{form.email}</Text>
        <Text style={styles.badge}>
          {form.licenseVerified ? 'Driver License: Verified' : 'Driver License: Pending Review'}
        </Text>
        <Text style={styles.meta}>
          Currency: {form.preferredCurrency} (₹) • Timezone: {form.timezone} • Locale: {form.locale}
        </Text>
      </View>

      <View style={styles.card}>
        <Text style={styles.sectionTitle}>Location &amp; Contact Preferences (India)</Text>

        <Text style={styles.label}>Full Name</Text>
        <TextInput
          value={form.fullName}
          onChangeText={(fullName) => setForm({ ...form, fullName })}
          style={styles.input}
        />

        <Text style={styles.label}>Phone (+91)</Text>
        <TextInput
          value={form.phone}
          onChangeText={(phone) => setForm({ ...form, phone })}
          keyboardType="phone-pad"
          style={styles.input}
        />

        <Text style={styles.label}>Street / Locality</Text>
        <TextInput
          value={form.address}
          onChangeText={(address) => setForm({ ...form, address })}
          style={styles.input}
        />

        <View style={styles.row}>
          <View style={{ flex: 1 }}>
            <Text style={styles.label}>City / Town</Text>
            <TextInput
              value={form.city}
              onChangeText={(city) => setForm({ ...form, city })}
              style={styles.input}
            />
          </View>
          <View style={{ flex: 1 }}>
            <Text style={styles.label}>District</Text>
            <TextInput
              value={form.district}
              onChangeText={(district) => setForm({ ...form, district })}
              style={styles.input}
            />
          </View>
        </View>

        <View style={styles.row}>
          <View style={{ flex: 1 }}>
            <Text style={styles.label}>State</Text>
            <TextInput
              value={form.state}
              onChangeText={(state) => setForm({ ...form, state })}
              style={styles.input}
            />
          </View>
          <View style={{ flex: 1 }}>
            <Text style={styles.label}>PIN Code</Text>
            <TextInput
              value={form.pinCode}
              onChangeText={(pinCode) => setForm({ ...form, pinCode })}
              keyboardType="numeric"
              maxLength={6}
              style={styles.input}
            />
          </View>
        </View>

        <Text style={styles.label}>Driver License Number</Text>
        <TextInput
          value={form.driverLicenseNumber}
          onChangeText={(driverLicenseNumber) => setForm({ ...form, driverLicenseNumber })}
          style={styles.input}
        />

        <Text style={styles.label}>License Expiry (DD/MM/YYYY)</Text>
        <TextInput
          value={form.driverLicenseExpiry}
          onChangeText={(driverLicenseExpiry) => setForm({ ...form, driverLicenseExpiry })}
          style={styles.input}
        />

        {statusMsg && <Text style={styles.statusMsg}>{statusMsg}</Text>}

        <TouchableOpacity onPress={handleSave} style={styles.saveBtn}>
          <Text style={styles.saveBtnText}>Save Profile &amp; Region</Text>
        </TouchableOpacity>
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#F7F8FA' },
  card: {
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    borderWidth: 1,
    borderColor: '#E5E7EB',
    padding: 16,
    marginBottom: 14,
  },
  heading: { fontSize: 19, fontWeight: '700', color: '#0F172A' },
  sub: { fontSize: 13, color: '#64748B', marginTop: 2 },
  badge: {
    alignSelf: 'flex-start',
    marginTop: 8,
    backgroundColor: '#ECFDF5',
    color: '#059669',
    fontSize: 12,
    fontWeight: '700',
    paddingHorizontal: 10,
    paddingVertical: 4,
    borderRadius: 999,
  },
  meta: { fontSize: 11, color: '#64748B', marginTop: 8 },
  sectionTitle: { fontSize: 15, fontWeight: '700', color: '#0F172A', marginBottom: 6 },
  label: { fontSize: 12, fontWeight: '600', color: '#475569', marginTop: 10, marginBottom: 4 },
  input: {
    backgroundColor: '#F8FAFC',
    borderWidth: 1,
    borderColor: '#CBD5E1',
    borderRadius: 10,
    paddingHorizontal: 12,
    paddingVertical: 9,
    color: '#0F172A',
  },
  row: { flexDirection: 'row', gap: 10 },
  statusMsg: { fontSize: 12, fontWeight: '600', color: '#2563EB', marginTop: 10 },
  saveBtn: {
    backgroundColor: '#2563EB',
    borderRadius: 12,
    paddingVertical: 13,
    alignItems: 'center',
    marginTop: 14,
  },
  saveBtnText: { color: '#FFFFFF', fontWeight: '700', fontSize: 14 },
});
