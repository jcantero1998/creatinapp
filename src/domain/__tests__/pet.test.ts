import { messageIndexForDay, PET_THRESHOLDS, PET_WINDOW_DAYS, petStateFrom } from '../pet';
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

describe('domain/pet', () => {
  describe('petStateFrom', () => {
    it('is "weak" with no logs', () => {
      expect(petStateFrom([], TODAY)).toBe('weak');
    });

    it('is "strong" when adherence in the window meets the strong threshold', () => {
      // PET_WINDOW_DAYS days of perfect adherence => 1.0 ratio.
      const window = lastNDays('2026-06-11', PET_WINDOW_DAYS);
      const logs = window.map((d) => takenOn(d));
      expect(petStateFrom(logs, TODAY)).toBe('strong');
    });

    it('is "normal" when adherence is between thresholds', () => {
      // 4 of 7 days = 0.57 ratio -> between normal (0.5) and strong (0.85).
      const window = lastNDays('2026-06-11', PET_WINDOW_DAYS);
      const logs = window.slice(0, 4).map((d) => takenOn(d));
      const state = petStateFrom(logs, TODAY);
      expect(state).toBe('normal');
      expect(PET_THRESHOLDS.normal).toBeLessThan(PET_THRESHOLDS.strong);
    });

    it('is "weak" when adherence drops below the normal threshold', () => {
      // 2 of 7 days = 0.28 ratio -> below normal (0.5).
      const window = lastNDays('2026-06-11', PET_WINDOW_DAYS);
      const logs = window.slice(0, 2).map((d) => takenOn(d));
      expect(petStateFrom(logs, TODAY)).toBe('weak');
    });

    it('ignores doses outside the recent window', () => {
      // 7 days far in the past should NOT make the pet strong today.
      const oldWindow = lastNDays('2026-05-01', PET_WINDOW_DAYS);
      const logs = oldWindow.map((d) => takenOn(d));
      expect(petStateFrom(logs, TODAY)).toBe('weak');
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
});
