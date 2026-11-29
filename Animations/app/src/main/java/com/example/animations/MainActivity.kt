package com.example.animations

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.animations.ui.MainScreen
import com.example.animations.ui.theme.AnimationsTheme

/**
 * Main activity component acting as the entry point for the Animations application.
 */
class MainActivity : ComponentActivity() {

    /**
     * Called when the activity is starting. Initializes edge-to-edge layout and sets up
     * the Compose UI content with [MainScreen].
     *
     * @param savedInstanceState Saved state bundle if the activity is being re-initialized.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AnimationsTheme {
                MainScreen()
            }
        }
    }
}

/**
 * Android Studio Compose preview function for the [MainScreen] layout.
 */
@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    AnimationsTheme {
        MainScreen()
    }
}
