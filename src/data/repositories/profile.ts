/**
 * Profile repository — the single-row "me" table.
 */
import { eq } from 'drizzle-orm';

import type { PetState, Profile } from '@/domain/types';

import { nowIso, PROFILE_ID } from '../db/bootstrap';
import { db } from '../db/client';
import { profile, type DbProfile } from '../db/schema';

function toDomain(row: DbProfile): Profile {
  return {
    xp: row.xp,
    petState: row.petState,
    goalTargetDays: row.goalTargetDays,
    timezone: row.timezone,
    bestStreak: row.bestStreak,
    currentStreak: row.currentStreak,
    // Settings booleans live in the Zustand store; default both to true here
    // so anything reading the domain Profile directly sees a sensible value.
    waterReminderEnabled: true,
    policeEnabled: true,
    updatedAt: row.updatedAt,
  };
}

export async function getProfile(): Promise<Profile> {
  const rows = await db.select().from(profile).where(eq(profile.id, PROFILE_ID)).limit(1);
  if (rows.length === 0) {
    // Bootstrap should have inserted this row — return safe defaults if not.
    return {
      xp: 0,
      petState: 'normal',
      goalTargetDays: 365,
      timezone: 'UTC',
      bestStreak: 0,
      currentStreak: 0,
      waterReminderEnabled: true,
      policeEnabled: true,
      updatedAt: nowIso(),
    };
  }
  return toDomain(rows[0]!);
}

export async function updateCachedStreaks(
  currentStreak: number,
  bestStreak: number,
): Promise<void> {
  await db
    .update(profile)
    .set({ currentStreak, bestStreak, updatedAt: nowIso() })
    .where(eq(profile.id, PROFILE_ID));
}

export async function addXp(delta: number): Promise<number> {
  const current = await getProfile();
  const next = Math.max(0, current.xp + delta);
  await db
    .update(profile)
    .set({ xp: next, updatedAt: nowIso() })
    .where(eq(profile.id, PROFILE_ID));
  return next;
}

export async function updatePetState(state: PetState): Promise<void> {
  await db
    .update(profile)
    .set({ petState: state, updatedAt: nowIso() })
    .where(eq(profile.id, PROFILE_ID));
}

export async function updateGoalTarget(days: number): Promise<void> {
  const sanitized = Math.max(1, Math.floor(days));
  await db
    .update(profile)
    .set({ goalTargetDays: sanitized, updatedAt: nowIso() })
    .where(eq(profile.id, PROFILE_ID));
}
