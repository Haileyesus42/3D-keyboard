import { PermissionsAndroid, Platform } from 'react-native';
import { CoreEngine, type CalendarEvent } from './core';

async function hasPermission(request: boolean): Promise<boolean> {
  if (Platform.OS !== 'android') return false;
  // Android 13+ gates notifications behind a runtime permission.
  if (Platform.Version >= 33) {
    const permission = PermissionsAndroid.PERMISSIONS.POST_NOTIFICATIONS;
    let granted = await PermissionsAndroid.check(permission);
    if (!granted && request) {
      const result = await PermissionsAndroid.request(permission, {
        title: 'Fidel calendar reminders',
        message:
          'Allow Fidel to show local reminders for birthdays, tazkar memorials and other events?',
        buttonPositive: 'Allow',
        buttonNegative: 'Not now',
      });
      granted = result === PermissionsAndroid.RESULTS.GRANTED;
    }
    return granted && CoreEngine.areNotificationsEnabled();
  }
  return CoreEngine.areNotificationsEnabled();
}

export type ReminderResult = 'scheduled' | 'denied' | 'past' | 'none';

/**
 * Schedules the next occurrence with the native AlarmManager. Repeating events
 * are re-armed on every app start, which keeps the yearly recurrence correct
 * even though the Gregorian date moves each year.
 */
export async function scheduleEventReminder(
  event: CalendarEvent,
  requestPermission: boolean,
): Promise<ReminderResult> {
  if (event.reminderHour == null || event.reminderMinute == null) {
    await CoreEngine.cancelReminder(event.id);
    return 'none';
  }
  const granted = await hasPermission(requestPermission);
  if (!granted) return 'denied';

  const occurrence = nextOccurrence(event, event.reminderHour, event.reminderMinute);
  if (!occurrence) {
    await CoreEngine.cancelReminder(event.id);
    return 'past';
  }

  const { ethiopian, fireDate } = occurrence;
  const dateLabel = CoreEngine.formatDate(
    ethiopian.year,
    ethiopian.month,
    ethiopian.day,
    'geez',
    true,
  );
  const time = `${event.reminderHour.toString().padStart(2, '0')}:${event.reminderMinute
    .toString()
    .padStart(2, '0')}`;
  await CoreEngine.scheduleReminder(
    event.id,
    event.title,
    `${dateLabel} · ${time}`,
    fireDate.getTime(),
  );
  return 'scheduled';
}

function nextOccurrence(
  event: CalendarEvent,
  hour: number,
  minute: number,
): {
  ethiopian: { year: number; month: number; day: number };
  gregorian: { year: number; month: number; day: number; iso: string };
  fireDate: Date;
} | null {
  const todayEth = CoreEngine.today().ethiopian;
  const now = Date.now();
  const firstYear = event.repeatYearly
    ? Math.max(event.year, todayEth.year)
    : event.year;
  const lastYear = event.repeatYearly ? firstYear + 8 : firstYear;

  for (let year = firstYear; year <= lastYear; year++) {
    let gregorian;
    try {
      gregorian = CoreEngine.toGregorian(year, event.month, event.day);
    } catch {
      continue;
    }
    const fireDate = new Date(
      gregorian.year,
      gregorian.month - 1,
      gregorian.day,
      hour,
      minute,
      0,
      0,
    );
    if (fireDate.getTime() > now) {
      return {
        ethiopian: { year, month: event.month, day: event.day },
        gregorian,
        fireDate,
      };
    }
    if (!event.repeatYearly) return null;
  }
  return null;
}

export async function deleteEventReminder(eventId: string) {
  await CoreEngine.cancelReminder(eventId);
}

/** Called on launch. It checks permission but never prompts. */
export async function syncAllReminders() {
  try {
    const granted = await hasPermission(false);
    if (!granted) return;
    const events = await CoreEngine.listEvents();
    for (const event of events) {
      if (event.reminderHour != null && event.reminderMinute != null) {
        await scheduleEventReminder(event, false);
      }
    }
  } catch (error) {
    console.warn('Could not sync reminders', error);
  }
}
