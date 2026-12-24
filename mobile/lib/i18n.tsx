import React, { createContext, useContext, useEffect, useState, useCallback } from 'react';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { Crop, CROPS, Lang, LANGS } from './types';

export interface Translations {
  title: string;
  subtitle: string;
  origin: string;
  tabMarkets: string;
  tabMap: string;
  tabWeather: string;
  crops: Record<Crop, string>;
  searchPh: string;
  clearSearch: string;
  sortDistance: string;
  sortPrice: string;
  allStates: string;
  bestNearby: string;
  perQtl: string;
  perKg: string;
  modal: string;
  min: string;
  max: string;
  arrival: string;
  qtl: string;
  lowVol: string;
  oldData: string;
  distance: string;
  updated: string;
  variety: string;
  source: string;
  shareWhatsApp: string;
  shareShort: string;
  listen: string;
  retry: string;
  offlineSaved: string;
  networkError: string;
  emptyTitle: string;
  emptyDesc: string;
  clearFilter: string;
  lgLow: string;
  lgMid: string;
  lgHigh: string;
  resetMap: string;
  weatherTitle: string;
  weatherLoc: string;
  rain: string;
  wind: string;
  sprayOkShort: string;
  sprayWarnShort: string;
  rangeTo: string;
  today: string;
  shareTitle: string;
  marketsCount: string;
  straightLine: string;
  approx: string;
  close: string;
  mapHint: string;
}

export const I18N: Record<Lang, Translations> = {
  mr: {
    title: 'कृषि मित्र',
    subtitle: 'वाडे, चाळीसगाव',
    origin: 'वाडे',
    tabMarkets: 'बाजार',
    tabMap: 'नकाशा',
    tabWeather: 'हवामान',
    crops: { banana: 'केळी', onion: 'कांदा', tomato: 'टोमॅटो' },
    searchPh: 'बाजार शोधा (उदा. लासलगाव, यावल)',
    clearSearch: 'शोध पुसा',
    sortDistance: 'जवळचे',
    sortPrice: 'जास्त भाव',
    allStates: 'सर्व राज्ये',
    bestNearby: 'सर्वोत्तम जवळचा बाजार',
    perQtl: '₹/क्विंटल',
    perKg: '₹/किलो',
    modal: 'सर्वसाधारण भाव',
    min: 'किमान',
    max: 'कमाल',
    arrival: 'आवक',
    qtl: 'क्विंटल',
    lowVol: 'कमी आवक',
    oldData: 'जुनी माहिती',
    distance: 'वाडे पासून अंतर',
    updated: 'अद्ययावत',
    variety: 'प्रकार',
    source: 'स्रोत',
    shareWhatsApp: 'WhatsApp वर शेअर करा',
    shareShort: 'WhatsApp',
    listen: 'ऐका',
    retry: 'पुन्हा प्रयत्न',
    offlineSaved: 'ऑफलाइन — सेव्ह केलेले भाव दाखवत आहे',
    networkError: 'सर्व्हरशी संपर्क झाला नाही. पुन्हा प्रयत्न करा.',
    emptyTitle: 'या शोधासाठी बाजार सापडला नाही',
    emptyDesc: 'निवडलेल्या पिकासाठी आज या बाजाराने माहिती नोंदवलेली नाही.',
    clearFilter: 'फिल्टर काढा व जवळचे बाजार पहा',
    lgLow: 'कमी',
    lgMid: 'मध्यम',
    lgHigh: 'जास्त',
    resetMap: 'वाडे केंद्र',
    weatherTitle: '७ दिवसांचे हवामान',
    weatherLoc: 'वाडे, चाळीसगाव (जळगाव)',
    rain: 'पाऊस',
    wind: 'वारा',
    sprayOkShort: 'योग्य',
    sprayWarnShort: 'टाळा',
    rangeTo: 'ते',
    today: 'आज',
    shareTitle: 'आजचे बाजार भाव',
    marketsCount: 'बाजार',
    straightLine: 'अंदाजे थेट अंतर',
    approx: 'अंदाजे',
    close: 'बंद करा',
    mapHint: 'झूम व हलवण्यासाठी दोन बोटे वापरा',
  },
  hi: {
    title: 'कृषि मित्र',
    subtitle: 'वाडे, चालीसगांव',
    origin: 'वाडे',
    tabMarkets: 'मंडी',
    tabMap: 'नक्शा',
    tabWeather: 'मौसम',
    crops: { banana: 'केला', onion: 'प्याज', tomato: 'टमाटर' },
    searchPh: 'मंडी खोजें (जैसे लासलगांव, यावल)',
    clearSearch: 'खोज मिटाएं',
    sortDistance: 'नज़दीकी',
    sortPrice: 'ज़्यादा भाव',
    allStates: 'सभी राज्य',
    bestNearby: 'सबसे अच्छी नज़दीकी मंडी',
    perQtl: '₹/क्विंटल',
    perKg: '₹/किलो',
    modal: 'आम भाव',
    min: 'न्यूनतम',
    max: 'अधिकतम',
    arrival: 'आवक',
    qtl: 'क्विंटल',
    lowVol: 'कम आवक',
    oldData: 'पुराना डेटा',
    distance: 'वाडे से दूरी',
    updated: 'अपडेट',
    variety: 'किस्म',
    source: 'स्रोत',
    shareWhatsApp: 'WhatsApp पर शेयर करें',
    shareShort: 'WhatsApp',
    listen: 'सुनें',
    retry: 'फिर कोशिश करें',
    offlineSaved: 'ऑफ़लाइन — सेव किए गए भाव दिखा रहे हैं',
    networkError: 'सर्वर से संपर्क नहीं हो सका। फिर कोशिश करें।',
    emptyTitle: 'इस खोज के लिए कोई मंडी नहीं मिली',
    emptyDesc: 'इस फसल के लिए आज इस मंडी से डेटा नहीं मिला है।',
    clearFilter: 'फ़िल्टर हटाएं और नज़दीकी मंडियां देखें',
    lgLow: 'कम',
    lgMid: 'मध्यम',
    lgHigh: 'ज़्यादा',
    resetMap: 'वाडे केंद्र',
    weatherTitle: '7 दिन का मौसम',
    weatherLoc: 'वाडे, चालीसगांव (जलगांव)',
    rain: 'बारिश',
    wind: 'हवा',
    sprayOkShort: 'सही',
    sprayWarnShort: 'टालें',
    rangeTo: 'से',
    today: 'आज',
    shareTitle: 'आज के मंडी भाव',
    marketsCount: 'मंडियां',
    straightLine: 'अनुमानित सीधी दूरी',
    approx: 'लगभग',
    close: 'बंद करें',
    mapHint: 'ज़ूम करने के लिए दो उंगलियां इस्तेमाल करें',
  },
  en: {
    title: 'KrishiMitra',
    subtitle: 'Wade, Chalisgaon',
    origin: 'Wade',
    tabMarkets: 'Markets',
    tabMap: 'Map',
    tabWeather: 'Weather',
    crops: { banana: 'Banana', onion: 'Onion', tomato: 'Tomato' },
    searchPh: 'Search market (e.g. Lasalgaon, Yawal)',
    clearSearch: 'Clear search',
    sortDistance: 'Nearest',
    sortPrice: 'Highest Rate',
    allStates: 'All states',
    bestNearby: 'Best nearby market',
    perQtl: '₹/qtl',
    perKg: '₹/kg',
    modal: 'Common price',
    min: 'Min',
    max: 'Max',
    arrival: 'Arrival',
    qtl: 'qtl',
    lowVol: 'Low volume',
    oldData: 'OLD',
    distance: 'Distance from Wade',
    updated: 'Updated',
    variety: 'Variety',
    source: 'Source',
    shareWhatsApp: 'Share on WhatsApp',
    shareShort: 'WhatsApp',
    listen: 'Listen',
    retry: 'Retry',
    offlineSaved: 'Offline — showing saved rates',
    networkError: 'Could not reach server. Tap retry.',
    emptyTitle: 'No market found for this search',
    emptyDesc: 'This market did not report this crop today.',
    clearFilter: 'Clear filter & show nearby markets',
    lgLow: 'Low',
    lgMid: 'Mid',
    lgHigh: 'High',
    resetMap: 'Center',
    weatherTitle: '7-Day Forecast',
    weatherLoc: 'Wade, Chalisgaon (Jalgaon)',
    rain: 'Rain',
    wind: 'Wind',
    sprayOkShort: 'OK',
    sprayWarnShort: 'Avoid',
    rangeTo: 'to',
    today: 'Today',
    shareTitle: 'Today Mandi Rates',
    marketsCount: 'markets',
    straightLine: 'Approx straight-line',
    approx: '~',
    close: 'Close',
    mapHint: 'Pinch to zoom · Drag to pan',
  },
};

