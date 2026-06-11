/**
 * Jest config for the pure-domain unit tests.
 *
 * The `domain/` layer has no React, no Expo and no SQLite dependencies, so we
 * use the lightweight `ts-jest` preset with the `node` environment. When we
 * eventually want to test RN components we will add a separate `jest-expo`
 * project entry under `projects: []` and keep this domain config as-is.
 */
/** @type {import('jest').Config} */
module.exports = {
  testEnvironment: "node",
  roots: ["<rootDir>/src"],
  testMatch: ["**/__tests__/**/*.test.ts"],
  transform: {
    "^.+\\.tsx?$": [
      "ts-jest",
      {
        tsconfig: {
          // The project tsconfig extends `expo/tsconfig.base` which targets
          // the RN runtime; for tests we just need a vanilla TS compile.
          target: "ES2022",
          module: "CommonJS",
          esModuleInterop: true,
          strict: true,
          skipLibCheck: true,
          // Limit @types pickup to jest+node so we don't accidentally pull
          // RN globals into the unit test type environment.
          types: ["jest", "node"],
        },
        diagnostics: { ignoreCodes: ["TS151001"] },
      },
    ],
  },
  moduleFileExtensions: ["ts", "tsx", "js", "json"],
  // Keep tests deterministic: no random ordering, no parallel watch, fail fast
  // when an assertion is missing.
  bail: 1,
  verbose: false,
};
