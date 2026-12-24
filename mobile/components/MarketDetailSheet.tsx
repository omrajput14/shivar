import React, { useEffect } from 'react';
import {
  Linking,
  Modal,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  useWindowDimensions,
  View,
} from 'react-native';
import { Gesture, GestureDetector, GestureHandlerRootView } from 'react-native-gesture-handler';
import Animated, {
  interpolate,
  useAnimatedStyle,
  useReducedMotion,
  useSharedValue,
  withSpring,
  withTiming,
} from 'react-native-reanimated';
import { scheduleOnRN } from 'react-native-worklets';
import { Ionicons } from '@expo/vector-icons';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { MandiRecord } from '../lib/types';
import {
  formatInr,
  localizedMarket,
  localizedState,
  localizedVariety,
  shareToWhatsApp,
  speakAloud,
} from '../lib/api';
import { useSettings } from '../lib/i18n';
import { DISMISS_FRACTION, DISMISS_VELOCITY_Y, SHEET, SNAP } from '../theme/motion';
import { radius, tabularNums, hitSlop, useTheme } from '../theme/tokens';
import { PressScale } from './PressScale';
import { PriceRangeBar } from './PriceRangeBar';

interface MarketDetailSheetProps {
  record: MandiRecord | null;
  onClose: () => void;
}

