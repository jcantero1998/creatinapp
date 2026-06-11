import {
  ACHIEVEMENTS,
  computeAchievementProgress,
  newlyUnlocked,
  type AchievementProgress,
} from '../achievements';
import type { DoseLog } from '../types';

function takenOn(date: string, opts: Partial<DoseLog> = {}): DoseLog {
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
    ...opts,
  };
}

/** Generate `count` consecutive days starting at `start`. */
function consecutiveDays(start: string, count: number): string[] {
  const [y, m, d] = start.split('-').map(Number) as [number, number, number];
  const out: string[] = [];
  for (let i = 0; i < count; i += 1) {
    const dt = new Date(y, m - 1, d + i);
    const iso = `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}-${String(
      dt.getDate(),
    ).padStart(2, '0')}`;
    out.push(iso);
  }
  return out;
}

function progressById(progress: AchievementProgress[], id: string): AchievementProgress {
  const found = progress.find((p) => p.id === id);
  if (!found) throw new Error(`progress missing for ${id}`);
  return found;
}

describe('domain/achievements', () => {
  it('catalog exposes every documented achievement id', () => {
    const ids = ACHIEVEMENTS.map((a) => a.id).sort();
    expect(ids).toEqual([
      'earlyBird',
      'firstDose',
      'streak100',
      'streak30',
      'streak365',
      'streak7',
      'waterMaster',
    ]);
  });

  describe('computeAchievementProgress', () => {
    it('reports zero progress when there are no logs', () => {
      const progress = computeAchievementProgress([]);
      expect(progress.every((p) => p.current === 0)).toBe(true);
      expect(progress.every((p) => p.unlocked === false)).toBe(true);
    });

    it('unlocks firstDose with a single taken dose', () => {
      const progress = computeAchievementProgress([takenOn('2026-06-11')]);
      expect(progressById(progress, 'firstDose').unlocked).toBe(true);
    });

    it('unlocks streak7 when there is a 7-day run anywhere in history', () => {
      const logs = consecutiveDays('2026-06-01', 7).map((d) => takenOn(d));
      const progress = computeAchievementProgress(logs);
      expect(progressById(progress, 'streak7').unlocked).toBe(true);
      // The 30/100/365 should still be locked.
      expect(progressById(progress, 'streak30').unlocked).toBe(false);
    });

    it('caps current at the target for incomplete streak achievements', () => {
      const logs = consecutiveDays('2026-06-01', 10).map((d) => takenOn(d));
      const progress = computeAchievementProgress(logs);
      expect(progressById(progress, 'streak30').current).toBe(10);
      expect(progressById(progress, 'streak30').target).toBe(30);
    });

    it('counts early doses (before 09:00 local)', () => {
      const logs = [
        takenOn('2026-06-09', { takenAt: new Date(2026, 5, 9, 7, 0).toISOString() }),
        takenOn('2026-06-10', { takenAt: new Date(2026, 5, 10, 8, 30).toISOString() }),
        // 09:01 is NOT before 9 -> shouldn't count.
        takenOn('2026-06-11', { takenAt: new Date(2026, 5, 11, 9, 1).toISOString() }),
      ];
      const progress = computeAchievementProgress(logs);
      expect(progressById(progress, 'earlyBird').current).toBe(2);
    });

    it('counts water-master doses', () => {
      const logs = [
        takenOn('2026-06-10', { withWater: true }),
        takenOn('2026-06-11', { withWater: true }),
        takenOn('2026-06-12'),
      ];
      const progress = computeAchievementProgress(logs);
      expect(progressById(progress, 'waterMaster').current).toBe(2);
    });
  });

  describe('newlyUnlocked', () => {
    it('returns achievements that became unlocked since last snapshot', () => {
      const progress: AchievementProgress[] = [
        { id: 'firstDose', current: 1, target: 1, unlocked: true },
        { id: 'streak7', current: 7, target: 7, unlocked: true },
        { id: 'streak30', current: 10, target: 30, unlocked: false },
      ];
      expect(newlyUnlocked(['firstDose'], progress)).toEqual(['streak7']);
    });

    it('returns an empty array when nothing changed', () => {
      const progress: AchievementProgress[] = [
        { id: 'firstDose', current: 1, target: 1, unlocked: true },
      ];
      expect(newlyUnlocked(['firstDose'], progress)).toEqual([]);
    });
  });
});
