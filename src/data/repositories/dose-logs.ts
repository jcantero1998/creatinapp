/**
 * Dose-log repository.
 *
 * Wraps Drizzle queries with domain-friendly helpers. Repositories never
 * touch React state directly; UI uses TanStack Query on top of these.
 */
import { and, desc, eq, gte, lte } from 'drizzle-orm';

import { addDays, today as todayIso } from '@/domain/dates';
import type { DoseLog, IsoDate } from '@/domain/types';

import { CREATINE_SUPPLEMENT_ID, nowIso } from '../db/bootstrap';
import { db } from '../db/client';
import { newId } from '../db/ids';
import { doseLogs, type DbDoseLog } from '../db/schema';

/** Map a DB row into the domain DoseLog shape (just a 1:1 cast for now). */
function toDomain(row: DbDoseLog): DoseLog {
  return {
    id: row.id,
    supplementId: row.supplementId,
    date: row.date,
    scheduledAt: row.scheduledAt,
    takenAt: row.takenAt,
    status: row.status,
    withWater: row.withWater,
    source: row.source,
    updatedAt: row.updatedAt,
  };
}

/** Return all logs ordered by date desc. */
export async function listAllLogs(): Promise<DoseLog[]> {
  const rows = await db.select().from(doseLogs).orderBy(desc(doseLogs.date));
  return rows.map(toDomain);
}

/** Return logs within an inclusive date range. */
export async function listLogsBetween(from: IsoDate, to: IsoDate): Promise<DoseLog[]> {
  const rows = await db
    .select()
    .from(doseLogs)
    .where(and(gte(doseLogs.date, from), lte(doseLogs.date, to)))
    .orderBy(desc(doseLogs.date));
  return rows.map(toDomain);
}

/** Return today's log for the given supplement (creates one as pending if missing). */
export async function ensureTodaysLog(
  supplementId: string = CREATINE_SUPPLEMENT_ID,
  scheduledAt: string = nowIso(),
): Promise<DoseLog> {
  const today = todayIso();
  const existing = await db
    .select()
    .from(doseLogs)
    .where(and(eq(doseLogs.supplementId, supplementId), eq(doseLogs.date, today)))
    .limit(1);

  if (existing.length > 0) return toDomain(existing[0]!);

  const created: DbDoseLog = {
    id: newId(),
    supplementId,
    date: today,
    scheduledAt,
    takenAt: null,
    status: 'pending',
    withWater: false,
    source: 'manual',
    updatedAt: nowIso(),
  };
  await db.insert(doseLogs).values(created);
  return toDomain(created);
}

/** Mark a log as taken. */
export async function markTaken(
  logId: string,
  options: { withWater?: boolean; source?: DoseLog['source']; takenAt?: string } = {},
): Promise<void> {
  const takenAt = options.takenAt ?? nowIso();
  await db
    .update(doseLogs)
    .set({
      status: 'taken',
      takenAt,
      withWater: options.withWater ?? false,
      source: options.source ?? 'manual',
      updatedAt: nowIso(),
    })
    .where(eq(doseLogs.id, logId));
}

/** Mark a log as skipped (e.g. when the user explicitly skips a day). */
export async function markSkipped(logId: string): Promise<void> {
  await db
    .update(doseLogs)
    .set({ status: 'skipped', takenAt: null, updatedAt: nowIso() })
    .where(eq(doseLogs.id, logId));
}

/**
 * High-level helper used by the Home screen / widget action: ensure today's
 * log exists then mark it taken atomically.
 */
export async function takeTodaysDose(options: {
  withWater?: boolean;
  source?: DoseLog['source'];
} = {}): Promise<DoseLog> {
  const todays = await ensureTodaysLog();
  if (todays.status === 'taken') return todays;
  await markTaken(todays.id, options);
  return { ...todays, status: 'taken', takenAt: nowIso(), ...options };
}

/** Delete every log (used by "Clear history" in settings). */
export async function deleteAllLogs(): Promise<void> {
  await db.delete(doseLogs);
}

/** Convenience: return the logs for the last `days` calendar days. */
export async function listRecentLogs(days = 30): Promise<DoseLog[]> {
  const to = todayIso();
  const from = addDays(to, -(days - 1));
  return listLogsBetween(from, to);
}
