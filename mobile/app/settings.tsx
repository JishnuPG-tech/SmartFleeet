import React from 'react';
import { ScrollView, StyleSheet, Alert, Switch, View, Text, TouchableOpacity } from 'react-native';
import { useRouter } from 'expo-router';
import { Globe, Moon, Sun, Phone, Info, LogOut, Type, WifiOff } from 'lucide-react-native';
import { useApp } from './_layout';
import { GroupedCard } from '../src/components/GroupedCard';
import { AppSpacing } from '../src/design/tokens';
import { useAppStore } from '../src/services/store';

export default function SettingsScreen() {
  const router = useRouter();
  const { theme, t, isDark, largeText } = useApp();
  const language = useAppStore((state) => state.language);
  const setLanguage = useAppStore((state) => state.setLanguage);
  const setThemeMode = useAppStore((state) => state.setThemeMode);
  const setLargeText = useAppStore((state) => state.setLargeText);
  const offline = useAppStore((state) => state.offline);
  const setOffline = useAppStore((state) => state.setOffline);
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
      <GroupedCard title={t.preferencesHeader} theme={theme}>
        <TouchableOpacity
          onPress={() => setLanguage(language === 'en' ? 'ml' : 'en')}
          style={styles.row}
        >
          <View style={styles.leftRow}>
            <Globe size={20} color={theme.brand} style={{ marginRight: 12 }} />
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
            {isDark ? (
              <Sun size={20} color={theme.brand} style={{ marginRight: 12 }} />
            ) : (
              <Moon size={20} color={theme.brand} style={{ marginRight: 12 }} />
            )}
            <Text style={[styles.rowTitle, { color: theme.text }]}>{t.appearance}</Text>
          </View>
          <Text style={[styles.rowValue, { color: theme.textSecondary }]}>
            {isDark ? 'Dark Theme' : 'Light Off-White'}
          </Text>
        </TouchableOpacity>

        <View style={[styles.divider, { backgroundColor: theme.divider }]} />

        <View style={styles.row}>
          <View style={styles.leftRow}>
            <Type size={20} color={theme.brand} style={{ marginRight: 12 }} />
            <Text style={[styles.rowTitle, { color: theme.text }]}>{t.largeTextToggle}</Text>
          </View>
          <Switch
            value={largeText}
            onValueChange={setLargeText}
            thumbColor={theme.brand}
            trackColor={{ false: theme.border, true: theme.brandLight }}
          />
        </View>

        <View style={[styles.divider, { backgroundColor: theme.divider }]} />

        <View style={styles.row}>
          <View style={styles.leftRow}>
            <WifiOff size={20} color={theme.destructive} style={{ marginRight: 12 }} />
            <Text style={[styles.rowTitle, { color: theme.text }]}>{t.offlineToggle}</Text>
          </View>
          <Switch
            value={offline}
            onValueChange={setOffline}
            thumbColor={theme.destructive}
            trackColor={{ false: theme.border, true: '#FEE2E2' }}
          />
        </View>
      </GroupedCard>

      <GroupedCard title="Support & System" theme={theme}>
        <View style={styles.row}>
          <View style={styles.leftRow}>
            <Phone size={20} color={theme.brand} style={{ marginRight: 12 }} />
            <Text style={[styles.rowTitle, { color: theme.text }]}>Office Hotline</Text>
          </View>
          <Text style={[styles.rowValue, { color: theme.textSecondary }]}>+91 94460 00001</Text>
        </View>

        <View style={[styles.divider, { backgroundColor: theme.divider }]} />

        <View style={styles.row}>
          <View style={styles.leftRow}>
            <Info size={20} color={theme.brand} style={{ marginRight: 12 }} />
            <Text style={[styles.rowTitle, { color: theme.text }]}>Version</Text>
          </View>
          <Text style={[styles.rowValue, { color: theme.textSecondary }]}>v2.6 Enterprise (Build 108)</Text>
        </View>
      </GroupedCard>

      <GroupedCard title="Session" theme={theme}>
        <TouchableOpacity onPress={handleSignOut} style={styles.row}>
          <View style={styles.leftRow}>
            <LogOut size={20} color={theme.destructive} style={{ marginRight: 12 }} />
            <Text style={[styles.rowTitle, { color: theme.destructive, fontWeight: '700' }]}>
              {t.btnSignOut}
            </Text>
          </View>
        </TouchableOpacity>
      </GroupedCard>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  content: { padding: AppSpacing.lg },
  row: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    padding: AppSpacing.lg,
  },
  leftRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  rowTitle: {
    fontSize: 16,
    fontWeight: '600',
  },
  rowValue: {
    fontSize: 14,
  },
  divider: {
    height: StyleSheet.hairlineWidth,
    marginHorizontal: AppSpacing.lg,
  },
});
