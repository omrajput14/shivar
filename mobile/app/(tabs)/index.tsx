import React, { useMemo, useRef, useState } from 'react';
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
import { AppHeader } from '../../components/AppHeader';
import { MarketDetailSheet } from '../../components/MarketDetailSheet';
import { PressScale } from '../../components/PressScale';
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
import { radius, tabularNums, useTheme } from '../../theme/tokens';

type ListRow =
  | { kind: 'header'; id: string; title: string; count: number }
  | { kind: 'item'; id: string; record: MandiRecord };

export default function MarketsScreen() {
  const colors = useTheme();
  const { lang, crop, setCrop, t } = useSettings();

  const [sortMode, setSortMode] = useState<SortMode>('distance');
  const [stateFilter, setStateFilter] = useState<string>('');
  const [searchQuery, setSearchQuery] = useState<string>('');
  const [selected, setSelected] = useState<MandiRecord | null>(null);
  const inputRef = useRef<React.ComponentRef<typeof TextInput>>(null);

  const { data, isLoading, isRefetching, isError, refetch } = useQuery({
    queryKey: ['mandi', crop],
    queryFn: () => fetchMandi(crop),
  });

  const allRecords = data?.records ?? [];

  // Unique states for filter chips
  const stateOptions = useMemo(() => {
    const map = new Map<string, string>();
    allRecords.forEach((r) => {
      if (r.state && !map.has(r.state)) {
        map.set(r.state, localizedState(r, lang));
      }
    });
    return Array.from(map.entries()).sort((a, b) => a[1].localeCompare(b[1]));
  }, [allRecords, lang]);

  // Filtered + variety-grouped rows for FlashList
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

    const groups = new Map<string, MandiRecord[]>();
    filtered.forEach((r) => {
      const k = r.variety_key || 'Other';
      const arr = groups.get(k);
      if (arr) arr.push(r);
      else groups.set(k, [r]);
    });

    const sortFn = (a: MandiRecord, b: MandiRecord) => {
      if (sortMode === 'distance') {
        const da = a.distance_km == null ? 99999 : a.distance_km;
        const db = b.distance_km == null ? 99999 : b.distance_km;
        if (da !== db) return da - db;
      }
      if (a.stale !== b.stale) return a.stale ? 1 : -1;
      return b.modal - a.modal;
    };

    const flat: ListRow[] = [];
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

    // Best nearby high-volume fresh market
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

  const renderHeader = () => (
    <View style={styles.listHeader}>
      {/* Crop pills */}
      <ScrollView
        horizontal
        showsHorizontalScrollIndicator={false}
        contentContainerStyle={styles.pillRow}
      >
        {CROPS.map((c) => {
          const active = c === crop;
          return (
            <PressScale
              key={c}
              haptic
              onPress={() => {
                if (c !== crop) {
                  setStateFilter('');
                  setCrop(c);
                }
              }}
              style={[
                styles.chip,
                {
                  backgroundColor: active ? colors.accent : colors.surface,
                  borderColor: active ? colors.accent : colors.border,
                },
              ]}
            >
              <Text
                style={[
                  styles.chipLabel,
                  { color: active ? colors.onAccent : colors.text },
                ]}
              >
                {t.crops[c]}
              </Text>
            </PressScale>
          );
        })}
      </ScrollView>

      {/* Uncontrolled search input */}
      <View
        style={[
          styles.searchBox,
          { backgroundColor: colors.surface, borderColor: colors.border },
        ]}
      >
        <Ionicons name="search" size={18} color={colors.textMuted} />
        <TextInput
          ref={inputRef}
          defaultValue={searchQuery}
          onChangeText={setSearchQuery}
          placeholder={t.searchPh}
          placeholderTextColor={colors.textMuted}
          returnKeyType="search"
          autoCorrect={false}
          style={[styles.searchInput, { color: colors.text }]}
        />
        {searchQuery.length > 0 ? (
          <Pressable
            onPress={() => {
              setSearchQuery('');
              inputRef.current?.clear();
            }}
            style={styles.clearIconBtn}
            accessibilityLabel={t.clearSearch}
          >
            <Ionicons name="close-circle" size={18} color={colors.textMuted} />
          </Pressable>
        ) : null}
      </View>

      {/* Sort segmented toggle */}
      <View style={styles.sortRow}>
        <View
          style={[
            styles.sortTrack,
            { backgroundColor: colors.surfaceSubtle, borderColor: colors.border },
          ]}
        >
          {(['distance', 'price'] as SortMode[]).map((mode) => {
            const active = sortMode === mode;
            return (
              <Pressable
                key={mode}
                onPress={() => {
                  if (mode !== sortMode) {
                    Haptics.selectionAsync().catch(() => {});
                    setSortMode(mode);
                  }
                }}
                style={[
                  styles.sortBtn,
                  active && [
                    styles.sortBtnActive,
                    { backgroundColor: colors.surface, borderColor: colors.border },
                  ],
                ]}
              >
                <Text
                  style={[
                    styles.sortLabel,
                    { color: active ? colors.text : colors.textMuted },
                  ]}
                >
                  {mode === 'distance' ? t.sortDistance : t.sortPrice}
                </Text>
              </Pressable>
            );
          })}
        </View>
        <Text style={[styles.countBadge, tabularNums, { color: colors.textMuted }]}>
          {filteredCount} {t.marketsCount}
        </Text>
      </View>

      {/* State filter chips */}
      {stateOptions.length > 1 ? (
        <ScrollView
          horizontal
          showsHorizontalScrollIndicator={false}
          contentContainerStyle={styles.stateRow}
        >
          <Pressable
            onPress={() => {
              Haptics.selectionAsync().catch(() => {});
              setStateFilter('');
            }}
            style={[
              styles.stateChip,
              {
                backgroundColor: stateFilter === '' ? colors.accentTint : colors.surface,
                borderColor: stateFilter === '' ? colors.accent : colors.border,
              },
            ]}
          >
            <Text
              style={[
                styles.stateChipLabel,
                { color: stateFilter === '' ? colors.accent : colors.textMuted },
              ]}
            >
              {t.allStates}
            </Text>
          </Pressable>
          {stateOptions.map(([val, label]) => {
            const active = stateFilter === val;
            return (
              <Pressable
                key={val}
                onPress={() => {
                  Haptics.selectionAsync().catch(() => {});
                  setStateFilter(active ? '' : val);
                }}
                style={[
                  styles.stateChip,
                  {
                    backgroundColor: active ? colors.accentTint : colors.surface,
                    borderColor: active ? colors.accent : colors.border,
                  },
                ]}
              >
                <Text
                  style={[
                    styles.stateChipLabel,
                    { color: active ? colors.accent : colors.textMuted },
                  ]}
                >
                  {label}
                </Text>
              </Pressable>
            );
          })}
        </ScrollView>
      ) : null}

      {/* Offline / error notice */}
      {data?.offline || data?.stale_cache ? (
        <View style={[styles.banner, { backgroundColor: colors.warnBg, borderColor: colors.warn }]}>
          <Ionicons name="cloud-offline-outline" size={16} color={colors.warn} />
          <Text style={[styles.bannerText, { color: colors.warn }]}>{t.offlineSaved}</Text>
          <Pressable onPress={() => refetch()}>
            <Text style={[styles.bannerAction, { color: colors.warn }]}>{t.retry}</Text>
          </Pressable>
        </View>
      ) : null}

      {/* Best nearby market summary card */}
      {bestNearby && !searchQuery && !stateFilter ? (
        <View
          style={[
            styles.summaryCard,
            { backgroundColor: colors.surface, borderColor: colors.border },
          ]}
        >
          <View style={styles.summaryTopRow}>
            <Text style={[styles.summaryEyebrow, { color: colors.accent }]}>{t.bestNearby}</Text>
            <Text style={[styles.summaryDate, tabularNums, { color: colors.textMuted }]}>
              {bestNearby.date.slice(0, 5)}
            </Text>
          </View>
          <View style={styles.summaryMainRow}>
            <Text style={[styles.summaryMarket, { color: colors.text }]} numberOfLines={1}>
              {localizedMarket(bestNearby, lang)}
            </Text>
            <Text selectable style={[styles.summaryPrice, tabularNums, { color: colors.accent }]}>
              {formatInr(bestNearby.modal)}
            </Text>
          </View>
          <View style={styles.summaryMetaRow}>
            <Text style={[styles.summaryMeta, { color: colors.textMuted }]}>
              {localizedVariety(bestNearby, lang)}
            </Text>
            {bestNearby.distance_km != null ? (
              <View style={[styles.tag, { backgroundColor: colors.accentTint }]}>
                <Text style={[styles.tagText, tabularNums, { color: colors.accent }]}>
                  {t.approx} {bestNearby.distance_km} km
                </Text>
              </View>
            ) : null}
            {bestNearby.arrival != null ? (
              <Text style={[styles.summaryMeta, tabularNums, { color: colors.textMuted }]}>
                {t.arrival}: {Math.round(bestNearby.arrival).toLocaleString('en-IN')} {t.qtl}
              </Text>
            ) : null}
          </View>
          <PressScale
            haptic
            onPress={() => {
              const msg = [
                `${t.shareTitle} — ${t.crops[crop]}`,
                `${localizedMarket(bestNearby, lang)} (${localizedVariety(bestNearby, lang)}): ${formatInr(bestNearby.modal)}/qtl`,
                `${t.min}–${t.max}: ${formatInr(bestNearby.min)}–${formatInr(bestNearby.max)}`,
                bestNearby.distance_km != null ? `${t.distance}: ${t.approx} ${bestNearby.distance_km} km` : '',
                'KrishiMitra',
              ]
                .filter(Boolean)
                .join('\n');
              shareToWhatsApp(msg);
            }}
            style={[styles.summaryShareBtn, { backgroundColor: colors.accent }]}
          >
            <Ionicons name="share-social" size={16} color={colors.onAccent} />
            <Text style={[styles.summaryShareText, { color: colors.onAccent }]}>
              {t.shareWhatsApp}
            </Text>
          </PressScale>
        </View>
      ) : null}
    </View>
  );

  const renderItem = ({ item }: { item: ListRow }) => {
    if (item.kind === 'header') {
      return (
        <View style={styles.groupHeader}>
          <Text style={[styles.groupTitle, { color: colors.text }]}>{item.title}</Text>
          <View style={[styles.groupBadge, { backgroundColor: colors.surfaceSubtle }]}>
            <Text style={[styles.groupBadgeText, tabularNums, { color: colors.textMuted }]}>
              {item.count}
            </Text>
          </View>
        </View>
      );
    }

    const r = item.record;
    const isLowVol = r.arrival != null && r.arrival < 50;
    const tr = r.trend_pct;
    const trColor =
      tr != null && tr < 0 ? colors.neg : tr != null && tr > 0 ? colors.accent : colors.textMuted;
    const trBg =
      tr != null && tr < 0
        ? colors.negBg
        : tr != null && tr > 0
        ? colors.accentTint
        : colors.surfaceSubtle;

    return (
      <Pressable
        onPress={() => setSelected(r)}
        style={({ pressed }) => [
          styles.marketCard,
          {
            backgroundColor: pressed ? colors.surfaceSubtle : colors.surface,
            borderColor: colors.border,
          },
        ]}
      >
        <View style={styles.mcTop}>
          <View style={styles.mcNameWrap}>
            <Text style={[styles.mcName, { color: colors.text }]} numberOfLines={1}>
              {localizedMarket(r, lang)}
            </Text>
            <Text style={[styles.mcSub, tabularNums, { color: colors.textMuted }]} numberOfLines={1}>
              {localizedState(r, lang)} · {r.date.slice(0, 5)}
            </Text>
          </View>
          <View style={styles.mcPriceWrap}>
            <Text selectable style={[styles.mcModal, tabularNums, { color: colors.text }]}>
              {formatInr(r.modal)}
            </Text>
            <Text style={[styles.mcUnit, { color: colors.textMuted }]}>{t.perQtl}</Text>
          </View>
        </View>

        <View style={[styles.mcBottom, { borderTopColor: colors.border }]}>
          <View style={styles.tagsWrap}>
            {r.distance_km != null ? (
              <View style={[styles.tag, { backgroundColor: colors.accentTint }]}>
                <Text style={[styles.tagText, tabularNums, { color: colors.accent }]}>
                  {t.approx} {r.distance_km} km
                </Text>
              </View>
            ) : null}
            {r.arrival != null ? (
              <View
                style={[
                  styles.tag,
                  { backgroundColor: isLowVol ? colors.warnBg : colors.surfaceSubtle },
                ]}
              >
                <Text
                  style={[
                    styles.tagText,
                    tabularNums,
                    { color: isLowVol ? colors.warn : colors.textMuted },
                  ]}
                >
                  {t.arrival} {Math.round(r.arrival).toLocaleString('en-IN')}
                  {isLowVol ? ` · ${t.lowVol}` : ''}
                </Text>
              </View>
            ) : null}
            {tr != null ? (
              <View style={[styles.tag, { backgroundColor: trBg }]}>
                <Text style={[styles.tagText, tabularNums, { color: trColor }]}>
                  {tr > 0 ? `+${tr}%` : `${tr}%`}
                </Text>
              </View>
            ) : null}
            {r.stale ? (
              <View style={[styles.tag, { backgroundColor: colors.warnBg }]}>
                <Text style={[styles.tagText, { color: colors.warn }]}>{t.oldData}</Text>
              </View>
            ) : null}
          </View>
          <Text style={[styles.mcRange, tabularNums, { color: colors.textMuted }]}>
            {formatInr(r.min)}–{formatInr(r.max)}
          </Text>
        </View>
      </Pressable>
    );
  };

  return (
    <View style={[styles.screen, { backgroundColor: colors.bg }]}>
      <AppHeader />

      {isLoading ? (
        <ScrollView contentContainerStyle={styles.skeletonContainer}>
          {renderHeader()}
          <SkeletonCard height={140} />
          <SkeletonCard />
          <SkeletonCard />
          <SkeletonCard />
          <SkeletonCard />
        </ScrollView>
      ) : isError && !allRecords.length ? (
        <ScrollView contentContainerStyle={styles.skeletonContainer}>
          {renderHeader()}
          <View
            style={[
              styles.emptyState,
              { backgroundColor: colors.surface, borderColor: colors.border },
            ]}
          >
            <Ionicons name="cloud-offline-outline" size={38} color={colors.textMuted} />
            <Text style={[styles.emptyTitle, { color: colors.text }]}>{t.networkError}</Text>
            <PressScale
              haptic
              onPress={() => refetch()}
              style={[styles.emptyBtn, { backgroundColor: colors.accent }]}
            >
              <Text style={[styles.emptyBtnText, { color: colors.onAccent }]}>{t.retry}</Text>
            </PressScale>
          </View>
        </ScrollView>
      ) : (
        <FlashList
          data={rows}
          keyExtractor={(item) => item.id}
          getItemType={(item) => item.kind}
          renderItem={renderItem}
          ListHeaderComponent={renderHeader}
          contentContainerStyle={styles.listContent}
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
            <View
              style={[
                styles.emptyState,
                { backgroundColor: colors.surface, borderColor: colors.border },
              ]}
            >
              <Ionicons name="search-outline" size={38} color={colors.textMuted} />
              <Text style={[styles.emptyTitle, { color: colors.text }]}>{t.emptyTitle}</Text>
              <Text style={[styles.emptyDesc, { color: colors.textMuted }]}>{t.emptyDesc}</Text>
              <PressScale
                haptic
                onPress={clearFilters}
                style={[styles.emptyBtn, { backgroundColor: colors.accent }]}
              >
                <Text style={[styles.emptyBtnText, { color: colors.onAccent }]}>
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
  screen: {
    flex: 1,
  },
  listContent: {
    paddingHorizontal: 16,
    paddingBottom: 28,
  },
  skeletonContainer: {
    paddingHorizontal: 16,
    paddingBottom: 28,
    gap: 10,
  },
  listHeader: {
    paddingTop: 12,
    gap: 10,
    marginBottom: 8,
  },
  pillRow: {
    gap: 8,
    paddingBottom: 2,
  },
  chip: {
    minHeight: 44,
    paddingHorizontal: 18,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    borderWidth: 1,
    alignItems: 'center',
    justifyContent: 'center',
  },
  chipLabel: {
    fontSize: 14,
    fontWeight: '700',
  },
  searchBox: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    minHeight: 48,
    paddingHorizontal: 12,
    borderRadius: radius.input,
    borderCurve: 'continuous',
    borderWidth: 1,
  },
  searchInput: {
    flex: 1,
    fontSize: 15,
    paddingVertical: 10,
  },
  clearIconBtn: {
    padding: 4,
  },
  sortRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 10,
  },
  sortTrack: {
    flexDirection: 'row',
    padding: 2,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    borderWidth: StyleSheet.hairlineWidth,
  },
  sortBtn: {
    minHeight: 36,
    paddingHorizontal: 14,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    alignItems: 'center',
    justifyContent: 'center',
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: 'transparent',
  },
  sortBtnActive: {
    boxShadow: '0 1px 2px rgba(26,25,22,0.10)',
  },
  sortLabel: {
    fontSize: 13,
    fontWeight: '600',
  },
  countBadge: {
    fontSize: 12,
    fontWeight: '600',
  },
  stateRow: {
    gap: 6,
  },
  stateChip: {
    minHeight: 34,
    paddingHorizontal: 12,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    borderWidth: 1,
    alignItems: 'center',
    justifyContent: 'center',
  },
  stateChipLabel: {
    fontSize: 12,
    fontWeight: '600',
  },
  banner: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    padding: 10,
    borderRadius: radius.input,
    borderCurve: 'continuous',
    borderWidth: StyleSheet.hairlineWidth,
  },
  bannerText: {
    flex: 1,
    fontSize: 12,
    fontWeight: '600',
  },
  bannerAction: {
    fontSize: 12,
    fontWeight: '700',
    textDecorationLine: 'underline',
  },
  summaryCard: {
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: 1,
    padding: 16,
    gap: 8,
    boxShadow: '0 2px 10px rgba(26,25,22,0.06)',
  },
  summaryTopRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  summaryEyebrow: {
    fontSize: 12,
    fontWeight: '700',
    textTransform: 'uppercase',
    letterSpacing: 0.4,
  },
  summaryDate: {
    fontSize: 12,
    fontWeight: '600',
  },
  summaryMainRow: {
    flexDirection: 'row',
    alignItems: 'baseline',
    justifyContent: 'space-between',
    gap: 10,
  },
  summaryMarket: {
    flex: 1,
    fontSize: 20,
    fontWeight: '700',
    letterSpacing: -0.4,
  },
  summaryPrice: {
    fontSize: 24,
    fontWeight: '800',
    letterSpacing: -0.5,
  },
  summaryMetaRow: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    alignItems: 'center',
    gap: 8,
  },
  summaryMeta: {
    fontSize: 13,
    fontWeight: '500',
  },
  summaryShareBtn: {
    marginTop: 6,
    minHeight: 44,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
  },
  summaryShareText: {
    fontSize: 14,
    fontWeight: '700',
  },
  groupHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginTop: 14,
    marginBottom: 8,
    paddingHorizontal: 2,
  },
  groupTitle: {
    fontSize: 14,
    fontWeight: '700',
    letterSpacing: -0.2,
  },
  groupBadge: {
    paddingHorizontal: 8,
    paddingVertical: 2,
    borderRadius: radius.tag,
    borderCurve: 'continuous',
  },
  groupBadgeText: {
    fontSize: 12,
    fontWeight: '700',
  },
  marketCard: {
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: 1,
    padding: 14,
    marginBottom: 10,
    gap: 10,
    boxShadow: '0 1px 3px rgba(26,25,22,0.04)',
  },
  mcTop: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    justifyContent: 'space-between',
    gap: 12,
  },
  mcNameWrap: {
    flex: 1,
    gap: 2,
  },
  mcName: {
    fontSize: 16,
    fontWeight: '700',
    letterSpacing: -0.2,
    lineHeight: 22,
  },
  mcSub: {
    fontSize: 13,
  },
  mcPriceWrap: {
    alignItems: 'flex-end',
  },
  mcModal: {
    fontSize: 20,
    fontWeight: '800',
    letterSpacing: -0.4,
    lineHeight: 24,
  },
  mcUnit: {
    fontSize: 11,
    fontWeight: '500',
  },
  mcBottom: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 8,
    paddingTop: 8,
    borderTopWidth: StyleSheet.hairlineWidth,
  },
  tagsWrap: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 6,
    flex: 1,
  },
  tag: {
    paddingHorizontal: 7,
    paddingVertical: 3,
    borderRadius: radius.tag,
    borderCurve: 'continuous',
  },
  tagText: {
    fontSize: 11,
    fontWeight: '700',
  },
  mcRange: {
    fontSize: 12,
    fontWeight: '600',
  },
  emptyState: {
    marginTop: 18,
    padding: 28,
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: 1,
    borderStyle: 'dashed',
    alignItems: 'center',
    gap: 10,
  },
  emptyTitle: {
    fontSize: 16,
    fontWeight: '700',
    textAlign: 'center',
  },
  emptyDesc: {
    fontSize: 14,
    textAlign: 'center',
    lineHeight: 20,
  },
  emptyBtn: {
    marginTop: 6,
    minHeight: 46,
    paddingHorizontal: 20,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    alignItems: 'center',
    justifyContent: 'center',
  },
  emptyBtnText: {
    fontSize: 14,
    fontWeight: '700',
  },
});
