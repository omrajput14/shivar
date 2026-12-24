import { Linking, Platform, Share } from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import * as Speech from 'expo-speech';
import { manipulateAsync, SaveFormat } from 'expo-image-manipulator';
import {
  Crop,
  Lang,
  MandiRecord,
  MandiResponse,
  PlantHealth,
  PlantScanResult,
  WeatherResponse,
} from './types';
import { LANG_LOCALE } from './i18n';

/**
 * Default backend URL:
 * - Set EXPO_PUBLIC_API_URL in mobile/.env for a deployed server or Wi-Fi LAN IP.
 * - Android emulator reaches host localhost via 10.0.2.2.
 */
export const API_BASE =
  process.env.EXPO_PUBLIC_API_URL ||
  (Platform.OS === 'android' ? 'http://10.0.2.2:8080' : 'http://127.0.0.1:8080');

async function fetchWithTimeout(url: string, timeoutMs = 10000): Promise<Response> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    return await fetch(url, { signal: controller.signal });
  } finally {
    clearTimeout(timer);
  }
}

export async function fetchMandi(crop: Crop): Promise<MandiResponse> {
  const cacheKey = `km_mandi_cache_${crop}`;
  try {
    const res = await fetchWithTimeout(`${API_BASE}/mandi?crop=${encodeURIComponent(crop)}&sort=price`);
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const data = (await res.json()) as MandiResponse;
    AsyncStorage.setItem(cacheKey, JSON.stringify(data)).catch(() => {});
    return { ...data, offline: false, error: false };
  } catch {
    const raw = await AsyncStorage.getItem(cacheKey);
    if (raw) {
      const cached = JSON.parse(raw) as MandiResponse;
      return { ...cached, offline: true, error: false };
    }
    throw new Error('offline_no_cache');
  }
}

export async function fetchWeather(lang: Lang): Promise<WeatherResponse> {
  const cacheKey = `km_weather_cache_${lang}`;
  try {
    const res = await fetchWithTimeout(`${API_BASE}/weather?lang=${encodeURIComponent(lang)}`);
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const data = (await res.json()) as WeatherResponse;
    AsyncStorage.setItem(cacheKey, JSON.stringify(data)).catch(() => {});
    return { ...data, offline: false, error: false };
  } catch {
    const raw = await AsyncStorage.getItem(cacheKey);
    if (raw) {
      const cached = JSON.parse(raw) as WeatherResponse;
      return { ...cached, offline: true, error: false };
    }
    throw new Error('offline_no_cache');
  }
}

export function formatInr(value: number): string {
  return '₹' + Math.round(Number(value) || 0).toLocaleString('en-IN');
}

/** Normalize across English/Hindi/Marathi spellings (e.g. लासलगांव == लासलगाव) */
export function normalizeQuery(s: string | null | undefined): string {
  return String(s ?? '')
    .toLowerCase()
    .replace(/[ंँ़\s\-]/g, '');
}

export function localizedMarket(r: MandiRecord, lang: Lang): string {
  return r[`market_${lang}`] || r.market_en || r.market;
}

export function localizedState(r: MandiRecord, lang: Lang): string {
  return r[`state_${lang}`] || r.state_en || r.state;
}

export function localizedVariety(r: MandiRecord, lang: Lang): string {
  return r[`variety_${lang}`] || r.variety_key || r.variety;
}

export async function shareToWhatsApp(message: string): Promise<void> {
  const waUrl = `https://wa.me/?text=${encodeURIComponent(message)}`;
  try {
    const supported = await Linking.canOpenURL(waUrl);
    if (supported) {
      await Linking.openURL(waUrl);
      return;
    }
  } catch {
    // Fallback to native Android share sheet
  }
  await Share.share({ message });
}

export function speakAloud(
  text: string,
  lang: Lang,
  callbacks?: { onDone?: () => void; onStopped?: () => void; onError?: () => void }
): void {
  Speech.stop();
  Speech.speak(text, {
    language: LANG_LOCALE[lang] || 'mr-IN',
    rate: 0.92,
    onDone: callbacks?.onDone,
    onStopped: callbacks?.onStopped,
    onError: callbacks?.onError,
  });
}

export class ScanApiError extends Error {
  status: number;
  code: string;

  constructor(message: string, status = 0, code = 'scan_error') {
    super(message);
    this.name = 'ScanApiError';
    this.status = status;
    this.code = code;
  }
}

const VALID_HEALTH: PlantHealth[] = ['Healthy', 'Mild Issue', 'Serious Issue'];

