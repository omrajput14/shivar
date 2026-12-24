import React, { useCallback, useRef, useState } from 'react';
import {
  Alert,
  Modal,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { useFocusEffect } from 'expo-router';
import { useQuery } from '@tanstack/react-query';
import { Ionicons } from '@expo/vector-icons';
import * as Haptics from 'expo-haptics';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { AppHeader } from '../../components/AppHeader';
import { FadeSlideIn } from '../../components/FadeSlideIn';
import { PressScale } from '../../components/PressScale';
import { fetchMandi, fetchWeather, shareToWhatsApp, speakAloud } from '../../lib/api';
import { LANG_LOCALE, useSettings } from '../../lib/i18n';
import { cancelFarmReminder, scheduleFarmReminder } from '../../lib/notifications';
import {
  computePlotFinance,
  CustomPlotTask,
  FarmPlot,
  formatCompactInr,
  formatScaledDose,
  loadPlots,
  LOG_KINDS,
  LogKind,
  PLANNER_CROPS,
  PlannerCrop,
  PlotLogEntry,
  PlotSaleEntry,
  savePlots,
  SCHEDULES,
} from '../../lib/plannerData';
import { MandiRecord } from '../../lib/types';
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

type SubTab = 'stages' | 'diary' | 'tasks';
const DAYS_AGO_PRESETS = [0, 7, 15, 30, 60];
const ACRE_PRESETS = [0.5, 1, 1.5, 2, 3, 5];
const DUE_IN_PRESETS = [0, 1, 3, 7, 10];

const CROP_ICONS: Record<PlannerCrop, React.ComponentProps<typeof Ionicons>['name']> = {
  banana: 'leaf',
  onion: 'radio-button-on',
  tomato: 'sunny',
  cotton: 'cloud',
  maize: 'flower',
};

const LOG_ICONS: Record<LogKind, React.ComponentProps<typeof Ionicons>['name']> = {
  water: 'water',
  fertilizer: 'leaf',
  spray: 'shield-checkmark',
  labor: 'people',
  other: 'receipt',
};

function nearestModalPrice(records: MandiRecord[] | undefined): number | null {
  if (!records || !records.length) return null;
  const fresh = records.filter((r) => !r.stale && r.distance_km != null);
  const pool = fresh.length ? fresh : records;
  const best = pool
    .slice()
    .sort((a, b) => (a.distance_km ?? 9999) - (b.distance_km ?? 9999) || b.modal - a.modal)[0];
  return best && best.modal > 0 ? best.modal : null;
}

export default function PlannerScreen() {
  const colors = useTheme();
  const insets = useSafeAreaInsets();
  const { lang, t } = useSettings();
  const locale = LANG_LOCALE[lang];

  const [plots, setPlots] = useState<FarmPlot[]>([]);
  const [subTabByPlot, setSubTabByPlot] = useState<Record<string, SubTab>>({});

  // Add Plot modal state
  const [addPlotOpen, setAddPlotOpen] = useState(false);
  const [selectedCrop, setSelectedCrop] = useState<PlannerCrop>('banana');
  const [selectedAcres, setSelectedAcres] = useState(1);
  const [daysAgo, setDaysAgo] = useState(15);
  const plotNameRef = useRef('');
  const plotNameInputRef = useRef<React.ComponentRef<typeof TextInput>>(null);

  // Add Diary Log modal state
  const [logTargetPlotId, setLogTargetPlotId] = useState<string | null>(null);
  const [logKind, setLogKind] = useState<LogKind>('fertilizer');
  const logNoteRef = useRef('');
  const logCostRef = useRef('');
  const logNoteInputRef = useRef<React.ComponentRef<typeof TextInput>>(null);
  const logCostInputRef = useRef<React.ComponentRef<typeof TextInput>>(null);

  // Add Harvest Sale modal state
  const [saleTargetPlotId, setSaleTargetPlotId] = useState<string | null>(null);
  const saleQtlRef = useRef('');
  const saleRateRef = useRef('');
  const saleMarketRef = useRef('');
  const saleQtlInputRef = useRef<React.ComponentRef<typeof TextInput>>(null);
  const saleRateInputRef = useRef<React.ComponentRef<typeof TextInput>>(null);
  const saleMarketInputRef = useRef<React.ComponentRef<typeof TextInput>>(null);

  // Add Custom Task modal state
  const [taskTargetPlotId, setTaskTargetPlotId] = useState<string | null>(null);
  const [dueInDays, setDueInDays] = useState(3);
  const [isSprayTask, setIsSprayTask] = useState(false);
  const taskTitleRef = useRef('');
  const taskTitleInputRef = useRef<React.ComponentRef<typeof TextInput>>(null);

  const { data: weather } = useQuery({
    queryKey: ['weather', lang],
    queryFn: () => fetchWeather(lang),
  });
  const bananaQ = useQuery({ queryKey: ['mandi', 'banana'], queryFn: () => fetchMandi('banana') });
  const onionQ = useQuery({ queryKey: ['mandi', 'onion'], queryFn: () => fetchMandi('onion') });
  const tomatoQ = useQuery({ queryKey: ['mandi', 'tomato'], queryFn: () => fetchMandi('tomato') });

  const mandiModalByCrop: Partial<Record<PlannerCrop, number | null>> = {
    banana: nearestModalPrice(bananaQ.data?.records),
    onion: nearestModalPrice(onionQ.data?.records),
    tomato: nearestModalPrice(tomatoQ.data?.records),
  };

  useFocusEffect(
    useCallback(() => {
      loadPlots().then(setPlots).catch(() => {});
    }, [])
  );

  const persist = (next: FarmPlot[]) => {
    setPlots(next);
    savePlots(next).catch(() => {});
  };

  const days = weather?.days ?? [];
  const todayWeather = days[0];
  const sprayRiskToday = Boolean(todayWeather?.spray_status && todayWeather.spray_status !== 'ok');
  const rainNext48h = days
    .slice(0, 2)
    .some((d) => d.rain_mm >= 5 || d.rain_prob_pct >= 60);
  const nextSafeDayIdx = days.findIndex((d) => d.spray_status === 'ok');
  const nextSafeDayLabel =
    nextSafeDayIdx === 0
      ? t.today
      : nextSafeDayIdx === 1
      ? t.tomorrow
      : nextSafeDayIdx > 1
      ? new Date(`${days[nextSafeDayIdx].date}T00:00:00`).toLocaleDateString(locale, {
          weekday: 'short',
          day: 'numeric',
          month: 'short',
        })
      : '—';

  const addPlotWith = (cropType: PlannerCrop, customName: string, ageDays: number, acres: number) => {
    const cleanName = customName.trim() || `${t.plannerCrops[cropType]} #${plots.length + 1}`;
    const next: FarmPlot = {
      id: `${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      crop: cropType,
      name: cleanName,
      acres,
      sowingTs: Date.now() - ageDays * 86400_000,
      doneKeys: [],
      logs: [],
      sales: [],
      customTasks: [],
    };
    Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success).catch(() => {});
    persist([next, ...plots]);
  };

  const handleSavePlot = () => {
    addPlotWith(selectedCrop, plotNameRef.current, daysAgo, selectedAcres);
    plotNameRef.current = '';
    plotNameInputRef.current?.clear();
    setAddPlotOpen(false);
  };

  const handleSaveLog = () => {
    if (!logTargetPlotId) return;
    const costRaw = Number((logCostRef.current || '').replace(/[^0-9.]/g, ''));
    const costInr = Number.isFinite(costRaw) && costRaw > 0 ? Math.round(costRaw) : 0;
    const note = logNoteRef.current.trim() || t.logKinds[logKind];
    const entry: PlotLogEntry = {
      id: `log-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      ts: Date.now(),
      kind: logKind,
      note,
      costInr,
    };
    Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success).catch(() => {});
    persist(
      plots.map((p) => (p.id === logTargetPlotId ? { ...p, logs: [entry, ...p.logs] } : p))
    );
    logNoteRef.current = '';
    logCostRef.current = '';
    logNoteInputRef.current?.clear();
    logCostInputRef.current?.clear();
    setLogTargetPlotId(null);
  };

  const handleSaveSale = () => {
    if (!saleTargetPlotId) return;
    const qtl = Number((saleQtlRef.current || '').replace(/[^0-9.]/g, ''));
    const rate = Number((saleRateRef.current || '').replace(/[^0-9.]/g, ''));
    if (!Number.isFinite(qtl) || qtl <= 0 || !Number.isFinite(rate) || rate <= 0) return;
    const sale: PlotSaleEntry = {
      id: `sale-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      ts: Date.now(),
      qtlSold: Math.round(qtl * 10) / 10,
      ratePerQtl: Math.round(rate),
      marketName: saleMarketRef.current.trim(),
    };
    Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success).catch(() => {});
    persist(
      plots.map((p) => (p.id === saleTargetPlotId ? { ...p, sales: [sale, ...p.sales] } : p))
    );
    saleQtlRef.current = '';
    saleRateRef.current = '';
    saleMarketRef.current = '';
    saleQtlInputRef.current?.clear();
    saleRateInputRef.current?.clear();
    saleMarketInputRef.current?.clear();
    setSaleTargetPlotId(null);
  };

  const deleteSale = (plotId: string, saleId: string) => {
    Haptics.selectionAsync().catch(() => {});
    persist(
      plots.map((p) =>
        p.id === plotId ? { ...p, sales: p.sales.filter((s) => s.id !== saleId) } : p
      )
    );
  };

  const handleSaveTask = async () => {
    if (!taskTargetPlotId) return;
    const title = taskTitleRef.current.trim();
    if (!title) return;
    const targetId = taskTargetPlotId;
    const dueTs = Date.now() + dueInDays * 86400_000;
    const targetPlot = plots.find((p) => p.id === targetId);
    const body = targetPlot ? `${targetPlot.name} (${t.plannerCrops[targetPlot.crop]})` : t.plannerTitle;
    const notificationId = await scheduleFarmReminder(title, body, dueTs);

    const task: CustomPlotTask = {
      id: `task-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      title,
      dueTs,
      done: false,
      isSpray: isSprayTask,
      notificationId,
    };
    Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success).catch(() => {});
    persist(
      plots.map((p) =>
        p.id === targetId ? { ...p, customTasks: [task, ...p.customTasks] } : p
      )
    );
    taskTitleRef.current = '';
    taskTitleInputRef.current?.clear();
    setIsSprayTask(false);
    setTaskTargetPlotId(null);
  };

  const toggleStageDone = (plotId: string, stageKey: string) => {
    Haptics.selectionAsync().catch(() => {});
    persist(
      plots.map((p) => {
        if (p.id !== plotId) return p;
        const exists = p.doneKeys.includes(stageKey);
        return {
          ...p,
          doneKeys: exists ? p.doneKeys.filter((k) => k !== stageKey) : [...p.doneKeys, stageKey],
        };
      })
    );
  };

  const toggleTaskDone = (plotId: string, taskId: string) => {
    Haptics.selectionAsync().catch(() => {});
    const targetPlot = plots.find((p) => p.id === plotId);
    const targetTask = targetPlot?.customTasks.find((tk) => tk.id === taskId);
    if (targetTask && !targetTask.done && targetTask.notificationId) {
      cancelFarmReminder(targetTask.notificationId).catch(() => {});
    }
    persist(
      plots.map((p) =>
        p.id === plotId
          ? {
              ...p,
              customTasks: p.customTasks.map((tk) =>
                tk.id === taskId ? { ...tk, done: !tk.done } : tk
              ),
            }
          : p
      )
    );
  };

  const deleteLog = (plotId: string, logId: string) => {
    Haptics.selectionAsync().catch(() => {});
    persist(
      plots.map((p) =>
        p.id === plotId ? { ...p, logs: p.logs.filter((l) => l.id !== logId) } : p
      )
    );
  };

  const deleteTask = (plotId: string, taskId: string) => {
    Haptics.selectionAsync().catch(() => {});
    const targetPlot = plots.find((p) => p.id === plotId);
    const targetTask = targetPlot?.customTasks.find((tk) => tk.id === taskId);
    if (targetTask?.notificationId) {
      cancelFarmReminder(targetTask.notificationId).catch(() => {});
    }
    persist(
      plots.map((p) =>
        p.id === plotId ? { ...p, customTasks: p.customTasks.filter((tk) => tk.id !== taskId) } : p
      )
    );
  };

  const removePlot = (plotId: string, name: string) => {
    Alert.alert(name, `${t.deletePlot}?`, [
      { text: t.cancel, style: 'cancel' },
      {
        text: t.deletePlot,
        style: 'destructive',
        onPress: () => persist(plots.filter((p) => p.id !== plotId)),
      },
    ]);
  };

  const formatDueLabel = (ts: number): string => {
    const diffDays = Math.round((ts - Date.now()) / 86400_000);
    if (diffDays <= 0) return t.today;
    if (diffDays === 1) return t.tomorrow;
    return new Date(ts).toLocaleDateString(locale, { day: 'numeric', month: 'short' });
  };

  return (
    <View style={[styles.screen, { backgroundColor: colors.bg }]}>
      <AppHeader
        title={t.plannerTitle}
        rightAction={
          <PressScale
            haptic
            onPress={() => setAddPlotOpen(true)}
            style={[styles.addHeaderBtn, { backgroundColor: colors.accent }]}
          >
            <Ionicons name="add" size={17} color="#FFFFFF" />
            <Text style={[styles.addHeaderText, { fontFamily: fontFor(lang, 'bold') }]}>
              {t.addPlot}
            </Text>
          </PressScale>
        }
      />

      <ScrollView
        contentContainerStyle={[styles.content, { paddingBottom: DOCK_CLEARANCE }]}
        showsVerticalScrollIndicator={false}
      >
        {/* Live Weather Action Strip */}
        {plots.length > 0 && todayWeather ? (
          <FadeSlideIn index={0}>
            <View
              style={[
                styles.weatherStrip,
                {
                  backgroundColor: rainNext48h || sprayRiskToday ? colors.warnBg : colors.positiveSoft,
                  borderColor: rainNext48h || sprayRiskToday ? colors.warn : colors.positive,
                },
              ]}
            >
              <Ionicons
                name={rainNext48h ? 'rainy' : sprayRiskToday ? 'warning' : 'shield-checkmark'}
                size={18}
                color={rainNext48h || sprayRiskToday ? colors.warn : colors.positive}
              />
              <View style={styles.weatherStripText}>
                <Text
                  style={[
                    styles.weatherStripTitle,
                    {
                      fontFamily: fontFor(lang, 'bold'),
                      color: rainNext48h || sprayRiskToday ? colors.warn : colors.positive,
                    },
                  ]}
                  numberOfLines={1}
                >
                  {t.nextSafeSpray}: {nextSafeDayLabel}
                </Text>
                {rainNext48h ? (
                  <Text
                    style={[
                      styles.weatherStripSub,
                      { fontFamily: fontFor(lang, 'medium'), color: colors.text },
                    ]}
                    numberOfLines={1}
                  >
                    {t.rainSaveWater}
                  </Text>
                ) : null}
              </View>
            </View>
          </FadeSlideIn>
        ) : null}

        {plots.length === 0 ? (
          <FadeSlideIn index={0} style={styles.quickSection}>
            <Text style={[styles.quickTitle, { fontFamily: fontFor(lang, 'bold'), color: colors.text }]}>
              {t.plannerQuickTitle}
            </Text>
            <Text style={[styles.quickSub, { fontFamily: fontFor(lang, 'regular'), color: colors.textMuted }]}>
              {t.plannerEmptyDesc}
            </Text>
            <View style={styles.quickGrid}>
              {PLANNER_CROPS.map((c, idx) => {
                const isLastOdd =
                  PLANNER_CROPS.length % 2 === 1 && idx === PLANNER_CROPS.length - 1;
                return (
                  <PressScale
                    key={c}
                    haptic
                    onPress={() => addPlotWith(c, '', 15, 1)}
                    style={[
                      styles.quickCard,
                      isLastOdd && styles.quickCardWide,
                      { backgroundColor: colors.surface },
                      cardShadow(colors.isDark),
                    ]}
                  >
                    <View style={[styles.quickIcon, { backgroundColor: colors.accentTint }]}>
                      <Ionicons name={CROP_ICONS[c]} size={21} color={colors.accent} />
                    </View>
                    <Text
                      style={[
                        styles.quickLabel,
                        isLastOdd && { flex: 1 },
                        { fontFamily: fontFor(lang, 'bold'), color: colors.text },
                      ]}
                    >
                      {t.plannerCrops[c]}
                    </Text>
                    <Ionicons name="add-circle" size={19} color={colors.obsidian} />
                  </PressScale>
                );
              })}
            </View>
          </FadeSlideIn>
        ) : (
          plots.map((plot, idx) => {
            const ageDays = Math.max(0, Math.floor((Date.now() - plot.sowingTs) / 86400_000));
            const stages = SCHEDULES[plot.crop];
            const totalDays = stages[stages.length - 1].toDay;
            const currentStageIdx = Math.max(
              0,
              stages.findIndex((s) => ageDays >= s.fromDay && ageDays <= s.toDay)
            );
            const currentStage =
              stages.find((s) => ageDays >= s.fromDay && ageDays <= s.toDay) ??
              stages[stages.length - 1];
            const isStageDone = plot.doneKeys.includes(currentStage.key);
            const isBlockedSpray = Boolean(currentStage.isSpray && sprayRiskToday);
            const scaledDose = formatScaledDose(currentStage, plot.acres, lang);

            const modalRate = mandiModalByCrop[plot.crop] ?? null;
            const fin = computePlotFinance(plot, modalRate);
            const harvestDateLabel = new Date(
              plot.sowingTs + totalDays * 86400_000
            ).toLocaleDateString(locale, { month: 'short', year: '2-digit' });
            const diaryCount = plot.logs.length + plot.sales.length;

            const shareSummary = () => {
              const lines = [
                `${plot.name} (${t.plannerCrops[plot.crop]} · ${plot.acres} ${t.acresUnit})`,
                `${t.totalSpent}: ${formatCompactInr(fin.totalSpent)}`,
                fin.displayRevenue != null
                  ? `${fin.isRealized ? t.realizedRevenue : t.estRevenue}: ${formatCompactInr(fin.displayRevenue)}`
                  : '',
                fin.netProfit != null
                  ? `${t.estNetProfit}: ${fin.netProfit >= 0 ? '+' : ''}${formatCompactInr(fin.netProfit)}`
                  : '',
                fin.breakEvenPerQtl != null
                  ? `${t.breakEvenRate}: ₹${fin.breakEvenPerQtl}/qtl`
                  : '',
                `${t.estHarvest}: ${harvestDateLabel}`,
                'KrishiMitra',
              ].filter(Boolean);
              shareToWhatsApp(lines.join('\n'));
            };

            const pendingTaskCount = plot.customTasks.filter((tk) => !tk.done).length;
            const activeSubTab: SubTab = subTabByPlot[plot.id] ?? 'stages';

            return (
              <FadeSlideIn key={plot.id} index={idx + 1}>
                <View
                  style={[
                    styles.plotCard,
                    { backgroundColor: colors.surface },
                    cardShadow(colors.isDark),
                  ]}
                >
                  {/* Header */}
                  <View style={styles.plotHeader}>
                    <View style={[styles.plotIconWrap, { backgroundColor: colors.positiveSoft }]}>
                      <Ionicons name={CROP_ICONS[plot.crop]} size={19} color={colors.positive} />
                    </View>
                    <View style={styles.plotTitleWrap}>
                      <Text
                        style={[styles.plotName, { fontFamily: fontFor(lang, 'extrabold'), color: colors.text }]}
                        numberOfLines={1}
                      >
                        {plot.name}
                      </Text>
                      <Text
                        style={[styles.plotMeta, tabularNums, { fontFamily: numFont.medium, color: colors.textMuted }]}
                      >
                        {t.plannerCrops[plot.crop]} · {plot.acres} {t.acresUnit} · {ageDays}/{totalDays}d
                      </Text>
                    </View>
                    <View style={styles.headerActions}>
                      <Pressable
                        hitSlop={hitSlop}
                        onPress={shareSummary}
                        style={[styles.iconBtn, { backgroundColor: colors.surfaceSubtle }]}
                        accessibilityLabel={t.sharePlotSummary}
                      >
                        <Ionicons name="share-social-outline" size={16} color={colors.accent} />
                      </Pressable>
                      <Pressable
                        hitSlop={hitSlop}
                        onPress={() => removePlot(plot.id, plot.name)}
                        style={[styles.iconBtn, { backgroundColor: colors.surfaceSubtle }]}
                        accessibilityLabel={t.deletePlot}
                      >
                        <Ionicons name="trash-outline" size={16} color={colors.textMuted} />
                      </Pressable>
                    </View>
                  </View>

                  {/* 3-Tile Live KPI Strip */}
                  <View style={styles.kpiRow}>
                    <View style={[styles.kpiTile, { backgroundColor: colors.surfaceSubtle }]}>
                      <Text style={[styles.kpiLabel, { fontFamily: fontFor(lang, 'medium'), color: colors.textMuted }]} numberOfLines={1}>
                        {t.totalSpent}
                      </Text>
                      <Text selectable style={[styles.kpiVal, tabularNums, { fontFamily: numFont.extrabold, color: colors.text }]}>
                        {formatCompactInr(fin.totalSpent)}
                      </Text>
                    </View>

                    <View style={[styles.kpiTile, { backgroundColor: colors.positiveSoft }]}>
                      <Text style={[styles.kpiLabel, { fontFamily: fontFor(lang, 'medium'), color: colors.positive }]} numberOfLines={1}>
                        {fin.isRealized ? t.realizedRevenue : t.estRevenue}
                      </Text>
                      <Text selectable style={[styles.kpiVal, tabularNums, { fontFamily: numFont.extrabold, color: colors.positive }]}>
                        {fin.displayRevenue != null ? formatCompactInr(fin.displayRevenue) : '—'}
                      </Text>
                    </View>

                    <View style={[styles.kpiTile, { backgroundColor: colors.surfaceSubtle }]}>
                      <Text style={[styles.kpiLabel, { fontFamily: fontFor(lang, 'medium'), color: colors.textMuted }]} numberOfLines={1}>
                        {t.estHarvest}
                      </Text>
                      <Text style={[styles.kpiVal, tabularNums, { fontFamily: numFont.bold, color: colors.text }]}>
                        {harvestDateLabel}
                      </Text>
                    </View>
                  </View>

                  {/* Net Profit & Break-Even Strip */}
                  {fin.netProfit != null || fin.breakEvenPerQtl != null ? (
                    <View style={styles.profitRow}>
                      <View
                        style={[
                          styles.profitTile,
                          {
                            backgroundColor:
                              fin.netProfit != null && fin.netProfit < 0
                                ? colors.negBg
                                : colors.positiveSoft,
                          },
                        ]}
                      >
                        <Text
                          style={[
                            styles.kpiLabel,
                            {
                              fontFamily: fontFor(lang, 'medium'),
                              color:
                                fin.netProfit != null && fin.netProfit < 0
                                  ? colors.neg
                                  : colors.positive,
                            },
                          ]}
                        >
                          {t.estNetProfit}
                        </Text>
                        <Text
                          selectable
                          style={[
                            styles.profitVal,
                            tabularNums,
                            {
                              fontFamily: numFont.extrabold,
                              color:
                                fin.netProfit != null && fin.netProfit < 0
                                  ? colors.neg
                                  : colors.positive,
                            },
                          ]}
                        >
                          {fin.netProfit != null
                            ? `${fin.netProfit >= 0 ? '+' : ''}${formatCompactInr(fin.netProfit)}`
                            : '—'}
                        </Text>
                      </View>
                      <View style={[styles.profitTile, { backgroundColor: colors.surfaceSubtle }]}>
                        <Text style={[styles.kpiLabel, { fontFamily: fontFor(lang, 'medium'), color: colors.textMuted }]}>
                          {t.breakEvenRate}
                        </Text>
                        <Text selectable style={[styles.profitVal, tabularNums, { fontFamily: numFont.extrabold, color: colors.text }]}>
                          {fin.breakEvenPerQtl != null ? `₹${fin.breakEvenPerQtl}/qtl` : '—'}
                        </Text>
                      </View>
                    </View>
                  ) : null}

                  {/* Flight-tracker segmented progress bar */}
                  <View style={styles.flightBar}>
                    {stages.map((s, si) => {
                      const done = plot.doneKeys.includes(s.key) || si < currentStageIdx;
                      const active = s.key === currentStage.key;
                      return (
                        <React.Fragment key={s.key}>
                          <View
                            style={[
                              styles.flightNode,
                              {
                                backgroundColor: done
                                  ? colors.positive
                                  : active
                                  ? colors.accent
                                  : colors.surfaceSubtle,
                              },
                            ]}
                          >
                            {done ? (
                              <Ionicons name="checkmark" size={10} color="#FFFFFF" />
                            ) : null}
                          </View>
                          {si < stages.length - 1 ? (
                            <View
                              style={[
                                styles.flightTrack,
                                { backgroundColor: done ? colors.positive : colors.border },
                              ]}
                            />
                          ) : null}
                        </React.Fragment>
                      );
                    })}
                  </View>

                  {/* Current Stage Spotlight */}
                  <View
                    style={[
                      styles.spotlight,
                      { backgroundColor: isBlockedSpray ? '#92400E' : colors.obsidian },
                    ]}
                  >
                    <Text
                      style={[
                        styles.spotlightEyebrow,
                        {
                          fontFamily: fontFor(lang, 'bold'),
                          color: isBlockedSpray ? '#FDE68A' : '#F59E0B',
                        },
                      ]}
                    >
                      {isBlockedSpray
                        ? `${t.spraySkipRain} (${t.nextSafeSpray}: ${nextSafeDayLabel})`
                        : t.todayTask}
                    </Text>
                    <Text style={[styles.spotlightTitle, { fontFamily: fontFor(lang, 'bold') }]}>
                      {currentStage.title[lang]}
                    </Text>
                    <Text style={[styles.spotlightDetail, { fontFamily: fontFor(lang, 'regular') }]}>
                      {currentStage.detail[lang]}
                    </Text>

                    {scaledDose ? (
                      <View style={styles.doseChip}>
                        <Ionicons name="flask-outline" size={13} color="#FDE68A" />
                        <Text selectable style={[styles.doseText, { fontFamily: fontFor(lang, 'semibold') }]}>
                          {t.doseForPlot}: {scaledDose}
                        </Text>
                      </View>
                    ) : null}

                    {currentStage.waterRule ? (
                      <View style={styles.waterRow}>
                        <Ionicons name="water-outline" size={13} color="#93C5FD" />
                        <Text style={[styles.waterText, { fontFamily: fontFor(lang, 'medium') }]}>
                          {currentStage.waterRule[lang]}
                        </Text>
                      </View>
                    ) : null}

                    <View style={styles.spotlightActions}>
                      <PressScale
                        haptic
                        onPress={() =>
                          speakAloud(
                            `${plot.name}. ${currentStage.title[lang]}. ${currentStage.detail[lang]}. ${
                              scaledDose ? `${t.doseForPlot}: ${scaledDose}.` : ''
                            }`,
                            lang
                          )
                        }
                        style={styles.spotBtnGhost}
                      >
                        <Ionicons name="volume-medium" size={15} color="#FFFFFF" />
                        <Text style={[styles.spotBtnText, { fontFamily: fontFor(lang, 'semibold') }]}>
                          {t.listen}
                        </Text>
                      </PressScale>

                      <PressScale
                        haptic
                        onPress={() => toggleStageDone(plot.id, currentStage.key)}
                        style={[
                          styles.spotBtnPrimary,
                          { backgroundColor: isStageDone ? 'rgba(255,255,255,0.2)' : '#FFFFFF' },
                        ]}
                      >
                        <Ionicons
                          name="checkmark-circle"
                          size={15}
                          color={isStageDone ? '#FFFFFF' : colors.obsidian}
                        />
                        <Text
                          style={[
                            styles.spotBtnPrimaryText,
                            {
                              fontFamily: fontFor(lang, 'bold'),
                              color: isStageDone ? '#FFFFFF' : colors.obsidian,
                            },
                          ]}
                        >
                          {isStageDone ? t.done : t.markDone}
                        </Text>
                      </PressScale>
                    </View>
                  </View>

                  {/* 3-Way Plot Sub-Tab Segmented Bar */}
                  <View style={[styles.subTabTrack, { backgroundColor: colors.surfaceSubtle }]}>
                    {(
                      [
                        { id: 'stages', label: t.tabStages },
                        { id: 'diary', label: `${t.tabDiary}${diaryCount ? ` (${diaryCount})` : ''}` },
                        { id: 'tasks', label: `${t.tabTasks}${pendingTaskCount ? ` (${pendingTaskCount})` : ''}` },
                      ] as const
                    ).map((tab) => {
                      const active = activeSubTab === tab.id;
                      return (
                        <Pressable
                          key={tab.id}
                          onPress={() => {
                            Haptics.selectionAsync().catch(() => {});
                            setSubTabByPlot((prev) => ({ ...prev, [plot.id]: tab.id }));
                          }}
                          style={[
                            styles.subTabBtn,
                            active && [{ backgroundColor: colors.surface }, cardShadow(colors.isDark)],
                          ]}
                        >
                          <Text
                            style={[
                              styles.subTabText,
                              {
                                fontFamily: fontFor(lang, active ? 'bold' : 'medium'),
                                color: active ? colors.text : colors.textMuted,
                              },
                            ]}
                            numberOfLines={1}
                          >
                            {tab.label}
                          </Text>
                        </Pressable>
                      );
                    })}
                  </View>

                  {/* Sub-Tab Content */}
                  {activeSubTab === 'stages' ? (
                    <View style={styles.timeline}>
                      {stages.map((s) => {
                        const done = plot.doneKeys.includes(s.key);
                        const active = s.key === currentStage.key;
                        const sDose = formatScaledDose(s, plot.acres, lang);
                        return (
                          <Pressable
                            key={s.key}
                            onPress={() => toggleStageDone(plot.id, s.key)}
                            style={styles.timelineRow}
                          >
                            <Ionicons
                              name={done ? 'checkmark-circle' : active ? 'ellipse' : 'ellipse-outline'}
                              size={17}
                              color={done ? colors.positive : active ? colors.accent : colors.textMuted}
                            />
                            <View style={styles.timelineTextCol}>
                              <Text
                                style={[
                                  styles.timelineText,
                                  {
                                    fontFamily: fontFor(lang, active ? 'bold' : 'medium'),
                                    color: done ? colors.textMuted : colors.text,
                                    textDecorationLine: done ? 'line-through' : 'none',
                                  },
                                ]}
                              >
                                {s.title[lang]}
                              </Text>
                              {sDose ? (
                                <Text
                                  style={[
                                    styles.timelineDose,
                                    { fontFamily: fontFor(lang, 'regular'), color: colors.textMuted },
                                  ]}
                                  numberOfLines={1}
                                >
                                  {sDose}
                                </Text>
                              ) : null}
                            </View>
                            <Text
                              style={[
                                styles.timelineDays,
                                tabularNums,
                                { fontFamily: numFont.medium, color: colors.textMuted },
                              ]}
                            >
                              {s.fromDay}–{s.toDay}d
                            </Text>
                          </Pressable>
                        );
                      })}
                      <Text style={[styles.hintNote, { fontFamily: fontFor(lang, 'regular'), color: colors.textMuted }]}>
                        {t.kskDoseHint}
                      </Text>
                    </View>
                  ) : null}

                  {activeSubTab === 'diary' ? (
                    <View style={styles.subBody}>
                      <View style={styles.diaryActionRow}>
                        <PressScale
                          haptic
                          onPress={() => {
                            setLogKind('fertilizer');
                            setLogTargetPlotId(plot.id);
                          }}
                          style={[styles.inlineAddBtnHalf, { backgroundColor: colors.accentTint }]}
                        >
                          <Ionicons name="add-circle" size={16} color={colors.accent} />
                          <Text style={[styles.inlineAddText, { fontFamily: fontFor(lang, 'bold'), color: colors.accent }]}>
                            {t.addLogEntry}
                          </Text>
                        </PressScale>

                        <PressScale
                          haptic
                          onPress={() => setSaleTargetPlotId(plot.id)}
                          style={[styles.inlineAddBtnHalf, { backgroundColor: colors.positiveSoft }]}
                        >
                          <Ionicons name="cash-outline" size={16} color={colors.positive} />
                          <Text style={[styles.inlineAddText, { fontFamily: fontFor(lang, 'bold'), color: colors.positive }]}>
                            {t.logSaleBtn}
                          </Text>
                        </PressScale>
                      </View>

                      {plot.sales.length === 0 && plot.logs.length === 0 ? (
                        <Text style={[styles.emptyInline, { fontFamily: fontFor(lang, 'regular'), color: colors.textMuted }]}>
                          {t.noLogsYet}
                        </Text>
                      ) : (
                        <>
                          {plot.sales.map((s) => (
                            <View
                              key={s.id}
                              style={[styles.entryRow, { backgroundColor: colors.positiveSoft }]}
                            >
                              <View style={[styles.entryIcon, { backgroundColor: colors.surface }]}>
                                <Ionicons name="cash" size={15} color={colors.positive} />
                              </View>
                              <View style={styles.entryBody}>
                                <Text style={[styles.entryTitle, { fontFamily: fontFor(lang, 'semibold'), color: colors.text }]} numberOfLines={1}>
                                  {s.marketName ? `${t.soldLabel}: ${s.marketName}` : t.soldLabel}
                                </Text>
                                <Text style={[styles.entryMeta, tabularNums, { fontFamily: numFont.medium, color: colors.textMuted }]}>
                                  {s.qtlSold} {t.qtl} × ₹{s.ratePerQtl}
                                </Text>
                              </View>
                              <Text selectable style={[styles.entryCost, tabularNums, { fontFamily: numFont.bold, color: colors.positive }]}>
                                +₹{Math.round(s.qtlSold * s.ratePerQtl).toLocaleString('en-IN')}
                              </Text>
                              <Pressable hitSlop={hitSlop} onPress={() => deleteSale(plot.id, s.id)}>
                                <Ionicons name="close-circle-outline" size={18} color={colors.textMuted} />
                              </Pressable>
                            </View>
                          ))}
                          {plot.logs.map((l) => (
                            <View
                              key={l.id}
                              style={[styles.entryRow, { backgroundColor: colors.surfaceSubtle }]}
                            >
                              <View style={[styles.entryIcon, { backgroundColor: colors.surface }]}>
                                <Ionicons name={LOG_ICONS[l.kind]} size={15} color={colors.accent} />
                              </View>
                              <View style={styles.entryBody}>
                                <Text style={[styles.entryTitle, { fontFamily: fontFor(lang, 'semibold'), color: colors.text }]} numberOfLines={2}>
                                  {l.note}
                                </Text>
                                <Text style={[styles.entryMeta, tabularNums, { fontFamily: numFont.medium, color: colors.textMuted }]}>
                                  {t.logKinds[l.kind]} · {new Date(l.ts).toLocaleDateString(locale, { day: 'numeric', month: 'short' })}
                                </Text>
                              </View>
                              {l.costInr > 0 ? (
                                <Text selectable style={[styles.entryCost, tabularNums, { fontFamily: numFont.bold, color: colors.text }]}>
                                  ₹{l.costInr.toLocaleString('en-IN')}
                                </Text>
                              ) : null}
                              <Pressable hitSlop={hitSlop} onPress={() => deleteLog(plot.id, l.id)}>
                                <Ionicons name="close-circle-outline" size={18} color={colors.textMuted} />
                              </Pressable>
                            </View>
                          ))}
                        </>
                      )}
                    </View>
                  ) : null}

                  {activeSubTab === 'tasks' ? (
                    <View style={styles.subBody}>
                      <PressScale
                        haptic
                        onPress={() => {
                          setDueInDays(3);
                          setIsSprayTask(false);
                          setTaskTargetPlotId(plot.id);
                        }}
                        style={[styles.inlineAddBtn, { backgroundColor: colors.accentTint }]}
                      >
                        <Ionicons name="add-circle" size={17} color={colors.accent} />
                        <Text style={[styles.inlineAddText, { fontFamily: fontFor(lang, 'bold'), color: colors.accent }]}>
                          {t.addCustomTask}
                        </Text>
                      </PressScale>

                      {plot.customTasks.length === 0 ? (
                        <Text style={[styles.emptyInline, { fontFamily: fontFor(lang, 'regular'), color: colors.textMuted }]}>
                          {t.noTasksYet}
                        </Text>
                      ) : (
                        plot.customTasks.map((tk) => (
                          <Pressable
                            key={tk.id}
                            onPress={() => toggleTaskDone(plot.id, tk.id)}
                            style={[styles.entryRow, { backgroundColor: colors.surfaceSubtle }]}
                          >
                            <Ionicons
                              name={tk.done ? 'checkmark-circle' : 'ellipse-outline'}
                              size={19}
                              color={tk.done ? colors.positive : colors.accent}
                            />
                            <View style={styles.entryBody}>
                              <Text
                                style={[
                                  styles.entryTitle,
                                  {
                                    fontFamily: fontFor(lang, tk.done ? 'medium' : 'semibold'),
                                    color: tk.done ? colors.textMuted : colors.text,
                                    textDecorationLine: tk.done ? 'line-through' : 'none',
                                  },
                                ]}
                              >
                                {tk.title}
                              </Text>
                              <View style={styles.taskMetaRow}>
                                <Text style={[styles.entryMeta, tabularNums, { fontFamily: numFont.medium, color: colors.textMuted }]}>
                                  {formatDueLabel(tk.dueTs)}
                                  {tk.isSpray ? ` · ${t.sprayLabel}` : ''}
                                </Text>
                                {!tk.done && tk.notificationId ? (
                                  <Ionicons name="notifications-outline" size={12} color={colors.accent} />
                                ) : null}
                              </View>
                            </View>
                            <Pressable hitSlop={hitSlop} onPress={() => deleteTask(plot.id, tk.id)}>
                              <Ionicons name="close-circle-outline" size={18} color={colors.textMuted} />
                            </Pressable>
                          </Pressable>
                        ))
                      )}
                    </View>
                  ) : null}
                </View>
              </FadeSlideIn>
            );
          })
        )}
      </ScrollView>

      {/* Modal 1: Add Plot */}
      <Modal
        visible={addPlotOpen}
        transparent
        animationType="slide"
        statusBarTranslucent
        onRequestClose={() => setAddPlotOpen(false)}
      >
        <View style={styles.modalOverlay}>
          <Pressable
            style={[styles.modalBackdrop, { backgroundColor: colors.scrim }]}
            onPress={() => setAddPlotOpen(false)}
          />
          <View
            style={[
              styles.modalSheet,
              {
                backgroundColor: colors.surface,
                paddingBottom: Math.max(insets.bottom, 16) + 12,
              },
            ]}
          >
            <View style={[styles.sheetHandle, { backgroundColor: colors.border }]} />
            <View style={styles.sheetHeader}>
              <Text style={[styles.sheetTitle, { fontFamily: fontFor(lang, 'extrabold'), color: colors.text }]}>
                {t.addPlot}
              </Text>
              <Pressable
                hitSlop={hitSlop}
                onPress={() => setAddPlotOpen(false)}
                style={[styles.iconBtn, { backgroundColor: colors.surfaceSubtle }]}
              >
                <Ionicons name="close" size={18} color={colors.text} />
              </Pressable>
            </View>

            <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.cropRow}>
              {PLANNER_CROPS.map((c) => {
                const active = c === selectedCrop;
                return (
                  <Pressable
                    key={c}
                    onPress={() => {
                      Haptics.selectionAsync().catch(() => {});
                      setSelectedCrop(c);
                    }}
                    style={[
                      styles.cropChip,
                      { backgroundColor: active ? colors.obsidian : colors.surfaceSubtle },
                    ]}
                  >
                    <Text
                      style={[
                        styles.cropChipText,
                        { fontFamily: fontFor(lang, 'bold'), color: active ? '#FFFFFF' : colors.text },
                      ]}
                    >
                      {t.plannerCrops[c]}
                    </Text>
                  </Pressable>
                );
              })}
            </ScrollView>

            <TextInput
              ref={plotNameInputRef}
              defaultValue=""
              onChangeText={(txt) => {
                plotNameRef.current = txt;
              }}
              placeholder={t.plotNamePh}
              placeholderTextColor={colors.textMuted}
              style={[
                styles.input,
                { backgroundColor: colors.surfaceSubtle, color: colors.text, fontFamily: fontFor(lang, 'medium') },
              ]}
            />

            <Text style={[styles.fieldLabel, { fontFamily: fontFor(lang, 'semibold'), color: colors.textMuted }]}>
              {t.plotAreaLabel}: {selectedAcres} {t.acresUnit}
            </Text>
            <View style={styles.presetRow}>
              {ACRE_PRESETS.map((ac) => {
                const active = ac === selectedAcres;
                return (
                  <Pressable
                    key={ac}
                    onPress={() => {
                      Haptics.selectionAsync().catch(() => {});
                      setSelectedAcres(ac);
                    }}
                    style={[
                      styles.presetChip,
                      { backgroundColor: active ? colors.accent : colors.surfaceSubtle },
                    ]}
                  >
                    <Text
                      style={[
                        styles.presetText,
                        tabularNums,
                        { fontFamily: numFont.bold, color: active ? '#FFFFFF' : colors.text },
                      ]}
                    >
                      {ac}
                    </Text>
                  </Pressable>
                );
              })}
            </View>

            <Text style={[styles.fieldLabel, { fontFamily: fontFor(lang, 'semibold'), color: colors.textMuted }]}>
              {t.sowingDate}: {daysAgo === 0 ? t.today : `${daysAgo} ${t.daysAgo}`}
            </Text>
            <View style={styles.presetRow}>
              {DAYS_AGO_PRESETS.map((d) => {
                const active = d === daysAgo;
                return (
                  <Pressable
                    key={d}
                    onPress={() => {
                      Haptics.selectionAsync().catch(() => {});
                      setDaysAgo(d);
                    }}
                    style={[
                      styles.presetChip,
                      { backgroundColor: active ? colors.accent : colors.surfaceSubtle },
                    ]}
                  >
                    <Text
                      style={[
                        styles.presetText,
                        tabularNums,
                        { fontFamily: numFont.bold, color: active ? '#FFFFFF' : colors.text },
                      ]}
                    >
                      {d === 0 ? t.today : `${d}d`}
                    </Text>
                  </Pressable>
                );
              })}
            </View>

            <PressScale haptic onPress={handleSavePlot} style={[styles.saveBtn, { backgroundColor: colors.accent }]}>
              <Text style={[styles.saveBtnText, { fontFamily: fontFor(lang, 'bold') }]}>{t.addPlot}</Text>
            </PressScale>
          </View>
        </View>
      </Modal>

      {/* Modal 2: Add Diary Log / Expense */}
      <Modal
        visible={!!logTargetPlotId}
        transparent
        animationType="slide"
        statusBarTranslucent
        onRequestClose={() => setLogTargetPlotId(null)}
      >
        <View style={styles.modalOverlay}>
          <Pressable
            style={[styles.modalBackdrop, { backgroundColor: colors.scrim }]}
            onPress={() => setLogTargetPlotId(null)}
          />
          <View
            style={[
              styles.modalSheet,
              { backgroundColor: colors.surface, paddingBottom: Math.max(insets.bottom, 16) + 12 },
            ]}
          >
            <View style={[styles.sheetHandle, { backgroundColor: colors.border }]} />
            <View style={styles.sheetHeader}>
              <Text style={[styles.sheetTitle, { fontFamily: fontFor(lang, 'extrabold'), color: colors.text }]}>
                {t.addLogEntry}
              </Text>
              <Pressable
                hitSlop={hitSlop}
                onPress={() => setLogTargetPlotId(null)}
                style={[styles.iconBtn, { backgroundColor: colors.surfaceSubtle }]}
              >
                <Ionicons name="close" size={18} color={colors.text} />
              </Pressable>
            </View>

            <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.cropRow}>
              {LOG_KINDS.map((k) => {
                const active = k === logKind;
                return (
                  <Pressable
                    key={k}
                    onPress={() => {
                      Haptics.selectionAsync().catch(() => {});
                      setLogKind(k);
                    }}
                    style={[
                      styles.cropChip,
                      { backgroundColor: active ? colors.obsidian : colors.surfaceSubtle, flexDirection: 'row', alignItems: 'center', gap: 5 },
                    ]}
                  >
                    <Ionicons name={LOG_ICONS[k]} size={14} color={active ? '#FFFFFF' : colors.text} />
                    <Text style={[styles.cropChipText, { fontFamily: fontFor(lang, 'bold'), color: active ? '#FFFFFF' : colors.text }]}>
                      {t.logKinds[k]}
                    </Text>
                  </Pressable>
                );
              })}
            </ScrollView>

            <TextInput
              ref={logNoteInputRef}
              defaultValue=""
              onChangeText={(txt) => {
                logNoteRef.current = txt;
              }}
              placeholder={t.logNotePh}
              placeholderTextColor={colors.textMuted}
              style={[
                styles.input,
                { backgroundColor: colors.surfaceSubtle, color: colors.text, fontFamily: fontFor(lang, 'medium') },
              ]}
            />

            <TextInput
              ref={logCostInputRef}
              defaultValue=""
              onChangeText={(txt) => {
                logCostRef.current = txt;
              }}
              keyboardType="numeric"
              placeholder={t.logCostPh}
              placeholderTextColor={colors.textMuted}
              style={[
                styles.input,
                { backgroundColor: colors.surfaceSubtle, color: colors.text, fontFamily: numFont.semibold },
              ]}
            />

            <PressScale haptic onPress={handleSaveLog} style={[styles.saveBtn, { backgroundColor: colors.accent }]}>
              <Text style={[styles.saveBtnText, { fontFamily: fontFor(lang, 'bold') }]}>{t.addLogEntry}</Text>
            </PressScale>
          </View>
        </View>
      </Modal>

      {/* Modal 3: Add Custom Task */}
      <Modal
        visible={!!taskTargetPlotId}
        transparent
        animationType="slide"
        statusBarTranslucent
        onRequestClose={() => setTaskTargetPlotId(null)}
      >
        <View style={styles.modalOverlay}>
          <Pressable
            style={[styles.modalBackdrop, { backgroundColor: colors.scrim }]}
            onPress={() => setTaskTargetPlotId(null)}
          />
          <View
            style={[
              styles.modalSheet,
              { backgroundColor: colors.surface, paddingBottom: Math.max(insets.bottom, 16) + 12 },
            ]}
          >
            <View style={[styles.sheetHandle, { backgroundColor: colors.border }]} />
            <View style={styles.sheetHeader}>
              <Text style={[styles.sheetTitle, { fontFamily: fontFor(lang, 'extrabold'), color: colors.text }]}>
                {t.addCustomTask}
              </Text>
              <Pressable
                hitSlop={hitSlop}
                onPress={() => setTaskTargetPlotId(null)}
                style={[styles.iconBtn, { backgroundColor: colors.surfaceSubtle }]}
              >
                <Ionicons name="close" size={18} color={colors.text} />
              </Pressable>
            </View>

            <TextInput
              ref={taskTitleInputRef}
              defaultValue=""
              onChangeText={(txt) => {
                taskTitleRef.current = txt;
              }}
              placeholder={t.taskTitlePh}
              placeholderTextColor={colors.textMuted}
              style={[
                styles.input,
                { backgroundColor: colors.surfaceSubtle, color: colors.text, fontFamily: fontFor(lang, 'medium') },
              ]}
            />

            <Text style={[styles.fieldLabel, { fontFamily: fontFor(lang, 'semibold'), color: colors.textMuted }]}>
              {t.dueInLabel}
            </Text>
            <View style={styles.presetRow}>
              {DUE_IN_PRESETS.map((d) => {
                const active = d === dueInDays;
                return (
                  <Pressable
                    key={d}
                    onPress={() => {
                      Haptics.selectionAsync().catch(() => {});
                      setDueInDays(d);
                    }}
                    style={[
                      styles.presetChip,
                      { backgroundColor: active ? colors.accent : colors.surfaceSubtle },
                    ]}
                  >
                    <Text
                      style={[
                        styles.presetText,
                        tabularNums,
                        { fontFamily: numFont.bold, color: active ? '#FFFFFF' : colors.text },
                      ]}
                    >
                      {d === 0 ? t.today : d === 1 ? t.tomorrow : `+${d}d`}
                    </Text>
                  </Pressable>
                );
              })}
            </View>

            <Pressable
              onPress={() => {
                Haptics.selectionAsync().catch(() => {});
                setIsSprayTask((v) => !v);
              }}
              style={[
                styles.toggleRow,
                { backgroundColor: isSprayTask ? colors.warnBg : colors.surfaceSubtle },
              ]}
            >
              <Ionicons
                name={isSprayTask ? 'checkbox' : 'square-outline'}
                size={20}
                color={isSprayTask ? colors.warn : colors.textMuted}
              />
              <Text style={[styles.toggleText, { fontFamily: fontFor(lang, 'semibold'), color: colors.text }]}>
                {t.sprayTaskToggle}
              </Text>
            </Pressable>

            <PressScale haptic onPress={() => { void handleSaveTask(); }} style={[styles.saveBtn, { backgroundColor: colors.accent }]}>
              <Text style={[styles.saveBtnText, { fontFamily: fontFor(lang, 'bold') }]}>{t.addCustomTask}</Text>
            </PressScale>
          </View>
        </View>
      </Modal>

      {/* Modal 4: Log Harvest Sale */}
      <Modal
        visible={!!saleTargetPlotId}
        transparent
        animationType="slide"
        statusBarTranslucent
        onRequestClose={() => setSaleTargetPlotId(null)}
      >
        <View style={styles.modalOverlay}>
          <Pressable
            style={[styles.modalBackdrop, { backgroundColor: colors.scrim }]}
            onPress={() => setSaleTargetPlotId(null)}
          />
          <View
            style={[
              styles.modalSheet,
              { backgroundColor: colors.surface, paddingBottom: Math.max(insets.bottom, 16) + 12 },
            ]}
          >
            <View style={[styles.sheetHandle, { backgroundColor: colors.border }]} />
            <View style={styles.sheetHeader}>
              <Text style={[styles.sheetTitle, { fontFamily: fontFor(lang, 'extrabold'), color: colors.text }]}>
                {t.logSaleBtn}
              </Text>
              <Pressable
                hitSlop={hitSlop}
                onPress={() => setSaleTargetPlotId(null)}
                style={[styles.iconBtn, { backgroundColor: colors.surfaceSubtle }]}
              >
                <Ionicons name="close" size={18} color={colors.text} />
              </Pressable>
            </View>

            <TextInput
              ref={saleQtlInputRef}
              defaultValue=""
              onChangeText={(txt) => {
                saleQtlRef.current = txt;
              }}
              keyboardType="numeric"
              placeholder={t.saleQtlPh}
              placeholderTextColor={colors.textMuted}
              style={[
                styles.input,
                { backgroundColor: colors.surfaceSubtle, color: colors.text, fontFamily: numFont.semibold },
              ]}
            />

            <TextInput
              ref={saleRateInputRef}
              defaultValue=""
              onChangeText={(txt) => {
                saleRateRef.current = txt;
              }}
              keyboardType="numeric"
              placeholder={t.saleRatePh}
              placeholderTextColor={colors.textMuted}
              style={[
                styles.input,
                { backgroundColor: colors.surfaceSubtle, color: colors.text, fontFamily: numFont.semibold },
              ]}
            />

            <TextInput
              ref={saleMarketInputRef}
              defaultValue=""
              onChangeText={(txt) => {
                saleMarketRef.current = txt;
              }}
              placeholder={t.saleMarketPh}
              placeholderTextColor={colors.textMuted}
              style={[
                styles.input,
                { backgroundColor: colors.surfaceSubtle, color: colors.text, fontFamily: fontFor(lang, 'medium') },
              ]}
            />

            <PressScale haptic onPress={handleSaveSale} style={[styles.saveBtn, { backgroundColor: colors.positive }]}>
              <Text style={[styles.saveBtnText, { fontFamily: fontFor(lang, 'bold') }]}>{t.logSaleBtn}</Text>
            </PressScale>
          </View>
        </View>
      </Modal>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1 },
  content: { paddingHorizontal: 18, paddingTop: 10, gap: 12 },
  addHeaderBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
    paddingHorizontal: 13,
    paddingVertical: 8,
    borderRadius: radius.pill,
  },
  addHeaderText: { color: '#FFFFFF', fontSize: 12.5 },
  weatherStrip: {
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: StyleSheet.hairlineWidth,
    paddingHorizontal: 14,
    paddingVertical: 11,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
  },
  weatherStripText: { flex: 1, gap: 1 },
  weatherStripTitle: { fontSize: 13 },
  weatherStripSub: { fontSize: 12 },
  quickSection: { gap: 8 },
  quickTitle: { fontSize: 17 },
  quickSub: { fontSize: 13.5, lineHeight: 19, marginBottom: 4 },
  quickGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: 10 },
  quickCard: { width: '48.3%', borderRadius: radius.xl, borderCurve: 'continuous', padding: 15, gap: 9 },
  quickCardWide: { width: '100%', flexDirection: 'row', alignItems: 'center', gap: 12 },
  quickIcon: { width: 40, height: 40, borderRadius: radius.input, borderCurve: 'continuous', alignItems: 'center', justifyContent: 'center' },
  quickLabel: { fontSize: 15.5 },
  plotCard: { borderRadius: radius.xl, borderCurve: 'continuous', padding: 16, gap: 12 },
  plotHeader: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  plotIconWrap: { width: 40, height: 40, borderRadius: radius.input, borderCurve: 'continuous', alignItems: 'center', justifyContent: 'center' },
  plotTitleWrap: { flex: 1, gap: 1 },
  plotName: { fontSize: 17 },
  plotMeta: { fontSize: 12 },
  headerActions: { flexDirection: 'row', alignItems: 'center', gap: 6 },
  iconBtn: { width: 40, height: 40, borderRadius: radius.pill, alignItems: 'center', justifyContent: 'center' },
  kpiRow: { flexDirection: 'row', gap: 8 },
  kpiTile: { flex: 1, borderRadius: radius.input, borderCurve: 'continuous', paddingHorizontal: 10, paddingVertical: 9, gap: 2 },
  kpiLabel: { fontSize: 10.5 },
  kpiVal: { fontSize: 15 },
  profitRow: { flexDirection: 'row', gap: 8 },
  profitTile: { flex: 1, borderRadius: radius.input, borderCurve: 'continuous', paddingHorizontal: 11, paddingVertical: 8, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 6 },
  profitVal: { fontSize: 14 },
  flightBar: { flexDirection: 'row', alignItems: 'center', paddingHorizontal: 2 },
  flightNode: { width: 17, height: 17, borderRadius: 9, alignItems: 'center', justifyContent: 'center' },
  flightTrack: { flex: 1, height: 3, borderRadius: 1.5 },
  spotlight: { borderRadius: radius.card, borderCurve: 'continuous', padding: 15, gap: 6 },
  spotlightEyebrow: { fontSize: 11, textTransform: 'uppercase', letterSpacing: 0.3 },
  spotlightTitle: { fontSize: 16.5, color: '#FFFFFF' },
  spotlightDetail: { fontSize: 13, lineHeight: 18.5, color: 'rgba(255,255,255,0.84)' },
  doseChip: { flexDirection: 'row', alignItems: 'flex-start', gap: 6, backgroundColor: 'rgba(255,255,255,0.12)', borderRadius: radius.tag, paddingHorizontal: 9, paddingVertical: 6, marginTop: 2 },
  doseText: { flex: 1, fontSize: 12, color: '#FDE68A', lineHeight: 17 },
  waterRow: { flexDirection: 'row', alignItems: 'flex-start', gap: 6, paddingHorizontal: 2 },
  waterText: { flex: 1, fontSize: 12, color: '#BFDBFE', lineHeight: 17 },
  spotlightActions: { flexDirection: 'row', gap: 8, marginTop: 8 },
  spotBtnGhost: { flexDirection: 'row', alignItems: 'center', gap: 6, paddingHorizontal: 14, minHeight: 38, borderRadius: radius.pill, backgroundColor: 'rgba(255,255,255,0.14)' },
  spotBtnText: { fontSize: 13, color: '#FFFFFF' },
  spotBtnPrimary: { flex: 1, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 6, minHeight: 38, borderRadius: radius.pill },
  spotBtnPrimaryText: { fontSize: 13 },
  subTabTrack: { flexDirection: 'row', padding: 3, borderRadius: radius.pill, borderCurve: 'continuous' },
  subTabBtn: { flex: 1, minHeight: 34, borderRadius: radius.pill, alignItems: 'center', justifyContent: 'center', paddingHorizontal: 6 },
  subTabText: { fontSize: 12 },
  timeline: { gap: 10, paddingTop: 2 },
  timelineRow: { flexDirection: 'row', alignItems: 'flex-start', gap: 9 },
  timelineTextCol: { flex: 1, gap: 1 },
  timelineText: { fontSize: 13.5 },
  timelineDose: { fontSize: 11.5 },
  timelineDays: { fontSize: 11.5, marginTop: 1 },
  hintNote: { fontSize: 11, marginTop: 2, fontStyle: 'italic' },
  subBody: { gap: 8, paddingTop: 2 },
  diaryActionRow: { flexDirection: 'row', gap: 8 },
  inlineAddBtnHalf: { flex: 1, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 6, minHeight: 42, borderRadius: radius.input, borderCurve: 'continuous', paddingHorizontal: 8 },
  inlineAddBtn: { flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 6, minHeight: 42, borderRadius: radius.input, borderCurve: 'continuous' },
  inlineAddText: { fontSize: 13 },
  taskMetaRow: { flexDirection: 'row', alignItems: 'center', gap: 5 },
  emptyInline: { fontSize: 12.5, textAlign: 'center', paddingVertical: 10 },
  entryRow: { flexDirection: 'row', alignItems: 'center', gap: 10, borderRadius: radius.input, borderCurve: 'continuous', paddingHorizontal: 11, paddingVertical: 10 },
  entryIcon: { width: 32, height: 32, borderRadius: radius.tag, alignItems: 'center', justifyContent: 'center' },
  entryBody: { flex: 1, gap: 1 },
  entryTitle: { fontSize: 13.5 },
  entryMeta: { fontSize: 11.5 },
  entryCost: { fontSize: 13.5 },
  modalOverlay: { flex: 1, justifyContent: 'flex-end' },
  modalBackdrop: { position: 'absolute', top: 0, right: 0, bottom: 0, left: 0 },
  modalSheet: { borderTopLeftRadius: radius.hero, borderTopRightRadius: radius.hero, borderCurve: 'continuous', paddingHorizontal: 20, paddingTop: 10, gap: 13 },
  sheetHandle: { width: 38, height: 5, borderRadius: 3, alignSelf: 'center' },
  sheetHeader: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  sheetTitle: { fontSize: 20 },
  cropRow: { gap: 8 },
  cropChip: { paddingHorizontal: 14, paddingVertical: 9, borderRadius: radius.pill },
  cropChipText: { fontSize: 13 },
  input: { minHeight: 46, borderRadius: radius.input, borderCurve: 'continuous', paddingHorizontal: 14, fontSize: 14.5 },
  fieldLabel: { fontSize: 12.5 },
  presetRow: { flexDirection: 'row', gap: 7 },
  presetChip: { flex: 1, minHeight: 38, borderRadius: radius.pill, alignItems: 'center', justifyContent: 'center' },
  presetText: { fontSize: 12.5 },
  toggleRow: { flexDirection: 'row', alignItems: 'center', gap: 9, paddingHorizontal: 12, paddingVertical: 11, borderRadius: radius.input },
  toggleText: { fontSize: 13, flex: 1 },
  saveBtn: { minHeight: 50, borderRadius: radius.pill, alignItems: 'center', justifyContent: 'center', marginTop: 4 },
  saveBtnText: { color: '#FFFFFF', fontSize: 15.5 },
});
