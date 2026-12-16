package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BorderStyle
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AddPrimitiveType
import com.example.model.StudioTool
import com.example.ui.theme.NovaBlue
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioPanelDark
import com.example.ui.theme.StudioPanelMid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LeftToolRail(
  activeTool: StudioTool,
  onSelectTool: (StudioTool) -> Unit,
  onAddPrimitive: (AddPrimitiveType) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .width(126.dp)
        .fillMaxHeight()
        .background(StudioPanelDark)
        .border(width = 1.dp, color = StudioBorder)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 6.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    // Primary Transform Tools (top section matching screenshot)
    val primaryTools =
      listOf(
        StudioTool.SELECT,
        StudioTool.MOVE,
        StudioTool.ROTATE,
        StudioTool.SCALE,
        StudioTool.TRANSFORM,
      )
    primaryTools.forEach { tool ->
      ToolRailRow(
        tool = tool,
        selected = tool == activeTool,
        onClick = { onSelectTool(tool) },
      )
    }

    HorizontalDivider(color = StudioBorderSubtle, modifier = Modifier.padding(vertical = 5.dp))

    // + Add Section (matching screenshot)
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Add,
        contentDescription = null,
        tint = TextPrimary,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = stringResource(R.string.section_add),
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = TextPrimary,
      )
    }

    AddPrimitiveType.entries.forEach { primitive ->
      AddPrimitiveRow(
        primitive = primitive,
        onClick = { onAddPrimitive(primitive) },
      )
    }

    HorizontalDivider(color = StudioBorderSubtle, modifier = Modifier.padding(vertical = 5.dp))

    // Mesh Modeling Tools
    SectionLabel("Mesh Edit")
    listOf(
      StudioTool.EXTRUDE,
      StudioTool.INSET,
      StudioTool.BEVEL,
      StudioTool.LOOP_CUT,
      StudioTool.BOOLEAN,
      StudioTool.MIRROR,
    ).forEach { tool ->
      ToolRailRow(
        tool = tool,
        selected = tool == activeTool,
        onClick = { onSelectTool(tool) },
      )
    }

    HorizontalDivider(color = StudioBorderSubtle, modifier = Modifier.padding(vertical = 5.dp))

    // Sculpt Tools
    SectionLabel("Sculpt")
    listOf(
      StudioTool.SCULPT,
      StudioTool.SMOOTH,
      StudioTool.GRAB,
    ).forEach { tool ->
      ToolRailRow(
        tool = tool,
        selected = tool == activeTool,
        onClick = { onSelectTool(tool) },
      )
    }

    HorizontalDivider(color = StudioBorderSubtle, modifier = Modifier.padding(vertical = 5.dp))

    // Rigging & Animation Tools
    SectionLabel("Rig & Anim")
    listOf(
      StudioTool.RIGGING,
      StudioTool.BONE_TOOL,
      StudioTool.KEYFRAME,
    ).forEach { tool ->
      ToolRailRow(
        tool = tool,
        selected = tool == activeTool,
        onClick = { onSelectTool(tool) },
      )
    }

    HorizontalDivider(color = StudioBorderSubtle, modifier = Modifier.padding(vertical = 5.dp))

    // UV, Paint, Material & Camera
    SectionLabel("LookDev & Cam")
    listOf(
      StudioTool.UV_MAPPING,
      StudioTool.TEXTURE_PAINT,
      StudioTool.MATERIAL_EDITOR,
      StudioTool.CAMERA_TOOL,
    ).forEach { tool ->
      ToolRailRow(
        tool = tool,
        selected = tool == activeTool,
        onClick = { onSelectTool(tool) },
      )
    }

    Spacer(modifier = Modifier.height(12.dp))
  }
}

