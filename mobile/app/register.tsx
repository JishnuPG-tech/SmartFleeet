import React, { useState } from 'react';
import { View, Text, TextInput, StyleSheet, SafeAreaView, Alert, ScrollView } from 'react-native';
import { useRouter } from 'expo-router';
import { User, Phone, Truck, Shield, Lock } from 'lucide-react-native';
import { useApp } from './_layout';
import { FleetButton } from '../src/components/FleetButton';
import { GroupedCard } from '../src/components/GroupedCard';
import { AppSpacing, AppRadii } from '../src/design/tokens';
import { useAppStore } from '../src/services/store';

export default function RegisterScreen() {
  const router = useRouter();
  const { theme, t } = useApp();
  const registerDriver = useAppStore((state) => state.registerDriver);

  const [name, setName] = useState('');
  const [phone, setPhone] = useState('');
  const [vehicle, setVehicle] = useState('');
  const [licence, setLicence] = useState('');
  const [pin, setPin] = useState('');

  const handleRegister = () => {
    if (!name || !phone || !vehicle || !pin) {
      Alert.alert('Required Fields', 'Please fill in Name, Phone, Vehicle number, and PIN.');
      return;
    }

    registerDriver(name, phone, vehicle, licence, pin);
    Alert.alert(
      'Registration Submitted',
      'Your profile is awaiting fleet manager approval. You will receive access once verified.',
      [{ text: 'OK', onPress: () => router.replace('/waiting') }]
    );
  };

  return (
    <SafeAreaView style={[styles.container, { backgroundColor: theme.bg }]}>
      <ScrollView contentContainerStyle={styles.content}>
        <Text style={[styles.title, { color: theme.text }]}>{t.registerTitle}</Text>
        <Text style={[styles.subtitle, { color: theme.textSecondary }]}>{t.registerSub}</Text>

        <GroupedCard theme={theme} style={{ width: '100%', marginTop: AppSpacing.lg }}>
          <View style={styles.formPadding}>
            <Text style={[styles.label, { color: theme.textSecondary }]}>{t.nameLabel}</Text>
            <View style={[styles.inputRow, { backgroundColor: theme.surfaceElevated, borderColor: theme.border }]}>
              <User size={18} color={theme.textTertiary} style={{ marginRight: 8 }} />
              <TextInput
                style={[styles.input, { color: theme.text }]}
                value={name}
                onChangeText={setName}
                placeholder="e.g. K. Vijayan"
                placeholderTextColor={theme.textTertiary}
              />
            </View>

            <Text style={[styles.label, { color: theme.textSecondary, marginTop: AppSpacing.md }]}>{t.phoneLabel}</Text>
            <View style={[styles.inputRow, { backgroundColor: theme.surfaceElevated, borderColor: theme.border }]}>
              <Phone size={18} color={theme.textTertiary} style={{ marginRight: 8 }} />
              <TextInput
                style={[styles.input, { color: theme.text }]}
                keyboardType="phone-pad"
                value={phone}
                onChangeText={setPhone}
                placeholder="10-digit mobile number"
                placeholderTextColor={theme.textTertiary}
              />
            </View>

            <Text style={[styles.label, { color: theme.textSecondary, marginTop: AppSpacing.md }]}>{t.vehicleLabel}</Text>
            <View style={[styles.inputRow, { backgroundColor: theme.surfaceElevated, borderColor: theme.border }]}>
              <Truck size={18} color={theme.textTertiary} style={{ marginRight: 8 }} />
              <TextInput
                style={[styles.input, { color: theme.text }]}
                autoCapitalize="characters"
                value={vehicle}
                onChangeText={setVehicle}
                placeholder="e.g. KL 07 AB 1234"
                placeholderTextColor={theme.textTertiary}
              />
            </View>

            <Text style={[styles.label, { color: theme.textSecondary, marginTop: AppSpacing.md }]}>{t.licenceLabel}</Text>
            <View style={[styles.inputRow, { backgroundColor: theme.surfaceElevated, borderColor: theme.border }]}>
              <Shield size={18} color={theme.textTertiary} style={{ marginRight: 8 }} />
              <TextInput
                style={[styles.input, { color: theme.text }]}
                autoCapitalize="characters"
                value={licence}
                onChangeText={setLicence}
                placeholder="e.g. KL0720180019283"
                placeholderTextColor={theme.textTertiary}
              />
            </View>

            <Text style={[styles.label, { color: theme.textSecondary, marginTop: AppSpacing.md }]}>{t.pinLabel}</Text>
            <View style={[styles.inputRow, { backgroundColor: theme.surfaceElevated, borderColor: theme.border }]}>
              <Lock size={18} color={theme.textTertiary} style={{ marginRight: 8 }} />
              <TextInput
                style={[styles.input, { color: theme.text }]}
                secureTextEntry
                keyboardType="number-pad"
                maxLength={6}
                value={pin}
                onChangeText={setPin}
                placeholder="4-6 digit login PIN"
                placeholderTextColor={theme.textTertiary}
              />
            </View>
          </View>

          <View style={{ padding: AppSpacing.lg, paddingTop: 0 }}>
            <FleetButton label={t.btnSubmitRegistration} onPress={handleRegister} theme={theme} />
          </View>
        </GroupedCard>

        <FleetButton
          label={t.backToLogin}
          variant="secondary"
          onPress={() => router.replace('/login')}
          theme={theme}
          style={{ width: '100%', marginTop: AppSpacing.md }}
        />
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  content: { padding: AppSpacing.xl, alignItems: 'center' },
  title: { fontSize: 24, fontWeight: '800' },
  subtitle: { fontSize: 14, textAlign: 'center', marginTop: 4 },
  formPadding: { padding: AppSpacing.lg },
  label: { fontSize: 12, fontWeight: '700', textTransform: 'uppercase', marginBottom: 6 },
  inputRow: {
    flexDirection: 'row',
    alignItems: 'center',
    height: 52,
    borderRadius: AppRadii.md,
    borderWidth: 1,
    paddingHorizontal: AppSpacing.md,
  },
  input: { flex: 1, fontSize: 15, fontWeight: '600' },
});
