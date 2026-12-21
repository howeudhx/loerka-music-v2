package com.music.bitchord.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.Motion
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.perf.DesktopMode
import kotlinx.coroutines.delay

/** The notice's copy, shown verbatim with its headings and emphasis. */
object DevicePerformanceNoticeCopy {
    const val EYEBROW = "Device Performance Notice"
    const val HEAD = "การปรับประสิทธิภาพสำหรับการใช้งานบนหน้าจอภายนอก"
    const val STATUS = "ตรวจพบสภาพแวดล้อมแบบ Desktop · ปิด Liquid Glass และเอฟเฟกต์หนักชั่วคราว"
    const val ACK = "เข้าใจแล้ว"
    const val RESTORE_NOTE =
        "เมื่อยกเลิกการเชื่อมต่อหน้าจอภายนอก ระบบจะคืนค่า Liquid Glass และเอฟเฟกต์กลับตามการตั้งค่าเดิมของคุณโดยอัตโนมัติ"

    val HIGHLIGHTS = listOf(
        "Samsung DeX",
        "Performance Conservation Mode",
        "Liquid Glass",
        "ไม่ใช่การทำให้ทุกเอฟเฟกต์ทำงานตลอดเวลา",
    )

    data class Section(val icon: ImageVector, val title: String, val body: String)

    val SECTIONS = listOf(
        Section(
            icon = SfIcons.Usb,
            title = "ตรวจพบการใช้งานบนหน้าจอภายนอก",
            body = "ตรวจพบว่าอุปกรณ์กำลังทำงานร่วมกับสภาพแวดล้อมแบบ Desktop เช่น Samsung DeX " +
                "ซึ่งอาจทำให้รูปแบบการใช้งานและภาระการประมวลผลแตกต่างจากการใช้งานบนหน้าจออุปกรณ์ตามปกติ " +
                "โดยเฉพาะในกรณีที่มีการแสดงผลภาพเคลื่อนไหว การประมวลผลกราฟิก " +
                "หรือการทำงานหลายส่วนพร้อมกันเป็นระยะเวลานาน",
        ),
        Section(
            icon = SfIcons.Performance,
            title = "Performance Conservation Mode",
            body = "เพื่อรักษาความต่อเนื่องในการใช้งาน ระบบจะเปิดใช้ Performance Conservation Mode " +
                "โดยอัตโนมัติเมื่อเข้าเงื่อนไขที่กำหนด เพื่อควบคุมภาระการประมวลผลของฟังก์ชันบางส่วน " +
                "ลดการทำงานที่ไม่จำเป็น และช่วยจำกัดการใช้ทรัพยากรที่อาจส่งผลต่ออุณหภูมิของอุปกรณ์",
        ),
        Section(
            icon = SfIcons.BlurOff,
            title = "การปรับลดเอฟเฟกต์และการเรนเดอร์ Liquid Glass",
            body = "ในระหว่างที่โหมดดังกล่าวทำงาน เอฟเฟกต์ภาพเคลื่อนไหว การเรนเดอร์ Liquid Glass " +
                "และองค์ประกอบบางอย่างของอินเทอร์เฟซอาจถูกปรับลดระดับลงตามความเหมาะสม " +
                "การเปลี่ยนแปลงนี้อาจทำให้รายละเอียดทางภาพแตกต่างจากการใช้งานในโหมดปกติ " +
                "แต่มีจุดประสงค์เพื่อรักษาสมดุลระหว่างความสวยงาม ภาระของระบบ และความต่อเนื่องในการตอบสนอง",
        ),
        Section(
            icon = SfIcons.Info,
            title = "ข้อควรทราบ",
            body = "โปรดทราบว่าการเชื่อมต่อกับหน้าจอภายนอกไม่ได้หมายความว่าอุปกรณ์จะเกิดความร้อนสูงเสมอไป " +
                "อย่างไรก็ตาม อุณหภูมิ สภาพแวดล้อม ระยะเวลาการใช้งาน และภาระจากแอปพลิเคชันอื่นอาจส่งผลต่อประสิทธิภาพโดยรวมได้ " +
                "ระบบจึงอาจเลือกจำกัดการทำงานบางส่วนตามสถานการณ์ " +
                "แทนที่จะคงเอฟเฟกต์ทั้งหมดไว้โดยไม่คำนึงถึงข้อจำกัดที่เกิดขึ้น",
        ),
        Section(
            icon = SfIcons.Cached,
            title = "การทำงานอัตโนมัติ",
            body = "การปรับประสิทธิภาพนี้เป็นการทำงานอัตโนมัติ ผู้ใช้ไม่จำเป็นต้องดำเนินการใด ๆ เพิ่มเติม " +
                "ทั้งนี้ โหมดดังกล่าวไม่ได้รับการประกันว่าจะป้องกันความร้อนสูงหรือปัญหาด้านประสิทธิภาพได้ในทุกกรณี " +
                "เนื่องจากความคุมอุณหภูมิและการจัดการพลังงานส่วนหนึ่งยังขึ้นอยู่กับระบบของอุปกรณ์",
        ),
        Section(
            icon = SfIcons.Check,
            title = "เป้าหมายของเรา",
            body = "เป้าหมายของเราไม่ใช่การทำให้ทุกเอฟเฟกต์ทำงานตลอดเวลา " +
                "แต่คือการรักษาประสบการณ์การใช้งานให้เหมาะสมกับข้อจำกัดของอุปกรณ์ในขณะนั้น\n\n" +
                "ระบบจะให้ความสำคัญกับความต่อเนื่องในการใช้งานเป็นหลัก " +
                "โดยปรับลดสิ่งที่ไม่จำเป็นเมื่อสถานการณ์เรียกร้อง " +
                "และคืนระดับการแสดงผลตามความเหมาะสมเมื่อเงื่อนไขเอื้ออำนวย",
        ),
    )
}

