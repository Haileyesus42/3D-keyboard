import { useCallback, useState } from 'react';
import { Ionicons } from '@expo/vector-icons';
import { StyleSheet, Text, View } from 'react-native';
import { useFocusEffect, useRouter } from 'expo-router';
import {
  Button,
  Card,
  PageHeader,
  Screen,
  SectionTitle,
  Segmented,
  ToggleRow,
} from '@/components/ui';
import { useI18n } from '@/i18n';
import { CoreEngine } from '@/lib/core';
import { useSettings } from '@/lib/settings';
import { useAppTheme } from '@/lib/useAppTheme';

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
    updateSetting(
      'keyHeightDp',
      Math.min(64, Math.max(40, settings.keyHeightDp + delta)),
    );
  };

  return (
    <Screen>
      <PageHeader title={t('settings.title')} />

      <Card>
        <SectionTitle>{t('settings.appearance')}</SectionTitle>
        <Text style={[styles.fieldLabel, { color: theme.muted }]}>{t('settings.theme')}</Text>
        <Segmented
          value={settings.theme}
          onChange={(value) => updateSetting('theme', value)}
          options={[
            { label: t('settings.system'), value: 'system' },
            { label: t('settings.light'), value: 'light' },
            { label: t('settings.dark'), value: 'dark' },
          ]}
        />
        <Text style={[styles.fieldLabel, styles.spaced, { color: theme.muted }]}>
          {t('settings.language')}
        </Text>
        <Segmented
          value={settings.appLanguage}
          onChange={(value) => updateSetting('appLanguage', value)}
          options={[
            { label: t('settings.systemLanguage'), value: 'system' },
            { label: t('settings.amharic'), value: 'am' },
            { label: t('settings.english'), value: 'en' },
          ]}
        />
      </Card>

      <Card>
        <SectionTitle>{t('settings.keyboard')}</SectionTitle>
        <View style={styles.heightRow}>
          <View style={styles.heightText}>
            <Text style={[styles.rowLabel, { color: theme.text }]}>{t('settings.keyHeight')}</Text>
            <Text style={[styles.rowDescription, { color: theme.muted }]}>
              {settings.keyHeightDp} {t('settings.keyHeightUnit')}
            </Text>
          </View>
          <Button
            label="−"
            kind="secondary"
            accessibilityLabel={t('settings.decrease')}
            onPress={() => setHeight(-4)}
            disabled={settings.keyHeightDp <= 40}
            style={styles.stepButton}
          />
          <Button
            label="+"
            kind="secondary"
            accessibilityLabel={t('settings.increase')}
            onPress={() => setHeight(4)}
            disabled={settings.keyHeightDp >= 64}
            style={styles.stepButton}
          />
        </View>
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
        <ToggleRow
          label={t('settings.learning')}
          description={t('settings.learningHint')}
          value={settings.learning}
          onValueChange={(value) => updateSetting('learning', value)}
        />
        <ToggleRow
          label={t('settings.suggestions')}
          value={settings.suggestions}
          onValueChange={(value) => updateSetting('suggestions', value)}
        />
        <ToggleRow
          label={t('settings.autocorrect')}
          value={settings.autocorrect}
          onValueChange={(value) => updateSetting('autocorrect', value)}
        />
        <ToggleRow
          label={t('settings.comma')}
          value={settings.commaToFidel}
          onValueChange={(value) => updateSetting('commaToFidel', value)}
        />
      </Card>

      <Card>
        <SectionTitle>{t('settings.data')}</SectionTitle>
        <Button
          label={`${t('settings.memory')}${memoryCount == null ? '' : ` · ${memoryCount} ${memoryCount === 1 ? t('memory.word') : t('memory.words')}`}`}
          kind="secondary"
          icon={<Ionicons name="lock-closed-outline" size={18} color={theme.text} />}
          onPress={() => router.push('/memory')}
        />
        <Button
          label={t('settings.keyboardSettings')}
          kind="secondary"
          icon={<Ionicons name="keypad-outline" size={18} color={theme.text} />}
          onPress={() => CoreEngine.openKeyboardSettings()}
        />
        <Button
          label={t('settings.privacy')}
          kind="secondary"
          icon={<Ionicons name="shield-checkmark-outline" size={18} color={theme.text} />}
          onPress={() => router.push('/privacy')}
        />
        <Text style={[styles.version, { color: theme.muted }]}>
          {t('settings.version')} 1.3.0
        </Text>
      </Card>
    </Screen>
  );
}

const styles = StyleSheet.create({
  fieldLabel: { fontSize: 11.5, fontWeight: '700', marginBottom: 5, letterSpacing: 0.3 },
  spaced: { marginTop: 12 },
  heightRow: { flexDirection: 'row', alignItems: 'center', gap: 8, marginBottom: 6 },
  heightText: { flex: 1 },
  rowLabel: { fontSize: 14.5, fontWeight: '600' },
  rowDescription: { fontSize: 12, marginTop: 2 },
  stepButton: { minWidth: 50, paddingHorizontal: 10 },
  version: { fontSize: 12, marginTop: 10, textAlign: 'center' },
});
