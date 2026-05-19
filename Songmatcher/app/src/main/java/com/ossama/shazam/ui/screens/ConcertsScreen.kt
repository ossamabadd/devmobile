package com.ossama.shazam.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConcertsScreen() {
    val darkBackground = Color(0xFF0F0F13)
    val surfaceColor = Color(0xFF1C1C23)
    val accentColor = Color(0xFF0A84FF)
    val textPrimary = Color(0xFFFFFFFF)
    val textSecondary = Color(0xFFAAAAAA)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(darkBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
                    .padding(top = 40.dp)
            ) {
                Text(
                    text = "Concerts",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Black,
                    color = textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Near New York, NY",
                        fontSize = 14.sp,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Search Bar Placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(surfaceColor)
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = textSecondary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Search for artists or venues", color = textSecondary, fontSize = 16.sp)
                }
            }

            // Concert List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item {
                    Text(
                        text = "POPULAR NEAR YOU",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = textSecondary,
                        letterSpacing = 1.sp
                    )
                }

                val dummyConcerts = listOf(
                    ConcertData("The Weeknd", "MetLife Stadium", "July 14", "https://images.unsplash.com/photo-1501281668745-f7f57925c3b4?w=800&q=80"),
                    ConcertData("Dua Lipa", "Madison Square Garden", "July 18", "https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=800&q=80"),
                    ConcertData("Arctic Monkeys", "Barclays Center", "Aug 02", "https://images.unsplash.com/photo-1459749411177-042180ce673c?w=800&q=80"),
                    ConcertData("Billie Eilish", "Prudential Center", "Aug 15", "https://images.unsplash.com/photo-1540039155733-5bb30b53aa14?w=800&q=80")
                )

                items(dummyConcerts) { concert ->
                    ConcertCard(concert, surfaceColor, textPrimary, textSecondary)
                }
                
                item {
                    Spacer(modifier = Modifier.height(100.dp))
                }
            }
        }
    }
}

data class ConcertData(val artist: String, val venue: String, val date: String, val imageUrl: String)

@Composable
private fun ConcertCard(concert: ConcertData, surfaceColor: Color, textPrimary: Color, textSecondary: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor)
    ) {
        Column {
            AsyncImage(
                model = concert.imageUrl,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentScale = ContentScale.Crop
            )
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(concert.artist, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                        Text(concert.venue, fontSize = 14.sp, color = textSecondary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(concert.date.split(" ")[0].uppercase(), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0A84FF))
                        Text(concert.date.split(" ")[1], fontSize = 18.sp, fontWeight = FontWeight.Black, color = textPrimary)
                    }
                }
            }
        }
    }
}
