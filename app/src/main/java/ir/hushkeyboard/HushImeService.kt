package ir.hushkeyboard

import android.inputmethodservice.InputMethodService
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.content.Intent
import android.content.pm.PackageManager
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputConnection
import android.widget.*
import java.util.Locale

class HushImeService : InputMethodService() {
    private lateinit var panel: LinearLayout
    private lateinit var suggestions: LinearLayout
    private var stickersOpen = false
    private var upper = false

    private val rows = listOf("ض ص ث ق ف غ ع ه خ ح ج چ", "ش س ی ب ل ا ت ن م ک گ", "ظ ط ز ر ذ د ئ و")
    private val common = setOf(
        "سلام","خوبی","خوب","خیلی","ممنون","متشکرم","لطفا","لطفاً","خواهش","میکنم","می‌کنم","هستم","هستید","هستند","بودم","بودیم","باشد","باشه","بله","نه","امروز","فردا","دیروز","الان","اینجا","آنجا","من","تو","شما","ما","آنها","این","اون","برای","چون","اما","اگر","چه","چطور","چرا","کجا","کی","خانه","کار","زندگی","دوست","عزیز","خانواده","مدرسه","کتاب","ماشین","ایران","فارسی","کیبورد","صفحه","کلید","متن","پیام","برنامه","گوشی","اندروید","درست","اشتباه","نوشتن","خواندن","میخواهم","می‌خواهم","میتوانم","می‌توانم","دارم","داری","دارد","دارید","کردم","کردی","کرد","کنیم","کنید","کنند","می‌شود","میشه","است","هست","نیست","هوا","خوبی؟","عالی","زیبا","بزرگ","کوچک","سریع","آرام","بسیار","همیشه","گاهی","حتما","حتماً","تقریبا","تقریباً","امیدوارم","موفق","باشید","شب","روز","صبح","عصر","وقت","زمان","مناسب","بعد","قبل","سلامتی","تبریک","تولدت","مبارک","انشاالله","ان‌شاءالله","خدا","نگهدار","فعلا","فعلاً"
    )
    private val fixes = mapOf(
        "سلم" to "سلام", "سلاام" to "سلام", "خوبیی" to "خوبی", "ممنونم" to "ممنونم",
        "لطفا" to "لطفاً", "حتما" to "حتماً", "خواهشن" to "خواهش", "میخام" to "می‌خواهم",
        "میخوام" to "می‌خواهم", "میتونم" to "می‌توانم", "نمیتونم" to "نمی‌توانم",
        "می شه" to "می‌شود", "میشه" to "می‌شود", "چجوری" to "چطوری", "خاهش" to "خواهش",
        "مرسیی" to "مرسی", "خدافظ" to "خداحافظ", "خداحافط" to "خداحافظ", "ببخشیدد" to "ببخشید"
    )
    private val next = mapOf(
        "سلام" to listOf("خوبی؟","دوست","عزیز","وقت‌بخیر"),
        "من" to listOf("هم","امروز","می‌خواهم","هستم"),
        "امروز" to listOf("هوا","خیلی","می‌خواهم","وقت"),
        "خوبی" to listOf("؟","ممنون","چطوری؟"),
        "چه" to listOf("خبر؟","کار","طوری؟"),
        "خیلی" to listOf("خوب","ممنون","زیبا","عالی"),
        "ممنون" to listOf("از","لطف","خیلی"),
        "برای" to listOf("شما","من","این","کار")
    )

