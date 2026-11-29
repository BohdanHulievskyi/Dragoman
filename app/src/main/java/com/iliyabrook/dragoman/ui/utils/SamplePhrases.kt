package com.iliyabrook.dragoman.ui.utils

/**
 * A single line, translated by hand, used only on the welcome screen. It is a
 * promise rather than a demo: every voice deserves to be understood.
 */
object SamplePhrases {

    private val phrases = mapOf(
        "en" to "Every voice deserves to be understood.",
        "ru" to "Каждый голос заслуживает быть понятым.",
        "uk" to "Кожен голос вартий того, щоб його зрозуміли.",
        "es" to "Cada voz merece ser entendida.",
        "de" to "Jede Stimme verdient es, verstanden zu werden.",
        "fr" to "Chaque voix mérite d'être comprise.",
        "it" to "Ogni voce merita di essere capita.",
        "pt" to "Toda voz merece ser compreendida.",
        "pl" to "Każdy głos zasługuje na zrozumienie.",
        "nl" to "Elke stem verdient het om begrepen te worden.",
        "tr" to "Her ses anlaşılmayı hak eder.",
        "ar" to "كل صوت يستحق أن يُفهم.",
        "hi" to "हर आवाज़ समझे जाने की हक़दार है।",
        "zh" to "每一个声音都值得被理解。",
        "ja" to "すべての声は、理解される価値がある。",
        "ko" to "모든 목소리는 이해받을 가치가 있습니다.",
        "cs" to "Každý hlas si zaslouží být pochopen.",
        "sv" to "Varje röst förtjänar att förstås.",
        "da" to "Hver stemme fortjener at blive forstået.",
        "fi" to "Jokainen ääni ansaitsee tulla ymmärretyksi.",
        "no" to "Hver stemme fortjener å bli forstått.",
        "el" to "Κάθε φωνή αξίζει να γίνει κατανοητή.",
        "he" to "לכל קול מגיע להיות מובן.",
        "th" to "ทุกเสียงสมควรได้รับการเข้าใจ",
        "vi" to "Mỗi giọng nói đều xứng đáng được hiểu.",
        "id" to "Setiap suara layak untuk dipahami.",
        "ms" to "Setiap suara layak difahami.",
        "ro" to "Fiecare voce merită să fie înțeleasă.",
        "hu" to "Minden hang megérdemli, hogy megértsék.",
        "bg" to "Всеки глас заслужава да бъде разбран.",
        "ka" to "ყველა ხმა იმსახურებს გაგებას.",
    )

    fun inLanguage(code: String): String =
        phrases[LanguageCatalog.normalize(code)] ?: phrases.getValue("en")
}
