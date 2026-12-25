"""Names in English / Hindi / Marathi for crops, markets, varieties and states.

Marathi source names (MSAMB) are translated by replacing known place tokens in one
regex pass, so "लासलगाव - विंचूर" becomes "Lasalgaon - Vinchur" / "लासलगांव - विंचूर".
English source names (Agmarknet) are looked up the other way round.
Anything not in the tables falls back to the original text, so nothing is ever hidden.
Add new places to TOKENS as you meet them - this is meant to be edited by volunteers.
"""
import re

LANGS = ("en", "hi", "mr")

CROPS = {  # key: (en, hi, mr)
    "banana": ("Banana", "केला", "केळी"),
    "cotton": ("Cotton", "कपास", "कापूस"),
    "maize": ("Maize", "मक्का", "मका"),
    "bajra": ("Bajra", "बाजरा", "बाजरी"),
    "jowar": ("Jowar", "ज्वार", "ज्वारी"),
    "soybean": ("Soybean", "सोयाबीन", "सोयाबीन"),
    "gram": ("Gram", "चना", "हरभरा"),
    "wheat": ("Wheat", "गेहूं", "गहू"),
    "tur": ("Tur", "तुअर", "तूर"),
    "onion": ("Onion", "प्याज", "कांदा"),
    "tomato": ("Tomato", "टमाटर", "टोमॅटो"),
    "brinjal": ("Brinjal", "बैंगन", "भरीत वांगी"),
}

