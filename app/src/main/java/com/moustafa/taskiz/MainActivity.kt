package com.moustafa.taskiz

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.moustafa.taskiz.ui.navigation.TaskizNavHost
import com.moustafa.taskiz.ui.theme.TaskizTheme

class MainActivity : ComponentActivity() {

    /**
     * Counts requests to land on Today. A notification tap bumps it, and the nav
     * host answers by going back to Today, so tapping a reminder while the app
     * is open on History still lands on the task.
     */
    private var openTodayRequests by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openTodayRequests = if (wantsToday(intent)) 1 else 0

        setContent {
            // The app is Arabic only for now, so the layout direction is pinned
            // instead of following the device language.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                TaskizTheme {
                    TaskizNavHost(openTodayRequests = openTodayRequests)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (wantsToday(intent)) openTodayRequests++
    }

    private fun wantsToday(intent: Intent?): Boolean =
        intent?.getBooleanExtra(EXTRA_OPEN_TODAY, false) == true

    companion object {
        /** Set by the reminder notification: open the app on today's list. */
        const val EXTRA_OPEN_TODAY = "com.moustafa.taskiz.OPEN_TODAY"
    }
}
