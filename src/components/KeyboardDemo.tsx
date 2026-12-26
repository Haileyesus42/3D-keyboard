import { useEffect, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { CandidateChip, TextField } from '@/components/ui';
import { useI18n } from '@/i18n';
import { CoreEngine } from '@/lib/core';
import { spacing, type } from '@/lib/theme';
import { useAppTheme } from '@/lib/useAppTheme';

const LATIN = /[A-Za-z]/;
const FIDEL = /[\u1200-\u137F]/;

/**
 * A place to try typing. With Fidel active the field fills with Fidel as you
 * type; with another keyboard, Latin text gets tappable Fidel readings below.
 * Once Fidel is [ready], a line below says where the Fidel keys are.
 */
export function KeyboardDemo({ autoFocus = false, ready = false }: { autoFocus?: boolean; ready?: boolean }) {
  const theme = useAppTheme();
  const { t } = useI18n();
  const [text, setText] = useState('');
  const [result, setResult] = useState<{ text: string; candidates: string[]; failed: boolean }>({
    text: '',
    candidates: [],
    failed: false,
  });

  // Tapping a reading replaces the whole field, so it is only offered for
  // text typed entirely in Latin; it can never wipe Fidel already written.
  const latin = LATIN.test(text) && !FIDEL.test(text);

  useEffect(() => {
    let alive = true;
    if (!latin) {
      return () => {
        alive = false;
      };
    }
    CoreEngine.transliterate(text, undefined, 3)
      .then((candidates) => {
        if (alive) setResult({ text, candidates, failed: false });
      })
      .catch(() => {
        if (alive) setResult({ text, candidates: [], failed: true });
      });
    return () => {
      alive = false;
    };
  }, [text, latin]);

  const active = latin && result.text === text ? result : null;

  return (
    <View>
      <TextField
        label={t('home.tryTitle')}
        value={text}
        onChangeText={setText}
        placeholder={t('demo.placeholder')}
        multiline
        autoFocus={autoFocus}
        inputStyle={styles.input}
      />
      {active?.failed ? (
        <Text style={[type.secondary, styles.message, { color: theme.danger }]}>{t('demo.error')}</Text>
      ) : active && active.candidates.length > 0 ? (
        <View style={styles.candidates} accessibilityLabel={t('demo.candidates')}>
          {active.candidates.map((candidate) => (
            <CandidateChip key={candidate} label={candidate} onPress={() => setText(candidate)} />
          ))}
        </View>
      ) : ready ? (
        <Text style={[type.secondary, styles.message, { color: theme.muted }]}>{t('demo.hint')}</Text>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  input: { fontSize: 20, lineHeight: 30, minHeight: 120 },
  message: { marginTop: spacing.xs },
  candidates: { flexDirection: 'row', flexWrap: 'wrap', gap: spacing.xs, marginTop: spacing.sm },
});
