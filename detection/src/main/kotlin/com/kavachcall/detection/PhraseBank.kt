package com.kavachcall.detection

/**
 * Canonical phrase mapping for the three behavioural stages.
 *
 * Design rules (see docs/PRODUCT_SPEC.md):
 *  - Patterns are *indicators*, not a complete dictionary.
 *  - Context matters: benign-context utterances are suppressed by [BenignMarkers].
 *  - Weights are prototype heuristics on a 0..100 per-stage evidence scale.
 *  - `requiresAny` implements collocations: a generic keyword only counts when at
 *    least one companion concept appears in the same utterance.
 *
 * Keywords must be stored in normalised form (lowercase, no punctuation, no nukta).
 */
data class PhrasePattern(
    val id: String,
    val stage: CoercionStage,
    val weight: Int,
    /** ANY of these matching (fuzzy-tolerant) fires the candidate. */
    val keywords: List<String>,
    /** If non-empty, at least one of these must also appear in the same utterance. */
    val requiresAny: List<String> = emptyList(),
    /** Short English explanation used in RiskResult.reasons. */
    val reason: String,
)

object PhraseBank {

    private fun auth(
        id: String, weight: Int, keywords: List<String>, reason: String,
        requires: List<String> = emptyList(),
    ) = PhrasePattern(id, CoercionStage.AUTHORITY_FEAR, weight, keywords, requires, reason)

    private fun iso(
        id: String, weight: Int, keywords: List<String>, reason: String,
        requires: List<String> = emptyList(),
    ) = PhrasePattern(id, CoercionStage.ISOLATION_URGENCY, weight, keywords, requires, reason)

    private fun fin(
        id: String, weight: Int, keywords: List<String>, reason: String,
        requires: List<String> = emptyList(),
    ) = PhrasePattern(id, CoercionStage.FINANCIAL_EXTRACTION, weight, keywords, requires, reason)

