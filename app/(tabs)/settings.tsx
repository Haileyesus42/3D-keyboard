import { useCallback, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import Constants from 'expo-constants';
import { useFocusEffect, useRouter } from 'expo-router';
import {
  Icon,
  IconButton,
  PageHeader,
  Row,
  Screen,
  Section,
  Segmented,
  ToggleRow,
} from '@/components/ui';
import { KeyboardStylePicker } from '@/components/KeyboardStylePicker';
import { useI18n } from '@/i18n';
import type { TranslationKey } from '@/i18n/strings';
import { CoreEngine, type KeyboardLanguage } from '@/lib/core';
import { useSettings } from '@/lib/settings';
import { spacing, type } from '@/lib/theme';
import { useAppTheme } from '@/lib/useAppTheme';

const MIN_HEIGHT = 40;
const MAX_HEIGHT = 72;

function sizeName(heightDp: number): TranslationKey {
  if (heightDp <= 48) return 'settings.sizeSmall';
  if (heightDp <= 56) return 'settings.sizeMedium';
  if (heightDp <= 64) return 'settings.sizeLarge';
  return 'settings.sizeXLarge';
}

function ChoiceField({ label, children }: { label: string; children: React.ReactNode }) {
  const theme = useAppTheme();
  return (
    <View style={styles.choice}>
      <Text style={[type.body, { color: theme.text }]}>{label}</Text>
      {children}
    </View>
  );
}

export default function SettingsScreen() {
  const { t } = useI18n();
  const theme = useAppTheme();
  const router = useRouter();
  const { settings, updateSetting } = useSettings();
  const [memoryCount, setMemoryCount] = useState<number | null>(null);

  useFocusEffect(
    useCallback(() => {
      let alive = true;
      CoreEngine.listMemory()
        .then((records) => {
          if (alive) setMemoryCount(records.length);
        })
        .catch(() => undefined);
      return () => {
        alive = false;
      };
    }, []),
  );

  const setHeight = (delta: number) => {
    updateSetting('keyHeightDp', Math.min(MAX_HEIGHT, Math.max(MIN_HEIGHT, settings.keyHeightDp + delta)));
  };

  const version = Constants.expoConfig?.version;

  // The keyboard's own order; the list below shows the common languages first.
  const toggleLanguage = (code: KeyboardLanguage, on: boolean) => {
    const order: KeyboardLanguage[] = ['am', 'ti', 'fidel', 'om', 'en'];
    const next = order.filter((item) => (item === code ? on : settings.languages.includes(item)));
    // The globe always needs one language to type in.
    if (next.length > 0) updateSetting('languages', next);
  };

  return (
    <Screen>
      <PageHeader title={t('settings.title')} />

      <Section label={t('settings.keyboard')} style={styles.first}>
        <KeyboardStylePicker
          label={t('settings.keyboardLook')}
          value={settings.keyboardStyle}
          onChange={(value) => updateSetting('keyboardStyle', value)}
          options={[
            { value: 'default', label: t('settings.lookPlain') },
            { value: 'raised', label: t('settings.lookRaised') },
            { value: 'genna', label: t('settings.lookGenna') },
          ]}
        />
        <Row
          title={t('settings.keyHeight')}
          subtitle={t(sizeName(settings.keyHeightDp))}
          trailing={
            <View style={[styles.stepper, { borderColor: theme.border }]}>
              <IconButton
                name="minus"
                tone="text"
                label={t('settings.decrease')}
                onPress={() => setHeight(-4)}
                disabled={settings.keyHeightDp <= MIN_HEIGHT}
              />
              <View style={[styles.stepperRule, { backgroundColor: theme.border }]} />
              <IconButton
                name="plus"
                tone="text"
                label={t('settings.increase')}
                onPress={() => setHeight(4)}
                disabled={settings.keyHeightDp >= MAX_HEIGHT}
              />
            </View>
          }
        />
        <ToggleRow
          label={t('settings.suggestions')}
          description={t('settings.suggestionsHint')}
          value={settings.suggestions}
          onValueChange={(value) => updateSetting('suggestions', value)}
        />
        <ToggleRow
          label={t('settings.learning')}
          description={t('settings.learningHint')}
          value={settings.learning}
          onValueChange={(value) => updateSetting('learning', value)}
        />
        <ToggleRow
          label={t('settings.clipboard')}
          description={t('settings.clipboardHint')}
          value={settings.clipboard}
          onValueChange={(value) => updateSetting('clipboard', value)}
        />
        <ToggleRow
          label={t('settings.comma')}
          description={t('settings.commaHint')}
          value={settings.commaToFidel}
          onValueChange={(value) => updateSetting('commaToFidel', value)}
        />
        <ToggleRow
          label={t('settings.autocorrect')}
          description={t('settings.autocorrectHint')}
          value={settings.autocorrect}
          onValueChange={(value) => updateSetting('autocorrect', value)}
        />
        <ToggleRow
          label={t('settings.keySound')}
          value={settings.sound}
          onValueChange={(value) => updateSetting('sound', value)}
        />
        <ToggleRow
          label={t('settings.vibration')}
          value={settings.vibration}
          onValueChange={(value) => updateSetting('vibration', value)}
        />
      </Section>

      <Section label={t('settings.languages')}>
        <Text style={[type.caption, styles.hint, { color: theme.muted }]}>{t('settings.languagesHint')}</Text>
        {LANGUAGE_OPTIONS.map((option) => (
          <ToggleRow
            key={option.code}
            label={t(option.label)}
            description={option.hint ? t(option.hint) : undefined}
            value={settings.languages.includes(option.code)}
            onValueChange={(on) => toggleLanguage(option.code, on)}
          />
        ))}
      </Section>

      <Section label={t('settings.appearance')}>
        <ChoiceField label={t('settings.theme')}>
          <Segmented
            accessibilityLabel={t('settings.theme')}
            value={settings.theme}
            onChange={(value) => updateSetting('theme', value)}
            options={[
              { label: t('settings.system'), value: 'system' },
              { label: t('settings.light'), value: 'light' },
              { label: t('settings.dark'), value: 'dark' },
            ]}
          />
        </ChoiceField>
        <ChoiceField label={t('settings.language')}>
          <Segmented
            accessibilityLabel={t('settings.language')}
            value={settings.appLanguage}
            onChange={(value) => updateSetting('appLanguage', value)}
            options={[
              { label: t('settings.systemLanguage'), value: 'system' },
              { label: 'አማርኛ', value: 'am' },
              { label: 'English', value: 'en' },
            ]}
          />
        </ChoiceField>
      </Section>

      <Section label={t('settings.data')}>
        <Row
          icon="lock-outline"
          title={t('settings.memory')}
          value={memoryCount == null ? undefined : String(memoryCount)}
          chevron
          onPress={() => router.push('/memory')}
        />
        <Row
          icon="keyboard-settings-outline"
          title={t('settings.keyboardSettings')}
          trailing={<Icon name="open-in-new" size={20} color={theme.muted} />}
          onPress={() => CoreEngine.openKeyboardSettings()}
        />
        <Row
          icon="shield-check-outline"
          title={t('settings.privacy')}
          chevron
          onPress={() => router.push('/privacy')}
        />
      </Section>

      {version ? (
        <Text style={[type.caption, styles.version, { color: theme.muted }]}>
          Fidel {version}
        </Text>
      ) : null}
      <Text style={[type.caption, styles.credit, { color: theme.muted }]}>{t('settings.wordListCredit')}</Text>
    </Screen>
  );
}

const LANGUAGE_OPTIONS: { code: KeyboardLanguage; label: TranslationKey; hint?: TranslationKey }[] = [
  { code: 'am', label: 'settings.langAmharic', hint: 'settings.langAmharicHint' },
  { code: 'fidel', label: 'settings.langFidel', hint: 'settings.langFidelHint' },
  { code: 'en', label: 'settings.langEnglish' },
  { code: 'ti', label: 'settings.langTigrinya' },
  { code: 'om', label: 'settings.langOromo' },
];

const styles = StyleSheet.create({
  first: { marginTop: spacing.xs },
  hint: { paddingBottom: spacing.xs },
  choice: { paddingVertical: spacing.sm, gap: spacing.xs },
  stepper: {
    flexDirection: 'row',
    alignItems: 'center',
    borderWidth: 1,
    borderRadius: 24,
    height: 44,
    overflow: 'hidden',
  },
  stepperRule: { width: 1, height: 24 },
  version: { marginTop: spacing.lg },
  credit: { marginTop: spacing.xxs },
});
