import React from 'react';
import { View, Text, StyleSheet } from 'react-native';
import { ThemeColors, AppSpacing } from '../design/tokens';

interface MetricTileProps {
  label: string;
  value: string;
  unit?: string;
  theme: ThemeColors;
}

export const MetricTile: React.FC<MetricTileProps> = ({ label, value, unit, theme }) => {
  return (
    <View style={styles.tile}>
      <Text style={[styles.label, { color: theme.textSecondary }]}>{label}</Text>
      <View style={styles.valueRow}>
        <Text style={[styles.value, { color: theme.text }]}>{value}</Text>
        {unit && <Text style={[styles.unit, { color: theme.textTertiary }]}>{unit}</Text>}
      </View>
    </View>
  );
};

const styles = StyleSheet.create({
  tile: {
    flex: 1,
    alignItems: 'center',
    paddingVertical: AppSpacing.sm,
  },
  label: {
    fontSize: 11,
    fontWeight: '600',
    textTransform: 'uppercase',
    letterSpacing: 0.5,
    marginBottom: 4,
  },
  valueRow: {
    flexDirection: 'row',
    alignItems: 'baseline',
  },
  value: {
    fontSize: 20,
    fontWeight: '800',
  },
  unit: {
    fontSize: 12,
    fontWeight: '600',
    marginLeft: 4,
  },
});
