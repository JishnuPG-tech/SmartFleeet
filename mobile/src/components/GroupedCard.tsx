import React from 'react';
import { View, Text, StyleSheet, ViewStyle } from 'react-native';
import { ThemeColors, AppRadii, AppSpacing } from '../design/tokens';

interface GroupedCardProps {
  title?: string;
  subtitle?: string;
  children: React.ReactNode;
  theme: ThemeColors;
  style?: ViewStyle;
}

export const GroupedCard: React.FC<GroupedCardProps> = ({
  title,
  subtitle,
  children,
  theme,
  style,
}) => {
  return (
    <View style={[styles.wrapper, style]}>
      {title && (
        <View style={styles.header}>
          <Text style={[styles.title, { color: theme.textSecondary }]}>{title}</Text>
          {subtitle && <Text style={[styles.subtitle, { color: theme.textTertiary }]}>{subtitle}</Text>}
        </View>
      )}
      <View
        style={[
          styles.container,
          {
            backgroundColor: theme.surface,
            borderColor: theme.border,
          },
        ]}
      >
        {children}
      </View>
    </View>
  );
};

const styles = StyleSheet.create({
  wrapper: {
    marginVertical: AppSpacing.sm,
  },
  header: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: AppSpacing.md,
    marginBottom: AppSpacing.xs,
  },
  title: {
    fontSize: 12,
    fontWeight: '700',
    textTransform: 'uppercase',
    letterSpacing: 0.8,
  },
  subtitle: {
    fontSize: 12,
  },
  container: {
    borderRadius: AppRadii.xl,
    borderWidth: 1,
    overflow: 'hidden',
  },
});
