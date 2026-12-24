import { useColorScheme } from 'react-native';

export interface ThemeColors {
  bg: string;
  surface: string;
  surfaceSubtle: string;
  border: string;
  text: string;
  textMuted: string;
  /** Single locked accent across the entire app */
  accent: string;
  onAccent: string;
  accentTint: string;
  /** Functional status tokens only */
  warn: string;
  warnBg: string;
  neg: string;
  negBg: string;
  /** CVD-safe sequential cartography ramp (Blue -> Gold, never red-green) */
  mapLow: string;
  mapLowText: string;
  mapMid: string;
  mapMidText: string;
  mapHigh: string;
  mapHighText: string;
  mapGrid: string;
  mapRing: string;
  mapBorder: string;
  scrim: string;
  isDark: boolean;
}

export const LIGHT_COLORS: ThemeColors = {
  bg: '#F7F5F0',
  surface: '#FFFFFF',
  surfaceSubtle: '#EFECE5',
  border: '#E2DDD3',
  text: '#1A1916',
  textMuted: '#5E5A52',
  accent: '#156A4E',
  onAccent: '#FFFFFF',
  accentTint: 'rgba(21, 106, 78, 0.11)',
  warn: '#B45309',
  warnBg: 'rgba(180, 83, 9, 0.11)',
  neg: '#B91C1C',
  negBg: 'rgba(185, 28, 28, 0.10)',
  mapLow: '#6BAED6',
  mapLowText: '#0B253A',
  mapMid: '#2171B5',
  mapMidText: '#FFFFFF',
  mapHigh: '#084594',
  mapHighText: '#FFFFFF',
  mapGrid: '#E6E1D7',
  mapRing: '#8A8377',
  mapBorder: '#CFC8BA',
  scrim: 'rgba(18, 17, 15, 0.48)',
  isDark: false,
};

export const DARK_COLORS: ThemeColors = {
  bg: '#12110F',
  surface: '#1C1B18',
  surfaceSubtle: '#262420',
  border: '#33302B',
  text: '#F4F1EA',
  textMuted: '#A8A298',
  accent: '#4CD4A4',
  onAccent: '#0A241B',
  accentTint: 'rgba(76, 212, 164, 0.14)',
  warn: '#FBBF24',
  warnBg: 'rgba(251, 191, 36, 0.14)',
  neg: '#F87171',
  negBg: 'rgba(248, 113, 113, 0.14)',
  mapLow: '#38BDF8',
  mapLowText: '#082F49',
  mapMid: '#60A5FA',
  mapMidText: '#0C1F3D',
  mapHigh: '#FDE047',
  mapHighText: '#1A1916',
  mapGrid: '#24221E',
  mapRing: '#6E685F',
  mapBorder: '#3C3831',
  scrim: 'rgba(0, 0, 0, 0.65)',
  isDark: true,
};

/** Locked shape scale — pair with borderCurve: 'continuous' */
export const radius = {
  card: 16,
  input: 12,
  pill: 9999,
  tag: 8,
} as const;

export const space = {
  xs: 4,
  sm: 8,
  md: 12,
  lg: 16,
  xl: 20,
  xxl: 24,
} as const;

export const tabularNums = {
  fontVariant: ['tabular-nums'] as ('tabular-nums')[],
};

export function useTheme(): ThemeColors {
  const scheme = useColorScheme();
  return scheme === 'dark' ? DARK_COLORS : LIGHT_COLORS;
}
