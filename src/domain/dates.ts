/**
 * Date helpers used across the domain.
 *
 * All "calendar dates" are local-timezone yyyy-mm-dd strings. The domain
 * never works in UTC because adherence is a human-calendar concept (a dose
 * "yesterday" depends on the user's wall clock, not on UTC).
 */
import type { IsoDate, Weekday } from './types';

/** Format a Date as a local yyyy-mm-dd string. */
export function toIsoDate(date: Date): IsoDate {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

/** Parse a yyyy-mm-dd string back into a local Date at midnight. */
export function fromIsoDate(iso: IsoDate): Date {
  const [y, m, d] = iso.split('-').map(Number);
  return new Date(y!, (m ?? 1) - 1, d ?? 1);
}

/** Today's date in the user's local timezone. */
export function today(now: Date = new Date()): IsoDate {
  return toIsoDate(now);
}

/** Yesterday's date in the user's local timezone. */
export function yesterday(now: Date = new Date()): IsoDate {
  const d = new Date(now);
  d.setDate(d.getDate() - 1);
  return toIsoDate(d);
}

/** Add (or subtract, with negative) calendar days to an iso date. */
export function addDays(date: IsoDate, days: number): IsoDate {
  const d = fromIsoDate(date);
  d.setDate(d.getDate() + days);
  return toIsoDate(d);
}

/** Number of calendar days between two iso dates (b - a). May be negative. */
export function daysBetween(a: IsoDate, b: IsoDate): number {
  const da = fromIsoDate(a);
  const db = fromIsoDate(b);
  const ms = db.getTime() - da.getTime();
  return Math.round(ms / 86_400_000);
}

/** Iterate calendar dates from `start` to `end` inclusive (chronological). */
export function eachDay(start: IsoDate, end: IsoDate): IsoDate[] {
  const out: IsoDate[] = [];
  let cur = start;
  while (daysBetween(cur, end) >= 0) {
    out.push(cur);
    cur = addDays(cur, 1);
  }
  return out;
}

/** Local weekday (0=Sun..6=Sat) for an iso date. */
export function weekdayOf(date: IsoDate): Weekday {
  return fromIsoDate(date).getDay() as Weekday;
}

/** First day of the calendar month containing `date`. */
export function startOfMonth(date: IsoDate): IsoDate {
  const d = fromIsoDate(date);
  return toIsoDate(new Date(d.getFullYear(), d.getMonth(), 1));
}

/** Last day of the calendar month containing `date`. */
export function endOfMonth(date: IsoDate): IsoDate {
  const d = fromIsoDate(date);
  return toIsoDate(new Date(d.getFullYear(), d.getMonth() + 1, 0));
}
