import { useState } from 'react';
import { StyleSheet, Text, TextInput, View } from 'react-native';
import { Button, Card, Pill } from '@/components/ui';
import { GameOption, GameStat } from '@/components/games/GameUi';
import {
  FIDEL_BASES,
  FIDEL_ORDERS,
  PROVERBS,
  SPEED_WORDS,
  fidelFor,
  shuffledLetters,
  type Proverb,
  type SpeedWord,
} from '@/data/games';
import { useI18n } from '@/i18n';
import { CoreEngine } from '@/lib/core';
import { useAppTheme } from '@/lib/useAppTheme';

type Round =
  | { kind: 'unscramble'; word: SpeedWord; letters: string[] }
  | { kind: 'missing'; word: SpeedWord; display: string; correct: string; options: string[] }
  | { kind: 'proverb'; proverb: Proverb; options: string[] };

function randomFidelCharacter(): string {
  const base = FIDEL_BASES[Math.floor(Math.random() * FIDEL_BASES.length)];
  const order = FIDEL_ORDERS[Math.floor(Math.random() * FIDEL_ORDERS.length)];
  return fidelFor(base, order.order);
}

function makeRound(): Round {
  const kind = ['unscramble', 'missing', 'proverb'][Math.floor(Math.random() * 3)] as
    | 'unscramble'
    | 'missing'
    | 'proverb';
  if (kind === 'proverb') {
    const proverb = PROVERBS[Math.floor(Math.random() * PROVERBS.length)];
    return { kind, proverb, options: [...proverb.options].sort(() => Math.random() - 0.5) };
  }

  const candidates = SPEED_WORDS.filter((item) => Array.from(item.fidel).length >= 3);
  const word = candidates[Math.floor(Math.random() * candidates.length)];
  if (kind === 'unscramble') {
    return { kind, word, letters: shuffledLetters(word.fidel, Math.random) };
  }

  const chars = Array.from(word.fidel);
  const missingIndex = Math.floor(Math.random() * chars.length);
  const correct = chars[missingIndex];
  const others = new Set<string>();
  while (others.size < 3) {
    const candidate = randomFidelCharacter();
    if (candidate !== correct) others.add(candidate);
  }
  const options = [correct, ...others].sort(() => Math.random() - 0.5);
  return {
    kind,
    word,
    display: chars.map((char, index) => (index === missingIndex ? '＿' : char)).join(' '),
    correct,
    options,
  };
}

export function WordQuiz({
  best,
  onRecord,
}: {
  best: number;
  onRecord: (value: number) => void;
}) {
  const { t } = useI18n();
  const theme = useAppTheme();
  const [round, setRound] = useState<Round>(() => makeRound());
  const [input, setInput] = useState('');
  const [selected, setSelected] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<'none' | 'correct' | 'wrong'>('none');
  const [score, setScore] = useState(0);
  const [streak, setStreak] = useState(0);

  const answer =
    round.kind === 'unscramble'
      ? round.word.fidel
      : round.kind === 'missing'
        ? round.correct
        : round.proverb.answer;

  const nextRound = () => {
    setRound(makeRound());
    setInput('');
    setSelected(null);
    setFeedback('none');
  };

  const markCorrect = () => {
    const nextScore = score + 1;
    setScore(nextScore);
    setStreak((value) => value + 1);
    setFeedback('correct');
    onRecord(nextScore);
  };

  const choose = (option: string) => {
    if (feedback !== 'none') return;
    setSelected(option);
    if (option === answer) {
      markCorrect();
    } else {
      setFeedback('wrong');
      setStreak(0);
    }
  };

  const checkTyped = async () => {
    const typed = input.trim();
    if (!typed || feedback !== 'none') return;
    let correct = typed === answer;
    if (!correct) {
      try {
        const candidates = await CoreEngine.transliterate(typed, undefined, 1);
        correct = candidates[0] === answer;
      } catch {
        correct = false;
      }
    }
    if (correct) {
      setSelected(answer);
      markCorrect();
    } else {
      setFeedback('wrong');
      setStreak(0);
    }
  };

  const prompt =
    round.kind === 'unscramble'
      ? `${t('games.wordUnscramble')} · ${round.letters.join(' ')}`
      : round.kind === 'missing'
        ? `${t('games.wordMissing')} · ${round.display}`
        : `${t('games.wordProverb')} · ${round.proverb.start} …`;

  const showOptions = round.kind === 'missing' || round.kind === 'proverb';
  const optionList = round.kind === 'missing' ? round.options : round.kind === 'proverb' ? round.options : [];

  return (
    <Card>
      <View style={styles.header}>
        <Text style={[styles.title, { color: theme.text }]}>{t('games.words')}</Text>
        <Pill label={`${t('games.best')} ${best}`} tone="muted" />
      </View>
      <View style={styles.stats}>
        <GameStat label={t('games.score')} value={score} />
        <GameStat label={t('games.streak')} value={streak} />
      </View>
      <Text style={[styles.prompt, { color: theme.text }]}>{prompt}</Text>
      {showOptions ? (
        optionList.map((option) => (
          <GameOption
            key={option}
            label={option}
            selected={selected === option}
            correct={option === answer}
            disabled={feedback !== 'none'}
            onPress={() => choose(option)}
          />
        ))
      ) : (
        <>
          <TextInput
            value={input}
            onChangeText={setInput}
            onSubmitEditing={() => void checkTyped()}
            editable={feedback === 'none'}
            autoCapitalize="none"
            autoCorrect={false}
            spellCheck={false}
            returnKeyType="done"
            placeholder={t('games.typeAnswer')}
            placeholderTextColor={theme.muted}
            style={[
              styles.input,
              { color: theme.text, backgroundColor: theme.input, borderColor: theme.border },
            ]}
          />
          {feedback === 'none' ? (
            <Button
              label={t('games.check')}
              kind="secondary"
              onPress={() => void checkTyped()}
              disabled={!input.trim()}
            />
          ) : null}
        </>
      )}
      {feedback === 'correct' ? (
        <Text style={[styles.correct, { color: theme.accent }]}>{t('games.correct')}</Text>
      ) : null}
      {feedback === 'wrong' ? (
        <Text style={[styles.wrong, { color: theme.danger }]}>
          {t('games.wrong')} — {answer}
        </Text>
      ) : null}
      {feedback !== 'none' ? <Button label={t('games.next')} onPress={nextRound} /> : null}
      {round.kind === 'proverb' && feedback !== 'none' ? (
        <Text style={[styles.answer, { color: theme.muted }]}>
          {round.proverb.start} {round.proverb.answer}
        </Text>
      ) : null}
      {round.kind === 'missing' && feedback !== 'none' ? (
        <Text style={[styles.answer, { color: theme.muted }]}>
          {Array.from(round.word.fidel).join(' ')}
        </Text>
      ) : null}
    </Card>
  );
}

const styles = StyleSheet.create({
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 12,
  },
  title: { fontSize: 22, fontWeight: '800' },
  stats: { flexDirection: 'row', gap: 8, marginBottom: 14 },
  prompt: { fontSize: 19, fontWeight: '700', lineHeight: 29, marginBottom: 14 },
  input: {
    minHeight: 50,
    borderWidth: 1,
    borderRadius: 14,
    paddingHorizontal: 14,
    fontSize: 18,
    marginBottom: 6,
  },
  correct: { fontSize: 17, fontWeight: '800', textAlign: 'center', marginVertical: 5 },
  wrong: { fontSize: 16, fontWeight: '700', textAlign: 'center', marginVertical: 5 },
  answer: { fontSize: 14, textAlign: 'center', marginBottom: 6 },
});
