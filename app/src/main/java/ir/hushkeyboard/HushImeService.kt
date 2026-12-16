package ir.hushkeyboard

import android.inputmethodservice.InputMethodService
import android.graphics.Color
import android.graphics.Typeface
import android.content.Intent
import android.os.Build
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputConnection
import android.widget.*
import android.graphics.drawable.GradientDrawable
import java.util.Locale

class HushImeService : InputMethodService() {
    private lateinit var panel: LinearLayout
    private lateinit var suggestionRow: LinearLayout
    private var speechRecognizer: SpeechRecognizer? = null
    private var stickerMode = false

    private val rows = listOf(
        listOf("ض","ص","ث","ق","ف","غ","ع","ه","خ","ح","ج","چ"),
        listOf("ش","س","ی","ب","ل","ا","ت","ن","م","ک","گ"),
        listOf("ظ","ط","ز","ر","ذ","د","ئ","و","؟","،")
    )
    private val corrections = mapOf(
        "مثنا" to "مثلاً", "مثلا" to "مثلاً", "ميخواهم" to "می‌خواهم",
        "میخام" to "می‌خواهم", "میخوام" to "می‌خوام", "خاهش" to "خواهش",
        "خواهشن" to "خواهشاً", "مسعله" to "مسئله", "مسئله" to "مسئله",
        "حتمن" to "حتماً", "لطفن" to "لطفاً", "نمیدونم" to "نمی‌دانم"
    )
    private val nextWords = mapOf(
        "سلام" to listOf("خوبی؟","دوست","عزیز","وقت‌بخیر"),
        "من" to listOf("هم","امروز","می‌خواهم","فکر"),
        "امروز" to listOf("هوا","خیلی","می‌خواهم","روز"),
        "خوبی" to listOf("؟","ممنون","چطوری؟"),
        "چه" to listOf("خبر؟","کار","طوری؟"),
        "خیلی" to listOf("خوب","ممنون","زیاد","عالی"),
        "مثلاً" to listOf("امروز","اگر","اینکه")
    )
    private val stickerEmojis = listOf(
        "😀","😃","😄","😁","😆","😅","😂","🤣","🥲","😊","😇","🙂","🙃","😉","😍","🥰","😘","😋","😎","🤩",
        "🥳","😏","😴","🤗","🤔","🫡","🤫","😭","🥹","😤","😡","🤯","😱","🤝","👏","🙌","👍","👎","❤️","🧡",
        "💛","💚","💙","💜","🖤","🤍","💖","💕","💞","💯","🔥","✨","⭐","🌹","🌷","🌸","🌻","🍀","☀️","🌈",
        "🎉","🎊","🎁","🎂","🍰","☕","🍵","🍕","🍔","⚽","🏆","🚗","✈️","🐱","🐶","🦋","🐼","🦄","🌍","🙏"
    )

