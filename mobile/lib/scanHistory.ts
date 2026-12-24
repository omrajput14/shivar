import AsyncStorage from '@react-native-async-storage/async-storage';
import { SavedScan } from './types';

const STORAGE_KEY = 'km_scan_history_v1';
const MAX_HISTORY_ITEMS = 8;

export async function loadScanHistory(): Promise<SavedScan[]> {
  try {
    const raw = await AsyncStorage.getItem(STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed.slice(0, MAX_HISTORY_ITEMS) as SavedScan[];
  } catch {
    return [];
  }
}

export async function saveScanResult(entry: SavedScan): Promise<SavedScan[]> {
  const existing = await loadScanHistory();
  const deduped = existing.filter((item) => item.id !== entry.id);
  const next = [entry, ...deduped].slice(0, MAX_HISTORY_ITEMS);
  await AsyncStorage.setItem(STORAGE_KEY, JSON.stringify(next));
  return next;
}

export async function clearScanHistory(): Promise<void> {
  await AsyncStorage.removeItem(STORAGE_KEY);
}
