import { useEffect, useState } from 'react';
import { Ionicons } from '@expo/vector-icons';
import { StyleSheet, Text, View } from 'react-native';
import { useRouter } from 'expo-router';
import { KeyboardDemo } from '@/components/KeyboardDemo';
import { BodyText, Button, Card, Divider, Screen } from '@/components/ui';
import { useKeyboardStatus } from '@/hooks/useKeyboardStatus';
import { useI18n } from '@/i18n';
import { CoreEngine } from '@/lib/core';
import { useSettings } from '@/lib/settings';
import { fonts } from '@/lib/theme';
import { useAppTheme } from '@/lib/useAppTheme';

function StepHeader({ number, title }: { number: string; title: string }) {
  const theme = useAppTheme();
  return (
    <View style={styles.stepHeader}>
      <View style={[styles.stepBadge, { borderColor: theme.border }]}>
        <Text style={[styles.stepBadgeText, { color: theme.accent }]}>{number}</Text>
      </View>
      <Text style={[styles.stepTitle, { color: theme.text }]}>{title}</Text>
    </View>
  );
}

function StatusLine({
  ready,
  label,
}: {
  ready: boolean;
  label: string;
}) {
  const theme = useAppTheme();
  return (
    <View style={styles.statusLine}>
      <Ionicons
        name={ready ? 'checkmark-circle' : 'ellipse-outline'}
        size={18}
        color={ready ? theme.accent : theme.muted}
      />
      <Text style={[styles.statusText, { color: ready ? theme.accent : theme.muted }]}>{label}</Text>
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
      </View>

      <Card>
        <StepHeader number="1" title={t('home.guide1Title')} />
        <BodyText muted>{t('home.guide1Body')}</BodyText>
        <Button
          label={t('home.openSettings')}
          icon={<Ionicons name="keypad-outline" size={18} color={theme.accentText} />}
          onPress={() => {
            CoreEngine.openKeyboardSettings();
            refresh();
          }}
        />
        <StatusLine
          ready={status.enabled}
          label={status.enabled ? t('onboarding.statusEnabled') : t('home.disabled')}
        />

        <Divider />

        <StepHeader number="2" title={t('home.guide2Title')} />
        <BodyText muted>{t('home.guide2Body')}</BodyText>
        <Button
          label={t('home.chooseKeyboard')}
          kind="secondary"
          icon={<Ionicons name="swap-horizontal-outline" size={18} color={theme.text} />}
          onPress={() => {
            CoreEngine.showKeyboardPicker();
            refresh();
          }}
        />
        <StatusLine
          ready={status.selected}
          label={status.selected ? t('onboarding.statusSelected') : t('home.notSelected')}
        />
        <Text style={[styles.tip, { color: theme.muted }]}>{t('onboarding.tip')}</Text>

        <Divider />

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
  hero: { alignItems: 'center', marginBottom: 22, paddingTop: 8 },
  logo: {
    width: 72,
    height: 72,
    borderRadius: 20,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 14,
  },
  logoText: { fontFamily: fonts.display, fontSize: 40, fontWeight: '700', lineHeight: 48 },
  title: { fontFamily: fonts.display, fontSize: 31, fontWeight: '700', textAlign: 'center', letterSpacing: -0.3 },
  subtitle: { fontSize: 15, lineHeight: 23, textAlign: 'center', marginTop: 10 },
  stepHeader: { flexDirection: 'row', alignItems: 'center', gap: 10, marginBottom: 10 },
  stepBadge: {
    width: 28,
    height: 28,
    borderRadius: 14,
    borderWidth: 1,
    alignItems: 'center',
    justifyContent: 'center',
  },
  stepBadgeText: { fontSize: 13, fontWeight: '800' },
  stepTitle: { fontSize: 17, fontWeight: '700', flex: 1 },
  statusLine: { flexDirection: 'row', alignItems: 'center', gap: 7, marginTop: 7 },
  statusText: { fontSize: 13, fontWeight: '600' },
  tip: { fontSize: 12.5, lineHeight: 18, marginTop: 8 },
  demoBody: { marginBottom: 12 },
  finish: { marginTop: 4 },
});
