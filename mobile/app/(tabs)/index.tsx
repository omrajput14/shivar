import React, { useCallback, useState } from 'react';
import { Pressable, RefreshControl, ScrollView, StyleSheet, Text, View } from 'react-native';
import { useFocusEffect, useRouter } from 'expo-router';
import { useQuery } from '@tanstack/react-query';
import { Ionicons } from '@expo/vector-icons';
import * as Haptics from 'expo-haptics';
import { AppHeader } from '../../components/AppHeader';
import { FadeSlideIn } from '../../components/FadeSlideIn';
import { PressScale } from '../../components/PressScale';
import { PriceRangeBar } from '../../components/PriceRangeBar';
import { SkeletonCard } from '../../components/SkeletonCard';
import {
  fetchMandi,
  fetchWeather,
  formatInr,
  localizedMarket,
  speakAloud,
} from '../../lib/api';
import { LANG_LOCALE, useSettings } from '../../lib/i18n';
import { FarmPlot, formatCompactInr, loadPlots, SCHEDULES } from '../../lib/plannerData';
import { Crop, CROPS, MandiRecord } from '../../lib/types';
import {
  cardShadow,
  DOCK_CLEARANCE,
  fontFor,
  hitSlop,
  numFont,
  radius,
  tabularNums,
  useTheme,
} from '../../theme/tokens';

const STORAGE_KEY_PLOTS = 'km_farm_plots_v1';

interface SavedPlotSummary {
  id: string;
  crop: string;
  name: string;
  sowingTs: number;
  doneKeys: string[];
}

const CROP_TOTAL_DAYS: Record<string, number> = {
  banana: 270,
  onion: 120,
  tomato: 90,
  cotton: 140,
  maize: 105,
};

const CROP_STAGE_COUNT: Record<string, number> = {
  banana: 4,
  onion: 4,
  tomato: 3,
  cotton: 3,
  maize: 3,
};

function weatherGlyph(code: number): React.ComponentProps<typeof Ionicons>['name'] {
  if (code >= 95) return 'thunderstorm';
  if (code >= 61) return 'rainy';
  if (code >= 51) return 'rainy-outline';
  if (code >= 2) return 'partly-sunny';
  return 'sunny';
}

function nearestRecord(records: MandiRecord[] | undefined): MandiRecord | null {
  if (!records || !records.length) return null;
  const fresh = records.filter((r) => !r.stale && r.distance_km != null);
  const pool = fresh.length ? fresh : records;
  return pool
    .slice()
    .sort((a, b) => (a.distance_km ?? 9999) - (b.distance_km ?? 9999) || b.modal - a.modal)[0];
}