/** Compact horizontal tool strip used on narrow portrait phones so every tool stays reachable. */
@Composable
fun CompactToolStrip(
  activeTool: StudioTool,
  onSelectTool: (StudioTool) -> Unit,
  onAddPrimitive: (AddPrimitiveType) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .background(StudioPanelDark)
        .border(width = 1.dp, color = StudioBorder)
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 8.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    StudioTool.entries.forEach { tool ->
      val selected = tool == activeTool
      Row(
        modifier =
          Modifier.clip(RoundedCornerShape(6.dp))
            .background(if (selected) NovaBlue else StudioPanelMid)
            .border(1.dp, if (selected) NovaBlue else StudioBorderSubtle, RoundedCornerShape(6.dp))
            .clickable { onSelectTool(tool) }
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag("tool_${tool.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = toolIcon(tool),
          contentDescription = tool.label,
          tint = if (selected) Color.White else TextSecondary,
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
          text = tool.label,
          style = MaterialTheme.typography.bodySmall,
          color = if (selected) Color.White else TextPrimary,
        )
      }
    }
    AddPrimitiveType.entries.forEach { prim ->
      Row(
        modifier =
          Modifier.clip(RoundedCornerShape(6.dp))
            .background(StudioPanelMid)
            .border(1.dp, StudioBorderSubtle, RoundedCornerShape(6.dp))
            .clickable { onAddPrimitive(prim) }
            .padding(horizontal = 9.dp, vertical = 7.dp)
            .testTag("add_${prim.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = null,
          tint = NovaBlue,
          modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(text = prim.label, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
      }
    }
  }
}

@Composable
private fun SectionLabel(text: String) {
  Text(
    text = text.uppercase(),
    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.7.sp),
    color = TextMuted,
    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
  )
}

@Composable
private fun ToolRailRow(
  tool: StudioTool,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(6.dp))
        .background(if (selected) NovaBlue else Color.Transparent)
        .clickable(onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 6.dp)
        .testTag("tool_${tool.name.lowercase()}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = toolIcon(tool),
      contentDescription = tool.label,
      tint = if (selected) Color.White else TextSecondary,
      modifier = Modifier.size(16.dp),
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = tool.label,
      style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
      color = if (selected) Color.White else TextPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun AddPrimitiveRow(
  primitive: AddPrimitiveType,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(6.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 5.dp)
        .testTag("add_${primitive.name.lowercase()}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = primitiveIcon(primitive),
      contentDescription = "Add ${primitive.label}",
      tint = TextSecondary,
      modifier = Modifier.size(15.dp),
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = primitive.label,
      style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
      color = TextPrimary,
      maxLines = 1,
    )
  }
}

fun toolIcon(tool: StudioTool): ImageVector =
  when (tool) {
    StudioTool.SELECT -> Icons.Rounded.NearMe
    StudioTool.MOVE -> Icons.Rounded.OpenWith
    StudioTool.ROTATE -> Icons.Rounded.Refresh
    StudioTool.SCALE -> Icons.Rounded.AspectRatio
    StudioTool.TRANSFORM -> Icons.Rounded.ViewInAr
    StudioTool.EXTRUDE -> Icons.Rounded.Layers
    StudioTool.INSET -> Icons.Rounded.BorderStyle
    StudioTool.BEVEL -> Icons.Rounded.RoundedCorner
    StudioTool.LOOP_CUT -> Icons.Rounded.ContentCut
    StudioTool.BOOLEAN -> Icons.Rounded.CallSplit
    StudioTool.MIRROR -> Icons.Rounded.Flip
    StudioTool.SCULPT -> Icons.Rounded.AutoFixHigh
    StudioTool.SMOOTH -> Icons.Rounded.BlurOn
    StudioTool.GRAB -> Icons.Rounded.PanTool
    StudioTool.RIGGING -> Icons.Rounded.AccessibilityNew
    StudioTool.BONE_TOOL -> Icons.Rounded.Gesture
    StudioTool.KEYFRAME -> Icons.Rounded.Diamond
    StudioTool.UV_MAPPING -> Icons.Rounded.GridOn
    StudioTool.TEXTURE_PAINT -> Icons.Rounded.Brush
    StudioTool.MATERIAL_EDITOR -> Icons.Rounded.ColorLens
    StudioTool.CAMERA_TOOL -> Icons.Rounded.PhotoCamera
  }

fun primitiveIcon(primitive: AddPrimitiveType): ImageVector =
  when (primitive) {
    AddPrimitiveType.CUBE -> Icons.Rounded.ViewInAr
    AddPrimitiveType.SPHERE -> Icons.Rounded.Circle
    AddPrimitiveType.CYLINDER -> Icons.Rounded.Tune
    AddPrimitiveType.PLANE -> Icons.Rounded.CropSquare
    AddPrimitiveType.LIGHT -> Icons.Rounded.WbSunny
    AddPrimitiveType.CAMERA -> Icons.Rounded.PhotoCamera
  }
