import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from 'react';
import { CoreEngine, type KeyboardSettings } from './core';

type SettingsContextValue = {
  settings: KeyboardSettings;
  updateSetting: <K extends keyof KeyboardSettings>(key: K, value: KeyboardSettings[K]) => void;
  reloadSettings: () => void;
};

const fallback: KeyboardSettings = {
  theme: 'system',
  keyHeightDp: 56,
  sound: true,
  vibration: true,
  learning: true,
  suggestions: true,
  autocorrect: false,
  commaToFidel: true,
  appLanguage: 'system',
  onboardingDone: false,
  keyboardStyle: 'raised',
  languages: ['am', 'fidel', 'en'],
  clipboard: false,
};

const SettingsContext = createContext<SettingsContextValue | null>(null);

export function SettingsProvider({ children }: { children: ReactNode }) {
  const [settings, setSettings] = useState<KeyboardSettings>(() => {
    try {
      return CoreEngine.getSettings();
    } catch (error) {
      console.warn('CoreEngine is not available yet; using defaults.', error);
      return fallback;
    }
  });

  const updateSetting = useCallback(
    <K extends keyof KeyboardSettings>(key: K, value: KeyboardSettings[K]) => {
      setSettings((current) => ({ ...current, [key]: value }));
      try {
        CoreEngine.setSetting(key, value);
      } catch (error) {
        console.warn(`Could not save setting ${key}`, error);
      }
    },
    [],
  );

  const reloadSettings = useCallback(() => {
    try {
      setSettings(CoreEngine.getSettings());
    } catch (error) {
      console.warn('Could not reload settings', error);
    }
  }, []);

  const value = useMemo(
    () => ({ settings, updateSetting, reloadSettings }),
    [settings, updateSetting, reloadSettings],
  );

  return <SettingsContext.Provider value={value}>{children}</SettingsContext.Provider>;
}

export function useSettings(): SettingsContextValue {
  const value = useContext(SettingsContext);
  if (!value) throw new Error('useSettings must be used inside SettingsProvider');
  return value;
}
