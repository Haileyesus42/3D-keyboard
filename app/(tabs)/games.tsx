import { StyleSheet, Text } from 'react-native';
import { BodyText, Card, PageHeader, Pill, Screen } from '@/components/ui';
import { useI18n } from '@/i18n';
import { useAppTheme } from '@/lib/useAppTheme';

export default function GamesScreen() {
  const { t } = useI18n();
  const theme = useAppTheme();
  return (
    <Screen>
      <PageHeader eyebrow={t('games.phase')} title={t('games.title')} />
      <Card>
        <Pill label={t('games.phase')} tone="warning" />
        <Text style={[styles.icon, { color: theme.accent }]}>◆</Text>
        <BodyText muted>{t('games.body')}</BodyText>
      </Card>
    </Screen>
  );
}

const styles = StyleSheet.create({
  icon: { fontSize: 54, textAlign: 'center', marginVertical: 16 },
});
