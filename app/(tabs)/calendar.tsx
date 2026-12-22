import { useCallback, useMemo, useState } from 'react';
import { Alert, Pressable, StyleSheet, Text, View } from 'react-native';
import { useFocusEffect } from 'expo-router';
import {
  Button,
  Divider,
  Icon,
  IconButton,
  PageHeader,
  Row,
  Screen,
  Section,
  Tag,
  TextField,
  ToggleRow,
} from '@/components/ui';
import { useI18n } from '@/i18n';
import {
  CoreEngine,
  type CalendarDay,
  type CalendarEvent,
  type EthiopianDate,
  type GregorianDate,
} from '@/lib/core';
import {
  ethiopianMonthName,
  gregorianDayMonth,
  gregorianShort,
  WEEKDAYS_EN,
  WEEKDAYS_SHORT_AM,
  WEEKDAYS_SHORT_EN,
} from '@/lib/ethiopic';
import { deleteEventReminder, scheduleEventReminder } from '@/lib/reminders';
import { radii, spacing, type } from '@/lib/theme';
import { useAppTheme } from '@/lib/useAppTheme';

function numeric(value: string): number | null {
  const parsed = Number.parseInt(value, 10);
  return Number.isFinite(parsed) ? parsed : null;
}

function gregorianDay(iso: string): { day: number; month: number } {
  const [, month, day] = iso.split('-').map(Number);
  return { day, month };
}

