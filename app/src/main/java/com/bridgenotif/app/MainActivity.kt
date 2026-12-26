package com.bridgenotif.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bridgenotif.app.contract.BridgeUiEvent
import com.bridgenotif.app.ui.BridgeScreen
import com.bridgenotif.app.ui.BridgeViewModel
import com.bridgenotif.app.ui.theme.BridgeNotifTheme

class MainActivity : ComponentActivity() {

    private val viewModel: BridgeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BridgeNotifTheme {
                BridgeScreen(
                    uiState = uiState,
                    onEvent = viewModel::onEvent
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onEvent(BridgeUiEvent.RefreshStatus)
    }
}
