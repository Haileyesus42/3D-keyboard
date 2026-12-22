/** Display helpers for Ethiopian dates. Calendar maths stays in the native engine. */

export const ETHIOPIAN_MONTHS_EN = [
  'Meskerem',
  'Tikimt',
  'Hidar',
  'Tahsas',
  'Tir',
  'Yekatit',
  'Megabit',
  'Miazia',
  'Ginbot',
  'Sene',
  'Hamle',
  'Nehase',
  'Pagume',
];

export const WEEKDAYS_SHORT_AM = ['እሑ', 'ሰኞ', 'ማክ', 'ረቡ', 'ሐሙ', 'ዓር', 'ቅዳ'];
export const WEEKDAYS_SHORT_EN = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
export const WEEKDAYS_EN = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
const GREGORIAN_MONTHS_EN = [
  'January',
  'February',
  'March',
  'April',
  'May',
  'June',
  'July',
  'August',
  'September',
  'October',
  'November',
  'December',
];

const ONES = ['', '፩', '፪', '፫', '፬', '፭', '፮', '፯', '፰', '፱'];
const TENS = ['', '፲', '፳', '፴', '፵', '፶', '፷', '፸', '፹', '፺'];

function geezUnderHundred(value: number): string {
  return TENS[Math.floor(value / 10)] + ONES[value % 10];
}

/** Ge'ez numerals, matching the engine's formatter (2018 -> ፳፻፲፰). */
export function toGeez(value: number): string {
  if (value <= 0) return String(value);
  if (value < 100) return geezUnderHundred(value);
  const hundreds = Math.floor(value / 100);
  const rest = value % 100;
  const head = hundreds === 1 ? '፻' : `${toGeez(hundreds)}፻`;
  return head + (rest === 0 ? '' : geezUnderHundred(rest));
}

export function ethiopianMonthName(month: number, amharicName: string, language: 'am' | 'en'): string {
  return language === 'am' ? amharicName : ETHIOPIAN_MONTHS_EN[(month - 1) % 13];
}

/** "22 December" from an ISO date, or the Amharic-friendly "22/12" form. */
export function gregorianDayMonth(iso: string, language: 'am' | 'en'): string {
  const [, month, day] = iso.split('-').map(Number);
  if (language === 'am') return `${day}/${month}`;
  return `${day} ${GREGORIAN_MONTHS_EN[(month - 1) % 12]}`;
}

export function gregorianShort(iso: string): string {
  const [, month, day] = iso.split('-').map(Number);
  return `${GREGORIAN_MONTHS_EN[(month - 1) % 12].slice(0, 3)} ${day}`;
}
