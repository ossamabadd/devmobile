package com.ossama.shazam

import android.Manifest
import android.location.Geocoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ossama.shazam.ui.navigation.Routes
import com.ossama.shazam.ui.screens.history.LibraryScreen
import com.ossama.shazam.ui.screens.SongDetailsScreen
import com.ossama.shazam.ui.screens.LyricsScreen
import com.ossama.shazam.ui.screens.ConcertsScreen
import com.ossama.shazam.ui.screens.CameraScreen
import com.ossama.shazam.ui.theme.DarkBackground
import com.ossama.shazam.ui.theme.DarkSurfaceVariant
import com.ossama.shazam.ui.theme.OnDarkPrimary
import com.ossama.shazam.ui.theme.OnDarkSecondary
import com.ossama.shazam.ui.theme.ShazamBlue
import com.ossama.shazam.viewmodel.RecognitionUiState
import com.ossama.shazam.viewmodel.RecognitionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ShazamApp(viewModel: RecognitionViewModel = hiltViewModel()) {
    var permissionGranted by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val audioGranted = permissions[Manifest.permission.RECORD_AUDIO] == true
        permissionGranted = audioGranted
        permissionDenied = !audioGranted
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.CAMERA
            )
        )
    }

    when {
        permissionGranted -> MainAppContent(viewModel = viewModel)
        permissionDenied -> PermissionDeniedScreen(
            onRetry = {
                permissionDenied = false
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.RECORD_AUDIO,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.CAMERA
                    )
                )
            }
        )
        else -> Box(
            modifier = Modifier.fillMaxSize().background(DarkBackground),
            contentAlignment = Alignment.Center
        ) { FluidBlobLoader() }
    }
}

@Composable
private fun MainAppContent(viewModel: RecognitionViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        containerColor = Color.Transparent,
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = Routes.RECOGNITION,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(Routes.RECOGNITION) {
                    RecognitionScreen(viewModel = viewModel, navController = navController)
                }
                composable(Routes.HISTORY) {
                    val songs by viewModel.songHistory.collectAsStateWithLifecycle()
                    LibraryScreen(
                        songs = songs,
                        onSongClick = { songId ->
                            navController.navigate(Routes.createSongDetailsRoute(songId))
                        }
                    )
                }
                composable(Routes.SONG_DETAILS) { backStackEntry ->
                    val songId = backStackEntry.arguments?.getString("songId") ?: ""
                    SongDetailsScreen(
                        viewModel = viewModel,
                        songId = songId,
                        onBackClick = { navController.popBackStack() },
                        onLyricsClick = { navController.navigate(Routes.createLyricsRoute(songId)) },
                        onCameraClick = { navController.navigate(Routes.createCameraRoute(songId)) }
                    )
                }
                composable(Routes.LYRICS) { backStackEntry ->
                    val songId = backStackEntry.arguments?.getString("songId") ?: ""
                    LyricsScreen(
                        viewModel = viewModel,
                        songId = songId,
                        onBackClick = { navController.popBackStack() }
                    )
                }
                composable(Routes.CONCERTS) {
                    ConcertsScreen()
                }
                composable(Routes.CAMERA) { backStackEntry ->
                    val songId = backStackEntry.arguments?.getString("songId") ?: ""
                    CameraScreen(
                        viewModel = viewModel,
                        songId = songId,
                        onBackClick = { navController.popBackStack() }
                    )
                }
            }
            
            // Overlay bottom nav bar
            FloatingBottomNavBar(currentRoute = currentRoute, navController = navController)
        }
    }
}

