import { useCallback, useState } from 'react';
import { useFocusEffect } from 'expo-router';
import { Card, PageHeader, Screen, Segmented } from '@/components/ui';
import { DailyQuiz } from '@/components/games/DailyQuiz';
import { FidelQuiz } from '@/components/games/FidelQuiz';
import { SpeedQuiz } from '@/components/games/SpeedQuiz';
import { WordQuiz } from '@/components/games/WordQuiz';
import { todayKey } from '@/data/games';
import { useI18n } from '@/i18n';
import { CoreEngine, type GameScores } from '@/lib/core';

type GameTab = 'fidel' | 'speed' | 'words' | 'daily';

const emptyScores: GameScores = {
  fidelBest: 0,
  speedBest: 0,
  wordsBest: 0,
  dailyBest: 0,
  dailyDate: '',
};

export default function GamesScreen() {
  const { t } = useI18n();
  const [tab, setTab] = useState<GameTab>('fidel');
  const [scores, setScores] = useState<GameScores>(() => {
    try {
      return CoreEngine.getGameScores();
    } catch {
      return emptyScores;
    }
  });

  useFocusEffect(
    useCallback(() => {
      try {
        setScores(CoreEngine.getGameScores());
      } catch {
        // The game can still run in-memory if score storage is unavailable.
      }
      return undefined;
    }, []),
  );

  const record = useCallback(
    (kind: 'fidel' | 'speed' | 'words' | 'daily', value: number, date: string | null) => {
      try {
        setScores(CoreEngine.recordGameScore(kind, value, date));
      } catch {
        // High-score persistence is best-effort; the round result stays valid.
      }
    },
    [],
  );

  const recordFidel = useCallback(
    (value: number) => record('fidel', value, null),
    [record],
  );
  const recordSpeed = useCallback(
    (value: number) => record('speed', value, null),
    [record],
  );
  const recordWords = useCallback(
    (value: number) => record('words', value, null),
    [record],
  );
  const recordDaily = useCallback(
    (value: number) => record('daily', value, todayKey()),
    [record],
  );

  return (
    <Screen>
      <PageHeader title={t('games.title')} subtitle={t('games.subtitle')} />
      <Card>
        <Segmented
          value={tab}
          onChange={setTab}
          options={[
            { label: t('games.fidel'), value: 'fidel' },
            { label: t('games.speed'), value: 'speed' },
            { label: t('games.words'), value: 'words' },
            { label: t('games.daily'), value: 'daily' },
          ]}
        />
      </Card>

      {tab === 'fidel' ? <FidelQuiz best={scores.fidelBest} onRecord={recordFidel} /> : null}
      {tab === 'speed' ? <SpeedQuiz best={scores.speedBest} onRecord={recordSpeed} /> : null}
      {tab === 'words' ? <WordQuiz best={scores.wordsBest} onRecord={recordWords} /> : null}
      {tab === 'daily' ? <DailyQuiz best={scores.dailyBest} onRecord={recordDaily} /> : null}
    </Screen>
  );
}

