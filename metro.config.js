/**
 * Metro configuration for CreatinApp.
 *
 * Extends Expo's default config and enables the bits we need for the web
 * preview:
 *
 *   1. `.wasm` is treated as an asset so `expo-sqlite` can load its
 *      `wa-sqlite.wasm` bundle when running in the browser.
 *
 *   2. Metro dev server serves `.wasm` with the correct MIME type and
 *      adds the Cross-Origin Isolation headers (COOP/COEP) required by
 *      `SharedArrayBuffer`, which wa-sqlite's OPFS VFS depends on.
 *
 * On native (iOS/Android) these tweaks are ignored: `expo-sqlite` uses the
 * native SQLite binding and never touches the wasm bundle.
 */
const { getDefaultConfig } = require('expo/metro-config');

const config = getDefaultConfig(__dirname);

// `.wasm` is required by `expo-sqlite/web` (wa-sqlite).
if (!config.resolver.assetExts.includes('wasm')) {
  config.resolver.assetExts.push('wasm');
}

// Serve `.wasm` with `application/wasm` and the COOP/COEP headers that
// the Origin Private File System (OPFS) VFS needs.
const previousEnhanceMiddleware = config.server?.enhanceMiddleware;
config.server = {
  ...(config.server ?? {}),
  enhanceMiddleware: (middleware, server) => {
    const wrapped = previousEnhanceMiddleware
      ? previousEnhanceMiddleware(middleware, server)
      : middleware;
    return (req, res, next) => {
      if (typeof req.url === 'string' && req.url.endsWith('.wasm')) {
        res.setHeader('Content-Type', 'application/wasm');
      }
      res.setHeader('Cross-Origin-Opener-Policy', 'same-origin');
      res.setHeader('Cross-Origin-Embedder-Policy', 'require-corp');
      return wrapped(req, res, next);
    };
  },
};

module.exports = config;
