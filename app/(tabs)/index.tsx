import { StyleSheet, Text, View } from 'react-native';
import { useRouter } from 'expo-router';
import { KeyboardDemo } from '@/components/KeyboardDemo';
import { BodyText, Button, Card, PageHeader, Pill, Screen, SectionTitle } from '@/components/ui';
import { useKeyboardStatus } from '@/hooks/useKeyboardStatus';
import { useI18n } from '@/i18n';
import { CoreEngine } from '@/lib/core';
import { useAppTheme } from '@/lib/useAppTheme';

function GuideStep({
  number,
  title,
  body,
}: {
  number: string;
  title: string;
  body: string;
}) {
  const theme = useAppTheme();
  return (
    <View style={styles.step}>
      <View style={[styles.stepNumber, { backgroundColor: theme.accentSoft }]}>
        <Text style={[styles.stepNumberText, { color: theme.accent }]}>{number}</Text>
      </View>
      <View style={styles.stepText}>
        <Text style={[styles.stepTitle, { color: theme.text }]}>{title}</Text>
        <Text style={[styles.stepBody, { color: theme.muted }]}>{body}</Text>
      </View>
    </View>
  );
}

export default function HomeScreen() {
  const { t } = useI18n();
  const theme = useAppTheme();
  const router = useRouter();
  const { status, refresh } = useKeyboardStatus();

  return (
    <Screen>
      <PageHeader
        eyebrow={t('home.eyebrow')}
        title={`${t('home.title')}\n${t('home.titleLine2')}`}
        subtitle={t('home.subtitle')}
      />

      <View style={styles.pillRow}>
        <Pill label={t('home.offline')} />
        <Pill label={t('home.noAds')} tone="muted" />
        <Pill label={t('home.noTracking')} tone="muted" />
      </View>

      <Card>
        <SectionTitle>{t('home.status')}</SectionTitle>
        <View style={styles.statusRow}>
          <View style={[styles.dot, { backgroundColor: status.enabled ? theme.accent : theme.border }]} />
          <Text style={[styles.statusLabel, { color: theme.text }]}>
            {status.enabled ? t('home.enabled') : t('home.disabled')}
          </Text>
        </View>
        <View style={styles.statusRow}>
          <View style={[styles.dot, { backgroundColor: status.selected ? theme.accent : theme.border }]} />
          <Text style={[styles.statusLabel, { color: theme.text }]}>
            {status.selected ? t('home.selected') : t('home.notSelected')}
          </Text>
        </View>
        <Button
          label={t('home.openSettings')}
          icon="⌨"
          onPress={() => {
            CoreEngine.openKeyboardSettings();
            refresh();
          }}
          style={styles.buttonTop}
        />
        <Button
          label={t('home.chooseKeyboard')}
          kind="secondary"
          onPress={() => {
            CoreEngine.showKeyboardPicker();
            refresh();
          }}
        />
      </Card>

      <Card>
        <SectionTitle>{t('home.guideTitle')}</SectionTitle>
        <GuideStep number="1" title={t('home.guide1Title')} body={t('home.guide1Body')} />
        <GuideStep number="2" title={t('home.guide2Title')} body={t('home.guide2Body')} />
        <GuideStep number="3" title={t('home.guide3Title')} body={t('home.guide3Body')} />
        <Button
          label={t('home.reviewGuide')}
          kind="quiet"
          onPress={() => router.push('/onboarding')}
        />
      </Card>

      <Card>
        <SectionTitle>{t('home.tryTitle')}</SectionTitle>
        <BodyText muted style={styles.demoBody}>
          {t('home.tryBody')}
        </BodyText>
        <KeyboardDemo />
      </Card>

      <Card tone="alt">
        <BodyText muted>{t('home.privacyNote')}</BodyText>
        <Button
          label={t('settings.privacy')}
          kind="quiet"
          onPress={() => router.push('/privacy')}
        />
        <Text style={[styles.phaseNote, { color: theme.muted }]}>{t('home.phaseNote')}</Text>
      </Card>
    </Screen>
  );
}

const styles = StyleSheet.create({
  pillRow: { flexDirection: 'row', flexWrap: 'wrap', gap: 8, marginBottom: 16 },
  statusRow: { flexDirection: 'row', alignItems: 'center', gap: 9, marginBottom: 8 },
  dot: { width: 10, height: 10, borderRadius: 5 },
  statusLabel: { fontSize: 15, fontWeight: '600' },
  buttonTop: { marginTop: 8 },
  step: { flexDirection: 'row', gap: 12, marginBottom: 14 },
  stepNumber: {
    width: 30,
    height: 30,
    borderRadius: 15,
    alignItems: 'center',
    justifyContent: 'center',
    marginTop: 1,
  },
  stepNumberText: { fontSize: 14, fontWeight: '800' },
  stepText: { flex: 1 },
  stepTitle: { fontSize: 15, fontWeight: '700', marginBottom: 3 },
  stepBody: { fontSize: 13, lineHeight: 19 },
  demoBody: { marginBottom: 12, fontSize: 13.5 },
  phaseNote: { fontSize: 12, marginTop: 8, lineHeight: 18 },
});
