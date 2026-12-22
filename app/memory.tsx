import { useCallback, useState } from 'react';
import { Alert, StyleSheet, Text, View } from 'react-native';
import { useFocusEffect, useRouter } from 'expo-router';
import {
  BodyText,
  Button,
  Card,
  LabeledInput,
  Pill,
  Screen,
  SectionTitle,
  Segmented,
} from '@/components/ui';
import { useI18n } from '@/i18n';
import { CoreEngine, type MemoryLanguage, type MemoryRecord } from '@/lib/core';
import { useAppTheme } from '@/lib/useAppTheme';

export default function MemoryScreen() {
  const { t } = useI18n();
  const theme = useAppTheme();
  const router = useRouter();
  const [records, setRecords] = useState<MemoryRecord[]>([]);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [latin, setLatin] = useState('');
  const [fidel, setFidel] = useState('');
  const [count, setCount] = useState('1');
  const [language, setLanguage] = useState<MemoryLanguage>('am');
  const [busy, setBusy] = useState(false);

  const reload = useCallback(async () => {
    try {
      setRecords(await CoreEngine.listMemory());
    } catch (error) {
      console.warn('Could not load memory', error);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      void reload();
      return undefined;
    }, [reload]),
  );

  const resetForm = () => {
    setEditingId(null);
    setLatin('');
    setFidel('');
    setCount('1');
    setLanguage('am');
  };

  const save = async () => {
    if (!latin.trim() || !fidel.trim()) {
      Alert.alert(t('common.error'), t('settings.memoryHint'));
      return;
    }
    const parsedCount = Math.max(1, Number.parseInt(count, 10) || 1);
    setBusy(true);
    try {
      if (editingId == null) {
        await CoreEngine.addMemory(latin.trim(), fidel.trim(), parsedCount, language);
      } else {
        await CoreEngine.updateMemory(editingId, latin.trim(), fidel.trim(), parsedCount, language);
      }
      resetForm();
      await reload();
      Alert.alert(t('memory.saved'));
    } catch (error) {
      Alert.alert(t('common.error'), error instanceof Error ? error.message : String(error));
    } finally {
      setBusy(false);
    }
  };

  const remove = (record: MemoryRecord) => {
    Alert.alert(t('common.delete'), `${record.latin} → ${record.fidel}`, [
      { text: t('common.cancel'), style: 'cancel' },
      {
        text: t('common.delete'),
        style: 'destructive',
        onPress: async () => {
          try {
            await CoreEngine.deleteMemory(record.id);
            await reload();
            if (editingId === record.id) resetForm();
          } catch (error) {
            Alert.alert(t('common.error'), error instanceof Error ? error.message : String(error));
          }
        },
      },
    ]);
  };

  const clearAll = () => {
    Alert.alert(t('memory.clear'), t('memory.clearConfirm'), [
      { text: t('common.cancel'), style: 'cancel' },
      {
        text: t('memory.clear'),
        style: 'destructive',
        onPress: async () => {
          try {
            await CoreEngine.clearMemory();
            resetForm();
            await reload();
            Alert.alert(t('memory.clearDone'));
          } catch (error) {
            Alert.alert(t('common.error'), error instanceof Error ? error.message : String(error));
          }
        },
      },
    ]);
  };

  const exportBackup = async () => {
    if (busy) {
      Alert.alert(t('memory.exportBusy'));
      return;
    }
    setBusy(true);
    try {
      const exported = await CoreEngine.exportMemory();
      if (exported) Alert.alert(t('memory.exported'));
      else Alert.alert(t('common.cancel'));
    } catch (error) {
      Alert.alert(t('memory.exportFailed'), error instanceof Error ? error.message : String(error));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Screen edges={['top', 'bottom']}>
      <Button label={t('common.back')} kind="quiet" icon="‹" onPress={() => router.back()} />
      <Text style={[styles.title, { color: theme.text }]}>{t('memory.title')}</Text>
      <View style={styles.pillRow}>
        <Pill label={t('memory.encrypted')} />
        <Pill label={`${records.length} ${records.length === 1 ? t('memory.word') : t('memory.words')}`} tone="muted" />
      </View>
      <BodyText muted style={styles.subtitle}>
        {t('memory.subtitle')}
      </BodyText>

      <View style={styles.actionRow}>
        <Button
          label={t('memory.export')}
          kind="secondary"
          icon="⇩"
          onPress={exportBackup}
          style={styles.action}
        />
        <Button
          label={t('memory.clear')}
          kind="secondary"
          icon="🗑"
          onPress={clearAll}
          style={styles.action}
        />
      </View>

      <Card>
        <SectionTitle>{editingId == null ? t('memory.add') : t('memory.edit')}</SectionTitle>
        <LabeledInput
          label={t('memory.latin')}
          value={latin}
          onChangeText={setLatin}
          placeholder="selam"
        />
        <LabeledInput
          label={t('memory.fidel')}
          value={fidel}
          onChangeText={setFidel}
          placeholder="ሰላም"
          style={styles.fieldSpacing}
        />
        <Text style={[styles.formLabel, { color: theme.muted }]}>{t('memory.language')}</Text>
        <Segmented
          value={language}
          onChange={setLanguage}
          options={[
            { label: t('settings.amharic'), value: 'am' },
            { label: t('language.tigrinya'), value: 'ti' },
          ]}
        />
        <LabeledInput
          label={t('memory.count')}
          value={count}
          onChangeText={setCount}
          keyboardType="number-pad"
          style={styles.fieldSpacing}
        />
        <View style={styles.formButtons}>
          <Button
            label={t('common.save')}
            onPress={() => void save()}
            disabled={busy}
            style={styles.formButton}
          />
          {editingId != null ? (
            <Button
              label={t('common.cancel')}
              kind="secondary"
              onPress={resetForm}
              style={styles.formButton}
            />
          ) : null}
        </View>
      </Card>

      {records.length === 0 ? (
        <Card tone="alt">
          <BodyText muted>{t('memory.empty')}</BodyText>
        </Card>
      ) : (
        records.map((record) => (
          <Card key={record.id}>
            <View style={styles.recordTop}>
              <Text style={[styles.latin, { color: theme.muted }]}>{record.latin}</Text>
              <Pill label={`${record.count}×`} tone="muted" />
            </View>
            <Text style={[styles.fidel, { color: theme.text }]}>{record.fidel}</Text>
            <Pill
              label={
                record.language === 'ti'
                  ? t('language.tigrinya')
                  : t('settings.amharic')
              }
              tone="muted"
            />
            <View style={styles.recordActions}>
              <Button
                label={t('common.edit')}
                kind="quiet"
                onPress={() => {
                  setEditingId(record.id);
                  setLatin(record.latin);
                  setFidel(record.fidel);
                  setCount(String(record.count));
                  setLanguage(record.language);
                }}
                style={styles.recordButton}
              />
              <Button
                label={t('common.delete')}
                kind="quiet"
                onPress={() => remove(record)}
                style={styles.recordButton}
              />
            </View>
          </Card>
        ))
      )}
    </Screen>
  );
}

const styles = StyleSheet.create({
  title: { fontSize: 32, fontWeight: '800', marginTop: 4 },
  pillRow: { flexDirection: 'row', gap: 8, marginTop: 12, marginBottom: 8 },
  subtitle: { fontSize: 13.5, marginBottom: 14 },
  actionRow: { flexDirection: 'row', gap: 8, marginBottom: 8 },
  action: { flex: 1 },
  fieldSpacing: { marginTop: 10 },
  formLabel: { fontSize: 12, fontWeight: '700', marginTop: 12, marginBottom: 6, letterSpacing: 0.4 },
  formButtons: { flexDirection: 'row', gap: 8, marginTop: 8 },
  formButton: { flex: 1 },
  recordTop: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  latin: { fontSize: 13, fontWeight: '600' },
  fidel: { fontSize: 26, fontWeight: '700', marginTop: 4, marginBottom: 2 },
  recordActions: { flexDirection: 'row', justifyContent: 'flex-end', marginTop: 2 },
  recordButton: { minHeight: 44, paddingHorizontal: 10 },
});
