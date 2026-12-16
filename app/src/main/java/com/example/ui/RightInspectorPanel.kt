package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.Vec3
import com.example.model.InspectorTab
import com.example.model.MaterialProps
import com.example.model.SceneObject
import com.example.model.SceneObjectType
import com.example.model.ShadingMode
import com.example.model.UvProjectionMode
import com.example.ui.theme.AxisBlue
import com.example.ui.theme.AxisGreen
import com.example.ui.theme.AxisRed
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

@Composable
fun RightInspectorPanel(
  state: StudioUiState,
  onSelectTab: (InspectorTab) -> Unit,
  onSelectObject: (String) -> Unit,
  onToggleVisibility: (String) -> Unit,
  onDuplicateObject: () -> Unit,
  onDeleteObject: () -> Unit,
  onUpdateTransform: (Vec3?, Vec3?, Vec3?) -> Unit,
  onUpdateMaterial: ((MaterialProps) -> MaterialProps) -> Unit,
  onAutoRig: () -> Unit,
  onAddBone: () -> Unit,
  onApplyUv: (UvProjectionMode) -> Unit,
  onApplyExtrude: () -> Unit,
  onApplyInset: () -> Unit,
  onApplyBevel: () -> Unit,
  onApplyMirror: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .width(236.dp)
        .fillMaxHeight()
        .background(StudioPanelDark)
        .border(1.dp, StudioBorder)
  ) {
    // Top Inspector Tabs: Scene | Object | Material
    Row(
      modifier = Modifier.fillMaxWidth().background(StudioPanelDark).padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      InspectorTab.entries.forEach { tab ->
        val selected = tab == state.inspectorTab
        Column(
          modifier =
            Modifier.weight(1f)
              .clickable { onSelectTab(tab) }
              .padding(top = 8.dp)
              .testTag("inspector_tab_${tab.name.lowercase()}"),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = tab.label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
            color = if (selected) TextPrimary else TextSecondary,
          )
          Spacer(Modifier.height(6.dp))
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(2.dp)
                .background(if (selected) NovaBlue else Color.Transparent)
          )
        }
      }
    }
    HorizontalDivider(color = StudioBorder)

    when (state.inspectorTab) {
      InspectorTab.SCENE ->
        SceneAndTransformTab(
          state = state,
          onSelectObject = onSelectObject,
          onToggleVisibility = onToggleVisibility,
          onDuplicateObject = onDuplicateObject,
          onDeleteObject = onDeleteObject,
          onUpdateTransform = onUpdateTransform,
        )
      InspectorTab.OBJECT ->
        ObjectDetailsTab(
          selected = state.selectedObject,
          onAutoRig = onAutoRig,
          onAddBone = onAddBone,
          onApplyUv = onApplyUv,
          onApplyExtrude = onApplyExtrude,
          onApplyInset = onApplyInset,
          onApplyBevel = onApplyBevel,
          onApplyMirror = onApplyMirror,
        )
      InspectorTab.MATERIAL ->
        MaterialEditorTab(
          selected = state.selectedObject,
          onUpdateMaterial = onUpdateMaterial,
        )
    }
  }
}