/**
 * The Samsung DeX / desktop performance notice.
 *
 * Drawn with the Thermal Guard tokens and material: dark surface, red reserved
 * for the warning accent and the one action, a heading and a bold icon row per
 * section so the listener can scan what changed and why.
 */
@Composable
fun DevicePerformanceNotice(onAcknowledge: () -> Unit) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val appear by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else Motion.CONTENT,
        label = "devicePerformanceNoticeAppear",
    )
    val lift = with(LocalDensity.current) { 14.dp.toPx() }

    val primary = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(60)
        runCatching { primary.requestFocus() }
    }

    Dialog(
        onDismissRequest = onAcknowledge,
        properties = DialogProperties(usePlatformDefaultWidth = false),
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
                                imageVector = SfIcons.Fullscreen,
                                contentDescription = null,
                                tint = ThermalGuardStyle.Accent,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(Modifier.width(11.dp))
                        Text(
                            text = DevicePerformanceNoticeCopy.EYEBROW,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.8.sp,
                            color = ThermalGuardStyle.Accent,
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = DevicePerformanceNoticeCopy.HEAD,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 22.sp,
                            lineHeight = 29.sp,
                        ),
                        fontWeight = FontWeight.Bold,
                        color = ThermalGuardStyle.Heading,
                    )

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(11.dp))
                            .background(ThermalGuardStyle.Row)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = SfIcons.Usb,
                            contentDescription = null,
                            tint = ThermalGuardStyle.Accent,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = DevicePerformanceNoticeCopy.STATUS,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = ThermalGuardStyle.Paper,
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    DevicePerformanceNoticeCopy.SECTIONS.forEachIndexed { index, section ->
                        if (index > 0) Spacer(Modifier.height(8.dp))
                        DeviceNoticeSectionRow(section)
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = DevicePerformanceNoticeCopy.RESTORE_NOTE,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                        color = ThermalGuardStyle.Paper.copy(alpha = 0.58f),
                    )

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = onAcknowledge,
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
                            text = DevicePerformanceNoticeCopy.ACK,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceNoticeSectionRow(section: DevicePerformanceNoticeCopy.Section) {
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
                .size(26.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(ThermalGuardStyle.Accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = section.icon,
                contentDescription = null,
                tint = ThermalGuardStyle.Accent,
                modifier = Modifier.size(15.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = section.title,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Bold,
                color = ThermalGuardStyle.Heading,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = emphasizedBody(section.body),
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = ThermalGuardStyle.Paper.copy(alpha = 0.72f),
            )
        }
    }
}

/** Keeps every word of the body and sets the key terms in bold white. */
private fun emphasizedBody(text: String): AnnotatedString = buildAnnotatedString {
    var index = 0
    while (index < text.length) {
        val next = DevicePerformanceNoticeCopy.HIGHLIGHTS
            .map { term -> term to text.indexOf(term, index) }
            .filter { it.second >= 0 }
            .minByOrNull { it.second }
        if (next == null) {
            append(text.substring(index))
            break
        }
        append(text.substring(index, next.second))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = ThermalGuardStyle.Heading)) {
            append(next.first)
        }
        index = next.second + next.first.length
    }
}

/** Mounted once above the app: shows the notice when a DeX session starts. */
@Composable
fun DevicePerformanceNoticeHost() {
    val show by DesktopMode.notice.collectAsStateWithLifecycle()
    if (!show) return
    DevicePerformanceNotice(onAcknowledge = { DesktopMode.acknowledge() })
}
