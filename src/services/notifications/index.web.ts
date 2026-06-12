/**
 * Web-only no-op stub for the notifications service.
 *
 * `expo-notifications` registers a global push-token listener at module load
 * time, which prints `[expo-notifications] Listening to push token changes
 * is not yet fully supported on web` in the browser console. There is no
 * legitimate use-case for the package on web — we ship native Android/iOS
 * for actual reminders — so we keep `expo-notifications` (and its sibling
 * `categories.ts` / `channels.ts`) entirely out of the web bundle by
 * exposing this stub via Metro's `.web.ts` resolution.
 *
 * Every exported function is a no-op that resolves successfully. Callers
 * (`onboarding`, `settings`, `take-dose`, `_layout`, `use-police-escalation`)
 * remain platform-agnostic.
 */

/** Re-export the same constants as the native module so consumers compile. */
export const CATEGORY = {
  dose: "creatina-dose",
} as const;

export const ACTION = {
  tookDose: "creatina-took",
} as const;

export const CHANNEL = {
  daily: "creatina-daily",
  police: "creatina-police",
  water: "creatina-water",
} as const;

export function configureForeground(): void {
  // no-op on web
}

export async function requestPermissions(): Promise<boolean> {
  // No real prompt on web; pretend the user accepted so the onboarding
  // flow can move on. A future PWA build can wire `Notification.requestPermission()` here.
  return true;
}

export async function initializeNotifications(): Promise<void> {
  // no-op on web
}

export async function scheduleDailyReminder(
  _timeLocal: string,
  _mood?: "good" | "ok" | "bad",
): Promise<string> {
  return "web-stub-daily";
}

export async function scheduleWaterReminder(
  _timeLocal: string,
  _offsetMinutes = 2,
): Promise<string | null> {
  return null;
}

export async function schedulePoliceFollowups(
  _referenceDate: Date = new Date(),
): Promise<void> {
  // no-op
}

export async function cancelPoliceFollowups(): Promise<void> {
  // no-op
}

export async function dismissDailyReminder(): Promise<void> {
  // no-op
}
