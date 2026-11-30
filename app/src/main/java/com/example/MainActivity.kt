package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.ai.configureAppCheck
import com.example.ui.MagicBrewApp
import com.example.ui.theme.MagicBrewTheme
import com.example.viewmodel.MagicBrewViewModel

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: MagicBrewViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI or ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge with dark luxury bars
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        // STEP 3: Obtain ViewModel and process any incoming Meta OAuth callback intent
        viewModel = ViewModelProvider(this)[MagicBrewViewModel::class.java]
        viewModel.handleMetaOAuthRedirect(intent?.data)

        // STEP 4: Render Compose UI
        setContent {
            MagicBrewTheme {
                MagicBrewApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (::viewModel.isInitialized) {
            viewModel.handleMetaOAuthRedirect(intent.data)
        }
    }
}
