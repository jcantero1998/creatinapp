/**
 * "Creatina Police" — escalation schedule for missed doses.
 *
 * When the daily reminder fires and the user doesn't confirm, we queue
 * progressively more dramatic follow-ups. The schedule is data; the
 * service layer is what actually programmes the notifications.
 */

/** One escalation step. */
export interface PoliceStage {
  /** 1-based stage index. */
  index: 1 | 2 | 3 | 4;
  /** Minutes after the original reminder when this stage fires. */
  delayMinutes: number;
  /** i18n keys for title and body of this stage. */
  i18n: {
    title: `notifications.police.stage${1 | 2 | 3 | 4}.title`;
    body: `notifications.police.stage${1 | 2 | 3 | 4}.body`;
  };
}

/**
 * Schedule of follow-ups. The body for stage 2 receives `minutes` via
 * interpolation, computed as `delayMinutes`.
 */
export const POLICE_SCHEDULE: ReadonlyArray<PoliceStage> = [
  {
    index: 1,
    delayMinutes: 30,
    i18n: {
      title: 'notifications.police.stage1.title',
      body: 'notifications.police.stage1.body',
    },
  },
  {
    index: 2,
    delayMinutes: 60,
    i18n: {
      title: 'notifications.police.stage2.title',
      body: 'notifications.police.stage2.body',
    },
  },
  {
    index: 3,
    delayMinutes: 120,
    i18n: {
      title: 'notifications.police.stage3.title',
      body: 'notifications.police.stage3.body',
    },
  },
  {
    index: 4,
    delayMinutes: 240,
    i18n: {
      title: 'notifications.police.stage4.title',
      body: 'notifications.police.stage4.body',
    },
  },
] as const;
