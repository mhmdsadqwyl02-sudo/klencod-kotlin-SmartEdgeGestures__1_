package com.smartedge.gestures.recorder

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import com.smartedge.gestures.R
import com.smartedge.gestures.data.RecCfg
import com.smartedge.gestures.data.SettingsStore

/**
 * "Screen recording setup" dialog (audio source + countdown) in the app's dark glass style.
 * Flow: [Record] -> (permissions) -> system MediaProjection consent -> optional countdown (with Cancel)
 *       -> ScreenRecorderService. Plain Views so it opens instantly from the tile / edge gesture.
 */
class RecordSetupActivity : Activity() {

    private val REQ_CAPTURE = 100
    private val REQ_PERMS = 101
    private lateinit var audioGroup: RadioGroup
    private lateinit var countdownCb: CheckBox
    private val secViews = mutableMapOf<Int, TextView>()
    private var secs = 3
    private var quality = "high"
    private var res = "1080"
    private val qViews = mutableMapOf<String, TextView>()
    private val rViews = mutableMapOf<String, TextView>()
    private var timer: CountDownTimer? = null
    private var askedPermissions = false
    private val secOptions = listOf(3, 5, 10)

    private fun dp(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics).toInt()
    private fun round(color: Int, r: Float, stroke: Int = 0, sw: Float = 1f) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(r).toFloat(); if (stroke != 0) setStroke(dp(sw), stroke)
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), WindowManager.LayoutParams.WRAP_CONTENT)
        val cfg = SettingsStore.load(this).rec
        secs = cfg.secs; quality = cfg.quality; res = cfg.res
        val sv = android.widget.ScrollView(this).apply { isFillViewport = false; addView(buildSetup(cfg)) }
        setContentView(sv)
    }

    private fun label(text: Int, size: Float = 15f, color: Int = Color.WHITE) = TextView(this).apply {
        setText(text); setTextColor(color); setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
    }

    private fun buildSetup(cfg: RecCfg): View {
        val tint = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(0xFF3A8BFF.toInt(), 0xFF8D97B5.toInt())
        )
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20f), dp(18f), dp(20f), dp(16f))
            background = round(0xF2101830.toInt(), 26f, 0x4DFFFFFF, 1.2f)
        }

        // header: red record badge + title
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(android.widget.ImageView(this).apply {
            setImageResource(R.drawable.ic_recdot); setColorFilter(0xFFEF4444.toInt()); setPadding(dp(6f), dp(6f), dp(6f), dp(6f))
            background = round(0x22EF4444, 12f, 0x66EF4444)
        }, LinearLayout.LayoutParams(dp(40f), dp(40f)))
        head.addView(label(R.string.setup_title, 19f).apply { setTypeface(typeface, android.graphics.Typeface.BOLD) },
            LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(12f) })
        root.addView(head)

        // audio source
        audioGroup = RadioGroup(this).apply { setPadding(0, dp(10f), 0, 0) }
        val media29 = Build.VERSION.SDK_INT >= 29
        listOf(
            Triple(R.string.audio_media, "media", media29),
            Triple(R.string.audio_media_mic, "media_mic", media29),
            Triple(R.string.audio_mic, "mic", true),
            Triple(R.string.audio_none, "none", true)
        ).forEach { (text, tag, enabled) ->
            audioGroup.addView(RadioButton(this).apply {
                setText(text); this.tag = tag; isEnabled = enabled; id = View.generateViewId()
                setTextColor(if (enabled) Color.WHITE else 0x66FFFFFF); buttonTintList = tint
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                isChecked = tag == cfg.audio && enabled
            })
        }
        if (audioGroup.checkedRadioButtonId == -1) (audioGroup.getChildAt(3) as RadioButton).isChecked = true
        root.addView(audioGroup)
        root.addView(label(R.string.audio_note, 11f, 0xFF8D97B5.toInt()))

        // quality + resolution (next to the audio settings)
        root.addView(label(R.string.setup_quality, 14f).apply { setPadding(0, dp(12f), 0, dp(4f)) })
        root.addView(chipRow(listOf("low" to R.string.q_low, "medium" to R.string.q_medium, "high" to R.string.q_high, "ultra" to R.string.q_ultra),
            qViews) { quality = it; paintChips() })
        root.addView(label(R.string.setup_resolution, 14f).apply { setPadding(0, dp(10f), 0, dp(4f)) })
        root.addView(chipRow(listOf("480" to null, "720" to null, "1080" to null, "native" to R.string.res_native),
            rViews) { res = it; paintChips() })
        paintChips()

        // countdown
        countdownCb = CheckBox(this).apply {
            setText(R.string.countdown_enable); isChecked = cfg.countdown
            setTextColor(Color.WHITE); buttonTintList = tint; setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        }
        root.addView(countdownCb, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8f) })

        val segRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_LTR }
        secOptions.forEach { s ->
            val t = TextView(this).apply {
                text = "$s s"; gravity = Gravity.CENTER; setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setOnClickListener { secs = s; paintSecs() }
            }
            secViews[s] = t
            segRow.addView(t, LinearLayout.LayoutParams(0, dp(42f), 1f).apply { marginStart = dp(4f); marginEnd = dp(4f) })
        }
        paintSecs()
        root.addView(segRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6f) })

        // buttons
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_LTR }
        fun button(text: Int, bg: Int, stroke: Int, click: () -> Unit) = TextView(this).apply {
            setText(text); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f); setTypeface(typeface, android.graphics.Typeface.BOLD)
            background = round(bg, 16f, stroke); setOnClickListener { click() }
        }
        row.addView(button(R.string.cancel, 0x26FFFFFF, 0x55FFFFFF) { finish() },
            LinearLayout.LayoutParams(0, dp(48f), 1f).apply { marginEnd = dp(6f) })
        row.addView(button(R.string.record, 0xFFDC2626.toInt(), 0xFFEF4444.toInt()) { onRecord() },
            LinearLayout.LayoutParams(0, dp(48f), 1.4f).apply { marginStart = dp(6f) })
        root.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16f) })
        return root
    }

    /** Segmented row of small buttons. Options are (value, string-res or null = show the value + "p"). */
    private fun chipRow(opts: List<Pair<String, Int?>>, store: MutableMap<String, TextView>, onPick: (String) -> Unit): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_LTR }
        opts.forEach { (v, r) ->
            val t = TextView(this).apply {
                if (r != null) setText(r) else text = "${v}p"
                gravity = Gravity.CENTER; setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f); setTextColor(Color.WHITE)
                setOnClickListener { onPick(v) }
            }
            store[v] = t
            row.addView(t, LinearLayout.LayoutParams(0, dp(38f), 1f).apply { marginStart = dp(3f); marginEnd = dp(3f) })
        }
        return row
    }

    private fun paintChips() {
        fun paint(m: Map<String, TextView>, cur: String) = m.forEach { (k, t) ->
            val on = k == cur
            t.background = round(if (on) 0xFF2F7BFF.toInt() else 0x22FFFFFF, 12f, if (on) 0xFF6FA8FF.toInt() else 0x44FFFFFF)
        }
        paint(qViews, quality); paint(rViews, res)
    }

    private fun paintSecs() {
        secViews.forEach { (s, t) ->
            val on = s == secs
            t.setTextColor(Color.WHITE)
            t.background = round(if (on) 0xFF2F7BFF.toInt() else 0x22FFFFFF, 14f, if (on) 0xFF6FA8FF.toInt() else 0x44FFFFFF)
        }
    }

    private fun selectedAudio(): String =
        findViewById<RadioButton>(audioGroup.checkedRadioButtonId)?.tag as? String ?: "none"

    private fun has(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    private fun onRecord() {
        val a = selectedAudio()
        val s = SettingsStore.load(this)
        SettingsStore.save(this, s.copy(rec = s.rec.copy(audio = a, countdown = countdownCb.isChecked, secs = secs, quality = quality, res = res)))

        if (!askedPermissions) {
            val need = mutableListOf<String>()
            // every audio mode needs RECORD_AUDIO, even internal (media) audio
            if (a != "none" && !has(Manifest.permission.RECORD_AUDIO)) need += Manifest.permission.RECORD_AUDIO
            if (Build.VERSION.SDK_INT >= 33 && !has(Manifest.permission.POST_NOTIFICATIONS)) need += Manifest.permission.POST_NOTIFICATIONS
            if (need.isNotEmpty()) {
                askedPermissions = true            // ask once; continue even if denied
                requestPermissions(need.toTypedArray(), REQ_PERMS); return
            }
        }
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(mpm.createScreenCaptureIntent(), REQ_CAPTURE)
    }

    override fun onRequestPermissionsResult(code: Int, p: Array<out String>, r: IntArray) {
        if (code == REQ_PERMS) onRecord()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        if (req != REQ_CAPTURE) return
        if (res != RESULT_OK || data == null) { finish(); return }     // user declined -> nothing starts
        val n = if (countdownCb.isChecked) secs else 0
        if (n == 0) return begin(res, data)

        val num = TextView(this).apply {
            textSize = 84f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
        }
        val cancel = TextView(this).apply {
            setText(R.string.cancel); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            background = round(0x26FFFFFF, 16f, 0x55FFFFFF)
            setOnClickListener { timer?.cancel(); finish() }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(24f), dp(24f), dp(24f), dp(20f))
            background = round(0xF2101830.toInt(), 26f, 0x4DFFFFFF, 1.2f)
            addView(num); addView(cancel, LinearLayout.LayoutParams(dp(160f), dp(46f)).apply { topMargin = dp(12f) })
        })
        timer = object : CountDownTimer(n * 1000L, 1000L) {
            override fun onTick(ms: Long) { num.text = ((ms + 999) / 1000).toString() }
            override fun onFinish() { begin(res, data) }
        }.start()
    }

    private fun begin(res: Int, data: Intent) {
        val cfg: RecCfg = SettingsStore.load(this).rec
        var audio = cfg.audio
        if (audio != "none" && !has(Manifest.permission.RECORD_AUDIO)) audio = "none"
        val i = Intent(this, ScreenRecorderService::class.java)
            .setAction(ScreenRecorderService.ACTION_START)
            .putExtra(ScreenRecorderService.EXTRA_RESULT_CODE, res)
            .putExtra(ScreenRecorderService.EXTRA_DATA, data)
            .putExtra(ScreenRecorderService.EXTRA_AUDIO, audio)
            .putExtra(ScreenRecorderService.EXTRA_HEIGHT, cfg.height)
            .putExtra(ScreenRecorderService.EXTRA_FPS, cfg.fps)
            .putExtra(ScreenRecorderService.EXTRA_BITRATE, cfg.bitrate)
            .putExtra(ScreenRecorderService.EXTRA_DELAY, 700L)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
        window.decorView.visibility = View.INVISIBLE      // hide at once: nothing of this screen in the video
        finish()
        overridePendingTransition(0, 0)
    }

    override fun onDestroy() { timer?.cancel(); super.onDestroy() }
}
