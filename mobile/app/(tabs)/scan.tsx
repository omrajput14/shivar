import React, { useCallback, useEffect, useRef, useState } from 'react';
import {
  ActivityIndicator,
  Alert,
  Image,
  Keyboard,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import * as ImagePicker from 'expo-image-picker';
import { Ionicons } from '@expo/vector-icons';
import { AppHeader } from '../../components/AppHeader';
import { PressScale } from '../../components/PressScale';
import { ScanResultCard } from '../../components/ScanResultCard';
import { SkeletonCard } from '../../components/SkeletonCard';
import { ScanApiError, scanPlant } from '../../lib/api';
import { LANG_LOCALE, useSettings } from '../../lib/i18n';
import { clearScanHistory, loadScanHistory, saveScanResult } from '../../lib/scanHistory';
import { PlantHealth, SavedScan } from '../../lib/types';
import { radius, tabularNums, useTheme } from '../../theme/tokens';

export default function ScanScreen() {
  const colors = useTheme();
  const { lang, t } = useSettings();

  const scrollRef = useRef<React.ComponentRef<typeof ScrollView>>(null);
  const noteInputRef = useRef<React.ComponentRef<typeof TextInput>>(null);

  const [note, setNote] = useState('');
  const [selectedUri, setSelectedUri] = useState<string | null>(null);
  const [analyzing, setAnalyzing] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [errorKind, setErrorKind] = useState<'permission' | 'api' | null>(null);
  const [activeScan, setActiveScan] = useState<SavedScan | null>(null);
  const [activeIsFromHistory, setActiveIsFromHistory] = useState(false);
  const [history, setHistory] = useState<SavedScan[]>([]);

  useEffect(() => {
    loadScanHistory().then(setHistory).catch(() => {});
  }, []);

  const runScan = useCallback(
    async (imageUri: string, noteText: string) => {
      Keyboard.dismiss();
      setSelectedUri(imageUri);
      setErrorMessage(null);
      setErrorKind(null);
      setAnalyzing(true);
      setActiveScan(null);
      setActiveIsFromHistory(false);

      try {
        const { result, compressedUri } = await scanPlant(imageUri, noteText, lang);
        const savedEntry: SavedScan = {
          id: `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
          createdAt: Date.now(),
          imageUri: compressedUri,
          note: noteText.trim(),
          lang,
          result,
        };
        setActiveScan(savedEntry);
        setSelectedUri(compressedUri);
        const updated = await saveScanResult(savedEntry);
        setHistory(updated);
      } catch (err: unknown) {
        setErrorKind('api');
        if (err instanceof ScanApiError) {
          if (err.message) {
            setErrorMessage(err.message);
          } else if (err.code === 'timeout') {
            setErrorMessage(t.scanTimeout);
          } else if (err.code === 'network') {
            setErrorMessage(t.scanNetworkError);
          } else {
            setErrorMessage(t.scanErrorDefault);
          }
        } else {
          setErrorMessage(t.scanErrorDefault);
        }
      } finally {
        setAnalyzing(false);
      }
    },
    [lang, t.scanErrorDefault, t.scanNetworkError, t.scanTimeout]
  );

  const handleTakePhoto = async () => {
    if (analyzing) return;
    setErrorMessage(null);
    setErrorKind(null);

    const perm = await ImagePicker.requestCameraPermissionsAsync();
    if (!perm.granted) {
      setErrorKind('permission');
      setErrorMessage(t.permCameraDenied);
      return;
    }

    const picked = await ImagePicker.launchCameraAsync({
      mediaTypes: ['images'],
      allowsEditing: false,
      quality: 0.9,
      exif: false,
    });

    if (!picked.canceled && picked.assets[0]?.uri) {
      await runScan(picked.assets[0].uri, note);
    }
  };

  const handlePickGallery = async () => {
    if (analyzing) return;
    setErrorMessage(null);
    setErrorKind(null);

    const perm = await ImagePicker.requestMediaLibraryPermissionsAsync();
    if (!perm.granted) {
      setErrorKind('permission');
      setErrorMessage(t.permGalleryDenied);
      return;
    }

    const picked = await ImagePicker.launchImageLibraryAsync({
      mediaTypes: ['images'],
      allowsEditing: false,
      quality: 0.9,
      exif: false,
    });

    if (!picked.canceled && picked.assets[0]?.uri) {
      await runScan(picked.assets[0].uri, note);
    }
  };

  const handleRetry = () => {
    if (selectedUri) {
      void runScan(selectedUri, note);
    }
  };

  const handleReset = () => {
    setActiveScan(null);
    setActiveIsFromHistory(false);
    setSelectedUri(null);
    setErrorMessage(null);
    setErrorKind(null);
    setNote('');
    noteInputRef.current?.clear();
    scrollRef.current?.scrollTo({ y: 0, animated: true });
  };

  const handleClearHistory = () => {
    Alert.alert(t.recentScans, `${t.clearHistory}?`, [
      { text: t.close, style: 'cancel' },
      {
        text: t.clearHistory,
        style: 'destructive',
        onPress: () => {
          clearScanHistory()
            .then(() => {
              setHistory([]);
              if (activeIsFromHistory) {
                setActiveScan(null);
                setActiveIsFromHistory(false);
              }
            })
            .catch(() => {});
        },
      },
    ]);
  };

  const healthColors = (health: PlantHealth) => {
    switch (health) {
      case 'Healthy':
        return { bg: colors.accentTint, fg: colors.accent };
      case 'Mild Issue':
        return { bg: colors.warnBg, fg: colors.warn };
      case 'Serious Issue':
      default:
        return { bg: colors.negBg, fg: colors.neg };
    }
  };

  return (
    <View style={[styles.screen, { backgroundColor: colors.bg }]}>
      <AppHeader />

      <ScrollView
        ref={scrollRef}
        contentContainerStyle={styles.content}
        keyboardShouldPersistTaps="handled"
      >
        {/* Top Capture Card */}
        <View
          style={[
            styles.captureCard,
            { backgroundColor: colors.surface, borderColor: colors.border },
          ]}
        >
          <View style={styles.captureHeader}>
            <View style={[styles.headerIconWrap, { backgroundColor: colors.accentTint }]}>
              <Ionicons name="scan-outline" size={22} color={colors.accent} />
            </View>
            <View style={styles.headerTextWrap}>
              <Text style={[styles.captureTitle, { color: colors.text }]}>{t.scanTitle}</Text>
              <Text style={[styles.captureTip, { color: colors.textMuted }]}>{t.scanTip}</Text>
            </View>
          </View>

          <View style={styles.noteWrap}>
            <Text style={[styles.noteLabel, { color: colors.textMuted }]}>{t.scanNoteLabel}</Text>
            <View
              style={[
                styles.noteInputBox,
                { backgroundColor: colors.bg, borderColor: colors.border },
              ]}
            >
              <TextInput
                ref={noteInputRef}
                defaultValue={note}
                onChangeText={setNote}
                placeholder={t.scanNotePlaceholder}
                placeholderTextColor={colors.textMuted}
                maxLength={500}
                returnKeyType="done"
                editable={!analyzing}
                style={[styles.noteInput, { color: colors.text }]}
              />
              {note.length > 0 && !analyzing ? (
                <Pressable
                  onPress={() => {
                    setNote('');
                    noteInputRef.current?.clear();
                  }}
                  style={styles.clearNoteBtn}
                  accessibilityLabel={t.clearSearch}
                >
                  <Ionicons name="close-circle" size={18} color={colors.textMuted} />
                </Pressable>
              ) : null}
            </View>
          </View>

          <View style={styles.actionsCol}>
            <PressScale
              haptic
              disabled={analyzing}
              onPress={handleTakePhoto}
              accessibilityRole="button"
              accessibilityLabel={t.takePhoto}
              style={[
                styles.primaryActionBtn,
                {
                  backgroundColor: colors.accent,
                  opacity: analyzing ? 0.6 : 1,
                },
              ]}
            >
              <Ionicons name="camera" size={22} color={colors.onAccent} />
              <Text style={[styles.primaryActionText, { color: colors.onAccent }]}>
                {t.takePhoto}
              </Text>
            </PressScale>

            <PressScale
              haptic
              disabled={analyzing}
              onPress={handlePickGallery}
              accessibilityRole="button"
              accessibilityLabel={t.uploadGallery}
              style={[
                styles.secondaryActionBtn,
                {
                  backgroundColor: colors.surfaceSubtle,
                  borderColor: colors.border,
                  opacity: analyzing ? 0.6 : 1,
                },
              ]}
            >
              <Ionicons name="images" size={20} color={colors.text} />
              <Text style={[styles.secondaryActionText, { color: colors.text }]}>
                {t.uploadGallery}
              </Text>
            </PressScale>
          </View>
        </View>

        {/* Inline Error / Permission Banner */}
        {errorMessage ? (
          <View
            style={[
              styles.errorBanner,
              {
                backgroundColor: errorKind === 'permission' ? colors.warnBg : colors.negBg,
                borderColor: errorKind === 'permission' ? colors.warn : colors.neg,
              },
            ]}
          >
            <View style={styles.errorTopRow}>
              <Ionicons
                name={errorKind === 'permission' ? 'lock-closed-outline' : 'alert-circle-outline'}
                size={20}
                color={errorKind === 'permission' ? colors.warn : colors.neg}
              />
              <Text
                style={[
                  styles.errorText,
                  { color: errorKind === 'permission' ? colors.warn : colors.neg },
                ]}
              >
                {errorMessage}
              </Text>
            </View>

            {errorKind === 'api' && selectedUri ? (
              <View style={styles.errorActionsRow}>
                <PressScale
                  haptic
                  onPress={handleRetry}
                  style={[styles.errorBtn, { backgroundColor: colors.accent }]}
                >
                  <Ionicons name="refresh" size={16} color={colors.onAccent} />
                  <Text style={[styles.errorBtnText, { color: colors.onAccent }]}>{t.retry}</Text>
                </PressScale>
                <PressScale
                  haptic
                  onPress={handleReset}
                  style={[
                    styles.errorBtn,
                    { backgroundColor: colors.surface, borderColor: colors.border, borderWidth: 1 },
                  ]}
                >
                  <Ionicons name="camera-outline" size={16} color={colors.text} />
                  <Text style={[styles.errorBtnText, { color: colors.text }]}>
                    {t.retakePhoto}
                  </Text>
                </PressScale>
              </View>
            ) : null}
          </View>
        ) : null}

        {/* Analyzing State with Preview + Skeleton Cards */}
        {analyzing ? (
          <View style={styles.analyzingWrap}>
            <View
              style={[
                styles.analyzingCard,
                { backgroundColor: colors.surface, borderColor: colors.border },
              ]}
            >
              {selectedUri ? (
                <Image
                  source={{ uri: selectedUri }}
                  style={[
                    styles.previewImage,
                    { backgroundColor: colors.surfaceSubtle, borderColor: colors.border },
                  ]}
                  resizeMode="cover"
                />
              ) : null}
              <View style={styles.analyzingTextWrap}>
                <View style={styles.analyzingTitleRow}>
                  <ActivityIndicator size="small" color={colors.accent} />
                  <Text style={[styles.analyzingTitle, { color: colors.text }]}>
                    {t.analyzingTitle}
                  </Text>
                </View>
                <Text style={[styles.analyzingDesc, { color: colors.textMuted }]}>
                  {t.analyzingDesc}
                </Text>
              </View>
            </View>
            <SkeletonCard height={92} />
            <SkeletonCard height={92} />
            <SkeletonCard height={116} />
          </View>
        ) : null}

        {/* Active Scan Result */}
        {!analyzing && activeScan ? (
          <View style={styles.resultSection}>
            <ScanResultCard
              result={activeScan.result}
              imageUri={activeScan.imageUri}
              note={activeScan.note}
              createdAt={activeScan.createdAt}
              offlineSaved={activeIsFromHistory}
              langOverride={activeScan.lang}
            />
          </View>
        ) : null}

        {/* Offline Recent Scans List */}
        <View style={styles.historySection}>
          <View style={styles.historyHeader}>
            <View style={styles.historyTitleRow}>
              <Text style={[styles.historyTitle, { color: colors.text }]}>{t.recentScans}</Text>
              {history.length > 0 ? (
                <View style={[styles.countPill, { backgroundColor: colors.surfaceSubtle }]}>
                  <Text style={[styles.countPillText, tabularNums, { color: colors.textMuted }]}>
                    {history.length}
                  </Text>
                </View>
              ) : null}
            </View>
            {history.length > 0 ? (
              <Pressable onPress={handleClearHistory} style={styles.clearHistBtn}>
                <Ionicons name="trash-outline" size={14} color={colors.textMuted} />
                <Text style={[styles.clearHistText, { color: colors.textMuted }]}>
                  {t.clearHistory}
                </Text>
              </Pressable>
            ) : null}
          </View>

          {history.length === 0 ? (
            <View
              style={[
                styles.emptyHistoryCard,
                { backgroundColor: colors.surface, borderColor: colors.border },
              ]}
            >
              <Ionicons name="time-outline" size={24} color={colors.textMuted} />
              <Text style={[styles.emptyHistoryText, { color: colors.textMuted }]}>
                {t.noHistory}
              </Text>
            </View>
          ) : (
            <View style={styles.historyList}>
              {history.map((item) => {
                const hc = healthColors(item.result.plant_health);
                const selected = activeScan?.id === item.id;
                const dateLabel = new Date(item.createdAt).toLocaleString(LANG_LOCALE[lang], {
                  day: 'numeric',
                  month: 'short',
                  hour: '2-digit',
                  minute: '2-digit',
                });

                return (
                  <Pressable
                    key={item.id}
                    onPress={() => {
                      setErrorMessage(null);
                      setErrorKind(null);
                      setActiveScan(item);
                      setActiveIsFromHistory(true);
                      scrollRef.current?.scrollTo({ y: 260, animated: true });
                    }}
                    style={({ pressed }) => [
                      styles.historyRow,
                      {
                        backgroundColor: pressed ? colors.surfaceSubtle : colors.surface,
                        borderColor: selected ? colors.accent : colors.border,
                      },
                    ]}
                  >
                    <Image
                      source={{ uri: item.imageUri }}
                      style={[styles.historyThumb, { backgroundColor: colors.surfaceSubtle }]}
                      resizeMode="cover"
                    />
                    <View style={styles.historyRowBody}>
                      <Text style={[styles.historyCrop, { color: colors.text }]} numberOfLines={1}>
                        {item.result.crop_name}
                      </Text>
                      <View style={styles.historyMetaRow}>
                        <View style={[styles.historyBadge, { backgroundColor: hc.bg }]}>
                          <Text style={[styles.historyBadgeText, { color: hc.fg }]}>
                            {t.healthLabels[item.result.plant_health]}
                          </Text>
                        </View>
                        <Text
                          style={[styles.historyDate, tabularNums, { color: colors.textMuted }]}
                        >
                          {dateLabel}
                        </Text>
                      </View>
                    </View>
                    <Ionicons name="chevron-forward" size={18} color={colors.textMuted} />
                  </Pressable>
                );
              })}
            </View>
          )}
        </View>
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
    gap: 14,
    paddingBottom: 32,
  },
  captureCard: {
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: 1,
    padding: 16,
    gap: 14,
    boxShadow: '0 2px 10px rgba(26,25,22,0.06)',
  },
  captureHeader: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 12,
  },
  headerIconWrap: {
    width: 42,
    height: 42,
    borderRadius: radius.input,
    borderCurve: 'continuous',
    alignItems: 'center',
    justifyContent: 'center',
  },
  headerTextWrap: {
    flex: 1,
    gap: 4,
  },
  captureTitle: {
    fontSize: 18,
    fontWeight: '800',
    letterSpacing: -0.3,
  },
  captureTip: {
    fontSize: 13,
    lineHeight: 19,
    fontWeight: '500',
  },
  noteWrap: {
    gap: 6,
  },
  noteLabel: {
    fontSize: 12,
    fontWeight: '700',
  },
  noteInputBox: {
    flexDirection: 'row',
    alignItems: 'center',
    minHeight: 46,
    paddingHorizontal: 12,
    borderRadius: radius.input,
    borderCurve: 'continuous',
    borderWidth: 1,
  },
  noteInput: {
    flex: 1,
    fontSize: 14,
    paddingVertical: 10,
  },
  clearNoteBtn: {
    padding: 4,
  },
  actionsCol: {
    gap: 10,
  },
  primaryActionBtn: {
    minHeight: 54,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 10,
    paddingHorizontal: 18,
  },
  primaryActionText: {
    fontSize: 16,
    fontWeight: '800',
  },
  secondaryActionBtn: {
    minHeight: 52,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    borderWidth: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 10,
    paddingHorizontal: 18,
  },
  secondaryActionText: {
    fontSize: 15,
    fontWeight: '700',
  },
  errorBanner: {
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: 1,
    padding: 14,
    gap: 12,
  },
  errorTopRow: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 10,
  },
  errorText: {
    flex: 1,
    fontSize: 14,
    lineHeight: 20,
    fontWeight: '600',
  },
  errorActionsRow: {
    flexDirection: 'row',
    gap: 10,
  },
  errorBtn: {
    flex: 1,
    minHeight: 44,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 6,
    paddingHorizontal: 14,
  },
  errorBtnText: {
    fontSize: 14,
    fontWeight: '700',
  },
  analyzingWrap: {
    gap: 10,
  },
  analyzingCard: {
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: 1,
    padding: 14,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
  },
  previewImage: {
    width: 68,
    height: 68,
    borderRadius: radius.input,
    borderCurve: 'continuous',
    borderWidth: StyleSheet.hairlineWidth,
  },
  analyzingTextWrap: {
    flex: 1,
    gap: 4,
  },
  analyzingTitleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  analyzingTitle: {
    fontSize: 15,
    fontWeight: '700',
  },
  analyzingDesc: {
    fontSize: 13,
    lineHeight: 18,
  },
  resultSection: {
    gap: 10,
  },
  historySection: {
    marginTop: 4,
    gap: 10,
  },
  historyHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 2,
  },
  historyTitleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  historyTitle: {
    fontSize: 15,
    fontWeight: '800',
    letterSpacing: -0.2,
  },
  countPill: {
    paddingHorizontal: 8,
    paddingVertical: 2,
    borderRadius: radius.tag,
    borderCurve: 'continuous',
  },
  countPillText: {
    fontSize: 12,
    fontWeight: '700',
  },
  clearHistBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
    paddingVertical: 4,
    paddingHorizontal: 6,
  },
  clearHistText: {
    fontSize: 12,
    fontWeight: '600',
  },
  emptyHistoryCard: {
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: 1,
    padding: 20,
    alignItems: 'center',
    gap: 8,
  },
  emptyHistoryText: {
    fontSize: 13,
    lineHeight: 19,
    textAlign: 'center',
  },
  historyList: {
    gap: 8,
  },
  historyRow: {
    borderRadius: radius.card,
    borderCurve: 'continuous',
    borderWidth: 1,
    padding: 12,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
  },
  historyThumb: {
    width: 52,
    height: 52,
    borderRadius: radius.input,
    borderCurve: 'continuous',
  },
  historyRowBody: {
    flex: 1,
    gap: 5,
  },
  historyCrop: {
    fontSize: 15,
    fontWeight: '700',
  },
  historyMetaRow: {
    flexDirection: 'row',
    alignItems: 'center',
    flexWrap: 'wrap',
    gap: 8,
  },
  historyBadge: {
    paddingHorizontal: 8,
    paddingVertical: 2,
    borderRadius: radius.tag,
    borderCurve: 'continuous',
  },
  historyBadgeText: {
    fontSize: 11,
    fontWeight: '700',
  },
  historyDate: {
    fontSize: 12,
    fontWeight: '500',
  },
});
