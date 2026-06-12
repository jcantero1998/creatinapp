/**
 * Web-only stub of the SQLite client.
 *
 * `expo-sqlite/web` uses a Web Worker + `SharedArrayBuffer` to emulate the
 * synchronous `openDatabaseSync` API. That fast-path requires Cross-Origin
 * Isolation (COOP/COEP), which is not available inside the Cascade browser
 * preview iframe, so `openDatabaseSync` times out with `Sync operation
 * timeout` before the React tree can even mount.
 *
 * Persisting in the browser is not a goal of the web preview — we ship
 * native Android/iOS for real users. So here we wire Drizzle to a no-op
 * async driver: every query resolves to an empty result set, every write
 * is swallowed. The UI renders in its "first run / empty history" state,
 * which is exactly what you want when validating layout and navigation.
 *
 * Metro auto-picks this file over `client.ts` when bundling for `web`
 * thanks to the `.web.ts` resolution suffix; native builds keep using
 * the real expo-sqlite client.
 */
import { drizzle } from "drizzle-orm/sqlite-proxy";

import * as schema from "./schema";

export const DATABASE_NAME = "creatinapp.db";

let stubWarned = false;
function warnStubOnce(): void {
  if (stubWarned) return;
  stubWarned = true;
  // Use `info` (not `warn`) so the message doesn't add to the warning
  // count: this is expected behaviour on web, not a problem to fix.
  // eslint-disable-next-line no-console
  console.info(
    "[client.web] Running with SQLite stub. Data will NOT persist; the web preview only validates UI / navigation / i18n.",
  );
}

/** Drizzle remote driver that ignores writes and returns empty reads. */
async function noopDriver(
  _sql: string,
  _params: unknown[],
  _method: "run" | "all" | "values" | "get",
): Promise<{ rows: unknown[] }> {
  warnStubOnce();
  return { rows: [] };
}

/**
 * Drizzle client with the same query surface as the native one. Types
 * differ slightly (`SqliteRemoteDatabase` vs `ExpoSQLiteDatabase`) but
 * both extend `BaseSQLiteDatabase`, so callers like
 * `db.select().from(doseLogs)` compile and run identically.
 */
// eslint-disable-next-line @typescript-eslint/no-explicit-any
export const db: any = drizzle(noopDriver, { schema });

/**
 * Minimal `sqliteDb` shim — only the methods our bootstrap actually calls
 * are stubbed. Anything else would throw at runtime, which is intentional:
 * we don't want stale paths silently no-op'ing on web.
 */
export const sqliteDb = {
  async execAsync(_sql: string): Promise<void> {
    warnStubOnce();
  },
  async runAsync(
    _sql: string,
    ..._args: unknown[]
  ): Promise<{ lastInsertRowId: number; changes: number }> {
    warnStubOnce();
    return { lastInsertRowId: 0, changes: 0 };
  },
  async getAllAsync<T = unknown>(
    _sql: string,
    ..._args: unknown[]
  ): Promise<T[]> {
    warnStubOnce();
    return [];
  },
  async getFirstAsync<T = unknown>(
    _sql: string,
    ..._args: unknown[]
  ): Promise<T | null> {
    warnStubOnce();
    return null;
  },
  async closeAsync(): Promise<void> {
    // no-op
  },
  /** Drizzle live-query change-listener interface — never fires on web. */
  addListener(): { remove: () => void } {
    return { remove: () => undefined };
  },
};

export { schema };

