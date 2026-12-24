import React from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import Svg, { Path, Rect } from 'react-native-svg';
import * as Haptics from 'expo-haptics';
import { Ionicons } from '@expo/vector-icons';
import { useSettings } from '../lib/i18n';
import { Lang, LANGS } from '../lib/types';
import { cardShadow, fontFor, hitSlop, radius, useTheme } from '../theme/tokens';

const COMPACT_LANG_LABELS: Record<Lang, string> = {
  mr: 'मराठी',
  hi: 'हिं',
  en: 'EN',
};

/** Geometric Shivar furrow emblem — minimal Terracotta square + crisp white crop lines */
function ShivarMark({ bg }: { bg: string }) {
  return (
    <Svg width={28} height={28} viewBox="0 0 32 32" fill="none">
      <Rect width="32" height="32" rx="9" fill={bg} />
      <Path
        d="M8 22c3.5-3 7.5-4.5 16-4.5"
        stroke="#FFFFFF"
        strokeWidth="2.4"
        strokeLinecap="round"
        opacity="0.6"
      />
      <Path
        d="M8 16.5c3.5-3 7.5-4.5 16-4.5"
        stroke="#FFFFFF"
        strokeWidth="2.4"
        strokeLinecap="round"
      />
      <Path
        d="M11 11c2.5-1.8 5.5-2.6 10-2.6"
        stroke="#FCD34D"
        strokeWidth="2.2"
        strokeLinecap="round"
      />
    </Svg>
  );
}

interface AppHeaderProps {
  title?: string;
  subtitle?: string;
  rightAction?: React.ReactNode;
  children?: React.ReactNode;
}

/**
 * Borderless editorial top bar resting directly on Alabaster Stone background.
 */
export function AppHeader({ title, subtitle, rightAction, children }: AppHeaderProps) {
  const colors = useTheme();
  const insets = useSafeAreaInsets();
  const { lang, setLang, t } = useSettings();

  return (
    <View
      style={[
        styles.header,
        {
          paddingTop: Math.max(insets.top, 10) + 6,
          backgroundColor: colors.bg,
        },
      ]}
    >
      <View style={styles.topRow}>
        <View style={styles.brand}>
          <ShivarMark bg={colors.accent} />
          <View style={[styles.locPill, { backgroundColor: colors.surfaceSubtle }]}>
            <Ionicons name="location-sharp" size={11} color={colors.accent} />
            <Text
              style={[
                styles.locText,
                { fontFamily: fontFor(lang, 'semibold'), color: colors.text },
              ]}
              numberOfLines={1}
            >
              {t.subtitle}
            </Text>
          </View>
        </View>

        <View
          style={[styles.langTrack, { backgroundColor: colors.surfaceSubtle }]}
          accessibilityRole="tablist"
          accessibilityLabel="Language"
        >
          {LANGS.map((code) => {
            const active = code === lang;
            return (
              <Pressable
                key={code}
                hitSlop={hitSlop}
                accessibilityRole="tab"
                accessibilityState={{ selected: active }}
                onPress={() => {
                  if (code !== lang) {
                    Haptics.selectionAsync().catch(() => {});
                    setLang(code);
                  }
                }}
                style={[
                  styles.langBtn,
                  active && [
                    { backgroundColor: colors.surface },
                    cardShadow(colors.isDark),
                  ],
                ]}
              >
                <Text
                  style={[
                    styles.langLabel,
                    {
                      fontFamily: fontFor(code, active ? 'bold' : 'medium'),
                      color: active ? colors.text : colors.textMuted,
                    },
                  ]}
                >
                  {COMPACT_LANG_LABELS[code]}
                </Text>
              </Pressable>
            );
          })}
        </View>
      </View>

      {title || rightAction ? (
        <View style={styles.titleRow}>
          <View style={styles.titleWrap}>
            {title ? (
              <Text
                style={[
                  styles.title,
                  {
                    fontFamily: fontFor(lang, 'extrabold'),
                    color: colors.text,
                  },
                ]}
                numberOfLines={2}
              >
                {title}
              </Text>
            ) : null}
            {subtitle ? (
              <Text
                style={[
                  styles.subtitle,
                  {
                    fontFamily: fontFor(lang, 'medium'),
                    color: colors.textMuted,
                  },
                ]}
                numberOfLines={1}
              >
                {subtitle}
              </Text>
            ) : null}
          </View>
          {rightAction ? <View style={styles.rightAction}>{rightAction}</View> : null}
        </View>
      ) : null}

      {children ? <View style={styles.childrenWrap}>{children}</View> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  header: {
    paddingHorizontal: 18,
    paddingBottom: 6,
  },
  topRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 8,
  },
  brand: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    flexShrink: 1,
  },
  locPill: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
    paddingHorizontal: 9,
    paddingVertical: 5,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
  },
  locText: {
    fontSize: 11.5,
    lineHeight: 14,
  },
  langTrack: {
    flexDirection: 'row',
    alignItems: 'center',
    padding: 2,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
  },
  langBtn: {
    minHeight: 32,
    minWidth: 36,
    paddingHorizontal: 8,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    alignItems: 'center',
    justifyContent: 'center',
  },
  langLabel: {
    fontSize: 11.5,
  },
  titleRow: {
    marginTop: 12,
    flexDirection: 'row',
    alignItems: 'flex-end',
    justifyContent: 'space-between',
    gap: 10,
  },
  titleWrap: {
    flex: 1,
    gap: 1,
  },
  title: {
    fontSize: 27,
    letterSpacing: -0.6,
    lineHeight: 33,
  },
  subtitle: {
    fontSize: 13,
    lineHeight: 18,
  },
  rightAction: {
    marginBottom: 2,
  },
  childrenWrap: {
    marginTop: 12,
    gap: 10,
  },
});
