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

// Widget palette aligned with the Material 3 "Azure Blue" theme defined
// in `@/core/theme`. We can't import that file here because Glance compiles
// JSX into native views without the Paper theme provider in scope, but the
// values are kept in sync deliberately.
//
// `accentText` is the readable-on-dark light azure used for numbers / labels.
// `accentBg`   is the solid azure used as button background (white text on top).
const COLORS = {
  bg: "#1A1C1E", // BrandColors.espresso (dark neutral surface)
  card: "#22262A", // surfaceVariant on dark theme
  accentText: "#9DCAFF", // BrandColors.azureLight — for streak number etc.
  accentBg: "#0061A4", // BrandColors.azure — for CTA button background
  accentSoft: "#00497D", // BrandColors.azureDark — pressed / taken state
  text: "#E3E2E6", // onSurface dark
  textMuted: "#C3C7CF", // onSurfaceVariant dark
  success: "#06A77D", // BrandColors.success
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
          style={{ fontSize: 32, fontWeight: "700", color: COLORS.accentText }}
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
          backgroundColor: takenToday ? COLORS.accentSoft : COLORS.accentBg,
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
