/**
 * Settings tab — manage reminder time, toggles, goal target and data.
 */
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useCallback, useState } from "react";
import { useTranslation } from "react-i18next";
import { ScrollView, StyleSheet, View } from "react-native";
import {
    Button,
    Card,
    Dialog,
    List,
    Portal,
    SegmentedButtons,
    Switch,
    Text,
    TextInput,
    useTheme,
} from "react-native-paper";
import { SafeAreaView } from "react-native-safe-area-context";

import { QK } from "@/core/query-client";
import { Spacing } from "@/core/theme";
import { deleteAllLogs } from "@/data/repositories/dose-logs";
import { updateGoalTarget } from "@/data/repositories/profile";
import { upsertDailyReminder } from "@/data/repositories/reminders";
import {
    cancelPoliceFollowups,
    scheduleDailyReminder,
} from "@/services/notifications";
import { useSettingsStore } from "@/state/settings-store";

export default function SettingsScreen() {
  const { t } = useTranslation();
  const theme = useTheme();
  const qc = useQueryClient();
  const settings = useSettingsStore();

  const [timeDraft, setTimeDraft] = useState(settings.reminderTime);
  const [editingTime, setEditingTime] = useState(false);
  const [goalDraft, setGoalDraft] = useState(String(settings.goalTargetDays));
  const [editingGoal, setEditingGoal] = useState(false);
  const [confirmClear, setConfirmClear] = useState(false);

  const applyReminder = useCallback(
    async (time: string) => {
      settings.setReminderTime(time);
      await upsertDailyReminder({
        timeLocal: time,
        enabled: settings.reminderEnabled,
      });
      if (settings.reminderEnabled) {
        await scheduleDailyReminder(time);
      }
    },
    [settings],
  );

  // Parse, clamp and persist the goal in both the Zustand store and the
  // SQLite profile so the Home and Stats screens reflect it immediately.
  const applyGoal = useCallback(
    async (raw: string) => {
      const parsed = Number.parseInt(raw, 10);
      if (!Number.isFinite(parsed) || parsed < 1) return false;
      const days = Math.min(parsed, 3650); // 10 years upper bound, sanity only.
      settings.setGoalTargetDays(days);
      await updateGoalTarget(days);
      await qc.invalidateQueries({ queryKey: QK.profile });
      return true;
    },
    [qc, settings],
  );

  const clearMutation = useMutation({
    mutationFn: async () => {
      await deleteAllLogs();
      await cancelPoliceFollowups();
    },
    onSuccess: async () => {
      await Promise.all([
        qc.invalidateQueries({ queryKey: QK.allLogs }),
        qc.invalidateQueries({ queryKey: QK.profile }),
        qc.invalidateQueries({ queryKey: QK.achievements }),
      ]);
    },
  });

  return (
    <View style={[styles.root, { backgroundColor: theme.colors.background }]}>
      <SafeAreaView style={styles.safe} edges={["top"]}>
        <ScrollView
          contentContainerStyle={styles.scroll}
          showsVerticalScrollIndicator={false}
        >
          <Text variant="headlineMedium" style={styles.title}>
            {t("settings.title")}
          </Text>

          {/* Reminder section */}
          <Card mode="contained" style={styles.card}>
            <Card.Title title={t("settings.reminder.section")} />
            <List.Item
              title={t("settings.reminder.enabled")}
              right={() => (
                <Switch
                  value={settings.reminderEnabled}
                  onValueChange={(v) => settings.setReminderEnabled(v)}
                />
              )}
            />
            <List.Item
              title={t("settings.reminder.time")}
              description={settings.reminderTime}
              onPress={() => {
                setTimeDraft(settings.reminderTime);
                setEditingTime(true);
              }}
            />
          </Card>

          {/* Appearance */}
          <Card mode="contained" style={styles.card}>
            <Card.Title title={t("settings.appearance.section")} />
            <Card.Content>
              <SegmentedButtons
                value={settings.themePreference}
                onValueChange={(v) =>
                  settings.setThemePreference(
                    v as typeof settings.themePreference,
                  )
                }
                buttons={[
                  {
                    value: "system",
                    label: t("settings.appearance.system"),
                    icon: "cellphone",
                  },
                  {
                    value: "light",
                    label: t("settings.appearance.light"),
                    icon: "white-balance-sunny",
                  },
                  {
                    value: "dark",
                    label: t("settings.appearance.dark"),
                    icon: "weather-night",
                  },
                ]}
              />
            </Card.Content>
          </Card>

          {/* Creatina Police */}
          <Card mode="contained" style={styles.card}>
            <Card.Title title={t("settings.police.section")} />
            <List.Item
              title={t("settings.police.enabled")}
              description={t("settings.police.description")}
              right={() => (
                <Switch
                  value={settings.policeEnabled}
                  onValueChange={(v) => settings.setPoliceEnabled(v)}
                />
              )}
            />
          </Card>

          {/* Goal */}
          <Card mode="contained" style={styles.card}>
            <Card.Title title={t("settings.goal.section")} />
            <List.Item
              title={t("settings.goal.target")}
              description={String(settings.goalTargetDays)}
              onPress={() => {
                setGoalDraft(String(settings.goalTargetDays));
                setEditingGoal(true);
              }}
            />
          </Card>

          {/* Data */}
          <Card mode="contained" style={styles.card}>
            <Card.Title title={t("settings.data.section")} />
            <List.Item
              title={t("settings.data.clear")}
              onPress={() => setConfirmClear(true)}
            />
          </Card>

          <Text
            variant="labelSmall"
            style={{
              color: theme.colors.onSurfaceVariant,
              textAlign: "center",
              marginTop: Spacing.three,
            }}
          >
            {t("settings.about.credits")}
          </Text>
        </ScrollView>
      </SafeAreaView>

      <Portal>
        <Dialog visible={editingTime} onDismiss={() => setEditingTime(false)}>
          <Dialog.Title>{t("settings.reminder.time")}</Dialog.Title>
          <Dialog.Content>
            <TextInput
              mode="outlined"
              value={timeDraft}
              onChangeText={setTimeDraft}
              placeholder="HH:mm"
              keyboardType="numbers-and-punctuation"
              autoCapitalize="none"
              maxLength={5}
            />
          </Dialog.Content>
          <Dialog.Actions>
            <Button onPress={() => setEditingTime(false)}>
              {t("common.cancel")}
            </Button>
            <Button
              mode="contained"
              onPress={async () => {
                await applyReminder(timeDraft);
                setEditingTime(false);
              }}
            >
              {t("common.save")}
            </Button>
          </Dialog.Actions>
        </Dialog>

        <Dialog visible={editingGoal} onDismiss={() => setEditingGoal(false)}>
          <Dialog.Title>{t("settings.goal.target")}</Dialog.Title>
          <Dialog.Content>
            <TextInput
              mode="outlined"
              value={goalDraft}
              onChangeText={(v) => setGoalDraft(v.replace(/[^0-9]/g, ""))}
              keyboardType="number-pad"
              autoCapitalize="none"
              maxLength={4}
            />
          </Dialog.Content>
          <Dialog.Actions>
            <Button onPress={() => setEditingGoal(false)}>
              {t("common.cancel")}
            </Button>
            <Button
              mode="contained"
              onPress={async () => {
                const ok = await applyGoal(goalDraft);
                if (ok) setEditingGoal(false);
              }}
            >
              {t("common.save")}
            </Button>
          </Dialog.Actions>
        </Dialog>

        <Dialog visible={confirmClear} onDismiss={() => setConfirmClear(false)}>
          <Dialog.Title>{t("settings.data.clear")}</Dialog.Title>
          <Dialog.Content>
            <Text variant="bodyMedium">{t("settings.data.clearConfirm")}</Text>
          </Dialog.Content>
          <Dialog.Actions>
            <Button onPress={() => setConfirmClear(false)}>
              {t("common.cancel")}
            </Button>
            <Button
              mode="contained"
              buttonColor={theme.colors.error}
              onPress={() => {
                clearMutation.mutate();
                setConfirmClear(false);
              }}
            >
              {t("common.delete")}
            </Button>
          </Dialog.Actions>
        </Dialog>
      </Portal>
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
});
