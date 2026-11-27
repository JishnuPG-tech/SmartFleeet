import React, { useEffect } from 'react';
import { Stack } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import * as SplashScreen from 'expo-splash-screen';
import { LightTheme, DarkTheme } from '../src/design/tokens';
import { translations } from '../src/i18n/translations';
import { useAppStore } from '../src/services/store';
import { AppContext, useApp } from '../src/context/AppContext';

export { useApp, AppContext };

SplashScreen.preventAutoHideAsync().catch(() => {});

export default function RootLayout() {
  const language = useAppStore((state) => state.language);
  const themeMode = useAppStore((state) => state.themeMode);
  const largeText = useAppStore((state) => state.largeText);

  const isDark = themeMode === 'dark';
  const theme = isDark ? DarkTheme : LightTheme;
  const t = translations[language] || translations.en;

  useEffect(() => {
    const timer = setTimeout(() => {
      SplashScreen.hideAsync().catch(() => {});
    }, 150);
    return () => clearTimeout(timer);
  }, []);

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
