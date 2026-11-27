import React from 'react';
import { TouchableOpacity, View, Text, StyleSheet } from 'react-native';
import { ChevronRight } from 'lucide-react-native';
import { ThemeColors, AppSpacing } from '../design/tokens';

interface SettingsRowProps {
  icon: React.ReactNode;
  title: string;
  subtitle?: string;
  value?: string;
  onPress?: () => void;
  isDestructive?: boolean;
  showDivider?: boolean;
  theme: ThemeColors;
}

export const SettingsRow: React.FC<SettingsRowProps> = ({
  icon,
  title,
  subtitle,
  value,
  onPress,
  isDestructive = false,
  showDivider = true,
  theme,
}) => {
  return (
    <>
      <TouchableOpacity
        activeOpacity={0.7}
        onPress={onPress}
        disabled={!onPress}
        style={[styles.row, { minHeight: AppSpacing.minTouchTarget }]}
      >
        <View style={[styles.iconBox, { backgroundColor: isDestructive ? theme.sos + '15' : theme.brandLight }]}>
          {icon}
        </View>

        <View style={styles.textContainer}>
          <Text style={[styles.title, { color: isDestructive ? theme.sos : theme.text }]}>
            {title}
          </Text>
          {subtitle && (
            <Text style={[styles.subtitle, { color: theme.textSecondary }]}>
              {subtitle}
            </Text>
          )}
        </View>

        {value && (
          <Text style={[styles.value, { color: theme.textSecondary }]}>
            {value}
          </Text>
        )}

        {onPress && (
          <ChevronRight size={18} color={theme.textTertiary} style={styles.chevron} />
        )}
      </TouchableOpacity>
      {showDivider && <View style={[styles.divider, { backgroundColor: theme.divider }]} />}
    </>
  );
};

const styles = StyleSheet.create({
  row: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: AppSpacing.lg,
    paddingVertical: AppSpacing.md,
  },
  iconBox: {
    width: 36,
    height: 36,
    borderRadius: 8,
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: AppSpacing.md,
  },
  textContainer: {
    flex: 1,
  },
  title: {
    fontSize: 15,
    fontWeight: '500',
  },
  subtitle: {
    fontSize: 12,
    marginTop: 2,
  },
  value: {
    fontSize: 14,
    marginRight: AppSpacing.xs,
  },
  chevron: {
    marginLeft: 4,
  },
  divider: {
    height: StyleSheet.hairlineWidth,
    marginLeft: 64,
  },
});
