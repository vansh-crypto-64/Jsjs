package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.engine.Mesh3D
import com.example.engine.Vec3

enum class WorkspaceMode(val label: String) {
  MODEL("Model"),
  ANIMATE("Animate"),
  RENDER("Render"),
  EXPORT("Export"),
}

enum class StudioTool(
  val label: String,
  val category: ToolCategory,
) {
  SELECT("Select", ToolCategory.TRANSFORM),
  MOVE("Move", ToolCategory.TRANSFORM),
  ROTATE("Rotate", ToolCategory.TRANSFORM),
  SCALE("Scale", ToolCategory.TRANSFORM),
  TRANSFORM("Transform", ToolCategory.TRANSFORM),
  EXTRUDE("Extrude", ToolCategory.MODELING),
  INSET("Inset", ToolCategory.MODELING),
  BEVEL("Bevel", ToolCategory.MODELING),
  LOOP_CUT("Loop Cut", ToolCategory.MODELING),
  BOOLEAN("Boolean", ToolCategory.MODELING),
  MIRROR("Mirror", ToolCategory.MODELING),
  SCULPT("Sculpt", ToolCategory.SCULPT),
  SMOOTH("Smooth", ToolCategory.SCULPT),
  GRAB("Grab", ToolCategory.SCULPT),
  RIGGING("Rigging", ToolCategory.RIG_ANIM),
  BONE_TOOL("Bone Tool", ToolCategory.RIG_ANIM),
  KEYFRAME("Keyframe", ToolCategory.RIG_ANIM),
  UV_MAPPING("UV Mapping", ToolCategory.LOOKDEV),
  TEXTURE_PAINT("Texture Paint", ToolCategory.LOOKDEV),
  MATERIAL_EDITOR("Material Editor", ToolCategory.LOOKDEV),
  CAMERA_TOOL("Camera Tool", ToolCategory.LOOKDEV),
}

enum class ToolCategory(val label: String) {
  TRANSFORM("Transform"),
  MODELING("Mesh"),
  SCULPT("Sculpt"),
  RIG_ANIM("Rig & Anim"),
  LOOKDEV("LookDev"),
}

enum class AddPrimitiveType(val label: String) {
  CUBE("Cube"),
  SPHERE("Sphere"),
  CYLINDER("Cylinder"),
  PLANE("Plane"),
  LIGHT("Light"),
  CAMERA("Camera"),
}

enum class SceneObjectType {
  MESH,
  LIGHT,
  CAMERA,
}

enum class ShadingMode(val label: String) {
  SOLID("Solid"),
  WIREFRAME("Wireframe"),
  CHECKER_UV("Checker UV"),
  XRAY("X-Ray"),
}

enum class UvProjectionMode(val label: String) {
  BOX("Box"),
  PLANAR("Planar"),
  CYLINDRICAL("Cylindrical"),
  SPHERICAL("Spherical"),
}

enum class BooleanOpType(val label: String) {
  UNION("Union"),
  DIFFERENCE("Difference"),
  INTERSECT("Intersect"),
}

enum class Axis(val label: String) {
  X("X"),
  Y("Y"),
  Z("Z"),
}

enum class ViewportCameraMode(val label: String) {
  PERSPECTIVE("Perspective"),
  FRONT("Front"),
  TOP("Top"),
  SIDE("Side"),
  SCENE_CAMERA("Camera View"),
}

enum class InspectorTab(val label: String) {
  SCENE("Scene"),
  OBJECT("Object"),
  MATERIAL("Material"),
}

enum class TimelineDockTab(val label: String) {
  TIMELINE("Timeline"),
  DOPE_SHEET("Dope Sheet"),
  GRAPH_EDITOR("Graph Editor"),
}

enum class RenderResolution(val label: String, val width: Int, val height: Int) {
  HD_720P("720p (HD)", 1280, 720),
  FHD_1080P("1080p (FHD)", 1920, 1080),
  UHD_4K("4K (UHD)", 3840, 2160),
}

enum class ExportFormat(val label: String, val ext: String) {
  MP4("MP4", "mp4"),
  PNG("PNG Frame", "png"),
  OBJ("Wavefront OBJ", "obj"),
  JSON("Scene JSON", "json"),
}

data class MaterialProps(
  val baseColorArgb: Int = 0xFF60A5FA.toInt(),
  val metallic: Float = 0.2f,
  val roughness: Float = 0.45f,
  val emission: Float = 0.0f,
  val wireframeOverlay: Boolean = false,
  val shadingMode: ShadingMode = ShadingMode.SOLID,
) {
  val baseColor: Color get() = Color(baseColorArgb)
}

data class KeyframePose(
  val frame: Int,
  val position: Vec3,
  val rotation: Vec3,
  val scale: Vec3,
)

data class SceneObject(
  val id: String,
  val name: String,
  val type: SceneObjectType,
  val visible: Boolean = true,
  val position: Vec3 = Vec3.ZERO,
  val rotation: Vec3 = Vec3.ZERO,
  val scale: Vec3 = Vec3.ONE,
  val mesh: Mesh3D? = null,
  val material: MaterialProps = MaterialProps(),
  val keyframes: List<KeyframePose> = emptyList(),
  val lightIntensity: Float = 1.0f,
  val cameraFov: Float = 50f,
  val uvProjection: UvProjectionMode = UvProjectionMode.BOX,
) {
  fun evaluatedTransformAt(frame: Int): Triple<Vec3, Vec3, Vec3> {
    if (keyframes.isEmpty()) return Triple(position, rotation, scale)
    val sorted = keyframes.sortedBy { it.frame }
    if (frame <= sorted.first().frame) {
      val k = sorted.first()
      return Triple(k.position, k.rotation, k.scale)
    }
    if (frame >= sorted.last().frame) {
      val k = sorted.last()
      return Triple(k.position, k.rotation, k.scale)
    }
    for (i in 0 until sorted.size - 1) {
      val a = sorted[i]
      val b = sorted[i + 1]
      if (frame in a.frame..b.frame) {
        val span = (b.frame - a.frame).coerceAtLeast(1)
        val rawT = (frame - a.frame).toFloat() / span.toFloat()
        // Smoothstep interpolation
        val t = rawT * rawT * (3f - 2f * rawT)
        return Triple(
          a.position.lerp(b.position, t),
          a.rotation.lerp(b.rotation, t),
          a.scale.lerp(b.scale, t),
        )
      }
    }
    return Triple(position, rotation, scale)
  }
}

data class OrbitCameraState(
  val yawDeg: Float = 38f,
  val pitchDeg: Float = 24f,
  val distance: Float = 8.5f,
  val target: Vec3 = Vec3(0f, 1.0f, 0f),
  val fovDeg: Float = 48f,
)

data class ToolSettings(
  val extrudeDistance: Float = 0.45f,
  val insetAmount: Float = 0.28f,
  val bevelAmount: Float = 0.16f,
  val loopCutAxis: Axis = Axis.Y,
  val loopCutRatio: Float = 0.5f,
  val mirrorAxis: Axis = Axis.X,
  val booleanOp: BooleanOpType = BooleanOpType.UNION,
  val booleanTargetId: String? = null,
  val sculptRadius: Float = 0.75f,
  val sculptStrength: Float = 0.22f,
  val smoothFactor: Float = 0.35f,
  val paintColorArgb: Int = 0xFF38BDF8.toInt(),
  val paintRadius: Float = 0.65f,
  val showBonesOverlay: Boolean = true,
  val showUvPreview: Boolean = false,
  val activeBoneId: String? = null,
)
