import React from 'react';
import { RefreshControl, ScrollView, StyleSheet, Text, View } from 'react-native';
import { useQuery } from '@tanstack/react-query';
import { Ionicons } from '@expo/vector-icons';
import { AppHeader } from '../../components/AppHeader';
import { PressScale } from '../../components/PressScale';
import { SkeletonCard } from '../../components/SkeletonCard';
import { fetchWeather, speakAloud } from '../../lib/api';
import { LANG_LOCALE, useSettings } from '../../lib/i18n';
import { radius, tabularNums, useTheme } from '../../theme/tokens';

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

  const speakForecast = () => {
    if (!today) return;
    const msg = `${t.weatherLoc}. ${t.today} ${Math.round(today.temp_min)} ${t.rangeTo} ${Math.round(today.temp_max)} °C. ${t.rain} ${today.rain_prob_pct}%. ${today.advisory}`;
    speakAloud(msg, lang);
  };

  return (
    <View style={[styles.screen, { backgroundColor: colors.bg }]}>
      <AppHeader />

      <ScrollView
        contentContainerStyle={styles.content}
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
            <SkeletonCard height={190} />
            <SkeletonCard height={68} />
            <SkeletonCard height={68} />
            <SkeletonCard height={68} />
            <SkeletonCard height={68} />
          </>
        ) : isError && !days.length ? (
          <View
            style={[
              styles.errorCard,
              { backgroundColor: colors.surface, borderColor: colors.border },
            ]}
          >
            <Ionicons name="cloud-offline-outline" size={38} color={colors.textMuted} />
            <Text style={[styles.errorTitle, { color: colors.text }]}>{t.networkError}</Text>
            <PressScale
              haptic
              onPress={() => refetch()}
              style={[styles.retryBtn, { backgroundColor: colors.accent }]}
            >
              <Text style={[styles.retryText, { color: colors.onAccent }]}>{t.retry}</Text>
            </PressScale>
          </View>
        ) : today ? (
          <>
            {data?.offline || data?.stale_cache ? (
              <View style={[styles.offlineBanner, { backgroundColor: colors.warnBg }]}>
                <Ionicons name="cloud-offline-outline" size={16} color={colors.warn} />
                <Text style={[styles.offlineText, { color: colors.warn }]}>{t.offlineSaved}</Text>
              </View>
            ) : null}

            {/* Hero Today Card */}
            <View
              style={[
                styles.heroCard,
                { backgroundColor: colors.surface, borderColor: colors.border },
              ]}
            >
              <View style={styles.heroTopRow}>
                <Text style={[styles.heroLoc, { color: colors.textMuted }]}>{t.weatherLoc}</Text>
                <Text style={[styles.heroDate, tabularNums, { color: colors.textMuted }]}>
                  {today.date}
                </Text>
              </View>

              <View style={styles.heroTempRow}>
                <Text style={[styles.tempBig, tabularNums, { color: colors.text }]}>
                  {Math.round(today.temp_max)}°
                  <Text style={[styles.tempSub, { color: colors.textMuted }]}>
                    {' '}
                    / {Math.round(today.temp_min)}°C
                  </Text>
                </Text>

                <View style={styles.heroMetrics}>
                  <View style={styles.metricCol}>
                    <Text style={[styles.metricLabel, { color: colors.textMuted }]}>{t.rain}</Text>
                    <Text style={[styles.metricVal, tabularNums, { color: colors.text }]}>
                      {today.rain_prob_pct}%
                    </Text>
                  </View>
                  <View style={styles.metricCol}>
                    <Text style={[styles.metricLabel, { color: colors.textMuted }]}>{t.wind}</Text>
                    <Text style={[styles.metricVal, tabularNums, { color: colors.text }]}>
                      {Math.round(today.wind_max_kmh)} km/h
                    </Text>
                  </View>
                </View>
              </View>

              <View
                style={[
                  styles.sprayBanner,
                  {
                    backgroundColor:
                      today.spray_status === 'ok' ? colors.accentTint : colors.warnBg,
                  },
                ]}
              >
                <Ionicons
                  name={today.spray_status === 'ok' ? 'checkmark-circle' : 'warning'}
                  size={20}
                  color={today.spray_status === 'ok' ? colors.accent : colors.warn}
                />
                <Text
                  style={[
                    styles.sprayText,
                    { color: today.spray_status === 'ok' ? colors.accent : colors.warn },
                  ]}
                >
                  {today.advisory}
                </Text>
              </View>

              <View style={styles.heroFooter}>
                <Text style={[styles.heroTitle, { color: colors.textMuted }]}>
                  {t.weatherTitle}
                </Text>
                <PressScale
                  haptic
                  onPress={speakForecast}
                  style={[
                    styles.listenBtn,
                    { backgroundColor: colors.surfaceSubtle, borderColor: colors.border },
                  ]}
                >
                  <Ionicons name="volume-medium" size={16} color={colors.text} />
                  <Text style={[styles.listenLabel, { color: colors.text }]}>{t.listen}</Text>
                </PressScale>
              </View>
            </View>

            {/* 7-Day Forecast List */}
            <View style={styles.dayList}>
              {days.map((d, i) => {
                const dt = new Date(`${d.date}T00:00:00`);
                const locale = LANG_LOCALE[lang];
                const dayLabel =
                  i === 0 ? t.today : dt.toLocaleDateString(locale, { weekday: 'short' });
                const shortDate = dt.toLocaleDateString(locale, { day: 'numeric', month: 'short' });
                const leftPct = ((d.temp_min - minAll) / span) * 100;
                const widthPct = Math.max(10, ((d.temp_max - d.temp_min) / span) * 100);
                const ok = d.spray_status === 'ok';

                return (
                  <View
                    key={d.date}
                    style={[
                      styles.dayRow,
                      { backgroundColor: colors.surface, borderColor: colors.border },
                    ]}
                  >
                    <View style={styles.dayDateCol}>
                      <Text style={[styles.dayName, { color: colors.text }]}>{dayLabel}</Text>
                      <Text style={[styles.daySub, tabularNums, { color: colors.textMuted }]}>
                        {shortDate}
                      </Text>
                    </View>

                    <View style={styles.barWrap}>
                      <Text style={[styles.tempMin, tabularNums, { color: colors.textMuted }]}>
                        {Math.round(d.temp_min)}°
                      </Text>
                      <View style={[styles.barTrack, { backgroundColor: colors.surfaceSubtle }]}>
                        <View
                          style={[
                            styles.barFill,
                            {
                              backgroundColor: colors.accent,
                              left: `${leftPct}%`,
                              width: `${widthPct}%`,
                            },
                          ]}
                        />
                      </View>
                      <Text style={[styles.tempMax, tabularNums, { color: colors.text }]}>
                        {Math.round(d.temp_max)}°
                      </Text>
                    </View>

                    <View style={styles.dayStatsCol}>
                      <Text style={[styles.rainTxt, tabularNums, { color: colors.textMuted }]}>
                        {d.rain_prob_pct}% · {d.rain_mm.toFixed(1)}mm
                      </Text>
                      <View
                        style={[
                          styles.sprayBadge,
                          { backgroundColor: ok ? colors.accentTint : colors.warnBg },
                        ]}
                      >
                        <Text
                          style={[
                            styles.sprayBadgeText,
                            { color: ok ? colors.accent : colors.warn },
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
          </>
        ) : null}
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: {
    flex: 1,
  },
  content: {
    padding: 16,
    gap: 12,
    paddingBottom: 28,
  },
  offlineBanner: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    padding: 10,
    borderRadius: radius.input,
    borderCurve: 'continuous',
  },
  offlineText: {
    fontSize: 12,
    fontWeight: '600',
  },
  heroCard: {
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: 1,
    padding: 18,
    gap: 14,
    boxShadow: '0 2px 10px rgba(26,25,22,0.06)',
  },
  heroTopRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 8,
  },
  heroLoc: {
    fontSize: 13,
    fontWeight: '600',
  },
  heroDate: {
    fontSize: 12,
    fontWeight: '600',
  },
  heroTempRow: {
    flexDirection: 'row',
    alignItems: 'flex-end',
    justifyContent: 'space-between',
    gap: 10,
  },
  tempBig: {
    fontSize: 40,
    fontWeight: '800',
    letterSpacing: -1,
    lineHeight: 46,
  },
  tempSub: {
    fontSize: 20,
    fontWeight: '600',
  },
  heroMetrics: {
    flexDirection: 'row',
    gap: 14,
  },
  metricCol: {
    alignItems: 'flex-end',
  },
  metricLabel: {
    fontSize: 12,
    fontWeight: '500',
  },
  metricVal: {
    fontSize: 15,
    fontWeight: '700',
  },
  sprayBanner: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    padding: 12,
    borderRadius: radius.input,
    borderCurve: 'continuous',
  },
  sprayText: {
    flex: 1,
    fontSize: 14,
    fontWeight: '700',
    lineHeight: 20,
  },
  heroFooter: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  heroTitle: {
    fontSize: 13,
    fontWeight: '600',
  },
  listenBtn: {
    minHeight: 40,
    paddingHorizontal: 14,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    borderWidth: 1,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  listenLabel: {
    fontSize: 13,
    fontWeight: '700',
  },
  dayList: {
    gap: 8,
  },
  dayRow: {
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: 1,
    paddingHorizontal: 14,
    paddingVertical: 12,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
  },
  dayDateCol: {
    width: 68,
  },
  dayName: {
    fontSize: 14,
    fontWeight: '700',
  },
  daySub: {
    fontSize: 12,
  },
  barWrap: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  tempMin: {
    fontSize: 13,
    fontWeight: '600',
    width: 28,
    textAlign: 'right',
  },
  tempMax: {
    fontSize: 13,
    fontWeight: '700',
    width: 28,
  },
  barTrack: {
    flex: 1,
    height: 6,
    borderRadius: radius.pill,
    overflow: 'hidden',
  },
  barFill: {
    position: 'absolute',
    top: 0,
    bottom: 0,
    borderRadius: radius.pill,
  },
  dayStatsCol: {
    alignItems: 'flex-end',
    gap: 4,
    minWidth: 74,
  },
  rainTxt: {
    fontSize: 11,
    fontWeight: '600',
  },
  sprayBadge: {
    paddingHorizontal: 8,
    paddingVertical: 2,
    borderRadius: radius.tag,
    borderCurve: 'continuous',
  },
  sprayBadgeText: {
    fontSize: 11,
    fontWeight: '700',
  },
  errorCard: {
    marginTop: 20,
    padding: 28,
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: 1,
    alignItems: 'center',
    gap: 12,
  },
  errorTitle: {
    fontSize: 15,
    fontWeight: '700',
    textAlign: 'center',
  },
  retryBtn: {
    minHeight: 46,
    paddingHorizontal: 22,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    alignItems: 'center',
    justifyContent: 'center',
  },
  retryText: {
    fontSize: 14,
    fontWeight: '700',
  },
});
