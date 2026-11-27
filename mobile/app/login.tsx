import React, { useState } from 'react';
import { View, Text, TextInput, StyleSheet, SafeAreaView, Alert, ScrollView } from 'react-native';
import { useRouter } from 'expo-router';
import { Truck, ShieldCheck, Lock, Phone } from 'lucide-react-native';
import { useApp } from './_layout';
import { FleetButton } from '../src/components/FleetButton';
import { GroupedCard } from '../src/components/GroupedCard';
import { AppSpacing, AppRadii } from '../src/design/tokens';
import { useAppStore } from '../src/services/store';

export default function LoginScreen() {
  const router = useRouter();
  const { theme, t } = useApp();
  const login = useAppStore((state) => state.login);

  const [phone, setPhone] = useState('9847012345');
  const [pin, setPin] = useState('1234');

  const handleLogin = () => {
    if (!phone || !pin) {
      Alert.alert('Required Fields', 'Please enter your phone number and security PIN.');
      return;
    }
    const user = login(phone, pin);
    if (!user) {
      Alert.alert('Login Failed', 'Incorrect phone number or PIN. (Demo PIN: 1234)');
      return;
    }

    if (user.status === 'pending') {
      router.replace('/waiting');
    } else if (user.role === 'admin') {
      router.replace('/(admin)');
    } else {
      router.replace('/(driver)');
    }
  };

  return (
    <SafeAreaView style={[styles.container, { backgroundColor: theme.bg }]}>
      <ScrollView contentContainerStyle={styles.content}>
        <View style={[styles.logoBadge, { backgroundColor: theme.brandLight }]}>
          <Truck size={36} color={theme.brand} />
        </View>
        <Text style={[styles.title, { color: theme.text }]}>{t.loginTitle}</Text>
        <Text style={[styles.subtitle, { color: theme.textSecondary }]}>{t.loginSub}</Text>

        <GroupedCard theme={theme} style={{ width: '100%', marginTop: AppSpacing.lg }}>
          <View style={styles.inputContainer}>
            <Text style={[styles.label, { color: theme.textSecondary }]}>{t.phoneLabel}</Text>
            <View style={[styles.inputRow, { backgroundColor: theme.surfaceElevated, borderColor: theme.border }]}>
              <Phone size={18} color={theme.textTertiary} style={{ marginRight: 8 }} />
              <TextInput
                style={[styles.input, { color: theme.text }]}
                keyboardType="phone-pad"
                value={phone}
                onChangeText={setPhone}
                placeholder="10-digit number"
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
                placeholder="••••"
                placeholderTextColor={theme.textTertiary}
              />
            </View>
          </View>
          <View style={{ padding: AppSpacing.lg, paddingTop: 0 }}>
            <FleetButton label={t.btnLogin} onPress={handleLogin} theme={theme} />
          </View>
        </GroupedCard>

        <View style={{ width: '100%', marginTop: AppSpacing.lg }}>
          <FleetButton
            label={t.btnRegisterDriver}
            variant="tonal"
            onPress={() => router.push('/register')}
            theme={theme}
          />
          <FleetButton
            label={t.backToLogin}
            variant="secondary"
            onPress={() => router.replace('/')}
            theme={theme}
            style={{ marginTop: AppSpacing.sm }}
          />
        </View>
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  content: {
    padding: AppSpacing.xl,
    alignItems: 'center',
    justifyContent: 'center',
  },
  logoBadge: {
    width: 72,
    height: 72,
    borderRadius: AppRadii.xl,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: AppSpacing.md,
  },
  title: { fontSize: 26, fontWeight: '800' },
  subtitle: { fontSize: 14, textAlign: 'center', marginTop: 4 },
  inputContainer: { padding: AppSpacing.lg },
  label: { fontSize: 12, fontWeight: '700', textTransform: 'uppercase', marginBottom: 6 },
  inputRow: {
    flexDirection: 'row',
    alignItems: 'center',
    height: 52,
    borderRadius: AppRadii.md,
    borderWidth: 1,
    paddingHorizontal: AppSpacing.md,
  },
  input: { flex: 1, fontSize: 16, fontWeight: '600' },
});
