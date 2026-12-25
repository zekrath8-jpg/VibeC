package com.vibecomics.app.ui.reader

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.t
import com.vibecomics.app.data.ComicSource
import com.vibecomics.app.data.PageCache
import com.vibecomics.app.ui.components.SelectChip
import com.vibecomics.app.ui.components.shimmer
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentDeep
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.Line
import com.vibecomics.app.ui.theme.Muted
import com.vibecomics.app.ui.theme.Surface2
import com.vibecomics.app.ui.theme.Surface3

@Composable
fun SheetHeader(title: String, onClose: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(t(Str.appName), style = MaterialTheme.typography.labelSmall, color = AccentSoft.copy(alpha = 0.9f), maxLines = 1)
            Text(title, style = MaterialTheme.typography.titleLarge, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.04f))))
                    .border(1.dp, com.vibecomics.app.ui.theme.LineStrong, RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = t(Str.cancel), tint = Ink, modifier = Modifier.size(19.dp))
            }
        }
    }
}

/** Visual thumbnail grid to jump to any page in one tap. */
@Composable
fun PagesGridSheet(
    source: ComicSource,
    path: String,
    currentPage: Int,
    onSelect: (Int) -> Unit,
) {
    val count = source.pages.size
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier.fillMaxWidth().height(430.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items((0 until count).toList(), key = { it }) { index ->
            val selected = index == currentPage
            val thumb by produceState<Bitmap?>(initialValue = null, path, index) {
                value = PageCache.loadThumb(source, path, index)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(index) },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.70f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF1A1D33), Color(0xFF090911))))
                        .border(
                            if (selected) 2.dp else 1.dp,
                            if (selected) AccentSoft else com.vibecomics.app.ui.theme.LineStrong,
                            RoundedCornerShape(12.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = thumb
                    if (bmp != null && !bmp.isRecycled) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(Modifier.fillMaxSize().shimmer(RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.AutoStories, null, tint = Muted.copy(alpha = 0.45f), modifier = Modifier.size(20.dp))
                        }
                    }
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(AccentSoft)
                                .border(1.dp, Color.Black.copy(alpha = 0.55f), CircleShape)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) AccentSoft else Muted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun ChaptersSheet(
    source: ComicSource,
    currentPage: Int,
    onSelect: (Int) -> Unit,
) {
    val chapters = source.chapters
    val currentChapter = source.pages.getOrNull(currentPage)?.chapter ?: -1
    if (chapters.isEmpty()) {
        Text(
            text = t(Str.noChapters),
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(28.dp),
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxWidth().height(360.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(chapters.size, key = { it }) { i ->
            val chapter = chapters[i]
            val selected = i == currentChapter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (selected) Brush.verticalGradient(listOf(Accent.copy(alpha = 0.26f), Accent.copy(alpha = 0.10f)))
                        else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.085f), Color.White.copy(alpha = 0.03f)))
                    )
                    .border(1.dp, if (selected) Accent.copy(alpha = 0.60f) else Line, RoundedCornerShape(18.dp))
                    .clickable { onSelect(chapter.startPage) }
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            if (selected) Brush.linearGradient(listOf(AccentDeep, Accent))
                            else Brush.linearGradient(listOf(Surface3, Surface3))
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${i + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) Color.White else Muted,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = chapter.title.ifEmpty { t(Str.chapter) + " " + (i + 1) },
                        style = MaterialTheme.typography.titleSmall,
                        color = Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${t(Str.page)} ${chapter.startPage + 1}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                    )
                }
            }
        }
    }
}

@Composable
fun BookmarksSheet(
    path: String,
    source: ComicSource,
    currentPage: Int,
    pages: List<Int>,
    currentBookmarked: Boolean,
    onToggleCurrent: () -> Unit,
    onRemove: (Int) -> Unit,
    onSelect: (Int) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SelectChip(
                text = t(if (currentBookmarked) Str.removeBookmark else Str.addBookmark),
                selected = currentBookmarked,
                onClick = onToggleCurrent,
                icon = Icons.Rounded.Bookmark,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${t(Str.page)} ${currentPage + 1}",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
        }
        Spacer(Modifier.height(10.dp))
        if (pages.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Rounded.Bookmark, null, tint = Muted, modifier = Modifier.size(34.dp))
                Spacer(Modifier.height(8.dp))
                Text(t(Str.noBookmarks), style = MaterialTheme.typography.bodyMedium, color = Muted)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 6.dp),
            ) {
                items(pages, key = { it }) { page ->
                    val thumb by produceState<Bitmap?>(initialValue = null, path, page) {
                        value = PageCache.loadThumb(source, path, page)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.085f), Color.White.copy(alpha = 0.03f))))
                            .border(1.dp, Line, RoundedCornerShape(18.dp))
                            .clickable { onSelect(page) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(46.dp)
                                .height(62.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF1A1D33), Color(0xFF090911)))),
                            contentAlignment = Alignment.Center,
                        ) {
                            val bmp = thumb
                            if (bmp != null && !bmp.isRecycled) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(Icons.Rounded.AutoStories, null, tint = Muted, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "${t(Str.page)} ${page + 1}",
                                style = MaterialTheme.typography.titleSmall,
                                color = Ink,
                            )
                            Text(
                                text = source.pages.getOrNull(page)?.name.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { onRemove(page) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = t(Str.delete), tint = AccentSoft)
                        }
                    }
                }
            }
        }
    }
}
