import type { Config } from 'drizzle-kit';

/**
 * drizzle-kit configuration.
 *
 * Generates SQL migrations from `src/data/db/schema.ts` into
 * `src/data/db/migrations/`. The migrations are then bundled into the
 * app and applied at runtime via `drizzle-orm/expo-sqlite/migrator`.
 */
export default {
  schema: './src/data/db/schema.ts',
  out: './src/data/db/migrations',
  dialect: 'sqlite',
  driver: 'expo',
} satisfies Config;
