import React, { useEffect } from 'react';
import { StyleProp, ViewStyle } from 'react-native';
import Animated, {
  useAnimatedStyle,
  useReducedMotion,
  useSharedValue,
  withDelay,
  withTiming,
} from 'react-native-reanimated';
import { EASE_OUT } from '../theme/motion';

interface FadeSlideInProps {
  children: React.ReactNode;
  index?: number;
  style?: StyleProp<ViewStyle>;
}

/**
 * One-shot staggered entrance (10px lift + fade, 240ms).
 * Never loops and honors reduced motion settings.
 */
export function FadeSlideIn({ children, index = 0, style }: FadeSlideInProps) {
  const reduced = useReducedMotion();
  const progress = useSharedValue(reduced ? 1 : 0);

  useEffect(() => {
    if (reduced) {
      progress.set(1);
      return;
    }
    const delay = Math.min(index, 4) * 35;
    progress.set(withDelay(delay, withTiming(1, { duration: 240, easing: EASE_OUT })));
  }, [index, progress, reduced]);

  const animStyle = useAnimatedStyle(() => ({
    opacity: progress.get(),
    transform: [{ translateY: (1 - progress.get()) * 10 }],
  }));

  return <Animated.View style={[style, animStyle]}>{children}</Animated.View>;
}
