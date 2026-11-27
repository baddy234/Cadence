package com.example.data

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import com.example.data.db.MediaItemEntity
import com.example.data.model.MediaType
import com.example.data.model.TextTrackFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ImportedMediaCandidate(
    val entity: MediaItemEntity,
    val pairedTextContent: String? = null,
    val pairedTextFormat: TextTrackFormat? = null,
    val pairedTextUri: String? = null
)

class SafLibraryImporter(private val context: Context) {

    private val audioExtensions = setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "wma", "amr")
    private val videoExtensions = setOf("mp4", "mkv", "webm", "mov", "m4v", "3gp", "avi", "ts")
    private val lyricExtensions = setOf("lrc", "txt")
    private val captionExtensions = setOf("srt", "vtt")

    suspend fun importDocuments(uris: List<Uri>): List<ImportedMediaCandidate> = withContext(Dispatchers.IO) {
        val results = mutableListOf<ImportedMediaCandidate>()
        for (uri in uris) {
            takePersistableReadPermission(uri)
            val displayName = queryDisplayName(uri) ?: uri.lastPathSegment ?: "Untitled Media"
            val mime = context.contentResolver.getType(uri).orEmpty()
            val mediaType = resolveMediaType(displayName, mime) ?: continue
            val entity = extractMetadataEntity(uri, displayName, mediaType)
            results.add(ImportedMediaCandidate(entity = entity))
        }
        results
    }

    suspend fun importFolderTree(treeUri: Uri): List<ImportedMediaCandidate> = withContext(Dispatchers.IO) {
        takePersistableReadPermission(treeUri)
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext emptyList()
        val allFiles = mutableListOf<DocumentFile>()
        collectFilesRecursively(root, allFiles, maxDepth = 4)

        val sidecarsByBaseName = mutableMapOf<String, MutableList<DocumentFile>>()
        val mediaFiles = mutableListOf<Pair<DocumentFile, MediaType>>()

        for (file in allFiles) {
            val name = file.name ?: continue
            val ext = name.substringAfterLast('.', "").lowercase()
            val baseName = name.substringBeforeLast('.').lowercase()

            when {
                ext in lyricExtensions || ext in captionExtensions -> {
                    sidecarsByBaseName.getOrPut(baseName) { mutableListOf() }.add(file)
                }
                else -> {
                    val mediaType = resolveMediaType(name, file.type.orEmpty())
                    if (mediaType != null) {
                        mediaFiles.add(file to mediaType)
                    }
                }
            }
        }

        val candidates = mutableListOf<ImportedMediaCandidate>()
        for ((doc, mediaType) in mediaFiles) {
            val name = doc.name ?: "Untitled Media"
            val baseName = name.substringBeforeLast('.').lowercase()
            val entity = extractMetadataEntity(doc.uri, name, mediaType)

            val sidecars = sidecarsByBaseName[baseName].orEmpty()
            val matchedSidecar = when (mediaType) {
                MediaType.AUDIO -> sidecars.firstOrNull { it.name?.endsWith(".lrc", true) == true }
                    ?: sidecars.firstOrNull { it.name?.endsWith(".txt", true) == true }
                MediaType.VIDEO -> sidecars.firstOrNull { it.name?.endsWith(".vtt", true) == true }
                    ?: sidecars.firstOrNull { it.name?.endsWith(".srt", true) == true }
            }

            val pairedContent = matchedSidecar?.let { readTextFromUri(it.uri) }
            val pairedFormat = matchedSidecar?.name?.let { detectTextFormat(it, mediaType) }

            candidates.add(
                ImportedMediaCandidate(
                    entity = entity,
                    pairedTextContent = pairedContent,
                    pairedTextFormat = pairedFormat,
                    pairedTextUri = matchedSidecar?.uri?.toString()
                )
            )
        }
        candidates
    }

    suspend fun readTextFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        takePersistableReadPermission(uri)
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            }
        }.getOrNull()
    }

    fun detectTextFormat(fileName: String, mediaType: MediaType): TextTrackFormat {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "lrc" -> TextTrackFormat.LRC
            "srt" -> TextTrackFormat.SRT
            "vtt" -> TextTrackFormat.VTT
            else -> if (mediaType == MediaType.VIDEO) TextTrackFormat.SRT else TextTrackFormat.PLAIN
        }
    }

    fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }

    private fun collectFilesRecursively(
        dir: DocumentFile,
        out: MutableList<DocumentFile>,
        maxDepth: Int,
        depth: Int = 0
    ) {
        if (depth > maxDepth) return
        val children = runCatching { dir.listFiles() }.getOrDefault(emptyArray())
        for (child in children) {
            if (child.isDirectory) {
                collectFilesRecursively(child, out, maxDepth, depth + 1)
            } else if (child.isFile) {
                out.add(child)
            }
        }
    }

    private fun resolveMediaType(fileName: String, mimeType: String): MediaType? {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when {
            mimeType.startsWith("audio/") || ext in audioExtensions -> MediaType.AUDIO
            mimeType.startsWith("video/") || ext in videoExtensions -> MediaType.VIDEO
            else -> null
        }
    }

    private fun extractMetadataEntity(
        uri: Uri,
        displayName: String,
        mediaType: MediaType
    ): MediaItemEntity {
        val fallbackTitle = displayName.substringBeforeLast('.').ifBlank { displayName }
        var title = fallbackTitle
        var artist = if (mediaType == MediaType.AUDIO) "Local Audio" else "Local Video"
        var album = if (mediaType == MediaType.AUDIO) "Device Library" else "Local Videos"
        var durationMs = 0L
        var cachedArtworkUri: String? = null

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }?.let { title = it.trim() }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }?.let { artist = it.trim() }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() }?.let { album = it.trim() }
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L

            val embeddedArt = retriever.embeddedPicture
            if (embeddedArt != null && embeddedArt.isNotEmpty()) {
                val artDir = File(context.filesDir, "artworks").apply { mkdirs() }
                val artFile = File(artDir, "art_${uri.toString().hashCode().toUInt()}.jpg")
                artFile.writeBytes(embeddedArt)
                cachedArtworkUri = Uri.fromFile(artFile).toString()
            } else if (mediaType == MediaType.VIDEO) {
                val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) {
                    val artDir = File(context.filesDir, "artworks").apply { mkdirs() }
                    val artFile = File(artDir, "vid_${uri.toString().hashCode().toUInt()}.jpg")
                    artFile.outputStream().use { out ->
                        frame.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out)
                    }
                    frame.recycle()
                    cachedArtworkUri = Uri.fromFile(artFile).toString()
                }
            }
        } catch (_: Exception) {
            // Gracefully fall back to filename metadata if retriever fails on an exotic container
        } finally {
            runCatching { retriever.release() }
        }

        return MediaItemEntity(
            mediaType = mediaType,
            uri = uri.toString(),
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            artworkUri = cachedArtworkUri,
            isFavorite = false,
            isSample = false
        )
    }

    private fun takePersistableReadPermission(uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }
}
