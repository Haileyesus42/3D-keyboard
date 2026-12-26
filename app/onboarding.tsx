import { useEffect, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { useRouter } from 'expo-router';
import { KeyboardDemo } from '@/components/KeyboardDemo';
import { SetupSteps } from '@/components/SetupSteps';
import { Button, Screen } from '@/components/ui';
import { useKeyboardStatus } from '@/hooks/useKeyboardStatus';
import { useI18n } from '@/i18n';
import { useSettings } from '@/lib/settings';
import { spacing, type } from '@/lib/theme';
import { useAppTheme } from '@/lib/useAppTheme';

export default function OnboardingScreen() {
  const { t } = useI18n();
  const theme = useAppTheme();
  const router = useRouter();
  const { settings, updateSetting } = useSettings();
  const { status, refresh } = useKeyboardStatus();
  const [finishing, setFinishing] = useState(false);
  const ready = status.enabled && status.selected;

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
    <Screen edges={['top', 'bottom']} contentStyle={styles.content}>
      <View style={styles.hero}>
        <Text style={[styles.glyph, { color: theme.rubric }]} accessibilityElementsHidden importantForAccessibility="no">
          ፊ
        </Text>
        <Text accessibilityRole="header" style={[type.title, { color: theme.text }]}>
          {t('onboarding.title')}
        </Text>
        <Text style={[type.body, { color: theme.muted }]}>{t('onboarding.subtitle')}</Text>
      </View>

      {ready ? (
        <View style={styles.ready}>
          <KeyboardDemo autoFocus ready />
          <Button label={t('onboarding.finish')} onPress={finish} />
        </View>
      ) : (
        <SetupSteps status={status} onAction={refresh} />
      )}

      <View style={styles.footer}>
        {!ready ? <Button label={t('onboarding.skip')} kind="text" onPress={finish} /> : null}
        <Button label={t('onboarding.privacy')} kind="text" onPress={() => router.push('/privacy')} />
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  content: { flexGrow: 1 },
  hero: { paddingTop: spacing.xxl, paddingBottom: spacing.lg, gap: spacing.xs },
  glyph: { fontSize: 56, lineHeight: 72, fontWeight: '700' },
  ready: { gap: spacing.md },
  footer: {
    marginTop: 'auto',
    paddingTop: spacing.xl,
    flexDirection: 'row',
    flexWrap: 'wrap',
    marginLeft: -spacing.sm,
  },
});
