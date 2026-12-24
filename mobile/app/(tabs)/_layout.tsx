import React from 'react';
import { Tabs } from 'expo-router';
import { FloatingDock } from '../../components/FloatingDock';

export default function TabsLayout() {
  return (
    <Tabs
      tabBar={(props) => (
        <FloatingDock
          state={props.state}
          emitter={props.emitter}
          navigateToTab={props.navigateToTab}
        />
      )}
      screenOptions={{
        headerShown: false,
        animation: 'none',
      }}
    >
      <Tabs.Screen name="index" />
      <Tabs.Screen name="markets" />
      <Tabs.Screen name="scan" />
      <Tabs.Screen name="weather" />
      <Tabs.Screen name="planner" />
    </Tabs>
  );
}
