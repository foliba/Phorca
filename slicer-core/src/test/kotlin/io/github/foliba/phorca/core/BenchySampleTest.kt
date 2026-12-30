package io.github.foliba.phorca.core

import io.github.foliba.phorca.core.config.BuiltinProfiles
import io.github.foliba.phorca.core.math.Mat4
import io.github.foliba.phorca.core.mesh.MeshLoader
import io.github.foliba.phorca.core.slice.Slicer
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The 3DBenchy in the repository (samples/3DBenchy.stl, downloaded by the app on demand) loads and slices. */
class BenchySampleTest {
    @Test
    fun repositoryBenchyLoadsAndSlices() {
        val file = File("../samples/3DBenchy.stl")
        val sha = java.security.MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
        // must match BENCHY_SHA256 in AppViewModel.kt, or the app rejects the download
        assertEquals("6ab57f1c3f8e86bc3cbd302c6fa6270acf06277c6335454e922419c25d42e97e", sha)
        val mesh = file.inputStream().use { MeshLoader.load(file.name, it) }.single().mesh
        assertTrue(mesh.triangleCount > 200_000)
        val b = mesh.bounds()
        // the official boat: 60 × 31 × 48 mm
        assertEquals(60.0, b.sizeX, 0.1); assertEquals(31.0, b.sizeY, 0.1); assertEquals(48.0, b.sizeZ, 0.1)

        val printer = BuiltinProfiles.printers.first()
        val placed = mesh.transformed(Mat4.translation(printer.bedWidth / 2 - b.centerX, printer.bedDepth / 2 - b.centerY, -b.minZ))
        val out = File.createTempFile("benchy", ".gcode")
        val r = Slicer(printer, BuiltinProfiles.filaments.first(), BuiltinProfiles.processes.first { it.id == "builtin-0.20" })
            .slice(listOf(placed), out) { _, _ -> }
        out.delete()
        assertTrue(r.layers.size in 235..245, "layers: ${r.layers.size}")
        // a solid, closed boat: roughly 10–20 g of PLA with default settings
        assertTrue(r.stats.filamentGrams in 8.0..25.0, "filament: ${r.stats.filamentGrams} g")
    }
}
