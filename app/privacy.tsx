import { useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { useRouter } from 'expo-router';
import { Button, PageHeader, Screen } from '@/components/ui';
import { useI18n, type AppLanguage } from '@/i18n';
import { am, en, type TranslationKey } from '@/i18n/strings';
import { CoreEngine } from '@/lib/core';
import { spacing, type } from '@/lib/theme';
import { useAppTheme } from '@/lib/useAppTheme';

/** Builds with a Fidel server also have voice typing and sticker updates, and say so. */
const server = CoreEngine.hasServer;

const sections: [TranslationKey, TranslationKey][] = [
  ['privacy.section1Title', server ? 'privacy.server.section1Body' : 'privacy.section1Body'],
  ['privacy.section2Title', 'privacy.section2Body'],
  ['privacy.section3Title', 'privacy.section3Body'],
  ['privacy.section4Title', server ? 'privacy.server.section4Body' : 'privacy.section4Body'],
  ['privacy.section5Title', 'privacy.section5Body'],
  ['privacy.section6Title', 'privacy.section6Body'],
];

export default function PrivacyScreen() {
  const router = useRouter();
  const theme = useAppTheme();
  const { language } = useI18n();
  const [pageLanguage, setPageLanguage] = useState<AppLanguage>(language);
  const dictionary = pageLanguage === 'am' ? am : en;

  return (
    <Screen edges={['top', 'bottom']}>
      <PageHeader
        title={dictionary['privacy.title']}
        onBack={() => router.back()}
        backLabel={dictionary['common.back']}
        action={
          <Button
            kind="text"
            label={pageLanguage === 'am' ? 'English' : 'አማርኛ'}
            onPress={() => setPageLanguage(pageLanguage === 'am' ? 'en' : 'am')}
          />
        }
      />
      <Text style={[type.caption, { color: theme.muted }]}>{dictionary['privacy.updated']}</Text>
      <Text style={[styles.prose, styles.intro, { color: theme.text }]}>{dictionary[server ? 'privacy.server.intro' : 'privacy.intro']}</Text>

      {sections.map(([title, body]) => (
        <View key={title} style={styles.section}>
          <Text accessibilityRole="header" style={[type.heading, { color: theme.text }]}>
            {dictionary[title]}
          </Text>
          <Text style={[styles.prose, { color: theme.text }]}>{dictionary[body]}</Text>
        </View>
      ))}
    </Screen>
  );
}

const styles = StyleSheet.create({
  prose: { fontSize: 16, lineHeight: 25 },
  intro: { marginTop: spacing.md },
  section: { marginTop: spacing.lg, gap: spacing.xs },
});