export default function HomeScreen() {
  const colors = useTheme();
  const router = useRouter();
  const { lang, setCrop, t } = useSettings();
  const locale = LANG_LOCALE[lang];
  const [plot, setPlot] = useState<FarmPlot | null>(null);

  const weatherQ = useQuery({
    queryKey: ['weather', lang],
    queryFn: () => fetchWeather(lang),
  });
  const bananaQ = useQuery({ queryKey: ['mandi', 'banana'], queryFn: () => fetchMandi('banana') });
  const onionQ = useQuery({ queryKey: ['mandi', 'onion'], queryFn: () => fetchMandi('onion') });
  const tomatoQ = useQuery({ queryKey: ['mandi', 'tomato'], queryFn: () => fetchMandi('tomato') });

  useFocusEffect(
    useCallback(() => {
      loadPlots()
        .then((list) => setPlot(list.length > 0 ? list[0] : null))
        .catch(() => setPlot(null));
    }, [])
  );

  const isRefreshing =
    weatherQ.isRefetching || bananaQ.isRefetching || onionQ.isRefetching || tomatoQ.isRefetching;

  const refreshAll = () => {
    void Promise.all([
      weatherQ.refetch(),
      bananaQ.refetch(),
      onionQ.refetch(),
      tomatoQ.refetch(),
    ]);
  };

  const hour = new Date().getHours();
  const greeting =
    hour < 12 ? t.greetingMorning : hour < 17 ? t.greetingAfternoon : t.greetingEvening;
  const dateLine = new Date().toLocaleDateString(locale, {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
  });

  const today = weatherQ.data?.days?.[0];
  const sprayOk = today ? today.spray_status === 'ok' : true;
  const conditionLabel = !today
    ? t.weatherClear
    : today.rain_prob_pct >= 50 || today.weather_code >= 51
    ? t.weatherRain
    : today.temp_max >= 37
    ? t.weatherHot
    : today.weather_code >= 2
    ? t.weatherCloudy
    : t.weatherClear;

  const tickerQueries: Record<Crop, MandiRecord | null> = {
    banana: nearestRecord(bananaQ.data?.records),
    onion: nearestRecord(onionQ.data?.records),
    tomato: nearestRecord(tomatoQ.data?.records),
  };

  const openCropMarkets = (c: Crop) => {
    Haptics.selectionAsync().catch(() => {});
    setCrop(c);
    router.navigate('/markets');
  };

  const speakBriefing = () => {
    if (!today) return;
    const text = `${greeting}. ${t.weatherLoc}. ${Math.round(today.temp_max)} °C, ${conditionLabel}. ${
      sprayOk ? t.sprayOkLong : t.sprayAvoidLong
    }. ${today.advisory}`;
    speakAloud(text, lang);
  };

  const plotAge = plot ? Math.max(0, Math.floor((Date.now() - plot.sowingTs) / 86400_000)) : 0;
  const plotTotal = plot ? SCHEDULES[plot.crop][SCHEDULES[plot.crop].length - 1].toDay : 120;
  const plotStages = plot ? SCHEDULES[plot.crop].length : 4;
  const plotSpent = plot ? plot.logs.reduce((acc, l) => acc + (l.costInr || 0), 0) : 0;
  const plotPending = plot ? plot.customTasks.filter((tk) => !tk.done).length : 0;
  const plotPct = Math.min(1, Math.max(0.05, plotAge / plotTotal));
  const filledNodes = Math.min(plotStages, Math.max(1, Math.round(plotPct * plotStages)));

  return (
    <View style={[styles.screen, { backgroundColor: colors.bg }]}>
      <AppHeader title={greeting} subtitle={dateLine} />

      <ScrollView
        contentContainerStyle={[styles.content, { paddingBottom: DOCK_CLEARANCE }]}
        showsVerticalScrollIndicator={false}
        refreshControl={
          <RefreshControl
            refreshing={isRefreshing}
            onRefresh={refreshAll}
            tintColor={colors.accent}
            colors={[colors.accent]}
          />
        }
      >
        {/* 1. Obsidian Atmospheric Field Briefing Card */}
        <FadeSlideIn index={0}>
          {weatherQ.isLoading && !today ? (
            <SkeletonCard height={164} />
          ) : (
            <Pressable
              onPress={() => router.navigate('/weather')}
              style={({ pressed }) => [
                styles.heroCard,
                {
                  backgroundColor: colors.obsidian,
                  borderColor: colors.obsidianBorder,
                  opacity: pressed ? 0.94 : 1,
                },
              ]}
            >
              <View style={styles.heroTop}>
                <View style={styles.heroTempCol}>
                  <Text selectable style={[styles.heroTemp, tabularNums, { fontFamily: numFont.bold }]}>
                    {today ? `${Math.round(today.temp_max)}°` : '—'}
                  </Text>
                  <View style={styles.heroCondWrap}>
                    <Text
                      style={[styles.heroCond, { fontFamily: fontFor(lang, 'semibold') }]}
                      numberOfLines={1}
                    >
                      {conditionLabel}
                    </Text>
                    {today ? (
                      <Text style={[styles.heroRange, tabularNums, { fontFamily: numFont.medium }]}>
                        {Math.round(today.temp_min)}° / {Math.round(today.temp_max)}°C
                      </Text>
                    ) : null}
                  </View>
                </View>

                <View style={styles.heroRightCol}>
                  {today ? (
                    <PressScale
                      haptic
                      onPress={speakBriefing}
                      style={styles.heroAudioBtn}
                    >
                      <Ionicons name="volume-medium" size={18} color="#FFFFFF" />
                    </PressScale>
                  ) : null}
                  <Ionicons
                    name={today ? weatherGlyph(today.weather_code) : 'partly-sunny'}
                    size={38}
                    color={sprayOk ? '#FCD34D' : '#FBBF24'}
                  />
                </View>
              </View>

              <View style={[styles.heroDivider, { backgroundColor: colors.obsidianBorder }]} />

              <View style={styles.heroBottom}>
                <View style={styles.sprayStatusRow}>
                  <View
                    style={[
                      styles.statusDot,
                      { backgroundColor: sprayOk ? '#2DD4BF' : '#FBBF24' },
                    ]}
                  />
                  <Text
                    style={[styles.sprayVerdict, { fontFamily: fontFor(lang, 'semibold') }]}
                    numberOfLines={1}
                  >
                    {sprayOk ? t.sprayOkLong : t.sprayAvoidLong}
                  </Text>
                </View>
                {today ? (
                  <View style={styles.heroMiniMetrics}>
                    <Text style={[styles.heroMiniText, tabularNums, { fontFamily: numFont.semibold }]}>
                      {today.rain_prob_pct}% · {Math.round(today.wind_max_kmh)} km/h
                    </Text>
                    <Ionicons name="chevron-forward" size={14} color={colors.obsidianMuted} />
                  </View>
                ) : null}
              </View>
            </Pressable>
          )}
        </FadeSlideIn>

        {/* 2. Horizontal Swipeable Mandi Ticker Strip */}
        <FadeSlideIn index={1} style={styles.section}>
          <View style={styles.sectionHeader}>
            <Text
              style={[
                styles.sectionTitle,
                { fontFamily: fontFor(lang, 'bold'), color: colors.text },
              ]}
            >
              {t.homeMandiSection}
            </Text>
            <Pressable
              hitSlop={hitSlop}
              onPress={() => router.navigate('/markets')}
              style={styles.seeAllBtn}
            >
              <Text
                style={[
                  styles.seeAllText,
                  { fontFamily: fontFor(lang, 'semibold'), color: colors.accent },
                ]}
              >
                {t.seeAll}
              </Text>
              <Ionicons name="arrow-forward" size={14} color={colors.accent} />
            </Pressable>
          </View>

          <ScrollView
            horizontal
            showsHorizontalScrollIndicator={false}
            contentContainerStyle={styles.tickerScroll}
          >
            {CROPS.map((c) => {
              const rec = tickerQueries[c];
              const tr = rec?.trend_pct;
              const trPos = tr != null && tr > 0;
              const trNeg = tr != null && tr < 0;
              return (
                <PressScale
                  key={c}
                  haptic
                  onPress={() => openCropMarkets(c)}
                  style={[
                    styles.tickerCard,
                    { backgroundColor: colors.surface },
                    cardShadow(colors.isDark),
                  ]}
                >
                  <View style={styles.tickerTop}>
                    <View style={[styles.cropChip, { backgroundColor: colors.accentTint }]}>
                      <Text
                        style={[
                          styles.cropChipText,
                          { fontFamily: fontFor(lang, 'bold'), color: colors.accent },
                        ]}
                      >
                        {t.crops[c]}
                      </Text>
                    </View>
                    {rec?.distance_km != null ? (
                      <Text
                        style={[
                          styles.tickerDist,
                          tabularNums,
                          { fontFamily: numFont.semibold, color: colors.textMuted },
                        ]}
                      >
                        {rec.distance_km} km
                      </Text>
                    ) : null}
                  </View>

                  <Text
                    style={[
                      styles.tickerMarket,
                      { fontFamily: fontFor(lang, 'semibold'), color: colors.textMuted },
                    ]}
                    numberOfLines={1}
                  >
                    {rec ? localizedMarket(rec, lang) : '—'}
                  </Text>

                  <View style={styles.tickerPriceRow}>
                    <Text
                      selectable
                      style={[
                        styles.tickerPrice,
                        tabularNums,
                        { fontFamily: numFont.extrabold, color: colors.text },
                      ]}
                    >
                      {rec ? formatInr(rec.modal) : '—'}
                    </Text>
                    {tr != null ? (
                      <View
                        style={[
                          styles.trendPill,
                          {
                            backgroundColor: trNeg
                              ? colors.negBg
                              : trPos
                              ? colors.positiveBg
                              : colors.surfaceSubtle,
                          },
                        ]}
                      >
                        <Text
                          style={[
                            styles.trendText,
                            tabularNums,
                            {
                              fontFamily: numFont.bold,
                              color: trNeg
                                ? colors.neg
                                : trPos
                                ? colors.positive
                                : colors.textMuted,
                            },
                          ]}
                        >
                          {tr > 0 ? `+${tr}%` : `${tr}%`}
                        </Text>
                      </View>
                    ) : null}
                  </View>

                  {rec ? (
                    <View style={styles.tickerRangeWrap}>
                      <PriceRangeBar
                        min={rec.min}
                        max={rec.max}
                        modal={rec.modal}
                        tintColor={colors.accent}
                      />
                      <View style={styles.tickerMinMax}>
                        <Text
                          style={[
                            styles.tickerSubNum,
                            tabularNums,
                            { fontFamily: numFont.medium, color: colors.textMuted },
                          ]}
                        >
                          {formatInr(rec.min)}
                        </Text>
                        <Text
                          style={[
                            styles.tickerSubNum,
                            tabularNums,
                            { fontFamily: numFont.medium, color: colors.textMuted },
                          ]}
                        >
                          ₹{(Number(rec.modal) / 100).toFixed(0)}/kg
                        </Text>
                        <Text
                          style={[
                            styles.tickerSubNum,
                            tabularNums,
                            { fontFamily: numFont.medium, color: colors.textMuted },
                          ]}
                        >
                          {formatInr(rec.max)}
                        </Text>
                      </View>
                    </View>
                  ) : null}
                </PressScale>
              );
            })}
          </ScrollView>
        </FadeSlideIn>

        {/* 3. Full-Bleed Tactile Terracotta Scan Action Card */}
        <FadeSlideIn index={2}>
          <PressScale
            haptic
            onPress={() => router.navigate('/scan')}
            style={[
              styles.scanCtaCard,
              {
                backgroundColor: colors.accent,
                borderColor: 'rgba(255,255,255,0.16)',
              },
            ]}
          >
            <View style={styles.scanCtaIcon}>
              <Ionicons name="scan" size={26} color="#FFFFFF" />
            </View>
            <View style={styles.scanCtaBody}>
              <Text
                style={[styles.scanCtaTitle, { fontFamily: fontFor(lang, 'extrabold') }]}
                numberOfLines={1}
              >
                {t.homeScanTitle}
              </Text>
              <Text
                style={[styles.scanCtaSub, { fontFamily: fontFor(lang, 'medium') }]}
                numberOfLines={2}
              >
                {t.homeScanSub}
              </Text>
            </View>
            <View style={styles.scanCtaArrow}>
              <Ionicons name="arrow-forward" size={18} color={colors.accent} />
            </View>
          </PressScale>
        </FadeSlideIn>

        {/* 4. Active Plot Spotlight (or 1-Tap Planner Starter) */}
        <FadeSlideIn index={3} style={styles.section}>
          <View style={styles.sectionHeader}>
            <Text
              style={[
                styles.sectionTitle,
                { fontFamily: fontFor(lang, 'bold'), color: colors.text },
              ]}
            >
              {t.homePlannerSection}
            </Text>
            <Pressable
              hitSlop={hitSlop}
              onPress={() => router.navigate('/planner')}
              style={styles.seeAllBtn}
            >
              <Text
                style={[
                  styles.seeAllText,
                  { fontFamily: fontFor(lang, 'semibold'), color: colors.accent },
                ]}
              >
                {t.seeAll}
              </Text>
              <Ionicons name="arrow-forward" size={14} color={colors.accent} />
            </Pressable>
          </View>

          <PressScale
            haptic
            onPress={() => router.navigate('/planner')}
            style={[
              styles.plotCard,
              { backgroundColor: colors.surface },
              cardShadow(colors.isDark),
            ]}
          >
            {plot ? (
              <>
                <View style={styles.plotTop}>
                  <View style={[styles.plotIconWrap, { backgroundColor: colors.positiveSoft }]}>
                    <Ionicons name="leaf" size={20} color={colors.positive} />
                  </View>
                  <View style={styles.plotInfo}>
                    <Text
                      style={[
                        styles.plotTitle,
                        { fontFamily: fontFor(lang, 'bold'), color: colors.text },
                      ]}
                      numberOfLines={1}
                    >
                      {plot.name}
                    </Text>
                    <Text
                      style={[
                        styles.plotMeta,
                        tabularNums,
                        { fontFamily: fontFor(lang, 'medium'), color: colors.textMuted },
                      ]}
                    >
                      {t.plannerCrops[plot.crop] ?? plot.crop} · {plot.acres} {t.acresUnit} · {plotAge}/{plotTotal}d
                      {plotSpent > 0 ? ` · ${formatCompactInr(plotSpent)}` : ''}
                      {plotPending > 0 ? ` · ${plotPending} ${t.pendingTasksShort}` : ''}
                    </Text>
                  </View>
                  <Ionicons name="chevron-forward" size={18} color={colors.textMuted} />
                </View>

                <View style={styles.stageDotsRow}>
                  {Array.from({ length: plotStages }).map((_, i) => (
                    <View
                      key={i}
                      style={[
                        styles.stageSeg,
                        {
                          backgroundColor:
                            i < filledNodes ? colors.positive : colors.surfaceSubtle,
                        },
                      ]}
                    />
                  ))}
                </View>
              </>
            ) : (
              <View style={styles.plotTop}>
                <View style={[styles.plotIconWrap, { backgroundColor: colors.accentTint }]}>
                  <Ionicons name="calendar-outline" size={20} color={colors.accent} />
                </View>
                <View style={styles.plotInfo}>
                  <Text
                    style={[
                      styles.plotTitle,
                      { fontFamily: fontFor(lang, 'bold'), color: colors.text },
                    ]}
                  >
                    {t.plannerEmptyTitle}
                  </Text>
                  <Text
                    style={[
                      styles.plotMeta,
                      { fontFamily: fontFor(lang, 'medium'), color: colors.textMuted },
                    ]}
                  >
                    {t.homeStartPlotSub}
                  </Text>
                </View>
                <View style={[styles.plusCircle, { backgroundColor: colors.obsidian }]}>
                  <Ionicons name="add" size={18} color="#FFFFFF" />
                </View>
              </View>
            )}
          </PressScale>
        </FadeSlideIn>
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1 },
  content: {
    paddingHorizontal: 18,
    paddingTop: 10,
    gap: 18,
  },
  heroCard: {
    borderRadius: radius.hero,
    borderCurve: 'continuous',
    borderWidth: StyleSheet.hairlineWidth,
    padding: 20,
    overflow: 'hidden',
    gap: 14,
  },
  heroTop: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 12,
  },
  heroTempCol: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    flex: 1,
  },
  heroTemp: {
    fontSize: 48,
    lineHeight: 52,
    color: '#FFFFFF',
    letterSpacing: -1.5,
  },
  heroCondWrap: {
    gap: 2,
    flexShrink: 1,
  },
  heroCond: {
    fontSize: 16,
    color: '#FFFFFF',
  },
  heroRange: {
    fontSize: 13,
    color: '#A1A6AE',
  },
  heroRightCol: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
  },
  heroAudioBtn: {
    width: 36,
    height: 36,
    borderRadius: 18,
    backgroundColor: 'rgba(255,255,255,0.12)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  heroDivider: {
    height: StyleSheet.hairlineWidth,
  },
  heroBottom: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 8,
  },
  sprayStatusRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 7,
    flex: 1,
  },
  statusDot: {
    width: 8,
    height: 8,
    borderRadius: 4,
  },
  sprayVerdict: {
    fontSize: 13,
    color: '#F8F8F6',
    flexShrink: 1,
  },
  heroMiniMetrics: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
  },
  heroMiniText: {
    fontSize: 12,
    color: '#A1A6AE',
  },
  section: { gap: 10 },
  sectionHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  sectionTitle: {
    fontSize: 17,
    letterSpacing: -0.2,
  },
  seeAllBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 3,
    paddingVertical: 2,
  },
  seeAllText: { fontSize: 13 },
  tickerScroll: {
    gap: 12,
    paddingRight: 8,
    paddingLeft: 1,
    paddingVertical: 6,
  },
  tickerCard: {
    width: 204,
    borderRadius: radius.xl,
    borderCurve: 'continuous',
    padding: 15,
    gap: 8,
  },
  tickerTop: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  cropChip: {
    paddingHorizontal: 9,
    paddingVertical: 3,
    borderRadius: radius.pill,
  },
  cropChipText: { fontSize: 11.5 },
  tickerDist: { fontSize: 11.5 },
  tickerMarket: { fontSize: 13 },
  tickerPriceRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 6,
  },
  tickerPrice: {
    fontSize: 23,
    letterSpacing: -0.6,
  },
  trendPill: {
    paddingHorizontal: 7,
    paddingVertical: 2,
    borderRadius: radius.pill,
  },
  trendText: { fontSize: 11 },
  tickerRangeWrap: { gap: 5, marginTop: 2 },
  tickerMinMax: {
    flexDirection: 'row',
    justifyContent: 'space-between',
  },
  tickerSubNum: { fontSize: 10.5 },
  scanCtaCard: {
    borderRadius: radius.xl,
    borderCurve: 'continuous',
    borderWidth: StyleSheet.hairlineWidth,
    padding: 18,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 14,
    overflow: 'hidden',
  },
  scanCtaIcon: {
    width: 50,
    height: 50,
    borderRadius: radius.card,
    borderCurve: 'continuous',
    backgroundColor: 'rgba(255,255,255,0.18)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  scanCtaBody: {
    flex: 1,
    gap: 2,
  },
  scanCtaTitle: {
    fontSize: 18,
    color: '#FFFFFF',
    letterSpacing: -0.3,
  },
  scanCtaSub: {
    fontSize: 12.5,
    color: 'rgba(255,255,255,0.88)',
    lineHeight: 17,
  },
  scanCtaArrow: {
    width: 34,
    height: 34,
    borderRadius: 17,
    backgroundColor: '#FFFFFF',
    alignItems: 'center',
    justifyContent: 'center',
  },
  plotCard: {
    borderRadius: radius.xl,
    borderCurve: 'continuous',
    padding: 16,
    gap: 12,
  },
  plotTop: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
  },
  plotIconWrap: {
    width: 44,
    height: 44,
    borderRadius: radius.input,
    borderCurve: 'continuous',
    alignItems: 'center',
    justifyContent: 'center',
  },
  plotInfo: { flex: 1, gap: 2 },
  plotTitle: { fontSize: 16 },
  plotMeta: { fontSize: 12.5 },
  stageDotsRow: {
    flexDirection: 'row',
    gap: 6,
  },
  stageSeg: {
    flex: 1,
    height: 6,
    borderRadius: 3,
  },
  plusCircle: {
    width: 34,
    height: 34,
    borderRadius: 17,
    alignItems: 'center',
    justifyContent: 'center',
  },
});
