package com.shivar.krishimitra.ui.planner

import android.content.Context
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.data.model.CropStage
import com.shivar.krishimitra.data.model.FarmPlot
import com.shivar.krishimitra.data.model.LocalizedText
import com.shivar.krishimitra.data.model.PlannerCrop
import com.shivar.krishimitra.data.model.StageDose
import kotlin.math.round

enum class IrrigationMode(val wire: String, val label: LocalizedText) {
    DRIP("drip", LocalizedText("ठिबक", "ड्रिप", "Drip")),
    FURROW("furrow", LocalizedText("पाटपाणी", "पाट सिंचाई", "Furrow"));

    fun next(): IrrigationMode = if (this == DRIP) FURROW else DRIP

    companion object {
        fun fromWire(raw: String?): IrrigationMode =
            entries.firstOrNull { it.wire.equals(raw, ignoreCase = true) } ?: DRIP
    }
}

enum class SoilProfileType(val wire: String, val label: LocalizedText) {
    BLACK_HEAVY("heavy_black", LocalizedText("भारी काळी", "भारी काली", "Heavy Black")),
    MEDIUM("medium", LocalizedText("मध्यम", "मध्यम", "Medium")),
    LIGHT("light", LocalizedText("हलकी जमीन", "हल्की मिट्टी", "Light Soil"));

    fun next(): SoilProfileType = when (this) {
        BLACK_HEAVY -> MEDIUM
        MEDIUM -> LIGHT
        LIGHT -> BLACK_HEAVY
    }

    companion object {
        fun fromWire(raw: String?): SoilProfileType =
            entries.firstOrNull { it.wire.equals(raw, ignoreCase = true) } ?: BLACK_HEAVY
    }
}

enum class YieldGoalMode(val wire: String, val label: LocalizedText) {
    PROGRESSIVE_HIGH("high_yield", LocalizedText("प्रगतशील उच्च उत्पादन", "रिकॉर्ड उपज", "High-Yield")),
    BALANCED_COST("balanced", LocalizedText("संतुलित खर्च", "संतुलित खर्च", "Balanced"));

    fun next(): YieldGoalMode = if (this == PROGRESSIVE_HIGH) BALANCED_COST else PROGRESSIVE_HIGH

    companion object {
        fun fromWire(raw: String?): YieldGoalMode =
            entries.firstOrNull { it.wire.equals(raw, ignoreCase = true) } ?: PROGRESSIVE_HIGH
    }
}

data class PlotPlanFilters(
    val irrigation: IrrigationMode = IrrigationMode.DRIP,
    val soil: SoilProfileType = SoilProfileType.BLACK_HEAVY,
    val goal: YieldGoalMode = YieldGoalMode.PROGRESSIVE_HIGH,
) {
    fun yieldMultiplier(): Double = when {
        irrigation == IrrigationMode.DRIP && goal == YieldGoalMode.PROGRESSIVE_HIGH -> 1.15
        irrigation == IrrigationMode.FURROW && goal == YieldGoalMode.BALANCED_COST -> 0.90
        irrigation == IrrigationMode.FURROW -> 0.95
        else -> 1.0
    }
}

object PlotFilterStore {
    private const val PREFS_NAME = "shivar_plot_filters"

    fun load(context: Context, plotId: String): PlotPlanFilters {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(plotId, null) ?: return PlotPlanFilters()
        val parts = raw.split("|")
        return PlotPlanFilters(
            irrigation = IrrigationMode.fromWire(parts.getOrNull(0)),
            soil = SoilProfileType.fromWire(parts.getOrNull(1)),
            goal = YieldGoalMode.fromWire(parts.getOrNull(2)),
        )
    }

    fun save(context: Context, plotId: String, filters: PlotPlanFilters) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(plotId, "${filters.irrigation.wire}|${filters.soil.wire}|${filters.goal.wire}")
            .apply()
    }
}

data class FilteredStageGuidance(
    val scaledDose: ScaledFertilizerDose?,
    val methodNote: String?,
    val soilNote: String?,
    val waterRuleText: String?,
    val progressiveTip: String?,
)

data class SeasonInputSummary(
    val totalScaled: ScaledFertilizerDose,
    val wsGradeTotals: Map<String, Double>,
    val targetYieldQtl: Double,
    val lines: List<Pair<String, String>>,
)

object PlannerFilters {

