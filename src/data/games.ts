export type FidelBase = {
  latin: string;
  base: number;
  label: string;
  kids: boolean;
};

/** Base consonants used by the Fidel-learning game. */
export const FIDEL_BASES: FidelBase[] = [
  { latin: 'h', base: 0x1200, label: 'ሀ', kids: true },
  { latin: 'l', base: 0x1208, label: 'ለ', kids: true },
  { latin: 'm', base: 0x1218, label: 'መ', kids: true },
  { latin: 's', base: 0x1230, label: 'ሰ', kids: true },
  { latin: 'sh', base: 0x1238, label: 'ሸ', kids: false },
  { latin: 'q', base: 0x1240, label: 'ቀ', kids: false },
  { latin: 'Q', base: 0x1250, label: 'ቐ', kids: false },
  { latin: 'b', base: 0x1260, label: 'በ', kids: true },
  { latin: 't', base: 0x1270, label: 'ተ', kids: true },
  { latin: 'ch', base: 0x1278, label: 'ቸ', kids: false },
  { latin: 'n', base: 0x1290, label: 'ነ', kids: true },
  { latin: 'ny', base: 0x1298, label: 'ኘ', kids: false },
  { latin: 'k', base: 0x12A8, label: 'ከ', kids: true },
  { latin: 'w', base: 0x12C8, label: 'ወ', kids: false },
  { latin: 'z', base: 0x12D8, label: 'ዘ', kids: false },
  { latin: 'y', base: 0x12E8, label: 'የ', kids: false },
  { latin: 'd', base: 0x12F0, label: 'ደ', kids: false },
  { latin: 'j', base: 0x1300, label: 'ጀ', kids: false },
  { latin: 'g', base: 0x1308, label: 'ገ', kids: false },
  { latin: 'T', base: 0x1320, label: 'ጠ', kids: false },
  { latin: 'C', base: 0x1328, label: 'ጨ', kids: false },
  { latin: 'P', base: 0x1330, label: 'ጰ', kids: false },
  { latin: 'S', base: 0x1338, label: 'ጸ', kids: false },
  { latin: 'f', base: 0x1348, label: 'ፈ', kids: false },
  { latin: 'p', base: 0x1350, label: 'ፐ', kids: false },
];

export type FidelOrder = {
  order: number;
  suffix: string;
  label: string;
};

export const FIDEL_ORDERS: FidelOrder[] = [
  { order: 0, suffix: 'e', label: '1st' },
  { order: 1, suffix: 'u', label: '2nd' },
  { order: 2, suffix: 'i', label: '3rd' },
  { order: 3, suffix: 'a', label: '4th' },
  { order: 4, suffix: 'ie', label: '5th' },
  { order: 5, suffix: '', label: '6th' },
  { order: 6, suffix: 'o', label: '7th' },
  { order: 7, suffix: 'wa', label: 'wa' },
];

export function fidelFor(base: FidelBase, order: number): string {
  return String.fromCodePoint(base.base + order);
}

export function latinFor(base: FidelBase, order: FidelOrder): string {
  return base.latin + order.suffix;
}

export type SpeedWord = {
  fidel: string;
  latin: string;
};

export const SPEED_WORDS: SpeedWord[] = [
  { fidel: 'ሰላም', latin: 'selam' },
  { fidel: 'ጤና', latin: 'tena' },
  { fidel: 'እሺ', latin: 'ishi' },
  { fidel: 'አመሰግናለሁ', latin: 'amesegnalehu' },
  { fidel: 'ደህና', latin: 'dehna' },
  { fidel: 'በጣም', latin: 'betam' },
  { fidel: 'እናመሰግናለን', latin: 'enamesegnalen' },
  { fidel: 'ይስጥልኝ', latin: 'yistilign' },
  { fidel: 'አዎ', latin: 'awo' },
  { fidel: 'አይ', latin: 'aye' },
  { fidel: 'ቤት', latin: 'bet' },
  { fidel: 'ስራ', latin: 'sira' },
  { fidel: 'ቡና', latin: 'buna' },
  { fidel: 'ውሃ', latin: 'wiha' },
  { fidel: 'እንጀራ', latin: 'injera' },
  { fidel: 'ዶሮ', latin: 'doro' },
  { fidel: 'አዲስ', latin: 'adis' },
  { fidel: 'አበባ', latin: 'abeba' },
  { fidel: 'ኢትዮጵያ', latin: 'ethiopia' },
  { fidel: 'እናቴ', latin: 'enate' },
  { fidel: 'አባቴ', latin: 'abate' },
  { fidel: 'ወንድሜ', latin: 'wendime' },
  { fidel: 'ጓደኛዬ', latin: 'guadenyaye' },
  { fidel: 'መልካም', latin: 'melkam' },
  { fidel: 'ቀን', latin: 'ken' },
  { fidel: 'ገና', latin: 'gena' },
  { fidel: 'ጥምቀት', latin: 'timket' },
  { fidel: 'ፋሲካ', latin: 'fasika' },
  { fidel: 'እግዚአብሔር', latin: 'egziabher' },
  { fidel: 'ይመስገን', latin: 'yimesgen' },
];

