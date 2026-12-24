import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Pressable,
  RefreshControl,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { FlashList } from '@shopify/flash-list';
import { useQuery } from '@tanstack/react-query';
import { Ionicons } from '@expo/vector-icons';
import * as Haptics from 'expo-haptics';
import Animated, {
  useAnimatedStyle,
  useReducedMotion,
  useSharedValue,
  withSpring,
} from 'react-native-reanimated';
import { SNAP } from '../../theme/motion';
import { AppHeader } from '../../components/AppHeader';
import { MarketDetailSheet } from '../../components/MarketDetailSheet';
import { PressScale } from '../../components/PressScale';
import { PriceRangeBar } from '../../components/PriceRangeBar';
import { SkeletonCard } from '../../components/SkeletonCard';
import {
  fetchMandi,
  formatInr,
  localizedMarket,
  localizedState,
  localizedVariety,
  normalizeQuery,
  shareToWhatsApp,
} from '../../lib/api';
import { useSettings } from '../../lib/i18n';
import { CROPS, MandiRecord, SortMode } from '../../lib/types';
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

const PRIORITY_STATES = ['Maharashtra', 'Madhya Pradesh', 'Gujarat'] as const;

type ListRow =
  | { kind: 'header'; id: string; title: string; count: number }
  | { kind: 'item'; id: string; record: MandiRecord };

function CropSegmentedControl() {
  const colors = useTheme();
  const { lang, crop, setCrop, t } = useSettings();
  const [trackW, setTrackW] = useState(0);
  const activeIdx = Math.max(0, CROPS.indexOf(crop));
  const pillX = useSharedValue(0);
  const reduced = useReducedMotion();

  const innerW = Math.max(0, trackW - 6);
  const segW = innerW / CROPS.length;

  useEffect(() => {
    if (segW > 0) {
      pillX.set(reduced ? activeIdx * segW : withSpring(activeIdx * segW, SNAP));
    }
  }, [activeIdx, segW, pillX, reduced]);

  const indicatorStyle = useAnimatedStyle(() => ({
    transform: [{ translateX: pillX.get() }],
    width: segW,
  }));

  return (
    <View
      onLayout={(e) => setTrackW(e.nativeEvent.layout.width)}
      style={[styles.cropTrack, { backgroundColor: colors.surfaceSubtle }]}
    >
      {segW > 0 ? (
        <Animated.View
          style={[
            styles.cropIndicator,
            { backgroundColor: colors.surface },
            cardShadow(colors.isDark),
            indicatorStyle,
          ]}
        />
      ) : null}
      {CROPS.map((c) => {
        const active = c === crop;
        return (
          <Pressable
            key={c}
            onPress={() => {
              if (c !== crop) {
                Haptics.selectionAsync().catch(() => {});
                setCrop(c);
              }
            }}
            style={styles.cropTab}
          >
            <Text
              style={[
                styles.cropTabText,
                {
                  fontFamily: fontFor(lang, active ? 'bold' : 'medium'),
                  color: active ? colors.text : colors.textMuted,
                },
              ]}
            >
              {t.crops[c]}
            </Text>
          </Pressable>
        );
      })}
    </View>
  );
}

