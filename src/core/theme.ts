/**
 * CreatinApp brand theme.
 *
 * Builds Material Design 3 themes for `react-native-paper` and exposes the
 * raw brand palette so non-Paper components (widget, charts, custom screens)
 * can stay consistent.
 *
 * Palette: Material 3 "Azure Blue" (seed `#0061A4`). Generated via the
 * Material Theme Builder so every Paper component renders with consistent
 * tonal stops out of the box. Roundness kept at 3 for the same compact
 * feel as the previous orange theme.
 */
import { MD3DarkTheme, MD3LightTheme, type MD3Theme } from 'react-native-paper';

/** Raw brand palette — single source of truth. */
export const BrandColors = {
  /** Azure primary — the main brand colour and call-to-action background. */
  azure: '#0061A4',
  /** Slightly darker azure for pressed/active states. */
  azureDark: '#00497D',
  /** Light azure used as primary on dark mode. */
  azureLight: '#9DCAFF',
  /** Water blue accent — secondary surfaces. */
  water: '#3D7AB0',
  /** Achievement gold — XP, levels, trophies, progress bars. */
  gold: '#FFD23F',
  /** Success / streak alive. */
  success: '#06A77D',
  /** Warning / streak about to break. */
  warning: '#FFAA00',
  /** Error / streak broken / police escalation. */
  danger: '#BA1A1A',
  /** Near-white background, light mode. */
  cream: '#FDFCFF',
  /** Deep neutral background, dark mode. */
  espresso: '#1A1C1E',
} as const;

export type BrandColorName = keyof typeof BrandColors;

export const lightTheme: MD3Theme = {
  ...MD3LightTheme,
  roundness: 3,
  colors: {
    ...MD3LightTheme.colors,
    primary: BrandColors.azure,
    onPrimary: '#FFFFFF',
    primaryContainer: '#D1E4FF',
    onPrimaryContainer: '#001D36',
    secondary: '#535F70',
    onSecondary: '#FFFFFF',
    secondaryContainer: '#D7E3F8',
    onSecondaryContainer: '#101C2B',
    tertiary: '#6B5778',
    onTertiary: '#FFFFFF',
    tertiaryContainer: '#F2DAFF',
    onTertiaryContainer: '#251431',
    error: BrandColors.danger,
    onError: '#FFFFFF',
    errorContainer: '#FFDAD6',
    onErrorContainer: '#410002',
    background: BrandColors.cream,
    onBackground: '#1A1C1E',
    surface: BrandColors.cream,
    onSurface: '#1A1C1E',
    surfaceVariant: '#DFE2EB',
    onSurfaceVariant: '#43474E',
    outline: '#73777F',
    outlineVariant: '#C3C7CF',
    inverseSurface: '#2F3033',
    inverseOnSurface: '#F1F0F4',
    inversePrimary: BrandColors.azureLight,
  },
};

export const darkTheme: MD3Theme = {
  ...MD3DarkTheme,
  roundness: 3,
  colors: {
    ...MD3DarkTheme.colors,
    primary: BrandColors.azureLight,
    onPrimary: '#003258',
    primaryContainer: BrandColors.azureDark,
    onPrimaryContainer: '#D1E4FF',
    secondary: '#BBC7DB',
    onSecondary: '#253140',
    secondaryContainer: '#3B4858',
    onSecondaryContainer: '#D7E3F8',
    tertiary: '#D7BEE4',
    onTertiary: '#3B2948',
    tertiaryContainer: '#523F5F',
    onTertiaryContainer: '#F2DAFF',
    error: '#FFB4AB',
    onError: '#690005',
    errorContainer: '#93000A',
    onErrorContainer: '#FFDAD6',
    background: BrandColors.espresso,
    onBackground: '#E3E2E6',
    surface: BrandColors.espresso,
    onSurface: '#E3E2E6',
    surfaceVariant: '#43474E',
    onSurfaceVariant: '#C3C7CF',
    outline: '#8D9199',
    outlineVariant: '#43474E',
    inverseSurface: '#E3E2E6',
    inverseOnSurface: '#2F3033',
    inversePrimary: BrandColors.azure,
  },
};

/** Spacing scale — keeps the template's design tokens for compatibility. */
export const Spacing = {
  half: 2,
  one: 4,
  two: 8,
  three: 16,
  four: 24,
  five: 32,
  six: 64,
} as const;
