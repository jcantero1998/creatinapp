/**
 * Notification categories — interactive actions attached to a notification.
 *
 * The "creatina-dose" category contains the "Ya me la tomé" button so the
 * user can confirm the dose without opening the app. The action identifier
 * is what we listen for in the foreground/background response handler.
 */
import * as Notifications from 'expo-notifications';

import i18n from '@/i18n';

export const CATEGORY = {
  dose: 'creatina-dose',
} as const;

export const ACTION = {
  tookDose: 'creatina-took',
} as const;

export async function ensureCategories(): Promise<void> {
  await Notifications.setNotificationCategoryAsync(CATEGORY.dose, [
    {
      identifier: ACTION.tookDose,
      buttonTitle: i18n.t('notifications.categories.doseAction'),
      options: {
        // Bring the app to the foreground (and run the response handler).
        opensAppToForeground: true,
      },
    },
  ]);
}
