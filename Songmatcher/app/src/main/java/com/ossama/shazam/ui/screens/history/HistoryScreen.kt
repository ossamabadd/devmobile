package com.ossama.shazam.ui.screens.history

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ossama.shazam.data.local.SongHistoryEntity
import com.ossama.shazam.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ═══════════════════════════════════════════════════════════════════
 * HistoryScreen — Song Recognition History
 * ═══════════════════════════════════════════════════════════════════
 *
 * Displays all previously recognized songs in a scrollable list.
 * Each item shows the album art, song title, artist, and timestamp.
 * Users can swipe-to-delete individual items or clear all history.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    songs: List<SongHistoryEntity>,
    onDeleteSong: (SongHistoryEntity) -> Unit,
    onClearAll: () -> Unit
) {
    var showClearDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DarkBackground, DarkSurface, DarkBackground)
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ── Header ──
            HistoryHeader(
                count = songs.size,
                onClearAll = { showClearDialog = true }
            )

            if (songs.isEmpty()) {
                // ── Empty State ──
                EmptyHistoryState()
            } else {
                // ── Song List ──
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = songs,
                        key = { it.id }
                    ) { song ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    onDeleteSong(song)
                                    true
                                } else {
                                    false
                                }
                            }
                        )

                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {
                                // Red delete background revealed on swipe
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(ErrorRed.copy(alpha = 0.3f))
                                        .padding(horizontal = 24.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = ErrorRed,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            },
                            enableDismissFromStartToEnd = false,
                            enableDismissFromEndToStart = true
                        ) {
                            SongHistoryCard(song = song)
                        }
                    }

                    // Bottom spacer for navigation bar
                    item {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }

        // ── Clear All Confirmation Dialog ──
        if (showClearDialog) {
            AlertDialog(
                onDismissRequest = { showClearDialog = false },
                title = {
                    Text(
                        "Clear All History",
                        fontWeight = FontWeight.Bold,
                        color = OnDarkPrimary
                    )
                },
                text = {
                    Text(
                        "This will permanently delete all ${songs.size} recognized songs from your history.",
                        color = OnDarkSecondary
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onClearAll()
                            showClearDialog = false
                        }
                    ) {
                        Text("Clear All", color = ErrorRed, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearDialog = false }) {
                        Text("Cancel", color = OnDarkTertiary)
                    }
                },
                containerColor = DarkSurfaceVariant,
                shape = RoundedCornerShape(20.dp)
            )
        }
    }
}

@Composable
private fun HistoryHeader(
    count: Int,
    onClearAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 16.dp, top = 60.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "My Music",
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                color = OnDarkPrimary,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (count == 0) "No songs yet" else "$count song${if (count != 1) "s" else ""} found",
                fontSize = 14.sp,
                color = OnDarkTertiary
            )
        }

        if (count > 0) {
            IconButton(onClick = onClearAll) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = "Clear all history",
                    tint = OnDarkTertiary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyHistoryState() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "🎵", fontSize = 64.sp)
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "No Songs Yet",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = OnDarkPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tap the Shazam button to identify\nmusic playing around you",
                fontSize = 14.sp,
                color = OnDarkTertiary,
                lineHeight = 22.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun SongHistoryCard(song: SongHistoryEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = DarkSurfaceVariant.copy(alpha = 0.7f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ── Album Art ──
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkSurface),
                contentAlignment = Alignment.Center
            ) {
                if (song.coverArtUrl != null) {
                    AsyncImage(
                        model = song.coverArtUrl,
                        contentDescription = "${song.title} cover art",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = ShazamBlue,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // ── Song Info ──
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = song.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OnDarkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = song.artist,
                    fontSize = 14.sp,
                    color = ShazamCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    song.genre?.let { genre ->
                        GenreChip(genre)
                    }
                    Text(
                        text = formatTimestamp(song.recognizedAt),
                        fontSize = 11.sp,
                        color = OnDarkTertiary
                    )
                }
            }
        }
    }
}

@Composable
private fun GenreChip(genre: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(ShazamBlue.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = genre,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = ShazamBlueLight,
            letterSpacing = 0.3.sp
        )
    }
}

private fun formatTimestamp(epochMillis: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - epochMillis

    return when {
        diff < 60_000 -> "Just now"
        diff < 3_600_000 -> "${diff / 60_000}m ago"
        diff < 86_400_000 -> "${diff / 3_600_000}h ago"
        diff < 604_800_000 -> "${diff / 86_400_000}d ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(epochMillis))
    }
}
