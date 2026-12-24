import { Linking, Platform, Share } from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import * as Speech from 'expo-speech';
import { Crop, Lang, MandiRecord, MandiResponse, WeatherResponse } from './types';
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

export function speakAloud(text: string, lang: Lang): void {
  Speech.stop();
  Speech.speak(text, {
    language: LANG_LOCALE[lang] || 'mr-IN',
    rate: 0.92,
  });
}
