/**
 * Persistent UI/settings state.
 *
 * This store holds the lightweight settings the app needs to read
 * synchronously on every render (reminder time, police toggle, language,
 * etc.). The heavy data (dose logs, achievements) lives in the SQLite
 * layer.
 */
import AsyncStorage from "@react-native-async-storage/async-storage";
import { create } from "zustand";
import { createJSONStorage, persist } from "zustand/middleware";

import type { SupportedLang } from "@/i18n";

/**
 * How the app should choose between the light and dark Paper themes.
 *  - "system": follow the OS-level appearance (default).
 *  - "light" / "dark": user override, persisted forever until cleared.
 */
export type ThemePreference = "system" | "light" | "dark";

interface SettingsState {
  /** App language (es / en). */
  language: SupportedLang;
  /** "HH:mm" 24-hour local time of the daily reminder. */
  reminderTime: string;
  /** Whether the daily reminder is enabled. */
  reminderEnabled: boolean;
  /** Whether the escalating "Creatina Police" follow-ups are enabled. */
  policeEnabled: boolean;
  /** Target days for the long-term goal (default 365). */
  goalTargetDays: number;
  /** Whether the onboarding flow has been completed. */
  onboardingCompleted: boolean;
  /** Appearance preference. Defaults to following the OS. */
  themePreference: ThemePreference;

  setLanguage: (lang: SupportedLang) => void;
  setReminderTime: (time: string) => void;
  setReminderEnabled: (enabled: boolean) => void;
  setPoliceEnabled: (enabled: boolean) => void;
  setGoalTargetDays: (days: number) => void;
  setThemePreference: (preference: ThemePreference) => void;
  completeOnboarding: () => void;
  reset: () => void;
}

const DEFAULTS = {
  language: "es" as SupportedLang,
  reminderTime: "09:00",
  reminderEnabled: true,
  policeEnabled: true,
  goalTargetDays: 365,
  onboardingCompleted: false,
  themePreference: "system" as ThemePreference,
} as const;

export const useSettingsStore = create<SettingsState>()(
  persist(
    (set) => ({
      ...DEFAULTS,
      setLanguage: (language) => set({ language }),
      setReminderTime: (reminderTime) => set({ reminderTime }),
      setReminderEnabled: (reminderEnabled) => set({ reminderEnabled }),
      setPoliceEnabled: (policeEnabled) => set({ policeEnabled }),
      setGoalTargetDays: (goalTargetDays) =>
        set({ goalTargetDays: Math.max(1, Math.floor(goalTargetDays)) }),
      setThemePreference: (themePreference) => set({ themePreference }),
      completeOnboarding: () => set({ onboardingCompleted: true }),
      reset: () => set({ ...DEFAULTS }),
    }),
    {
      name: "creatinapp.settings.v1",
      storage: createJSONStorage(() => AsyncStorage),
      version: 1,
    },
  ),
);
