import { useCallback, useEffect, useState, type ReactNode } from 'react';
import { ThemeContext } from '@/shared/theme/themeContextValue';
import type { ThemePreference } from '@/types/api';

const THEME_STORAGE_KEY = 'algoviz.theme';

function resolveThemeValue(pref: ThemePreference): 'LIGHT' | 'DARK' {
  if (pref === 'DARK') {
    return 'DARK';
  }
  if (pref === 'LIGHT') {
    return 'LIGHT';
  }
  if (typeof window !== 'undefined' && typeof window.matchMedia === 'function') {
    return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'DARK' : 'LIGHT';
  }
  return 'LIGHT';
}

export function ThemeProvider({ children }: { children: ReactNode }) {
  const [preference, setPreferenceState] = useState<ThemePreference>(() => {
    const saved =
      typeof localStorage !== 'undefined' ? localStorage.getItem(THEME_STORAGE_KEY) : null;
    if (saved === 'LIGHT' || saved === 'DARK' || saved === 'SYSTEM') {
      return saved;
    }
    return 'SYSTEM';
  });

  const resolvedTheme = resolveThemeValue(preference);

  useEffect(() => {
    document.documentElement.classList.toggle('dark', resolvedTheme === 'DARK');
    localStorage.setItem(THEME_STORAGE_KEY, preference);
  }, [preference, resolvedTheme]);

  const setPreference = useCallback((pref: ThemePreference) => {
    setPreferenceState(pref);
  }, []);

  const toggleTheme = useCallback(() => {
    setPreferenceState((prev) => (resolveThemeValue(prev) === 'DARK' ? 'LIGHT' : 'DARK'));
  }, []);

  return (
    <ThemeContext.Provider value={{ preference, resolvedTheme, setPreference, toggleTheme }}>
      {children}
    </ThemeContext.Provider>
  );
}
