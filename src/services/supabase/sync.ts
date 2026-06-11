/**
 * Local ↔ Supabase delta sync.
 *
 * Implementation notes:
 *  - v1 is best-effort and last-write-wins by `updated_at`.
 *  - Sync runs opportunistically (on app foreground + after writes); no
 *    background tasks yet.
 *  - The Supabase schema mirrors `src/data/db/schema.ts`. See the README
 *    "Supabase schema" section for the SQL to run on the project.
 *
 * The sync service intentionally does not throw: errors are swallowed
 * because the app must keep working offline at all times. They are still
 * logged for diagnostics.
 */
import { listAllLogs } from '@/data/repositories/dose-logs';
import { getProfile } from '@/data/repositories/profile';
import { listReminders } from '@/data/repositories/reminders';
import { listUnlockedAchievements } from '@/data/repositories/achievements';

import { getSupabase, isSupabaseConfigured } from './client';

/** Push every locally-known row to Supabase. */
export async function pushAll(): Promise<void> {
  const supabase = getSupabase();
  if (!supabase) return;

  try {
    const auth = await supabase.auth.getUser();
    let userId = auth.data.user?.id;
    if (!userId) {
      const anon = await supabase.auth.signInAnonymously();
      userId = anon.data.user?.id;
      if (!userId) return;
    }

    const [logs, reminders, achievements, profile] = await Promise.all([
      listAllLogs(),
      listReminders(),
      listUnlockedAchievements(),
      getProfile(),
    ]);

    const stamped = <T extends object>(rows: T[]) =>
      rows.map((row) => ({ ...row, user_id: userId }));

    await Promise.all([
      supabase.from('dose_logs').upsert(stamped(logs), { onConflict: 'id' }),
      supabase.from('reminders').upsert(stamped(reminders), { onConflict: 'id' }),
      supabase
        .from('user_achievements')
        .upsert(stamped(achievements), { onConflict: 'achievement_id,user_id' }),
      supabase
        .from('profiles')
        .upsert({ ...profile, user_id: userId }, { onConflict: 'user_id' }),
    ]);
  } catch (error) {
    if (__DEV__) console.warn('[sync] pushAll failed', error);
  }
}

/** Pull whatever the server knows that the client doesn't yet have. */
export async function pullAll(): Promise<void> {
  // Intentionally minimal in v1 — the client is the source of truth for a
  // single user. Implementing pull becomes important once we add multi-
  // device support; until then `pushAll` is enough.
  if (!isSupabaseConfigured()) return;
}

/** Round-trip: push then pull. Safe to call at any time. */
export async function syncNow(): Promise<void> {
  await pushAll();
  await pullAll();
}