export function MarketDetailSheet({ record, onClose }: MarketDetailSheetProps) {
  const colors = useTheme();
  const insets = useSafeAreaInsets();
  const { height: windowH } = useWindowDimensions();
  const { lang, crop, t } = useSettings();
  const reduceMotion = useReducedMotion();

  const sheetMaxH = Math.min(windowH * 0.85, 620);
  const translateY = useSharedValue(sheetMaxH);
  const backdropOpacity = useSharedValue(0);

  useEffect(() => {
    if (record) {
      if (reduceMotion) {
        translateY.set(0);
        backdropOpacity.set(withTiming(1, { duration: 180 }));
      } else {
        translateY.set(sheetMaxH);
        translateY.set(withSpring(0, SHEET));
        backdropOpacity.set(withTiming(1, { duration: 220 }));
      }
    }
  }, [record, reduceMotion, sheetMaxH, translateY, backdropOpacity]);

  const animateOut = (velocityY = 0) => {
    backdropOpacity.set(withTiming(0, { duration: 180 }));
    if (reduceMotion) {
      scheduleOnRN(onClose);
      return;
    }
    translateY.set(
      withSpring(sheetMaxH, { ...SNAP, velocity: velocityY }, (finished) => {
        if (finished) scheduleOnRN(onClose);
      })
    );
  };

  const pan = Gesture.Pan()
    .onChange((e) => {
      const next = translateY.get() + e.changeY;
      // Rubber-band gently when dragged upward past 0
      translateY.set(next >= 0 ? next : next * 0.25);
    })
    .onEnd((e) => {
      const current = translateY.get();
      const shouldDismiss =
        current > sheetMaxH * DISMISS_FRACTION || e.velocityY > DISMISS_VELOCITY_Y;
      if (shouldDismiss) {
        backdropOpacity.set(withTiming(0, { duration: 160 }));
        translateY.set(
          withSpring(sheetMaxH, { ...SNAP, velocity: e.velocityY }, (finished) => {
            if (finished) scheduleOnRN(onClose);
          })
        );
      } else {
        translateY.set(withSpring(0, { ...SNAP, velocity: e.velocityY }));
      }
    });

  const sheetStyle = useAnimatedStyle(() => ({
    transform: [{ translateY: reduceMotion ? 0 : translateY.get() }],
    opacity: reduceMotion ? backdropOpacity.get() : 1,
  }));

  const backdropStyle = useAnimatedStyle(() => ({
    opacity: backdropOpacity.get() * interpolate(translateY.get(), [0, sheetMaxH], [1, 0]),
  }));

  if (!record) return null;

  const marketName = localizedMarket(record, lang);
  const stateName = localizedState(record, lang);
  const varietyName = localizedVariety(record, lang);
  const perKg = (Number(record.modal) / 100).toFixed(2);

  const shareMessage = [
    `${t.shareTitle} — ${t.crops[crop]}`,
    `${marketName} (${stateName}) — ${varietyName}`,
    `${t.modal}: ${formatInr(record.modal)}/qtl (₹${perKg}/kg)`,
    `${t.min}–${t.max}: ${formatInr(record.min)}–${formatInr(record.max)}`,
    record.arrival != null ? `${t.arrival}: ${Math.round(record.arrival)} ${t.qtl}` : '',
    record.distance_km != null ? `${t.distance}: ${t.approx} ${record.distance_km} km` : '',
    `${t.updated}: ${record.date}`,
    'KrishiMitra',
  ]
    .filter(Boolean)
    .join('\n');

  const voiceText =
    lang === 'en'
      ? `${marketName}, ${varietyName}. Common price ${Math.round(record.modal)} rupees per quintal, ${perKg} rupees per kg.`
      : `${marketName}, ${varietyName}. ${t.modal} ${Math.round(record.modal)} रुपये प्रति क्विंटल. ${
          record.distance_km != null ? `${t.distance} ${record.distance_km} किलोमीटर.` : ''
        }`;

  return (
    <Modal
      visible={!!record}
      transparent
      animationType="none"
      statusBarTranslucent
      onRequestClose={() => animateOut()}
    >
      <GestureHandlerRootView style={styles.overlay}>
        <Animated.View style={[styles.backdrop, { backgroundColor: colors.scrim }, backdropStyle]}>
          <Pressable
            style={StyleSheet.absoluteFill}
            onPress={() => animateOut()}
            accessibilityLabel={t.close}
          />
        </Animated.View>

        <Animated.View
          style={[
            styles.sheet,
            {
              maxHeight: sheetMaxH,
              backgroundColor: colors.surface,
              borderColor: colors.border,
              paddingBottom: Math.max(insets.bottom, 16) + 8,
            },
            sheetStyle,
          ]}
        >
          <GestureDetector gesture={pan}>
            <View style={styles.handleZone}>
              <View style={[styles.handle, { backgroundColor: colors.border }]} />
              <View style={[styles.header, { borderBottomColor: colors.border }]}>
                <View style={styles.headerText}>
                  <Text style={[styles.title, { color: colors.text }]} numberOfLines={2}>
                    {marketName}
                  </Text>
                  <Text style={[styles.subtitle, { color: colors.textMuted }]} numberOfLines={1}>
                    {stateName} · {varietyName}
                  </Text>
                </View>
                <Pressable
                  hitSlop={hitSlop}
                  onPress={() => animateOut()}
                  style={[styles.closeBtn, { backgroundColor: colors.surfaceSubtle }]}
                  accessibilityRole="button"
                  accessibilityLabel={t.close}
                >
                  <Ionicons name="close" size={20} color={colors.text} />
                </Pressable>
              </View>
            </View>
          </GestureDetector>

          <ScrollView contentContainerStyle={styles.body} showsVerticalScrollIndicator={false}>
            {/* Primary price hero */}
            <View style={[styles.primaryPriceBox, { backgroundColor: colors.accentTint }]}>
              <View>
                <Text style={[styles.boxLabel, { color: colors.textMuted }]}>
                  {t.modal} ({t.perQtl})
                </Text>
                <Text
                  selectable
                  style={[styles.primaryPrice, tabularNums, { color: colors.accent }]}
                >
                  {formatInr(record.modal)}
                </Text>
              </View>
              <View style={styles.kgWrap}>
                <Text style={[styles.boxLabel, { color: colors.textMuted }]}>{t.perKg}</Text>
                <Text selectable style={[styles.kgPrice, tabularNums, { color: colors.text }]}>
                  ₹{perKg}
                </Text>
              </View>
            </View>

            <View style={styles.rangeRow}>
              <View style={[styles.rangeBox, { backgroundColor: colors.surfaceSubtle }]}>
                <Text style={[styles.boxLabel, { color: colors.textMuted }]}>{t.min}</Text>
                <Text selectable style={[styles.rangeVal, tabularNums, { color: colors.text }]}>
                  {formatInr(record.min)}
                </Text>
              </View>
              <View style={[styles.rangeBox, { backgroundColor: colors.surfaceSubtle }]}>
                <Text style={[styles.boxLabel, { color: colors.textMuted }]}>{t.max}</Text>
                <Text selectable style={[styles.rangeVal, tabularNums, { color: colors.text }]}>
                  {formatInr(record.max)}
                </Text>
              </View>
            </View>
            <View style={{ paddingVertical: 4 }}>
              <PriceRangeBar min={record.min} max={record.max} modal={record.modal} tintColor={colors.accent} />
            </View>

            <View style={[styles.detailsList, { borderTopColor: colors.border }]}>
              <DetailRow
                label={t.distance}
                value={
                  record.distance_km != null
                    ? `${t.approx} ${record.distance_km} km`
                    : '—'
                }
                sub={record.distance_km != null ? t.straightLine : undefined}
              />
              <DetailRow
                label={t.arrival}
                value={
                  record.arrival != null
                    ? `${Math.round(record.arrival).toLocaleString('en-IN')} ${t.qtl}`
                    : '—'
                }
              />
              <DetailRow
                label={t.updated}
                value={record.stale ? `${record.date} · ${t.oldData}` : record.date}
                warn={record.stale}
              />
              <DetailRow label={t.source} value={record.source} />
            </View>

            <View style={styles.actions}>
              <PressScale
                haptic
                style={[
                  styles.actionBtn,
                  { backgroundColor: colors.surfaceSubtle, borderColor: colors.border, borderWidth: 1 },
                ]}
                onPress={() => speakAloud(voiceText, lang)}
              >
                <Ionicons name="volume-medium" size={18} color={colors.text} />
                <Text style={[styles.actionText, { color: colors.text }]}>{t.listen}</Text>
              </PressScale>
              <PressScale
                haptic
                style={[styles.actionBtn, { backgroundColor: colors.accent }]}
                onPress={() => shareToWhatsApp(shareMessage)}
              >
                <Ionicons name="share-social" size={18} color={colors.onAccent} />
                <Text style={[styles.actionText, { color: colors.onAccent }]}>{t.shareShort}</Text>
              </PressScale>
            </View>
            {record.lat != null && record.lon != null ? (
              <PressScale
                haptic
                style={[
                  styles.mapsBtn,
                  { backgroundColor: colors.surfaceSubtle, borderColor: colors.border },
                ]}
                onPress={() => {
                  const q = encodeURIComponent(`${marketName}, ${stateName}`);
                  const url = `https://www.google.com/maps/search/?api=1&query=${record.lat},${record.lon}(${q})`;
                  Linking.openURL(url).catch(() => {});
                }}
              >
                <Ionicons name="navigate-outline" size={18} color={colors.accent} />
                <Text style={[styles.actionText, { color: colors.accent }]}>{t.openInMaps}</Text>
              </PressScale>
            ) : null}
          </ScrollView>
        </Animated.View>
      </GestureHandlerRootView>
    </Modal>
  );
}

