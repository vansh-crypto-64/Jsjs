package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.NovaBlue
import com.example.ui.theme.StudioBgDeep
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioPanelDark
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.StudioViewModel

private enum class PortraitBottomPanel {
  TIMELINE,
  INSPECTOR,
  RENDER,
}

@Composable
fun Nova3DWorkspaceScreen(viewModel: StudioViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val cameraBasis = viewModel.computeCameraBasis(state)

  BoxWithConstraints(
    modifier =
      Modifier.fillMaxSize()
        .background(StudioBgDeep)
        .windowInsetsPadding(WindowInsets.safeDrawing)
  ) {
    val isWideStudio = maxWidth >= 560.dp
    val isCompactHeight = maxHeight < 430.dp

    Column(modifier = Modifier.fillMaxSize()) {
      // Top Navigation & Actions Bar (exact match to screenshot)
      Nova3DTopBar(
        activeMode = state.workspaceMode,
        canUndo = state.canUndo,
        canRedo = state.canRedo,
        isPlaying = state.isPlaying,
        compact = !isWideStudio,
        onSelectMode = viewModel::setWorkspaceMode,
        onUndo = viewModel::undo,
        onRedo = viewModel::redo,
        onTogglePlay = viewModel::togglePlayPause,
        onOpenSettings = viewModel::openSettingsModal,
        onDuplicateObject = viewModel::duplicateSelectedObject,
        onDeleteObject = viewModel::deleteSelectedObject,
        onToggleGrid = viewModel::toggleGrid,
      )

      if (isWideStudio) {
        // Exact 4-zone Nova3D Studio Layout from uploaded screenshot
        Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
          // Upper Row: Left Tool Rail + Center 3D Viewport + Right Scene/Transform Inspector
          Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LeftToolRail(
              activeTool = state.activeTool,
              onSelectTool = viewModel::selectTool,
              onAddPrimitive = viewModel::addPrimitive,
            )

            Viewport3D(
              state = state,
              cameraBasis = cameraBasis,
              onSelectCameraMode = viewModel::setCameraMode,
              onTapViewport = viewModel::handleViewportTap,
              onBeginDrag = viewModel::beginViewportGesture,
              onDragViewport = viewModel::handleViewportDrag,
              onZoom = viewModel::zoomCameraBy,
              onPan = viewModel::panCameraBy,
              onApplyExtrude = viewModel::applyExtrude,
              onApplyInset = viewModel::applyInset,
              onApplyBevel = viewModel::applyBevel,
              onApplyLoopCut = viewModel::applyLoopCut,
              onApplyBoolean = viewModel::applyBoolean,
              onApplyMirror = viewModel::applyMirror,
              onApplySmooth = viewModel::applyGlobalSmooth,
              onAutoRig = viewModel::autoRigSelected,
              onAddBone = viewModel::addBoneToSelected,
              onSelectBone = viewModel::selectBone,
              onRotateBone = viewModel::rotateActiveBone,
              onInsertKeyframe = viewModel::insertKeyframeAtCurrentFrame,
              onApplyUv = viewModel::applyUvProjection,
              onUpdateToolSettings = viewModel::updateToolSettings,
              onUpdateCameraFov = viewModel::updateSceneCameraFov,
              modifier = Modifier.weight(1f).fillMaxHeight(),
            )

            RightInspectorPanel(
              state = state,
              onSelectTab = viewModel::setInspectorTab,
              onSelectObject = viewModel::selectObject,
              onToggleVisibility = viewModel::toggleObjectVisibility,
              onDuplicateObject = viewModel::duplicateSelectedObject,
              onDeleteObject = viewModel::deleteSelectedObject,
              onUpdateTransform = { p, r, s -> viewModel.updateSelectedTransform(p, r, s) },
              onUpdateMaterial = viewModel::updateSelectedMaterial,
              onAutoRig = viewModel::autoRigSelected,
              onAddBone = viewModel::addBoneToSelected,
              onApplyUv = viewModel::applyUvProjection,
              onApplyExtrude = viewModel::applyExtrude,
              onApplyInset = viewModel::applyInset,
              onApplyBevel = viewModel::applyBevel,
              onApplyMirror = viewModel::applyMirror,
            )
          }

          // Lower Row: Bottom Timeline Dock + Bottom-Right Render Box (exact match to screenshot)
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .height(if (isCompactHeight) 146.dp else 172.dp)
          ) {
            TimelineDock(
              state = state,
              onSelectTab = viewModel::setTimelineTab,
              onSeekFrame = viewModel::seekToFrame,
              onTogglePlay = viewModel::togglePlayPause,
              onToggleLoop = viewModel::toggleLoop,
              onSelectSpeed = viewModel::setPlaybackSpeed,
              onToggleKeyframe = viewModel::toggleKeyframeAtCurrentFrame,
              modifier = Modifier.weight(1f).fillMaxHeight(),
            )

            RenderPanel(
              resolution = state.renderResolution,
              format = state.exportFormat,
              onSelectResolution = viewModel::setRenderResolution,
              onSelectFormat = viewModel::setExportFormat,
              onRenderClick = viewModel::openRenderModal,
              modifier = Modifier.fillMaxHeight(),
            )
          }
        }
      } else {
        // Adaptive Compact Portrait Mobile Layout
        var activeBottomPanel by remember { mutableStateOf(PortraitBottomPanel.TIMELINE) }

        CompactToolStrip(
          activeTool = state.activeTool,
          onSelectTool = viewModel::selectTool,
          onAddPrimitive = viewModel::addPrimitive,
        )

        Viewport3D(
          state = state,
          cameraBasis = cameraBasis,
          onSelectCameraMode = viewModel::setCameraMode,
          onTapViewport = viewModel::handleViewportTap,
          onBeginDrag = viewModel::beginViewportGesture,
          onDragViewport = viewModel::handleViewportDrag,
          onZoom = viewModel::zoomCameraBy,
          onPan = viewModel::panCameraBy,
          onApplyExtrude = viewModel::applyExtrude,
          onApplyInset = viewModel::applyInset,
          onApplyBevel = viewModel::applyBevel,
          onApplyLoopCut = viewModel::applyLoopCut,
          onApplyBoolean = viewModel::applyBoolean,
          onApplyMirror = viewModel::applyMirror,
          onApplySmooth = viewModel::applyGlobalSmooth,
          onAutoRig = viewModel::autoRigSelected,
          onAddBone = viewModel::addBoneToSelected,
          onSelectBone = viewModel::selectBone,
          onRotateBone = viewModel::rotateActiveBone,
          onInsertKeyframe = viewModel::insertKeyframeAtCurrentFrame,
          onApplyUv = viewModel::applyUvProjection,
          onUpdateToolSettings = viewModel::updateToolSettings,
          onUpdateCameraFov = viewModel::updateSceneCameraFov,
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )

        // Switcher bar for Portrait Bottom Dock: Timeline | Inspector | Render
        Row(
          modifier = Modifier.fillMaxWidth().background(StudioPanelDark),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          PortraitBottomPanel.entries.forEach { panel ->
            val selected = panel == activeBottomPanel
            Box(
              modifier =
                Modifier.weight(1f)
                  .clickable { activeBottomPanel = panel }
                  .background(if (selected) NovaBlue.copy(alpha = 0.2f) else StudioPanelDark)
                  .padding(vertical = 8.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text =
                  when (panel) {
                    PortraitBottomPanel.TIMELINE -> "Timeline"
                    PortraitBottomPanel.INSPECTOR -> "Scene / Props"
                    PortraitBottomPanel.RENDER -> "Render"
                  },
                style =
                  MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                  ),
                color = if (selected) Color.White else TextSecondary,
              )
            }
          }
        }

        Box(modifier = Modifier.fillMaxWidth().height(230.dp)) {
          when (activeBottomPanel) {
            PortraitBottomPanel.TIMELINE ->
              TimelineDock(
                state = state,
                onSelectTab = viewModel::setTimelineTab,
                onSeekFrame = viewModel::seekToFrame,
                onTogglePlay = viewModel::togglePlayPause,
                onToggleLoop = viewModel::toggleLoop,
                onSelectSpeed = viewModel::setPlaybackSpeed,
                onToggleKeyframe = viewModel::toggleKeyframeAtCurrentFrame,
                modifier = Modifier.fillMaxSize(),
              )
            PortraitBottomPanel.INSPECTOR ->
              RightInspectorPanel(
                state = state,
                onSelectTab = viewModel::setInspectorTab,
                onSelectObject = viewModel::selectObject,
                onToggleVisibility = viewModel::toggleObjectVisibility,
                onDuplicateObject = viewModel::duplicateSelectedObject,
                onDeleteObject = viewModel::deleteSelectedObject,
                onUpdateTransform = { p, r, s -> viewModel.updateSelectedTransform(p, r, s) },
                onUpdateMaterial = viewModel::updateSelectedMaterial,
                onAutoRig = viewModel::autoRigSelected,
                onAddBone = viewModel::addBoneToSelected,
                onApplyUv = viewModel::applyUvProjection,
                onApplyExtrude = viewModel::applyExtrude,
                onApplyInset = viewModel::applyInset,
                onApplyBevel = viewModel::applyBevel,
                onApplyMirror = viewModel::applyMirror,
                modifier = Modifier.fillMaxSize(),
              )
            PortraitBottomPanel.RENDER ->
              RenderPanel(
                resolution = state.renderResolution,
                format = state.exportFormat,
                onSelectResolution = viewModel::setRenderResolution,
                onSelectFormat = viewModel::setExportFormat,
                onRenderClick = viewModel::openRenderModal,
                modifier = Modifier.fillMaxSize(),
              )
          }
        }
      }
    }

    StudioModals(
      state = state,
      onCloseRender = viewModel::closeRenderModal,
      onCloseExport = viewModel::closeExportModal,
      onCloseSettings = viewModel::closeSettingsModal,
      onToggleGrid = viewModel::toggleGrid,
      onToggleGizmos = viewModel::toggleGizmos,
      onToggleBones = viewModel::toggleBonesOverlay,
      onGenerateObjText = viewModel::generateObjExport,
    )
  }
}
