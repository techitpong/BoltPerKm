package com.boltperkm

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.util.TypedValue
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var status: TextView
    private lateinit var good: EditText
    private lateinit var low: EditText
    private lateinit var top: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)

        val pad = dp(16)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        fun label(t: String) = TextView(this).apply { text = t; setPadding(0, dp(12), 0, 0) }
        fun numField(v: String, decimal: Boolean) = EditText(this).apply {
            setText(v)
            inputType = InputType.TYPE_CLASS_NUMBER or
                (if (decimal) InputType.TYPE_NUMBER_FLAG_DECIMAL else 0)
        }

        col.addView(TextView(this).apply {
            text = "Bolt บาท/กม."
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
        })
        col.addView(TextView(this).apply {
            text = "คำนวณ รายได้ ÷ (ระยะไปรับ + ระยะไปส่ง) แล้วแสดง popup ตอนมีงานเข้าในแอป Bolt Driver"
        })

        status = TextView(this).apply { setPadding(0, dp(12), 0, dp(4)) }
        col.addView(status)

        col.addView(Button(this).apply {
            text = "1) เปิดการตั้งค่า \"การช่วยเหลือพิเศษ\" แล้วเปิดใช้ Bolt บาท/กม."
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        col.addView(TextView(this).apply {
            text = "ถ้าสวิตช์เป็นสีเทากดไม่ได้ (Android 13+): ไปที่ ตั้งค่า > แอป > Bolt บาท/กม. > จุดสามจุดมุมขวาบน > \"อนุญาตการตั้งค่าที่ถูกจำกัด\" แล้วกลับมาเปิดใหม่"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        })

        col.addView(label("เขียว (คุ้ม) เมื่อ บาท/กม. ≥"))
        good = numField(fmt(prefs.goodThreshold), true).also { col.addView(it) }
        col.addView(label("เหลือง เมื่อ ≥ (ต่ำกว่านี้ = แดง)"))
        low = numField(fmt(prefs.lowThreshold), true).also { col.addView(it) }
        col.addView(label("ตำแหน่ง popup ห่างขอบบน (dp)"))
        top = numField(prefs.topOffsetDp.toString(), false).also { col.addView(it) }

        col.addView(Button(this).apply {
            text = "บันทึกการตั้งค่า"
            setOnClickListener { save() }
        })
        col.addView(Button(this).apply {
            text = "ทดสอบ popup (39.55 บ. / 2.9 + 2.5 กม.)"
            setOnClickListener {
                save()
                val s = FareAccessibilityService.instance
                if (s == null) toast("ยังไม่ได้เปิดบริการ ให้ทำข้อ 1 ก่อน") else s.showTest()
            }
        })

        setContentView(ScrollView(this).apply { addView(col) })
    }

    override fun onResume() {
        super.onResume()
        val on = isServiceEnabled()
        status.text = if (on) "สถานะ: เปิดใช้งานแล้ว ✅" else "สถานะ: ยังไม่ได้เปิดใช้งาน ❌"
    }

    private fun save() {
        good.text.toString().toFloatOrNull()?.let { prefs.goodThreshold = it }
        low.text.toString().toFloatOrNull()?.let { prefs.lowThreshold = it }
        top.text.toString().toIntOrNull()?.let { prefs.topOffsetDp = it }
        toast("บันทึกแล้ว")
    }

    private fun isServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        val me = ComponentName(this, FareAccessibilityService::class.java).flattenToString()
        return enabled.split(':').any { it.equals(me, ignoreCase = true) }
    }

    private fun fmt(f: Float) = if (f % 1f == 0f) f.toInt().toString() else f.toString()
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