function DetailRow({
  label,
  value,
  sub,
  warn = false,
}: {
  label: string;
  value: string;
  sub?: string;
  warn?: boolean;
}) {
  const colors = useTheme();
  return (
    <View style={[styles.detailRow, { borderBottomColor: colors.border }]}>
      <Text style={[styles.detailLabel, { color: colors.textMuted }]}>{label}</Text>
      <View style={styles.detailValWrap}>
        <Text style={[styles.detailVal, tabularNums, { color: warn ? colors.warn : colors.text }]}>
          {value}
        </Text>
        {sub ? (
          <Text style={[styles.detailSub, { color: colors.textMuted }]}>{sub}</Text>
        ) : null}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  overlay: {
    flex: 1,
    justifyContent: 'flex-end',
  },
  backdrop: {
    position: 'absolute',
    top: 0,
    right: 0,
    bottom: 0,
    left: 0,
  },
  sheet: {
    borderTopLeftRadius: radius.hero,
    borderTopRightRadius: radius.hero,
    borderCurve: 'continuous',
    borderWidth: StyleSheet.hairlineWidth,
    borderBottomWidth: 0,
    overflow: 'hidden',
    boxShadow: '0 -10px 32px rgba(0, 0, 0, 0.22)',
  },
  handleZone: {
    paddingTop: 10,
  },
  handle: {
    width: 38,
    height: 5,
    borderRadius: radius.pill,
    alignSelf: 'center',
    marginBottom: 8,
  },
  header: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    justifyContent: 'space-between',
    gap: 12,
    paddingHorizontal: 20,
    paddingBottom: 12,
    borderBottomWidth: StyleSheet.hairlineWidth,
  },
  headerText: {
    flex: 1,
  },
  title: {
    fontSize: 20,
    fontWeight: '700',
    letterSpacing: -0.4,
    lineHeight: 26,
  },
  subtitle: {
    fontSize: 14,
    marginTop: 2,
  },
  closeBtn: {
    width: 38,
    height: 38,
    borderRadius: radius.pill,
    alignItems: 'center',
    justifyContent: 'center',
  },
  body: {
    padding: 20,
    gap: 12,
  },
  primaryPriceBox: {
    borderRadius: radius.input,
    borderCurve: 'continuous',
    padding: 14,
    flexDirection: 'row',
    alignItems: 'flex-end',
    justifyContent: 'space-between',
  },
  boxLabel: {
    fontSize: 12,
    fontWeight: '600',
    marginBottom: 2,
  },
  primaryPrice: {
    fontSize: 30,
    fontWeight: '800',
    letterSpacing: -0.6,
    lineHeight: 36,
  },
  kgWrap: {
    alignItems: 'flex-end',
  },
  kgPrice: {
    fontSize: 19,
    fontWeight: '700',
  },
  rangeRow: {
    flexDirection: 'row',
    gap: 10,
  },
  rangeBox: {
    flex: 1,
    borderRadius: radius.input,
    borderCurve: 'continuous',
    padding: 12,
  },
  rangeVal: {
    fontSize: 18,
    fontWeight: '700',
  },
  detailsList: {
    marginTop: 6,
    borderTopWidth: StyleSheet.hairlineWidth,
  },
  detailRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingVertical: 11,
    borderBottomWidth: StyleSheet.hairlineWidth,
    gap: 12,
  },
  detailLabel: {
    fontSize: 14,
  },
  detailValWrap: {
    alignItems: 'flex-end',
  },
  detailVal: {
    fontSize: 14,
    fontWeight: '600',
  },
  detailSub: {
    fontSize: 11,
  },
  actions: {
    flexDirection: 'row',
    gap: 10,
    marginTop: 8,
  },
  actionBtn: {
    flex: 1,
    minHeight: 48,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
  },
  actionText: {
    fontSize: 15,
    fontWeight: '700',
  },
  mapsBtn: {
    minHeight: 46,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    borderWidth: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    marginTop: 8,
  },
});
