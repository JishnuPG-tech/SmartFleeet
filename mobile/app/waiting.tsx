import React from 'react';
import { View, Text, StyleSheet, SafeAreaView, Linking, Alert } from 'react-native';
import { useRouter } from 'expo-router';
import { Clock, Phone, RefreshCw, LogOut } from 'lucide-react-native';
import { useApp } from './_layout';
import { FleetButton } from '../src/components/FleetButton';
import { GroupedCard } from '../src/components/GroupedCard';
import { AppSpacing, AppRadii } from '../src/design/tokens';
import { useAppStore } from '../src/services/store';

export default function WaitingApprovalScreen() {
  const router = useRouter();
  const { theme, t } = useApp();
  const currentUser = useAppStore((state) => state.currentUser);
  const users = useAppStore((state) => state.users);
  const logout = useAppStore((state) => state.logout);

  const handleRefresh = () => {
    if (!currentUser) {
      router.replace('/login');
      return;
    }
    const fresh = users.find((u) => u.id === currentUser.id);
    if (fresh && fresh.status === 'available') {
      Alert.alert('Approved!', 'Your driver account has been approved by dispatch. Welcome aboard!', [
        { text: 'Enter Cockpit', onPress: () => router.replace('/(driver)') }
      ]);
    } else {
      Alert.alert('Still Pending', 'Your profile is awaiting admin verification. Please check back in a few minutes.');
    }
  };

  const handleCall = () => {
    Linking.openURL('tel:+919446000001');
  };

  const handleSignOut = () => {
    logout();
    router.replace('/login');
  };

  return (
    <SafeAreaView style={[styles.container, { backgroundColor: theme.bg }]}>
      <View style={styles.content}>
        <View style={[styles.iconBox, { backgroundColor: '#FEF3C7' }]}>
          <Clock size={48} color={theme.statusWaiting} />
        </View>

        <Text style={[styles.title, { color: theme.text }]}>{t.waitingTitle}</Text>
        <Text style={[styles.desc, { color: theme.textSecondary }]}>{t.waitingDesc}</Text>

        <GroupedCard theme={theme} style={{ width: '100%', marginTop: AppSpacing.xl }}>
          <View style={styles.cardPad}>
            <Text style={[styles.metaLabel, { color: theme.textTertiary }]}>Registered Vehicle</Text>
            <Text style={[styles.metaValue, { color: theme.text }]}>{currentUser?.vehicle || 'KL 11 GH 3342'}</Text>

            <Text style={[styles.metaLabel, { color: theme.textTertiary, marginTop: AppSpacing.md }]}>Driver Name</Text>
            <Text style={[styles.metaValue, { color: theme.text }]}>{currentUser?.name || 'Abdul Salam'}</Text>
          </View>
        </GroupedCard>

        <View style={styles.actionGroup}>
          <FleetButton
            label={t.btnCheckStatus}
            icon={<RefreshCw size={18} color="#FFFFFF" />}
            onPress={handleRefresh}
            theme={theme}
          />
          <FleetButton
            label={t.btnCallAdmin}
            variant="secondary"
            icon={<Phone size={18} color={theme.text} />}
            onPress={handleCall}
            theme={theme}
            style={{ marginTop: AppSpacing.sm }}
          />
          <FleetButton
            label={t.btnSignOut}
            variant="destructive"
            icon={<LogOut size={18} color="#FFFFFF" />}
            onPress={handleSignOut}
            theme={theme}
            style={{ marginTop: AppSpacing.sm }}
          />
        </View>
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  content: {
    flex: 1,
    padding: AppSpacing.xl,
    alignItems: 'center',
    justifyContent: 'center',
  },
  iconBox: {
    width: 90,
    height: 90,
    borderRadius: AppRadii.xl,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: AppSpacing.lg,
  },
  title: { fontSize: 26, fontWeight: '800', textAlign: 'center' },
  desc: { fontSize: 15, textAlign: 'center', marginTop: 8, lineHeight: 22 },
  cardPad: { padding: AppSpacing.lg },
  metaLabel: { fontSize: 12, fontWeight: '700', textTransform: 'uppercase' },
  metaValue: { fontSize: 18, fontWeight: '700', marginTop: 2 },
  actionGroup: { width: '100%', marginTop: AppSpacing.xl },
});
