/**
 * Drizzle ORM schema for the local SQLite database.
 *
 * The schema mirrors the Supabase Postgres tables 1:1 so a delta-sync
 * service can map rows by primary key and `updated_at`.
 *
 * Conventions:
 *  - Primary keys are TEXT (uuid v4 / nanoid) for sync safety.
 *  - Timestamps are stored as ISO-8601 TEXT, not unix epoch, for
 *    debuggability and easy Postgres compatibility.
 *  - Booleans are stored as INTEGER (0/1) with a `{ mode: 'boolean' }` cast.
 */
import { integer, sqliteTable, text } from 'drizzle-orm/sqlite-core';

export const supplements = sqliteTable('supplements', {
  id: text('id').primaryKey(),
  name: text('name').notNull(),
  active: integer('active', { mode: 'boolean' }).notNull().default(true),
  createdAt: text('created_at').notNull(),
  updatedAt: text('updated_at').notNull(),
});

export const reminders = sqliteTable('reminders', {
  id: text('id').primaryKey(),
  supplementId: text('supplement_id')
    .notNull()
    .references(() => supplements.id, { onDelete: 'cascade' }),
  /** "HH:mm" local time. */
  timeLocal: text('time_local').notNull(),
  /** JSON-encoded array of weekdays (0..6). Empty array == every day. */
  daysOfWeek: text('days_of_week').notNull().default('[]'),
  enabled: integer('enabled', { mode: 'boolean' }).notNull().default(true),
  updatedAt: text('updated_at').notNull(),
});

export const doseLogs = sqliteTable('dose_logs', {
  id: text('id').primaryKey(),
  supplementId: text('supplement_id')
    .notNull()
    .references(() => supplements.id, { onDelete: 'cascade' }),
  /** Local calendar date yyyy-mm-dd. */
  date: text('date').notNull(),
  scheduledAt: text('scheduled_at').notNull(),
  takenAt: text('taken_at'),
  status: text('status', { enum: ['pending', 'taken', 'skipped'] })
    .notNull()
    .default('pending'),
  withWater: integer('with_water', { mode: 'boolean' }).notNull().default(false),
  source: text('source', { enum: ['manual', 'widget', 'notification', 'sync'] })
    .notNull()
    .default('manual'),
  updatedAt: text('updated_at').notNull(),
});

export const userAchievements = sqliteTable('user_achievements', {
  achievementId: text('achievement_id').primaryKey(),
  unlockedAt: text('unlocked_at').notNull(),
});

/**
 * Single-row table holding the user's profile / app cache. We always write
 * to `id = 'me'` so the table behaves like a typed key-value bucket.
 */
export const profile = sqliteTable('profile', {
  id: text('id').primaryKey(),
  xp: integer('xp').notNull().default(0),
  petState: text('pet_state', { enum: ['strong', 'normal', 'weak'] })
    .notNull()
    .default('normal'),
  goalTargetDays: integer('goal_target_days').notNull().default(365),
  timezone: text('timezone').notNull().default('UTC'),
  bestStreak: integer('best_streak').notNull().default(0),
  currentStreak: integer('current_streak').notNull().default(0),
  updatedAt: text('updated_at').notNull(),
});

export type DbSupplement = typeof supplements.$inferSelect;
export type DbSupplementInsert = typeof supplements.$inferInsert;
export type DbReminder = typeof reminders.$inferSelect;
export type DbReminderInsert = typeof reminders.$inferInsert;
export type DbDoseLog = typeof doseLogs.$inferSelect;
export type DbDoseLogInsert = typeof doseLogs.$inferInsert;
export type DbUserAchievement = typeof userAchievements.$inferSelect;
export type DbProfile = typeof profile.$inferSelect;
