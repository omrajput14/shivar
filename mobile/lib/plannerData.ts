import AsyncStorage from '@react-native-async-storage/async-storage';
import { scheduleFarmReminder } from './notifications';
import { Lang } from './types';

export type PlannerCrop = 'banana' | 'onion' | 'tomato' | 'cotton' | 'maize';
export const PLANNER_CROPS: PlannerCrop[] = ['banana', 'onion', 'tomato', 'cotton', 'maize'];
export const PLOTS_STORAGE_KEY = 'km_farm_plots_v1';

export type LogKind = 'water' | 'fertilizer' | 'spray' | 'labor' | 'other';
export const LOG_KINDS: LogKind[] = ['water', 'fertilizer', 'spray', 'labor', 'other'];

export interface PlotLogEntry {
  id: string;
  ts: number;
  kind: LogKind;
  note: string;
  costInr: number;
}

export interface PlotSaleEntry {
  id: string;
  ts: number;
  qtlSold: number;
  ratePerQtl: number;
  marketName: string;
}

export interface CustomPlotTask {
  id: string;
  title: string;
  dueTs: number;
  done: boolean;
  isSpray?: boolean;
  notificationId?: string | null;
}

export interface FarmPlot {
  id: string;
  crop: PlannerCrop;
  name: string;
  acres: number;
  sowingTs: number;
  doneKeys: string[];
  logs: PlotLogEntry[];
  sales: PlotSaleEntry[];
  customTasks: CustomPlotTask[];
}

export interface StageDose {
  ureaKg?: number;
  dapKg?: number;
  mopKg?: number;
  potashSprayKg?: number;
  compostTons?: number;
  custom?: Record<Lang, string>;
}

export interface Stage {
  key: string;
  fromDay: number;
  toDay: number;
  isSpray?: boolean;
  title: Record<Lang, string>;
  detail: Record<Lang, string>;
  dosePerAcre?: StageDose;
  waterRule?: Record<Lang, string>;
}

/** Typical Jalgaon/Maharashtra irrigated yield (qtl / acre) for mandi harvest estimate */
export const EST_YIELD_QTL_PER_ACRE: Partial<Record<PlannerCrop, number>> = {
  banana: 240,
  onion: 85,
  tomato: 110,
};

