import { useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { BodyText, Button, Card, Pill } from '@/components/ui';
import { GameOption, GameStat } from '@/components/games/GameUi';
import { dailyFidelQuestions, todayKey } from '@/data/games';
import { useI18n } from '@/i18n';
import { useAppTheme } from '@/lib/useAppTheme';

export function DailyQuiz({
  best,
  onRecord,
}: {
  best: number;
  onRecord: (value: number) => void;
}) {
  const { t } = useI18n();
  const theme = useAppTheme();
  const date = todayKey();
  const [questions] = useState(() => dailyFidelQuestions(date));
  const [started, setStarted] = useState(false);
  const [finished, setFinished] = useState(false);
  const [index, setIndex] = useState(0);
  const [score, setScore] = useState(0);
  const [selected, setSelected] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<'none' | 'correct' | 'wrong'>('none');

  const question = questions[Math.min(index, questions.length - 1)];

  const start = () => {
    setStarted(true);
    setFinished(false);
    setIndex(0);
    setScore(0);
    setSelected(null);
    setFeedback('none');
  };

  const choose = (option: string) => {
    if (!started || finished || selected != null) return;
    setSelected(option);
    if (option === question.correct) {
      const nextScore = score + 1;
      setScore(nextScore);
      setFeedback('correct');
      onRecord(nextScore);
    } else {
      setFeedback('wrong');
    }
  };

  const next = () => {
    if (index + 1 >= questions.length) {
      setFinished(true);
      return;
    }
    setIndex((value) => value + 1);
    setSelected(null);
    setFeedback('none');
  };

  return (
    <Card>
      <View style={styles.header}>
        <Text style={[styles.title, { color: theme.text }]}>{t('games.dailyTitle')}</Text>
        <Pill label={`${t('games.dailyBest')} ${best}`} tone="muted" />
      </View>
      <BodyText muted style={styles.date}>
        {date} · {t('games.dailyBody')}
      </BodyText>
      <View style={styles.stats}>
        <GameStat label={t('games.daily')} value={`${Math.min(index + 1, questions.length)}/${questions.length}`} />
        <GameStat label={t('games.score')} value={score} />
      </View>

      {!started ? (
        <>
          <BodyText muted style={styles.startText}>
            {t('games.pressStart')}
          </BodyText>
          <Button label={t('games.start')} onPress={start} />
        </>
      ) : finished ? (
        <>
          <Text style={[styles.done, { color: theme.text }]}>{t('games.dailyDone')}</Text>
          <Text style={[styles.finalScore, { color: theme.accent }]}>
            {t('games.todaysScore')}: {score}/{questions.length}
          </Text>
          <Button label={t('games.restart')} onPress={start} />
        </>
      ) : (
        <>
          <Text style={[styles.prompt, { color: theme.text }]}>
            {t('games.whichFidel')} “{question.latin}”?
          </Text>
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
          {feedback !== 'none' ? <Button label={t('games.next')} onPress={next} /> : null}
        </>
      )}
    </Card>
  );
}

const styles = StyleSheet.create({
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 8,
  },
  title: { fontSize: 22, fontWeight: '800' },
  date: { fontSize: 12.5, marginBottom: 14 },
  stats: { flexDirection: 'row', gap: 8, marginBottom: 14 },
  startText: { textAlign: 'center', marginVertical: 12 },
  prompt: { fontSize: 23, fontWeight: '700', lineHeight: 32, marginBottom: 12 },
  correct: { fontSize: 17, fontWeight: '800', textAlign: 'center', marginVertical: 5 },
  wrong: { fontSize: 16, fontWeight: '700', textAlign: 'center', marginVertical: 5 },
  done: { fontSize: 24, fontWeight: '800', textAlign: 'center', marginTop: 8 },
  finalScore: { fontSize: 19, fontWeight: '700', textAlign: 'center', marginVertical: 14 },
});
