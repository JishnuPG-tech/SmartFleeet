import React, { useEffect } from 'react';
import { View, Text, StyleSheet } from 'react-native';
import { useRouter } from 'expo-router';
import { Truck, ShieldCheck } from 'lucide-react-native';
import { useApp } from './_layout';
import { FleetButton } from '../src/components/FleetButton';
import { AppSpacing, AppRadii } from '../src/design/tokens';
import { useAppStore } from '../src/services/store';

export default function SplashScreen() {
  const router = useRouter();
  const { theme, t } = useApp();
  const hasSeenOnboarding = useAppStore((state) => state.hasSeenOnboarding);
  const currentUser = useAppStore((state) => state.currentUser);

  const handleProceed = () => {
    if (!hasSeenOnboarding) {
      router.replace('/onboarding');
    } else if (currentUser) {
      if (currentUser.role === 'admin') {
        router.replace('/(admin)');
      } else if (currentUser.status === 'pending') {
        router.replace('/waiting');
      } else {
        router.replace('/(driver)');
      }
    } else {
      router.replace('/login');
    }
  };

  useEffect(() => {
    const timer = setTimeout(() => {
      handleProceed();
    }, 2400);
    return () => clearTimeout(timer);
  }, [hasSeenOnboarding, currentUser]);

  return (
    <View style={[styles.container, { backgroundColor: theme.bg }]}>
      <View style={styles.content}>
        <View style={[styles.logoBadge, { backgroundColor: theme.brandLight }]}>
          <Truck size={48} color={theme.brand} />
        </View>

        <Text style={[styles.title, { color: theme.text }]}>VAHAN</Text>
        <Text style={[styles.malayalamTitle, { color: theme.brand }]}>വാഹൻ</Text>
        <Text style={[styles.tagline, { color: theme.textSecondary }]}>{t.tagline}</Text>

        <View style={[styles.badge, { backgroundColor: theme.surfaceHighlight, borderColor: theme.border }]}>
          <ShieldCheck size={14} color={theme.brand} style={{ marginRight: 6 }} />
          <Text style={[styles.badgeText, { color: theme.textSecondary }]}>{t.versionBadge}</Text>
        </View>
      </View>

      <View style={styles.footer}>
        <FleetButton
          label="Enter App ➔"
          onPress={handleProceed}
          theme={theme}
        />
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    justifyContent: 'space-between',
    padding: AppSpacing.xl,
  },
  content: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
  },
  logoBadge: {
    width: 96,
    height: 96,
    borderRadius: AppRadii.xl,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: AppSpacing.lg,
  },
  title: {
    fontSize: 34,
    fontWeight: '900',
    letterSpacing: 2,
  },
  malayalamTitle: {
    fontSize: 22,
    fontWeight: '700',
    marginTop: 2,
  },
  tagline: {
    fontSize: 15,
    marginTop: 8,
    textAlign: 'center',
  },
  badge: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: AppSpacing.md,
    paddingVertical: AppSpacing.xs + 2,
    borderRadius: AppRadii.pill,
    borderWidth: 1,
    marginTop: AppSpacing.xl,
  },
  badgeText: {
    fontSize: 12,
    fontWeight: '600',
  },
  footer: {
    width: '100%',
    paddingBottom: AppSpacing.lg,
  },
});
