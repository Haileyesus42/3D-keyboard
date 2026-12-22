import { Fragment, useCallback, useEffect, useState } from 'react';
import { Alert, Image, StyleSheet, Text, View } from 'react-native';
import * as Clipboard from 'expo-clipboard';
import * as ImagePicker from 'expo-image-picker';
import { manipulateAsync, SaveFormat } from 'expo-image-manipulator';
import * as Sharing from 'expo-sharing';
import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import {
  Button,
  Divider,
  EmptyState,
  IconButton,
  PageHeader,
  Screen,
  TextField,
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
import { radii, spacing, type } from '@/lib/theme';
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
  const router = useRouter();
  // The keyboard's scan button opens fidelkeyboard://scan?capture=1.
  const { capture: captureParam } = useLocalSearchParams<{ capture?: string }>();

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

  useEffect(() => {
    if (captureParam !== '1') return;
    const id = setTimeout(() => {
      router.setParams({ capture: undefined });
      void capture();
    }, 0);
    return () => clearTimeout(id);
    // Run once per keyboard request; capture() guards against overlap.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [captureParam]);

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
      <PageHeader
        title={t('scan.title')}
        action={
          pages.length > 0 ? (
            <IconButton
              name="share-variant-outline"
              tone="text"
              label={t('scan.sharePdf')}
              onPress={() => void sharePdf()}
              disabled={pdfBusy}
            />
          ) : null
        }
      />

      <Button
        label={capturing ? t('scan.capturing') : t('scan.capture')}
        icon="camera-outline"
        loading={capturing}
        onPress={() => void capture()}
        disabled={pdfBusy}
      />
      <Text style={[type.caption, styles.note, { color: theme.muted }]}>{t('scan.cloudServiceNote')}</Text>

      {pages.length === 0 ? <EmptyState title={t('scan.emptyTitle')} body={t('scan.emptyBody')} /> : null}

      {pages.length > 1 ? (
        <TextField value={search} onChangeText={setSearch} placeholder={t('scan.searchPlaceholder')} style={styles.search} />
      ) : null}

      {message ? <Text style={[type.label, styles.message, { color: theme.accent }]}>{message}</Text> : null}

      {pages.length > 0 && visiblePages.length === 0 ? (
        <Text style={[type.secondary, styles.message, { color: theme.muted }]}>{t('scan.noMatches')}</Text>
      ) : null}

      <View style={styles.pages}>
        {visiblePages.map((page, index) => {
          const position = pages.findIndex((item) => item.id === page.id) + 1;
          const busy = busyId === page.id;
          return (
            <Fragment key={page.id}>
              {index > 0 ? <Divider /> : null}
              <View style={styles.page}>
                <View style={styles.pageHeader}>
                  <Image
                    source={{ uri: page.uri }}
                    style={[styles.thumb, { backgroundColor: theme.fill, borderColor: theme.hairline }]}
                    resizeMode="cover"
                    accessibilityIgnoresInvertColors
                  />
                  <View style={styles.pageTitle}>
                    <Text style={[type.bodyStrong, { color: theme.text }]}>
                      {t('scan.page')} {position}
                    </Text>
                    <Text style={[type.secondary, { color: page.text ? theme.accent : theme.muted }]}>
                      {busy ? t('scan.extracting') : page.text ? t('scan.hasText') : t('scan.noText')}
                    </Text>
                  </View>
                  <IconButton name="trash-can-outline" label={t('scan.delete')} onPress={() => deletePage(page)} />
                </View>
                {page.text ? (
                  <TextField
                    value={page.text}
                    onChangeText={(text) => updateText(page.id, text)}
                    onBlur={persistEdits}
                    editable={!busy}
                    multiline
                    inputStyle={styles.ocrText}
                  />
                ) : null}
                <View style={styles.pageActions}>
                  <Button
                    label={page.text ? t('scan.extractAgain') : t('scan.extract')}
                    kind="text"
                    icon="text-recognition"
                    loading={busy}
                    onPress={() => extractText(page)}
                    disabled={busyId != null && !busy}
                  />
                  {page.text.trim() ? (
                    <Button label={t('scan.copy')} kind="text" icon="content-copy" onPress={() => void copyText(page)} />
                  ) : null}
                </View>
              </View>
            </Fragment>
          );
        })}
      </View>

      {pages.length > 0 ? (
        <View style={styles.clear}>
          <Button label={t('scan.clear')} kind="danger" onPress={clearAll} disabled={pdfBusy} />
        </View>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  note: { marginTop: spacing.xs },
  search: { marginTop: spacing.lg },
  message: { marginTop: spacing.sm },
  pages: { marginTop: spacing.md },
  page: { paddingVertical: spacing.md, gap: spacing.sm },
  pageHeader: { flexDirection: 'row', alignItems: 'center', gap: spacing.md },
  thumb: { width: 56, height: 72, borderRadius: radii.sm, borderWidth: StyleSheet.hairlineWidth },
  pageTitle: { flex: 1, gap: 2 },
  ocrText: { maxHeight: 240, fontSize: 17, lineHeight: 26 },
  pageActions: { flexDirection: 'row', flexWrap: 'wrap', marginLeft: -spacing.sm, gap: spacing.xxs },
  clear: { alignItems: 'flex-start', marginLeft: -spacing.sm, marginTop: spacing.sm },
});
