package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CameraBasis
import com.example.engine.Mesh3D
import com.example.engine.Vec2
import com.example.engine.Vec3
import com.example.engine.localToWorld
import com.example.engine.projectWorldPoint
import com.example.model.Axis
import com.example.model.BooleanOpType
import com.example.model.SceneObject
import com.example.model.SceneObjectType
import com.example.model.ShadingMode
import com.example.model.StudioTool
import com.example.model.UvProjectionMode
import com.example.model.ViewportCameraMode
import com.example.ui.theme.AxisBlue
import com.example.ui.theme.AxisGreen
import com.example.ui.theme.AxisRed
import com.example.ui.theme.BoneAmber
import com.example.ui.theme.NovaBlue
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.StudioBgDeep
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioPanelDark
import com.example.ui.theme.StudioPanelMid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.StudioUiState
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

private data class RenderFace(
  val points: List<Offset>,
  val depth: Float,
  val fillColor: Color,
  val strokeColor: Color?,
  val strokeWidth: Float,
)

@Composable
fun Viewport3D(
  state: StudioUiState,
  cameraBasis: CameraBasis,
  onSelectCameraMode: (ViewportCameraMode) -> Unit,
  onTapViewport: (Vec2, Float, Float) -> Unit,
  onBeginDrag: () -> Unit,
  onDragViewport: (Vec2, Vec2, Float, Float) -> Unit,
  onZoom: (Float) -> Unit,
  onPan: (Float, Float) -> Unit,
  onApplyExtrude: () -> Unit,
  onApplyInset: () -> Unit,
  onApplyBevel: () -> Unit,
  onApplyLoopCut: () -> Unit,
  onApplyBoolean: () -> Unit,
  onApplyMirror: () -> Unit,
  onApplySmooth: () -> Unit,
  onAutoRig: () -> Unit,
  onAddBone: () -> Unit,
  onSelectBone: (String) -> Unit,
  onRotateBone: (Vec3) -> Unit,
  onInsertKeyframe: () -> Unit,
  onApplyUv: (UvProjectionMode) -> Unit,
  onUpdateToolSettings: ((com.example.model.ToolSettings) -> com.example.model.ToolSettings) -> Unit,
  onUpdateCameraFov: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  var viewportSize by remember { mutableStateOf(IntSize(1, 1)) }
  var showCamDropdown by remember { mutableStateOf(false) }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(Color(0xFF0A0D13), StudioBgDeep, Color(0xFF121822))
          )
        )
        .onSizeChanged { viewportSize = it }
  ) {
    // Interactive 3D Canvas
    Canvas(
      modifier =
        Modifier.fillMaxSize()
          .pointerInput(state.activeTool, state.selectedObjectId, state.cameraMode) {
            detectTapGestures { offset ->
              onTapViewport(
                Vec2(offset.x, offset.y),
                viewportSize.width.toFloat(),
                viewportSize.height.toFloat(),
              )
            }
          }
          .pointerInput(state.activeTool, state.selectedObjectId, state.cameraMode) {
            detectDragGestures(
              onDragStart = { onBeginDrag() },
              onDrag = { change, dragAmount ->
                change.consume()
                onDragViewport(
                  Vec2(change.position.x, change.position.y),
                  Vec2(dragAmount.x, dragAmount.y),
                  viewportSize.width.toFloat(),
                  viewportSize.height.toFloat(),
                )
              },
            )
          }
          .pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ ->
              if (zoom != 1f) onZoom(zoom)
              if (pan != Offset.Zero) onPan(pan.x, pan.y)
            }
          }
          .testTag("viewport_3d_canvas")
    ) {
      val w = size.width
      val h = size.height
      if (w <= 1f || h <= 1f) return@Canvas

      // 1. Infinite Perspective Floor Grid & RGB World Axes
      if (state.showGrid) {
        drawFloorGridAndAxes(cameraBasis, w, h)
      }

      // 2. Collect light position
      val lightObj = state.objects.firstOrNull { it.type == SceneObjectType.LIGHT && it.visible }
      val lightPos = lightObj?.position ?: Vec3(-4f, 6f, 4f)
      val lightIntensity = lightObj?.lightIntensity ?: 1.1f

      // 3. Collect and sort all visible mesh triangles/polys (Painter's algorithm)
      val renderFaces = mutableListOf<RenderFace>()
      state.objects
        .filter { it.visible && it.type == SceneObjectType.MESH && it.mesh != null }
        .forEach { obj ->
          val mesh = obj.mesh!!
          val isSelected = obj.id == state.selectedObjectId
          val (pos, rot, scl) = obj.evaluatedTransformAt(state.currentFrame)
          val worldVerts = mesh.deformedVertices().map { it.localToWorld(pos, rot, scl) }
          val projectedVerts = worldVerts.map { projectWorldPoint(it, cameraBasis, w, h) }

          mesh.faces.forEachIndexed { fIdx, face ->
            if (face.indices.size < 3) return@forEachIndexed
            val pts = face.indices.mapNotNull { projectedVerts.getOrNull(it) }
            if (pts.size != face.indices.size || pts.any { !it.visible }) return@forEachIndexed

            val v0 = worldVerts[face.indices[0]]
            val v1 = worldVerts[face.indices[1]]
            val v2 = worldVerts[face.indices[2]]
            val normal = (v1 - v0).cross(v2 - v0).normalized()
            val center = face.indices.fold(Vec3.ZERO) { acc, i -> acc + worldVerts[i] } / face.indices.size.toFloat()
            val viewDir = (cameraBasis.eye - center).normalized()

            // Backface culling in solid mode (keep double-sided for thin planes/wireframe/xray)
            val isBackface = normal.dot(viewDir) < -0.05f
            if (obj.material.shadingMode == ShadingMode.SOLID && isBackface && mesh.faces.size > 4) {
              return@forEachIndexed
            }

            val lightDir = (lightPos - center).normalized()
            val diffuse = max(0f, abs(normal.dot(lightDir))) * 0.72f * lightIntensity
            val halfVec = (lightDir + viewDir).normalized()
            val spec =
              max(0f, abs(normal.dot(halfVec)))
                .pow((16f * (1.1f - obj.material.roughness))) *
                (0.18f + obj.material.metallic * 0.45f)
            val ambient = 0.26f + obj.material.emission * 0.65f
            val shade = (ambient + diffuse).coerceIn(0.18f, 1.15f)

            val baseColor =
              when {
                obj.material.shadingMode == ShadingMode.CHECKER_UV -> {
                  val uv = face.uvs.firstOrNull() ?: Vec2(0f, 0f)
                  val check = (((uv.x * 4f).toInt() + (uv.y * 4f).toInt()) % 2) == 0
                  if (check) Color(0xFFE2E8F0) else Color(0xFF334155)
                }
                face.paintColorArgb != null -> Color(face.paintColorArgb)
                else -> obj.material.baseColor
              }

            val shadedColor =
              Color(
                red = (baseColor.red * shade + spec).coerceIn(0f, 1f),
                green = (baseColor.green * shade + spec).coerceIn(0f, 1f),
                blue = (baseColor.blue * shade + spec).coerceIn(0f, 1f),
                alpha =
                  when (obj.material.shadingMode) {
                    ShadingMode.XRAY -> 0.42f
                    ShadingMode.WIREFRAME -> 0.06f
                    else -> 1f
                  },
              )

            val isSelectedFace = isSelected && fIdx in mesh.selectedFaceIndices
            val strokeColor =
              when {
                isSelectedFace -> NovaCyan
                obj.material.shadingMode == ShadingMode.WIREFRAME ->
                  if (isSelected) NovaBlue.copy(alpha = 0.9f) else Color(0xFF94A3B8)
                obj.material.wireframeOverlay || isSelected ->
                  if (isSelected) Color(0xFF60A5FA).copy(alpha = 0.45f)
                  else Color(0xFF1E293B).copy(alpha = 0.35f)
                else -> Color(0xFF0F172A).copy(alpha = 0.22f)
              }

            val avgDepth = pts.map { it.depth }.average().toFloat()
            renderFaces.add(
              RenderFace(
                points = pts.map { Offset(it.screen.x, it.screen.y) },
                depth = avgDepth,
                fillColor = shadedColor,
                strokeColor = strokeColor,
                strokeWidth = if (isSelectedFace) 2.2f else 1.0f,
              )
            )
          }
        }

      renderFaces.sortByDescending { it.depth }
      renderFaces.forEach { rf ->
        val path =
          Path().apply {
            moveTo(rf.points[0].x, rf.points[0].y)
            for (i in 1 until rf.points.size) {
              lineTo(rf.points[i].x, rf.points[i].y)
            }
            close()
          }
        drawPath(path, rf.fillColor)
        rf.strokeColor?.let { sc ->
          drawPath(path, sc, style = Stroke(width = rf.strokeWidth))
        }
      }

      // 4. Draw Light & Camera Scene Gizmos
      state.objects.filter { it.visible && it.type != SceneObjectType.MESH }.forEach { obj ->
        val p = projectWorldPoint(obj.position, cameraBasis, w, h)
        if (!p.visible) return@forEach
        val center = Offset(p.screen.x, p.screen.y)
        val isSel = obj.id == state.selectedObjectId
        when (obj.type) {
          SceneObjectType.LIGHT -> {
            drawCircle(
              color = if (isSel) NovaCyan else Color(0xFFFACC15),
              radius = 12f,
              center = center,
              style = Stroke(width = 2.5f),
            )
            drawCircle(color = Color(0xFFFDE047), radius = 5f, center = center)
          }
          SceneObjectType.CAMERA -> {
            if (state.cameraMode != ViewportCameraMode.SCENE_CAMERA) {
              drawRect(
                color = if (isSel) NovaCyan else TextPrimary,
                topLeft = Offset(center.x - 12f, center.y - 8f),
                size = androidx.compose.ui.geometry.Size(24f, 16f),
                style = Stroke(width = 2f),
              )
              drawLine(
                color = if (isSel) NovaCyan else TextSecondary,
                start = center,
                end = Offset(center.x - 20f, center.y + 12f),
                strokeWidth = 1.5f,
              )
            }
          }
          else -> Unit
        }
      }

      // 5. Draw Rigging Bones Overlay on selected object
      val selObj = state.selectedObject
      if (selObj != null && selObj.visible && selObj.mesh != null && state.toolSettings.showBonesOverlay) {
        val showBonesNow =
          state.activeTool == StudioTool.RIGGING ||
            state.activeTool == StudioTool.BONE_TOOL ||
            state.workspaceMode == com.example.model.WorkspaceMode.ANIMATE
        if (showBonesNow && selObj.mesh.bones.isNotEmpty()) {
          val (pos, rot, scl) = selObj.evaluatedTransformAt(state.currentFrame)
          selObj.mesh.bones.forEach { bone ->
            val hW = bone.head.localToWorld(pos, rot, scl)
            val tW =
              (bone.head + (bone.tail - bone.head))
                .localToWorld(pos, rot, scl)
            val pHead = projectWorldPoint(hW, cameraBasis, w, h)
            val pTail = projectWorldPoint(tW, cameraBasis, w, h)
            if (pHead.visible && pTail.visible) {
              val isBoneActive = bone.id == state.toolSettings.activeBoneId
              val boneColor = if (isBoneActive) NovaCyan else BoneAmber
              drawLine(
                color = boneColor,
                start = Offset(pHead.screen.x, pHead.screen.y),
                end = Offset(pTail.screen.x, pTail.screen.y),
                strokeWidth = if (isBoneActive) 4.5f else 3f,
                cap = StrokeCap.Round,
              )
              drawCircle(
                color = boneColor,
                radius = if (isBoneActive) 7f else 5f,
                center = Offset(pHead.screen.x, pHead.screen.y),
              )
            }
          }
        }
      }

      // 6. Draw 3D Transform Gizmo on selected object
      if (state.showGizmos && selObj != null && selObj.visible) {
        drawTransformGizmo(selObj, state.activeTool, state.currentFrame, cameraBasis, w, h)
      }

      // 7. Camera View composition guides
      if (state.cameraMode == ViewportCameraMode.SCENE_CAMERA) {
        drawCameraCompositionFrame(w, h)
      }

      // 8. Top-Right RGB XYZ Orientation Gizmo (matching screenshot!)
      drawTopRightAxisGizmo(cameraBasis, w)
    }

    // Top-Left Viewport Header: "Perspective v" + "FPS: 60" (matching screenshot)
    Column(
      modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
    ) {
      Box {
        Row(
          modifier =
            Modifier.clip(RoundedCornerShape(6.dp))
              .clickable { showCamDropdown = true }
              .padding(horizontal = 6.dp, vertical = 3.dp)
              .testTag("camera_mode_dropdown"),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = state.cameraMode.label,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
            color = TextPrimary,
          )
          Icon(
            imageVector = Icons.Rounded.ArrowDropDown,
            contentDescription = "Select camera view",
            tint = TextPrimary,
            modifier = Modifier.size(18.dp),
          )
        }
        DropdownMenu(
          expanded = showCamDropdown,
          onDismissRequest = { showCamDropdown = false },
          modifier = Modifier.background(StudioPanelMid),
        ) {
          ViewportCameraMode.entries.forEach { mode ->
            DropdownMenuItem(
              text = { Text(mode.label, color = TextPrimary) },
              onClick = {
                showCamDropdown = false
                onSelectCameraMode(mode)
              },
            )
          }
        }
      }
      Text(
        text = "FPS: ${state.fpsDisplay}",
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
        modifier = Modifier.padding(start = 6.dp),
      )
    }

    // Floating Contextual Tool HUD at bottom center of viewport
    ContextualToolHud(
      state = state,
      onApplyExtrude = onApplyExtrude,
      onApplyInset = onApplyInset,
      onApplyBevel = onApplyBevel,
      onApplyLoopCut = onApplyLoopCut,
      onApplyBoolean = onApplyBoolean,
      onApplyMirror = onApplyMirror,
      onApplySmooth = onApplySmooth,
      onAutoRig = onAutoRig,
      onAddBone = onAddBone,
      onSelectBone = onSelectBone,
      onRotateBone = onRotateBone,
      onInsertKeyframe = onInsertKeyframe,
      onApplyUv = onApplyUv,
      onUpdateToolSettings = onUpdateToolSettings,
      onSelectCameraMode = onSelectCameraMode,
      onUpdateCameraFov = onUpdateCameraFov,
      modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp),
    )

    // Floating Mini UV Map Preview when UV Mapping tool is active
    if (state.activeTool == StudioTool.UV_MAPPING && state.selectedObject?.mesh != null) {
      UvPreviewCard(
        mesh = state.selectedObject!!.mesh!!,
        modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
      )
    }

    // Transient status pill
    state.statusMessage?.let { msg ->
      Box(
        modifier =
          Modifier.align(Alignment.TopCenter)
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(StudioPanelMid.copy(alpha = 0.88f))
            .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp)
      ) {
        Text(text = msg, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
      }
    }
  }
}

