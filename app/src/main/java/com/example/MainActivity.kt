package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.PasscodeGateScreen
import com.example.ui.RigEditorScreen
import com.example.ui.ScreenMode
import com.example.ui.StageScreen
import com.example.ui.StudioViewModel
import com.example.ui.theme.KuklaLabTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before Compose UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            KuklaLabTheme {
                var isUnlocked by rememberSaveable { mutableStateOf(false) }

                if (!isUnlocked) {
                    PasscodeGateScreen(
                        onUnlocked = { isUnlocked = true }
                    )
                } else {
                    val context = LocalContext.current
                    val viewModel: StudioViewModel = viewModel()
                    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                    LaunchedEffect(Unit) {
                        viewModel.initializeIfNeeded(context)
                    }

                    AnimatedContent(
                        targetState = uiState.screenMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "screen_mode_transition"
                    ) { mode ->
                        when (mode) {
                            ScreenMode.STAGE -> StageScreen(
                                uiState = uiState,
                                viewModel = viewModel
                            )

                            ScreenMode.RIG_EDITOR -> RigEditorScreen(
                                uiState = uiState,
                                onUpdateJoint = viewModel::updateDraftJoint,
                                onToggleRemoveBg = viewModel::setDraftRemoveBackground,
                                onAutoFit = viewModel::autoFitDraftRig,
                                onApply = viewModel::applyDraftRig,
                                onBack = viewModel::closeRigEditor
                            )
                        }
                    }
                }
            }
        }
    }
}