export type Proverb = {
  start: string;
  answer: string;
  options: string[];
};

export const PROVERBS: Proverb[] = [
  {
    start: 'ሲናገር አንድ',
    answer: 'ሲያገባ ሁለት',
    options: ['ሲያገባ ሁለት', 'ሲሠራ ሁለት', 'ሲሄድ ሦስት'],
  },
  {
    start: 'ሳያቅም ሳያለቅስም',
    answer: 'ልጅ አይወለድም',
    options: ['ልጅ አይወለድም', 'ልጅ አይቀመጥም', 'ልጅ አይናገርም'],
  },
  {
    start: 'ለፈቃድ የለው',
    answer: 'ለፍርድ ይዘገያል',
    options: ['ለፍርድ ይዘገያል', 'ለሰላም ይቀርባል', 'ለገበያ ይሄዳል'],
  },
  {
    start: 'ስንዴ',
    answer: 'በወንፈር አይታጨድም',
    options: ['በወንፈር አይታጨድም', 'በአጭድ ይታጨዳል', 'በቤት ይበላል'],
  },
  {
    start: 'ዶሮ በዘንባባ ላይ ስትርግብ',
    answer: 'ከታች ያለው ተከል',
    options: ['ከታች ያለው ተከል', 'ከታች ያለው ውሃ', 'ከታች ያለው ድንጋይ'],
  },
  {
    start: 'አንድ የሚያበላ',
    answer: 'ሁለት የሚያጠጣ',
    options: ['ሁለት የሚያጠጣ', 'ሁለት የሚያበላ', 'ሦስት የሚያጠጣ'],
  },
  {
    start: 'በሰው ልጅ ጫፍ ላይ',
    answer: 'ሳይወጣ አይወጣም',
    options: ['ሳይወጣ አይወጣም', 'ሳይሄድ አይመጣም', 'ሳይበላ አይጠጣም'],
  },
  {
    start: 'የማይሰጥ እጅ',
    answer: 'አይጠቅምም',
    options: ['አይጠቅምም', 'አይታጠብም', 'አይደርስም'],
  },
];

export type FidelQuestion = {
  latin: string;
  correct: string;
  options: string[];
};

/** Small deterministic PRNG so the daily challenge is the same all day. */
export function mulberry32(seed: number): () => number {
  let state = seed >>> 0;
  return () => {
    state = (state + 0x6d2b79f5) >>> 0;
    let value = state;
    value = Math.imul(value ^ (value >>> 15), value | 1);
    value ^= value + Math.imul(value ^ (value >>> 7), value | 61);
    return ((value ^ (value >>> 14)) >>> 0) / 4294967296;
  };
}

export function hashString(value: string): number {
  let hash = 2166136261;
  for (let i = 0; i < value.length; i++) {
    hash ^= value.charCodeAt(i);
    hash = Math.imul(hash, 16777619);
  }
  return hash >>> 0;
}

export function todayKey(date = new Date()): string {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

function pick<T>(items: T[], random: () => number): T {
  return items[Math.floor(random() * items.length)];
}

export function makeFidelQuestion(
  random: () => number,
  kids = false,
): FidelQuestion {
  const bases = kids ? FIDEL_BASES.filter((item) => item.kids) : FIDEL_BASES;
  const orders = kids
    ? FIDEL_ORDERS.filter((item) => [0, 3, 5].includes(item.order))
    : FIDEL_ORDERS;
  const base = pick(bases, random);
  const order = pick(orders, random);
  const correct = fidelFor(base, order.order);
  const others = orders
    .filter((item) => item.order !== order.order)
    .map((item) => fidelFor(base, item.order))
    .sort(() => random() - 0.5)
    .slice(0, 3);
  const options = [correct, ...others].sort(() => random() - 0.5);
  return {
    latin: latinFor(base, order),
    correct,
    options,
  };
}

export function dailyFidelQuestions(date: string): FidelQuestion[] {
  const random = mulberry32(hashString(date));
  return Array.from({ length: 5 }, () => makeFidelQuestion(random, false));
}

export function shuffledLetters(word: string, random: () => number): string[] {
  const letters = Array.from(word);
  let result = [...letters];
  for (let attempt = 0; attempt < 4; attempt++) {
    result = [...letters].sort(() => random() - 0.5);
    if (result.join('') !== word) break;
  }
  return result;
}