private fun DrawScope.drawFloorGridAndAxes(basis: CameraBasis, w: Float, h: Float) {
  val gridHalf = 7
  val gridColor = Color(0xFF222A36)
  for (i in -gridHalf..gridHalf) {
    if (i == 0) continue
    val p1 = projectWorldPoint(Vec3(i.toFloat(), 0f, -gridHalf.toFloat()), basis, w, h)
    val p2 = projectWorldPoint(Vec3(i.toFloat(), 0f, gridHalf.toFloat()), basis, w, h)
    if (p1.visible && p2.visible) {
      drawLine(gridColor, Offset(p1.screen.x, p1.screen.y), Offset(p2.screen.x, p2.screen.y), 1f)
    }
    val q1 = projectWorldPoint(Vec3(-gridHalf.toFloat(), 0f, i.toFloat()), basis, w, h)
    val q2 = projectWorldPoint(Vec3(gridHalf.toFloat(), 0f, i.toFloat()), basis, w, h)
    if (q1.visible && q2.visible) {
      drawLine(gridColor, Offset(q1.screen.x, q1.screen.y), Offset(q2.screen.x, q2.screen.y), 1f)
    }
  }

  // Red X-axis
  val x0 = projectWorldPoint(Vec3(-8f, 0f, 0f), basis, w, h)
  val x1 = projectWorldPoint(Vec3(8f, 0f, 0f), basis, w, h)
  if (x0.visible && x1.visible) {
    drawLine(AxisRed.copy(alpha = 0.85f), Offset(x0.screen.x, x0.screen.y), Offset(x1.screen.x, x1.screen.y), 1.8f)
  }
  // Green Y-axis
  val y0 = projectWorldPoint(Vec3(0f, 0f, 0f), basis, w, h)
  val y1 = projectWorldPoint(Vec3(0f, 4.5f, 0f), basis, w, h)
  if (y0.visible && y1.visible) {
    drawLine(AxisGreen.copy(alpha = 0.85f), Offset(y0.screen.x, y0.screen.y), Offset(y1.screen.x, y1.screen.y), 1.8f)
  }
  // Blue Z-axis
  val z0 = projectWorldPoint(Vec3(0f, 0f, -8f), basis, w, h)
  val z1 = projectWorldPoint(Vec3(0f, 0f, 8f), basis, w, h)
  if (z0.visible && z1.visible) {
    drawLine(AxisBlue.copy(alpha = 0.85f), Offset(z0.screen.x, z0.screen.y), Offset(z1.screen.x, z1.screen.y), 1.8f)
  }
}

