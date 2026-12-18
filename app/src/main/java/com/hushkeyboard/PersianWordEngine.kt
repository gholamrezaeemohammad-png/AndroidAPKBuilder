package com.hushkeyboard

import android.content.Context
import java.util.Locale

/** Offline Persian completion and conservative one-edit correction using Lilak Hunspell roots. */
class PersianWordEngine(context: Context) {
    private val words: List<String> by lazy {
        context.assets.open("dictionary/fa_IR.dic").bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.drop(1).map { it.substringBefore('/').trim().normalizeFa() }
                .filter { it.length >= 2 && it.all { c -> c.isLetter() || c.code == 8204 } }
                .distinct().toList()
        }
    }
    private val byFirst by lazy { words.groupBy { it.first() } }
    private val common = listOf("سلام","خوبی","ممنون","متشکرم","لطفا","بله","نه","من","تو","شما","ما","هستم","هست","است","دارم","داری","دارد","داریم","دارید","دارند","می‌خواهم","می‌شود","می‌توانم","چطور","چرا","کجا","چه","امروز","فردا","دیروز","الان","بعد","قبل","برای","با","از","به","در","که","و","یا","این","آن","خانه","مدرسه","کتاب","کار","خانواده","دوست","ایران","فارسی","کیبورد","برنامه","گوشی","اندروید","عشق","دوستت","خوشحال","خداحافظ","شب","بخیر","صبح")
    private val bigrams = mapOf(
        "سلام" to listOf("دوست","خوبی","عزیز"), "حال" to listOf("شما","تو","خوب"),
        "من" to listOf("می‌خواهم","هستم","دارم"), "امروز" to listOf("هوا","می‌خواهم","باید"),
        "لطفا" to listOf("کمک","راهنمایی","بفرمایید"), "خیلی" to listOf("خوب","ممنون","زیبا"),
        "دوستت" to listOf("دارم"), "متشکرم" to listOf("از","خیلی"), "برای" to listOf("من","شما","این")
    )
    fun suggestions(prefix: String, previous: String = ""): List<String> {
        val p = prefix.normalizeFa()
        if (p.isBlank()) return bigrams[previous.normalizeFa()] ?: common.take(3)
        val curated = common.filter { it.startsWith(p) && it != p }
        val roots = if (p.isEmpty()) emptyList() else byFirst[p.first()]?.asSequence()
            ?.filter { it.startsWith(p) && it != p }?.take(12)?.toList().orEmpty()
        return (curated + roots).distinct().take(3).ifEmpty { listOf(p) }
    }
    fun correction(word: String): String? {
        val w = word.normalizeFa()
        if (w.length < 4 || common.contains(w) || words.contains(w)) return null
        return (byFirst[w.first()] ?: return null).asSequence()
            .filter { kotlin.math.abs(it.length - w.length) <= 1 }
            .map { it to distanceAtMostOne(w, it) }
            .filter { it.second == 1 }
            .minByOrNull { it.second }?.first
    }
    fun next(previous: String): List<String> = bigrams[previous.normalizeFa()] ?: common.take(3)
    private fun distanceAtMostOne(a: String, b: String): Int {
        if (kotlin.math.abs(a.length - b.length) > 1) return 2
        var i=0; var j=0; var edits=0
        while (i<a.length && j<b.length) {
            if (a[i]==b[j]) { i++; j++; continue }
            edits++; if (edits>1) return edits
            when { a.length>b.length -> i++; b.length>a.length -> j++; else -> { i++; j++ } }
        }
        if (i<a.length || j<b.length) edits++
        return edits
    }
}
private fun String.normalizeFa(): String = replace('ي','ی').replace('ك','ک').replace("ۀ","هٔ").trim()
