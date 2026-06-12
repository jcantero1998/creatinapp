/**
 * Tabs layout.
 *
 * Renders the bottom tab bar. Before mounting the tabs we check whether the
 * user has completed the onboarding flow; if not, we redirect to it. This
 * lives here (instead of in the root layout) so any deep link into a tab
 * also goes through the onboarding gate.
 */
import { MaterialCommunityIcons } from "@expo/vector-icons";
import { Redirect, Tabs } from "expo-router";
import { useTranslation } from "react-i18next";
import { useTheme } from "react-native-paper";

import { usePoliceEscalation } from "@/features/home/use-police-escalation";
import { useSettingsStore } from "@/state/settings-store";

export default function TabsLayout() {
  const { t } = useTranslation();
  const theme = useTheme();
  const onboardingCompleted = useSettingsStore((s) => s.onboardingCompleted);
  usePoliceEscalation();

  if (!onboardingCompleted) {
    return <Redirect href="/onboarding" />;
  }

  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        tabBarActiveTintColor: theme.colors.primary,
        tabBarInactiveTintColor: theme.colors.onSurfaceVariant,
        tabBarStyle: {
          backgroundColor: theme.colors.surface,
          borderTopColor: theme.colors.outlineVariant,
          // Make room for the icon + label so descenders (g, j) in
          // Spanish labels like "Logros" / "Ajustes" aren't clipped on
          // web, where the default tab height is smaller than native.
          height: 64,
          paddingTop: 6,
          paddingBottom: 8,
        },
        // Spanish labels like "Estadísticas" overflow the default tab
        // item width on narrow viewports (e.g. the web preview).
        // Shrink the font and drop horizontal padding so the label fits.
        tabBarLabelStyle: {
          fontSize: 10,
          fontWeight: "600",
          letterSpacing: -0.2,
        },
        tabBarItemStyle: {
          paddingHorizontal: 0,
        },
        tabBarAllowFontScaling: false,
      }}
    >
      <Tabs.Screen
        name="index"
        options={{
          title: t("tabs.home"),
          tabBarIcon: ({ color, size }) => (
            <MaterialCommunityIcons name="dumbbell" color={color} size={size} />
          ),
        }}
      />
      <Tabs.Screen
        name="stats"
        options={{
          title: t("tabs.stats"),
          tabBarIcon: ({ color, size }) => (
            <MaterialCommunityIcons
              name="chart-bar"
              color={color}
              size={size}
            />
          ),
        }}
      />
      <Tabs.Screen
        name="achievements"
        options={{
          title: t("tabs.achievements"),
          tabBarIcon: ({ color, size }) => (
            <MaterialCommunityIcons name="trophy" color={color} size={size} />
          ),
        }}
      />
      <Tabs.Screen
        name="pet"
        options={{
          title: t("tabs.pet"),
          tabBarIcon: ({ color, size }) => (
            <MaterialCommunityIcons
              name="emoticon-happy"
              color={color}
              size={size}
            />
          ),
        }}
      />
      <Tabs.Screen
        name="settings"
        options={{
          title: t("tabs.settings"),
          tabBarIcon: ({ color, size }) => (
            <MaterialCommunityIcons name="cog" color={color} size={size} />
          ),
        }}
      />
    </Tabs>
  );
}
