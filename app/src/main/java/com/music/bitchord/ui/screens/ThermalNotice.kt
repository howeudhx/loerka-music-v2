package com.music.bitchord.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.Motion
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.perf.ThermalGuard
import com.music.bitchord.ui.perf.ThermalReading
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The words the heat and low-battery notices show.
 *
 * Kept as constants rather than resources on purpose: this is the exact copy
 * the user asked for, and it reads the same on every locale of the app until a
 * translation is written. `ThermalGuardPolicyTest` checks it is complete.
 */
object ThermalNoticeCopy {

    const val THERMAL_HEAD = "สภาพความร้อนของอุปกรณ์อยู่ในระดับที่ต้องจับตามอง"

    const val THERMAL_BODY =
        "เมื่อสภาวะแวดล้อมของอุปกรณ์เข้าสู่ช่วงที่ไม่เอื้อต่อการทำงานอย่างต่อเนื่อง " +
            "ระบบอาจปรับสมดุลการทำงานบางส่วนของแอพโดยอัตโนมัติ " +
            "เพื่อให้พลังงานที่ถูกใช้ไปกับอุณหภูมิโดยรวมกลับเข้าสู่ภาวะที่เหมาะสมยิ่งขึ้น " +
            "ซึ่งอาจส่งผลให้ประสบการณ์การใช้งานเปลี่ยนแปลงไปชั่วคราวตามความจำเป็น\n\n" +
            "หากไม่ต้องการให้เกิดการปรับเปลี่ยนดังกล่าว สามารถเลือก \"เพิกเฉย\" ได้ " +
            "และทุกอย่างจะคืนสู่สภาพปกติเมื่อสิ้นสุดการใช้งานแอพพลิเคชั่นนี้"

    const val BATTERY_HEAD = "พลังงานแบตเตอรี่ของอุปกรณ์เหลือน้อย"
    const val BATTERY_BODY =
        "เมื่อระดับแบตเตอรี่ลดลงเหลือราว 15% ระบบจะจำกัดอัตรารีเฟรชของหน้าจอไว้ที่ 60Hz " +
            "และลดงานกราฟิกบางส่วนลงชั่วคราว เพื่อให้พลังงานที่เหลืออยู่ใช้งานได้นานขึ้น\n\n" +
            "หากไม่ต้องการให้เกิดการปรับเปลี่ยนดังกล่าว สามารถเลือก \"เพิกเฉย\" ได้ " +
            "และทุกอย่างจะคืนสู่สภาพปกติเมื่อสิ้นสุดการใช้งานแอพพลิเคชั่นนี้"

    const val THERMAL_CRITICAL_HEAD = "ความร้อนสะสม"

    const val THERMAL_CRITICAL_BODY =
        "อุณหภูมิของอุปกรณ์ได้ก้าวข้ามขอบเขตที่ปลอดภัยไปแล้ว " +
            "เพื่อรักษาทั้งตัวเครื่องและการใช้งานของคุณ " +
            "ระบบจึงจำเป็นต้องปรับลดการทำงานของแอพลงอย่างเด็ดขาดในขณะนี้ " +
            "โดยไม่อาจเปิดให้เลือกเพิกเฉยได้\n\n" +
            "ขอให้พักการใช้งานสักครู่ เพื่อให้อุปกรณ์ได้คลายความร้อน " +
            "และทุกสิ่งจะกลับคืนสู่ความเป็นปกติเมื่อคุณจบการใช้งานแอพพลิเคชั่นนี้"

    const val ACCEPT = "เปิด"
    const val IGNORE = "เพิกเฉย"
    const val DISMISS_TODAY = "ไม่แจ้งเตือนอีกในวันนี้"

    /** Above the headline: what this sheet is, before the sentence is read. */
    const val THERMAL_EYEBROW = "แจ้งเตือนความร้อนของอุปกรณ์"
    const val BATTERY_EYEBROW = "แจ้งเตือนพลังงานของอุปกรณ์"

    /** The red action. [ACCEPT] stays for the notice that offers no choice. */
    const val ACCEPT_FULL = "ยอมรับและเปิดโหมดประหยัดความร้อน"

    const val TRADE_HEADING = "ผลกระทบ เรียงตามลำดับ"

    const val RATE_NOTE =
        "จอถูกล็อกที่ 85Hz เมื่อจอ 120Hz · 60Hz เมื่อจอ 60Hz หรือแบตเตอรี่ต่ำ พร้อม LOD แถบเบลอ"
    const val BATTERY_RATE_NOTE = "ล็อกอัตรารีเฟรชที่ 60Hz ตลอดเวลาที่โหมดเปิดอยู่"

