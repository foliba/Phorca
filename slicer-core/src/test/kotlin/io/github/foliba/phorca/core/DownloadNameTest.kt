package io.github.foliba.phorca.core

import io.github.foliba.phorca.core.models.DownloadName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DownloadNameTest {
    @Test
    fun names() {
        // the header wins, and its extension is kept whatever the MIME type
        assertEquals("tetra.stl", DownloadName.of("http://h/download/x", "attachment; filename=\"tetra.stl\""))
        assertEquals("tetra.stl", DownloadName.of("http://h/download/x", "attachment; filename=tetra.stl"))
        assertEquals("Benchy hull.stl", DownloadName.of("http://h/x", "attachment; filename=\"a.stl\"; filename*=UTF-8''Benchy%20hull.stl"))
        // else the URL's last path segment, decoded, without the query
        assertEquals("3DBenchy part.3mf", DownloadName.of("https://files.example.com/media/3DBenchy%20part.3mf?sig=abc&exp=1", null))
        assertEquals("model_files.zip", DownloadName.of("https://h/a/b/model_files.zip", ""))
        // no folders from the header
        assertEquals("evil.stl", DownloadName.of("http://h/x", "attachment; filename=\"../../evil.stl\""))
        assertNull(DownloadName.of("https://h/", null))
    }
}
