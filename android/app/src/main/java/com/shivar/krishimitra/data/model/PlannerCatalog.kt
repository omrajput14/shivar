package com.shivar.krishimitra.data.model

import com.shivar.krishimitra.core.i18n.AppLanguage
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.round

data class LocalizedText(
    val mr: String,
    val hi: String,
    val en: String,
) {
    fun get(lang: AppLanguage): String = when (lang) {
        AppLanguage.MR -> mr
        AppLanguage.HI -> hi
        AppLanguage.EN -> en
    }
}

data class StageDose(
    val ureaKg: Double? = null,
    val dapKg: Double? = null,
    val mopKg: Double? = null,
    val potashSprayKg: Double? = null,
    val compostTons: Double? = null,
    val custom: LocalizedText? = null,
)

data class CropStage(
    val id: String,
    val fromDay: Int,
    val toDay: Int,
    val isSpray: Boolean = false,
    val title: LocalizedText,
    val detail: LocalizedText,
    val dosePerAcre: StageDose? = null,
    val waterRule: LocalizedText? = null,
)

object PlannerCatalog {
    /** Typical Jalgaon/Maharashtra irrigated yield (qtl / acre) for mandi harvest estimate */
    val estYieldQtlPerAcre: Map<PlannerCrop, Double> = mapOf(
        PlannerCrop.BANANA to 240.0,
        PlannerCrop.ONION to 85.0,
        PlannerCrop.TOMATO to 110.0,
    )

