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
  warning: string;
  tabBar: string;
  tabInactive: string;
  input: string;
};

const light: ThemeColors = {
  dark: false,
  background: '#F6F3EA',
  card: '#FFFFFF',
  cardAlt: '#EFEADF',
  text: '#1B2420',
  muted: '#66716A',
  border: '#DDD6C6',
  accent: '#0B6B3A',
  accentSoft: '#DDEFE3',
  accentText: '#FFFFFF',
  danger: '#B3261E',
  warning: '#9A6700',
  tabBar: '#FFFFFF',
  tabInactive: '#7B847E',
  input: '#FFFFFF',
};

const dark: ThemeColors = {
  dark: true,
  background: '#111512',
  card: '#1D241E',
  cardAlt: '#273029',
  text: '#F0EEE4',
  muted: '#9BA59D',
  border: '#364038',
  accent: '#67C48A',
  accentSoft: '#1F3A2A',
  accentText: '#082617',
  danger: '#F2B8B5',
  warning: '#F2C94C',
  tabBar: '#171D18',
  tabInactive: '#89958B',
  input: '#242C25',
};

export function resolveTheme(
  preference: 'system' | 'light' | 'dark',
  systemScheme: 'light' | 'dark' | null | undefined,
): ThemeColors {
  if (preference === 'dark') return dark;
  if (preference === 'light') return light;
  return systemScheme === 'dark' ? dark : light;
}