    /**
     * Adapts stage fertilizer dose, water rule, and progressive high-yield tips based on
     * the farmer's exact field filters (Drip vs Furrow, Black/Medium/Light soil, Goal).
     */
    fun adaptDoseForFilters(
        stage: CropStage,
        acres: Double,
        filters: PlotPlanFilters,
        lang: AppLanguage,
    ): FilteredStageGuidance {
        val baseDose = stage.dosePerAcre
        val adjustedDose = if (baseDose != null && filters.soil == SoilProfileType.LIGHT && baseDose.compostTons != null) {
            baseDose.copy(compostTons = PlannerFinance.round1(baseDose.compostTons * 1.25))
        } else {
            baseDose
        }
        val scaled = adjustedDose?.let { PlannerFinance.scaleRawDose(it, acres, lang) }

        val methodNote: String? = when {
            filters.irrigation == IrrigationMode.FURROW && baseDose != null &&
                (baseDose.wsGradeLabel != null || (baseDose.calciumNitrateKg ?: 0.0) > 0.0) -> {
                val grade = baseDose.wsGradeLabel ?: "CaNO₃"
                LocalizedText(
                    "पाटपाणी पर्याय: ठिबक नसल्यामुळे $grade विद्राव्य खत सरीतून मुळांशी द्या किंवा 75 ग्रॅम / 15 लि. पंप फवारणी करून घ्या.",
                    "पाट सिंचाई विकल्प: ड्रिप न होने पर $grade घुलनशील खाद जड़ों में दें या 75 ग्राम / 15 ली. पंप से फोलियर स्प्रे करें।",
                    "Furrow alternative: without drip, band-apply soluble $grade at the root zone or foliar-spray @ 75 g / 15L pump.",
                ).get(lang)
            }
            filters.irrigation == IrrigationMode.DRIP && baseDose != null && baseDose.wsGradeLabel != null -> {
                LocalizedText(
                    "ठिबकद्वारे द्या: ${baseDose.wsGradeLabel} आठवड्याला लहान हप्त्यांत विभागून सोडल्यास शोषण सर्वाधिक होते.",
                    "ड्रिप द्वारा दें: ${baseDose.wsGradeLabel} को साप्ताहिक छोटी किस्तों में चलाने से अवशोषण बढ़ता है।",
                    "Via drip: split ${baseDose.wsGradeLabel} into weekly fertigation doses for peak uptake.",
                ).get(lang)
            }
            else -> null
        }

        val soilNote: String? = when {
            filters.soil == SoilProfileType.LIGHT && (baseDose?.ureaKg ?: 0.0) > 0.0 -> {
                LocalizedText(
                    "हलकी जमीन टीप: नत्र (युरिया) वाहून जाऊ नये म्हणून एकाच वेळी न देता २–३ छोट्या हप्त्यांत द्या; शेणखत +25% वाढवले आहे.",
                    "हल्की मिट्टी नोट: यूरिया बहकर नुकसान न हो, इसलिए 2–3 छोटी किस्तों में दें; गोबर खाद +25% बढ़ाई गई है।",
                    "Light soil tip: split Urea into 2–3 smaller rounds to prevent leaching; basal FYM boosted +25%.",
                ).get(lang)
            }
            filters.soil == SoilProfileType.BLACK_HEAVY &&
                ((baseDose?.dapKg ?: 0.0) > 0.0 || (baseDose?.sspKg ?: 0.0) > 0.0 || (baseDose?.zincSulphateKg ?: 0.0) > 0.0) -> {
                LocalizedText(
                    "भारी काळी जमीन (pH 7.6–8.2): स्फुरद व झिंक अडकू नये म्हणून शेणखतात PSB/मायकोरायझा मिसळून द्या व निचरा खुला ठेवा.",
                    "भारी काली मिट्टी (pH 7.6–8.2): फॉस्फोरस व जिंक लॉक होने से बचाने हेतु गोबर खाद में PSB/माइकोराइजा मिलाएं।",
                    "Heavy black soil (pH 7.6–8.2): pair P/Zn with PSB/Mycorrhiza-enriched FYM to unlock bound nutrients and keep drainage clear.",
                ).get(lang)
            }
            else -> null
        }

        val baseWater = stage.waterRule?.get(lang)
        val adaptedWater = when {
            baseWater == null -> null
            filters.irrigation == IrrigationMode.FURROW &&
                (baseWater.contains("ठिबक") || baseWater.contains("ड्रिप") || baseWater.contains("drip", ignoreCase = true)) -> {
                LocalizedText(
                    "पाटपाणी: सरी-वरंब्याने वाफसा टिकेल इतकेच हलके पाणी द्या; झाडाच्या बुडाशी पाणी साचू देऊ नका.",
                    "पाट सिंचाई: मेड़-नाली में हल्की नमी रखें; तने के पास पानी जमा न होने दें।",
                    "Furrow watering: light alternate-furrow irrigation to keep root zone aerated without pooling.",
                ).get(lang)
            }
            else -> baseWater
        }

        val progressiveTip = if (filters.goal == YieldGoalMode.PROGRESSIVE_HIGH) {
            progressiveTipForStage(stage.id, lang)
        } else {
            null
        }

        return FilteredStageGuidance(
            scaledDose = scaled,
            methodNote = methodNote,
            soilNote = soilNote,
            waterRuleText = adaptedWater,
            progressiveTip = progressiveTip,
        )
    }

