package com.example.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.Bone3D
import com.example.engine.CameraBasis
import com.example.engine.Mesh3D
import com.example.engine.MeshFactory
import com.example.engine.MeshOperations
import com.example.engine.SculptMode
import com.example.engine.Vec2
import com.example.engine.Vec3
import com.example.engine.localToWorld
import com.example.engine.rayTriangleIntersect
import com.example.engine.screenRay
import com.example.engine.toRadians
import com.example.engine.worldToLocal
import com.example.model.AddPrimitiveType
import com.example.model.Axis
import com.example.model.BooleanOpType
import com.example.model.ExportFormat
import com.example.model.InspectorTab
import com.example.model.KeyframePose
import com.example.model.MaterialProps
import com.example.model.OrbitCameraState
import com.example.model.RenderResolution
import com.example.model.SceneObject
import com.example.model.SceneObjectType
import com.example.model.ShadingMode
import com.example.model.StudioTool
import com.example.model.TimelineDockTab
import com.example.model.ToolCategory
import com.example.model.ToolSettings
import com.example.model.UvProjectionMode
import com.example.model.ViewportCameraMode
import com.example.model.WorkspaceMode
import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class StudioUiState(
  val workspaceMode: WorkspaceMode = WorkspaceMode.MODEL,
  val activeTool: StudioTool = StudioTool.SELECT,
  val activeToolCategory: ToolCategory = ToolCategory.TRANSFORM,
  val objects: List<SceneObject> = emptyList(),
  val selectedObjectId: String? = null,
  val cameraMode: ViewportCameraMode = ViewportCameraMode.PERSPECTIVE,
  val orbitCamera: OrbitCameraState = OrbitCameraState(),
  val inspectorTab: InspectorTab = InspectorTab.SCENE,
  val timelineTab: TimelineDockTab = TimelineDockTab.TIMELINE,
  val currentFrame: Int = 0,
  val totalFrames: Int = 250,
  val isPlaying: Boolean = false,
  val isLooping: Boolean = true,
  val playbackSpeed: Float = 1.0f,
  val fpsDisplay: Int = 60,
  val renderResolution: RenderResolution = RenderResolution.FHD_1080P,
  val exportFormat: ExportFormat = ExportFormat.MP4,
  val toolSettings: ToolSettings = ToolSettings(),
  val canUndo: Boolean = false,
  val canRedo: Boolean = false,
  val showRenderModal: Boolean = false,
  val showExportModal: Boolean = false,
  val showSettingsModal: Boolean = false,
  val renderProgress: Float = 0f,
  val isRendering: Boolean = false,
  val showGrid: Boolean = true,
  val showGizmos: Boolean = true,
  val statusMessage: String? = null,
) {
  val selectedObject: SceneObject?
    get() = objects.firstOrNull { it.id == selectedObjectId }
}

class StudioViewModel : ViewModel() {
  private val _uiState = MutableStateFlow(createInitialState())
  val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

  private val undoStack = ArrayDeque<List<SceneObject>>()
  private val redoStack = ArrayDeque<List<SceneObject>>()
  private var playbackJob: Job? = null
  private var renderJob: Job? = null

  private fun createInitialState(): StudioUiState {
    val playerKeyframes =
      listOf(
        KeyframePose(0, Vec3(0f, 0f, 0f), Vec3(0f, 0f, 0f), Vec3(1f, 1f, 1f)),
        KeyframePose(100, Vec3(0f, 0.35f, 1.1f), Vec3(0f, 45f, 0f), Vec3(1f, 1.08f, 1f)),
        KeyframePose(200, Vec3(0f, 0f, 0f), Vec3(0f, 0f, 0f), Vec3(1f, 1f, 1f)),
      )
    val initialObjects =
      listOf(
        SceneObject(
          id = "cam_main",
          name = "Camera",
          type = SceneObjectType.CAMERA,
          position = Vec3(5.2f, 3.6f, 5.8f),
          rotation = Vec3(-22f, 42f, 0f),
          cameraFov = 50f,
        ),
        SceneObject(
          id = "light_sun",
          name = "Light",
          type = SceneObjectType.LIGHT,
          position = Vec3(-3.5f, 5.5f, 4.0f),
          lightIntensity = 1.25f,
        ),
        SceneObject(
          id = "player_1",
          name = "Player",
          type = SceneObjectType.MESH,
          position = Vec3(0f, 0f, 0f),
          rotation = Vec3(0f, 0f, 0f),
          scale = Vec3(1f, 1f, 1f),
          mesh = MeshFactory.createPlayerMesh(),
          material = MaterialProps(baseColorArgb = 0xFF3B82F6.toInt(), metallic = 0.25f, roughness = 0.4f),
          keyframes = playerKeyframes,
        ),
        SceneObject(
          id = "terrain_1",
          name = "Terrain",
          type = SceneObjectType.MESH,
          position = Vec3(0f, 0f, 0f),
          mesh = MeshFactory.createTerrainMesh(),
          material = MaterialProps(baseColorArgb = 0xFF283548.toInt(), metallic = 0.05f, roughness = 0.85f),
        ),
        SceneObject(
          id = "tree_1",
          name = "Tree",
          type = SceneObjectType.MESH,
          position = Vec3(-2.6f, 0f, -1.8f),
          mesh = MeshFactory.createTreeMesh(),
          material = MaterialProps(baseColorArgb = 0xFF2E7D5B.toInt(), metallic = 0.05f, roughness = 0.75f),
        ),
        SceneObject(
          id = "moon_1",
          name = "Moon",
          type = SceneObjectType.MESH,
          position = Vec3(3.4f, 4.2f, -3.5f),
          mesh = MeshFactory.createMoonMesh(),
          material =
            MaterialProps(
              baseColorArgb = 0xFFE2E8F0.toInt(),
              metallic = 0.1f,
              roughness = 0.6f,
              emission = 0.65f,
            ),
        ),
      )

    return StudioUiState(
      objects = initialObjects,
      selectedObjectId = "player_1",
      toolSettings = ToolSettings(activeBoneId = "spine", booleanTargetId = "terrain_1"),
    )
  }

