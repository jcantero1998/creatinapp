package com.creatineapp.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.creatineapp.android.ui.CreatineAppRoot
import com.creatineapp.android.ui.CreatineViewModel

class MainActivity : ComponentActivity() {
    companion object {
        const val ACTION_SHORTCUT_LOG_DOSE = "com.creatineapp.android.SHORTCUT_LOG_DOSE"
        const val ACTION_SHORTCUT_METRICS = "com.creatineapp.android.SHORTCUT_METRICS"
    }

    private var pendingShortcutAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingShortcutAction = intent?.action?.takeIf {
            it == ACTION_SHORTCUT_LOG_DOSE || it == ACTION_SHORTCUT_METRICS
        }

        setContent {
            val vm: CreatineViewModel = viewModel()
            CreatineAppRoot(
                viewModel = vm,
                shortcutAction = pendingShortcutAction,
                onShortcutConsumed = { pendingShortcutAction = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val action = intent.action
        if (action == ACTION_SHORTCUT_LOG_DOSE || action == ACTION_SHORTCUT_METRICS) {
            pendingShortcutAction = action
        }
    }
}
