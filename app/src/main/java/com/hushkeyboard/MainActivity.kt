package com.hushkeyboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private lateinit var status: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28,36,28,28) }
        status = TextView(this).apply { text = "هوش‌کیبورد فارسی\nبرای فعال‌سازی، کیبورد را در تنظیمات روشن و انتخاب کن."; textSize = 18f }
        box.addView(status)
        box.addView(Button(this).apply { text = "فعال‌سازی کیبورد"; setOnClickListener { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) } })
        box.addView(Button(this).apply { text = "انتخاب کیبورد"; setOnClickListener { (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker() } })
        box.addView(Button(this).apply { text = "انتخاب موتور صدای فارسی آوا"; setOnClickListener { runCatching { startActivity(Intent("com.android.settings.TTS_SETTINGS")) }.onFailure { startActivity(Intent(Settings.ACTION_SETTINGS)) } } })
        box.addView(Button(this).apply { text = "آزمایش گفتار به متن"; setOnClickListener { startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR").putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fa-IR").putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true).putExtra(RecognizerIntent.EXTRA_PROMPT, "فارسی صحبت کنید"), 41) } })
        box.addView(Button(this).apply { text = "آزمایش متن به گفتار فارسی"; setOnClickListener { tts?.speak("سلام، این آزمایش موتور آفلاین فارسی آوا است", TextToSpeech.QUEUE_FLUSH, null, "hush-test") } })
        setContentView(box)
        tts = TextToSpeech(this, this)
    }
    override fun onInit(code: Int) {
        if (code == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("fa", "IR"))
            status.text = if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) "برای صدای آفلاین فارسی، موتور «صدای فارسی آوا» را در تنظیمات گفتار انتخاب کن." else "موتور گفتار آماده است."
        }
    }
    @Deprecated("Deprecated in Android")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 41 && resultCode == RESULT_OK) status.text = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: "متنی دریافت نشد"
    }
    override fun onDestroy() { tts?.shutdown(); super.onDestroy() }
}
