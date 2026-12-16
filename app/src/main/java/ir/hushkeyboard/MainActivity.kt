package ir.hushkeyboard
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.content.Context
import android.content.pm.PackageManager
import android.Manifest
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER; setPadding(24,30,24,30); setBackgroundColor(0xFFF4F2FA.toInt()) }
        root.addView(TextView(this).apply { text="هوش‌کیبورد فارسی"; textSize=27f; gravity=Gravity.CENTER; setTextColor(0xFF28233A.toInt()) })
        root.addView(TextView(this).apply { text="صفحه‌کلید فارسی با پیشنهاد و اصلاح واژه آفلاین"; textSize=15f; gravity=Gravity.CENTER; setPadding(0,16,0,24) })
        fun button(label:String, action:()->Unit) { root.addView(Button(this).apply { text=label; isAllCaps=false; setOnClickListener { action() } }, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=12 }) }
        button("۱. فعال‌سازی صفحه‌کلید") { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        button("۲. انتخاب هوش‌کیبورد") { (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker() }
        button("مجوز میکروفون") {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),42)
            else Toast.makeText(this,"مجوز میکروفون فعال است",Toast.LENGTH_SHORT).show()
        }
        root.addView(TextView(this).apply {
            text="اصلاح و پیشنهاد فعلی با واژه‌نامه داخلی انجام می‌شود. تشخیص گفتار فقط در دستگاه‌هایی فعال می‌شود که تشخیص آفلاین فارسی و بسته زبان آن را پشتیبانی کنند. بخش شکلک‌ها شامل ۱۰۰۰ ترکیب ایموجی است، نه فایل تصویر استیکر."
            textSize=14f; gravity=Gravity.CENTER; setPadding(8,24,8,8)
        })
        setContentView(root)
    }
}