    /**
     * Concrete zero/low-cost progressive grower practices verified by ICAR, MPKV Rahuri,
     * KVK Jalgaon, and Maharashtra high-yield growers.
     */
    fun progressiveTipForStage(stageId: String, lang: AppLanguage): String? = when (stageId) {
        "b1" -> LocalizedText(
            "प्रगतशील टीप (समृद्ध शेणखत): 1 टन शेणखतात ट्रायकोडर्मा 2kg + स्युडोमोनास 2kg + PSB 1 लि. + KMB 1 लि. सावलीत 15 दिवस मुरवून द्या; एकरी 4kg मायकोरायझा (VAM) जोडा.",
            "प्रगतिशील टिप: 1 टन गोबर खाद में ट्राइकोडर्मा 2kg + स्यूडोमोनास 2kg + PSB 1L + KMB 1L 15 दिन समृद्ध कर डालें; 4kg/एकड़ माइकोराइजा (VAM) मिलाएं।",
            "High-yield tip: shade-enrich 1 t FYM for 15 days with Trichoderma (2 kg) + Pseudomonas (2 kg) + PSB (1 L) + KMB (1 L), plus 4 kg/acre VAM Mycorrhiza.",
        ).get(lang)
        "b3" -> LocalizedText(
            "प्रगतशील टीप: झाडावर किमान 12–14 निरोगी हिरवी पाने राखा — हीच पाने घड पोसण्याचा मुख्य कारखाना असतात. फक्त खालची जुनी रोगट पानेच कापा.",
            "प्रगतिशील टिप: पौधे पर कम से कम 12–14 हरी पत्तियां सुरक्षित रखें — यही घड़ का वजन भरती हैं। केवल गंभीर रोगी निचली पत्तियां ही हटाएं।",
            "High-yield tip: protect at least 12–14 healthy green leaves — they are the carbohydrate factory for a 35–42 kg bunch.",
        ).get(lang)
        "b4" -> LocalizedText(
            "प्रगतशील टीप: बोअरवेलचे क्षारयुक्त पाणी असल्यास 3 महिन्यांतून एकदा ठिबक लाईन अ‍ॅसिड फ्लश करून ड्रीपर मोकळे ठेवा.",
            "प्रगतिशील टिप: खारे बोरवेल पानी में हर 3 महीने पर ड्रिप एसिड फ्लश करें ताकि हर पौधे को बराबर खाद-पानी मिले।",
            "High-yield tip: acid-flush hard-water drip lines every 3 months so every banana plant receives equal fertigation.",
        ).get(lang)
        "b5" -> LocalizedText(
            "प्रगतशील टीप (निर्यातक्षम ३५–४२ किलो घड): शेवटची फणी उघडल्यावर ७–८ दिवसांनी कमळ तोडा, फक्त ८–१० एकसारख्या फण्या ठेवा आणि घडावर निळी स्कर्टिंग बॅग घालून बोरॉन (1g/L) + 00:00:50 फवारा.",
            "प्रगतिशील टिप (35–42 किलो घड़): आखिरी पंजा खुलने के 7–8 दिन बाद नर फूल काटें, 8–10 एकसमान पंजे रखें, नीली स्कर्टिंग बैग चढ़ाएं और बोरॉन (1g/L) + 00:00:50 स्प्रे करें।",
            "High-yield tip (35–42 kg export bunch): denavel male bud 7–8 days post last hand, keep 8–10 uniform hands, add blue skirting bag, and spray Boron (1 g/L) + 00:00:50.",
        ).get(lang)
        "o1" -> LocalizedText(
            "प्रगतशील टीप (गादीवाफा): सपाट वाफ्याऐवजी १२० सें.मी. गादीवाफा (Raised Bed) व २ ठिबक नळ्या वापरल्यास मूळकुज टळून उत्पादन २५–३०% वाढते.",
            "प्रगतिशील टिप (गादीवाफा): 120 सेमी चौड़े उठे बेड व दो ड्रिप लाइन से जड़ सड़न रुकती है और उपज 25–30% बढ़ती है।",
            "High-yield tip: 120 cm raised broad-beds (gadiwafa) with twin drip lines prevent basal rot and lift yield 25–30%.",
        ).get(lang)
        "o2" -> LocalizedText(
            "प्रगतशील टीप: एकरी १५–२० निळे चिकट सापळे पिकाच्या उंचीवर लावा व प्रत्येक फवारणीत नॉन-आयोनिक स्टिकर (15 मि.ली./पंप) आवर्जून घ्या.",
            "प्रगतिशील टिप: प्रति एकड़ 15–20 नीले चिपचिपे ट्रैप लगाएं और हर स्प्रे में स्टिकर (15 मि.ली./पंप) जरूर मिलाएं।",
            "High-yield tip: install 15–20 blue sticky traps/acre and always add sticker (15 ml/15L pump) on waxy onion leaves.",
        ).get(lang)
        "o4" -> LocalizedText(
            "प्रगतशील टीप (चाळीत टिकाऊपणा): दिवस ५५ ला 00:52:34 + चिलेटेड ग्रेड-२ (30 मि.ली./पंप) आणि दिवस ७५ ला 00:00:50 + बोरॉन (15 ग्रॅम/पंप) फवारल्याने एकगर्भी, घट्ट कांदा मिळतो.",
            "प्रगतिशील टिप (लंबा भंडारण): दिन 55 पर 00:52:34 + ग्रेड-II (30 मि.ली./पंप) और दिन 75 पर 00:00:50 + बोरॉन (15 ग्राम/पंप) छिड़कें।",
            "High-yield tip: Day-55 00:52:34 + Grade-II (30 ml/pump) and Day-75 00:00:50 + Boron (15 g/pump) build firm, single-center storage bulbs.",
        ).get(lang)
        "t1" -> LocalizedText(
            "प्रगतशील टीप: गादीवाफ्यावर २५–३० मायक्रॉन सिल्व्हर-ब्लॅक मल्चिंग पेपर (चंदेरी बाजू वर) लावल्याने पांढरी माशी व तण दोन्ही मोठ्या प्रमाणात कमी होतात.",
            "प्रगतिशील टिप: 25–30 माइक्रॉन सिल्वर-ब्लैक मल्चिंग (चांदी सतह ऊपर) से सफेद मक्खी व खरपतवार दोनों घटते हैं।",
            "High-yield tip: 25–30 micron silver-black mulch (silver side up) deters whitefly leaf curl and locks uniform moisture.",
        ).get(lang)
        "t2", "t3" -> LocalizedText(
            "प्रगतशील टीप: पहिल्या फुलाच्या घडाखालील अनावश्यक खालचे फुटवे काढून टाका व १०व्या दिवशी ह्युमिक अ‍ॅसिड + ट्रायकोडर्मा आळवणी करा — फळांचा आकार मोठा होतो.",
            "प्रगतिशील टिप: पहले फूल के गुच्छे के नीचे के फालतू कल्ले हटाएं और दिन 10 पर ह्यूमिक + ट्राइकोडर्मा ड्रेन्चिंग करें।",
            "High-yield tip: prune unproductive suckers below the first flower truss and drench Humic + Trichoderma for bigger, cleaner fruit sets.",
        ).get(lang)
        "c3" -> LocalizedText(
            "प्रगतशील टीप: पात्या व फुलधारणेवेळी पातेगळ रोखण्यासाठी १२:६१:०० व बोरॉनचा (15 ग्रॅम/पंप) समतोल वापर करा.",
            "प्रगतिशील टिप: फूल-कली झड़ना रोकने हेतु 12:61:00 व बोरॉन (15 ग्राम/पंप) का संतुलित उपयोग करें।",
            "High-yield tip: add Boron (15 g/15L pump) with 12:61:00 during square set to sharply reduce pategal shedding.",
        ).get(lang)
        "c4" -> LocalizedText(
            "प्रगतशील टीप (शेंडा खुडणे): ९०–१०० दिवसांनी (४–४.५ फूट उंची) मुख्य खोडाचा वरचा शेंडा खुडा — अन्नरस उंचीऐवजी थेट फळफांद्या व बोंडांमध्ये जातो!",
            "प्रगतिशील टिप (शीर्ष कटाई): 90–100 दिन पर (4–4.5 फीट ऊंचाई) मुख्य तने का ऊपरी सिरा तोड़ें — पोषण सीधा बोंडों में जाएगा!",
            "High-yield tip (detopping): pinch top 2–3 in at 90–100 DAS (4–4.5 ft tall) to redirect sap straight into heavier bolls.",
        ).get(lang)
        "m1" -> LocalizedText(
            "प्रगतशील टीप: बियाण्यास अॅझोस्पिरिलम + PSB प्रक्रिया करा व झिंक सल्फेट (10 किलो/एकर) शेणखतात ७ दिवस मुरवून द्या.",
            "प्रगतिशील टिप: बीज को एजोस्पिरिलम + PSB से उपचारित करें और जिंक सल्फेट को 7 दिन गोबर खाद में मिलाकर डालें।",
            "High-yield tip: treat seed with Azospirillum + PSB and incubate Zinc Sulphate in FYM for 7 days before basal application.",
        ).get(lang)
        "m3" -> LocalizedText(
            "प्रगतशील टीप (टोकापर्यंत कणीस भरणे): तुरा येण्यापूर्वी (४५–५० दिवस) 00:52:34 (75 ग्रॅम) + बोरॉन (20 ग्रॅम) / 15 लि. पंप फवारल्याने परागीभवन सुधारते.",
            "प्रगतिशील टिप: तुरा आने से पहले (45–50 दिन) 00:52:34 (75g) + बोरॉन (20g) / 15 ली. पंप स्प्रे से भुट्टा सिरे तक भरता है।",
            "High-yield tip: pre-tasseling foliar 00:52:34 (75 g) + Boron (20 g) / 15L pump boosts pollination for full tip-filled cobs.",
        ).get(lang)
        "bj1" -> LocalizedText(
            "प्रगतशील टीप (गोसावी व अर्गटमुक्त बाजरी): २०% मिठाच्या पाण्यातून खराब बियाणे वेगळे करा व लोह-झिंक समृद्ध 'धनशक्ती' वाण निवडा.",
            "प्रगतिशील टिप: 20% नमक घोल से अरगट दाने निकालें और आयरन-युक्त 'धनशक्ति' किस्म चुनें।",
            "High-yield tip: skim Ergot in 20% brine before sowing and pick iron-biofortified Dhanshakti for dryland Jalgaon soils.",
        ).get(lang)
        "jw3" -> LocalizedText(
            "प्रगतशील टीप (दादर ज्वारी): ५५–६० दिवसांचे पोटरी अवस्थेतील एकच संरक्षित पाणी कणसाची लांबी व दाणे सर्वाधिक वाढवते.",
            "प्रगतिशील टिप: 55–60 दिन पर गभोट अवस्था की एक संरक्षित सिंचाई बाली की लंबाई व दाने सबसे अधिक बढ़ाती है।",
            "High-yield tip: a single protective irrigation at the 55–60 DAS boot stage delivers the biggest yield jump in Dadar Jowar.",
        ).get(lang)
        "sb1" -> LocalizedText(
            "प्रगतशील टीप (FIR + BBF): प्रथम बुरशीनाशक → कीटकनाशक → शेवटी रायझोबियम+PSB लावा व रुंद वरंबा सरी (BBF) वर पेरणी करून उत्पादन २५% वाढवा.",
            "प्रगतिशील टिप: FIR बीजोपचार क्रम अपनाएं और BBF चौड़ी मेड़-नाली से बोएं — उपज 25% तक बढ़ती है।",
            "High-yield tip: strict FIR seed sequence + BBF furrows protect nodulation during monsoon breaks and lift yield up to 25%.",
        ).get(lang)
        "gr2" -> LocalizedText(
            "प्रगतशील टीप (३५ दिवसांनी शेंडा खुडणे): फुले येण्यापूर्वी वरचा २–३ सें.मी. कोवळा शेंडा खुडल्याने फांद्या व घाटे २०–३०% जास्त लागतात!",
            "प्रगतिशील टिप: 35 दिन पर शीर्ष निपिंग करने से शाखाएं व घेंटे 20–30% अधिक लगते हैं!",
            "High-yield tip (nipping): pinch top 2–3 cm tender shoots at 30–35 DAS to boost pod-bearing branches by 20–30%.",
        ).get(lang)
        "wh2" -> LocalizedText(
            "प्रगतशील टीप (२१-दिवस CRI पाणी): गव्हाचे मुकुट मुळांचे पाणी अजिबात चुकवू नका — यानंतरच ४५ किलो (१ गोणी) युरिया द्या.",
            "प्रगतिशील टिप: 21वें दिन की CRI सिंचाई बिल्कुल न चूकें और इसके ठीक बाद 1 बोरी (45kg) यूरिया दें।",
            "High-yield tip: never delay the 21-DAS Crown Root Initiation irrigation — apply 1 full 45 kg Urea bag right after.",
        ).get(lang)
        "tr2" -> LocalizedText(
            "प्रगतशील टीप (छत्रीसारखी तूर): ४५ व ७५ दिवसांनी मुख्य शेंडा खुडून घ्या — झाडाची उंची न वाढता सर्व बाजूंना भरपूर शेंगा लागतात.",
            "प्रगतिशील टिप: 45 व 75 दिन पर पिंचिंग से पौधा छतरी जैसा फैलकर दुगनी फलियां देता है।",
            "High-yield tip: two light pinchings at 45 & 75 DAS turn tall Tur plants into compact, heavy-podded canopies.",
        ).get(lang)
        "br3" -> LocalizedText(
            "प्रगतशील टीप (GI भरीत वांगी): आठवड्यातून दोनदा कोमेजलेले शेंडे कापून गाडून टाकल्यास शेंडा अळीवरील औषधांचा खर्च निम्मा होतो!",
            "प्रगतिशील टिप: सप्ताह में दो बार मुरझाई टहनियां काटकर दबाने से कीटनाशक खर्च आधा रह जाता है!",
            "High-yield tip: clipping and burying drooping BSFB shoots twice weekly cuts chemical spray costs in half.",
        ).get(lang)
        else -> null
    }

