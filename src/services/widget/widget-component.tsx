/**
 * CreatinApp home-screen widget.
 *
 * Rendered natively by `react-native-android-widget` (Glance under the
 * hood). Keep this component dumb — it just lays out the props.
 *
 * Click actions:
 *  - `TAKE_DOSE`: confirm today's dose from the widget itself.
 *  - `OPEN_APP`: open the app on the Home tab.
 */
import { FlexWidget, TextWidget } from "react-native-android-widget";

export const WIDGET_ACTION = {
  takeDose: "TAKE_DOSE",
  openApp: "OPEN_APP",
} as const;

export interface WidgetData {
  /** Current consecutive streak in days. */
  streak: number;
  /** "HH:mm" of the next scheduled dose. */
  nextDoseTime: string | null;
  /** Whether today's dose has already been confirmed. */
  takenToday: boolean;
  /** Localized strings (resolved by the caller; widget doesn't load i18n). */
  labels: {
    streak: string;
    nextAt: string;
    tookIt: string;
    alreadyTaken: string;
  };
}

const COLORS = {
  bg: "#1A1410",
  card: "#241D17",
  accent: "#FF6B35",
  accentSoft: "#3D2618",
  text: "#F5E9DF",
  textMuted: "#B4A496",
  success: "#06A77D",
} as const;

export function CreatinaWidget({
  streak,
  nextDoseTime,
  takenToday,
  labels,
}: WidgetData) {
  return (
    <FlexWidget
      clickAction={WIDGET_ACTION.openApp}
      style={{
        flex: 1,
        width: "match_parent",
        height: "match_parent",
        backgroundColor: COLORS.bg,
        borderRadius: 16,
        padding: 12,
        flexDirection: "column",
        justifyContent: "space-between",
      }}
    >
      <FlexWidget style={{ flexDirection: "row", alignItems: "center" }}>
        <TextWidget
          text={String(streak)}
          style={{ fontSize: 32, fontWeight: "700", color: COLORS.accent }}
        />
        <TextWidget
          text={`  ${labels.streak}`}
          style={{ fontSize: 13, color: COLORS.textMuted }}
        />
      </FlexWidget>

      {nextDoseTime && !takenToday ? (
        <TextWidget
          text={labels.nextAt.replace("{{time}}", nextDoseTime)}
          style={{ fontSize: 12, color: COLORS.textMuted }}
        />
      ) : null}

      <FlexWidget
        clickAction={
          takenToday ? WIDGET_ACTION.openApp : WIDGET_ACTION.takeDose
        }
        style={{
          backgroundColor: takenToday ? COLORS.accentSoft : COLORS.accent,
          borderRadius: 12,
          paddingVertical: 10,
          paddingHorizontal: 12,
          alignItems: "center",
          justifyContent: "center",
        }}
      >
        <TextWidget
          text={takenToday ? labels.alreadyTaken : labels.tookIt}
          style={{
            fontSize: 14,
            fontWeight: "600",
            color: takenToday ? COLORS.success : "#FFFFFF",
          }}
        />
      </FlexWidget>
    </FlexWidget>
  );
}
