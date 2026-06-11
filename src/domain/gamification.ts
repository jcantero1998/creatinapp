/**
 * Gamification: XP, levels and reward rules.
 *
 * Levels are intentionally few in v1 (3 tiers) to keep the gamification
 * legible. Thresholds are tuned so a casual user reaches "Natural Plus" in
 * roughly two weeks and "Monstruo del Gym" in around three months of daily
 * use, while still leaving room to grow.
 */
import type { DoseLog, LevelId, LevelInfo } from "./types";

/** XP awarded per action. */
export const XP = {
  takeDose: 10,
  takeDoseWithWater: 12,
  takeDoseEarly: 15,
  /** Streak bonuses, indexed by streak milestone reached. */
  streakBonus: {
    7: 25,
    30: 100,
    100: 400,
    365: 1500,
  } as const,
} as const;

/** Levels ordered low → high. */
export const LEVELS: ReadonlyArray<{ id: LevelId; minXp: number }> = [
  { id: "novato", minXp: 0 },
  { id: "natural_plus", minXp: 250 },
  { id: "monstruo", minXp: 1000 },
] as const;

/** Resolve the current level from a total XP value. */
export function levelFromXp(xp: number): LevelInfo {
  const sanitized = Math.max(0, Math.floor(xp));
  let index = 0;
  for (let i = 0; i < LEVELS.length; i += 1) {
    if (sanitized >= LEVELS[i]!.minXp) index = i;
  }
  const current = LEVELS[index]!;
  const next = LEVELS[index + 1];
  const nextLevelXp = next?.minXp ?? Infinity;
  const span = Number.isFinite(nextLevelXp) ? nextLevelXp - current.minXp : 1;
  const progress = Number.isFinite(nextLevelXp)
    ? Math.min(1, Math.max(0, (sanitized - current.minXp) / span))
    : 1;
  return { id: current.id, minXp: current.minXp, nextLevelXp, progress };
}

/** XP earned by a single dose log entry. Pure. */
export function xpForLog(log: DoseLog): number {
  if (log.status !== "taken") return 0;
  let earned: number = XP.takeDose;
  if (log.withWater) earned = XP.takeDoseWithWater;
  if (log.takenAt) {
    const hour = new Date(log.takenAt).getHours();
    if (hour < 9) earned = Math.max(earned, XP.takeDoseEarly);
  }
  return earned;
}

/** Total XP from logs alone (does not include streak bonuses). */
export function xpFromLogs(logs: readonly DoseLog[]): number {
  return logs.reduce((acc, log) => acc + xpForLog(log), 0);
}

/**
 * XP awarded when the streak just crossed a milestone (7/30/100/365).
 * Returns 0 if the new streak length is not exactly a milestone.
 */
export function streakBonusXp(newStreakLength: number): number {
  const bonus = (XP.streakBonus as Record<number, number>)[newStreakLength];
  return typeof bonus === "number" ? bonus : 0;
}
