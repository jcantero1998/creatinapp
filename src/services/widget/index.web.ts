/**
 * Web-only no-op stub for the widget service.
 *
 * `react-native-android-widget` has no web build and the JSX widget tree
 * statically imports it, so we keep the whole subtree out of the web
 * bundle by exposing this stub via Metro's `.web.ts` resolution.
 */
export async function refreshWidget(): Promise<void> {
  // no-op on web
}

export async function registerWidgetHandler(): Promise<void> {
  // no-op on web
}
