package ir.hushkeyboard
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(24,32,24,32); setBackgroundColor(0xFFF4F2FA.toInt()) }
        root.addView(TextView(this).apply { text="هوش‌کیبورد فارسی"; textSize=26f; gravity=Gravity.CENTER; setTextColor(0xFF28233A.toInt()) })
        root.addView(TextView(this).apply { text="کیبورد فارسی با پیشنهاد واژه آفلاین"; textSize=16f; gravity=Gravity.CENTER; setPadding(0,18,0,28) })
        fun addButton(label:String, action:()->Unit) { root.addView(Button(this).apply { text=label; isAllCaps=false; setOnClickListener { action() } }, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=12 }) }
        addButton("۱. فعال‌سازی در تنظیمات صفحه‌کلید") { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        addButton("۲. انتخاب هوش‌کیبورد") { (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker() }
        root.addView(TextView(this).apply { text="برای استفاده، ابتدا کیبورد را فعال و سپس از فهرست صفحه‌کلیدها انتخاب کن. پیشنهادهای فعلی روی گوشی و بدون اینترنت انجام می‌شوند."; textSize=14f; gravity=Gravity.CENTER; setPadding(8,24,8,8) })
        setContentView(root)
    }
}
