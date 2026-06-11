/**
 * SQLite client backed by `expo-sqlite` and Drizzle ORM.
 *
 * We open the DB synchronously so the rest of the app can `import { db }`
 * without dealing with a Promise. Migrations are applied lazily through
 * the `useMigrations` hook in the root layout.
 */
import { drizzle } from 'drizzle-orm/expo-sqlite';
import { openDatabaseSync } from 'expo-sqlite';

import * as schema from './schema';

export const DATABASE_NAME = 'creatinapp.db';

/** Underlying expo-sqlite database handle. */
export const sqliteDb = openDatabaseSync(DATABASE_NAME, {
  // Live-query support: emits `databaseChange` events Drizzle can react to.
  enableChangeListener: true,
});

/** Drizzle ORM client. Use this from repositories. */
export const db = drizzle(sqliteDb, { schema });

export { schema };
