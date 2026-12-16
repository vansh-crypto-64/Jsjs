package com.example.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec2(val x: Float = 0f, val y: Float = 0f) {
  operator fun plus(other: Vec2) = Vec2(x + other.x, y + other.y)
  operator fun minus(other: Vec2) = Vec2(x - other.x, y - other.y)
  operator fun times(scalar: Float) = Vec2(x * scalar, y * scalar)
  fun length(): Float = sqrt(x * x + y * y)
}

data class Vec3(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f) {
  operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
  operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
  operator fun times(scalar: Float) = Vec3(x * scalar, y * scalar, z * scalar)
  operator fun div(scalar: Float) =
    if (scalar != 0f) Vec3(x / scalar, y / scalar, z / scalar) else Vec3()
  operator fun unaryMinus() = Vec3(-x, -y, -z)

  fun dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z

  fun cross(other: Vec3): Vec3 =
    Vec3(
      y * other.z - z * other.y,
      z * other.x - x * other.z,
      x * other.y - y * other.x,
    )

  fun lengthSquared(): Float = x * x + y * y + z * z

  fun length(): Float = sqrt(lengthSquared())

  fun normalized(): Vec3 {
    val len = length()
    return if (len > 1e-6f) this / len else Vec3(0f, 1f, 0f)
  }

  fun distanceTo(other: Vec3): Float = (this - other).length()

  fun lerp(other: Vec3, t: Float): Vec3 =
    Vec3(x + (other.x - x) * t, y + (other.y - y) * t, z + (other.z - z) * t)

  companion object {
    val ZERO = Vec3(0f, 0f, 0f)
    val ONE = Vec3(1f, 1f, 1f)
  }
}

fun Float.toRadians(): Float = this * (PI.toFloat() / 180f)

/** Rotates a vector around X, Y, Z axes in degrees (XYZ Euler order). */
fun Vec3.rotateEulerDeg(eulerDeg: Vec3): Vec3 {
  val rx = eulerDeg.x.toRadians()
  val ry = eulerDeg.y.toRadians()
  val rz = eulerDeg.z.toRadians()

  // Rotate X
  val cosX = cos(rx)
  val sinX = sin(rx)
  val y1 = y * cosX - z * sinX
  val z1 = y * sinX + z * cosX
  val x1 = x

  // Rotate Y
  val cosY = cos(ry)
  val sinY = sin(ry)
  val x2 = x1 * cosY + z1 * sinY
  val z2 = -x1 * sinY + z1 * cosY
  val y2 = y1

  // Rotate Z
  val cosZ = cos(rz)
  val sinZ = sin(rz)
  val x3 = x2 * cosZ - y2 * sinZ
  val y3 = x2 * sinZ + y2 * cosZ
  return Vec3(x3, y3, z2)
}

fun Vec3.inverseRotateEulerDeg(eulerDeg: Vec3): Vec3 {
  val rx = -eulerDeg.x.toRadians()
  val ry = -eulerDeg.y.toRadians()
  val rz = -eulerDeg.z.toRadians()

  // Inverse Z
  val cosZ = cos(rz)
  val sinZ = sin(rz)
  val x1 = x * cosZ - y * sinZ
  val y1 = x * sinZ + y * cosZ
  val z1 = z

  // Inverse Y
  val cosY = cos(ry)
  val sinY = sin(ry)
  val x2 = x1 * cosY + z1 * sinY
  val z2 = -x1 * sinY + z1 * cosY
  val y2 = y1

  // Inverse X
  val cosX = cos(rx)
  val sinX = sin(rx)
  val y3 = y2 * cosX - z2 * sinX
  val z3 = y2 * sinX + z2 * cosX
  return Vec3(x2, y3, z3)
}

fun Vec3.localToWorld(position: Vec3, rotationDeg: Vec3, scale: Vec3): Vec3 {
  val scaled = Vec3(x * scale.x, y * scale.y, z * scale.z)
  return scaled.rotateEulerDeg(rotationDeg) + position
}

