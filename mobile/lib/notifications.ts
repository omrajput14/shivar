import * as Notifications from 'expo-notifications';

const CHANNEL_ID = 'farm-reminders';
let handlerConfigured = false;

function ensureHandlerConfigured(): void {
  if (handlerConfigured) return;
  try {
    Notifications.setNotificationHandler({
      handleNotification: async () => ({
        shouldShowBanner: true,
        shouldShowList: true,
        shouldPlaySound: true,
        shouldSetBadge: false,
      }),
    });
    handlerConfigured = true;
  } catch {
    // Gracefully skip if notification runtime is unavailable
  }
}

async function ensureChannel(): Promise<void> {
  try {
    await Notifications.setNotificationChannelAsync(CHANNEL_ID, {
      name: 'Farm & Spray Reminders',
      importance: Notifications.AndroidImportance.DEFAULT,
      sound: 'default',
    });
  } catch {
    // Non-Android or restricted environment
  }
}

/**
 * Schedules a local OS notification for 7:00 AM on the due date
 * (or 60 minutes from now if due today past 7:00 AM).
 * Returns the notification identifier, or null if permissions are denied / unavailable.
 */
export async function scheduleFarmReminder(
  title: string,
  body: string,
  dueTs: number
): Promise<string | null> {
  try {
    ensureHandlerConfigured();
    await ensureChannel();

    const current = await Notifications.getPermissionsAsync();
    let granted = current.granted;
    if (!granted && current.canAskAgain) {
      const asked = await Notifications.requestPermissionsAsync();
      granted = asked.granted;
    }
    if (!granted) return null;

    const now = Date.now();
    const target = new Date(dueTs);
    target.setHours(7, 0, 0, 0);

    // If due date is today and 7 AM has already passed, schedule 60 min from now
    let triggerMs = target.getTime();
    if (triggerMs <= now + 60_000) {
      triggerMs = now + 60 * 60_000;
    }

    const id = await Notifications.scheduleNotificationAsync({
      content: {
        title,
        body,
        sound: true,
      },
      trigger: {
        type: Notifications.SchedulableTriggerInputTypes.DATE,
        date: new Date(triggerMs),
        channelId: CHANNEL_ID,
      },
    });
    return id;
  } catch {
    return null;
  }
}

export async function cancelFarmReminder(notificationId?: string | null): Promise<void> {
  if (!notificationId) return;
  try {
    await Notifications.cancelScheduledNotificationAsync(notificationId);
  } catch {
    // Ignore if already delivered or cancelled
  }
}
