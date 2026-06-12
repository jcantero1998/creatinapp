/**
 * High-level notification service.
 *
 * Coordinates: permissions, channels, categories, scheduling of the daily
 * reminder, water reminder and the "Creatina Police" escalation.
 *
 * Stays away from React: callers (TanStack mutations, settings screen)
 * import the functions directly.
 */
import * as Notifications from "expo-notifications";

import { POLICE_SCHEDULE } from "@/domain/police";
import i18n from "@/i18n";

import { ACTION, CATEGORY, ensureCategories } from "./categories";
import { CHANNEL, ensureChannels } from "./channels";

// Tag used to group reminders so we can cancel them as a unit.
const SCHEDULED_TAGS = {
  daily: "creatina-daily-reminder",
  water: "creatina-water-reminder",
  policePrefix: "creatina-police-stage-",
} as const;

/** Foreground notification behaviour. Called once on app start. */
export function configureForeground(): void {
  Notifications.setNotificationHandler({
    handleNotification: async () => ({
      shouldShowAlert: true,
      shouldShowBanner: true,
      shouldShowList: true,
      shouldPlaySound: true,
      shouldSetBadge: false,
    }),
  });
}

/** Ask the OS for permission to post notifications. */
export async function requestPermissions(): Promise<boolean> {
  const settings = await Notifications.getPermissionsAsync();
  if (settings.granted) return true;
  const next = await Notifications.requestPermissionsAsync({
    ios: { allowAlert: true, allowBadge: false, allowSound: true },
  });
  return next.granted;
}

/** One-shot init: handler + channels + categories + permission prompt. */
export async function initializeNotifications(): Promise<void> {
  configureForeground();
  await ensureChannels();
  await ensureCategories();
}

function parseTime(time: string): { hour: number; minute: number } {
  const [hh, mm] = time.split(":").map((s) => parseInt(s, 10));
  return {
    hour: Number.isFinite(hh) ? Math.max(0, Math.min(23, hh!)) : 9,
    minute: Number.isFinite(mm) ? Math.max(0, Math.min(59, mm!)) : 0,
  };
}

/**
 * Pick a funny one-liner from the i18n message pool. Used as the body
 * of the daily reminder so the user gets a different vibe each time it
 * is (re)scheduled.
 *
 * `mood` lets the caller bias the tone: 'good' / 'ok' / 'bad'. When not
 * provided we union all three pools so any one might fire.
 */
function pickReminderBody(mood?: "good" | "ok" | "bad"): string {
  const moods: Array<"good" | "ok" | "bad"> = mood
    ? [mood]
    : ["good", "ok", "bad"];
  const pool = moods.flatMap((m) => {
    const arr = i18n.t(`messages.${m}`, { returnObjects: true }) as unknown;
    return Array.isArray(arr) ? (arr as string[]) : [];
  });
  if (pool.length === 0) return i18n.t("notifications.daily.body");
  return pool[Math.floor(Math.random() * pool.length)]!;
}

/**
 * Cancel and re-schedule the daily creatine reminder.
 *
 * Each rescheduling picks a fresh funny one-liner so the user does not
 * see the exact same body every single day. The `mood` argument lets
 * callers (e.g. the Home screen after `takeDose`) bias the tone.
 */
export async function scheduleDailyReminder(
  timeLocal: string,
  mood?: "good" | "ok" | "bad",
): Promise<string> {
  await cancelByTag(SCHEDULED_TAGS.daily);
  const { hour, minute } = parseTime(timeLocal);
  const id = await Notifications.scheduleNotificationAsync({
    identifier: SCHEDULED_TAGS.daily,
    content: {
      title: i18n.t("notifications.daily.title"),
      body: pickReminderBody(mood),
      categoryIdentifier: CATEGORY.dose,
      data: { tag: SCHEDULED_TAGS.daily, action: ACTION.tookDose },
      sticky: true,
      autoDismiss: false,
    },
    trigger: {
      type: Notifications.SchedulableTriggerInputTypes.DAILY,
      hour,
      minute,
      channelId: CHANNEL.daily,
    },
  });
  return id;
}

/**
 * Schedule the (optional) water reminder, fired a few minutes after the
 * daily reminder so the user takes them together.
 */
export async function scheduleWaterReminder(
  timeLocal: string,
  offsetMinutes = 2,
): Promise<string | null> {
  await cancelByTag(SCHEDULED_TAGS.water);
  const { hour, minute } = parseTime(timeLocal);
  const total = hour * 60 + minute + offsetMinutes;
  const wrapped = ((total % (24 * 60)) + 24 * 60) % (24 * 60);
  return Notifications.scheduleNotificationAsync({
    identifier: SCHEDULED_TAGS.water,
    content: {
      title: i18n.t("notifications.water.title"),
      body: i18n.t("notifications.water.body"),
      data: { tag: SCHEDULED_TAGS.water },
    },
    trigger: {
      type: Notifications.SchedulableTriggerInputTypes.DAILY,
      hour: Math.floor(wrapped / 60),
      minute: wrapped % 60,
      channelId: CHANNEL.water,
    },
  });
}

/**
 * Queue the Creatina Police follow-ups for today. Each stage is a one-off
 * time-interval trigger, so they auto-expire after firing. Callers must
 * cancel them with `cancelPoliceFollowups()` when the user confirms.
 *
 * `referenceDate` is the moment of the original reminder; the follow-ups
 * fire at `referenceDate + stage.delayMinutes`.
 */
export async function schedulePoliceFollowups(
  referenceDate: Date = new Date(),
): Promise<void> {
  await cancelPoliceFollowups();
  const now = Date.now();
  for (const stage of POLICE_SCHEDULE) {
    const fireAt = referenceDate.getTime() + stage.delayMinutes * 60_000;
    const seconds = Math.max(1, Math.round((fireAt - now) / 1000));
    await Notifications.scheduleNotificationAsync({
      identifier: `${SCHEDULED_TAGS.policePrefix}${stage.index}`,
      content: {
        title: i18n.t(stage.i18n.title),
        body: i18n.t(stage.i18n.body, { minutes: stage.delayMinutes }),
        categoryIdentifier: CATEGORY.dose,
        data: { tag: "police", stage: stage.index, action: ACTION.tookDose },
        sticky: false,
      },
      trigger: {
        type: Notifications.SchedulableTriggerInputTypes.TIME_INTERVAL,
        seconds,
        channelId: CHANNEL.police,
      },
    });
  }
}

/** Cancel every Creatina Police follow-up still pending. */
export async function cancelPoliceFollowups(): Promise<void> {
  for (const stage of POLICE_SCHEDULE) {
    await Notifications.cancelScheduledNotificationAsync(
      `${SCHEDULED_TAGS.policePrefix}${stage.index}`,
    ).catch(() => undefined);
  }
}

/** Dismiss the daily reminder if it's currently displayed (e.g. on confirm). */
export async function dismissDailyReminder(): Promise<void> {
  await Notifications.dismissNotificationAsync(SCHEDULED_TAGS.daily).catch(
    () => undefined,
  );
}

/** Cancel a scheduled notification by its tag. */
async function cancelByTag(tag: string): Promise<void> {
  await Notifications.cancelScheduledNotificationAsync(tag).catch(
    () => undefined,
  );
}

export { ACTION, CATEGORY, CHANNEL };

