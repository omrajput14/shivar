import React, { useCallback, useEffect, useRef, useState } from 'react';
import {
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
import { scanPlant, ScanApiError } from '../../lib/api';
import { LANG_LOCALE, useSettings } from '../../lib/i18n';
import { clearScanHistory, loadScanHistory, saveScanResult } from '../../lib/scanHistory';
import { PlantHealth, SavedScan } from '../../lib/types';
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

export default function ScanScreen() {
  const colors = useTheme();
  const { lang, t } = useSettings();

  const scrollRef = useRef<React.ComponentRef<typeof ScrollView>>(null);
  const noteInputRef = useRef<React.ComponentRef<typeof TextInput>>(null);

  const [note, setNote] = useState('');
  const [selectedUri, setSelectedUri] = useState<string | null>(null);
  const [selectedBase64, setSelectedBase64] = useState<string | null>(null);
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
    async (imageUri: string, noteText: string, imageBase64?: string | null) => {
      Keyboard.dismiss();
      setSelectedUri(imageUri);
      setSelectedBase64(imageBase64 ?? null);
      setErrorMessage(null);
      setErrorKind(null);
      setAnalyzing(true);
      setActiveScan(null);
      setActiveIsFromHistory(false);

      try {
        const { result, compressedUri } = await scanPlant(imageUri, noteText, lang, imageBase64);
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
        console.warn('Scan failed:', err);
        setErrorKind('api');
        if (err instanceof ScanApiError) {
          if (err.message) setErrorMessage(err.message);
          else if (err.code === 'timeout') setErrorMessage(t.scanTimeout);
          else if (err.code === 'network') setErrorMessage(t.scanNetworkError);
          else setErrorMessage(t.scanErrorDefault);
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
      quality: 0.85,
      exif: false,
      base64: true,
    });
    if (!picked.canceled && picked.assets[0]?.uri) {
      await runScan(picked.assets[0].uri, note, picked.assets[0].base64 ?? null);
    }
  };

  const handlePickGallery = async () => {
    if (analyzing) return;
    setErrorMessage(null);
    setErrorKind(null);
    try {
      const picked = await ImagePicker.launchImageLibraryAsync({
        mediaTypes: ['images'],
        allowsEditing: false,
        quality: 0.8,
        exif: false,
        base64: true,
      });
      if (!picked.canceled && picked.assets[0]?.uri) {
        await runScan(picked.assets[0].uri, note, picked.assets[0].base64 ?? null);
      }
    } catch (err) {
      console.warn('Gallery picker failed:', err);
      setErrorKind('permission');
      setErrorMessage(t.permGalleryDenied);
    }
  };

  const handleClearHistory = () => {
    Alert.alert(t.recentScans, `${t.clearHistory}?`, [
      { text: t.cancel, style: 'cancel' },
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

  const healthDot = (h: PlantHealth) =>
    h === 'Healthy' ? colors.positive : h === 'Serious Issue' ? colors.neg : colors.goldBright;

  return (
    <View style={[styles.screen, { backgroundColor: colors.bg }]}>
      <AppHeader title={t.scanTitle} />

      <ScrollView
        ref={scrollRef}
        contentContainerStyle={[styles.content, { paddingBottom: DOCK_CLEARANCE }]}
        keyboardShouldPersistTaps="handled"
        showsVerticalScrollIndicator={false}
      >
        {/* Halide-Style Matte Obsidian Camera Instrument Stage */}
        <View style={[styles.instrumentCard, { backgroundColor: colors.obsidian }]}>
          <View style={styles.viewfinder}>
            {selectedUri && analyzing ? (
              <Image source={{ uri: selectedUri }} style={styles.previewImg} />
            ) : (
              <View style={styles.reticleCenter}>
                <Ionicons name="leaf-outline" size={34} color="rgba(255,255,255,0.45)" />
                <Text style={[styles.frameHint, { fontFamily: fontFor(lang, 'medium') }]}>
                  {t.scanTip}
                </Text>
              </View>
            )}

            {/* 4 Precision Terracotta/Amber Viewfinder Corner Brackets */}
            <View style={[styles.corner, styles.cornerTL]} />
            <View style={[styles.corner, styles.cornerTR]} />
            <View style={[styles.corner, styles.cornerBL]} />
            <View style={[styles.corner, styles.cornerBR]} />
          </View>

          {/* Bottom Camera Control Deck */}
          <View style={styles.controlDeck}>
            <PressScale
              haptic
              disabled={analyzing}
              onPress={handlePickGallery}
              style={[styles.sideControl, { opacity: analyzing ? 0.5 : 1 }]}
              accessibilityLabel={t.uploadGallery}
            >
              <Ionicons name="images-outline" size={22} color="#FFFFFF" />
            </PressScale>

            <PressScale
              haptic
              disabled={analyzing}
              onPress={handleTakePhoto}
              style={[styles.shutterRing, { opacity: analyzing ? 0.55 : 1 }]}
              accessibilityLabel={t.takePhoto}
            >
              <View style={[styles.shutterInner, { backgroundColor: colors.accent }]}>
                <Ionicons name="camera" size={24} color="#FFFFFF" />
              </View>
            </PressScale>

            <PressScale
              haptic
              onPress={() => noteInputRef.current?.focus()}
              style={styles.sideControl}
              accessibilityLabel={t.scanNoteLabel}
            >
              <Ionicons name="create-outline" size={22} color={note ? '#F59E0B' : '#FFFFFF'} />
            </PressScale>
          </View>

          <View style={styles.deckLabels}>
            <Text style={[styles.deckLabel, { fontFamily: fontFor(lang, 'medium') }]}>
              {t.uploadGallery}
            </Text>
            <Text style={[styles.deckLabelCenter, { fontFamily: fontFor(lang, 'bold') }]}>
              {t.takePhoto}
            </Text>
            <Text style={[styles.deckLabel, { fontFamily: fontFor(lang, 'medium') }]}>
              {lang === 'mr' ? 'टीप' : lang === 'hi' ? 'नोट' : 'Note'}
            </Text>
          </View>
        </View>

        {/* Clean White Optional Note Field */}
        <View
          style={[
            styles.noteBox,
            { backgroundColor: colors.surface },
            cardShadow(colors.isDark),
          ]}
        >
          <Ionicons name="document-text-outline" size={16} color={colors.textMuted} />
          <TextInput
            ref={noteInputRef}
            defaultValue={note}
            onChangeText={setNote}
            maxLength={500}
            placeholder={t.scanNotePlaceholder}
            placeholderTextColor={colors.textMuted}
            returnKeyType="done"
            style={[styles.noteInput, { fontFamily: fontFor(lang, 'medium'), color: colors.text }]}
          />
        </View>

        {/* Inline Error Banner */}
        {errorMessage ? (
          <View style={[styles.errorBanner, { backgroundColor: colors.negBg }]}>
            <Ionicons name="alert-circle" size={20} color={colors.neg} />
            <View style={styles.errorTextWrap}>
              <Text style={[styles.errorText, { fontFamily: fontFor(lang, 'semibold'), color: colors.text }]}>
                {errorMessage}
              </Text>
              {errorKind === 'api' && selectedUri ? (
                <View style={styles.errorActions}>
                  <Pressable
                    hitSlop={hitSlop}
                    onPress={() => void runScan(selectedUri, note, selectedBase64)}
                    style={[styles.errChip, { backgroundColor: colors.neg }]}
                  >
                    <Text style={[styles.errChipText, { fontFamily: fontFor(lang, 'bold') }]}>
                      {t.retry}
                    </Text>
                  </Pressable>
                  <Pressable
                    hitSlop={hitSlop}
                    onPress={() => {
                      setErrorMessage(null);
                      setErrorKind(null);
                      setSelectedUri(null);
                      setSelectedBase64(null);
                    }}
                    style={[styles.errChip, { backgroundColor: colors.surface }]}
                  >
                    <Text
                      style={[
                        styles.errChipTextAlt,
                        { fontFamily: fontFor(lang, 'bold'), color: colors.text },
                      ]}
                    >
                      {t.retakePhoto}
                    </Text>
                  </Pressable>
                </View>
              ) : null}
            </View>
          </View>
        ) : null}

        {/* Analyzing Progress */}
        {analyzing ? (
          <View
            style={[
              styles.analyzingCard,
              { backgroundColor: colors.surface },
              cardShadow(colors.isDark),
            ]}
          >
            <View style={styles.analyzingTop}>
              <View style={[styles.pulseBadge, { backgroundColor: colors.accentTint }]}>
                <Ionicons name="sparkles" size={18} color={colors.accent} />
              </View>
              <View style={styles.analyzingInfo}>
                <Text
                  style={[
                    styles.analyzingTitle,
                    { fontFamily: fontFor(lang, 'bold'), color: colors.text },
                  ]}
                >
                  {t.analyzingTitle}
                </Text>
                <Text
                  style={[
                    styles.analyzingDesc,
                    { fontFamily: fontFor(lang, 'regular'), color: colors.textMuted },
                  ]}
                >
                  {t.analyzingDesc}
                </Text>
              </View>
            </View>
            <SkeletonCard height={64} />
            <SkeletonCard height={64} />
          </View>
        ) : null}

        {/* Active Editorial Diagnosis Dossier */}
        {activeScan && !analyzing ? (
          <ScanResultCard
            result={activeScan.result}
            imageUri={activeScan.imageUri}
            note={activeScan.note}
            createdAt={activeScan.createdAt}
            offlineSaved={activeIsFromHistory}
            langOverride={activeScan.lang}
          />
        ) : null}

        {/* Recent Scans Offline History */}
        {history.length > 0 ? (
          <View style={styles.historySection}>
            <View style={styles.historyHeader}>
              <Text
                style={[
                  styles.historyTitle,
                  { fontFamily: fontFor(lang, 'bold'), color: colors.text },
                ]}
              >
                {t.recentScans}
              </Text>
              <Pressable hitSlop={hitSlop} onPress={handleClearHistory}>
                <Text
                  style={[
                    styles.clearText,
                    { fontFamily: fontFor(lang, 'semibold'), color: colors.neg },
                  ]}
                >
                  {t.clearHistory}
                </Text>
              </Pressable>
            </View>
            {history.map((item) => {
              const dt = new Date(item.createdAt).toLocaleDateString(LANG_LOCALE[lang], {
                day: 'numeric',
                month: 'short',
              });
              return (
                <Pressable
                  key={item.id}
                  onPress={() => {
                    setActiveScan(item);
                    setActiveIsFromHistory(true);
                    setErrorMessage(null);
                    scrollRef.current?.scrollTo({ y: 260, animated: true });
                  }}
                  style={({ pressed }) => [
                    styles.historyRow,
                    { backgroundColor: pressed ? colors.surfaceSubtle : colors.surface },
                    cardShadow(colors.isDark),
                  ]}
                >
                  <Image source={{ uri: item.imageUri }} style={styles.historyThumb} />
                  <View style={styles.historyInfo}>
                    <Text
                      style={[
                        styles.historyCrop,
                        { fontFamily: fontFor(lang, 'bold'), color: colors.text },
                      ]}
                      numberOfLines={1}
                    >
                      {item.result.diagnosis || item.result.crop_name}
                    </Text>
                    <Text
                      style={[
                        styles.historySub,
                        tabularNums,
                        { fontFamily: numFont.medium, color: colors.textMuted },
                      ]}
                      numberOfLines={1}
                    >
                      {item.result.crop_name} · {dt}
                    </Text>
                  </View>
                  <View
                    style={[
                      styles.statusDot,
                      { backgroundColor: healthDot(item.result.plant_health) },
                    ]}
                  />
                  <Ionicons name="chevron-forward" size={16} color={colors.textMuted} />
                </Pressable>
              );
            })}
          </View>
        ) : null}
      </ScrollView>
    </View>
  );
}

const BRACKET = 22;

const styles = StyleSheet.create({
  screen: { flex: 1 },
  content: { paddingHorizontal: 18, paddingTop: 10, gap: 14 },
  instrumentCard: {
    borderRadius: radius.hero,
    borderCurve: 'continuous',
    padding: 16,
    gap: 14,
    overflow: 'hidden',
  },
  viewfinder: {
    height: 174,
    borderRadius: radius.card,
    borderCurve: 'continuous',
    backgroundColor: 'rgba(255,255,255,0.04)',
    position: 'relative',
    alignItems: 'center',
    justifyContent: 'center',
    overflow: 'hidden',
    padding: 18,
  },
  previewImg: {
    position: 'absolute',
    top: 0,
    right: 0,
    bottom: 0,
    left: 0,
    resizeMode: 'cover',
    opacity: 0.72,
  },
  reticleCenter: {
    alignItems: 'center',
    gap: 10,
    paddingHorizontal: 10,
  },
  frameHint: {
    fontSize: 12.5,
    lineHeight: 18,
    color: 'rgba(255,255,255,0.72)',
    textAlign: 'center',
  },
  corner: {
    position: 'absolute',
    width: BRACKET,
    height: BRACKET,
    borderColor: '#F59E0B',
  },
  cornerTL: {
    top: 12,
    left: 12,
    borderTopWidth: 2.5,
    borderLeftWidth: 2.5,
    borderTopLeftRadius: 8,
  },
  cornerTR: {
    top: 12,
    right: 12,
    borderTopWidth: 2.5,
    borderRightWidth: 2.5,
    borderTopRightRadius: 8,
  },
  cornerBL: {
    bottom: 12,
    left: 12,
    borderBottomWidth: 2.5,
    borderLeftWidth: 2.5,
    borderBottomLeftRadius: 8,
  },
  cornerBR: {
    bottom: 12,
    right: 12,
    borderBottomWidth: 2.5,
    borderRightWidth: 2.5,
    borderBottomRightRadius: 8,
  },
  controlDeck: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-around',
    paddingTop: 2,
  },
  sideControl: {
    width: 48,
    height: 48,
    borderRadius: 24,
    backgroundColor: 'rgba(255,255,255,0.12)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  shutterRing: {
    width: 68,
    height: 68,
    borderRadius: 34,
    borderWidth: 3,
    borderColor: '#FFFFFF',
    alignItems: 'center',
    justifyContent: 'center',
  },
  shutterInner: {
    width: 56,
    height: 56,
    borderRadius: 28,
    alignItems: 'center',
    justifyContent: 'center',
  },
  deckLabels: {
    flexDirection: 'row',
    justifyContent: 'space-around',
    marginTop: -6,
  },
  deckLabel: {
    width: 90,
    fontSize: 10.5,
    color: 'rgba(255,255,255,0.68)',
    textAlign: 'center',
  },
  deckLabelCenter: {
    width: 96,
    fontSize: 11,
    color: '#FFFFFF',
    textAlign: 'center',
  },
  noteBox: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    minHeight: 46,
    paddingHorizontal: 14,
    borderRadius: radius.input,
    borderCurve: 'continuous',
  },
  noteInput: {
    flex: 1,
    fontSize: 13.5,
    paddingVertical: 8,
  },
  errorBanner: {
    borderRadius: radius.card,
    padding: 14,
    flexDirection: 'row',
    gap: 10,
    alignItems: 'flex-start',
  },
  errorTextWrap: { flex: 1, gap: 8 },
  errorText: { fontSize: 13.5, lineHeight: 19 },
  errorActions: { flexDirection: 'row', gap: 8 },
  errChip: {
    paddingHorizontal: 14,
    paddingVertical: 7,
    borderRadius: radius.pill,
  },
  errChipText: { color: '#FFFFFF', fontSize: 12.5 },
  errChipTextAlt: { fontSize: 12.5 },
  analyzingCard: {
    borderRadius: radius.xl,
    padding: 16,
    gap: 10,
  },
  analyzingTop: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
  },
  pulseBadge: {
    width: 40,
    height: 40,
    borderRadius: radius.input,
    borderCurve: 'continuous',
    alignItems: 'center',
    justifyContent: 'center',
  },
  analyzingInfo: { flex: 1, gap: 1 },
  analyzingTitle: { fontSize: 15 },
  analyzingDesc: { fontSize: 12.5, lineHeight: 17 },
  historySection: { gap: 8, marginTop: 4 },
  historyHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 2,
  },
  historyTitle: { fontSize: 15 },
  clearText: { fontSize: 13 },
  historyRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    padding: 10,
    borderRadius: radius.card,
  },
  historyThumb: {
    width: 48,
    height: 48,
    borderRadius: radius.input,
  },
  historyInfo: { flex: 1, gap: 2 },
  historyCrop: { fontSize: 14.5 },
  historySub: { fontSize: 12 },
  statusDot: {
    width: 9,
    height: 9,
    borderRadius: 5,
  },
});
