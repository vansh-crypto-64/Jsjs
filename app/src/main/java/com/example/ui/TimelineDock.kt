package com.example.ui

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.TimelineDockTab
import com.example.ui.theme.AxisBlue
import com.example.ui.theme.AxisGreen
import com.example.ui.theme.AxisRed
import com.example.ui.theme.KeyframeBlue
import com.example.ui.theme.NovaBlue
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.StudioBgDeep
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioPanelDark
import com.example.ui.theme.StudioPanelMid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.StudioUiState
import kotlin.math.roundToInt

@Composable
fun TimelineDock(
  state: StudioUiState,
  onSelectTab: (TimelineDockTab) -> Unit,
  onSeekFrame: (Int) -> Unit,
  onTogglePlay: () -> Unit,
  onToggleLoop: () -> Unit,
  onSelectSpeed: (Float) -> Unit,
  onToggleKeyframe: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showSpeedMenu by remember { mutableStateOf(false) }

  Column(
    modifier =
      modifier
        .background(StudioPanelDark)
        .border(1.dp, StudioBorder)
  ) {
    // Top Timeline Header Row (Tabs + Transport Controls)
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .height(38.dp)
          .background(StudioPanelDark)
          .padding(horizontal = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Tabs: Timeline | Dope Sheet | Graph Editor
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TimelineDockTab.entries.forEach { tab ->
          val active = tab == state.timelineTab
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(5.dp))
                .background(if (active) NovaBlue else StudioPanelMid)
                .border(1.dp, if (active) NovaBlue else StudioBorderSubtle, RoundedCornerShape(5.dp))
                .clickable { onSelectTab(tab) }
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .testTag("timeline_tab_${tab.name.lowercase()}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = tab.label,
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
              color = if (active) Color.White else TextSecondary,
            )
          }
        }
      }

      Spacer(Modifier.weight(1f))

      // Transport Controls: |<  >  >|  >>|  0 / 250  Loop  1.0x v
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        IconButton(onClick = { onSeekFrame(0) }, modifier = Modifier.size(28.dp)) {
          Icon(Icons.Rounded.SkipPrevious, contentDescription = "Start frame", tint = TextPrimary, modifier = Modifier.size(16.dp))
        }
        IconButton(
          onClick = onTogglePlay,
          modifier = Modifier.size(28.dp).testTag("timeline_play_button"),
        ) {
          Icon(
            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(R.string.cd_play_pause),
            tint = if (state.isPlaying) NovaCyan else TextPrimary,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(onClick = { onSeekFrame(state.currentFrame + 1) }, modifier = Modifier.size(28.dp)) {
          Icon(Icons.Rounded.FastForward, contentDescription = "Next frame", tint = TextPrimary, modifier = Modifier.size(15.dp))
        }
        IconButton(onClick = { onSeekFrame(state.totalFrames) }, modifier = Modifier.size(28.dp)) {
          Icon(Icons.Rounded.SkipNext, contentDescription = "End frame", tint = TextPrimary, modifier = Modifier.size(16.dp))
        }

        Spacer(Modifier.width(6.dp))
        Text(
          text = "${state.currentFrame} / ${state.totalFrames}",
          style = MaterialTheme.typography.labelMedium,
          color = TextPrimary,
          modifier = Modifier.testTag("timeline_frame_counter"),
        )
        Spacer(Modifier.width(8.dp))

        IconButton(onClick = onToggleLoop, modifier = Modifier.size(28.dp)) {
          Icon(
            Icons.Rounded.Repeat,
            contentDescription = stringResource(R.string.cd_loop_playback),
            tint = if (state.isLooping) NovaCyan else TextMuted,
            modifier = Modifier.size(16.dp),
          )
        }

        Box {
          Row(
            modifier =
              Modifier.clip(RoundedCornerShape(4.dp))
                .background(StudioPanelMid)
                .border(1.dp, StudioBorderSubtle, RoundedCornerShape(4.dp))
                .clickable { showSpeedMenu = true }
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("${state.playbackSpeed}x", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
          }
          DropdownMenu(
            expanded = showSpeedMenu,
            onDismissRequest = { showSpeedMenu = false },
            modifier = Modifier.background(StudioPanelMid),
          ) {
            listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { spd ->
              DropdownMenuItem(
                text = { Text("${spd}x", color = TextPrimary) },
                onClick = {
                  showSpeedMenu = false
                  onSelectSpeed(spd)
                },
              )
            }
          }
        }
      }
    }

    HorizontalDivider(color = StudioBorder)

    // Dock Content Area
    when (state.timelineTab) {
      TimelineDockTab.TIMELINE ->
        TimelineTrackView(
          state = state,
          onSeekFrame = onSeekFrame,
          onToggleKeyframe = onToggleKeyframe,
          modifier = Modifier.fillMaxSize(),
        )
      TimelineDockTab.DOPE_SHEET ->
        DopeSheetView(
          state = state,
          onSeekFrame = onSeekFrame,
          modifier = Modifier.fillMaxSize(),
        )
      TimelineDockTab.GRAPH_EDITOR ->
        GraphEditorView(
          state = state,
          onSeekFrame = onSeekFrame,
          modifier = Modifier.fillMaxSize(),
        )
    }
  }
}