private fun DrawScope.drawTransformGizmo(
  obj: SceneObject,
  tool: StudioTool,
  frame: Int,
  basis: CameraBasis,
  w: Float,
  h: Float,
) {
  val (pos, _, _) = obj.evaluatedTransformAt(frame)
  val originWorld = pos + Vec3(0f, 0.9f, 0f)
  val oP = projectWorldPoint(originWorld, basis, w, h)
  if (!oP.visible) return
  val o = Offset(oP.screen.x, oP.screen.y)
  val axisLen = 1.15f

  val axes =
    listOf(
      Triple(Vec3(axisLen, 0f, 0f), AxisRed, "X"),
      Triple(Vec3(0f, axisLen, 0f), AxisGreen, "Y"),
      Triple(Vec3(0f, 0f, axisLen), AxisBlue, "Z"),
    )

  if (tool == StudioTool.ROTATE) {
    drawCircle(AxisRed.copy(alpha = 0.7f), radius = 44f, center = o, style = Stroke(2.2f))
    drawCircle(AxisGreen.copy(alpha = 0.7f), radius = 36f, center = o, style = Stroke(2.2f))
    drawCircle(AxisBlue.copy(alpha = 0.7f), radius = 28f, center = o, style = Stroke(2.2f))
    return
  }

  axes.forEach { (vec, col, _) ->
    val endP = projectWorldPoint(originWorld + vec, basis, w, h)
    if (endP.visible) {
      val e = Offset(endP.screen.x, endP.screen.y)
      drawLine(col, o, e, strokeWidth = 3.2f, cap = StrokeCap.Round)
      if (tool == StudioTool.SCALE) {
        drawRect(col, topLeft = Offset(e.x - 5f, e.y - 5f), size = androidx.compose.ui.geometry.Size(10f, 10f))
      } else {
        drawCircle(col, radius = 5.5f, center = e)
      }
    }
  }
}

