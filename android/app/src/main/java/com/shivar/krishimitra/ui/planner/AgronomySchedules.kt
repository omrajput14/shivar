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
    val jalgaonHeritage: LocalizedText,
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
            jalgaonHeritage = LocalizedText(
                mr = "जळगाव (रावेर, यावल, चोपडा, भुसावळ) ही भारताची केळी राजधानी आहे. तापी-गिरणा नदीखोऱ्यातील खोल काळी कसदार जमीन व ठिबकमुळे G-9 केळी ३५–४२ किलोच्या निर्यातक्षम घडांसाठी प्रसिद्ध आहे.",
                hi = "जलगांव (रावेर, यावल, चोपडा, भुसावल) भारत की केला राजधानी है। तापी-गिरना की गहरी काली मिट्टी व ड्रिप सिंचाई से G-9 केला 35–42 किलो के निर्यात घड़ों के लिए प्रसिद्ध है।",
                en = "Jalgaon (Raver, Yawal, Chopda, Bhusawal) is India's Banana Capital. Deep Tapi-Girna Vertisols and inline drip produce 35–42 kg export-grade Grand Naine bunches.",
            ),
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
            jalgaonHeritage = LocalizedText(
                mr = "चाळीसगाव, पाचोरा व नाशिक-लासलगाव बाजारपट्ट्यात लाल व रांगडा कांदा हे प्रमुख नगदी पीक आहे. गंधक (Sulphur) व ४५ व्या दिवशी नत्रबंदीमुळे कांदा चाळीत दीर्घकाळ टिकतो.",
                hi = "चालीसगांव, पाचोरा व लासलगांव बेल्ट में लाल व रांगड़ा प्याज प्रमुख नकदी फसल है। सल्फर व 45 दिन पर यूरिया बंद रखने से प्याज भंडारण में लंबा टिकता है।",
                en = "Red and Rangda onion drives cash income across the Chalisgaon–Pachora–Lasalgaon corridor. Sulphur plus strict Day-45 N cutoff maximize storage life.",
            ),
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
            jalgaonHeritage = LocalizedText(
                mr = "वाडे-चाळीसगाव, जामनेर व जळगाव परिसरात ठिबक व सिल्व्हर-ब्लॅक मल्चिंगवरील टोमॅटो घेतले जाते. कॅल्शियम-बोरॉन व कीटक-विषाणू नियंत्रणामुळे एका एकरातून ११०+ क्विंटल तोडे मिळतात.",
                hi = "वाडे-चालीसगांव, जामनेर व जलगांव में ड्रिप व मल्चिंग पर हाइब्रिड टमाटर उगाया जाता है। कैल्शियम-बोरॉन व कीट प्रबंधन से 110+ क्विंटल/एकड़ उपज मिलती है।",
                en = "Drip-and-mulch hybrid tomato offers multi-pick cash flow across Chalisgaon and Jamner. Calcium-Boron and whitefly IPM prevent BER and leaf curl.",
            ),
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
            jalgaonHeritage = LocalizedText(
                mr = "जळगाव व खानदेशचा कापूस 'पांढरे सोने' म्हणून ओळखला जातो. जळगाव, अमळनेर, पाचोरा, पारोळा व जामनेर बाजारपेठांमध्ये मोठ्या प्रमाणात कापूस आवक होते; लाल्या व आकस्मिक मरवर लक्ष ठेवणे गरजेचे आहे.",
                hi = "जलगांव व खानदेश का कपास 'सफेद सोना' कहलाता है। अमलनेर, पाचोरा, पारोला व जामनेर की मंडियों में बड़ी आवक होती है; लाल पत्ता व पैराविल्ट से बचाव महत्वपूर्ण है।",
                en = "Khandesh cotton — Jalgaon's historic 'White Gold' — anchors APMC trade in Amalner, Pachora, Parola, and Jamner. Managing Laleya and Parawilt secures boll yield.",
            ),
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
            jalgaonHeritage = LocalizedText(
                mr = "चाळीसगाव, भडगाव, अमळनेर व पाचोरा तालुक्यांत खरीप व रब्बी संकरित मका वेगाने वाढला आहे. पोल्ट्री व स्टार्च उद्योगासाठी मागणी मोठी असून झिंक सल्फेट व लष्करी अळी व्यवस्थापन महत्त्वाचे आहे.",
                hi = "चालीसगांव, भडगांव, अमलनेर व पाचोरा में हाइब्रिड मक्का प्रमुख फसल बन चुकी है। पोल्ट्री व स्टार्च उद्योग की मांग हेतु जिंक व FAW नियंत्रण आवश्यक है।",
                en = "Fast-growing Kharif/Rabi grain crop across Chalisgaon, Bhadgaon, Amalner, and Pachora serving poultry and starch buyers; basal Zinc and FAW scouting are decisive.",
            ),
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

        PlannerCrop.BAJRA to CropAgronomyProfile(
            crop = PlannerCrop.BAJRA,
            variety = LocalizedText(
                mr = "धनशक्ती / आदिशक्ती बाजरी",
                hi = "धनशक्ति / आदिशक्ति बाजरा",
                en = "Dhanshakti / Adishakti Bajra",
            ),
            seasonNote = LocalizedText(
                mr = "MPKV / ICRISAT · ९० दिवस · गोसावी बचाव",
                hi = "MPKV / ICRISAT · 90 दिन · गोसावी बचाव",
                en = "MPKV / ICRISAT · 90 days · Drought-hardy millet",
            ),
            expectedYieldQtlPerAcre = 14.0,
            baselineRatePerQtl = 2_450.0,
            jalgaonHeritage = LocalizedText(
                mr = "चाळीसगाव, अमळनेर, पारोळा व भडगावच्या हलक्या जमिनीतील पारंपरिक कोरडवाहू पीक. लोह-झिंक समृद्ध 'धनशक्ती' वाण कमी पावसातही उत्तम धान्य व पौष्टिक चारा देते.",
                hi = "चालीसगांव, अमलनेर, पारोला व भडगांव की हल्की मिट्टी की प्रमुख सूखा-सहिष्णु फसल। आयरन युक्त 'धनशक्ति' कम बारिश में भी बढ़िया दाना व चारा देती है।",
                en = "Historic drought-hardy staple of Chalisgaon, Amalner, Parola, and Bhadgaon. Biofortified Dhanshakti thrives on light soils in 80–90 days.",
            ),
            stages = listOf(
                CropStage(
                    id = "bj1", fromDay = 0, toDay = 15,
                    title = LocalizedText("बीजप्रक्रिया व पेरणी बेसल", "बीजोपचार व बुवाई बेसल", "Brine test, seed dress & basal"),
                    detail = LocalizedText(
                        "२०% मिठाच्या पाण्याने अर्गट बियाणे काढा; मेटॅलॅक्सिल ३५% WS (६ ग्रॅम/किलो) व अ‍ॅझोस्पिरिलम लावून पेरणी करा.",
                        "20% नमक घोल से अरगट दाने निकालें; मेटालेक्सिल 35% WS (6 ग्राम/किलो) व एजोस्पिरिलम लगाकर बुवाई करें।",
                        "Float seed in 20% brine to skim Ergot; dress with Metalaxyl 35% WS (6 g/kg) + Azospirillum and sow basal NPK.",
                    ),
                    dosePerAcre = StageDose(dapKg = 25.0, ureaKg = 20.0, zincSulphateKg = 6.0),
                    waterRule = LocalizedText("पेरणीवेळी वाफसा पुरेसा ठेवा", "बुवाई के समय हल्की नमी रखें", "Ensure even germination moisture"),
                ),
                CropStage(
                    id = "bj2", fromDay = 16, toDay = 32, isSpray = true,
                    title = LocalizedText("विरळणी, कोळपणी व युरिया हप्ता", "विरलन, गुड़ाई व यूरिया खुराक", "Thinning & tillering Urea"),
                    detail = LocalizedText(
                        "एकरी निरोगी रोपांची संख्या राखा व खोडमाशी दिसल्यास निंबोळी तेल फवारा. पावसानंतर दुसरा युरिया हप्ता द्या.",
                        "स्वस्थ पौधों की संख्या रखें और तना मक्खी दिखने पर नीम तेल स्प्रे करें। दूसरी यूरिया खुराक दें।",
                        "Thin to healthy spacing, intercultivate weeds, and apply tillering Urea split; scout for shoot fly deadhearts.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 22.0),
                    sprayGuide = LocalizedText(
                        "खोडमाशीसाठी: निंबोळी तेल 1500 PPM — 45 मि.ली. / 15 लि. पंप (सकाळी/संध्याकाळी)",
                        "तना मक्खी हेतु: नीम तेल 1500 PPM — 45 मि.ली. / 15 ली. पंप",
                        "Shoot fly prevention: Neem Oil 1500 PPM 45 ml per 15L pump",
                    ),
                    waterRule = LocalizedText("ताण पडल्यास हलके पाणी द्या", "सूखा होने पर हल्की सिंचाई दें", "Protective light irrigation if dry"),
                ),
                CropStage(
                    id = "bj3", fromDay = 33, toDay = 52, isSpray = true,
                    title = LocalizedText("पोटरी अवस्था व गोसावी/अर्गट पाहणी", "गभोट अवस्था व गोसावी जांच", "Boot stage & Gosavi/Ergot watch"),
                    detail = LocalizedText(
                        "गोसावीची (हिरवी पाने आलेली) झाडे उपटून टाका; ढगाळ हवामानात अर्गट बचावासाठी संरक्षणात्मक फवारणी घ्या.",
                        "गोसावी प्रभावित पौधे उखाड़कर नष्ट करें; नमी में अरगट बचाव हेतु स्प्रे करें।",
                        "Rogue out green-ear Gosavi plants; apply preventive fungicide in humid weather before flowering.",
                    ),
                    sprayGuide = LocalizedText(
                        "गोसावी/अर्गट/तांबेरा: मॅन्कोझेब 75% WP — 37 ग्रॅम / 15 लि. पंप (किंवा प्रोपिकोनाझोल 15 मि.ली.)",
                        "गोसावी/रतुआ हेतु: मैंकोज़ेब 75% WP — 37 ग्राम / 15 ली. पंप",
                        "Preventive Ergot/Rust: Mancozeb 75% WP 37 g (or Propiconazole 15 ml) per 15L pump",
                    ),
                    waterRule = LocalizedText("पोटरी अवस्थेत ओलावा अत्यावश्यक", "गभोट अवस्था में नमी ज़रूरी", "Critical boot-stage moisture"),
                ),
                CropStage(
                    id = "bj4", fromDay = 53, toDay = 74,
                    title = LocalizedText("फुलोरा व दाणे भरणे", "फूल व दाना भराव", "Flowering & grain fill"),
                    detail = LocalizedText(
                        "कणसात दाणे टपोरे भरण्यासाठी व उन्हाचा ताण सहन करण्यासाठी पाण्याची एक संरक्षित पाळी व विद्राव्य फवारणी द्या.",
                        "दाना भारी होने व सूखा सहने हेतु संरक्षित सिंचाई व घुलनशील स्प्रे करें।",
                        "Support bold grain weight during flowering/milking with a drought-rescue foliar feed.",
                    ),
                    dosePerAcre = StageDose(wsGradeLabel = "00:52:34", wsGradeKg = 1.0),
                    sprayGuide = LocalizedText(
                        "दाणे भरण्यासाठी: 00:52:34 — 75 ग्रॅम / 15 लि. पंप (किंवा 13:00:45 — 150 ग्रॅम)",
                        "दाना भराव: 00:52:34 — 75 ग्राम / 15 ली. पंप",
                        "Grain fill rescue: 00:52:34 @ 75 g per 15L pump",
                    ),
                    waterRule = LocalizedText("दाणे दुधात असताना संरक्षित पाणी", "दाना दूध अवस्था में पानी दें", "Water once at milky grain stage"),
                ),
                CropStage(
                    id = "bj5", fromDay = 75, toDay = 90,
                    title = LocalizedText("काढणी व मळणी", "कटाई व गहाई", "Harvest & drying"),
                    detail = LocalizedText(
                        "दाणे कडक झाल्यावर कणसे कापून उन्हात वाळवा व जळगाव/चाळीसगाव/अमळनेर भाव तपासून विक्री करा.",
                        "दाने सख्त होने पर कटाई करें व जलगांव/चालीसगांव/अमलनेर भाव देखकर बेचें।",
                        "Harvest mature earheads, sun-dry to ~12% moisture, and compare Jalgaon APMC prices.",
                    ),
                    waterRule = LocalizedText("पाणी बंद करा", "सिंचाई बंद रखें", "Stop watering"),
                ),
            ),
        ),

        PlannerCrop.JOWAR to CropAgronomyProfile(
            crop = PlannerCrop.JOWAR,
            variety = LocalizedText(
                mr = "खानदेश दादर / मालदांडी M-35-1",
                hi = "खानदेश दादर / मालदांडी M-35-1",
                en = "Khandesh Dadar / Maldandi M-35-1",
            ),
            seasonNote = LocalizedText(
                mr = "ICAR-IIMR / MPKV · ११५ दिवस · मोत्यासारखी दादर",
                hi = "ICAR-IIMR / MPKV · 115 दिन · दादर ज्वार",
                en = "ICAR-IIMR / MPKV · 115 days · Conserved moisture",
            ),
            expectedYieldQtlPerAcre = 12.0,
            baselineRatePerQtl = 3_150.0,
            jalgaonHeritage = LocalizedText(
                mr = "चोपडा, अमळनेर, धरणगाव व चाळीसगावची मोत्यासारखी पांढरी 'दादर' ज्वारी महाराष्ट्रभर प्रसिद्ध आहे. काळ्या मातीतील ओलाव्यावर गोड भाकरीसाठी उच्च दर्जाचे दाणे व पौष्टिक कडबा मिळतो.",
                hi = "चोपडा, अमलनेर, धरणगांव व चालीसगांव की मोती जैसी सफेद 'दादर' ज्वार पूरे महाराष्ट्र में प्रसिद्ध है। यह काली मिट्टी की नमी पर उत्तम दाना व कड़बा देती है।",
                en = "Pearly-white Khandesh Dadar Jowar from Chopda, Amalner, Dharangaon, and Chalisgaon is prized statewide for sweet grain and nutritious fodder.",
            ),
            stages = listOf(
                CropStage(
                    id = "jw1", fromDay = 0, toDay = 18,
                    title = LocalizedText("काणी बीजप्रक्रिया व पेरणी बेसल", "कानी बीजोपचार व बुवाई बेसल", "Smut seed dress & basal"),
                    detail = LocalizedText(
                        "गंधक ८०% WP (४ ग्रॅम/किलो) बीजप्रक्रिया करून पेरणी करा; उशिरा पेरणीत खोडमाशीसाठी इमिडाक्लोप्रिड बीजप्रक्रिया जोडा.",
                        "सल्फर 80% WP (4 ग्राम/किलो) से बीजोपचार करें; देर से बुवाई में इमिडाक्लोप्रिड बीजोपचार करें।",
                        "Dress seed with Sulphur 80% WP (4 g/kg) against Grain Smut and apply basal DAP + Urea.",
                    ),
                    dosePerAcre = StageDose(dapKg = 35.0, ureaKg = 22.0),
                    waterRule = LocalizedText("काळ्या मातीतील वाफशावर पेरणी", "काली मिट्टी की नमी पर बुवाई", "Sow into conserved moisture"),
                ),
                CropStage(
                    id = "jw2", fromDay = 19, toDay = 40, isSpray = true,
                    title = LocalizedText("कोळपणी व खोडमाशी नियंत्रण", "गुड़ाई व तना मक्खी नियंत्रण", "Crack-closing hoeing & shoot fly"),
                    detail = LocalizedText(
                        "मातीतील भेगा बुजवून ओलावा वाचवण्यासाठी कोळपणी करा व ३०–३५ दिवसांनी पहिले संरक्षित पाणी द्या.",
                        "मिट्टी की दरारें बंद करने हेतु गुड़ाई करें और 30–35 दिन पर पहली संरक्षित सिंचाई दें।",
                        "Hoe to conserve Vertisol moisture and provide the critical 30–35 DAS jointing watering.",
                    ),
                    sprayGuide = LocalizedText(
                        "खोडकिडा/खोडमाशी: क्लोरॅन्ट्रानिलीप्रोल 18.5% SC — 4.5 मि.ली. / 15 लि. पंप (पोंग्यात)",
                        "तना छेदक: क्लोरेंट्रानिलिप्रोल 18.5% SC — 4.5 मि.ली. / 15 ली. पंप",
                        "Stem borer/deadheart: Chlorantraniliprole 18.5% SC 4.5 ml per 15L pump",
                    ),
                    waterRule = LocalizedText("३०–३५ दिवसांनी संरक्षित पाणी", "30–35 दिन पर संरक्षित सिंचाई", "Protective irrigation at 30–35 DAS"),
                ),
                CropStage(
                    id = "jw3", fromDay = 41, toDay = 65,
                    title = LocalizedText("पोटरी अवस्था (पाण्याची महत्त्वाची वेळ)", "गभोट अवस्था (मुख्य सिंचाई)", "Boot stage protective water"),
                    detail = LocalizedText(
                        "५५–६० दिवसांनी दुसरे संरक्षित पाणी दिल्यास कणसाची लांबी व दाण्यांची संख्या लक्षणीय वाढते.",
                        "55–60 दिन पर दूसरी संरक्षित सिंचाई देने से बाली लंबी व भरी आती है।",
                        "The 55–60 DAS boot-stage watering delivers the biggest grain-yield lift in Dadar Jowar.",
                    ),
                    dosePerAcre = StageDose(wsGradeLabel = "00:52:34", wsGradeKg = 1.0),
                    sprayGuide = LocalizedText(
                        "पोटरी फवारणी: 00:52:34 — 75 ग्रॅम / 15 लि. पंप",
                        "गभोट स्प्रे: 00:52:34 — 75 ग्राम / 15 ली. पंप",
                        "Panicle initiation spray: 00:52:34 @ 75 g per 15L pump",
                    ),
                    waterRule = LocalizedText("५५–६० दिवसांनी नक्की पाणी द्या", "55–60 दिन पर सिंचाई ज़रूर दें", "Mandatory boot watering at 55–60 DAS"),
                ),
                CropStage(
                    id = "jw4", fromDay = 66, toDay = 92,
                    title = LocalizedText("फुलोरा व दाणे भरणे", "फूल व दाना भराव", "Grain filling & bird watch"),
                    detail = LocalizedText(
                        "चमकदार पांढऱ्या दाण्यांसाठी पावसाचा भिजवारा व पक्ष्यांचा त्रास टाळण्याचे नियोजन ठेवा.",
                        "चमकदार दादर दाने हेतु पक्षियों से बचाव व हल्की नमी बनाए रखें।",
                        "Keep soil from cracking severely during grain filling and guard ripening heads from birds.",
                    ),
                    waterRule = LocalizedText("जमीन भेगाळू नये म्हणून ओलावा ठेवा", "हल्की नमी बनाए रखें", "Maintain mild moisture"),
                ),
                CropStage(
                    id = "jw5", fromDay = 93, toDay = 115,
                    title = LocalizedText("काढणी व कडबा साठवण", "कटाई व कड़बा संग्रह", "Harvest & kadba storage"),
                    detail = LocalizedText(
                        "कणसे वाळवून मळणी करा व चोपडा/अमळनेर/जळगाव बाजारात दादरचे दर तपासून विक्री करा.",
                        "बाली सूखने पर गहाई करें व चोपडा/अमलनेर/जलगांव मंडी भाव देखें।",
                        "Harvest dry heads for bright grain and cure kadba fodder properly.",
                    ),
                    waterRule = LocalizedText("पाणी बंद करा", "पानी बंद रखें", "Stop irrigation"),
                ),
            ),
        ),

        PlannerCrop.SOYBEAN to CropAgronomyProfile(
            crop = PlannerCrop.SOYBEAN,
            variety = LocalizedText(
                mr = "फुले संगम (KDS-726) / JS-335",
                hi = "फुले संगम (KDS-726) / JS-335",
                en = "Phule Sangam (KDS-726) / JS-335",
            ),
            seasonNote = LocalizedText(
                mr = "ICAR-IISR / MPKV · १०० दिवस · BBF + FIR",
                hi = "ICAR-IISR / MPKV · 100 दिन · BBF + FIR",
                en = "ICAR-IISR / MPKV · 100 days · BBF + Sulphur",
            ),
            expectedYieldQtlPerAcre = 11.0,
            baselineRatePerQtl = 4_450.0,
            jalgaonHeritage = LocalizedText(
                mr = "जामनेर, पाचोरा, भडगाव व चाळीसगावमध्ये कापसाला सक्षम पर्याय म्हणून सोयाबीन रूजले आहे. BBF गादीवाफा व FIR बीजप्रक्रियेने हरभरा/गव्हासाठी जमीनही कसदार राहते.",
                hi = "जामनेर, पाचोरा, भडगांव व चालीसगांव में सोयाबीन प्रमुख खरीफ दलहन-तिलहन है। BBF व FIR बीजोपचार से अगली रबी फसल भी बेहतर होती है।",
                en = "Major Kharif rotation across Jamner, Pachora, Bhadgaon, and Chalisgaon; BBF furrows + FIR seed dressing boost yields and enrich soil for Rabi Gram/Wheat.",
            ),
            stages = listOf(
                CropStage(
                    id = "sb1", fromDay = 0, toDay = 15,
                    title = LocalizedText("FIR बीजप्रक्रिया व BBF पेरणी", "FIR बीजोपचार व BBF बुवाई", "FIR seed dress & BBF sowing"),
                    detail = LocalizedText(
                        "प्रथम बुरशीनाशक → कीटकनाशक → शेवटी रायझोबियम+PSB लावून ३–४ सें.मी. खोलीवर पेरणी करा. बेसलमध्ये गंधक नक्की द्या.",
                        "पहले फफूंदनाशक → कीटनाशक → अंत में राइजोबियम+PSB लगाकर 3–4 सेमी गहरा बोएं और सल्फर दें।",
                        "Use FIR seed sequence (Fungicide → Insecticide → Rhizobium+PSB) with basal SSP and Bentonite Sulphur.",
                    ),
                    dosePerAcre = StageDose(sspKg = 100.0, sulphurKg = 10.0),
                    waterRule = LocalizedText("BBF सरीतून पावसाचे पाणी साठवा", "BBF नालियों में नमी बचाएं", "BBF conserves rain & drains excess"),
                ),
                CropStage(
                    id = "sb2", fromDay = 16, toDay = 35, isSpray = true,
                    title = LocalizedText("सापळे, खोडमाशी व पिवळा मोझॅक पाहणी", "ट्रैप, तना मक्खी व पीला मोज़ेक जांच", "Traps, stem fly & YMV watch"),
                    detail = LocalizedText(
                        "एकरी १० पिवळे सापळे लावा; पिवळी मोझॅक झाडे उपटून नष्ट करा व वेळेवर तण काढा.",
                        "प्रति एकड़ 10 पीले ट्रैप लगाएं; पीला मोज़ेक पौधे उखाड़ें व निराई करें।",
                        "Place 10 yellow sticky traps/acre, rogue Yellow Mosaic plants immediately, and keep early weeds clear.",
                    ),
                    sprayGuide = LocalizedText(
                        "उंटअळी/चक्रीभुंगा: क्लोरॅन्ट्रानिलीप्रोल 18.5% SC — 4.5 मि.ली. किंवा इमामेक्टिन 5% SG — 6 ग्रॅम / 15 लि. पंप",
                        "सेमीलूपर/चक्रभृंग: क्लोरेंट्रानिलिप्रोल 18.5% SC — 4.5 मि.ली. / 15 ली. पंप",
                        "Defoliators/stem fly: Chlorantraniliprole 18.5% SC 4.5 ml / 15L pump",
                    ),
                    waterRule = LocalizedText("अतिरिक्त पावसाच्या पाण्याचा निचरा ठेवा", "अतिरिक्त पानी की निकासी रखें", "Keep drainage furrows clear"),
                ),
                CropStage(
                    id = "sb3", fromDay = 36, toDay = 55, isSpray = true,
                    title = LocalizedText("फुलोरा व तांबेरा/चक्रीभुंगा बचाव", "फूल व रतुआ/चक्रभृंग बचाव", "Flowering & rust protection"),
                    detail = LocalizedText(
                        "पानांच्या खाली तांबेरा व फांदीवर दोन खाचा (चक्रीभुंगा) तपासा; युरिया वरून अजिबात टाकू नका.",
                        "पत्तों के नीचे रतुआ व चक्रभृंग जांचें; फूल अवस्था में यूरिया न डालें।",
                        "Scout leaf undersides for reddish rust pustules and avoid late Urea (inhibits Rhizobium nodules).",
                    ),
                    sprayGuide = LocalizedText(
                        "तांबेरा दिसल्यास: टेब्युकोनाझोल 25.9% EC — 15 मि.ली. / 15 लि. पंप (किंवा प्रोपिकोनाझोल)",
                        "रतुआ हेतु: टेब्यूकोनाज़ोल 25.9% EC — 15 मि.ली. / 15 ली. पंप",
                        "Soybean rust: Tebuconazole 25.9% EC 15 ml per 15L pump",
                    ),
                    waterRule = LocalizedText("पावसाचा खंड पडल्यास संरक्षित पाणी", "सूखा रहने पर हल्की सिंचाई", "One protective watering in dry spell"),
                ),
                CropStage(
                    id = "sb4", fromDay = 56, toDay = 82,
                    title = LocalizedText("शेंगा भरणे (००:५२:३४ फवारणी)", "फली भराव (00:52:34 स्प्रे)", "Pod filling nutrition"),
                    detail = LocalizedText(
                        "शेंगांत दाणे टपोरे व वजनदार भरण्यासाठी ००:५२:३४ ची फवारणी करा व पक्षीथांबे ठेवा.",
                        "फलियों में दाना वजनदार भरने हेतु 00:52:34 स्प्रे करें।",
                        "Foliar 00:52:34 at early pod fill lifts seed density and yield cleanly.",
                    ),
                    dosePerAcre = StageDose(wsGradeLabel = "00:52:34", wsGradeKg = 1.0),
                    sprayGuide = LocalizedText(
                        "शेंगा पोसण्यासाठी: 00:52:34 — 75 ग्रॅम / 15 लि. पंप",
                        "फली भराव: 00:52:34 — 75 ग्राम / 15 ली. पंप",
                        "Pod fill spray: 00:52:34 @ 75 g per 15L pump",
                    ),
                    waterRule = LocalizedText("शेंगा भरताना पाण्याचा ताण टाळा", "फली भराव में नमी बचाएं", "Avoid severe drought at pod fill"),
                ),
                CropStage(
                    id = "sb5", fromDay = 83, toDay = 100,
                    title = LocalizedText("तडकण्यापूर्वी वेळेत काढणी", "चटकने से पहले कटाई", "Timely harvest before shatter"),
                    detail = LocalizedText(
                        "शेंगा पिवळसर-तपकिरी होताच सकाळच्या ओलसर वेळेत काढणी करा; जळगाव/पाचोरा/जामनेर भाव तपासा.",
                        "फलियां भूरे रंग की होते ही सुबह काटें; जलगांव/पाचोरा भाव देखें।",
                        "Cut early morning when pods turn golden-brown (~13% moisture) to avoid pod shattering.",
                    ),
                    waterRule = LocalizedText("पाणी बंद ठेवा", "पानी बंद रखें", "Stop watering"),
                ),
            ),
        ),

        PlannerCrop.GRAM to CropAgronomyProfile(
            crop = PlannerCrop.GRAM,
            variety = LocalizedText(
                mr = "दिग्विजय / फुले विक्रम हरभरा",
                hi = "दिग्विजय / फुले विक्रम चना",
                en = "Digvijay / Phule Vikram Gram",
            ),
            seasonNote = LocalizedText(
                mr = "ICAR-IIPR / MPKV · १०५ दिवस · शेंडा खुडणे",
                hi = "ICAR-IIPR / MPKV · 105 दिन · निपिंग",
                en = "ICAR-IIPR / MPKV · 105 days · 35-DAS nipping",
            ),
            expectedYieldQtlPerAcre = 10.0,
            baselineRatePerQtl = 5_850.0,
            jalgaonHeritage = LocalizedText(
                mr = "कापूस व सोयाबीननंतर जळगाव जिल्ह्यातील शेतकऱ्यांचे विश्वासार्ह रब्बी कडधान्य. ३५ दिवसांनी शेंडा खुडणे व फुलोऱ्यात जास्त पाणी टाळल्याने उत्कृष्ट उतारा मिळतो.",
                hi = "कपास व सोयाबीन के बाद जलगांव की भरोसेमंद रबी दलहन फसल। 35 दिन पर निपिंग व फूल में कम पानी से बढ़िया उपज मिलती है।",
                en = "Jalgaon's cornerstone Rabi pulse rotated after Cotton/Soybean. 35-DAS nipping and avoiding flood irrigation at flowering protect pod set.",
            ),
            stages = listOf(
                CropStage(
                    id = "gr1", fromDay = 0, toDay = 20,
                    title = LocalizedText("मर-प्रतिबंध बीजप्रक्रिया व पेरणी", "उकठा रोधी बीजोपचार व बुवाई", "Wilt-safe seed dress & sowing"),
                    detail = LocalizedText(
                        "ट्रायकोडर्मा (५ ग्रॅम) + रायझोबियम (२५ ग्रॅम/किलो) लावून पेरणी करा आणि बेसल DAP द्या.",
                        "ट्राइकोडर्मा (5 ग्राम) + राइजोबियम (25 ग्राम/किलो) लगाकर बोएं व बेसल DAP दें।",
                        "Coat seed with Trichoderma viride + Rhizobium to suppress Fusarium wilt and nodulate roots.",
                    ),
                    dosePerAcre = StageDose(dapKg = 40.0),
                    waterRule = LocalizedText("वाफशावर पेरणी करा", "सही नमी पर बुवाई करें", "Sow in adequate soil moisture"),
                ),
                CropStage(
                    id = "gr2", fromDay = 21, toDay = 38,
                    title = LocalizedText("३५ दिवसांनी शेंडा खुडणे व फांद्यांचे पाणी", "35 दिन पर निपिंग व पहली सिंचाई", "35-DAS nipping & 1st irrigation"),
                    detail = LocalizedText(
                        "फुले येण्यापूर्वी वरचा २–३ सें.मी. कोवळा शेंडा खुडा व १९:१९:१९ फवारा; यानंतर पहिले हलके पाणी द्या.",
                        "फूल आने से पहले ऊपर की 2–3 सेमी कोंपल तोड़ें व 19:19:19 स्प्रे करें; पहली हल्की सिंचाई दें।",
                        "Nip top 2–3 cm shoots at 30–35 DAS to double fruiting branches; apply 19:19:19 foliar + first light watering.",
                    ),
                    dosePerAcre = StageDose(wsGradeLabel = "19:19:19", wsGradeKg = 1.0),
                    sprayGuide = LocalizedText(
                        "फुटव्यांसाठी: 19:19:19 — 75 ग्रॅम / 15 लि. पंप",
                        "शाखा वृद्धि हेतु: 19:19:19 — 75 ग्राम / 15 ली. पंप",
                        "Branching booster: 19:19:19 @ 75 g per 15L pump",
                    ),
                    waterRule = LocalizedText("३०–३५ दिवसांनी हलके पाणी (पाणी साचू देऊ नका)", "30–35 दिन पर हल्की सिंचाई", "Light irrigation at 30–35 DAS"),
                ),
                CropStage(
                    id = "gr3", fromDay = 39, toDay = 55, isSpray = true,
                    title = LocalizedText("फुलोरा व घाटे अळी सापळे", "फूल व फली छेदक ट्रैप", "Flowering & pod borer traps"),
                    detail = LocalizedText(
                        "एकरी ४ कामगंध सापळे व १० पक्षीथांबे लावा. ऐन फुलोऱ्यात जास्त पाणी अजिबात देऊ नका — फुले गळतात!",
                        "4 फेरोमोन ट्रैप व 10 बर्ड पर्च/एकड़ लगाएं। पूर्ण फूल अवस्था में पानी बिल्कुल न दें।",
                        "Do NOT flood-irrigate during peak flowering. Deploy 4 pheromone traps & 10 bird perches/acre.",
                    ),
                    sprayGuide = LocalizedText(
                        "घाटे अळी (दिसताच): इमामेक्टिन बेंझोएट 5% SG — 6 ग्रॅम / 15 लि. पंप (किंवा क्लोरॅन्ट्रानिलीप्रोल 4.5 मि.ली.)",
                        "फली छेदक हेतु: इमामेक्टिन बेंजोएट 5% SG — 6 ग्राम / 15 ली. पंप",
                        "Pod borer ETL: Emamectin Benzoate 5% SG 6 g per 15L pump",
                    ),
                    waterRule = LocalizedText("ऐन फुलोऱ्यात पाणी टाळा", "पूर्ण फूल में सिंचाई टालें", "Avoid watering at peak bloom"),
                ),
                CropStage(
                    id = "gr4", fromDay = 56, toDay = 82,
                    title = LocalizedText("घाटे भरणे (दुसरे पाणी + ००:५२:३४)", "फली भराव (दूसरी सिंचाई)", "Pod fill watering & 00:52:34"),
                    detail = LocalizedText(
                        "घाटे लागल्यावर शेवटचे हलके पाणी आणि ००:५२:३४ फवारणी दिल्यास दाणा टपोरा व वजनदार होतो.",
                        "फलियां बनने पर अंतिम हल्की सिंचाई व 00:52:34 स्प्रे से दाना भारी होता है।",
                        "Give second light irrigation at pod setting with 00:52:34 foliar spray for bold grain.",
                    ),
                    dosePerAcre = StageDose(wsGradeLabel = "00:52:34", wsGradeKg = 1.0),
                    sprayGuide = LocalizedText(
                        "घाटे भरणे: 00:52:34 — 75 ग्रॅम / 15 लि. पंप",
                        "फली भराव: 00:52:34 — 75 ग्राम / 15 ली. पंप",
                        "Pod fill: 00:52:34 @ 75 g per 15L pump",
                    ),
                    waterRule = LocalizedText("५५–६० दिवसांनी हलके पाणी", "55–60 दिन पर हल्की सिंचाई", "Second light irrigation at 55–60 DAS"),
                ),
                CropStage(
                    id = "gr5", fromDay = 83, toDay = 105,
                    title = LocalizedText("काढणी व बाजारभाव तुलना", "कटाई व मंडी तुलना", "Harvest & rate check"),
                    detail = LocalizedText(
                        "झाडे सोनेरी-तपकिरी होताच काढणी करून उन्हात वाळवा व जळगाव/अमळनेर/पाचोरा दर तपासा.",
                        "पौधे सुनहरे होने पर काटें और जलगांव/अमलनेर मंडी भाव देखें।",
                        "Harvest when pods rattle golden-brown; dry well before taking to Jalgaon APMC.",
                    ),
                    waterRule = LocalizedText("पाणी बंद करा", "सिंचाई बंद रखें", "Stop watering"),
                ),
            ),
        ),

        PlannerCrop.WHEAT to CropAgronomyProfile(
            crop = PlannerCrop.WHEAT,
            variety = LocalizedText(
                mr = "फुले समाधान / लोकवन (Lok-1) गहू",
                hi = "फुले समाधान / लोकवन (Lok-1) गेहूं",
                en = "Phule Samadhan / Lok-1 Wheat",
            ),
            seasonNote = LocalizedText(
                mr = "ICAR-IIWBR / निफाड · ११५ दिवस · २१-दिवस CRI पाणी",
                hi = "ICAR-IIWBR / निफाड · 115 दिन · 21-दिन CRI सिंचाई",
                en = "ICAR-IIWBR / Niphad · 115 days · Mandatory 21-DAS CRI",
            ),
            expectedYieldQtlPerAcre = 18.0,
            baselineRatePerQtl = 2_850.0,
            jalgaonHeritage = LocalizedText(
                mr = "तापी व गिरणा नदीखोऱ्यातील बागायती गव्हासाठी लोकवन (Lok-1) व फुले समाधान वाण लोकप्रिय आहेत. १–२० नोव्हेंबरची पेरणी व २१ व्या दिवशीचे मुकुट मुळांचे पाणी उतारा ठरवते.",
                hi = "तापी व गिरना सिंचाई पट्टी में लोकवन (Lok-1) व फुले समाधान लोकप्रिय हैं। 1–20 नवंबर की बुवाई व 21वें दिन की CRI सिंचाई उपज तय करती है।",
                en = "Along the Tapi–Girna irrigation belt, Lok-1 and Phule Samadhan hit 16–20 qtl/acre when sown Nov 1–20 with the mandatory 21-DAS CRI irrigation.",
            ),
            stages = listOf(
                CropStage(
                    id = "wh1", fromDay = 0, toDay = 18,
                    title = LocalizedText("नोव्हेंबर पेरणी व बेसल + झिंक", "नवंबर बुवाई व बेसल + जिंक", "Timely sowing & basal + Zn"),
                    detail = LocalizedText(
                        "तापी-गिरणा पट्ट्यात १–२० नोव्हेंबरला पेरणी करा; जळगावच्या काळ्या मातीत झिंक सल्फेट बेसल द्या.",
                        "1–20 नवंबर में बुवाई करें; काली मिट्टी में बेसल जिंक सल्फेट ज़रूर दें।",
                        "Sow 40 kg/acre seed (Nov 1–20) with basal DAP, Urea, MOP, and ZnSO₄.",
                    ),
                    dosePerAcre = StageDose(dapKg = 50.0, ureaKg = 22.0, mopKg = 25.0, zincSulphateKg = 10.0),
                    waterRule = LocalizedText("पेरणीबरोबर किंवा लगत हलके पाणी", "बुवाई के तुरंत बाद हल्की सिंचाई", "Light irrigation post-sowing"),
                ),
                CropStage(
                    id = "wh2", fromDay = 19, toDay = 30,
                    title = LocalizedText("२१ दिवसांचे मुकुट मुळे (CRI) पाणी व युरिया", "21 दिन CRI सिंचाई व यूरिया", "Mandatory 21-DAS CRI + Urea"),
                    detail = LocalizedText(
                        "गव्हातील सर्वात महत्त्वाचे २१ व्या दिवसाचे मुकुट मुळांचे पाणी चुकवू नका; नंतर ४५ किलो (१ गोणी) युरिया द्या.",
                        "21वें दिन की मुकुट जड़ (CRI) सिंचाई बिल्कुल न चूकें; बाद में 45 किलो (1 बोरी) यूरिया दें।",
                        "NEVER miss the 21-DAS Crown Root Initiation irrigation; follow with 1 full 45 kg bag of Urea.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 45.0),
                    waterRule = LocalizedText("२१ व्या दिवशी अनिवार्य CRI पाणी", "21वें दिन अनिवार्य CRI सिंचाई", "Mandatory CRI watering at 21 DAS"),
                ),
                CropStage(
                    id = "wh3", fromDay = 31, toDay = 55,
                    title = LocalizedText("फुटवे अवस्था (४२ दिवस पाणी)", "कल्ले फूटने की अवस्था (42 दिन)", "Tillering & weed control"),
                    detail = LocalizedText(
                        "४२ दिवसांनी पाणी द्या आणि रुंद पानांच्या तणांचे नियंत्रण वेळेवर पूर्ण करा.",
                        "42 दिन पर सिंचाई दें और समय पर खरपतवार नियंत्रण पूरा करें।",
                        "Irrigate at 42 DAS tillering stage and clear broadleaf weeds promptly.",
                    ),
                    waterRule = LocalizedText("४२ दिवसांनी पाणी द्या", "42 दिन पर सिंचाई दें", "Irrigate at 42 DAS"),
                ),
                CropStage(
                    id = "wh4", fromDay = 56, toDay = 92, isSpray = true,
                    title = LocalizedText("फुलोरा, दुधाळ दाणे व तांबेरा/मावा पाहणी", "बाली, दूध अवस्था व रतुआ/माहू जांच", "Flowering, milking & rust/aphid"),
                    detail = LocalizedText(
                        "६५ व ८५ दिवसांनी पाणी द्या; पानांवर नारिंगी तांबेरा किंवा ओंबीवर मावा दिसल्यास त्वरित फवारणी करा.",
                        "65 व 85 दिन पर सिंचाई दें; रतुआ या माहू दिखते ही तुरंत स्प्रे करें।",
                        "Irrigate at 65 (flowering) & 85 DAS (milking); scout for orange Rust pustules and earhead Aphids.",
                    ),
                    dosePerAcre = StageDose(wsGradeLabel = "00:52:34", wsGradeKg = 1.0),
                    sprayGuide = LocalizedText(
                        "तांबेरा: प्रोपिकोनाझोल 15 मि.ली. | मावा: थायामेथॉक्साम 25% WG 3 ग्रॅम / 15 लि. पंप",
                        "रतुआ: प्रोपिकोनाज़ोल 15 मि.ली. | माहू: थायमेथोक्साम 3 ग्राम / 15 ली. पंप",
                        "Rust: Propiconazole 15 ml | Aphids: Thiamethoxam 3 g per 15L pump",
                    ),
                    waterRule = LocalizedText("६५ व ८५ दिवसांनी पाणी द्या", "65 व 85 दिन पर सिंचाई", "Water at 65 & 85 DAS"),
                ),
                CropStage(
                    id = "wh5", fromDay = 93, toDay = 115,
                    title = LocalizedText("काढणी व साठवणूक", "कटाई व भंडारण", "Harvest & storage"),
                    detail = LocalizedText(
                        "दाणे कडक व सोनेरी झाल्यावर काढणी करा; ताजे बाजारभाव तपासून विक्री करा.",
                        "दाने सख्त व सुनहरे होने पर कटाई करें व मंडी भाव देखकर बेचें।",
                        "Harvest golden dry grain (~12% moisture) and compare local Jalgaon wheat rates.",
                    ),
                    waterRule = LocalizedText("पाणी बंद करा", "सिंचाई बंद रखें", "Stop irrigation"),
                ),
            ),
        ),

        PlannerCrop.TUR to CropAgronomyProfile(
            crop = PlannerCrop.TUR,
            variety = LocalizedText(
                mr = "BDN-716 / आशा (ICPL-87119) तूर",
                hi = "BDN-716 / आशा (ICPL-87119) तुअर",
                en = "BDN-716 / Asha (ICPL-87119) Tur",
            ),
            seasonNote = LocalizedText(
                mr = "ICAR-IIPR / बदनापूर · १६५ दिवस · ४५/७५ शेंडा खुडणे",
                hi = "ICAR-IIPR / बदनापुर · 165 दिन · निपिंग",
                en = "ICAR-IIPR / Badnapur · 165 days · Intercrop shield",
            ),
            expectedYieldQtlPerAcre = 9.0,
            baselineRatePerQtl = 7_600.0,
            jalgaonHeritage = LocalizedText(
                mr = "खानदेशात कापसात ६:१ किंवा सोयाबीनमध्ये ४:१ तूर हे पारंपरिक विमा-समान आंतरपीक आहे. ४५ व ७५ दिवसांनी शेंडा खुडणे व बोरॉन फवारणीमुळे भरपूर शेंगा लागतात.",
                hi = "खानदेश में कपास में 6:1 या सोयाबीन में 4:1 तुअर सुरक्षा-कवच अंतरफसल है। 45 व 75 दिन पर पिंचिंग व बोरॉन से भरपूर फलियां लगती हैं।",
                en = "Khandesh's classic 6:1 Cotton+Tur / 4:1 Soybean+Tur drought-buffer crop. Apical pinching at 45 & 75 DAS multiplies fruiting branches.",
            ),
            stages = listOf(
                CropStage(
                    id = "tr1", fromDay = 0, toDay = 30,
                    title = LocalizedText("मर-प्रतिबंध बीजप्रक्रिया व बेसल", "उकठा रोधी बीजोपचार व बेसल", "Wilt seed dress & basal"),
                    detail = LocalizedText(
                        "ट्रायकोडर्मा (१० ग्रॅम/किलो) लावून पेरणी करा व सरी-वरंब्यावर निचरा खुला ठेवा.",
                        "ट्राइकोडर्मा (10 ग्राम/किलो) लगाकर बोएं और जल निकासी साफ रखें।",
                        "Coat seed with Trichoderma viride (10 g/kg) and apply basal DAP + Sulphur.",
                    ),
                    dosePerAcre = StageDose(dapKg = 35.0),
                    waterRule = LocalizedText("पावसाच्या पाण्याचा निचरा ठेवा", "अतिरिक्त पानी निकालें", "Never let water pool"),
                ),
                CropStage(
                    id = "tr2", fromDay = 31, toDay = 78,
                    title = LocalizedText("४५ व ७५ दिवसांनी शेंडा खुडणे", "45 व 75 दिन पर पिंचिंग", "45 & 75 DAS apical pinching"),
                    detail = LocalizedText(
                        "मुख्य शेंडा (४–५ सें.मी.) दोनदा खुडून घ्या — झाड छत्रीसारखे पसरून शेंगांची संख्या दुप्पट होते.",
                        "मुख्य शीर्ष (4–5 सेमी) दो बार तोड़ें ताकि पौधा छतरी जैसा फैलकर अधिक फलियां दे।",
                        "Pinch top 4–5 cm at 45 & 75 DAS to build umbrella branching; rogue Sterility Mosaic plants.",
                    ),
                    waterRule = LocalizedText("गरज असल्यास कोळपणी करून ओलावा टिकवा", "गुड़ाई से नमी बचाएं", "Hoe to retain moisture"),
                ),
                CropStage(
                    id = "tr3", fromDay = 79, toDay = 115, isSpray = true,
                    title = LocalizedText("कळी व ५०% फुलोरा (फुलगळ नियंत्रण)", "कली व 50% फूल (मारुका बचाव)", "Bud & 50% bloom protection"),
                    detail = LocalizedText(
                        "एकरी ४ कामगंध सापळे लावा; फुलगळ थांबवण्यासाठी ००:५२:३४ + बोरॉन व मारुका नियंत्रणाची फवारणी घ्या.",
                        "4 फेरोमोन ट्रैप लगाएं; फूल झड़ना रोकने हेतु 00:52:34 + बोरॉन और मारुका स्प्रे करें।",
                        "Start 1st pod-borer rotation at 50% flowering + 00:52:34 & Boron to cut flower drop.",
                    ),
                    dosePerAcre = StageDose(wsGradeLabel = "00:52:34", wsGradeKg = 1.0),
                    sprayGuide = LocalizedText(
                        "फुलोरा: क्लोरॅन्ट्रानिलीप्रोल 18.5% SC — 4.5 मि.ली. + 00:52:34 (75 ग्रॅम) + बोरॉन (15 ग्रॅम) / 15 लि. पंप",
                        "फूल अवस्था: क्लोरेंट्रानिलिप्रोल 4.5 मि.ली. + 00:52:34 (75 ग्राम) / 15 ली. पंप",
                        "50% bloom: Chlorantraniliprole 18.5% SC 4.5 ml + 00:52:34 (75 g) + Boron (15 g) / 15L pump",
                    ),
                    waterRule = LocalizedText("कळी अवस्थेत १ संरक्षित पाणी", "कली अवस्था में 1 संरक्षित सिंचाई", "1 protective watering at bud initiation"),
                ),
                CropStage(
                    id = "tr4", fromDay = 116, toDay = 145, isSpray = true,
                    title = LocalizedText("शेंगा भरणे (दुसरे औषध फिरवून फवारा)", "फली भराव (दूसरा स्प्रे बदलकर)", "Pod fill & rotated borer spray"),
                    detail = LocalizedText(
                        "प्रतिकारशक्ती टाळण्यासाठी औषध बदलून दुसरी फवारणी करा व ताण पडल्यास दुसरे संरक्षित पाणी द्या.",
                        "प्रतिरोध रोकने हेतु दवा बदलकर दूसरा स्प्रे करें व आवश्यकता अनुसार सिंचाई दें।",
                        "Rotate insecticide class 15 days after 1st spray to shield developing pods cleanly.",
                    ),
                    sprayGuide = LocalizedText(
                        "दुसरा स्प्रे: इंडॉक्साकार्ब 14.5% SC — 12 मि.ली. (किंवा इमामेक्टिन 6 ग्रॅम) / 15 लि. पंप",
                        "दूसरा स्प्रे: इंडॉक्साकार्ब 14.5% SC — 12 मि.ली. / 15 ली. पंप",
                        "Rotated 2nd spray: Indoxacarb 14.5% SC 12 ml (or Emamectin 6 g) / 15L pump",
                    ),
                    waterRule = LocalizedText("शेंगा भरताना पाण्याचा ताण टाळा", "फली भराव में सूखा न पड़ने दें", "1 protective watering if soil dry"),
                ),
                CropStage(
                    id = "tr5", fromDay = 146, toDay = 165,
                    title = LocalizedText("शेंगा काढणी व डाळ दर्जा विक्री", "कटाई व मंडी भाव तुलना", "Harvest & sale check"),
                    detail = LocalizedText(
                        "८०–९०% शेंगा वाळल्यावर काढणी करून मळणी करा व जळगाव/अमळनेर/पाचोरा दर तपासा.",
                        "80–90% फलियां सूखने पर कटाई करें व जलगांव/अमलनेर भाव देखें।",
                        "Harvest at 80–90% brown pods, dry cleanly, and compare APMC rates.",
                    ),
                    waterRule = LocalizedText("पाणी बंद करा", "पानी बंद रखें", "Stop watering"),
                ),
            ),
        ),

        PlannerCrop.BRINJAL to CropAgronomyProfile(
            crop = PlannerCrop.BRINJAL,
            variety = LocalizedText(
                mr = "GI जळगाव भरीत वांगी (आसोदा-बामणोद)",
                hi = "GI जलगांव भरीत बैंगन (आसोदा-बामणोद)",
                en = "GI Jalgaon Bharit Brinjal",
            ),
            seasonNote = LocalizedText(
                mr = "GI मानांकित / MPKV · १५० दिवस · ९०×७५ सें.मी.",
                hi = "GI टैग / MPKV · 150 दिन · 90×75 सेमी",
                en = "GI-Tagged / MPKV · 150 days · 90×75 cm drip",
            ),
            expectedYieldQtlPerAcre = 115.0,
            baselineRatePerQtl = 1_850.0,
            jalgaonHeritage = LocalizedText(
                mr = "आसोदा, बामणोद व यावल परिसरातील प्रसिद्ध GI मानांकित 'जळगाव भरीत वांगी' मऊ साल, कमी बिया आणि गोड चवीसाठी राज्यभरात खास मागणीचे पीक आहे.",
                hi = "आसोदा, बामणोद व यावल का GI टैग 'जलगांव भरीत बैंगन' पतले छिलके, कम बीज और मीठे स्वाद के लिए पूरे देश में प्रसिद्ध है।",
                en = "GI-tagged heirloom crop of Asoda, Bamnod, and Yawal in Jalgaon — prized for large glossy thin-skinned roasting fruits with low seeds.",
            ),
            stages = listOf(
                CropStage(
                    id = "br1", fromDay = 0, toDay = 25,
                    title = LocalizedText("लागवड, निंबोळी पेंड व बेसल", "रोपाई, नीम खली व बेसल", "Transplant, Neem cake & basal"),
                    detail = LocalizedText(
                        "९० × ७५ सें.मी. अंतरावर लागवड करा; सूत्रकृमी (निमॅटोड) टाळण्यासाठी ट्रायकोडर्मायुक्त शेणखत व निंबोळी पेंड द्या.",
                        "90 × 75 सेमी दूरी पर रोपाई करें; निमेटोड बचाव हेतु ट्राइकोडर्मा गोबर खाद व नीम खली मिलाएं।",
                        "Transplant at 90×75 cm with FYM + Neem cake to suppress root-knot nematodes and wilt.",
                    ),
                    dosePerAcre = StageDose(compostTons = 8.0, neemCakeKg = 200.0, dapKg = 50.0, mopKg = 35.0),
                    waterRule = LocalizedText("दर २ दिवसांनी हलके ठिबक", "हर 2 दिन में हल्की ड्रिप", "Light drip every 2 days"),
                ),
                CropStage(
                    id = "br2", fromDay = 26, toDay = 50, isSpray = true,
                    title = LocalizedText("२० ल्युसील्युअर सापळे व वाढीचे खत", "20 फेरोमोन ट्रैप व बढ़वार खाद", "20 traps & vegetative feed"),
                    detail = LocalizedText(
                        "एकरी २० कामगंध सापळे लावा व १९:१९:१९ ठिबकने द्या; पर्णगुच्छ झालेली रोपे त्वरित उपटून टाका.",
                        "प्रति एकड़ 20 फेरोमोन ट्रैप लगाएं; छोटी पत्ती (लिटिल लीफ) वाले पौधे तुरंत उखाड़ें।",
                        "Deploy 20 Leucilure traps/acre right away and rogue stunted Little Leaf plants.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 35.0, wsGradeLabel = "19:19:19", wsGradeKg = 10.0),
                    sprayGuide = LocalizedText(
                        "तुडतुडे/पांढरी माशी: निंबोळी तेल 1500 PPM — 45 मि.ली. / 15 लि. पंप",
                        "फुदका/सफेद मक्खी: नीम तेल 1500 PPM — 45 मि.ली. / 15 ली. पंप",
                        "Vector shield: Neem Oil 1500 PPM 45 ml per 15L pump",
                    ),
                    waterRule = LocalizedText("नियमित वाफसा टिकवा", "समान नमी बनाए रखें", "Uniform root-zone moisture"),
                ),
                CropStage(
                    id = "br3", fromDay = 51, toDay = 80, isSpray = true,
                    title = LocalizedText("फुलोरा व शेंडा अळी कापणी मोहीम", "फूल व मुरझाई टहनियां काटना", "Flowering & BSFB shoot clipping"),
                    detail = LocalizedText(
                        "आठवड्यातून दोनदा कोमेजलेले शेंडे कापून खोल गाडून टाका आणि १२:६१:०० ठिबकने द्या.",
                        "सप्ताह में दो बार मुरझाई टहनियां काटकर दबाएं व ड्रिप से 12:61:00 दें।",
                        "Clip drooping BSFB shoots twice weekly and bury deep — halves pesticide sprays.",
                    ),
                    dosePerAcre = StageDose(wsGradeLabel = "12:61:00", wsGradeKg = 12.0),
                    sprayGuide = LocalizedText(
                        "शेंडा अळी: स्पिनोसॅड 45% SC — 4.5 मि.ली. / 15 लि. पंप (किंवा इमामेक्टिन 6 ग्रॅम)",
                        "तना छेदक: स्पिनोसैड 45% SC — 4.5 मि.ली. / 15 ली. पंप",
                        "BSFB spray: Spinosad 45% SC 4.5 ml (or Emamectin 6 g) / 15L pump",
                    ),
                    waterRule = LocalizedText("फुलोऱ्यात नियमित ठिबक", "फूल अवस्था में नियमित ड्रिप", "Steady drip at flowering"),
                ),
                CropStage(
                    id = "br4", fromDay = 81, toDay = 120, isSpray = true,
                    title = LocalizedText("भरीत फळ पोसणे (कॅल्शियम + बोरॉन)", "भरीत फल भराव (कैल्शियम+बोरॉन)", "Bharit fruit sizing & polish"),
                    detail = LocalizedText(
                        "मऊ चमकदार सालीसाठी कॅल्शियम व बोरॉन फवारणी घ्या आणि ००:५२:३४ / ००:००:५० ठिबकने द्या.",
                        "चमकदार पतले छिलके हेतु कैल्शियम + बोरॉन स्प्रे और ड्रिप से 00:52:34 / 00:00:50 दें।",
                        "Alternate Ca-Boron sprays with 00:52:34/00:00:50 drip for glossy roasting fruits.",
                    ),
                    dosePerAcre = StageDose(
                        wsGradeLabel = "00:52:34",
                        wsGradeKg = 12.0,
                        potashSprayKg = 10.0,
                        calciumNitrateKg = 8.0,
                        cautionNote = LocalizedText(
                            "कॅल्शियम नायट्रेट व फॉस्फेट एकाच टाकीत मिसळू नका",
                            "कैल्शियम नाइट्रेट व फॉस्फेट एक टैंक में न मिलाएं",
                            "Keep Calcium Nitrate separate from phosphate/sulphate tanks",
                        ),
                    ),
                    sprayGuide = LocalizedText(
                        "चमक व गर: चिलेटेड कॅल्शियम 45 ग्रॅम + बोरॉन 15 ग्रॅम / 15 लि. पंप",
                        "चमक हेतु: कैल्शियम 45 ग्राम + बोरॉन 15 ग्राम / 15 ली. पंप",
                        "Fruit gloss: Calcium 45 g + Boron 15 g per 15L pump",
                    ),
                    waterRule = LocalizedText("तोड्यादरम्यान पाण्याचा ताण टाळा", "तुड़ाई में नमी बनाए रखें", "Keep moisture steady between picks"),
                ),
                CropStage(
                    id = "br5", fromDay = 121, toDay = 150,
                    title = LocalizedText("नियमित तोडे व प्रतीक्षा कालावधी", "नियमित तुड़ाई व प्रतीक्षा अवधि", "Multi-pick harvest & PHI"),
                    detail = LocalizedText(
                        "फवारणीनंतर ३–७ दिवसांचा प्रतीक्षा कालावधी पाळून कोवळी, चमकदार भरीत वांगी तोडा व जळगाव/भुसावळ/यावल दर तपासा.",
                        "दवा के बाद 3–7 दिन प्रतीक्षा अवधि रखकर चमकदार भरीत बैंगन तोड़ें व जलगांव मंडी भाव देखें।",
                        "Respect 3–7 day pre-harvest waiting periods before picking glossy GI Bharit fruits.",
                    ),
                    waterRule = LocalizedText("हलके ठिबक सुरू ठेवा", "हल्की ड्रिप चालू रखें", "Light drip after picks"),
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
            PlannerCrop.COTTON -> LocalizedText("कापूस #$num", "कपास #$num", "Cotton #$num").get(lang)
            PlannerCrop.MAIZE -> LocalizedText("मका #$num", "मक्का #$num", "Maize #$num").get(lang)
            PlannerCrop.BAJRA -> LocalizedText("बाजरी #$num", "बाजरा #$num", "Bajra #$num").get(lang)
            PlannerCrop.JOWAR -> LocalizedText("ज्वारी #$num", "ज्वार #$num", "Jowar #$num").get(lang)
            PlannerCrop.SOYBEAN -> LocalizedText("सोयाबीन #$num", "सोयाबीन #$num", "Soybean #$num").get(lang)
            PlannerCrop.GRAM -> LocalizedText("हरभरा #$num", "चना #$num", "Gram #$num").get(lang)
            PlannerCrop.WHEAT -> LocalizedText("गहू #$num", "गेहूं #$num", "Wheat #$num").get(lang)
            PlannerCrop.TUR -> LocalizedText("तूर #$num", "तुअर #$num", "Tur #$num").get(lang)
            PlannerCrop.ONION -> LocalizedText("कांदा #$num", "प्याज #$num", "Onion #$num").get(lang)
            PlannerCrop.TOMATO -> LocalizedText("टोमॅटो #$num", "टमाटर #$num", "Tomato #$num").get(lang)
            PlannerCrop.BRINJAL -> LocalizedText("भरीत वांगी #$num", "भरीत बैंगन #$num", "Bharit Brinjal #$num").get(lang)
        }
    }
}
