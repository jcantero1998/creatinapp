/**
 * Dev-only console.warn filter for the web preview.
 *
 * React Native Web 0.21 (Expo SDK 56) prints a handful of deprecation
 * warnings on every render that come from libraries we don't control
 * (react-native-paper, expo-router, react-navigation, etc.). They drown
 * out the real warnings we actually care about.
 *
 * This module monkey-patches `console.warn` to drop messages matching a
 * curated allow-list. It is a no-op on:
 *   - Production builds (only in __DEV__).
 *   - Native platforms (filter targets web-specific deprecations).
 *
 * Errors are never filtered.
 */
import { Platform } from "react-native";

const WEB_DEPRECATION_PATTERNS: ReadonlyArray<RegExp> = [
  // RN Web 0.19+ moved these props onto `style`. Paper / navigation /
  // expo libraries still pass them as top-level props or use the old
  // style keys, so we get a warning on every mount.
  // The literal RN Web message is `"shadow*" style props are
  // deprecated` (asterisk included), so we match it explicitly.
  /props\.pointerEvents is deprecated/i,
  /shadow.*(deprecated|use ["']?boxShadow)/i,
  /style\.resizeMode is deprecated/i,
  /props\.accessibilityComponentType/i,
  /props\.accessibilityTraits/i,
  /Image: style\.tintColor is deprecated/i,
  /style\.tintColor is deprecated/i,

  // RN Web has no native animated module; useNativeDriver falls back to
  // JS-driven animations. Expected on web, never useful in the console.
  /useNativeDriver.*not supported.*web/i,
  /Animated: `useNativeDriver`/i,

  // React Navigation 7 emits this when no header is rendered. Harmless.
  /\[Layout children\]/i,

  // React 19 warns when libraries still touch deprecated lifecycle APIs.
  /componentWillReceiveProps has been renamed/i,
  /componentWillMount has been renamed/i,

  // Our own SQLite stub. Useful info but we already log it once via
  // console.info now; suppress the legacy warn call if it ever fires.
  /\[client\.web\] Running with SQLite stub/i,
];

let installed = false;

/**
 * Install the filter. Idempotent and safe to call from a layout effect.
 * Call once near the top of the React tree (e.g. RootLayout).
 */
export function installWebWarningFilter(): void {
  if (installed) return;
  if (!__DEV__) return;
  if (Platform.OS !== "web") return;
  installed = true;

  const originalWarn = console.warn.bind(console);
  console.warn = (...args: unknown[]) => {
    const first = args[0];
    if (typeof first === "string") {
      for (const pattern of WEB_DEPRECATION_PATTERNS) {
        if (pattern.test(first)) return;
      }
    }
    originalWarn(...args);
  };
}
