/**
 * Persistent UI/settings state.
 *
 * This store holds the lightweight settings the app needs to read
 * synchronously on every render (reminder time, water toggle, police
 * toggle, language, etc.). The heavy data (dose logs, achievements) lives
 * in the SQLite layer.
 */
import AsyncStorage from '@react-native-async-storage/async-storage';
import { create } from 'zustand';
import { createJSONStorage, persist } from 'zustand/middleware';

import type { SupportedLang } from '@/i18n';

interface SettingsState {
  /** App language (es / en). */
  language: SupportedLang;
  /** "HH:mm" 24-hour local time of the daily reminder. */
  reminderTime: string;
  /** Whether the daily reminder is enabled. */
  reminderEnabled: boolean;
  /** Whether the user wants to be reminded to drink water with creatine. */
  waterReminderEnabled: boolean;
  /** Whether the escalating "Creatina Police" follow-ups are enabled. */
  policeEnabled: boolean;
  /** Target days for the long-term goal (default 365). */
  goalTargetDays: number;
  /** Whether the onboarding flow has been completed. */
  onboardingCompleted: boolean;

  setLanguage: (lang: SupportedLang) => void;
  setReminderTime: (time: string) => void;
  setReminderEnabled: (enabled: boolean) => void;
  setWaterReminderEnabled: (enabled: boolean) => void;
  setPoliceEnabled: (enabled: boolean) => void;
  setGoalTargetDays: (days: number) => void;
  completeOnboarding: () => void;
  reset: () => void;
}

const DEFAULTS = {
  language: 'es' as SupportedLang,
  reminderTime: '09:00',
  reminderEnabled: true,
  waterReminderEnabled: true,
  policeEnabled: true,
  goalTargetDays: 365,
  onboardingCompleted: false,
} as const;

export const useSettingsStore = create<SettingsState>()(
  persist(
    (set) => ({
      ...DEFAULTS,
      setLanguage: (language) => set({ language }),
      setReminderTime: (reminderTime) => set({ reminderTime }),
      setReminderEnabled: (reminderEnabled) => set({ reminderEnabled }),
      setWaterReminderEnabled: (waterReminderEnabled) => set({ waterReminderEnabled }),
      setPoliceEnabled: (policeEnabled) => set({ policeEnabled }),
      setGoalTargetDays: (goalTargetDays) =>
        set({ goalTargetDays: Math.max(1, Math.floor(goalTargetDays)) }),
      completeOnboarding: () => set({ onboardingCompleted: true }),
      reset: () => set({ ...DEFAULTS }),
    }),
    {
      name: 'creatinapp.settings.v1',
      storage: createJSONStorage(() => AsyncStorage),
      version: 1,
    },
  ),
);
