package com.example.engine

import com.example.model.Axis
import com.example.model.BooleanOpType
import com.example.model.SceneObject
import com.example.model.SceneObjectType
import com.example.model.UvProjectionMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min

enum class SculptMode {
  INFLATE,
  SMOOTH,
  GRAB,
}

object MeshOperations {

  /** Extrudes selected faces (or top-most faces if none selected) outward along their face normal. */
  fun extrudeFaces(mesh: Mesh3D, distance: Float): Mesh3D {
    val targetIndices =
      if (mesh.selectedFaceIndices.isNotEmpty()) mesh.selectedFaceIndices
      else if (mesh.faces.isNotEmpty()) setOf(0) else return mesh

    val newVerts = mesh.vertices.toMutableList()
    val newFaces = mutableListOf<Face3D>()
    val newBindings = mesh.vertexBoneBindings.toMutableMap()
    val newSelected = mutableSetOf<Int>()

    mesh.faces.forEachIndexed { faceIdx, face ->
      if (faceIdx !in targetIndices || face.indices.size < 3) {
        newFaces.add(face)
      } else {
        val normal = mesh.faceNormal(face)
        val extrudedIndices = mutableListOf<Int>()
        face.indices.forEach { vIdx ->
          val orig = newVerts[vIdx]
          val newIdx = newVerts.size
          newVerts.add(orig + normal * distance)
          mesh.vertexBoneBindings[vIdx]?.let { newBindings[newIdx] = it }
          extrudedIndices.add(newIdx)
        }
        // Side quads connecting old face edge to new face edge
        val n = face.indices.size
        for (i in 0 until n) {
          val a = face.indices[i]
          val b = face.indices[(i + 1) % n]
          val c = extrudedIndices[(i + 1) % n]
          val d = extrudedIndices[i]
          newFaces.add(
            Face3D(
              indices = listOf(a, b, c, d),
              uvs = listOf(Vec2(0f, 0f), Vec2(1f, 0f), Vec2(1f, 1f), Vec2(0f, 1f)),
              paintColorArgb = face.paintColorArgb,
            )
          )
        }
        // New extruded cap face
        newSelected.add(newFaces.size)
        newFaces.add(face.copy(indices = extrudedIndices))
      }
    }
    return mesh.copy(
      vertices = newVerts,
      faces = newFaces,
      vertexBoneBindings = newBindings,
      selectedFaceIndices = newSelected,
    )
  }

  /** Insets selected faces toward their face center and generates a clean inner ring of quads. */
  fun insetFaces(mesh: Mesh3D, insetFraction: Float): Mesh3D {
    val fraction = insetFraction.coerceIn(0.05f, 0.85f)
    val targetIndices =
      if (mesh.selectedFaceIndices.isNotEmpty()) mesh.selectedFaceIndices
      else if (mesh.faces.isNotEmpty()) setOf(0) else return mesh

    val newVerts = mesh.vertices.toMutableList()
    val newFaces = mutableListOf<Face3D>()
    val newBindings = mesh.vertexBoneBindings.toMutableMap()
    val newSelected = mutableSetOf<Int>()

    mesh.faces.forEachIndexed { faceIdx, face ->
      if (faceIdx !in targetIndices || face.indices.size < 3) {
        newFaces.add(face)
      } else {
        val center = mesh.faceCenter(face)
        val innerIndices = mutableListOf<Int>()
        face.indices.forEach { vIdx ->
          val orig = newVerts[vIdx]
          val newIdx = newVerts.size
          newVerts.add(orig.lerp(center, fraction))
          mesh.vertexBoneBindings[vIdx]?.let { newBindings[newIdx] = it }
          innerIndices.add(newIdx)
        }
        val n = face.indices.size
        for (i in 0 until n) {
          val a = face.indices[i]
          val b = face.indices[(i + 1) % n]
          val c = innerIndices[(i + 1) % n]
          val d = innerIndices[i]
          newFaces.add(
            Face3D(
              indices = listOf(a, b, c, d),
              uvs = listOf(Vec2(0f, 0f), Vec2(1f, 0f), Vec2(1f, 1f), Vec2(0f, 1f)),
              paintColorArgb = face.paintColorArgb,
            )
          )
        }
        newSelected.add(newFaces.size)
        newFaces.add(face.copy(indices = innerIndices))
      }
    }
    return mesh.copy(
      vertices = newVerts,
      faces = newFaces,
      vertexBoneBindings = newBindings,
      selectedFaceIndices = newSelected,
    )
  }

