import React, { useEffect, useState } from 'react';
import { Image, StyleSheet, Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import * as Speech from 'expo-speech';
import { speakAloud } from '../lib/api';
import { LANG_LOCALE, useSettings } from '../lib/i18n';
import { Lang, PlantHealth, PlantScanResult } from '../lib/types';
import { radius, tabularNums, useTheme } from '../theme/tokens';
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
    // Stop speech when a different scan result is opened
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [imageUri, result.crop_name, result.problem]);

  const healthMeta = (health: PlantHealth) => {
    switch (health) {
      case 'Healthy':
        return {
          bg: colors.accentTint,
          fg: colors.accent,
          icon: 'checkmark-circle' as const,
          label: t.healthLabels.Healthy,
        };
      case 'Mild Issue':
        return {
          bg: colors.warnBg,
          fg: colors.warn,
          icon: 'warning' as const,
          label: t.healthLabels['Mild Issue'],
        };
      case 'Serious Issue':
      default:
        return {
          bg: colors.negBg,
          fg: colors.neg,
          icon: 'alert-circle' as const,
          label: t.healthLabels['Serious Issue'],
        };
    }
  };

  const badge = healthMeta(result.plant_health);

  const formattedDate = createdAt
    ? new Date(createdAt).toLocaleString(LANG_LOCALE[activeLang], {
        day: 'numeric',
        month: 'short',
        hour: '2-digit',
        minute: '2-digit',
      })
    : null;

  const handleToggleSpeech = () => {
    if (speaking) {
      Speech.stop().catch(() => {});
      setSpeaking(false);
      return;
    }

    const s = t.scanSpeechLabels;
    const stepsText = result.treatment_steps
      .map((step, i) => `${i + 1}. ${step}`)
      .join('. ');
    const fullText = [
      `${s.crop}: ${result.crop_name}.`,
      `${s.status}: ${badge.label}.`,
      `${s.problem}: ${result.problem}`,
      `${s.water}: ${result.water_advice}`,
      `${s.fertilizer}: ${result.fertilizer_advice}`,
      stepsText ? `${s.steps}: ${stepsText}` : '',
      result.safety_note ? `${s.safety}: ${result.safety_note}` : '',
    ]
      .filter(Boolean)
      .join(' ');

    setSpeaking(true);
    speakAloud(fullText, speechLang, {
      onDone: () => setSpeaking(false),
      onStopped: () => setSpeaking(false),
      onError: () => setSpeaking(false),
    });
  };

  return (
    <View style={styles.container}>
      {/* Summary Header Card */}
      <View
        style={[
          styles.heroCard,
          { backgroundColor: colors.surface, borderColor: colors.border },
        ]}
      >
        <View style={styles.heroTop}>
          {imageUri ? (
            <Image
              source={{ uri: imageUri }}
              style={[
                styles.thumbnail,
                { backgroundColor: colors.surfaceSubtle, borderColor: colors.border },
              ]}
              resizeMode="cover"
            />
          ) : (
            <View
              style={[
                styles.thumbnail,
                styles.thumbFallback,
                { backgroundColor: colors.surfaceSubtle, borderColor: colors.border },
              ]}
            >
              <Ionicons name="leaf-outline" size={28} color={colors.textMuted} />
            </View>
          )}

          <View style={styles.heroInfo}>
            <Text style={[styles.cropName, { color: colors.text }]} numberOfLines={2}>
              {result.crop_name}
            </Text>

            <View style={styles.badgesRow}>
              <View style={[styles.healthBadge, { backgroundColor: badge.bg }]}>
                <Ionicons name={badge.icon} size={14} color={badge.fg} />
                <Text style={[styles.healthBadgeText, { color: badge.fg }]}>
                  {badge.label}
                </Text>
              </View>

              {offlineSaved ? (
                <View style={[styles.metaBadge, { backgroundColor: colors.surfaceSubtle }]}>
                  <Ionicons name="cloud-done-outline" size={12} color={colors.textMuted} />
                  <Text style={[styles.metaBadgeText, { color: colors.textMuted }]}>
                    {t.offlineBadge}
                  </Text>
                </View>
              ) : null}
            </View>

            {formattedDate ? (
              <Text style={[styles.dateText, tabularNums, { color: colors.textMuted }]}>
                {formattedDate}
              </Text>
            ) : null}
          </View>
        </View>

        {note?.trim() ? (
          <View
            style={[
              styles.noteBox,
              { backgroundColor: colors.surfaceSubtle, borderColor: colors.border },
            ]}
          >
            <Ionicons name="document-text-outline" size={15} color={colors.textMuted} />
            <Text style={[styles.noteText, { color: colors.textMuted }]}>
              <Text style={[styles.noteLabel, { color: colors.text }]}>
                {t.scanSavedNote}:{' '}
              </Text>
              {note.trim()}
            </Text>
          </View>
        ) : null}

        <PressScale
          haptic
          onPress={handleToggleSpeech}
          accessibilityRole="button"
          accessibilityLabel={speaking ? t.stopReading : t.readAloud}
          style={[
            styles.listenBtn,
            {
              backgroundColor: speaking ? colors.negBg : colors.accentTint,
              borderColor: speaking ? colors.neg : colors.accent,
            },
          ]}
        >
          <Ionicons
            name={speaking ? 'stop-circle' : 'volume-medium'}
            size={20}
            color={speaking ? colors.neg : colors.accent}
          />
          <Text
            style={[
              styles.listenLabel,
              { color: speaking ? colors.neg : colors.accent },
            ]}
          >
            {speaking ? t.stopReading : t.readAloud}
          </Text>
        </PressScale>
      </View>

      {/* Problem Summary */}
      <View
        style={[
          styles.infoCard,
          { backgroundColor: colors.surface, borderColor: colors.border },
        ]}
      >
        <View style={styles.cardHeader}>
          <View style={[styles.iconCircle, { backgroundColor: badge.bg }]}>
            <Ionicons name={badge.icon} size={18} color={badge.fg} />
          </View>
          <Text style={[styles.cardTitle, { color: colors.text }]}>
            {t.problemTitle}
          </Text>
        </View>
        <Text selectable style={[styles.cardBody, { color: colors.text }]}>
          {result.problem}
        </Text>
      </View>

      {/* Water Advice */}
      <View
        style={[
          styles.infoCard,
          { backgroundColor: colors.surface, borderColor: colors.border },
        ]}
      >
        <View style={styles.cardHeader}>
          <View style={[styles.iconCircle, { backgroundColor: colors.accentTint }]}>
            <Ionicons name="water-outline" size={18} color={colors.accent} />
          </View>
          <Text style={[styles.cardTitle, { color: colors.text }]}>
            {t.waterTitle}
          </Text>
        </View>
        <Text selectable style={[styles.cardBody, { color: colors.text }]}>
          {result.water_advice}
        </Text>
      </View>

      {/* Fertilizer / Input Advice */}
      <View
        style={[
          styles.infoCard,
          { backgroundColor: colors.surface, borderColor: colors.border },
        ]}
      >
        <View style={styles.cardHeader}>
          <View style={[styles.iconCircle, { backgroundColor: colors.accentTint }]}>
            <Ionicons name="leaf-outline" size={18} color={colors.accent} />
          </View>
          <Text style={[styles.cardTitle, { color: colors.text }]}>
            {t.fertilizerTitle}
          </Text>
        </View>
        <Text selectable style={[styles.cardBody, { color: colors.text }]}>
          {result.fertilizer_advice}
        </Text>
      </View>

      {/* Numbered Treatment Steps */}
      {result.treatment_steps.length > 0 ? (
        <View
          style={[
            styles.infoCard,
            { backgroundColor: colors.surface, borderColor: colors.border },
          ]}
        >
          <View style={styles.cardHeader}>
            <View style={[styles.iconCircle, { backgroundColor: colors.surfaceSubtle }]}>
              <Ionicons name="list-outline" size={18} color={colors.text} />
            </View>
            <Text style={[styles.cardTitle, { color: colors.text }]}>
              {t.treatmentTitle}
            </Text>
          </View>

          <View style={styles.stepsList}>
            {result.treatment_steps.map((step, index) => (
              <View key={`${index}-${step.slice(0, 12)}`} style={styles.stepRow}>
                <View style={[styles.stepBadge, { backgroundColor: colors.accent }]}>
                  <Text style={[styles.stepNumber, tabularNums, { color: colors.onAccent }]}>
                    {index + 1}
                  </Text>
                </View>
                <Text selectable style={[styles.stepText, { color: colors.text }]}>
                  {step}
                </Text>
              </View>
            ))}
          </View>
        </View>
      ) : null}

      {/* Safety Note Callout */}
      {result.safety_note ? (
        <View
          style={[
            styles.safetyCard,
            { backgroundColor: colors.warnBg, borderColor: colors.warn },
          ]}
        >
          <Ionicons name="shield-checkmark-outline" size={20} color={colors.warn} />
          <View style={styles.safetyContent}>
            <Text style={[styles.safetyTitle, { color: colors.warn }]}>
              {t.safetyTitle}
            </Text>
            <Text selectable style={[styles.safetyBody, { color: colors.text }]}>
              {result.safety_note}
            </Text>
          </View>
        </View>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    gap: 10,
  },
  heroCard: {
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: 1,
    padding: 16,
    gap: 12,
    boxShadow: '0 2px 10px rgba(26,25,22,0.06)',
  },
  heroTop: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 14,
  },
  thumbnail: {
    width: 80,
    height: 80,
    borderRadius: radius.input,
    borderCurve: 'continuous',
    borderWidth: StyleSheet.hairlineWidth,
  },
  thumbFallback: {
    alignItems: 'center',
    justifyContent: 'center',
  },
  heroInfo: {
    flex: 1,
    gap: 6,
  },
  cropName: {
    fontSize: 20,
    fontWeight: '800',
    letterSpacing: -0.4,
    lineHeight: 24,
  },
  badgesRow: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    alignItems: 'center',
    gap: 6,
  },
  healthBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    paddingHorizontal: 10,
    paddingVertical: 4,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
  },
  healthBadgeText: {
    fontSize: 12,
    fontWeight: '700',
  },
  metaBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
    paddingHorizontal: 8,
    paddingVertical: 4,
    borderRadius: radius.tag,
    borderCurve: 'continuous',
  },
  metaBadgeText: {
    fontSize: 11,
    fontWeight: '600',
  },
  dateText: {
    fontSize: 12,
    fontWeight: '500',
  },
  noteBox: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 8,
    padding: 10,
    borderRadius: radius.input,
    borderCurve: 'continuous',
    borderWidth: StyleSheet.hairlineWidth,
  },
  noteText: {
    flex: 1,
    fontSize: 13,
    lineHeight: 18,
  },
  noteLabel: {
    fontWeight: '700',
  },
  listenBtn: {
    minHeight: 46,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    borderWidth: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
  },
  listenLabel: {
    fontSize: 14,
    fontWeight: '700',
  },
  infoCard: {
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: 1,
    padding: 15,
    gap: 10,
    boxShadow: '0 1px 3px rgba(26,25,22,0.04)',
  },
  cardHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
  },
  iconCircle: {
    width: 34,
    height: 34,
    borderRadius: radius.pill,
    alignItems: 'center',
    justifyContent: 'center',
  },
  cardTitle: {
    fontSize: 15,
    fontWeight: '700',
    letterSpacing: -0.2,
  },
  cardBody: {
    fontSize: 15,
    lineHeight: 22,
    fontWeight: '400',
  },
  stepsList: {
    gap: 10,
  },
  stepRow: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 10,
  },
  stepBadge: {
    width: 26,
    height: 26,
    borderRadius: radius.pill,
    alignItems: 'center',
    justifyContent: 'center',
    marginTop: 1,
  },
  stepNumber: {
    fontSize: 13,
    fontWeight: '800',
  },
  stepText: {
    flex: 1,
    fontSize: 15,
    lineHeight: 22,
  },
  safetyCard: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 10,
    padding: 14,
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: 1,
  },
  safetyContent: {
    flex: 1,
    gap: 3,
  },
  safetyTitle: {
    fontSize: 13,
    fontWeight: '800',
    textTransform: 'uppercase',
    letterSpacing: 0.3,
  },
  safetyBody: {
    fontSize: 13,
    lineHeight: 19,
    fontWeight: '500',
  },
});