    val all: List<PhrasePattern> = listOf(

        // ---------- Stage 1: Authority & Fear ----------
        auth("auth_arrest_hi", 40, listOf("गिरफ्तार", "गिरफ्तारी", "arrested", "girftar", "girftaar"),
            "Threat of arrest"),
        auth("auth_arrest_en", 40, listOf("arrest you", "arrest will be", "will be arrested", "under arrest"),
            "Threat of arrest by authorities"),
        auth("auth_jail", 40, listOf("जेल भेज", "जेल में डाल", "jail bhej", "jail bhejenge",
            "jail bhej denge", "send to jail", "put in jail"),
            "Threat of jail"),
        auth("auth_digital_arrest", 50, listOf("digital arrest", "डिजिटल अरेस्ट", "डिजिटल गिरफ्तार"),
            "Digital-arrest scam script"),
        auth("auth_cbi", 30, listOf("cbi", "सीबीआई", "customs", "कस्टम्स"),
            "Impersonation of CBI / customs"),
        auth("auth_court", 35, listOf("वारंट", "warrant", "कोर्ट नोटिस", "court notice", "समन", "summons", "नोटिस जारी"),
            "Fake court notice / warrant claim"),
        auth("auth_nonbailable", 45, listOf("non bailable", "nonbailable", "गैर जमानती",
            "जमानत नहीं मिलेगी", "नॉन बेलेबल", "नॉनबेलेबल"),
            "Non-bailable warrant claim"),
        auth("auth_fir", 40, listOf("fir दर्ज", "fir darj", "एफआईआर दर्ज", "मुकदमा दर्ज", "case दर्ज"),
            "Threat of filing an FIR / case"),
        auth("auth_official_impersonation", 35, listOf("पुलिस अधिकारी", "पुलिस वाला", "police officer",
            "आरबीआई अधिकारी", "rbi officer", "सरकारी अधिकारी", "government officer", "बैंक अधिकारी",
            "bank officer", "साइबर सेल", "cyber cell"),
            "Claiming to be a police/bank/government official"),
        auth("auth_freeze", 40, listOf("account freeze", "खाता फ्रीज", "खाता सीज", "account block",
            "खाता बंद कर देंगे", "freeze your account", "block your account"),
            "Threat to freeze or close the account"),
        auth("auth_penalty", 35, listOf("जुर्माना भरना", "penalty भरना", "fine भरना", "लाख का जुर्माना"),
            "Threat of a legal penalty / fine"),
        auth("auth_legal_action", 35, listOf("कानूनी कार्रवाई", "legal action लेंगे", "court में पेश",
            "जेल की सजा"),
            "Threat of legal action"),
        // Collocation (requiresAny): the word "police" alone is never evidence —
        // only police + a coercive consequence in the same utterance counts.
        auth("auth_police_pressure", 35, listOf("पुलिस", "police", "पुलिसवाले", "थाने"),
            "Police-related pressure or threat",
            requires = listOf("गिरफ्तार", "जेल", "केस", "fir", "मुकदमा", "पकड़", "वारंट",
                "अरेस्ट", "arrest", "jail", "lock up")),

        // ---------- Stage 2: Isolation & Urgency ----------
        iso("iso_dont_tell", 50, listOf("किसी को मत बताना", "किसी को मत बताइए", "किसी को नहीं बताना",
            "किसी से मत कहना", "मत बताओ किसी को", "don't tell anyone", "do not tell anyone",
            "kisi ko mat batana", "tell nobody"),
            "Secrecy demand: do not tell anyone"),
        iso("iso_dont_family", 50, listOf("माता पिता को मत", "माँ पापा को मत", "घरवालों को मत",
            "परिवार को मत", "parents ko mat", "family ko mat", "घर पर मत बताओ"),
            "Instruction not to contact family"),
        iso("iso_stay_on_call", 45, listOf("फोन मत काटो", "फोन मत काटिए", "फोन नहीं काटना",
            "call mat kato", "phone mat kat", "phone mat kato", "don't hang up",
            "do not disconnect", "stay on the line", "लाइन मत छोड़"),
            "Pressure to remain on the call"),
        iso("iso_dont_switch_off", 45, listOf("फोन बंद मत करो", "फोन off मत करो", "switch off मत करो",
            "phone band mat karo", "फोन स्विच ऑफ मत करो"),
            "Do not switch off the phone"),
        iso("iso_secret_call", 45, listOf("यह बात किसी से मत", "यह बात मत बताओ", "राज की बात",
            "गुप्त रखना", "this is between us", "keep it secret", "keep this secret"),
            "Demand to keep the call secret"),
        iso("iso_dont_leave", 45, listOf("घर से मत निकल", "बाहर मत जाओ", "कहीं मत जाओ",
            "ghar se mat nikalo", "do not leave home", "do not leave the house",
            "don't leave the house", "leave the house"),
            "Instruction not to leave home"),
        iso("iso_now", 30, listOf("अभी तुरंत", "तुरंत करो", "तुरंत करें", "फौरन करो", "jaldi karo",
            "jaldi kariye", "abhi turant", "do it now", "hurry up", "जल्दी से जल्दी"),
            "Artificial urgency: act immediately"),
        iso("iso_deadline", 35, listOf("खत्म हो जाएगा", "समाप्त हो जाएगा", "expire हो जाएगा",
            "बंद हो जाएगा", "सस्पेंड हो जाएगा", "last warning", "10 मिनट में", "5 मिनट में",
            "2 घंटे में", "दो घंटे में", "24 घंटे में", "within 10 minutes", "within 5 minutes",
            "within 2 hours", "2 hours में", "कल तक"),
            "Artificial deadline / threat of expiry"),

        // ---------- Stage 3: Financial Extraction ----------
        fin("fin_transfer", 50, listOf("पैसे भेजें", "पैसे भेजो", "पैसे ट्रांसफर", "ट्रांसफर करें",
            "ट्रांसफर करो", "ट्रांसफर", "रकम भेजें", "राशि भेजें", "transfer करें", "transfer karo",
            "transfer", "money transfer", "paise bhejo", "paisa bhejo", "send money",
            "भेज दें पैसे"),
            "Request to transfer money"),
        fin("fin_upi_pin", 55, listOf("upi pin", "यूपीआई पिन", "upi पिन", "mpin", "एमपिन",
            "pin बताएं", "pin बताइए", "pin भेजें"),
            "Request to share UPI PIN / MPIN"),
        fin("fin_otp", 55, listOf("otp बताएं", "otp बताइए", "otp भेजें", "otp share", "ओटीपी बताएं",
            "ओटीपी बताइए", "ओटीपी भेजें", "one time password बताएं"),
            "Request to share an OTP"),
        fin("fin_account_details", 50, listOf("account number बताएं", "खाता नंबर बताएं",
            "account details", "कार्ड नंबर बताएं", "card number", "cvv", "आईएफएससी", "ifsc code",
            "बैंक डिटेल", "account details भेजें"),
            "Request to share bank/card details"),
        fin("fin_remote_access", 55, listOf("anydesk", "teamviewer", "quick support",
            "remote access", "रिमोट ऐप", "स्क्रीन शेयर", "screen share", "screencast",
            "डेस्कटॉप एक्सेस", "screen share करें"),
            "Request to install remote-access tools or share screen"),
        fin("fin_qr", 45, listOf("qr स्कैन", "qr code", "qr scan", "क्यूआर स्कैन", "scan करें qr", "barcode स्कैन"),
            "Asked to scan a QR code / barcode"),
        fin("fin_collect", 45, listOf("collect request", "collect भेजा", "payment request",
            "पेमेंट रिक्वेस्ट", "request accept करें", "गूगल पे रिक्वेस्ट", "phonepe request",
            "पेमेंट अप्रूव करें"),
            "UPI collect / payment request approval"),
        fin("fin_prize", 40, listOf("इनाम जीते", "प्राइज जीत", "lottery जीत", "कैशबैक क्लेम",
            "reward claim", "जीत गए हैं", "prize जीत"),
            "Prize / lottery money bait"),
        fin("fin_liquidate", 50, listOf("fd तोड़", "fd तुड़वा", "सेविंग निकाल", "सारे पैसे निकाल",
            "gold बेच", "gold bech", "liquidate", "मैच्योरिटी निकाल"),
            "Pressure to liquidate savings / gold / FD"),
        fin("fin_fake_fee", 45, listOf("verification fee", "वेरिफिकेशन फीस", "processing fee",
            "प्रोसेसिंग फीस", "रिफंड के लिए पैसे", "refund ke liye paise", "fee भेजें"),
            "Fake fee / refund extraction"),
        fin("fin_gift_card", 45, listOf("gift card", "गिफ्ट कार्ड", "voucher खरीदो", "कार्ड खरीदो",
            "google card", "recharge करो"),
            "Asked to buy gift cards / vouchers / recharges"),
        fin("fin_crypto", 45, listOf("क्रिप्टो जमा", "crypto deposit", "बिटकॉइन भेजो", "usdt भेजो"),
            "Asked to deposit crypto"),
    )
}

