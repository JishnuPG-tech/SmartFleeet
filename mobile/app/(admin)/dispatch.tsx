import React, { useState } from 'react';
import { ScrollView, View, Text, TextInput, StyleSheet, TouchableOpacity, Alert } from 'react-native';
import { useRouter } from 'expo-router';
import { MapPin, Truck, Check } from 'lucide-react-native';
import { useApp } from '../_layout';
import { GroupedCard } from '../../src/components/GroupedCard';
import { FleetButton } from '../../src/components/FleetButton';
import { AppSpacing, AppRadii } from '../../src/design/tokens';
import { useAppStore } from '../../src/services/store';

const KERALA_HUBS = [
  'Kochi Port Hub',
  'Kozhikode Warehouse',
  'Palakkad Industrial Area',
  'Thrissur Logistics Depot',
  'Thiruvananthapuram Port',
  'Kannur Freight Depot',
  'Kollam Cashew Depot',
  'Alappuzha Food Park',
];

export default function AdminDispatchScreen() {
  const router = useRouter();
  const { theme, t } = useApp();
  const users = useAppStore((state) => state.users);
  const createShipment = useAppStore((state) => state.createShipment);

  const [from, setFrom] = useState('Kochi Port Hub');
  const [to, setTo] = useState('Kozhikode Warehouse');
  const [goods, setGoods] = useState('Containerized Cement & Tiles');
  const [weight, setWeight] = useState('14 tonnes');
  const [bata, setBata] = useState('1500');
  const [receiver, setReceiver] = useState('Hari Traders');
  const [rphone, setRphone] = useState('9847555101');
  const [notes, setNotes] = useState('Unload at Gate 2 bay. Forklift on site.');

  // Drivers available
  const drivers = users.filter((u) => u.role === 'driver' && u.status !== 'blocked');
  const [selectedDriverId, setSelectedDriverId] = useState<string>(drivers[0]?.id || 'd1');

  const handleDispatch = () => {
    if (!from || !to || !goods || !weight || !receiver || !rphone) {
      Alert.alert('Required Fields', 'Please complete all consignment details before dispatch.');
      return;
    }

    createShipment({
      from,
      to,
      goods,
      weight,
      bata: parseInt(bata, 10) || 1500,
      receiver,
      rphone,
      notes,
      driverId: selectedDriverId,
    });

    Alert.alert('Consignment Dispatched', t.dispatchSuccess, [
      { text: 'View Shipments', onPress: () => router.replace('/(admin)') }
    ]);
  };

  return (
    <ScrollView style={[styles.container, { backgroundColor: theme.bg }]} contentContainerStyle={styles.content}>
      <GroupedCard title={t.dispatchTitle} subtitle="< 30s Dispatch" theme={theme}>
        <View style={styles.formPad}>
          {/* Origin Hub */}
          <Text style={[styles.label, { color: theme.textSecondary }]}>{t.originHub}</Text>
          <TextInput
            style={[styles.input, { backgroundColor: theme.surfaceElevated, color: theme.text, borderColor: theme.border }]}
            value={from}
            onChangeText={setFrom}
          />
          <ScrollView horizontal showsHorizontalScrollIndicator={false} style={styles.quickHubs}>
            {KERALA_HUBS.slice(0, 4).map((hub) => (
              <TouchableOpacity
                key={hub}
                onPress={() => setFrom(hub)}
                style={[styles.hubChip, { backgroundColor: from === hub ? theme.brandLight : theme.surfaceElevated }]}
              >
                <Text style={{ fontSize: 11, fontWeight: '700', color: from === hub ? theme.brand : theme.textSecondary }}>
                  {hub.split(' ')[0]}
                </Text>
              </TouchableOpacity>
            ))}
          </ScrollView>

          {/* Destination Hub */}
          <Text style={[styles.label, { color: theme.textSecondary, marginTop: AppSpacing.md }]}>{t.destHub}</Text>
          <TextInput
            style={[styles.input, { backgroundColor: theme.surfaceElevated, color: theme.text, borderColor: theme.border }]}
            value={to}
            onChangeText={setTo}
          />
          <ScrollView horizontal showsHorizontalScrollIndicator={false} style={styles.quickHubs}>
            {KERALA_HUBS.slice(2, 6).map((hub) => (
              <TouchableOpacity
                key={hub}
                onPress={() => setTo(hub)}
                style={[styles.hubChip, { backgroundColor: to === hub ? theme.brandLight : theme.surfaceElevated }]}
              >
                <Text style={{ fontSize: 11, fontWeight: '700', color: to === hub ? theme.brand : theme.textSecondary }}>
                  {hub.split(' ')[0]}
                </Text>
              </TouchableOpacity>
            ))}
          </ScrollView>

          {/* Cargo Title */}
          <Text style={[styles.label, { color: theme.textSecondary, marginTop: AppSpacing.md }]}>{t.cargoTitle}</Text>
          <TextInput
            style={[styles.input, { backgroundColor: theme.surfaceElevated, color: theme.text, borderColor: theme.border }]}
            value={goods}
            onChangeText={setGoods}
          />

          {/* Weight & Bata */}
          <View style={{ flexDirection: 'row', marginHorizontal: -4, marginTop: AppSpacing.md }}>
            <View style={{ flex: 1, marginHorizontal: 4 }}>
              <Text style={[styles.label, { color: theme.textSecondary }]}>{t.cargoWeight}</Text>
              <TextInput
                style={[styles.input, { backgroundColor: theme.surfaceElevated, color: theme.text, borderColor: theme.border }]}
                value={weight}
                onChangeText={setWeight}
              />
            </View>
            <View style={{ flex: 1, marginHorizontal: 4 }}>
              <Text style={[styles.label, { color: theme.textSecondary }]}>Daily Bata (₹)</Text>
              <TextInput
                style={[styles.input, { backgroundColor: theme.surfaceElevated, color: theme.text, borderColor: theme.border }]}
                value={bata}
                keyboardType="numeric"
                onChangeText={setBata}
              />
            </View>
          </View>

          {/* Receiver Info */}
          <Text style={[styles.label, { color: theme.textSecondary, marginTop: AppSpacing.md }]}>{t.receiverName}</Text>
          <TextInput
            style={[styles.input, { backgroundColor: theme.surfaceElevated, color: theme.text, borderColor: theme.border }]}
            value={receiver}
            onChangeText={setReceiver}
          />

          <Text style={[styles.label, { color: theme.textSecondary, marginTop: AppSpacing.md }]}>{t.receiverPhone}</Text>
          <TextInput
            style={[styles.input, { backgroundColor: theme.surfaceElevated, color: theme.text, borderColor: theme.border }]}
            value={rphone}
            keyboardType="phone-pad"
            onChangeText={setRphone}
          />

          {/* Driver Selector */}
          <Text style={[styles.label, { color: theme.textSecondary, marginTop: AppSpacing.md }]}>{t.assignDriverLabel}</Text>
          {drivers.map((drv) => (
            <TouchableOpacity
              key={drv.id}
              onPress={() => setSelectedDriverId(drv.id)}
              style={[
                styles.driverRow,
                {
                  backgroundColor: selectedDriverId === drv.id ? theme.brandLight : theme.surfaceElevated,
                  borderColor: selectedDriverId === drv.id ? theme.brand : theme.border,
                },
              ]}
            >
              <View>
                <Text style={[styles.driverName, { color: theme.text }]}>{drv.name}</Text>
                <Text style={[styles.driverPlate, { color: theme.textSecondary }]}>
                  {drv.vehicle} • {drv.status.toUpperCase()}
                </Text>
              </View>
              {selectedDriverId === drv.id && <Check size={18} color={theme.brand} />}
            </TouchableOpacity>
          ))}

          {/* Notes */}
          <Text style={[styles.label, { color: theme.textSecondary, marginTop: AppSpacing.md }]}>{t.notesLabel}</Text>
          <TextInput
            style={[styles.input, { backgroundColor: theme.surfaceElevated, color: theme.text, borderColor: theme.border }]}
            value={notes}
            onChangeText={setNotes}
          />
        </View>

        <View style={{ padding: AppSpacing.lg, paddingTop: 0 }}>
          <FleetButton label={t.btnAssignNow} onPress={handleDispatch} theme={theme} />
        </View>
      </GroupedCard>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  content: { padding: AppSpacing.lg, paddingBottom: AppSpacing.xxl },
  formPad: { padding: AppSpacing.lg },
  label: { fontSize: 12, fontWeight: '700', textTransform: 'uppercase', marginBottom: 4 },
  input: {
    height: 48,
    borderRadius: AppRadii.md,
    borderWidth: 1,
    paddingHorizontal: 12,
    fontSize: 15,
    fontWeight: '600',
  },
  quickHubs: { marginVertical: 6 },
  hubChip: {
    paddingHorizontal: 10,
    paddingVertical: 5,
    borderRadius: AppRadii.pill,
    marginRight: 6,
  },
  driverRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    padding: AppSpacing.md,
    borderRadius: AppRadii.md,
    borderWidth: 1,
    marginVertical: 4,
  },
  driverName: { fontSize: 15, fontWeight: '700' },
  driverPlate: { fontSize: 12, marginTop: 2 },
});
