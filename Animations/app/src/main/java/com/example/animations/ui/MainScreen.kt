package com.example.animations.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

sealed class NavItem(
    val title: String,
    val icon: ImageVector,
) {
    object Home : NavItem("Home", Icons.Default.Home)
    object Runner : NavItem("Runner Dash", Icons.Default.Star)
    object Game : NavItem("Rocket Game", Icons.Default.PlayArrow)
    object Snake : NavItem("Snake Game", Icons.Default.Refresh)
}

@Composable
fun MainScreen(modifier: Modifier = Modifier) {
    var selectedItem by remember { mutableStateOf<NavItem>(NavItem.Home) }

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
        }
    ) { innerPadding ->
        when (selectedItem) {
            NavItem.Runner -> {
                RunningManGameScreen(modifier = Modifier.padding(innerPadding))
            }
            NavItem.Game -> {
                RocketGameScreen(modifier = Modifier.padding(innerPadding))
            }
            NavItem.Snake -> {
                SnakeGameScreen(modifier = Modifier.padding(innerPadding))
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${selectedItem.title} Screen",
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }
        }
    }
}
