import React from 'react';
import { RefreshControl, ScrollView, StyleSheet, Text, View } from 'react-native';
import { useQuery } from '@tanstack/react-query';
import { Ionicons } from '@expo/vector-icons';
import Svg, { Defs, LinearGradient, Rect, Stop } from 'react-native-svg';
import { AppHeader } from '../../components/AppHeader';
import { FadeSlideIn } from '../../components/FadeSlideIn';
import { PressScale } from '../../components/PressScale';
import { SkeletonCard } from '../../components/SkeletonCard';
import { fetchWeather, speakAloud } from '../../lib/api';
import { LANG_LOCALE, useSettings } from '../../lib/i18n';
import {
  cardShadow,
  DOCK_CLEARANCE,
  fontFor,
  numFont,
  radius,
  tabularNums,
  useTheme,
} from '../../theme/tokens';

function weatherIcon(code: number): React.ComponentProps<typeof Ionicons>['name'] {
  if (code >= 95) return 'thunderstorm';
  if (code >= 61) return 'rainy';
  if (code >= 51) return 'rainy-outline';
  if (code >= 2) return 'partly-sunny';
  return 'sunny';
}

export default function WeatherScreen() {
  const colors = useTheme();
  const { lang, t } = useSettings();

  const { data, isLoading, isRefetching, isError, refetch } = useQuery({
    queryKey: ['weather', lang],
    queryFn: () => fetchWeather(lang),
  });

  const days = data?.days ?? [];
  const today = days[0];
  const minAll = days.length ? Math.min(...days.map((d) => d.temp_min)) : 0;
  const maxAll = days.length ? Math.max(...days.map((d) => d.temp_max)) : 1;
  const span = Math.max(1, maxAll - minAll);
  const locale = LANG_LOCALE[lang];

  const speakForecast = () => {
    if (!today) return;
    const msg = `${t.weatherLoc}. ${t.today} ${Math.round(today.temp_min)} ${t.rangeTo} ${Math.round(
      today.temp_max
    )} °C. ${t.rain} ${today.rain_prob_pct}%. ${today.advisory}`;
    speakAloud(msg, lang);
  };

  const todayOk = today?.spray_status === 'ok';
  const isRainy = (today?.rain_prob_pct ?? 0) >= 50 || (today?.weather_code ?? 0) >= 51;
  const isHot = (today?.temp_max ?? 0) >= 37;

  const gradColors: [string, string] = isRainy
    ? ['#1E293B', '#334155']
    : isHot
    ? ['#7C2D12', '#C2410C']
    : ['#0F2318', '#14532D'];

  const conditionLabel = !today
    ? t.weatherClear
    : isRainy
    ? t.weatherRain
    : isHot
    ? t.weatherHot
    : today.weather_code >= 2
    ? t.weatherCloudy
    : t.weatherClear;

  const formattedToday = today
    ? new Date(`${today.date}T00:00:00`).toLocaleDateString(locale, {
        weekday: 'long',
        day: 'numeric',
        month: 'short',
      })
    : '';

  return (
    <View style={[styles.screen, { backgroundColor: colors.bg }]}>
      <AppHeader title={t.weatherTitle} subtitle={t.weatherLoc} />

      <ScrollView
        contentContainerStyle={[styles.content, { paddingBottom: DOCK_CLEARANCE }]}
        showsVerticalScrollIndicator={false}
        refreshControl={
          <RefreshControl
            refreshing={isRefetching}
            onRefresh={() => {
              void refetch();
            }}
            tintColor={colors.accent}
            colors={[colors.accent]}
          />
        }
      >
        {isLoading ? (
          <>
            <SkeletonCard height={210} />
            <SkeletonCard height={92} />
            <SkeletonCard height={320} />
          </>
        ) : isError && !days.length ? (
          <View style={[styles.errorCard, { backgroundColor: colors.surface }, cardShadow(colors.isDark)]}>
            <Ionicons name="cloud-offline-outline" size={38} color={colors.textMuted} />
            <Text style={[styles.errorTitle, { fontFamily: fontFor(lang, 'bold'), color: colors.text }]}>
              {t.networkError}
            </Text>
            <PressScale
              haptic
              onPress={() => refetch()}
              style={[styles.retryBtn, { backgroundColor: colors.accent }]}
            >
              <Text style={[styles.retryText, { fontFamily: fontFor(lang, 'bold') }]}>
                {t.retry}
              </Text>
            </PressScale>
          </View>
        ) : today ? (
          <>
            {/* Dynamic Atmospheric Gradient Hero Card */}
            <FadeSlideIn index={0}>
              <View style={styles.heroCard}>
                <View style={StyleSheet.absoluteFill} pointerEvents="none">
                  <Svg width="100%" height="100%">
                    <Defs>
                      <LinearGradient id="skyGrad" x1="0%" y1="0%" x2="100%" y2="100%">
                        <Stop offset="0%" stopColor={gradColors[0]} />
                        <Stop offset="100%" stopColor={gradColors[1]} />
                      </LinearGradient>
                    </Defs>
                    <Rect width="100%" height="100%" fill="url(#skyGrad)" />
                  </Svg>
                </View>

                <View style={styles.heroTopRow}>
                  <View>
                    <Text style={[styles.heroDate, { fontFamily: fontFor(lang, 'medium') }]}>
                      {formattedToday}
                    </Text>
                    <Text style={[styles.heroCond, { fontFamily: fontFor(lang, 'bold') }]}>
                      {conditionLabel}
                    </Text>
                  </View>

                  <PressScale haptic onPress={speakForecast} style={styles.listenBtn}>
                    <Ionicons name="volume-medium" size={18} color="#141619" />
                  </PressScale>
                </View>

                <View style={styles.tempRow}>
                  <View style={styles.tempLeft}>
                    <Text selectable style={[styles.tempBig, tabularNums, { fontFamily: numFont.bold }]}>
                      {Math.round(today.temp_max)}°
                    </Text>
                    <Text style={[styles.tempRange, tabularNums, { fontFamily: numFont.medium }]}>
                      {t.minMaxLabel} {Math.round(today.temp_min)}° – {Math.round(today.temp_max)}°C
                    </Text>
                  </View>
                  <Ionicons
                    name={weatherIcon(today.weather_code)}
                    size={56}
                    color={isRainy ? '#93C5FD' : '#FCD34D'}
                  />
                </View>

                <View style={styles.glassStrip}>
                  <View
                    style={[
                      styles.verdictDot,
                      { backgroundColor: todayOk ? '#2DD4BF' : '#FBBF24' },
                    ]}
                  />
                  <Text style={[styles.advisoryText, { fontFamily: fontFor(lang, 'medium') }]}>
                    {today.advisory}
                  </Text>
                </View>
              </View>
            </FadeSlideIn>

            {/* 3-Column Bento Metric Tiles */}
            <FadeSlideIn index={1} style={styles.metricGrid}>
              <View style={[styles.metricTile, { backgroundColor: colors.surface }, cardShadow(colors.isDark)]}>
                <View style={[styles.metricIcon, { backgroundColor: colors.infoBg }]}>
                  <Ionicons name="rainy" size={16} color={colors.info} />
                </View>
                <Text style={[styles.metricVal, tabularNums, { fontFamily: numFont.extrabold, color: colors.text }]}>
                  {today.rain_prob_pct}%
                </Text>
                <Text style={[styles.metricLbl, { fontFamily: fontFor(lang, 'medium'), color: colors.textMuted }]}>
                  {t.rain}
                </Text>
              </View>

              <View style={[styles.metricTile, { backgroundColor: colors.surface }, cardShadow(colors.isDark)]}>
                <View style={[styles.metricIcon, { backgroundColor: colors.surfaceSubtle }]}>
                  <Ionicons name="speedometer" size={16} color={colors.text} />
                </View>
                <Text style={[styles.metricVal, tabularNums, { fontFamily: numFont.extrabold, color: colors.text }]}>
                  {Math.round(today.wind_max_kmh)}
                </Text>
                <Text style={[styles.metricLbl, { fontFamily: fontFor(lang, 'medium'), color: colors.textMuted }]}>
                  km/h {t.wind}
                </Text>
              </View>

              <View style={[styles.metricTile, { backgroundColor: colors.surface }, cardShadow(colors.isDark)]}>
                <View
                  style={[
                    styles.metricIcon,
                    { backgroundColor: todayOk ? colors.positiveBg : colors.warnBg },
                  ]}
                >
                  <Ionicons
                    name={todayOk ? 'checkmark-circle' : 'warning'}
                    size={16}
                    color={todayOk ? colors.positive : colors.warn}
                  />
                </View>
                <Text
                  style={[
                    styles.metricVal,
                    {
                      fontFamily: fontFor(lang, 'bold'),
                      color: todayOk ? colors.positive : colors.warn,
                    },
                  ]}
                >
                  {todayOk ? t.sprayOkShort : t.sprayWarnShort}
                </Text>
                <Text style={[styles.metricLbl, { fontFamily: fontFor(lang, 'medium'), color: colors.textMuted }]}>
                  {t.sprayLabel}
                </Text>
              </View>
            </FadeSlideIn>

            {/* 7-Day Editorial Forecast Card */}
            <FadeSlideIn index={2}>
              <View
                style={[
                  styles.forecastCard,
                  { backgroundColor: colors.surface },
                  cardShadow(colors.isDark),
                ]}
              >
                {days.map((d, i) => {
                  const dt = new Date(`${d.date}T00:00:00`);
                  const dayLabel =
                    i === 0 ? t.today : dt.toLocaleDateString(locale, { weekday: 'short' });
                  const shortDate = dt.toLocaleDateString(locale, {
                    day: 'numeric',
                    month: 'short',
                  });
                  const leftPct = ((d.temp_min - minAll) / span) * 100;
                  const widthPct = Math.max(14, ((d.temp_max - d.temp_min) / span) * 100);
                  const ok = d.spray_status === 'ok';
                  const isLast = i === days.length - 1;

                  return (
                    <View
                      key={d.date}
                      style={[
                        styles.dayRow,
                        !isLast && {
                          borderBottomWidth: StyleSheet.hairlineWidth,
                          borderBottomColor: colors.border,
                        },
                      ]}
                    >
                      <View style={styles.dayCol}>
                        <Text
                          style={[
                            styles.dayName,
                            { fontFamily: fontFor(lang, i === 0 ? 'bold' : 'semibold'), color: colors.text },
                          ]}
                        >
                          {dayLabel}
                        </Text>
                        <Text
                          style={[
                            styles.dayDate,
                            tabularNums,
                            { fontFamily: numFont.medium, color: colors.textMuted },
                          ]}
                        >
                          {shortDate}
                        </Text>
                      </View>

                      <Ionicons
                        name={weatherIcon(d.weather_code)}
                        size={19}
                        color={d.rain_prob_pct >= 40 ? colors.info : colors.goldBright}
                      />

                      <View style={styles.barWrap}>
                        <Text style={[styles.tMin, tabularNums, { fontFamily: numFont.medium, color: colors.textMuted }]}>
                          {Math.round(d.temp_min)}°
                        </Text>
                        <View style={[styles.barTrack, { backgroundColor: colors.surfaceSubtle }]}>
                          <View
                            style={[
                              styles.barFill,
                              {
                                backgroundColor: ok ? colors.accent : colors.goldBright,
                                left: `${leftPct}%`,
                                width: `${widthPct}%`,
                              },
                            ]}
                          />
                        </View>
                        <Text style={[styles.tMax, tabularNums, { fontFamily: numFont.bold, color: colors.text }]}>
                          {Math.round(d.temp_max)}°
                        </Text>
                      </View>

                      <View style={styles.rightCol}>
                        <Text style={[styles.rainPct, tabularNums, { fontFamily: numFont.semibold, color: colors.info }]}>
                          {d.rain_prob_pct}%
                        </Text>
                        <View
                          style={[
                            styles.sprayBadge,
                            { backgroundColor: ok ? colors.positiveBg : colors.warnBg },
                          ]}
                        >
                          <Text
                            style={[
                              styles.sprayBadgeText,
                              { fontFamily: fontFor(lang, 'bold'), color: ok ? colors.positive : colors.warn },
                            ]}
                          >
                            {ok ? t.sprayOkShort : t.sprayWarnShort}
                          </Text>
                        </View>
                      </View>
                    </View>
                  );
                })}
              </View>
            </FadeSlideIn>
          </>
        ) : null}
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1 },
  content: { paddingHorizontal: 18, paddingTop: 10, gap: 14 },
  heroCard: {
    borderRadius: radius.hero,
    borderCurve: 'continuous',
    padding: 20,
    overflow: 'hidden',
    gap: 14,
  },
  heroTopRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  heroDate: { fontSize: 12.5, color: 'rgba(255,255,255,0.72)' },
  heroCond: { fontSize: 18, color: '#FFFFFF', marginTop: 1 },
  listenBtn: {
    width: 40,
    height: 40,
    borderRadius: 20,
    backgroundColor: 'rgba(255,255,255,0.92)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  tempRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  tempLeft: { gap: 2 },
  tempBig: {
    fontSize: 56,
    lineHeight: 60,
    color: '#FFFFFF',
    letterSpacing: -2,
  },
  tempRange: {
    fontSize: 13,
    color: 'rgba(255,255,255,0.78)',
  },
  glassStrip: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 8,
    backgroundColor: 'rgba(255,255,255,0.12)',
    borderRadius: radius.input,
    borderCurve: 'continuous',
    paddingHorizontal: 12,
    paddingVertical: 10,
  },
  verdictDot: {
    width: 8,
    height: 8,
    borderRadius: 4,
    marginTop: 5,
  },
  advisoryText: {
    flex: 1,
    fontSize: 13,
    lineHeight: 18,
    color: '#FFFFFF',
  },
  metricGrid: {
    flexDirection: 'row',
    gap: 10,
  },
  metricTile: {
    flex: 1,
    borderRadius: radius.card,
    borderCurve: 'continuous',
    padding: 13,
    alignItems: 'center',
    gap: 5,
  },
  metricIcon: {
    width: 32,
    height: 32,
    borderRadius: radius.tag,
    borderCurve: 'continuous',
    alignItems: 'center',
    justifyContent: 'center',
  },
  metricVal: { fontSize: 18 },
  metricLbl: { fontSize: 11, textAlign: 'center' },
  forecastCard: {
    borderRadius: radius.xl,
    borderCurve: 'continuous',
    paddingHorizontal: 16,
    paddingVertical: 6,
  },
  dayRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    paddingVertical: 13,
  },
  dayCol: { width: 58 },
  dayName: { fontSize: 13.5 },
  dayDate: { fontSize: 11 },
  barWrap: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  tMin: { width: 26, fontSize: 12, textAlign: 'right' },
  tMax: { width: 26, fontSize: 12.5 },
  barTrack: {
    flex: 1,
    height: 6,
    borderRadius: 3,
    position: 'relative',
    overflow: 'hidden',
  },
  barFill: {
    position: 'absolute',
    top: 0,
    bottom: 0,
    borderRadius: 3,
  },
  rightCol: {
    width: 50,
    alignItems: 'flex-end',
    gap: 3,
  },
  rainPct: { fontSize: 11 },
  sprayBadge: {
    paddingHorizontal: 7,
    paddingVertical: 2,
    borderRadius: radius.tag,
    borderCurve: 'continuous',
  },
  sprayBadgeText: { fontSize: 10 },
  errorCard: {
    marginTop: 20,
    borderRadius: radius.xl,
    padding: 28,
    alignItems: 'center',
    gap: 12,
  },
  errorTitle: { fontSize: 16, textAlign: 'center' },
  retryBtn: {
    paddingHorizontal: 20,
    paddingVertical: 11,
    borderRadius: radius.pill,
  },
  retryText: { color: '#FFFFFF', fontSize: 14 },
});
