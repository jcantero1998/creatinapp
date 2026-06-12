import {
  messageIndexForDay,
  MOOD_THRESHOLDS,
  MOOD_WINDOW_DAYS,
  moodFromAdherence,
  pickMessageForDay,
} from '../messages';
import type { DoseLog } from '../types';

function takenOn(date: string): DoseLog {
  return {
    id: `log-${date}`,
    supplementId: 'creatina',
    date,
    scheduledAt: `${date}T09:00:00Z`,
    takenAt: `${date}T09:00:00Z`,
    status: 'taken',
    withWater: false,
    source: 'manual',
    updatedAt: `${date}T09:00:00Z`,
  };
}

/** Build N consecutive dates ending at `endIso`. */
function lastNDays(endIso: string, n: number): string[] {
  const [y, m, d] = endIso.split('-').map(Number) as [number, number, number];
  const out: string[] = [];
  for (let i = n - 1; i >= 0; i -= 1) {
    const dt = new Date(y, m - 1, d - i);
    const iso = `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}-${String(
      dt.getDate(),
    ).padStart(2, '0')}`;
    out.push(iso);
  }
  return out;
}

const TODAY = new Date(2026, 5, 11, 12); // 2026-06-11

describe('domain/messages', () => {
  describe('moodFromAdherence', () => {
    it('is "bad" with no logs', () => {
      expect(moodFromAdherence([], TODAY)).toBe('bad');
    });

    it('is "good" when adherence in the window meets the good threshold', () => {
      const window = lastNDays('2026-06-11', MOOD_WINDOW_DAYS);
      const logs = window.map((d) => takenOn(d));
      expect(moodFromAdherence(logs, TODAY)).toBe('good');
    });

    it('is "ok" when adherence is between thresholds', () => {
      const window = lastNDays('2026-06-11', MOOD_WINDOW_DAYS);
      const logs = window.slice(0, 4).map((d) => takenOn(d));
      const mood = moodFromAdherence(logs, TODAY);
      expect(mood).toBe('ok');
      expect(MOOD_THRESHOLDS.ok).toBeLessThan(MOOD_THRESHOLDS.good);
    });

    it('is "bad" when adherence drops below the ok threshold', () => {
      const window = lastNDays('2026-06-11', MOOD_WINDOW_DAYS);
      const logs = window.slice(0, 2).map((d) => takenOn(d));
      expect(moodFromAdherence(logs, TODAY)).toBe('bad');
    });

    it('ignores doses outside the recent window', () => {
      const oldWindow = lastNDays('2026-05-01', MOOD_WINDOW_DAYS);
      const logs = oldWindow.map((d) => takenOn(d));
      expect(moodFromAdherence(logs, TODAY)).toBe('bad');
    });
  });

  describe('messageIndexForDay', () => {
    it('is deterministic for the same day', () => {
      const a = messageIndexForDay(TODAY);
      const b = messageIndexForDay(TODAY);
      expect(a).toBe(b);
    });

    it('changes from day to day', () => {
      const a = messageIndexForDay(new Date(2026, 5, 11));
      const b = messageIndexForDay(new Date(2026, 5, 12));
      expect(a).not.toBe(b);
    });

    it('stays within a bounded range', () => {
      const idx = messageIndexForDay(new Date(2026, 5, 11));
      expect(idx).toBeGreaterThanOrEqual(0);
      expect(idx).toBeLessThan(1024);
    });
  });

  describe('pickMessageForDay', () => {
    it('returns "" when the pool is empty', () => {
      expect(pickMessageForDay([], TODAY)).toBe('');
    });

    it('returns a stable message for the same day', () => {
      const pool = ['a', 'b', 'c', 'd'];
      const a = pickMessageForDay(pool, TODAY);
      const b = pickMessageForDay(pool, TODAY);
      expect(a).toBe(b);
      expect(pool).toContain(a);
    });

    it('cycles within the pool length', () => {
      const pool = ['only-one'];
      expect(pickMessageForDay(pool, TODAY)).toBe('only-one');
    });
  });
});
