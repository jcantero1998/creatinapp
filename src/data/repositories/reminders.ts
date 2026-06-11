/**
 * Reminders repository.
 *
 * In v1 a single reminder is used (the daily one). The schema already
 * supports many for premium tiers (multi-supplement).
 */
import { eq } from 'drizzle-orm';

import type { Reminder, Weekday } from '@/domain/types';

import { CREATINE_SUPPLEMENT_ID, nowIso } from '../db/bootstrap';
import { db } from '../db/client';
import { newId } from '../db/ids';
import { reminders, type DbReminder } from '../db/schema';

function toDomain(row: DbReminder): Reminder {
  let parsedDays: Weekday[] = [];
  try {
    const arr = JSON.parse(row.daysOfWeek) as number[];
    if (Array.isArray(arr)) {
      parsedDays = arr.filter((n) => Number.isInteger(n) && n >= 0 && n <= 6) as Weekday[];
    }
  } catch {
    parsedDays = [];
  }
  return {
    id: row.id,
    supplementId: row.supplementId,
    timeLocal: row.timeLocal,
    daysOfWeek: parsedDays,
    enabled: row.enabled,
    updatedAt: row.updatedAt,
  };
}

export async function listReminders(): Promise<Reminder[]> {
  const rows = await db.select().from(reminders);
  return rows.map(toDomain);
}

export async function findDailyReminder(): Promise<Reminder | null> {
  const rows = await db
    .select()
    .from(reminders)
    .where(eq(reminders.supplementId, CREATINE_SUPPLEMENT_ID))
    .limit(1);
  return rows.length > 0 ? toDomain(rows[0]!) : null;
}

/**
 * Upsert the daily reminder. Used by the settings screen when the user
 * changes the reminder hour. Returns the resulting reminder.
 */
export async function upsertDailyReminder(input: {
  timeLocal: string;
  daysOfWeek?: Weekday[];
  enabled?: boolean;
}): Promise<Reminder> {
  const existing = await findDailyReminder();
  const now = nowIso();
  const daysOfWeek = JSON.stringify(input.daysOfWeek ?? []);
  if (existing) {
    await db
      .update(reminders)
      .set({
        timeLocal: input.timeLocal,
        daysOfWeek,
        enabled: input.enabled ?? existing.enabled,
        updatedAt: now,
      })
      .where(eq(reminders.id, existing.id));
    return {
      ...existing,
      timeLocal: input.timeLocal,
      daysOfWeek: input.daysOfWeek ?? existing.daysOfWeek,
      enabled: input.enabled ?? existing.enabled,
      updatedAt: now,
    };
  }
  const created: DbReminder = {
    id: newId(),
    supplementId: CREATINE_SUPPLEMENT_ID,
    timeLocal: input.timeLocal,
    daysOfWeek,
    enabled: input.enabled ?? true,
    updatedAt: now,
  };
  await db.insert(reminders).values(created);
  return toDomain(created);
}

export async function setReminderEnabled(id: string, enabled: boolean): Promise<void> {
  await db
    .update(reminders)
    .set({ enabled, updatedAt: nowIso() })
    .where(eq(reminders.id, id));
}