# (marathi, english, hindi)
TOKENS = [
    ("अकलुज", "Akluj", "अकलूज"), ("अकोला", "Akola", "अकोला"), ("अकोले", "Akole", "अकोले"),
    ("अजनगाव सुर्जी", "Anjangaon Surji", "अंजनगांव सुर्जी"), ("अमरावती", "Amravati", "अमरावती"),
    ("अहिल्यानगर", "Ahilyanagar", "अहिल्यानगर"), ("अहमहदनगर", "Ahmednagar", "अहमदनगर"),
    ("इस्लामपूर", "Islampur", "इस्लामपुर"), ("उमराणे", "Umrane", "उमराणे"), ("कडा", "Kada", "कड़ा"),
    ("कन्न्ड", "Kannad", "कन्नड"), ("कराड", "Karad", "कराड"), ("कर्जत", "Karjat", "कर्जत"),
    ("मिरजगाव", "Mirajgaon", "मिरजगांव"), ("कल्याण", "Kalyan", "कल्याण"),
    ("कळमेश्वर", "Kalmeshwar", "कलमेश्वर"), ("कळवण", "Kalwan", "कलवण"), ("कामठी", "Kamptee", "कामठी"),
    ("कुर्डवाडी", "Kurduwadi", "कुर्डुवाडी"), ("मोडनिंब", "Modnimb", "मोडनिंब"),
    ("कोपरगाव", "Kopargaon", "कोपरगांव"), ("कोल्हापूर", "Kolhapur", "कोल्हापुर"),
    ("खेड", "Khed", "खेड"), ("चाकण", "Chakan", "चाकण"), ("गंगापूर", "Gangapur", "गंगापुर"),
    ("घोटी", "Ghoti", "घोटी"), ("चंद्रपूर", "Chandrapur", "चंद्रपुर"), ("गंजवड", "Ganjwad", "गंजवड"),
    ("चांदवड", "Chandwad", "चांदवड"), ("चाळीसगाव", "Chalisgaon", "चालीसगांव"),
    ("नागदरोड", "Nagdarod", "नागदरोड"),
    ("छत्रपती संभाजीनगर", "Chhatrapati Sambhajinagar", "छत्रपति संभाजीनगर"),
    ("जळगाव", "Jalgaon", "जलगांव"), ("जामखेड", "Jamkhed", "जामखेड"), ("जुन्नर", "Junnar", "जुन्नर"),
    ("नारायणगाव", "Narayangaon", "नारायणगांव"), ("आळेफाटा", "Alephata", "आळेफाटा"),
    ("ओतूर", "Otur", "ओतूर"), ("दिंडोरी", "Dindori", "दिंडोरी"), ("वणी", "Vani", "वणी"),
    ("देवळा", "Deola", "देवळा"), ("दौंड", "Daund", "दौंड"), ("केडगाव", "Kedgaon", "केडगांव"),
    ("धाराशिव", "Dharashiv", "धाराशिव"), ("धुळे", "Dhule", "धुले"), ("नवापूर", "Navapur", "नवापुर"),
    ("नांदगाव", "Nandgaon", "नांदगांव"), ("नागपूर", "Nagpur", "नागपुर"), ("नामपूर", "Nampur", "नामपुर"),
    ("करंजाड", "Karanjad", "करंजाड"), ("नाशिक", "Nashik", "नाशिक"), ("नेवासा", "Nevasa", "नेवासा"),
    ("घोडेगाव", "Ghodegaon", "घोडेगांव"), ("पंढरपूर", "Pandharpur", "पंढरपुर"),
    ("पनवेल", "Panvel", "पनवेल"), ("परांडा", "Paranda", "परांडा"), ("पलूस", "Palus", "पलूस"),
    ("पाटन", "Patan", "पाटण"), ("पाथर्डी", "Pathardi", "पाथर्डी"), ("पारनेर", "Parner", "पारनेर"),
    ("पिंपळगाव बसवंत", "Pimpalgaon Baswant", "पिंपळगांव बसवंत"),
    ("पिंपळगाव(ब)", "Pimpalgaon (B)", "पिंपळगांव (ब)"), ("सायखेडा", "Saykheda", "सायखेडा"),
    ("पुणे", "Pune", "पुणे"), ("पिंपरी", "Pimpri", "पिंपरी"), ("खडकी", "Khadki", "खडकी"),
    ("मांजरी", "Manjri", "मांजरी"), ("मोशी", "Moshi", "मोशी"), ("फलटण", "Phaltan", "फलटण"),
    ("बारामती", "Baramati", "बारामती"), ("जळोची", "Jalochi", "जळोची"), ("भुसावळ", "Bhusawal", "भुसावल"),
    ("मंगळवेढा", "Mangalwedha", "मंगळवेढा"), ("मंचर", "Manchar", "मंचर"), ("लोणी", "Loni", "लोणी"),
    ("मनमाड", "Manmad", "मनमाड"), ("मलकापूर", "Malkapur", "मलकापुर"), ("मालेगाव", "Malegaon", "मालेगांव"),
    ("मुंगसे", "Mungse", "मुंगसे"), ("मुंबई", "Mumbai", "मुंबई"),
    ("कांदा बटाटा मार्केट", "Onion-Potato Market", "प्याज-आलू मंडी"),
    ("फ्रुट मार्केट", "Fruit Market", "फल मंडी"), ("कांदा मार्केट", "Onion Market", "प्याज मंडी"),
    ("फळ आणि भाजीपाला", "Fruit & Vegetables", "फल और सब्जी"),
    ("फळे भाजीपाला", "Fruit & Vegetables", "फल और सब्जी"),
    ("यावल", "Yawal", "यावल"), ("येवला", "Yeola", "येवला"), ("आंदरसूल", "Andarsul", "अंदरसूल"),
    ("रत्नागिरी", "Ratnagiri", "रत्नागिरी"), ("रामटेक", "Ramtek", "रामटेक"), ("राहता", "Rahata", "राहाता"),
    ("राहूरी", "Rahuri", "राहुरी"), ("वांबोरी", "Vambori", "वांबोरी"), ("लासलगाव", "Lasalgaon", "लासलगांव"),
    ("निफाड", "Niphad", "निफाड"), ("विंचूर", "Vinchur", "विंचूर"),
    ("लासूर स्टेशन", "Lasur Station", "लासुर स्टेशन"), ("लोणंद", "Lonand", "लोणंद"),
    ("वडगाव पेठ", "Wadgaon Peth", "वडगांव पेठ"), ("वडूज", "Vaduj", "वडूज"), ("वाई", "Wai", "वाई"),
    ("विटा", "Vita", "विटा"), ("वैजापूर", "Vaijapur", "वैजापुर"), ("शिरपूर", "Shirpur", "शिरपुर"),
    ("शिरुर", "Shirur", "शिरूर"), ("शेवगाव", "Shevgaon", "शेवगांव"), ("श्रीगोंदा", "Shrigonda", "श्रीगोंदा"),
    ("चिंभळे", "Chimbhale", "चिंभळे"), ("श्रीरामपूर", "Shrirampur", "श्रीरामपुर"),
    ("संगमनेर", "Sangamner", "संगमनेर"), ("सटाणा", "Satana", "सटाणा"), ("सांगली", "Sangli", "सांगली"),
    ("सातारा", "Satara", "सातारा"), ("सिन्नर", "Sinnar", "सिन्नर"),
    ("दोडी बुद्रुक", "Dodi Budruk", "दोडी बुद्रुक"), ("नायगाव", "Naigaon", "नायगांव"),
    ("पांढूरली", "Pandhurli", "पांढुर्ली"), ("नांदूर शिंगोटे", "Nandur Shingote", "नांदूर शिंगोटे"),
    ("सोलापूर", "Solapur", "सोलापुर"), ("हिंगणा", "Hingna", "हिंगणा"),
    # Outside Maharashtra (Agmarknet gives these in English)
    ("बऱ्हाणपूर", "Burhanpur", "बुरहानपुर"), ("खांडवा", "Khandwa", "खंडवा"), ("इंदूर", "Indore", "इंदौर"),
    ("भोपाळ", "Bhopal", "भोपाल"), ("खरगोन", "Khargone", "खरगोन"), ("सुरत", "Surat", "सूरत"),
    ("अहमदाबाद", "Ahmedabad", "अहमदाबाद"), ("दिल्ली", "Delhi", "दिल्ली"), ("आझादपूर", "Azadpur", "आजादपुर"),
    ("हैदराबाद", "Hyderabad", "हैदराबाद"), ("बंगळूर", "Bengaluru", "बेंगलुरु"),
    ("रावेर", "Raver", "रावेर"), ("पाचोरा", "Pachora", "पाचोरा"),
    ("अमळनेर", "Amalner", "अमलनेर"), ("चोपडा", "Chopda", "चोपडा"),
    ("जामनेर", "Jamner", "जामनेर"), ("मुक्ताईनगर", "Muktainagar", "मुक्ताईनगर"),
    ("पारोळा", "Parola", "पारोला"), ("भडगाव", "Bhadgaon", "भडगांव"),
    ("धरणगाव", "Dharangaon", "धरणगांव"), ("बोदवड", "Bodwad", "बोदवड"),
    ("एरंडोल", "Erandol", "एरंडोल"), ("नंदुरबार", "Nandurbar", "नंदुरबार"),
    ("शहादा", "Shahada", "शहादा"), ("दोनडाईचा", "Dondaicha", "दोंडाईचा"),
    ("खामगाव", "Khamgaon", "खामगांव"),
]

