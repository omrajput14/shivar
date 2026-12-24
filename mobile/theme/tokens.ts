import { useColorScheme, ViewStyle } from 'react-native';
import { Lang } from '../lib/types';

export interface ThemeColors {
  bg: string;
  surface: string;
  surfaceSubtle: string;
  surfaceTint: string;
  border: string;
  text: string;
  textMuted: string;
  /** High-contrast Obsidian editorial surface (hero cards, floating dock, camera stage) */
  obsidian: string;
  obsidianSoft: string;
  obsidianBorder: string;
  obsidianText: string;
  obsidianMuted: string;
  /** Primary brand accent — Deccan Terracotta */
  accent: string;
  accentDark: string;
  onAccent: string;
  accentTint: string;
  /** Positive / healthy / spray-safe — Field Teal-Emerald */
  positive: string;
  positiveBg: string;
  positiveSoft: string;
  /** Water / rain — Monsoon Blue */
  info: string;
  infoBg: string;
  infoSoft: string;
  /** Warning / caution — Marigold Amber */
  gold: string;
  goldBright: string;
  goldBg: string;
  warn: string;
  warnBg: string;
  /** Critical / negative */
  neg: string;
  negBg: string;
  scrim: string;
  /** Legacy hero aliases kept populated for shared components */
  heroBg: string;
  heroSurface: string;
  heroBorder: string;
  heroText: string;
  heroTextMuted: string;
  heroWarnBg: string;
  heroWarnTextMuted: string;
  isDark: boolean;
}

export const LIGHT_COLORS: ThemeColors = {
  bg: '#F7F4EC',
  surface: '#FFFFFF',
  surfaceSubtle: '#EFECE1',
  surfaceTint: '#E8F5EC',
  border: '#E2DFD3',
  text: '#101B14',
  textMuted: '#58675D',
  obsidian: '#0F2318',
  obsidianSoft: '#173324',
  obsidianBorder: 'rgba(255, 255, 255, 0.12)',
  obsidianText: '#F7F4EC',
  obsidianMuted: '#A1B8AA',
  accent: '#15803D',
  accentDark: '#166534',
  onAccent: '#FFFFFF',
  accentTint: '#E8F5EC',
  positive: '#15803D',
  positiveBg: '#DCFCE7',
  positiveSoft: '#F0FDF4',
  info: '#0369A1',
  infoBg: '#E0F2FE',
  infoSoft: '#F0F9FF',
  gold: '#B45309',
  goldBright: '#F59E0B',
  goldBg: '#FEF3C7',
  warn: '#B45309',
  warnBg: '#FEF3C7',
  neg: '#DC2626',
  negBg: '#FEE2E2',
  scrim: 'rgba(16, 27, 20, 0.56)',
  heroBg: '#0F2318',
  heroSurface: 'rgba(255, 255, 255, 0.10)',
  heroBorder: 'rgba(255, 255, 255, 0.16)',
  heroText: '#F7F4EC',
  heroTextMuted: '#A1B8AA',
  heroWarnBg: '#92400E',
  heroWarnTextMuted: '#FDE68A',
  isDark: false,
};

export const DARK_COLORS: ThemeColors = {
  bg: '#0A140E',
  surface: '#122018',
  surfaceSubtle: '#1A2D22',
  surfaceTint: 'rgba(34, 197, 94, 0.14)',
  border: '#22382B',
  text: '#F3F6F4',
  textMuted: '#9AB0A2',
  obsidian: '#16291E',
  obsidianSoft: '#1E382A',
  obsidianBorder: 'rgba(255, 255, 255, 0.10)',
  obsidianText: '#F7F4EC',
  obsidianMuted: '#A1B8AA',
  accent: '#16A34A',
  accentDark: '#15803D',
  onAccent: '#FFFFFF',
  accentTint: 'rgba(22, 163, 74, 0.16)',
  positive: '#34D399',
  positiveBg: 'rgba(52, 211, 153, 0.16)',
  positiveSoft: 'rgba(52, 211, 153, 0.10)',
  info: '#38BDF8',
  infoBg: 'rgba(56, 189, 248, 0.16)',
  infoSoft: 'rgba(56, 189, 248, 0.10)',
  gold: '#FBBF24',
  goldBright: '#FBBF24',
  goldBg: 'rgba(251, 191, 36, 0.16)',
  warn: '#FBBF24',
  warnBg: 'rgba(251, 191, 36, 0.16)',
  neg: '#F87171',
  negBg: 'rgba(248, 113, 113, 0.16)',
  scrim: 'rgba(0, 0, 0, 0.72)',
  heroBg: '#16291E',
  heroSurface: 'rgba(255, 255, 255, 0.08)',
  heroBorder: 'rgba(255, 255, 255, 0.14)',
  heroText: '#F7F4EC',
  heroTextMuted: '#A1B8AA',
  heroWarnBg: '#78350F',
  heroWarnTextMuted: '#FDE68A',
  isDark: true,
};

/** Locked shape scale — pair with borderCurve: 'continuous' */
export const radius = {
  hero: 24,
  xl: 20,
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

/** Bottom inset clearance so scrollable screens glide cleanly under the FloatingDock */
export const DOCK_CLEARANCE = 112;

export const hitSlop = { top: 10, bottom: 10, left: 10, right: 10 } as const;

export const tabularNums = {
  fontVariant: ['tabular-nums'] as ('tabular-nums')[],
};

export const numFont = {
  medium: 'Lexend_500Medium',
  semibold: 'Lexend_600SemiBold',
  bold: 'Lexend_700Bold',
  extrabold: 'Lexend_800ExtraBold',
} as const;

export type FontWeightKey = 'regular' | 'medium' | 'semibold' | 'bold' | 'extrabold';

export function fontFor(lang: Lang, weight: FontWeightKey = 'regular'): string {
  if (lang === 'mr' || lang === 'hi') {
    switch (weight) {
      case 'extrabold':
      case 'bold':
        return 'NotoSansDevanagari_700Bold';
      case 'semibold':
        return 'NotoSansDevanagari_600SemiBold';
      case 'medium':
        return 'NotoSansDevanagari_500Medium';
      default:
        return 'NotoSansDevanagari_400Regular';
    }
  }
  switch (weight) {
    case 'extrabold':
      return 'Lexend_800ExtraBold';
    case 'bold':
      return 'Lexend_700Bold';
    case 'semibold':
      return 'Lexend_600SemiBold';
    case 'medium':
      return 'Lexend_500Medium';
    default:
      return 'Lexend_400Regular';
  }
}

export function cardShadow(isDark: boolean): ViewStyle {
  return {
    boxShadow: isDark
      ? '0 8px 24px rgba(0, 0, 0, 0.36)'
      : '0 6px 18px rgba(16, 27, 20, 0.06)',
  };
}

export function useTheme(): ThemeColors {
  const scheme = useColorScheme();
  return scheme === 'dark' ? DARK_COLORS : LIGHT_COLORS;
}
