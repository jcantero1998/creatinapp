/**
 * Root layout.
 *
 * Order matters here:
 *   SafeArea > Paper (theme) > QueryClient > Stack (Expo Router)
 *
 * On mount we:
 *   1. Bootstrap the local SQLite schema and seed "Creatina".
 *   2. Initialize notifications (channels, categories, foreground handler).
 *   3. Register the Android widget click-handler.
 *
 * Each step is best-effort and never crashes the app — failure paths log
 * in dev and degrade gracefully in production.
 */
import { QueryClientProvider } from "@tanstack/react-query";
import { Stack } from "expo-router";
import { StatusBar } from "expo-status-bar";
import { useEffect, useState } from "react";
import { useColorScheme } from "react-native";
import { PaperProvider } from "react-native-paper";
import { SafeAreaProvider } from "react-native-safe-area-context";

import { queryClient } from "@/core/query-client";
import { installWebWarningFilter } from "@/core/silence-web-warnings";
import { darkTheme, lightTheme } from "@/core/theme";
import { bootstrapDatabase } from "@/data/db/bootstrap";
import "@/i18n";
import { initializeNotifications } from "@/services/notifications";
import { registerWidgetHandler } from "@/services/widget";

// Silence noisy RN Web deprecation warnings before anything else mounts.
installWebWarningFilter();

export default function RootLayout() {
  const scheme = useColorScheme();
  const theme = scheme === "dark" ? darkTheme : lightTheme;
  const [bootstrapped, setBootstrapped] = useState(false);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        await bootstrapDatabase();
      } catch (error) {
        if (__DEV__) console.warn("[bootstrap] db failed", error);
      }
      try {
        await initializeNotifications();
      } catch (error) {
        if (__DEV__) console.warn("[bootstrap] notifications failed", error);
      }
      try {
        await registerWidgetHandler();
      } catch (error) {
        if (__DEV__) console.warn("[bootstrap] widget failed", error);
      }
      if (!cancelled) setBootstrapped(true);
    })();
    return () => {
      cancelled = true;
    };
  }, []);

  // Render nothing until bootstrap is done. The Expo splash screen will
  // remain visible because we don't hide it ourselves.
  if (!bootstrapped) return null;

  return (
    <SafeAreaProvider>
      <PaperProvider theme={theme}>
        <QueryClientProvider client={queryClient}>
          <StatusBar style={scheme === "dark" ? "light" : "dark"} />
          <Stack screenOptions={{ headerShown: false }}>
            <Stack.Screen name="(tabs)" />
            <Stack.Screen name="onboarding" options={{ animation: "fade" }} />
          </Stack>
        </QueryClientProvider>
      </PaperProvider>
    </SafeAreaProvider>
  );
}