    const val RESTORE_NOTE = "เพิกเฉยได้ทุกเมื่อ ระบบคืนสภาพปกติเมื่อจบการใช้งานแอพ"

    /** The status line before the first battery tick has arrived. */
    const val READING = "กำลังอ่านอุณหภูมิ…"
    const val MODE_ON = "โหมดประหยัดความร้อนเปิดอยู่"

    /** One row of the ranked list: what turns off, and what that does to the app. */
    data class Trade(val title: String, val effect: String)

    /**
     * The heat notice's rows, ranked by how much of the screen the user sees
     * change. Each row names an effect the mode really takes away, so the list
     * is a promise the app keeps.
     */
    val THERMAL_TRADES = listOf(
        Trade("หยุดภาพเคลื่อนไหว", "คลิปปกหยุดเล่น ภาพปกกลายเป็นภาพนิ่ง"),
        Trade("หน้าผู้เล่นสีเดียว", "พื้นหลังผู้เล่นนิ่งเป็นสีเดียว ไม่วาด effect ทุกเฟรม"),
        Trade("ปิดเบลอและ motion", "ฉากหลังไม่ถูกเบลอ และ motion blur หยุดลง"),
    )

    val BATTERY_TRADES = listOf(
        Trade("ล็อกอัตรารีเฟรช", "จอไม่สลับความถี่ ใช้พลังงานต่อวินาทีน้อยลง"),
        Trade("ลดงานกราฟิก", "เอฟเฟกต์หนักถูกข้ามไปก่อน"),
    )
}

/**
 * The tokens this sheet is drawn with.
 *
 * Held here rather than in the theme because the notice is the same sheet in
 * the app's light and dark schemes: it is an alert about the phone, not a page
 * of the library, so it does not borrow the library's colours.
 */
internal object ThermalGuardStyle {
    val Ink = Color(0xFF101216)
    val Paper = Color(0xFFF2F4F7)
    val Heading = Color(0xFFFFFFFF)
    val Accent = Color(0xFFFF5A4E)
    val Row = Color(0xFF171A20)
    const val RADIUS = 20
}

/**
 * The notice itself: the heat sentence first, then the trade the mode makes as
 * ranked rows with the effect of each stated plainly, then one red action.
 *
 * Shared by [ThermalGuardNotice] and the UI test page behind [UiLab], so what
 * the test page shows is the real notice, not a copy of it.
 */