@Composable
private fun SceneAndTransformTab(
  state: StudioUiState,
  onSelectObject: (String) -> Unit,
  onToggleVisibility: (String) -> Unit,
  onDuplicateObject: () -> Unit,
  onDeleteObject: () -> Unit,
  onUpdateTransform: (Vec3?, Vec3?, Vec3?) -> Unit,
) {
  var sceneExpanded by remember { mutableStateOf(true) }
  var transformExpanded by remember { mutableStateOf(true) }

  Column(
    modifier = Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 4.dp)
  ) {
    // Scene Header
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clickable { sceneExpanded = !sceneExpanded }
          .padding(horizontal = 8.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(4.dp))
      Text(
        text = stringResource(R.string.panel_scene),
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = TextPrimary,
        modifier = Modifier.weight(1f),
      )
      Icon(
        imageVector = Icons.Rounded.Visibility,
        contentDescription = null,
        tint = TextSecondary,
        modifier = Modifier.size(14.dp),
      )
    }

    if (sceneExpanded) {
      state.objects.forEach { obj ->
        val selected = obj.id == state.selectedObjectId
        var showRowMenu by remember { mutableStateOf(false) }
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 4.dp, vertical = 1.dp)
              .clip(RoundedCornerShape(5.dp))
              .background(if (selected) NovaBlue else Color.Transparent)
              .clickable { onSelectObject(obj.id) }
              .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
              .testTag("scene_obj_${obj.name.lowercase()}"),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector =
              when (obj.type) {
                SceneObjectType.CAMERA -> Icons.Rounded.PhotoCamera
                SceneObjectType.LIGHT -> Icons.Rounded.WbSunny
                SceneObjectType.MESH -> Icons.Rounded.ViewInAr
              },
            contentDescription = null,
            tint = if (selected) Color.White else TextSecondary,
            modifier = Modifier.size(14.dp),
          )
          Spacer(Modifier.width(7.dp))
          Text(
            text = obj.name,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
            color = if (selected) Color.White else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = { onToggleVisibility(obj.id) },
            modifier = Modifier.size(22.dp),
          ) {
            Icon(
              imageVector = if (obj.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
              contentDescription = stringResource(R.string.cd_toggle_visibility),
              tint = if (selected) Color.White else TextSecondary,
              modifier = Modifier.size(14.dp),
            )
          }
          if (selected) {
            Box {
              IconButton(
                onClick = { showRowMenu = true },
                modifier = Modifier.size(20.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.MoreVert,
                  contentDescription = stringResource(R.string.cd_object_actions),
                  tint = Color.White,
                  modifier = Modifier.size(14.dp),
                )
              }
              DropdownMenu(
                expanded = showRowMenu,
                onDismissRequest = { showRowMenu = false },
                modifier = Modifier.background(StudioPanelMid),
              ) {
                DropdownMenuItem(
                  text = { Text("Duplicate", color = TextPrimary) },
                  onClick = {
                    showRowMenu = false
                    onDuplicateObject()
                  },
                )
                DropdownMenuItem(
                  text = { Text("Delete", color = AxisRed) },
                  onClick = {
                    showRowMenu = false
                    onDeleteObject()
                  },
                )
              }
            }
          }
        }
      }
    }

    HorizontalDivider(color = StudioBorderSubtle, modifier = Modifier.padding(vertical = 6.dp))

    // Transform Section (matching screenshot's Position / Rotation / Scale X Y Z fields)
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clickable { transformExpanded = !transformExpanded }
          .padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(4.dp))
      Text(
        text = stringResource(R.string.section_transform),
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = TextPrimary,
      )
    }

    val sel = state.selectedObject
    if (transformExpanded && sel != null) {
      Column(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        TransformVectorRow(
          label = "Position",
          vec = sel.position,
          step = 0.05f,
          onChanged = { newVec -> onUpdateTransform(newVec, null, null) },
        )
        TransformVectorRow(
          label = "Rotation",
          vec = sel.rotation,
          step = 1.0f,
          onChanged = { newVec -> onUpdateTransform(null, newVec, null) },
        )
        TransformVectorRow(
          label = "Scale",
          vec = sel.scale,
          step = 0.05f,
          minVal = 0.1f,
          onChanged = { newVec -> onUpdateTransform(null, null, newVec) },
        )
      }
    }
  }
}

@Composable
private fun TransformVectorRow(
  label: String,
  vec: Vec3,
  step: Float,
  minVal: Float = -999f,
  onChanged: (Vec3) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      AxisNumberChip("X", AxisRed, vec.x, step, minVal, Modifier.weight(1f)) { nx ->
        onChanged(vec.copy(x = nx))
      }
      AxisNumberChip("Y", AxisGreen, vec.y, step, minVal, Modifier.weight(1f)) { ny ->
        onChanged(vec.copy(y = ny))
      }
      AxisNumberChip("Z", AxisBlue, vec.z, step, minVal, Modifier.weight(1f)) { nz ->
        onChanged(vec.copy(z = nz))
      }
    }
  }
}

@Composable
private fun AxisNumberChip(
  axisLabel: String,
  axisColor: Color,
  value: Float,
  step: Float,
  minVal: Float,
  modifier: Modifier = Modifier,
  onValueChange: (Float) -> Unit,
) {
  var showEditDialog by remember { mutableStateOf(false) }

  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(4.dp))
        .background(StudioBgDeep)
        .border(1.dp, StudioBorderSubtle, RoundedCornerShape(4.dp))
        .pointerInput(value) {
          detectHorizontalDragGestures { _, dragAmount ->
            val next = (value + dragAmount * step * 0.25f).coerceAtLeast(minVal)
            onValueChange(next)
          }
        }
        .clickable { showEditDialog = true }
        .padding(horizontal = 4.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = axisLabel,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      color = axisColor,
    )
    Spacer(Modifier.width(4.dp))
    Text(
      text = "%.2f".format(value),
      style = MaterialTheme.typography.labelSmall,
      color = TextPrimary,
      maxLines = 1,
    )
  }

  if (showEditDialog) {
    var text by remember { mutableStateOf("%.2f".format(value)) }
    AlertDialog(
      onDismissRequest = { showEditDialog = false },
      containerColor = StudioPanelMid,
      title = { Text("Set $axisLabel Value", color = TextPrimary) },
      text = {
        OutlinedTextField(
          value = text,
          onValueChange = { text = it },
          singleLine = true,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            text.toFloatOrNull()?.let { onValueChange(it.coerceAtLeast(minVal)) }
            showEditDialog = false
          }
        ) {
          Text("Apply", color = NovaBlue)
        }
      },
      dismissButton = {
        TextButton(onClick = { showEditDialog = false }) {
          Text("Cancel", color = TextSecondary)
        }
      },
    )
  }
}

