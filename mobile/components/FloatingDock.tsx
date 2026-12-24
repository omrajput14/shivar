import React from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import * as Haptics from 'expo-haptics';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { useSettings } from '../lib/i18n';
import { fontFor, radius, useTheme } from '../theme/tokens';

interface DockTabBarProps {
  state: {
    index: number;
    routes: Array<{ key: string; name: string }>;
  };
  emitter: {
    emit: (event: { type: 'tabPress'; target: string; canPreventDefault: true }) => {
      defaultPrevented: boolean;
    };
  };
  navigateToTab: (routeKey: string) => void;
}

type IconName = React.ComponentProps<typeof Ionicons>['name'];

const TAB_ICONS: Record<string, { active: IconName; idle: IconName }> = {
  index: { active: 'home', idle: 'home-outline' },
  markets: { active: 'stats-chart', idle: 'stats-chart-outline' },
  scan: { active: 'scan', idle: 'scan' },
  weather: { active: 'partly-sunny', idle: 'partly-sunny-outline' },
  planner: { active: 'calendar', idle: 'calendar-outline' },
};

const ORDERED_ROUTES = ['index', 'markets', 'scan', 'weather', 'planner'] as const;

/**
 * Floating Obsidian pill dock with an elevated circular Terracotta Scan trigger.
 * Hovering above safe-area bottom inset so content scrolls cleanly underneath.
 */
export function FloatingDock({ state, emitter, navigateToTab }: DockTabBarProps) {
  const colors = useTheme();
  const insets = useSafeAreaInsets();
  const { lang, t } = useSettings();

  const labelFor = (name: string): string => {
    switch (name) {
      case 'index':
        return t.tabHome;
      case 'markets':
        return t.tabMarkets;
      case 'scan':
        return t.tabScan;
      case 'weather':
        return t.tabWeather;
      case 'planner':
        return t.tabPlanner;
      default:
        return name;
    }
  };

  const activeRouteName = state.routes[state.index]?.name ?? 'index';

  const handlePress = (name: string) => {
    const route = state.routes.find((r) => r.name === name);
    if (!route) return;
    const isFocused = activeRouteName === name;
    const event = emitter.emit({
      type: 'tabPress',
      target: route.key,
      canPreventDefault: true,
    });
    if (!isFocused && !event.defaultPrevented) {
      Haptics.impactAsync(
        name === 'scan'
          ? Haptics.ImpactFeedbackStyle.Medium
          : Haptics.ImpactFeedbackStyle.Light
      ).catch(() => {});
      navigateToTab(route.key);
    }
  };

  const bottomOffset = Math.max(insets.bottom, 10) + 6;

  return (
    <View pointerEvents="box-none" style={[styles.outer, { bottom: bottomOffset }]}>
      <View
        style={[
          styles.dock,
          {
            backgroundColor: colors.obsidian,
            borderColor: colors.obsidianBorder,
          },
        ]}
      >
        {ORDERED_ROUTES.map((name) => {
          const focused = activeRouteName === name;
          const icons = TAB_ICONS[name] ?? { active: 'ellipse', idle: 'ellipse-outline' };

          if (name === 'scan') {
            return (
              <Pressable
                key={name}
                accessibilityRole="button"
                accessibilityLabel={labelFor(name)}
                accessibilityState={{ selected: focused }}
                onPress={() => handlePress(name)}
                style={({ pressed }) => [
                  styles.scanSlot,
                  { transform: [{ scale: pressed ? 0.97 : 1 }] },
                ]}
              >
                <View
                  style={[
                    styles.scanOuterRing,
                    { backgroundColor: colors.bg },
                  ]}
                >
                  <View
                    style={[
                      styles.scanButton,
                      { backgroundColor: focused ? colors.accentDark : colors.accent },
                    ]}
                  >
                    <Ionicons name="scan" size={24} color="#FFFFFF" />
                  </View>
                </View>
              </Pressable>
            );
          }

          return (
            <Pressable
              key={name}
              accessibilityRole="button"
              accessibilityLabel={labelFor(name)}
              accessibilityState={{ selected: focused }}
              onPress={() => handlePress(name)}
              style={({ pressed }) => [
                styles.tabBtn,
                { opacity: pressed ? 0.72 : 1 },
              ]}
            >
              <Ionicons
                name={focused ? icons.active : icons.idle}
                size={21}
                color={focused ? '#FFFFFF' : '#8E95A0'}
              />
              <Text
                numberOfLines={1}
                style={[
                  styles.tabLabel,
                  {
                    fontFamily: fontFor(lang, focused ? 'bold' : 'medium'),
                    color: focused ? '#FFFFFF' : '#8E95A0',
                  },
                ]}
              >
                {labelFor(name)}
              </Text>
              <View
                style={[
                  styles.activeDot,
                  { backgroundColor: focused ? '#4ADE80' : 'transparent' },
                ]}
              />
            </Pressable>
          );
        })}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  outer: {
    position: 'absolute',
    left: 14,
    right: 14,
    alignItems: 'center',
  },
  dock: {
    width: '100%',
    height: 64,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    borderWidth: StyleSheet.hairlineWidth,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-around',
    paddingHorizontal: 6,
    boxShadow: '0 10px 28px rgba(0, 0, 0, 0.28)',
  },
  tabBtn: {
    flex: 1,
    height: 54,
    alignItems: 'center',
    justifyContent: 'center',
    gap: 2,
  },
  tabLabel: {
    fontSize: 10,
    lineHeight: 13,
  },
  activeDot: {
    width: 4,
    height: 4,
    borderRadius: 2,
    marginTop: 1,
  },
  scanSlot: {
    width: 66,
    alignItems: 'center',
    justifyContent: 'center',
    marginTop: -22,
  },
  scanOuterRing: {
    width: 64,
    height: 64,
    borderRadius: 32,
    alignItems: 'center',
    justifyContent: 'center',
  },
  scanButton: {
    width: 54,
    height: 54,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    alignItems: 'center',
    justifyContent: 'center',
    boxShadow: '0 6px 16px rgba(21, 128, 61, 0.36)',
  },
});