export async function compressPlantImage(
  uri: string,
  fallbackBase64?: string | null
): Promise<{ uri: string; base64: string | null }> {
  try {
    const result = await manipulateAsync(
      uri,
      [{ resize: { width: 960 } }],
      { compress: 0.72, format: SaveFormat.JPEG, base64: true }
    );
    return { uri: result.uri, base64: result.base64 ?? fallbackBase64 ?? null };
  } catch (err) {
    console.warn('compressPlantImage fallback:', err);
    // Fallback to original URI/base64 if client-side resize fails (backend also resizes <= 1024px)
    return { uri, base64: fallbackBase64 ?? null };
  }
}

export async function scanPlant(
  imageUri: string,
  note: string,
  lang: Lang,
  fallbackBase64?: string | null
): Promise<{ result: PlantScanResult; compressedUri: string }> {
  const { uri: compressedUri, base64 } = await compressPlantImage(imageUri, fallbackBase64);
  const trimmedNote = note.trim().slice(0, 500);

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 45000);
  let res: Response;
  try {
    if (base64 && base64.length > 0) {
      res = await fetch(`${API_BASE}/api/scan`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          image_base64: base64,
          note: trimmedNote,
          lang,
        }),
        signal: controller.signal,
      });
    } else {
      const formData = new FormData();
      formData.append('image', {
        uri: compressedUri,
        name: 'plant.jpg',
        type: 'image/jpeg',
      } as unknown as Blob);
      if (trimmedNote) {
        formData.append('note', trimmedNote);
      }
      formData.append('lang', lang);
      res = await fetch(`${API_BASE}/api/scan`, {
        method: 'POST',
        body: formData,
        signal: controller.signal,
      });
    }
  } catch (err: unknown) {
    console.warn('scanPlant fetch error:', err);
    if (err instanceof Error && err.name === 'AbortError') {
      throw new ScanApiError('', 0, 'timeout');
    }
    throw new ScanApiError('', 0, 'network');
  } finally {
    clearTimeout(timer);
  }

  let payload: Record<string, unknown> | null = null;
  try {
    payload = (await res.json()) as Record<string, unknown>;
  } catch {
    payload = null;
  }

  if (!res.ok) {
    const serverMsg = typeof payload?.message === 'string' ? payload.message : '';
    const serverCode = typeof payload?.error === 'string' ? payload.error : `http_${res.status}`;
    throw new ScanApiError(serverMsg, res.status, serverCode);
  }

  const rawHealth = payload?.plant_health;
  const plantHealth: PlantHealth =
    typeof rawHealth === 'string' && VALID_HEALTH.includes(rawHealth as PlantHealth)
      ? (rawHealth as PlantHealth)
      : 'Mild Issue';

  const rawConf = payload?.confidence_pct;
  const confidencePct =
    typeof rawConf === 'number' && Number.isFinite(rawConf)
      ? Math.max(0, Math.min(100, Math.round(rawConf)))
      : undefined;
  const rawConfLevel = payload?.confidence_level;
  const confidenceLevel =
    rawConfLevel === 'High' || rawConfLevel === 'Medium' || rawConfLevel === 'Low'
      ? rawConfLevel
      : confidencePct != null
      ? confidencePct >= 80
        ? 'High'
        : confidencePct >= 55
        ? 'Medium'
        : 'Low'
      : undefined;

  const result: PlantScanResult = {
    crop_name: typeof payload?.crop_name === 'string' ? payload.crop_name : '',
    plant_health: plantHealth,
    confidence_pct: confidencePct,
    confidence_level: confidenceLevel,
    uncertainty_note:
      typeof payload?.uncertainty_note === 'string' ? payload.uncertainty_note.trim() : '',
    diagnosis: typeof payload?.diagnosis === 'string' ? payload.diagnosis.trim() : '',
    why_it_happened:
      typeof payload?.why_it_happened === 'string' ? payload.why_it_happened.trim() : '',
    problem: typeof payload?.problem === 'string' ? payload.problem : '',
    water_advice: typeof payload?.water_advice === 'string' ? payload.water_advice : '',
    fertilizer_advice:
      typeof payload?.fertilizer_advice === 'string' ? payload.fertilizer_advice : '',
    treatment_steps: Array.isArray(payload?.treatment_steps)
      ? payload.treatment_steps.filter((s): s is string => typeof s === 'string' && s.trim().length > 0)
      : [],
    safety_note: typeof payload?.safety_note === 'string' ? payload.safety_note : '',
  };

  return { result, compressedUri };
}
