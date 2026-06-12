/**
 * Home tab — the heart of CreatinApp.
 *
 * Shows today's dose state, the current streak, the goal progress, the
 * pet's mood and the big "Ya me la tomé" button. Everything lives in
 * `useHomeState` so this component stays declarative.
 */
import { Stack } from "expo-router";
import { useMemo } from "react";
import { useTranslation } from "react-i18next";
import { ScrollView, StyleSheet, View } from "react-native";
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
import { messageIndexForDay } from "@/domain/pet";
import { useHomeState, useTakeDose } from "@/features/home/use-home-state";

export default function HomeScreen() {
  const { t } = useTranslation();
  const theme = useTheme();
  const home = useHomeState();
  const takeDose = useTakeDose();

  const petMessage = useMemo(() => {
    const messages =
      (t(`pet.messages.${home.petState}`, {
        returnObjects: true,
      }) as string[]) ?? [];
    if (messages.length === 0) return "";
    return messages[messageIndexForDay() % messages.length];
  }, [home.petState, t]);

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
          <Text variant="headlineMedium" style={styles.greeting}>
            {t("common.appName")}
          </Text>
          <Text
            variant="bodyMedium"
            style={{ color: theme.colors.onSurfaceVariant }}
          >
            {petMessage}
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
            <Text
              style={[styles.streakNumber, { color: BrandColors.creatine }]}
            >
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
              icon={home.takenToday ? "check-circle" : "pill"}
              loading={takeDose.isPending}
              disabled={home.takenToday || takeDose.isPending}
              onPress={() => takeDose.mutate({ withWater: false })}
              style={styles.ctaPrimary}
              contentStyle={styles.ctaPrimaryContent}
              labelStyle={styles.ctaPrimaryLabel}
            >
              {home.takenToday ? t("home.tookItToday") : t("home.tookIt")}
            </Button>
            <Button
              mode="outlined"
              icon="water-outline"
              disabled={home.takenToday || takeDose.isPending}
              onPress={() => takeDose.mutate({ withWater: true })}
              style={styles.ctaSecondary}
            >
              {t("home.tookItWithWater")}
            </Button>
          </View>
        </ScrollView>
      </SafeAreaView>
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
  ctaSecondary: { borderRadius: 16 },
});
