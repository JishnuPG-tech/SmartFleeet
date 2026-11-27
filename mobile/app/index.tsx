import React from 'react';
import { View, Text, StyleSheet, SafeAreaView, TouchableOpacity, ScrollView } from 'react-native';
import { useRouter } from 'expo-router';
import { Truck, ShieldCheck, Globe, Moon, Sun, ArrowRight, UserCheck } from 'lucide-react-native';
import { useApp } from './_layout';
import { FleetButton } from '../src/components/FleetButton';
import { GroupedCard } from '../src/components/GroupedCard';
import { AppSpacing, AppRadii } from '../src/design/tokens';
import { useAppStore } from '../src/services/store';

export default function GatewayScreen() {
  const router = useRouter();
  const { theme, t, isDark } = useApp();
  const language = useAppStore((state) => state.language);
  const setLanguage = useAppStore((state) => state.setLanguage);
  const setThemeMode = useAppStore((state) => state.setThemeMode);
  const login = useAppStore((state) => state.login);

  const toggleLanguage = () => {
    setLanguage(language === 'en' ? 'ml' : 'en');
  };

  const toggleTheme = () => {
    setThemeMode(isDark ? 'light' : 'dark');
  };

  const quickDemoLogin = (phone: string, pin: string, role: string, isPending: boolean = false) => {
    login(phone, pin);
    if (isPending) {
      router.replace('/waiting');
    } else if (role === 'admin') {
      router.replace('/(admin)');
    } else {
      router.replace('/(driver)');
    }
  };

  return (
    <SafeAreaView style={[styles.container, { backgroundColor: theme.bg }]}>
      <View style={styles.topBar}>
        <TouchableOpacity
          onPress={toggleLanguage}
          style={[styles.chip, { backgroundColor: theme.surfaceHighlight, borderColor: theme.border }]}
        >
          <Globe size={16} color={theme.brand} style={{ marginRight: 6 }} />
          <Text style={[styles.chipText, { color: theme.text }]}>
            {language === 'en' ? 'മലയാളം' : 'English'}
          </Text>
        </TouchableOpacity>

        <TouchableOpacity
          onPress={toggleTheme}
          style={[styles.chip, { backgroundColor: theme.surfaceHighlight, borderColor: theme.border }]}
        >
          {isDark ? <Sun size={16} color={theme.brand} /> : <Moon size={16} color={theme.brand} />}
        </TouchableOpacity>
      </View>

      <ScrollView contentContainerStyle={styles.content}>
        <View style={[styles.logoBadge, { backgroundColor: theme.brandLight }]}>
          <Truck size={42} color={theme.brand} />
        </View>

        <Text style={[styles.brandTitle, { color: theme.text }]}>VAHAN</Text>
        <Text style={[styles.brandSubtitle, { color: theme.textSecondary }]}>{t.tagline}</Text>

        <Text style={[styles.sectionTitle, { color: theme.textSecondary }]}>{t.roleSelectTitle}</Text>

        {/* Driver Cockpit Role Card */}
        <TouchableOpacity
          activeOpacity={0.8}
          onPress={() => quickDemoLogin('9847012345', '1234', 'driver')}
          style={[styles.roleCard, { backgroundColor: theme.surface, borderColor: theme.border }]}
        >
          <View style={[styles.roleIconBox, { backgroundColor: theme.brandLight }]}>
            <Truck size={24} color={theme.brand} />
          </View>
          <View style={{ flex: 1 }}>
            <Text style={[styles.roleName, { color: theme.text }]}>{t.roleDriver}</Text>
            <Text style={[styles.roleDesc, { color: theme.textSecondary }]}>{t.roleDriverSub}</Text>
          </View>
          <ArrowRight size={20} color={theme.brand} />
        </TouchableOpacity>

        {/* Fleet Owner Role Card */}
        <TouchableOpacity
          activeOpacity={0.8}
          onPress={() => quickDemoLogin('9446000001', '1234', 'admin')}
          style={[styles.roleCard, { backgroundColor: theme.surface, borderColor: theme.border }]}
        >
          <View style={[styles.roleIconBox, { backgroundColor: '#DBEAFE' }]}>
            <ShieldCheck size={24} color="#2563EB" />
          </View>
          <View style={{ flex: 1 }}>
            <Text style={[styles.roleName, { color: theme.text }]}>{t.roleAdmin}</Text>
            <Text style={[styles.roleDesc, { color: theme.textSecondary }]}>{t.roleAdminSub}</Text>
          </View>
          <ArrowRight size={20} color="#2563EB" />
        </TouchableOpacity>

        {/* Quick Demo Switcher */}
        <GroupedCard title={t.demoAccounts} theme={theme} style={{ marginTop: AppSpacing.lg }}>
          <TouchableOpacity
            onPress={() => quickDemoLogin('9847012345', '1234', 'driver')}
            style={styles.demoRow}
          >
            <UserCheck size={18} color={theme.brand} style={{ marginRight: 10 }} />
            <Text style={[styles.demoText, { color: theme.text }]}>{t.demoDriver}</Text>
          </TouchableOpacity>
          <View style={[styles.divider, { backgroundColor: theme.divider }]} />
          <TouchableOpacity
            onPress={() => quickDemoLogin('9744045678', '1234', 'driver', true)}
            style={styles.demoRow}
          >
            <UserCheck size={18} color={theme.statusWaiting} style={{ marginRight: 10 }} />
            <Text style={[styles.demoText, { color: theme.text }]}>{t.demoPending}</Text>
          </TouchableOpacity>
          <View style={[styles.divider, { backgroundColor: theme.divider }]} />
          <TouchableOpacity
            onPress={() => quickDemoLogin('9446000001', '1234', 'admin')}
            style={styles.demoRow}
          >
            <ShieldCheck size={18} color="#2563EB" style={{ marginRight: 10 }} />
            <Text style={[styles.demoText, { color: theme.text }]}>{t.demoAdmin}</Text>
          </TouchableOpacity>
        </GroupedCard>

        <View style={{ marginTop: AppSpacing.lg }}>
          <FleetButton
            label={t.btnLogin + " / " + t.btnRegisterDriver}
            variant="secondary"
            onPress={() => router.push('/login')}
            theme={theme}
          />
        </View>
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
  },
  topBar: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingHorizontal: AppSpacing.xl,
    paddingTop: AppSpacing.md,
  },
  chip: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: AppSpacing.md,
    paddingVertical: AppSpacing.xs + 2,
    borderRadius: AppRadii.pill,
    borderWidth: 1,
  },
  chipText: {
    fontSize: 13,
    fontWeight: '700',
  },
  content: {
    paddingHorizontal: AppSpacing.xl,
    paddingBottom: AppSpacing.xxl,
    alignItems: 'center',
  },
  logoBadge: {
    width: 80,
    height: 80,
    borderRadius: AppRadii.xl,
    alignItems: 'center',
    justifyContent: 'center',
    marginTop: AppSpacing.lg,
    marginBottom: AppSpacing.md,
  },
  brandTitle: {
    fontSize: 30,
    fontWeight: '900',
    letterSpacing: 1.5,
  },
  brandSubtitle: {
    fontSize: 14,
    marginBottom: AppSpacing.xl,
  },
  sectionTitle: {
    fontSize: 12,
    fontWeight: '700',
    textTransform: 'uppercase',
    letterSpacing: 0.8,
    alignSelf: 'flex-start',
    marginBottom: AppSpacing.sm,
  },
  roleCard: {
    width: '100%',
    flexDirection: 'row',
    alignItems: 'center',
    padding: AppSpacing.lg,
    borderRadius: AppRadii.xl,
    borderWidth: 1,
    marginBottom: AppSpacing.md,
  },
  roleIconBox: {
    width: 48,
    height: 48,
    borderRadius: 14,
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: AppSpacing.md,
  },
  roleName: {
    fontSize: 17,
    fontWeight: '700',
  },
  roleDesc: {
    fontSize: 13,
    marginTop: 2,
  },
  demoRow: {
    flexDirection: 'row',
    alignItems: 'center',
    padding: AppSpacing.lg,
  },
  demoText: {
    fontSize: 15,
    fontWeight: '600',
  },
  divider: {
    height: StyleSheet.hairlineWidth,
    marginHorizontal: AppSpacing.lg,
  },
});
