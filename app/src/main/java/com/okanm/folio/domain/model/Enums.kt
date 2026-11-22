package com.okanm.folio.domain.model

/** Görev / etkinlik kategorisi. */
enum class Kind(val label: String) {
    Lecture("Ders"),
    Study("Çalışma"),
    Personal("Kişisel"),
    Deadline("Teslim"),
}

enum class Priority(val label: String) {
    High("Yüksek"),
    Medium("Orta"),
    Low("Düşük"),
}

/** Defter / not kâğıt şablonu. */
enum class Paper(val label: String) {
    Dotted("Noktalı"),
    Grid("Kareli"),
    Lined("Çizgili"),
    Cornell("Cornell"),
    Blank("Boş"),
}

/** Defter kapağı. */
enum class CoverVariant(val label: String, val texture: String) {
    Linen("Arduvaz Keten", "Keten doku"),
    Kraft("Okra Kraft", "Geri dönüşüm kâğıt"),
    Sage("Botanik Yeşil", "Noktalı baskı"),
    Coral("Terrakota", "Çizgili kumaş"),
    Charcoal("Obsidyen", "Mat deri"),
}
