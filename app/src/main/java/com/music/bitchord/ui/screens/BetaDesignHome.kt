package com.music.bitchord.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState
import com.music.bitchord.data.settings.AppSettings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

const val BETA_DESIGN_TITLE = "Beta Design"
const val BETA_DESIGN_NOTICE_TITLE = "ข้อควรทราบเกี่ยวกับฟังก์ชันนี้"

val BETA_DESIGN_NOTICE_PARAGRAPHS = listOf(
    "ฟังก์ชันนี้เพิ่งผ่านการพัฒนาในระยะเริ่มต้น และยังไม่ได้รับการปรับแต่งประสิทธิภาพอย่างครบถ้วน การทำงานบางส่วนจึงอาจยังไม่เป็นไปตามที่คาดหวัง โดยเฉพาะในด้านการประมวลผล ซึ่งอาจเกิดความล่าช้า การตอบสนองที่ไม่ต่อเนื่อง หรือการหยุดชะงักชั่วคราวได้ ขึ้นอยู่กับสภาพแวดล้อมและข้อจำกัดของอุปกรณ์ที่ใช้งาน",
    "ในส่วนของ UX/UI รูปแบบการจัดวาง องค์ประกอบภาพ และพฤติกรรมของแอนิเมชันยังอาจมีการเปลี่ยนแปลงในภายหลัง เนื่องจากการออกแบบในเวอร์ชันนี้ยังอยู่ระหว่างการประเมินความเหมาะสม จึงไม่อาจรับประกันได้ว่ารูปแบบที่ปรากฏจะตรงกับความต้องการของผู้ใช้ทุกคน",
    "หากคุณพบว่าฟังก์ชันนี้ยังไม่เหมาะกับการใช้งานของคุณ ไม่ว่าจะเป็นด้านประสิทธิภาพ รูปภาพ หรือประสบการณ์โดยรวม คุณสามารถปิดใช้งานได้ทุกเมื่อโดยไม่จำเป็นต้องฝืนใช้งานต่อ การเปิดใช้งานเป็นทางเลือกของคุณ และการปิดใช้งานก็เป็นทางเลือกเช่นเดียวกัน",
    "หากไม่ตอบโจทย์ ก็ปิดไว้ก่อน",
)

internal tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrNull()
    else -> null
}

@Composable
fun BetaDesignNoticeDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF14102A),
        titleContentColor = Color(0xFFF3EEFF),
        textContentColor = Color(0xFFCFC4F2),
        title = {
            Text(
                text = BETA_DESIGN_NOTICE_TITLE,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                BETA_DESIGN_NOTICE_PARAGRAPHS.forEachIndexed { index, paragraph ->
                    if (index > 0) Spacer(Modifier.height(10.dp))
                    Text(text = paragraph, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("ยอมรับและเปิดใช้งาน", color = Color(0xFFB388FF), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ยกเลิก", color = Color(0xFFB9AEDB))
            }
        },
    )
}

/**
 * The ambient backdrop: three soft colour blobs orbiting slowly over a deep
 * indigo wash. Drawn as radial gradients on a Canvas instead of a blurred
 * layer, so the motion stays cheap; reduced motion holds it still.
 */
@Composable
private fun NebulaAmbientBackground(modifier: Modifier = Modifier) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val transition = rememberInfiniteTransition(label = "nebula-ambient")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 24_000, easing = LinearEasing)),
        label = "nebula-phase",
    )
    val t = if (reduceMotion) 0.3f else phase
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF07060F), Color(0xFF140C33), Color(0xFF0A0720), Color(0xFF07060F)),
            ),
        )
        val w = size.width
        val h = size.height
        val a = t * 2f * PI.toFloat()
        drawNebulaBlob(
            center = Offset(
                x = w * (0.22f + 0.14f * sin(a)),
                y = h * (0.16f + 0.05f * cos(a)),
            ),
            radius = w * 0.78f,
            color = Color(0xFF7C4DFF),
            alpha = 0.52f,
        )
        drawNebulaBlob(
            center = Offset(
                x = w * (0.82f + 0.12f * cos(a + 1.4f)),
                y = h * (0.30f + 0.07f * sin(a + 0.8f)),
            ),
            radius = w * 0.66f,
            color = Color(0xFFFF3FC8),
            alpha = 0.36f,
        )
        drawNebulaBlob(
            center = Offset(
                x = w * (0.50f + 0.18f * sin(a + 2.6f)),
                y = h * (0.58f + 0.08f * cos(a + 2.1f)),
            ),
            radius = w * 0.72f,
            color = Color(0xFF3B6DFF),
            alpha = 0.34f,
        )
        drawNebulaBlob(
            center = Offset(
                x = w * (0.14f + 0.10f * cos(a + 4.2f)),
                y = h * (0.88f + 0.05f * sin(a + 3.3f)),
            ),
            radius = w * 0.58f,
            color = Color(0xFF2DD4BF),
            alpha = 0.20f,
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNebulaBlob(
    center: Offset,
    radius: Float,
    color: Color,
    alpha: Float,
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = alpha),
                color.copy(alpha = alpha * 0.42f),
                Color.Transparent,
            ),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/**
 * "Beta Design" home screen: the Nebula Music App style — ambient drifting
 * colour, violet accents, glassy rounded cards, quick actions and shelves.
 */