    /**
     * Computes full-season fertilizer & bag checklist across all stages for the plot's exact acres & filters.
     */
    fun computeSeasonTotalChecklist(
        crop: PlannerCrop,
        acres: Double,
        filters: PlotPlanFilters,
        lang: AppLanguage,
    ): SeasonInputSummary {
        val safeAcres = acres.coerceAtLeast(0.1)
        val stages = AgronomySchedules.stagesFor(crop)

        var compost = 0.0
        var neem = 0.0
        var ssp = 0.0
        var dap = 0.0
        var urea = 0.0
        var mop = 0.0
        var sulphur = 0.0
        var zinc = 0.0
        var caNitrate = 0.0
        val wsTotals = linkedMapOf<String, Double>()

        stages.forEach { st ->
            val d = st.dosePerAcre ?: return@forEach
            val baseCompost = (d.compostTons ?: 0.0) * if (filters.soil == SoilProfileType.LIGHT) 1.25 else 1.0
            compost += baseCompost * safeAcres
            neem += (d.neemCakeKg ?: 0.0) * safeAcres
            ssp += (d.sspKg ?: 0.0) * safeAcres
            dap += (d.dapKg ?: 0.0) * safeAcres
            urea += (d.ureaKg ?: 0.0) * safeAcres
            mop += (d.mopKg ?: 0.0) * safeAcres
            sulphur += (d.sulphurKg ?: 0.0) * safeAcres
            zinc += (d.zincSulphateKg ?: 0.0) * safeAcres
            caNitrate += (d.calciumNitrateKg ?: 0.0) * safeAcres
            if (d.wsGradeLabel != null && d.wsGradeKg != null) {
                wsTotals[d.wsGradeLabel] = (wsTotals[d.wsGradeLabel] ?: 0.0) + d.wsGradeKg * safeAcres
            }
        }

        val scaled = ScaledFertilizerDose(
            ureaKg = PlannerFinance.round1(urea),
            dapKg = PlannerFinance.round1(dap),
            sspKg = PlannerFinance.round1(ssp),
            mopKg = PlannerFinance.round1(mop),
            neemCakeKg = PlannerFinance.round1(neem),
            sulphurKg = PlannerFinance.round1(sulphur),
            zincSulphateKg = PlannerFinance.round1(zinc),
            calciumNitrateKg = PlannerFinance.round1(caNitrate),
            compostTons = PlannerFinance.round1(compost),
            ureaBags = PlannerFinance.round1(urea / AgronomySchedules.UREA_BAG_WEIGHT_KG),
            dapBags = PlannerFinance.round1(dap / AgronomySchedules.STD_BAG_WEIGHT_KG),
            sspBags = PlannerFinance.round1(ssp / AgronomySchedules.STD_BAG_WEIGHT_KG),
            mopBags = PlannerFinance.round1(mop / AgronomySchedules.STD_BAG_WEIGHT_KG),
        )

        val kgLbl = if (lang == AppLanguage.EN) "kg" else "किलो"
        val tonLbl = if (lang == AppLanguage.EN) "t" else "टन"
        val bagWord = when (lang) {
            AppLanguage.MR -> "गोणी"
            AppLanguage.HI -> "बोरी"
            AppLanguage.EN -> "bags"
        }
        fun bagFmt(qtyKg: Double, bags: Double, w: Int): String {
            val bUnit = if (lang == AppLanguage.EN && PlannerFinance.round1(bags) == 1.0) "bag" else bagWord
            return "${PlannerFinance.formatQty(qtyKg)} $kgLbl (${PlannerFinance.formatQty(bags)} $bUnit · ${w}kg)"
        }

        val lines = buildList {
            if (scaled.compostTons > 0) add(LocalizedText("शेणखत (FYM)", "गोबर खाद", "FYM Compost").get(lang) to "${PlannerFinance.formatQty(scaled.compostTons)} $tonLbl")
            if (scaled.neemCakeKg > 0) add(LocalizedText("निंबोळी पेंड", "नीम खली", "Neem Cake").get(lang) to "${PlannerFinance.formatQty(scaled.neemCakeKg)} $kgLbl")
            if (scaled.sspKg > 0) add("SSP" to bagFmt(scaled.sspKg, scaled.sspBags, 50))
            if (scaled.dapKg > 0) add(LocalizedText("डीएपी (DAP)", "डीएपी (DAP)", "DAP").get(lang) to bagFmt(scaled.dapKg, scaled.dapBags, 50))
            if (scaled.ureaKg > 0) add(LocalizedText("युरिया (Urea)", "यूरिया (Urea)", "Urea").get(lang) to bagFmt(scaled.ureaKg, scaled.ureaBags, 45))
            if (scaled.mopKg > 0) add(LocalizedText("पालाश (MOP)", "पोटाश (MOP)", "MOP (Potash)").get(lang) to bagFmt(scaled.mopKg, scaled.mopBags, 50))
            if (scaled.sulphurKg > 0) add(LocalizedText("गंधक (Sulphur)", "सल्फर", "Bentonite Sulphur").get(lang) to "${PlannerFinance.formatQty(scaled.sulphurKg)} $kgLbl")
            if (scaled.zincSulphateKg > 0) add(LocalizedText("झिंक सल्फेट", "जिंक सल्फेट", "Zinc Sulphate").get(lang) to "${PlannerFinance.formatQty(scaled.zincSulphateKg)} $kgLbl")
            if (scaled.calciumNitrateKg > 0) add(LocalizedText("कॅल्शियम नायट्रेट", "कैल्शियम नाइट्रेट", "Calcium Nitrate").get(lang) to "${PlannerFinance.formatQty(scaled.calciumNitrateKg)} $kgLbl")
            wsTotals.forEach { (grade, kg) ->
                val rKg = PlannerFinance.round1(kg)
                if (rKg > 0) {
                    val mode = if (filters.irrigation == IrrigationMode.DRIP) {
                        LocalizedText("ठिबक", "ड्रिप", "drip").get(lang)
                    } else {
                        LocalizedText("फवारणी/आळवणी", "स्प्रे/जड़", "foliar/root").get(lang)
                    }
                    add("$grade ($mode)" to "${PlannerFinance.formatQty(rKg)} $kgLbl")
                }
            }
        }

        val targetYield = PlannerFinance.round1(
            AgronomySchedules.expectedYieldPerAcre(crop) * safeAcres * filters.yieldMultiplier(),
        )
        return SeasonInputSummary(
            totalScaled = scaled,
            wsGradeTotals = wsTotals.mapValues { PlannerFinance.round1(it.value) },
            targetYieldQtl = targetYield,
            lines = lines,
        )
    }

