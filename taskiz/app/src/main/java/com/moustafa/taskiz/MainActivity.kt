package com.moustafa.taskiz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.moustafa.taskiz.ui.navigation.TaskizNavHost
import com.moustafa.taskiz.ui.theme.TaskizTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // The app is Arabic only for now, so the layout direction is pinned
            // instead of following the device language.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                TaskizTheme {
                    TaskizNavHost()
                }
            }
        }
    }
}
