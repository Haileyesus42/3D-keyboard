import { useCallback, useRef, useState } from 'react';
import { Alert, StyleSheet, Text, View, type ScrollViewInstance } from 'react-native';
import { useFocusEffect, useRouter } from 'expo-router';
import {
  Button,
  EmptyState,
  IconButton,
  PageHeader,
  Row,
  Screen,
  Section,
  Segmented,
  Tag,
  TextField,
} from '@/components/ui';
import { useI18n } from '@/i18n';
import { CoreEngine, type MemoryLanguage, type MemoryRecord } from '@/lib/core';
import { radii, spacing, type } from '@/lib/theme';
import { useAppTheme } from '@/lib/useAppTheme';

export default function MemoryScreen() {
  const { t } = useI18n();
  const theme = useAppTheme();
  const router = useRouter();
  const scrollRef = useRef<ScrollViewInstance>(null);
  const [records, setRecords] = useState<MemoryRecord[]>([]);
  const [formOpen, setFormOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [latin, setLatin] = useState('');
  const [fidel, setFidel] = useState('');
  const [count, setCount] = useState('1');
  const [language, setLanguage] = useState<MemoryLanguage>('am');
  const [busy, setBusy] = useState(false);
  const [query, setQuery] = useState('');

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

  const closeForm = () => {
    setFormOpen(false);
    setEditingId(null);
    setLatin('');
    setFidel('');
    setCount('1');
    setLanguage('am');
  };

  const openForm = (record?: MemoryRecord) => {
    setEditingId(record?.id ?? null);
    setLatin(record?.latin ?? '');
    setFidel(record?.fidel ?? '');
    setCount(String(record?.count ?? 1));
    setLanguage(record?.language ?? 'am');
    setFormOpen(true);
    scrollRef.current?.scrollTo({ y: 0, animated: true });
  };

  const save = async () => {
    if (!latin.trim() || !fidel.trim()) {
      Alert.alert(t('common.error'), t('memory.required'));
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
      closeForm();
      await reload();
    } catch (error) {
      Alert.alert(t('common.error'), error instanceof Error ? error.message : String(error));
    } finally {
      setBusy(false);
    }
  };

  const remove = () => {
    const record = records.find((item) => item.id === editingId);
    if (!record) return;
    Alert.alert(t('common.delete'), record.latin === record.fidel ? record.fidel : `${record.latin} → ${record.fidel}`, [
      { text: t('common.cancel'), style: 'cancel' },
      {
        text: t('common.delete'),
        style: 'destructive',
        onPress: async () => {
          try {
            await CoreEngine.deleteMemory(record.id);
            closeForm();
            await reload();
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
            closeForm();
            await reload();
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
    } catch (error) {
      Alert.alert(t('memory.exportFailed'), error instanceof Error ? error.message : String(error));
    } finally {
      setBusy(false);
    }
  };

  const languageLabel = (value: MemoryLanguage) =>
    value === 'ti' ? t('language.tigrinya') : t('language.amharic');

  const needle = query.trim().toLowerCase();
  const visible = needle
    ? records.filter((record) => record.latin.toLowerCase().includes(needle) || record.fidel.includes(query.trim()))
    : records;

  return (
    <Screen ref={scrollRef} edges={['top', 'bottom']}>
      <PageHeader
        title={t('memory.title')}
        onBack={() => router.back()}
        backLabel={t('common.back')}
        action={
          !formOpen ? <IconButton name="plus" tone="accent" label={t('memory.add')} onPress={() => openForm()} /> : null
        }
      />
      <Text style={[type.secondary, styles.meta, { color: theme.muted }]}>
        {t('memory.encrypted')} · {records.length} {records.length === 1 ? t('memory.word') : t('memory.words')}
      </Text>

      {formOpen ? (
        <View style={[styles.form, { backgroundColor: theme.fill }]}>
          <Text style={[type.heading, { color: theme.text }]}>
            {editingId == null ? t('memory.add') : t('memory.edit')}
          </Text>
          <TextField
            label={t('memory.latin')}
            value={latin}
            onChangeText={setLatin}
            placeholder="selam"
            autoFocus={editingId == null}
            inputStyle={{ backgroundColor: theme.background }}
          />
          <TextField
            label={t('memory.fidel')}
            value={fidel}
            onChangeText={setFidel}
            placeholder="ሰላም"
            inputStyle={{ backgroundColor: theme.background }}
          />
          <Segmented
            accessibilityLabel={t('memory.language')}
            value={language}
            onChange={setLanguage}
            options={[
              { label: languageLabel('am'), value: 'am' },
              { label: languageLabel('ti'), value: 'ti' },
            ]}
          />
          {editingId != null ? (
            <TextField
              label={t('memory.count')}
              value={count}
              onChangeText={setCount}
              keyboardType="number-pad"
              inputStyle={{ backgroundColor: theme.background }}
            />
          ) : null}
          <View style={styles.formActions}>
            {editingId != null ? (
              <Button label={t('common.delete')} kind="danger" onPress={remove} style={styles.deleteAction} />
            ) : null}
            <Button label={t('common.cancel')} kind="text" onPress={closeForm} />
            <Button label={t('common.save')} onPress={() => void save()} disabled={busy} loading={busy} />
          </View>
        </View>
      ) : null}

      {records.length === 0 ? (
        <EmptyState
          title={t('memory.emptyTitle')}
          body={t('memory.empty')}
          action={!formOpen ? <Button label={t('memory.add')} kind="tonal" icon="plus" onPress={() => openForm()} /> : null}
        />
      ) : (
        <>
          {records.length > 6 ? (
            <TextField value={query} onChangeText={setQuery} placeholder={t('memory.search')} style={styles.search} />
          ) : null}
          <Section style={styles.list}>
            {visible.length === 0 ? (
              <Text style={[type.secondary, styles.noMatches, { color: theme.muted }]}>{t('memory.noMatches')}</Text>
            ) : null}
            {visible.map((record) => (
              <Row
                key={record.id}
                accessibilityLabel={record.latin === record.fidel ? record.fidel : `${record.fidel}, ${record.latin}`}
                title={<Text style={[styles.fidel, { color: theme.text }]}>{record.fidel}</Text>}
                subtitle={record.latin === record.fidel ? t('memory.fidelKeys') : record.latin}
                trailing={
                  <View style={styles.trailing}>
                    {record.language === 'ti' ? <Tag label={languageLabel('ti')} /> : null}
                    <Text style={[type.secondary, { color: theme.muted }]}>{record.count}×</Text>
                  </View>
                }
                onPress={() => openForm(record)}
              />
            ))}
          </Section>
        </>
      )}

      {records.length > 0 ? (
        <Section label={t('memory.more')}>
          <Row icon="download-outline" title={t('memory.export')} onPress={() => void exportBackup()} disabled={busy} />
          <Row
            icon="delete-sweep-outline"
            iconColor={theme.danger}
            title={t('memory.clear')}
            titleStyle={{ color: theme.danger }}
            onPress={clearAll}
          />
        </Section>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  meta: { marginTop: -spacing.xs },
  form: { borderRadius: radii.md, padding: spacing.md, gap: spacing.sm, marginTop: spacing.md },
  formActions: { flexDirection: 'row', justifyContent: 'flex-end', alignItems: 'center', gap: spacing.xxs },
  deleteAction: { marginRight: 'auto', marginLeft: -spacing.sm },
  search: { marginTop: spacing.md },
  list: { marginTop: spacing.xs },
  noMatches: { paddingVertical: spacing.sm },
  fidel: { fontSize: 20, lineHeight: 28, fontWeight: '600' },
  trailing: { flexDirection: 'row', alignItems: 'center', gap: spacing.xs },
});
