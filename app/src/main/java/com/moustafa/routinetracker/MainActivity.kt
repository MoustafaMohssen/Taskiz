package com.moustafa.routinetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.moustafa.routinetracker.ui.navigation.RoutineNavHost
import com.moustafa.routinetracker.ui.theme.RoutineTrackerTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // The app is Arabic only for now, so the layout direction is pinned
            // instead of following the device language.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                RoutineTrackerTheme {
                    RoutineNavHost()
                }
            }
        }
    }
}