@Composable
private fun TimelineTrackView(
  state: StudioUiState,
  onSeekFrame: (Int) -> Unit,
  onToggleKeyframe: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val selected = state.selectedObject
  val keyframeFrames = selected?.keyframes?.map { it.frame } ?: emptyList()
  val hasKeyframeHere = state.currentFrame in keyframeFrames

  Row(modifier = modifier.background(StudioBgDeep)) {
    // Left Track Hierarchy (matching screenshot: Player -> Position / Rotation / Scale)
    Column(
      modifier =
        Modifier.width(152.dp)
          .fillMaxHeight()
          .background(StudioPanelDark)
          .border(1.dp, StudioBorderSubtle)
          .padding(horizontal = 6.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Visibility, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(5.dp))
        Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(5.dp))
        Text(
          text = selected?.name ?: "None",
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
          color = TextPrimary,
          maxLines = 1,
        )
      }
      listOf("Position", "Rotation", "Scale").forEach { channel ->
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clickable(onClick = onToggleKeyframe)
              .padding(start = 18.dp, end = 4.dp, top = 3.dp, bottom = 3.dp)
              .testTag("keyframe_channel_${channel.lowercase()}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(channel, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
          Icon(
            imageVector = Icons.Rounded.Diamond,
            contentDescription = stringResource(R.string.cd_keyframe_toggle),
            tint = if (hasKeyframeHere) KeyframeBlue else TextPrimary,
            modifier = Modifier.size(11.dp),
          )
        }
      }
    }

    // Right Scrubbable Ruler + Keyframe Diamond Lanes
    Box(
      modifier =
        Modifier.weight(1f)
          .fillMaxHeight()
          .pointerInput(state.totalFrames) {
            detectTapGestures { offset ->
              val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
              onSeekFrame((ratio * state.totalFrames).roundToInt())
            }
          }
          .pointerInput(state.totalFrames) {
            detectDragGestures { change, _ ->
              change.consume()
              val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
              onSeekFrame((ratio * state.totalFrames).roundToInt())
            }
          }
          .testTag("timeline_scrubber_canvas")
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val rulerH = 24f
        val textPaint =
          Paint().apply {
            isAntiAlias = true
            color = TextSecondary.toArgb()
            textSize = 21f
          }

        // Ruler bar & ticks 0..250
        drawRect(StudioPanelDark, size = androidx.compose.ui.geometry.Size(w, rulerH))
        val step = 10
        for (f in 0..state.totalFrames step step) {
          val x = (f.toFloat() / state.totalFrames) * w
          val isMajor = f % 50 == 0
          drawLine(
            color = if (isMajor) TextSecondary else StudioBorder,
            start = Offset(x, if (isMajor) 14f else 18f),
            end = Offset(x, rulerH),
            strokeWidth = 1f,
          )
          if (isMajor) {
            drawContext.canvas.nativeCanvas.drawText(
              f.toString(),
              (x + 3f).coerceAtMost(w - 30f),
              13f,
              textPaint,
            )
          }
        }

        // 3 Track Lanes
        val laneH = (h - rulerH) / 3f
        for (row in 0 until 3) {
          val yMid = rulerH + laneH * row + laneH * 0.5f
          drawLine(
            color = StudioBorderSubtle,
            start = Offset(0f, rulerH + laneH * (row + 1)),
            end = Offset(w, rulerH + laneH * (row + 1)),
            strokeWidth = 1f,
          )
          // Blue Keyframe diamonds
          keyframeFrames.forEach { kf ->
            val x = (kf.toFloat() / state.totalFrames) * w
            val r = 5.5f
            val diamond =
              Path().apply {
                moveTo(x, yMid - r)
                lineTo(x + r, yMid)
                lineTo(x, yMid + r)
                lineTo(x - r, yMid)
                close()
              }
            drawPath(diamond, KeyframeBlue)
            drawCircle(Color.White.copy(alpha = 0.8f), radius = 1.6f, center = Offset(x, yMid))
          }
        }

        // Active Playhead Line
        val playX = (state.currentFrame.toFloat() / state.totalFrames) * w
        drawLine(NovaBlue, Offset(playX, 0f), Offset(playX, h), strokeWidth = 2.2f)
        drawCircle(NovaBlue, radius = 4f, center = Offset(playX, 6f))
      }
    }
  }
}