  /** Bevels mesh corners/edges by splitting face corners inward and stitching chamfered corner & edge faces. */
  fun bevelMesh(mesh: Mesh3D, amount: Float): Mesh3D {
    val t = amount.coerceIn(0.04f, 0.42f)
    if (mesh.faces.isEmpty()) return mesh
    val newVerts = mutableListOf<Vec3>()
    val newFaces = mutableListOf<Face3D>()
    val newBindings = mutableMapOf<Int, String>()

    // Map (origFaceIdx, cornerPos) -> newVertIdx
    val cornerMap = mutableMapOf<Pair<Int, Int>, Int>()
    val origVertToNewCorners = mutableMapOf<Int, MutableList<Int>>()

    mesh.faces.forEachIndexed { fIdx, face ->
      val center = mesh.faceCenter(face)
      val shrunkIndices = mutableListOf<Int>()
      face.indices.forEachIndexed { cPos, vIdx ->
        val origPos = mesh.vertices[vIdx]
        val newPos = origPos.lerp(center, t)
        val newIdx = newVerts.size
        newVerts.add(newPos)
        mesh.vertexBoneBindings[vIdx]?.let { newBindings[newIdx] = it }
        shrunkIndices.add(newIdx)
        cornerMap[fIdx to cPos] = newIdx
        origVertToNewCorners.getOrPut(vIdx) { mutableListOf() }.add(newIdx)
      }
      newFaces.add(face.copy(indices = shrunkIndices))
    }

    // Bridge shared edges between adjacent faces to form chamfered bevel strips
    data class DirectedEdge(val a: Int, val b: Int, val faceIdx: Int, val posA: Int, val posB: Int)
    val edgeOccurrences = mutableMapOf<Pair<Int, Int>, MutableList<DirectedEdge>>()
    mesh.faces.forEachIndexed { fIdx, face ->
      val n = face.indices.size
      for (i in 0 until n) {
        val a = face.indices[i]
        val b = face.indices[(i + 1) % n]
        val key = if (a < b) a to b else b to a
        edgeOccurrences.getOrPut(key) { mutableListOf() }.add(
          DirectedEdge(a, b, fIdx, i, (i + 1) % n)
        )
      }
    }

    edgeOccurrences.values.forEach { list ->
      if (list.size == 2) {
        val e1 = list[0]
        val e2 = list[1]
        val e1a = cornerMap[e1.faceIdx to e1.posA]!!
        val e1b = cornerMap[e1.faceIdx to e1.posB]!!
        val e2a = cornerMap[e2.faceIdx to e2.posA]!!
        val e2b = cornerMap[e2.faceIdx to e2.posB]!!
        val quad =
          if (e1.a == e2.a) listOf(e1a, e2a, e2b, e1b)
          else listOf(e1a, e2b, e2a, e1b)
        newFaces.add(Face3D(quad))
      }
    }

    // Fill vertex corner bevel caps
    origVertToNewCorners.forEach { (_, cornerIndices) ->
      if (cornerIndices.size >= 3) {
        val center = cornerIndices.fold(Vec3.ZERO) { acc, i -> acc + newVerts[i] } / cornerIndices.size.toFloat()
        val normalRef = (center - (mesh.vertices.firstOrNull() ?: Vec3.ZERO)).normalized()
        // Order corners radially around center
        val refA = (newVerts[cornerIndices[0]] - center).normalized()
        val refB = normalRef.cross(refA).normalized()
        val sorted =
          cornerIndices.sortedBy { idx ->
            val d = newVerts[idx] - center
            atan2(d.dot(refB), d.dot(refA))
          }
        newFaces.add(Face3D(sorted))
      }
    }

    return mesh.copy(
      vertices = newVerts,
      faces = newFaces,
      vertexBoneBindings = newBindings,
      selectedFaceIndices = if (newFaces.isNotEmpty()) setOf(0) else emptySet(),
    )
  }