@Composable
private fun FloatingBottomNavBar(currentRoute: String?, navController: NavHostController) {
    if (currentRoute != Routes.RECOGNITION && currentRoute != Routes.HISTORY && currentRoute != Routes.CONCERTS) {
        return // Hide on other screens
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 32.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Main Pill
            Row(
                modifier = Modifier
                    .shadow(elevation = 16.dp, shape = RoundedCornerShape(32.dp))
                    .background(Color.White)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NavItem(
                    icon = Icons.Default.GraphicEq,
                    label = "Home",
                    isSelected = currentRoute == Routes.RECOGNITION,
                    onClick = { navController.navigate(Routes.RECOGNITION) { popUpTo(Routes.RECOGNITION); launchSingleTop = true } }
                )
                NavItem(
                    icon = Icons.Default.LibraryMusic,
                    label = "Library",
                    isSelected = currentRoute == Routes.HISTORY,
                    onClick = { navController.navigate(Routes.HISTORY) { popUpTo(Routes.RECOGNITION); launchSingleTop = true } }
                )
                NavItem(
                    icon = Icons.Default.ConfirmationNumber,
                    label = "Concerts",
                    isSelected = currentRoute == Routes.CONCERTS,
                    onClick = { navController.navigate(Routes.CONCERTS) { popUpTo(Routes.RECOGNITION); launchSingleTop = true } }
                )
            }
            
            // Search FAB
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(elevation = 16.dp, shape = CircleShape)
                    .background(Color.White)
                    .clickable { },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Search, contentDescription = "Search", tint = Color.Black)
            }
        }
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, isSelected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (isSelected) Color(0xFFF0F4FF) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = if (isSelected) Color(0xFF0A84FF) else Color.Gray, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, color = if (isSelected) Color(0xFF0A84FF) else Color.Gray)
    }
}