@Composable
private fun DopeSheetView(
  state: StudioUiState,
  onSeekFrame: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .background(StudioBgDeep)
        .verticalScroll(rememberScrollState())
        .padding(8.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    state.objects.forEach { obj ->
      Row(
        modifier = Modifier.fillMaxWidth().height(24.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = obj.name,
          style = MaterialTheme.typography.bodySmall,
          color = if (obj.id == state.selectedObjectId) NovaCyan else TextPrimary,
          modifier = Modifier.width(110.dp),
        )
        Canvas(
          modifier =
            Modifier.weight(1f)
              .fillMaxHeight()
              .background(StudioPanelMid, RoundedCornerShape(4.dp))
              .pointerInput(state.totalFrames) {
                detectTapGestures { off ->
                  onSeekFrame(((off.x / size.width) * state.totalFrames).roundToInt())
                }
              }
        ) {
          val playX = (state.currentFrame.toFloat() / state.totalFrames) * size.width
          drawLine(NovaBlue, Offset(playX, 0f), Offset(playX, size.height), 2f)
          obj.keyframes.forEach { kf ->
            val x = (kf.frame.toFloat() / state.totalFrames) * size.width
            val cy = size.height * 0.5f
            val r = 5f
            val p =
              Path().apply {
                moveTo(x, cy - r)
                lineTo(x + r, cy)
                lineTo(x, cy + r)
                lineTo(x - r, cy)
                close()
              }
            drawPath(p, KeyframeBlue)
          }
        }
      }
    }
  }
}

@Composable
private fun GraphEditorView(
  state: StudioUiState,
  onSeekFrame: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val selected = state.selectedObject
  Box(
    modifier =
      modifier
        .background(StudioBgDeep)
        .pointerInput(state.totalFrames) {
          detectTapGestures { off ->
            onSeekFrame(((off.x / size.width) * state.totalFrames).roundToInt())
          }
        }
        .padding(6.dp)
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      // Center zero line
      drawLine(StudioBorder, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1f)

      if (selected != null) {
        val sampleCount = 50
        val paths = listOf(Path(), Path(), Path())
        val colors = listOf(AxisRed, AxisGreen, AxisBlue)
        for (i in 0..sampleCount) {
          val frame = (i * state.totalFrames) / sampleCount
          val (pos, _, _) = selected.evaluatedTransformAt(frame)
          val x = (frame.toFloat() / state.totalFrames) * w
          val ys =
            listOf(
              h * 0.5f - (pos.x * h * 0.18f),
              h * 0.5f - (pos.y * h * 0.18f),
              h * 0.5f - (pos.z * h * 0.18f),
            )
          ys.forEachIndexed { idx, y ->
            val clampedY = y.coerceIn(4f, h - 4f)
            if (i == 0) paths[idx].moveTo(x, clampedY) else paths[idx].lineTo(x, clampedY)
          }
        }
        paths.forEachIndexed { idx, p ->
          drawPath(p, colors[idx], style = Stroke(width = 2.2f))
        }
      }
      val playX = (state.currentFrame.toFloat() / state.totalFrames) * w
      drawLine(NovaBlue, Offset(playX, 0f), Offset(playX, h), 2f)
    }
    Text(
      text = "F-Curve: ${selected?.name ?: "None"} Position (X/Y/Z)",
      style = MaterialTheme.typography.labelSmall,
      color = TextSecondary,
      modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
    )
  }
}