/**
 * Benign-context markers. When any marker appears in an utterance, behavioural
 * evidence from *that utterance* is suppressed: discussing, reporting or learning
 * about scams is not coercing someone. (MASTER_PROMPT §6 Phase 1 / TASK 002.)
 */
object BenignMarkers {
    private val devanagari: List<String> = listOf(
        "खबर", "समाचार", "न्यूज़", "उदाहरण", "सीखने", "सीख रहे", "जागरूकता", "नाटक",
        "फिल्म", "मूवी", "स्क्रिप्ट", "सिमुलेशन", "डेमो", "सावधान रहें", "ऐसे कॉल",
        "धोखाधड़ी से बच", "स्कैम के बारे में", "क्राइम पेट्रोल", "पढ़ाई", "क्लास में",
        "बता रहे हैं कि", "सिर्फ एक कहानी", "कहानी में",
    )

    private val ascii: List<String> = listOf(
        "news", "newspaper", "headline", "reported", "report says", "news report",
        "in the news", "example", "educational", "for education", "awareness",
        "movie", "film", "scene", "script", "simulation", "role play", "story",
        "as an example", "suppose someone", "pretend", "scam awareness",
        "learning about", "textbook", "webinar", "crimeo patrol",
    )

    // Markers are pre-normalised so nukta/case variants in text still match.
    private val devanagariNorm: List<String> = devanagari.map { Normalizer.normalize(it) }

    /** True when the utterance is about scams/news/education/entertainment rather than coercing. */
    fun isBenign(normalizedText: String, tokens: List<String>): Boolean {
        for (m in devanagariNorm) {
            if (m.isNotEmpty() && normalizedText.contains(m)) return true
        }
        val tokenSet = tokens.toSet()
        for (m in ascii) {
            if (m.contains(' ')) {
                val pattern = "(?<![a-z0-9])" + java.util.regex.Pattern.quote(m) + "(?![a-z0-9])"
                if (Regex(pattern).containsMatchIn(normalizedText)) return true
            } else if (tokenSet.contains(m)) {
                // Exact token only — no fuzzy matching here, so benign suppression can
                // never leak into unrelated scam phrasing (e.g. "move" ≠ "movie").
                return true
            }
        }
        return false
    }
}
