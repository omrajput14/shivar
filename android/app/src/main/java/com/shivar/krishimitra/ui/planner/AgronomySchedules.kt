package com.shivar.krishimitra.ui.planner

import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.data.model.CropStage
import com.shivar.krishimitra.data.model.LocalizedText
import com.shivar.krishimitra.data.model.PlannerCrop
import com.shivar.krishimitra.data.model.StageDose

/**
 * Jalgaon / North Maharashtra irrigated agronomy metadata for a crop.
 */
data class CropAgronomyProfile(
    val crop: PlannerCrop,
    val variety: LocalizedText,
    val seasonNote: LocalizedText,
    val expectedYieldQtlPerAcre: Double,
    val baselineRatePerQtl: Double,
    val typicalBagPriceNote: LocalizedText? = null,
    val stages: List<CropStage>,
)

/**
 * Verified MPKV Rahuri + ICAR + KVK Jalgaon crop lifecycle catalog covering all 5 major
 * regional crops: Banana (Grand Naine G-9), Onion (Red), Tomato (Hybrid), Bt Cotton, and Maize.
 *
 * Indian statutory fertilizer bag weights:
 * - Urea: 45 kg / bag
 * - DAP / SSP / MOP: 50 kg / bag
 *
 * Stage IDs (b1..b6, o1..o5, t1..t5, c1..c5, m1..m5) stay stable for Room completion state.
 */
object AgronomySchedules {

    const val UREA_BAG_WEIGHT_KG = 45.0
    const val STD_BAG_WEIGHT_KG = 50.0

