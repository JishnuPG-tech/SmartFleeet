import React from 'react';
import { TouchableOpacity, Text, StyleSheet, ActivityIndicator, ViewStyle } from 'react-native';
import { ThemeColors, AppRadii, AppSpacing } from '../design/tokens';

interface FleetButtonProps {
  label: string;
  onPress: () => void;
  variant?: 'primary' | 'secondary' | 'tonal' | 'destructive' | 'sos';
  icon?: React.ReactNode;
  isLoading?: boolean;
  disabled?: boolean;
  theme: ThemeColors;
  style?: ViewStyle;
}

export const FleetButton: React.FC<FleetButtonProps> = ({
  label,
  onPress,
  variant = 'primary',
  icon,
  isLoading = false,
  disabled = false,
  theme,
  style,
}) => {
  let bg = theme.brand;
  let text = '#FFFFFF';
  let border = theme.brand;

  if (variant === 'secondary') {
    bg = theme.surfaceHighlight;
    text = theme.text;
    border = theme.divider;
  } else if (variant === 'tonal') {
    bg = theme.brandLight;
    text = theme.brand;
    border = 'transparent';
  } else if (variant === 'destructive') {
    bg = theme.destructive;
    text = '#FFFFFF';
    border = theme.destructive;
  } else if (variant === 'sos') {
    bg = theme.sos;
    text = '#FFFFFF';
    border = theme.sos;
  }

  return (
    <TouchableOpacity
      activeOpacity={0.75}
      onPress={onPress}
      disabled={isLoading || disabled}
      style={[
        styles.button,
        {
          backgroundColor: bg,
          borderColor: border,
          minHeight: AppSpacing.minTouchTarget,
          opacity: disabled ? 0.5 : 1,
        },
        style,
      ]}
    >
      {isLoading ? (
        <ActivityIndicator color={text} />
      ) : (
        <>
          {icon}
          <Text
            style={[
              styles.label,
              {
                color: text,
                marginLeft: icon ? AppSpacing.sm : 0,
              },
            ]}
          >
            {label}
          </Text>
        </>
      )}
    </TouchableOpacity>
  );
};

const styles = StyleSheet.create({
  button: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    borderRadius: AppRadii.lg,
    paddingHorizontal: AppSpacing.xl,
    marginVertical: AppSpacing.xs,
    borderWidth: 1,
  },
  label: {
    fontSize: 16,
    fontWeight: '700',
    letterSpacing: 0.3,
  },
});