  /** Subdivides faces along a cutting plane on the chosen axis, creating a clean edge loop. */
  fun loopCut(mesh: Mesh3D, axis: Axis, ratio: Float): Mesh3D {
    if (mesh.vertices.isEmpty() || mesh.faces.isEmpty()) return mesh
    val coords =
      mesh.vertices.map {
        when (axis) {
          Axis.X -> it.x
          Axis.Y -> it.y
          Axis.Z -> it.z
        }
      }
    val minC = coords.minOrNull() ?: 0f
    val maxC = coords.maxOrNull() ?: 0f
    val cutValue = minC + (maxC - minC) * ratio.coerceIn(0.15f, 0.85f)

    fun coord(v: Vec3) =
      when (axis) {
        Axis.X -> v.x
        Axis.Y -> v.y
        Axis.Z -> v.z
      }

    val newVerts = mesh.vertices.toMutableList()
    val newFaces = mutableListOf<Face3D>()
    val newBindings = mesh.vertexBoneBindings.toMutableMap()
    val edgeCutCache = mutableMapOf<Pair<Int, Int>, Int>()

    fun getOrCreateCutVert(a: Int, b: Int): Int {
      val key = if (a < b) a to b else b to a
      edgeCutCache[key]?.let { return it }
      val va = newVerts[a]
      val vb = newVerts[b]
      val ca = coord(va)
      val cb = coord(vb)
      val denom = cb - ca
      val t = if (abs(denom) > 1e-5f) ((cutValue - ca) / denom).coerceIn(0.05f, 0.95f) else 0.5f
      val idx = newVerts.size
      newVerts.add(va.lerp(vb, t))
      mesh.vertexBoneBindings[a]?.let { newBindings[idx] = it }
      edgeCutCache[key] = idx
      return idx
    }

    mesh.faces.forEach { face ->
      val n = face.indices.size
      if (n < 3) {
        newFaces.add(face)
        return@forEach
      }
      val crossings = mutableListOf<Pair<Int, Int>>() // (edgeStartPos, newVertIdx)
      for (i in 0 until n) {
        val a = face.indices[i]
        val b = face.indices[(i + 1) % n]
        val ca = coord(newVerts[a]) - cutValue
        val cb = coord(newVerts[b]) - cutValue
        if ((ca < 0f && cb >= 0f) || (ca >= 0f && cb < 0f)) {
          val cutIdx = getOrCreateCutVert(a, b)
          crossings.add(i to cutIdx)
        }
      }
      if (crossings.size == 2) {
        val (e0, v0) = crossings[0]
        val (e1, v1) = crossings[1]
        val polyA = mutableListOf<Int>()
        val polyB = mutableListOf<Int>()
        // Walk face vertices to split into two clean faces
        for (i in 0 until n) {
          val cur = face.indices[i]
          if (i <= e0 || i > e1) polyA.add(cur) else polyB.add(cur)
          if (i == e0) {
            polyA.add(v0)
            polyA.add(v1)
            polyB.add(v0)
          }
          if (i == e1) {
            polyB.add(v1)
          }
        }
        if (polyA.size >= 3) newFaces.add(face.copy(indices = polyA))
        if (polyB.size >= 3) newFaces.add(face.copy(indices = polyB))
      } else {
        newFaces.add(face)
      }
    }

    return mesh.copy(
      vertices = newVerts,
      faces = newFaces,
      vertexBoneBindings = newBindings,
    )
  }

