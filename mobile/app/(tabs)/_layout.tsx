import React from 'react';
import { StyleSheet } from 'react-native';
import { Tabs } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { useSettings } from '../../lib/i18n';
import { useTheme } from '../../theme/tokens';

export default function TabsLayout() {
  const colors = useTheme();
  const insets = useSafeAreaInsets();
  const { t } = useSettings();

  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        animation: 'none',
        tabBarActiveTintColor: colors.accent,
        tabBarInactiveTintColor: colors.textMuted,
        tabBarStyle: {
          backgroundColor: colors.surface,
          borderTopColor: colors.border,
          borderTopWidth: StyleSheet.hairlineWidth,
          height: 58 + Math.max(insets.bottom, 8),
          paddingTop: 6,
          paddingBottom: Math.max(insets.bottom, 8),
        },
        tabBarLabelStyle: {
          fontSize: 12,
          fontWeight: '600',
          marginTop: 2,
        },
      }}
    >
      <Tabs.Screen
        name="index"
        options={{
          title: t.tabMarkets,
          tabBarIcon: ({ focused, color, size }) => (
            <Ionicons name={focused ? 'storefront' : 'storefront-outline'} size={size} color={focused ? colors.accent : colors.textMuted} />
          ),
        }}
      />
      <Tabs.Screen
        name="map"
        options={{
          title: t.tabMap,
          tabBarIcon: ({ focused, color, size }) => (
            <Ionicons name={focused ? 'map' : 'map-outline'} size={size} color={focused ? colors.accent : colors.textMuted} />
          ),
        }}
      />
      <Tabs.Screen
        name="weather"
        options={{
          title: t.tabWeather,
          tabBarIcon: ({ focused, color, size }) => (
            <Ionicons name={focused ? 'partly-sunny' : 'partly-sunny-outline'} size={size} color={focused ? colors.accent : colors.textMuted} />
          ),
        }}
      />
      <Tabs.Screen
        name="scan"
        options={{
          title: t.tabScan,
          tabBarIcon: ({ focused }) => (
            <Ionicons name={focused ? 'scan' : 'scan-outline'} size={24} color={focused ? colors.accent : colors.textMuted} />
          ),
        }}
      />
    </Tabs>
  );
}