@Composable
fun GuardNotice(
    thermal: Boolean,
    critical: Boolean = false,
    onAccept: () -> Unit,
    onIgnore: () -> Unit,
    onDismissToday: () -> Unit,
) {
    val reading by ThermalGuard.reading.collectAsStateWithLifecycle()
    val modeOn by ThermalGuard.performanceMode.collectAsStateWithLifecycle()
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()

    val head = when {
        critical -> ThermalNoticeCopy.THERMAL_CRITICAL_HEAD
        thermal -> ThermalNoticeCopy.THERMAL_HEAD
        else -> ThermalNoticeCopy.BATTERY_HEAD
    }
    val body = when {
        critical -> ThermalNoticeCopy.THERMAL_CRITICAL_BODY
        thermal -> ThermalNoticeCopy.THERMAL_BODY
        else -> ThermalNoticeCopy.BATTERY_BODY
    }
    val eyebrow = if (thermal) ThermalNoticeCopy.THERMAL_EYEBROW else ThermalNoticeCopy.BATTERY_EYEBROW
    val trades = if (thermal) ThermalNoticeCopy.THERMAL_TRADES else ThermalNoticeCopy.BATTERY_TRADES
    val rateNote = if (thermal) ThermalNoticeCopy.RATE_NOTE else ThermalNoticeCopy.BATTERY_RATE_NOTE
    val action = if (critical) ThermalNoticeCopy.ACCEPT else ThermalNoticeCopy.ACCEPT_FULL

    // The one thing that moves here. With animations switched off it is already
    // in place, so nothing travels on a phone that asked it not to.
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val appear by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else Motion.CONTENT,
        label = "thermalNoticeAppear",
    )
    val lift = with(LocalDensity.current) { 14.dp.toPx() }

    // The red action takes focus, so a keyboard or a remote lands on the way
    // through the notice and not on an edge of it.
    val primary = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(60)
        runCatching { primary.requestFocus() }
    }

    Dialog(
        // Past the threshold there is no "ignore" to fall back on, so there is
        // no back press or outside tap either: the one action is the way on.
        onDismissRequest = { if (!critical) onIgnore() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !critical,
            dismissOnClickOutside = !critical,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .graphicsLayer {
                        alpha = appear
                        translationY = (1f - appear) * lift
                    },
                shape = RoundedCornerShape(ThermalGuardStyle.RADIUS.dp),
                color = ThermalGuardStyle.Ink,
                contentColor = ThermalGuardStyle.Paper,
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ThermalGuardStyle.Accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (thermal) SfIcons.Warning else SfIcons.Performance,
                                contentDescription = null,
                                tint = ThermalGuardStyle.Accent,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(Modifier.width(11.dp))
                        Text(
                            text = eyebrow,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.8.sp,
                            color = ThermalGuardStyle.Accent,
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = head,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 22.sp,
                            lineHeight = 29.sp,
                        ),
                        fontWeight = FontWeight.Bold,
                        color = ThermalGuardStyle.Heading,
                    )

                    Spacer(Modifier.height(9.dp))

                    // The whole card scrolls, so every sentence stays reachable
                    // on a small phone in a big font size: the requirement is
                    // that all the copy shows, not that it fits by shrinking.
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                        ),
                        color = ThermalGuardStyle.Paper.copy(alpha = 0.74f),
                    )

                    Spacer(Modifier.height(16.dp))

                    StatusLine(reading = reading, modeOn = modeOn)

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = ThermalNoticeCopy.TRADE_HEADING,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                        color = ThermalGuardStyle.Paper.copy(alpha = 0.5f),
                    )

                    Spacer(Modifier.height(8.dp))

                    trades.forEachIndexed { index, trade ->
                        if (index > 0) Spacer(Modifier.height(8.dp))
                        TradeRow(rank = index + 1, trade = trade)
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = rateNote,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                        color = ThermalGuardStyle.Paper.copy(alpha = 0.55f),
                    )

                    Spacer(Modifier.height(18.dp))

                    Button(
                        onClick = onAccept,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .focusRequester(primary),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ThermalGuardStyle.Accent,
                            contentColor = ThermalGuardStyle.Ink,
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp),
                    ) {
                        Text(
                            text = action,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                    }

                    // Past the critical line the only way on is the button
                    // above: "เพิกเฉย" and "ไม่แจ้งเตือนอีกในวันนี้" are not
                    // offered, and the dialog cannot be dismissed either.
                    if (!critical) {
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = onIgnore,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = ThermalNoticeCopy.IGNORE,
                                    fontSize = 13.sp,
                                    color = ThermalGuardStyle.Paper.copy(alpha = 0.84f),
                                )
                            }
                            TextButton(
                                onClick = onDismissToday,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = ThermalNoticeCopy.DISMISS_TODAY,
                                    fontSize = 13.sp,
                                    color = ThermalGuardStyle.Paper.copy(alpha = 0.64f),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = ThermalNoticeCopy.RESTORE_NOTE,
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp,
                            color = ThermalGuardStyle.Paper.copy(alpha = 0.55f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * One reading of the phone as the notice states it: the mode once it is on, the
 * temperature once a battery tick has arrived, and what the line says before
 * the first tick.
 */
@Composable
private fun StatusLine(reading: ThermalReading, modeOn: Boolean) {
    val icon: ImageVector
    val text: String
    when {
        modeOn -> {
            icon = SfIcons.Check
            text = ThermalNoticeCopy.MODE_ON
        }
        reading.celsius > 0f -> {
            val celsius = String.format(Locale.US, "%.1f °C", reading.celsius)
            icon = SfIcons.FrameRate
            text = if (reading.batteryPercent in 0..100) {
                "$celsius · แบตเตอรี่ ${reading.batteryPercent}%"
            } else {
                celsius
            }
        }
        else -> {
            icon = SfIcons.Clock
            text = ThermalNoticeCopy.READING
        }
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(11.dp))
            .background(ThermalGuardStyle.Row)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (modeOn) ThermalGuardStyle.Accent else ThermalGuardStyle.Paper.copy(alpha = 0.6f),
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = if (modeOn) FontWeight.Medium else FontWeight.Normal,
            color = if (modeOn) ThermalGuardStyle.Paper else ThermalGuardStyle.Paper.copy(alpha = 0.72f),
        )
    }
}

/** One ranked trade-off: the number, what turns off, and what that does. */
@Composable
private fun TradeRow(rank: Int, trade: ThermalNoticeCopy.Trade) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ThermalGuardStyle.Row)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(ThermalGuardStyle.Accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = rank.toString(),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = ThermalGuardStyle.Accent,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = trade.title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = ThermalGuardStyle.Heading,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = trade.effect,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = ThermalGuardStyle.Paper.copy(alpha = 0.62f),
            )
        }
    }
}

