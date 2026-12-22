/**
 * Fidel design tokens: "Manuscript ink".
 *
 * A white page (ink-black at night), black type, Fidel green for primary
 * actions and switches, and one rubric red reserved for what matters now:
 * today, feast days, the next setup step. See DESIGN.md.
 */
export type ThemeColors = {
  dark: boolean;
  /** Page ground. */
  background: string;
  /** Second neutral layer: input fills, segmented tracks, pressed rows. */
  fill: string;
  /** Primary text. */
  text: string;
  /** Secondary text, icons. */
  muted: string;
  /** Hairline rules between rows. */
  hairline: string;
  /** Outlines on inputs and secondary controls. */
  border: string;
  /** Fidel green: primary buttons, switches, links, selection. */
  accent: string;
  accentSoft: string;
  accentText: string;
  /** Rubric red: today, feast days, the next step. Never decoration. */
  rubric: string;
  rubricSoft: string;
  /** Destructive actions in their confirmation step. */
  danger: string;
  tabBar: string;
  tabInactive: string;
  switchThumb: string;
  switchTrackOff: string;
};

export const spacing = {
  xxs: 4,
  xs: 8,
  sm: 12,
  md: 16,
  lg: 24,
  xl: 32,
  xxl: 48,
} as const;

export const radii = {
  sm: 8,
  md: 12,
  pill: 999,
} as const;

/**
 * One type scale for the whole app. Android's Roboto and Noto Sans Ethiopic
 * carry everything; no display face. Fidel never drops below 14.
 */
export const type = {
  numeral: { fontSize: 40, lineHeight: 46, fontWeight: '700' },
  title: { fontSize: 22, lineHeight: 28, fontWeight: '700', letterSpacing: -0.2 },
  heading: { fontSize: 18, lineHeight: 24, fontWeight: '700' },
  body: { fontSize: 16, lineHeight: 22, fontWeight: '400' },
  bodyStrong: { fontSize: 16, lineHeight: 22, fontWeight: '600' },
  label: { fontSize: 14, lineHeight: 20, fontWeight: '600' },
  secondary: { fontSize: 14, lineHeight: 20, fontWeight: '400' },
  caption: { fontSize: 12, lineHeight: 16, fontWeight: '500' },
} as const;

const light: ThemeColors = {
  dark: false,
  background: '#FFFFFF',
  fill: '#F2F3F1',
  text: '#121513',
  muted: '#5A605C',
  hairline: '#E4E6E3',
  border: '#C6CBC7',
  accent: '#0B6B3A',
  accentSoft: '#E2F0E7',
  accentText: '#FFFFFF',
  rubric: '#BE3226',
  rubricSoft: '#FBEAE7',
  danger: '#B3261E',
  tabBar: '#FFFFFF',
  tabInactive: '#5A605C',
  switchThumb: '#FFFFFF',
  switchTrackOff: '#C6CBC7',
};

const dark: ThemeColors = {
  dark: true,
  background: '#0D0F0E',
  fill: '#1A1D1B',
  text: '#F1F2EF',
  muted: '#A3A9A5',
  hairline: '#242826',
  border: '#3B403D',
  accent: '#5EC18C',
  accentSoft: '#14291D',
  accentText: '#04170C',
  rubric: '#F2735F',
  rubricSoft: '#311815',
  danger: '#F2B8B5',
  tabBar: '#0D0F0E',
  tabInactive: '#A3A9A5',
  switchThumb: '#F1F2EF',
  switchTrackOff: '#3B403D',
};

export function resolveTheme(
  preference: 'system' | 'light' | 'dark',
  systemScheme: 'light' | 'dark' | null | undefined,
): ThemeColors {
  if (preference === 'dark') return dark;
  if (preference === 'light') return light;
  return systemScheme === 'dark' ? dark : light;
}
