import { createContext, useContext } from 'react';
import type { ThemePreference } from '@/types/api';

export interface ThemeContextValue {
  preference: ThemePreference;
  resolvedTheme: 'LIGHT' | 'DARK';
  setPreference: (pref: ThemePreference) => void;
  toggleTheme: () => void;
}

export const ThemeContext = createContext<ThemeContextValue | null>(null);

export function useTheme(): ThemeContextValue {
  const ctx = useContext(ThemeContext);
  if (!ctx) {
    throw new Error('useTheme must be used within ThemeProvider');
  }
  return ctx;
}