STATES = {  # english: (marathi, hindi)
    "Maharashtra": ("महाराष्ट्र", "महाराष्ट्र"), "Madhya Pradesh": ("मध्य प्रदेश", "मध्य प्रदेश"),
    "Gujarat": ("गुजरात", "गुजरात"), "Karnataka": ("कर्नाटक", "कर्नाटक"),
    "Telangana": ("तेलंगणा", "तेलंगाना"), "Rajasthan": ("राजस्थान", "राजस्थान"),
    "Uttar Pradesh": ("उत्तर प्रदेश", "उत्तर प्रदेश"), "Delhi": ("दिल्ली", "दिल्ली"),
    "Tamil Nadu": ("तमिळनाडू", "तमिलनाडु"), "Andhra Pradesh": ("आंध्र प्रदेश", "आंध्र प्रदेश"),
}

VARIETIES = [  # (marathi, english, hindi)
    ("---", "Not specified", "निर्दिष्ट नहीं"), ("लाल", "Red", "लाल"), ("लोकल", "Local", "लोकल"),
    ("पांढरा", "White", "सफेद"), ("पोळ", "Pola (late)", "पोळ"), ("उन्हाळी", "Summer", "गर्मी"),
    ("चिंचवड", "Chinchwad", "चिंचवड"), ("नं. १", "No. 1", "नंबर 1"), ("फुरसुंगी", "Fursungi", "फुरसुंगी"),
    ("हालवा", "Halwa", "हलवा"), ("भुसावळी", "Bhusawali", "भुसावली"), ("हायब्रीड", "Hybrid", "हाइब्रिड"),
    ("वैशाली", "Vaishali", "वैशाली"),
    ("पिवळा", "Yellow", "पीला"), ("दादर", "Dadar", "दादर"),
    ("मालदांडी", "Maldandi", "मालदांडी"), ("लोकवन", "Lokwan", "लोकवन"),
    ("शरबती", "Sharbati", "शरबती"), ("चाफा", "Chafa", "चाफा"),
    ("काबुली", "Kabuli", "काबुली"), ("लाल तूर", "Red Tur", "लाल तुअर"),
    ("एच-4", "H-4", "एच-4"), ("मध्यम स्टेपल", "Medium Staple", "मध्यम रेशा"),
    ("लांब स्टेपल", "Long Staple", "लंबा रेशा"),
]

