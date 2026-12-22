import { useCallback, useState } from 'react';
import { Ionicons } from '@expo/vector-icons';
import { Alert, StyleSheet, Text, View } from 'react-native';
import { useFocusEffect, useRouter } from 'expo-router';
import {
  Button,
  Card,
  EmptyState,
  IconButton,
  LabeledInput,
  PageHeader,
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
      <View style={styles.topBar}>
        <IconButton name="arrow-back" label={t('common.back')} onPress={() => router.back()} />
      </View>
      <PageHeader title={t('memory.title')} subtitle={t('memory.subtitle')} />
      <Text style={[styles.meta, { color: theme.muted }]}>
        {t('memory.encrypted')} · {records.length} {records.length === 1 ? t('memory.word') : t('memory.words')}
      </Text>

      <View style={styles.actionRow}>
        <Button
          label={t('memory.export')}
          kind="secondary"
          icon={<Ionicons name="download-outline" size={18} color={theme.text} />}
          onPress={exportBackup}
          style={styles.action}
        />
        <Button
          label={t('memory.clear')}
          kind="secondary"
          icon={<Ionicons name="trash-outline" size={18} color={theme.text} />}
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
            loading={busy}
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

      <SectionTitle>{t('memory.listTitle')}</SectionTitle>
      {records.length === 0 ? (
        <Card>
          <EmptyState
            icon="lock-closed-outline"
            title={t('memory.emptyTitle')}
            body={t('memory.empty')}
          />
        </Card>
      ) : (
        <Card style={styles.listCard}>
          {records.map((record, index) => (
            <View key={record.id}>
              <View style={styles.record}>
                <View style={styles.recordTop}>
                  <Text style={[styles.latin, { color: theme.muted }]}>{record.latin}</Text>
                  <Pill
                    label={
                      record.language === 'ti'
                        ? t('language.tigrinya')
                        : t('settings.amharic')
                    }
                    tone="muted"
                  />
                </View>
                <View style={styles.fidelRow}>
                  <Text style={[styles.fidel, { color: theme.text }]}>{record.fidel}</Text>
                  <Text style={[styles.count, { color: theme.muted }]}>{record.count}×</Text>
                </View>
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
              </View>
              {index < records.length - 1 ? <View style={[styles.rowDivider, { backgroundColor: theme.border }]} /> : null}
            </View>
          ))}
        </Card>
      )}
    </Screen>
  );
}

const styles = StyleSheet.create({
  topBar: { alignItems: 'flex-start', marginBottom: 4 },
  meta: { fontSize: 12.5, fontWeight: '600', marginTop: -10, marginBottom: 16 },
  actionRow: { flexDirection: 'row', gap: 8, marginBottom: 8 },
  action: { flex: 1 },
  fieldSpacing: { marginTop: 10 },
  formLabel: {
    fontSize: 11.5,
    fontWeight: '800',
    marginTop: 14,
    marginBottom: 6,
    letterSpacing: 0.6,
    textTransform: 'uppercase',
  },
  formButtons: { flexDirection: 'row', gap: 8, marginTop: 8 },
  formButton: { flex: 1 },
  listCard: { paddingVertical: 4 },
  record: { paddingVertical: 12 },
  recordTop: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  latin: { fontSize: 13, fontWeight: '600' },
  fidelRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'baseline', marginTop: 4 },
  fidel: { fontSize: 27, fontWeight: '700' },
  count: { fontSize: 12, fontWeight: '600' },
  recordActions: { flexDirection: 'row', justifyContent: 'flex-end', marginTop: 4 },
  recordButton: { minHeight: 44, paddingHorizontal: 10 },
  rowDivider: { height: StyleSheet.hairlineWidth },
});
