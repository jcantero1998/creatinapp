/**
 * Home tab — the heart of CreatinApp.
 *
 * Shows today's dose state, the current streak, the goal progress, a
 * motivational one-liner and the big "Ya me la tomé" button. Everything
 * lives in `useHomeState` so this component stays declarative.
 */
import { Stack } from "expo-router";
import { useCallback, useMemo, useState } from "react";
import { useTranslation } from "react-i18next";
import { Image as RNImage, ScrollView, StyleSheet, View } from "react-native";
import {
    Button,
    Card,
    ProgressBar,
    Surface,
    Text,
    useTheme,
} from "react-native-paper";
import { SafeAreaView } from "react-native-safe-area-context";

import { BrandColors, Spacing } from "@/core/theme";
import { pickMessageForDay } from "@/domain/messages";
import { ConfettiBurst } from "@/features/home/components/ConfettiBurst";
import { useHomeState, useTakeDose } from "@/features/home/use-home-state";

export default function HomeScreen() {
  const { t } = useTranslation();
  const theme = useTheme();
  const home = useHomeState();
  const takeDose = useTakeDose();

  // Incremented every time a dose is successfully confirmed so the
  // confetti layer can replay its one-shot animation. Persists at the
  // last value while idle; ConfettiBurst returns null until > 0.
  const [burstKey, setBurstKey] = useState(0);
  const onTake = useCallback(() => {
    takeDose.mutate(undefined, {
      onSuccess: () => setBurstKey((k) => k + 1),
    });
  }, [takeDose]);

  const motivationalMessage = useMemo(() => {
    // Once today's dose is confirmed we celebrate the win instead of
    // nagging with the mood-based copy ("...are disappointed", etc.).
    // The mood pool comes back automatically tomorrow when `takenToday`
    // flips to false again.
    const key = home.takenToday
      ? "messages.justTaken"
      : `messages.${home.mood}`;
    const pool = (t(key, { returnObjects: true }) as string[]) ?? [];
    return pickMessageForDay(pool);
  }, [home.mood, home.takenToday, t]);

  const goalProgress = Math.min(
    1,
    home.currentStreak / Math.max(1, home.goalTargetDays),
  );

  return (
    <View style={[styles.root, { backgroundColor: theme.colors.background }]}>
      <Stack.Screen options={{ headerShown: false }} />
      <SafeAreaView style={styles.safe} edges={["top", "left", "right"]}>
        <ScrollView
          contentContainerStyle={styles.scroll}
          showsVerticalScrollIndicator={false}
        >
          <View style={styles.titleRow}>
            <View
              style={[
                styles.titleIconBadge,
                { backgroundColor: theme.colors.onBackground },
              ]}
              accessibilityRole="image"
              accessibilityLabel={t("common.appName")}
            >
              <RNImage
                source={require("../../../assets/images/icon.png")}
                // The artwork is a black silhouette. We tint it with the
                // background color so it stays the opposite of the badge:
                // white-on-black in light mode, black-on-white in dark mode.
                style={[
                  styles.titleIcon,
                  { tintColor: theme.colors.background },
                ]}
                accessibilityIgnoresInvertColors
              />
            </View>
            <Text variant="headlineMedium" style={styles.greeting}>
              {t("common.appName")}
            </Text>
          </View>
          <Text
            variant="bodyMedium"
            style={{ color: theme.colors.onSurfaceVariant }}
          >
            {motivationalMessage}
          </Text>

          <Surface
            elevation={1}
            style={[
              styles.streakCard,
              {
                backgroundColor: theme.colors.surface,
                borderColor: theme.colors.outlineVariant,
              },
            ]}
          >
            <Text
              variant="labelMedium"
              style={{ color: theme.colors.onSurfaceVariant }}
            >
              {t("home.streakLabel")}
            </Text>
            <Text style={[styles.streakNumber, { color: BrandColors.azure }]}>
              {home.currentStreak}
            </Text>
            <Text
              variant="bodySmall"
              style={{ color: theme.colors.onSurfaceVariant }}
            >
              {t("home.streakDays", { count: home.currentStreak })}
            </Text>
            <Text
              variant="labelSmall"
              style={{
                color: theme.colors.onSurfaceVariant,
                marginTop: Spacing.one,
              }}
            >
              {t("home.bestStreak", { count: home.bestStreak })}
            </Text>
          </Surface>

          <Card mode="contained" style={styles.card}>
            <Card.Content>
              <View style={styles.rowBetween}>
                <Text variant="titleMedium">{t("stats.yearGoal")}</Text>
                <Text
                  variant="bodyMedium"
                  style={{ color: theme.colors.onSurfaceVariant }}
                >
                  {t("home.goalProgress", {
                    current: home.currentStreak,
                    target: home.goalTargetDays,
                  })}
                </Text>
              </View>
              <ProgressBar
                progress={goalProgress}
                color={BrandColors.gold}
                style={styles.progress}
              />
            </Card.Content>
          </Card>

          <Card mode="contained" style={styles.card}>
            <Card.Content>
              <View style={styles.rowBetween}>
                <Text variant="titleMedium">{t("home.nextDose")}</Text>
                <Text
                  variant="bodyLarge"
                  style={{ color: theme.colors.onSurface }}
                >
                  {home.nextDoseTime ?? "—"}
                </Text>
              </View>
              <Text
                variant="bodySmall"
                style={{
                  color: theme.colors.onSurfaceVariant,
                  marginTop: Spacing.one,
                }}
              >
                {home.takenToday
                  ? t("home.tookItToday")
                  : t("home.missedToday")}
              </Text>
            </Card.Content>
          </Card>

          <View style={styles.ctaWrap}>
            <Button
              mode="contained"
              icon={home.takenToday ? "check-circle" : "check-bold"}
              loading={takeDose.isPending}
              disabled={home.takenToday || takeDose.isPending}
              onPress={onTake}
              style={styles.ctaPrimary}
              contentStyle={styles.ctaPrimaryContent}
              labelStyle={styles.ctaPrimaryLabel}
            >
              {home.takenToday ? t("home.tookItToday") : t("home.tookIt")}
            </Button>
          </View>
        </ScrollView>
      </SafeAreaView>
      <ConfettiBurst trigger={burstKey} />
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  safe: { flex: 1 },
  scroll: {
    padding: Spacing.four,
    gap: Spacing.three,
    paddingBottom: Spacing.six,
  },
  greeting: { fontWeight: "700" },
  titleRow: {
    flexDirection: "row",
    alignItems: "center",
    gap: Spacing.two,
  },
  titleIconBadge: {
    width: 44,
    height: 44,
    borderRadius: 22,
    alignItems: "center",
    justifyContent: "center",
  },
  titleIcon: {
    width: 36,
    height: 36,
    resizeMode: "contain",
  },
  streakCard: {
    alignItems: "center",
    padding: Spacing.four,
    borderRadius: 24,
    gap: Spacing.half,
    borderWidth: 1,
  },
  streakNumber: {
    fontSize: 72,
    fontWeight: "800",
    lineHeight: 80,
  },
  card: { borderRadius: 20 },
  rowBetween: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "baseline",
  },
  progress: {
    height: 10,
    borderRadius: 8,
    marginTop: Spacing.two,
  },
  ctaWrap: {
    gap: Spacing.two,
    marginTop: Spacing.two,
  },
  ctaPrimary: { borderRadius: 16 },
  ctaPrimaryContent: { paddingVertical: Spacing.two },
  ctaPrimaryLabel: { fontSize: 16, fontWeight: "700" },
});
