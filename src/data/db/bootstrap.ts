/**
 * Local database bootstrap.
 *
 * Creates all tables on first launch and seeds the canonical "Creatina"
 * supplement plus the singleton `profile` row. Idempotent: safe to call on
 * every cold start.
 *
 * Schema migrations beyond v1 should switch to drizzle-kit generated
 * migrations (see README "Database migrations" section).
 */
import { sql } from 'drizzle-orm';

import { db, sqliteDb } from './client';
import { profile, supplements } from './schema';

const SCHEMA_DDL = [
  `CREATE TABLE IF NOT EXISTS supplements (
    id TEXT PRIMARY KEY NOT NULL,
    name TEXT NOT NULL,
    active INTEGER NOT NULL DEFAULT 1,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
  );`,
  `CREATE TABLE IF NOT EXISTS reminders (
    id TEXT PRIMARY KEY NOT NULL,
    supplement_id TEXT NOT NULL REFERENCES supplements(id) ON DELETE CASCADE,
    time_local TEXT NOT NULL,
    days_of_week TEXT NOT NULL DEFAULT '[]',
    enabled INTEGER NOT NULL DEFAULT 1,
    updated_at TEXT NOT NULL
  );`,
  `CREATE TABLE IF NOT EXISTS dose_logs (
    id TEXT PRIMARY KEY NOT NULL,
    supplement_id TEXT NOT NULL REFERENCES supplements(id) ON DELETE CASCADE,
    date TEXT NOT NULL,
    scheduled_at TEXT NOT NULL,
    taken_at TEXT,
    status TEXT NOT NULL DEFAULT 'pending',
    with_water INTEGER NOT NULL DEFAULT 0,
    source TEXT NOT NULL DEFAULT 'manual',
    updated_at TEXT NOT NULL
  );`,
  `CREATE INDEX IF NOT EXISTS idx_dose_logs_date ON dose_logs(date);`,
  `CREATE INDEX IF NOT EXISTS idx_dose_logs_supplement_date ON dose_logs(supplement_id, date);`,
  `CREATE TABLE IF NOT EXISTS user_achievements (
    achievement_id TEXT PRIMARY KEY NOT NULL,
    unlocked_at TEXT NOT NULL
  );`,
  `CREATE TABLE IF NOT EXISTS profile (
    id TEXT PRIMARY KEY NOT NULL,
    xp INTEGER NOT NULL DEFAULT 0,
    pet_state TEXT NOT NULL DEFAULT 'normal',
    goal_target_days INTEGER NOT NULL DEFAULT 365,
    timezone TEXT NOT NULL DEFAULT 'UTC',
    best_streak INTEGER NOT NULL DEFAULT 0,
    current_streak INTEGER NOT NULL DEFAULT 0,
    updated_at TEXT NOT NULL
  );`,
];

export const CREATINE_SUPPLEMENT_ID = 'creatine-default';
export const PROFILE_ID = 'me';

/** Run schema + seed. Resolves once the DB is ready to serve repositories. */
export async function bootstrapDatabase(): Promise<void> {
  // Pragmas for sane defaults (FKs, WAL for concurrent reads).
  await sqliteDb.execAsync(`
    PRAGMA journal_mode = 'wal';
    PRAGMA foreign_keys = ON;
  `);

  // Schema (idempotent).
  for (const ddl of SCHEMA_DDL) {
    await sqliteDb.execAsync(ddl);
  }

  const now = new Date().toISOString();

  // Seed the canonical supplement.
  await db
    .insert(supplements)
    .values({
      id: CREATINE_SUPPLEMENT_ID,
      name: 'Creatina',
      active: true,
      createdAt: now,
      updatedAt: now,
    })
    .onConflictDoNothing({ target: supplements.id });

  // Ensure the singleton profile row exists.
  await db
    .insert(profile)
    .values({
      id: PROFILE_ID,
      xp: 0,
      petState: 'normal',
      goalTargetDays: 365,
      timezone: getTimezone(),
      bestStreak: 0,
      currentStreak: 0,
      updatedAt: now,
    })
    .onConflictDoNothing({ target: profile.id });
}

function getTimezone(): string {
  try {
    return Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';
  } catch {
    return 'UTC';
  }
}

/** Convenience for repositories that need a raw `now`. */
export function nowIso(): string {
  return new Date().toISOString();
}

/** Suppress unused-export warning when only the SQL is consulted. */
export const __schemaDdl = sql.raw(SCHEMA_DDL.join('\n'));
