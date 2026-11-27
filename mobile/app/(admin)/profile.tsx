import React, { useState } from 'react';
import { ScrollView, View, Text, TextInput, StyleSheet, Alert, TouchableOpacity } from 'react-native';
import { useRouter } from 'expo-router';
import { ShieldCheck, Building, User, Phone, MapPin, Globe, Moon, Sun, LogOut } from 'lucide-react-native';
import { useApp } from '../_layout';
import { GroupedCard } from '../../src/components/GroupedCard';
import { FleetButton } from '../../src/components/FleetButton';
import { AppSpacing, AppRadii } from '../../src/design/tokens';
import { useAppStore } from '../../src/services/store';

export default function AdminProfileScreen() {
  const router = useRouter();
  const { theme, t, isDark } = useApp();
  const currentUser = useAppStore((state) => state.currentUser);
  const updateAdminProfile = useAppStore((state) => state.updateAdminProfile);
  const language = useAppStore((state) => state.language);
  const setLanguage = useAppStore((state) => state.setLanguage);
  const setThemeMode = useAppStore((state) => state.setThemeMode);
  const logout = useAppStore((state) => state.logout);

  const [name, setName] = useState(currentUser?.name || 'Anil Menon');
  const [company, setCompany] = useState(currentUser?.company || 'Menon Freight Carriers Kerala');
  const [hub, setHub] = useState(currentUser?.hub || 'Willingdon Island Port Hub, Kochi');
  const [phone, setPhone] = useState(currentUser?.phone || '9446000001');

  const handleSaveProfile = () => {
    if (!name || !company || !hub || !phone) {
      Alert.alert('Required Fields', 'Please complete all manager details.');
      return;
    }
    updateAdminProfile({ name, company, hub, phone });
    Alert.alert('Profile Saved', t.profileSavedToast);
  };

  const handleSignOut = () => {
    Alert.alert(t.btnSignOut, 'Are you sure you want to sign out?', [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Sign Out',
        style: 'destructive',
        onPress: () => {
          logout();
          router.replace('/');
        },
      },
    ]);
  };

  return (
    <ScrollView style={[styles.container, { backgroundColor: theme.bg }]} contentContainerStyle={styles.content}>
      {/* Header */}
      <GroupedCard theme={theme}>
        <View style={styles.headerBox}>
          <View style={[styles.avatarBox, { backgroundColor: '#DBEAFE' }]}>
            <ShieldCheck size={40} color="#2563EB" />
          </View>
          <Text style={[styles.title, { color: theme.text }]}>{company}</Text>
          <Text style={[styles.sub, { color: theme.textSecondary }]}>
            {name} • Central Dispatch Manager
          </Text>
        </View>
      </GroupedCard>

      {/* Admin Profile Edit Form */}
      <GroupedCard title={t.adminEditHeader} theme={theme}>
        <View style={styles.formPad}>
          <Text style={[styles.label, { color: theme.textSecondary }]}>{t.companyNameLabel}</Text>
          <View style={[styles.inputRow, { backgroundColor: theme.surfaceElevated, borderColor: theme.border }]}>
            <Building size={18} color={theme.textTertiary} style={{ marginRight: 8 }} />
            <TextInput
              style={[styles.input, { color: theme.text }]}
              value={company}
              onChangeText={setCompany}
            />
          </View>

          <Text style={[styles.label, { color: theme.textSecondary, marginTop: AppSpacing.md }]}>{t.adminNameLabel}</Text>
          <View style={[styles.inputRow, { backgroundColor: theme.surfaceElevated, borderColor: theme.border }]}>
            <User size={18} color={theme.textTertiary} style={{ marginRight: 8 }} />
            <TextInput
              style={[styles.input, { color: theme.text }]}
              value={name}
              onChangeText={setName}
            />
          </View>

          <Text style={[styles.label, { color: theme.textSecondary, marginTop: AppSpacing.md }]}>{t.adminPhoneLabel}</Text>
          <View style={[styles.inputRow, { backgroundColor: theme.surfaceElevated, borderColor: theme.border }]}>
            <Phone size={18} color={theme.textTertiary} style={{ marginRight: 8 }} />
            <TextInput
              style={[styles.input, { color: theme.text }]}
              keyboardType="phone-pad"
              value={phone}
              onChangeText={setPhone}
            />
          </View>

          <Text style={[styles.label, { color: theme.textSecondary, marginTop: AppSpacing.md }]}>{t.hubLocationLabel}</Text>
          <View style={[styles.inputRow, { backgroundColor: theme.surfaceElevated, borderColor: theme.border }]}>
            <MapPin size={18} color={theme.textTertiary} style={{ marginRight: 8 }} />
            <TextInput
              style={[styles.input, { color: theme.text }]}
              value={hub}
              onChangeText={setHub}
            />
          </View>
        </View>

        <View style={{ padding: AppSpacing.lg, paddingTop: 0 }}>
          <FleetButton label={t.btnSaveProfile} onPress={handleSaveProfile} theme={theme} />
        </View>
      </GroupedCard>

      {/* Preferences */}
      <GroupedCard title={t.preferencesHeader} theme={theme}>
        <TouchableOpacity
          onPress={() => setLanguage(language === 'en' ? 'ml' : 'en')}
          style={styles.row}
        >
          <View style={styles.leftRow}>
            <Globe size={18} color={theme.brand} style={{ marginRight: 10 }} />
            <Text style={[styles.rowTitle, { color: theme.text }]}>{t.langToggle}</Text>
          </View>
          <Text style={[styles.rowValue, { color: theme.textSecondary }]}>
            {language === 'en' ? 'English' : 'മലയാളം'}
          </Text>
        </TouchableOpacity>

        <View style={[styles.divider, { backgroundColor: theme.divider }]} />

        <TouchableOpacity
          onPress={() => setThemeMode(isDark ? 'light' : 'dark')}
          style={styles.row}
        >
          <View style={styles.leftRow}>
            {isDark ? <Sun size={18} color={theme.brand} style={{ marginRight: 10 }} /> : <Moon size={18} color={theme.brand} style={{ marginRight: 10 }} />}
            <Text style={[styles.rowTitle, { color: theme.text }]}>{t.appearance}</Text>
          </View>
          <Text style={[styles.rowValue, { color: theme.textSecondary }]}>
            {isDark ? 'Dark Theme' : 'Light Off-White'}
          </Text>
        </TouchableOpacity>
      </GroupedCard>

      <View style={{ marginTop: AppSpacing.lg }}>
        <FleetButton
          label={t.btnSignOut}
          variant="destructive"
          icon={<LogOut size={18} color="#FFFFFF" />}
          onPress={handleSignOut}
          theme={theme}
        />
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  content: { padding: AppSpacing.lg, paddingBottom: AppSpacing.xxl },
  headerBox: { alignItems: 'center', padding: AppSpacing.xl },
  avatarBox: { width: 72, height: 72, borderRadius: 36, alignItems: 'center', justifyContent: 'center', marginBottom: 12 },
  title: { fontSize: 20, fontWeight: '800', textAlign: 'center' },
  sub: { fontSize: 14, marginTop: 4, textAlign: 'center' },
  formPad: { padding: AppSpacing.lg },
  label: { fontSize: 12, fontWeight: '700', textTransform: 'uppercase', marginBottom: 6 },
  inputRow: {
    flexDirection: 'row',
    alignItems: 'center',
    height: 50,
    borderRadius: AppRadii.md,
    borderWidth: 1,
    paddingHorizontal: AppSpacing.md,
  },
  input: { flex: 1, fontSize: 15, fontWeight: '600' },
  row: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    padding: AppSpacing.lg,
  },
  leftRow: { flexDirection: 'row', alignItems: 'center' },
  rowTitle: { fontSize: 15, fontWeight: '600' },
  rowValue: { fontSize: 14 },
  divider: { height: StyleSheet.hairlineWidth, marginHorizontal: AppSpacing.lg },
});
