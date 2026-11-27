import React, { useState } from 'react';
import {
  ScrollView,
  View,
  Text,
  StyleSheet,
  TextInput,
  TouchableOpacity,
  Modal,
  Alert,
  Linking,
} from 'react-native';
import { Search, MapPin, Truck, Phone, Navigation, X, AlertTriangle } from 'lucide-react-native';
import { useApp } from '../_layout';
import { GroupedCard } from '../../src/components/GroupedCard';
import { MetricTile } from '../../src/components/MetricTile';
import { StatusChip } from '../../src/components/StatusChip';
import { Timeline } from '../../src/components/Timeline';
import { FleetButton } from '../../src/components/FleetButton';
import { AppSpacing, AppRadii } from '../../src/design/tokens';
import { useAppStore, Shipment } from '../../src/services/store';

export default function AdminShipmentsScreen() {
  const { theme, t } = useApp();
  const shipments = useAppStore((state) => state.shipments);
  const cancelShipment = useAppStore((state) => state.cancelShipment);
  const overrideOtp = useAppStore((state) => state.overrideOtp);

  const [searchQuery, setSearchQuery] = useState('');
  const [selectedFilter, setSelectedFilter] = useState<'all' | 'assigned' | 'transit' | 'delivered'>('all');
  const [selectedShipment, setSelectedShipment] = useState<Shipment | null>(null);

  // Counts strip
  const countActive = shipments.filter((s) => s.status === 'transit' || s.status === 'arriving').length;
  const countWaiting = shipments.filter((s) => s.status === 'assigned' || s.status === 'accepted' || s.status === 'loading').length;
  const countDelayed = shipments.filter((s) => s.status === 'declined' || s.status === 'cancelled').length;
  const countDelivered = shipments.filter((s) => s.status === 'delivered').length;

  const filteredShipments = shipments.filter((s) => {
    if (selectedFilter === 'assigned' && s.status !== 'assigned') return false;
    if (selectedFilter === 'transit' && s.status !== 'transit' && s.status !== 'arriving') return false;
    if (selectedFilter === 'delivered' && s.status !== 'delivered') return false;

    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase();
      return (
        s.code.toLowerCase().includes(q) ||
        s.from.toLowerCase().includes(q) ||
        s.to.toLowerCase().includes(q) ||
        s.goods.toLowerCase().includes(q) ||
        (s.driverName && s.driverName.toLowerCase().includes(q))
      );
    }
    return true;
  });

  const handleTrackLive = (shipment: Shipment) => {
    const url = `https://www.google.com/maps/search/?api=1&query=${shipment.lat},${shipment.lng}`;
    Linking.openURL(url).catch(() => {
      Alert.alert('Map Error', 'Could not open Google Maps.');
    });
  };

  const handleOverride = (shipment: Shipment) => {
    Alert.prompt
      ? Alert.prompt(
          t.btnOverrideOtp,
          t.overrideReasonPrompt,
          (reason) => {
            if (reason && reason.trim()) {
              overrideOtp(shipment.id, reason.trim());
              setSelectedShipment(null);
            }
          }
        )
      : Alert.alert(t.btnOverrideOtp, 'Override OTP for this shipment with reason: "Receiver phone battery discharged - verified at dock"', [
          { text: 'Cancel', style: 'cancel' },
          {
            text: 'Override & Complete',
            onPress: () => {
              overrideOtp(shipment.id, 'Receiver phone discharged - verified at gate dock');
              setSelectedShipment(null);
            },
          },
        ]);
  };

  const handleCancel = (shipment: Shipment) => {
    Alert.alert(t.btnCancelShipment, t.confirmCancelShipment, [
      { text: 'No', style: 'cancel' },
      {
        text: 'Yes, Cancel',
        style: 'destructive',
        onPress: () => {
          cancelShipment(shipment.id, 'Cancelled from admin control board');
          setSelectedShipment(null);
        },
      },
    ]);
  };

  return (
    <ScrollView style={[styles.container, { backgroundColor: theme.bg }]} contentContainerStyle={styles.content}>
      {/* Counts Strip */}
      <GroupedCard theme={theme}>
        <View style={styles.metricRow}>
          <MetricTile label={t.activeStrip} value={countActive.toString()} theme={theme} />
          <MetricTile label={t.waitingStrip} value={countWaiting.toString()} theme={theme} />
          <MetricTile label={t.delayedStrip} value={countDelayed.toString()} theme={theme} />
          <MetricTile label={t.deliveredStrip} value={countDelivered.toString()} theme={theme} />
        </View>
      </GroupedCard>

      {/* Search Input */}
      <View style={[styles.searchRow, { backgroundColor: theme.surface, borderColor: theme.border }]}>
        <Search size={18} color={theme.textTertiary} style={{ marginRight: 8 }} />
        <TextInput
          style={[styles.searchInput, { color: theme.text }]}
          placeholder={t.searchPlaceholder}
          placeholderTextColor={theme.textTertiary}
          value={searchQuery}
          onChangeText={setSearchQuery}
        />
        {searchQuery ? (
          <TouchableOpacity onPress={() => setSearchQuery('')}>
            <X size={16} color={theme.textTertiary} />
          </TouchableOpacity>
        ) : null}
      </View>

      {/* Filter Chips */}
      <ScrollView horizontal showsHorizontalScrollIndicator={false} style={styles.chipsScroll}>
        {[
          { key: 'all', label: t.filterAll },
          { key: 'assigned', label: t.filterAssigned },
          { key: 'transit', label: t.filterTransit },
          { key: 'delivered', label: t.filterDelivered },
        ].map((chip) => (
          <TouchableOpacity
            key={chip.key}
            onPress={() => setSelectedFilter(chip.key as any)}
            style={[
              styles.filterChip,
              {
                backgroundColor: selectedFilter === chip.key ? theme.brand : theme.surface,
                borderColor: selectedFilter === chip.key ? theme.brand : theme.border,
              },
            ]}
          >
            <Text
              style={[
                styles.chipLabel,
                { color: selectedFilter === chip.key ? '#FFFFFF' : theme.textSecondary },
              ]}
            >
              {chip.label}
            </Text>
          </TouchableOpacity>
        ))}
      </ScrollView>

      {/* Shipments List */}
      {filteredShipments.map((s) => (
        <TouchableOpacity
          key={s.id}
          activeOpacity={0.8}
          onPress={() => setSelectedShipment(s)}
        >
          <GroupedCard theme={theme} style={{ marginBottom: AppSpacing.sm }}>
            <View style={styles.cardHeader}>
              <View>
                <Text style={[styles.code, { color: theme.textSecondary }]}>{s.code}</Text>
                <Text style={[styles.goodsTitle, { color: theme.text }]}>{s.goods}</Text>
              </View>
              <StatusChip status={s.status} label={s.status.toUpperCase()} theme={theme} />
            </View>

            <View style={styles.cardCorridor}>
              <Text style={[styles.routeText, { color: theme.text }]}>
                {s.from} ➔ {s.to} ({s.weight})
              </Text>
              <Text style={[styles.driverSub, { color: theme.textSecondary }]}>
                {s.driverName || 'Unassigned'} • {s.truckPlate || 'No Vehicle'}
              </Text>
            </View>
          </GroupedCard>
        </TouchableOpacity>
      ))}

      {/* Shipment Detail Modal */}
      <Modal visible={!!selectedShipment} transparent animationType="slide">
        <View style={styles.modalOverlay}>
          <View style={[styles.modalBox, { backgroundColor: theme.surface, borderColor: theme.border }]}>
            {selectedShipment && (
              <ScrollView>
                <View style={styles.modalHeader}>
                  <View>
                    <Text style={[styles.code, { color: theme.textSecondary }]}>{selectedShipment.code}</Text>
                    <Text style={[styles.modalTitle, { color: theme.text }]}>{selectedShipment.goods}</Text>
                  </View>
                  <TouchableOpacity onPress={() => setSelectedShipment(null)}>
                    <X size={22} color={theme.textSecondary} />
                  </TouchableOpacity>
                </View>

                <View style={styles.modalMeta}>
                  <Text style={[styles.metaRow, { color: theme.text }]}>
                    <Text style={{ fontWeight: '700' }}>Route: </Text>{selectedShipment.from} ➔ {selectedShipment.to}
                  </Text>
                  <Text style={[styles.metaRow, { color: theme.text, marginTop: 4 }]}>
                    <Text style={{ fontWeight: '700' }}>Driver: </Text>{selectedShipment.driverName} ({selectedShipment.truckPlate})
                  </Text>
                  <Text style={[styles.metaRow, { color: theme.text, marginTop: 4 }]}>
                    <Text style={{ fontWeight: '700' }}>Receiver: </Text>{selectedShipment.receiver} (+91 {selectedShipment.rphone})
                  </Text>
                  <Text style={[styles.metaRow, { color: theme.text, marginTop: 4 }]}>
                    <Text style={{ fontWeight: '700' }}>Delivery OTP: </Text>
                    <Text style={{ color: theme.brand, fontWeight: '800' }}>{selectedShipment.otp}</Text>
                  </Text>
                </View>

                {/* Actions */}
                <View style={{ marginVertical: AppSpacing.md }}>
                  <FleetButton
                    label={t.btnTrackLive}
                    icon={<Navigation size={18} color="#FFFFFF" />}
                    onPress={() => handleTrackLive(selectedShipment)}
                    theme={theme}
                  />
                  <FleetButton
                    label="Call Driver"
                    variant="secondary"
                    icon={<Phone size={18} color={theme.text} />}
                    onPress={() => Linking.openURL('tel:+919847012345')}
                    theme={theme}
                    style={{ marginTop: AppSpacing.xs }}
                  />
                  {selectedShipment.status !== 'delivered' && (
                    <FleetButton
                      label={t.btnOverrideOtp}
                      variant="tonal"
                      onPress={() => handleOverride(selectedShipment)}
                      theme={theme}
                      style={{ marginTop: AppSpacing.xs }}
                    />
                  )}
                  {selectedShipment.status !== 'delivered' && (
                    <FleetButton
                      label={t.btnCancelShipment}
                      variant="destructive"
                      onPress={() => handleCancel(selectedShipment)}
                      theme={theme}
                      style={{ marginTop: AppSpacing.xs }}
                    />
                  )}
                </View>

                <Text style={[styles.timelineTitle, { color: theme.textSecondary }]}>{t.timelineHeader}</Text>
                <Timeline events={selectedShipment.events} theme={theme} />
              </ScrollView>
            )}
          </View>
        </View>
      </Modal>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  content: { padding: AppSpacing.lg, paddingBottom: AppSpacing.xxl },
  metricRow: { flexDirection: 'row', padding: AppSpacing.sm },
  searchRow: {
    flexDirection: 'row',
    alignItems: 'center',
    height: 48,
    borderRadius: AppRadii.lg,
    borderWidth: 1,
    paddingHorizontal: AppSpacing.md,
    marginVertical: AppSpacing.sm,
  },
  searchInput: { flex: 1, fontSize: 14, fontWeight: '600' },
  chipsScroll: { marginVertical: AppSpacing.xs },
  filterChip: {
    paddingHorizontal: AppSpacing.lg,
    paddingVertical: AppSpacing.sm,
    borderRadius: AppRadii.pill,
    borderWidth: 1,
    marginRight: AppSpacing.xs,
  },
  chipLabel: { fontSize: 13, fontWeight: '700' },
  cardHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'flex-start',
    padding: AppSpacing.lg,
    paddingBottom: AppSpacing.xs,
  },
  code: { fontSize: 12, fontWeight: '700' },
  goodsTitle: { fontSize: 16, fontWeight: '700', marginTop: 2 },
  cardCorridor: { paddingHorizontal: AppSpacing.lg, paddingBottom: AppSpacing.lg },
  routeText: { fontSize: 14, fontWeight: '600' },
  driverSub: { fontSize: 12, marginTop: 2 },
  modalOverlay: {
    flex: 1,
    backgroundColor: 'rgba(0,0,0,0.5)',
    justifyContent: 'center',
    padding: AppSpacing.lg,
  },
  modalBox: {
    maxHeight: '85%',
    borderRadius: AppRadii.xl,
    borderWidth: 1,
    padding: AppSpacing.xl,
  },
  modalHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'flex-start',
  },
  modalTitle: { fontSize: 18, fontWeight: '800', marginTop: 2 },
  modalMeta: {
    paddingVertical: AppSpacing.md,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: 'rgba(0,0,0,0.1)',
  },
  metaRow: { fontSize: 14 },
  timelineTitle: {
    fontSize: 12,
    fontWeight: '700',
    textTransform: 'uppercase',
    letterSpacing: 0.8,
    marginTop: AppSpacing.sm,
  },
});
