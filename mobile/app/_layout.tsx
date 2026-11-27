import React, { createContext, useContext } from 'react';
import { Stack } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { LightTheme, DarkTheme, ThemeColors } from '../src/design/tokens';
import { translations } from '../src/i18n/translations';
import { useAppStore } from '../src/services/store';

interface AppContextType {
  theme: ThemeColors;
  isDark: boolean;
  t: typeof translations.en;
  largeText: boolean;
}

export const AppContext = createContext<AppContextType>({
  theme: LightTheme,
  isDark: false,
  t: translations.en,
  largeText: false,
});

export const useApp = () => useContext(AppContext);

export default function RootLayout() {
  const language = useAppStore((state) => state.language);
  const themeMode = useAppStore((state) => state.themeMode);
  const largeText = useAppStore((state) => state.largeText);

  const isDark = themeMode === 'dark';
  const theme = isDark ? DarkTheme : LightTheme;
  const t = translations[language] || translations.en;

  return (
    <SafeAreaProvider>
      <AppContext.Provider value={{ theme, isDark, t, largeText }}>
        <StatusBar style={isDark ? 'light' : 'dark'} />
        <Stack
          screenOptions={{
            headerStyle: { backgroundColor: theme.surface },
            headerTintColor: theme.text,
            headerTitleStyle: { fontWeight: '700' },
            contentStyle: { backgroundColor: theme.bg },
          }}
        >
          <Stack.Screen name="index" options={{ headerShown: false }} />
          <Stack.Screen name="splash" options={{ headerShown: false }} />
          <Stack.Screen name="onboarding" options={{ headerShown: false }} />
          <Stack.Screen name="login" options={{ headerShown: false }} />
          <Stack.Screen name="register" options={{ headerShown: false }} />
          <Stack.Screen name="waiting" options={{ headerShown: false }} />
          <Stack.Screen name="(driver)" options={{ headerShown: false }} />
          <Stack.Screen name="(admin)" options={{ headerShown: false }} />
          <Stack.Screen
            name="settings"
            options={{
              title: t.tabSettings,
              presentation: 'modal',
              headerBackTitle: 'Back',
            }}
          />
        </Stack>
      </AppContext.Provider>
    </SafeAreaProvider>
  );
}