    val profiles: Map<PlannerCrop, CropAgronomyProfile> = mapOf(
        PlannerCrop.BANANA to CropAgronomyProfile(
            crop = PlannerCrop.BANANA,
            variety = LocalizedText(
                mr = "ग्रँड नैन (G-9 टिश्यू कल्चर)",
                hi = "ग्रैंड नैन (G-9 टिश्यू कल्चर)",
                en = "Grand Naine (G-9 Tissue Culture)",
            ),
            seasonNote = LocalizedText(
                mr = "MPKV राहुरी · ३४० दिवस · ठिबक सिंचन",
                hi = "MPKV राहुरी · 340 दिन · ड्रिप सिंचाई",
                en = "MPKV Rahuri · 340 days · Drip irrigated",
            ),
            expectedYieldQtlPerAcre = 240.0,
            baselineRatePerQtl = 1_450.0,
            stages = listOf(
                CropStage(
                    id = "b1",
                    fromDay = 0,
                    toDay = 30,
                    title = LocalizedText("लागवड व बेसल खत", "रोपाई और बेसल खाद", "Planting & basal feed"),
                    detail = LocalizedText(
                        "लागवडीवेळी शेणखत, सिंगल सुपर फॉस्फेट (SSP) व निंबोळी पेंड मुळांशी मिसळून द्या. सुरुवातीला वाफसा टिकवून रोपांभोवती तणमुक्त ठेवा.",
                        "रोपाई के समय गोबर खाद, SSP व नीम खली जड़ क्षेत्र में मिलाएं। हल्की नमी रखें और गड्ढे खरपतवार मुक्त रखें।",
                        "Incorporate FYM, SSP, and Neem cake in the planting zone; keep soil evenly moist without waterlogging.",
                    ),
                    dosePerAcre = StageDose(compostTons = 8.0, sspKg = 150.0, neemCakeKg = 200.0),
                    waterRule = LocalizedText(
                        "दर २ दिवसांनी ठिबकने हलके पाणी (१.५ तास); पाणी साचू देऊ नका",
                        "हर 2 दिन में ड्रिप से हल्की सिंचाई (1.5 घंटे); जलभराव न होने दें",
                        "Light drip every 2 days (1.5 hrs); avoid standing water",
                    ),
                ),
                CropStage(
                    id = "b2",
                    fromDay = 31,
                    toDay = 75,
                    title = LocalizedText("सुरुवातीची वाढ (खत हप्ता १)", "शुरुआती बढ़वार (खुराक 1)", "Vegetative split 1"),
                    detail = LocalizedText(
                        "पानांची संख्या व खोडाची मजबुती वाढवण्यासाठी युरिया व पालाशचे हप्ते आणि आठवड्यातून एकदा ठिबकने विद्राव्य १९:१९:१९ द्या.",
                        "पत्तों की संख्या व तना मजबूत करने हेतु यूरिया, पोटाश तथा साप्ताहिक ड्रिप में घुलनशील 19:19:19 दें।",
                        "Split Urea and MOP with weekly fertigation of 19:19:19 to build vigorous leaf area and stem strength.",
                    ),
                    dosePerAcre = StageDose(
                        ureaKg = 90.0,
                        mopKg = 50.0,
                        wsGradeLabel = "19:19:19",
                        wsGradeKg = 20.0,
                    ),
                    waterRule = LocalizedText(
                        "उन्हाळ्यात दररोज २–३ तास, थंडीत दिवसाआड ठिबक",
                        "गर्मी में रोज़ 2–3 घंटे, ठंड में एक दिन छोड़कर ड्रिप",
                        "Daily 2–3 hr drip in heat; alternate days in cool weather",
                    ),
                ),
                CropStage(
                    id = "b3",
                    fromDay = 76,
                    toDay = 135,
                    isSpray = true,
                    title = LocalizedText("वेगवान वाढ व सिगाटोका करपा", "तेज़ बढ़वार और सिगाटोका बचाव", "Rapid canopy & Sigatoka watch"),
                    detail = LocalizedText(
                        "खालच्या पानांवर काळे/पिवळे ठिपके (सिगाटोका करपा) तपासा; जास्त रोगट पाने कापून बाहेर टाका आणि स्वच्छ सकाळी स्टिकरसह फवारणी करा.",
                        "निचले पत्तों पर काले/पीले धब्बे (सिगाटोका) जांचें; गंभीर पत्ते हटाएं और साफ सुबह स्टिकर के साथ छिड़काव करें।",
                        "Inspect lower leaves for Sigatoka streaks; remove heavily spotted leaves and spray with sticker on calm mornings.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 90.0, dapKg = 50.0, mopKg = 65.0),
                    sprayGuide = LocalizedText(
                        "करपा दिसल्यास: प्रोपिकोनाझोल 25% EC — 15 मि.ली. + स्टिकर 15 मि.ली. / 15 लि. पंप (किंवा कार्बेन्डाझिम+मॅन्कोझेब 30 ग्रॅम / 15 लि. पंप)",
                        "सिगाटोका दिखने पर: प्रोपिकोनाज़ोल 25% EC — 15 मि.ली. + स्टिकर 15 मि.ली. / 15 ली. पंप (या कार्बेन्डाज़िम+मैंकोज़ेब 30 ग्राम / 15 ली. पंप)",
                        "If Sigatoka spots appear: Propiconazole 25% EC 15 ml + sticker 15 ml per 15L pump (or Carbendazim+Mancozeb 30 g / 15L pump)",
                    ),
                    waterRule = LocalizedText(
                        "पानांवर पाणी उडू देऊ नका; फक्त ठिबक सिंचन ठेवा",
                        "पत्तों पर पानी न पड़े; केवल ड्रिप सिंचाई करें",
                        "Avoid overhead wetting; drip only to keep canopy dry",
                    ),
                ),
                CropStage(
                    id = "b4",
                    fromDay = 136,
                    toDay = 200,
                    title = LocalizedText("खोडाची जाडी व निसवणी पूर्व तयारी", "तने की मोटाई व फूल पूर्व तैयारी", "Pseudostem girth & pre-shooting"),
                    detail = LocalizedText(
                        "बाजूची अनावश्यक पिल्ले काढा, ड्रिप लाईन अ‍ॅसिड फ्लश करून स्वच्छ ठेवा आणि १२:६१:०० व कॅल्शियम नायट्रेटचे स्वतंत्र हप्ते द्या.",
                        "अतिरिक्त कल्ले हटाएं, ड्रिप लाइन साफ रखें तथा 12:61:00 और कैल्शियम नाइट्रेट अलग-अलग खुराक में दें।",
                        "Desucker extra side shoots, acid-flush drip emitters if hard water, and schedule 12:61:00 and Calcium Nitrate separately.",
                    ),
                    dosePerAcre = StageDose(
                        ureaKg = 90.0,
                        mopKg = 85.0,
                        wsGradeLabel = "12:61:00",
                        wsGradeKg = 15.0,
                        calciumNitrateKg = 10.0,
                        cautionNote = LocalizedText(
                            "कॅल्शियम नायट्रेट व फॉस्फेट/सल्फेट खते एकाच टाकीत मिसळू नका",
                            "कैल्शियम नाइट्रेट को फॉस्फेट/सल्फेट खाद के साथ एक टैंक में न मिलाएं",
                            "Do not mix Calcium Nitrate with Phosphate or Sulphate fertilizers in one tank",
                        ),
                    ),
                    waterRule = LocalizedText(
                        "निसवणीपूर्वी पाण्याचा ताण अजिबात पडू देऊ नका",
                        "फूल निकलने से पहले पानी की कमी बिल्कुल न होने दें",
                        "Maintain uniform moisture before shooting begins",
                    ),
                ),
                CropStage(
                    id = "b5",
                    fromDay = 201,
                    toDay = 275,
                    isSpray = true,
                    title = LocalizedText("केळफूल, निसवणी व घड पोसणे", "फूल निकलना व घड़ भराव", "Shooting & bunch filling"),
                    detail = LocalizedText(
                        "घडाचे वजन, फळांची लांबी व चमक वाढवण्यासाठी पालाश वाढवा, ००:५२:३४ ठिबकने द्या व जड घडांना बांबूचा आधार द्या.",
                        "घड़ के वजन व चमक के लिए पोटाश बढ़ाएं, ड्रिप से 00:52:34 दें और भारी घड़ों को बांस का सहारा दें।",
                        "Increase Potash and 00:52:34 via drip during bunch emergence, and prop heavy stems with bamboo poles.",
                    ),
                    dosePerAcre = StageDose(
                        ureaKg = 45.0,
                        mopKg = 100.0,
                        wsGradeLabel = "00:52:34",
                        wsGradeKg = 15.0,
                    ),
                    sprayGuide = LocalizedText(
                        "घड पोसण्यासाठी: 00:00:50 (SOP) — 75 ते 100 ग्रॅम / 15 लि. पंप (15 दिवसांच्या अंतराने 2 फवारण्या)",
                        "घड़ भराव के लिए: 00:00:50 (SOP) — 75 से 100 ग्राम / 15 ली. पंप (15 दिन के अंतर पर 2 छिड़काव)",
                        "Bunch filling spray: 00:00:50 (SOP) 75–100 g per 15L pump (2 sprays at 15-day interval)",
                    ),
                    waterRule = LocalizedText(
                        "घड भरताना नियमित ठिबक अत्यावश्यक; पाणी साचू देऊ नका",
                        "घड़ भरते समय नियमित ड्रिप जरूरी; जलभराव न होने दें",
                        "Consistent drip is critical during bunch filling",
                    ),
                ),
                CropStage(
                    id = "b6",
                    fromDay = 276,
                    toDay = 340,
                    title = LocalizedText("फळांचा आकार व काढणी पक्वता", "फल आकार व कटाई परिपक्वता", "Final finger sizing & harvest"),
                    detail = LocalizedText(
                        "फळांचे कोपरे गोल झाल्यावर काढणी करा आणि विक्रीपूर्वी यावल, जळगाव व बुऱ्हाणपूर बाजाराचे ताजे भाव तपासा.",
                        "फलों के किनारे गोल होने पर कटाई करें और बेचने से पहले यावल, जलगांव व बुरहानपुर मंडी भाव देखें।",
                        "Harvest when finger ribs turn rounded; compare live Yawal, Jalgaon, and Burhanpur rates before cutting.",
                    ),
                    dosePerAcre = StageDose(
                        custom = LocalizedText(
                            "काढणीच्या २५ दिवस आधीपर्यंत ठिबकने 00:00:50 (20 किलो/एकर) द्या; त्यानंतर सर्व रासायनिक खते बंद करा",
                            "कटाई से 25 दिन पहले तक ड्रिप से 00:00:50 (20 किलो/एकड़) दें; इसके बाद रासायनिक खाद बंद करें",
                            "Drip 00:00:50 (20 kg/acre) until 25 days pre-harvest; then stop all chemical fertilizers",
                        ),
                    ),
                    waterRule = LocalizedText(
                        "काढणीच्या ७–१० दिवस आधी पाणी कमी करा",
                        "कटाई से 7–10 दिन पहले पानी कम करें",
                        "Taper off irrigation 7–10 days before cutting",
                    ),
                ),
            ),
        ),

        PlannerCrop.ONION to CropAgronomyProfile(
            crop = PlannerCrop.ONION,
            variety = LocalizedText(
                mr = "लाल कांदा (खरीप / रब्बी)",
                hi = "लाल प्याज (खरीफ / रबी)",
                en = "Red Onion (Kharif / Rabi)",
            ),
            seasonNote = LocalizedText(
                mr = "ICAR-DOGR · १२० दिवस · सल्फर + वेळेवर नत्र बंदी",
                hi = "ICAR-DOGR · 120 दिन · सल्फर + समय पर यूरिया बंद",
                en = "ICAR-DOGR · 120 days · Sulphur + strict Day-45 N cutoff",
            ),
            expectedYieldQtlPerAcre = 85.0,
            baselineRatePerQtl = 1_650.0,
            stages = listOf(
                CropStage(
                    id = "o1",
                    fromDay = 0,
                    toDay = 15,
                    title = LocalizedText("रोप लागवड व बेसल + गंधक", "रोपाई व बेसल + सल्फर", "Transplant & basal + Sulphur"),
                    detail = LocalizedText(
                        "रंगासाठी व साठवण टिकाऊपणासाठी लागवडीवेळी बेन्टोनाईट गंधक (Sulphur) आवर्जून द्या. रिकाम्या जागी त्वरित नांगे भरा.",
                        "अच्छे रंग व भंडारण क्षमता हेतु रोपाई पर सल्फर ज़रूर दें। 4–5 दिन बाद हल्की सिंचाई व खाली जगह पर पौधे लगाएं।",
                        "Apply Bentonite Sulphur with basal NPK for deep red color, pungency, and storage life; gap-fill promptly.",
                    ),
                    dosePerAcre = StageDose(compostTons = 4.0, dapKg = 45.0, mopKg = 35.0, sulphurKg = 10.0),
                    waterRule = LocalizedText(
                        "दर ५–६ दिवसांनी हलके पाणी",
                        "हर 5–6 दिन में हल्की सिंचाई",
                        "Light irrigation every 5–6 days",
                    ),
                ),
                CropStage(
                    id = "o2",
                    fromDay = 16,
                    toDay = 32,
                    isSpray = true,
                    title = LocalizedText("पहिला युरिया हप्ता व फुलकिडे (थ्रिप्स)", "पहला यूरिया व थ्रिप्स नियंत्रण", "1st Urea & thrips control"),
                    detail = LocalizedText(
                        "पातीवर चंदेरी चट्टे किंवा वाकडी शेंडे दिसल्यास संध्याकाळी स्टिकरसह थ्रिप्स फवारणी करा व एकरी १५–२० निळे चिकट सापळे लावा.",
                        "पत्तों पर चमकदार धब्बे या मुड़े सिरे दिखने पर शाम को स्टिकर सहित स्प्रे करें और 15–20 नीले ट्रैप लगाएं।",
                        "Watch silvery leaf streaks for thrips; place 15–20 blue sticky traps/acre and spray into central whorls in evening.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 35.0),
                    sprayGuide = LocalizedText(
                        "थ्रिप्ससाठी: फिप्रोनिल 5% SC — 22 मि.ली. किंवा स्पिनोसॅड 45% SC — 5 मि.ली. + स्टिकर 15 मि.ली. / 15 लि. पंप (संध्याकाळी फवारा)",
                        "थ्रिप्स हेतु: फिप्रोनिल 5% SC — 22 मि.ली. या स्पिनोसैड 45% SC — 5 मि.ली. + स्टिकर 15 मि.ली. / 15 ली. पंप (शाम को छिड़कें)",
                        "For Thrips: Fipronil 5% SC 22 ml or Spinosad 45% SC 5 ml + sticker 15 ml per 15L pump (evening spray)",
                    ),
                    waterRule = LocalizedText(
                        "दर ७–८ दिवसांनी नियमित पाणी",
                        "हर 7–8 दिन में नियमित पानी",
                        "Steady irrigation every 7–8 days",
                    ),
                ),
                CropStage(
                    id = "o3",
                    fromDay = 33,
                    toDay = 48,
                    isSpray = true,
                    title = LocalizedText("शेवटचा युरिया हप्ता व जांभळा करपा", "अंतिम यूरिया व बैंगनी धब्बा बचाव", "Final N split & purple blotch"),
                    detail = LocalizedText(
                        "हा नत्र (युरिया) देण्याचा शेवटचा टप्पा आहे. पातीवर जांभळट ठिपके टाळण्यासाठी स्वच्छ हवामानात स्टिकरसह फवारणी घ्या.",
                        "यह यूरिया देने का अंतिम चरण है। बैंगनी धब्बा (करपा) रोकने हेतु साफ मौसम में स्टिकर सहित छिड़काव करें।",
                        "Final Nitrogen application window. Spray preventively with sticker to block purple blotch entering thrips wounds.",
                    ),
                    dosePerAcre = StageDose(
                        ureaKg = 30.0,
                        cautionNote = LocalizedText(
                            "४५ दिवसांनंतर युरिया पूर्ण बंद करा — उशिरा नत्र दिल्यास मान जाड (डेंगळे) होऊन कांदा चाळीत सडतो!",
                            "45 दिन बाद यूरिया पूरी तरह बंद करें — देर से नाइट्रोजन देने पर गर्दन मोटी होकर प्याज भंडारण में सड़ता है!",
                            "Stop Urea completely after Day 45 — late Nitrogen causes thick necks and storage rot!",
                        ),
                    ),
                    sprayGuide = LocalizedText(
                        "जांभळा करपा बचाव: मॅन्कोझेब 75% WP — 35 ग्रॅम + स्टिकर 15 मि.ली. / 15 लि. पंप",
                        "बैंगनी धब्बा बचाव: मैंकोज़ेब 75% WP — 35 ग्राम + स्टिकर 15 मि.ली. / 15 ली. पंप",
                        "Purple blotch shield: Mancozeb 75% WP 35 g + sticker 15 ml per 15L pump",
                    ),
                    waterRule = LocalizedText(
                        "जमिनीत एकसारखी ओल ठेवा; पाणी साचू देऊ नका",
                        "खेत में समान नमी रखें; पानी रुकने न दें",
                        "Keep even moisture; avoid flooded furrows",
                    ),
                ),
                CropStage(
                    id = "o4",
                    fromDay = 49,
                    toDay = 95,
                    isSpray = true,
                    title = LocalizedText("कांदा पोसणे व टिकाऊपणा (युरिया बंद)", "कंद भराव व भंडारण मजबूती (यूरिया बंद)", "Bulb sizing (Zero Urea)"),
                    detail = LocalizedText(
                        "कांद्याचा आकार, घट्ट साल व लाल रंगासाठी फक्त पालाश व फॉस्फरस विद्राव्य फवारणी/ठिबक वापरा.",
                        "कंद के आकार, मजबूत छिलके और लाल रंग के लिए केवल पोटाश व फॉस्फोरस का उपयोग करें।",
                        "Focus purely on Potash and Phosphorus grades to maximize bulb weight, firm skin, and storage shelf life.",
                    ),
                    dosePerAcre = StageDose(
                        wsGradeLabel = "00:00:50",
                        wsGradeKg = 10.0,
                        cautionNote = LocalizedText(
                            "ह्या टप्प्यात युरिया अजिबात देऊ नका",
                            "इस चरण में यूरिया बिल्कुल न दें",
                            "Do NOT apply any Urea in this stage",
                        ),
                    ),
                    sprayGuide = LocalizedText(
                        "दिवस 55: 00:52:34 — 75 ग्रॅम / 15 लि. पंप · दिवस 75: 00:00:50 — 75 ग्रॅम / 15 लि. पंप",
                        "दिन 55: 00:52:34 — 75 ग्राम / 15 ली. पंप · दिन 75: 00:00:50 — 75 ग्राम / 15 ली. पंप",
                        "Day 55: 00:52:34 @ 75 g / 15L pump · Day 75: 00:00:50 @ 75 g / 15L pump",
                    ),
                    waterRule = LocalizedText(
                        "दर १० दिवसांनी हलके पाणी",
                        "हर 10 दिन में हल्का पानी",
                        "Light irrigation every 10 days",
                    ),
                ),
                CropStage(
                    id = "o5",
                    fromDay = 96,
                    toDay = 120,
                    title = LocalizedText("पाणी बंद करणे व सावलीत सुकवणे", "पानी बंद व छांव में सुखाना", "Stop water & curing harvest"),
                    detail = LocalizedText(
                        "५०% माना पडल्यावर कांदा काढून ३–५ दिवस पातीखाली सावलीत सुकवा. २–२.५ सें.मी. मान ठेवून कापा आणि प्रतवारी करा.",
                        "50% गर्दन झुकने पर निकालकर 3–5 दिन पत्तों की छांव में सुखाएं। 2–2.5 सेमी डंठल छोड़कर छंटाई करें।",
                        "Harvest at 50% neck fall, shade-cure under tops for 3–5 days, and trim leaving a 2–2.5 cm sealed neck stub.",
                    ),
                    dosePerAcre = StageDose(
                        custom = LocalizedText(
                            "कोणतेही खत किंवा फवारणी करू नका; काढणीपूर्वी १५ दिवस पाणी पूर्ण बंद करा",
                            "कोई खाद या छिड़काव न करें; कटाई से 15 दिन पहले पानी बंद करें",
                            "No fertilizer or spray; stop irrigation 15 days before harvest",
                        ),
                    ),
                    waterRule = LocalizedText(
                        "पूर्णपणे पाणी बंद ठेवा",
                        "सिंचाई पूरी तरह बंद रखें",
                        "Stop irrigation completely for curing",
                    ),
                ),
            ),
        ),

        PlannerCrop.TOMATO to CropAgronomyProfile(
            crop = PlannerCrop.TOMATO,
            variety = LocalizedText(
                mr = "संकरित टोमॅटो (Hybrid)",
                hi = "हाइब्रिड टमाटर",
                en = "Hybrid Tomato",
            ),
            seasonNote = LocalizedText(
                mr = "ICAR-IIHR / MPKV · ११५ दिवस · ठिबक व मल्चिंग",
                hi = "ICAR-IIHR / MPKV · 115 दिन · ड्रिप व मल्चिंग",
                en = "ICAR-IIHR / MPKV · 115 days · Staked drip & mulch",
            ),
            expectedYieldQtlPerAcre = 110.0,
            baselineRatePerQtl = 1_400.0,
            stages = listOf(
                CropStage(
                    id = "t1",
                    fromDay = 0,
                    toDay = 20,
                    title = LocalizedText("लागवड व बेसल खत", "रोपाई और बेसल खाद", "Planting & basal feed"),
                    detail = LocalizedText(
                        "मल्चिंग व बांबू-तारेच्या आधाराची तयारी करा. शेणखत, DAP, पालाश व निंबोळी पेंड जमिनीत चांगली मिसळा.",
                        "मल्चिंग और बांस-तार सहारे की तैयारी करें। गोबर खाद, DAP, पोटाश व नीम खली मिट्टी में मिलाएं।",
                        "Apply basal FYM, DAP, MOP, and Neem cake; prep mulch and bamboo/wire staking lines early.",
                    ),
                    dosePerAcre = StageDose(compostTons = 5.0, dapKg = 50.0, mopKg = 35.0, neemCakeKg = 100.0),
                    waterRule = LocalizedText(
                        "दर २–३ दिवसांनी हलके पाणी",
                        "हर 2–3 दिन में हल्की सिंचाई",
                        "Light drip every 2–3 days",
                    ),
                ),
                CropStage(
                    id = "t2",
                    fromDay = 21,
                    toDay = 40,
                    isSpray = true,
                    title = LocalizedText("बांधणी, वाढ व पांढरी माशी", "बांधना, बढ़वार व सफेद मक्खी", "Staking & whitefly/leaf-curl"),
                    detail = LocalizedText(
                        "एकरी ८–१० पिवळे चिकट सापळे लावा. चुरडा-मुरडा (Leaf Curl) टाळण्यासाठी पांढऱ्या माशीवर सुरुवातीपासून नियंत्रण ठेवा.",
                        "प्रति एकड़ 8–10 पीले चिपचिपे ट्रैप लगाएं। पत्ता मरोड़ रोकने के लिए सफेद मक्खी की नियमित जांच करें।",
                        "Install 8–10 yellow sticky traps/acre and control whitefly early to prevent Leaf Curl Virus.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 45.0),
                    sprayGuide = LocalizedText(
                        "पांढरी माशी / चुरडा-मुरडा: निंबोळी तेल 1500 PPM — 45 मि.ली. / 15 लि. पंप (प्रादुर्भाव वाढल्यास इमिडाक्लोप्रिड 17.8% SL — 5 मि.ली. / 15 लि. पंप)",
                        "सफेद मक्खी / पत्ता मरोड़: नीम तेल 1500 PPM — 45 मि.ली. / 15 ली. पंप (अधिक प्रकोप पर इमिडाक्लोप्रिड 17.8% SL — 5 मि.ली. / 15 ली. पंप)",
                        "Whitefly / leaf curl: Neem Oil 1500 PPM 45 ml / 15L pump (or Imidacloprid 17.8% SL 5 ml / 15L pump)",
                    ),
                    waterRule = LocalizedText(
                        "दर ३–४ दिवसांनी ठिबक सिंचन",
                        "हर 3–4 दिन में ड्रिप",
                        "Drip every 3–4 days",
                    ),
                ),
                CropStage(
                    id = "t3",
                    fromDay = 41,
                    toDay = 65,
                    isSpray = true,
                    title = LocalizedText("फुलधारणा, कॅल्शियम व करपा", "फूल, कैल्शियम व झुलसा बचाव", "Flowering, Calcium-Boron & blight"),
                    detail = LocalizedText(
                        "फळांच्या बुडावर काळा चट्टा (Blossom End Rot) बुरशी नसून कॅल्शियमची कमतरता असते — एकसारखा ओलावा राखा व कॅल्शियम-बोरॉन द्या.",
                        "फल के निचले हिस्से पर काला धब्बा (BER) फफूंद नहीं कैल्शियम की कमी है — समान नमी रखें और कैल्शियम-बोरॉन दें।",
                        "Prevent dark leathery Blossom End Rot patches with uniform drip and Calcium-Boron nutrition; protect bloom from blight.",
                    ),
                    dosePerAcre = StageDose(
                        ureaKg = 35.0,
                        mopKg = 25.0,
                        calciumNitrateKg = 10.0,
                        cautionNote = LocalizedText(
                            "कॅल्शियम नायट्रेट फॉस्फेट किंवा सल्फेट खतासोबत एकाच टाकीत मिसळू नका",
                            "कैल्शियम नाइट्रेट को फॉस्फेट या सल्फेट खाद के साथ एक टैंक में न मिलाएं",
                            "Never mix Calcium Nitrate in the same drip tank with Phosphate or Sulphate fertilizers",
                        ),
                    ),
                    sprayGuide = LocalizedText(
                        "करपा बचाव: मॅन्कोझेब 75% WP — 35 ग्रॅम / 15 लि. पंप · फळसड टाळण्यासाठी स्वतंत्र फवारणी: चिलेटेड कॅल्शियम + बोरॉन 25 ग्रॅम / 15 लि. पंप",
                        "झुलसा बचाव: मैंकोज़ेब 75% WP — 35 ग्राम / 15 ली. पंप · स्वतंत्र स्प्रे: चिलेटेड कैल्शियम + बोरॉन 25 ग्राम / 15 ली. पंप",
                        "Blight: Mancozeb 75% WP 35 g / 15L pump · Separate spray: Chelated Calcium + Boron 25 g / 15L pump",
                    ),
                    waterRule = LocalizedText(
                        "फुलधारणेवेळी पाण्याचा ताण व अचानक अति पाणी दोन्ही टाळा",
                        "फूल आते समय न सूखा रहने दें, न अचानक भारी पानी दें",
                        "Steady drip moisture prevents flower drop and fruit end-rot",
                    ),
                ),
                CropStage(
                    id = "t4",
                    fromDay = 66,
                    toDay = 90,
                    isSpray = true,
                    title = LocalizedText("फळ पोसणे व फळ पोखरणारी अळी", "फल विकास व फल छेदक निगरानी", "Fruit sizing & borer watch"),
                    detail = LocalizedText(
                        "फळांच्या कडकपणासाठी व एकसारख्या रंगासाठी पालाश व ००:५२:३४ द्या. किडकी फळे वेगळी काढून नष्ट करा.",
                        "फलों की मजबूती व रंग हेतु पोटाश और 00:52:34 दें। खराब फल तुरंत अलग नष्ट करें।",
                        "Feed Potash and 00:52:34 for firm marketable fruits; remove borer-damaged fruits promptly.",
                    ),
                    dosePerAcre = StageDose(
                        mopKg = 25.0,
                        wsGradeLabel = "00:52:34",
                        wsGradeKg = 10.0,
                    ),
                    sprayGuide = LocalizedText(
                        "फळ पोखरणारी अळी: स्पिनोसॅड 45% SC — 5 मि.ली. किंवा इमामेक्टिन बेन्झोएट 5% SG — 7 ग्रॅम / 15 लि. पंप",
                        "फल छेदक सुंडी: स्पिनोसैड 45% SC — 5 मि.ली. या इमामेक्टिन बेंजोएट 5% SG — 7 ग्राम / 15 ली. पंप",
                        "Fruit borer: Spinosad 45% SC 5 ml or Emamectin Benzoate 5% SG 7 g per 15L pump",
                    ),
                    waterRule = LocalizedText(
                        "नियमित हलका ओलावा (फळे तडकू देऊ नका)",
                        "नियमित हल्की नमी (फल फटने से बचाएं)",
                        "Consistent drip to avoid fruit cracking",
                    ),
                ),
                CropStage(
                    id = "t5",
                    fromDay = 91,
                    toDay = 115,
                    title = LocalizedText("तोडणी टप्पे व बाजारात विक्री", "तुड़ाई चरण व मंडी बिक्री", "Multi-picking harvest & firmness"),
                    detail = LocalizedText(
                        "फळांचा दर्जा टिकवण्यासाठी ठिबकने ००:००:५० द्या आणि दररोज ताजे बाजारभाव पाहून तोडणी करा.",
                        "फलों की गुणवत्ता के लिए ड्रिप से 00:00:50 दें और मंडी भाव देखकर समय पर तुड़ाई करें।",
                        "Support later pickings with light 00:00:50 drip and check live mandi rates before every harvest day.",
                    ),
                    dosePerAcre = StageDose(
                        wsGradeLabel = "00:00:50",
                        wsGradeKg = 10.0,
                        cautionNote = LocalizedText(
                            "कोणत्याही फवारणीनंतर प्रतीक्षा कालावधी (PHI) पाळूनच तोडणी करा",
                            "छिड़काव के बाद प्रतीक्षा अवधि (PHI) पूरी करके ही तुड़ाई करें",
                            "Strictly observe spray waiting period (PHI) before picking for market",
                        ),
                    ),
                    waterRule = LocalizedText(
                        "तोडणीच्या आधी हलके पाणी",
                        "तुड़ाई से पहले हल्का पानी",
                        "Light water between picking cycles",
                    ),
                ),
            ),
        ),

        PlannerCrop.COTTON to CropAgronomyProfile(
            crop = PlannerCrop.COTTON,
            variety = LocalizedText(
                mr = "बीटी कापूस (Bt Cotton)",
                hi = "बीटी कपास (Bt Cotton)",
                en = "Bt Cotton",
            ),
            seasonNote = LocalizedText(
                mr = "ICAR-CICR / KVK जळगाव · १६० दिवस · लाल्या प्रतिबंध",
                hi = "ICAR-CICR / KVK जलगांव · 160 दिन · लाल पत्ता बचाव",
                en = "ICAR-CICR / KVK Jalgaon · 160 days · Laleya shield",
            ),
            expectedYieldQtlPerAcre = 10.0,
            baselineRatePerQtl = 7_100.0,
            stages = listOf(
                CropStage(
                    id = "c1",
                    fromDay = 0,
                    toDay = 25,
                    title = LocalizedText("पेरणी बेसल व कोळपणी", "बुवाई बेसल व निराई", "Sowing basal & weeding"),
                    detail = LocalizedText(
                        "पहिली कोळपणी व खुरपणी वेळेवर करा; शेणखत, DAP व पालाशचा बेसल हप्ता द्या आणि निचरा खुला ठेवा.",
                        "पहली निराई-गुड़ाई समय पर करें; गोबर खाद, DAP व पोटाश बेसल दें और जल निकासी साफ रखें।",
                        "Apply basal FYM, DAP, and MOP; finish first weeding early and keep drainage furrows open.",
                    ),
                    dosePerAcre = StageDose(compostTons = 3.0, dapKg = 50.0, mopKg = 25.0),
                    waterRule = LocalizedText(
                        "पावसावर अवलंबून हलका ओलावा राखा; पाणी साचू देऊ नका",
                        "हल्की नमी बनाए रखें; जलभराव न हो",
                        "Keep soil aerated; avoid standing water",
                    ),
                ),
                CropStage(
                    id = "c2",
                    fromDay = 26,
                    toDay = 55,
                    isSpray = true,
                    title = LocalizedText("३० दिवशी पहिला युरिया व रसशोषक कीड", "30 दिन पर यूरिया व रसचूसक कीट", "30 DAS Urea & sucking pests"),
                    detail = LocalizedText(
                        "पानांच्या खालच्या बाजूला मावा, तुडतुडे व पांढरी माशी तपासा; आधी निंबोळी तेलाचा वापर करा.",
                        "पत्तों के नीचे चेपा, हरा तेला व सफेद मक्खी जांचें; पहले नीम तेल से शुरुआत करें।",
                        "Top-dress 1st Urea bag at ~30 DAS and scout undersides for aphids, jassids, and whitefly.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 45.0),
                    sprayGuide = LocalizedText(
                        "मावा, तुडतुडे, पांढरी माशी: निंबोळी तेल 1500 PPM — 45 मि.ली. / 15 लि. पंप (जास्त प्रादुर्भाव: फ्लोनिकॅमिड 50% WG — 6 ग्रॅम / 15 लि. पंप)",
                        "चेपा, हरा तेला, सफेद मक्खी: नीम तेल 1500 PPM — 45 मि.ली. / 15 ली. पंप (अधिक प्रकोप: फ्लोनिकैमिड 50% WG — 6 ग्राम / 15 ली. पंप)",
                        "Sucking pests: Neem Oil 1500 PPM 45 ml / 15L pump (severe: Flonicamid 50% WG 6 g / 15L pump)",
                    ),
                    waterRule = LocalizedText(
                        "दुपारी पाने मलूल झाल्यास हलके पाणी द्या",
                        "सूखे पर हल्की सिंचाई दें",
                        "Irrigate lightly if leaves droop at midday",
                    ),
                ),
                CropStage(
                    id = "c3",
                    fromDay = 56,
                    toDay = 90,
                    isSpray = true,
                    title = LocalizedText("६० दिवशी खत व गुलाबी बोंड अळी", "60 दिन खुराक व गुलाबी सुंडी", "60 DAS feed & pink bollworm"),
                    detail = LocalizedText(
                        "एकरी ४ फेरोमोन सापळे लावून आठवड्याला पतंग मोजा. पात्या व फुलधारणेवेळी पाण्याचा ताण अजिबात पडू देऊ नका.",
                        "प्रति एकड़ 4 फेरोमोन ट्रैप लगाकर हर हफ्ते पतंगें गिनें। फूल आते समय पानी की कमी न होने दें।",
                        "Set up 4 pheromone traps/acre for pink bollworm monitoring; protect squares and flowers from moisture stress.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 45.0, mopKg = 20.0),
                    sprayGuide = LocalizedText(
                        "गुलाबी बोंड अळी: एकरी ४ फेरोमोन सापळे लावा; गरजेनुसार प्रोफेनोफॉस 50% EC — 30 मि.ली. / 15 लि. पंप",
                        "गुलाबी सुंडी: प्रति एकड़ 4 फेरोमोन ट्रैप लगाएं; ज़रूरत पर प्रोफेनोफॉस 50% EC — 30 मि.ली. / 15 ली. पंप",
                        "Pink bollworm: 4 pheromone traps/acre; if threshold crossed, Profenofos 50% EC 30 ml / 15L pump",
                    ),
                    waterRule = LocalizedText(
                        "फुलधारणेवेळी पाण्याचा ताण पडू देऊ नका",
                        "फूल आने पर पानी की कमी न होने दें",
                        "Critical irrigation window during square and flower set",
                    ),
                ),
                CropStage(
                    id = "c4",
                    fromDay = 91,
                    toDay = 130,
                    isSpray = true,
                    title = LocalizedText("बोंड पोसणे व लाल्या प्रतिबंध", "बोंड विकास व लाल पत्ता बचाव", "Boll fill & Laleya prevention"),
                    detail = LocalizedText(
                        "थंड ऑक्टोबर रात्रीत पाने लाल पडणे (लाल्या) ही मॅग्नेशियम व नत्राची कमतरता असते — बुरशीनाशक वाया घालवू नका.",
                        "ठंडी रातों में पत्ते लाल पड़ना (लाल पत्ता) मैग्नीशियम व नाइट्रोजन की कमी है — फफूंदनाशक पर पैसे न बहाएं।",
                        "Prevent Laleya leaf reddening during boll load and cool nights with MgSO₄ + Urea foliar sprays rather than fungicides.",
                    ),
                    dosePerAcre = StageDose(wsGradeLabel = "00:00:50", wsGradeKg = 10.0),
                    sprayGuide = LocalizedText(
                        "लाल्या प्रतिबंध (KVK जळगाव): मॅग्नेशियम सल्फेट (MgSO4) 150 ग्रॅम + युरिया 150 ग्रॅम / 15 लि. पंप (15 दिवसांनी 2 फवारण्या)",
                        "लाल पत्ता रोकथाम (KVK जलगांव): मैग्नीशियम सल्फेट 150 ग्राम + यूरिया 150 ग्राम / 15 ली. पंप (15 दिन पर 2 स्प्रे)",
                        "Laleya reddening shield (KVK Jalgaon): MgSO4 150 g + Urea 150 g per 15L pump (2 sprays, 15 days apart)",
                    ),
                    waterRule = LocalizedText(
                        "दर १२–१४ दिवसांनी हलके पाणी",
                        "हर 12–14 दिन में पानी",
                        "Irrigate every 12–14 days",
                    ),
                ),
                CropStage(
                    id = "c5",
                    fromDay = 131,
                    toDay = 160,
                    title = LocalizedText("वेचणी व फरदड टाळणे", "चुनाई व समय पर समाप्ति", "Clean picking & termination"),
                    detail = LocalizedText(
                        "कोरड्या सकाळी स्वच्छ कापसाची वेचणी करा. पुढच्या हंगामात गुलाबी बोंड अळी टाळण्यासाठी फरदड घेणे टाळा.",
                        "साफ सुबह सूखी कपास चुनें। अगली फसल को गुलाबी सुंडी से बचाने के लिए फरदड न लें।",
                        "Pick clean dry cotton in mornings; terminate crop on time instead of ratoon (fardad) to break pink bollworm cycle.",
                    ),
                    dosePerAcre = StageDose(
                        custom = LocalizedText(
                            "खते व पाणी बंद करा; गुलाबी बोंड अळीची साखळी तोडण्यासाठी फरदड (खोडवा) घेणे टाळा",
                            "खाद व पानी बंद करें; गुलाबी सुंडी चक्र तोड़ने के लिए फरदड न लें",
                            "Stop fertilizer & water; avoid ratoon (fardad) extension to break pink bollworm cycle",
                        ),
                    ),
                    waterRule = LocalizedText(
                        "पाणी कमी / बंद करा",
                        "पानी बंद करें",
                        "Stop irrigation for clean boll opening",
                    ),
                ),
            ),
        ),

        PlannerCrop.MAIZE to CropAgronomyProfile(
            crop = PlannerCrop.MAIZE,
            variety = LocalizedText(
                mr = "संकरित मका (Hybrid Maize)",
                hi = "हाइब्रिड मक्का",
                en = "Hybrid Maize",
            ),
            seasonNote = LocalizedText(
                mr = "ICAR-IIMR · ११० दिवस · झिंक + लष्करी अळी",
                hi = "ICAR-IIMR · 110 दिन · जिंक + फॉल आर्मीवर्म",
                en = "ICAR-IIMR · 110 days · Basal Zinc + FAW watch",
            ),
            expectedYieldQtlPerAcre = 28.0,
            baselineRatePerQtl = 2_250.0,
            stages = listOf(
                CropStage(
                    id = "m1",
                    fromDay = 0,
                    toDay = 20,
                    title = LocalizedText("पेरणी बेसल + झिंक सल्फेट", "बुवाई बेसल + जिंक सल्फेट", "Sowing basal + Zinc"),
                    detail = LocalizedText(
                        "कोवळ्या पानांवर पांढरे पट्टे टाळण्यासाठी शेणखतात मिसळून झिंक सल्फेट द्या व पहिले ३ आठवडे शेत तणमुक्त ठेवा.",
                        "नई पत्तियों पर सफेद धारियां रोकने हेतु गोबर खाद में मिलाकर जिंक सल्फेट दें और शुरुआती 3 हफ्ते निराई रखें।",
                        "Prevent white-band Zinc deficiency by applying Zinc Sulphate mixed with FYM; keep rows weed-free for 3 weeks.",
                    ),
                    dosePerAcre = StageDose(
                        compostTons = 3.0,
                        dapKg = 50.0,
                        mopKg = 30.0,
                        zincSulphateKg = 10.0,
                        cautionNote = LocalizedText(
                            "झिंक सल्फेट DAP मध्ये थेट न मिसळता शेणखतात मिसळून द्या",
                            "जिंक सल्फेट को DAP में सीधे न मिलाकर गोबर खाद के साथ दें",
                            "Do NOT mix Zinc Sulphate directly with DAP — mix with FYM/compost instead",
                        ),
                    ),
                    waterRule = LocalizedText(
                        "हल्का वाफसा राखा; ४८ तासांपेक्षा जास्त पाणी साचू देऊ नका",
                        "हल्की नमी बनाए रखें; जलभराव न होने दें",
                        "Keep lightly moist; drain standing water quickly",
                    ),
                ),
                CropStage(
                    id = "m2",
                    fromDay = 21,
                    toDay = 40,
                    isSpray = true,
                    title = LocalizedText("गुडघाभर वाढ व लष्करी अळी (FAW)", "घुटने तक बढ़वार व FAW बचाव", "Knee-high Urea & FAW check"),
                    detail = LocalizedText(
                        "२५–३० दिवसांनी युरियाचा पहिला हप्ता द्या. पोंग्यात अळीची विष्ठा दिसताच थेट पोंग्यात फवारणी करा.",
                        "25–30 दिन पर पहली यूरिया खुराक दें। पोंगे में बीट दिखते ही सीधे पोंगे में छिड़काव करें।",
                        "Apply 1st Urea bag at 25–30 DAS; inspect central leaf whorls closely for fall armyworm frass.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 45.0),
                    sprayGuide = LocalizedText(
                        "लष्करी अळी (FAW): इमामेक्टिन बेन्झोएट 5% SG — 7 ग्रॅम किंवा स्पिनोसॅड 45% SC — 5 मि.ली. / 15 लि. पंप थेट पोंग्यात फवारा",
                        "फॉल आर्मीवर्म (FAW): इमामेक्टिन बेंजोएट 5% SG — 7 ग्राम या स्पिनोसैड 45% SC — 5 मि.ली. / 15 ली. पंप सीधे पोंगे में डालें",
                        "Fall Armyworm: Emamectin Benzoate 5% SG 7 g or Spinosad 45% SC 5 ml per 15L pump directed into whorl",
                    ),
                    waterRule = LocalizedText(
                        "दर ८–१० दिवसांनी पाणी",
                        "हर 8–10 दिन में सिंचाई",
                        "Irrigate every 8–10 days",
                    ),
                ),
                CropStage(
                    id = "m3",
                    fromDay = 41,
                    toDay = 60,
                    title = LocalizedText("तुरा येण्यापूर्वी दुसरा युरिया व भर", "तुरा पूर्व दूसरा यूरिया व मिट्टी चढ़ाना", "Pre-tasseling Urea & earthing up"),
                    detail = LocalizedText(
                        "५०–५५ दिवसांनी युरियाचा दुसरा हप्ता देऊन झाडांच्या बुडाशी माती लावून (भर) घ्या जेणेकरून पीक वाऱ्याने पडणार नाही.",
                        "50–55 दिन पर दूसरी यूरिया खुराक देकर मिट्टी चढ़ाएं ताकि फसल हवा में न गिरे।",
                        "Side-dress 2nd Urea bag before tasseling and earth up rows so stalks resist wind lodging.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 45.0),
                    waterRule = LocalizedText(
                        "नियमित ओलावा ठेवा",
                        "नियमित नमी रखें",
                        "Steady soil moisture",
                    ),
                ),
                CropStage(
                    id = "m4",
                    fromDay = 61,
                    toDay = 88,
                    isSpray = true,
                    title = LocalizedText("तुरा, रेशीम व दाणे भरणे", "दाने भरने का समय", "Tasseling, silking & grain fill"),
                    detail = LocalizedText(
                        "हा सर्वात संवेदनशील टप्पा आहे — पाण्याचा ताण अजिबात पडू देऊ नका; यामुळे थेट उत्पन्नात वाढ होते.",
                        "यह सबसे संवेदनशील चरण है — पानी की कमी बिल्कुल न होने दें; पैदावार सीधी इसी पर निर्भर है।",
                        "Most moisture-critical stage — never miss irrigation during silking and grain fill.",
                    ),
                    dosePerAcre = StageDose(
                        custom = LocalizedText(
                            "जमिनीतून खत नको; दर ६–७ दिवसांनी पाणी अत्यावश्यक",
                            "मिट्टी में खाद नहीं; हर 6–7 दिन में सिंचाई अनिवार्य",
                            "No soil fertilizer; critical irrigation every 6–7 days",
                        ),
                    ),
                    sprayGuide = LocalizedText(
                        "दाणे भरण्यासाठी ऐच्छिक फवारणी: 00:52:34 किंवा 00:00:50 — 75 ग्रॅम / 15 लि. पंप",
                        "दाने भरने हेतु वैकल्पिक स्प्रे: 00:52:34 या 00:00:50 — 75 ग्राम / 15 ली. पंप",
                        "Optional grain-fill foliar: 00:52:34 or 00:00:50 @ 75 g per 15L pump",
                    ),
                    waterRule = LocalizedText(
                        "दर ६–७ दिवसांनी पाणी अत्यावश्यक",
                        "हर 6–7 दिन में पानी ज़रूरी",
                        "Water every 6–7 days",
                    ),
                ),
                CropStage(
                    id = "m5",
                    fromDay = 89,
                    toDay = 110,
                    title = LocalizedText("दाणे पक्व व काढणी", "पक्वता व कटाई", "Maturity & harvest"),
                    detail = LocalizedText(
                        "दाणे कडक व कणीसाचे आवरण पिवळसर झाल्यावर काढणी करून उन्हात चांगले वाळवा व मळणी करा.",
                        "दाने सख्त और छिलका पीला होने पर कटाई करके धूप में सुखाएं।",
                        "Harvest when kernels dent hard and husks dry; sun-dry cobs thoroughly before shelling.",
                    ),
                    dosePerAcre = StageDose(
                        custom = LocalizedText(
                            "खते व पाणी बंद करा; कणसे उन्हात चांगली वाळवा",
                            "खाद व पानी बंद करें; भुट्टे धूप में अच्छी तरह सुखाएं",
                            "Stop fertilizer & water; sun-dry cobs thoroughly before shelling",
                        ),
                    ),
                    waterRule = LocalizedText(
                        "पाणी बंद ठेवा",
                        "पानी बंद रखें",
                        "Stop irrigation",
                    ),
                ),
            ),
        ),
    )

    fun profileFor(crop: PlannerCrop): CropAgronomyProfile =
        profiles[crop] ?: profiles.getValue(PlannerCrop.BANANA)

    fun stagesFor(crop: PlannerCrop): List<CropStage> = profileFor(crop).stages

    fun expectedYieldPerAcre(crop: PlannerCrop): Double = profileFor(crop).expectedYieldQtlPerAcre

    fun baselineRatePerQtl(crop: PlannerCrop): Double = profileFor(crop).baselineRatePerQtl

    fun totalDurationDays(crop: PlannerCrop): Int =
        stagesFor(crop).lastOrNull()?.toDay ?: 120

    fun activeStageIndex(crop: PlannerCrop, ageDays: Int): Int {
        val stages = stagesFor(crop)
        if (stages.isEmpty()) return 0
        val idx = stages.indexOfFirst { ageDays in it.fromDay..it.toDay }
        return if (idx >= 0) idx else stages.lastIndex
    }

    fun activeStage(crop: PlannerCrop, ageDays: Int): CropStage {
        val stages = stagesFor(crop)
        return stages[activeStageIndex(crop, ageDays)]
    }

    fun defaultPlotName(crop: PlannerCrop, count: Int, lang: AppLanguage): String {
        val num = count + 1
        return when (crop) {
            PlannerCrop.BANANA -> LocalizedText("केळी #$num", "केला #$num", "Banana #$num").get(lang)
            PlannerCrop.ONION -> LocalizedText("कांदा #$num", "प्याज #$num", "Onion #$num").get(lang)
            PlannerCrop.TOMATO -> LocalizedText("टोमॅटो #$num", "टमाटर #$num", "Tomato #$num").get(lang)
            PlannerCrop.COTTON -> LocalizedText("कापूस #$num", "कपास #$num", "Cotton #$num").get(lang)
            PlannerCrop.MAIZE -> LocalizedText("मका #$num", "मक्का #$num", "Maize #$num").get(lang)
        }
    }
}
