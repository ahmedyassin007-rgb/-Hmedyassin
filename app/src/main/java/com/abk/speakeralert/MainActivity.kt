package com.abk.speakeralert

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.Gravity

class MainActivity : Activity() {
    private lateinit var status: TextView
    private val requestCode = 41

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
        }
        val title = TextView(this).apply {
            text = "ABK\nتنبيه مكبر الصوت"
            textSize = 26f
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "المراقبة متوقفة"
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 36, 0, 28)
        }
        val start = Button(this).apply {
            text = "تشغيل المراقبة"
            setOnClickListener { requestAndStart() }
        }
        val stop = Button(this).apply {
            text = "إيقاف المراقبة"
            setOnClickListener {
                stopService(Intent(this@MainActivity, MonitorService::class.java))
                status.text = "المراقبة متوقفة"
            }
        }
        val note = TextView(this).apply {
            text = "لا يسجل التطبيق المكالمات أو الصوت. يعتمد اكتشاف السبيكر على ما يسمح به إصدار Android والجهاز، وقد لا يظهر مسار مكالمة الهاتف لبعض التطبيقات أو الإصدارات."
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 28, 0, 0)
        }
        layout.addView(title)
        layout.addView(status)
        layout.addView(start)
        layout.addView(stop)
        layout.addView(note)
        setContentView(layout)
    }

    private fun requestAndStart() {
        val permissions = mutableListOf(Manifest.permission.READ_PHONE_STATE)
        if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = permissions.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            requestPermissions(missing.toTypedArray(), requestCode)
        } else {
            startMonitor()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == this.requestCode && grantResults.isNotEmpty() &&
            grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
            startMonitor()
        } else if (requestCode == this.requestCode) {
            status.text = "يلزم منح الصلاحيات لتشغيل المراقبة"
        }
    }

    private fun startMonitor() {
        val intent = Intent(this, MonitorService::class.java)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
        status.text = "المراقبة تعمل أثناء وجود الخدمة"
    }
}
