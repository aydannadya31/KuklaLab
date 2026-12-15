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
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.RigEditorScreen
import com.example.ui.ScreenMode
import com.example.ui.StageScreen
import com.example.ui.StudioViewModel
import com.example.ui.theme.KuklaLabTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            KuklaLabTheme {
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
                            physicsEngine = viewModel.physicsEngine,
                            onPickPhotoUri = { uri -> viewModel.loadGalleryPhoto(context, uri) },
                            onOpenRigEditor = viewModel::openRigEditor,
                            onShareFrame = { viewModel.shareCurrentFrame(context) },
                            onSelectStyle = viewModel::selectAnimationStyle,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onToggleSkeleton = viewModel::toggleShowSkeleton,
                            onShowControlsSheet = viewModel::setShowControlsSheet,
                            onSelectDemo = { demo -> viewModel.loadDemoCharacter(context, demo) },
                            onSelectTheme = viewModel::setStageTheme,
                            onGravityChange = viewModel::setGravityScale,
                            onSpeedChange = viewModel::setSpeedMultiplier,
                            onBouncinessChange = viewModel::setBounciness,
                            onTiltGravityChange = viewModel::setUseTiltGravity,
                            onShowSkeletonChange = viewModel::setShowSkeleton,
                            onAddCustomPose = viewModel::addCustomKeyframe,
                            onTogglePoseCapture = viewModel::togglePoseCaptureMode,
                            onClearCustomPoses = viewModel::clearCustomKeyframes,
                            onClearStatusMessage = viewModel::clearStatusMessage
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
