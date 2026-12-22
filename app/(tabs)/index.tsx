import { Ionicons } from '@expo/vector-icons';
import { StyleSheet, Text, View } from 'react-native';
import { useRouter } from 'expo-router';
import { KeyboardDemo } from '@/components/KeyboardDemo';
import { BodyText, Button, Card, Divider, PageHeader, Screen, SectionTitle } from '@/components/ui';
import { useKeyboardStatus } from '@/hooks/useKeyboardStatus';
import { useI18n } from '@/i18n';
import { CoreEngine } from '@/lib/core';
import { useAppTheme } from '@/lib/useAppTheme';

function GuideStep({ number, title }: { number: string; title: string }) {
  const theme = useAppTheme();
  return (
    <View style={styles.step}>
      <View style={[styles.stepNumber, { borderColor: theme.border }]}>
        <Text style={[styles.stepNumberText, { color: theme.accent }]}>{number}</Text>
      </View>
      <Text style={[styles.stepTitle, { color: theme.text }]}>{title}</Text>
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
      <PageHeader title={t('home.title')} subtitle={t('home.subtitle')} compact />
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
          <GuideStep number="1" title={t('home.guide1Title')} />
          <GuideStep number="2" title={t('home.guide2Title')} />
          <GuideStep number="3" title={t('home.guide3Title')} />
          <Button
            label={t('home.reviewGuide')}
            kind="quiet"
            onPress={() => router.push('/onboarding')}
          />
        </Card>
      ) : null}

      <Card>
        <SectionTitle>{t('home.tryTitle')}</SectionTitle>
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
  meta: { fontSize: 12.5, fontWeight: '600', letterSpacing: 0.3, marginTop: -6, marginBottom: 16 },
  statusRow: { flexDirection: 'row', alignItems: 'center', gap: 9, marginBottom: 7 },
  statusLabel: { fontSize: 15, fontWeight: '600' },
  buttonTop: { marginTop: 10 },
  step: { flexDirection: 'row', alignItems: 'center', gap: 12, marginBottom: 12 },
  stepNumber: {
    width: 26,
    height: 26,
    borderRadius: 13,
    borderWidth: 1,
    alignItems: 'center',
    justifyContent: 'center',
  },
  stepNumberText: { fontSize: 12, fontWeight: '800' },
  stepTitle: { fontSize: 14.5, fontWeight: '700', flex: 1 },
  footer: { marginTop: 2 },
  footerRow: { flexDirection: 'row', alignItems: 'flex-start', gap: 9 },
  footerText: { flex: 1, fontSize: 13, lineHeight: 19 },
});
