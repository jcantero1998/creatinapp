/**
 * Pure domain types.
 *
 * No React, no Expo, no SQLite — these types are shared by the storage layer,
 * the services and the UI. Keeping them framework-free makes the domain
 * logic trivially testable with vanilla Jest.
 */

/** ISO calendar day, e.g. "2026-06-11". Local-timezone, not UTC. */
export type IsoDate = string;

/** ISO 8601 timestamp with timezone offset. */
export type IsoTimestamp = string;

/** Status of a scheduled dose. */
export type DoseStatus = 'pending' | 'taken' | 'skipped';

/** Where a dose was registered from. */
export type DoseSource = 'manual' | 'widget' | 'notification' | 'sync';

/** Weekday encoded as 0 (Sunday) ... 6 (Saturday). */
export type Weekday = 0 | 1 | 2 | 3 | 4 | 5 | 6;

/** Supplement metadata. v1 only ships "Creatina"; multi-supplement is premium. */
export interface Supplement {
  id: string;
  name: string;
  active: boolean;
}

/** A single dose entry (one row per day per supplement). */
export interface DoseLog {
  id: string;
  supplementId: string;
  /** Local calendar date the dose belongs to. */
  date: IsoDate;
  /** When the user was supposed to take it. */
  scheduledAt: IsoTimestamp;
  /** When the user actually took it (only for status==='taken'). */
  takenAt: IsoTimestamp | null;
  status: DoseStatus;
  withWater: boolean;
  source: DoseSource;
  /** Last update timestamp — used for last-write-wins sync. */
  updatedAt: IsoTimestamp;
}

/** A reminder schedule (e.g. every day at 09:00). */
export interface Reminder {
  id: string;
  supplementId: string;
  /** Local time of day "HH:mm" (24-hour). */
  timeLocal: string;
  /** Weekdays the reminder fires on. Empty array == every day. */
  daysOfWeek: Weekday[];
  enabled: boolean;
  updatedAt: IsoTimestamp;
}

/** Persisted user profile / app-level preferences. */
export interface Profile {
  /** XP earned across the whole history. */
  xp: number;
  /** Current pet visual state. */
  petState: PetState;
  /** Days target for the 365-day goal (customisable). */
  goalTargetDays: number;
  /** IANA timezone. */
  timezone: string;
  /** Best streak ever achieved (cached). */
  bestStreak: number;
  /** Current consecutive streak (cached). */
  currentStreak: number;
  /** Whether the water reminder is enabled. */
  waterReminderEnabled: boolean;
  /** Whether the "Creatina Police" escalation is enabled. */
  policeEnabled: boolean;
  updatedAt: IsoTimestamp;
}

/** Pet visual state derived from recent adherence. */
export type PetState = 'strong' | 'normal' | 'weak';

/** Stable identifiers for all achievements that can be unlocked. */
export type AchievementId =
  | 'streak7'
  | 'streak30'
  | 'streak100'
  | 'streak365'
  | 'firstDose'
  | 'earlyBird'
  | 'waterMaster';

/** A user-side record of an unlocked achievement. */
export interface UserAchievement {
  achievementId: AchievementId;
  unlockedAt: IsoTimestamp;
}

/** Stable ids for gamification levels. */
export type LevelId = 'novato' | 'natural_plus' | 'monstruo';

/** Result of computing the current level from XP. */
export interface LevelInfo {
  id: LevelId;
  /** XP threshold required to enter this level. */
  minXp: number;
  /** XP threshold for the next level (Infinity for the last level). */
  nextLevelXp: number;
  /** Progress 0..1 within this level. */
  progress: number;
}