    override fun onCreateInputView(): View {
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(4, 5, 4, 7)
            setBackgroundColor(Color.rgb(226, 229, 236))
        }
        val toolbar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val mic = toolButton("🎙") { startOfflineSpeech() }
        val stickers = toolButton("استیکر") { stickerMode = !stickerMode; rebuildContent() }
        val settings = toolButton("⌄") { requestHideSelf(0) }
        toolbar.addView(mic, weight(1f, 42))
        toolbar.addView(stickers, weight(2f, 42))
        toolbar.addView(settings, weight(1f, 42))
        panel.addView(toolbar, LinearLayout.LayoutParams(-1, 42))
        suggestionRow = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        panel.addView(suggestionRow, LinearLayout.LayoutParams(-1, 43))
        rebuildContent()
        refreshSuggestions()
        return panel
    }

    private fun rebuildContent() {
        while (panel.childCount > 2) panel.removeViewAt(2)
        if (stickerMode) {
            val scroll = ScrollView(this)
            val grid = GridLayout(this).apply { columnCount = 8; alignmentMode = GridLayout.ALIGN_BOUNDS }
            stickerEmojis.forEach { emoji ->
                val v = TextView(this).apply {
                    text = emoji; textSize = 25f; gravity = Gravity.CENTER
                    setOnClickListener { currentInputConnection?.commitText(emoji, 1) }
                }
                grid.addView(v, GridLayout.LayoutParams().apply { width = 0; height = dp(45); columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f) })
            }
            scroll.addView(grid)
            panel.addView(scroll, LinearLayout.LayoutParams(-1, dp(245)))
            return
        }
        rows.forEach { keys ->
            val row = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
            keys.forEach { key -> row.addView(keyButton(key) { typeKey(key) }, weight(1f, 49)) }
            panel.addView(row, LinearLayout.LayoutParams(-1, dp(49)))
        }
        val bottom = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        bottom.addView(keyButton("؟۱۲۳") { typeKey("؟") }, weight(1.2f, 49))
        bottom.addView(keyButton("،") { typeKey("،") }, weight(.8f, 49))
        bottom.addView(keyButton("فاصله") { typeKey(" ") }, weight(3.2f, 49))
        bottom.addView(keyButton("⌫") { currentInputConnection?.deleteSurroundingText(1,0); refreshSuggestions() }, weight(1f, 49))
        bottom.addView(keyButton("↵") { currentInputConnection?.commitText("\n",1) }, weight(1f, 49))
        panel.addView(bottom, LinearLayout.LayoutParams(-1, dp(49)))
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun weight(w: Float, h: Int) = LinearLayout.LayoutParams(0, dp(h), w).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) }

    private fun keyButton(label: String, action: () -> Unit) = TextView(this).apply {
        text = label; textSize = if (label.length > 2) 13f else 20f
        gravity = Gravity.CENTER; setTextColor(Color.rgb(35, 39, 49)); setTypeface(null, Typeface.BOLD)
        background = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = dp(8).toFloat() }
        setOnClickListener { action() }
    }

    private fun toolButton(label: String, action: () -> Unit) = TextView(this).apply {
        text = label; textSize = 16f; gravity = Gravity.CENTER; setTextColor(Color.DKGRAY)
        setOnClickListener { action() }
    }

    private fun typeKey(value: String) {
        if (value == " ") applyCorrection()
        currentInputConnection?.commitText(value, 1)
        refreshSuggestions()
    }

    private fun applyCorrection() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        val word = before.takeLastWhile { !it.isWhitespace() }
        val corrected = corrections[word] ?: return
        ic.deleteSurroundingText(word.length, 0)
        ic.commitText(corrected, 1)
    }

    private fun refreshSuggestions() {
        if (!::suggestionRow.isInitialized) return
        suggestionRow.removeAllViews()
        val before = currentInputConnection?.getTextBeforeCursor(60, 0)?.toString().orEmpty()
        val last = before.trim().split(Regex("\\s+")).lastOrNull().orEmpty()
        val choices = (nextWords[last] ?: corrections.filterKeys { it.startsWith(last) && last.isNotEmpty() }.values.toList().take(3))
            .ifEmpty { listOf("سلام", "ممنون", "بله") }.take(3)
        choices.forEach { word ->
            val v = TextView(this).apply {
                text = word; textSize = 15f; gravity = Gravity.CENTER; setTextColor(Color.rgb(40,45,65))
                setOnClickListener {
                    val ic = currentInputConnection ?: return@setOnClickListener
                    val typed = ic.getTextBeforeCursor(60,0)?.toString().orEmpty()
                    val prefix = typed.takeLastWhile { !it.isWhitespace() }
                    if (prefix.isNotEmpty()) ic.deleteSurroundingText(prefix.length,0)
                    ic.commitText("$word ",1); refreshSuggestions()
                }
            }
            suggestionRow.addView(v, LinearLayout.LayoutParams(0, -1, 1f))
        }
    }

    private fun startOfflineSpeech() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "تشخیص گفتار روی این دستگاه در دسترس نیست", Toast.LENGTH_LONG).show()
            return
        }
        try {
            speechRecognizer?.destroy()
            speechRecognizer = if (Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(this))
                SpeechRecognizer.createOnDeviceSpeechRecognizer(this) else SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: android.os.Bundle?) { Toast.makeText(this@HushImeService, "گوش می‌دهم…", Toast.LENGTH_SHORT).show() }
                override fun onResults(results: android.os.Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) currentInputConnection?.commitText(text, 1)
                    refreshSuggestions()
                }
                override fun onError(error: Int) { Toast.makeText(this@HushImeService, "گفتار آفلاین در دسترس نیست؛ بسته زبان فارسی دستگاه را بررسی کن", Toast.LENGTH_LONG).show() }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: android.os.Bundle?) {}
                override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fa-IR")
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            speechRecognizer?.startListening(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "برای میکروفون مجوز لازم است یا موتور گفتار نصب نیست", Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        super.onDestroy()
    }
}
