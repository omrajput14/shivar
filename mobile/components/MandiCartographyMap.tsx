import React, { useMemo } from 'react';
import { StyleSheet, Text, useWindowDimensions, View } from 'react-native';
import Svg, { Circle, G, Line, Polyline, Rect, Text as SvgText } from 'react-native-svg';
import { Gesture, GestureDetector } from 'react-native-gesture-handler';
import Animated, { useAnimatedStyle, useSharedValue, withSpring } from 'react-native-reanimated';
import * as Haptics from 'expo-haptics';
import { Ionicons } from '@expo/vector-icons';
import { MandiRecord } from '../lib/types';
import { formatInr, localizedMarket } from '../lib/api';
import { useSettings } from '../lib/i18n';
import { SNAP } from '../theme/motion';
import { radius, useTheme } from '../theme/tokens';
import { PressScale } from './PressScale';

const WADE = { lat: 20.46, lon: 75.01 };
const RINGS_KM = [50, 100, 200];

// Simplified reference polylines (Maharashtra/MP & Maharashtra/Gujarat state borders)
const MH_MP_BORDER: [number, number][] = [
  [21.65, 73.7], [21.55, 74.3], [21.35, 74.9], [21.32, 75.6], [21.30, 76.25], [21.25, 77.2], [21.45, 78.2], [21.25, 79.3],
];
const MH_GJ_BORDER: [number, number][] = [
  [21.65, 73.7], [21.15, 73.65], [20.65, 73.45], [20.25, 73.0],
];

function projectMercator(lat: number, lon: number) {
  const rad = Math.max(-85, Math.min(85, lat)) * (Math.PI / 180);
  const y = Math.log(Math.tan(Math.PI / 4 + rad / 2)) * (180 / Math.PI);
  return { x: lon, y };
}

interface Props {
  records: MandiRecord[];
  onSelect: (r: MandiRecord) => void;
}

/**
 * 100% offline cartographic map using react-native-svg + UI-thread pan/pinch.
 * Follows CVD-safe sequential Blue -> Gold quantiles centered on Wade Village.
 */
