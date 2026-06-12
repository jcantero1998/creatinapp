/**
 * Android notification channels.
 *
 * Android 8+ requires every notification to be routed through a channel.
 * We define two: the daily reminder and the escalating Creatina Police.
 */
import * as Notifications from "expo-notifications";
import { Platform } from "react-native";

import i18n from "@/i18n";

export const CHANNEL = {
  daily: "creatina-daily",
  police: "creatina-police",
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
}
