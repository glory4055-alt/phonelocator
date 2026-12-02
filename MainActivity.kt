package ir.phonelocator.app

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var root: LinearLayout

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val sv = ScrollView(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        sv.addView(root)
        setContentView(sv)
    }

    override fun onResume() { super.onResume(); render() }

    private fun tv(t: String, size: Float = 16f) = TextView(this).apply {
        text = t; textSize = size; setPadding(0, dp(8), 0, dp(8))
        textAlignment = View.TEXT_ALIGNMENT_VIEW_START
    }

    private fun btn(t: String, onClick: () -> Unit) = Button(this).apply {
        text = t; textSize = 16f; setOnClickListener { onClick() }
    }

    private fun render() {
        root.removeAllViews()
        when (Prefs.role(this)) {
            "guardian" -> guardianUi()
            "ward" -> wardUi()
            else -> chooserUi()
        }
    }

    private fun chooserUi() {
        root.addView(tv("ردیاب پیامکی", 26f))
        root.addView(tv("این گوشی مال چه کسی است؟"))
        root.addView(btn("من نگهبان هستم (می‌خواهم مکان دیگری را ببینم)") {
            Prefs.setRole(this, "guardian"); askPermissions(); render()
        })
        root.addView(btn("این گوشی کودک / سالمند است") {
            Prefs.setRole(this, "ward"); askPermissions(); render()
        })
    }

    private fun guardianUi() {
        root.addView(tv("نگهبان", 24f))
        root.addView(tv("شماره‌ی گوشی مقابل را وارد کنید. برنامه باید روی آن گوشی هم نصب باشد."))
        val phone = EditText(this).apply {
            hint = "مثلاً 09121234567"
            inputType = InputType.TYPE_CLASS_PHONE
            setText(Prefs.lastNumber(this@MainActivity))
            textSize = 20f
        }
        root.addView(phone)
        val status = tv("")
        root.addView(btn("درخواست مکان") {
            val n = phone.text.toString().trim()
            if (Prefs.norm(n).length < 7) { toast("شماره درست نیست"); return@btn }
            if (!has(Manifest.permission.SEND_SMS)) { askPermissions(); return@btn }
            Prefs.setLastNumber(this, n)
            val ok = Sms.send(this, n, Sms.REQ + " (PhoneLocator location request)")
            status.text = if (ok) "درخواست فرستاده شد. وقتی جواب برسد اعلان می‌آید." else "ارسال پیامک ناموفق بود."
        })
        root.addView(btn("نمایش آخرین مکان این شماره") {
            val n = phone.text.toString().trim()
            val loc = Prefs.loc(this, n)
            if (loc == null) toast("هنوز مکانی از این شماره نرسیده")
            else startActivity(Intent(this, MapActivity::class.java).putExtra("loc", loc).putExtra("from", n))
        })
        root.addView(status)
        root.addView(btn("تغییر نقش گوشی") { Prefs.setRole(this, null); render() })
    }

    private fun wardUi() {
        root.addView(tv("گوشی کودک / سالمند", 24f))
        root.addView(tv("شماره‌ی نگهبان‌ها را بنویسید (با ویرگول جدا کنید). به درخواست آن‌ها خودکار جواب داده می‌شود و SOS به آن‌ها می‌رود."))
        val nums = EditText(this).apply {
            hint = "09121234567, 09351234567"
            setText(Prefs.caregivers(this@MainActivity))
            inputType = InputType.TYPE_CLASS_PHONE or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            textSize = 18f
        }
        root.addView(nums)
        root.addView(btn("ذخیره‌ی شماره‌ها") {
            Prefs.setCaregivers(this, nums.text.toString()); toast("ذخیره شد")
        })
        val sos = Button(this).apply {
            text = "SOS"; textSize = 36f; setTextColor(Color.WHITE); setBackgroundColor(Color.RED)
            setOnClickListener { confirmSos(nums.text.toString()) }
        }
        root.addView(sos, LinearLayout.LayoutParams(-1, dp(180)).apply { topMargin = dp(16); bottomMargin = dp(16) })
        root.addView(btn("اعطای دسترسی‌ها (پیامک، مکان، اعلان)") { askPermissions() })
        root.addView(tv("نکته: برای کار خودکار در پس‌زمینه، دسترسی مکان را روی «همیشه مجاز» بگذارید و بهینه‌سازی باتری این برنامه را خاموش کنید."))
        root.addView(btn("تغییر نقش گوشی") { Prefs.setRole(this, null); render() })
    }

    private fun confirmSos(numbersText: String) {
        Prefs.setCaregivers(this, numbersText)
        val list = Prefs.caregiverList(this)
        if (list.isEmpty()) { toast("اول شماره‌ی نگهبان را بنویسید"); return }
        if (!has(Manifest.permission.SEND_SMS)) { askPermissions(); return }
        AlertDialog.Builder(this)
            .setTitle("ارسال SOS؟")
            .setMessage("پیام کمک و مکان شما برای نگهبان‌ها فرستاده می‌شود.")
            .setPositiveButton("بله، بفرست") { _, _ ->
                LocationHelper.get(this) { l ->
                    val body = Sms.locBody(Sms.SOS, l)
                    var okCount = 0
                    for (n in list) if (Sms.send(this, n, body)) okCount++
                    toast(if (okCount > 0) "SOS فرستاده شد" else "ارسال ناموفق بود")
                }
            }
            .setNegativeButton("نه", null)
            .show()
    }

    private fun has(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    private fun askPermissions() {
        val need = mutableListOf(
            Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS,
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= 33) need.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = need.filter { !has(it) }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 1)
        else askBackground()
    }

    private fun askBackground() {
        if (Prefs.role(this) == "ward" && has(Manifest.permission.ACCESS_FINE_LOCATION) &&
            !has(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION), 2)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1) askBackground()
    }
}
