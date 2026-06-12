/**
 * Hook bundle for the Home screen.
 *
 * Reads the dose history, current streak, best streak, today's log and a
 * mutation to confirm the dose. UI components consume this through a
 * single hook to keep render logic clean.
 */
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { QK } from "@/core/query-client";
import { listAllLogs } from "@/data/repositories/dose-logs";
import { getProfile } from "@/data/repositories/profile";
import { findDailyReminder } from "@/data/repositories/reminders";
import { moodFromAdherence } from "@/domain/messages";
import {
  bestStreak,
  currentStreak,
  takenToday,
  totalTaken,
} from "@/domain/streak";
import type { DoseLog } from "@/domain/types";
import { useSettingsStore } from "@/state/settings-store";

import { takeDose, type TakeDoseResult } from "./take-dose";

export function useHomeState() {
  const logsQuery = useQuery({
    queryKey: QK.allLogs,
    queryFn: listAllLogs,
  });
  const profileQuery = useQuery({
    queryKey: QK.profile,
    queryFn: getProfile,
  });
  const reminderQuery = useQuery({
    queryKey: QK.reminders,
    queryFn: findDailyReminder,
  });

  const logs = logsQuery.data ?? [];
  const profile = profileQuery.data;
  const reminder = reminderQuery.data;

  // The persisted reminders table is the source of truth on native, but the
  // web preview runs against a no-op SQLite stub, so the row is never
  // populated. Fall back to the Zustand settings store (AsyncStorage-backed),
  // which is always present and reflects whatever the user picked in
  // Settings → "Hora del recordatorio". When the daily reminder is fully
  // disabled in settings we explicitly hide the time.
  const settingsReminderTime = useSettingsStore((s) => s.reminderTime);
  const settingsReminderEnabled = useSettingsStore((s) => s.reminderEnabled);
  const persistedTime = reminder?.enabled ? reminder.timeLocal : null;
  const fallbackTime = settingsReminderEnabled ? settingsReminderTime : null;
  const nextDoseTime = persistedTime ?? fallbackTime;

  return {
    loading: logsQuery.isLoading || profileQuery.isLoading,
    logs,
    profile,
    reminder,
    currentStreak: currentStreak(logs),
    bestStreak: bestStreak(logs),
    takenToday: takenToday(logs),
    totalTaken: totalTaken(logs),
    mood: moodFromAdherence(logs),
    nextDoseTime,
    goalTargetDays: profile?.goalTargetDays ?? 365,
  };
}

/** Mutation: confirm today's dose. */
export function useTakeDose() {
  const qc = useQueryClient();
  return useMutation<TakeDoseResult, Error, void>({
    mutationFn: () => takeDose(),
    onSuccess: async (result) => {
      // Eagerly write the new log into the cache so the UI reflects the
      // change even if the underlying storage cannot persist (e.g. the
      // web preview runs against an in-memory no-op SQLite stub).
      //
      // IMPORTANT: do NOT invalidate QK.allLogs here. Invalidation
      // triggers an immediate refetch which, in the web stub, returns
      // an empty array and overwrites the optimistic update above. On
      // native the data is already on disk, so a refetch is redundant.
      // The streak, takenToday and mood are computed from this logs
      // array, so keeping it accurate is enough.
      qc.setQueryData<DoseLog[]>(QK.allLogs, (old = []) => {
        const without = old.filter((l) => l.id !== result.log.id);
        return [result.log, ...without];
      });
      // Profile (XP) and achievements live in their own tables; invalidate
      // those so a real DB refetches them. On web they refetch to empty,
      // which is the same as their initial state - no harm done.
      await Promise.all([
        qc.invalidateQueries({ queryKey: QK.profile }),
        qc.invalidateQueries({ queryKey: QK.achievements }),
      ]);
    },
  });
}
