import { useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { BodyText, Button, Card, Pill, ToggleRow } from '@/components/ui';
import { GameOption, GameStat } from '@/components/games/GameUi';
import { makeFidelQuestion, type FidelQuestion } from '@/data/games';
import { useI18n } from '@/i18n';
import { useAppTheme } from '@/lib/useAppTheme';

export function FidelQuiz({
  best,
  onRecord,
}: {
  best: number;
  onRecord: (value: number) => void;
}) {
  const { t } = useI18n();
  const theme = useAppTheme();
  const [kids, setKids] = useState(false);
  const [question, setQuestion] = useState<FidelQuestion>(() => makeFidelQuestion(Math.random, false));
  const [selected, setSelected] = useState<string | null>(null);
  const [score, setScore] = useState(0);
  const [streak, setStreak] = useState(0);
  const [feedback, setFeedback] = useState<'none' | 'correct' | 'wrong'>('none');

  const nextQuestion = (kidsMode = kids) => {
    setQuestion(makeFidelQuestion(Math.random, kidsMode));
    setSelected(null);
    setFeedback('none');
  };

  const reset = (kidsMode: boolean) => {
    setKids(kidsMode);
    setScore(0);
    setStreak(0);
    nextQuestion(kidsMode);
  };

  const choose = (option: string) => {
    if (selected != null) return;
    setSelected(option);
    if (option === question.correct) {
      const nextScore = score + 1;
      const nextStreak = streak + 1;
      setScore(nextScore);
      setStreak(nextStreak);
      setFeedback('correct');
      onRecord(nextStreak);
    } else {
      setStreak(0);
      setFeedback('wrong');
    }
  };

  return (
    <Card>
      <View style={styles.header}>
        <Text style={[styles.title, { color: theme.text }]}>{t('games.fidel')}</Text>
        <Pill label={`${t('games.best')} ${best}`} tone="muted" />
      </View>
      <View style={styles.stats}>
        <GameStat label={t('games.score')} value={score} />
        <GameStat label={t('games.streak')} value={streak} />
      </View>
      <Text style={[styles.prompt, { color: theme.text }]}>
        {t('games.whichFidel')} “{question.latin}”?
      </Text>
      <BodyText muted style={styles.hint}>
        {t('games.tapAnswer')}
      </BodyText>
      {question.options.map((option) => (
        <GameOption
          key={option}
          label={option}
          selected={selected === option}
          correct={option === question.correct}
          disabled={selected != null}
          onPress={() => choose(option)}
          large
        />
      ))}
      {feedback === 'correct' ? (
        <Text style={[styles.correct, { color: theme.accent }]}>{t('games.correct')}</Text>
      ) : null}
      {feedback === 'wrong' ? (
        <Text style={[styles.wrong, { color: theme.danger }]}>
          {t('games.wrong')} — {question.correct}
        </Text>
      ) : null}
      {feedback !== 'none' ? (
        <Button label={t('games.next')} onPress={() => nextQuestion()} />
      ) : null}
      <ToggleRow
        label={t('games.kidsMode')}
        value={kids}
        onValueChange={(value) => reset(value)}
      />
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
  stats: { flexDirection: 'row', gap: 8, marginBottom: 16 },
  prompt: { fontSize: 23, fontWeight: '700', lineHeight: 32, marginBottom: 4 },
  hint: { marginBottom: 12, fontSize: 12.5 },
  correct: { fontSize: 17, fontWeight: '800', textAlign: 'center', marginVertical: 6 },
  wrong: { fontSize: 16, fontWeight: '700', textAlign: 'center', marginVertical: 6 },
});
