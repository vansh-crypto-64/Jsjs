package com.example

import com.example.engine.MeshFactory
import com.example.engine.MeshOperations
import com.example.engine.SculptMode
import com.example.engine.Vec3
import com.example.model.Axis
import com.example.model.BooleanOpType
import com.example.model.UvProjectionMode
import com.example.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MeshOperationsTest {

  @Test
  fun meshModelingTools_modifyGeometryCorrectly() {
    val cube = MeshFactory.createCubeMesh()
    assertEquals(8, cube.vertices.size)
    assertEquals(6, cube.faces.size)

    val extruded = MeshOperations.extrudeFaces(cube, 0.5f)
    assertTrue(extruded.vertices.size > cube.vertices.size)
    assertTrue(extruded.faces.size > cube.faces.size)

    val inset = MeshOperations.insetFaces(cube, 0.3f)
    assertTrue(inset.vertices.size > cube.vertices.size)
    assertTrue(inset.faces.size > cube.faces.size)

    val beveled = MeshOperations.bevelMesh(cube, 0.15f)
    assertTrue(beveled.vertices.size > cube.vertices.size)
    assertTrue(beveled.faces.size > cube.faces.size)

    val loopCut = MeshOperations.loopCut(cube, Axis.Y, 0.5f)
    assertTrue(loopCut.vertices.size > cube.vertices.size)
    assertTrue(loopCut.faces.size > cube.faces.size)

    val mirrored = MeshOperations.mirrorMesh(cube, Axis.X)
    assertEquals(cube.vertices.size * 2, mirrored.vertices.size)
    assertEquals(cube.faces.size * 2, mirrored.faces.size)

    val sculpted =
      MeshOperations.applySculptBrush(
        cube,
        Vec3(0f, 1.4f, 0f),
        Vec3(0f, 1f, 0f),
        radius = 2f,
        strength = 0.2f,
        mode = SculptMode.INFLATE,
      )
    assertEquals(cube.vertices.size, sculpted.vertices.size)

    val smoothed = MeshOperations.smoothMesh(cube, 0.3f)
    assertEquals(cube.vertices.size, smoothed.vertices.size)

    val rigged = MeshOperations.autoRigMesh(cube)
    assertEquals(3, rigged.bones.size)
    assertEquals(cube.vertices.size, rigged.vertexBoneBindings.size)

    val uvMapped = MeshOperations.projectUVs(cube, UvProjectionMode.SPHERICAL)
    assertTrue(uvMapped.faces.all { it.uvs.size == 4 })

    val painted = MeshOperations.paintFaces(cube, Vec3(0f, 1.4f, 0f), 2.5f, 0xFFE5484D.toInt())
    assertTrue(painted.faces.any { it.paintColorArgb == 0xFFE5484D.toInt() })
  }

  @Test
  fun viewModel_supportsAllToolsAndAnimationKeyframes() {
    val vm = StudioViewModel()
    val initial = vm.uiState.value
    assertEquals("Player", initial.selectedObject?.name)

    // Test boolean operation between Player and Terrain
    vm.applyBoolean()
    assertTrue(vm.uiState.value.canUndo)

    // Test undo
    vm.undo()
    assertTrue(vm.uiState.value.canRedo)

    // Test keyframe interpolation at frame 50 (halfway between 0 and 100)
    vm.seekToFrame(50)
    val posAt50 = vm.uiState.value.selectedObject!!.position
    assertTrue(posAt50.z > 0.4f && posAt50.z < 0.7f)

    // Test OBJ export
    val objText = vm.generateObjExport()
    assertTrue(objText.contains("o Player"))
    assertTrue(objText.contains("v "))
    assertTrue(objText.contains("f "))
  }
}
