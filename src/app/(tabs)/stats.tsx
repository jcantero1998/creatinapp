/**
 * Stats tab — monthly adherence calendar + key numbers + 365-day progress.
 */
import { useQuery } from "@tanstack/react-query";
import { useMemo } from "react";
import { useTranslation } from "react-i18next";
import { ScrollView, StyleSheet, View } from "react-native";
import { Calendar, type DateData } from "react-native-calendars";
import { Card, ProgressBar, Text, useTheme } from "react-native-paper";
import { SafeAreaView } from "react-native-safe-area-context";

import { QK } from "@/core/query-client";
import { BrandColors, Spacing } from "@/core/theme";
import { listAllLogs } from "@/data/repositories/dose-logs";
import { getProfile } from "@/data/repositories/profile";
import { endOfMonth, startOfMonth, today as todayIso } from "@/domain/dates";
import { adherence, currentStreak } from "@/domain/streak";

export default function StatsScreen() {
  const { t } = useTranslation();
  const theme = useTheme();
  const logsQuery = useQuery({ queryKey: QK.allLogs, queryFn: listAllLogs });
  const profileQuery = useQuery({ queryKey: QK.profile, queryFn: getProfile });
  const logs = logsQuery.data ?? [];

  const today = todayIso();
  const month = useMemo(
    () => ({ from: startOfMonth(today), to: endOfMonth(today) }),
    [today],
  );
  const monthStats = useMemo(
    () => adherence(logs, month.from, month.to),
    [logs, month],
  );
  const streak = useMemo(() => currentStreak(logs), [logs]);

  const goalTarget = profileQuery.data?.goalTargetDays ?? 365;
  const goalProgress = Math.min(1, streak / Math.max(1, goalTarget));

  // Build a `marked` map for the calendar (taken days highlighted).
  const marked = useMemo(() => {
    const m: Record<string, { selected: boolean; selectedColor: string }> = {};
    for (const log of logs) {
      if (log.status === "taken") {
        m[log.date] = { selected: true, selectedColor: BrandColors.azure };
      }
    }
    return m;
  }, [logs]);

  return (
    <View style={[styles.root, { backgroundColor: theme.colors.background }]}>
      <SafeAreaView style={styles.safe} edges={["top"]}>
        <ScrollView
          contentContainerStyle={styles.scroll}
          showsVerticalScrollIndicator={false}
        >
          <Text variant="headlineMedium" style={styles.title}>
            {t("stats.title")}
          </Text>

          <Card mode="contained" style={styles.card}>
            <Card.Content>
              <Text variant="titleMedium">{t("stats.monthlyAdherence")}</Text>
              <View style={styles.statsRow}>
                <View style={styles.stat}>
                  <Text
                    variant="displaySmall"
                    style={{ color: BrandColors.azure, fontWeight: "800" }}
                  >
                    {t("stats.adherenceValue", {
                      value: Math.round(monthStats.ratio * 100),
                    })}
                  </Text>
                </View>
                <View style={styles.statsRight}>
                  <Text
                    variant="bodySmall"
                    style={{ color: theme.colors.onSurfaceVariant }}
                  >
                    {t("stats.daysCompleted")}: {monthStats.taken}
                  </Text>
                  <Text
                    variant="bodySmall"
                    style={{ color: theme.colors.onSurfaceVariant }}
                  >
                    {t("stats.daysMissed")}: {monthStats.missed}
                  </Text>
                </View>
              </View>
            </Card.Content>
          </Card>

          <Card mode="contained" style={styles.card}>
            <Card.Content>
              <View style={styles.rowBetween}>
                <Text variant="titleMedium">{t("stats.yearGoal")}</Text>
                <Text
                  variant="bodyMedium"
                  style={{ color: theme.colors.onSurfaceVariant }}
                >
                  {t("stats.yearProgress", { current: streak })}
                </Text>
              </View>
              <ProgressBar
                progress={goalProgress}
                color={BrandColors.gold}
                style={styles.progress}
              />
            </Card.Content>
          </Card>

          <Card mode="contained" style={styles.calendarCard}>
            <Calendar
              firstDay={1}
              markedDates={marked}
              theme={{
                calendarBackground: theme.colors.surface,
                dayTextColor: theme.colors.onSurface,
                monthTextColor: theme.colors.onSurface,
                arrowColor: BrandColors.azure,
                textSectionTitleColor: theme.colors.onSurfaceVariant,
                todayTextColor: BrandColors.azure,
              }}
              onDayPress={(_d: DateData) => undefined}
            />
          </Card>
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
  title: { fontWeight: "700" },
  card: { borderRadius: 20 },
  calendarCard: { borderRadius: 20, overflow: "hidden" },
  statsRow: {
    flexDirection: "row",
    alignItems: "center",
    gap: Spacing.three,
    marginTop: Spacing.two,
  },
  stat: { flex: 1 },
  statsRight: { flex: 1, alignItems: "flex-end", gap: Spacing.half },
  rowBetween: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "baseline",
  },
  progress: { height: 10, borderRadius: 8, marginTop: Spacing.two },
});
