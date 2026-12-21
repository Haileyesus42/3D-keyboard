import { createContext, useContext, useMemo, type ReactNode } from 'react';
import { en, am, type TranslationKey } from './strings';
import { useSettings } from '@/lib/settings';

export type AppLanguage = 'am' | 'en';

const I18nContext = createContext<{ language: AppLanguage; t: (key: TranslationKey) => string } | null>(null);

function systemLanguage(): AppLanguage {
  try {
    const locale = new Intl.DateTimeFormat().resolvedOptions().locale ?? 'en';
    return locale.toLowerCase().startsWith('am') ? 'am' : 'en';
  } catch {
    return 'en';
  }
}

export function I18nProvider({ children }: { children: ReactNode }) {
  const { settings } = useSettings();
  const language: AppLanguage =
    settings.appLanguage === 'system' ? systemLanguage() : settings.appLanguage;

  const value = useMemo(() => {
    const dictionary = language === 'am' ? am : en;
    return {
      language,
      t: (key: TranslationKey) => dictionary[key] ?? en[key],
    };
  }, [language]);

  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>;
}

export function useI18n() {
  const value = useContext(I18nContext);
  if (!value) throw new Error('useI18n must be used inside I18nProvider');
  return value;
}
