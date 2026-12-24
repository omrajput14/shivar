import React, { createContext, useContext, useEffect, useState, useCallback } from 'react';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { Crop, CROPS, Lang, LANGS, PlantHealth } from './types';

export interface Translations {
  title: string;
  subtitle: string;
  origin: string;
  tabHome: string;
  tabMarkets: string;
  tabPlanner: string;
  tabWeather: string;
  tabScan: string;
  greetingMorning: string;
  greetingAfternoon: string;
  greetingEvening: string;
  homeMandiSection: string;
  seeAll: string;
  homeScanTitle: string;
  homeScanSub: string;
  homePlannerSection: string;
  homeStartPlotSub: string;
  weatherClear: string;
  weatherCloudy: string;
  weatherRain: string;
  weatherHot: string;
  minMaxLabel: string;
  protocolSubtitle: string;
  sprayOkLong: string;
  sprayAvoidLong: string;
  scanTitle: string;
  scanTip: string;
  scanNoteLabel: string;
  scanNotePlaceholder: string;
  takePhoto: string;
  uploadGallery: string;
  retakePhoto: string;
  analyzingTitle: string;
  analyzingDesc: string;
  healthLabels: Record<PlantHealth, string>;
  readAloud: string;
  stopReading: string;
  diagnosisTitle: string;
  whyHappenedTitle: string;
  problemTitle: string;
  waterTitle: string;
  fertilizerTitle: string;
  treatmentTitle: string;
  safetyTitle: string;
  recentScans: string;
  clearHistory: string;
  offlineBadge: string;
  noHistory: string;
  permCameraDenied: string;
  permGalleryDenied: string;
  scanErrorDefault: string;
  scanTimeout: string;
  scanNetworkError: string;
  scanSavedNote: string;
  scanSpeechLabels: {
    crop: string;
    status: string;
    diagnosis: string;
    why: string;
    problem: string;
    water: string;
    fertilizer: string;
    steps: string;
    safety: string;
  };
  crops: Record<Crop, string>;
  searchPh: string;
  clearSearch: string;
  sortDistance: string;
  sortPrice: string;
  allStates: string;
  allStatesShort: string;
  regionStates: Record<string, string>;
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
  openInMaps: string;
  plannerTitle: string;
  plannerEmptyTitle: string;
  plannerEmptyDesc: string;
  addPlot: string;
  plotNamePh: string;
  sowingDate: string;
  daysAgo: string;
  daysOld: string;
  todayTask: string;
  upcomingTasks: string;
  markDone: string;
  done: string;
  deletePlot: string;
  spraySkipRain: string;
  plannerCrops: Record<string, string>;
  plannerQuickTitle: string;
  plannerPlotsCount: string;
  acresUnit: string;
  plotAreaLabel: string;
  totalSpent: string;
  estRevenue: string;
  estHarvest: string;
  nextSafeSpray: string;
  rainSaveWater: string;
  tabStages: string;
  tabDiary: string;
  tabTasks: string;
  addLogEntry: string;
  addCustomTask: string;
  logKinds: Record<'water' | 'fertilizer' | 'spray' | 'labor' | 'other', string>;
  logNotePh: string;
  logCostPh: string;
  taskTitlePh: string;
  dueInLabel: string;
  sprayTaskToggle: string;
  doseForPlot: string;
  waterGuideLabel: string;
  noLogsYet: string;
  noTasksYet: string;
  addScanToPlanner: string;
  addedToPlanner: string;
  basedOnMandi: string;
  kskDoseHint: string;
  tomorrow: string;
  pendingTasksShort: string;
  confidenceLabels: Record<'High' | 'Medium' | 'Low', string>;
  confidenceTitle: string;
  fieldCheckTitle: string;
  estNetProfit: string;
  realizedRevenue: string;
  breakEvenRate: string;
  logSaleBtn: string;
  saleQtlPh: string;
  saleRatePh: string;
  saleMarketPh: string;
  soldLabel: string;
  reminderScheduled: string;
  sharePlotSummary: string;
  cancel: string;
  sprayLabel: string;
  sprayRiskBadge: string;
  scanStep1: string;
  scanStep2: string;
  scanStep3: string;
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
    tabHome: 'मुख्य',
    tabMarkets: 'बाजार',
    tabPlanner: 'नियोजन',
    tabWeather: 'हवामान',
    tabScan: 'स्कॅन',
    greetingMorning: 'शुभ सकाळ, शेतकरी',
    greetingAfternoon: 'नमस्कार, शेतकरी',
    greetingEvening: 'शुभ संध्या, शेतकरी',
    homeMandiSection: 'आजचे बाजार भाव',
    seeAll: 'सर्व पहा',
    homeScanTitle: 'पीक रोग तपासणी',
    homeScanSub: 'फोटो काढा — ४ सेकंदात नेमका रोग, कारण आणि उपाय',
    homePlannerSection: 'तुमचे पीक नियोजन',
    homeStartPlotSub: 'केळी, कांदा किंवा टोमॅटो प्लॉट जोडा',
    weatherClear: 'स्वच्छ आकाश',
    weatherCloudy: 'ढगाळ हवामान',
    weatherRain: 'पावसाची शक्यता',
    weatherHot: 'उष्ण हवामान',
    minMaxLabel: 'किमान – कमाल',
    protocolSubtitle: 'पायरी-पायरीने कृती आराखडा',
    sprayOkLong: 'आज फवारणीसाठी योग्य हवामान',
    sprayAvoidLong: 'आज फवारणी टाळा — पाऊस / वारा',
    scanTitle: 'संपूर्ण पीक स्कॅनर',
    scanTip: 'चांगल्या सल्ल्यासाठी दिवसाच्या उजेडात पूर्ण झाडाचा फोटो काढा — पाने, खोड आणि जवळची माती स्पष्ट दिसावी.',
    scanNoteLabel: 'अतिरिक्त माहिती (ऐच्छिक)',
    scanNotePlaceholder: 'उदा. ३ दिवसांपूर्वी पाणी दिले',
    takePhoto: 'फोटो काढा',
    uploadGallery: 'गॅलरीतून निवडा',
    retakePhoto: 'नवीन फोटो',
    analyzingTitle: 'झाडाची तपासणी सुरू आहे...',
    analyzingDesc: 'पाने, खोड आणि माती पाहून सोपा सल्ला तयार करत आहे.',
    healthLabels: {
      Healthy: 'निरोगी',
      'Mild Issue': 'सौम्य समस्या',
      'Serious Issue': 'गंभीर समस्या',
    },
    readAloud: 'मोठ्याने ऐका',
    stopReading: 'थांबवा',
    diagnosisTitle: 'नेमका रोग / निदान',
    whyHappenedTitle: 'हे का झाले? (कारण)',
    problemTitle: 'पिकावर होणारा परिणाम',
    waterTitle: 'पाण्याचा सल्ला',
    fertilizerTitle: 'खत आणि पोषण सल्ला',
    treatmentTitle: 'उपाय आणि नियंत्रण',
    safetyTitle: 'सुरक्षितता सूचना',
    recentScans: 'मागील स्कॅन',
    clearHistory: 'सर्व पुसा',
    offlineBadge: 'ऑफलाइन सेव्ह',
    noHistory: 'अजून कोणताही स्कॅन सेव्ह नाही. वरून झाडाचा फोटो काढा किंवा निवडा.',
    permCameraDenied: 'फोटो काढण्यासाठी कॅमेरा परवानगी आवश्यक आहे. कृपया सेटिंग्जमध्ये कॅमेरा चालू करा.',
    permGalleryDenied: 'फोटो निवडण्यासाठी गॅलरी परवानगी आवश्यक आहे. कृपया सेटिंग्जमध्ये परवानगी द्या.',
    scanErrorDefault: 'फोटो तपासता आला नाही. कृपया पुन्हा प्रयत्न करा.',
    scanTimeout: 'तपासणीस जास्त वेळ लागला. कृपया पुन्हा प्रयत्न करा.',
    scanNetworkError: 'सर्व्हरशी संपर्क झाला नाही. इंटरनेट तपासा आणि पुन्हा प्रयत्न करा.',
    scanSavedNote: 'तुमची टीप',
    scanSpeechLabels: {
      crop: 'पीक',
      status: 'स्थिती',
      diagnosis: 'निदान',
      why: 'कारण',
      problem: 'समस्या',
      water: 'पाण्याचा सल्ला',
      fertilizer: 'खत सल्ला',
      steps: 'उपाय',
      safety: 'सुरक्षितता सूचना',
    },
    crops: { banana: 'केळी', onion: 'कांदा', tomato: 'टोमॅटो' },
    searchPh: 'बाजार शोधा (उदा. लासलगाव, यावल)',
    clearSearch: 'शोध पुसा',
    sortDistance: 'जवळचे',
    sortPrice: 'जास्त भाव',
    allStates: 'सर्व राज्ये',
    allStatesShort: 'सर्व',
    regionStates: {
      Maharashtra: 'महाराष्ट्र',
      'Madhya Pradesh': 'मध्य प्रदेश',
      Gujarat: 'गुजरात',
    },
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
    openInMaps: 'नकाशात पहा',
    plannerTitle: 'पीक व शेती नियोजन',
    plannerEmptyTitle: 'तुमचा पहिला प्लॉट जोडा',
    plannerEmptyDesc: 'पीक आणि पेरणीची तारीख निवडा — सिंचन, खत आणि फवारणीचे वेळापत्रक आपोआप तयार होईल.',
    addPlot: 'प्लॉट जोडा',
    plotNamePh: 'प्लॉटचे नाव (उदा. विहिरीजवळचे शेत)',
    sowingDate: 'पेरणी / लागवड',
    daysAgo: 'दिवसांपूर्वी',
    daysOld: 'दिवसांचे पीक',
    todayTask: 'सध्याचे काम',
    upcomingTasks: 'पुढील कामे',
    markDone: 'पूर्ण झाले',
    done: 'पूर्ण',
    deletePlot: 'काढा',
    spraySkipRain: 'आज फवारणी टाळा — पाऊस/वाऱ्याची शक्यता आहे',
    plannerCrops: { banana: 'केळी', onion: 'कांदा', tomato: 'टोमॅटो', cotton: 'कापूस', maize: 'मका' },
    plannerQuickTitle: 'एका टॅपमध्ये प्लॉट सुरू करा',
    plannerPlotsCount: 'प्लॉट',
    acresUnit: 'एकर',
    plotAreaLabel: 'क्षेत्रफळ',
    totalSpent: 'एकूण खर्च',
    estRevenue: 'अंदाजे उत्पन्न',
    estHarvest: 'अंदाजे काढणी',
    nextSafeSpray: 'पुढील सुरक्षित फवारणी',
    rainSaveWater: 'पावसाची शक्यता — सिंचन थांबवा',
    tabStages: 'टप्पे',
    tabDiary: 'नोंदवही',
    tabTasks: 'कामे',
    addLogEntry: 'नोंद जोडा',
    addCustomTask: 'काम जोडा',
    logKinds: { water: 'पाणी', fertilizer: 'खत', spray: 'फवारणी', labor: 'मजुरी', other: 'इतर' },
    logNotePh: 'उदा. १ गोणी युरिया दिले',
    logCostPh: 'खर्च (₹ ऐच्छिक)',
    taskTitlePh: 'उदा. पालाश खताचा हप्ता',
    dueInLabel: 'कधी करायचे?',
    sprayTaskToggle: 'ही फवारणी आहे (हवामान सूचना)',
    doseForPlot: 'तुमच्या क्षेत्रासाठी अंदाजे प्रमाण',
    waterGuideLabel: 'पाण्याचे नियोजन',
    noLogsYet: 'अजून कोणतीही नोंद नाही. खर्च व फवारणी येथे सेव्ह करा.',
    noTasksYet: 'अजून कोणतेही काम जोडलेले नाही.',
    addScanToPlanner: 'नियोजनात फवारणी रिमाइंडर जोडा (१० दिवसांनी)',
    addedToPlanner: 'नियोजनात जोडले',
    basedOnMandi: 'जवळच्या बाजार भावानुसार',
    kskDoseHint: 'अचूक मात्रेसाठी कृषी सेवा केंद्रात तपासा',
    tomorrow: 'उद्या',
    pendingTasksShort: 'प्रलंबित कामे',
    confidenceLabels: { High: 'उच्च खात्री', Medium: 'मध्यम खात्री', Low: 'कमी खात्री' },
    confidenceTitle: 'निदान खात्री',
    fieldCheckTitle: 'शेतातील खात्री व सूचना',
    estNetProfit: 'अंदाजे नफा',
    realizedRevenue: 'प्रत्यक्ष विक्री',
    breakEvenRate: 'ना नफा ना तोटा भाव',
    logSaleBtn: 'विक्री नोंद',
    saleQtlPh: 'विकलेला माल (क्विंटल)',
    saleRatePh: 'मिळालेला भाव (₹/क्विंटल)',
    saleMarketPh: 'बाजार समिती (उदा. यावल)',
    soldLabel: 'विक्री',
    reminderScheduled: 'रिमाइंडर सेट',
    sharePlotSummary: 'शेतीचा हिशोब शेअर करा',
    cancel: 'रद्द करा',
    sprayLabel: 'फवारणी',
    sprayRiskBadge: 'जोखीम',
    scanStep1: 'पूर्ण झाडाचा फोटो',
    scanStep2: 'AI तपासणी',
    scanStep3: 'पाणी, खत व उपाय',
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
    tabHome: 'होम',
    tabMarkets: 'मंडी',
    tabPlanner: 'योजना',
    tabWeather: 'मौसम',
    tabScan: 'स्कैन',
    greetingMorning: 'सुप्रभात, किसान',
    greetingAfternoon: 'नमस्ते, किसान',
    greetingEvening: 'शुभ संध्या, किसान',
    homeMandiSection: 'आज के मंडी भाव',
    seeAll: 'सभी देखें',
    homeScanTitle: 'फसल रोग जांच',
    homeScanSub: 'फोटो लें — 4 सेकंड में असली रोग, कारण और इलाज',
    homePlannerSection: 'आपकी खेती योजना',
    homeStartPlotSub: 'केला, प्याज या टमाटर प्लॉट जोड़ें',
    weatherClear: 'साफ आसमान',
    weatherCloudy: 'बादल छाए रहेंगे',
    weatherRain: 'बारिश की संभावना',
    weatherHot: 'तेज धूप व गर्मी',
    minMaxLabel: 'न्यूनतम – अधिकतम',
    protocolSubtitle: 'कदम-दर-कदम कार्रवाई',
    sprayOkLong: 'आज छिड़काव के लिए सही मौसम',
    sprayAvoidLong: 'आज छिड़काव टालें — बारिश / हवा',
    scanTitle: 'पूरे पौधे का स्कैनर',
    scanTip: 'सही सलाह के लिए दिन की रोशनी में पूरे पौधे की फोटो लें — पत्ते, तना और पास की मिट्टी साफ दिखनी चाहिए।',
    scanNoteLabel: 'अतिरिक्त जानकारी (वैकल्पिक)',
    scanNotePlaceholder: 'जैसे 3 दिन पहले पानी दिया',
    takePhoto: 'फोटो लें',
    uploadGallery: 'गैलरी से चुनें',
    retakePhoto: 'नई फोटो',
    analyzingTitle: 'पौधे की जांच हो रही है...',
    analyzingDesc: 'पत्ते, तना और मिट्टी देखकर आसान सलाह तैयार की जा रही है।',
    healthLabels: {
      Healthy: 'स्वस्थ',
      'Mild Issue': 'हल्की समस्या',
      'Serious Issue': 'गंभीर समस्या',
    },
    readAloud: 'सुनें',
    stopReading: 'रोकें',
    diagnosisTitle: 'असली रोग / निदान',
    whyHappenedTitle: 'यह क्यों हुआ? (कारण)',
    problemTitle: 'फसल पर असर',
    waterTitle: 'पानी की सलाह',
    fertilizerTitle: 'खाद और पोषण सलाह',
    treatmentTitle: 'इलाज और रोकथाम',
    safetyTitle: 'सुरक्षा सूचना',
    recentScans: 'पिछले स्कैन',
    clearHistory: 'सब हटाएं',
    offlineBadge: 'ऑफ़लाइन सेव',
    noHistory: 'अभी कोई स्कैन सेव नहीं है। ऊपर से पौधे की फोटो लें या चुनें।',
    permCameraDenied: 'फोटो लेने के लिए कैमरा अनुमति जरूरी है। कृपया सेटिंग्स में कैमरा चालू करें।',
    permGalleryDenied: 'फोटो चुनने के लिए गैलरी अनुमति जरूरी है। कृपया सेटिंग्स में अनुमति दें।',
    scanErrorDefault: 'फोटो की जांच नहीं हो सकी। कृपया फिर कोशिश करें।',
    scanTimeout: 'जांच में ज़्यादा समय लगा। कृपया फिर कोशिश करें।',
    scanNetworkError: 'सर्वर से संपर्क नहीं हो सका। इंटरनेट जांचें और फिर कोशिश करें।',
    scanSavedNote: 'आपका नोट',
    scanSpeechLabels: {
      crop: 'फसल',
      status: 'स्थिति',
      diagnosis: 'निदान',
      why: 'कारण',
      problem: 'समस्या',
      water: 'पानी की सलाह',
      fertilizer: 'खाद सलाह',
      steps: 'उपाय',
      safety: 'सुरक्षा सूचना',
    },
    crops: { banana: 'केला', onion: 'प्याज', tomato: 'टमाटर' },
    searchPh: 'मंडी खोजें (जैसे लासलगांव, यावल)',
    clearSearch: 'खोज मिटाएं',
    sortDistance: 'नज़दीकी',
    sortPrice: 'ज़्यादा भाव',
    allStates: 'सभी राज्य',
    allStatesShort: 'सभी',
    regionStates: {
      Maharashtra: 'महाराष्ट्र',
      'Madhya Pradesh': 'मध्य प्रदेश',
      Gujarat: 'गुजरात',
    },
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
    openInMaps: 'मैप में खोलें',
    plannerTitle: 'फसल और खेती योजना',
    plannerEmptyTitle: 'अपना पहला खेत जोड़ें',
    plannerEmptyDesc: 'फसल और बुवाई की तारीख चुनें — सिंचाई, खाद और छिड़काव का समय अपने आप बनेगा।',
    addPlot: 'खेत जोड़ें',
    plotNamePh: 'खेत का नाम (जैसे कुएं वाला खेत)',
    sowingDate: 'बुवाई / रोपाई',
    daysAgo: 'दिन पहले',
    daysOld: 'दिन की फसल',
    todayTask: 'अभी का काम',
    upcomingTasks: 'आगे के काम',
    markDone: 'पूरा हुआ',
    done: 'पूरा',
    deletePlot: 'हटाएं',
    spraySkipRain: 'आज छिड़काव टालें — बारिश/तेज़ हवा की संभावना है',
    plannerCrops: { banana: 'केला', onion: 'प्याज', tomato: 'टमाटर', cotton: 'कपास', maize: 'मक्का' },
    plannerQuickTitle: 'एक टैप में खेत शुरू करें',
    plannerPlotsCount: 'खेत',
    acresUnit: 'एकड़',
    plotAreaLabel: 'क्षेत्रफल',
    totalSpent: 'कुल खर्च',
    estRevenue: 'अनुमानित आय',
    estHarvest: 'अनुमानित कटाई',
    nextSafeSpray: 'अगला सुरक्षित छिड़काव',
    rainSaveWater: 'बारिश की संभावना — सिंचाई रोकें',
    tabStages: 'चरण',
    tabDiary: 'डायरी',
    tabTasks: 'काम',
    addLogEntry: 'एंट्री जोड़ें',
    addCustomTask: 'काम जोड़ें',
    logKinds: { water: 'पानी', fertilizer: 'खाद', spray: 'छिड़काव', labor: 'मजदूरी', other: 'अन्य' },
    logNotePh: 'जैसे 1 बोरी यूरिया दिया',
    logCostPh: 'खर्च (₹ वैकल्पिक)',
    taskTitlePh: 'जैसे पोटाश की खुराक',
    dueInLabel: 'कब करना है?',
    sprayTaskToggle: 'यह छिड़काव कार्य है (मौसम अलर्ट)',
    doseForPlot: 'आपके खेत के लिए अनुमानित मात्रा',
    waterGuideLabel: 'सिंचाई नियम',
    noLogsYet: 'अभी कोई एंट्री नहीं है। खर्च व छिड़काव यहां लिखें।',
    noTasksYet: 'अभी कोई अतिरिक्त काम नहीं जोड़ा गया।',
    addScanToPlanner: 'योजना में छिड़काव रिमाइंडर जोड़ें (10 दिन बाद)',
    addedToPlanner: 'योजना में जुड़ गया',
    basedOnMandi: 'नज़दीकी मंडी भाव अनुसार',
    kskDoseHint: 'सही मात्रा के लिए कृषि सेवा केंद्र से पूछें',
    tomorrow: 'कल',
    pendingTasksShort: 'बाकी काम',
    confidenceLabels: { High: 'उच्च भरोसा', Medium: 'मध्यम भरोसा', Low: 'कम भरोसा' },
    confidenceTitle: 'निदान भरोसा',
    fieldCheckTitle: 'खेत में जांच व सूचना',
    estNetProfit: 'अनुमानित लाभ',
    realizedRevenue: 'वास्तविक बिक्री',
    breakEvenRate: 'ब्रेक-ईवन भाव',
    logSaleBtn: 'बिक्री एंट्री',
    saleQtlPh: 'बेचा गया माल (क्विंटल)',
    saleRatePh: 'मिला भाव (₹/क्विंटल)',
    saleMarketPh: 'मंडी का नाम (जैसे यावल)',
    soldLabel: 'बिक्री',
    reminderScheduled: 'रिमाइंडर सेट',
    sharePlotSummary: 'खेत का हिसाब शेयर करें',
    cancel: 'रद्द करें',
    sprayLabel: 'छिड़काव',
    sprayRiskBadge: 'जोखिम',
    scanStep1: 'पूरे पौधे की फोटो',
    scanStep2: 'AI जांच',
    scanStep3: 'पानी, खाद व उपाय',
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
    tabHome: 'Home',
    tabMarkets: 'Markets',
    tabPlanner: 'Planner',
    tabWeather: 'Weather',
    tabScan: 'Scan',
    greetingMorning: 'Good Morning',
    greetingAfternoon: 'Good Afternoon',
    greetingEvening: 'Good Evening',
    homeMandiSection: 'Live Mandi Pulse',
    seeAll: 'See all',
    homeScanTitle: 'Instant Plant Scan',
    homeScanSub: 'Snap a leaf — disease, cause & spray in 4s',
    homePlannerSection: 'Your Farm Schedule',
    homeStartPlotSub: 'Track watering, fertilizer & spray stages',
    weatherClear: 'Clear sky',
    weatherCloudy: 'Partly cloudy',
    weatherRain: 'Rain expected',
    weatherHot: 'Hot & dry',
    minMaxLabel: 'Day Range',
    protocolSubtitle: 'Step-by-step action protocol',
    sprayOkLong: 'Safe window for spraying today',
    sprayAvoidLong: 'Hold spraying today — rain or wind',
    scanTitle: 'Whole-Plant Scanner',
    scanTip: 'Take a clear daylight photo of the whole plant — include leaves, stem, and nearby soil.',
    scanNoteLabel: 'Farmer note (optional)',
    scanNotePlaceholder: 'e.g. watered 3 days ago',
    takePhoto: 'Take Photo',
    uploadGallery: 'Upload from Gallery',
    retakePhoto: 'New Photo',
    analyzingTitle: 'Analyzing your plant...',
    analyzingDesc: 'Checking leaves, stem, and soil to prepare simple advice.',
    healthLabels: {
      Healthy: 'Healthy',
      'Mild Issue': 'Mild Issue',
      'Serious Issue': 'Serious Issue',
    },
    readAloud: 'Read Aloud',
    stopReading: 'Stop',
    diagnosisTitle: 'Diagnosis',
    whyHappenedTitle: 'Why This Happened',
    problemTitle: 'Impact on Crop',
    waterTitle: 'Water Advice',
    fertilizerTitle: 'Fertilizer / Input Advice',
    treatmentTitle: 'How to Tackle It',
    safetyTitle: 'Safety Note',
    recentScans: 'Recent Scans',
    clearHistory: 'Clear',
    offlineBadge: 'Saved offline',
    noHistory: 'No saved scans yet. Take or upload a plant photo above.',
    permCameraDenied: 'Camera permission is needed to take a photo. Please enable it in Settings.',
    permGalleryDenied: 'Gallery permission is needed to choose a photo. Please enable it in Settings.',
    scanErrorDefault: 'Could not analyze this photo. Please try again.',
    scanTimeout: 'The scan took too long. Please try again.',
    scanNetworkError: 'Could not reach the server. Check your connection and retry.',
    scanSavedNote: 'Your note',
    scanSpeechLabels: {
      crop: 'Crop',
      status: 'Health',
      diagnosis: 'Diagnosis',
      why: 'Cause',
      problem: 'Problem',
      water: 'Water advice',
      fertilizer: 'Fertilizer advice',
      steps: 'Steps',
      safety: 'Safety note',
    },
    crops: { banana: 'Banana', onion: 'Onion', tomato: 'Tomato' },
    searchPh: 'Search market (e.g. Lasalgaon, Yawal)',
    clearSearch: 'Clear search',
    sortDistance: 'Nearest',
    sortPrice: 'Highest Rate',
    allStates: 'All states',
    allStatesShort: 'All',
    regionStates: {
      Maharashtra: 'Maharashtra',
      'Madhya Pradesh': 'Madhya Pradesh',
      Gujarat: 'Gujarat',
    },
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
    openInMaps: 'Open in Maps',
    plannerTitle: 'Farm & Crop Planner',
    plannerEmptyTitle: 'Add your first plot',
    plannerEmptyDesc: 'Pick a crop and planting date to get watering, fertilizer, and spray reminders.',
    addPlot: 'Add Plot',
    plotNamePh: 'Plot name (e.g. Well field)',
    sowingDate: 'Planted',
    daysAgo: 'days ago',
    daysOld: 'days old',
    todayTask: 'Current stage',
    upcomingTasks: 'Next stages',
    markDone: 'Mark done',
    done: 'Done',
    deletePlot: 'Remove',
    spraySkipRain: 'Skip spraying today — rain or wind forecast',
    plannerCrops: { banana: 'Banana', onion: 'Onion', tomato: 'Tomato', cotton: 'Cotton', maize: 'Maize' },
    plannerQuickTitle: 'Quick-start a plot in one tap',
    plannerPlotsCount: 'plots',
    acresUnit: 'acre',
    plotAreaLabel: 'Plot size',
    totalSpent: 'Total spent',
    estRevenue: 'Est. value',
    estHarvest: 'Harvest',
    nextSafeSpray: 'Next safe spray',
    rainSaveWater: 'Rain expected — pause watering',
    tabStages: 'Stages',
    tabDiary: 'Diary',
    tabTasks: 'Tasks',
    addLogEntry: 'Log entry',
    addCustomTask: 'Add task',
    logKinds: { water: 'Water', fertilizer: 'Fertilizer', spray: 'Spray', labor: 'Labor', other: 'Other' },
    logNotePh: 'e.g. Applied 1 bag Urea',
    logCostPh: 'Cost (₹ optional)',
    taskTitlePh: 'e.g. Second Potash dose',
    dueInLabel: 'Due in',
    sprayTaskToggle: 'Spray task (weather alert)',
    doseForPlot: 'Approx. dose for your plot',
    waterGuideLabel: 'Watering guide',
    noLogsYet: 'No logs yet. Track watering, sprays, and expenses here.',
    noTasksYet: 'No custom tasks yet.',
    addScanToPlanner: 'Add 10-day spray reminder to Planner',
    addedToPlanner: 'Added to Planner',
    basedOnMandi: 'Based on nearby mandi rate',
    kskDoseHint: 'Confirm exact dose at Krishi Seva Kendra',
    tomorrow: 'Tomorrow',
    pendingTasksShort: 'tasks due',
    confidenceLabels: { High: 'High confidence', Medium: 'Medium confidence', Low: 'Low confidence' },
    confidenceTitle: 'Confidence',
    fieldCheckTitle: 'Field check & uncertainty',
    estNetProfit: 'Est. net profit',
    realizedRevenue: 'Actual sales',
    breakEvenRate: 'Break-even',
    logSaleBtn: 'Log sale',
    saleQtlPh: 'Quintals sold',
    saleRatePh: 'Rate (₹/qtl)',
    saleMarketPh: 'Market name (e.g. Yawal)',
    soldLabel: 'Sale',
    reminderScheduled: 'Reminder set',
    sharePlotSummary: 'Share plot ledger',
    cancel: 'Cancel',
    sprayLabel: 'Spray',
    sprayRiskBadge: 'Risk',
    scanStep1: 'Whole-plant photo',
    scanStep2: 'AI check',
    scanStep3: 'Water, feed & care',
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
