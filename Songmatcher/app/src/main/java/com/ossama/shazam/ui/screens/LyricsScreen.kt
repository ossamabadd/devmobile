package com.ossama.shazam.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.ossama.shazam.viewmodel.RecognitionViewModel

// Use an enum to track fetch state so we don't spin endlessly if API fails
private enum class FetchState { IDLE, FETCHING, FAILED, SUCCESS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsScreen(
    viewModel: RecognitionViewModel,
    songId: String,
    onBackClick: () -> Unit,
) {
    val song by viewModel.getSongByKey(songId).collectAsStateWithLifecycle()
    
    // Show a loading state while Room loads the song data
    if (song == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Color(0xFF0A84FF))
        }
        return
    }
    
    val title = song!!.title
    val artist = song!!.artist
    val lyrics = song!!.lyrics
    val coverUrl = song!!.coverArtUrl
    
    var fetchState by remember { 
        mutableStateOf(if (lyrics.isNullOrBlank()) FetchState.IDLE else FetchState.SUCCESS) 
    }
    
    // If lyrics are missing, automatically fetch them via AI
    LaunchedEffect(lyrics) {
        if ((lyrics.isNullOrBlank()) && fetchState == FetchState.IDLE) {
            fetchState = FetchState.FETCHING
            
            // We use a separate coroutine here so we can implement a timeout
            try {
                kotlinx.coroutines.withTimeout(15000) { // 15 second timeout
                    val success = viewModel.fetchLyricsIfMissingSync(songId, title, artist)
                    if (!success && fetchState == FetchState.FETCHING) {
                        fetchState = FetchState.FAILED
                    }
                }
            } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                fetchState = FetchState.FAILED
            }
        } else if (!lyrics.isNullOrBlank()) {
            fetchState = FetchState.SUCCESS
        }
    }
    
    val gradientColors = listOf(
        Color(0xFF1A1A1D),
        Color(0xFF000000)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (coverUrl != null) {
            AsyncImage(
                model = coverUrl,
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(70.dp)
            )
            // Dark overlay for text readability
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)))
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(gradientColors))
            )
        }
        
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 48.dp, start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1
                    )
                    Text(
                        text = artist,
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
                IconButton(onClick = { }) {
                    Icon(Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                }
            }

            // Lyrics Content
            if (lyrics.isNullOrBlank()) {
                if (fetchState == FetchState.FAILED) {
                    // Show error state
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🎤", fontSize = 48.sp)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Lyrics not available for this song",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { fetchState = FetchState.IDLE },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f))
                            ) {
                                Text("Retry", color = Color.White)
                            }
                        }
                    }
                } else {
                    // Lyrics are being fetched via AI — show loading state
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = Color(0xFF0A84FF),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                "✨ Fetching lyrics with AI...",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "This may take a moment",
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // AI attribution badge
                    Row(
                        modifier = Modifier.padding(bottom = 24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "✨",
                            fontSize = 14.sp,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            "LYRICS BY AI",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0A84FF).copy(alpha = 0.7f),
                            letterSpacing = 1.5.sp
                        )
                    }
                    
                    lyrics.split("\n").forEach { line ->
                        Text(
                            text = line,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Start,
                            lineHeight = 32.sp,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(100.dp))
                }
            }
        }
    }
}
