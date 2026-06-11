/**
 * Schedule "Creatina Police" follow-ups whenever the user enters the app
 * past the daily reminder time without having confirmed the dose.
 *
 * This is a best-effort fallback for the v1 spec: a true background
 * escalation that runs while the app is killed needs a headless task
 * registered via `Notifications.registerTaskAsync` — that lands in v2.
 */
import { useQuery } from "@tanstack/react-query";
import { useEffect, useRef } from "react";
import { AppState, type AppStateStatus } from "react-native";

import { QK } from "@/core/query-client";
import { listAllLogs } from "@/data/repositories/dose-logs";
import { findDailyReminder } from "@/data/repositories/reminders";
import { takenToday } from "@/domain/streak";
import type { DoseLog } from "@/domain/types";
import { schedulePoliceFollowups } from "@/services/notifications";
import { useSettingsStore } from "@/state/settings-store";

function buildReminderDateForToday(time: string): Date | null {
  const [hh, mm] = time.split(":").map((v) => parseInt(v, 10));
  if (!Number.isFinite(hh) || !Number.isFinite(mm)) return null;
  const d = new Date();
  d.setHours(hh!, mm!, 0, 0);
  return d;
}

export function usePoliceEscalation() {
  const policeEnabled = useSettingsStore((s) => s.policeEnabled);
  const logsQuery = useQuery({
    queryKey: QK.allLogs,
    queryFn: () => listAllLogs(),
  });
  const reminderQuery = useQuery({
    queryKey: QK.reminders,
    queryFn: () => findDailyReminder(),
  });
  const lastScheduledForDateRef = useRef<string | null>(null);

  useEffect(() => {
    function maybeSchedule() {
      if (!policeEnabled) return;
      const reminder = reminderQuery.data;
      if (!reminder || !reminder.enabled) return;
      const logs: DoseLog[] = logsQuery.data ?? [];
      if (takenToday(logs)) return;
      const referenceDate = buildReminderDateForToday(reminder.timeLocal);
      if (!referenceDate) return;
      if (referenceDate.getTime() > Date.now()) {
        // Reminder hour hasn't passed yet today — nothing to escalate.
        return;
      }
      const isoDay = referenceDate.toISOString().slice(0, 10);
      if (lastScheduledForDateRef.current === isoDay) return;
      lastScheduledForDateRef.current = isoDay;
      void schedulePoliceFollowups(referenceDate).catch(() => undefined);
    }

    maybeSchedule();
    const sub = AppState.addEventListener("change", (state: AppStateStatus) => {
      if (state === "active") maybeSchedule();
    });
    return () => sub.remove();
  }, [policeEnabled, reminderQuery.data, logsQuery.data]);
}
