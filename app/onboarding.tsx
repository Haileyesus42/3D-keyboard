import { useEffect, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { useRouter } from 'expo-router';
import { KeyboardDemo } from '@/components/KeyboardDemo';
import { BodyText, Button, Card, Pill, Screen } from '@/components/ui';
import { useKeyboardStatus } from '@/hooks/useKeyboardStatus';
import { useI18n } from '@/i18n';
import { CoreEngine } from '@/lib/core';
import { useSettings } from '@/lib/settings';
import { useAppTheme } from '@/lib/useAppTheme';

function StepHeader({ number, title }: { number: string; title: string }) {
  const theme = useAppTheme();
  return (
    <View style={styles.stepHeader}>
      <View style={[styles.stepBadge, { backgroundColor: theme.accentSoft }]}>
        <Text style={[styles.stepBadgeText, { color: theme.accent }]}>{number}</Text>
      </View>
      <Text style={[styles.stepTitle, { color: theme.text }]}>{title}</Text>
    </View>
  );
}

export default function OnboardingScreen() {
  const { t } = useI18n();
  const theme = useAppTheme();
  const router = useRouter();
  const { settings, updateSetting } = useSettings();
  const { status, refresh } = useKeyboardStatus();
  const [finishing, setFinishing] = useState(false);

  useEffect(() => {
    if (finishing && settings.onboardingDone) {
      router.replace('/(tabs)');
    }
  }, [finishing, router, settings.onboardingDone]);

  const finish = () => {
    setFinishing(true);
    updateSetting('onboardingDone', true);
  };

  return (
    <Screen edges={['top', 'bottom']}>
      <View style={styles.hero}>
        <View style={[styles.logo, { backgroundColor: theme.accent }]}>
          <Text style={[styles.logoText, { color: theme.accentText }]}>ፊ</Text>
        </View>
        <Text style={[styles.title, { color: theme.text }]}>{t('onboarding.title')}</Text>
        <Text style={[styles.subtitle, { color: theme.muted }]}>{t('onboarding.subtitle')}</Text>
        <View style={styles.pillRow}>
          <Pill label={t('home.offline')} />
          <Pill label={t('home.noAds')} tone="muted" />
          <Pill label={t('home.noTracking')} tone="muted" />
        </View>
      </View>

      <Card>
        <StepHeader number="1" title={t('home.guide1Title')} />
        <BodyText muted>{t('home.guide1Body')}</BodyText>
        <Button
          label={t('home.openSettings')}
          icon="⌨"
          onPress={() => {
            CoreEngine.openKeyboardSettings();
            refresh();
          }}
        />
        <View style={styles.statusLine}>
          <View style={[styles.dot, { backgroundColor: status.enabled ? theme.accent : theme.border }]} />
          <Text style={[styles.statusText, { color: theme.muted }]}>
            {status.enabled ? t('onboarding.statusEnabled') : t('home.disabled')}
          </Text>
        </View>
      </Card>

      <Card>
        <StepHeader number="2" title={t('home.guide2Title')} />
        <BodyText muted>{t('home.guide2Body')}</BodyText>
        <Button
          label={t('home.chooseKeyboard')}
          kind="secondary"
          icon="⇄"
          onPress={() => {
            CoreEngine.showKeyboardPicker();
            refresh();
          }}
        />
        <View style={styles.statusLine}>
          <View style={[styles.dot, { backgroundColor: status.selected ? theme.accent : theme.border }]} />
          <Text style={[styles.statusText, { color: theme.muted }]}>
            {status.selected ? t('onboarding.statusSelected') : t('home.notSelected')}
          </Text>
        </View>
        <Text style={[styles.tip, { color: theme.muted }]}>{t('onboarding.tip')}</Text>
      </Card>

      <Card>
        <StepHeader number="3" title={t('home.guide3Title')} />
        <BodyText muted style={styles.demoBody}>
          {t('home.tryBody')}
        </BodyText>
        <KeyboardDemo />
      </Card>

      <Button label={t('onboarding.finish')} onPress={finish} style={styles.finish} />
      <Button
        label={t('onboarding.skip')}
        kind="quiet"
        onPress={() => {
          setFinishing(true);
          updateSetting('onboardingDone', true);
        }}
      />
      <Button
        label={t('onboarding.privacy')}
        kind="quiet"
        onPress={() => router.push('/privacy')}
      />
    </Screen>
  );
}

const styles = StyleSheet.create({
  hero: { alignItems: 'center', marginBottom: 20, paddingTop: 8 },
  logo: { width: 74, height: 74, borderRadius: 24, alignItems: 'center', justifyContent: 'center', marginBottom: 14 },
  logoText: { fontSize: 40, fontWeight: '800', lineHeight: 48 },
  title: { fontSize: 30, fontWeight: '800', textAlign: 'center' },
  subtitle: { fontSize: 15, lineHeight: 23, textAlign: 'center', marginTop: 10, marginBottom: 14 },
  pillRow: { flexDirection: 'row', flexWrap: 'wrap', gap: 8, justifyContent: 'center' },
  stepHeader: { flexDirection: 'row', alignItems: 'center', gap: 10, marginBottom: 10 },
  stepBadge: { width: 28, height: 28, borderRadius: 14, alignItems: 'center', justifyContent: 'center' },
  stepBadgeText: { fontSize: 13, fontWeight: '800' },
  stepTitle: { fontSize: 17, fontWeight: '700', flex: 1 },
  statusLine: { flexDirection: 'row', alignItems: 'center', gap: 8, marginTop: 7 },
  dot: { width: 9, height: 9, borderRadius: 5 },
  statusText: { fontSize: 13, fontWeight: '600' },
  tip: { fontSize: 12.5, lineHeight: 18, marginTop: 8 },
  demoBody: { marginBottom: 12 },
  finish: { marginTop: 4 },
});
