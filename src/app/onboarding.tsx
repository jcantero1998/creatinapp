/**
 * Onboarding flow.
 *
 * Four pages of welcome content rendered with simple horizontal swiping
 * (no extra library — we use a paged ScrollView). On the last page the
 * user taps "Empezar" which marks onboarding as completed and triggers
 * the initial daily reminder + reminder seed.
 */
import { router } from "expo-router";
import { useCallback, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import {
    NativeScrollEvent,
    NativeSyntheticEvent,
    ScrollView,
    StyleSheet,
    useWindowDimensions,
    View,
} from "react-native";
import { Button, Text, useTheme } from "react-native-paper";
import { SafeAreaView } from "react-native-safe-area-context";

import { BrandColors, Spacing } from "@/core/theme";
import { upsertDailyReminder } from "@/data/repositories/reminders";
import {
    requestPermissions,
    scheduleDailyReminder,
    scheduleWaterReminder,
} from "@/services/notifications";
import { useSettingsStore } from "@/state/settings-store";

interface Page {
  i18nKey: "welcome" | "streak" | "reminder" | "ready";
  accent: string;
  icon: string;
}

const PAGES: Page[] = [
  { i18nKey: "welcome", accent: BrandColors.creatine, icon: "💪" },
  { i18nKey: "streak", accent: BrandColors.gold, icon: "🔥" },
  { i18nKey: "reminder", accent: BrandColors.water, icon: "⏰" },
  { i18nKey: "ready", accent: BrandColors.success, icon: "🚀" },
];

export default function OnboardingScreen() {
  const { t } = useTranslation();
  const theme = useTheme();
  const { width } = useWindowDimensions();
  const scrollRef = useRef<ScrollView>(null);
  const [page, setPage] = useState(0);
  const completeOnboarding = useSettingsStore((s) => s.completeOnboarding);
  const reminderTime = useSettingsStore((s) => s.reminderTime);
  const waterEnabled = useSettingsStore((s) => s.waterReminderEnabled);

  // Suppress scroll-driven page updates while a programmatic scrollTo is
  // animating. Without this, onScroll fires for every intermediate offset
  // and the dot index flickers between the old and new page until the
  // animation settles.
  const animatingRef = useRef(false);

  const onScroll = useCallback(
    (e: NativeSyntheticEvent<NativeScrollEvent>) => {
      if (animatingRef.current) return;
      const idx = Math.round(e.nativeEvent.contentOffset.x / width);
      if (idx !== page && idx >= 0 && idx < PAGES.length) setPage(idx);
    },
    [width, page],
  );

  const onMomentumEnd = useCallback(
    (e: NativeSyntheticEvent<NativeScrollEvent>) => {
      animatingRef.current = false;
      const idx = Math.round(e.nativeEvent.contentOffset.x / width);
      if (idx !== page && idx >= 0 && idx < PAGES.length) setPage(idx);
    },
    [width, page],
  );

  const goToPage = useCallback(
    (idx: number) => {
      const clamped = Math.max(0, Math.min(PAGES.length - 1, idx));
      // Update state immediately: on web, onMomentumScrollEnd is unreliable
      // after a programmatic scrollTo, so the dots / next button would
      // otherwise get stuck on the previous page.
      setPage(clamped);
      animatingRef.current = true;
      scrollRef.current?.scrollTo({ x: clamped * width, animated: true });
      // Safety release in case onMomentumScrollEnd never fires (e.g. web).
      setTimeout(() => {
        animatingRef.current = false;
      }, 450);
    },
    [width],
  );

  const onFinish = useCallback(async () => {
    completeOnboarding();
    // Best-effort: seed reminder + ask permissions in the background.
    void (async () => {
      await requestPermissions().catch(() => false);
      await upsertDailyReminder({
        timeLocal: reminderTime,
        enabled: true,
      }).catch(() => undefined);
      await scheduleDailyReminder(reminderTime).catch(() => undefined);
      if (waterEnabled) {
        await scheduleWaterReminder(reminderTime).catch(() => undefined);
      }
    })();
    router.replace("/(tabs)");
  }, [completeOnboarding, reminderTime, waterEnabled]);

  return (
    <View style={[styles.root, { backgroundColor: theme.colors.background }]}>
      <SafeAreaView
        style={styles.safe}
        edges={["top", "bottom", "left", "right"]}
      >
        <ScrollView
          ref={scrollRef}
          horizontal
          pagingEnabled
          showsHorizontalScrollIndicator={false}
          onScroll={onScroll}
          onMomentumScrollEnd={onMomentumEnd}
          scrollEventThrottle={32}
          style={styles.pager}
        >
          {PAGES.map((p) => (
            <View key={p.i18nKey} style={[styles.page, { width }]}>
              <Text style={styles.icon}>{p.icon}</Text>
              <Text
                variant="headlineLarge"
                style={[styles.title, { color: p.accent }]}
              >
                {t(`onboarding.${p.i18nKey}.title`)}
              </Text>
              <Text
                variant="bodyLarge"
                style={[styles.body, { color: theme.colors.onSurfaceVariant }]}
              >
                {t(`onboarding.${p.i18nKey}.body`)}
              </Text>
            </View>
          ))}
        </ScrollView>

        <View style={styles.dots}>
          {PAGES.map((_, i) => (
            <View
              key={i}
              style={[
                styles.dot,
                {
                  backgroundColor:
                    i === page
                      ? theme.colors.primary
                      : theme.colors.outlineVariant,
                  width: i === page ? 22 : 8,
                },
              ]}
            />
          ))}
        </View>

        <View style={styles.actions}>
          {page < PAGES.length - 1 ? (
            <>
              <Button mode="text" onPress={onFinish}>
                {t("common.skip")}
              </Button>
              <Button
                mode="contained"
                onPress={() => goToPage(page + 1)}
                style={styles.cta}
              >
                {t("common.next")}
              </Button>
            </>
          ) : (
            <Button mode="contained" onPress={onFinish} style={styles.ctaWide}>
              {t("onboarding.ready.cta")}
            </Button>
          )}
        </View>
      </SafeAreaView>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  safe: { flex: 1 },
  pager: { flex: 1 },
  page: {
    flex: 1,
    alignItems: "center",
    justifyContent: "center",
    paddingHorizontal: Spacing.four,
    gap: Spacing.three,
  },
  icon: { fontSize: 96 },
  title: { textAlign: "center", fontWeight: "800" },
  body: { textAlign: "center", maxWidth: 320 },
  dots: {
    flexDirection: "row",
    justifyContent: "center",
    alignItems: "center",
    gap: 6,
    paddingVertical: Spacing.three,
  },
  dot: {
    height: 8,
    borderRadius: 4,
  },
  actions: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    paddingHorizontal: Spacing.four,
    paddingBottom: Spacing.three,
  },
  cta: { borderRadius: 14 },
  ctaWide: { flex: 1, borderRadius: 14 },
});
