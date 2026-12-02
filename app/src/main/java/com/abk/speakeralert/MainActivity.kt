package com.abk.speakeralert

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var statusDot: TextView
    private lateinit var startButton: Button
    private val requestCode = 41
    private val navy = Color.rgb(8, 18, 39)
    private val panel = Color.rgb(18, 34, 61)
    private val blue = Color.rgb(40, 118, 245)
    private val muted = Color.rgb(170, 188, 213)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = navy
        window.navigationBarColor = navy
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(22))
            setBackgroundColor(navy)
        }
        val scroll = ScrollView(this).apply { addView(root) }

        val brandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = label("ABK", 22f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = rounded(blue, 18)
            layoutParams = LinearLayout.LayoutParams(dp(62), dp(62))
        }
        val brandText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), 0, 0, 0) }
        brandText.addView(label("مراقب مكبر الصوت", 20f, Color.WHITE, true))
        brandText.addView(label("SMART SPEAKER ALERT", 10f, muted, true))
        brandRow.addView(logo)
        brandRow.addView(brandText)
        root.addView(brandRow)

        val hero = card()
        hero.setPadding(dp(18), dp(20), dp(18), dp(20))
        hero.addView(label("راقب مكالماتك بثقة", 22f, Color.WHITE, true))
        hero.addView(label("ينبّهك ABK عند رصد تشغيل مكبر الصوت أثناء المكالمة الهاتفية العادية.", 14f, muted, false).apply {
            setPadding(0, dp(9), 0, dp(18))
        })
        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(Color.rgb(27, 48, 75), 14)
            setPadding(dp(13), dp(12), dp(13), dp(12))
        }
        statusDot = label("●", 17f, Color.rgb(255, 190, 70), true)
        status = label("المراقبة غير مفعّلة", 14f, Color.WHITE, true).apply { setPadding(dp(8), 0, 0, 0) }
        statusRow.addView(statusDot)
        statusRow.addView(status)
        hero.addView(statusRow)
        root.addView(hero, marginTop(24))

        startButton = Button(this).apply {
            text = "تفعيل المراقبة"
            textSize = 16f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(blue, 15)
            setOnClickListener { requestAndStart() }
        }
        root.addView(startButton, marginTop(16))
        val stop = Button(this).apply {
            text = "إيقاف المراقبة"
            textSize = 14f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(48, 64, 87), 15)
            setOnClickListener {
                stopService(Intent(this@MainActivity, MonitorService::class.java))
                showStopped()
            }
        }
        root.addView(stop, marginTop(8))

        val info = card()
        info.addView(label("كيف يعمل ABK؟", 17f, Color.WHITE, true))
        info.addView(label("١. فعّل المراقبة وامنح إذن حالة الهاتف والإشعارات.\n٢. ابدأ مكالمة هاتفية عادية.\n٣. عند رصد اختيار مكبر الصوت، يصلك إشعار فوري بعنوان: تم تشغيل مكبر الصوت.", 14f, muted, false).apply {
            setPadding(0, dp(10), 0, 0)
        })
        root.addView(info, marginTop(18))

        val privacy = card()
        privacy.addView(label("خصوصيتك أولاً", 16f, Color.WHITE, true))
        privacy.addView(label("لا يسجل ABK المكالمات، ولا يلتقط الصوت، ولا يستخدم الميكروفون.", 13f, muted, false).apply {
            setPadding(0, dp(7), 0, 0)
        })
        root.addView(privacy, marginTop(12))

        val warning = label("ملاحظة تقنية: نظام Android لا يتيح لكل التطبيقات معرفة مسار صوت المكالمة الخلوية على جميع الهواتف. لذلك قد يختلف رصد السبيكر حسب إصدار النظام والجهاز، ويجب اختبار التنبيه على هاتفك.", 12f, Color.rgb(255, 204, 125), false).apply {
            setPadding(dp(4), dp(16), dp(4), dp(8))
        }
        root.addView(warning)
        setContentView(scroll)
        refreshStatus()
    }

    override fun onResume() { super.onResume(); if (::status.isInitialized) refreshStatus() }

    private fun requestAndStart() {
        val permissions = mutableListOf(Manifest.permission.READ_PHONE_STATE)
        if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = permissions.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), requestCode) else startMonitor()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == this.requestCode && grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
            startMonitor()
        } else if (requestCode == this.requestCode) {
            status.text = "يلزم منح الصلاحيات لتفعيل المراقبة"
        }
    }

    private fun startMonitor() {
        val intent = Intent(this, MonitorService::class.java)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
        status.text = "المراقبة نشطة"
        statusDot.setTextColor(Color.rgb(70, 220, 145))
        startButton.text = "المراقبة قيد التشغيل"
    }

    private fun refreshStatus() {
        val active = getSharedPreferences("abk", MODE_PRIVATE).getBoolean("monitoring", false)
        status.text = if (active) "المراقبة نشطة" else "المراقبة غير مفعّلة"
        statusDot.setTextColor(if (active) Color.rgb(70, 220, 145) else Color.rgb(255, 190, 70))
        startButton.text = if (active) "المراقبة قيد التشغيل" else "تفعيل المراقبة"
    }

    private fun showStopped() {
        getSharedPreferences("abk", MODE_PRIVATE).edit().putBoolean("monitoring", false).apply()
        refreshStatus()
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(panel, 20)
        setPadding(dp(17), dp(17), dp(17), dp(17))
    }
    private fun label(textValue: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = textValue; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
        gravity = Gravity.START
    }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }
    private fun marginTop(value: Int) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(value) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}