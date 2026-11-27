import React from 'react';
import { View, Text, StyleSheet } from 'react-native';
import { Clock, Navigation, CheckCircle, AlertCircle, XCircle } from 'lucide-react-native';
import { ThemeColors, AppRadii, AppSpacing } from '../design/tokens';

interface StatusChipProps {
  status: string;
  label: string;
  theme: ThemeColors;
}

export const StatusChip: React.FC<StatusChipProps> = ({ status, label, theme }) => {
  let bg = theme.surfaceHighlight;
  let text = theme.textSecondary;
  let IconComponent = Clock;

  if (status === 'assigned' || status === 'waiting') {
    bg = theme.brandLight;
    text = theme.brand;
    IconComponent = Clock;
  } else if (status === 'accepted' || status === 'loading') {
    bg = '#FEF3C7';
    text = theme.statusWaiting;
    IconComponent = Clock;
  } else if (status === 'transit' || status === 'arriving' || status === 'running') {
    bg = '#DBEAFE';
    text = theme.statusRunning;
    IconComponent = Navigation;
  } else if (status === 'delivered') {
    bg = '#DCFCE7';
    text = theme.statusSuccess;
    IconComponent = CheckCircle;
  } else if (status === 'problem' || status === 'declined' || status === 'cancelled') {
    bg = '#FEE2E2';
    text = theme.destructive;
    IconComponent = status === 'problem' ? AlertCircle : XCircle;
  }

  return (
    <View style={[styles.chip, { backgroundColor: bg }]}>
      <IconComponent size={12} color={text} style={{ marginRight: 4 }} />
      <Text style={[styles.label, { color: text }]}>{label}</Text>
    </View>
  );
};

const styles = StyleSheet.create({
  chip: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: AppSpacing.sm + 2,
    paddingVertical: AppSpacing.xs,
    borderRadius: AppRadii.pill,
    alignSelf: 'flex-start',
  },
  label: {
    fontSize: 12,
    fontWeight: '700',
  },
});