    val schedules: Map<PlannerCrop, List<CropStage>> = mapOf(
        PlannerCrop.BANANA to listOf(
            CropStage(
                id = "b1", fromDay = 0, toDay = 20,
                title = LocalizedText("लागवड व मुळे धरणे", "रोपाई और जड़ जमाना", "Planting & root set"),
                detail = LocalizedText(
                    "जमिनीत वाफसा टिकवा; सुरुवातीला मुळांची चांगली वाढ होण्यासाठी हलके पाणी व कुजलेले शेणखत द्या.",
                    "मिट्टी में हल्की नमी रखें; जड़ों के जमाव के लिए हल्की सिंचाई और सड़ी गोबर खाद दें।",
                    "Keep root zone moist without waterlogging; apply well-rotted compost near base.",
                ),
                dosePerAcre = StageDose(compostTons = 4.0, dapKg = 25.0),
                waterRule = LocalizedText(
                    "दर २ दिवसांनी ठिबकने हलके पाणी (१.५ तास)",
                    "हर 2 दिन में ड्रिप से हल्की सिंचाई (1.5 घंटे)",
                    "Light drip every 2 days (1.5 hrs); avoid standing water",
                ),
            ),
            CropStage(
                id = "b2", fromDay = 21, toDay = 60,
                title = LocalizedText("पहिला वाढीचा खत हप्ता", "पहली बढ़वार खाद खुराक", "First vegetative feed"),
                detail = LocalizedText(
                    "रोपाभोवती रिंग करून नत्र व पालाशचा पहिला हप्ता द्या आणि लगेच पाणी सोडा.",
                    "पौधे के चारों ओर रिंग बनाकर नाइट्रोजन व पोटाश की पहली खुराक देकर पानी चलाएं।",
                    "Ring-apply Nitrogen + Potash for leaf growth and irrigate immediately.",
                ),
                dosePerAcre = StageDose(ureaKg = 45.0, mopKg = 30.0),
                waterRule = LocalizedText(
                    "उन्हाळ्यात दररोज २–३ तास, थंडीत दिवसाआड ठिबक",
                    "गर्मी में रोज़ 2–3 घंटे, ठंड में एक दिन छोड़कर ड्रिप",
                    "Daily 2–3 hr drip in heat; alternate days in cool weather",
                ),
            ),
            CropStage(
                id = "b3", fromDay = 61, toDay = 115, isSpray = true,
                title = LocalizedText("वेगवान वाढ व करपा तपासणी", "तेज़ बढ़वार और सिगाटोका जांच", "Rapid leaf & Sigatoka watch"),
                detail = LocalizedText(
                    "पानांवर काळे/पिवळे डाग तपासा; करपा दिसताच स्वच्छ सकाळी स्टिकरसह बुरशीनाशक फवारा.",
                    "पत्तों पर काले/पीले धब्बे जांचें; लक्षण दिखते ही साफ सुबह स्टिकर के साथ फफूंदनाशक छिड़कें।",
                    "Inspect lower leaves for Sigatoka halos; spray on calm dry mornings with sticker.",
                ),
                dosePerAcre = StageDose(ureaKg = 50.0, mopKg = 40.0),
                waterRule = LocalizedText(
                    "पानांवर पाणी उडू देऊ नका; फक्त ठिबक सिंचन ठेवा",
                    "पत्तों पर पानी न पड़े; केवल ड्रिप सिंचाई करें",
                    "Avoid overhead wetting; drip only to keep canopy dry",
                ),
            ),
            CropStage(
                id = "b4", fromDay = 116, toDay = 170,
                title = LocalizedText("केळफूल व निसवणीचे खत", "फूल निकलने की खाद खुराक", "Shooting & flowering feed"),
                detail = LocalizedText(
                    "केळफूल बाहेर पडताना पालाश वाढवा आणि बाजूची अनावश्यक पिल्ले काढा.",
                    "फूल निकलते समय पोटाश बढ़ाएं और अतिरिक्त कल्ले हटाते रहें।",
                    "Boost Potash at shooting stage and prune extra side suckers.",
                ),
                dosePerAcre = StageDose(ureaKg = 35.0, mopKg = 55.0),
                waterRule = LocalizedText(
                    "निसवणीवेळी पाण्याचा ताण अजिबात पडू देऊ नका",
                    "फूल निकलते समय पानी की कमी बिल्कुल न होने दें",
                    "Never let soil dry out during flowering",
                ),
            ),
            CropStage(
                id = "b5", fromDay = 171, toDay = 230, isSpray = true,
                title = LocalizedText("घड पोसणे व आधार देणे", "घड़ भरने व सहारा देने का समय", "Bunch filling & propping"),
                detail = LocalizedText(
                    "फळे मोठी व चमकदार होण्यासाठी ००:००:५० फवारा व जड घडांना बांबूचा आधार द्या.",
                    "फल मोटे व चमकदार होने के लिए 00:00:50 छिड़कें और भारी घड़ों को बांस का सहारा दें।",
                    "Foliar-feed 00:00:50 for fruit weight and prop heavy stems with bamboo.",
                ),
                dosePerAcre = StageDose(potashSprayKg = 1.5, mopKg = 35.0),
                waterRule = LocalizedText(
                    "नियमित हलका ओलावा; जास्त पाणी भरू नका",
                    "नियमित हल्की नमी; अधिक जलभराव न होने दें",
                    "Even steady drip; avoid root suffocation",
                ),
            ),
            CropStage(
                id = "b6", fromDay = 231, toDay = 270,
                title = LocalizedText("काढणी पूर्व पक्वता", "कटाई से पहले परिपक्वता", "Pre-harvest maturity"),
                detail = LocalizedText(
                    "फळांचे कोपरे गोल झाल्यावर काढणी सुरू करा व जवळच्या यावल/बुऱ्हाणपूर बाजाराचा भाव तपासा.",
                    "फलों के किनारे गोल होने पर कटाई करें और पास की मंडी के भाव देखें।",
                    "Check Markets tab before cutting; harvest when bunch ribs turn round.",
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
        PlannerCrop.ONION to listOf(
            CropStage(
                id = "o1", fromDay = 0, toDay = 15,
                title = LocalizedText("रोप लागवड व मुळे धरणे", "रोपाई और जड़ जमाना", "Transplant & root set"),
                detail = LocalizedText(
                    "लागवडीनंतर ४–५ दिवसांनी हलके पाणी द्या व तण नियंत्रित ठेवा.",
                    "रोपाई के 4–5 दिन बाद हल्का पानी दें और खरपतवार निकालें।",
                    "Light irrigation 4–5 days post-transplant and early weeding.",
                ),
                dosePerAcre = StageDose(dapKg = 35.0, compostTons = 3.0),
                waterRule = LocalizedText("दर ५–६ दिवसांनी हलके पाणी", "हर 5–6 दिन में हल्की सिंचाई", "Light irrigation every 5–6 days"),
            ),
            CropStage(
                id = "o2", fromDay = 16, toDay = 40, isSpray = true,
                title = LocalizedText("वाढ व फुलकिडे (थ्रिप्स) नियंत्रण", "बढ़वार और थ्रिप्स नियंत्रण", "Vegetative & thrips watch"),
                detail = LocalizedText(
                    "पात वाकडी दिसल्यास थ्रिप्ससाठी निंबोळी अर्क किंवा योग्य कीटकनाशक फवारा.",
                    "पत्ते मुड़ते दिखें तो थ्रिप्स के लिए नीम अर्क या दवा छिड़कें।",
                    "Watch curled leaf tips for thrips; spray in cool evening hours.",
                ),
                dosePerAcre = StageDose(ureaKg = 35.0),
                waterRule = LocalizedText("दर ७–८ दिवसांनी नियमित पाणी", "हर 7–8 दिन में नियमित पानी", "Steady irrigation every 7–8 days"),
            ),
            CropStage(
                id = "o3", fromDay = 41, toDay = 70, isSpray = true,
                title = LocalizedText("कांदा धरण्याची अवस्था व करपा", "कंद बनना और झुलसा बचाव", "Bulb initiation & blight watch"),
                detail = LocalizedText(
                    "जांभळा करपा टाळण्यासाठी स्वच्छ हवामानात प्रतिबंधात्मक फवारणी घ्या.",
                    "बैंगनी धब्बा (करपा) रोकने के लिए साफ मौसम में छिड़काव करें।",
                    "Monitor leaf tips for purple blotch; keep rows aerated.",
                ),
                dosePerAcre = StageDose(ureaKg = 25.0, mopKg = 30.0),
                waterRule = LocalizedText("जमिनीत एकसारखी ओल ठेवा; पाणी साचू देऊ नका", "खेत में समान नमी रखें; पानी रुकने न दें", "Keep even moisture; avoid flooded furrows"),
            ),
            CropStage(
                id = "o4", fromDay = 71, toDay = 98,
                title = LocalizedText("कांदा पोसणे (पालाश हप्ता)", "कंद आकार बढ़ाना (पोटाश)", "Bulb sizing & potash boost"),
                detail = LocalizedText(
                    "चांगल्या रंगासाठी व टिकाऊपणासाठी ००:००:५० चा वापर करा; युरिया टाळा.",
                    "अच्छे रंग और भंडारण क्षमता के लिए 00:00:50 दें; यूरिया रोकें।",
                    "Apply 00:00:50 for shelf-life & weight; stop Urea now.",
                ),
                dosePerAcre = StageDose(potashSprayKg = 1.5, mopKg = 20.0),
                waterRule = LocalizedText("दर १० दिवसांनी हलके पाणी", "हर 10 दिन में हल्का पानी", "Light irrigation every 10 days"),
            ),
            CropStage(
                id = "o5", fromDay = 99, toDay = 120,
                title = LocalizedText("पाणी बंद करणे व काढणी", "पानी बंद और कटाई", "Stop water & curing harvest"),
                detail = LocalizedText(
                    "काढणीपूर्वी १५ दिवस पाणी बंद करा; ५०% माना पडल्यावर कांदा काढून सावलीत सुकवा.",
                    "कटाई से 15 दिन पहले पानी बंद करें; आधे पत्ते झुकने पर निकालें।",
                    "Cut water 15 days pre-harvest; cure bulbs when 50% necks fall.",
                ),
                dosePerAcre = StageDose(custom = LocalizedText("कोणतेही खत किंवा फवारणी करू नका", "कोई खाद या छिड़काव न करें", "No fertilizer or spray needed before harvest")),
                waterRule = LocalizedText("पूर्णपणे पाणी बंद ठेवा", "सिंचाई पूरी तरह बंद रखें", "Stop irrigation completely for curing"),
            ),
        ),
        PlannerCrop.TOMATO to listOf(
            CropStage(
                id = "t1", fromDay = 0, toDay = 18,
                title = LocalizedText("लागवड व बांधणी तयारी", "रोपाई और सहारे की तैयारी", "Establish & stake"),
                detail = LocalizedText("जमिनीत वाफसा राखा आणि मुळांजवळ कुजलेले शेणखत द्या.", "मिट्टी में हल्की नमी रखें और जड़ों के पास सड़ी गोबर खाद दें।", "Keep root zone moist and prep bamboo/wire stakes."),
                dosePerAcre = StageDose(dapKg = 40.0, compostTons = 4.0),
                waterRule = LocalizedText("दर २–३ दिवसांनी हलके पाणी", "हर 2–3 दिन में हल्की सिंचाई", "Light drip every 2–3 days"),
            ),
            CropStage(
                id = "t2", fromDay = 19, toDay = 36, isSpray = true,
                title = LocalizedText("फांद्या फुटणे व चुरडा मुरडा", "शाखा वृद्धि और पत्ता मरोड़ जांच", "Branching & leaf-curl watch"),
                detail = LocalizedText("पांढरी माशी व थ्रिप्सवर लक्ष ठेवा; पिवळे चिकट सापळे लावा.", "सफेद मक्खी व थ्रिप्स देखें; पीले चिपचिपे ट्रैप लगाएं।", "Install yellow sticky traps and watch for whitefly leaf curl."),
                dosePerAcre = StageDose(ureaKg = 25.0, mopKg = 20.0),
                waterRule = LocalizedText("दर ३–४ दिवसांनी ठिबक सिंचन", "हर 3–4 दिन में ड्रिप", "Drip every 3–4 days"),
            ),
            CropStage(
                id = "t3", fromDay = 37, toDay = 55, isSpray = true,
                title = LocalizedText("फुलधारणा व करपा प्रतिबंध", "फूल आना और झुलसा बचाव", "Flowering & blight prevention"),
                detail = LocalizedText("झाडांना आधार बांधा व खालची पाने जमिनीपासून दूर ठेवा.", "पौधों को बांध दें और निचले पत्तों को मिट्टी से ऊपर रखें।", "Tie plants to stakes and protect flowers from early blight."),
                dosePerAcre = StageDose(potashSprayKg = 1.0, ureaKg = 20.0),
                waterRule = LocalizedText("फुलधारणेवेळी पाण्याचा ताण टाळा", "फूल आते समय पानी की कमी न होने दें", "Keep moisture steady during bloom"),
            ),
            CropStage(
                id = "t4", fromDay = 56, toDay = 75,
                title = LocalizedText("फळधारणा व पोषण", "फल विकास और पोषण", "Fruit set & potash feed"),
                detail = LocalizedText("फळांना चांगला आकार व रंग येण्यासाठी पालाशयुक्त खत द्या.", "फलों के आकार व रंग के लिए पोटाश खाद दें।", "Feed Potash for firm fruit size and uniform red color."),
                dosePerAcre = StageDose(mopKg = 30.0, potashSprayKg = 1.5),
                waterRule = LocalizedText("नियमित हलका ओलावा (फळे तडकू देऊ नका)", "नियमित हल्की नमी (फल फटने से बचाएं)", "Consistent drip to avoid fruit cracking"),
            ),
            CropStage(
                id = "t5", fromDay = 76, toDay = 90, isSpray = true,
                title = LocalizedText("तोडणी व फळ पोखरणारी अळी", "तुड़ाई और फल छेदक निगरानी", "Picking & borer watch"),
                detail = LocalizedText("कीड लागलेली फळे वेगळी काढून नष्ट करा; वेळेवर तोडणी करा.", "खराब फल तुरंत अलग करें और समय पर तुड़ाई करें।", "Remove damaged fruit promptly and track mandi rates daily."),
                dosePerAcre = StageDose(potashSprayKg = 1.0),
                waterRule = LocalizedText("तोडणीच्या आधी हलके पाणी", "तुड़ाई से पहले हल्का पानी", "Light water between picking cycles"),
            ),
        ),
        PlannerCrop.COTTON to listOf(
            CropStage(
                id = "c1", fromDay = 0, toDay = 25,
                title = LocalizedText("उगवण व तण व्यवस्थापन", "अंकुरण और निराई", "Emergence & weeding"),
                detail = LocalizedText("पहिली कोळपणी व खुरपणी करा; बुडाशी पाणी साचू देऊ नका.", "पहली निराई-गुड़ाई करें; पानी जमा न होने दें।", "Complete first weeding and ensure drainage."),
                dosePerAcre = StageDose(dapKg = 35.0, compostTons = 3.0),
                waterRule = LocalizedText("पावसावर अवलंबून हलका ओलावा", "हल्की नमी बनाए रखें", "Keep soil aerated; avoid pooling"),
            ),
            CropStage(
                id = "c2", fromDay = 26, toDay = 55, isSpray = true,
                title = LocalizedText("रसशोषक कीड व वाढ", "रस चूसने वाले कीट और बढ़वार", "Sucking pest watch"),
                detail = LocalizedText("मावा, तुडतुडे तपासा व निंबोळी अर्काची प्रतिबंधात्मक फवारणी करा.", "चेपा, हरा तेला जांचें और नीम अर्क छिड़कें।", "Check undersides for aphids/jassids; spray neem extract."),
                dosePerAcre = StageDose(ureaKg = 40.0),
                waterRule = LocalizedText("ताण पडल्यास हलके पाणी", "सूखे पर हल्की सिंचाई", "Irrigate if leaves droop at midday"),
            ),
            CropStage(
                id = "c3", fromDay = 56, toDay = 90, isSpray = true,
                title = LocalizedText("पाते व फुलधारणा काळजी", "कलियां व फूल बनने का समय", "Square & boll initiation"),
                detail = LocalizedText("कामगंध सापळे लावून गुलाबी बोंड अळीवर लक्ष ठेवा.", "फेरोमोन ट्रैप लगाकर गुलाबी सुंडी की निगरानी करें।", "Set up pheromone traps to track pink bollworm moths."),
                dosePerAcre = StageDose(ureaKg = 35.0, mopKg = 25.0),
                waterRule = LocalizedText("फुलधारणेवेळी पाण्याचा ताण पडू देऊ नका", "फूल आने पर पानी की कमी न होने दें", "Critical irrigation window"),
            ),
            CropStage(
                id = "c4", fromDay = 91, toDay = 125,
                title = LocalizedText("बोंड पोसण्याची अवस्था", "बोंड विकसित होने का समय", "Boll development"),
                detail = LocalizedText("बोंडे वजनदार होण्यासाठी पालाश फवारणी उपयुक्त ठरते.", "बोंड के वजन के लिए पोटाश स्प्रे करें।", "Apply foliar Potash for uniform boll weight."),
                dosePerAcre = StageDose(potashSprayKg = 1.5),
                waterRule = LocalizedText("दर १२–१४ दिवसांनी पाणी", "हर 12–14 दिन में पानी", "Irrigate every 12–14 days"),
            ),
            CropStage(
                id = "c5", fromDay = 126, toDay = 150,
                title = LocalizedText("बोंड फुटणे व वेचणी", "बोंड खिलना और चुनाई", "Boll opening & picking"),
                detail = LocalizedText("कोरड्या वातावरणात स्वच्छ कापसाची वेचणी करा व साठवा.", "साफ मौसम में कपास चुनें और सूखी जगह रखें।", "Pick clean dry cotton in morning hours."),
                dosePerAcre = StageDose(custom = LocalizedText("खते बंद करा", "खाद बंद करें", "No fertilizer needed")),
                waterRule = LocalizedText("पाणी कमी / बंद करा", "पानी बंद करें", "Stop irrigation for clean opening"),
            ),
        ),
        PlannerCrop.MAIZE to listOf(
            CropStage(
                id = "m1", fromDay = 0, toDay = 20,
                title = LocalizedText("उगवण व सुरुवातीची तण काढणी", "अंकुरण और निराई", "Early weeding"),
                detail = LocalizedText("पहिले ३ आठवडे शेत तणमुक्त ठेवा.", "पहले 3 हफ्ते खेत खरपतवार मुक्त रखें।", "Keep rows weed-free for the first 3 weeks."),
                dosePerAcre = StageDose(dapKg = 40.0, compostTons = 2.0),
                waterRule = LocalizedText("हल्का वाफसा राखा", "हल्की नमी बनाए रखें", "Keep seedbed lightly moist"),
            ),
            CropStage(
                id = "m2", fromDay = 21, toDay = 42, isSpray = true,
                title = LocalizedText("लष्करी अळी (FAW) तपासणी", "फॉल आर्मीवर्म (सुंडी) जांच", "Fall armyworm check"),
                detail = LocalizedText("पोंग्यात अळीची विष्ठा दिसताच उपाय करा आणि युरिया द्या.", "पोंगे में क्षति दिखने पर तुरंत उपचार व यूरिया दें।", "Inspect leaf whorls closely and apply Nitrogen."),
                dosePerAcre = StageDose(ureaKg = 40.0),
                waterRule = LocalizedText("दर ८–१० दिवसांनी पाणी", "हर 8–10 दिन में सिंचाई", "Irrigate every 8–10 days"),
            ),
            CropStage(
                id = "m3", fromDay = 43, toDay = 65,
                title = LocalizedText("वाढीचा टप्पा व खत", "बढ़वार व दूसरी खाद", "Knee-high top dress"),
                detail = LocalizedText("झाडांना माती लावून घ्या जेणेकरून वाऱ्याने पडणार नाहीत.", "पौधों के चारों ओर मिट्टी चढ़ाएं।", "Earth up rows so stalks resist wind lodging."),
                dosePerAcre = StageDose(ureaKg = 35.0, mopKg = 20.0),
                waterRule = LocalizedText("नियमित ओलावा ठेवा", "नियमित नमी रखें", "Steady moisture"),
            ),
            CropStage(
                id = "m4", fromDay = 66, toDay = 88,
                title = LocalizedText("तुरा व कणीस भरणे", "दाने भरने का समय", "Tasseling & grain fill"),
                detail = LocalizedText("तुरा येताना व दाणे भरताना पाण्याचा ताण पडू देऊ नका.", "दाने भरते समय पानी की कमी बिल्कुल न होने दें।", "Most water-sensitive stage — do not miss irrigation."),
                dosePerAcre = StageDose(potashSprayKg = 1.0),
                waterRule = LocalizedText("दर ६–७ दिवसांनी पाणी अत्यावश्यक", "हर 6–7 दिन में पानी ज़रूरी", "Water every 6–7 days"),
            ),
            CropStage(
                id = "m5", fromDay = 89, toDay = 105,
                title = LocalizedText("दाणे पक्व व काढणी", "पक्वता व कटाई", "Maturity & harvest"),
                detail = LocalizedText("दाणे कडक व कणीस पिवळसर झाल्यावर काढणी करून वाळवा.", "दाने सख्त होने पर कटाई करके सुखाएं।", "Harvest when kernels dent hard and husks dry."),
                dosePerAcre = StageDose(custom = LocalizedText("खते बंद करा", "खाद बंद करें", "Stop all fertilizers")),
                waterRule = LocalizedText("पाणी बंद ठेवा", "पानी बंद रखें", "Stop irrigation"),
            ),
        ),
    )

    fun stagesFor(crop: PlannerCrop): List<CropStage> = schedules[crop].orEmpty()

    fun defaultPlotName(crop: PlannerCrop, lang: AppLanguage): String = when (crop) {
        PlannerCrop.BANANA -> LocalizedText("केळी #1", "केला #1", "Banana #1").get(lang)
        PlannerCrop.ONION -> LocalizedText("कांदा #1", "प्याज #1", "Onion #1").get(lang)
        PlannerCrop.TOMATO -> LocalizedText("टोमॅटो #1", "टमाटर #1", "Tomato #1").get(lang)
        PlannerCrop.COTTON -> LocalizedText("कापूस #1", "कपास #1", "Cotton #1").get(lang)
        PlannerCrop.MAIZE -> LocalizedText("मका #1", "मक्का #1", "Maize #1").get(lang)
    }

    private fun fmtNum(n: Double): String {
        val r = round(n * 10.0) / 10.0
        return if (floor(r) == r) r.toInt().toString() else String.format("%.1f", r)
    }

    fun formatScaledDose(stage: CropStage, acres: Double, lang: AppLanguage): String? {
        val d = stage.dosePerAcre ?: return null
        d.custom?.let { return it.get(lang) }

        val parts = mutableListOf<String>()
        val kg = if (lang == AppLanguage.EN) "kg" else "किलो"
        val ton = if (lang == AppLanguage.EN) "t" else "टन"

        d.compostTons?.let {
            val lbl = LocalizedText("शेणखत", "गोबर खाद", "FYM").get(lang)
            parts.add("$lbl ${fmtNum(it * acres)} $ton")
        }
        d.dapKg?.let {
            val lbl = if (lang == AppLanguage.EN) "DAP" else "डीएपी"
            parts.add("$lbl ${fmtNum(it * acres)} $kg")
        }
        d.ureaKg?.let {
            val lbl = LocalizedText("युरिया", "यूरिया", "Urea").get(lang)
            parts.add("$lbl ${fmtNum(it * acres)} $kg")
        }
        d.mopKg?.let {
            val lbl = LocalizedText("पालाश", "पोटाश", "MOP").get(lang)
            parts.add("$lbl ${fmtNum(it * acres)} $kg")
        }
        d.potashSprayKg?.let {
            parts.add("00:00:50 ${fmtNum(it * acres)} $kg")
        }
        return parts.takeIf { it.isNotEmpty() }?.joinToString(" + ")
    }

    fun computePlotFinance(
        plot: FarmPlot,
        logs: List<PlotLogEntry>,
        sales: List<PlotSaleEntry>,
        liveModalRate: Double?,
    ): PlotFinance {
        val totalSpent = logs.sumOf { it.costInr }
        val realizedRevenue = sales.sumOf { it.qtlSold * it.ratePerQtl }
        val totalSoldQtl = round(sales.sumOf { it.qtlSold } * 10.0) / 10.0
        val estYieldQtl = (estYieldQtlPerAcre[plot.crop] ?: 0.0) * plot.acres
        val estRevenue = if (liveModalRate != null && liveModalRate > 0 && estYieldQtl > 0) {
            round(liveModalRate * estYieldQtl)
        } else {
            null
        }
        val isRealized = realizedRevenue > 0
        val displayRevenue = if (isRealized) realizedRevenue else estRevenue
        val netProfit = displayRevenue?.let { it - totalSpent }
        val breakEvenPerQtl = if (totalSpent > 0 && estYieldQtl > 0) {
            ceil(totalSpent / estYieldQtl)
        } else {
            null
        }
        return PlotFinance(
            totalSpent = totalSpent,
            realizedRevenue = realizedRevenue,
            totalSoldQtl = totalSoldQtl,
            estYieldQtl = estYieldQtl,
            estRevenue = estRevenue,
            displayRevenue = displayRevenue,
            isRealized = isRealized,
            netProfit = netProfit,
            breakEvenPerQtl = breakEvenPerQtl,
        )
    }
}
