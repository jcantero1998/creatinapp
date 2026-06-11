/**
 * Achievement catalog and unlock logic.
 *
 * Achievements are pure functions of the dose history + current streak.
 * They never trigger side effects (notifications/UI live in services).
 */
import { bestStreak, totalTaken } from './streak';
import type { AchievementId, DoseLog } from './types';

/**
 * Static catalog of all achievements available in v1.
 *
 * `target` is the numeric goal of the achievement (used for progress bars).
 * `i18nKey` resolves into `src/i18n/locales/*.json` under `achievements.items`.
 */
export const ACHIEVEMENTS: ReadonlyArray<{
  id: AchievementId;
  target: number;
  i18nKey: `achievements.items.${AchievementId}`;
}> = [
  { id: 'firstDose', target: 1, i18nKey: 'achievements.items.firstDose' },
  { id: 'streak7', target: 7, i18nKey: 'achievements.items.streak7' },
  { id: 'streak30', target: 30, i18nKey: 'achievements.items.streak30' },
  { id: 'streak100', target: 100, i18nKey: 'achievements.items.streak100' },
  { id: 'streak365', target: 365, i18nKey: 'achievements.items.streak365' },
  { id: 'earlyBird', target: 5, i18nKey: 'achievements.items.earlyBird' },
  { id: 'waterMaster', target: 30, i18nKey: 'achievements.items.waterMaster' },
] as const;

/** Progress towards every achievement, given the full log history. */
export interface AchievementProgress {
  id: AchievementId;
  current: number;
  target: number;
  unlocked: boolean;
}

/** Count of taken doses logged before 09:00 local time. */
function countEarlyDoses(logs: readonly DoseLog[]): number {
  let n = 0;
  for (const log of logs) {
    if (log.status !== 'taken' || !log.takenAt) continue;
    const hour = new Date(log.takenAt).getHours();
    if (hour < 9) n += 1;
  }
  return n;
}

/** Count of taken doses where the user marked "with water". */
function countWithWater(logs: readonly DoseLog[]): number {
  let n = 0;
  for (const log of logs) {
    if (log.status === 'taken' && log.withWater) n += 1;
  }
  return n;
}

/** Compute per-achievement progress. Pure. */
export function computeAchievementProgress(logs: readonly DoseLog[]): AchievementProgress[] {
  const totalDoses = totalTaken(logs);
  const longestStreak = bestStreak(logs);
  const earlies = countEarlyDoses(logs);
  const withWater = countWithWater(logs);

  return ACHIEVEMENTS.map(({ id, target }) => {
    let current = 0;
    switch (id) {
      case 'firstDose':
        current = totalDoses > 0 ? 1 : 0;
        break;
      case 'streak7':
      case 'streak30':
      case 'streak100':
      case 'streak365':
        current = Math.min(longestStreak, target);
        break;
      case 'earlyBird':
        current = Math.min(earlies, target);
        break;
      case 'waterMaster':
        current = Math.min(withWater, target);
        break;
    }
    return { id, current, target, unlocked: current >= target };
  });
}

/** Just the IDs of achievements newly unlocked compared to a previous set. */
export function newlyUnlocked(
  previouslyUnlocked: ReadonlyArray<AchievementId>,
  progress: ReadonlyArray<AchievementProgress>,
): AchievementId[] {
  const prev = new Set(previouslyUnlocked);
  return progress.filter((p) => p.unlocked && !prev.has(p.id)).map((p) => p.id);
}
