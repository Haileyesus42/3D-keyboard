import { useMemo } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { useRouter } from 'expo-router';
import { KeyboardDemo } from '@/components/KeyboardDemo';
import { SetupSteps } from '@/components/SetupSteps';
import { Button, Divider, Icon, PageHeader, Screen } from '@/components/ui';
import { useKeyboardStatus } from '@/hooks/useKeyboardStatus';
import { useI18n } from '@/i18n';
import { CoreEngine } from '@/lib/core';
import { ethiopianMonthName, gregorianDayMonth, toGeez, WEEKDAYS_EN } from '@/lib/ethiopic';
import { spacing, type } from '@/lib/theme';
import { useAppTheme } from '@/lib/useAppTheme';

/** Today as a rubric: the day in red Ge'ez numerals, the way scribes mark a feast. */
function TodayRubric() {
  const theme = useAppTheme();
  const router = useRouter();
  const { language } = useI18n();
  const today = useMemo(() => CoreEngine.today(), []);
  const { ethiopian, gregorian } = today;
  const month = ethiopianMonthName(ethiopian.month, ethiopian.monthName, language);
  const weekday = language === 'am' ? ethiopian.weekdayName : WEEKDAYS_EN[ethiopian.weekday % 7];
  const feast = today.holidays[0];

  return (
    <Pressable
      accessibilityRole="link"
      accessibilityLabel={`${weekday}, ${month} ${ethiopian.day}, ${ethiopian.year}`}
      onPress={() => router.navigate('/calendar')}
      style={({ pressed }) => [styles.today, pressed && { opacity: 0.7 }]}
    >
      <Text style={[type.numeral, { color: theme.rubric }]}>{toGeez(ethiopian.day)}</Text>
      <View style={styles.todayText}>
        <Text style={[type.bodyStrong, { color: theme.text }]}>
          {month} {toGeez(ethiopian.year)}
        </Text>
        <Text numberOfLines={1} style={[type.secondary, { color: feast ? theme.rubric : theme.muted }]}>
          {feast
            ? language === 'am'
              ? feast.nameAm
              : feast.nameEn
            : `${weekday} · ${gregorianDayMonth(gregorian.iso, language)}`}
        </Text>
      </View>
    </Pressable>
  );
}

export default function HomeScreen() {
  const { t } = useI18n();
  const theme = useAppTheme();
  const { status, refresh } = useKeyboardStatus();
  const ready = status.enabled && status.selected;

  const choose = () => {
    CoreEngine.showKeyboardPicker();
    refresh();
  };

  return (
    <Screen>
      <PageHeader title={t('home.title')} />
      <TodayRubric />
      <Divider />

      {ready ? (
        <View style={styles.ready}>
          <Icon name="check-circle" size={22} color={theme.accent} />
          <Text style={[type.bodyStrong, styles.readyText, { color: theme.text }]}>{t('home.ready')}</Text>
          <Button label={t('home.change')} kind="text" onPress={choose} />
        </View>
      ) : (
        <View style={styles.setup}>
          <SetupSteps status={status} onAction={refresh} />
        </View>
      )}

      <Divider />
      <View style={styles.try}>
        <KeyboardDemo ready={ready} />
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  today: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
    paddingTop: spacing.xs,
    paddingBottom: spacing.md,
  },
  todayText: { flex: 1 },
  ready: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.sm,
    minHeight: 64,
    marginRight: -spacing.sm,
  },
  readyText: { flex: 1 },
  setup: { paddingVertical: spacing.md },
  try: { paddingTop: spacing.md },
});
