export type Lang = 'mr' | 'hi' | 'en';
export type Crop = 'banana' | 'onion' | 'tomato';
export type SortMode = 'distance' | 'price';

export const LANGS: Lang[] = ['mr', 'hi', 'en'];
export const CROPS: Crop[] = ['banana', 'onion', 'tomato'];

export interface MandiRecord {
  crop: Crop;
  market: string;
  market_en: string;
  market_hi: string;
  market_mr: string;
  state: string;
  state_en: string;
  state_hi: string;
  state_mr: string;
  district?: string | null;
  variety: string;
  variety_key: string;
  variety_en: string;
  variety_hi: string;
  variety_mr: string;
  date: string;
  unit: string;
  arrival: number | null;
  min: number;
  max: number;
  modal: number;
  source: string;
  age_days: number;
  stale: boolean;
  trend_pct: number | null;
  distance_km: number | null;
  lat: number | null;
  lon: number | null;
}

export interface MandiResponse {
  crop: Crop;
  count: number;
  fetched_at?: number;
  cached?: boolean;
  stale_cache?: boolean;
  offline?: boolean;
  error?: boolean;
  notes: string[];
  records: MandiRecord[];
}

export interface WeatherDay {
  date: string;
  temp_max: number;
  temp_min: number;
  rain_prob_pct: number;
  rain_mm: number;
  wind_max_kmh: number;
  weather_code: number;
  spray_status: 'ok' | 'rain' | 'wind';
  advisory: string;
}

export interface WeatherResponse {
  location?: { lat: number; lon: number };
  timezone?: string;
  fetched_at?: number;
  cached?: boolean;
  stale_cache?: boolean;
  offline?: boolean;
  error?: boolean;
  days: WeatherDay[];
}

export type PlantHealth = 'Healthy' | 'Mild Issue' | 'Serious Issue';
export type ConfidenceLevel = 'High' | 'Medium' | 'Low';

export interface PlantScanResult {
  crop_name: string;
  plant_health: PlantHealth;
  confidence_pct?: number;
  confidence_level?: ConfidenceLevel;
  uncertainty_note?: string;
  diagnosis?: string;
  why_it_happened?: string;
  problem: string;
  water_advice: string;
  fertilizer_advice: string;
  treatment_steps: string[];
  safety_note: string;
}

export interface SavedScan {
  id: string;
  createdAt: number;
  imageUri: string;
  note: string;
  lang: Lang;
  result: PlantScanResult;
}