    override fun onCreateInputView(): View {
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(4, 5, 4, 7)
            setBackgroundColor(Color.rgb(235, 236, 242))
        }
        renderKeyboard()
        return panel
    }

    private fun renderKeyboard() {
        panel.removeAllViews()
        suggestions = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        panel.addView(suggestions, LinearLayout.LayoutParams(-1, 42))
        refreshSuggestions()
        rows.forEachIndexed { index, line ->
            val row = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
            if (index == 2) row.addView(key("⇧") { upper = !upper; renderKeyboard() }, params(.9f))
            line.split(" ").forEach { char -> row.addView(key(if (upper) char.uppercase(Locale.ROOT) else char) { type(char) }, params()) }
            if (index == 2) row.addView(key("⌫") { currentInputConnection?.deleteSurroundingText(1,0); refreshSuggestions() }, params(.9f))
            panel.addView(row, LinearLayout.LayoutParams(-1, 49))
        }
        val bottom = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        bottom.addView(key("?123") { addSymbols() }, params(1f))
        bottom.addView(key("🎙") { startOfflineVoice() }, params(.85f))
        bottom.addView(key("☺") { showStickers() }, params(.85f))
        bottom.addView(key("،") { type("،") }, params(.7f))
        bottom.addView(key("فاصله") { type(" ") }, params(2.3f))
        bottom.addView(key(".") { type(".") }, params(.7f))
        bottom.addView(key("↵") { currentInputConnection?.commitText("\n",1) }, params(.8f))
        panel.addView(bottom, LinearLayout.LayoutParams(-1, 51))
    }

    private fun params(weight: Float = 1f) = LinearLayout.LayoutParams(0, -1, weight).apply { setMargins(2,2,2,2) }
    private fun key(label: String, action: () -> Unit) = TextView(this).apply {
        text = label; textSize = if (label.length > 2) 13f else 20f
        gravity = Gravity.CENTER; setTextColor(Color.rgb(35,35,45)); setTypeface(null, Typeface.BOLD)
        background = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = 10f }
        setOnClickListener { action() }
    }

    private fun type(value: String) {
        val ic = currentInputConnection ?: return
        if (value == " ") {
            val before = ic.getTextBeforeCursor(48,0)?.toString().orEmpty()
            val word = before.takeLastWhile { !it.isWhitespace() }
            val corrected = correct(word)
            if (word.isNotEmpty() && corrected != word) {
                ic.deleteSurroundingText(word.length,0)
                ic.commitText(corrected + " ",1)
            } else ic.commitText(" ",1)
        } else ic.commitText(value,1)
        refreshSuggestions()
    }

    private fun correct(word: String): String {
        fixes[word]?.let { return it }
        if (word.length < 4 || word in common) return word
        val candidate = common.firstOrNull { it.length == word.length && distanceAtMostOne(it, word) }
        return candidate ?: word
    }

    private fun distanceAtMostOne(a: String, b: String): Boolean {
        if (a == b) return true
        var i=0; var j=0; var edits=0
        while (i<a.length && j<b.length) {
            if (a[i] == b[j]) { i++; j++ } else {
                edits++; if (edits > 1) return false
                if (a.length > b.length) i++ else if (b.length > a.length) j++ else { i++; j++ }
            }
        }
        if (i<a.length || j<b.length) edits++
        return edits <= 1
    }

    private fun refreshSuggestions() {
        if (!::suggestions.isInitialized) return
        suggestions.removeAllViews()
        val before = currentInputConnection?.getTextBeforeCursor(60,0)?.toString().orEmpty()
        val word = before.trim().split(Regex("\\s+")).lastOrNull().orEmpty()
        val choices = (next[word] ?: listOf(correct(word), "سلام", "ممنون")).filter { it.isNotBlank() }.distinct().take(3)
        choices.forEach { choice ->
            val v = TextView(this).apply {
                text = choice; textSize = 15f; gravity = Gravity.CENTER; setTextColor(Color.rgb(45,48,68))
                setOnClickListener {
                    val ic = currentInputConnection ?: return@setOnClickListener
                    val typed = ic.getTextBeforeCursor(60,0)?.toString().orEmpty()
                    val prefix = typed.takeLastWhile { !it.isWhitespace() }
                    if (prefix.isNotEmpty()) ic.deleteSurroundingText(prefix.length,0)
                    ic.commitText("$choice ",1); refreshSuggestions()
                }
            }
            suggestions.addView(v, LinearLayout.LayoutParams(0,-1,1f))
        }
    }

    private fun addSymbols() {
        val row = LinearLayout(this).apply { gravity=Gravity.CENTER; orientation=LinearLayout.HORIZONTAL }
        listOf("۱","۲","۳","۴","۵","۶","۷","۸","۹","۰","؟","!","@","#","٪","&","-","+","=","/").forEach { s ->
            row.addView(key(s) { type(s) }, LinearLayout.LayoutParams(0,48,1f).apply { setMargins(1,2,1,2) })
        }
        panel.removeAllViews(); panel.addView(row)
        panel.addView(key("بازگشت به حروف") { renderKeyboard() }, LinearLayout.LayoutParams(-1,48))
    }

    private fun showStickers() {
        stickersOpen = true
        panel.removeAllViews()
        val title = TextView(this).apply { text="ایموجی‌ها و ترکیب‌های پیشنهادی"; textSize=15f; gravity=Gravity.CENTER; setTextColor(Color.DKGRAY) }
        panel.addView(title, LinearLayout.LayoutParams(-1,38))
        val scroll = ScrollView(this)
        val grid = GridLayout(this).apply { columnCount=8 }
        val faces = listOf("😀","😃","😄","😁","😆","😅","😂","🤣","🥲","😊","😇","🙂","🙃","😉","😍","🥰","😘","😋","😎","🤩","🥳","😏","😢","😭","😡","🤔","🤗","🤝","👏","👍","👎","🙏","💪","❤️","🧡","💛","💚","💙","💜","🖤")
        val objects = listOf("✨","🌟","💫","🔥","🌹","🌷","🌸","🌺","🌻","🍀","🎉","🎊","🎁","🎂","☕","🍰","⚽","🏆","🎵","🎶","🌈","☀️","🌙","⭐","💐")
        // 40 x 25 = 1000 local emoji combinations; these are emoji, not image sticker files.
        for (i in faces.indices) for (j in objects.indices) {
            val item = TextView(this).apply {
                text = faces[i] + objects[j]; textSize=22f; gravity=Gravity.CENTER
                setOnClickListener { currentInputConnection?.commitText(text.toString(),1); renderKeyboard() }
            }
            grid.addView(item, GridLayout.LayoutParams().apply { width=0; height=52; columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f) })
        }
        scroll.addView(grid); panel.addView(scroll, LinearLayout.LayoutParams(-1,0,1f))
        panel.addView(key("بازگشت به صفحه‌کلید") { stickersOpen=false; renderKeyboard() }, LinearLayout.LayoutParams(-1,46))
    }

    private fun startOfflineVoice() {
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this,"ابتدا مجوز میکروفون را در برنامه فعال کن",Toast.LENGTH_LONG).show(); return
        }
        if (Build.VERSION.SDK_INT < 31 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(this)) {
            Toast.makeText(this,"تشخیص گفتار آفلاین فارسی روی این دستگاه/نسخه اندروید در دسترس نیست",Toast.LENGTH_LONG).show(); return
        }
        val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(this)
        recognizer.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onReadyForSpeech(params: android.os.Bundle?) { Toast.makeText(this@HushImeService,"گوش می‌دهم…",Toast.LENGTH_SHORT).show() }
            override fun onResults(results: android.os.Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) currentInputConnection?.commitText(text,1)
                recognizer.destroy()
            }
            override fun onError(error: Int) { Toast.makeText(this@HushImeService,"تشخیص صدا انجام نشد؛ بسته زبان آفلاین فارسی را بررسی کن",Toast.LENGTH_LONG).show(); recognizer.destroy() }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: android.os.Bundle?) {}
            override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE,"fa-IR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false)
        }
        recognizer.startListening(intent)
    }
}