@Composable
fun RecognitionScreen(viewModel: RecognitionViewModel, navController: NavHostController) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val amplitude by viewModel.amplitude.collectAsStateWithLifecycle()
    val isSearching = uiState is RecognitionUiState.Listening || uiState is RecognitionUiState.Analyzing
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(uiState) {
        if (uiState is RecognitionUiState.Success || uiState is RecognitionUiState.Error) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    // Animated Background Gradient
    val infiniteTransition = rememberInfiniteTransition(label = "bg_gradient")
    val bgOffset1 by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing), RepeatMode.Reverse),
        label = "bg1"
    )
    val bgOffset2 by infiniteTransition.animateFloat(
        initialValue = 1000f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(25000, easing = LinearEasing), RepeatMode.Reverse),
        label = "bg2"
    )

    // Dynamic gradient colors based on state
    val targetColors = when (uiState) {
        is RecognitionUiState.Error -> listOf(Color(0xFF8A2387), Color(0xFFE94057), Color(0xFFF27121)) // Reddish for error
        is RecognitionUiState.Success -> listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364)) // Darker for success
        else -> listOf(Color(0xFF00C6FF), Color(0xFF0072FF), Color(0xFF00C6FF)) // Classic blue
    }

    // Animate color transitions
    val animatedColors = targetColors.map { color ->
        animateColorAsState(targetValue = color, animationSpec = tween(1000), label = "bg_color").value
    }

    val brush = Brush.linearGradient(
        colors = animatedColors,
        start = Offset(bgOffset1, bgOffset2),
        end = Offset(bgOffset2, bgOffset1)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 48.dp, start = 24.dp, end = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Cancel button - only visible when searching
            AnimatedVisibility(
                visible = isSearching,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f))
                        .clickable { viewModel.cancelRecognition() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color.White)
                }
            }

            // Spacer if not searching to keep title centered
            if (!isSearching) Spacer(modifier = Modifier.size(44.dp))

            Text(
                text = "Shazam",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 24.sp,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            // Search/Library icon
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f))
                    .clickable { navController.navigate(Routes.HISTORY) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.LibraryMusic, contentDescription = "Library", tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }

        // Center Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 80.dp), // Adjust for bottom nav
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Main Button Area
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(360.dp)
            ) {
                // Organic Visualizer
                if (isSearching) {
                    if (uiState is RecognitionUiState.Listening) {
                        AudioVisualizer(amplitude = amplitude)
                    } else {
                        // Analyzing pulsing
                        val analyzingTransition = rememberInfiniteTransition(label = "analyzing")
                        repeat(3) { i ->
                            val scale by analyzingTransition.animateFloat(
                                initialValue = 1f, targetValue = 2.5f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(2000, delayMillis = i * 600, easing = FastOutSlowInEasing)
                                ), label = "analyzing_scale"
                            )
                            val alpha by analyzingTransition.animateFloat(
                                initialValue = 0.5f, targetValue = 0f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(2000, delayMillis = i * 600, easing = FastOutSlowInEasing)
                                ), label = "analyzing_alpha"
                            )
                            Box(
                                modifier = Modifier
                                    .size(160.dp * scale)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = alpha))
                            )
                        }
                    }
                }

                // ── Idle Pulse Animation ──
                if (!isSearching && uiState !is RecognitionUiState.Success && uiState !is RecognitionUiState.Error) {
                    val idleTransition = rememberInfiniteTransition(label = "idle_pulse")
                    val idleScale by idleTransition.animateFloat(
                        initialValue = 1f, targetValue = 1.3f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2000, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Restart
                        ), label = "idle_scale"
                    )
                    val idleAlpha by idleTransition.animateFloat(
                        initialValue = 0.3f, targetValue = 0f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2000, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Restart
                        ), label = "idle_alpha"
                    )
                    Box(
                        modifier = Modifier
                            .size(180.dp * idleScale)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = idleAlpha))
                    )
                }

                // ── Main Button ──
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val buttonScale by animateFloatAsState(
                    targetValue = when {
                        isPressed -> 0.85f  // Shrink on press down
                        isSearching -> 0.95f // Slightly smaller when scanning
                        else -> 1f          // Normal size
                    },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    ), label = "btn_scale"
                )

                Box(
                    modifier = Modifier
                        .size(180.dp * buttonScale)
                        .shadow(
                            elevation = if (isPressed) 4.dp else if (isSearching) 12.dp else 32.dp,
                            shape = CircleShape,
                            spotColor = Color.White.copy(alpha = 0.5f)
                        )
                        .clip(CircleShape)
                        // Premium Glassmorphism effect
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.4f),
                                    Color.White.copy(alpha = 0.15f)
                                )
                            )
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null // We are using scale animation instead of standard ripple
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (isSearching) {
                                // Tap to cancel
                                viewModel.cancelRecognition()
                            } else {
                                // Start scanning immediately from any idle, success, or error state
                                viewModel.startRecognition()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Stylized 'S' Logo with subtle gradient
                    Text(
                        text = "S",
                        fontSize = 110.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        modifier = Modifier
                            .offset(y = (-4).dp) // Visual center tweak
                    )
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Status Text
            AnimatedContent(
                targetState = uiState,
                transitionSpec = {
                    (slideInVertically { height -> height } + fadeIn() + scaleIn(initialScale = 0.9f)).togetherWith(
                        slideOutVertically { height -> -height } + fadeOut() + scaleOut(targetScale = 1.1f)
                    )
                },
                label = "StatusText"
            ) { state ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    when (state) {
                        is RecognitionUiState.Listening -> {
                            Text("LISTENING", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color.White, letterSpacing = 4.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Make sure your device can hear the song clearly", fontSize = 14.sp, color = Color.White.copy(alpha = 0.7f))
                        }
                        is RecognitionUiState.Analyzing -> {
                            Text("ANALYZING", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color.White, letterSpacing = 4.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Finding a match...", fontSize = 14.sp, color = Color.White.copy(alpha = 0.7f))
                        }
                        is RecognitionUiState.Error -> {
                            Text("NO MATCH", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color.White, letterSpacing = 2.sp)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(state.message, fontSize = 16.sp, color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 48.dp))
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = { viewModel.startRecognition() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                shape = RoundedCornerShape(24.dp),
                                contentPadding = PaddingValues(horizontal = 32.dp, vertical = 12.dp)
                            ) {
                                Text("Try Again", color = Color(0xFF0072FF), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }
                        is RecognitionUiState.Success -> {
                            // Empty here, success card handles it
                        }
                        else -> {
                            Text("TAP TO SHAZAM", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White, letterSpacing = 2.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Identify music playing around you", fontSize = 14.sp, color = Color.White.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }

        // Success Popup Card
        val lastSuccessState by remember {
            derivedStateOf { (uiState as? RecognitionUiState.Success) }
        }
        var cachedSuccessState by remember { mutableStateOf<RecognitionUiState.Success?>(null) }
        LaunchedEffect(lastSuccessState) {
            if (lastSuccessState != null) {
                cachedSuccessState = lastSuccessState
            }
        }

        val context = LocalContext.current

        AnimatedVisibility(
            visible = uiState is RecognitionUiState.Success,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f)) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(300, easing = FastOutLinearInEasing)) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 120.dp, start = 16.dp, end = 16.dp)
        ) {
            val displayState = cachedSuccessState ?: return@AnimatedVisibility
            val track = displayState.response.track
            val title = track?.title ?: "Unknown Song"
            val artist = track?.artist ?: "Unknown Artist"
            val coverUrl = track?.coverArtUrl
            val lat = displayState.latitude
            val lon = displayState.longitude
            val aiFunFact = displayState.aiFunFact

            var locationName by remember(lat, lon) { mutableStateOf<String?>(null) }
            LaunchedEffect(lat, lon) {
                if (lat != null && lon != null) {
                    locationName = withContext(Dispatchers.IO) {
                        try {
                            @Suppress("DEPRECATION")
                            val addresses = Geocoder(context, java.util.Locale.getDefault()).getFromLocation(lat, lon, 1)
                            val addr = addresses?.firstOrNull()
                            when {
                                addr?.locality != null && addr.countryName != null -> "${addr.locality}, ${addr.countryName}"
                                addr?.subAdminArea != null && addr.countryName != null -> "${addr.subAdminArea}, ${addr.countryName}"
                                addr?.adminArea != null && addr.countryName != null -> "${addr.adminArea}, ${addr.countryName}"
                                addr?.countryName != null -> addr.countryName
                                else -> null
                            }
                        } catch (_: Exception) {
                            null
                        }
                    }
                }
            }

            Column {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val songKey = track?.key ?: "unknown"
                            viewModel.resetState()
                            navController.navigate(Routes.createSongDetailsRoute(songKey))
                        },
                    shape = RoundedCornerShape(32.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.95f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 32.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        coil3.compose.AsyncImage(
                            model = coverUrl,
                            contentDescription = "Cover Art",
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color.LightGray)
                                .shadow(8.dp, RoundedCornerShape(24.dp)),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color(0xFF1A1A1A), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(artist, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF666666), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            if (lat != null && lon != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .background(Color(0xFFF0F4FF), RoundedCornerShape(12.dp))
                                        .clickable {
                                            val uri = android.net.Uri.parse("geo:$lat,$lon?q=$lat,$lon(Recognized Here)")
                                            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
                                            try {
                                                context.startActivity(intent)
                                            } catch (e: Exception) {
                                                android.util.Log.e("MapIntent", "No map app available", e)
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Default.LocationOn, contentDescription = "Location", tint = Color(0xFF0A84FF), modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = locationName ?: "${String.format(java.util.Locale.US, "%.4f", lat)}, ${String.format(java.util.Locale.US, "%.4f", lon)}",
                                        color = Color(0xFF0A84FF), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { viewModel.resetState() }, modifier = Modifier.align(Alignment.Top).offset(x = 8.dp, y = (-8).dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = Color.Gray, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // AI Fun Fact Card
                AnimatedVisibility(
                    visible = aiFunFact != null,
                    enter = expandVertically(animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f)) + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF2C3E50).copy(alpha = 0.9f), Color(0xFF000000).copy(alpha = 0.9f))
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Box(
                                    modifier = Modifier.size(28.dp).background(Color(0xFF00C6FF).copy(alpha = 0.2f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("✨", fontSize = 14.sp)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Gemini Fun Fact", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color(0xFF00C6FF), letterSpacing = 1.sp)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(aiFunFact ?: "", fontSize = 14.sp, color = Color.White.copy(alpha = 0.95f), lineHeight = 20.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ═══════════════════ Organic Audio Visualizer ═══════════════════

@Composable
fun AudioVisualizer(amplitude: Int, modifier: Modifier = Modifier) {
    val animatedAmplitude by animateFloatAsState(
        targetValue = (amplitude / 32767f).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 1000f),
        label = "amplitude"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "blob_rotate")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing)),
        label = "rotation"
    )

    // Base pulsing background
    Box(
        modifier = Modifier
            .size(180.dp + (animatedAmplitude * 100).dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.4f), Color.Transparent)
                )
            )
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2, size.height / 2)
        val baseRadius = 100.dp.toPx()
        val amplitudeBoost = animatedAmplitude * 60.dp.toPx()

        val numPoints = 120
        val angleStep = 360f / numPoints

        // Draw multiple layers of organic blobs
        for (layer in 0..2) {
            val path = Path()
            val layerAlpha = 0.8f - (layer * 0.25f)
            val layerOffset = layer * 45f // Phase offset between layers
            val layerScale = 1f + (layer * 0.15f)

            for (i in 0..numPoints) {
                val angleDeg = (i * angleStep) % 360
                val angleRad = Math.toRadians(angleDeg.toDouble()).toFloat()

                // Complex wave function for organic, liquid-like blobs
                val rotRad = Math.toRadians(rotation.toDouble() * (if (layer % 2 == 0) 1 else -1)).toFloat()
                val wave1 = sin(angleRad * 3 + rotRad + layerOffset)
                val wave2 = cos(angleRad * 5 - rotRad * 1.5f + layerOffset)
                val wave3 = sin(angleRad * 7 + rotRad * 2f) * animatedAmplitude

                val distortion = (wave1 * 0.5f + wave2 * 0.3f + wave3 * 0.8f) * amplitudeBoost
                val r = (baseRadius * layerScale) + distortion

                val x = center.x + r * cos(angleRad)
                val y = center.y + r * sin(angleRad)

                if (i == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
            }
            path.close()

            // Draw solid organic shapes
            drawPath(
                path = path,
                color = Color.White.copy(alpha = layerAlpha * (0.3f + animatedAmplitude * 0.5f))
            )
            
            // Draw thin borders for tech aesthetic
            drawPath(
                path = path,
                color = Color.White.copy(alpha = layerAlpha * 0.8f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
            )
        }
    }
}

// ═══════════════════ Permission Denied Screen ═══════════════════

// ═══════════════════ Fluid Blob Loader ═══════════════════

@Composable
fun FluidBlobLoader(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "fluid_blob")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2 * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(modifier = modifier.size(100.dp)) {
        val radius = size.width / 3
        val center = Offset(size.width / 2, size.height / 2)
        
        val path = Path()
        val numPoints = 60
        val angleStep = 2 * PI.toFloat() / numPoints
        
        for (i in 0..numPoints) {
            val angle = i * angleStep
            // Morphing radius using sine waves
            val offsetRadius = radius + sin(angle * 3 + phase) * 10.dp.toPx() + cos(angle * 2 - phase) * 5.dp.toPx()
            
            val point = Offset(
                x = center.x + offsetRadius * cos(angle),
                y = center.y + offsetRadius * sin(angle)
            )
            
            if (i == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
        }
        path.close()

        drawPath(
            path = path,
            color = Color(0xFF00C6FF),
            alpha = 0.8f
        )
        
        // Inner blob
        val innerPath = Path()
        for (i in 0..numPoints) {
            val angle = i * angleStep
            val offsetRadius = (radius * 0.6f) + cos(angle * 4 + phase * 1.5f) * 6.dp.toPx()
            
            val point = Offset(
                x = center.x + offsetRadius * cos(angle),
                y = center.y + offsetRadius * sin(angle)
            )
            
            if (i == 0) innerPath.moveTo(point.x, point.y) else innerPath.lineTo(point.x, point.y)
        }
        innerPath.close()
        
        drawPath(
            path = innerPath,
            color = Color(0xFF0072FF)
        )
    }
}

@Composable
fun PermissionDeniedScreen(onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(DarkBackground).padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(modifier = Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🎙️", fontSize = 48.sp)
                Spacer(Modifier.height(20.dp))
                Text("Microphone Access Required", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = OnDarkPrimary, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(
                    "Shazam needs access to your microphone to listen to music playing around you and identify songs.",
                    fontSize = 14.sp, color = OnDarkSecondary, textAlign = TextAlign.Center, lineHeight = 22.sp
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onRetry, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ShazamBlue),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) { Text("Grant Microphone Access", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}
