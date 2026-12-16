package com.example.engine

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class Face3D(
  val indices: List<Int>,
  val uvs: List<Vec2> = emptyList(),
  val paintColorArgb: Int? = null,
)

data class Bone3D(
  val id: String,
  val name: String,
  val parentId: String? = null,
  val head: Vec3,
  val tail: Vec3,
  val rotationEuler: Vec3 = Vec3.ZERO,
)

data class Mesh3D(
  val vertices: List<Vec3>,
  val faces: List<Face3D>,
  val bones: List<Bone3D> = emptyList(),
  /** Maps vertex index -> boneId for skeletal deformation */
  val vertexBoneBindings: Map<Int, String> = emptyMap(),
  val selectedFaceIndices: Set<Int> = emptySet(),
  val selectedVertexIndices: Set<Int> = emptySet(),
) {
  fun faceNormal(face: Face3D, verts: List<Vec3> = vertices): Vec3 {
    if (face.indices.size < 3) return Vec3(0f, 1f, 0f)
    val v0 = verts.getOrNull(face.indices[0]) ?: return Vec3(0f, 1f, 0f)
    val v1 = verts.getOrNull(face.indices[1]) ?: return Vec3(0f, 1f, 0f)
    val v2 = verts.getOrNull(face.indices[2]) ?: return Vec3(0f, 1f, 0f)
    return (v1 - v0).cross(v2 - v0).normalized()
  }

  fun faceCenter(face: Face3D, verts: List<Vec3> = vertices): Vec3 {
    if (face.indices.isEmpty()) return Vec3.ZERO
    var sum = Vec3.ZERO
    face.indices.forEach { idx ->
      sum += verts.getOrNull(idx) ?: Vec3.ZERO
    }
    return sum / face.indices.size.toFloat()
  }

  /** Returns vertices deformed by the current bone pose rotations. */
  fun deformedVertices(): List<Vec3> {
    if (bones.isEmpty() || vertexBoneBindings.isEmpty()) return vertices
    val boneMap = bones.associateBy { it.id }

    // Accumulate bone rotation recursively from root
    fun totalRotationForBone(boneId: String): Pair<Vec3, Vec3> {
      val bone = boneMap[boneId] ?: return Vec3.ZERO to Vec3.ZERO
      return if (bone.parentId != null) {
        val (parentPivot, parentRot) = totalRotationForBone(bone.parentId)
        val combinedRot = parentRot + bone.rotationEuler
        val pivot = (bone.head - parentPivot).rotateEulerDeg(parentRot) + parentPivot
        pivot to combinedRot
      } else {
        bone.head to bone.rotationEuler
      }
    }

    return vertices.mapIndexed { idx, v ->
      val boneId = vertexBoneBindings[idx] ?: return@mapIndexed v
      val bone = boneMap[boneId] ?: return@mapIndexed v
      if (bone.rotationEuler == Vec3.ZERO && bone.parentId == null) return@mapIndexed v
      val (pivot, rot) = totalRotationForBone(boneId)
      if (rot == Vec3.ZERO) v else (v - bone.head).rotateEulerDeg(rot) + pivot
    }
  }
}

object MeshFactory {

  fun createCubeMesh(size: Float = 1.4f, centerY: Float = 0.7f): Mesh3D {
    val h = size * 0.5f
    val verts =
      listOf(
        Vec3(-h, centerY - h, h),   // 0
        Vec3(h, centerY - h, h),    // 1
        Vec3(h, centerY + h, h),    // 2
        Vec3(-h, centerY + h, h),   // 3
        Vec3(-h, centerY - h, -h),  // 4
        Vec3(h, centerY - h, -h),   // 5
        Vec3(h, centerY + h, -h),   // 6
        Vec3(-h, centerY + h, -h),  // 7
      )
    val quadUv = listOf(Vec2(0f, 0f), Vec2(1f, 0f), Vec2(1f, 1f), Vec2(0f, 1f))
    val faces =
      listOf(
        Face3D(listOf(0, 1, 2, 3), quadUv), // Front
        Face3D(listOf(5, 4, 7, 6), quadUv), // Back
        Face3D(listOf(4, 0, 3, 7), quadUv), // Left
        Face3D(listOf(1, 5, 6, 2), quadUv), // Right
        Face3D(listOf(3, 2, 6, 7), quadUv), // Top
        Face3D(listOf(4, 5, 1, 0), quadUv), // Bottom
      )
    return Mesh3D(verts, faces, selectedFaceIndices = setOf(4))
  }

