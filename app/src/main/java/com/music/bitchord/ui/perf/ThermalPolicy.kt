package com.music.bitchord.ui.perf

/**
 * When the app steps aside for a hot phone or a low battery, and where it puts
 * the panel while it does.
 *
 * Two lines, not one. From [HOT_CELSIUS] the notice appears and explains the
 * trade, and the reader keeps both ways out of it. From [CRITICAL_CELSIUS] the
 * trade is no longer theirs to make: the mode is applied and the notice shows
 * only the way through it, because a phone held at that temperature stutters
 * whatever the app does next.
 *
 * Pure functions and constants, so the numbers can be checked without a
 * device: see `ThermalGuardPolicyTest`.
 */
object ThermalPolicy {

    /** Battery temperature at which the notice appears, in °C. */
    const val HOT_CELSIUS = 42f

    /**
     * Battery temperature at which the notice stops offering a choice, in °C.
     *
     * Above this the phone is not merely warm: it is past what the platform
     * itself calls severe on most devices, so the mode holds and the reader can
     * only acknowledge it.
     */
    const val CRITICAL_CELSIUS = 45f

    /** The temperature at which the mode lets go again. */
    const val COOL_CELSIUS = 40f

    /** `PowerManager.THERMAL_STATUS_SEVERE`, written as a number to stay pure. */
    const val HOT_THERMAL_STATUS = 3

    /** `PowerManager.THERMAL_STATUS_LIGHT`, the status the mode lets go below. */
    const val COOL_THERMAL_STATUS = 2

    /** What a 120Hz-and-up panel is locked to while the heat mode is on. */
    const val HIGH_REFRESH_LOCK_HZ = 85

    /** What everything else is locked to. */
    const val BASE_REFRESH_LOCK_HZ = 60

    /** The battery percentage that raises the low-battery notice. */
    const val LOW_BATTERY_PERCENT = 15

    /** A reading the platform has not given yet. */
    const val UNKNOWN_CELSIUS = -1f

    fun isHot(celsius: Float, thermalStatus: Int): Boolean =
        celsius >= HOT_CELSIUS || thermalStatus >= HOT_THERMAL_STATUS

    /**
     * Whether the phone is hot enough that the mode is applied without a
     * choice: at [CRITICAL_CELSIUS] the notice explains, it does not ask.
     */
    fun isCritical(celsius: Float): Boolean = celsius >= CRITICAL_CELSIUS

    fun hasCooled(celsius: Float, thermalStatus: Int): Boolean =
        celsius <= COOL_CELSIUS && thermalStatus < COOL_THERMAL_STATUS

    fun isLowBattery(percent: Int): Boolean =
        percent in 0..LOW_BATTERY_PERCENT

    /**
     * The rate the panel is held at while the mode is on.
     *
     * A 120Hz-or-faster panel keeps most of its smoothness at
     * [HIGH_REFRESH_LOCK_HZ]; anything else is held at
     * [BASE_REFRESH_LOCK_HZ], which is what a 60Hz panel can do anyway.
     */
    fun lockedRate(panelMax: Int, lowBattery: Boolean): Int = when {
        lowBattery -> BASE_REFRESH_LOCK_HZ
        panelMax >= 120 -> HIGH_REFRESH_LOCK_HZ
        panelMax > 0 -> minOf(panelMax, BASE_REFRESH_LOCK_HZ)
        else -> BASE_REFRESH_LOCK_HZ
    }

    /** Whether the mode has done its job and may switch itself off. */
    fun mayRestore(celsius: Float, thermalStatus: Int, batteryPercent: Int): Boolean =
        hasCooled(celsius, thermalStatus) && !isLowBattery(batteryPercent)

    /**
     * Whether the mode turns on without the user's consent.
     *
     * A battery at [HOT_CELSIUS], a platform SEVERE status or a battery at
     * [LOW_BATTERY_PERCENT] only raises the notice: those readings come from
     * sensors that run warm in normal use and charging, and taking the panel
     * rate down on them made the app drop to 60/80Hz on a phone that was not
     * hot with plenty of battery. The user's accept is the only way in below
     * [CRITICAL_CELSIUS]; past it the mode holds on its own because the notice
     * offers no way to decline.
     */
    fun engagesAutomatically(celsius: Float, thermalStatus: Int, batteryPercent: Int): Boolean =
        isCritical(celsius)

    /**
     * Whether this reading raises the notice and waits for the reader's accept:
     * warm enough or low enough to offer the mode, but not past the critical
     * line where there is nothing left to decline.
     */
    fun asksBeforeSaving(celsius: Float, thermalStatus: Int, batteryPercent: Int): Boolean =
        !isCritical(celsius) && (isHot(celsius, thermalStatus) || isLowBattery(batteryPercent))
}
