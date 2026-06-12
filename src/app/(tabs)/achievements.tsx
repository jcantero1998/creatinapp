/**
 * Achievements tab.
 */
import { useQuery } from "@tanstack/react-query";
import { useMemo } from "react";
import { useTranslation } from "react-i18next";
import { FlatList, StyleSheet, View } from "react-native";
import { Card, ProgressBar, Text, useTheme } from "react-native-paper";
import { SafeAreaView } from "react-native-safe-area-context";

import { QK } from "@/core/query-client";
import { BrandColors, Spacing } from "@/core/theme";
import { listAllLogs } from "@/data/repositories/dose-logs";
import { computeAchievementProgress } from "@/domain/achievements";

export default function AchievementsScreen() {
  const { t } = useTranslation();
  const theme = useTheme();
  const logsQuery = useQuery({ queryKey: QK.allLogs, queryFn: listAllLogs });
  const progress = useMemo(
    () => computeAchievementProgress(logsQuery.data ?? []),
    [logsQuery.data],
  );

  return (
    <View style={[styles.root, { backgroundColor: theme.colors.background }]}>
      <SafeAreaView style={styles.safe} edges={["top"]}>
        <FlatList
          data={progress}
          keyExtractor={(item) => item.id}
          contentContainerStyle={styles.list}
          ListHeaderComponent={
            <Text variant="headlineMedium" style={styles.title}>
              {t("achievements.title")}
            </Text>
          }
          renderItem={({ item }) => {
            const ratio = Math.min(1, item.current / Math.max(1, item.target));
            return (
              <Card mode="contained" style={styles.card}>
                <Card.Content>
                  <View style={styles.rowBetween}>
                    <Text variant="titleMedium">
                      {t(`achievements.items.${item.id}.title`)}
                    </Text>
                    <Text
                      variant="labelSmall"
                      style={{
                        color: item.unlocked
                          ? BrandColors.success
                          : theme.colors.onSurfaceVariant,
                        fontWeight: "700",
                      }}
                    >
                      {item.unlocked
                        ? t("achievements.unlocked")
                        : t("achievements.locked")}
                    </Text>
                  </View>
                  <Text
                    variant="bodySmall"
                    style={{
                      color: theme.colors.onSurfaceVariant,
                      marginTop: Spacing.half,
                    }}
                  >
                    {t(`achievements.items.${item.id}.description`)}
                  </Text>
                  <ProgressBar
                    progress={ratio}
                    color={item.unlocked ? BrandColors.gold : BrandColors.azure}
                    style={styles.progress}
                  />
                  <Text
                    variant="labelSmall"
                    style={{
                      color: theme.colors.onSurfaceVariant,
                      marginTop: Spacing.half,
                    }}
                  >
                    {t("achievements.progress", {
                      current: item.current,
                      target: item.target,
                    })}
                  </Text>
                </Card.Content>
              </Card>
            );
          }}
        />
      </SafeAreaView>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  safe: { flex: 1 },
  list: {
    padding: Spacing.four,
    gap: Spacing.three,
    paddingBottom: Spacing.six,
  },
  title: { fontWeight: "700", marginBottom: Spacing.two },
  card: { borderRadius: 20 },
  rowBetween: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
  },
  progress: { height: 8, borderRadius: 8, marginTop: Spacing.two },
});
