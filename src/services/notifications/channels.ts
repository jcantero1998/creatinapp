/**
 * Android notification channels.
 *
 * Android 8+ requires every notification to be routed through a channel.
 * We define three: the daily reminder, the escalating Creatina Police,
 * and an optional water-with-creatine reminder.
 */
import * as Notifications from "expo-notifications";
import { Platform } from "react-native";

import i18n from "@/i18n";

export const CHANNEL = {
  daily: "creatina-daily",
  police: "creatina-police",
  water: "creatina-water",
} as const;

export type ChannelId = (typeof CHANNEL)[keyof typeof CHANNEL];

/** Create (or update) all notification channels. No-op on iOS / web. */
export async function ensureChannels(): Promise<void> {
  if (Platform.OS !== "android") return;
  await Notifications.setNotificationChannelAsync(CHANNEL.daily, {
    name: i18n.t("notifications.channels.dailyName"),
    description: i18n.t("notifications.channels.dailyDescription"),
    importance: Notifications.AndroidImportance.HIGH,
    enableVibrate: true,
    enableLights: true,
    lightColor: "#0061A4",
  });
  await Notifications.setNotificationChannelAsync(CHANNEL.police, {
    name: i18n.t("notifications.channels.policeName"),
    description: i18n.t("notifications.channels.policeDescription"),
    importance: Notifications.AndroidImportance.MAX,
    enableVibrate: true,
    enableLights: true,
    lightColor: "#BA1A1A",
  });
  await Notifications.setNotificationChannelAsync(CHANNEL.water, {
    name: i18n.t("notifications.channels.waterName"),
    description: i18n.t("notifications.channels.waterDescription"),
    importance: Notifications.AndroidImportance.DEFAULT,
    enableVibrate: false,
    lightColor: "#3D7AB0",
  });
}
