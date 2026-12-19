package com.music.bitchord.ui.perf

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One reading of everything the guard decides on. */
data class ThermalReading(
    val celsius: Float = ThermalPolicy.UNKNOWN_CELSIUS,
    val thermalStatus: Int = PowerManager.THERMAL_STATUS_NONE,
    val batteryPercent: Int = -1,
)

/**
 * The app's heat and battery watchdog.
 *
 * It watches the phone, not the app's own work: the battery broadcast's
 * temperature and the platform's thermal status are what the notice is raised
 * on, so a phone that is hot because of something else still gets the notice.
 *
 * [performanceMode] is deliberately kept in memory only. The mode is a
 * temporary answer to a temporary condition, so a process that is killed — or
 * an app the user leaves for another — comes back at full detail, which is the
 * "normal state" the user was promised without anything having to be written
 * down and cleaned up later.
 *
 * @see ThermalPolicy for the thresholds and the rate the panel is held at.
 */
object ThermalGuard {

    enum class Notice { None, Thermal, Battery, Critical }

    private const val PREFS = "thermal_guard"
    private const val KEY_DISMISSED_DAY = "dismissed_day"

    private val _reading = MutableStateFlow(ThermalReading())
    val reading: StateFlow<ThermalReading> = _reading.asStateFlow()

    private val _performanceMode = MutableStateFlow(false)
    val performanceMode: StateFlow<Boolean> = _performanceMode.asStateFlow()

    private val _notice = MutableStateFlow(Notice.None)
    val notice: StateFlow<Notice> = _notice.asStateFlow()

    private var receiver: BroadcastReceiver? = null
    private var thermalListener: PowerManager.OnThermalStatusChangedListener? = null
    private var dismissedDay: String = ""
    /** The user said เพิกเฉย for this episode; the next cool-down clears it. */
    private var declined = false
    /** The notice has been shown for this episode, so it is not raised again. */
    private var notified = false
    /** The critical notice has been shown once for this episode of heat. */
    private var criticalShown = false

    /** Registers the watchers once; safe to call from every activity start. */
    fun start(context: Context) {
        if (receiver != null) return
        val app = context.applicationContext
        dismissedDay = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_DISMISSED_DAY, "")
            .orEmpty()

        val power = app.getSystemService(PowerManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && power != null) {
            val listener = PowerManager.OnThermalStatusChangedListener { status ->
                _reading.value = _reading.value.copy(thermalStatus = status)
                evaluate()
            }
            power.addThermalStatusListener(listener)
            thermalListener = listener
            _reading.value = _reading.value.copy(thermalStatus = power.currentThermalStatus)
        }

        val battery = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val scale = intent.getIntExtra("scale", 100).coerceAtLeast(1)
                val level = intent.getIntExtra("level", -1)
                val tenths = intent.getIntExtra("temperature", Int.MIN_VALUE)
                _reading.value = _reading.value.copy(
                    celsius = if (tenths == Int.MIN_VALUE) ThermalPolicy.UNKNOWN_CELSIUS else tenths / 10f,
                    batteryPercent = if (level < 0) -1 else (level * 100) / scale,
                )
                evaluate()
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        // A sticky broadcast answers with the current state at once, so there is
        // no window after start with no temperature at all.
        app.registerReceiver(battery, filter)?.let { battery.onReceive(app, it) }
        receiver = battery
    }

    /** The user said yes: hold the panel, and run the app at the saving mode's level. */
    fun accept() {
        declined = false
        _performanceMode.value = true
        _notice.value = Notice.None
    }

    /**
     * The user looked and said no for now: the mode lets go and stays off until
     * the phone has been back inside its limits, so the next battery tick does
     * not put it straight back on. Nothing is stored.
     */
    fun ignore() {
        // Past the critical line there is nothing to decline: the notice does
        // not offer the button, and a tap that arrives anyway must not undo the
        // mode either.
        if (ThermalPolicy.isCritical(_reading.value.celsius)) {
            _performanceMode.value = true
            return
        }
        declined = true
        _performanceMode.value = false
        _notice.value = Notice.None
    }

    /** The user said no for the rest of today: stored as a date, not a boolean. */
    fun dismissForToday(context: Context) {
        if (ThermalPolicy.isCritical(_reading.value.celsius)) {
            _performanceMode.value = true
            return
        }
        dismissedDay = LocalDate.now().toString()
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DISMISSED_DAY, dismissedDay)
            .apply()
        declined = true
        _performanceMode.value = false
        _notice.value = Notice.None
    }

    /**
     * The whole rule, in one place: a hot or low-battery reading raises the
     * notice and waits for the reader's accept to turn the mode on, the
     * critical line holds it on its own, and the cool-down releases it.
     *
     * It runs on every battery tick and on every thermal status change, so the
     * answer is always the current reading rather than what was true when the
     * app started.
     */
    private fun evaluate() {
        val reading = _reading.value
        if (ThermalPolicy.mayRestore(reading.celsius, reading.thermalStatus, reading.batteryPercent)) {
            // Back inside the phone's own limits: full detail again, and the
            // right to engage and to ask once more.
            _performanceMode.value = false
            declined = false
            notified = false
            criticalShown = false
            _notice.value = Notice.None
            return
        }
        if (ThermalPolicy.isCritical(reading.celsius)) {
            // Past the line where a choice is honest. Whatever was said at the
            // first notice, the mode holds from here until the phone is back
            // inside its limits, and the notice says so once instead of
            // reopening on every tick.
            declined = false
            _performanceMode.value = true
            if (!criticalShown) {
                criticalShown = true
                _notice.value = Notice.Critical
            }
            return
        }
        if (!ThermalPolicy.asksBeforeSaving(
                reading.celsius,
                reading.thermalStatus,
                reading.batteryPercent,
            )
        ) {
            return
        }
        val dismissedToday = dismissedDay.isNotEmpty() && dismissedDay == LocalDate.now().toString()
        // The notice asks before anything changes: neither a warm battery nor
        // the platform's status takes the panel rate down on its own. Only the
        // reader's accept turns the mode on; silence and เพิกเฉย leave the app
        // at its normal rate for this episode, and ไม่แจ้งเตือนอีกในวันนี้ for
        // the rest of the day.
        if (notified || declined || dismissedToday) return
        notified = true
        _notice.value = if (ThermalPolicy.isHot(reading.celsius, reading.thermalStatus)) {
            Notice.Thermal
        } else {
            Notice.Battery
        }
    }
}
