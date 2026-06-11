/**
 * Achievements repository.
 */
import type { AchievementId, UserAchievement } from '@/domain/types';

import { nowIso } from '../db/bootstrap';
import { db } from '../db/client';
import { userAchievements } from '../db/schema';

export async function listUnlockedAchievements(): Promise<UserAchievement[]> {
  const rows = await db.select().from(userAchievements);
  return rows.map((row) => ({
    achievementId: row.achievementId as AchievementId,
    unlockedAt: row.unlockedAt,
  }));
}

export async function unlockAchievement(achievementId: AchievementId): Promise<void> {
  await db
    .insert(userAchievements)
    .values({ achievementId, unlockedAt: nowIso() })
    .onConflictDoNothing({ target: userAchievements.achievementId });
}

export async function unlockMany(ids: ReadonlyArray<AchievementId>): Promise<void> {
  if (ids.length === 0) return;
  const now = nowIso();
  for (const id of ids) {
    await db
      .insert(userAchievements)
      .values({ achievementId: id, unlockedAt: now })
      .onConflictDoNothing({ target: userAchievements.achievementId });
  }
}
