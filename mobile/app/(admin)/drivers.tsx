import React from 'react';
import { ScrollView, View, Text, StyleSheet, TouchableOpacity, Alert, Linking } from 'react-native';
import { User, Phone, CheckCircle, Ban, Clock } from 'lucide-react-native';
import { useApp } from '../_layout';
import { GroupedCard } from '../../src/components/GroupedCard';
import { FleetButton } from '../../src/components/FleetButton';
import { AppSpacing, AppRadii } from '../../src/design/tokens';
import { useAppStore } from '../../src/services/store';

export default function AdminDriversScreen() {
  const { theme, t } = useApp();
  const users = useAppStore((state) => state.users);
  const approveDriver = useAppStore((state) => state.approveDriver);
  const blockDriver = useAppStore((state) => state.blockDriver);

  const drivers = users.filter((u) => u.role === 'driver');

  const handleApprove = (id: string, name: string) => {
    approveDriver(id);
    Alert.alert('Driver Approved', `${name} is now approved to accept highway assignments.`);
  };

  const handleBlock = (id: string, name: string) => {
    Alert.alert('Block Access', `Block dispatch access for ${name}?`, [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Block Driver',
        style: 'destructive',
        onPress: () => blockDriver(id),
      },
    ]);
  };

  return (
    <ScrollView style={[styles.container, { backgroundColor: theme.bg }]} contentContainerStyle={styles.content}>
      <GroupedCard title={t.driversRosterTitle} subtitle={`${drivers.length} Drivers`} theme={theme}>
        {drivers.map((drv) => (
          <View key={drv.id} style={styles.driverCard}>
            <View style={styles.topRow}>
              <View style={styles.infoCol}>
                <View style={styles.nameRow}>
                  <Text style={[styles.name, { color: theme.text }]}>{drv.name}</Text>
                  <View
                    style={[
                      styles.statusDot,
                      {
                        backgroundColor:
                          drv.status === 'available'
                            ? theme.statusSuccess
                            : drv.status === 'on_trip'
                            ? theme.statusRunning
                            : drv.status === 'pending'
                            ? theme.statusWaiting
                            : theme.destructive,
                      },
                    ]}
                  />
                </View>
                <Text style={[styles.vehicle, { color: theme.brand }]}>{drv.vehicle || 'No vehicle'}</Text>
                <Text style={[styles.phone, { color: theme.textSecondary }]}>+91 {drv.phone}</Text>
              </View>

              <TouchableOpacity
                onPress={() => Linking.openURL(`tel:+91${drv.phone}`)}
                style={[styles.phoneBtn, { backgroundColor: theme.surfaceElevated, borderColor: theme.border }]}
              >
                <Phone size={18} color={theme.brand} />
              </TouchableOpacity>
            </View>

            {drv.status === 'pending' && (
              <View style={styles.pendingActions}>
                <FleetButton
                  label={t.btnApproveDriver}
                  icon={<CheckCircle size={18} color="#FFFFFF" />}
                  onPress={() => handleApprove(drv.id, drv.name)}
                  theme={theme}
                />
              </View>
            )}

            {drv.status !== 'pending' && drv.status !== 'blocked' && (
              <View style={{ marginTop: AppSpacing.sm }}>
                <TouchableOpacity
                  onPress={() => handleBlock(drv.id, drv.name)}
                  style={{ alignSelf: 'flex-start', paddingVertical: 4 }}
                >
                  <Text style={{ fontSize: 13, color: theme.destructive, fontWeight: '600' }}>
                    {t.btnBlockDriver}
                  </Text>
                </TouchableOpacity>
              </View>
            )}
          </View>
        ))}
      </GroupedCard>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  content: { padding: AppSpacing.lg },
  driverCard: {
    padding: AppSpacing.lg,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: 'rgba(0,0,0,0.08)',
  },
  topRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  infoCol: { flex: 1 },
  nameRow: { flexDirection: 'row', alignItems: 'center' },
  name: { fontSize: 17, fontWeight: '700' },
  statusDot: { width: 8, height: 8, borderRadius: 4, marginLeft: 8 },
  vehicle: { fontSize: 14, fontWeight: '700', marginTop: 2 },
  phone: { fontSize: 13, marginTop: 2 },
  phoneBtn: {
    width: 44,
    height: 44,
    borderRadius: 22,
    borderWidth: 1,
    alignItems: 'center',
    justifyContent: 'center',
    marginLeft: AppSpacing.md,
  },
  pendingActions: { marginTop: AppSpacing.md },
});