  private fun pushUndoSnapshot() {
    undoStack.addLast(_uiState.value.objects)
    if (undoStack.size > 35) undoStack.removeFirst()
    redoStack.clear()
  }

  private fun updateUndoRedoFlags(state: StudioUiState): StudioUiState =
    state.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())

  fun undo() {
    if (undoStack.isEmpty()) return
    val prev = undoStack.removeLast()
    redoStack.addLast(_uiState.value.objects)
    _uiState.update { updateUndoRedoFlags(it.copy(objects = prev, statusMessage = "Undid action")) }
  }

  fun redo() {
    if (redoStack.isEmpty()) return
    val next = redoStack.removeLast()
    undoStack.addLast(_uiState.value.objects)
    _uiState.update { updateUndoRedoFlags(it.copy(objects = next, statusMessage = "Redid action")) }
  }

  fun setWorkspaceMode(mode: WorkspaceMode) {
    _uiState.update { state ->
      val nextTool =
        when (mode) {
          WorkspaceMode.ANIMATE -> StudioTool.KEYFRAME
          WorkspaceMode.MODEL -> if (state.activeTool == StudioTool.KEYFRAME) StudioTool.SELECT else state.activeTool
          else -> state.activeTool
        }
      val nextCat =
        when (mode) {
          WorkspaceMode.ANIMATE -> ToolCategory.RIG_ANIM
          else -> state.activeToolCategory
        }
      state.copy(
        workspaceMode = mode,
        activeTool = nextTool,
        activeToolCategory = nextCat,
        showRenderModal = mode == WorkspaceMode.RENDER,
        showExportModal = mode == WorkspaceMode.EXPORT,
      )
    }
  }

  fun selectTool(tool: StudioTool) {
    _uiState.update { state ->
      val nextInspector =
        if (tool == StudioTool.MATERIAL_EDITOR) InspectorTab.MATERIAL
        else if (tool == StudioTool.RIGGING || tool == StudioTool.BONE_TOOL || tool == StudioTool.UV_MAPPING)
          InspectorTab.OBJECT
        else state.inspectorTab

      val nextCameraMode =
        if (tool == StudioTool.CAMERA_TOOL && state.cameraMode == ViewportCameraMode.PERSPECTIVE) {
          state.cameraMode
        } else {
          state.cameraMode
        }

      val nextSettings =
        state.toolSettings.copy(
          showBonesOverlay =
            if (tool == StudioTool.RIGGING || tool == StudioTool.BONE_TOOL) true
            else state.toolSettings.showBonesOverlay,
          showUvPreview = tool == StudioTool.UV_MAPPING,
        )

      // Immediate feedback message for one-tap or contextual tools
      val msg =
        when (tool) {
          StudioTool.KEYFRAME -> "Tap 'Set Keyframe' or use ♦ on timeline"
          StudioTool.SCULPT -> "Drag on mesh to sculpt vertices"
          StudioTool.GRAB -> "Drag on mesh to grab & pull vertices"
          StudioTool.TEXTURE_PAINT -> "Drag on mesh to paint faces"
          StudioTool.BONE_TOOL -> "Select a bone & rotate or add bone"
          else -> null
        }

      state.copy(
        activeTool = tool,
        activeToolCategory = tool.category,
        inspectorTab = nextInspector,
        cameraMode = nextCameraMode,
        toolSettings = nextSettings,
        statusMessage = msg,
      )
    }
  }

  fun selectToolCategory(category: ToolCategory) {
    _uiState.update { it.copy(activeToolCategory = category) }
  }

  fun selectObject(id: String) {
    _uiState.update { state ->
      val obj = state.objects.firstOrNull { it.id == id }
      val firstBone = obj?.mesh?.bones?.firstOrNull()?.id
      state.copy(
        selectedObjectId = id,
        toolSettings = state.toolSettings.copy(activeBoneId = firstBone),
      )
    }
  }

  fun toggleObjectVisibility(id: String) {
    pushUndoSnapshot()
    _uiState.update { state ->
      val updated = state.objects.map { if (it.id == id) it.copy(visible = !it.visible) else it }
      updateUndoRedoFlags(state.copy(objects = updated))
    }
  }

  fun duplicateSelectedObject() {
    val sel = _uiState.value.selectedObject ?: return
    pushUndoSnapshot()
    val copyObj =
      sel.copy(
        id = "obj_${UUID.randomUUID().toString().take(6)}",
        name = "${sel.name}_Copy",
        position = sel.position + Vec3(1.5f, 0f, 0f),
      )
    _uiState.update {
      updateUndoRedoFlags(
        it.copy(
          objects = it.objects + copyObj,
          selectedObjectId = copyObj.id,
          statusMessage = "Duplicated ${sel.name}",
        )
      )
    }
  }

  fun deleteSelectedObject() {
    val sel = _uiState.value.selectedObject ?: return
    if (_uiState.value.objects.size <= 1) return
    pushUndoSnapshot()
    val remaining = _uiState.value.objects.filterNot { it.id == sel.id }
    _uiState.update {
      updateUndoRedoFlags(
        it.copy(
          objects = remaining,
          selectedObjectId = remaining.firstOrNull()?.id,
          statusMessage = "Deleted ${sel.name}",
        )
      )
    }
  }

  fun addPrimitive(type: AddPrimitiveType) {
    pushUndoSnapshot()
    val count = _uiState.value.objects.count { it.name.startsWith(type.label) } + 1
    val id = "${type.name.lowercase()}_${UUID.randomUUID().toString().take(5)}"
    val spawnOffset = Vec3(((count - 1) % 3 - 1) * 1.4f, 0f, 0f)
    val newObj =
      when (type) {
        AddPrimitiveType.CUBE ->
          SceneObject(
            id = id,
            name = "Cube.$count",
            type = SceneObjectType.MESH,
            position = spawnOffset,
            mesh = MeshFactory.createCubeMesh(),
            material = MaterialProps(baseColorArgb = 0xFF60A5FA.toInt()),
          )
        AddPrimitiveType.SPHERE ->
          SceneObject(
            id = id,
            name = "Sphere.$count",
            type = SceneObjectType.MESH,
            position = spawnOffset,
            mesh = MeshFactory.createSphereMesh(),
            material = MaterialProps(baseColorArgb = 0xFF38BDF8.toInt()),
          )
        AddPrimitiveType.CYLINDER ->
          SceneObject(
            id = id,
            name = "Cylinder.$count",
            type = SceneObjectType.MESH,
            position = spawnOffset,
            mesh = MeshFactory.createCylinderMesh(),
            material = MaterialProps(baseColorArgb = 0xFF818CF8.toInt()),
          )
        AddPrimitiveType.PLANE ->
          SceneObject(
            id = id,
            name = "Plane.$count",
            type = SceneObjectType.MESH,
            position = spawnOffset,
            mesh = MeshFactory.createPlaneMesh(),
            material = MaterialProps(baseColorArgb = 0xFF475569.toInt()),
          )
        AddPrimitiveType.LIGHT ->
          SceneObject(
            id = id,
            name = "Light.$count",
            type = SceneObjectType.LIGHT,
            position = Vec3(2f, 4f, 2f),
            lightIntensity = 1.0f,
          )
        AddPrimitiveType.CAMERA ->
          SceneObject(
            id = id,
            name = "Camera.$count",
            type = SceneObjectType.CAMERA,
            position = Vec3(-4f, 3f, 5f),
            rotation = Vec3(-18f, -35f, 0f),
            cameraFov = 50f,
          )
      }
    _uiState.update {
      updateUndoRedoFlags(
        it.copy(
          objects = it.objects + newObj,
          selectedObjectId = newObj.id,
          statusMessage = "Added ${newObj.name}",
        )
      )
    }
  }

  fun setInspectorTab(tab: InspectorTab) {
    _uiState.update { it.copy(inspectorTab = tab) }
  }

  fun setTimelineTab(tab: TimelineDockTab) {
    _uiState.update { it.copy(timelineTab = tab) }
  }

  fun setCameraMode(mode: ViewportCameraMode) {
    _uiState.update { it.copy(cameraMode = mode) }
  }

  fun orbitCameraBy(deltaYaw: Float, deltaPitch: Float) {
    _uiState.update { state ->
      val cam = state.orbitCamera
      state.copy(
        cameraMode =
          if (state.cameraMode != ViewportCameraMode.PERSPECTIVE && state.cameraMode != ViewportCameraMode.SCENE_CAMERA)
            ViewportCameraMode.PERSPECTIVE
          else state.cameraMode,
        orbitCamera =
          cam.copy(
            yawDeg = (cam.yawDeg + deltaYaw) % 360f,
            pitchDeg = (cam.pitchDeg + deltaPitch).coerceIn(-85f, 85f),
          ),
      )
    }
  }

  fun zoomCameraBy(factor: Float) {
    _uiState.update { state ->
      val cam = state.orbitCamera
      state.copy(
        orbitCamera = cam.copy(distance = (cam.distance / factor).coerceIn(2.2f, 28f))
      )
    }
  }

  fun panCameraBy(dxScreen: Float, dyScreen: Float) {
    _uiState.update { state ->
      val basis = computeCameraBasis(state)
      val sensitivity = state.orbitCamera.distance * 0.002f
      val offset = -basis.right * (dxScreen * sensitivity) + basis.up * (dyScreen * sensitivity)
      state.copy(orbitCamera = state.orbitCamera.copy(target = state.orbitCamera.target + offset))
    }
  }

  fun computeCameraBasis(state: StudioUiState = _uiState.value): CameraBasis {
    when (state.cameraMode) {
      ViewportCameraMode.FRONT ->
        return CameraBasis(
          eye = Vec3(0f, 1.2f, 10f),
          forward = Vec3(0f, 0f, -1f),
          right = Vec3(1f, 0f, 0f),
          up = Vec3(0f, 1f, 0f),
          fovDeg = 45f,
          isOrthographic = true,
          orthoZoom = 8.5f / state.orbitCamera.distance,
        )
      ViewportCameraMode.TOP ->
        return CameraBasis(
          eye = Vec3(0f, 12f, 0f),
          forward = Vec3(0f, -1f, 0f),
          right = Vec3(1f, 0f, 0f),
          up = Vec3(0f, 0f, -1f),
          fovDeg = 45f,
          isOrthographic = true,
          orthoZoom = 8.5f / state.orbitCamera.distance,
        )
      ViewportCameraMode.SIDE ->
        return CameraBasis(
          eye = Vec3(10f, 1.2f, 0f),
          forward = Vec3(-1f, 0f, 0f),
          right = Vec3(0f, 0f, -1f),
          up = Vec3(0f, 1f, 0f),
          fovDeg = 45f,
          isOrthographic = true,
          orthoZoom = 8.5f / state.orbitCamera.distance,
        )
      ViewportCameraMode.SCENE_CAMERA -> {
        val sceneCam = state.objects.firstOrNull { it.type == SceneObjectType.CAMERA }
        if (sceneCam != null) {
          val target = Vec3(0f, 1.1f, 0f)
          val fwd = (target - sceneCam.position).normalized()
          val worldUp = Vec3(0f, 1f, 0f)
          val right = fwd.cross(worldUp).normalized()
          val up = right.cross(fwd).normalized()
          return CameraBasis(
            eye = sceneCam.position,
            forward = fwd,
            right = right,
            up = up,
            fovDeg = sceneCam.cameraFov,
          )
        }
      }
      ViewportCameraMode.PERSPECTIVE -> Unit
    }

    val cam = state.orbitCamera
    val yaw = cam.yawDeg.toRadians()
    val pitch = cam.pitchDeg.toRadians()
    val eye =
      Vec3(
        cam.target.x + cam.distance * cos(pitch) * sin(yaw),
        cam.target.y + cam.distance * sin(pitch),
        cam.target.z + cam.distance * cos(pitch) * cos(yaw),
      )
    val fwd = (cam.target - eye).normalized()
    val worldUp = Vec3(0f, 1f, 0f)
    val right = fwd.cross(worldUp).let { if (it.lengthSquared() < 1e-5f) Vec3(1f, 0f, 0f) else it.normalized() }
    val up = right.cross(fwd).normalized()
    return CameraBasis(eye = eye, forward = fwd, right = right, up = up, fovDeg = cam.fovDeg)
  }

  fun updateSelectedTransform(
    position: Vec3? = null,
    rotation: Vec3? = null,
    scale: Vec3? = null,
    recordUndo: Boolean = true,
  ) {
    val selId = _uiState.value.selectedObjectId ?: return
    if (recordUndo) pushUndoSnapshot()
    _uiState.update { state ->
      val updated =
        state.objects.map { obj ->
          if (obj.id != selId) obj
          else
            obj.copy(
              position = position ?: obj.position,
              rotation = rotation ?: obj.rotation,
              scale = scale ?: obj.scale,
            )
        }
      updateUndoRedoFlags(state.copy(objects = updated))
    }
  }

  fun nudgeSelectedTransform(
    deltaPos: Vec3 = Vec3.ZERO,
    deltaRot: Vec3 = Vec3.ZERO,
    deltaScale: Vec3 = Vec3.ZERO,
    recordUndo: Boolean = false,
  ) {
    val sel = _uiState.value.selectedObject ?: return
    updateSelectedTransform(
      position = sel.position + deltaPos,
      rotation = sel.rotation + deltaRot,
      scale =
        Vec3(
          (sel.scale.x + deltaScale.x).coerceAtLeast(0.1f),
          (sel.scale.y + deltaScale.y).coerceAtLeast(0.1f),
          (sel.scale.z + deltaScale.z).coerceAtLeast(0.1f),
        ),
      recordUndo = recordUndo,
    )
  }

  fun beginViewportGesture() {
    val tool = _uiState.value.activeTool
    if (tool != StudioTool.SELECT && tool != StudioTool.CAMERA_TOOL) {
      pushUndoSnapshot()
    }
  }

  /** Handles dragging in the 3D viewport depending on active modeling/sculpt/transform tool. */
  fun handleViewportDrag(
    screenPos: Vec2,
    dragDelta: Vec2,
    viewportWidth: Float,
    viewportHeight: Float,
  ) {
    val state = _uiState.value
    val tool = state.activeTool
    val sel = state.selectedObject
    val basis = computeCameraBasis(state)

    when (tool) {
      StudioTool.SELECT, StudioTool.CAMERA_TOOL -> {
        if (tool == StudioTool.CAMERA_TOOL && state.cameraMode == ViewportCameraMode.SCENE_CAMERA) {
          // Move scene camera object directly
          val sceneCam = state.objects.firstOrNull { it.type == SceneObjectType.CAMERA } ?: return
          val moveVec =
            basis.right * (-dragDelta.x * 0.015f) + basis.up * (dragDelta.y * 0.015f)
          _uiState.update { s ->
            s.copy(
              objects =
                s.objects.map {
                  if (it.id == sceneCam.id) it.copy(position = it.position + moveVec) else it
                }
            )
          }
        } else {
          orbitCameraBy(deltaYaw = -dragDelta.x * 0.35f, deltaPitch = dragDelta.y * 0.3f)
        }
      }
      StudioTool.MOVE -> {
        if (sel != null) {
          val speed = state.orbitCamera.distance * 0.0022f
          val worldDelta = basis.right * (dragDelta.x * speed) - basis.up * (dragDelta.y * speed)
          nudgeSelectedTransform(deltaPos = worldDelta)
        }
      }
      StudioTool.ROTATE -> {
        if (sel != null) {
          nudgeSelectedTransform(
            deltaRot = Vec3(dragDelta.y * 0.45f, dragDelta.x * 0.45f, 0f)
          )
        }
      }
      StudioTool.SCALE -> {
        if (sel != null) {
          val sDelta = (dragDelta.x - dragDelta.y) * 0.005f
          nudgeSelectedTransform(deltaScale = Vec3(sDelta, sDelta, sDelta))
        }
      }
      StudioTool.TRANSFORM -> {
        if (sel != null) {
          val speed = state.orbitCamera.distance * 0.002f
          val worldDelta = basis.right * (dragDelta.x * speed) - basis.up * (dragDelta.y * speed)
          nudgeSelectedTransform(deltaPos = worldDelta)
        }
      }
      StudioTool.SCULPT, StudioTool.SMOOTH, StudioTool.GRAB, StudioTool.TEXTURE_PAINT -> {
        if (sel != null && sel.mesh != null) {
          val hit = raycastObject(screenPos, sel, basis, viewportWidth, viewportHeight, state.currentFrame)
          if (hit != null) {
            val (localHit, localNormal) = hit
            val newMesh =
              when (tool) {
                StudioTool.SCULPT ->
                  MeshOperations.applySculptBrush(
                    sel.mesh,
                    localHit,
                    localNormal,
                    state.toolSettings.sculptRadius,
                    state.toolSettings.sculptStrength,
                    SculptMode.INFLATE,
                  )
                StudioTool.SMOOTH ->
                  MeshOperations.applySculptBrush(
                    sel.mesh,
                    localHit,
                    localNormal,
                    state.toolSettings.sculptRadius,
                    state.toolSettings.smoothFactor,
                    SculptMode.SMOOTH,
                  )
                StudioTool.GRAB -> {
                  val speed = state.orbitCamera.distance * 0.0028f
                  val worldGrab = basis.right * (dragDelta.x * speed) - basis.up * (dragDelta.y * speed)
                  val (pos, rot, scl) = sel.evaluatedTransformAt(state.currentFrame)
                  val localGrab =
                    (pos + worldGrab).worldToLocal(pos, rot, scl)
                  MeshOperations.applySculptBrush(
                    sel.mesh,
                    localHit,
                    localNormal,
                    state.toolSettings.sculptRadius,
                    1f,
                    SculptMode.GRAB,
                    grabDeltaLocal = localGrab,
                  )
                }
                StudioTool.TEXTURE_PAINT ->
                  MeshOperations.paintFaces(
                    sel.mesh,
                    localHit,
                    state.toolSettings.paintRadius,
                    state.toolSettings.paintColorArgb,
                  )
                else -> sel.mesh
              }
            updateSelectedMesh(newMesh, recordUndo = false)
          } else {
            // If user misses mesh, allow smooth camera orbit
            orbitCameraBy(deltaYaw = -dragDelta.x * 0.25f, deltaPitch = dragDelta.y * 0.25f)
          }
        }
      }
      else -> {
        orbitCameraBy(deltaYaw = -dragDelta.x * 0.35f, deltaPitch = dragDelta.y * 0.3f)
      }
    }
  }

  /** Handles single tap on viewport to select an object or face/bone in 3D space. */
  fun handleViewportTap(screenPos: Vec2, viewportWidth: Float, viewportHeight: Float) {
    val state = _uiState.value
    val basis = computeCameraBasis(state)
    val (rayOrig, rayDir) = screenRay(screenPos, basis, viewportWidth, viewportHeight)

    var bestObjId: String? = null
    var bestFaceIdx: Int? = null
    var bestDist = Float.POSITIVE_INFINITY

    state.objects.filter { it.visible && it.mesh != null }.forEach { obj ->
      val mesh = obj.mesh!!
      val (pos, rot, scl) = obj.evaluatedTransformAt(state.currentFrame)
      val verts = mesh.deformedVertices().map { it.localToWorld(pos, rot, scl) }
      mesh.faces.forEachIndexed { fIdx, face ->
        for (i in 1 until face.indices.size - 1) {
          val v0 = verts.getOrNull(face.indices[0]) ?: continue
          val v1 = verts.getOrNull(face.indices[i]) ?: continue
          val v2 = verts.getOrNull(face.indices[i + 1]) ?: continue
          val t = rayTriangleIntersect(rayOrig, rayDir, v0, v1, v2)
          if (t != null && t < bestDist) {
            bestDist = t
            bestObjId = obj.id
            bestFaceIdx = fIdx
          }
        }
      }
    }

    if (bestObjId != null) {
      val hitId = bestObjId!!
      val hitFace = bestFaceIdx
      _uiState.update { s ->
        val updatedObjs =
          if (hitId == s.selectedObjectId && hitFace != null) {
            s.objects.map { o ->
              if (o.id == hitId && o.mesh != null) {
                o.copy(mesh = o.mesh.copy(selectedFaceIndices = setOf(hitFace)))
              } else o
            }
          } else s.objects
        val firstBone = updatedObjs.firstOrNull { it.id == hitId }?.mesh?.bones?.firstOrNull()?.id
        s.copy(
          objects = updatedObjs,
          selectedObjectId = hitId,
          toolSettings = s.toolSettings.copy(activeBoneId = firstBone ?: s.toolSettings.activeBoneId),
          statusMessage = "Selected ${updatedObjs.firstOrNull { it.id == hitId }?.name}",
        )
      }
    }
  }

  private fun raycastObject(
    screenPos: Vec2,
    obj: SceneObject,
    basis: CameraBasis,
    viewportWidth: Float,
    viewportHeight: Float,
    frame: Int,
  ): Pair<Vec3, Vec3>? {
    val mesh = obj.mesh ?: return null
    val (rayOrig, rayDir) = screenRay(screenPos, basis, viewportWidth, viewportHeight)
    val (pos, rot, scl) = obj.evaluatedTransformAt(frame)
    val verts = mesh.deformedVertices()
    var bestT = Float.POSITIVE_INFINITY
    var bestFaceIdx = -1

    mesh.faces.forEachIndexed { fIdx, face ->
      for (i in 1 until face.indices.size - 1) {
        val v0 = verts.getOrNull(face.indices[0])?.localToWorld(pos, rot, scl) ?: continue
        val v1 = verts.getOrNull(face.indices[i])?.localToWorld(pos, rot, scl) ?: continue
        val v2 = verts.getOrNull(face.indices[i + 1])?.localToWorld(pos, rot, scl) ?: continue
        val t = rayTriangleIntersect(rayOrig, rayDir, v0, v1, v2)
        if (t != null && t < bestT) {
          bestT = t
          bestFaceIdx = fIdx
        }
      }
    }

    if (bestFaceIdx < 0) return null
    val worldHit = rayOrig + rayDir * bestT
    val localHit = worldHit.worldToLocal(pos, rot, scl)
    val localNormal = mesh.faceNormal(mesh.faces[bestFaceIdx], verts)
    return localHit to localNormal
  }

  private fun updateSelectedMesh(newMesh: Mesh3D, recordUndo: Boolean = true) {
    val selId = _uiState.value.selectedObjectId ?: return
    if (recordUndo) pushUndoSnapshot()
    _uiState.update { state ->
      val updated = state.objects.map { if (it.id == selId) it.copy(mesh = newMesh) else it }
      updateUndoRedoFlags(state.copy(objects = updated))
    }
  }

  // ---- Mesh Modeling Actions (Extrude, Inset, Bevel, Loop Cut, Boolean, Mirror, Smooth) ----

  fun applyExtrude() {
    val mesh = _uiState.value.selectedObject?.mesh ?: return
    val dist = _uiState.value.toolSettings.extrudeDistance
    updateSelectedMesh(MeshOperations.extrudeFaces(mesh, dist))
    setStatus("Extruded face by ${"%.2f".format(dist)}")
  }

  fun applyInset() {
    val mesh = _uiState.value.selectedObject?.mesh ?: return
    val amt = _uiState.value.toolSettings.insetAmount
    updateSelectedMesh(MeshOperations.insetFaces(mesh, amt))
    setStatus("Inset face (${(amt * 100).toInt()}%)")
  }

  fun applyBevel() {
    val mesh = _uiState.value.selectedObject?.mesh ?: return
    val amt = _uiState.value.toolSettings.bevelAmount
    updateSelectedMesh(MeshOperations.bevelMesh(mesh, amt))
    setStatus("Beveled edges (${"%.2f".format(amt)})")
  }

  fun applyLoopCut() {
    val mesh = _uiState.value.selectedObject?.mesh ?: return
    val s = _uiState.value.toolSettings
    updateSelectedMesh(MeshOperations.loopCut(mesh, s.loopCutAxis, s.loopCutRatio))
    setStatus("Added ${s.loopCutAxis.label}-axis Loop Cut")
  }

  fun applyMirror() {
    val mesh = _uiState.value.selectedObject?.mesh ?: return
    val axis = _uiState.value.toolSettings.mirrorAxis
    updateSelectedMesh(MeshOperations.mirrorMesh(mesh, axis))
    setStatus("Mirrored mesh across ${axis.label} plane")
  }

  fun applyBoolean() {
    val state = _uiState.value
    val target = state.selectedObject ?: return
    if (target.mesh == null) return
    val cutter =
      state.objects.firstOrNull { it.id == state.toolSettings.booleanTargetId && it.id != target.id && it.mesh != null }
        ?: state.objects.firstOrNull { it.id != target.id && it.mesh != null }
        ?: return
    val result = MeshOperations.booleanOperation(target, cutter, state.toolSettings.booleanOp)
    updateSelectedMesh(result)
    setStatus("Applied Boolean ${state.toolSettings.booleanOp.label} with ${cutter.name}")
  }

  fun applyGlobalSmooth() {
    val mesh = _uiState.value.selectedObject?.mesh ?: return
    updateSelectedMesh(MeshOperations.smoothMesh(mesh, _uiState.value.toolSettings.smoothFactor))
    setStatus("Applied Laplacian Smooth")
  }

  // ---- Rigging & Bone Tool ----

  fun autoRigSelected() {
    val mesh = _uiState.value.selectedObject?.mesh ?: return
    val rigged = MeshOperations.autoRigMesh(mesh)
    updateSelectedMesh(rigged)
    _uiState.update {
      it.copy(
        toolSettings =
          it.toolSettings.copy(
            showBonesOverlay = true,
            activeBoneId = rigged.bones.firstOrNull()?.id,
          ),
        statusMessage = "Auto-rigged ${rigged.bones.size} bones",
      )
    }
  }

  fun addBoneToSelected() {
    val mesh = _uiState.value.selectedObject?.mesh ?: return
    val parentBone =
      mesh.bones.firstOrNull { it.id == _uiState.value.toolSettings.activeBoneId } ?: mesh.bones.lastOrNull()
    val head = parentBone?.tail ?: Vec3(0f, 1.0f, 0f)
    val tail = head + Vec3(0f, 0.55f, 0f)
    val newId = "bone_${mesh.bones.size + 1}"
    val newBone =
      Bone3D(
        id = newId,
        name = "Bone.${mesh.bones.size + 1}",
        parentId = parentBone?.id,
        head = head,
        tail = tail,
      )
    updateSelectedMesh(mesh.copy(bones = mesh.bones + newBone))
    _uiState.update {
      it.copy(
        toolSettings = it.toolSettings.copy(activeBoneId = newId, showBonesOverlay = true),
        statusMessage = "Added ${newBone.name}",
      )
    }
  }

  fun selectBone(boneId: String) {
    _uiState.update { it.copy(toolSettings = it.toolSettings.copy(activeBoneId = boneId)) }
  }

  fun rotateActiveBone(deltaEuler: Vec3) {
    val sel = _uiState.value.selectedObject ?: return
    val mesh = sel.mesh ?: return
    val activeId = _uiState.value.toolSettings.activeBoneId ?: return
    val updatedBones =
      mesh.bones.map { b ->
        if (b.id == activeId) b.copy(rotationEuler = b.rotationEuler + deltaEuler) else b
      }
    updateSelectedMesh(mesh.copy(bones = updatedBones), recordUndo = false)
  }

  fun toggleBonesOverlay() {
    _uiState.update {
      it.copy(toolSettings = it.toolSettings.copy(showBonesOverlay = !it.toolSettings.showBonesOverlay))
    }
  }

  // ---- UV Mapping, Texture Paint, Material Editor, Camera Tool ----

  fun applyUvProjection(mode: UvProjectionMode) {
    val sel = _uiState.value.selectedObject ?: return
    val mesh = sel.mesh ?: return
    pushUndoSnapshot()
    val updatedMesh = MeshOperations.projectUVs(mesh, mode)
    _uiState.update { state ->
      val updatedObjs =
        state.objects.map {
          if (it.id == sel.id) it.copy(mesh = updatedMesh, uvProjection = mode) else it
        }
      updateUndoRedoFlags(
        state.copy(
          objects = updatedObjs,
          toolSettings = state.toolSettings.copy(showUvPreview = true),
          statusMessage = "Projected ${mode.label} UVs",
        )
      )
    }
  }

  fun updateSelectedMaterial(transform: (MaterialProps) -> MaterialProps) {
    val selId = _uiState.value.selectedObjectId ?: return
    _uiState.update { state ->
      state.copy(
        objects =
          state.objects.map { obj ->
            if (obj.id == selId) obj.copy(material = transform(obj.material)) else obj
          }
      )
    }
  }

  fun updateSceneCameraFov(fov: Float) {
    val cam = _uiState.value.objects.firstOrNull { it.type == SceneObjectType.CAMERA } ?: return
    _uiState.update { state ->
      state.copy(
        objects =
          state.objects.map { if (it.id == cam.id) it.copy(cameraFov = fov.coerceIn(20f, 100f)) else it }
      )
    }
  }

  fun updateToolSettings(transform: (ToolSettings) -> ToolSettings) {
    _uiState.update { it.copy(toolSettings = transform(it.toolSettings)) }
  }

  // ---- Timeline & Keyframe Animation ----

  fun seekToFrame(frame: Int) {
    val clamped = frame.coerceIn(0, _uiState.value.totalFrames)
    _uiState.update { state ->
      val syncedObjects =
        state.objects.map { obj ->
          if (obj.keyframes.isNotEmpty()) {
            val (p, r, s) = obj.evaluatedTransformAt(clamped)
            obj.copy(position = p, rotation = r, scale = s)
          } else obj
        }
      state.copy(currentFrame = clamped, objects = syncedObjects)
    }
  }

  fun togglePlayPause() {
    val currentlyPlaying = _uiState.value.isPlaying
    if (currentlyPlaying) {
      playbackJob?.cancel()
      _uiState.update { it.copy(isPlaying = false) }
    } else {
      _uiState.update { it.copy(isPlaying = true) }
      playbackJob?.cancel()
      playbackJob =
        viewModelScope.launch {
          while (true) {
            val s = _uiState.value
            val intervalMs = (33L / s.playbackSpeed).toLong().coerceIn(10L, 120L)
            delay(intervalMs)
            val next = s.currentFrame + 1
            if (next > s.totalFrames) {
              if (s.isLooping) seekToFrame(0)
              else {
                _uiState.update { it.copy(isPlaying = false) }
                break
              }
            } else {
              seekToFrame(next)
            }
          }
        }
    }
  }

  fun toggleLoop() {
    _uiState.update { it.copy(isLooping = !it.isLooping) }
  }

  fun setPlaybackSpeed(speed: Float) {
    _uiState.update { it.copy(playbackSpeed = speed) }
  }

  fun toggleKeyframeAtCurrentFrame() {
    val state = _uiState.value
    val sel = state.selectedObject ?: return
    val frame = state.currentFrame
    pushUndoSnapshot()
    val existing = sel.keyframes.any { it.frame == frame }
    val updatedKfs =
      if (existing) {
        sel.keyframes.filterNot { it.frame == frame }
      } else {
        (sel.keyframes + KeyframePose(frame, sel.position, sel.rotation, sel.scale)).sortedBy { it.frame }
      }
    _uiState.update { s ->
      val updatedObjs = s.objects.map { if (it.id == sel.id) it.copy(keyframes = updatedKfs) else it }
      updateUndoRedoFlags(
        s.copy(
          objects = updatedObjs,
          statusMessage = if (existing) "Removed keyframe @ $frame" else "Inserted keyframe @ $frame",
        )
      )
    }
  }

  fun insertKeyframeAtCurrentFrame() {
    val state = _uiState.value
    val sel = state.selectedObject ?: return
    val frame = state.currentFrame
    pushUndoSnapshot()
    val updatedKfs =
      (sel.keyframes.filterNot { it.frame == frame } +
        KeyframePose(frame, sel.position, sel.rotation, sel.scale))
        .sortedBy { it.frame }
    _uiState.update { s ->
      val updatedObjs = s.objects.map { if (it.id == sel.id) it.copy(keyframes = updatedKfs) else it }
      updateUndoRedoFlags(
        s.copy(objects = updatedObjs, statusMessage = "Keyframed ${sel.name} @ frame $frame")
      )
    }
  }

  // ---- Render & Export Controls ----

  fun setRenderResolution(res: RenderResolution) {
    _uiState.update { it.copy(renderResolution = res) }
  }

  fun setExportFormat(fmt: ExportFormat) {
    _uiState.update { it.copy(exportFormat = fmt) }
  }

  fun openRenderModal() {
    _uiState.update { it.copy(showRenderModal = true, isRendering = true, renderProgress = 0f) }
    renderJob?.cancel()
    renderJob =
      viewModelScope.launch {
        for (i in 1..20) {
          delay(45L)
          _uiState.update { it.copy(renderProgress = i / 20f) }
        }
        _uiState.update { it.copy(isRendering = false, renderProgress = 1f) }
      }
  }

  fun closeRenderModal() {
    renderJob?.cancel()
    _uiState.update {
      it.copy(
        showRenderModal = false,
        isRendering = false,
        workspaceMode = if (it.workspaceMode == WorkspaceMode.RENDER) WorkspaceMode.MODEL else it.workspaceMode,
      )
    }
  }

  fun openExportModal() {
    _uiState.update { it.copy(showExportModal = true) }
  }

  fun closeExportModal() {
    _uiState.update {
      it.copy(
        showExportModal = false,
        workspaceMode = if (it.workspaceMode == WorkspaceMode.EXPORT) WorkspaceMode.MODEL else it.workspaceMode,
      )
    }
  }

  fun openSettingsModal() {
    _uiState.update { it.copy(showSettingsModal = true) }
  }

  fun closeSettingsModal() {
    _uiState.update { it.copy(showSettingsModal = false) }
  }

  fun toggleGrid() {
    _uiState.update { it.copy(showGrid = !it.showGrid) }
  }

  fun toggleGizmos() {
    _uiState.update { it.copy(showGizmos = !it.showGizmos) }
  }

  fun setStatus(message: String?) {
    _uiState.update { it.copy(statusMessage = message) }
  }

  fun generateObjExport(): String = MeshOperations.exportSceneToObj(_uiState.value.objects)
}
