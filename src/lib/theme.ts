import { Platform } from 'react-native';

export type ThemeColors = {
  dark: boolean;
  background: string;
  card: string;
  cardAlt: string;
  text: string;
  muted: string;
  border: string;
  accent: string;
  accentSoft: string;
  accentText: string;
  danger: string;
  dangerText: string;
  dangerSoft: string;
  warning: string;
  warningSoft: string;
  warningText: string;
  tabBar: string;
  tabInactive: string;
  input: string;
  focus: string;
  switchThumb: string;
};

export const spacing = {
  xxs: 4,
  xs: 8,
  sm: 12,
  md: 16,
  lg: 20,
  xl: 24,
  xxl: 32,
  xxxl: 40,
} as const;

export const radii = {
  sm: 8,
  md: 12,
  lg: 16,
  pill: 999,
} as const;

export const fonts = {
  display: Platform.select({ ios: 'Georgia', android: 'serif', default: 'serif' }),
} as const;

const light: ThemeColors = {
  dark: false,
  background: '#F5F1E7',
  card: '#FCFAF5',
  cardAlt: '#ECE6D8',
  text: '#17221C',
  muted: '#5F6C63',
  border: '#D7CEBC',
  accent: '#155B3D',
  accentSoft: '#DDEBE2',
  accentText: '#FFFDF7',
  danger: '#A3382B',
  dangerText: '#FFFDF7',
  dangerSoft: '#F6E1DC',
  warning: '#A66A00',
  warningSoft: '#F6E8C8',
  warningText: '#5E3C00',
  tabBar: '#FCFAF5',
  tabInactive: '#5F6C63',
  input: '#FFFDF8',
  focus: '#155B3D',
  switchThumb: '#FFFDF7',
};

const dark: ThemeColors = {
  dark: true,
  background: '#0D1410',
  card: '#151E18',
  cardAlt: '#1E2A22',
  text: '#F1EEE4',
  muted: '#A0ACA3',
  border: '#304035',
  accent: '#7BCBA0',
  accentSoft: '#1C3829',
  accentText: '#071C11',
  danger: '#DE8A7D',
  dangerText: '#270B06',
  dangerSoft: '#3A201D',
  warning: '#D9AF5A',
  warningSoft: '#3B3020',
  warningText: '#F1D9A6',
  tabBar: '#0F1712',
  tabInactive: '#A0ACA3',
  input: '#1B251F',
  focus: '#7BCBA0',
  switchThumb: '#F1EEE4',
};

export function resolveTheme(
  preference: 'system' | 'light' | 'dark',
  systemScheme: 'light' | 'dark' | null | undefined,
): ThemeColors {
  if (preference === 'dark') return dark;
  if (preference === 'light') return light;
  return systemScheme === 'dark' ? dark : light;
}
