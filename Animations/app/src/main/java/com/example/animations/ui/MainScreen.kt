package com.example.animations.ui

import android.graphics.Bitmap
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Sealed class representing the top-level bottom navigation destinations in the app.
 *
 * @property title The display title of the navigation item.
 * @property icon The vector icon representing the navigation item.
 */
sealed class NavItem(
    val title: String,
    val icon: ImageVector,
) {
    /** Home screen destination item. */
    object Home : NavItem("Home", Icons.Default.Home)

    /** Running Man / Runner Dash game destination item. */
    object Runner : NavItem("Runner Dash", Icons.Default.Star)

    /** Rocket game destination item. */
    object Game : NavItem("Rocket Game", Icons.Default.PlayArrow)

    /** Neon Snake game destination item. */
    object Snake : NavItem("Snake Game", Icons.Default.Refresh)
}

/**
 * Composable screen for the Home destination, featuring a camera button with logging and exception handling to capture and set a custom background photo.
 *
 * @param backgroundBitmap The current background [Bitmap] image, if set.
 * @param onBackgroundChanged Callback invoked when background bitmap is updated or cleared.
 * @param modifier Optional [Modifier] for configuring layout behavior.
 */
@Composable
fun HomeScreen(
    backgroundBitmap: Bitmap?,
    onBackgroundChanged: (Bitmap?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview(),
    ) { bitmap ->
        Log.d("CameraDebug", "Camera callback received. Bitmap is null: ${bitmap == null}")
        if (bitmap != null) {
            onBackgroundChanged(bitmap)
            Toast.makeText(context, "Background photo captured successfully!", Toast.LENGTH_SHORT).show()
        } else {
            Log.w("CameraDebug", "Camera capture returned null bitmap (cancelled or failed).")
            Toast.makeText(context, "Camera capture cancelled or failed.", Toast.LENGTH_SHORT).show()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        // 1. Background Image or Default Color
        if (backgroundBitmap != null) {
            Image(
                bitmap = backgroundBitmap.asImageBitmap(),
                contentDescription = "Background Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Dark translucent scrim overlay for text legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0F172A)),
            )
        }

        // 2. Content & Camera Actions
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "Welcome Home",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Take a picture with your camera to use as the background image for this screen!",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF94A3B8),
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = {
                    try {
                        Log.d("CameraDebug", "Launching camera intent via TakePicturePreview...")
                        cameraLauncher.launch(null)
                    } catch (e: Exception) {
                        Log.e("CameraDebug", "Exception launching camera intent", e)
                        Toast.makeText(context, "Camera error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Camera",
                    tint = Color(0xFF0F172A),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Take Background Photo",
                    color = Color(0xFF0F172A),
                    fontWeight = FontWeight.ExtraBold,
                )
            }

            if (backgroundBitmap != null) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        Log.d("CameraDebug", "Clearing background photo.")
                        onBackgroundChanged(null)
                        Toast.makeText(context, "Background removed.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF3D00)),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove",
                        tint = Color(0xFFFF3D00),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Remove Background",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/**
 * Main composable screen displaying the bottom navigation bar and rendering the active screen destination.
 *
 * @param modifier Optional [Modifier] for configuring layout behavior.
 */
@Composable
fun MainScreen(modifier: Modifier = Modifier) {
    var selectedItem by remember { mutableStateOf<NavItem>(NavItem.Home) }
    var backgroundBitmap by rememberSaveable() { mutableStateOf<Bitmap?>(null) }

    val items = listOf(
        NavItem.Home,
        NavItem.Runner,
        NavItem.Game,
        NavItem.Snake,
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                items.forEach { item ->
                    NavigationBarItem(
                        selected = selectedItem == item,
                        onClick = { selectedItem = item },
                        icon = { Icon(imageVector = item.icon, contentDescription = item.title) },
                        label = { Text(text = item.title) },
                    )
                }
            }
        },
    ) { innerPadding ->
        when (selectedItem) {
            NavItem.Home -> {
                HomeScreen(
                    backgroundBitmap = backgroundBitmap,
                    onBackgroundChanged = { backgroundBitmap = it },
                    modifier = Modifier.padding(innerPadding),
                )
            }
            NavItem.Runner -> {
                RunningManGameScreen(modifier = Modifier.padding(innerPadding))
            }
            NavItem.Game -> {
                RocketGameScreen(modifier = Modifier.padding(innerPadding))
            }
            NavItem.Snake -> {
                SnakeGameScreen(modifier = Modifier.padding(innerPadding))
            }
        }
    }
}
