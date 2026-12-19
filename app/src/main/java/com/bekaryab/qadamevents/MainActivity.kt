
package com.bekaryab.qadamevents

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.bekaryab.qadamevents.ui.events.list.EventsRoute
import com.bekaryab.qadamevents.ui.navigation.AppNavGraph
import com.bekaryab.qadamevents.ui.theme.QadamEventsTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate")

        // Debug-only SIS 4 entry point: honored only in debug builds, so a
        // release build always takes the production path below.
        val debugEvents = BuildConfig.DEBUG &&
            intent.getBooleanExtra(EXTRA_DEBUG_EVENTS, false)

        setContent {
            QadamEventsTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (debugEvents) {
                        EventsRoute()
                    } else {
                        AppNavGraph()
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG, "onStart")
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume")
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG, "onPause")
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG, "onStop")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestroy")
    }

    private companion object {
        const val TAG = "MainActivity"
        const val EXTRA_DEBUG_EVENTS = "debug_events"
    }
}
