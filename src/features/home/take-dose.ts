/**
 * "Take dose" use case.
 *
 * The single entry point that the Home button, the widget action and the
 * notification action all funnel through. Steps:
 *
 *  1. Persist today's dose log as `taken`.
 *  2. Recompute current/best streak and persist them in the profile cache.
 *  3. Award XP for the dose + any streak-milestone bonus.
 *  4. Re-derive the pet state.
 *  5. Unlock any newly-earned achievements.
 *  6. Dismiss pending notifications + cancel Creatina Police follow-ups.
 *  7. Refresh the home-screen widget (best effort).
 *
 * All steps are sequential but small and short — no need for transactions
 * in v1 (single-user, single-writer).
 */
import { unlockMany } from '@/data/repositories/achievements';
import { listAllLogs, takeTodaysDose } from '@/data/repositories/dose-logs';
import {
  addXp,
  getProfile,
  updateCachedStreaks,
  updatePetState,
} from '@/data/repositories/profile';
import { computeAchievementProgress, newlyUnlocked } from '@/domain/achievements';
import { streakBonusXp, xpForLog } from '@/domain/gamification';
import { petStateFrom } from '@/domain/pet';
import { bestStreak, currentStreak } from '@/domain/streak';
import type { AchievementId, DoseLog, DoseSource } from '@/domain/types';
import { listUnlockedAchievements } from '@/data/repositories/achievements';
import {
  cancelPoliceFollowups,
  dismissDailyReminder,
} from '@/services/notifications';

import { refreshWidget } from '@/services/widget';

export interface TakeDoseResult {
  log: DoseLog;
  currentStreak: number;
  bestStreak: number;
  xpGained: number;
  newAchievements: AchievementId[];
}

export async function takeDose(options: {
  withWater?: boolean;
  source?: DoseSource;
} = {}): Promise<TakeDoseResult> {
  // 1. Persist the dose.
  const log = await takeTodaysDose({
    withWater: options.withWater,
    source: options.source ?? 'manual',
  });

  // 2. Recompute streaks from the full log history.
  const allLogs = await listAllLogs();
  const current = currentStreak(allLogs);
  const best = Math.max(current, bestStreak(allLogs));
  await updateCachedStreaks(current, best);

  // 3. XP: per-dose + streak bonus if a milestone was just hit.
  const doseXp = xpForLog(log);
  const bonusXp = streakBonusXp(current);
  const xpGained = doseXp + bonusXp;
  if (xpGained > 0) await addXp(xpGained);

  // 4. Pet state from recent adherence.
  const pet = petStateFrom(allLogs);
  await updatePetState(pet);

  // 5. Achievements.
  const previouslyUnlocked = await listUnlockedAchievements();
  const progress = computeAchievementProgress(allLogs);
  const newIds = newlyUnlocked(
    previouslyUnlocked.map((a) => a.achievementId),
    progress,
  );
  if (newIds.length > 0) await unlockMany(newIds);

  // 6. Notifications: dismiss daily + cancel police escalation.
  await dismissDailyReminder();
  await cancelPoliceFollowups();

  // 7. Widget — best effort, never block the result on widget IO.
  refreshWidget().catch(() => undefined);

  // Re-read profile for consistency in caller (e.g. UI).
  await getProfile();

  return {
    log,
    currentStreak: current,
    bestStreak: best,
    xpGained,
    newAchievements: newIds,
  };
}
