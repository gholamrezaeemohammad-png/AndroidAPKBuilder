package com.hushkeyboard

import android.inputmethodservice.InputMethodService
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.KeyEvent
import android.widget.Button
import android.widget.LinearLayout

class HushImeService : InputMethodService() {
    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(3,5,3,5); setBackgroundColor(Color.rgb(235,238,243)) }
        val suggestions = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        listOf("سلام","من","خوب").forEach { word -> suggestions.addView(key(word) { currentInputConnection?.commitText(word,1) }, LinearLayout.LayoutParams(0,42,1f)) }
        root.addView(suggestions)
        val rows = listOf(listOf("ض","ص","ث","ق","ف","غ","ع","ه","خ","ح","ج"), listOf("ش","س","ی","ب","ل","ا","ت","ن","م","ک","گ"), listOf("ظ","ط","ز","ر","ذ","د","پ","و","چ"))
        rows.forEach { row ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            row.forEach { ch -> line.addView(key(ch) { currentInputConnection?.commitText(ch,1) }, LinearLayout.LayoutParams(0,49,1f)) }
            root.addView(line)
        }
        val bottom = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        bottom.addView(key("؟۱۲۳") { currentInputConnection?.commitText("؟",1) }, LinearLayout.LayoutParams(0,49,1f))
        bottom.addView(key("،") { currentInputConnection?.commitText("،",1) }, LinearLayout.LayoutParams(0,49,1f))
        bottom.addView(key("فاصله") { currentInputConnection?.commitText(" ",1) }, LinearLayout.LayoutParams(0,49,3f))
        bottom.addView(key("⌫") { currentInputConnection?.deleteSurroundingText(1,0) }, LinearLayout.LayoutParams(0,49,1f))
        bottom.addView(key("↵") { currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER)) }, LinearLayout.LayoutParams(0,49,1f))
        root.addView(bottom)
        return root
    }
    private fun key(label: String, action: () -> Unit) = Button(this).apply {
        text = label; isAllCaps = false; textSize = 16f; setTextColor(Color.BLACK); typeface = Typeface.DEFAULT_BOLD
        setPadding(0,0,0,0); setOnClickListener { action() }
    }
}
