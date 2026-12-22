package com.goodscollecting.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.goodscollecting.app.ui.GoodsCollectingNavApp
import com.goodscollecting.app.ui.GoodsViewModel
import com.goodscollecting.app.ui.theme.GoodsCollectingTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GoodsViewModel by viewModels {
        GoodsViewModel.Factory((application as GoodsCollectingApp).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        if (savedInstanceState == null) {
            extractShareText(intent)?.let { viewModel.handleSharedText(it) }
        }

        setContent {
            GoodsCollectingTheme {
                GoodsCollectingNavApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractShareText(intent)?.let { viewModel.handleSharedText(it) }
    }

    private fun extractShareText(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        if (intent.type != "text/plain") return null
        return intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }
    }
}
