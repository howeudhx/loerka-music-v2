package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.music.bitchord.ui.icons.SfIcons

// Material 3 light tokens for the white Optimize card and its notice dialog.
private val M3Surface = Color(0xFFFFFFFF)
private val M3OnSurface = Color(0xFF1B1C1E)
private val M3OnSurfaceVariant = Color(0xFF44474F)
private val M3OutlineVariant = Color(0xFFC4C6D0)
private val M3Primary = Color(0xFF415F91)
private val M3OnPrimary = Color(0xFFFFFFFF)
private val M3PrimaryContainer = Color(0xFFD6E3FF)
private val M3OnPrimaryContainer = Color(0xFF001B3E)
private val M3TertiaryContainer = Color(0xFFFFDBC2)
private val M3OnTertiaryContainer = Color(0xFF321D00)
private val M3ErrorContainer = Color(0xFFFFDAD6)
private val M3OnErrorContainer = Color(0xFF93000A)
private val M3Highlight = Color(0xFFFFE8A3)
private val M3SwitchOffTrack = Color(0xFFE1E2EC)
private val M3SwitchOffThumb = Color(0xFF74777F)

private val CardShape = RoundedCornerShape(24.dp)
private val IconTileShape = RoundedCornerShape(14.dp)
private val DialogShape = RoundedCornerShape(28.dp)

/**
 * The beta Liquid Glass Extension Optimize switch, styled as a Material 3
 * white card. [onCheckedChange] receives the requested state; the caller opens
 * the notice before turning it on.
 */
@Composable
internal fun GlassOptimizeCard(
    title: String,
    betaLabel: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Surface(
            color = M3Surface,
            contentColor = M3OnSurface,
            shape = CardShape,
            shadowElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, M3OutlineVariant.copy(alpha = 0.55f), CardShape)
                .clip(CardShape)
                .clickable(role = Role.Switch) { onCheckedChange(!checked) },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 76.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(M3PrimaryContainer, IconTileShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = SfIcons.AutoAwesome,
                        contentDescription = null,
                        tint = M3OnPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = title,
                            color = M3OnSurface,
                            fontSize = 16.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Box(
                            modifier = Modifier
                                .background(M3TertiaryContainer, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = betaLabel,
                                color = M3OnTertiaryContainer,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp,
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        color = M3OnSurfaceVariant,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = checked,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = M3OnPrimary,
                        checkedTrackColor = M3Primary,
                        checkedBorderColor = Color.Transparent,
                        uncheckedThumbColor = M3SwitchOffThumb,
                        uncheckedTrackColor = M3SwitchOffTrack,
                        uncheckedBorderColor = M3SwitchOffThumb,
                    ),
                )
            }
        }
    }
}

/** White Material 3 dialog that shows the full Optimize notice before enabling. */
@Composable
internal fun GlassOptimizeNoticeDialog(
    notice: OptimizeNotice,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val annotated = remember(notice) { notice.toAnnotatedParagraphs() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = M3Surface,
            contentColor = M3OnSurface,
            shape = DialogShape,
            shadowElevation = 6.dp,
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 480.dp)
                .fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(M3ErrorContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = SfIcons.Warning,
                            contentDescription = null,
                            tint = M3OnErrorContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = notice.title,
                        color = M3OnSurface,
                        fontSize = 16.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    annotated.forEach { paragraph ->
                        Text(
                            text = paragraph,
                            color = M3OnSurfaceVariant,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 44.dp),
                    ) {
                        Text(
                            text = cancelLabel,
                            color = M3Primary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = M3Primary,
                            contentColor = M3OnPrimary,
                        ),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .semantics { contentDescription = confirmLabel },
                    ) {
                        Text(
                            text = confirmLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun OptimizeNotice.toAnnotatedParagraphs(): List<AnnotatedString> =
    paragraphs.map { paragraph ->
        buildAnnotatedString {
            paragraph.segments.forEach { segment ->
                if (segment.emphasized) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = M3OnSurface))
                }
                if (segment.highlighted) {
                    pushStyle(SpanStyle(background = M3Highlight))
                }
                append(segment.text)
                if (segment.highlighted) pop()
                if (segment.emphasized) pop()
            }
        }
    }
