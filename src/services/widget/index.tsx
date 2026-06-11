/**
 * Widget service — refresh + click handler registration.
 *
 * `react-native-android-widget` runs the widget tree in a background
 * JS context so any code path triggered by the widget MUST be self-
 * contained (no React state, no router).
 *
 * On iOS/web this module is a no-op: it exposes the same surface so
 * cross-platform code can import without conditionals.
 */
import { Platform } from 'react-native';

import { listRecentLogs } from '@/data/repositories/dose-logs';
import { findDailyReminder } from '@/data/repositories/reminders';
import { currentStreak, takenToday as takenTodayFn } from '@/domain/streak';
import i18n from '@/i18n';

import { CreatinaWidget, WIDGET_ACTION, type WidgetData } from './widget-component';

const WIDGET_NAME = 'CreatinaWidget';

async function buildWidgetData(): Promise<WidgetData> {
  const [logs, reminder] = await Promise.all([
    listRecentLogs(45),
    findDailyReminder(),
  ]);
  return {
    streak: currentStreak(logs),
    nextDoseTime: reminder?.enabled ? reminder.timeLocal : null,
    takenToday: takenTodayFn(logs),
    labels: {
      streak: i18n.t('widget.streak'),
      nextAt: i18n.t('widget.nextAt', { time: '{{time}}' }),
      tookIt: i18n.t('widget.tookIt'),
      alreadyTaken: i18n.t('widget.alreadyTaken'),
    },
  };
}

/**
 * Trigger a re-render of the widget. Safe to call frequently; the library
 * debounces.
 */
export async function refreshWidget(): Promise<void> {
  if (Platform.OS !== 'android') return;
  try {
    const { requestWidgetUpdate } = await import('react-native-android-widget');
    const data = await buildWidgetData();
    await requestWidgetUpdate({
      widgetName: WIDGET_NAME,
      renderWidget: () => <CreatinaWidget {...data} />,
    });
  } catch {
    // Widget may not be enabled or the lib not linked — best effort.
  }
}

/**
 * Register the widget task handler. Must be called from the entry
 * (`expo-router/entry`'s root layout in `useEffect`). The handler is
 * invoked by the OS when the widget needs to render or the user taps
 * an action.
 */
export async function registerWidgetHandler(): Promise<void> {
  if (Platform.OS !== 'android') return;
  try {
    const lib = await import('react-native-android-widget');
    lib.registerWidgetTaskHandler(async (props) => {
      // 1. User pressed the "Ya me la tomé" button on the widget.
      if (props.widgetAction === 'WIDGET_CLICK' && props.clickAction === WIDGET_ACTION.takeDose) {
        // Lazy import to avoid pulling React tree into the widget bundle.
        const { takeDose } = await import('@/features/home/take-dose');
        await takeDose({ source: 'widget' });
      }
      // 2. Always re-render with fresh state.
      const data = await buildWidgetData();
      props.renderWidget(<CreatinaWidget {...data} />);
    });
  } catch {
    // Widget lib not linked in this build (e.g. before prebuild) — ignore.
  }
}
