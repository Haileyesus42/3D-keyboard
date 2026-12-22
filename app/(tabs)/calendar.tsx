import { useCallback, useMemo, useState } from 'react';
import { Ionicons } from '@expo/vector-icons';
import { Alert, Pressable, StyleSheet, Text, View } from 'react-native';
import { useFocusEffect } from 'expo-router';
import {
  BodyText,
  Button,
  Card,
  Divider,
  IconButton,
  LabeledInput,
  PageHeader,
  Pill,
  Screen,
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
import { deleteEventReminder, scheduleEventReminder } from '@/lib/reminders';
import { fonts } from '@/lib/theme';
import { useAppTheme } from '@/lib/useAppTheme';

const WEEKDAYS_AM = ['እሑ', 'ሰኞ', 'ማክ', 'ረቡ', 'ሐሙ', 'ዓር', 'ቅዳ'];
const WEEKDAYS_EN = ['Su', 'Mo', 'Tu', 'We', 'Th', 'Fr', 'Sa'];
const WEEKDAYS_FULL_EN = [
  'Sunday',
  'Monday',
  'Tuesday',
  'Wednesday',
  'Thursday',
  'Friday',
  'Saturday',
];
const ETHIOPIAN_MONTHS_EN = [
  'Meskerem',
  'Tikimt',
  'Hidar',
  'Tahsas',
  'Tir',
  'Yekatit',
  'Megabit',
  'Miazia',
  'Ginbot',
  'Sene',
  'Hamle',
  'Nehase',
  'Pagume',
];

function gregorianShort(iso: string): string {
  const [, month, day] = iso.split('-').map(Number);
  const shortMonths = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
  return `${shortMonths[(month - 1) % 12]} ${day}`;
}

function numeric(value: string): number | null {
  const parsed = Number.parseInt(value, 10);
  return Number.isFinite(parsed) ? parsed : null;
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
  const selectedEvents = events.filter(
    (event) =>
      event.month === cursor.month &&
      event.day === selected.day &&
      (event.repeatYearly || event.year === cursor.year),
  );

  const isAmharic = language === 'am';
  const weekdays = isAmharic ? WEEKDAYS_AM : WEEKDAYS_EN;
  const monthName = isAmharic
    ? calendar.monthName
    : ETHIOPIAN_MONTHS_EN[(cursor.month - 1) % 13];
  const selectedTitle = isAmharic
    ? CoreEngine.formatDate(cursor.year, cursor.month, selected.day, 'geez', true)
    : `${WEEKDAYS_FULL_EN[selected.weekday % 7]}, ${monthName} ${selected.day}, ${cursor.year}`;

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
      else Alert.alert(t('calendar.eventSaved'));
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
      <PageHeader title={t('calendar.title')} />

      <Card>
        <View style={styles.monthBar}>
          <IconButton
            name="chevron-back"
            label={t('calendar.previous')}
            kind="secondary"
            onPress={() => shiftMonth(-1)}
          />
          <Text style={[styles.monthTitle, { color: theme.text }]}>
            {monthName} {calendar.year}
          </Text>
          <IconButton
            name="chevron-forward"
            label={t('calendar.next')}
            kind="secondary"
            onPress={() => shiftMonth(1)}
          />
          <IconButton
            name="today-outline"
            label={t('calendar.today')}
            onPress={() => {
              setCursor({ year: todayEth.year, month: todayEth.month });
              setSelectedDay(todayEth.day);
            }}
          />
        </View>

        <View style={styles.weekHeader}>
          {weekdays.map((weekday) => (
            <Text key={weekday} style={[styles.weekHeaderText, { color: theme.muted }]}>
              {weekday}
            </Text>
          ))}
        </View>

        {weeks.map((week, weekIndex) => (
          <View key={weekIndex} style={styles.week}>
            {week.map((day, dayIndex) => {
              if (!day) return <View key={`blank-${dayIndex}`} style={styles.dayCell} />;
              const isSelected = day.day === selected.day;
              const isToday =
                cursor.year === todayEth.year &&
                cursor.month === todayEth.month &&
                day.day === todayEth.day;
              const holiday = day.holidays.length > 0;
              const weekdayLabel = isAmharic
                ? day.weekdayName
                : WEEKDAYS_FULL_EN[day.weekday % 7];
              return (
                <Pressable
                  key={day.day}
                  accessibilityRole="button"
                  accessibilityLabel={`${weekdayLabel} ${day.day}`}
                  accessibilityState={{ selected: isSelected }}
                  onPress={() => setSelectedDay(day.day)}
                  style={[
                    styles.dayCell,
                    styles.dayPressable,
                    isSelected && {
                      backgroundColor: theme.accentSoft,
                      borderColor: theme.accent,
                    },
                    isToday && !isSelected && { borderColor: theme.accent },
                  ]}
                >
                  <Text
                    style={[
                      styles.dayNumber,
                      { color: isSelected ? theme.accent : theme.text },
                    ]}
                  >
                    {day.day}
                  </Text>
                  <Text style={[styles.gregDate, { color: theme.muted }]}>
                    {gregorianShort(day.gregorian)}
                  </Text>
                  {holiday ? <View style={[styles.holidayDot, { backgroundColor: theme.warning }]} /> : null}
                </Pressable>
              );
            })}
          </View>
        ))}

      </Card>

      <Card>
        <Text style={[styles.selectedTitle, { color: theme.text }]}>{selectedTitle}</Text>
        <BodyText muted>{selected.gregorian}</BodyText>

        {selected.holidays.length > 0 ? (
          <>
            <Divider />
            <Text style={[styles.subLabel, { color: theme.muted }]}>{t('calendar.holidays')}</Text>
            {selected.holidays.map((holiday) => (
              <View key={`${holiday.nameEn}-${holiday.date.day}`} style={styles.holidayRow}>
                <View style={[styles.holidayDot, { backgroundColor: theme.warning }]} />
                <View style={styles.holidayText}>
                  <Text style={[styles.holidayName, { color: theme.text }]}>{holiday.nameAm}</Text>
                  <Text style={[styles.holidayEn, { color: theme.muted }]}>{holiday.nameEn}</Text>
                  {holiday.note ? (
                    <Text style={[styles.holidayNote, { color: theme.muted }]}>{holiday.note}</Text>
                  ) : null}
                </View>
                {holiday.approximate ? <Pill label={t('calendar.approximate')} tone="warning" /> : null}
              </View>
            ))}
          </>
        ) : null}

        <Divider />
        <Text style={[styles.subLabel, { color: theme.muted }]}>{t('calendar.events')}</Text>
        {selectedEvents.length === 0 ? (
          <BodyText muted>{t('calendar.noEvents')}</BodyText>
        ) : (
          selectedEvents.map((event) => {
            const meta: string[] = [];
            if (event.repeatYearly) meta.push(t('calendar.repeats'));
            meta.push(
              event.reminderHour != null
                ? `${t('calendar.reminder')} ${event.reminderHour
                    .toString()
                    .padStart(2, '0')}:${(event.reminderMinute ?? 0).toString().padStart(2, '0')}`
                : t('calendar.noReminder'),
            );
            return (
              <View key={event.id} style={[styles.eventRow, { borderColor: theme.border }]}>
                <View style={styles.eventText}>
                  <Text style={[styles.eventTitle, { color: theme.text }]}>{event.title}</Text>
                  <Text style={[styles.eventMeta, { color: theme.muted }]}>
                    {meta.join(' · ')}
                  </Text>
                </View>
                <Button
                  label={t('common.delete')}
                  kind="quiet"
                  onPress={() => removeEvent(event)}
                  style={styles.eventDelete}
                />
              </View>
            );
          })
        )}

        <Divider />
        <Button
          label={showEventForm ? t('common.cancel') : t('calendar.addEvent')}
          kind="secondary"
          icon={
            <Ionicons
              name={showEventForm ? 'close-outline' : 'add-outline'}
              size={18}
              color={theme.text}
            />
          }
          onPress={() => setShowEventForm((value) => !value)}
        />
        {showEventForm ? (
          <View style={styles.eventForm}>
            <LabeledInput
              label={t('calendar.eventTitle')}
              value={eventTitle}
              onChangeText={setEventTitle}
              placeholder={t('calendar.eventTitlePlaceholder')}
            />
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
            {remindMe ? (
              <View style={styles.timeRow}>
                <LabeledInput
                  label={t('calendar.hour')}
                  value={reminderHour}
                  onChangeText={setReminderHour}
                  keyboardType="number-pad"
                  style={styles.timeField}
                />
                <LabeledInput
                  label={t('calendar.minute')}
                  value={reminderMinute}
                  onChangeText={setReminderMinute}
                  keyboardType="number-pad"
                  style={styles.timeField}
                />
              </View>
            ) : null}
            <Button
              label={t('calendar.saveEvent')}
              onPress={() => void saveEvent()}
              disabled={saving || !eventTitle.trim()}
              loading={saving}
            />
          </View>
        ) : null}
      </Card>

      <Button
        label={showConverter ? t('common.close') : t('calendar.converter')}
        kind="secondary"
        icon={
          <Ionicons
            name={showConverter ? 'close-outline' : 'swap-horizontal-outline'}
            size={18}
            color={theme.text}
          />
        }
        onPress={() => setShowConverter((value) => !value)}
      />
      {showConverter ? (
        <Card>
          <Text style={[styles.subLabel, { color: theme.muted }]}>{t('calendar.toGregorian')}</Text>
        <View style={styles.convertRow}>
          <LabeledInput
            label={t('calendar.year')}
            value={etYear}
            onChangeText={setEtYear}
            keyboardType="number-pad"
            style={styles.convertField}
          />
          <LabeledInput
            label={t('calendar.month')}
            value={etMonth}
            onChangeText={setEtMonth}
            keyboardType="number-pad"
            style={styles.convertField}
          />
          <LabeledInput
            label={t('calendar.day')}
            value={etDay}
            onChangeText={setEtDay}
            keyboardType="number-pad"
            style={styles.convertField}
          />
        </View>
        <Button label={t('calendar.toGregorian')} kind="secondary" onPress={convertToGregorian} />
        {gregResult ? (
          <BodyText style={[styles.convertResult, { color: theme.accent }]}>
            {gregResult.iso}
          </BodyText>
        ) : null}

        <Divider />

        <Text style={[styles.subLabel, { color: theme.muted }]}>{t('calendar.toEthiopian')}</Text>
        <View style={styles.convertRow}>
          <LabeledInput
            label={t('calendar.year')}
            value={gregYear}
            onChangeText={setGregYear}
            keyboardType="number-pad"
            style={styles.convertField}
          />
          <LabeledInput
            label={t('calendar.month')}
            value={gregMonth}
            onChangeText={setGregMonth}
            keyboardType="number-pad"
            style={styles.convertField}
          />
          <LabeledInput
            label={t('calendar.day')}
            value={gregDay}
            onChangeText={setGregDay}
            keyboardType="number-pad"
            style={styles.convertField}
          />
        </View>
        <Button label={t('calendar.toEthiopian')} kind="secondary" onPress={convertToEthiopian} />
        {ethResult ? (
          <View style={styles.ethResult}>
            <BodyText style={{ color: theme.accent }}>
              {CoreEngine.formatDate(ethResult.year, ethResult.month, ethResult.day, 'arabic', true)}
            </BodyText>
            <BodyText muted>
              {CoreEngine.formatDate(ethResult.year, ethResult.month, ethResult.day, 'geez', false)}
            </BodyText>
            <BodyText muted>
              {CoreEngine.formatDate(ethResult.year, ethResult.month, ethResult.day, 'words', false)}
            </BodyText>
          </View>
        ) : null}
        </Card>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  monthBar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 2,
    marginBottom: 10,
  },
  monthTitle: {
    fontFamily: fonts.display,
    fontSize: 19,
    fontWeight: '700',
    textAlign: 'center',
    flex: 1,
  },
  weekHeader: { flexDirection: 'row', marginBottom: 2 },
  weekHeaderText: { flex: 1, textAlign: 'center', fontSize: 10, fontWeight: '800', letterSpacing: 0.2 },
  week: { flexDirection: 'row' },
  dayCell: {
    flex: 1,
    height: 46,
    margin: 2,
    borderRadius: 9,
    alignItems: 'center',
    justifyContent: 'center',
    borderWidth: 1,
    borderColor: 'transparent',
  },
  dayPressable: { borderWidth: 1, borderColor: 'transparent' },
  dayNumber: { fontSize: 15.5, fontWeight: '700' },
  gregDate: { fontSize: 10, marginTop: 1 },
  holidayDot: { width: 5, height: 5, borderRadius: 3 },
  selectedTitle: {
    fontFamily: fonts.display,
    fontSize: 18,
    fontWeight: '700',
    marginBottom: 2,
    lineHeight: 24,
  },
  subLabel: {
    fontSize: 10.5,
    fontWeight: '800',
    letterSpacing: 0.6,
    marginBottom: 6,
    textTransform: 'uppercase',
  },
  holidayRow: { flexDirection: 'row', alignItems: 'flex-start', gap: 8, marginTop: 4 },
  holidayText: { flex: 1 },
  holidayName: { fontSize: 14, fontWeight: '600' },
  holidayEn: { fontSize: 12, marginTop: 1 },
  holidayNote: { fontSize: 11, marginTop: 1, lineHeight: 15 },
  eventRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    borderLeftWidth: 3,
    paddingLeft: 9,
    paddingVertical: 4,
    marginBottom: 4,
  },
  eventText: { flex: 1 },
  eventTitle: { fontSize: 14, fontWeight: '600' },
  eventMeta: { fontSize: 11.5, marginTop: 2 },
  eventDelete: { minHeight: 44, paddingHorizontal: 4 },
  eventForm: { marginTop: 4 },
  timeRow: { flexDirection: 'row', gap: 8 },
  timeField: { flex: 1 },
  convertRow: { flexDirection: 'row', gap: 6, marginBottom: 4 },
  convertField: { flex: 1 },
  convertResult: { fontSize: 16, fontWeight: '700', marginTop: 6, marginBottom: 4 },
  ethResult: { marginTop: 6 },
});
