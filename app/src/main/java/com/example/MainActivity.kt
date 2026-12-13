package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.GeminiAssistantRepository
import com.example.assistant.EXTRA_AUTO_LISTEN
import com.example.core.configureAppCheck
import com.example.data.local.AuraDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.local.WorkspaceRepository
import com.example.ui.AssistantViewModel
import com.example.ui.AssistantViewModelFactory
import com.example.ui.AuraScreen
import com.example.ui.theme.AuraTheme

class MainActivity : ComponentActivity() {

    private var autoListenToken by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        if (shouldAutoListen(intent)) {
            autoListenToken += 1
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val database = AuraDatabase.getInstance(applicationContext)
        val workspaceRepo = WorkspaceRepository(database.workspaceDao())
        val prefsRepo = PreferencesRepository(applicationContext)
        val aiRepo = GeminiAssistantRepository()

        setContent {
            AuraTheme {
                val assistantViewModel: AssistantViewModel = viewModel(
                    factory = AssistantViewModelFactory(
                        appContext = applicationContext,
                        aiRepository = aiRepo,
                        workspaceRepository = workspaceRepo,
                        preferencesRepository = prefsRepo
                    )
                )
                AuraScreen(
                    viewModel = assistantViewModel,
                    autoListenToken = autoListenToken
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (shouldAutoListen(intent)) {
            autoListenToken += 1
        }
    }

    private fun shouldAutoListen(launchIntent: Intent?): Boolean {
        if (launchIntent == null) return false
        return launchIntent.getBooleanExtra(EXTRA_AUTO_LISTEN, false) ||
            launchIntent.action == Intent.ACTION_ASSIST ||
            launchIntent.action == Intent.ACTION_VOICE_COMMAND
    }
}
