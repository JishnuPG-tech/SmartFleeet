import React, { useState } from 'react';
import {
  ScrollView,
  View,
  Text,
  StyleSheet,
  TouchableOpacity,
  Modal,
  TextInput,
  Alert,
  Linking,
} from 'react-native';
import {
  MapPin,
  Truck,
  Phone,
  AlertTriangle,
  Navigation as NavIcon,
  CheckCircle,
  Clock,
  X,
  Lock,
} from 'lucide-react-native';
import { useApp } from '../_layout';
import { GroupedCard } from '../../src/components/GroupedCard';
import { FleetButton } from '../../src/components/FleetButton';
import { StatusChip } from '../../src/components/StatusChip';
import { MetricTile } from '../../src/components/MetricTile';
import { Timeline } from '../../src/components/Timeline';
import { AppSpacing, AppRadii } from '../../src/design/tokens';
import { useAppStore, Shipment } from '../../src/services/store';

export default function DriverCockpitScreen() {
  const { theme, t, largeText } = useApp();
  const currentUser = useAppStore((state) => state.currentUser);
  const shipments = useAppStore((state) => state.shipments);
  const acceptShipment = useAppStore((state) => state.acceptShipment);
  const declineShipment = useAppStore((state) => state.declineShipment);
  const setLoadingShipment = useAppStore((state) => state.setLoadingShipment);
  const startTrip = useAppStore((state) => state.startTrip);
  const setArrivingShipment = useAppStore((state) => state.setArrivingShipment);
  const verifyOtp = useAppStore((state) => state.verifyOtp);

  const [activeTab, setActiveTab] = useState<'new' | 'active' | 'history'>('active');
  const [declineModalOpen, setDeclineModalOpen] = useState(false);
  const [targetShipmentId, setTargetShipmentId] = useState<string | null>(null);
  const [selectedDeclineReason, setSelectedDeclineReason] = useState<string>('');

  const [otpModalOpen, setOtpModalOpen] = useState(false);
  const [otpInput, setOtpInput] = useState('');
  const [otpError, setOtpError] = useState<string | null>(null);

  // Filter shipments for this driver
  const myShipments = shipments.filter(
    (s) => !currentUser || s.driverId === currentUser.id || s.driverId === 'd1'
  );

  const newJobs = myShipments.filter((s) => s.status === 'assigned');
  const activeJobs = myShipments.filter(
    (s) => s.status === 'accepted' || s.status === 'loading' || s.status === 'transit' || s.status === 'arriving'
  );
  const completedJobs = myShipments.filter(
    (s) => s.status === 'delivered' || s.status === 'declined' || s.status === 'cancelled'
  );

  const currentTrip: Shipment | undefined = activeJobs[0] || (newJobs.length === 0 ? completedJobs[0] : undefined);

  const openGoogleMaps = (shipment: Shipment) => {
    const url = `https://www.google.com/maps/dir/?api=1&origin=9.9312,76.2673&destination=${shipment.lat},${shipment.lng}&travelmode=driving`;
    Linking.openURL(url).catch(() => {
      Alert.alert('Google Maps', 'Could not open Google Maps navigation.');
    });
  };

  const handleStartTrip = (shipmentId: string, shipment: Shipment) => {
    Alert.alert(
      t.confirmStartTitle,
      'Continuous GPS location telematics will be shared with the central office while in transit. Launch Google Maps navigation?',
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: 'Start Trip & Navigate',
          onPress: () => {
            startTrip(shipmentId);
            openGoogleMaps(shipment);
          },
        },
      ]
    );
  };

  const submitDecline = () => {
    if (!targetShipmentId || !selectedDeclineReason) return;
    declineShipment(targetShipmentId, selectedDeclineReason);
    setDeclineModalOpen(false);
    setSelectedDeclineReason('');
    setTargetShipmentId(null);
  };

  const handleOtpVerify = () => {
    if (!targetShipmentId || otpInput.length < 6) {
      setOtpError('Please enter the full 6-digit PIN.');
      return;
    }
    const res = verifyOtp(targetShipmentId, otpInput);
    if (res.success) {
      setOtpModalOpen(false);
      setOtpInput('');
      setOtpError(null);
      Alert.alert('Delivery Verified', 'Receiver OTP matched. Consignment successfully closed.');
    } else if (res.locked) {
      setOtpError(t.otpLocked);
    } else {
      setOtpError(t.otpError);
    }
  };

  return (
    <ScrollView style={[styles.container, { backgroundColor: theme.bg }]} contentContainerStyle={styles.content}>
      {/* Driver Header Summary */}
      <View style={styles.topRider}>
        <View>
          <Text style={[styles.driverName, { color: theme.text, fontSize: largeText ? 22 : 18 }]}>
            {currentUser?.name || 'Raju Kurian'}
          </Text>
          <Text style={[styles.truckPlate, { color: theme.brand, fontSize: largeText ? 16 : 14 }]}>
            {currentUser?.vehicle || 'KL 07 AB 1234'} • Active
          </Text>
        </View>
        <TouchableOpacity
          onPress={() => Linking.openURL('tel:+919446000001')}
          style={[styles.callBtn, { backgroundColor: theme.brandLight }]}
        >
          <Phone size={18} color={theme.brand} />
        </TouchableOpacity>
      </View>

      {/* Segmented Control */}
      <View style={[styles.segmentedRow, { backgroundColor: theme.surfaceHighlight, borderColor: theme.border }]}>
        <TouchableOpacity
          onPress={() => setActiveTab('active')}
          style={[styles.segmentBtn, activeTab === 'active' && { backgroundColor: theme.surface }]}
        >
          <Text style={[styles.segmentText, { color: activeTab === 'active' ? theme.text : theme.textSecondary }]}>
            {t.driverActiveTrip} ({activeJobs.length})
          </Text>
        </TouchableOpacity>
        <TouchableOpacity
          onPress={() => setActiveTab('new')}
          style={[styles.segmentBtn, activeTab === 'new' && { backgroundColor: theme.surface }]}
        >
          <Text style={[styles.segmentText, { color: activeTab === 'new' ? theme.text : theme.textSecondary }]}>
            {t.driverNewJobs} ({newJobs.length})
          </Text>
        </TouchableOpacity>
        <TouchableOpacity
          onPress={() => setActiveTab('history')}
          style={[styles.segmentBtn, activeTab === 'history' && { backgroundColor: theme.surface }]}
        >
          <Text style={[styles.segmentText, { color: activeTab === 'history' ? theme.text : theme.textSecondary }]}>
            {t.driverHistory}
          </Text>
        </TouchableOpacity>
      </View>

      {/* Active Trip Tab */}
      {activeTab === 'active' && (
        <View>
          {currentTrip ? (
            <View>
              <GroupedCard theme={theme}>
                <View style={styles.cardHeader}>
                  <View>
                    <Text style={[styles.code, { color: theme.textSecondary }]}>{currentTrip.code}</Text>
                    <Text style={[styles.goodsTitle, { color: theme.text, fontSize: largeText ? 20 : 16 }]}>
                      {currentTrip.goods}
                    </Text>
                  </View>
                  <StatusChip status={currentTrip.status} label={currentTrip.status.toUpperCase()} theme={theme} />
                </View>

                {/* Corridor */}
                <View style={styles.corridor}>
                  <View style={styles.corridorPoint}>
                    <MapPin size={18} color={theme.brand} />
                    <Text style={[styles.corridorText, { color: theme.text }]}>{currentTrip.from}</Text>
                  </View>
                  <View style={[styles.corridorLine, { borderColor: theme.divider }]} />
                  <View style={styles.corridorPoint}>
                    <MapPin size={18} color={theme.accent} />
                    <Text style={[styles.corridorText, { color: theme.text, fontWeight: '700' }]}>{currentTrip.to}</Text>
                  </View>
                </View>

                <View style={styles.metricRow}>
                  <MetricTile label="Weight" value={currentTrip.weight} theme={theme} />
                  <MetricTile label="Receiver" value={currentTrip.receiver.split(' ')[0]} theme={theme} />
                  <MetricTile label="Bata" value={`₹${currentTrip.bata}`} theme={theme} />
                </View>

                {currentTrip.notes ? (
                  <View style={[styles.notesBox, { backgroundColor: theme.surfaceHighlight }]}>
                    <Text style={[styles.notesLabel, { color: theme.textTertiary }]}>Instructions</Text>
                    <Text style={[styles.notesText, { color: theme.text }]}>{currentTrip.notes}</Text>
                  </View>
                ) : null}

                {/* Single Primary Action Button */}
                <View style={styles.actionPadding}>
                  {currentTrip.status === 'accepted' && (
                    <View>
                      <FleetButton
                        label={t.btnLoading}
                        variant="tonal"
                        onPress={() => setLoadingShipment(currentTrip.id)}
                        theme={theme}
                        style={{ marginBottom: AppSpacing.sm }}
                      />
                      <FleetButton
                        label={t.btnStartTrip}
                        icon={<NavIcon size={18} color="#FFFFFF" />}
                        onPress={() => handleStartTrip(currentTrip.id, currentTrip)}
                        theme={theme}
                      />
                    </View>
                  )}

                  {currentTrip.status === 'loading' && (
                    <FleetButton
                      label={t.btnStartTrip}
                      icon={<NavIcon size={18} color="#FFFFFF" />}
                      onPress={() => handleStartTrip(currentTrip.id, currentTrip)}
                      theme={theme}
                    />
                  )}

                  {currentTrip.status === 'transit' && (
                    <View>
                      <FleetButton
                        label={t.btnReached}
                        variant="tonal"
                        onPress={() => setArrivingShipment(currentTrip.id)}
                        theme={theme}
                        style={{ marginBottom: AppSpacing.sm }}
                      />
                      <FleetButton
                        label={t.btnEnterOtp}
                        icon={<Lock size={18} color="#FFFFFF" />}
                        onPress={() => {
                          setTargetShipmentId(currentTrip.id);
                          setOtpModalOpen(true);
                        }}
                        theme={theme}
                      />
                    </View>
                  )}

                  {currentTrip.status === 'arriving' && (
                    <FleetButton
                      label={t.btnEnterOtp}
                      icon={<Lock size={18} color="#FFFFFF" />}
                      onPress={() => {
                        setTargetShipmentId(currentTrip.id);
                        setOtpModalOpen(true);
                      }}
                      theme={theme}
                    />
                  )}

                  {currentTrip.status === 'delivered' && (
                    <View style={styles.deliveredRow}>
                      <CheckCircle size={24} color={theme.statusSuccess} />
                      <Text style={[styles.deliveredText, { color: theme.statusSuccess }]}>
                        Delivered & Verified ✓
                      </Text>
                    </View>
                  )}
                </View>
              </GroupedCard>

              {/* Navigation & Help */}
              <GroupedCard title="Navigation & Central Support" theme={theme}>
                <FleetButton
                  label={t.btnGoogleMaps}
                  variant="secondary"
                  icon={<NavIcon size={18} color={theme.text} />}
                  onPress={() => openGoogleMaps(currentTrip)}
                  theme={theme}
                />
                <FleetButton
                  label={t.btnCallAdmin}
                  variant="secondary"
                  icon={<Phone size={18} color={theme.text} />}
                  onPress={() => Linking.openURL('tel:+919446000001')}
                  theme={theme}
                  style={{ marginTop: AppSpacing.xs }}
                />
              </GroupedCard>

              {/* Mini Timeline */}
              <GroupedCard title={t.timelineHeader} theme={theme}>
                <Timeline events={currentTrip.events} theme={theme} />
              </GroupedCard>
            </View>
          ) : (
            <View style={styles.emptyCard}>
              <Text style={[styles.emptyTitle, { color: theme.text }]}>{t.noNewJobs}</Text>
              <Text style={[styles.emptySub, { color: theme.textSecondary }]}>{t.noNewJobsSub}</Text>
            </View>
          )}
        </View>
      )}

      {/* New Jobs Tab */}
      {activeTab === 'new' && (
        <View>
          {newJobs.length > 0 ? (
            newJobs.map((job) => (
              <GroupedCard key={job.id} theme={theme} style={{ marginBottom: AppSpacing.md }}>
                <View style={styles.cardHeader}>
                  <View>
                    <Text style={[styles.code, { color: theme.textSecondary }]}>{job.code}</Text>
                    <Text style={[styles.goodsTitle, { color: theme.text }]}>{job.goods}</Text>
                  </View>
                  <StatusChip status="assigned" label="NEW ASSIGNMENT" theme={theme} />
                </View>

                <View style={styles.corridor}>
                  <Text style={[styles.corridorText, { color: theme.text }]}>From: {job.from}</Text>
                  <Text style={[styles.corridorText, { color: theme.text, fontWeight: '700', marginTop: 4 }]}>
                    To: {job.to}
                  </Text>
                </View>

                <View style={styles.metricRow}>
                  <MetricTile label="Tonnage" value={job.weight} theme={theme} />
                  <MetricTile label="Bata Allowance" value={`₹${job.bata}`} theme={theme} />
                </View>

                <View style={styles.actionPadding}>
                  <FleetButton
                    label={t.btnAccept}
                    onPress={() => {
                      acceptShipment(job.id);
                      setActiveTab('active');
                    }}
                    theme={theme}
                  />
                  <FleetButton
                    label={t.btnDecline}
                    variant="destructive"
                    onPress={() => {
                      setTargetShipmentId(job.id);
                      setDeclineModalOpen(true);
                    }}
                    theme={theme}
                    style={{ marginTop: AppSpacing.xs }}
                  />
                </View>
              </GroupedCard>
            ))
          ) : (
            <View style={styles.emptyCard}>
              <Text style={[styles.emptyTitle, { color: theme.text }]}>{t.noNewJobs}</Text>
              <Text style={[styles.emptySub, { color: theme.textSecondary }]}>{t.noNewJobsSub}</Text>
            </View>
          )}
        </View>
      )}

      {/* History Tab */}
      {activeTab === 'history' && (
        <View>
          {completedJobs.map((job) => (
            <GroupedCard key={job.id} theme={theme} style={{ marginBottom: AppSpacing.sm }}>
              <View style={styles.cardHeader}>
                <View>
                  <Text style={[styles.code, { color: theme.textSecondary }]}>{job.code}</Text>
                  <Text style={[styles.goodsTitle, { color: theme.text }]}>{job.goods}</Text>
                  <Text style={[styles.corridorText, { color: theme.textSecondary, marginTop: 2 }]}>
                    {job.from} ➔ {job.to}
                  </Text>
                </View>
                <StatusChip status={job.status} label={job.status.toUpperCase()} theme={theme} />
              </View>
            </GroupedCard>
          ))}
        </View>
      )}

      {/* Decline Reason Modal */}
      <Modal visible={declineModalOpen} transparent animationType="fade">
        <View style={styles.modalOverlay}>
          <View style={[styles.modalBox, { backgroundColor: theme.surface, borderColor: theme.border }]}>
            <View style={styles.modalHeader}>
              <Text style={[styles.modalTitle, { color: theme.text }]}>{t.declineModalTitle}</Text>
              <TouchableOpacity onPress={() => setDeclineModalOpen(false)}>
                <X size={20} color={theme.textSecondary} />
              </TouchableOpacity>
            </View>

            {[t.reasonVehicle, t.reasonUnwell, t.reasonOther].map((reason, idx) => (
              <TouchableOpacity
                key={idx}
                onPress={() => setSelectedDeclineReason(reason)}
                style={[
                  styles.reasonRow,
                  {
                    backgroundColor: selectedDeclineReason === reason ? theme.brandLight : theme.surfaceElevated,
                    borderColor: selectedDeclineReason === reason ? theme.brand : theme.border,
                  },
                ]}
              >
                <Text
                  style={[
                    styles.reasonText,
                    { color: selectedDeclineReason === reason ? theme.brand : theme.text },
                  ]}
                >
                  {reason}
                </Text>
              </TouchableOpacity>
            ))}

            <View style={{ marginTop: AppSpacing.lg }}>
              <FleetButton
                label="Confirm Decline"
                variant="destructive"
                disabled={!selectedDeclineReason}
                onPress={submitDecline}
                theme={theme}
              />
            </View>
          </View>
        </View>
      </Modal>

      {/* OTP Delivery Verification Modal */}
      <Modal visible={otpModalOpen} transparent animationType="fade">
        <View style={styles.modalOverlay}>
          <View style={[styles.modalBox, { backgroundColor: theme.surface, borderColor: theme.border }]}>
            <View style={styles.modalHeader}>
              <Text style={[styles.modalTitle, { color: theme.text }]}>{t.otpModalTitle}</Text>
              <TouchableOpacity onPress={() => setOtpModalOpen(false)}>
                <X size={20} color={theme.textSecondary} />
              </TouchableOpacity>
            </View>

            <Text style={[styles.otpSub, { color: theme.textSecondary }]}>{t.otpModalSub}</Text>

            <TextInput
              style={[
                styles.otpInput,
                { backgroundColor: theme.surfaceElevated, color: theme.text, borderColor: theme.border },
              ]}
              keyboardType="number-pad"
              maxLength={6}
              value={otpInput}
              onChangeText={(val) => {
                setOtpInput(val);
                setOtpError(null);
              }}
              placeholder="• • • • • •"
              placeholderTextColor={theme.textTertiary}
              textAlign="center"
            />

            {otpError ? <Text style={[styles.errorText, { color: theme.destructive }]}>{otpError}</Text> : null}

            <View style={{ marginTop: AppSpacing.md }}>
              <FleetButton label={t.btnVerifyOtp} onPress={handleOtpVerify} theme={theme} />
            </View>
          </View>
        </View>
      </Modal>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  content: { padding: AppSpacing.lg, paddingBottom: AppSpacing.xxl },
  topRider: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: AppSpacing.md,
  },
  driverName: { fontWeight: '800' },
  truckPlate: { fontWeight: '700', marginTop: 2 },
  callBtn: {
    width: 44,
    height: 44,
    borderRadius: 22,
    alignItems: 'center',
    justifyContent: 'center',
  },
  segmentedRow: {
    flexDirection: 'row',
    borderRadius: AppRadii.lg,
    borderWidth: 1,
    padding: 4,
    marginBottom: AppSpacing.md,
  },
  segmentBtn: {
    flex: 1,
    paddingVertical: 10,
    alignItems: 'center',
    borderRadius: AppRadii.md,
  },
  segmentText: {
    fontSize: 13,
    fontWeight: '700',
  },
  cardHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'flex-start',
    padding: AppSpacing.lg,
  },
  code: { fontSize: 12, fontWeight: '700' },
  goodsTitle: { fontWeight: '700', marginTop: 2 },
  corridor: {
    paddingHorizontal: AppSpacing.lg,
    marginBottom: AppSpacing.sm,
  },
  corridorPoint: { flexDirection: 'row', alignItems: 'center' },
  corridorText: { fontSize: 15, marginLeft: 8 },
  corridorLine: {
    borderLeftWidth: 2,
    borderStyle: 'dashed',
    height: 20,
    marginLeft: 8,
    marginVertical: 4,
  },
  metricRow: {
    flexDirection: 'row',
    paddingHorizontal: AppSpacing.md,
    marginVertical: AppSpacing.xs,
  },
  notesBox: {
    margin: AppSpacing.lg,
    padding: AppSpacing.md,
    borderRadius: AppRadii.md,
  },
  notesLabel: { fontSize: 11, fontWeight: '700', textTransform: 'uppercase' },
  notesText: { fontSize: 13, marginTop: 2 },
  actionPadding: { padding: AppSpacing.lg },
  deliveredRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: AppSpacing.sm,
  },
  deliveredText: { fontSize: 16, fontWeight: '700', marginLeft: 8 },
  emptyCard: {
    padding: AppSpacing.xxl,
    alignItems: 'center',
    justifyContent: 'center',
  },
  emptyTitle: { fontSize: 18, fontWeight: '700' },
  emptySub: { fontSize: 14, textAlign: 'center', marginTop: 4 },
  modalOverlay: {
    flex: 1,
    backgroundColor: 'rgba(0,0,0,0.5)',
    justifyContent: 'center',
    alignItems: 'center',
    padding: AppSpacing.xl,
  },
  modalBox: {
    width: '100%',
    borderRadius: AppRadii.xl,
    borderWidth: 1,
    padding: AppSpacing.xl,
  },
  modalHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: AppSpacing.md,
  },
  modalTitle: { fontSize: 18, fontWeight: '800' },
  reasonRow: {
    padding: AppSpacing.lg,
    borderRadius: AppRadii.lg,
    borderWidth: 1,
    marginVertical: 4,
  },
  reasonText: { fontSize: 14, fontWeight: '600' },
  otpSub: { fontSize: 13, marginBottom: AppSpacing.lg },
  otpInput: {
    height: 56,
    borderRadius: AppRadii.lg,
    borderWidth: 1,
    fontSize: 28,
    fontWeight: '800',
    letterSpacing: 10,
    marginBottom: AppSpacing.sm,
  },
  errorText: { fontSize: 13, fontWeight: '600', marginBottom: 8, textAlign: 'center' },
});
