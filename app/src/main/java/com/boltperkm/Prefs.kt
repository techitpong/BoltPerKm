package com.boltperkm

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** ≥ ค่านี้ = สีเขียว (คุ้ม) */
    var goodThreshold: Float
        get() = sp.getFloat("good", 7f)
        set(v) = sp.edit().putFloat("good", v).apply()

    /** ≥ ค่านี้ = สีเหลือง, ต่ำกว่า = สีแดง */
    var lowThreshold: Float
        get() = sp.getFloat("low", 5f)
        set(v) = sp.edit().putFloat("low", v).apply()

    /** ระยะ popup จากขอบบนจอ (dp) */
    var topOffsetDp: Int
        get() = sp.getInt("top", 80)
        set(v) = sp.edit().putInt("top", v).apply()
}
