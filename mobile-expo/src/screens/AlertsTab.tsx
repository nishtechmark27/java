import React from 'react';
import { ScrollView, StyleSheet, Text, TouchableOpacity, View } from 'react-native';
import { AppNotification } from '../types/models';
import { formatDateTimeIST } from '../utils/format';

interface Props {
  notifications: AppNotification[];
  onMarkRead: (id: string) => void;
  onMarkAllRead: () => void;
}

export default function AlertsTab({ notifications, onMarkRead, onMarkAllRead }: Props) {
  return (
    <View style={styles.container}>
      <View style={styles.header}>
        <Text style={styles.heading}>Notifications</Text>
        <TouchableOpacity onPress={onMarkAllRead}>
          <Text style={styles.markAll}>Mark all read</Text>
        </TouchableOpacity>
      </View>

      <ScrollView contentContainerStyle={{ padding: 16 }}>
        {notifications.length === 0 ? (
          <Text style={styles.empty}>You're all caught up.</Text>
        ) : (
          notifications.map((n) => (
            <TouchableOpacity key={n.id} style={styles.card} onPress={() => onMarkRead(n.id)}>
              <View style={styles.rowBetween}>
                <Text style={styles.title}>{n.title}</Text>
                {!n.read && <Text style={styles.badge}>● NEW</Text>}
              </View>
              <Text style={styles.body}>{n.body}</Text>
              <Text style={styles.time}>{formatDateTimeIST(n.createdAtMs)}</Text>
            </TouchableOpacity>
          ))
        )}
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#F7F8FA' },
  header: {
    backgroundColor: '#FFFFFF',
    padding: 16,
    borderBottomWidth: 1,
    borderBottomColor: '#E5E7EB',
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  heading: { fontSize: 20, fontWeight: '700', color: '#0F172A' },
  markAll: { fontSize: 13, fontWeight: '700', color: '#2563EB' },
  empty: { textAlign: 'center', color: '#64748B', marginTop: 40 },
  card: {
    backgroundColor: '#FFFFFF',
    borderRadius: 14,
    borderWidth: 1,
    borderColor: '#E5E7EB',
    padding: 14,
    marginBottom: 10,
  },
  rowBetween: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  title: { fontSize: 15, fontWeight: '700', color: '#0F172A' },
  badge: { fontSize: 11, fontWeight: '700', color: '#2563EB' },
  body: { fontSize: 13, color: '#475569', marginTop: 4 },
  time: { fontSize: 11, color: '#94A3B8', marginTop: 6 },
});