fun Vec3.worldToLocal(position: Vec3, rotationDeg: Vec3, scale: Vec3): Vec3 {
  val translated = this - position
  val unrotated = translated.inverseRotateEulerDeg(rotationDeg)
  return Vec3(
    if (kotlin.math.abs(scale.x) > 1e-5f) unrotated.x / scale.x else 0f,
    if (kotlin.math.abs(scale.y) > 1e-5f) unrotated.y / scale.y else 0f,
    if (kotlin.math.abs(scale.z) > 1e-5f) unrotated.z / scale.z else 0f,
  )
}

data class CameraBasis(
  val eye: Vec3,
  val forward: Vec3,
  val right: Vec3,
  val up: Vec3,
  val fovDeg: Float,
  val isOrthographic: Boolean = false,
  val orthoZoom: Float = 1f,
)

data class ProjectedPoint(val screen: Vec2, val depth: Float, val visible: Boolean)

fun projectWorldPoint(
  worldPos: Vec3,
  basis: CameraBasis,
  viewportWidth: Float,
  viewportHeight: Float,
): ProjectedPoint {
  val rel = worldPos - basis.eye
  val camX = rel.dot(basis.right)
  val camY = rel.dot(basis.up)
  val camZ = rel.dot(basis.forward)

  val halfW = viewportWidth * 0.5f
  val halfH = viewportHeight * 0.5f

  if (basis.isOrthographic) {
    val pxPerUnit = (minOf(viewportWidth, viewportHeight) * 0.12f) * basis.orthoZoom
    return ProjectedPoint(
      screen = Vec2(halfW + camX * pxPerUnit, halfH - camY * pxPerUnit),
      depth = camZ,
      visible = true,
    )
  }

  if (camZ <= 0.08f) {
    return ProjectedPoint(Vec2(halfW, halfH), camZ, false)
  }

  val fovRad = basis.fovDeg.toRadians()
  val focal = (viewportHeight * 0.5f) / kotlin.math.tan(fovRad * 0.5f)
  val sx = halfW + (camX / camZ) * focal
  val sy = halfH - (camY / camZ) * focal
  return ProjectedPoint(Vec2(sx, sy), camZ, true)
}

fun screenRay(
  screenPos: Vec2,
  basis: CameraBasis,
  viewportWidth: Float,
  viewportHeight: Float,
): Pair<Vec3, Vec3> {
  val halfW = viewportWidth * 0.5f
  val halfH = viewportHeight * 0.5f

  if (basis.isOrthographic) {
    val pxPerUnit = (minOf(viewportWidth, viewportHeight) * 0.12f) * basis.orthoZoom
    val camX = (screenPos.x - halfW) / pxPerUnit
    val camY = -(screenPos.y - halfH) / pxPerUnit
    val origin = basis.eye + basis.right * camX + basis.up * camY
    return origin to basis.forward.normalized()
  }

  val fovRad = basis.fovDeg.toRadians()
  val focal = (viewportHeight * 0.5f) / kotlin.math.tan(fovRad * 0.5f)
  val ndcX = (screenPos.x - halfW) / focal
  val ndcY = -(screenPos.y - halfH) / focal
  val dir = (basis.forward + basis.right * ndcX + basis.up * ndcY).normalized()
  return basis.eye to dir
}

/** Ray-triangle Möller–Trumbore intersection. Returns distance t along ray or null. */
fun rayTriangleIntersect(
  origin: Vec3,
  dir: Vec3,
  v0: Vec3,
  v1: Vec3,
  v2: Vec3,
): Float? {
  val eps = 1e-5f
  val edge1 = v1 - v0
  val edge2 = v2 - v0
  val h = dir.cross(edge2)
  val a = edge1.dot(h)
  if (a > -eps && a < eps) return null
  val f = 1f / a
  val s = origin - v0
  val u = f * s.dot(h)
  if (u < 0f || u > 1f) return null
  val q = s.cross(edge1)
  val v = f * dir.dot(q)
  if (v < 0f || u + v > 1f) return null
  val t = f * edge2.dot(q)
  return if (t > eps) t else null
}
