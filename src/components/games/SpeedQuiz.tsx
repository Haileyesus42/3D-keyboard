import { useEffect, useRef, useState } from 'react';
import { StyleSheet, Text, TextInput, View } from 'react-native';
import { BodyText, Button, Card, Pill } from '@/components/ui';
import { GameStat } from '@/components/games/GameUi';
import { SPEED_WORDS } from '@/data/games';
import { useI18n } from '@/i18n';
import { CoreEngine } from '@/lib/core';
import { useAppTheme } from '@/lib/useAppTheme';

const ROUND_SECONDS = 60;

export function SpeedQuiz({
  best,
  onRecord,
}: {
  best: number;
  onRecord: (value: number) => void;
}) {
  const { t } = useI18n();
  const theme = useAppTheme();
  const [running, setRunning] = useState(false);
  const [finished, setFinished] = useState(false);
  const [timeLeft, setTimeLeft] = useState(ROUND_SECONDS);
  const [score, setScore] = useState(0);
  const [attempts, setAttempts] = useState(0);
  const [wpm, setWpm] = useState(0);
  const [input, setInput] = useState('');
  const [targetIndex, setTargetIndex] = useState(0);
  const [feedback, setFeedback] = useState<'none' | 'correct' | 'wrong'>('none');
  const [checking, setChecking] = useState(false);
  const startedAt = useRef(0);
  const scoreRef = useRef(0);
  const attemptsRef = useRef(0);
  const target = SPEED_WORDS[targetIndex % SPEED_WORDS.length];

  useEffect(() => {
    if (!running) return undefined;
    const timer = setInterval(() => {
      const elapsed = (Date.now() - startedAt.current) / 1000;
      const remaining = Math.max(0, ROUND_SECONDS - elapsed);
      setTimeLeft(Math.ceil(remaining));
      if (remaining <= 0) {
        const finalWpm = Math.round(scoreRef.current);
        setRunning(false);
        setFinished(true);
        setTimeLeft(0);
        setWpm(finalWpm);
        onRecord(finalWpm);
      }
    }, 250);
    return () => clearInterval(timer);
  }, [onRecord, running]);

  const start = () => {
    startedAt.current = Date.now();
    scoreRef.current = 0;
    attemptsRef.current = 0;
    setScore(0);
    setAttempts(0);
    setWpm(0);
    setTimeLeft(ROUND_SECONDS);
    setTargetIndex(Math.floor(Math.random() * SPEED_WORDS.length));
    setInput('');
    setFeedback('none');
    setFinished(false);
    setRunning(true);
  };

  const check = async () => {
    const typed = input.trim();
    if (!running || !typed || checking) return;
    setChecking(true);
    let correct = typed === target.fidel || typed.toLowerCase() === target.latin.toLowerCase();
    if (!correct) {
      try {
        const candidates = await CoreEngine.transliterate(typed, undefined, 1);
        correct = candidates[0] === target.fidel;
      } catch {
        correct = false;
      }
    }
    attemptsRef.current += 1;
    setAttempts(attemptsRef.current);
    if (correct) {
      scoreRef.current += 1;
      setScore(scoreRef.current);
      setTargetIndex((index) => (index + 1) % SPEED_WORDS.length);
      setInput('');
      setFeedback('correct');
    } else {
      setFeedback('wrong');
    }
    setChecking(false);
  };

  const accuracy = attempts === 0 ? 100 : Math.round((score / attempts) * 100);

  return (
    <Card>
      <View style={styles.header}>
        <Text style={[styles.title, { color: theme.text }]}>{t('games.speed')}</Text>
        <Pill label={`${t('games.bestSpeed')} · ${best}`} tone="muted" />
      </View>
      <View style={styles.stats}>
        <GameStat label={t('games.time')} value={`${timeLeft}${t('games.seconds')}`} />
        <GameStat label={t('games.score')} value={score} />
        <GameStat label={t('games.wpm')} value={wpm} />
        <GameStat label={t('games.accuracy')} value={`${accuracy}%`} />
      </View>

      {!running && !finished ? (
        <BodyText muted style={styles.prompt}>
          {t('games.speedPrompt')}
        </BodyText>
      ) : null}

      {finished ? (
        <>
          <Text style={[styles.result, { color: theme.text }]}>{t('games.timeUp')}</Text>
          <Text style={[styles.resultScore, { color: theme.accent }]}>
            {wpm} {t('games.wpm')} · {accuracy}% {t('games.accuracy')}
          </Text>
        </>
      ) : (
        <>
          <View style={styles.wordBox}>
            <Text style={[styles.word, { color: theme.text }]}>{target.fidel}</Text>
            <Text style={[styles.latin, { color: theme.muted }]}>{target.latin}</Text>
          </View>
          <BodyText muted style={styles.hint}>
            {t('games.speedHint')}
          </BodyText>
          <TextInput
            value={input}
            onChangeText={(value) => {
              setInput(value);
              setFeedback('none');
            }}
            onSubmitEditing={() => void check()}
            editable={running}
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
          {feedback === 'correct' ? (
            <Text style={[styles.correct, { color: theme.accent }]}>{t('games.correct')}</Text>
          ) : null}
          {feedback === 'wrong' ? (
            <Text style={[styles.wrong, { color: theme.danger }]}>{t('games.wrong')}</Text>
          ) : null}
        </>
      )}

      <Button
        label={running || finished ? t('games.restart') : t('games.start')}
        onPress={start}
      />
      {running ? (
        <Button
          label={t('games.check')}
          kind="secondary"
          onPress={() => void check()}
          disabled={!input.trim() || checking}
        />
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
  stats: { flexDirection: 'row', gap: 6, marginBottom: 14 },
  prompt: { fontSize: 14, lineHeight: 21, marginBottom: 8 },
  wordBox: { alignItems: 'center', paddingVertical: 16 },
  word: { fontSize: 44, fontWeight: '800', textAlign: 'center' },
  latin: { fontSize: 16, marginTop: 6 },
  hint: { fontSize: 12.5, textAlign: 'center', marginBottom: 12 },
  input: {
    minHeight: 50,
    borderWidth: 1,
    borderRadius: 14,
    paddingHorizontal: 14,
    fontSize: 19,
    marginBottom: 6,
  },
  correct: { fontSize: 16, fontWeight: '800', textAlign: 'center', marginBottom: 4 },
  wrong: { fontSize: 15, fontWeight: '700', textAlign: 'center', marginBottom: 4 },
  result: { fontSize: 24, fontWeight: '800', textAlign: 'center', marginTop: 8 },
  resultScore: { fontSize: 16, fontWeight: '700', textAlign: 'center', marginTop: 6, marginBottom: 14 },
});
