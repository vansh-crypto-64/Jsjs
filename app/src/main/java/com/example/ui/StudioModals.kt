package com.example.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NovaBlue
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.StudioBgDeep
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioPanelMid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.StudioUiState

@Composable
fun StudioModals(
  state: StudioUiState,
  onCloseRender: () -> Unit,
  onCloseExport: () -> Unit,
  onCloseSettings: () -> Unit,
  onToggleGrid: () -> Unit,
  onToggleGizmos: () -> Unit,
  onToggleBones: () -> Unit,
  onGenerateObjText: () -> String,
) {
  val context = LocalContext.current

  if (state.showRenderModal) {
    AlertDialog(
      onDismissRequest = onCloseRender,
      containerColor = StudioPanelMid,
      title = {
        Text(
          text = if (state.isRendering) "Rendering Scene..." else "Render Complete",
          color = TextPrimary,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "${state.renderResolution.width} × ${state.renderResolution.height} • ${state.exportFormat.label} • Frame ${state.currentFrame}/${state.totalFrames}",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
          LinearProgressIndicator(
            progress = { state.renderProgress },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            color = NovaBlue,
            trackColor = StudioBgDeep,
          )
          if (!state.isRendering) {
            Text(
              text = "All ${state.objects.count { it.visible }} visible scene objects, lighting, and keyframe transforms evaluated successfully.",
              style = MaterialTheme.typography.bodySmall,
              color = NovaCyan,
            )
          }
        }
      },
      confirmButton = {
        if (!state.isRendering) {
          Button(
            onClick = {
              val objText = onGenerateObjText()
              val shareIntent =
                Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_SUBJECT, "Nova3D Render & Scene (${state.renderResolution.label})")
                  putExtra(Intent.EXTRA_TEXT, objText.take(4000))
                }
              context.startActivity(Intent.createChooser(shareIntent, "Share Rendered Scene"))
              onCloseRender()
            },
            colors = ButtonDefaults.buttonColors(containerColor = NovaBlue),
          ) {
            Text("Share Scene", color = Color.White)
          }
        }
      },
      dismissButton = {
        TextButton(onClick = onCloseRender) {
          Text(if (state.isRendering) "Cancel" else "Close", color = TextSecondary)
        }
      },
    )
  }

  if (state.showExportModal) {
    val objPreview = remember(state.objects) { onGenerateObjText() }
    AlertDialog(
      onDismissRequest = onCloseExport,
      containerColor = StudioPanelMid,
      title = { Text("Export 3D Scene (OBJ)", color = TextPrimary) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Wavefront .OBJ geometry for ${state.objects.count { it.visible }} visible objects:",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
          Text(
            text = objPreview.lines().take(18).joinToString("\n"),
            style = MaterialTheme.typography.labelSmall,
            color = NovaCyan,
            modifier =
              Modifier.fillMaxWidth()
                .height(150.dp)
                .background(StudioBgDeep, RoundedCornerShape(6.dp))
                .border(1.dp, StudioBorder, RoundedCornerShape(6.dp))
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
                .padding(8.dp),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val shareIntent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "nova3d_scene.obj")
                putExtra(Intent.EXTRA_TEXT, objPreview)
              }
            context.startActivity(Intent.createChooser(shareIntent, "Export Wavefront .OBJ"))
            onCloseExport()
          },
          colors = ButtonDefaults.buttonColors(containerColor = NovaBlue),
        ) {
          Text("Share .OBJ", color = Color.White)
        }
      },
      dismissButton = {
        TextButton(onClick = onCloseExport) {
          Text("Close", color = TextSecondary)
        }
      },
    )
  }

  if (state.showSettingsModal) {
    AlertDialog(
      onDismissRequest = onCloseSettings,
      containerColor = StudioPanelMid,
      title = { Text("Nova3D Studio Settings", color = TextPrimary) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SettingSwitchRow("Show Viewport Grid & Axes", state.showGrid, onToggleGrid)
          SettingSwitchRow("Show 3D Transform Gizmos", state.showGizmos, onToggleGizmos)
          SettingSwitchRow("Show Rigging Bones Overlay", state.toolSettings.showBonesOverlay, onToggleBones)
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Gestures: Drag to orbit or sculpt/transform • Pinch to zoom • Two-finger drag to pan • Tap to select.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }
      },
      confirmButton = {
        TextButton(onClick = onCloseSettings) {
          Text("Done", color = NovaBlue)
        }
      },
    )
  }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onToggle: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    Switch(
      checked = checked,
      onCheckedChange = { onToggle() },
      colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NovaBlue),
    )
  }
}
