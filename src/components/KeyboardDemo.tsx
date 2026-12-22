import { useEffect, useState } from 'react';
import { StyleSheet, Text, TextInput, View } from 'react-native';
import { CandidateChip } from '@/components/ui';
import { useI18n } from '@/i18n';
import { CoreEngine } from '@/lib/core';
import { useAppTheme } from '@/lib/useAppTheme';

export function KeyboardDemo() {
  const theme = useAppTheme();
  const { t } = useI18n();
  const [text, setText] = useState('');
  const [focused, setFocused] = useState(false);
  const [result, setResult] = useState<{
    text: string;
    candidates: string[];
    failed: boolean;
  }>({ text: '', candidates: [], failed: false });

  useEffect(() => {
    let alive = true;
    if (!text.trim()) {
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
  }, [text]);

  const active = text.trim() && result.text === text ? result : null;
  const candidates = active?.candidates ?? [];
  const failed = active?.failed ?? false;

  return (
    <View>
      <TextInput
        value={text}
        onChangeText={setText}
        onFocus={() => setFocused(true)}
        onBlur={() => setFocused(false)}
        placeholder={t('demo.placeholder')}
        placeholderTextColor={theme.muted}
        autoCapitalize="none"
        autoCorrect={false}
        spellCheck={false}
        style={[
          styles.input,
          {
            color: theme.text,
            backgroundColor: theme.input,
            borderColor: focused ? theme.focus : theme.border,
          },
        ]}
        accessibilityLabel={t('home.tryTitle')}
      />
      <View style={styles.resultHeader}>
        <Text style={[styles.label, { color: theme.muted }]}>{t('demo.candidates')}</Text>
        {candidates.length > 0 ? (
          <Text style={[styles.count, { color: theme.muted }]}>{candidates.length}</Text>
        ) : null}
      </View>
      {failed ? (
        <Text style={[styles.message, { color: theme.danger }]}>{t('demo.error')}</Text>
      ) : candidates.length === 0 ? (
        <Text style={[styles.message, { color: theme.muted }]}>
          {text.trim() ? t('demo.emptyAfter') : t('demo.empty')}
        </Text>
      ) : (
        <>
          <View style={styles.candidates}>
            {candidates.map((candidate) => (
              <CandidateChip
                key={candidate}
                label={candidate}
                onPress={() => setText(candidate)}
              />
            ))}
          </View>
          <Text style={[styles.hint, { color: theme.muted }]}>{t('demo.hint')}</Text>
        </>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  input: {
    minHeight: 56,
    borderWidth: 1,
    borderRadius: 15,
    paddingHorizontal: 14,
    paddingVertical: 12,
    fontSize: 19,
    marginBottom: 14,
  },
  resultHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 8,
  },
  label: { fontSize: 11.5, fontWeight: '800', letterSpacing: 0.8, textTransform: 'uppercase' },
  count: { fontSize: 12, fontWeight: '700' },
  message: { fontSize: 14, lineHeight: 21 },
  candidates: { flexDirection: 'row', flexWrap: 'wrap' },
  hint: { fontSize: 12.5, marginTop: 2 },
});
