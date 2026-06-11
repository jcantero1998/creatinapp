/**
 * Pet (anthropomorphic creatine scoop) state machine.
 *
 * The pet's visual state is derived from the user's adherence in the last
 * `WINDOW_DAYS` calendar days. This is intentionally simple so the pet
 * reacts visibly after a single missed day.
 */
import { addDays, today as todayFn } from './dates';
import { adherence } from './streak';
import type { DoseLog, PetState } from './types';

/** Number of recent days that determine the pet's mood. */
export const PET_WINDOW_DAYS = 7;

/** Adherence thresholds (lower-bound inclusive). */
export const PET_THRESHOLDS = {
  strong: 0.85,
  normal: 0.5,
} as const;

/** Compute the pet state from the dose history. */
export function petStateFrom(logs: readonly DoseLog[], now: Date = new Date()): PetState {
  const to = todayFn(now);
  const from = addDays(to, -(PET_WINDOW_DAYS - 1));
  const { ratio } = adherence(logs, from, to);
  if (ratio >= PET_THRESHOLDS.strong) return 'strong';
  if (ratio >= PET_THRESHOLDS.normal) return 'normal';
  return 'weak';
}

/**
 * Pick a deterministic message for a given pet state.
 *
 * We pseudo-randomly rotate by day so the user sees variety without
 * needing real RNG (which would make snapshot tests flaky).
 */
export function messageIndexForDay(now: Date = new Date()): number {
  const d = now.getDate();
  const m = now.getMonth();
  return (d * 31 + m * 17) % 1024;
}
