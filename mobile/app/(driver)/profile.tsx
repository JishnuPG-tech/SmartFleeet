import React from 'react';
import { ScrollView, View, Text, StyleSheet, TouchableOpacity, Alert } from 'react-native';
import { useRouter } from 'expo-router';
import { User, Truck, Shield, Globe, Moon, Sun, Type, LogOut, Phone } from 'lucide-react-native';
import { useApp } from '../_layout';
import { GroupedCard } from '../../src/components/GroupedCard';
import { FleetButton } from '../../src/components/FleetButton';
import { AppSpacing } from '../../src/design/tokens';
import { useAppStore } from '../../src/services/store';

export default function DriverProfileScreen() {
  const router = useRouter();
  const { theme, t, isDark, largeText } = useApp();
  const currentUser = useAppStore((state) => state.currentUser);
  const language = useAppStore((state) => state.language);
  const setLanguage = useAppStore((state) => state.setLanguage);
  const setThemeMode = useAppStore((state) => state.setThemeMode);
  const setLargeText = useAppStore((state) => state.setLargeText);
  const logout = useAppStore((state) => state.logout);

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
      <GroupedCard theme={theme}>
        <View style={styles.avatarHeader}>
          <View style={[styles.avatarBox, { backgroundColor: theme.brandLight }]}>
            <User size={40} color={theme.brand} />
          </View>
          <Text style={[styles.driverName, { color: theme.text }]}>
            {currentUser?.name || 'Raju Kurian'}
          </Text>
          <Text style={[styles.driverPhone, { color: theme.textSecondary }]}>
            +91 {currentUser?.phone || '9847012345'}
          </Text>
        </View>
      </GroupedCard>

      <GroupedCard title="Credentials & Vehicle" theme={theme}>
        <View style={styles.row}>
          <View style={styles.leftRow}>
            <Truck size={18} color={theme.brand} style={{ marginRight: 10 }} />
            <Text style={[styles.rowTitle, { color: theme.text }]}>Vehicle Number</Text>
          </View>
          <Text style={[styles.rowValue, { color: theme.textSecondary }]}>
            {currentUser?.vehicle || 'KL 07 AB 1234'}
          </Text>
        </View>

        <View style={[styles.divider, { backgroundColor: theme.divider }]} />

        <View style={styles.row}>
          <View style={styles.leftRow}>
            <Shield size={18} color={theme.brand} style={{ marginRight: 10 }} />
            <Text style={[styles.rowTitle, { color: theme.text }]}>HMV Licence</Text>
          </View>
          <Text style={[styles.rowValue, { color: theme.textSecondary }]}>
            {currentUser?.licence || 'KL0720110045678'}
          </Text>
        </View>
      </GroupedCard>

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

        <View style={[styles.divider, { backgroundColor: theme.divider }]} />

        <TouchableOpacity
          onPress={() => setLargeText(!largeText)}
          style={styles.row}
        >
          <View style={styles.leftRow}>
            <Type size={18} color={theme.brand} style={{ marginRight: 10 }} />
            <Text style={[styles.rowTitle, { color: theme.text }]}>{t.largeTextToggle}</Text>
          </View>
          <Text style={[styles.rowValue, { color: theme.textSecondary }]}>
            {largeText ? 'Enabled' : 'Default'}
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
  content: { padding: AppSpacing.lg },
  avatarHeader: { alignItems: 'center', padding: AppSpacing.xl },
  avatarBox: { width: 72, height: 72, borderRadius: 36, alignItems: 'center', justifyContent: 'center', marginBottom: 12 },
  driverName: { fontSize: 20, fontWeight: '800' },
  driverPhone: { fontSize: 14, marginTop: 4 },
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