export function MandiCartographyMap({ records, onSelect }: Props) {
  const colors = useTheme();
  const { lang, t } = useSettings();
  const { width: winW, height: winH } = useWindowDimensions();

  const mapW = winW;
  const mapH = Math.max(420, winH - 210);
  const originP = projectMercator(WADE.lat, WADE.lon);
  // Span ~2.7 deg horizontally so Chalisgaon, Jalgaon, Yawal, Lasalgaon, Burhanpur, Nashik all read clearly
  const pxPerDeg = (mapW * 0.44) / 2.35;

  const toXY = (lat: number, lon: number) => {
    const pt = projectMercator(lat, lon);
    return {
      x: mapW / 2 + (pt.x - originP.x) * pxPerDeg,
      y: mapH / 2 - (pt.y - originP.y) * pxPerDeg,
    };
  };
  const kmToPx = (km: number) => (km / 111.32) * pxPerDeg;

  // UI-thread pan + pinch state
  const tx = useSharedValue(0);
  const ty = useSharedValue(0);
  const scale = useSharedValue(1);
  const savedScale = useSharedValue(1);

  const pan = Gesture.Pan().onChange((e) => {
    tx.set(tx.get() + e.changeX);
    ty.set(ty.get() + e.changeY);
  });

  const pinch = Gesture.Pinch()
    .onStart(() => {
      savedScale.set(scale.get());
    })
    .onChange((e) => {
      const next = Math.max(0.6, Math.min(3.5, savedScale.get() * e.scale));
      scale.set(next);
    });

  const gesture = Gesture.Simultaneous(pan, pinch);

  const animatedMapStyle = useAnimatedStyle(() => ({
    transform: [
      { translateX: tx.get() },
      { translateY: ty.get() },
      { scale: scale.get() },
    ],
  }));

  const resetView = () => {
    tx.set(withSpring(0, SNAP));
    ty.set(withSpring(0, SNAP));
    scale.set(withSpring(1, SNAP));
  };

  // Deduplicate markets by rounded coordinate & compute CVD-safe price quantiles
  const { markers, thresholds } = useMemo(() => {
    const byLoc = new Map<string, MandiRecord>();
    records.forEach((r) => {
      if (typeof r.lat !== 'number' || typeof r.lon !== 'number') return;
      const key = `${r.lat.toFixed(2)},${r.lon.toFixed(2)}`;
      const existing = byLoc.get(key);
      if (!existing || r.modal > existing.modal) byLoc.set(key, r);
    });
    const list = Array.from(byLoc.values())
      .filter((r) => (r.distance_km ?? 999) <= 280)
      .sort((a, b) => (a.distance_km ?? 999) - (b.distance_km ?? 999))
      .slice(0, 26);

    const prices = list.map((r) => r.modal).filter((v) => v > 0).sort((a, b) => a - b);
    const q1 = prices.length ? prices[Math.floor(prices.length * 0.33)] : 0;
    const q2 = prices.length ? prices[Math.floor(prices.length * 0.67)] : 0;
    return { markers: list, thresholds: [q1, q2] as [number, number] };
  }, [records]);

  const tierColors = (price: number) => {
    if (price >= thresholds[1]) return { bg: colors.mapHigh, fg: colors.mapHighText };
    if (price >= thresholds[0]) return { bg: colors.mapMid, fg: colors.mapMidText };
    return { bg: colors.mapLow, fg: colors.mapLowText };
  };

  const borderLine = (pts: [number, number][]) =>
    pts
      .map(([lat, lon]) => {
        const p = toXY(lat, lon);
        return `${p.x.toFixed(1)},${p.y.toFixed(1)}`;
      })
      .join(' ');

  const scale50 = kmToPx(50);

  return (
    <View style={[styles.container, { backgroundColor: colors.bg }]}>
      <GestureDetector gesture={gesture}>
        <Animated.View style={[StyleSheet.absoluteFill, animatedMapStyle]}>
          <Svg width={mapW} height={mapH} viewBox={`0 0 ${mapW} ${mapH}`}>
            {/* Subtle cartographic graticule */}
            {[-3, -2, -1, 0, 1, 2, 3].map((g) => {
              const py = toXY(WADE.lat + g, WADE.lon).y;
              const px = toXY(WADE.lat, WADE.lon + g).x;
              return (
                <G key={g}>
                  <Line x1={-400} x2={mapW + 400} y1={py} y2={py} stroke={colors.mapGrid} strokeWidth={1} />
                  <Line x1={px} x2={px} y1={-400} y2={mapH + 400} stroke={colors.mapGrid} strokeWidth={1} />
                </G>
              );
            })}

            {/* Reference regional state boundaries */}
            <Polyline
              points={borderLine(MH_MP_BORDER)}
              fill="none"
              stroke={colors.mapBorder}
              strokeWidth={1.6}
              strokeDasharray="6 4"
            />
            <Polyline
              points={borderLine(MH_GJ_BORDER)}
              fill="none"
              stroke={colors.mapBorder}
              strokeWidth={1.6}
              strokeDasharray="6 4"
            />

            {/* Subtle region labels */}
            <SvgText
              x={toXY(21.7, 75.15).x}
              y={toXY(21.7, 75.15).y}
              fill={colors.textMuted}
              fontSize={10}
              fontWeight="700"
              opacity={0.55}
              textAnchor="middle"
              letterSpacing={1.5}
            >
              MP
            </SvgText>
            <SvgText
              x={toXY(20.95, 73.1).x}
              y={toXY(20.95, 73.1).y}
              fill={colors.textMuted}
              fontSize={10}
              fontWeight="700"
              opacity={0.55}
              textAnchor="middle"
              letterSpacing={1.5}
            >
              GJ
            </SvgText>

            {/* Concentric range rings centered on Wade Village */}
            {RINGS_KM.map((km) => {
              const r = kmToPx(km);
              return (
                <G key={km}>
                  <Circle
                    cx={mapW / 2}
                    cy={mapH / 2}
                    r={r}
                    fill="none"
                    stroke={colors.mapRing}
                    strokeWidth={1.1}
                    strokeDasharray="4 6"
                    opacity={0.55}
                  />
                  <SvgText
                    x={mapW / 2}
                    y={mapH / 2 - r - 4}
                    fill={colors.textMuted}
                    fontSize={10}
                    fontWeight="700"
                    textAnchor="middle"
                    stroke={colors.bg}
                    strokeWidth={3}
                  >
                    {km} km
                  </SvgText>
                </G>
              );
            })}

            {/* Wade Village Origin Pin */}
            <G>
              <Rect
                x={mapW / 2 - 7}
                y={mapH / 2 - 7}
                width={14}
                height={14}
                rx={3}
                fill={colors.accent}
                stroke={colors.surface}
                strokeWidth={2}
                transform={`rotate(45 ${mapW / 2} ${mapH / 2})`}
              />
              <SvgText
                x={mapW / 2}
                y={mapH / 2 + 23}
                fill={colors.accent}
                fontSize={12}
                fontWeight="800"
                textAnchor="middle"
                stroke={colors.bg}
                strokeWidth={3.5}
              >
                {t.origin}
              </SvgText>
            </G>

            {/* Market Price Nodes (CVD-safe Blue -> Gold) */}
            {markers.map((r) => {
              const pt = toXY(r.lat as number, r.lon as number);
              const col = tierColors(r.modal);
              const shortName = localizedMarket(r, lang).split(/[\s\-]/)[0];
              const priceLabel = formatInr(r.modal);
              const pillW = Math.max(46, priceLabel.length * 7.2 + 12);

              return (
                <G
                  key={`${r.state}-${r.market}-${r.variety}`}
                  onPress={() => {
                    Haptics.selectionAsync().catch(() => {});
                    onSelect(r);
                  }}
                >
                  <Rect
                    x={pt.x - pillW / 2}
                    y={pt.y - 11}
                    width={pillW}
                    height={22}
                    rx={11}
                    fill={col.bg}
                    stroke={colors.surface}
                    strokeWidth={1.8}
                  />
                  <SvgText
                    x={pt.x}
                    y={pt.y + 4}
                    fill={col.fg}
                    fontSize={10.5}
                    fontWeight="700"
                    textAnchor="middle"
                  >
                    {priceLabel}
                  </SvgText>
                  <SvgText
                    x={pt.x}
                    y={pt.y + 22}
                    fill={colors.text}
                    fontSize={9.5}
                    fontWeight="700"
                    textAnchor="middle"
                    stroke={colors.bg}
                    strokeWidth={3}
                  >
                    {shortName}
                  </SvgText>
                </G>
              );
            })}
          </Svg>
        </Animated.View>
      </GestureDetector>

      {/* Top-right North Arrow + Scale Bar + Reset */}
      <View style={styles.topRightControls} pointerEvents="box-none">
        <View
          style={[
            styles.scaleBadge,
            { backgroundColor: colors.surface, borderColor: colors.border },
          ]}
        >
          <View style={styles.northRow}>
            <Ionicons name="navigate" size={11} color={colors.accent} />
            <Text style={[styles.scaleText, { color: colors.text }]}>N</Text>
          </View>
          <View style={[styles.scaleBar, { width: Math.min(64, Math.max(36, scale50)), borderColor: colors.text }]} />
          <Text style={[styles.scaleText, { color: colors.textMuted }]}>50 km</Text>
        </View>

        <PressScale
          haptic
          onPress={resetView}
          style={[
            styles.resetBtn,
            { backgroundColor: colors.surface, borderColor: colors.border },
          ]}
          accessibilityLabel={t.resetMap}
        >
          <Ionicons name="locate" size={18} color={colors.accent} />
        </PressScale>
      </View>

      {/* Bottom Floating CVD-Safe Legend */}
      <View
        style={[
          styles.legend,
          { backgroundColor: colors.surface, borderColor: colors.border },
        ]}
      >
        <View style={styles.legendRow}>
          <View style={styles.legendItem}>
            <View style={[styles.originDot, { backgroundColor: colors.accent, borderColor: colors.surface }]} />
            <Text style={[styles.legendLabel, { color: colors.text }]}>{t.origin}</Text>
          </View>
          <View style={styles.legendItem}>
            <View style={[styles.dot, { backgroundColor: colors.mapLow, borderColor: colors.surface }]} />
            <Text style={[styles.legendLabel, { color: colors.text }]}>{t.lgLow}</Text>
          </View>
          <View style={styles.legendItem}>
            <View style={[styles.dot, { backgroundColor: colors.mapMid, borderColor: colors.surface }]} />
            <Text style={[styles.legendLabel, { color: colors.text }]}>{t.lgMid}</Text>
          </View>
          <View style={styles.legendItem}>
            <View style={[styles.dot, { backgroundColor: colors.mapHigh, borderColor: colors.surface }]} />
            <Text style={[styles.legendLabel, { color: colors.text }]}>{t.lgHigh}</Text>
          </View>
        </View>
        <Text style={[styles.legendHint, { color: colors.textMuted }]}>
          50 · 100 · 200 km  ·  {t.mapHint}
        </Text>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    overflow: 'hidden',
  },
  topRightControls: {
    position: 'absolute',
    top: 12,
    right: 12,
    alignItems: 'flex-end',
    gap: 8,
  },
  scaleBadge: {
    paddingHorizontal: 8,
    paddingVertical: 6,
    borderRadius: radius.tag,
    borderCurve: 'continuous',
    borderWidth: StyleSheet.hairlineWidth,
    alignItems: 'center',
    gap: 2,
    boxShadow: '0 2px 6px rgba(0,0,0,0.08)',
  },
  northRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 2,
  },
  scaleBar: {
    height: 4,
    borderBottomWidth: 1.5,
    borderLeftWidth: 1.5,
    borderRightWidth: 1.5,
  },
  scaleText: {
    fontSize: 10,
    fontWeight: '700',
  },
  resetBtn: {
    width: 44,
    height: 44,
    borderRadius: radius.pill,
    borderWidth: StyleSheet.hairlineWidth,
    alignItems: 'center',
    justifyContent: 'center',
    boxShadow: '0 2px 8px rgba(0,0,0,0.12)',
  },
  legend: {
    position: 'absolute',
    left: 12,
    right: 12,
    bottom: 12,
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: StyleSheet.hairlineWidth,
    paddingHorizontal: 14,
    paddingVertical: 10,
    gap: 4,
    boxShadow: '0 2px 10px rgba(0,0,0,0.12)',
  },
  legendRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 10,
  },
  legendItem: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
  },
  originDot: {
    width: 10,
    height: 10,
    borderRadius: 2,
    transform: [{ rotate: '45deg' }],
    borderWidth: 1,
  },
  dot: {
    width: 11,
    height: 11,
    borderRadius: 99,
    borderWidth: 1,
  },
  legendLabel: {
    fontSize: 12,
    fontWeight: '700',
  },
  legendHint: {
    fontSize: 11,
    fontWeight: '500',
  },
});
