// Vahan / SmartFleet Design Tokens (PRD Section 7 Compliant)
export type ThemeMode = 'light' | 'dark' | 'system';

export interface ThemeColors {
  bg: string;
  surface: string;
  surfaceElevated: string;
  surfaceHighlight: string;
  text: string;
  textSecondary: string;
  textTertiary: string;
  brand: string;
  brandLight: string;
  accent: string;
  divider: string;
  border: string;
  destructive: string;
  statusWaiting: string;
  statusRunning: string;
  statusSuccess: string;
  statusProblem: string;
  sos: string;
}

export const LightTheme: ThemeColors = {
  bg: '#F4F1EB',
  surface: '#FAF9F6',
  surfaceElevated: '#FFFFFF',
  surfaceHighlight: '#EFECE5',
  text: '#242522',
  textSecondary: '#777971',
  textTertiary: '#A2A49D',
  brand: '#477A72',
  brandLight: '#DCE9E5',
  accent: '#477A72',
  divider: '#E8E5DE',
  border: 'rgba(0, 0, 0, 0.08)',
  destructive: '#B85E50',
  statusWaiting: '#8A5E17',
  statusRunning: '#2563EB',
  statusSuccess: '#35744A',
  statusProblem: '#B85E50',
  sos: '#B85E50',
};

export const DarkTheme: ThemeColors = {
  bg: '#141412',
  surface: '#1F1E1B',
  surfaceElevated: '#282723',
  surfaceHighlight: '#2C2B27',
  text: '#F5F2EB',
  textSecondary: '#9E9C94',
  textTertiary: '#73716A',
  brand: '#5A948B',
  brandLight: '#223531',
  accent: '#5A948B',
  divider: '#2E2C28',
  border: 'rgba(255, 255, 255, 0.08)',
  destructive: '#D07668',
  statusWaiting: '#FBBF24',
  statusRunning: '#60A5FA',
  statusSuccess: '#4ADE80',
  statusProblem: '#F87171',
  sos: '#EF4444',
};

export const AppSpacing = {
  xs: 4,
  sm: 8,
  md: 12,
  lg: 16,
  xl: 24,
  xxl: 32,
  hero: 40,
  minTouchTarget: 56,
};

export const AppRadii = {
  sm: 8,
  md: 12,
  lg: 16,
  xl: 20,
  pill: 9999,
};
