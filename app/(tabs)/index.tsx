import { Ionicons } from '@expo/vector-icons';
import { StyleSheet, Text, View } from 'react-native';
import { useRouter } from 'expo-router';
import { KeyboardDemo } from '@/components/KeyboardDemo';
import { BodyText, Button, Card, Divider, PageHeader, Screen, SectionTitle } from '@/components/ui';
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
      <View style={[styles.stepNumber, { borderColor: theme.border }]}>
        <Text style={[styles.stepNumberText, { color: theme.accent }]}>{number}</Text>
      </View>
      <View style={styles.stepText}>
        <Text style={[styles.stepTitle, { color: theme.text }]}>{title}</Text>
        <Text style={[styles.stepBody, { color: theme.muted }]}>{body}</Text>
      </View>
    </View>
  );
}

function StatusRow({ ready, label }: { ready: boolean; label: string }) {
  const theme = useAppTheme();
  return (
    <View style={styles.statusRow}>
      <Ionicons
        name={ready ? 'checkmark-circle' : 'ellipse-outline'}
        size={20}
        color={ready ? theme.accent : theme.muted}
      />
      <Text style={[styles.statusLabel, { color: theme.text }]}>{label}</Text>
    </View>
  );
}

export default function HomeScreen() {
  const { t } = useI18n();
  const theme = useAppTheme();
  const router = useRouter();
  const { status, refresh } = useKeyboardStatus();
  const ready = status.enabled && status.selected;

  return (
    <Screen>
      <PageHeader
        title={`${t('home.title')}\n${t('home.titleLine2')}`}
        subtitle={t('home.subtitle')}
      />
      <Text style={[styles.meta, { color: theme.muted }]}>
        {t('home.offline')} · {t('home.noAds')} · {t('home.noTracking')}
      </Text>

      <Card>
        <SectionTitle>{t('home.status')}</SectionTitle>
        <StatusRow ready={status.enabled} label={status.enabled ? t('home.enabled') : t('home.disabled')} />
        <StatusRow
          ready={status.selected}
          label={status.selected ? t('home.selected') : t('home.notSelected')}
        />
        <Button
          label={t('home.openSettings')}
          icon={<Ionicons name="keypad-outline" size={18} color={theme.accentText} />}
          onPress={() => {
            CoreEngine.openKeyboardSettings();
            refresh();
          }}
          style={styles.buttonTop}
        />
        <Button
          label={t('home.chooseKeyboard')}
          kind="secondary"
          icon={<Ionicons name="swap-horizontal-outline" size={18} color={theme.text} />}
          onPress={() => {
            CoreEngine.showKeyboardPicker();
            refresh();
          }}
        />
      </Card>

      {!ready ? (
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
      ) : null}

      <Card>
        <SectionTitle>{t('home.tryTitle')}</SectionTitle>
        <BodyText muted style={styles.demoBody}>
          {t('home.tryBody')}
        </BodyText>
        <KeyboardDemo />
      </Card>

      <View style={styles.footer}>
        <Divider />
        <View style={styles.footerRow}>
          <Ionicons name="shield-checkmark-outline" size={19} color={theme.accent} />
          <BodyText muted style={styles.footerText}>
            {t('home.privacyNote')}
          </BodyText>
        </View>
        <Button
          label={t('settings.privacy')}
          kind="quiet"
          onPress={() => router.push('/privacy')}
        />
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  meta: { fontSize: 12.5, fontWeight: '600', letterSpacing: 0.3, marginTop: -8, marginBottom: 18 },
  statusRow: { flexDirection: 'row', alignItems: 'center', gap: 9, marginBottom: 7 },
  statusLabel: { fontSize: 15, fontWeight: '600' },
  buttonTop: { marginTop: 10 },
  step: { flexDirection: 'row', gap: 12, marginBottom: 16 },
  stepNumber: {
    width: 30,
    height: 30,
    borderRadius: 15,
    borderWidth: 1,
    alignItems: 'center',
    justifyContent: 'center',
    marginTop: 1,
  },
  stepNumberText: { fontSize: 13, fontWeight: '800' },
  stepText: { flex: 1 },
  stepTitle: { fontSize: 15, fontWeight: '700', marginBottom: 3 },
  stepBody: { fontSize: 13, lineHeight: 19 },
  demoBody: { marginBottom: 12, fontSize: 13.5 },
  footer: { marginTop: 2 },
  footerRow: { flexDirection: 'row', alignItems: 'flex-start', gap: 9 },
  footerText: { flex: 1, fontSize: 13, lineHeight: 19 },
});