@Composable
fun BetaDesignHome(
    state: UiState<List<HomeShelf>>,
    listState: LazyListState,
    contentPadding: PaddingValues,
    currentSong: Song?,
    isPlaying: Boolean,
    onItemClick: (ShelfItem, String) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    onSearch: () -> Unit,
    onLibrary: () -> Unit,
    onRadio: () -> Unit,
    onSettings: () -> Unit,
    onRetry: () -> Unit,
) {
    val shelves = (state as? UiState.Success)?.data.orEmpty()
    val heroItem = shelves.firstOrNull()?.items?.firstOrNull()
    val heroTitle = currentSong?.title ?: heroItem?.title ?: "Your Daily Mix"
    val heroSubtitle = currentSong?.artist ?: heroItem?.subtitle ?: "Made for you"

    Box(modifier = Modifier.fillMaxSize()) {
        NebulaAmbientBackground(Modifier.fillMaxSize())
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = contentPadding.calculateTopPadding() + 20.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(key = "beta-header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "NEBULA",
                            color = Color(0xFFC9B6FF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Good evening",
                            color = Color(0xFFF7F3FF),
                            fontSize = 30.sp,
                            lineHeight = 38.sp,
                            letterSpacing = (-0.6).sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "What do you want to hear?",
                            color = Color(0xFFB9AEDB),
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(0x4D231B45))
                            .border(1.dp, Color(0x40C9B6FF), CircleShape)
                            .clickable(onClick = onSettings),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = Color(0xFFE3D7FF),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            item(key = "beta-search") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color(0xB31A1436))
                        .border(1.dp, Color(0x33C9B6FF), RoundedCornerShape(26.dp))
                        .clickable(onClick = onSearch)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color(0xFFD7C8FF),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Search songs, artists, albums",
                        color = Color(0xFFA79BCF),
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            item(key = "beta-actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BetaActionTile("Search", Icons.Rounded.Search, onSearch, Modifier.weight(1f))
                    BetaActionTile("Radio", Icons.Rounded.Radio, onRadio, Modifier.weight(1f))
                    BetaActionTile("Library", Icons.Rounded.LibraryMusic, onLibrary, Modifier.weight(1f))
                }
            }

            item(key = "beta-hero") {
                val heroArt = currentSong?.thumbnailUrl ?: heroItem?.thumbnailUrl
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF5B2EFF), Color(0xFF9D2BFF), Color(0xFFE23FC8)),
                            ),
                        )
                        .clickable(enabled = heroItem != null) {
                            heroItem?.let { onItemClick(it, shelves.firstOrNull()?.title.orEmpty()) }
                        },
                ) {
                    if (heroArt != null) {
                        AsyncImage(
                            model = heroArt,
                            contentDescription = null,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xD91A0F3D), Color(0xB33A1560), Color(0x990F0A26)),
                                    ),
                                ),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0x4DFFFFFF), Color.Transparent),
                                    radius = 700f,
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF7BE0)),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (currentSong != null) "NOW PLAYING" else "FEATURED FOR YOU",
                                color = Color(0xFFF2EAFF),
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = heroTitle,
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    lineHeight = 34.sp,
                                    letterSpacing = (-0.3).sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = heroSubtitle,
                                    color = Color(0xFFEDE4FF),
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x40FFFFFF))
                                    .border(1.dp, Color(0x66FFFFFF), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Playing" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                    }
                }
            }

            when (state) {
                is UiState.Loading -> item(key = "beta-loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = Color(0xFFB388FF))
                    }
                }
                is UiState.Error -> item(key = "beta-error") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF1A1436))
                            .padding(18.dp),
                    ) {
                        Text(text = state.message, color = Color(0xFFF3EEFF))
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Try again",
                            color = Color(0xFFB388FF),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable(onClick = onRetry),
                        )
                    }
                }
                is UiState.Success -> shelves.forEachIndexed { shelfIndex, shelf ->
                    if (shelf.items.isNotEmpty()) {
                        item(key = "beta-shelf-$shelfIndex") {
                            Column {
                                Text(
                                    text = shelf.title,
                                    color = Color(0xFFF7F3FF),
                                    fontSize = 20.sp,
                                    lineHeight = 28.sp,
                                    letterSpacing = (-0.2).sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(12.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(shelf.items, key = { it.videoId ?: it.browseId ?: it.title }) { item ->
                                        BetaShelfCard(
                                            item = item,
                                            onClick = { onItemClick(item, shelf.title) },
                                            onLongClick = onItemLongPress?.let { { it(item) } },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BetaActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0x991A1436))
            .border(1.dp, Color(0x26C9B6FF), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(Color(0xFF6D3BFF), Color(0xFFC13BFF))),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            color = Color(0xFFEDE6FF),
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BetaShelfCard(
    item: ShelfItem,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xA615102E))
            .border(1.dp, Color(0x26C9B6FF), RoundedCornerShape(24.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF3B2A7A), Color(0xFF7A2FA0), Color(0xFF2A1B5E)),
                    ),
                ),
        ) {
            if (item.thumbnailUrl != null) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = item.title,
            color = Color(0xFFF7F3FF),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Text(
            text = item.subtitle,
            color = Color(0xFFB0A3D9),
            fontSize = 12.sp,
            lineHeight = 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.dp),
        )
        Spacer(Modifier.height(6.dp))
    }
}