  fun createSphereMesh(
    radius: Float = 0.85f,
    rings: Int = 8,
    segments: Int = 14,
    centerY: Float = 0.85f,
  ): Mesh3D {
    val verts = mutableListOf<Vec3>()
    for (r in 0..rings) {
      val phi = PI.toFloat() * r / rings
      val y = centerY + radius * cos(phi)
      val ringRadius = radius * sin(phi)
      for (s in 0 until segments) {
        val theta = (2f * PI.toFloat() * s) / segments
        val x = ringRadius * cos(theta)
        val z = ringRadius * sin(theta)
        verts.add(Vec3(x, y, z))
      }
    }
    val faces = mutableListOf<Face3D>()
    for (r in 0 until rings) {
      for (s in 0 until segments) {
        val nextS = (s + 1) % segments
        val a = r * segments + s
        val b = r * segments + nextS
        val c = (r + 1) * segments + nextS
        val d = (r + 1) * segments + s
        val u0 = s.toFloat() / segments
        val u1 = (s + 1).toFloat() / segments
        val v0 = r.toFloat() / rings
        val v1 = (r + 1).toFloat() / rings
        faces.add(
          Face3D(
            indices = listOf(a, d, c, b),
            uvs = listOf(Vec2(u0, v0), Vec2(u0, v1), Vec2(u1, v1), Vec2(u1, v0)),
          )
        )
      }
    }
    return Mesh3D(verts, faces, selectedFaceIndices = setOf(0))
  }

  fun createCylinderMesh(
    radius: Float = 0.65f,
    height: Float = 1.6f,
    segments: Int = 12,
    centerY: Float = 0.8f,
  ): Mesh3D {
    val verts = mutableListOf<Vec3>()
    val halfH = height * 0.5f
    // Bottom ring 0..segments-1
    for (s in 0 until segments) {
      val a = (2f * PI.toFloat() * s) / segments
      verts.add(Vec3(radius * cos(a), centerY - halfH, radius * sin(a)))
    }
    // Top ring segments..2*segments-1
    for (s in 0 until segments) {
      val a = (2f * PI.toFloat() * s) / segments
      verts.add(Vec3(radius * cos(a), centerY + halfH, radius * sin(a)))
    }
    val faces = mutableListOf<Face3D>()
    for (s in 0 until segments) {
      val next = (s + 1) % segments
      faces.add(
        Face3D(
          indices = listOf(s, next, segments + next, segments + s),
          uvs = listOf(Vec2(0f, 0f), Vec2(1f, 0f), Vec2(1f, 1f), Vec2(0f, 1f)),
        )
      )
    }
    // Top cap
    val topCap = (segments until 2 * segments).toList().reversed()
    faces.add(Face3D(topCap))
    // Bottom cap
    val bottomCap = (0 until segments).toList()
    faces.add(Face3D(bottomCap))
    return Mesh3D(verts, faces, selectedFaceIndices = setOf(faces.size - 2))
  }

