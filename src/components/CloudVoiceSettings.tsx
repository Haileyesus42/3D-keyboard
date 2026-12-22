import { useCallback, useState } from 'react';
import { StyleSheet, Text } from 'react-native';
import { useFocusEffect } from 'expo-router';
import { BodyText, Button, Card, LabeledInput, SectionTitle } from '@/components/ui';
import { useI18n } from '@/i18n';
import { CoreEngine } from '@/lib/core';
import { useAppTheme } from '@/lib/useAppTheme';

export function CloudVoiceSettings() {
  const { t } = useI18n();
  const theme = useAppTheme();
  const [baseUrl, setBaseUrl] = useState('https://api.openai.com/v1');
  const [speechModel, setSpeechModel] = useState('whisper-1');
  const [apiKey, setApiKey] = useState('');
  const [hasKey, setHasKey] = useState(false);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState('');

  useFocusEffect(
    useCallback(() => {
      try {
        const settings = CoreEngine.getCloudVoiceSettings();
        setBaseUrl(settings.baseUrl);
        setSpeechModel(settings.speechModel);
        setHasKey(settings.hasApiKey);
        setApiKey('');
        setMessage('');
      } catch {
        setMessage(t('settings.cloudLoadFailed'));
      }
    }, [t]),
  );

  const save = async () => {
    const cleanBase = baseUrl.trim().replace(/\/+$/, '');
    const cleanModel = speechModel.trim();
    const cleanKey = apiKey.trim();
    if (!cleanBase.startsWith('https://')) {
      setMessage(t('settings.cloudBaseUrlInvalid'));
      return;
    }
    if (!cleanModel) {
      setMessage(t('settings.cloudModelRequired'));
      return;
    }
    if (!cleanKey && !hasKey) {
      setMessage(t('settings.cloudKeyRequired'));
      return;
    }
    setSaving(true);
    try {
      const result = await CoreEngine.saveCloudVoiceSettings(
        cleanBase,
        cleanModel,
        cleanKey ? cleanKey : null,
      );
      setBaseUrl(result.baseUrl);
      setSpeechModel(result.speechModel);
      setHasKey(result.hasApiKey);
      setApiKey('');
      setMessage(t('settings.cloudSaved'));
    } catch (error) {
      setMessage(error instanceof Error ? error.message : t('settings.cloudSaveFailed'));
    } finally {
      setSaving(false);
    }
  };

  const clearKey = async () => {
    setSaving(true);
    try {
      const result = await CoreEngine.clearCloudVoiceApiKey();
      setHasKey(result.hasApiKey);
      setApiKey('');
      setMessage(t('settings.cloudKeyCleared'));
    } catch (error) {
      setMessage(error instanceof Error ? error.message : t('settings.cloudSaveFailed'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Card>
      <SectionTitle>{t('settings.cloudVoice')}</SectionTitle>
      <BodyText muted style={styles.hint}>
        {t('settings.cloudVoiceHint')}
      </BodyText>
      <LabeledInput
        label={t('settings.cloudBaseUrl')}
        value={baseUrl}
        onChangeText={setBaseUrl}
        placeholder="https://api.openai.com/v1"
        style={styles.field}
      />
      <LabeledInput
        label={t('settings.cloudSpeechModel')}
        value={speechModel}
        onChangeText={setSpeechModel}
        placeholder="whisper-1"
        style={styles.field}
      />
      <LabeledInput
        label={t('settings.cloudApiKey')}
        value={apiKey}
        onChangeText={setApiKey}
        placeholder={
          hasKey ? t('settings.cloudApiKeyStored') : t('settings.cloudApiKeyPlaceholder')
        }
        secureTextEntry
        style={styles.field}
      />
      <Text style={[styles.privacy, { color: theme.muted }]}>
        {t('settings.cloudPrivacy')}
      </Text>
      <Button
        label={t('settings.cloudSave')}
        onPress={() => void save()}
        disabled={saving}
      />
      {hasKey ? (
        <Button
          label={t('settings.cloudClearKey')}
          kind="secondary"
          onPress={() => void clearKey()}
          disabled={saving}
        />
      ) : null}
      {message ? (
        <BodyText muted style={styles.message}>
          {message}
        </BodyText>
      ) : null}
    </Card>
  );
}

const styles = StyleSheet.create({
  hint: { fontSize: 12.5, marginBottom: 8 },
  field: { marginTop: 10 },
  privacy: { fontSize: 11.5, lineHeight: 17, marginTop: 12, marginBottom: 4 },
  message: { fontSize: 12, marginTop: 8 },
});