# Labels for the console UI (the app will reuse these strings)
UI = {
    "en": {"market": "Market", "variety": "Variety", "modal": "Common price", "range": "Range",
           "arrival": "Arrival", "trend": "Trend", "old": "OLD DATA", "unit": "Rs per quintal",
           "none": "No markets found", "group": "Variety"},
    "hi": {"market": "मंडी", "variety": "किस्म", "modal": "आम भाव", "range": "न्यूनतम–अधिकतम",
           "arrival": "आवक", "trend": "रुझान", "old": "पुराना डेटा", "unit": "रुपये प्रति क्विंटल",
           "none": "कोई मंडी नहीं मिली", "group": "किस्म"},
    "mr": {"market": "बाजार", "variety": "प्रकार", "modal": "सर्वसाधारण भाव", "range": "किमान–कमाल",
           "arrival": "आवक", "trend": "कल", "old": "जुनी माहिती", "unit": "रुपये प्रति क्विंटल",
           "none": "बाजार सापडला नाही", "group": "प्रकार"},
}

_IDX = {"en": 1, "hi": 2, "mr": 0}


def _build(rows):
    mr2 = {t[0]: t for t in rows}
    en2 = {t[1].lower(): t for t in rows}
    return mr2, en2


_MKT_MR, _MKT_EN = _build(TOKENS)
_VAR_MR, _VAR_EN = _build(VARIETIES)
_MKT_RE = re.compile("|".join(re.escape(k) for k in sorted(_MKT_MR, key=len, reverse=True)))
_EN_RE = re.compile("|".join(re.escape(t[1]) for t in sorted(TOKENS, key=lambda t: -len(t[1]))), re.I)


def _is_devanagari(s):
    return bool(re.search(r"[\u0900-\u097F]", s))


def market_name(name, lang):
    """Return `name` written in `lang` ('en' | 'hi' | 'mr')."""
    i = _IDX[lang]
    if _is_devanagari(name):  # Marathi source (MSAMB)
        return _MKT_RE.sub(lambda m: _MKT_MR[m.group(0)][i], name) if lang != "mr" else name
    # English source (Agmarknet): swap each known English place for the target language
    return _EN_RE.sub(lambda m: _MKT_EN[m.group(0).lower()][i], name) if lang != "en" else name


def variety_name(name, lang):
    i = _IDX[lang]
    if name in _VAR_MR:
        return _VAR_MR[name][i]
    t = _VAR_EN.get(name.lower())
    return t[i] if t else name  # unknown (e.g. Agmarknet varieties): keep as is


def state_name(name, lang):
    if lang == "en" or name not in STATES:
        return name
    return STATES[name][0 if lang == "mr" else 1]


def crop_name(crop, lang):
    return CROPS[crop][("en", "hi", "mr").index(lang)]


def norm(s):
    """Lower-case and drop nasal marks so लासलगांव == लासलगाव."""
    return re.sub(r"[ंँ़\s\-]", "", s.lower())


def all_names(market):
    """Every spelling of a market name, for searching in any language."""
    return {norm(market_name(market, l)) for l in LANGS} | {norm(market)}