export default function MarketsScreen() {
  const colors = useTheme();
  const { lang, crop, t } = useSettings();

  const [sortMode, setSortMode] = useState<SortMode>('distance');
  const [stateFilter, setStateFilter] = useState<string>('');
  const [searchQuery, setSearchQuery] = useState<string>('');
  const [selected, setSelected] = useState<MandiRecord | null>(null);
  const inputRef = useRef<React.ComponentRef<typeof TextInput>>(null);

  useEffect(() => {
    setStateFilter('');
  }, [crop]);

  const { data, isLoading, isRefetching, isError, refetch } = useQuery({
    queryKey: ['mandi', crop],
    queryFn: () => fetchMandi(crop),
  });

  const allRecords = data?.records ?? [];

  const regionalStates = useMemo(() => {
    const present = new Set(allRecords.map((r) => r.state));
    return PRIORITY_STATES.filter((st) => present.has(st));
  }, [allRecords]);

  const { rows, filteredCount, bestNearby } = useMemo(() => {
    const q = normalizeQuery(searchQuery);
    const filtered = allRecords.filter((r) => {
      if (stateFilter && r.state !== stateFilter) return false;
      if (!q) return true;
      const hay = [
        r.market,
        r.market_en,
        r.market_hi,
        r.market_mr,
        r.district,
        r.state,
        r.state_hi,
        r.state_mr,
      ]
        .map(normalizeQuery)
        .join(' ');
      return hay.includes(q);
    });

    const sortFn = (a: MandiRecord, b: MandiRecord) => {
      if (sortMode === 'distance') {
        const da = a.distance_km == null ? 99999 : a.distance_km;
        const db = b.distance_km == null ? 99999 : b.distance_km;
        if (da !== db) return da - db;
        if (a.stale !== b.stale) return a.stale ? 1 : -1;
        return b.modal - a.modal;
      }
      if (a.stale !== b.stale) return a.stale ? 1 : -1;
      return b.modal - a.modal;
    };

    const flat: ListRow[] = [];
    if (sortMode === 'distance') {
      filtered
        .slice()
        .sort(sortFn)
        .forEach((r, idx) => {
          flat.push({
            kind: 'item',
            id: `${r.state}-${r.market}-${r.variety}-${idx}`,
            record: r,
          });
        });
    } else {
      const groups = new Map<string, MandiRecord[]>();
      filtered.forEach((r) => {
        const k = r.variety_key || 'Other';
        const arr = groups.get(k);
        if (arr) arr.push(r);
        else groups.set(k, [r]);
      });

      Array.from(groups.values())
        .sort((a, b) => b.length - a.length)
        .forEach((grp) => {
          const sorted = grp.slice().sort(sortFn);
          const first = sorted[0];
          flat.push({
            kind: 'header',
            id: `hdr-${first.variety_key}`,
            title: `${t.variety}: ${localizedVariety(first, lang)}`,
            count: sorted.length,
          });
          sorted.forEach((r, idx) => {
            flat.push({
              kind: 'item',
              id: `${r.state}-${r.market}-${r.variety}-${idx}`,
              record: r,
            });
          });
        });
    }

    const nearCandidates = allRecords
      .filter((r) => !r.stale && r.distance_km != null)
      .sort((a, b) => {
        const aBig = (a.arrival ?? 100) >= 50 ? 0 : 1;
        const bBig = (b.arrival ?? 100) >= 50 ? 0 : 1;
        if (aBig !== bBig) return aBig - bBig;
        return (a.distance_km ?? 999) - (b.distance_km ?? 999) || b.modal - a.modal;
      });

    return {
      rows: flat,
      filteredCount: filtered.length,
      bestNearby: nearCandidates[0] ?? allRecords[0] ?? null,
    };
  }, [allRecords, searchQuery, stateFilter, sortMode, lang, t.variety]);

  const clearFilters = () => {
    setSearchQuery('');
    setStateFilter('');
    inputRef.current?.clear();
  };

  const toggleSort = () => {
    Haptics.selectionAsync().catch(() => {});
    setSortMode((prev) => (prev === 'distance' ? 'price' : 'distance'));
  };

  const renderListHeader = () => (
    <View style={styles.listHeader}>
      {/* Regional filter pills */}
      <View style={styles.regionRowWrap}>
        <ScrollView
          horizontal
          showsHorizontalScrollIndicator={false}
          contentContainerStyle={styles.regionRow}
        >
          <Pressable
            hitSlop={hitSlop}
            onPress={() => {
              Haptics.selectionAsync().catch(() => {});
              setStateFilter('');
            }}
            style={[
              styles.regionChip,
              {
                backgroundColor: stateFilter === '' ? colors.obsidian : colors.surface,
              },
              stateFilter !== '' && cardShadow(colors.isDark),
            ]}
          >
            <Text
              style={[
                styles.regionChipText,
                {
                  fontFamily: fontFor(lang, 'semibold'),
                  color: stateFilter === '' ? '#FFFFFF' : colors.textMuted,
                },
              ]}
            >
              {t.allStatesShort}
            </Text>
          </Pressable>
          {regionalStates.map((st) => {
            const active = stateFilter === st;
            return (
              <Pressable
                key={st}
                hitSlop={hitSlop}
                onPress={() => {
                  Haptics.selectionAsync().catch(() => {});
                  setStateFilter(active ? '' : st);
                }}
                style={[
                  styles.regionChip,
                  {
                    backgroundColor: active ? colors.obsidian : colors.surface,
                  },
                  !active && cardShadow(colors.isDark),
                ]}
              >
                <Text
                  style={[
                    styles.regionChipText,
                    {
                      fontFamily: fontFor(lang, 'semibold'),
                      color: active ? '#FFFFFF' : colors.textMuted,
                    },
                  ]}
                >
                  {t.regionStates[st] ?? st}
                </Text>
              </Pressable>
            );
          })}
        </ScrollView>
        <View style={[styles.countPill, { backgroundColor: colors.surfaceSubtle }]}>
          <Text
            style={[
              styles.countBadge,
              tabularNums,
              { fontFamily: numFont.bold, color: colors.textMuted },
            ]}
          >
            {filteredCount}
          </Text>
        </View>
      </View>

      {data?.offline || data?.stale_cache ? (
        <View style={[styles.banner, { backgroundColor: colors.warnBg }]}>
          <Ionicons name="cloud-offline-outline" size={16} color={colors.warn} />
          <Text style={[styles.bannerText, { fontFamily: fontFor(lang, 'medium'), color: colors.warn }]}>
            {t.offlineSaved}
          </Text>
          <Pressable hitSlop={hitSlop} onPress={() => refetch()}>
            <Text style={[styles.bannerAction, { fontFamily: fontFor(lang, 'bold'), color: colors.warn }]}>
              {t.retry}
            </Text>
          </Pressable>
        </View>
      ) : null}

      {/* Featured Best Nearby — Obsidian Editorial Card */}
      {bestNearby && !searchQuery && !stateFilter ? (
        <Pressable
          onPress={() => setSelected(bestNearby)}
          style={({ pressed }) => [
            styles.featuredCard,
            { backgroundColor: colors.obsidian, opacity: pressed ? 0.94 : 1 },
          ]}
        >
          <View style={styles.featuredTop}>
            <View style={styles.featuredLeft}>
              <Text style={[styles.featuredEyebrow, { fontFamily: fontFor(lang, 'bold'), color: '#F59E0B' }]}>
                {t.bestNearby}
                {bestNearby.distance_km != null ? ` · ${bestNearby.distance_km} km` : ''}
              </Text>
              <Text
                style={[styles.featuredMarket, { fontFamily: fontFor(lang, 'bold') }]}
                numberOfLines={1}
              >
                {localizedMarket(bestNearby, lang)}
              </Text>
            </View>
            <PressScale
              haptic
              hitSlop={hitSlop}
              onPress={() => {
                const msg = [
                  `${t.shareTitle} — ${t.crops[crop]}`,
                  `${localizedMarket(bestNearby, lang)} (${localizedVariety(bestNearby, lang)}): ${formatInr(bestNearby.modal)}/qtl`,
                  `${t.min}–${t.max}: ${formatInr(bestNearby.min)}–${formatInr(bestNearby.max)}`,
                  bestNearby.distance_km != null
                    ? `${t.distance}: ${t.approx} ${bestNearby.distance_km} km`
                    : '',
                  'KrishiMitra',
                ]
                  .filter(Boolean)
                  .join('\n');
                shareToWhatsApp(msg);
              }}
              style={[styles.featuredShareBtn, { backgroundColor: colors.accent }]}
              accessibilityLabel={t.shareWhatsApp}
            >
              <Ionicons name="share-social" size={16} color="#FFFFFF" />
            </PressScale>
          </View>

          <View style={styles.featuredPriceRow}>
            <Text style={[styles.featuredPrice, tabularNums, { fontFamily: numFont.extrabold }]}>
              {formatInr(bestNearby.modal)}
            </Text>
            <Text style={[styles.featuredUnit, { fontFamily: fontFor(lang, 'medium') }]}>
              /qtl · ₹{(Number(bestNearby.modal) / 100).toFixed(1)}/kg
            </Text>
          </View>

          <View style={styles.featuredRangeWrap}>
            <PriceRangeBar
              min={bestNearby.min}
              max={bestNearby.max}
              modal={bestNearby.modal}
              onDark
            />
            <View style={styles.featuredRangeLabels}>
              <Text style={[styles.featuredRangeNum, tabularNums, { fontFamily: numFont.medium }]}>
                {t.min} {formatInr(bestNearby.min)}
              </Text>
              <Text style={[styles.featuredRangeNum, tabularNums, { fontFamily: numFont.medium }]}>
                {localizedVariety(bestNearby, lang)} · {bestNearby.date.slice(0, 5)}
              </Text>
              <Text style={[styles.featuredRangeNum, tabularNums, { fontFamily: numFont.medium }]}>
                {t.max} {formatInr(bestNearby.max)}
              </Text>
            </View>
          </View>
        </Pressable>
      ) : null}
    </View>
  );

  const renderItem = ({ item }: { item: ListRow }) => {
    if (item.kind === 'header') {
      return (
        <View style={styles.groupHeader}>
          <Text style={[styles.groupTitle, { fontFamily: fontFor(lang, 'bold'), color: colors.text }]}>
            {item.title}
          </Text>
          <View style={[styles.groupBadge, { backgroundColor: colors.surfaceSubtle }]}>
            <Text
              style={[
                styles.groupBadgeText,
                tabularNums,
                { fontFamily: numFont.bold, color: colors.textMuted },
              ]}
            >
              {item.count}
            </Text>
          </View>
        </View>
      );
    }

    const r = item.record;
    const isLowVol = r.arrival != null && r.arrival < 50;
    const tr = r.trend_pct;
    const trPos = tr != null && tr > 0;
    const trNeg = tr != null && tr < 0;

    return (
      <Pressable
        onPress={() => setSelected(r)}
        style={({ pressed }) => [
          styles.marketCard,
          { backgroundColor: pressed ? colors.surfaceSubtle : colors.surface },
          cardShadow(colors.isDark),
        ]}
      >
        <View style={styles.mcTop}>
          <View style={styles.mcNameWrap}>
            <Text
              style={[styles.mcName, { fontFamily: fontFor(lang, 'bold'), color: colors.text }]}
              numberOfLines={1}
            >
              {localizedMarket(r, lang)}
            </Text>
            <Text
              style={[
                styles.mcSub,
                tabularNums,
                { fontFamily: fontFor(lang, 'medium'), color: colors.textMuted },
              ]}
              numberOfLines={1}
            >
              {localizedState(r, lang)} · {localizedVariety(r, lang)}
            </Text>
          </View>
          <View style={styles.mcPriceWrap}>
            <Text
              selectable
              style={[
                styles.mcModal,
                tabularNums,
                { fontFamily: numFont.extrabold, color: colors.text },
              ]}
            >
              {formatInr(r.modal)}
            </Text>
            {tr != null ? (
              <Text
                style={[
                  styles.mcTrend,
                  tabularNums,
                  {
                    fontFamily: numFont.bold,
                    color: trNeg ? colors.neg : trPos ? colors.positive : colors.textMuted,
                  },
                ]}
              >
                {tr > 0 ? `+${tr}%` : tr < 0 ? `${tr}%` : '—'}
              </Text>
            ) : (
              <Text
                style={[
                  styles.mcTrend,
                  tabularNums,
                  { fontFamily: numFont.medium, color: colors.textMuted },
                ]}
              >
                ₹{(Number(r.modal) / 100).toFixed(1)}/kg
              </Text>
            )}
          </View>
        </View>

        <PriceRangeBar
          min={r.min}
          max={r.max}
          modal={r.modal}
          tintColor={trPos ? colors.positive : colors.accent}
        />

        <View style={styles.mcFooter}>
          <Text
            style={[
              styles.mcFooterText,
              tabularNums,
              { fontFamily: numFont.medium, color: colors.textMuted },
            ]}
          >
            {formatInr(r.min)} – {formatInr(r.max)}
          </Text>
          <View style={styles.mcTagsRight}>
            {r.distance_km != null ? (
              <View style={[styles.metaChip, { backgroundColor: colors.surfaceSubtle }]}>
                <Text
                  style={[
                    styles.metaChipText,
                    tabularNums,
                    { fontFamily: numFont.semibold, color: colors.text },
                  ]}
                >
                  {r.distance_km} km
                </Text>
              </View>
            ) : null}
            {r.arrival != null ? (
              <View
                style={[
                  styles.metaChip,
                  { backgroundColor: isLowVol ? colors.warnBg : colors.surfaceSubtle },
                ]}
              >
                <Text
                  style={[
                    styles.metaChipText,
                    tabularNums,
                    { fontFamily: numFont.semibold, color: isLowVol ? colors.warn : colors.textMuted },
                  ]}
                >
                  {Math.round(r.arrival).toLocaleString('en-IN')} {t.qtl}
                </Text>
              </View>
            ) : null}
            {r.stale ? (
              <View style={[styles.metaChip, { backgroundColor: colors.warnBg }]}>
                <Text
                  style={[
                    styles.metaChipText,
                    { fontFamily: fontFor(lang, 'bold'), color: colors.warn },
                  ]}
                >
                  {t.oldData}
                </Text>
              </View>
            ) : null}
          </View>
        </View>
      </Pressable>
    );
  };

  return (
    <View style={[styles.screen, { backgroundColor: colors.bg }]}>
      <AppHeader title={t.tabMarkets}>
        <CropSegmentedControl />

        <View style={styles.searchSortRow}>
          <View
            style={[
              styles.searchBox,
              { backgroundColor: colors.surface },
              cardShadow(colors.isDark),
            ]}
          >
            <Ionicons name="search" size={16} color={colors.textMuted} />
            <TextInput
              ref={inputRef}
              defaultValue={searchQuery}
              onChangeText={setSearchQuery}
              placeholder={t.searchPh}
              placeholderTextColor={colors.textMuted}
              returnKeyType="search"
              autoCorrect={false}
              style={[
                styles.searchInput,
                { fontFamily: fontFor(lang, 'medium'), color: colors.text },
              ]}
            />
            {searchQuery.length > 0 ? (
              <Pressable
                hitSlop={hitSlop}
                onPress={() => {
                  setSearchQuery('');
                  inputRef.current?.clear();
                }}
                accessibilityLabel={t.clearSearch}
              >
                <Ionicons name="close-circle" size={17} color={colors.textMuted} />
              </Pressable>
            ) : null}
          </View>

          <PressScale
            haptic
            onPress={toggleSort}
            style={[
              styles.sortToggle,
              { backgroundColor: colors.obsidian },
            ]}
          >
            <Ionicons
              name={sortMode === 'distance' ? 'location-outline' : 'trending-up-outline'}
              size={15}
              color="#F59E0B"
            />
            <Text
              style={[styles.sortToggleText, { fontFamily: fontFor(lang, 'bold') }]}
              numberOfLines={1}
            >
              {sortMode === 'distance' ? t.sortDistance : t.sortPrice}
            </Text>
          </PressScale>
        </View>
      </AppHeader>

      {isLoading ? (
        <ScrollView contentContainerStyle={styles.skeletonContainer}>
          <SkeletonCard height={126} />
          <SkeletonCard height={106} />
          <SkeletonCard height={106} />
          <SkeletonCard height={106} />
        </ScrollView>
      ) : isError && !allRecords.length ? (
        <ScrollView contentContainerStyle={styles.skeletonContainer}>
          <View style={[styles.emptyState, { backgroundColor: colors.surface }, cardShadow(colors.isDark)]}>
            <Ionicons name="cloud-offline-outline" size={38} color={colors.textMuted} />
            <Text style={[styles.emptyTitle, { fontFamily: fontFor(lang, 'bold'), color: colors.text }]}>
              {t.networkError}
            </Text>
            <PressScale
              haptic
              onPress={() => refetch()}
              style={[styles.emptyBtn, { backgroundColor: colors.accent }]}
            >
              <Text style={[styles.emptyBtnText, { fontFamily: fontFor(lang, 'bold') }]}>
                {t.retry}
              </Text>
            </PressScale>
          </View>
        </ScrollView>
      ) : (
        <FlashList
          data={rows}
          keyExtractor={(item) => item.id}
          getItemType={(item) => item.kind}
          renderItem={renderItem}
          ListHeaderComponent={renderListHeader}
          contentContainerStyle={{ paddingHorizontal: 18, paddingBottom: DOCK_CLEARANCE }}
          keyboardShouldPersistTaps="handled"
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
          ListEmptyComponent={
            <View style={[styles.emptyState, { backgroundColor: colors.surface }, cardShadow(colors.isDark)]}>
              <Ionicons name="search-outline" size={38} color={colors.textMuted} />
              <Text style={[styles.emptyTitle, { fontFamily: fontFor(lang, 'bold'), color: colors.text }]}>
                {t.emptyTitle}
              </Text>
              <Text style={[styles.emptyDesc, { fontFamily: fontFor(lang, 'regular'), color: colors.textMuted }]}>
                {t.emptyDesc}
              </Text>
              <PressScale
                haptic
                onPress={clearFilters}
                style={[styles.emptyBtn, { backgroundColor: colors.accent }]}
              >
                <Text style={[styles.emptyBtnText, { fontFamily: fontFor(lang, 'bold') }]}>
                  {t.clearFilter}
                </Text>
              </PressScale>
            </View>
          }
        />
      )}

      <MarketDetailSheet record={selected} onClose={() => setSelected(null)} />
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1 },
  cropTrack: {
    flexDirection: 'row',
    padding: 3,
    borderRadius: radius.pill,
    position: 'relative',
  },
  cropIndicator: {
    position: 'absolute',
    top: 3,
    bottom: 3,
    left: 3,
    borderRadius: radius.pill,
  },
  cropTab: {
    flex: 1,
    minHeight: 36,
    borderRadius: radius.pill,
    alignItems: 'center',
    justifyContent: 'center',
  },
  cropTabText: { fontSize: 13.5 },
  searchSortRow: {
    flexDirection: 'row',
    gap: 8,
    alignItems: 'center',
  },
  searchBox: {
    flex: 1,
    minHeight: 44,
    borderRadius: radius.input,
    borderCurve: 'continuous',
    paddingHorizontal: 13,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  searchInput: {
    flex: 1,
    fontSize: 13.5,
    paddingVertical: 8,
  },
  sortToggle: {
    minHeight: 44,
    paddingHorizontal: 13,
    borderRadius: radius.input,
    borderCurve: 'continuous',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  sortToggleText: {
    fontSize: 12.5,
    color: '#FFFFFF',
  },
  listHeader: {
    paddingTop: 8,
    paddingBottom: 8,
    gap: 12,
  },
  regionRowWrap: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  regionRow: {
    gap: 7,
    paddingVertical: 2,
  },
  regionChip: {
    minHeight: 36,
    paddingHorizontal: 13,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    alignItems: 'center',
    justifyContent: 'center',
  },
  regionChipText: { fontSize: 12.5 },
  countPill: {
    paddingHorizontal: 9,
    paddingVertical: 5,
    borderRadius: radius.pill,
  },
  countBadge: { fontSize: 11.5 },
  banner: {
    borderRadius: radius.input,
    paddingHorizontal: 12,
    paddingVertical: 9,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  bannerText: { flex: 1, fontSize: 12.5 },
  bannerAction: { fontSize: 12.5 },
  featuredCard: {
    borderRadius: radius.xl,
    borderCurve: 'continuous',
    padding: 18,
    gap: 12,
  },
  featuredTop: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    justifyContent: 'space-between',
    gap: 10,
  },
  featuredLeft: { flex: 1, gap: 2 },
  featuredEyebrow: {
    fontSize: 11.5,
    letterSpacing: 0.2,
  },
  featuredMarket: {
    fontSize: 20,
    color: '#FFFFFF',
    letterSpacing: -0.3,
  },
  featuredShareBtn: {
    width: 38,
    height: 38,
    borderRadius: 19,
    alignItems: 'center',
    justifyContent: 'center',
  },
  featuredPriceRow: {
    flexDirection: 'row',
    alignItems: 'baseline',
    gap: 8,
  },
  featuredPrice: {
    fontSize: 32,
    lineHeight: 36,
    color: '#FFFFFF',
    letterSpacing: -0.8,
  },
  featuredUnit: {
    fontSize: 13,
    color: '#A1A6AE',
  },
  featuredRangeWrap: { gap: 6 },
  featuredRangeLabels: {
    flexDirection: 'row',
    justifyContent: 'space-between',
  },
  featuredRangeNum: { fontSize: 11, color: '#A1A6AE' },
  groupHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginTop: 8,
    marginBottom: 8,
    paddingHorizontal: 2,
  },
  groupTitle: { fontSize: 14 },
  groupBadge: {
    paddingHorizontal: 8,
    paddingVertical: 2,
    borderRadius: radius.pill,
  },
  groupBadgeText: { fontSize: 11.5 },
  marketCard: {
    borderRadius: radius.card,
    borderCurve: 'continuous',
    padding: 15,
    gap: 10,
    marginBottom: 10,
  },
  mcTop: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    justifyContent: 'space-between',
    gap: 10,
  },
  mcNameWrap: { flex: 1, gap: 2 },
  mcName: { fontSize: 16, letterSpacing: -0.2 },
  mcSub: { fontSize: 12 },
  mcPriceWrap: { alignItems: 'flex-end', gap: 1 },
  mcModal: { fontSize: 19, letterSpacing: -0.4 },
  mcTrend: { fontSize: 11.5 },
  mcFooter: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 8,
  },
  mcFooterText: { fontSize: 11.5 },
  mcTagsRight: { flexDirection: 'row', gap: 5, alignItems: 'center' },
  metaChip: {
    paddingHorizontal: 7,
    paddingVertical: 2,
    borderRadius: radius.tag,
  },
  metaChipText: { fontSize: 10.5 },
  skeletonContainer: {
    paddingHorizontal: 18,
    paddingTop: 12,
    gap: 10,
    paddingBottom: DOCK_CLEARANCE,
  },
  emptyState: {
    marginTop: 24,
    borderRadius: radius.xl,
    padding: 28,
    alignItems: 'center',
    gap: 10,
  },
  emptyTitle: { fontSize: 16, textAlign: 'center' },
  emptyDesc: { fontSize: 13.5, textAlign: 'center', lineHeight: 19 },
  emptyBtn: {
    marginTop: 6,
    paddingHorizontal: 18,
    paddingVertical: 11,
    borderRadius: radius.pill,
  },
  emptyBtnText: { color: '#FFFFFF', fontSize: 13.5 },
});