private fun DrawScope.drawCameraCompositionFrame(w: Float, h: Float) {
  val padX = w * 0.1f
  val padY = h * 0.1f
  val rectW = w - padX * 2f
  val rectH = h - padY * 2f
  drawRect(
    color = NovaCyan.copy(alpha = 0.6f),
    topLeft = Offset(padX, padY),
    size = androidx.compose.ui.geometry.Size(rectW, rectH),
    style = Stroke(width = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
  )
  // Rule of thirds lines
  val guide = Color.White.copy(alpha = 0.18f)
  drawLine(guide, Offset(padX + rectW / 3f, padY), Offset(padX + rectW / 3f, padY + rectH), 1f)
  drawLine(guide, Offset(padX + rectW * 2f / 3f, padY), Offset(padX + rectW * 2f / 3f, padY + rectH), 1f)
  drawLine(guide, Offset(padX, padY + rectH / 3f), Offset(padX + rectW, padY + rectH / 3f), 1f)
  drawLine(guide, Offset(padX, padY + rectH * 2f / 3f), Offset(padX + rectW, padY + rectH * 2f / 3f), 1f)
}

private fun DrawScope.drawTopRightAxisGizmo(basis: CameraBasis, viewportW: Float) {
  val center = Offset(viewportW - 54f, 54f)
  val len = 28f
  val textPaint =
    Paint().apply {
      isAntiAlias = true
      textSize = 22f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

  val axes =
    listOf(
      Triple(Vec3(1f, 0f, 0f), AxisRed, "X"),
      Triple(Vec3(0f, 1f, 0f), AxisGreen, "Y"),
      Triple(Vec3(0f, 0f, 1f), AxisBlue, "Z"),
    )

  axes.forEach { (axis, color, label) ->
    val sx = axis.dot(basis.right) * len
    val sy = -axis.dot(basis.up) * len
    val tip = Offset(center.x + sx, center.y + sy)
    drawLine(color, center, tip, strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawCircle(color, radius = 4f, center = tip)
    textPaint.color = color.toArgb()
    drawContext.canvas.nativeCanvas.drawText(
      label,
      tip.x + (sx / len) * 11f - 6f,
      tip.y + (sy / len) * 11f + 7f,
      textPaint,
    )
  }
}

@Composable
private fun ContextualToolHud(
  state: StudioUiState,
  onApplyExtrude: () -> Unit,
  onApplyInset: () -> Unit,
  onApplyBevel: () -> Unit,
  onApplyLoopCut: () -> Unit,
  onApplyBoolean: () -> Unit,
  onApplyMirror: () -> Unit,
  onApplySmooth: () -> Unit,
  onAutoRig: () -> Unit,
  onAddBone: () -> Unit,
  onSelectBone: (String) -> Unit,
  onRotateBone: (Vec3) -> Unit,
  onInsertKeyframe: () -> Unit,
  onApplyUv: (UvProjectionMode) -> Unit,
  onUpdateToolSettings: ((com.example.model.ToolSettings) -> com.example.model.ToolSettings) -> Unit,
  onSelectCameraMode: (ViewportCameraMode) -> Unit,
  onUpdateCameraFov: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tool = state.activeTool
  if (tool in listOf(StudioTool.SELECT, StudioTool.MOVE, StudioTool.ROTATE, StudioTool.SCALE, StudioTool.TRANSFORM, StudioTool.MATERIAL_EDITOR)) {
    return
  }

  val ts = state.toolSettings
  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(10.dp))
        .background(StudioPanelDark.copy(alpha = 0.92f))
        .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 10.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = tool.label,
      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
      color = NovaCyan,
    )

    when (tool) {
      StudioTool.EXTRUDE -> {
        HudSlider("Dist", ts.extrudeDistance, 0.1f..1.5f) { v ->
          onUpdateToolSettings { it.copy(extrudeDistance = v) }
        }
        HudActionChip("Extrude Face", onApplyExtrude)
      }
      StudioTool.INSET -> {
        HudSlider("Amt", ts.insetAmount, 0.08f..0.75f) { v ->
          onUpdateToolSettings { it.copy(insetAmount = v) }
        }
        HudActionChip("Inset Face", onApplyInset)
      }
      StudioTool.BEVEL -> {
        HudSlider("Width", ts.bevelAmount, 0.05f..0.38f) { v ->
          onUpdateToolSettings { it.copy(bevelAmount = v) }
        }
        HudActionChip("Bevel Edges", onApplyBevel)
      }
      StudioTool.LOOP_CUT -> {
        Axis.entries.forEach { ax ->
          HudToggleChip(ax.label, ts.loopCutAxis == ax) {
            onUpdateToolSettings { it.copy(loopCutAxis = ax) }
          }
        }
        HudActionChip("Add Cut", onApplyLoopCut)
      }
      StudioTool.BOOLEAN -> {
        BooleanOpType.entries.forEach { op ->
          HudToggleChip(op.label, ts.booleanOp == op) {
            onUpdateToolSettings { it.copy(booleanOp = op) }
          }
        }
        HudActionChip("Apply Boolean", onApplyBoolean)
      }
      StudioTool.MIRROR -> {
        Axis.entries.forEach { ax ->
          HudToggleChip(ax.label, ts.mirrorAxis == ax) {
            onUpdateToolSettings { it.copy(mirrorAxis = ax) }
          }
        }
        HudActionChip("Mirror Mesh", onApplyMirror)
      }
      StudioTool.SCULPT, StudioTool.GRAB -> {
        HudSlider("Radius", ts.sculptRadius, 0.25f..1.8f) { v ->
          onUpdateToolSettings { it.copy(sculptRadius = v) }
        }
        HudSlider("Strength", ts.sculptStrength, 0.05f..0.6f) { v ->
          onUpdateToolSettings { it.copy(sculptStrength = v) }
        }
      }
      StudioTool.SMOOTH -> {
        HudSlider("Factor", ts.smoothFactor, 0.1f..0.75f) { v ->
          onUpdateToolSettings { it.copy(smoothFactor = v) }
        }
        HudActionChip("Smooth All", onApplySmooth)
      }
      StudioTool.RIGGING -> {
        HudActionChip("Auto-Rig", onAutoRig)
        HudToggleChip(if (ts.showBonesOverlay) "Bones: On" else "Bones: Off", ts.showBonesOverlay) {
          onUpdateToolSettings { it.copy(showBonesOverlay = !it.showBonesOverlay) }
        }
      }
      StudioTool.BONE_TOOL -> {
        HudActionChip("+ Add Bone", onAddBone)
        val bones = state.selectedObject?.mesh?.bones.orEmpty()
        bones.forEach { bone ->
          HudToggleChip(bone.name, bone.id == ts.activeBoneId) { onSelectBone(bone.id) }
        }
        HudActionChip("Bend +X") { onRotateBone(Vec3(12f, 0f, 0f)) }
        HudActionChip("Bend -X") { onRotateBone(Vec3(-12f, 0f, 0f)) }
        HudActionChip("Twist Y") { onRotateBone(Vec3(0f, 15f, 0f)) }
      }
      StudioTool.KEYFRAME -> {
        Row(
          modifier =
            Modifier.clip(RoundedCornerShape(6.dp))
              .background(NovaBlue)
              .clickable(onClick = onInsertKeyframe)
              .padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Rounded.Diamond, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
          Spacer(Modifier.width(4.dp))
          Text("Keyframe @ ${state.currentFrame}", style = MaterialTheme.typography.bodySmall, color = Color.White)
        }
      }
      StudioTool.UV_MAPPING -> {
        UvProjectionMode.entries.forEach { mode ->
          HudToggleChip(mode.label, state.selectedObject?.uvProjection == mode) {
            onApplyUv(mode)
          }
        }
      }
      StudioTool.TEXTURE_PAINT -> {
        val swatches = listOf(0xFF38BDF8.toInt(), 0xFFE5484D.toInt(), 0xFF30A46C.toInt(), 0xFFFACC15.toInt(), 0xFFF8FAFC.toInt(), 0xFFA855F7.toInt())
        swatches.forEach { col ->
          Box(
            modifier =
              Modifier.size(20.dp)
                .clip(CircleShape)
                .background(Color(col))
                .border(
                  width = if (ts.paintColorArgb == col) 2.dp else 1.dp,
                  color = if (ts.paintColorArgb == col) Color.White else StudioBorder,
                  shape = CircleShape,
                )
                .clickable { onUpdateToolSettings { it.copy(paintColorArgb = col) } }
          )
        }
        HudSlider("Brush", ts.paintRadius, 0.25f..1.5f) { v ->
          onUpdateToolSettings { it.copy(paintRadius = v) }
        }
      }
      StudioTool.CAMERA_TOOL -> {
        val inCam = state.cameraMode == ViewportCameraMode.SCENE_CAMERA
        HudToggleChip(if (inCam) "Exit Camera" else "Camera View", inCam) {
          onSelectCameraMode(if (inCam) ViewportCameraMode.PERSPECTIVE else ViewportCameraMode.SCENE_CAMERA)
        }
        val fov = state.objects.firstOrNull { it.type == SceneObjectType.CAMERA }?.cameraFov ?: 50f
        HudSlider("FOV ${fov.toInt()}°", fov, 24f..90f) { onUpdateCameraFov(it) }
      }
      else -> Unit
    }
  }
}

