package com.music.bitchord.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState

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
 * "Beta Design" home screen: the Nebula Music App style — deep indigo gradient,
 * violet accents, glassy rounded cards, quick actions and horizontal shelves.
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF07060F), Color(0xFF1B1145), Color(0xFF0B0820), Color(0xFF07060F)),
                ),
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x66B388FF), Color(0x33FF4FD8), Color.Transparent),
                        radius = 900f,
                    ),
                ),
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = contentPadding.calculateTopPadding() + 18.dp,
                bottom = contentPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "beta-header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "NEBULA",
                            color = Color(0xFFB388FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Good evening",
                            color = Color(0xFFF3EEFF),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "What do you want to hear?",
                            color = Color(0xFFB9AEDB),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF231B45))
                            .clickable(onClick = onSettings),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = Color(0xFFD7C8FF),
                        )
                    }
                }
            }

            item(key = "beta-search") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xFF1A1436))
                        .clickable(onClick = onSearch)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color(0xFFB9AEDB),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Search songs, artists, albums",
                        color = Color(0xFF9C90C4),
                        style = MaterialTheme.typography.bodyMedium,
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF6D3BFF), Color(0xFFC13BFF), Color(0xFFFF4FD8)),
                            ),
                        )
                        .clickable(enabled = heroItem != null) {
                            heroItem?.let { onItemClick(it, shelves.firstOrNull()?.title.orEmpty()) }
                        }
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (currentSong != null) "NOW PLAYING" else "FEATURED FOR YOU",
                            color = Color(0xFFEDE4FF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = heroTitle,
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = heroSubtitle,
                            color = Color(0xFFEDE4FF),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(0x33FFFFFF)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Playing" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp),
                        )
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
                                    color = Color(0xFFF3EEFF),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(10.dp))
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
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF1A1436))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = Color(0xFFB388FF))
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = Color(0xFFE6DEFF),
            style = MaterialTheme.typography.labelMedium,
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
            .width(148.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF15102E))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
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
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.title,
            color = Color(0xFFF3EEFF),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = item.subtitle,
            color = Color(0xFFA99CD3),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