export const SCHEDULES: Record<PlannerCrop, Stage[]> = {
  banana: [
    {
      key: 'b1',
      fromDay: 0,
      toDay: 20,
      title: { mr: 'लागवड व मुळे धरणे', hi: 'रोपाई और जड़ जमाना', en: 'Planting & root set' },
      detail: {
        mr: 'जमिनीत वाफसा टिकवा; सुरुवातीला मुळांची चांगली वाढ होण्यासाठी हलके पाणी व कुजलेले शेणखत द्या.',
        hi: 'मिट्टी में हल्की नमी रखें; जड़ों के जमाव के लिए हल्की सिंचाई और सड़ी गोबर खाद दें।',
        en: 'Keep root zone moist without waterlogging; apply well-rotted compost near base.',
      },
      dosePerAcre: { compostTons: 4, dapKg: 25 },
      waterRule: {
        mr: 'दर २ दिवसांनी ठिबकने हलके पाणी (१.५ तास)',
        hi: 'हर 2 दिन में ड्रिप से हल्की सिंचाई (1.5 घंटे)',
        en: 'Light drip every 2 days (1.5 hrs); avoid standing water',
      },
    },
    {
      key: 'b2',
      fromDay: 21,
      toDay: 60,
      title: { mr: 'पहिला वाढीचा खत हप्ता', hi: 'पहली बढ़वार खाद खुराक', en: 'First vegetative feed' },
      detail: {
        mr: 'रोपाभोवती रिंग करून नत्र व पालाशचा पहिला हप्ता द्या आणि लगेच पाणी सोडा.',
        hi: 'पौधे के चारों ओर रिंग बनाकर नाइट्रोजन व पोटाश की पहली खुराक देकर पानी चलाएं।',
        en: 'Ring-apply Nitrogen + Potash for leaf growth and irrigate immediately.',
      },
      dosePerAcre: { ureaKg: 45, mopKg: 30 },
      waterRule: {
        mr: 'उन्हाळ्यात दररोज २–३ तास, थंडीत दिवसाआड ठिबक',
        hi: 'गर्मी में रोज़ 2–3 घंटे, ठंड में एक दिन छोड़कर ड्रिप',
        en: 'Daily 2–3 hr drip in heat; alternate days in cool weather',
      },
    },
    {
      key: 'b3',
      fromDay: 61,
      toDay: 115,
      isSpray: true,
      title: { mr: 'वेगवान वाढ व करपा तपासणी', hi: 'तेज़ बढ़वार और सिगाटोका जांच', en: 'Rapid leaf & Sigatoka watch' },
      detail: {
        mr: 'पानांवर काळे/पिवळे डाग तपासा; करपा दिसताच स्वच्छ सकाळी स्टिकरसह बुरशीनाशक फवारा.',
        hi: 'पत्तों पर काले/पीले धब्बे जांचें; लक्षण दिखते ही साफ सुबह स्टिकर के साथ फफूंदनाशक छिड़कें।',
        en: 'Inspect lower leaves for Sigatoka halos; spray on calm dry mornings with sticker.',
      },
      dosePerAcre: { ureaKg: 50, mopKg: 40 },
      waterRule: {
        mr: 'पानांवर पाणी उडू देऊ नका; फक्त ठिबक सिंचन ठेवा',
        hi: 'पत्तों पर पानी न पड़े; केवल ड्रिप सिंचाई करें',
        en: 'Avoid overhead wetting; drip only to keep canopy dry',
      },
    },
    {
      key: 'b4',
      fromDay: 116,
      toDay: 170,
      title: { mr: 'केळफूल व निसवणीचे खत', hi: 'फूल निकलने की खाद खुराक', en: 'Shooting & flowering feed' },
      detail: {
        mr: 'केळफूल बाहेर पडताना पालाश वाढवा आणि बाजूची अनावश्यक पिल्ले काढा.',
        hi: 'फूल निकलते समय पोटाश बढ़ाएं और अतिरिक्त कल्ले हटाते रहें।',
        en: 'Boost Potash at shooting stage and prune extra side suckers.',
      },
      dosePerAcre: { ureaKg: 35, mopKg: 55 },
      waterRule: {
        mr: 'निसवणीवेळी पाण्याचा ताण अजिबात पडू देऊ नका',
        hi: 'फूल निकलते समय पानी की कमी बिल्कुल न होने दें',
        en: 'Never let soil dry out during flowering',
      },
    },
    {
      key: 'b5',
      fromDay: 171,
      toDay: 230,
      isSpray: true,
      title: { mr: 'घड पोसणे व आधार देणे', hi: 'घड़ भरने व सहारा देने का समय', en: 'Bunch filling & propping' },
      detail: {
        mr: 'फळे मोठी व चमकदार होण्यासाठी ००:००:५० फवारा व जड घडांना बांबूचा आधार द्या.',
        hi: 'फल मोटे व चमकदार होने के लिए 00:00:50 छिड़कें और भारी घड़ों को बांस का सहारा दें।',
        en: 'Foliar-feed 00:00:50 for fruit weight and prop heavy stems with bamboo.',
      },
      dosePerAcre: { potashSprayKg: 1.5, mopKg: 35 },
      waterRule: {
        mr: 'नियमित हलका ओलावा; जास्त पाणी भरू नका',
        hi: 'नियमित हल्की नमी; अधिक जलभराव न होने दें',
        en: 'Even steady drip; avoid root suffocation',
      },
    },
    {
      key: 'b6',
      fromDay: 231,
      toDay: 270,
      title: { mr: 'काढणी पूर्व पक्वता', hi: 'कटाई से पहले परिपक्वता', en: 'Pre-harvest maturity' },
      detail: {
        mr: 'फळांचे कोपरे गोल झाल्यावर काढणी सुरू करा व जवळच्या यावल/बुऱ्हाणपूर बाजाराचा भाव तपासा.',
        hi: 'फलों के किनारे गोल होने पर कटाई करें और पास की मंडी के भाव देखें।',
        en: 'Check Markets tab before cutting; harvest when bunch ribs turn round.',
      },
      dosePerAcre: {
        custom: {
          mr: 'रासायनिक खते बंद करा; फक्त गरजेनुसार पाणी ठेवा',
          hi: 'रासायनिक खाद बंद करें; केवल ज़रूरत अनुसार पानी दें',
          en: 'Stop chemical fertilizers; light maintenance water only',
        },
      },
      waterRule: {
        mr: 'काढणीच्या ७–१० दिवस आधी पाणी कमी करा',
        hi: 'कटाई से 7–10 दिन पहले पानी कम करें',
        en: 'Taper off irrigation 7–10 days before cutting',
      },
    },
  ],
  onion: [
    {
      key: 'o1',
      fromDay: 0,
      toDay: 15,
      title: { mr: 'रोप लागवड व मुळे धरणे', hi: 'रोपाई और जड़ जमाना', en: 'Transplant & root set' },
      detail: {
        mr: 'लागवडीनंतर ४–५ दिवसांनी हलके पाणी द्या व तण नियंत्रित ठेवा.',
        hi: 'रोपाई के 4–5 दिन बाद हल्का पानी दें और खरपतवार निकालें।',
        en: 'Light irrigation 4–5 days post-transplant and early weeding.',
      },
      dosePerAcre: { dapKg: 35, compostTons: 3 },
      waterRule: {
        mr: 'दर ५–६ दिवसांनी हलके पाणी',
        hi: 'हर 5–6 दिन में हल्की सिंचाई',
        en: 'Light irrigation every 5–6 days',
      },
    },
    {
      key: 'o2',
      fromDay: 16,
      toDay: 40,
      isSpray: true,
      title: { mr: 'वाढ व फुलकिडे (थ्रिप्स) नियंत्रण', hi: 'बढ़वार और थ्रिप्स नियंत्रण', en: 'Vegetative & thrips watch' },
      detail: {
        mr: 'पात वाकडी दिसल्यास थ्रिप्ससाठी निंबोळी अर्क किंवा योग्य कीटकनाशक फवारा.',
        hi: 'पत्ते मुड़ते दिखें तो थ्रिप्स के लिए नीम अर्क या दवा छिड़कें।',
        en: 'Watch curled leaf tips for thrips; spray in cool evening hours.',
      },
      dosePerAcre: { ureaKg: 35 },
      waterRule: {
        mr: 'दर ७–८ दिवसांनी नियमित पाणी',
        hi: 'हर 7–8 दिन में नियमित पानी',
        en: 'Steady irrigation every 7–8 days',
      },
    },
    {
      key: 'o3',
      fromDay: 41,
      toDay: 70,
      isSpray: true,
      title: { mr: 'कांदा धरण्याची अवस्था व करपा', hi: 'कंद बनना और झुलसा बचाव', en: 'Bulb initiation & blight watch' },
      detail: {
        mr: 'जांभळा करपा टाळण्यासाठी स्वच्छ हवामानात प्रतिबंधात्मक फवारणी घ्या.',
        hi: 'बैंगनी धब्बा (करपा) रोकने के लिए साफ मौसम में छिड़काव करें।',
        en: 'Monitor leaf tips for purple blotch; keep rows aerated.',
      },
      dosePerAcre: { ureaKg: 25, mopKg: 30 },
      waterRule: {
        mr: 'जमिनीत एकसारखी ओल ठेवा; पाणी साचू देऊ नका',
        hi: 'खेत में समान नमी रखें; पानी रुकने न दें',
        en: 'Keep even moisture; avoid flooded furrows',
      },
    },
    {
      key: 'o4',
      fromDay: 71,
      toDay: 98,
      title: { mr: 'कांदा पोसणे (पालाश हप्ता)', hi: 'कंद आकार बढ़ाना (पोटाश)', en: 'Bulb sizing & potash boost' },
      detail: {
        mr: 'चांगल्या रंगासाठी व टिकाऊपणासाठी ००:००:५० चा वापर करा; युरिया टाळा.',
        hi: 'अच्छे रंग और भंडारण क्षमता के लिए 00:00:50 दें; यूरिया रोकें।',
        en: 'Apply 00:00:50 for shelf-life & weight; stop Urea now.',
      },
      dosePerAcre: { potashSprayKg: 1.5, mopKg: 20 },
      waterRule: {
        mr: 'दर १० दिवसांनी हलके पाणी',
        hi: 'हर 10 दिन में हल्का पानी',
        en: 'Light irrigation every 10 days',
      },
    },
    {
      key: 'o5',
      fromDay: 99,
      toDay: 120,
      title: { mr: 'पाणी बंद करणे व काढणी', hi: 'पानी बंद और कटाई', en: 'Stop water & curing harvest' },
      detail: {
        mr: 'काढणीपूर्वी १५ दिवस पाणी बंद करा; ५०% माना पडल्यावर कांदा काढून सावलीत सुकवा.',
        hi: 'कटाई से 15 दिन पहले पानी बंद करें; आधे पत्ते झुकने पर निकालें।',
        en: 'Cut water 15 days pre-harvest; cure bulbs when 50% necks fall.',
      },
      dosePerAcre: {
        custom: {
          mr: 'कोणतेही खत किंवा फवारणी करू नका',
          hi: 'कोई खाद या छिड़काव न करें',
          en: 'No fertilizer or spray needed before harvest',
        },
      },
      waterRule: {
        mr: 'पूर्णपणे पाणी बंद ठेवा',
        hi: 'सिंचाई पूरी तरह बंद रखें',
        en: 'Stop irrigation completely for curing',
      },
    },
  ],
  tomato: [
    {
      key: 't1',
      fromDay: 0,
      toDay: 18,
      title: { mr: 'लागवड व बांधणी तयारी', hi: 'रोपाई और सहारे की तैयारी', en: 'Establish & stake' },
      detail: {
        mr: 'जमिनीत वाफसा राखा आणि मुळांजवळ कुजलेले शेणखत द्या.',
        hi: 'मिट्टी में हल्की नमी रखें और जड़ों के पास सड़ी गोबर खाद दें।',
        en: 'Keep root zone moist and prep bamboo/wire stakes.',
      },
      dosePerAcre: { dapKg: 40, compostTons: 4 },
      waterRule: { mr: 'दर २–३ दिवसांनी हलके पाणी', hi: 'हर 2–3 दिन में हल्की सिंचाई', en: 'Light drip every 2–3 days' },
    },
    {
      key: 't2',
      fromDay: 19,
      toDay: 36,
      isSpray: true,
      title: { mr: 'फांद्या फुटणे व चुरडा मुरडा', hi: 'शाखा वृद्धि और पत्ता मरोड़ जांच', en: 'Branching & leaf-curl watch' },
      detail: {
        mr: 'पांढरी माशी व थ्रिप्सवर लक्ष ठेवा; पिवळे चिकट सापळे लावा.',
        hi: 'सफेद मक्खी व थ्रिप्स देखें; पीले चिपचिपे ट्रैप लगाएं।',
        en: 'Install yellow sticky traps and watch for whitefly leaf curl.',
      },
      dosePerAcre: { ureaKg: 25, mopKg: 20 },
      waterRule: { mr: 'दर ३–४ दिवसांनी ठिबक सिंचन', hi: 'हर 3–4 दिन में ड्रिप', en: 'Drip every 3–4 days' },
    },
    {
      key: 't3',
      fromDay: 37,
      toDay: 55,
      isSpray: true,
      title: { mr: 'फुलधारणा व करपा प्रतिबंध', hi: 'फूल आना और झुलसा बचाव', en: 'Flowering & blight prevention' },
      detail: {
        mr: 'झाडांना आधार बांधा व खालची पाने जमिनीपासून दूर ठेवा.',
        hi: 'पौधों को बांध दें और निचले पत्तों को मिट्टी से ऊपर रखें।',
        en: 'Tie plants to stakes and protect flowers from early blight.',
      },
      dosePerAcre: { potashSprayKg: 1, ureaKg: 20 },
      waterRule: { mr: 'फुलधारणेवेळी पाण्याचा ताण टाळा', hi: 'फूल आते समय पानी की कमी न होने दें', en: 'Keep moisture steady during bloom' },
    },
    {
      key: 't4',
      fromDay: 56,
      toDay: 75,
      title: { mr: 'फळधारणा व पोषण', hi: 'फल विकास और पोषण', en: 'Fruit set & potash feed' },
      detail: {
        mr: 'फळांना चांगला आकार व रंग येण्यासाठी पालाशयुक्त खत द्या.',
        hi: 'फलों के आकार व रंग के लिए पोटाश खाद दें।',
        en: 'Feed Potash for firm fruit size and uniform red color.',
      },
      dosePerAcre: { mopKg: 30, potashSprayKg: 1.5 },
      waterRule: { mr: 'नियमित हलका ओलावा (फळे तडकू देऊ नका)', hi: 'नियमित हल्की नमी (फल फटने से बचाएं)', en: 'Consistent drip to avoid fruit cracking' },
    },
    {
      key: 't5',
      fromDay: 76,
      toDay: 90,
      isSpray: true,
      title: { mr: 'तोडणी व फळ पोखरणारी अळी', hi: 'तुड़ाई और फल छेदक निगरानी', en: 'Picking & borer watch' },
      detail: {
        mr: 'कीड लागलेली फळे वेगळी काढून नष्ट करा; वेळेवर तोडणी करा.',
        hi: 'खराब फल तुरंत अलग करें और समय पर तुड़ाई करें।',
        en: 'Remove damaged fruit promptly and track mandi rates daily.',
      },
      dosePerAcre: { potashSprayKg: 1 },
      waterRule: { mr: 'तोडणीच्या आधी हलके पाणी', hi: 'तुड़ाई से पहले हल्का पानी', en: 'Light water between picking cycles' },
    },
  ],
  cotton: [
    {
      key: 'c1',
      fromDay: 0,
      toDay: 25,
      title: { mr: 'उगवण व तण व्यवस्थापन', hi: 'अंकुरण और निराई', en: 'Emergence & weeding' },
      detail: { mr: 'पहिली कोळपणी व खुरपणी करा; बुडाशी पाणी साचू देऊ नका.', hi: 'पहली निराई-गुड़ाई करें; पानी जमा न होने दें।', en: 'Complete first weeding and ensure drainage.' },
      dosePerAcre: { dapKg: 35, compostTons: 3 },
      waterRule: { mr: 'पावसावर अवलंबून हलका ओलावा', hi: 'हल्की नमी बनाए रखें', en: 'Keep soil aerated; avoid pooling' },
    },
    {
      key: 'c2',
      fromDay: 26,
      toDay: 55,
      isSpray: true,
      title: { mr: 'रसशोषक कीड व वाढ', hi: 'रस चूसने वाले कीट और बढ़वार', en: 'Sucking pest watch' },
      detail: { mr: 'मावा, तुडतुडे तपासा व निंबोळी अर्काची प्रतिबंधात्मक फवारणी करा.', hi: 'चेपा, हरा तेला जांचें और नीम अर्क छिड़कें।', en: 'Check undersides for aphids/jassids; spray neem extract.' },
      dosePerAcre: { ureaKg: 40 },
      waterRule: { mr: 'ताण पडल्यास हलके पाणी', hi: 'सूखे पर हल्की सिंचाई', en: 'Irrigate if leaves droop at midday' },
    },
    {
      key: 'c3',
      fromDay: 56,
      toDay: 90,
      isSpray: true,
      title: { mr: 'पाते व फुलधारणा काळजी', hi: 'कलियां व फूल बनने का समय', en: 'Square & boll initiation' },
      detail: { mr: 'कामगंध सापळे (pheromone traps) लावून गुलाबी बोंड अळीवर लक्ष ठेवा.', hi: 'फेरोमोन ट्रैप लगाकर गुलाबी सुंडी की निगरानी करें।', en: 'Set up pheromone traps to track pink bollworm moths.' },
      dosePerAcre: { ureaKg: 35, mopKg: 25 },
      waterRule: { mr: 'फुलधारणेवेळी पाण्याचा ताण पडू देऊ नका', hi: 'फूल आने पर पानी की कमी न होने दें', en: 'Critical irrigation window' },
    },
    {
      key: 'c4',
      fromDay: 91,
      toDay: 125,
      title: { mr: 'बोंड पोसण्याची अवस्था', hi: 'बोंड विकसित होने का समय', en: 'Boll development' },
      detail: { mr: 'बोंडे वजनदार होण्यासाठी पालाश फवारणी उपयुक्त ठरते.', hi: 'बोंड के वजन के लिए पोटाश स्प्रे करें।', en: 'Apply foliar Potash for uniform boll weight.' },
      dosePerAcre: { potashSprayKg: 1.5 },
      waterRule: { mr: 'दर १२–१४ दिवसांनी पाणी', hi: 'हर 12–14 दिन में पानी', en: 'Irrigate every 12–14 days' },
    },
    {
      key: 'c5',
      fromDay: 126,
      toDay: 150,
      title: { mr: 'बोंड फुटणे व वेचणी', hi: 'बोंड खिलना और चुनाई', en: 'Boll opening & picking' },
      detail: { mr: 'कोरड्या वातावरणात स्वच्छ कापसाची वेचणी करा व साठवा.', hi: 'साफ मौसम में कपास चुनें और सूखी जगह रखें।', en: 'Pick clean dry cotton in morning hours.' },
      dosePerAcre: { custom: { mr: 'खते बंद करा', hi: 'खाद बंद करें', en: 'No fertilizer needed' } },
      waterRule: { mr: 'पाणी कमी / बंद करा', hi: 'पानी बंद करें', en: 'Stop irrigation for clean opening' },
    },
  ],
  maize: [
    {
      key: 'm1',
      fromDay: 0,
      toDay: 20,
      title: { mr: 'उगवण व सुरुवातीची तण काढणी', hi: 'अंकुरण और निराई', en: 'Early weeding' },
      detail: { mr: 'पहिले ३ आठवडे शेत तणमुक्त ठेवा.', hi: 'पहले 3 हफ्ते खेत खरपतवार मुक्त रखें।', en: 'Keep rows weed-free for the first 3 weeks.' },
      dosePerAcre: { dapKg: 40, compostTons: 2 },
      waterRule: { mr: 'हल्का वाफसा राखा', hi: 'हल्की नमी बनाए रखें', en: 'Keep seedbed lightly moist' },
    },
    {
      key: 'm2',
      fromDay: 21,
      toDay: 42,
      isSpray: true,
      title: { mr: 'लष्करी अळी (FAW) तपासणी', hi: 'फॉल आर्मीवर्म (सुंडी) जांच', en: 'Fall armyworm check' },
      detail: { mr: 'पोंग्यात अळीची विष्ठा दिसताच उपाय करा आणि युरिया द्या.', hi: 'पोंगे में क्षति दिखने पर तुरंत उपचार व यूरिया दें।', en: 'Inspect leaf whorls closely and apply Nitrogen.' },
      dosePerAcre: { ureaKg: 40 },
      waterRule: { mr: 'दर ८–१० दिवसांनी पाणी', hi: 'हर 8–10 दिन में सिंचाई', en: 'Irrigate every 8–10 days' },
    },
    {
      key: 'm3',
      fromDay: 43,
      toDay: 65,
      title: { mr: 'वाढीचा टप्पा व खत', hi: 'बढ़वार व दूसरी खाद', en: 'Knee-high top dress' },
      detail: { mr: 'झाडांना माती लावून घ्या जेणेकरून वाऱ्याने पडणार नाहीत.', hi: 'पौधों के चारों ओर मिट्टी चढ़ाएं।', en: 'Earth up rows so stalks resist wind lodging.' },
      dosePerAcre: { ureaKg: 35, mopKg: 20 },
      waterRule: { mr: 'नियमित ओलावा ठेवा', hi: 'नियमित नमी रखें', en: 'Steady moisture' },
    },
    {
      key: 'm4',
      fromDay: 66,
      toDay: 88,
      title: { mr: 'तुरा व कणीस भरणे', hi: 'दाने भरने का समय', en: 'Tasseling & grain fill' },
      detail: { mr: 'तुरा येताना व दाणे भरताना पाण्याचा ताण पडू देऊ नका.', hi: 'दाने भरते समय पानी की कमी बिल्कुल न होने दें।', en: 'Most water-sensitive stage — do not miss irrigation.' },
      dosePerAcre: { potashSprayKg: 1 },
      waterRule: { mr: 'दर ६–७ दिवसांनी पाणी अत्यावश्यक', hi: 'हर 6–7 दिन में पानी ज़रूरी', en: 'Water every 6–7 days' },
    },
    {
      key: 'm5',
      fromDay: 89,
      toDay: 105,
      title: { mr: 'दाणे पक्व व काढणी', hi: 'पक्वता व कटाई', en: 'Maturity & harvest' },
      detail: { mr: 'दाणे कडक व कणीस पिवळसर झाल्यावर काढणी करून वाळवा.', hi: 'दाने सख्त होने पर कटाई करके सुखाएं।', en: 'Harvest when kernels dent hard and husks dry.' },
      dosePerAcre: { custom: { mr: 'खते बंद करा', hi: 'खाद बंद करें', en: 'Stop all fertilizers' } },
      waterRule: { mr: 'पाणी बंद ठेवा', hi: 'पानी बंद रखें', en: 'Stop irrigation' },
    },
  ],
};

