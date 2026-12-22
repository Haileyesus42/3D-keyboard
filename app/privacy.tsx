import { useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { useRouter } from 'expo-router';
import { BodyText, Divider, IconButton, Screen, Segmented } from '@/components/ui';
import { useI18n, type AppLanguage } from '@/i18n';
import { am, en, type TranslationKey } from '@/i18n/strings';
import { fonts } from '@/lib/theme';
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
        <IconButton name="arrow-back" label={dictionary['common.back']} onPress={() => router.back()} />
        <View style={styles.languageSwitch}>
          <Segmented
            value={pageLanguage}
            onChange={setPageLanguage}
            options={[
              { label: 'አማርኛ', value: 'am' },
              { label: 'English', value: 'en' },
            ]}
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

      {sections.map(([title, body], index) => (
        <View key={title}>
          {index > 0 ? <Divider /> : null}
          <Text style={[styles.sectionTitle, { color: theme.text }]}>{dictionary[title]}</Text>
          <BodyText muted>{dictionary[body]}</BodyText>
        </View>
      ))}

      <Divider />
      <BodyText muted style={styles.policyNote}>
        {pageLanguage === 'am'
          ? 'ሙሉ መመሪያው በማከማቻው ውስጥ በ PRIVACY.md ተቀምጧል።'
          : 'The full policy is also kept in PRIVACY.md in the repository.'}
      </BodyText>
    </Screen>
  );
}

const styles = StyleSheet.create({
  topRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 18,
  },
  languageSwitch: { width: 190 },
  title: {
    fontFamily: fonts.display,
    fontSize: 36,
    fontWeight: '700',
    letterSpacing: -0.5,
    marginBottom: 6,
  },
  updated: {
    fontSize: 11,
    fontWeight: '800',
    letterSpacing: 0.9,
    textTransform: 'uppercase',
    marginBottom: 12,
  },
  intro: { marginBottom: 18, fontSize: 15.5, lineHeight: 24 },
  sectionTitle: { fontSize: 18, fontWeight: '700', marginBottom: 6 },
  policyNote: { fontSize: 12.5, lineHeight: 19 },
});
