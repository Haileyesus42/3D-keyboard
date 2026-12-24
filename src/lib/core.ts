import { requireNativeModule } from 'expo';

export type EntityKind = 'am' | 'en';

export type EthiopianDate = {
  year: number;
  month: number;
  day: number;
  monthName: string;
  weekday: number;
  weekdayName: string;
};

export type GregorianDate = {
  year: number;
  month: number;
  day: number;
  iso: string;
};

export type Holiday = {
  nameAm: string;
  nameEn: string;
  date: EthiopianDate;
  category: 'PUBLIC' | 'RELIGIOUS' | 'FAST' | 'MUSLIM' | 'COMMEMORATION';
  approximate: boolean;
  note: string | null;
};

export type TodayInfo = {
  ethiopian: EthiopianDate;
  gregorian: GregorianDate;
  weekdayName: string;
  formattedGeez: string;
  formattedArabic: string;
  formattedWords: string;
  holidays: Holiday[];
};

export type CalendarDay = {
  day: number;
  gregorian: string;
  weekday: number;
  weekdayName: string;
  holidays: Holiday[];
};

export type CalendarMonth = {
  year: number;
  month: number;
  monthName: string;
  days: CalendarDay[];
};

export type MemoryLanguage = 'am' | 'ti';

export type KeyboardStyle = 'default' | 'raised' | 'genna';

/** Typing languages, in the order the globe key steps through them. */
export type KeyboardLanguage = 'am' | 'ti' | 'fidel' | 'om' | 'en';

export type KeyboardSettings = {
  theme: 'system' | 'light' | 'dark';
  keyHeightDp: number;
  sound: boolean;
  vibration: boolean;
  learning: boolean;
  suggestions: boolean;
  autocorrect: boolean;
  commaToFidel: boolean;
  appLanguage: 'system' | 'am' | 'en';
  onboardingDone: boolean;
  keyboardStyle: KeyboardStyle;
  /** The languages the globe key switches between. */
  languages: KeyboardLanguage[];
  /** Keep copied text for an hour in the keyboard's clipboard panel. */
  clipboard: boolean;
};

export type MemoryRecord = {
  id: number;
  latin: string;
  fidel: string;
  count: number;
  language: MemoryLanguage;
  updatedAt: number;
};

export type KeyboardStatus = {
  enabled: boolean;
  selected: boolean;
  enabledIds: string;
  selectedId: string;
};

export type CalendarEvent = {
  id: string;
  title: string;
  year: number;
  month: number;
  day: number;
  repeatYearly: boolean;
  reminderHour: number | null;
  reminderMinute: number | null;
};

type NativeCoreEngine = {
  transliterate(text: string, previous: string | null, limit: number | null): Promise<string[]>;
  suggestions(previous: string | null, limit: number | null): Promise<string[]>;
  completeEnglish(prefix: string, previous: string | null, limit: number | null): Promise<string[]>;
  englishPredictions(previous: string | null, limit: number | null): Promise<string[]>;
  getSettings(): KeyboardSettings;
  setSetting(key: string, value: unknown): boolean;
  openKeyboardSettings(): boolean;
  showKeyboardPicker(): boolean;
  keyboardStatus(): KeyboardStatus;
  today(): TodayInfo;
  toEthiopian(year: number, month: number, day: number): EthiopianDate;
  toGregorian(year: number, month: number, day: number): GregorianDate;
  formatDate(year: number, month: number, day: number, style: string, weekday: boolean): string;
  ethiopianTime(hour24: number, minute: number): {
    hour: number;
    minute: number;
    period: string;
    text: string;
  };
  month(year: number, month: number): CalendarMonth;
  holidays(year: number): Holiday[];
  listMemory(): Promise<MemoryRecord[]>;
  addMemory(
    latin: string,
    fidel: string,
    count: number | null,
    language: MemoryLanguage | null,
  ): Promise<MemoryRecord>;
  updateMemory(
    id: number,
    latin: string,
    fidel: string,
    count: number,
    language: MemoryLanguage | null,
  ): Promise<MemoryRecord>;
  deleteMemory(id: number): Promise<boolean>;
  clearMemory(): Promise<boolean>;
  exportMemory(): Promise<boolean>;
  listEvents(): Promise<CalendarEvent[]>;
  saveEvent(
    id: string | null,
    title: string,
    year: number,
    month: number,
    day: number,
    repeatYearly: boolean,
    reminderHour: number | null,
    reminderMinute: number | null,
  ): Promise<CalendarEvent>;
  deleteEvent(id: string): Promise<boolean>;
  scheduleReminder(
    eventId: string,
    title: string,
    body: string,
    triggerAtMillis: number,
  ): Promise<boolean>;
  cancelReminder(eventId: string): Promise<boolean>;
  areNotificationsEnabled(): boolean;
  /** True only in builds with a Fidel server, for voice typing and sticker updates. */
  readonly hasServer: boolean;
  nextOccurrence(
    year: number,
    month: number,
    day: number,
    repeatYearly: boolean,
  ): { ethiopian: EthiopianDate; gregorian: GregorianDate } | null;
};

const Native = requireNativeModule<NativeCoreEngine>('CoreEngine');

export const CoreEngine = {
  ...Native,
  /** Promise-based transliteration, kept separate for readability in screens. */
  async transliterate(text: string, previous?: string, limit = 3): Promise<string[]> {
    return Native.transliterate(text, previous ?? null, limit);
  },
  async suggestions(previous?: string, limit = 3): Promise<string[]> {
    return Native.suggestions(previous ?? null, limit);
  },
  async completeEnglish(prefix: string, previous?: string, limit = 3): Promise<string[]> {
    return Native.completeEnglish(prefix, previous ?? null, limit);
  },
};
