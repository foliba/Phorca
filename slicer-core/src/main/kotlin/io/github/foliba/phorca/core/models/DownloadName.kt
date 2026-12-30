package io.github.foliba.phorca.core.models

import java.net.URI
import java.net.URLDecoder

/**
 * The file name of a download, from its Content-Disposition header or else the URL's last path segment.
 * Android's URLUtil.guessFileName replaces the extension by one for the MIME type, and STL files are usually
 * served as application/octet-stream, so "boat.stl" became "boat.bin".
 */
object DownloadName {
    fun of(url: String, contentDisposition: String?): String? {
        fromDisposition(contentDisposition)?.let { return clean(it) }
        val path = runCatching { URI(url).rawPath }.getOrNull() ?: url.substringBefore('?').substringBefore('#')
        val last = path.trimEnd('/').substringAfterLast('/')
        if (last.isBlank()) return null
        return clean(runCatching { URLDecoder.decode(last.replace("+", "%2B"), "UTF-8") }.getOrDefault(last))
    }

    private fun fromDisposition(cd: String?): String? {
        if (cd.isNullOrBlank()) return null
        val parts = cd.split(';').map { it.trim() }
        // RFC 5987: filename*=UTF-8''name%20with%20spaces.stl (preferred over filename=)
        parts.firstOrNull { it.startsWith("filename*=", ignoreCase = true) }?.let { p ->
            val v = p.substringAfter('=').trim().trim('"')
            val enc = v.substringBefore('\'', "UTF-8").ifBlank { "UTF-8" }
            val raw = v.substringAfterLast('\'')
            runCatching { URLDecoder.decode(raw.replace("+", "%2B"), enc) }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
        }
        parts.firstOrNull { it.startsWith("filename=", ignoreCase = true) }?.let { p ->
            return p.substringAfter('=').trim().removeSurrounding("\"").takeIf { it.isNotBlank() }
        }
        return null
    }

    /** No folders, no control characters. */
    private fun clean(name: String): String? =
        name.substringAfterLast('/').substringAfterLast('\\').filter { it >= ' ' }.trim().takeIf { it.isNotBlank() && it != "." && it != ".." }
}
