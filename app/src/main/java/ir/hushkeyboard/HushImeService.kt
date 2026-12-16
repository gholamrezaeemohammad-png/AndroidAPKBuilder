package ir.hushkeyboard
import android.inputmethodservice.InputMethodService
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*
import android.view.inputmethod.InputConnection

class HushImeService : InputMethodService() {
    private val suggestions = listOf("سلام","خوبی","ممنون","باشه","امروز","من","خیلی","عالی")
    private val nextWords = mapOf("سلام" to listOf("خوبی","دوست","عزیز"), "من" to listOf("هم","امروز","می‌خواهم"), "امروز" to listOf("هوا","خیلی","می‌خواهم"), "خوبی" to listOf("؟","ممنون","چطوری"), "چه" to listOf("خبر","کار","طوری"), "خیلی" to listOf("خوب","ممنون","زیاد"))
    private val rows = listOf("ض ص ث ق ف غ ع ه خ ح ج چ", "ش س ی ب ل ا ت ن م ک گ", "ظ ط ز ر ذ د ئ و .")
    private lateinit var suggestionRow: LinearLayout
    override fun onCreateInputView(): View {
        val panel=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(4,6,4,8); setBackgroundColor(Color.rgb(235,235,242)) }
        suggestionRow=LinearLayout(this).apply { gravity=Gravity.CENTER; orientation=LinearLayout.HORIZONTAL }
        panel.addView(suggestionRow,LinearLayout.LayoutParams(-1,44))
        rows.forEach { line ->
            val row=LinearLayout(this).apply { gravity=Gravity.CENTER; orientation=LinearLayout.HORIZONTAL }
            line.split(" ").forEach { key -> row.addView(keyButton(key) { type(key) },weightParams()) }
            panel.addView(row,LinearLayout.LayoutParams(-1,49))
        }
        val bottom=LinearLayout(this).apply { gravity=Gravity.CENTER; orientation=LinearLayout.HORIZONTAL }
        bottom.addView(keyButton("😊") { type("😊") },weightParams())
        bottom.addView(keyButton("فاصله") { type(" ") },weightParams(2f))
        bottom.addView(keyButton("⌫") { currentInputConnection?.deleteSurroundingText(1,0); refreshSuggestions() },weightParams())
        bottom.addView(keyButton("↵") { currentInputConnection?.commitText("\n",1) },weightParams())
        panel.addView(bottom,LinearLayout.LayoutParams(-1,50))
        refreshSuggestions()
        return panel
    }
    private fun weightParams(weight:Float=1f)=LinearLayout.LayoutParams(0,-1,weight).apply { setMargins(2,2,2,2) }
    private fun keyButton(label:String, action:()->Unit)=TextView(this).apply {
        text=label; textSize=if(label.length>2) 14f else 20f; gravity=Gravity.CENTER; setTextColor(Color.rgb(35,35,45)); setTypeface(null,Typeface.BOLD)
        background=android.graphics.drawable.GradientDrawable().apply { setColor(Color.WHITE); cornerRadius=9f }
        setOnClickListener { action() }
    }
    private fun type(value:String) { currentInputConnection?.commitText(value,1); refreshSuggestions() }
    private fun refreshSuggestions() {
        if(!::suggestionRow.isInitialized) return
        suggestionRow.removeAllViews()
        val before=currentInputConnection?.getTextBeforeCursor(50,0)?.toString().orEmpty()
        val last=before.trim().split(Regex("\\s+")).lastOrNull().orEmpty()
        val choices=(nextWords[last] ?: suggestions.filter { last.isNotEmpty() && it.startsWith(last) }.take(3)).ifEmpty { suggestions.take(3) }.take(3)
        choices.forEach { word ->
            val v=TextView(this).apply { text=word; textSize=16f; gravity=Gravity.CENTER; setTextColor(Color.rgb(40,45,65)); setOnClickListener {
                val ic:InputConnection?=currentInputConnection
                val typed=ic?.getTextBeforeCursor(50,0)?.toString().orEmpty()
                val prefix=typed.takeLastWhile { !it.isWhitespace() }
                if(prefix.isNotEmpty()) ic?.deleteSurroundingText(prefix.length,0)
                ic?.commitText("$word ",1); refreshSuggestions()
            } }
            suggestionRow.addView(v,LinearLayout.LayoutParams(0,-1,1f))
        }
    }
}
