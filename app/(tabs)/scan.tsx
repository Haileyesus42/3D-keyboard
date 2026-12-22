import { useCallback, useState } from 'react';
import {
  ActivityIndicator,
  Alert,
  Image,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import * as Clipboard from 'expo-clipboard';
import * as ImagePicker from 'expo-image-picker';
import { manipulateAsync, SaveFormat } from 'expo-image-manipulator';
import * as Sharing from 'expo-sharing';
import { useFocusEffect } from 'expo-router';
import {
  BodyText,
  Button,
  Card,
  LabeledInput,
  PageHeader,
  Pill,
  Screen,
  SectionTitle,
} from '@/components/ui';
import { useI18n } from '@/i18n';
import { CoreEngine } from '@/lib/core';
import {
  addScanPage,
  createScanPdf,
  deleteScanPage,
  loadScans,
  saveScans,
  type ScanPage,
} from '@/lib/scans';
import { useAppTheme } from '@/lib/useAppTheme';

export default function ScanScreen() {
  const { t } = useI18n();
  const theme = useAppTheme();
  const [pages, setPages] = useState<ScanPage[]>([]);
  const [capturing, setCapturing] = useState(false);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [search, setSearch] = useState('');
  const [pdfBusy, setPdfBusy] = useState(false);
  const [message, setMessage] = useState('');

  useFocusEffect(
    useCallback(() => {
      let alive = true;
      loadScans()
        .then((loaded) => {
          if (alive) setPages(loaded);
        })
        .catch(() => undefined);
      return () => {
        alive = false;
      };
    }, []),
  );

  const capture = async () => {
    if (capturing) return;
    setCapturing(true);
    setMessage('');
    try {
      const permission = await ImagePicker.requestCameraPermissionsAsync();
      if (!permission.granted) {
        Alert.alert(t('scan.cameraTitle'), t('scan.cameraBody'));
        return;
      }
      const result = await ImagePicker.launchCameraAsync({
        mediaTypes: ['images'],
        allowsEditing: true,
        quality: 0.9,
      });
      if (result.canceled || result.assets.length === 0) return;

      const asset = result.assets[0];
      const actions =
        asset.width && asset.width > 1600
          ? [{ resize: { width: 1600 } as const }]
          : [];
      const resized = await manipulateAsync(asset.uri, actions, {
        compress: 0.85,
        format: SaveFormat.JPEG,
      });
      const page = await addScanPage(resized.uri, resized.width, resized.height);
      setPages((current) => [...current, page]);
    } catch (error) {
      Alert.alert(
        t('scan.captureFailed'),
        error instanceof Error ? error.message : t('common.error'),
      );
    } finally {
      setCapturing(false);
    }
  };

  const runOcr = async (page: ScanPage) => {
    if (busyId) return;
    setBusyId(page.id);
    setMessage('');
    try {
      const text = await CoreEngine.ocrImage(page.uri);
      const next = pages.map((item) => (item.id === page.id ? { ...item, text } : item));
      setPages(next);
      await saveScans(next);
      setMessage(t('scan.hasText'));
    } catch (error) {
      Alert.alert(
        t('scan.ocrFailed'),
        error instanceof Error ? error.message : t('common.error'),
      );
    } finally {
      setBusyId(null);
    }
  };

  const extractText = (page: ScanPage) => {
    Alert.alert(t('scan.uploadTitle'), t('scan.uploadBody'), [
      { text: t('common.cancel'), style: 'cancel' },
      {
        text: t('scan.extract'),
        onPress: () => {
          void runOcr(page);
        },
      },
    ]);
  };

  const updateText = (id: string, text: string) => {
    setPages((current) =>
      current.map((page) => (page.id === id ? { ...page, text } : page)),
    );
  };

  const persistEdits = () => {
    void saveScans(pages);
  };

  const copyText = async (page: ScanPage) => {
    if (!page.text.trim()) return;
    await Clipboard.setStringAsync(page.text);
    setMessage(t('scan.copied'));
  };

  const deletePage = (page: ScanPage) => {
    Alert.alert(t('scan.deleteTitle'), t('scan.deleteBody'), [
      { text: t('common.cancel'), style: 'cancel' },
      {
        text: t('scan.delete'),
        style: 'destructive',
        onPress: () => {
          void (async () => {
            await deleteScanPage(page);
            const next = pages.filter((item) => item.id !== page.id);
            setPages(next);
            await saveScans(next);
          })();
        },
      },
    ]);
  };

  const clearAll = () => {
    if (pages.length === 0) return;
    Alert.alert(t('scan.clearTitle'), t('scan.clearBody'), [
      { text: t('common.cancel'), style: 'cancel' },
      {
        text: t('scan.clear'),
        style: 'destructive',
        onPress: () => {
          void (async () => {
            for (const page of pages) await deleteScanPage(page);
            setPages([]);
            await saveScans([]);
          })();
        },
      },
    ]);
  };

  const sharePdf = async () => {
    if (pages.length === 0 || pdfBusy) return;
    setPdfBusy(true);
    setMessage('');
    try {
      const available = await Sharing.isAvailableAsync();
      if (!available) throw new Error(t('scan.sharingUnavailable'));
      const uri = await createScanPdf(pages);
      await Sharing.shareAsync(uri, {
        mimeType: 'application/pdf',
        dialogTitle: t('scan.sharePdf'),
      });
    } catch (error) {
      Alert.alert(
        t('scan.pdfFailed'),
        error instanceof Error ? error.message : t('common.error'),
      );
    } finally {
      setPdfBusy(false);
    }
  };

  const query = search.trim().toLowerCase();
  const visiblePages = query
    ? pages.filter((page) => page.text.toLowerCase().includes(query))
    : pages;

  return (
    <Screen>
      <PageHeader title={t('scan.title')} subtitle={t('scan.subtitle')} />

      <Card>
        <BodyText muted style={styles.cloudDetail}>
          {t('scan.cloudServiceNote')}
        </BodyText>
        <Button
          label={capturing ? t('scan.capturing') : t('scan.capture')}
          onPress={() => void capture()}
          disabled={capturing || pdfBusy}
        />
        <View style={styles.actionRow}>
          <Button
            label={t('scan.sharePdf')}
            kind="secondary"
            onPress={() => void sharePdf()}
            disabled={pages.length === 0 || pdfBusy}
            style={styles.flexButton}
          />
          <Button
            label={t('scan.clear')}
            kind="danger"
            onPress={clearAll}
            disabled={pages.length === 0 || pdfBusy}
            style={styles.flexButton}
          />
        </View>
        <BodyText muted style={styles.captureNote}>
          {t('scan.captureNote')}
        </BodyText>
      </Card>

      {pages.length > 0 ? (
        <LabeledInput
          label={t('scan.search')}
          value={search}
          onChangeText={setSearch}
          placeholder={t('scan.searchPlaceholder')}
          style={styles.search}
        />
      ) : null}

      {message ? (
        <BodyText muted style={styles.message}>
          {message}
        </BodyText>
      ) : null}

      {pages.length === 0 ? (
        <Card>
          <SectionTitle>{t('scan.emptyTitle')}</SectionTitle>
          <BodyText muted>{t('scan.emptyBody')}</BodyText>
        </Card>
      ) : null}

      {pages.length > 0 && visiblePages.length === 0 ? (
        <BodyText muted style={styles.noMatches}>
          {t('scan.noMatches')}
        </BodyText>
      ) : null}

      {visiblePages.map((page) => {
        const position = pages.findIndex((item) => item.id === page.id) + 1;
        return (
          <Card key={page.id}>
            <View style={styles.pageHeader}>
              <Text style={[styles.pageTitle, { color: theme.text }]}>
                {t('scan.page')} {position}
              </Text>
              <Pill
                label={page.text ? t('scan.hasText') : t('scan.noText')}
                tone={page.text ? 'accent' : 'muted'}
              />
            </View>
            <Image
              source={{ uri: page.uri }}
              style={[
                styles.pageImage,
                { backgroundColor: theme.cardAlt, aspectRatio: page.width / page.height || 3 / 4 },
              ]}
              resizeMode="contain"
            />
            <Button
              label={busyId === page.id ? t('scan.extracting') : page.text ? t('scan.extractAgain') : t('scan.extract')}
              onPress={() => extractText(page)}
              disabled={busyId != null}
            />
            {busyId === page.id ? (
              <ActivityIndicator color={theme.accent} style={styles.spinner} />
            ) : null}
            <TextInput
              value={page.text}
              onChangeText={(text) => updateText(page.id, text)}
              onBlur={persistEdits}
              editable={busyId !== page.id}
              multiline
              placeholder={t('scan.textPlaceholder')}
              placeholderTextColor={theme.muted}
              style={[
                styles.ocrText,
                {
                  color: theme.text,
                  backgroundColor: theme.input,
                  borderColor: theme.border,
                },
              ]}
            />
            <View style={styles.actionRow}>
              <Button
                label={t('scan.copy')}
                kind="secondary"
                onPress={() => void copyText(page)}
                disabled={!page.text.trim()}
                style={styles.flexButton}
              />
              <Button
                label={t('scan.delete')}
                kind="quiet"
                onPress={() => deletePage(page)}
                style={styles.flexButton}
              />
            </View>
          </Card>
        );
      })}
    </Screen>
  );
}

const styles = StyleSheet.create({
  statusRow: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 8 },
  settingsButton: { marginBottom: 0, paddingVertical: 6, paddingHorizontal: 10, minHeight: 34 },
  cloudDetail: { fontSize: 12, lineHeight: 18, marginTop: 8, marginBottom: 12 },
  actionRow: { flexDirection: 'row', gap: 8, alignItems: 'stretch' },
  flexButton: { flex: 1 },
  captureNote: { fontSize: 11.5, lineHeight: 17, marginTop: 8 },
  search: { marginTop: 2 },
  message: { fontSize: 12, marginBottom: 4 },
  noMatches: { textAlign: 'center', marginVertical: 16 },
  pageHeader: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', marginBottom: 10 },
  pageTitle: { fontSize: 20, fontWeight: '800' },
  pageImage: { width: '100%', borderRadius: 12, marginBottom: 10 },
  spinner: { marginVertical: 4 },
  ocrText: {
    minHeight: 110,
    maxHeight: 260,
    borderWidth: 1,
    borderRadius: 14,
    paddingHorizontal: 12,
    paddingVertical: 10,
    fontSize: 15,
    lineHeight: 22,
    marginTop: 10,
    marginBottom: 8,
    textAlignVertical: 'top',
  },
});