/** Mounted once above the app: shows whatever notice [ThermalGuard] raises. */
@Composable
fun ThermalGuardNotice() {
    val notice by ThermalGuard.notice.collectAsStateWithLifecycle()
    if (notice == ThermalGuard.Notice.None) return
    val context = LocalContext.current
    GuardNotice(
        thermal = notice == ThermalGuard.Notice.Thermal ||
            notice == ThermalGuard.Notice.Critical,
        critical = notice == ThermalGuard.Notice.Critical,
        onAccept = { ThermalGuard.accept() },
        onIgnore = { ThermalGuard.ignore() },
        onDismissToday = { ThermalGuard.dismissForToday(context) },
    )
}

/**
 * A hidden way into the app's own notices.
 *
 * Typed on the certificate page, [CODE] opens [UiLabHost] — a page listing the
 * notices so each can be seen without waiting for a hot phone or a flat
 * battery, plus the environment page in `assets/ui/environment.html` that reads
 * the Update API. It is a string, not an ID: it never reaches [com.music.bitchord.data
 * .CertificateStore], so it cannot unlock, replace or clear the real
 * certificate.
 */
object UiLab {

    const val CODE = "Kawnew ui"

    private val _open = MutableStateFlow(false)
    val open = _open

    fun matches(input: String): Boolean = input.trim().equals(CODE, ignoreCase = true)

    fun show() {
        _open.value = true
    }

    fun close() {
        _open.value = false
    }
}

/** The test page [UiLab.CODE] opens: every notice, one tap away. */
@Composable
fun UiLabHost() {
    val open by UiLab.open.collectAsStateWithLifecycle()
    if (!open) return
    var shown by remember { mutableStateOf<ThermalGuard.Notice?>(null) }
    var environment by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Dialog(
        onDismissRequest = { if (environment) environment = false else UiLab.close() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = if (environment) Color.Black else MaterialTheme.colorScheme.background,
        ) {
            if (environment) {
                EnvironmentPreview(onClose = { environment = false })
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text("UI test", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Secret code previews. Nothing here changes the guard, the certificate or your settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FilledTonalButton(
                        onClick = { shown = ThermalGuard.Notice.Thermal },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(SfIcons.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("เครื่องร้อน · heat notice")
                    }
                    FilledTonalButton(
                        onClick = { shown = ThermalGuard.Notice.Battery },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(SfIcons.Performance, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("แบตเหลือ 15% · low battery notice")
                    }
                    FilledTonalButton(
                        onClick = { environment = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(SfIcons.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("ENVIRONMENT · UpdateAPI")
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { UiLab.close() }, modifier = Modifier.fillMaxWidth()) {
                        Text("ปิด · close")
                    }
                }
            }
        }
    }

    val preview = shown ?: return
    GuardNotice(
        thermal = preview == ThermalGuard.Notice.Thermal,
        onAccept = { shown = null },
        onIgnore = { shown = null },
        onDismissToday = { shown = null },
    )
}

/** The environment page itself: a real HTML file, rendered by the WebView. */
private const val ENVIRONMENT_ASSET = "file:///android_asset/ui/environment.html"

private const val UPDATE_API_URL =
    "https://raw.githubusercontent.com/howeudhx/Api/refs/heads/main/UpdateAPI.json"

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EnvironmentPreview(onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val web = remember {
        WebView(context).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.mediaPlaybackRequiresUserGesture = false
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    // The payload is read here because a file:// page cannot fetch
                    // a https host; the page takes it only if it defines the hook.
                    scope.launch {
                        val json = withContext(Dispatchers.IO) { fetchUpdateApiJson() } ?: return@launch
                        view.evaluateJavascript("window.__applyApi && window.__applyApi($json, true)", null)
                    }
                }
            }
            loadUrl(ENVIRONMENT_ASSET)
        }
    }
    DisposableEffect(web) {
        onDispose {
            web.stopLoading()
            web.loadUrl("about:blank")
            web.destroy()
        }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { web }, modifier = Modifier.fillMaxSize())
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .background(Color.Black.copy(alpha = 0.45f), CircleShape),
        ) {
            Icon(SfIcons.Close, contentDescription = "ปิด · close", tint = Color.White)
        }
    }
}

private fun fetchUpdateApiJson(): String? = try {
    val conn = (java.net.URL(UPDATE_API_URL).openConnection() as java.net.HttpURLConnection).apply {
        connectTimeout = 6_000
        readTimeout = 6_000
        requestMethod = "GET"
        setRequestProperty("Accept", "application/json")
        useCaches = false
    }
    try {
        if (conn.responseCode in 200..299) {
            conn.inputStream.bufferedReader().use { it.readText() }
        } else {
            null
        }
    } finally {
        conn.disconnect()
    }
} catch (t: Throwable) {
    null
}
