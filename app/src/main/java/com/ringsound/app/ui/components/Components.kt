package com.ringsound.app.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ringsound.app.data.Song
import com.ringsound.app.data.SourceKind
import com.ringsound.app.data.formatDuration
import com.ringsound.app.ui.theme.Faint
import com.ringsound.app.ui.theme.Gold
import com.ringsound.app.ui.theme.GoldDeep
import com.ringsound.app.ui.theme.Ink
import com.ringsound.app.ui.theme.Line
import com.ringsound.app.ui.theme.LineStrong
import com.ringsound.app.ui.theme.LocalDot
import com.ringsound.app.ui.theme.LxDot
import com.ringsound.app.ui.theme.Muted
import com.ringsound.app.ui.theme.NasDot
import com.ringsound.app.ui.theme.Paper
import com.ringsound.app.ui.theme.PaperRaised
import com.ringsound.app.ui.theme.Sans
import com.ringsound.app.ui.theme.Serif
import com.ringsound.app.ui.theme.coverColors

@Composable
fun CoverArt(song: Song?, size: Dp, radius: Dp, modifier: Modifier = Modifier) {
    val seed = song?.id ?: "empty"
    val colors = coverColors(seed)
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.Center,
    ) {
        if (!song?.coverUri.isNullOrBlank()) {
            AsyncImage(
                model = song?.coverUri,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Box(
            Modifier
                .size(size * 0.66f)
                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
        )
        Box(
            Modifier
                .size(size * 0.16f)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.45f)),
        )
    }
}

@Composable
fun SourceTag(name: String, kind: SourceKind) {
    val dot = when (kind) {
        SourceKind.LOCAL -> LocalDot
        SourceKind.LX -> LxDot
        else -> NasDot
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(dot))
        Text(name, color = Muted, fontSize = 10.5.sp, fontFamily = Sans, maxLines = 1)
    }
}

@Composable
fun SongRow(
    song: Song,
    playing: Boolean,
    showSource: Boolean,
    onClick: () -> Unit,
    onMore: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clickable(onClick = onClick)
            .padding(start = 20.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverArt(song, 40.dp, 8.dp)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (playing) {
                    Text("♪ ", color = GoldDeep, fontSize = 12.sp)
                }
                Text(
                    song.title,
                    color = if (playing) GoldDeep else Ink,
                    fontSize = 13.5.sp,
                    fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Medium,
                    fontFamily = Sans,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (song.hiRes) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "HI-RES",
                        color = GoldDeep,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .border(1.dp, Color(0xFFD9C7A8), RoundedCornerShape(3.dp))
                            .padding(horizontal = 3.dp),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    song.subtitle,
                    color = Muted,
                    fontSize = 11.sp,
                    fontFamily = Sans,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (showSource) SourceTag(song.sourceName, song.sourceKind)
            }
        }
        Text(formatDuration(song.durationMs), color = Faint, fontSize = 11.sp, fontFamily = Sans)
        if (onMore != null) {
            Box(Modifier.size(30.dp).clickable(onClick = onMore), contentAlignment = Alignment.Center) {
                Icon(RsIcons.More, contentDescription = "更多", tint = Faint, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun MiniPlayer(
    song: Song,
    playing: Boolean,
    progress: Float,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
) {
    Box(
        Modifier
            .padding(horizontal = 14.dp)
            .fillMaxWidth()
            .height(52.dp)
            .shadow(8.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x12282018), spotColor = Color(0x14282018))
            .clip(RoundedCornerShape(14.dp))
            .background(PaperRaised)
            .border(1.dp, LineStrong, RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen),
    ) {
        Row(
            Modifier.padding(start = 6.dp, end = 8.dp).fillMaxWidth().height(52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverArt(song, 40.dp, 9.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(song.title, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = Sans)
                Text("${song.artist} · ${song.sourceName}", color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = Sans)
            }
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(Ink).clickable(onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (playing) RsIcons.Pause else RsIcons.Play, null, tint = Paper, modifier = Modifier.size(16.dp))
            }
            Box(Modifier.size(34.dp).clickable(onClick = onNext), contentAlignment = Alignment.Center) {
                Icon(RsIcons.Next, null, tint = Ink, modifier = Modifier.size(18.dp))
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp).background(Color(0xFFEFEBE4))) {
            Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(2.dp).background(Gold))
        }
    }
}

@Composable
fun BottomNav(current: String, onSelect: (String) -> Unit) {
    val items = listOf(
        "home" to "首页",
        "search" to "搜索",
        "library" to "曲库",
        "sources" to "音乐源",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .background(Paper)
            .border(width = 0.dp, color = Color.Transparent)
            .padding(top = 9.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE9E5DE)).align(Alignment.Top))
        items.forEach { (key, label) ->
            val on = current == key
            Column(
                Modifier.weight(1f).clickable { onSelect(key) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val icon = when (key) {
                    "home" -> if (on) RsIcons.HomeFill else RsIcons.Home
                    "search" -> RsIcons.Search
                    "library" -> RsIcons.Library
                    else -> RsIcons.Source
                }
                Icon(icon, label, tint = if (on) Ink else Muted, modifier = Modifier.size(20.dp))
                Spacer(Modifier.height(4.dp))
                Text(label, color = if (on) Ink else Muted, fontSize = 10.5.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, fontFamily = Sans)
                Spacer(Modifier.height(2.dp))
                Box(Modifier.size(3.dp).clip(CircleShape).background(if (on) Gold else Color.Transparent))
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(title, color = Ink, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = Sans)
        if (action != null) {
            Text(action, color = Gold, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.clickable { onAction?.invoke() }, fontFamily = Sans)
        }
    }
}

@Composable
fun SourceChip(name: String, kind: SourceKind, onClick: () -> Unit) {
    val dot = when (kind) {
        SourceKind.LOCAL -> LocalDot
        SourceKind.LX -> LxDot
        else -> NasDot
    }
    Row(
        Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .border(1.dp, Color(0xFFDDD7CE), RoundedCornerShape(15.dp))
            .background(PaperRaised)
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(6.dp))
        Text(name, color = Color(0xFF3A3632), fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = Sans, maxLines = 1)
        Icon(RsIcons.Chevron, null, tint = Muted, modifier = Modifier.size(14.dp))
    }
}

@Composable
fun EmptyHint(text: String) {
    Text(
        text,
        color = Muted,
        fontSize = 13.sp,
        fontFamily = Sans,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
    )
}

fun listBottomSpace(hasMini: Boolean) = if (hasMini) 156.dp else 92.dp
