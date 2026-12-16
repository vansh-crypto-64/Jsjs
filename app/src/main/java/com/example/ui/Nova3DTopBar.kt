package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.WorkspaceMode
import com.example.ui.theme.NovaBlue
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioPanelDark
import com.example.ui.theme.StudioPanelMid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun Nova3DTopBar(
  activeMode: WorkspaceMode,
  canUndo: Boolean,
  canRedo: Boolean,
  isPlaying: Boolean,
  compact: Boolean,
  onSelectMode: (WorkspaceMode) -> Unit,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onTogglePlay: () -> Unit,
  onOpenSettings: () -> Unit,
  onDuplicateObject: () -> Unit,
  onDeleteObject: () -> Unit,
  onToggleGrid: () -> Unit,
) {
  var showMoreMenu by remember { mutableStateOf(false) }

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .height(48.dp)
        .background(StudioPanelDark)
        .border(width = 1.dp, color = StudioBorder)
        .padding(horizontal = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Brand logo + Nova3D title
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(end = 12.dp),
    ) {
      Nova3DCrystalBadge(modifier = Modifier.size(26.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
        color = TextPrimary,
      )
    }

    // Workspace mode tabs: Model | Animate | Render | Export
    Row(
      modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      WorkspaceMode.entries.forEach { mode ->
        val selected = mode == activeMode
        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(6.dp))
              .background(if (selected) NovaBlue else StudioPanelMid)
              .border(
                width = 1.dp,
                color = if (selected) NovaBlue else StudioBorder,
                shape = RoundedCornerShape(6.dp),
              )
              .clickable { onSelectMode(mode) }
              .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = 6.dp)
              .testTag("workspace_${mode.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = mode.label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) Color.White else TextSecondary,
            maxLines = 1,
          )
        }
      }
    }

    // Right actions: Undo, Redo, Play, Settings, More
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      IconButton(
        onClick = onUndo,
        enabled = canUndo,
        modifier = Modifier.size(36.dp).testTag("undo_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.Undo,
          contentDescription = stringResource(R.string.cd_undo),
          tint = if (canUndo) TextPrimary else TextSecondary.copy(alpha = 0.35f),
          modifier = Modifier.size(19.dp),
        )
      }
      IconButton(
        onClick = onRedo,
        enabled = canRedo,
        modifier = Modifier.size(36.dp).testTag("redo_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.Redo,
          contentDescription = stringResource(R.string.cd_redo),
          tint = if (canRedo) TextPrimary else TextSecondary.copy(alpha = 0.35f),
          modifier = Modifier.size(19.dp),
        )
      }
      IconButton(
        onClick = onTogglePlay,
        modifier = Modifier.size(36.dp).testTag("topbar_play_button"),
      ) {
        Icon(
          imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          contentDescription = stringResource(R.string.cd_play_pause),
          tint = if (isPlaying) NovaCyan else TextPrimary,
          modifier = Modifier.size(21.dp),
        )
      }
      IconButton(
        onClick = onOpenSettings,
        modifier = Modifier.size(36.dp).testTag("settings_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Settings,
          contentDescription = stringResource(R.string.cd_settings),
          tint = TextPrimary,
          modifier = Modifier.size(19.dp),
        )
      }
      Box {
        IconButton(
          onClick = { showMoreMenu = true },
          modifier = Modifier.size(36.dp).testTag("more_menu_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = stringResource(R.string.cd_more_options),
            tint = TextPrimary,
            modifier = Modifier.size(19.dp),
          )
        }
        DropdownMenu(
          expanded = showMoreMenu,
          onDismissRequest = { showMoreMenu = false },
          modifier = Modifier.background(StudioPanelMid),
        ) {
          DropdownMenuItem(
            text = { Text("Duplicate Selected", color = TextPrimary) },
            onClick = {
              showMoreMenu = false
              onDuplicateObject()
            },
          )
          DropdownMenuItem(
            text = { Text("Delete Selected", color = TextPrimary) },
            onClick = {
              showMoreMenu = false
              onDeleteObject()
            },
          )
          DropdownMenuItem(
            text = { Text("Toggle Viewport Grid", color = TextPrimary) },
            onClick = {
              showMoreMenu = false
              onToggleGrid()
            },
          )
        }
      }
    }
  }
}

@Composable
private fun Nova3DCrystalBadge(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    val top = Offset(cx, h * 0.06f)
    val leftTop = Offset(w * 0.12f, h * 0.28f)
    val rightTop = Offset(w * 0.88f, h * 0.28f)
    val leftBot = Offset(w * 0.12f, h * 0.72f)
    val rightBot = Offset(w * 0.88f, h * 0.72f)
    val bottom = Offset(cx, h * 0.94f)
    val center = Offset(cx, cy)

    val topFace =
      Path().apply {
        moveTo(top.x, top.y)
        lineTo(rightTop.x, rightTop.y)
        lineTo(center.x, center.y)
        lineTo(leftTop.x, leftTop.y)
        close()
      }
    val leftFace =
      Path().apply {
        moveTo(leftTop.x, leftTop.y)
        lineTo(center.x, center.y)
        lineTo(bottom.x, bottom.y)
        lineTo(leftBot.x, leftBot.y)
        close()
      }
    val rightFace =
      Path().apply {
        moveTo(rightTop.x, rightTop.y)
        lineTo(rightBot.x, rightBot.y)
        lineTo(bottom.x, bottom.y)
        lineTo(center.x, center.y)
        close()
      }

    drawPath(topFace, Brush.linearGradient(listOf(NovaCyan, NovaBlue)))
    drawPath(leftFace, Color(0xFF1D4ED8))
    drawPath(rightFace, Color(0xFF3B82F6))
    drawLine(Color.White.copy(alpha = 0.65f), top, center, strokeWidth = 1.5f)
    drawLine(Color.White.copy(alpha = 0.45f), leftTop, center, strokeWidth = 1.2f)
    drawLine(Color.White.copy(alpha = 0.6f), rightTop, center, strokeWidth = 1.2f)
  }
}
