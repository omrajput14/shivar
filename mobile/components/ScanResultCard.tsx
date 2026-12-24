import React, { useEffect, useState } from 'react';
import { Image, StyleSheet, Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import * as Speech from 'expo-speech';
import * as Haptics from 'expo-haptics';
import Svg, { Defs, LinearGradient, Rect, Stop } from 'react-native-svg';
import { speakAloud } from '../lib/api';
import { LANG_LOCALE, useSettings } from '../lib/i18n';
import { appendScanTaskToPlanner } from '../lib/plannerData';
import { Lang, PlantHealth, PlantScanResult } from '../lib/types';
import { cardShadow, fontFor, numFont, radius, tabularNums, useTheme } from '../theme/tokens';
import { PressScale } from './PressScale';

interface ScanResultCardProps {
  result: PlantScanResult;
  imageUri: string;
  note?: string;
  createdAt?: number;
  offlineSaved?: boolean;
  langOverride?: Lang;
}

export function ScanResultCard({
  result,
  imageUri,
  note,
  createdAt,
  offlineSaved = false,
  langOverride,
}: ScanResultCardProps) {
  const colors = useTheme();
  const { lang: activeLang, t } = useSettings();
  const speechLang = langOverride ?? activeLang;
  const [speaking, setSpeaking] = useState(false);
  const [addedToPlanner, setAddedToPlanner] = useState(false);

  useEffect(() => {
    setAddedToPlanner(false);
  }, [result, imageUri]);

  useEffect(() => {
    return () => {
      Speech.stop().catch(() => {});
    };
  }, []);

  useEffect(() => {
    if (speaking) {
      Speech.stop().catch(() => {});
      setSpeaking(false);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [result, imageUri]);

  const statusMeta = (health: PlantHealth) => {
    if (health === 'Healthy') {
      return {
        solid: colors.positive,
        icon: 'checkmark-circle' as const,
      };
    }
    if (health === 'Serious Issue') {
      return {
        solid: colors.neg,
        icon: 'alert-circle' as const,
      };
    }
    return {
      solid: colors.goldBright,
      icon: 'warning' as const,
    };
  };

  const sm = statusMeta(result.plant_health);
  const dateLabel = createdAt
    ? new Date(createdAt).toLocaleDateString(LANG_LOCALE[activeLang], {
        day: 'numeric',
        month: 'short',
        hour: '2-digit',
        minute: '2-digit',
      })
    : '';

  const toggleSpeech = () => {
    if (speaking) {
      Speech.stop().catch(() => {});
      setSpeaking(false);
      return;
    }
    const lbl = t.scanSpeechLabels;
    const text = [
      `${lbl.crop}: ${result.crop_name}`,
      `${lbl.status}: ${t.healthLabels[result.plant_health]}`,
      result.diagnosis ? `${lbl.diagnosis}: ${result.diagnosis}` : '',
      result.why_it_happened ? `${lbl.why}: ${result.why_it_happened}` : '',
      result.confidence_level && result.confidence_level !== 'High' && result.uncertainty_note
        ? result.uncertainty_note
        : '',
      `${lbl.problem}: ${result.problem}`,
      `${lbl.water}: ${result.water_advice}`,
      `${lbl.fertilizer}: ${result.fertilizer_advice}`,
      `${lbl.steps}: ${result.treatment_steps.join('. ')}`,
      `${lbl.safety}: ${result.safety_note}`,
    ]
      .filter(Boolean)
      .join('. ');

    setSpeaking(true);
    speakAloud(text, speechLang, {
      onDone: () => setSpeaking(false),
      onStopped: () => setSpeaking(false),
      onError: () => setSpeaking(false),
    });
  };

  return (
    <View style={styles.stack}>
      {/* 1. Full-Bleed Rounded Photo Hero */}
      <View style={[styles.photoHero, { backgroundColor: colors.obsidian }, cardShadow(colors.isDark)]}>
        <Image source={{ uri: imageUri }} style={styles.heroImg} />
        <View style={StyleSheet.absoluteFill} pointerEvents="none">
          <Svg width="100%" height="100%">
            <Defs>
              <LinearGradient id="heroScrim" x1="0%" y1="0%" x2="0%" y2="100%">
                <Stop offset="0%" stopColor="#141619" stopOpacity="0.28" />
                <Stop offset="45%" stopColor="#141619" stopOpacity="0.06" />
                <Stop offset="100%" stopColor="#141619" stopOpacity="0.86" />
              </LinearGradient>
            </Defs>
            <Rect width="100%" height="100%" fill="url(#heroScrim)" />
          </Svg>
        </View>

        <View style={styles.heroTopBar}>
          <View style={[styles.statusPill, { backgroundColor: sm.solid }]}>
            <Ionicons name={sm.icon} size={14} color="#FFFFFF" />
            <Text style={[styles.statusPillText, { fontFamily: fontFor(activeLang, 'bold') }]}>
              {t.healthLabels[result.plant_health]}
            </Text>
          </View>

          <PressScale
            haptic
            onPress={toggleSpeech}
            style={[
              styles.audioCircle,
              { backgroundColor: speaking ? colors.neg : 'rgba(255,255,255,0.92)' },
            ]}
            accessibilityLabel={speaking ? t.stopReading : t.readAloud}
          >
            <Ionicons
              name={speaking ? 'stop' : 'volume-medium'}
              size={18}
              color={speaking ? '#FFFFFF' : '#141619'}
            />
          </PressScale>
        </View>

        <View style={styles.heroBottomBar}>
          <View style={styles.heroTitleCol}>
            <Text
              style={[styles.heroCrop, { fontFamily: fontFor(activeLang, 'extrabold') }]}
              numberOfLines={1}
            >
              {result.crop_name}
            </Text>
            {dateLabel ? (
              <Text style={[styles.heroDate, tabularNums, { fontFamily: numFont.medium }]}>
                {dateLabel}
              </Text>
            ) : null}
          </View>
          {offlineSaved ? (
            <View style={styles.offlinePill}>
              <Text style={[styles.offlinePillText, { fontFamily: fontFor(activeLang, 'semibold') }]}>
                {t.offlineBadge}
              </Text>
            </View>
          ) : null}
        </View>
      </View>

      {/* 2. Editorial Diagnosis & Root Cause Dossier Card */}
      <View
        style={[
          styles.dossierCard,
          { backgroundColor: colors.surface },
          cardShadow(colors.isDark),
        ]}
      >
        {note ? (
          <View style={[styles.noteChip, { backgroundColor: colors.surfaceSubtle }]}>
            <Ionicons name="document-text-outline" size={13} color={colors.textMuted} />
            <Text
              style={[
                styles.noteText,
                { fontFamily: fontFor(activeLang, 'medium'), color: colors.textMuted },
              ]}
              numberOfLines={2}
            >
              {t.scanSavedNote}: {note}
            </Text>
          </View>
        ) : null}

        {result.diagnosis ? (
          <View style={styles.diagBlock}>
            <Text
              style={[
                styles.microLabel,
                { fontFamily: fontFor(activeLang, 'bold'), color: sm.solid },
              ]}
            >
              {t.diagnosisTitle}
            </Text>
            <Text
              selectable
              style={[
                styles.diagHeadline,
                { fontFamily: fontFor(activeLang, 'extrabold'), color: colors.text },
              ]}
            >
              {result.diagnosis}
            </Text>
          </View>
        ) : null}

        {result.confidence_pct != null && result.confidence_level ? (
          <View style={styles.confBlock}>
            <View style={styles.confHeader}>
              <Text
                style={[
                  styles.confLabel,
                  {
                    fontFamily: fontFor(activeLang, 'bold'),
                    color:
                      result.confidence_level === 'High'
                        ? colors.positive
                        : result.confidence_level === 'Medium'
                        ? colors.warn
                        : colors.neg,
                  },
                ]}
              >
                {t.confidenceLabels[result.confidence_level]}
              </Text>
              <Text
                style={[
                  styles.confPct,
                  tabularNums,
                  { fontFamily: numFont.bold, color: colors.text },
                ]}
              >
                {result.confidence_pct}%
              </Text>
            </View>
            <View style={[styles.confTrack, { backgroundColor: colors.surfaceSubtle }]}>
              <View
                style={[
                  styles.confFill,
                  {
                    width: `${Math.max(6, Math.min(100, result.confidence_pct))}%`,
                    backgroundColor:
                      result.confidence_level === 'High'
                        ? colors.positive
                        : result.confidence_level === 'Medium'
                        ? colors.goldBright
                        : colors.neg,
                  },
                ]}
              />
            </View>
          </View>
        ) : null}

        {result.uncertainty_note ? (
          <View style={[styles.uncertaintyRow, { backgroundColor: colors.surfaceSubtle }]}>
            <Ionicons name="information-circle-outline" size={16} color={colors.textMuted} />
            <View style={styles.uncertaintyCol}>
              <Text
                style={[
                  styles.microLabel,
                  { fontFamily: fontFor(activeLang, 'bold'), color: colors.textMuted },
                ]}
              >
                {t.fieldCheckTitle}
              </Text>
              <Text
                style={[
                  styles.uncertaintyText,
                  { fontFamily: fontFor(activeLang, 'medium'), color: colors.text },
                ]}
              >
                {result.uncertainty_note}
              </Text>
            </View>
          </View>
        ) : null}

        {result.why_it_happened ? (
          <View
            style={[
              styles.whyBox,
              {
                backgroundColor: colors.surfaceSubtle,
                borderLeftColor: colors.accent,
              },
            ]}
          >
            <Text
              style={[
                styles.microLabel,
                { fontFamily: fontFor(activeLang, 'bold'), color: colors.accent },
              ]}
            >
              {t.whyHappenedTitle}
            </Text>
            <Text
              style={[
                styles.bodyText,
                { fontFamily: fontFor(activeLang, 'regular'), color: colors.text },
              ]}
            >
              {result.why_it_happened}
            </Text>
          </View>
        ) : null}

        <View style={styles.diagBlock}>
          <Text
            style={[
              styles.microLabel,
              { fontFamily: fontFor(activeLang, 'bold'), color: colors.textMuted },
            ]}
          >
            {t.problemTitle}
          </Text>
          <Text
            style={[
              styles.bodyText,
              { fontFamily: fontFor(activeLang, 'regular'), color: colors.text },
            ]}
          >
            {result.problem}
          </Text>
        </View>
      </View>

      {/* 3. 2-Column Bento Water & Fertilizer Advice */}
      <View style={styles.twoCol}>
        <View
          style={[
            styles.bentoCard,
            { backgroundColor: colors.infoSoft },
            cardShadow(colors.isDark),
          ]}
        >
          <View style={[styles.bentoIcon, { backgroundColor: colors.infoBg }]}>
            <Ionicons name="water" size={17} color={colors.info} />
          </View>
          <Text
            style={[
              styles.bentoTitle,
              { fontFamily: fontFor(activeLang, 'bold'), color: colors.text },
            ]}
          >
            {t.waterTitle}
          </Text>
          <Text
            style={[
              styles.bentoBody,
              { fontFamily: fontFor(activeLang, 'regular'), color: colors.textMuted },
            ]}
          >
            {result.water_advice}
          </Text>
        </View>

        <View
          style={[
            styles.bentoCard,
            { backgroundColor: colors.positiveSoft },
            cardShadow(colors.isDark),
          ]}
        >
          <View style={[styles.bentoIcon, { backgroundColor: colors.positiveBg }]}>
            <Ionicons name="leaf" size={17} color={colors.positive} />
          </View>
          <Text
            style={[
              styles.bentoTitle,
              { fontFamily: fontFor(activeLang, 'bold'), color: colors.text },
            ]}
          >
            {t.fertilizerTitle}
          </Text>
          <Text
            style={[
              styles.bentoBody,
              { fontFamily: fontFor(activeLang, 'regular'), color: colors.textMuted },
            ]}
          >
            {result.fertilizer_advice}
          </Text>
        </View>
      </View>

      {/* 4. Connected Vertical Treatment Protocol Timeline */}
      <View
        style={[
          styles.dossierCard,
          { backgroundColor: colors.surface },
          cardShadow(colors.isDark),
        ]}
      >
        <View style={styles.protocolHeader}>
          <Text
            style={[
              styles.protocolTitle,
              { fontFamily: fontFor(activeLang, 'extrabold'), color: colors.text },
            ]}
          >
            {t.treatmentTitle}
          </Text>
          <Text
            style={[
              styles.protocolSub,
              { fontFamily: fontFor(activeLang, 'medium'), color: colors.textMuted },
            ]}
          >
            {t.protocolSubtitle}
          </Text>
        </View>

        <View style={styles.timeline}>
          {result.treatment_steps.map((step, i) => {
            const isLast = i === result.treatment_steps.length - 1;
            const nodeBg = i === 1 ? colors.accent : colors.obsidian;
            return (
              <View key={i} style={styles.timelineRow}>
                <View style={styles.nodeCol}>
                  <View style={[styles.stepNode, { backgroundColor: nodeBg }]}>
                    <Text style={[styles.stepNodeText, tabularNums, { fontFamily: numFont.bold }]}>
                      {i + 1}
                    </Text>
                  </View>
                  {!isLast ? (
                    <View style={[styles.spine, { backgroundColor: colors.border }]} />
                  ) : null}
                </View>
                <View style={[styles.stepContent, !isLast && styles.stepGap]}>
                  <Text
                    selectable
                    style={[
                      styles.stepText,
                      { fontFamily: fontFor(activeLang, 'medium'), color: colors.text },
                    ]}
                  >
                    {step}
                  </Text>
                </View>
              </View>
            );
          })}
        </View>
      </View>

      {/* 5. Compact Safety Advisory Strip */}
      <View style={[styles.safetyCard, { backgroundColor: colors.warnBg }]}>
        <Ionicons name="shield-checkmark" size={19} color={colors.warn} />
        <View style={styles.safetyBody}>
          <Text
            style={[
              styles.microLabel,
              { fontFamily: fontFor(activeLang, 'bold'), color: colors.warn },
            ]}
          >
            {t.safetyTitle}
          </Text>
          <Text
            style={[
              styles.safetyText,
              { fontFamily: fontFor(activeLang, 'medium'), color: colors.text },
            ]}
          >
            {result.safety_note}
          </Text>
        </View>
      </View>

      {/* 6. Connect Scan → Planner Reminder */}
      {result.plant_health !== 'Healthy' ? (
        <PressScale
          haptic
          disabled={addedToPlanner}
          onPress={() => {
            appendScanTaskToPlanner(
              result.crop_name,
              result.diagnosis || result.problem,
              result.treatment_steps[1] || result.treatment_steps[0] || '',
              speechLang
            ).then((ok) => {
              if (ok) {
                Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success).catch(() => {});
                setAddedToPlanner(true);
              }
            });
          }}
          style={[
            styles.plannerLinkBtn,
            {
              backgroundColor: addedToPlanner ? colors.positiveSoft : colors.surface,
              borderColor: colors.positive,
            },
            cardShadow(colors.isDark),
          ]}
        >
          <Ionicons
            name={addedToPlanner ? 'checkmark-circle' : 'calendar-outline'}
            size={18}
            color={colors.positive}
          />
          <Text
            style={[
              styles.plannerLinkText,
              { fontFamily: fontFor(activeLang, 'bold'), color: colors.positive },
            ]}
          >
            {addedToPlanner ? t.addedToPlanner : t.addScanToPlanner}
          </Text>
        </PressScale>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { gap: 12 },
  photoHero: {
    height: 204,
    borderRadius: radius.hero,
    borderCurve: 'continuous',
    overflow: 'hidden',
    position: 'relative',
  },
  heroImg: {
    width: '100%',
    height: '100%',
    resizeMode: 'cover',
  },
  heroTopBar: {
    position: 'absolute',
    top: 12,
    left: 12,
    right: 12,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  statusPill: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    paddingHorizontal: 11,
    paddingVertical: 6,
    borderRadius: radius.pill,
  },
  statusPillText: {
    color: '#FFFFFF',
    fontSize: 12,
  },
  audioCircle: {
    width: 40,
    height: 40,
    borderRadius: 20,
    alignItems: 'center',
    justifyContent: 'center',
  },
  heroBottomBar: {
    position: 'absolute',
    bottom: 12,
    left: 14,
    right: 14,
    flexDirection: 'row',
    alignItems: 'flex-end',
    justifyContent: 'space-between',
    gap: 8,
  },
  heroTitleCol: { flex: 1, gap: 1 },
  heroCrop: {
    fontSize: 21,
    color: '#FFFFFF',
    letterSpacing: -0.3,
  },
  heroDate: {
    fontSize: 12,
    color: 'rgba(255,255,255,0.78)',
  },
  offlinePill: {
    backgroundColor: 'rgba(255,255,255,0.2)',
    paddingHorizontal: 9,
    paddingVertical: 3,
    borderRadius: radius.pill,
  },
  offlinePillText: {
    color: '#FFFFFF',
    fontSize: 11,
  },
  dossierCard: {
    borderRadius: radius.xl,
    borderCurve: 'continuous',
    padding: 18,
    gap: 14,
  },
  noteChip: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    paddingHorizontal: 10,
    paddingVertical: 7,
    borderRadius: radius.input,
  },
  noteText: { fontSize: 12, flex: 1 },
  diagBlock: { gap: 4 },
  microLabel: {
    fontSize: 11,
    letterSpacing: 0.4,
    textTransform: 'uppercase',
  },
  diagHeadline: {
    fontSize: 20,
    lineHeight: 26,
    letterSpacing: -0.3,
  },
  confBlock: {
    gap: 5,
  },
  confHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  confLabel: {
    fontSize: 12,
  },
  confPct: {
    fontSize: 12.5,
  },
  confTrack: {
    height: 6,
    borderRadius: radius.pill,
    overflow: 'hidden',
  },
  confFill: {
    height: '100%',
    borderRadius: radius.pill,
  },
  uncertaintyRow: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 8,
    paddingHorizontal: 11,
    paddingVertical: 9,
    borderRadius: radius.input,
    borderCurve: 'continuous',
  },
  uncertaintyCol: {
    flex: 1,
    gap: 2,
  },
  uncertaintyText: {
    fontSize: 12.5,
    lineHeight: 18,
  },
  whyBox: {
    borderRadius: radius.input,
    borderCurve: 'continuous',
    borderLeftWidth: 3,
    padding: 13,
    gap: 4,
  },
  bodyText: {
    fontSize: 14.5,
    lineHeight: 21,
  },
  twoCol: {
    flexDirection: 'row',
    gap: 10,
  },
  bentoCard: {
    flex: 1,
    borderRadius: radius.xl,
    borderCurve: 'continuous',
    padding: 14,
    gap: 6,
  },
  bentoIcon: {
    width: 34,
    height: 34,
    borderRadius: radius.input,
    borderCurve: 'continuous',
    alignItems: 'center',
    justifyContent: 'center',
  },
  bentoTitle: { fontSize: 13.5, lineHeight: 18 },
  bentoBody: { fontSize: 12.5, lineHeight: 18 },
  protocolHeader: { gap: 1 },
  protocolTitle: { fontSize: 17, letterSpacing: -0.2 },
  protocolSub: { fontSize: 12 },
  timeline: { paddingTop: 2 },
  timelineRow: {
    flexDirection: 'row',
    gap: 12,
  },
  nodeCol: {
    width: 26,
    alignItems: 'center',
  },
  stepNode: {
    width: 26,
    height: 26,
    borderRadius: 13,
    alignItems: 'center',
    justifyContent: 'center',
  },
  stepNodeText: {
    color: '#FFFFFF',
    fontSize: 12,
  },
  spine: {
    width: 2,
    flex: 1,
    marginVertical: 3,
    borderRadius: 1,
  },
  stepContent: {
    flex: 1,
    paddingTop: 2,
  },
  stepGap: {
    paddingBottom: 16,
  },
  stepText: {
    fontSize: 14,
    lineHeight: 21,
  },
  safetyCard: {
    borderRadius: radius.card,
    borderCurve: 'continuous',
    padding: 14,
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 10,
  },
  safetyBody: { flex: 1, gap: 2 },
  safetyText: { fontSize: 13, lineHeight: 18.5 },
  plannerLinkBtn: {
    minHeight: 48,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    borderWidth: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    paddingHorizontal: 16,
  },
  plannerLinkText: { fontSize: 13.5 },
});