  fun createPlaneMesh(size: Float = 4f, subdivisions: Int = 4, yOffset: Float = 0f): Mesh3D {
    val verts = mutableListOf<Vec3>()
    val half = size * 0.5f
    for (iz in 0..subdivisions) {
      val z = -half + (size * iz / subdivisions)
      for (ix in 0..subdivisions) {
        val x = -half + (size * ix / subdivisions)
        verts.add(Vec3(x, yOffset, z))
      }
    }
    val faces = mutableListOf<Face3D>()
    val stride = subdivisions + 1
    for (iz in 0 until subdivisions) {
      for (ix in 0 until subdivisions) {
        val a = iz * stride + ix
        val b = a + 1
        val c = (iz + 1) * stride + ix + 1
        val d = (iz + 1) * stride + ix
        faces.add(
          Face3D(
            indices = listOf(a, d, c, b),
            uvs =
              listOf(
                Vec2(ix.toFloat() / subdivisions, iz.toFloat() / subdivisions),
                Vec2(ix.toFloat() / subdivisions, (iz + 1).toFloat() / subdivisions),
                Vec2((ix + 1).toFloat() / subdivisions, (iz + 1).toFloat() / subdivisions),
                Vec2((ix + 1).toFloat() / subdivisions, iz.toFloat() / subdivisions),
              ),
          )
        )
      }
    }
    return Mesh3D(verts, faces, selectedFaceIndices = setOf(0))
  }

  /**
   * Builds a stylized articulated low-poly Player character with full skeleton & vertex bindings,
   * ready for Rigging, Bone Tool, Sculpt, Extrude, and Animation right on launch!
   */
  fun createPlayerMesh(): Mesh3D {
    val verts = mutableListOf<Vec3>()
    val faces = mutableListOf<Face3D>()
    val bindings = mutableMapOf<Int, String>()

    fun addBox(
      minX: Float,
      maxX: Float,
      minY: Float,
      maxY: Float,
      minZ: Float,
      maxZ: Float,
      boneId: String,
      colorArgb: Int? = null,
    ) {
      val base = verts.size
      verts.addAll(
        listOf(
          Vec3(minX, minY, maxZ),
          Vec3(maxX, minY, maxZ),
          Vec3(maxX, maxY, maxZ),
          Vec3(minX, maxY, maxZ),
          Vec3(minX, minY, minZ),
          Vec3(maxX, minY, minZ),
          Vec3(maxX, maxY, minZ),
          Vec3(minX, maxY, minZ),
        )
      )
      for (i in base until verts.size) bindings[i] = boneId
      val quadUv = listOf(Vec2(0f, 0f), Vec2(1f, 0f), Vec2(1f, 1f), Vec2(0f, 1f))
      faces.addAll(
        listOf(
          Face3D(listOf(base + 0, base + 1, base + 2, base + 3), quadUv, colorArgb),
          Face3D(listOf(base + 5, base + 4, base + 7, base + 6), quadUv, colorArgb),
          Face3D(listOf(base + 4, base + 0, base + 3, base + 7), quadUv, colorArgb),
          Face3D(listOf(base + 1, base + 5, base + 6, base + 2), quadUv, colorArgb),
          Face3D(listOf(base + 3, base + 2, base + 6, base + 7), quadUv, colorArgb),
          Face3D(listOf(base + 4, base + 5, base + 1, base + 0), quadUv, colorArgb),
        )
      )
    }

    // Legs
    addBox(-0.34f, -0.06f, 0.0f, 0.85f, -0.15f, 0.15f, "leg_l", 0xFF334155.toInt())
    addBox(0.06f, 0.34f, 0.0f, 0.85f, -0.15f, 0.15f, "leg_r", 0xFF334155.toInt())
    // Torso
    addBox(-0.42f, 0.42f, 0.85f, 1.75f, -0.22f, 0.22f, "spine", 0xFF2563EB.toInt())
    // Arms
    addBox(-0.70f, -0.44f, 0.92f, 1.70f, -0.14f, 0.14f, "arm_l", 0xFF38BDF8.toInt())
    addBox(0.44f, 0.70f, 0.92f, 1.70f, -0.14f, 0.14f, "arm_r", 0xFF38BDF8.toInt())
    // Head + Visor
    addBox(-0.28f, 0.28f, 1.78f, 2.34f, -0.26f, 0.26f, "head", 0xFF93C5FD.toInt())

    val bones =
      listOf(
        Bone3D("spine", "Spine", null, Vec3(0f, 0.85f, 0f), Vec3(0f, 1.75f, 0f)),
        Bone3D("head", "Head", "spine", Vec3(0f, 1.75f, 0f), Vec3(0f, 2.34f, 0f)),
        Bone3D("arm_l", "Arm_L", "spine", Vec3(-0.55f, 1.68f, 0f), Vec3(-0.55f, 0.92f, 0f)),
        Bone3D("arm_r", "Arm_R", "spine", Vec3(0.55f, 1.68f, 0f), Vec3(0.55f, 0.92f, 0f)),
        Bone3D("leg_l", "Leg_L", null, Vec3(-0.20f, 0.85f, 0f), Vec3(-0.20f, 0.0f, 0f)),
        Bone3D("leg_r", "Leg_R", null, Vec3(0.20f, 0.85f, 0f), Vec3(0.20f, 0.0f, 0f)),
      )

    return Mesh3D(
      vertices = verts,
      faces = faces,
      bones = bones,
      vertexBoneBindings = bindings,
      selectedFaceIndices = setOf(12),
    )
  }

