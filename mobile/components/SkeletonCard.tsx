import React, { useEffect } from 'react';
import { View, StyleSheet, ViewStyle, StyleProp } from 'react-native';
import Animated, {
  useAnimatedStyle,
  useReducedMotion,
  useSharedValue,
  withRepeat,
  withTiming,
} from 'react-native-reanimated';
import { radius, useTheme } from '../theme/tokens';

export function SkeletonCard({ height = 108, style }: { height?: number; style?: StyleProp<ViewStyle> }) {
  const colors = useTheme();
  const reduceMotion = useReducedMotion();
  const opacity = useSharedValue(0.85);

  useEffect(() => {
    if (reduceMotion) {
      opacity.set(0.75);
      return;
    }
    opacity.set(withRepeat(withTiming(0.45, { duration: 750 }), -1, true));
  }, [reduceMotion, opacity]);

  const animStyle = useAnimatedStyle(() => ({
    opacity: opacity.get(),
  }));

  return (
    <Animated.View
      style={[
        styles.card,
        {
          height,
          backgroundColor: colors.surfaceSubtle,
          borderColor: colors.border,
        },
        animStyle,
        style,
      ]}
    >
      <View style={[styles.lineLg, { backgroundColor: colors.border }]} />
      <View style={[styles.lineSm, { backgroundColor: colors.border }]} />
    </Animated.View>
  );
}

const styles = StyleSheet.create({
  card: {
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: 1,
    padding: 16,
    justifyContent: 'center',
    gap: 10,
  },
  lineLg: {
    height: 16,
    width: '55%',
    borderRadius: 6,
  },
  lineSm: {
    height: 12,
    width: '35%',
    borderRadius: 6,
  },
});
