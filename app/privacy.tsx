import { useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { useRouter } from 'expo-router';
import { BodyText, Button, Card, Screen } from '@/components/ui';
import { useI18n, type AppLanguage } from '@/i18n';
import { am, en, type TranslationKey } from '@/i18n/strings';
import { useAppTheme } from '@/lib/useAppTheme';

const sections: [TranslationKey, TranslationKey][] = [
  ['privacy.section1Title', 'privacy.section1Body'],
  ['privacy.section2Title', 'privacy.section2Body'],
  ['privacy.section3Title', 'privacy.section3Body'],
  ['privacy.section4Title', 'privacy.section4Body'],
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
      <View style={styles.topRow}>
        <Button
          label={dictionary['common.back']}
          kind="quiet"
          icon="‹"
          onPress={() => router.back()}
          style={styles.back}
        />
        <View style={styles.languageSwitch}>
          <Button
            label="አማርኛ"
            kind={pageLanguage === 'am' ? 'secondary' : 'quiet'}
            onPress={() => setPageLanguage('am')}
            style={styles.langButton}
          />
          <Button
            label="English"
            kind={pageLanguage === 'en' ? 'secondary' : 'quiet'}
            onPress={() => setPageLanguage('en')}
            style={styles.langButton}
          />
        </View>
      </View>

      <Text style={[styles.title, { color: theme.text }]}>{dictionary['privacy.title']}</Text>
      <Text style={[styles.updated, { color: theme.accent }]}>
        {dictionary['privacy.updated']}
      </Text>
      <BodyText muted style={styles.intro}>
        {dictionary['privacy.intro']}
      </BodyText>

      {sections.map(([title, body]) => (
        <Card key={title}>
          <Text style={[styles.sectionTitle, { color: theme.text }]}>{dictionary[title]}</Text>
          <BodyText muted>{dictionary[body]}</BodyText>
        </Card>
      ))}

      <Card tone="alt">
        <BodyText muted>
          {pageLanguage === 'am'
            ? 'ሙሉ መመሪያው በማከማቻው ውስጥ በ PRIVACY.md ተቀምጧል።'
            : 'The full policy is also kept in PRIVACY.md in the repository.'}
        </BodyText>
      </Card>
    </Screen>
  );
}

const styles = StyleSheet.create({
  topRow: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', marginBottom: 12 },
  back: { paddingHorizontal: 8 },
  languageSwitch: { flexDirection: 'row', gap: 2 },
  langButton: { minHeight: 42, paddingHorizontal: 10 },
  title: { fontSize: 34, fontWeight: '800', marginBottom: 6 },
  updated: { fontSize: 12, fontWeight: '800', letterSpacing: 0.8, textTransform: 'uppercase', marginBottom: 12 },
  intro: { marginBottom: 16 },
  sectionTitle: { fontSize: 17, fontWeight: '700', marginBottom: 6 },
});
