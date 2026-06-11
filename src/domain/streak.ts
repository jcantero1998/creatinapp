/**
 * Streak computation.
 *
 * A streak is the number of consecutive calendar days (in the user's local
 * timezone) where the dose was registered as `taken`. The day "today" is
 * lenient: if today is still pending, the streak from yesterday backwards is
 * preserved (it has not broken yet).
 *
 * These functions take an in-memory list of logs and a "now" date so they
 * are fully deterministic and unit-testable without mocking time.
 */
import { addDays, today as todayFn, toIsoDate } from './dates';
import type { DoseLog, IsoDate } from './types';

/** Map of date -> taken? for fast O(1) lookups. */
function takenIndex(logs: readonly DoseLog[]): Map<IsoDate, boolean> {
  const map = new Map<IsoDate, boolean>();
  for (const log of logs) {
    if (log.status === 'taken') {
      map.set(log.date, true);
    }
  }
  return map;
}

/**
 * Current consecutive-day streak ending today (or yesterday if today is
 * still pending). Returns 0 if the streak is broken.
 */
export function currentStreak(logs: readonly DoseLog[], now: Date = new Date()): number {
  const idx = takenIndex(logs);
  const today = todayFn(now);

  // Pick the anchor: today if taken, otherwise yesterday (today is "grace").
  let cursor: IsoDate = idx.get(today) ? today : addDays(today, -1);

  let count = 0;
  // Walk back day-by-day while the day is marked as taken.
  while (idx.get(cursor)) {
    count += 1;
    cursor = addDays(cursor, -1);
  }
  return count;
}

/**
 * Longest consecutive-day streak in the user's history.
 *
 * O(n log n) because we sort dates first; n is the number of dose logs.
 */
export function bestStreak(logs: readonly DoseLog[]): number {
  const taken = logs
    .filter((l) => l.status === 'taken')
    .map((l) => l.date)
    .sort();

  if (taken.length === 0) return 0;

  let best = 1;
  let run = 1;
  for (let i = 1; i < taken.length; i += 1) {
    if (addDays(taken[i - 1]!, 1) === taken[i]) {
      run += 1;
      if (run > best) best = run;
    } else if (taken[i] !== taken[i - 1]) {
      run = 1;
    }
  }
  return best;
}

/** Whether today's dose has already been registered as taken. */
export function takenToday(logs: readonly DoseLog[], now: Date = new Date()): boolean {
  const today = todayFn(now);
  return logs.some((l) => l.date === today && l.status === 'taken');
}

/** Total number of doses ever taken (for stats / achievements). */
export function totalTaken(logs: readonly DoseLog[]): number {
  return logs.reduce((acc, l) => acc + (l.status === 'taken' ? 1 : 0), 0);
}

/**
 * Adherence ratio in [0, 1] over a given date range (inclusive).
 *
 * The denominator is the number of calendar days in the range; days without
 * a log are counted as misses. The numerator is the number of days with at
 * least one `taken` log.
 */
export function adherence(
  logs: readonly DoseLog[],
  from: IsoDate,
  to: IsoDate,
): { ratio: number; taken: number; missed: number; total: number } {
  const idx = takenIndex(logs);
  let taken = 0;
  let cursor = from;
  let total = 0;
  while (cursor <= to) {
    total += 1;
    if (idx.get(cursor)) taken += 1;
    cursor = addDays(cursor, 1);
  }
  const ratio = total === 0 ? 0 : taken / total;
  return { ratio, taken, missed: total - taken, total };
}

/**
 * Days remaining until the user hits a target (e.g. 365).
 * Returns 0 when the goal is already reached.
 */
export function daysToGoal(currentStreakDays: number, target: number): number {
  return Math.max(0, target - currentStreakDays);
}

/** Convenience: convert "now" to local iso date (UI-friendly). */
export function todayIso(now: Date = new Date()): IsoDate {
  return toIsoDate(now);
}
