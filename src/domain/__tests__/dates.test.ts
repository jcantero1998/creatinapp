import {
  addDays,
  daysBetween,
  eachDay,
  endOfMonth,
  fromIsoDate,
  startOfMonth,
  today,
  toIsoDate,
  weekdayOf,
  yesterday,
} from '../dates';

/** Build a local Date pinned to midnight for deterministic conversion. */
function localDate(y: number, mZeroBased: number, d: number, h = 12): Date {
  return new Date(y, mZeroBased, d, h, 0, 0, 0);
}

describe('domain/dates', () => {
  describe('toIsoDate', () => {
    it('formats single-digit months and days with zero padding', () => {
      expect(toIsoDate(localDate(2026, 0, 5))).toBe('2026-01-05');
    });

    it('uses local calendar (not UTC) for the date portion', () => {
      // 23:30 local on the last of June is still June locally.
      const lateNight = localDate(2026, 5, 30, 23);
      expect(toIsoDate(lateNight)).toBe('2026-06-30');
    });
  });

  describe('fromIsoDate', () => {
    it('round-trips through toIsoDate', () => {
      const original = localDate(2026, 11, 25);
      expect(toIsoDate(fromIsoDate(toIsoDate(original)))).toBe('2026-12-25');
    });
  });

  describe('today / yesterday', () => {
    it('today() returns the same string toIsoDate would', () => {
      const now = localDate(2026, 5, 11);
      expect(today(now)).toBe('2026-06-11');
    });

    it('yesterday() handles month boundaries', () => {
      // 1 March -> 28 (or 29) Feb.
      expect(yesterday(localDate(2025, 2, 1))).toBe('2025-02-28');
      // 2024 is a leap year.
      expect(yesterday(localDate(2024, 2, 1))).toBe('2024-02-29');
    });

    it('yesterday() handles year boundaries', () => {
      expect(yesterday(localDate(2026, 0, 1))).toBe('2025-12-31');
    });
  });

  describe('addDays', () => {
    it('adds positive days', () => {
      expect(addDays('2026-06-10', 5)).toBe('2026-06-15');
    });

    it('subtracts with negative days', () => {
      expect(addDays('2026-06-01', -1)).toBe('2026-05-31');
    });

    it('crosses years correctly', () => {
      expect(addDays('2025-12-30', 5)).toBe('2026-01-04');
    });
  });

  describe('daysBetween', () => {
    it('is positive when b > a', () => {
      expect(daysBetween('2026-06-01', '2026-06-15')).toBe(14);
    });

    it('is negative when b < a', () => {
      expect(daysBetween('2026-06-15', '2026-06-01')).toBe(-14);
    });

    it('is zero for the same day', () => {
      expect(daysBetween('2026-06-11', '2026-06-11')).toBe(0);
    });
  });

  describe('eachDay', () => {
    it('returns every calendar day inclusive', () => {
      expect(eachDay('2026-06-10', '2026-06-12')).toEqual([
        '2026-06-10',
        '2026-06-11',
        '2026-06-12',
      ]);
    });

    it('returns a single day when start === end', () => {
      expect(eachDay('2026-06-11', '2026-06-11')).toEqual(['2026-06-11']);
    });

    it('returns empty array when end < start', () => {
      expect(eachDay('2026-06-11', '2026-06-10')).toEqual([]);
    });
  });

  describe('weekdayOf', () => {
    it('returns 0 for Sunday', () => {
      // 2026-06-07 is a Sunday.
      expect(weekdayOf('2026-06-07')).toBe(0);
    });

    it('returns 4 for Thursday', () => {
      // 2026-06-11 is a Thursday.
      expect(weekdayOf('2026-06-11')).toBe(4);
    });
  });

  describe('startOfMonth / endOfMonth', () => {
    it('startOfMonth returns the 1st', () => {
      expect(startOfMonth('2026-06-30')).toBe('2026-06-01');
    });

    it('endOfMonth returns the last day, accounting for length', () => {
      expect(endOfMonth('2026-06-01')).toBe('2026-06-30');
      expect(endOfMonth('2026-02-01')).toBe('2026-02-28');
      // 2024 is a leap year.
      expect(endOfMonth('2024-02-15')).toBe('2024-02-29');
    });
  });
});
