import React from 'react';
import { ScrollView, View, Text, StyleSheet } from 'react-native';
import { useApp } from '../_layout';
import { GroupedCard } from '../../src/components/GroupedCard';
import { MetricTile } from '../../src/components/MetricTile';
import { StatusChip } from '../../src/components/StatusChip';
import { AppSpacing } from '../../src/design/tokens';
import { useAppStore } from '../../src/services/store';

export default function DriverEarningsScreen() {
  const { theme } = useApp();
  const shipments = useAppStore((state) => state.shipments);

  return (
    <ScrollView style={[styles.container, { backgroundColor: theme.bg }]} contentContainerStyle={styles.content}>
      <GroupedCard theme={theme}>
        <View style={styles.balanceHeader}>
          <Text style={[styles.balanceLabel, { color: theme.textSecondary }]}>TOTAL MONTHLY BATA</Text>
          <Text style={[styles.balanceAmount, { color: theme.brand }]}>₹ 34,500</Text>
        </View>
        <View style={styles.metricRow}>
          <MetricTile label="Trips" value="23" theme={theme} />
          <MetricTile label="Highway Km" value="4,210" theme={theme} />
          <MetricTile label="Pending" value="₹ 1,500" theme={theme} />
        </View>
      </GroupedCard>

      <GroupedCard title="Trip Allowance History" theme={theme}>
        {shipments.map((trip) => (
          <View key={trip.id} style={styles.ledgerRow}>
            <View style={{ flex: 1 }}>
              <Text style={[styles.tripTitle, { color: theme.text }]}>{trip.code}</Text>
              <Text style={[styles.corridor, { color: theme.textSecondary }]}>
                {trip.from} ➔ {trip.to}
              </Text>
            </View>
            <View style={styles.rightLedger}>
              <Text style={[styles.bataAmount, { color: theme.text }]}>₹ {trip.bata}</Text>
              <StatusChip
                status={trip.status === 'delivered' ? 'delivered' : 'waiting'}
                label={trip.status === 'delivered' ? 'Settled' : 'Pending'}
                theme={theme}
              />
            </View>
          </View>
        ))}
      </GroupedCard>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  content: { padding: AppSpacing.lg },
  balanceHeader: { padding: AppSpacing.lg, alignItems: 'center' },
  balanceLabel: { fontSize: 12, fontWeight: '700', letterSpacing: 0.8 },
  balanceAmount: { fontSize: 36, fontWeight: '900', marginVertical: 4 },
  metricRow: { flexDirection: 'row', paddingHorizontal: AppSpacing.md, paddingBottom: AppSpacing.md },
  ledgerRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    padding: AppSpacing.lg,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: 'rgba(0,0,0,0.06)',
  },
  tripTitle: { fontSize: 15, fontWeight: '700' },
  corridor: { fontSize: 13, marginTop: 2 },
  rightLedger: { alignItems: 'flex-end' },
  bataAmount: { fontSize: 16, fontWeight: '700', marginBottom: 4 },
});
