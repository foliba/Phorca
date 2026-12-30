package io.github.foliba.phorca.core

import io.github.foliba.phorca.core.mesh.MeshLoader
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Plain ZIP archives (Printables' "download all"): their STL/OBJ/3MF files load; other files are skipped. */
class ArchiveTest {
    private val tetra = """
        solid t
        facet normal 0 0 -1
         outer loop
          vertex 0 0 0
          vertex 0 10 0
          vertex 10 0 0
         endloop
        endfacet
        facet normal 0 -1 0
         outer loop
          vertex 0 0 0
          vertex 10 0 0
          vertex 0 0 10
         endloop
        endfacet
        facet normal -1 0 0
         outer loop
          vertex 0 0 0
          vertex 0 0 10
          vertex 0 10 0
         endloop
        endfacet
        facet normal 1 1 1
         outer loop
          vertex 10 0 0
          vertex 0 10 0
          vertex 0 0 10
         endloop
        endfacet
        endsolid t
    """.trimIndent().toByteArray()

    private fun zip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z -> for ((n, b) in entries) { z.putNextEntry(ZipEntry(n)); z.write(b); z.closeEntry() } }
        return out.toByteArray()
    }

    @Test
    fun modelFilesInAnArchiveLoad() {
        val archive = zip(
            "boat/hull.stl" to tetra,
            "boat/deck.STL" to tetra,
            "boat/photo.jpg" to ByteArray(100),
            "boat/model.step" to "ISO-10303-21;".toByteArray(),
            "__MACOSX/boat/._hull.stl" to ByteArray(10),
        )
        val models = MeshLoader.load("Benchy-model_files.zip", archive.inputStream())
        assertEquals(listOf("hull", "deck"), models.map { it.name })
        assertEquals(4, models[0].mesh.triangleCount)
    }

    @Test
    fun archiveWithoutModelsIsRefused() {
        assertFailsWith<IOException> { MeshLoader.load("pictures.zip", zip("a.jpg" to ByteArray(10)).inputStream()) }
    }
}
