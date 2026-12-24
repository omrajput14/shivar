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
 * Complete Jalgaon crop lifecycle catalog covering all 5 major regional crops:
 * Banana (Grand Naine), Onion (Red / Kharif-Rabi), Tomato (Hybrid), Cotton (Bt), and Maize.
 *
 * Stage IDs match PlannerCatalog (b1..b6, o1..o5, t1..t5, c1..c5, m1..m5) so pre-seeded
 * plots and Room completion state stay 100% compatible.
 */
object AgronomySchedules {

    const val BAG_WEIGHT_KG = 50.0

    val profiles: Map<PlannerCrop, CropAgronomyProfile> = mapOf(
        PlannerCrop.BANANA to CropAgronomyProfile(
            crop = PlannerCrop.BANANA,
            variety = LocalizedText(
                mr = "ग्रँड नैन (G-9 टिश्यू कल्चर)",
                hi = "ग्रैंड नैन (G-9 टिश्यू कल्चर)",
                en = "Grand Naine (G-9 Tissue Culture)",
            ),
            seasonNote = LocalizedText(
                mr = "मृग व कांदेबाग · ठिबक सिंचन",
                hi = "मृग व कांदेबाग · ड्रिप सिंचाई",
                en = "Mrig / Kandebag · Drip irrigated",
            ),
            expectedYieldQtlPerAcre = 240.0,
            baselineRatePerQtl = 1_450.0,
            stages = listOf(
                CropStage(
                    id = "b1",
                    fromDay = 0,
                    toDay = 20,
                    title = LocalizedText("लागवड व मुळे धरणे", "रोपाई और जड़ जमाना", "Planting & root set"),
                    detail = LocalizedText(
                        "जमिनीत वाफसा टिकवा; सुरुवातीला मुळांची चांगली वाढ होण्यासाठी हलके पाणी व कुजलेले शेणखत द्या. रोपांभोवती तण मुक्त ठेवा.",
                        "मिट्टी में हल्की नमी रखें; जड़ों के जमाव के लिए हल्की सिंचाई और सड़ी गोबर खाद दें। पौधे के आसपास खरपतवार न रहने दें।",
                        "Keep root zone moist without waterlogging; apply well-rotted compost near the base and keep pits weed-free.",
                    ),
                    dosePerAcre = StageDose(compostTons = 4.0, dapKg = 25.0),
                    waterRule = LocalizedText(
                        "दर २ दिवसांनी ठिबकने हलके पाणी (१.५ तास); पाणी साचू देऊ नका",
                        "हर 2 दिन में ड्रिप से हल्की सिंचाई (1.5 घंटे); जलभराव न होने दें",
                        "Light drip every 2 days (1.5 hrs); avoid standing water",
                    ),
                ),
                CropStage(
                    id = "b2",
                    fromDay = 21,
                    toDay = 60,
                    title = LocalizedText("पहिला वाढीचा खत हप्ता", "पहली बढ़वार खाद खुराक", "First vegetative feed"),
                    detail = LocalizedText(
                        "रोपाभोवती रिंग करून नत्र व पालाशचा पहिला हप्ता द्या आणि लगेच पाणी सोडा. पानांची संख्या व खोडाची जाडी वाढवण्याचा हा मुख्य टप्पा आहे.",
                        "पौधे के चारों ओर रिंग बनाकर नाइट्रोजन व पोटाश की पहली खुराक देकर पानी चलाएं। पत्तों की संख्या व तने की मोटाई बढ़ाने का मुख्य चरण।",
                        "Ring-apply Nitrogen and Potash for vigorous leaf growth and irrigate immediately to drive pseudostem girth.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 45.0, mopKg = 30.0),
                    waterRule = LocalizedText(
                        "उन्हाळ्यात दररोज २–३ तास, थंडीत दिवसाआड ठिबक",
                        "गर्मी में रोज़ 2–3 घंटे, ठंड में एक दिन छोड़कर ड्रिप",
                        "Daily 2–3 hr drip in heat; alternate days in cool weather",
                    ),
                ),
                CropStage(
                    id = "b3",
                    fromDay = 61,
                    toDay = 115,
                    isSpray = true,
                    title = LocalizedText("वेगवान वाढ व करपा तपासणी", "तेज़ बढ़वार और सिगाटोका जांच", "Rapid leaf & Sigatoka watch"),
                    detail = LocalizedText(
                        "खालच्या पानांवर काळे/पिवळे ठिपके (सिगाटोका करपा) तपासा; लक्षण दिसताच स्वच्छ सकाळी स्टिकरसह बुरशीनाशक फवारा आणि बाजूची पिल्ले काढा.",
                        "निचले पत्तों पर काले/पीले धब्बे (सिगाटोका) जांचें; लक्षण दिखते ही साफ सुबह स्टिकर के साथ फफूंदनाशक छिड़कें और अतिरिक्त कल्ले हटाएं।",
                        "Inspect lower leaves for Sigatoka halos; spray on calm dry mornings with sticker and desucker extra side shoots.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 50.0, mopKg = 40.0),
                    waterRule = LocalizedText(
                        "पानांवर पाणी उडू देऊ नका; फक्त ठिबक सिंचन ठेवा",
                        "पत्तों पर पानी न पड़े; केवल ड्रिप सिंचाई करें",
                        "Avoid overhead wetting; drip only to keep canopy dry",
                    ),
                ),
                CropStage(
                    id = "b4",
                    fromDay = 116,
                    toDay = 170,
                    title = LocalizedText("केळफूल व निसवणीचे खत", "फूल निकलने की खाद खुराक", "Shooting & flowering feed"),
                    detail = LocalizedText(
                        "केळफूल बाहेर पडताना पालाश वाढवा आणि बाजूची अनावश्यक पिल्ले काढा. झाडाच्या बुडाशी हलकी माती लावून आधार मजबूत करा.",
                        "फूल निकलते समय पोटाश बढ़ाएं और अतिरिक्त कल्ले हटाते रहें। पौधे के तने के पास मिट्टी चढ़ाकर सहारा मजबूत करें।",
                        "Boost Potash at shooting stage, prune extra side suckers, and earth up around the base for wind stability.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 35.0, mopKg = 55.0),
                    waterRule = LocalizedText(
                        "निसवणीवेळी पाण्याचा ताण अजिबात पडू देऊ नका",
                        "फूल निकलते समय पानी की कमी बिल्कुल न होने दें",
                        "Never let soil dry out during flowering and bunch emergence",
                    ),
                ),
                CropStage(
                    id = "b5",
                    fromDay = 171,
                    toDay = 230,
                    isSpray = true,
                    title = LocalizedText("घड पोसणे व आधार देणे", "घड़ भरने व सहारा देने का समय", "Bunch filling & propping"),
                    detail = LocalizedText(
                        "फळे मोठी व चमकदार होण्यासाठी ००:००:५० फवारा, घडांचे कीड-डागापासून संरक्षण करा व जड घडांना बांबूचा आधार द्या.",
                        "फल मोटे व चमकदार होने के लिए 00:00:50 छिड़कें, घड़ों को दाग-धब्बों से बचाएं और भारी घड़ों को बांस का सहारा दें।",
                        "Foliar-feed 00:00:50 for fruit weight and lustre, bag bunches if needed, and prop heavy stems with bamboo.",
                    ),
                    dosePerAcre = StageDose(potashSprayKg = 1.5, mopKg = 35.0),
                    waterRule = LocalizedText(
                        "नियमित हलका ओलावा; जास्त पाणी भरू नका",
                        "नियमित हल्की नमी; अधिक जलभराव न होने दें",
                        "Even steady drip; avoid root suffocation",
                    ),
                ),
                CropStage(
                    id = "b6",
                    fromDay = 231,
                    toDay = 270,
                    title = LocalizedText("काढणी पूर्व पक्वता", "कटाई से पहले परिपक्वता", "Pre-harvest maturity"),
                    detail = LocalizedText(
                        "फळांचे कोपरे गोल झाल्यावर काढणी सुरू करा व जवळच्या यावल/बुऱ्हाणपूर/जळगाव बाजाराचा भाव तपासा.",
                        "फलों के किनारे गोल होने पर कटाई करें और पास की यावल/बुरहानपुर/जलगांव मंडी के भाव देखें।",
                        "Check Markets tab before cutting; harvest when bunch ribs turn rounded and dull green.",
                    ),
                    dosePerAcre = StageDose(
                        custom = LocalizedText(
                            "रासायनिक खते बंद करा; फक्त गरजेनुसार पाणी ठेवा",
                            "रासायनिक खाद बंद करें; केवल ज़रूरत अनुसार पानी दें",
                            "Stop chemical fertilizers; light maintenance water only",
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
                mr = "गादीवाफा / सरी वरंबा · १२० दिवस",
                hi = "उठी क्यारी / मेंड़ · 120 दिन",
                en = "Raised bed / furrow · 120 days",
            ),
            expectedYieldQtlPerAcre = 85.0,
            baselineRatePerQtl = 1_650.0,
            stages = listOf(
                CropStage(
                    id = "o1",
                    fromDay = 0,
                    toDay = 15,
                    title = LocalizedText("रोप लागवड व मुळे धरणे", "रोपाई और जड़ जमाना", "Transplant & root set"),
                    detail = LocalizedText(
                        "लागवडीनंतर ४–५ दिवसांनी हलके पाणी द्या व सुरुवातीचे तण नियंत्रित ठेवा. रिकाम्या जागी नांगे भरून घ्या.",
                        "रोपाई के 4–5 दिन बाद हल्का पानी दें और शुरुआती खरपतवार निकालें। खाली जगहों पर तुरंत पौधे लगाएं।",
                        "Light irrigation 4–5 days post-transplant, early weeding, and prompt gap-filling for uniform stand.",
                    ),
                    dosePerAcre = StageDose(dapKg = 35.0, compostTons = 3.0),
                    waterRule = LocalizedText(
                        "दर ५–६ दिवसांनी हलके पाणी",
                        "हर 5–6 दिन में हल्की सिंचाई",
                        "Light irrigation every 5–6 days",
                    ),
                ),
                CropStage(
                    id = "o2",
                    fromDay = 16,
                    toDay = 40,
                    isSpray = true,
                    title = LocalizedText("वाढ व फुलकिडे (थ्रिप्स) नियंत्रण", "बढ़वार और थ्रिप्स नियंत्रण", "Vegetative & thrips watch"),
                    detail = LocalizedText(
                        "पात वाकडी किंवा चंदेरी दिसल्यास थ्रिप्ससाठी निंबोळी अर्क किंवा योग्य कीटकनाशक संध्याकाळी फवारा.",
                        "पत्ते मुड़ते या चमकदार दिखें तो थ्रिप्स के लिए नीम अर्क या दवा शाम को छिड़कें।",
                        "Watch curled or silvery leaf tips for thrips; spray in cool evening hours with sticker.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 35.0),
                    waterRule = LocalizedText(
                        "दर ७–८ दिवसांनी नियमित पाणी",
                        "हर 7–8 दिन में नियमित पानी",
                        "Steady irrigation every 7–8 days",
                    ),
                ),
                CropStage(
                    id = "o3",
                    fromDay = 41,
                    toDay = 70,
                    isSpray = true,
                    title = LocalizedText("कांदा धरण्याची अवस्था व करपा", "कंद बनना और झुलसा बचाव", "Bulb initiation & blight watch"),
                    detail = LocalizedText(
                        "जांभळा करपा (Purple Blotch) टाळण्यासाठी स्वच्छ हवामानात प्रतिबंधात्मक बुरशीनाशक फवारणी घ्या.",
                        "बैंगनी धब्बा (करपा) रोकने के लिए साफ मौसम में प्रतिबंधात्मक फफूंदनाशक छिड़काव करें।",
                        "Monitor leaf tips for purple blotch; keep rows well aerated and spray preventively on dry days.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 25.0, mopKg = 30.0),
                    waterRule = LocalizedText(
                        "जमिनीत एकसारखी ओल ठेवा; पाणी साचू देऊ नका",
                        "खेत में समान नमी रखें; पानी रुकने न दें",
                        "Keep even moisture; avoid flooded furrows",
                    ),
                ),
                CropStage(
                    id = "o4",
                    fromDay = 71,
                    toDay = 98,
                    title = LocalizedText("कांदा पोसणे (पालाश हप्ता)", "कंद आकार बढ़ाना (पोटाश)", "Bulb sizing & potash boost"),
                    detail = LocalizedText(
                        "चांगल्या लाल रंगासाठी व साठवण टिकाऊपणासाठी ००:००:५० चा वापर करा; या टप्प्यावर युरिया पूर्ण थांबवा.",
                        "अच्छे रंग और भंडारण क्षमता के लिए 00:00:50 दें; इस समय यूरिया पूरी तरह रोक दें।",
                        "Apply 00:00:50 for shelf-life, deep red skin, and weight; stop Urea now to prevent neck rot.",
                    ),
                    dosePerAcre = StageDose(potashSprayKg = 1.5, mopKg = 20.0),
                    waterRule = LocalizedText(
                        "दर १० दिवसांनी हलके पाणी",
                        "हर 10 दिन में हल्का पानी",
                        "Light irrigation every 10 days",
                    ),
                ),
                CropStage(
                    id = "o5",
                    fromDay = 99,
                    toDay = 120,
                    title = LocalizedText("पाणी बंद करणे व काढणी", "पानी बंद और कटाई", "Stop water & curing harvest"),
                    detail = LocalizedText(
                        "काढणीपूर्वी १५ दिवस पाणी बंद करा; ५०% माना पडल्यावर कांदा काढून सावलीत सुकवा व प्रतवारी करा.",
                        "कटाई से 15 दिन पहले पानी बंद करें; आधे पत्ते झुकने पर निकालें और छांव में सुखाएं।",
                        "Cut water 15 days pre-harvest; cure bulbs in shade when 50% necks fall before bagging.",
                    ),
                    dosePerAcre = StageDose(
                        custom = LocalizedText(
                            "कोणतेही खत किंवा फवारणी करू नका",
                            "कोई खाद या छिड़काव न करें",
                            "No fertilizer or spray needed before harvest",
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
                mr = "बांबू-तार आधार · ठिबक व मल्चिंग",
                hi = "बांस-तार सहारा · ड्रिप व मल्चिंग",
                en = "Staked · Drip & mulch",
            ),
            expectedYieldQtlPerAcre = 110.0,
            baselineRatePerQtl = 1_400.0,
            stages = listOf(
                CropStage(
                    id = "t1",
                    fromDay = 0,
                    toDay = 18,
                    title = LocalizedText("लागवड व बांधणी तयारी", "रोपाई और सहारे की तैयारी", "Establish & stake"),
                    detail = LocalizedText(
                        "जमिनीत वाफसा राखा, मुळांजवळ कुजलेले शेणखत द्या आणि बांबू व तारेच्या आधाराची तयारी करा.",
                        "मिट्टी में हल्की नमी रखें, जड़ों के पास सड़ी गोबर खाद दें और बांस-तार सहारे की तैयारी करें।",
                        "Keep root zone moist, apply compost near base, and prep bamboo/wire stakes.",
                    ),
                    dosePerAcre = StageDose(dapKg = 40.0, compostTons = 4.0),
                    waterRule = LocalizedText(
                        "दर २–३ दिवसांनी हलके पाणी",
                        "हर 2–3 दिन में हल्की सिंचाई",
                        "Light drip every 2–3 days",
                    ),
                ),
                CropStage(
                    id = "t2",
                    fromDay = 19,
                    toDay = 36,
                    isSpray = true,
                    title = LocalizedText("फांद्या फुटणे व चुरडा मुरडा", "शाखा वृद्धि और पत्ता मरोड़ जांच", "Branching & leaf-curl watch"),
                    detail = LocalizedText(
                        "पांढरी माशी व थ्रिप्सवर लक्ष ठेवा; एकरी ८–१० पिवळे चिकट सापळे लावा आणि गरजेनुसार फवारणी करा.",
                        "सफेद मक्खी व थ्रिप्स देखें; प्रति एकड़ 8–10 पीले चिपचिपे ट्रैप लगाएं।",
                        "Install 8–10 yellow sticky traps per acre and watch closely for whitefly-borne leaf curl.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 25.0, mopKg = 20.0),
                    waterRule = LocalizedText(
                        "दर ३–४ दिवसांनी ठिबक सिंचन",
                        "हर 3–4 दिन में ड्रिप",
                        "Drip every 3–4 days",
                    ),
                ),
                CropStage(
                    id = "t3",
                    fromDay = 37,
                    toDay = 55,
                    isSpray = true,
                    title = LocalizedText("फुलधारणा व करपा प्रतिबंध", "फूल आना और झुलसा बचाव", "Flowering & blight prevention"),
                    detail = LocalizedText(
                        "झाडांना दोरीने आधार बांधा व खालची पाने जमिनीपासून दूर ठेवून करप्यापासून संरक्षण करा.",
                        "पौधों को सुतली से बांध दें और निचले पत्तों को मिट्टी से ऊपर रखकर झुलसा रोकें।",
                        "Tie plants to stakes, trim soil-touching lower leaves, and protect flowers from early blight.",
                    ),
                    dosePerAcre = StageDose(potashSprayKg = 1.0, ureaKg = 20.0),
                    waterRule = LocalizedText(
                        "फुलधारणेवेळी पाण्याचा ताण टाळा",
                        "फूल आते समय पानी की कमी न होने दें",
                        "Keep moisture steady during bloom to prevent flower drop",
                    ),
                ),
                CropStage(
                    id = "t4",
                    fromDay = 56,
                    toDay = 75,
                    title = LocalizedText("फळधारणा व पोषण", "फल विकास और पोषण", "Fruit set & potash feed"),
                    detail = LocalizedText(
                        "फळांना चांगला आकार, कडकपणा व एकसारखा लाल रंग येण्यासाठी पालाशयुक्त खत द्या.",
                        "फलों के आकार, मजबूती व एकसमान लाल रंग के लिए पोटाश खाद दें।",
                        "Feed Potash for firm fruit size, transport durability, and uniform red color.",
                    ),
                    dosePerAcre = StageDose(mopKg = 30.0, potashSprayKg = 1.5),
                    waterRule = LocalizedText(
                        "नियमित हलका ओलावा (फळे तडकू देऊ नका)",
                        "नियमित हल्की नमी (फल फटने से बचाएं)",
                        "Consistent drip to avoid fruit cracking",
                    ),
                ),
                CropStage(
                    id = "t5",
                    fromDay = 76,
                    toDay = 90,
                    isSpray = true,
                    title = LocalizedText("तोडणी व फळ पोखरणारी अळी", "तुड़ाई और फल छेदक निगरानी", "Picking & borer watch"),
                    detail = LocalizedText(
                        "कीड लागलेली फळे वेगळी काढून नष्ट करा; दररोज सकाळी बाजारभाव पाहून वेळेवर तोडणी करा.",
                        "खराब फल तुरंत अलग करें और रोज़ मंडी भाव देखकर समय पर तुड़ाई करें।",
                        "Remove damaged fruit promptly and track mandi rates daily between picking cycles.",
                    ),
                    dosePerAcre = StageDose(potashSprayKg = 1.0),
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
                mr = "खरीप · जळगाव काळी कसदार जमीन",
                hi = "खरीफ · जलगांव काली मिट्टी",
                en = "Kharif · Black cotton soil",
            ),
            expectedYieldQtlPerAcre = 10.0,
            baselineRatePerQtl = 7_100.0,
            stages = listOf(
                CropStage(
                    id = "c1",
                    fromDay = 0,
                    toDay = 25,
                    title = LocalizedText("उगवण व तण व्यवस्थापन", "अंकुरण और निराई", "Emergence & weeding"),
                    detail = LocalizedText(
                        "पहिली कोळपणी व खुरपणी वेळेवर करा; पावसाचे पाणी बुडाशी साचू देऊ नका.",
                        "पहली निराई-गुड़ाई समय पर करें; बारिश का पानी तने के पास जमा न होने दें।",
                        "Complete first weeding on time and ensure open drainage furrows.",
                    ),
                    dosePerAcre = StageDose(dapKg = 35.0, compostTons = 3.0),
                    waterRule = LocalizedText(
                        "पावसावर अवलंबून हलका ओलावा राखा",
                        "हल्की नमी बनाए रखें; जलभराव न हो",
                        "Keep soil aerated; avoid pooling",
                    ),
                ),
                CropStage(
                    id = "c2",
                    fromDay = 26,
                    toDay = 55,
                    isSpray = true,
                    title = LocalizedText("रसशोषक कीड व वाढ", "रस चूसने वाले कीट और बढ़वार", "Sucking pest watch"),
                    detail = LocalizedText(
                        "पानांच्या खालच्या बाजूस मावा, तुडतुडे व पांढरी माशी तपासा; निंबोळी अर्काची प्रतिबंधात्मक फवारणी करा.",
                        "पत्तों के नीचे चेपा, हरा तेला व सफेद मक्खी जांचें और नीम अर्क छिड़कें।",
                        "Check undersides for aphids, jassids, and whitefly; spray neem extract preventively.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 40.0),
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
                    title = LocalizedText("पाते व फुलधारणा काळजी", "कलियां व फूल बनने का समय", "Square & boll initiation"),
                    detail = LocalizedText(
                        "एकरी २–४ कामगंध सापळे (pheromone traps) लावून गुलाबी बोंड अळीवर लक्ष ठेवा.",
                        "प्रति एकड़ 2–4 फेरोमोन ट्रैप लगाकर गुलाबी सुंडी की निगरानी करें।",
                        "Set up 2–4 pheromone traps per acre to track pink bollworm moths early.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 35.0, mopKg = 25.0),
                    waterRule = LocalizedText(
                        "फुलधारणेवेळी पाण्याचा ताण पडू देऊ नका",
                        "फूल आने पर पानी की कमी न होने दें",
                        "Critical irrigation window during square and flower set",
                    ),
                ),
                CropStage(
                    id = "c4",
                    fromDay = 91,
                    toDay = 125,
                    title = LocalizedText("बोंड पोसण्याची अवस्था", "बोंड विकसित होने का समय", "Boll development"),
                    detail = LocalizedText(
                        "बोंडे वजनदार व एकसारखी फुटण्यासाठी ००:००:५० पालाश फवारणी उपयुक्त ठरते.",
                        "बोंड के वजन और एकसमान खिलने के लिए 00:00:50 पोटाश स्प्रे करें।",
                        "Apply foliar 00:00:50 Potash for uniform boll weight and lint quality.",
                    ),
                    dosePerAcre = StageDose(potashSprayKg = 1.5),
                    waterRule = LocalizedText(
                        "दर १२–१४ दिवसांनी हलके पाणी",
                        "हर 12–14 दिन में पानी",
                        "Irrigate every 12–14 days",
                    ),
                ),
                CropStage(
                    id = "c5",
                    fromDay = 126,
                    toDay = 150,
                    title = LocalizedText("बोंड फुटणे व वेचणी", "बोंड खिलना और चुनाई", "Boll opening & picking"),
                    detail = LocalizedText(
                        "कोरड्या सकाळी स्वच्छ कापसाची वेचणी करा, काडीकचरा वेगळा ठेवा व कोरड्या जागी साठवा.",
                        "साफ सूखे मौसम में कपास चुनें और सूखी जगह अलग से भंडारण करें।",
                        "Pick clean dry cotton in morning hours, keep trash separate, and store dry.",
                    ),
                    dosePerAcre = StageDose(
                        custom = LocalizedText(
                            "खते बंद करा; स्वच्छ वेचणीवर भर द्या",
                            "खाद बंद करें; साफ चुनाई पर ध्यान दें",
                            "No fertilizer needed; focus on clean picking",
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
                mr = "खरीप / रब्बी · १०५ दिवस",
                hi = "खरीफ / रबी · 105 दिन",
                en = "Kharif / Rabi · 105 days",
            ),
            expectedYieldQtlPerAcre = 28.0,
            baselineRatePerQtl = 2_250.0,
            stages = listOf(
                CropStage(
                    id = "m1",
                    fromDay = 0,
                    toDay = 20,
                    title = LocalizedText("उगवण व सुरुवातीची तण काढणी", "अंकुरण और निराई", "Early weeding"),
                    detail = LocalizedText(
                        "पहिले ३ आठवडे शेत तणमुक्त ठेवा जेणेकरून रोपे मजबूत वाढतील.",
                        "पहले 3 हफ्ते खेत खरपतवार मुक्त रखें ताकि पौधे मजबूत बढ़ें।",
                        "Keep rows weed-free for the first 3 weeks for strong root establishment.",
                    ),
                    dosePerAcre = StageDose(dapKg = 40.0, compostTons = 2.0),
                    waterRule = LocalizedText(
                        "हल्का वाफसा राखा",
                        "हल्की नमी बनाए रखें",
                        "Keep seedbed lightly moist",
                    ),
                ),
                CropStage(
                    id = "m2",
                    fromDay = 21,
                    toDay = 42,
                    isSpray = true,
                    title = LocalizedText("लष्करी अळी (FAW) तपासणी", "फॉल आर्मीवर्म (सुंडी) जांच", "Fall armyworm check"),
                    detail = LocalizedText(
                        "पोंग्यात अळीची विष्ठा किंवा खाल्लेली पाने दिसताच तत्काळ उपाय करा आणि युरियाची मात्रा द्या.",
                        "पोंगे में क्षति या बीट दिखने पर तुरंत उपचार करें और यूरिया दें।",
                        "Inspect leaf whorls closely for fall armyworm frass, treat promptly, and top-dress Urea.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 40.0),
                    waterRule = LocalizedText(
                        "दर ८–१० दिवसांनी पाणी",
                        "हर 8–10 दिन में सिंचाई",
                        "Irrigate every 8–10 days",
                    ),
                ),
                CropStage(
                    id = "m3",
                    fromDay = 43,
                    toDay = 65,
                    title = LocalizedText("वाढीचा टप्पा व खत", "बढ़वार व दूसरी खाद", "Knee-high top dress"),
                    detail = LocalizedText(
                        "झाडांना माती लावून घ्या (भर देणे) जेणेकरून वाऱ्याने पिके पडणार नाहीत.",
                        "पौधों के चारों ओर मिट्टी चढ़ाएं ताकि हवा से फसल न गिरे।",
                        "Earth up rows so stalks anchor firmly and resist wind lodging.",
                    ),
                    dosePerAcre = StageDose(ureaKg = 35.0, mopKg = 20.0),
                    waterRule = LocalizedText(
                        "नियमित ओलावा ठेवा",
                        "नियमित नमी रखें",
                        "Steady soil moisture",
                    ),
                ),
                CropStage(
                    id = "m4",
                    fromDay = 66,
                    toDay = 88,
                    title = LocalizedText("तुरा व कणीस भरणे", "दाने भरने का समय", "Tasseling & grain fill"),
                    detail = LocalizedText(
                        "तुरा येताना व दाणे भरताना पाण्याचा ताण अजिबात पडू देऊ नका; यामुळे थेट उत्पन्नात वाढ होते.",
                        "दाने भरते समय पानी की कमी बिल्कुल न होने दें; इससे पैदावार सीधी बढ़ती है।",
                        "Most water-sensitive stage — do not miss irrigation during silking and grain fill.",
                    ),
                    dosePerAcre = StageDose(potashSprayKg = 1.0),
                    waterRule = LocalizedText(
                        "दर ६–७ दिवसांनी पाणी अत्यावश्यक",
                        "हर 6–7 दिन में पानी ज़रूरी",
                        "Water every 6–7 days",
                    ),
                ),
                CropStage(
                    id = "m5",
                    fromDay = 89,
                    toDay = 105,
                    title = LocalizedText("दाणे पक्व व काढणी", "पक्वता व कटाई", "Maturity & harvest"),
                    detail = LocalizedText(
                        "दाणे कडक व कणीसाचे आवरण पिवळसर झाल्यावर काढणी करून कडक उन्हात वाळवा.",
                        "दाने सख्त और छिलका पीला होने पर कटाई करके धूप में सुखाएं।",
                        "Harvest when kernels dent hard and husks dry; sun-dry before threshing.",
                    ),
                    dosePerAcre = StageDose(
                        custom = LocalizedText(
                            "खते बंद करा",
                            "खाद बंद करें",
                            "Stop all fertilizers",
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
