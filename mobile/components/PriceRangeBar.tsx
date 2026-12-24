import React from 'react';
import { StyleSheet, View } from 'react-native';
import { useTheme } from '../theme/tokens';

interface PriceRangeBarProps {
  min: number;
  max: number;
  modal: number;
  /** Render for dark obsidian hero surface */
  onDark?: boolean;
  /** Highlight dot/track color override */
  tintColor?: string;
}

/**
 * Fintech-style micro range visualizer placing today's modal rate
 * between the market's reported min and max prices.
 */
export function PriceRangeBar({
  min,
  max,
  modal,
  onDark = false,
  tintColor,
}: PriceRangeBarProps) {
  const colors = useTheme();
  const span = Math.max(1, max - min);
  const rawPct = ((modal - min) / span) * 100;
  const pct = max <= min ? 50 : Math.max(4, Math.min(96, rawPct));

  const trackBg = onDark ? 'rgba(255,255,255,0.16)' : colors.surfaceSubtle;
  const dotColor = tintColor ?? (onDark ? colors.accent : colors.positive);
  const fillBg = tintColor ?? (onDark ? '#F59E0B' : colors.positive);

  return (
    <View style={[styles.track, { backgroundColor: trackBg }]}>
      <View
        style={[
          styles.fill,
          {
            width: `${pct}%`,
            backgroundColor: fillBg,
            opacity: onDark ? 0.85 : 0.72,
          },
        ]}
      />
      <View
        style={[
          styles.dot,
          {
            left: `${pct}%`,
            backgroundColor: onDark ? '#FFFFFF' : dotColor,
            borderColor: onDark ? colors.accent : '#FFFFFF',
          },
        ]}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  track: {
    height: 5,
    borderRadius: 3,
    justifyContent: 'center',
    position: 'relative',
  },
  fill: {
    position: 'absolute',
    left: 0,
    top: 0,
    bottom: 0,
    borderRadius: 3,
  },
  dot: {
    position: 'absolute',
    width: 10,
    height: 10,
    borderRadius: 5,
    marginLeft: -5,
    borderWidth: 2,
  },
});
