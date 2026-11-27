import React, { createContext, useContext } from 'react';
import { LightTheme, ThemeColors } from '../design/tokens';
import { translations } from '../i18n/translations';

export interface AppContextType {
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
