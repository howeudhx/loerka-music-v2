package com.music.bitchord.ui.christmas

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.net.HttpURLConnection
import java.net.URL

/**
 * The remote switch for the Christmas Beta. The endpoint is a plain-text
 * document holding only `true` or `false`: true means the Beta may be used,
 * false hides its button and turns every effect off.
 */
const val CHRISTMAS_GATE_URL =
    "https://raw.githubusercontent.com/howeudhx/Api/refs/heads/main/Christmas.json"

/** `true` / `false` from the endpoint; anything else is not a decision (null). */
fun parseChristmasGate(body: String?): Boolean? = when (body?.trim()?.lowercase()) {
    "true" -> true
    "false" -> false
    else -> null
}

/** Whether the Christmas surface should draw at all. */
fun christmasAvailable(themeOn: Boolean, betaDesignOn: Boolean, gateOpen: Boolean): Boolean =
    themeOn && betaDesignOn && gateOpen

/** Blocking GET on the calling thread; call from IO, never from the main thread. */
fun fetchChristmasGate(): Boolean? = try {
    val conn = (URL(CHRISTMAS_GATE_URL).openConnection() as HttpURLConnection).apply {
        connectTimeout = 5_000
        readTimeout = 5_000
        requestMethod = "GET"
        setRequestProperty("Accept", "text/plain")
        useCaches = false
    }
    try {
        if (conn.responseCode in 200..299) {
            parseChristmasGate(conn.inputStream.bufferedReader().use { it.readText() })
        } else {
            null
        }
    } finally {
        conn.disconnect()
    }
} catch (t: Throwable) {
    null
}

/**
 * Remote gate state shared by the Beta settings, the Beta Design home and the
 * glass bar. It fails closed: until the endpoint has answered `true` the
 * Christmas Beta is unavailable. A failed request leaves the last known state
 * alone and is retried after [refresh]'s throttle.
 */
object ChristmasGate {
    private val _available = MutableStateFlow(false)
    val available: StateFlow<Boolean> = _available

    @Volatile private var lastAttemptMillis = 0L
    @Volatile private var inFlight = false

    /** Applies a fetched decision; null keeps the current state. */
    fun apply(decision: Boolean?) {
        if (decision == null) return
        _available.value = decision
        if (!decision) ChristmasQualityRuntime.shared.reset()
    }

    /** Fetches off the main thread, at most once per [minIntervalMillis]. */
    fun refresh(minIntervalMillis: Long = 60_000L) {
        val now = System.currentTimeMillis()
        if (inFlight) return
        if (lastAttemptMillis != 0L && now - lastAttemptMillis < minIntervalMillis) return
        inFlight = true
        lastAttemptMillis = now
        Thread({
            try {
                apply(fetchChristmasGate())
            } finally {
                inFlight = false
            }
        }, "christmas-gate").apply { isDaemon = true }.start()
    }

    internal fun resetForTest() {
        _available.value = false
        lastAttemptMillis = 0L
        inFlight = false
    }
}
