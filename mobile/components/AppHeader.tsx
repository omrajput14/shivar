import React from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import Svg, { Circle, Path, Rect } from 'react-native-svg';
import * as Haptics from 'expo-haptics';
import { LANG_LABELS, useSettings } from '../lib/i18n';
import { LANGS } from '../lib/types';
import { radius, useTheme } from '../theme/tokens';

function BrandMark() {
  return (
    <Svg width={32} height={32} viewBox="0 0 128 128" fill="none">
      <Rect width="128" height="128" rx="28" fill="#156A4E" />
      <Path d="M26 88c14-10 30-14 38-14s24 4 38 14" stroke="#F7F5F0" strokeWidth="5" strokeLinecap="round" opacity="0.5" />
      <Path d="M64 74V36" stroke="#F7F5F0" strokeWidth="6" strokeLinecap="round" />
      <Path d="M64 62C46 62 35 50 35 34c16 0 29 10 29 28Z" fill="#F7F5F0" />
      <Path d="M64 52c16 0 27-10 29-24-15 0-29 8-29 24Z" fill="#F7F5F0" opacity="0.88" />
      <Circle cx="64" cy="86" r="5" fill="#F7F5F0" />
    </Svg>
  );
}

export function AppHeader() {
  const colors = useTheme();
  const insets = useSafeAreaInsets();
  const { lang, setLang, t } = useSettings();

  return (
    <View
      style={[
        styles.header,
        {
          paddingTop: Math.max(insets.top, 8) + 6,
          backgroundColor: colors.bg,
          borderBottomColor: colors.border,
        },
      ]}
    >
      <View style={styles.brand}>
        <BrandMark />
        <View style={styles.titleWrap}>
          <Text style={[styles.title, { color: colors.text }]} numberOfLines={1}>
            {t.title}
          </Text>
          <Text style={[styles.subtitle, { color: colors.textMuted }]} numberOfLines={1}>
            {t.subtitle}
          </Text>
        </View>
      </View>

      <View
        style={[
          styles.langTrack,
          { backgroundColor: colors.surfaceSubtle, borderColor: colors.border },
        ]}
        accessibilityRole="tablist"
        accessibilityLabel="Language"
      >
        {LANGS.map((code) => {
          const active = code === lang;
          return (
            <Pressable
              key={code}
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
                  styles.langBtnActive,
                  { backgroundColor: colors.surface, borderColor: colors.border },
                ],
              ]}
            >
              <Text
                style={[
                  styles.langLabel,
                  { color: active ? colors.text : colors.textMuted },
                ]}
              >
                {LANG_LABELS[code]}
              </Text>
            </Pressable>
          );
        })}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 10,
    paddingHorizontal: 16,
    paddingBottom: 10,
    borderBottomWidth: StyleSheet.hairlineWidth,
  },
  brand: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    flexShrink: 1,
  },
  titleWrap: {
    flexShrink: 1,
  },
  title: {
    fontSize: 17,
    fontWeight: '700',
    letterSpacing: -0.4,
    lineHeight: 20,
  },
  subtitle: {
    fontSize: 12,
    fontWeight: '500',
    lineHeight: 16,
  },
  langTrack: {
    flexDirection: 'row',
    alignItems: 'center',
    padding: 2,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    borderWidth: StyleSheet.hairlineWidth,
  },
  langBtn: {
    minHeight: 34,
    minWidth: 40,
    paddingHorizontal: 9,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    alignItems: 'center',
    justifyContent: 'center',
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: 'transparent',
  },
  langBtnActive: {
    boxShadow: '0 1px 2px rgba(26,25,22,0.12)',
  },
  langLabel: {
    fontSize: 12,
    fontWeight: '700',
  },
});