export default function CalendarScreen() {
  const { t, language } = useI18n();
  const theme = useAppTheme();
  const todayInfo = useMemo(() => CoreEngine.today(), []);
  const todayEth = todayInfo.ethiopian;
  const [cursor, setCursor] = useState({ year: todayEth.year, month: todayEth.month });
  const [selectedDay, setSelectedDay] = useState(todayEth.day);
  const [events, setEvents] = useState<CalendarEvent[]>([]);

  const [eventTitle, setEventTitle] = useState('');
  const [repeatYearly, setRepeatYearly] = useState(true);
  const [remindMe, setRemindMe] = useState(false);
  const [reminderHour, setReminderHour] = useState('9');
  const [reminderMinute, setReminderMinute] = useState('0');
  const [saving, setSaving] = useState(false);
  const [showEventForm, setShowEventForm] = useState(false);
  const [showConverter, setShowConverter] = useState(false);

  const [etYear, setEtYear] = useState(String(todayEth.year));
  const [etMonth, setEtMonth] = useState(String(todayEth.month));
  const [etDay, setEtDay] = useState(String(todayEth.day));
  const [gregYear, setGregYear] = useState(String(todayInfo.gregorian.year));
  const [gregMonth, setGregMonth] = useState(String(todayInfo.gregorian.month));
  const [gregDay, setGregDay] = useState(String(todayInfo.gregorian.day));
  const [gregResult, setGregResult] = useState<GregorianDate | null>(null);
  const [ethResult, setEthResult] = useState<EthiopianDate | null>(null);

  const calendar = useMemo(() => CoreEngine.month(cursor.year, cursor.month), [cursor]);
  const selected: CalendarDay = calendar.days.find((day) => day.day === selectedDay) ?? calendar.days[0];
  const eventsOn = (day: number) =>
    events.filter(
      (event) =>
        event.month === cursor.month &&
        event.day === day &&
        (event.repeatYearly || event.year === cursor.year),
    );
  const selectedEvents = eventsOn(selected.day);

  const isAmharic = language === 'am';
  const weekdays = isAmharic ? WEEKDAYS_SHORT_AM : WEEKDAYS_SHORT_EN;
  const monthName = ethiopianMonthName(cursor.month, calendar.monthName, language);
  const isCurrentMonth = cursor.year === todayEth.year && cursor.month === todayEth.month;
  const selectedTitle = isAmharic
    ? CoreEngine.formatDate(cursor.year, cursor.month, selected.day, 'geez', true)
    : `${WEEKDAYS_EN[selected.weekday % 7]}, ${monthName} ${selected.day}`;
  const selectedGregorian = `${gregorianDayMonth(selected.gregorian, language)} ${selected.gregorian.slice(0, 4)}`;

  const reloadEvents = useCallback(async () => {
    try {
      setEvents(await CoreEngine.listEvents());
    } catch (error) {
      console.warn('Could not load calendar events', error);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      void reloadEvents();
      return undefined;
    }, [reloadEvents]),
  );

  const selectMonth = (year: number, month: number) => {
    setCursor({ year, month });
    setSelectedDay(year === todayEth.year && month === todayEth.month ? todayEth.day : 1);
  };

  const shiftMonth = (delta: number) => {
    let month = cursor.month + delta;
    let year = cursor.year;
    if (month < 1) {
      month = 13;
      year -= 1;
    } else if (month > 13) {
      month = 1;
      year += 1;
    }
    selectMonth(year, month);
  };

  const saveEvent = async () => {
    if (!eventTitle.trim()) return;
    let hour: number | null = null;
    let minute: number | null = null;
    if (remindMe) {
      hour = numeric(reminderHour);
      minute = numeric(reminderMinute);
      if (hour == null || minute == null || hour < 0 || hour > 23 || minute < 0 || minute > 59) {
        Alert.alert(t('common.error'), t('calendar.reminderUnavailable'));
        return;
      }
    }
    setSaving(true);
    try {
      const saved = await CoreEngine.saveEvent(
        null,
        eventTitle.trim(),
        cursor.year,
        cursor.month,
        selected.day,
        repeatYearly,
        hour,
        minute,
      );
      setEventTitle('');
      setShowEventForm(false);
      await reloadEvents();
      const reminderResult = await scheduleEventReminder(saved, remindMe);
      if (reminderResult === 'denied') Alert.alert(t('calendar.reminderDenied'));
      else if (reminderResult === 'past') Alert.alert(t('calendar.reminderPast'));
      else if (reminderResult === 'scheduled') Alert.alert(t('calendar.eventSaved'), t('calendar.reminderSet'));
    } catch (error) {
      Alert.alert(t('common.error'), error instanceof Error ? error.message : String(error));
    } finally {
      setSaving(false);
    }
  };

  const removeEvent = (event: CalendarEvent) => {
    Alert.alert(t('calendar.deleteEvent'), event.title, [
      { text: t('common.cancel'), style: 'cancel' },
      {
        text: t('common.delete'),
        style: 'destructive',
        onPress: async () => {
          try {
            await CoreEngine.deleteEvent(event.id);
            await deleteEventReminder(event.id);
            await reloadEvents();
          } catch (error) {
            Alert.alert(t('common.error'), error instanceof Error ? error.message : String(error));
          }
        },
      },
    ]);
  };

  const convertToGregorian = () => {
    const year = numeric(etYear);
    const month = numeric(etMonth);
    const day = numeric(etDay);
    if (year == null || month == null || day == null) {
      Alert.alert(t('common.error'), t('calendar.invalid'));
      return;
    }
    try {
      setGregResult(CoreEngine.toGregorian(year, month, day));
    } catch {
      setGregResult(null);
      Alert.alert(t('common.error'), t('calendar.invalid'));
    }
  };

  const convertToEthiopian = () => {
    const year = numeric(gregYear);
    const month = numeric(gregMonth);
    const day = numeric(gregDay);
    if (year == null || month == null || day == null) {
      Alert.alert(t('common.error'), t('calendar.invalid'));
      return;
    }
    try {
      setEthResult(CoreEngine.toEthiopian(year, month, day));
    } catch {
      setEthResult(null);
      Alert.alert(t('common.error'), t('calendar.invalid'));
    }
  };

  const weeks = useMemo(() => {
    const padded: (CalendarDay | null)[] = [
      ...Array.from({ length: calendar.days[0].weekday }, () => null),
      ...calendar.days,
    ];
    while (padded.length % 7 !== 0) padded.push(null);
    const rows: (CalendarDay | null)[][] = [];
    for (let i = 0; i < padded.length; i += 7) rows.push(padded.slice(i, i + 7));
    return rows;
  }, [calendar]);

  return (
    <Screen>
      <PageHeader
        title={`${monthName} ${calendar.year}`}
        action={
          <>
            {!isCurrentMonth ? (
              <IconButton
                name="calendar-today"
                label={t('calendar.today')}
                tone="accent"
                onPress={() => {
                  setCursor({ year: todayEth.year, month: todayEth.month });
                  setSelectedDay(todayEth.day);
                }}
              />
            ) : null}
            <IconButton name="chevron-left" label={t('calendar.previous')} tone="text" onPress={() => shiftMonth(-1)} />
            <IconButton name="chevron-right" label={t('calendar.next')} tone="text" onPress={() => shiftMonth(1)} />
          </>
        }
      />

      <View style={styles.weekHeader}>
        {weekdays.map((weekday) => (
          <Text key={weekday} style={[isAmharic ? type.secondary : type.caption, styles.weekHeaderText, { color: theme.muted }]}>
            {weekday}
          </Text>
        ))}
      </View>

      {weeks.map((week, weekIndex) => (
        <View key={weekIndex} style={styles.week}>
          {week.map((day, dayIndex) => {
            if (!day) return <View key={`blank-${dayIndex}`} style={styles.dayCell} />;
            const isSelected = day.day === selected.day;
            const isToday = isCurrentMonth && day.day === todayEth.day;
            const feast = day.holidays.length > 0;
            const hasEvents = eventsOn(day.day).length > 0;
            const greg = gregorianDay(day.gregorian);
            const weekdayLabel = isAmharic ? day.weekdayName : WEEKDAYS_EN[day.weekday % 7];
            const numberColor = isSelected ? theme.background : feast ? theme.rubric : theme.text;
            return (
              <Pressable
                key={day.day}
                accessibilityRole="button"
                accessibilityLabel={`${weekdayLabel} ${day.day}${feast ? `, ${day.holidays[0].nameEn}` : ''}`}
                accessibilityState={{ selected: isSelected }}
                onPress={() => setSelectedDay(day.day)}
                style={styles.dayCell}
              >
                <View
                  style={[
                    styles.dayMark,
                    isToday && !isSelected && { borderColor: theme.text },
                    isSelected && { backgroundColor: theme.text, borderColor: theme.text },
                  ]}
                >
                  <Text style={[styles.dayNumber, { color: numberColor }]}>{day.day}</Text>
                  <Text style={[styles.gregDate, { color: isSelected ? theme.background : theme.muted }]}>
                    {greg.day === 1 && !isAmharic ? gregorianShort(day.gregorian).split(' ')[0] : greg.day}
                  </Text>
                </View>
                <View style={[styles.eventDot, hasEvents && { backgroundColor: theme.accent }]} />
              </Pressable>
            );
          })}
        </View>
      ))}

      <Divider />

      <View style={styles.dayHeader}>
        <Text style={[type.heading, { color: theme.text }]}>{selectedTitle}</Text>
        <Text style={[type.secondary, { color: theme.muted }]}>{selectedGregorian}</Text>
      </View>

      {selected.holidays.map((holiday) => (
        <View key={`${holiday.nameEn}-${holiday.date.day}`} style={styles.feast}>
          <View style={styles.feastText}>
            <Text style={[type.bodyStrong, { color: theme.rubric }]}>{isAmharic ? holiday.nameAm : holiday.nameEn}</Text>
            <Text style={[type.secondary, { color: theme.muted }]}>
              {isAmharic ? holiday.nameEn : holiday.nameAm}
              {holiday.note ? ` · ${holiday.note}` : ''}
            </Text>
          </View>
          {holiday.approximate ? <Tag label={t('calendar.approximate')} /> : null}
        </View>
      ))}

      <Section label={t('calendar.events')} style={styles.events}>
        {selectedEvents.length === 0 && !showEventForm ? (
          <Text style={[type.secondary, styles.noEvents, { color: theme.muted }]}>{t('calendar.noEvents')}</Text>
        ) : null}
        {selectedEvents.map((event) => {
          const meta: string[] = [];
          if (event.repeatYearly) meta.push(t('calendar.repeats'));
          if (event.reminderHour != null) {
            meta.push(
              `${t('calendar.reminder')} ${String(event.reminderHour).padStart(2, '0')}:${String(
                event.reminderMinute ?? 0,
              ).padStart(2, '0')}`,
            );
          }
          return (
            <Row
              key={event.id}
              title={event.title}
              subtitle={meta.join(' · ') || undefined}
              trailing={
                <IconButton name="trash-can-outline" label={t('calendar.deleteEvent')} onPress={() => removeEvent(event)} />
              }
            />
          );
        })}
      </Section>

      {showEventForm ? (
        <View style={styles.form}>
          <TextField
            label={t('calendar.eventTitle')}
            value={eventTitle}
            onChangeText={setEventTitle}
            placeholder={t('calendar.eventTitlePlaceholder')}
            autoFocus
          />
          <View>
            <ToggleRow
              label={t('calendar.repeat')}
              description={t('calendar.repeatHint')}
              value={repeatYearly}
              onValueChange={setRepeatYearly}
            />
            <ToggleRow
              label={t('calendar.remindMe')}
              description={t('calendar.reminderHint')}
              value={remindMe}
              onValueChange={setRemindMe}
            />
          </View>
          {remindMe ? (
            <View style={styles.fieldRow}>
              <TextField
                label={t('calendar.hour')}
                value={reminderHour}
                onChangeText={setReminderHour}
                keyboardType="number-pad"
                style={styles.flex}
              />
              <TextField
                label={t('calendar.minute')}
                value={reminderMinute}
                onChangeText={setReminderMinute}
                keyboardType="number-pad"
                style={styles.flex}
              />
            </View>
          ) : null}
          <View style={styles.formActions}>
            <Button label={t('common.cancel')} kind="text" onPress={() => setShowEventForm(false)} />
            <Button
              label={t('calendar.saveEvent')}
              onPress={() => void saveEvent()}
              disabled={saving || !eventTitle.trim()}
              loading={saving}
            />
          </View>
        </View>
      ) : (
        <View style={styles.addEvent}>
          <Button label={t('calendar.addEvent')} kind="text" icon="plus" onPress={() => setShowEventForm(true)} />
        </View>
      )}

      <Section style={styles.converterSection}>
        <Row
          title={t('calendar.converter')}
          icon="swap-horizontal"
          trailing={<Icon name={showConverter ? 'chevron-up' : 'chevron-down'} color={theme.muted} />}
          onPress={() => setShowConverter((value) => !value)}
        />
      </Section>
      {showConverter ? (
        <View style={styles.converter}>
          <Text style={[type.label, { color: theme.muted }]}>{t('calendar.toGregorian')}</Text>
          <View style={styles.fieldRow}>
            <TextField label={t('calendar.year')} value={etYear} onChangeText={setEtYear} keyboardType="number-pad" style={styles.flex} />
            <TextField label={t('calendar.month')} value={etMonth} onChangeText={setEtMonth} keyboardType="number-pad" style={styles.flex} />
            <TextField label={t('calendar.day')} value={etDay} onChangeText={setEtDay} keyboardType="number-pad" style={styles.flex} />
          </View>
          <View style={styles.convertResult}>
            <Text style={[type.bodyStrong, styles.flex, { color: theme.text }]}>
              {gregResult ? `${gregorianDayMonth(gregResult.iso, language)} ${gregResult.year}` : ''}
            </Text>
            <Button label={t('calendar.toGregorian')} kind="tonal" onPress={convertToGregorian} />
          </View>

          <Divider />

          <Text style={[type.label, styles.convertLabel, { color: theme.muted }]}>{t('calendar.toEthiopian')}</Text>
          <View style={styles.fieldRow}>
            <TextField label={t('calendar.year')} value={gregYear} onChangeText={setGregYear} keyboardType="number-pad" style={styles.flex} />
            <TextField label={t('calendar.month')} value={gregMonth} onChangeText={setGregMonth} keyboardType="number-pad" style={styles.flex} />
            <TextField label={t('calendar.day')} value={gregDay} onChangeText={setGregDay} keyboardType="number-pad" style={styles.flex} />
          </View>
          <View style={styles.convertResult}>
            <View style={styles.flex}>
              {ethResult ? (
                <>
                  <Text style={[type.bodyStrong, { color: theme.text }]}>
                    {CoreEngine.formatDate(ethResult.year, ethResult.month, ethResult.day, 'arabic', true)}
                  </Text>
                  <Text style={[type.secondary, { color: theme.muted }]}>
                    {CoreEngine.formatDate(ethResult.year, ethResult.month, ethResult.day, 'geez', false)}
                  </Text>
                </>
              ) : null}
            </View>
            <Button label={t('calendar.toEthiopian')} kind="tonal" onPress={convertToEthiopian} />
          </View>
        </View>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  weekHeader: { flexDirection: 'row', marginBottom: spacing.xxs },
  weekHeaderText: { flex: 1, textAlign: 'center' },
  week: { flexDirection: 'row' },
  dayCell: { flex: 1, alignItems: 'center', paddingVertical: 2 },
  dayMark: {
    width: 44,
    height: 44,
    borderRadius: radii.md,
    borderWidth: 1.5,
    borderColor: 'transparent',
    alignItems: 'center',
    justifyContent: 'center',
  },
  dayNumber: { fontSize: 16, lineHeight: 20, fontWeight: '700' },
  gregDate: { fontSize: 11, lineHeight: 13, fontWeight: '500' },
  eventDot: { width: 4, height: 4, borderRadius: 2, marginTop: 2 },
  dayHeader: { paddingTop: spacing.md, gap: 2 },
  feast: { flexDirection: 'row', alignItems: 'center', gap: spacing.sm, marginTop: spacing.sm },
  feastText: { flex: 1 },
  events: { marginTop: spacing.md },
  noEvents: { paddingVertical: spacing.xs },
  addEvent: { alignItems: 'flex-start', marginLeft: -spacing.sm },
  form: { gap: spacing.sm, marginTop: spacing.sm },
  fieldRow: { flexDirection: 'row', gap: spacing.xs },
  formActions: { flexDirection: 'row', justifyContent: 'flex-end', gap: spacing.xs },
  converterSection: { marginTop: spacing.md },
  converter: { gap: spacing.sm, paddingBottom: spacing.md },
  convertLabel: { marginTop: spacing.xs },
  convertResult: { flexDirection: 'row', alignItems: 'center', gap: spacing.sm },
});