export const LANG_LABELS: Record<Lang, string> = {
  mr: 'मराठी',
  hi: 'हिंदी',
  en: 'EN',
};

export const LANG_LOCALE: Record<Lang, string> = {
  mr: 'mr-IN',
  hi: 'hi-IN',
  en: 'en-IN',
};

interface AppSettingsContextValue {
  lang: Lang;
  crop: Crop;
  t: Translations;
  hydrated: boolean;
  setLang: (l: Lang) => void;
  setCrop: (c: Crop) => void;
}

const AppSettingsContext = createContext<AppSettingsContextValue>({
  lang: 'mr',
  crop: 'banana',
  t: I18N.mr,
  hydrated: false,
  setLang: () => {},
  setCrop: () => {},
});

const KEY_LANG = 'km_lang_v1';
const KEY_CROP = 'km_crop_v1';

export function AppSettingsProvider({ children }: { children: React.ReactNode }) {
  const [lang, setLangState] = useState<Lang>('mr');
  const [crop, setCropState] = useState<Crop>('banana');
  const [hydrated, setHydrated] = useState(false);

  useEffect(() => {
    Promise.all([AsyncStorage.getItem(KEY_LANG), AsyncStorage.getItem(KEY_CROP)])
      .then(([savedLang, savedCrop]) => {
        if (savedLang && LANGS.includes(savedLang as Lang)) {
          setLangState(savedLang as Lang);
        }
        if (savedCrop && CROPS.includes(savedCrop as Crop)) {
          setCropState(savedCrop as Crop);
        }
      })
      .finally(() => setHydrated(true));
  }, []);

  const setLang = useCallback((l: Lang) => {
    setLangState(l);
    AsyncStorage.setItem(KEY_LANG, l).catch(() => {});
  }, []);

  const setCrop = useCallback((c: Crop) => {
    setCropState(c);
    AsyncStorage.setItem(KEY_CROP, c).catch(() => {});
  }, []);

  return (
    <AppSettingsContext.Provider value={{ lang, crop, t: I18N[lang], hydrated, setLang, setCrop }}>
      {children}
    </AppSettingsContext.Provider>
  );
}

export function useSettings() {
  return useContext(AppSettingsContext);
}
