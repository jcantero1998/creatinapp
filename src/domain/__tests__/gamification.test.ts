import { levelFromXp, streakBonusXp, XP, xpForLog, xpFromLogs } from '../gamification';
import type { DoseLog } from '../types';

function takenAt(timestamp: string, opts: Partial<DoseLog> = {}): DoseLog {
  return {
    id: `log-${timestamp}`,
    supplementId: 'creatina',
    date: timestamp.slice(0, 10),
    scheduledAt: timestamp,
    takenAt: timestamp,
    status: 'taken',
    withWater: false,
    source: 'manual',
    updatedAt: timestamp,
    ...opts,
  };
}

describe('domain/gamification', () => {
  describe('levelFromXp', () => {
    it('returns novato at 0 XP', () => {
      const lvl = levelFromXp(0);
      expect(lvl.id).toBe('novato');
      expect(lvl.minXp).toBe(0);
      expect(lvl.progress).toBeCloseTo(0);
    });

    it('returns novato just below the natural_plus threshold', () => {
      expect(levelFromXp(249).id).toBe('novato');
    });

    it('returns natural_plus exactly at the threshold', () => {
      const lvl = levelFromXp(250);
      expect(lvl.id).toBe('natural_plus');
      expect(lvl.progress).toBeCloseTo(0);
    });

    it('returns monstruo at 1000 XP and caps progress at 1', () => {
      const lvl = levelFromXp(5000);
      expect(lvl.id).toBe('monstruo');
      expect(lvl.progress).toBe(1);
      expect(lvl.nextLevelXp).toBe(Infinity);
    });

    it('clamps negative XP to 0 (novato)', () => {
      expect(levelFromXp(-50).id).toBe('novato');
    });

    it('linearly interpolates progress within a level', () => {
      // Halfway between novato (0) and natural_plus (250) is 125.
      const lvl = levelFromXp(125);
      expect(lvl.id).toBe('novato');
      expect(lvl.progress).toBeCloseTo(0.5);
    });
  });

  describe('xpForLog', () => {
    it('returns 0 for non-taken logs', () => {
      const log = takenAt('2026-06-11T09:00:00Z', { status: 'pending', takenAt: null });
      expect(xpForLog(log)).toBe(0);
    });

    it('returns base XP for a plain taken dose', () => {
      const log = takenAt('2026-06-11T12:00:00Z');
      expect(xpForLog(log)).toBe(XP.takeDose);
    });

    it('returns the with-water bonus when withWater is true', () => {
      const log = takenAt('2026-06-11T12:00:00Z', { withWater: true });
      expect(xpForLog(log)).toBe(XP.takeDoseWithWater);
    });

    it('returns the early-bird bonus for doses before 09:00 local', () => {
      // Hours are interpreted in the local timezone via Date#getHours.
      const earlyLocal = new Date(2026, 5, 11, 7, 30).toISOString();
      const log = takenAt(earlyLocal);
      expect(xpForLog(log)).toBe(XP.takeDoseEarly);
    });

    it('prefers the highest bonus when multiple apply', () => {
      const earlyLocal = new Date(2026, 5, 11, 6, 30).toISOString();
      const log = takenAt(earlyLocal, { withWater: true });
      // Both with-water (12) and early (15) apply, max wins.
      expect(xpForLog(log)).toBe(XP.takeDoseEarly);
    });
  });

  describe('xpFromLogs', () => {
    it('sums xp across multiple logs and ignores pending', () => {
      const logs = [
        takenAt('2026-06-11T12:00:00Z'), // 10
        takenAt('2026-06-12T12:00:00Z', { withWater: true }), // 12
        takenAt('2026-06-13T12:00:00Z', { status: 'pending', takenAt: null }), // 0
      ];
      expect(xpFromLogs(logs)).toBe(22);
    });
  });

  describe('streakBonusXp', () => {
    it('rewards the configured milestones', () => {
      expect(streakBonusXp(7)).toBe(XP.streakBonus[7]);
      expect(streakBonusXp(30)).toBe(XP.streakBonus[30]);
      expect(streakBonusXp(100)).toBe(XP.streakBonus[100]);
      expect(streakBonusXp(365)).toBe(XP.streakBonus[365]);
    });

    it('returns 0 for non-milestone streaks', () => {
      expect(streakBonusXp(6)).toBe(0);
      expect(streakBonusXp(8)).toBe(0);
      expect(streakBonusXp(0)).toBe(0);
    });
  });
});