  fun createTerrainMesh(): Mesh3D {
    val size = 8f
    val sub = 6
    val verts = mutableListOf<Vec3>()
    val half = size * 0.5f
    for (iz in 0..sub) {
      val z = -half + (size * iz / sub)
      for (ix in 0..sub) {
        val x = -half + (size * ix / sub)
        val dist = kotlin.math.sqrt(x * x + z * z)
        val hill = if (dist > 2.2f) 0.28f * sin(x * 0.8f) * cos(z * 0.8f) + 0.14f else 0f
        verts.add(Vec3(x, hill - 0.02f, z))
      }
    }
    val faces = mutableListOf<Face3D>()
    val stride = sub + 1
    for (iz in 0 until sub) {
      for (ix in 0 until sub) {
        val a = iz * stride + ix
        val b = a + 1
        val c = (iz + 1) * stride + ix + 1
        val d = (iz + 1) * stride + ix
        faces.add(Face3D(listOf(a, d, c, b)))
      }
    }
    return Mesh3D(verts, faces)
  }

  fun createTreeMesh(): Mesh3D {
    val verts = mutableListOf<Vec3>()
    val faces = mutableListOf<Face3D>()
    // Trunk cylinder (6-sided)
    val seg = 6
    val rTrunk = 0.18f
    for (s in 0 until seg) {
      val a = (2f * PI.toFloat() * s) / seg
      verts.add(Vec3(rTrunk * cos(a), 0f, rTrunk * sin(a)))
    }
    for (s in 0 until seg) {
      val a = (2f * PI.toFloat() * s) / seg
      verts.add(Vec3(rTrunk * 0.8f * cos(a), 0.9f, rTrunk * 0.8f * sin(a)))
    }
    val trunkColor = 0xFF78513A.toInt()
    for (s in 0 until seg) {
      val next = (s + 1) % seg
      faces.add(Face3D(listOf(s, next, seg + next, seg + s), paintColorArgb = trunkColor))
    }
    // Two pine foliage cones
    val leafColor = 0xFF2E7D5B.toInt()
    fun addCone(baseY: Float, tipY: Float, rad: Float) {
      val baseIdx = verts.size
      for (s in 0 until seg) {
        val a = (2f * PI.toFloat() * s) / seg
        verts.add(Vec3(rad * cos(a), baseY, rad * sin(a)))
      }
      val tipIdx = verts.size
      verts.add(Vec3(0f, tipY, 0f))
      for (s in 0 until seg) {
        val next = (s + 1) % seg
        faces.add(Face3D(listOf(baseIdx + s, baseIdx + next, tipIdx), paintColorArgb = leafColor))
      }
      faces.add(Face3D((0 until seg).map { baseIdx + it }, paintColorArgb = leafColor))
    }
    addCone(0.8f, 2.0f, 0.95f)
    addCone(1.5f, 2.7f, 0.72f)
    return Mesh3D(verts, faces)
  }

  fun createMoonMesh(): Mesh3D = createSphereMesh(radius = 0.65f, rings = 6, segments = 10, centerY = 0f)
}
