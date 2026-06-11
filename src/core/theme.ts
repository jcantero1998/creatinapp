/**
 * CreatinApp brand theme.
 *
 * Builds Material Design 3 themes for `react-native-paper` and exposes the
 * raw brand palette so non-Paper components (widget, charts, custom screens)
 * can stay consistent.
 */
import { MD3DarkTheme, MD3LightTheme, type MD3Theme } from 'react-native-paper';

/** Raw brand palette — single source of truth. */
export const BrandColors = {
  /** Creatine orange — primary action color. */
  creatine: '#FF6B35',
  /** Slightly darker orange for pressed/active states. */
  creatineDark: '#E25420',
  /** Water blue — used for the water reminder accents. */
  water: '#2E86AB',
  /** Achievement gold — XP, levels, trophies. */
  gold: '#FFD23F',
  /** Success / streak alive. */
  success: '#06A77D',
  /** Warning / streak about to break. */
  warning: '#FFAA00',
  /** Error / streak broken / police escalation. */
  danger: '#E63946',
  /** Cream/off-white background, light mode. */
  cream: '#FFFBF7',
  /** Warm dark background, dark mode. */
  espresso: '#1A1410',
} as const;

export type BrandColorName = keyof typeof BrandColors;

export const lightTheme: MD3Theme = {
  ...MD3LightTheme,
  roundness: 3,
  colors: {
    ...MD3LightTheme.colors,
    primary: BrandColors.creatine,
    onPrimary: '#FFFFFF',
    primaryContainer: '#FFE0D2',
    onPrimaryContainer: '#3A1900',
    secondary: BrandColors.water,
    onSecondary: '#FFFFFF',
    secondaryContainer: '#D5ECF8',
    onSecondaryContainer: '#001E2C',
    tertiary: BrandColors.gold,
    onTertiary: '#3A2F00',
    tertiaryContainer: '#FFF1B8',
    onTertiaryContainer: '#241A00',
    error: BrandColors.danger,
    onError: '#FFFFFF',
    background: BrandColors.cream,
    onBackground: '#1F1410',
    surface: '#FFFFFF',
    onSurface: '#1F1410',
    surfaceVariant: '#F5EAE2',
    onSurfaceVariant: '#5A4A3E',
    outline: '#8C7A6E',
    outlineVariant: '#DDCEC4',
  },
};

export const darkTheme: MD3Theme = {
  ...MD3DarkTheme,
  roundness: 3,
  colors: {
    ...MD3DarkTheme.colors,
    primary: '#FF9468',
    onPrimary: '#5A2400',
    primaryContainer: '#7E3713',
    onPrimaryContainer: '#FFE0D2',
    secondary: '#9DCFEA',
    onSecondary: '#003448',
    secondaryContainer: '#1F4D64',
    onSecondaryContainer: '#D5ECF8',
    tertiary: '#FFE07A',
    onTertiary: '#3D2F00',
    tertiaryContainer: '#594600',
    onTertiaryContainer: '#FFF1B8',
    error: '#FFB4AB',
    onError: '#690005',
    background: BrandColors.espresso,
    onBackground: '#F5E9DF',
    surface: '#241D17',
    onSurface: '#F5E9DF',
    surfaceVariant: '#4E423A',
    onSurfaceVariant: '#D5C3B5',
    outline: '#9E8B7E',
    outlineVariant: '#4E423A',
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