@Composable
private fun HudSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    Slider(
      value = value,
      onValueChange = onChange,
      valueRange = range,
      modifier = Modifier.width(84.dp).height(24.dp),
      colors = SliderDefaults.colors(thumbColor = NovaBlue, activeTrackColor = NovaBlue),
    )
  }
}

@Composable
private fun HudActionChip(label: String, onClick: () -> Unit) {
  Box(
    modifier =
      Modifier.clip(RoundedCornerShape(6.dp))
        .background(NovaBlue)
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 5.dp)
  ) {
    Text(text = label, style = MaterialTheme.typography.bodySmall, color = Color.White)
  }
}

@Composable
private fun HudToggleChip(label: String, active: Boolean, onClick: () -> Unit) {
  Box(
    modifier =
      Modifier.clip(RoundedCornerShape(6.dp))
        .background(if (active) NovaBlue.copy(alpha = 0.28f) else StudioPanelMid)
        .border(1.dp, if (active) NovaBlue else StudioBorder, RoundedCornerShape(6.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 5.dp)
  ) {
    Text(text = label, style = MaterialTheme.typography.bodySmall, color = if (active) Color.White else TextSecondary)
  }
}

@Composable
private fun UvPreviewCard(mesh: Mesh3D, modifier: Modifier = Modifier) {
  Column(
    modifier =
      modifier
        .size(116.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(StudioPanelDark.copy(alpha = 0.92f))
        .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
        .padding(6.dp)
  ) {
    Text("UV Map", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    Spacer(Modifier.height(4.dp))
    Canvas(modifier = Modifier.fillMaxSize().background(Color(0xFF0B0F17))) {
      val w = size.width
      val h = size.height
      // UV grid
      for (i in 1..3) {
        drawLine(Color(0xFF1E293B), Offset(w * i / 4f, 0f), Offset(w * i / 4f, h), 1f)
        drawLine(Color(0xFF1E293B), Offset(0f, h * i / 4f), Offset(w, h * i / 4f), 1f)
      }
      mesh.faces.forEach { face ->
        if (face.uvs.size >= 3) {
          val path =
            Path().apply {
              moveTo(face.uvs[0].x.coerceIn(0f, 1f) * w, (1f - face.uvs[0].y.coerceIn(0f, 1f)) * h)
              for (i in 1 until face.uvs.size) {
                lineTo(face.uvs[i].x.coerceIn(0f, 1f) * w, (1f - face.uvs[i].y.coerceIn(0f, 1f)) * h)
              }
              close()
            }
          drawPath(path, NovaCyan.copy(alpha = 0.22f))
          drawPath(path, NovaCyan, style = Stroke(1f))
        }
      }
    }
  }
}
