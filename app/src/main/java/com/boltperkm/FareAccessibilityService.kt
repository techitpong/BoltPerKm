package com.boltperkm

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class FareAccessibilityService : AccessibilityService() {

    companion object {
        const val BOLT_PACKAGE = "ee.mtakso.driver"
        @Volatile var instance: FareAccessibilityService? = null
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var prefs: Prefs
    private lateinit var wm: WindowManager

    private var box: LinearLayout? = null
    private var mainText: TextView? = null
    private var subText: TextView? = null

    private val scanRunnable = Runnable { scan() }
    private val hideRunnable = Runnable { showIdle() }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        prefs = Prefs(this)
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        createOverlay()
        showIdle()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (pkg == BOLT_PACKAGE) {
            // รวมหลาย event ที่มาติดๆ กันให้สแกนครั้งเดียว
            handler.removeCallbacks(scanRunnable)
            handler.postDelayed(scanRunnable, 250)
        } else if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            pkg != packageName && pkg != "com.android.systemui"
        ) {
            // ผู้ใช้ออกจาก Bolt ไปแอปอื่น -> ซ่อน popup
            showIdle()
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        box?.let {
            try { wm.removeView(it) } catch (_: Exception) {}
        }
        box = null
        instance = null
        super.onDestroy()
    }

    /** อ่านเฉพาะหน้าต่างของ Bolt เท่านั้น */
    private fun scan() {
        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != BOLT_PACKAGE) return

        val texts = ArrayList<String>()
        collect(root, texts, 0)
        val info = FareParser.parse(texts)

        if (info != null) {
            handler.removeCallbacks(hideRunnable)
            showOverlay(info)
        } else {
            // ไม่เจอการ์ดงาน -> ซ่อนหลังหน่วงเล็กน้อย กันกะพริบ
            handler.removeCallbacks(hideRunnable)
            handler.postDelayed(hideRunnable, 1000)
        }
    }

    private fun collect(node: AccessibilityNodeInfo?, out: MutableList<String>, depth: Int) {
        if (node == null || depth > 40) return
        node.text?.toString()?.takeIf { it.isNotBlank() }?.let { out.add(it) }
        node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { out.add(it) }
        for (i in 0 until node.childCount) collect(node.getChild(i), out, depth + 1)
    }

    fun showTest() {
        showOverlay(FareInfo(2.9, 2.5, 39.55))
        handler.removeCallbacks(hideRunnable)
        handler.postDelayed(hideRunnable, 5000)
    }

    private fun dp(v: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

    private fun showOverlay(info: FareInfo) {
        prefs = Prefs(this)
        val perKm = info.perKm
        val color = when {
            perKm >= prefs.goodThreshold -> Color.parseColor("#2E7D32")
            perKm >= prefs.lowThreshold -> Color.parseColor("#F9A825")
            else -> Color.parseColor("#C62828")
        }
        val textColor = if (color == Color.parseColor("#F9A825")) Color.BLACK else Color.WHITE

        if (box == null) createOverlay()
        box?.apply {
            minimumWidth = 0
            minimumHeight = 0
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        mainText?.visibility = View.VISIBLE
        subText?.visibility = View.VISIBLE
        val bg = GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setColor(color)
        }
        box?.background = bg
        mainText?.setTextColor(textColor)
        subText?.setTextColor(textColor)
        mainText?.text = String.format(Locale.US, "฿%.2f / กม.", perKm)
        subText?.text = String.format(
            Locale.US, "%.2f ÷ (%.1f + %.1f = %.1f กม.)",
            info.fare, info.pickupKm, info.tripKm, info.totalKm
        )

        val lp = box?.layoutParams as? WindowManager.LayoutParams
        if (lp != null) {
            lp.y = dp(prefs.topOffsetDp)
            wm.updateViewLayout(box, lp)
        }
    }

    private fun createOverlay() {
        val tv1 = TextView(this).apply {
            textSize = 22f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        val tv2 = TextView(this).apply {
            textSize = 12f
            gravity = Gravity.CENTER
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
            addView(tv1)
            addView(tv2)
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            // ไม่รับการสัมผัส/โฟกัส เพื่อไม่ขวางปุ่ม "รับงาน" ของ Bolt
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(prefs.topOffsetDp)
        }
        wm.addView(layout, lp)
        box = layout
        mainText = tv1
        subText = tv2
    }

    /** สถานะปกติ: แถบเล็กๆ สีจาง ไม่มีตัวเลข เพื่อให้รู้ว่าแอปยังทำงานอยู่ */
    private fun showIdle() {
        handler.removeCallbacks(hideRunnable)
        if (box == null) createOverlay()
        box?.apply {
            minimumWidth = dp(56)
            minimumHeight = dp(10)
            setPadding(0, 0, 0, 0)
            background = GradientDrawable().apply {
                cornerRadius = dp(5).toFloat()
                setColor(Color.argb(70, 120, 120, 120))
            }
        }
        mainText?.visibility = View.GONE
        subText?.visibility = View.GONE
        val lp = box?.layoutParams as? WindowManager.LayoutParams
        if (lp != null) {
            lp.y = dp(prefs.topOffsetDp)
            wm.updateViewLayout(box, lp)
        }
    }
}
