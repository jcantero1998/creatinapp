/**
 * Motivational message pool.
 *
 * Replaces the old `domain/pet` module after the pet feature was dropped.
 * The user-facing copy ("Tus músculos me están esperando...", "Hoy toca
 * rellenar los depósitos.") is now used for two things:
 *
 *  1. A subtle one-liner under the app title on the Home screen.
 *  2. The body of the daily reminder notification.
 *
 * The active "mood" is derived from recent adherence so the message tone
 * matches how the user is doing - encouraging when on a streak, urgent
 * when slipping. The mood does NOT drive any visual mascot anymore.
 */
import { addDays, today as todayFn } from './dates';
import { adherence } from './streak';
import type { DoseLog } from './types';

/** Mood derived from the last `MOOD_WINDOW_DAYS` calendar days. */
export type Mood = 'good' | 'ok' | 'bad';

/** Number of recent days that feed the mood. */
export const MOOD_WINDOW_DAYS = 7;

/** Adherence thresholds (lower-bound inclusive). */
export const MOOD_THRESHOLDS = {
  good: 0.85,
  ok: 0.5,
} as const;

/** Derive the current mood from the dose history. */
export function moodFromAdherence(
  logs: readonly DoseLog[],
  now: Date = new Date(),
): Mood {
  const to = todayFn(now);
  const from = addDays(to, -(MOOD_WINDOW_DAYS - 1));
  const { ratio } = adherence(logs, from, to);
  if (ratio >= MOOD_THRESHOLDS.good) return 'good';
  if (ratio >= MOOD_THRESHOLDS.ok) return 'ok';
  return 'bad';
}

/**
 * Pseudo-random message index that changes per day but is stable within
 * the same day. Lets us rotate copy without making snapshot tests flaky.
 */
export function messageIndexForDay(now: Date = new Date()): number {
  const d = now.getDate();
  const m = now.getMonth();
  return (d * 31 + m * 17) % 1024;
}

/**
 * Pick a deterministic-per-day message from a pool.
 *
 * If the pool is empty (e.g. translations not loaded yet), returns an
 * empty string so the caller can render nothing safely.
 */
export function pickMessageForDay(
  pool: readonly string[],
  now: Date = new Date(),
): string {
  if (pool.length === 0) return '';
  return pool[messageIndexForDay(now) % pool.length]!;
}