function normalizePlot(raw: Partial<FarmPlot>): FarmPlot {
  return {
    id: raw.id || `${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
    crop: PLANNER_CROPS.includes(raw.crop as PlannerCrop) ? (raw.crop as PlannerCrop) : 'banana',
    name: raw.name || 'Plot',
    acres: typeof raw.acres === 'number' && raw.acres > 0 ? raw.acres : 1,
    sowingTs: typeof raw.sowingTs === 'number' ? raw.sowingTs : Date.now(),
    doneKeys: Array.isArray(raw.doneKeys) ? raw.doneKeys : [],
    logs: Array.isArray(raw.logs) ? raw.logs : [],
    sales: Array.isArray(raw.sales) ? raw.sales : [],
    customTasks: Array.isArray(raw.customTasks) ? raw.customTasks : [],
  };
}

export async function loadPlots(): Promise<FarmPlot[]> {
  try {
    const raw = await AsyncStorage.getItem(PLOTS_STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed.map((p) => normalizePlot(p as Partial<FarmPlot>));
  } catch {
    return [];
  }
}

export async function savePlots(plots: FarmPlot[]): Promise<void> {
  await AsyncStorage.setItem(PLOTS_STORAGE_KEY, JSON.stringify(plots));
}

function fmtNum(n: number): string {
  const r = Math.round(n * 10) / 10;
  return Number.isInteger(r) ? `${r}` : r.toFixed(1);
}

export function formatScaledDose(stage: Stage, acres: number, lang: Lang): string | null {
  const d = stage.dosePerAcre;
  if (!d) return null;
  if (d.custom) return d.custom[lang];

  const parts: string[] = [];
  const kgLbl = lang === 'en' ? 'kg' : 'किलो';
  const tonLbl = lang === 'en' ? 't' : 'टन';

  if (d.compostTons) {
    const lbl = lang === 'mr' ? 'शेणखत' : lang === 'hi' ? 'गोबर खाद' : 'FYM';
    parts.push(`${lbl} ${fmtNum(d.compostTons * acres)} ${tonLbl}`);
  }
  if (d.dapKg) {
    const lbl = lang === 'en' ? 'DAP' : 'डीएपी';
    parts.push(`${lbl} ${fmtNum(d.dapKg * acres)} ${kgLbl}`);
  }
  if (d.ureaKg) {
    const lbl = lang === 'mr' ? 'युरिया' : lang === 'hi' ? 'यूरिया' : 'Urea';
    parts.push(`${lbl} ${fmtNum(d.ureaKg * acres)} ${kgLbl}`);
  }
  if (d.mopKg) {
    const lbl = lang === 'mr' ? 'पालाश' : lang === 'hi' ? 'पोटाश' : 'MOP';
    parts.push(`${lbl} ${fmtNum(d.mopKg * acres)} ${kgLbl}`);
  }
  if (d.potashSprayKg) {
    parts.push(`00:00:50 ${fmtNum(d.potashSprayKg * acres)} ${kgLbl}`);
  }

  return parts.length ? parts.join(' + ') : null;
}

export function formatCompactInr(amount: number): string {
  const neg = amount < 0;
  const abs = Math.abs(amount);
  const formatted =
    abs >= 100_000
      ? `₹${(abs / 100_000).toFixed(1)}L`
      : abs >= 1_000
      ? `₹${Math.round(abs).toLocaleString('en-IN')}`
      : `₹${Math.round(abs)}`;
  return neg ? `-${formatted}` : formatted;
}

export interface PlotFinance {
  totalSpent: number;
  realizedRevenue: number;
  totalSoldQtl: number;
  estYieldQtl: number;
  estRevenue: number | null;
  displayRevenue: number | null;
  isRealized: boolean;
  netProfit: number | null;
  breakEvenPerQtl: number | null;
}

export function computePlotFinance(
  plot: FarmPlot,
  liveModalRate: number | null
): PlotFinance {
  const totalSpent = plot.logs.reduce((acc, l) => acc + (l.costInr || 0), 0);
  const realizedRevenue = Math.round(
    plot.sales.reduce((acc, s) => acc + s.qtlSold * s.ratePerQtl, 0)
  );
  const totalSoldQtl = Math.round(
    plot.sales.reduce((acc, s) => acc + s.qtlSold, 0) * 10
  ) / 10;
  const estYieldQtl = (EST_YIELD_QTL_PER_ACRE[plot.crop] ?? 0) * plot.acres;
  const estRevenue =
    liveModalRate && estYieldQtl > 0 ? Math.round(liveModalRate * estYieldQtl) : null;
  const isRealized = realizedRevenue > 0;
  const displayRevenue = isRealized ? realizedRevenue : estRevenue;
  const netProfit = displayRevenue != null ? displayRevenue - totalSpent : null;
  const breakEvenPerQtl =
    totalSpent > 0 && estYieldQtl > 0 ? Math.ceil(totalSpent / estYieldQtl) : null;

  return {
    totalSpent,
    realizedRevenue,
    totalSoldQtl,
    estYieldQtl,
    estRevenue,
    displayRevenue,
    isRealized,
    netProfit,
    breakEvenPerQtl,
  };
}

function inferCrop(text: string): PlannerCrop {
  const s = text.toLowerCase();
  if (s.includes('banana') || s.includes('केळ') || s.includes('केल')) return 'banana';
  if (s.includes('onion') || s.includes('कांद') || s.includes('प्याज')) return 'onion';
  if (s.includes('tomato') || s.includes('टोम') || s.includes('टमाट')) return 'tomato';
  if (s.includes('cotton') || s.includes('काप') || s.includes('कपास')) return 'cotton';
  if (s.includes('maize') || s.includes('corn') || s.includes('मक')) return 'maize';
  return 'banana';
}

/**
 * Adds a 10-day spray follow-up reminder from an AI Scan diagnosis into Planner.
 * Matches an existing plot of the same crop, else first plot, else creates a starter plot.
 */
export async function appendScanTaskToPlanner(
  cropName: string,
  diagnosis: string,
  stepText: string,
  lang: Lang
): Promise<boolean> {
  try {
    const plots = await loadPlots();
    const crop = inferCrop(cropName);
    const shortTitle =
      lang === 'mr'
        ? `फवारणी रिपीट: ${diagnosis.slice(0, 38)}`
        : lang === 'hi'
        ? `छिड़काव दोहराएं: ${diagnosis.slice(0, 38)}`
        : `Repeat spray: ${diagnosis.slice(0, 38)}`;

    const dueTs = Date.now() + 10 * 86400_000;
    const notificationId = await scheduleFarmReminder(
      shortTitle,
      stepText || diagnosis,
      dueTs
    );

    const newTask: CustomPlotTask = {
      id: `scan-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      title: shortTitle,
      dueTs,
      done: false,
      isSpray: true,
      notificationId,
    };

    const matchIdx = plots.findIndex((p) => p.crop === crop);
    if (matchIdx >= 0) {
      const target = plots[matchIdx];
      plots[matchIdx] = { ...target, customTasks: [newTask, ...target.customTasks] };
      await savePlots(plots);
      return true;
    }

    if (plots.length > 0) {
      plots[0] = { ...plots[0], customTasks: [newTask, ...plots[0].customTasks] };
      await savePlots(plots);
      return true;
    }

    const defaultNames: Record<PlannerCrop, Record<Lang, string>> = {
      banana: { mr: 'केळी #1', hi: 'केला #1', en: 'Banana #1' },
      onion: { mr: 'कांदा #1', hi: 'प्याज #1', en: 'Onion #1' },
      tomato: { mr: 'टोमॅटो #1', hi: 'टमाटर #1', en: 'Tomato #1' },
      cotton: { mr: 'कापूस #1', hi: 'कपास #1', en: 'Cotton #1' },
      maize: { mr: 'मका #1', hi: 'मक्का #1', en: 'Maize #1' },
    };

    const created: FarmPlot = {
      id: `${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      crop,
      name: defaultNames[crop][lang],
      acres: 1,
      sowingTs: Date.now() - 30 * 86400_000,
      doneKeys: [],
      logs: [],
      sales: [],
      customTasks: [newTask],
    };
    await savePlots([created]);
    return true;
  } catch {
    return false;
  }
}
