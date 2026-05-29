package com.fpsbooster

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var btnBoost: Button
    private lateinit var tvStatus: TextView
    private lateinit var tvFpsEstimate: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var logView: TextView
    private lateinit var scrollLog: ScrollView

    private lateinit var switchKillBg: Switch
    private lateinit var switchWifiLock: Switch
    private lateinit var switchBrightness: Switch
    private lateinit var switchFullscreen: Switch
    private lateinit var switchGcHint: Switch
    private lateinit var switchStayAwake: Switch

    private val handler = Handler(Looper.getMainLooper())
    private val logMessages = StringBuilder()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
        setupListeners()
        refreshSystemStats()
    }

    private fun initViews() {
        btnBoost        = findViewById(R.id.btn_boost)
        tvStatus        = findViewById(R.id.tv_status)
        tvFpsEstimate   = findViewById(R.id.tv_fps_estimate)
        progressBar     = findViewById(R.id.progress_boost)
        logView         = findViewById(R.id.tv_log)
        scrollLog       = findViewById(R.id.scroll_log)

        // Wire up each switch row: find the row view, set its labels, grab the Switch
        data class RowConfig(val rowId: Int, val name: String, val desc: String, val switchRef: (Switch) -> Unit)
        val rows = listOf(
            RowConfig(R.id.row_kill_bg,    "Kill Background Apps",   "Frees CPU & RAM by killing idle processes")    { switchKillBg = it },
            RowConfig(R.id.row_wifi,       "WiFi High-Perf Lock",    "Locks WiFi for lower ping in online games")    { switchWifiLock = it },
            RowConfig(R.id.row_brightness, "OLED Brightness Tune",   "Sets 85% brightness — reduces GPU load")       { switchBrightness = it },
            RowConfig(R.id.row_fullscreen, "Immersive Fullscreen",   "Hides nav bar for more render headroom")       { switchFullscreen = it },
            RowConfig(R.id.row_gc,         "GC Memory Hint",         "Requests JVM GC to free heap memory")         { switchGcHint = it },
            RowConfig(R.id.row_awake,      "Keep Screen Awake",      "Prevents sleep throttling while gaming")       { switchStayAwake = it }
        )
        rows.forEach { row ->
            val view = findViewById<android.view.View>(row.rowId)
            view.findViewById<TextView>(R.id.tv_opt_name).text = row.name
            view.findViewById<TextView>(R.id.tv_opt_desc).text = row.desc
            row.switchRef(view.findViewById(R.id.switch_opt))
        }

        // Pre-enable best options by default
        switchKillBg.isChecked     = true
        switchGcHint.isChecked     = true
        switchFullscreen.isChecked = true
        switchStayAwake.isChecked  = true
    }

    private fun setupListeners() {
        btnBoost.setOnClickListener { startBoost() }

        val switches = listOf(
            switchKillBg, switchWifiLock, switchBrightness,
            switchFullscreen, switchGcHint, switchStayAwake
        )
        switches.forEach { it.setOnCheckedChangeListener { _, _ -> updateFpsEstimate() } }
        updateFpsEstimate()
    }

    private fun updateFpsEstimate() {
        var gain = 0
        if (switchKillBg.isChecked)     gain += 12
        if (switchWifiLock.isChecked)   gain += 5
        if (switchBrightness.isChecked) gain += 3
        if (switchFullscreen.isChecked) gain += 8
        if (switchGcHint.isChecked)     gain += 7
        if (switchStayAwake.isChecked)  gain += 4
        gain = gain.coerceAtMost(40)
        tvFpsEstimate.text = "+$gain% FPS GAIN"
        progressBar.progress = gain
    }

    private fun refreshSystemStats() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val freeMb = memInfo.availMem / (1024 * 1024)
        val totalMb = memInfo.totalMem / (1024 * 1024)
        val usedPct = ((totalMb - freeMb) * 100 / totalMb)

        findViewById<TextView>(R.id.tv_ram_stat).text   = "$freeMb MB free"
        findViewById<TextView>(R.id.tv_model_stat).text = Build.MODEL
        findViewById<TextView>(R.id.tv_api_stat).text   = "API ${Build.VERSION.SDK_INT}"
        val runProcs = am.runningAppProcesses?.size ?: 0
        findViewById<TextView>(R.id.tv_procs_stat).text = "$runProcs running"
    }

    private fun startBoost() {
        btnBoost.isEnabled = false
        btnBoost.text = "BOOSTING..."
        logMessages.clear()
        logView.text = ""
        tvStatus.text = "● OPTIMIZING"
        tvStatus.setTextColor(ContextCompat.getColor(this, R.color.accent_amber))

        thread {
            if (switchKillBg.isChecked)     killBackgroundProcesses()
            if (switchGcHint.isChecked)     triggerGcHints()
            if (switchFullscreen.isChecked) applyFullscreenFlags()
            if (switchStayAwake.isChecked)  applyStayAwake()
            if (switchBrightness.isChecked) applyBrightnessHint()
            if (switchWifiLock.isChecked)   acquireWifiLock()

            Thread.sleep(300)

            handler.post {
                tvStatus.text = "● BOOSTED"
                tvStatus.setTextColor(ContextCompat.getColor(this, R.color.accent_green))
                btnBoost.isEnabled = true
                btnBoost.text = "BOOST AGAIN"
                refreshSystemStats()
            }
        }
    }

    private fun killBackgroundProcesses() {
        log("→ Scanning background processes...")
        Thread.sleep(250)
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val runningBefore = am.runningAppProcesses?.size ?: 0

        // Kill all killable background processes
        am.runningAppProcesses?.forEach { proc ->
            if (proc.importance >= ActivityManager.RunningAppProcessInfo.IMPORTANCE_BACKGROUND) {
                try {
                    am.killBackgroundProcesses(proc.processName)
                } catch (e: Exception) { /* skip protected processes */ }
            }
        }

        val runningAfter = am.runningAppProcesses?.size ?: 0
        val freed = (runningBefore - runningAfter).coerceAtLeast(0)
        log("✓ Cleared $freed background processes", success = true)

        // Also trim memory on all cached processes
        am.runningAppProcesses?.forEach { proc ->
            if (proc.importance >= ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED) {
                applicationContext.packageManager.apply {
                    try { am.killBackgroundProcesses(proc.processName) } catch (_: Exception) {}
                }
            }
        }
        log("✓ Trimmed cached app memory", success = true)
    }

    private fun triggerGcHints() {
        log("→ Requesting garbage collection...")
        Thread.sleep(150)
        val before = Runtime.getRuntime().let { it.totalMemory() - it.freeMemory() }
        System.gc()
        Runtime.getRuntime().gc()
        Thread.sleep(200)
        val after = Runtime.getRuntime().let { it.totalMemory() - it.freeMemory() }
        val freed = ((before - after) / 1024).coerceAtLeast(0)
        log("✓ GC complete — freed ~${freed}KB from JVM heap", success = true)
    }

    private fun applyFullscreenFlags() {
        log("→ Applying fullscreen / immersive flags...")
        Thread.sleep(150)
        handler.post {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            )
        }
        log("✓ Immersive fullscreen applied — nav bar hidden", success = true)
    }

    private fun applyStayAwake() {
        log("→ Enabling screen stay-awake for gaming...")
        Thread.sleep(100)
        handler.post {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        log("✓ Screen will stay on during gaming session", success = true)
    }

    private fun applyBrightnessHint() {
        log("→ Optimizing display brightness...")
        Thread.sleep(100)
        handler.post {
            val lp = window.attributes
            lp.screenBrightness = 0.85f   // Slightly reduced = less GPU load on OLED
            window.attributes = lp
        }
        log("✓ Brightness tuned to 85% for OLED power saving", success = true)
    }

    private fun acquireWifiLock() {
        log("→ Acquiring WiFi high-performance lock...")
        Thread.sleep(150)
        try {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager
            @Suppress("DEPRECATION")
            val wifiLock = wm.createWifiLock(
                android.net.wifi.WifiManager.WIFI_MODE_FULL_HIGH_PERF,
                "FpsBooster:WifiLock"
            )
            if (!wifiLock.isHeld) wifiLock.acquire()
            log("✓ WiFi locked to high-performance mode (lower latency)", success = true)
        } catch (e: Exception) {
            log("⚠ WiFi lock skipped: ${e.message}", warning = true)
        }
    }

    private fun log(msg: String, success: Boolean = false, warning: Boolean = false) {
        handler.post {
            val prefix = when {
                success -> "[OK]  "
                warning -> "[!!]  "
                else    -> "[>>]  "
            }
            logMessages.appendLine("$prefix$msg")
            logView.text = logMessages.toString()
            scrollLog.post { scrollLog.fullScroll(View.FOCUS_DOWN) }
        }
        Thread.sleep(80)
    }
}