@Composable
private fun ObjectDetailsTab(
  selected: SceneObject?,
  onAutoRig: () -> Unit,
  onAddBone: () -> Unit,
  onApplyUv: (UvProjectionMode) -> Unit,
  onApplyExtrude: () -> Unit,
  onApplyInset: () -> Unit,
  onApplyBevel: () -> Unit,
  onApplyMirror: () -> Unit,
) {
  if (selected == null) {
    Box(Modifier.fillMaxWidth().padding(16.dp)) {
      Text("Select an object in Scene", color = TextMuted)
    }
    return
  }

  Column(
    modifier = Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(selected.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
    val mesh = selected.mesh
    if (mesh != null) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(StudioPanelMid)
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        StatBadge("Verts", mesh.vertices.size.toString())
        StatBadge("Faces", mesh.faces.size.toString())
        StatBadge("Bones", mesh.bones.size.toString())
      }

      Text("Quick Mesh Operations", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SmallButton("Extrude", Modifier.weight(1f), onApplyExtrude)
        SmallButton("Inset", Modifier.weight(1f), onApplyInset)
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SmallButton("Bevel", Modifier.weight(1f), onApplyBevel)
        SmallButton("Mirror", Modifier.weight(1f), onApplyMirror)
      }

      HorizontalDivider(color = StudioBorderSubtle)
      Text("Rigging & Skeleton", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SmallButton("Auto-Rig", Modifier.weight(1f), onAutoRig)
        SmallButton("+ Bone", Modifier.weight(1f), onAddBone)
      }

      HorizontalDivider(color = StudioBorderSubtle)
      Text("UV Projection", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        UvProjectionMode.entries.forEach { mode ->
          Box(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(5.dp))
                .background(if (selected.uvProjection == mode) NovaBlue else StudioPanelMid)
                .clickable { onApplyUv(mode) }
                .padding(vertical = 5.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(mode.label.take(4), style = MaterialTheme.typography.labelSmall, color = Color.White)
          }
        }
      }
    } else {
      Text("Type: ${selected.type.name}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      if (selected.type == SceneObjectType.CAMERA) {
        Text("FOV: ${selected.cameraFov.toInt()}°", style = MaterialTheme.typography.labelMedium, color = NovaCyan)
      }
    }
  }
}

@Composable
private fun MaterialEditorTab(
  selected: SceneObject?,
  onUpdateMaterial: ((MaterialProps) -> MaterialProps) -> Unit,
) {
  if (selected == null) {
    Box(Modifier.fillMaxWidth().padding(16.dp)) {
      Text("Select an object", color = TextMuted)
    }
    return
  }

  val mat = selected.material
  val palette =
    listOf(
      0xFF3B82F6.toInt(),
      0xFF38BDF8.toInt(),
      0xFFE5484D.toInt(),
      0xFF30A46C.toInt(),
      0xFFF59E0B.toInt(),
      0xFFA855F7.toInt(),
      0xFFE2E8F0.toInt(),
      0xFF334155.toInt(),
    )

  Column(
    modifier = Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text("Base Color", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      palette.forEach { col ->
        Box(
          modifier =
            Modifier.size(20.dp)
              .clip(CircleShape)
              .background(Color(col))
              .border(
                width = if (mat.baseColorArgb == col) 2.dp else 1.dp,
                color = if (mat.baseColorArgb == col) Color.White else StudioBorder,
                shape = CircleShape,
              )
              .clickable { onUpdateMaterial { it.copy(baseColorArgb = col) } }
        )
      }
    }

    MatSlider("Metallic", mat.metallic) { v -> onUpdateMaterial { it.copy(metallic = v) } }
    MatSlider("Roughness", mat.roughness) { v -> onUpdateMaterial { it.copy(roughness = v) } }
    MatSlider("Emission", mat.emission) { v -> onUpdateMaterial { it.copy(emission = v) } }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text("Wireframe Overlay", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
      Switch(
        checked = mat.wireframeOverlay,
        onCheckedChange = { checked -> onUpdateMaterial { it.copy(wireframeOverlay = checked) } },
        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NovaBlue),
      )
    }

    Text("Shading Mode", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    ShadingMode.entries.chunked(2).forEach { pair ->
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        pair.forEach { mode ->
          val active = mat.shadingMode == mode
          Box(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(if (active) NovaBlue else StudioPanelMid)
                .border(1.dp, if (active) NovaBlue else StudioBorderSubtle, RoundedCornerShape(6.dp))
                .clickable { onUpdateMaterial { it.copy(shadingMode = mode) } }
                .padding(vertical = 6.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(mode.label, style = MaterialTheme.typography.bodySmall, color = Color.White)
          }
        }
      }
    }
  }
}

@Composable
private fun MatSlider(label: String, value: Float, onChange: (Float) -> Unit) {
  Column {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      Text("%.2f".format(value), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
    }
    Slider(
      value = value,
      onValueChange = onChange,
      valueRange = 0f..1f,
      modifier = Modifier.height(24.dp),
      colors = SliderDefaults.colors(thumbColor = NovaBlue, activeTrackColor = NovaBlue),
    )
  }
}

@Composable
private fun StatBadge(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(value, style = MaterialTheme.typography.labelMedium, color = NovaCyan)
    Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
  }
}

@Composable
private fun SmallButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(6.dp))
        .background(StudioPanelMid)
        .border(1.dp, StudioBorder, RoundedCornerShape(6.dp))
        .clickable(onClick = onClick)
        .padding(vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
  }
}