    fun buildAiMasterplanPrompt(
        plot: FarmPlot,
        ageDays: Int,
        currentStage: CropStage,
        filters: PlotPlanFilters,
        lang: AppLanguage,
    ): String {
        val cropName = when (plot.crop) {
            PlannerCrop.BANANA -> LocalizedText("केळी (Grand Naine)", "केला (Grand Naine)", "Grand Naine Banana").get(lang)
            PlannerCrop.COTTON -> LocalizedText("बीटी कापूस", "बीटी कपास", "Bt Cotton").get(lang)
            PlannerCrop.MAIZE -> LocalizedText("संकरित मका", "हाइब्रिड मक्का", "Hybrid Maize").get(lang)
            PlannerCrop.BAJRA -> LocalizedText("धनशक्ती बाजरी", "धनशक्ति बाजरा", "Dhanshakti Bajra").get(lang)
            PlannerCrop.JOWAR -> LocalizedText("खानदेश दादर ज्वारी", "खानदेश दादर ज्वार", "Khandesh Dadar Jowar").get(lang)
            PlannerCrop.SOYBEAN -> LocalizedText("सोयाबीन (KDS-726)", "सोयाबीन (KDS-726)", "Soybean (KDS-726)").get(lang)
            PlannerCrop.GRAM -> LocalizedText("हरभरा (दिग्विजय)", "चना (दिग्विजय)", "Rabi Gram (Digvijay)").get(lang)
            PlannerCrop.WHEAT -> LocalizedText("लोकवन / फुले समाधान गहू", "लोकवन / फुले समाधान गेहूं", "Lok-1 / Phule Samadhan Wheat").get(lang)
            PlannerCrop.TUR -> LocalizedText("तूर (BDN-716)", "तुअर (BDN-716)", "Tur / Pigeonpea (BDN-716)").get(lang)
            PlannerCrop.ONION -> LocalizedText("कांदा", "प्याज", "Onion").get(lang)
            PlannerCrop.TOMATO -> LocalizedText("टोमॅटो", "टमाटर", "Tomato").get(lang)
            PlannerCrop.BRINJAL -> LocalizedText("GI जळगाव भरीत वांगी", "GI जलगांव भरीत बैंगन", "GI Jalgaon Bharit Brinjal").get(lang)
        }
        val ac = PlannerFinance.formatQty(plot.acres)
        val irr = filters.irrigation.label.get(lang)
        val soil = filters.soil.label.get(lang)
        val goal = filters.goal.label.get(lang)
        val stageTitle = currentStage.title.get(lang)

        return when (lang) {
            AppLanguage.MR ->
                "माझ्या $ac एकर $cropName प्लॉटसाठी (वय: $ageDays दिवस, टप्पा: $stageTitle, सिंचन: $irr, जमीन: $soil, उद्दिष्ट: $goal) पुढील संपूर्ण खत गोणी (युरिया 45kg, DAP/MOP/SSP 50kg), सूक्ष्म अन्नद्रव्ये, जिवाणू खत, फवारणी (प्रति 15 लि. पंप) आणि प्रगतशील शेतकरी वापरतात तशा उच्च उत्पादनाच्या टिप्ससह सविस्तर प्लॅन द्या."
            AppLanguage.HI ->
                "मेरे $ac एकड़ $cropName खेत (उम्र: $ageDays दिन, चरण: $stageTitle, सिंचाई: $irr, मिट्टी: $soil, लक्ष्य: $goal) के लिए पूरी खाद बोरी (यूरिया 45kg, DAP/MOP/SSP 50kg), सूक्ष्म पोषक तत्व, जैविक खाद, स्प्रे (प्रति 15 ली. पंप) और प्रगतिशील किसानों के अधिक उपज तरीकों सहित विस्तृत योजना दें।"
            AppLanguage.EN ->
                "Give me a complete, tailored fertilizer & spray plan for my $ac-acre $cropName plot (day $ageDays, stage: $stageTitle, irrigation: $irr, soil: $soil, goal: $goal). Include exact Indian bag counts (Urea 45 kg, DAP/SSP/MOP 50 kg), micronutrients, bio-inputs, 15L-pump sprays, and progressive high-yield grower practices."
        }
    }
}
