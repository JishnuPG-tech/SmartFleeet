import React, { useState } from 'react';
import { View, Text, TextInput, StyleSheet, Alert, ScrollView } from 'react-native';
import { useRouter } from 'expo-router';
import { Check, Camera, Edit3 } from 'lucide-react-native';
import { useApp } from '../_layout';
import { GroupedCard } from '../../src/components/GroupedCard';
import { FleetButton } from '../../src/components/FleetButton';
import { ApiClient } from '../../src/services/api';
import { AppSpacing, AppRadii } from '../../src/design/tokens';

export default function DeliveryProofScreen() {
  const router = useRouter();
  const { theme, t } = useApp();

  const [step, setStep] = useState(1);
  const [otp, setOtp] = useState('');
  const [photoSnapped, setPhotoSnapped] = useState(false);
  const [signed, setSigned] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const handleVerifyOtp = async () => {
    if (otp.length !== 4) {
      Alert.alert('Invalid PIN', 'Please enter the 4-digit recipient PIN.');
      return;
    }
    const valid = await ApiClient.verifyDeliveryOtp('TRIP-2026-904', otp);
    if (valid) {
      setStep(2);
    } else {
      Alert.alert('Incorrect PIN', 'The entered consignee PIN is invalid. (Demo: 5821)');
    }
  };

  const handleCapturePhoto = () => {
    setPhotoSnapped(true);
    setStep(3);
  };

  const handleSubmitProof = async () => {
    if (!signed) {
      Alert.alert('Signature Required', t.signInsideBox);
      return;
    }
    setSubmitting(true);
    const mockSvg = '<svg><path d="M10 50 Q 50 10 90 50 T 170 50" stroke="#000" /></svg>';
    await ApiClient.submitPOD('TRIP-2026-904', otp, 'cargo_dock_proof.jpg', mockSvg);
    setSubmitting(false);

    Alert.alert('Success', t.deliverySuccess, [
      { text: 'OK', onPress: () => router.replace('/(driver)') }
    ]);
  };

  return (
    <ScrollView style={[styles.container, { backgroundColor: theme.bg }]} contentContainerStyle={styles.content}>
      <View style={styles.stepHeader}>
        <Text style={[styles.stepTitle, { color: theme.text }]}>
          {step === 1 && t.podStep1}
          {step === 2 && t.podStep2}
          {step === 3 && t.podStep3}
        </Text>
      </View>

      {step === 1 && (
        <GroupedCard theme={theme} style={styles.stepCard}>
          <Text style={[styles.instruction, { color: theme.textSecondary }]}>{t.enterOtpNotice}</Text>
          <TextInput
            style={[
              styles.otpInput,
              { backgroundColor: theme.surfaceElevated, color: theme.text, borderColor: theme.border },
            ]}
            keyboardType="number-pad"
            maxLength={4}
            value={otp}
            onChangeText={setOtp}
            placeholder="• • • •"
            placeholderTextColor={theme.textTertiary}
            textAlign="center"
          />
          <FleetButton label={t.verifyPin} onPress={handleVerifyOtp} theme={theme} />
        </GroupedCard>
      )}

      {step === 2 && (
        <GroupedCard theme={theme} style={styles.stepCard}>
          <View style={[styles.photoBox, { backgroundColor: theme.surfaceElevated, borderColor: theme.border }]}>
            <Camera size={48} color={theme.brand} />
            <Text style={[styles.photoText, { color: theme.textSecondary }]}>
              {photoSnapped ? 'Cargo Photo Captured ✓' : 'Position cargo unload dock in view'}
            </Text>
          </View>
          <FleetButton label={t.capturePhoto} onPress={handleCapturePhoto} theme={theme} />
        </GroupedCard>
      )}

      {step === 3 && (
        <GroupedCard theme={theme} style={styles.stepCard}>
          <Text style={[styles.instruction, { color: theme.textSecondary }]}>{t.signInsideBox}</Text>
          <View
            onTouchStart={() => setSigned(true)}
            style={[
              styles.signBox,
              { backgroundColor: theme.surfaceElevated, borderColor: theme.border },
            ]}
          >
            {signed ? (
              <Text style={{ color: theme.brand, fontWeight: '700' }}>Signature Recorded ✓</Text>
            ) : (
              <View style={{ alignItems: 'center' }}>
                <Edit3 size={32} color={theme.textTertiary} />
                <Text style={{ color: theme.textTertiary, marginTop: 4 }}>Touch screen to sign</Text>
              </View>
            )}
          </View>
          <FleetButton
            label={t.submitDeliveryProof}
            icon={<Check size={20} color="#FFFFFF" />}
            isLoading={submitting}
            onPress={handleSubmitProof}
            theme={theme}
          />
        </GroupedCard>
      )}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  content: { padding: AppSpacing.lg },
  stepHeader: { marginVertical: AppSpacing.md },
  stepTitle: { fontSize: 22, fontWeight: '700' },
  stepCard: { padding: AppSpacing.lg },
  instruction: { fontSize: 14, marginBottom: AppSpacing.lg, textAlign: 'center' },
  otpInput: {
    height: 64,
    borderRadius: AppRadii.md,
    borderWidth: 1,
    fontSize: 32,
    fontWeight: '700',
    letterSpacing: 16,
    marginBottom: AppSpacing.xl,
  },
  photoBox: {
    height: 200,
    borderRadius: AppRadii.md,
    borderWidth: 1,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: AppSpacing.lg,
  },
  photoText: { fontSize: 14, marginTop: 8 },
  signBox: {
    height: 180,
    borderRadius: AppRadii.md,
    borderWidth: 1,
    borderStyle: 'dashed',
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: AppSpacing.lg,
  },
});
