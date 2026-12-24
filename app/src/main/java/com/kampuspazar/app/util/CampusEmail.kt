package com.kampuspazar.app.util

import com.kampuspazar.app.AppConfig

/**
 * Öğrenci e-postası doğrulama ve kampüs belirleme.
 *
 * Kampüs, e-posta alan adında ".edu.tr" öncesindeki etikettir:
 *   ali@ogr.ktu.edu.tr      -> "ktu"
 *   ayse@std.yildiz.edu.tr  -> "yildiz"
 *   can@metu.edu.tr         -> "metu"
 *
 * Aynı kural firebase/firestore.rules içindeki myCampus() fonksiyonunda da uygulanır;
 * biri değişirse diğeri de değişmelidir.
 */
object CampusEmail {

    private val EMAIL_REGEX = Regex("^[a-z0-9._%+-]+@([a-z0-9-]+\\.)+[a-z]{2,}$")

    /** Boşlukları atar ve küçük harfe çevirir (Kotlin lowercase() dil bağımsızdır: "I" -> "i"). */
    fun normalize(email: String): String = email.trim().lowercase()

    fun isValid(email: String?): Boolean {
        if (email == null) return false
        val e = normalize(email)
        return EMAIL_REGEX.matches(e) &&
            e.endsWith(AppConfig.ALLOWED_EMAIL_SUFFIX) &&
            campusOf(e) != null
    }

    /** E-postanın ait olduğu kampüs kodu; öğrenci e-postası değilse null. */
    fun campusOf(email: String?): String? {
        if (email == null) return null
        val domain = normalize(email).substringAfter('@', missingDelimiterValue = "")
        val labels = domain.split('.')
        if (labels.size < 3) return null
        if (labels[labels.size - 2] != "edu" || labels.last() != "tr") return null
        return labels[labels.size - 3].takeIf { it.isNotBlank() }
    }
}