  /** Mirrors mesh geometry across the selected axis plane (X, Y, or Z). */
  fun mirrorMesh(mesh: Mesh3D, axis: Axis): Mesh3D {
    val offset = mesh.vertices.size
    val mirroredVerts =
      mesh.vertices.map { v ->
        when (axis) {
          Axis.X -> Vec3(-v.x, v.y, v.z)
          Axis.Y -> Vec3(v.x, -v.y, v.z)
          Axis.Z -> Vec3(v.x, v.y, -v.z)
        }
      }
    val mirroredFaces =
      mesh.faces.map { face ->
        face.copy(indices = face.indices.map { it + offset }.reversed())
      }
    val newBindings = mesh.vertexBoneBindings.toMutableMap()
    mesh.vertexBoneBindings.forEach { (vIdx, boneId) ->
      newBindings[vIdx + offset] = boneId
    }
    return mesh.copy(
      vertices = mesh.vertices + mirroredVerts,
      faces = mesh.faces + mirroredFaces,
      vertexBoneBindings = newBindings,
    )
  }

  /** Constructive Boolean operation between target object and a cutter object. */
  fun booleanOperation(
    targetObj: SceneObject,
    cutterObj: SceneObject,
    op: BooleanOpType,
  ): Mesh3D {
    val targetMesh = targetObj.mesh ?: return MeshFactory.createCubeMesh()
    val cutterMesh = cutterObj.mesh ?: return targetMesh

    // Transform cutter vertices into target's local space
    val cutterLocalVerts =
      cutterMesh.vertices.map { cv ->
        val world = cv.localToWorld(cutterObj.position, cutterObj.rotation, cutterObj.scale)
        world.worldToLocal(targetObj.position, targetObj.rotation, targetObj.scale)
      }
    var cMin = Vec3(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    var cMax = Vec3(Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY)
    cutterLocalVerts.forEach { v ->
      cMin = Vec3(min(cMin.x, v.x), min(cMin.y, v.y), min(cMin.z, v.z))
      cMax = Vec3(max(cMax.x, v.x), max(cMax.y, v.y), max(cMax.z, v.z))
    }
    val cutterCenter = (cMin + cMax) * 0.5f

    fun isInsideCutterBounds(p: Vec3): Boolean =
      p.x in cMin.x..cMax.x && p.y in cMin.y..cMax.y && p.z in cMin.z..cMax.z

    return when (op) {
      BooleanOpType.UNION -> {
        val offset = targetMesh.vertices.size
        val combinedFaces =
          targetMesh.faces +
            cutterMesh.faces.map { f ->
              f.copy(
                indices = f.indices.map { it + offset },
                paintColorArgb = f.paintColorArgb ?: cutterObj.material.baseColorArgb,
              )
            }
        targetMesh.copy(
          vertices = targetMesh.vertices + cutterLocalVerts,
          faces = combinedFaces,
        )
      }
      BooleanOpType.DIFFERENCE -> {
        // Push vertices inside cutter volume onto the cutter boundary shell & carve intersecting faces
        val carvedVerts =
          targetMesh.vertices.map { v ->
            if (isInsideCutterBounds(v)) {
              val dir = (v - cutterCenter).let { if (it.lengthSquared() > 1e-5f) it.normalized() else Vec3(0f, 1f, 0f) }
              // Project onto closest face of cutter box so it forms a visible concave Boolean cavity
              val dx = if (dir.x >= 0) cMax.x else cMin.x
              val dy = if (dir.y >= 0) cMax.y else cMin.y
              val dz = if (dir.z >= 0) cMax.z else cMin.z
              val distX = abs(v.x - dx)
              val distY = abs(v.y - dy)
              val distZ = abs(v.z - dz)
              when {
                distX <= distY && distX <= distZ -> Vec3(dx, v.y, v.z)
                distY <= distZ -> Vec3(v.x, dy, v.z)
                else -> Vec3(v.x, v.y, dz)
              }
            } else {
              v
            }
          }
        targetMesh.copy(vertices = carvedVerts)
      }
      BooleanOpType.INTERSECT -> {
        // Clamp target vertices inside cutter bounding box to form the intersection volume
        val clampedVerts =
          targetMesh.vertices.map { v ->
            Vec3(
              v.x.coerceIn(cMin.x, cMax.x),
              v.y.coerceIn(cMin.y, cMax.y),
              v.z.coerceIn(cMin.z, cMax.z),
            )
          }
        targetMesh.copy(vertices = clampedVerts)
      }
    }
  }

  /** Interactive 3D brush sculpting (Inflate, Smooth, or Grab) in local mesh coordinates. */
  fun applySculptBrush(
    mesh: Mesh3D,
    localHitPoint: Vec3,
    localNormal: Vec3,
    radius: Float,
    strength: Float,
    mode: SculptMode,
    grabDeltaLocal: Vec3 = Vec3.ZERO,
  ): Mesh3D {
    if (mesh.vertices.isEmpty()) return mesh
    val neighbors = if (mode == SculptMode.SMOOTH) buildAdjacency(mesh) else emptyMap()
    val updated =
      mesh.vertices.mapIndexed { idx, v ->
        val dist = v.distanceTo(localHitPoint)
        if (dist > radius) {
          v
        } else {
          val falloff = (1f - (dist / radius)).let { it * it * (3f - 2f * it) }
          when (mode) {
            SculptMode.INFLATE -> v + localNormal * (strength * falloff)
            SculptMode.GRAB -> v + grabDeltaLocal * falloff
            SculptMode.SMOOTH -> {
              val adj = neighbors[idx]
              if (adj.isNullOrEmpty()) v
              else {
                val avg = adj.fold(Vec3.ZERO) { acc, nIdx -> acc + mesh.vertices[nIdx] } / adj.size.toFloat()
                v.lerp(avg, (strength * 1.8f * falloff).coerceIn(0f, 0.85f))
              }
            }
          }
        }
      }
    return mesh.copy(vertices = updated)
  }

  /** Global Laplacian smooth pass across all vertices. */
  fun smoothMesh(mesh: Mesh3D, factor: Float): Mesh3D {
    val adj = buildAdjacency(mesh)
    val t = factor.coerceIn(0.05f, 0.8f)
    val smoothed =
      mesh.vertices.mapIndexed { idx, v ->
        val nList = adj[idx]
        if (nList.isNullOrEmpty()) v
        else {
          val avg = nList.fold(Vec3.ZERO) { acc, nIdx -> acc + mesh.vertices[nIdx] } / nList.size.toFloat()
          v.lerp(avg, t)
        }
      }
    return mesh.copy(vertices = smoothed)
  }

  private fun buildAdjacency(mesh: Mesh3D): Map<Int, Set<Int>> {
    val map = mutableMapOf<Int, MutableSet<Int>>()
    mesh.faces.forEach { face ->
      val n = face.indices.size
      for (i in 0 until n) {
        val a = face.indices[i]
        val b = face.indices[(i + 1) % n]
        map.getOrPut(a) { mutableSetOf() }.add(b)
        map.getOrPut(b) { mutableSetOf() }.add(a)
      }
    }
    return map
  }

  /** Auto-generates a 3-bone vertical spine/limb rig and binds vertices by proximity. */
  fun autoRigMesh(mesh: Mesh3D): Mesh3D {
    if (mesh.vertices.isEmpty()) return mesh
    val minY = mesh.vertices.minOf { it.y }
    val maxY = mesh.vertices.maxOf { it.y }
    val midY = (minY + maxY) * 0.5f
    val upperY = minY + (maxY - minY) * 0.78f
    val bones =
      if (mesh.bones.isNotEmpty()) mesh.bones
      else listOf(
        Bone3D("root", "Root", null, Vec3(0f, minY, 0f), Vec3(0f, midY, 0f)),
        Bone3D("upper", "Upper", "root", Vec3(0f, midY, 0f), Vec3(0f, upperY, 0f)),
        Bone3D("tip", "Tip", "upper", Vec3(0f, upperY, 0f), Vec3(0f, maxY, 0f)),
      )
    val bindings =
      mesh.vertices.mapIndexed { idx, v ->
        val closest =
          bones.minByOrNull { bone ->
            val midBone = (bone.head + bone.tail) * 0.5f
            v.distanceTo(midBone)
          }?.id ?: bones.first().id
        idx to closest
      }.toMap()
    return mesh.copy(bones = bones, vertexBoneBindings = bindings)
  }

  /** Projects UV coordinates onto all faces according to the selected projection mode. */
  fun projectUVs(mesh: Mesh3D, mode: UvProjectionMode): Mesh3D {
    if (mesh.vertices.isEmpty()) return mesh
    val minV =
      Vec3(
        mesh.vertices.minOf { it.x },
        mesh.vertices.minOf { it.y },
        mesh.vertices.minOf { it.z },
      )
    val maxV =
      Vec3(
        mesh.vertices.maxOf { it.x },
        mesh.vertices.maxOf { it.y },
        mesh.vertices.maxOf { it.z },
      )
    val span = Vec3(max(0.001f, maxV.x - minV.x), max(0.001f, maxV.y - minV.y), max(0.001f, maxV.z - minV.z))
    val center = (minV + maxV) * 0.5f

    val updatedFaces =
      mesh.faces.map { face ->
        val normal = mesh.faceNormal(face)
        val uvs =
          face.indices.map { idx ->
            val v = mesh.vertices[idx]
            when (mode) {
              UvProjectionMode.PLANAR ->
                Vec2((v.x - minV.x) / span.x, (v.z - minV.z) / span.z)
              UvProjectionMode.BOX -> {
                val ax = abs(normal.x)
                val ay = abs(normal.y)
                val az = abs(normal.z)
                when {
                  ax >= ay && ax >= az -> Vec2((v.z - minV.z) / span.z, (v.y - minV.y) / span.y)
                  ay >= az -> Vec2((v.x - minV.x) / span.x, (v.z - minV.z) / span.z)
                  else -> Vec2((v.x - minV.x) / span.x, (v.y - minV.y) / span.y)
                }
              }
              UvProjectionMode.CYLINDRICAL -> {
                val rel = v - center
                val u = (atan2(rel.z, rel.x) / (2f * PI.toFloat()) + 0.5f).coerceIn(0f, 1f)
                val vv = ((v.y - minV.y) / span.y).coerceIn(0f, 1f)
                Vec2(u, vv)
              }
              UvProjectionMode.SPHERICAL -> {
                val rel = (v - center).normalized()
                val u = (atan2(rel.z, rel.x) / (2f * PI.toFloat()) + 0.5f).coerceIn(0f, 1f)
                val vv = (rel.y * 0.5f + 0.5f).coerceIn(0f, 1f)
                Vec2(u, vv)
              }
            }
          }
        face.copy(uvs = uvs)
      }
    return mesh.copy(faces = updatedFaces)
  }

  /** Paints faces whose centers fall inside the brush radius in local mesh coordinates. */
  fun paintFaces(mesh: Mesh3D, localHitPoint: Vec3, radius: Float, colorArgb: Int): Mesh3D {
    val updatedFaces =
      mesh.faces.map { face ->
        val center = mesh.faceCenter(face)
        if (center.distanceTo(localHitPoint) <= radius) {
          face.copy(paintColorArgb = colorArgb)
        } else {
          face
        }
      }
    return mesh.copy(faces = updatedFaces)
  }

  /** Exports all visible mesh objects in the scene to a valid Wavefront .OBJ text format. */
  fun exportSceneToObj(objects: List<SceneObject>): String {
    val sb = StringBuilder()
    sb.appendLine("# Nova3D Exported Scene")
    var vertexOffset = 1
    objects
      .filter { it.visible && it.type == SceneObjectType.MESH && it.mesh != null }
      .forEach { obj ->
        val mesh = obj.mesh!!
        val verts = mesh.deformedVertices()
        sb.appendLine("o ${obj.name.replace(" ", "_")}")
        verts.forEach { v ->
          val w = v.localToWorld(obj.position, obj.rotation, obj.scale)
          sb.appendLine("v %.4f %.4f %.4f".format(w.x, w.y, w.z))
        }
        mesh.faces.forEach { face ->
          if (face.indices.size >= 3) {
            val idxs = face.indices.joinToString(" ") { (it + vertexOffset).toString() }
            sb.appendLine("f $idxs")
          }
        }
        vertexOffset += verts.size
      }
    return sb.toString()
  }
}
