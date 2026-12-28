package com.andydyer.medisc.gpstest

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var scroll: ScrollView
    private lateinit var idle: LinearLayout
    private lateinit var running: LinearLayout
    private lateinit var idleText: TextView
    private lateinit var status: TextView
    private lateinit var lastMark: TextView
    private lateinit var point: TextView
    private lateinit var area: Button
    private lateinit var awake: CheckBox

    private var number = 1
    private var trees = false

    private val refresh = object : Runnable {
        override fun run() {
            show()
            handler.postDelayed(this, 1_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val saved = getPreferences(MODE_PRIVATE)
        number = saved.getInt("number", 1)
        trees = saved.getBoolean("trees", false)

        idleText = text("")
        awake = CheckBox(this).apply {
            text = "Keep processor on"
            setTextColor(Color.WHITE)
            buttonTintList = ColorStateList.valueOf(Color.WHITE)
        }
        idle = column().apply {
            addView(idleText)
            Mode.entries.forEach { mode -> addView(button(mode.label) { start(mode) }) }
            addView(awake)
        }

        status = text("")
        lastMark = text("No marks")
        point = text("").apply { textSize = 18f }
        area = button("") { trees = !trees; save() }
        running = column().apply {
            addView(status)
            addView(area)
            addView(row(button("−") { number = maxOf(1, number - 1); save() }, point, button("+") { number++; save() }))
            addView(button("Mark TEE") { mark("tee") })
            addView(button("Mark BASKET") { mark("basket") })
            addView(button("Mark OTHER") { mark("other") })
            addView(lastMark)
            addView(button("Hold to STOP") {}.apply {
                background = shape(Color.rgb(140, 20, 20))
                setOnLongClickListener {
                    send(RecordService.ACTION_STOP)
                    true
                }
            })
        }

        val side = resources.displayMetrics.widthPixels / 8
        val end = resources.displayMetrics.widthPixels / 5
        scroll = ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(column().apply {
                setPadding(side, end, side, end)
                addView(idle)
                addView(running)
            })
            // The crown scrolls the view that has the focus.
            isFocusableInTouchMode = true
        }
        setContentView(scroll)
        scroll.requestFocus()

        requestPermissions(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.POST_NOTIFICATIONS,
            ),
            1,
        )
    }

    override fun onResume() {
        super.onResume()
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        super.onPause()
    }

    private fun permitted() =
        checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun show() {
        val state = RecordService.state
        idle.visibility = if (state == null) View.VISIBLE else View.GONE
        running.visibility = if (state == null) View.GONE else View.VISIBLE
        idleText.text = if (permitted()) "GPS test: ready" else "Permit the precise location"
        area.text = if (trees) "Area: TREES" else "Area: OPEN"
        point.text = "$number"
        if (state == null) return

        val now = SystemClock.elapsedRealtime()
        val seconds = (now - state.startElapsedMs) / 1_000
        val time = String.format(Locale.US, "%d:%02d:%02d", seconds / 3_600, seconds / 60 % 60, seconds % 60)
        val location = state.location
        val position = if (location == null) {
            "No position"
        } else {
            String.format(
                Locale.US, "±%.1f m, %d s old", location.accuracy, (now - location.elapsedRealtimeMillis) / 1_000,
            )
        }
        status.text = "${state.mode.label}  $time\n$position\n" +
            "Satellites ${state.sky.used}/${state.sky.inView}\nPhone: ${state.phone}\nPositions ${state.positions}"
    }

    private fun start(mode: Mode) {
        if (!permitted()) {
            requestPermissions(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 1,
            )
            return
        }
        lastMark.text = "No marks"
        startForegroundService(
            Intent(this, RecordService::class.java)
                .setAction(RecordService.ACTION_START)
                .putExtra(RecordService.EXTRA_MODE, mode.name)
                .putExtra(RecordService.EXTRA_AWAKE, awake.isChecked),
        )
        scroll.scrollTo(0, 0)
    }

    private fun mark(kind: String) {
        val state = RecordService.state ?: return
        val name = "$kind $number ${if (trees) "trees" else "open"}"
        send(RecordService.ACTION_MARK, name)
        getSystemService(Vibrator::class.java)
            .vibrate(VibrationEffect.createOneShot(150, VibrationEffect.DEFAULT_AMPLITUDE))
        val error = state.location?.let { String.format(Locale.US, "±%.1f m", it.accuracy) } ?: "no position"
        lastMark.text = "${state.marks + 1}: $name\n$error"
    }

    private fun send(action: String, note: String? = null) {
        startService(
            Intent(this, RecordService::class.java).setAction(action).putExtra(RecordService.EXTRA_NOTE, note),
        )
    }

    private fun save() {
        getPreferences(MODE_PRIVATE).edit().putInt("number", number).putBoolean("trees", trees).apply()
        show()
    }

    private fun column() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
    }

    private fun row(vararg views: View) = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        views.forEach { addView(it, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)) }
    }

    private fun text(value: String) = TextView(this).apply {
        text = value
        textSize = 14f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
    }

    private fun shape(color: Int) = RippleDrawable(
        ColorStateList.valueOf(Color.GRAY),
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = 40f
        },
        null,
    )

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        // The watch theme has light buttons. Set the two colors, so that the text is always clear.
        setTextColor(Color.WHITE)
        background = shape(Color.rgb(45, 60, 85))
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = 8 }
        setOnClickListener { action() }
    }
}
