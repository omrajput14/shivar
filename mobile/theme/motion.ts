import { Easing } from 'react-native-reanimated';

/** Shared spring vocabulary across KrishiMitra */
export const SNAP = { duration: 350, dampingRatio: 1 } as const;
export const SHEET = { duration: 300, dampingRatio: 0.85 } as const;

/** Press feedback timing (under 150ms, strong ease-out) */
export const PRESS_MS = 120;
export const EASE_OUT = Easing.bezier(0.23, 1, 0.32, 1);

/** Sheet dismissal thresholds */
export const DISMISS_VELOCITY_Y = 800;
export const DISMISS_FRACTION = 0.28;
