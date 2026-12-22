import { Ionicons } from '@expo/vector-icons';
import { StyleSheet, Text, View } from 'react-native';
import { useRouter } from 'expo-router';
import { KeyboardDemo } from '@/components/KeyboardDemo';
import { Button, Card, Divider, PageHeader, Screen, SectionTitle } from '@/components/ui';
import { useKeyboardStatus } from '@/hooks/useKeyboardStatus';
import { useI18n } from '@/i18n';
import { CoreEngine } from '@/lib/core';
import { useAppTheme } from '@/lib/useAppTheme';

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

  return (
    <Screen>
      <PageHeader title={t('home.title')} compact />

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

      <Card>
        <SectionTitle>{t('home.tryTitle')}</SectionTitle>
        <KeyboardDemo />
      </Card>

      <View style={styles.footer}>
        <Divider />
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
  statusRow: { flexDirection: 'row', alignItems: 'center', gap: 9, marginBottom: 7 },
  statusLabel: { fontSize: 15, fontWeight: '600' },
  buttonTop: { marginTop: 10 },
  footer: { marginTop: 2 },
});
