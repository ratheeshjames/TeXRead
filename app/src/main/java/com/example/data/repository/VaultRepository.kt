package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.data.local.VaultDao
import com.example.data.local.VaultDocumentEntity
import com.example.data.local.VaultDocumentWithFolder
import com.example.data.local.VaultFolderEntity
import com.example.data.prefs.ReaderPreferences
import com.example.domain.parser.LatexReflowParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class VaultRepository(
    private val context: Context,
    private val vaultDao: VaultDao,
    private val readerPreferences: ReaderPreferences
) {
    private val vaultDir: File by lazy {
        File(context.filesDir, "vault").apply { if (!exists()) mkdirs() }
    }

    val allFolders: Flow<List<VaultFolderEntity>> = vaultDao.observeAllFolders()
    val allDocuments: Flow<List<VaultDocumentWithFolder>> = vaultDao.observeAllDocuments()

    fun observeDocument(docId: Long): Flow<VaultDocumentWithFolder?> =
        vaultDao.observeDocumentById(docId)

    suspend fun getDocument(docId: Long): VaultDocumentWithFolder? =
        vaultDao.getDocumentById(docId)

    /**
     * Pre-populates the offline vault on first launch with default study folders
     * and the rich Mechanical Engineering sample LaTeX sheet so every feature is immediately testable.
     */
    suspend fun seedStarterDocumentIfNeeded() = withContext(Dispatchers.IO) {
        if (readerPreferences.hasSeededStarter()) return@withContext
        if (vaultDao.getDocumentCount() > 0) {
            readerPreferences.markStarterSeeded()
            return@withContext
        }

        val dynamicsFolderId = vaultDao.insertFolder(
            VaultFolderEntity(name = "Dynamics of Machines", accentHex = "#0F3460")
        )
        vaultDao.insertFolder(
            VaultFolderEntity(name = "Thermodynamics", accentHex = "#8C2D19")
        )
        vaultDao.insertFolder(
            VaultFolderEntity(name = "Mathematics", accentHex = "#2D5A43")
        )

        val starterLatex = runCatching {
            context.assets.open("starter_dynamics.tex").bufferedReader().use { it.readText() }
        }.getOrElse {
            """
            \documentclass{article}
            \begin{document}
            \section*{Welcome to TeXRead}
            Euler's identity: ${'$'}${'$'}e^{i\pi} + 1 = 0${'$'}${'$'}
            \end{document}
            """.trimIndent()
        }

        val parsed = LatexReflowParser.parse(starterLatex)
        val fileName = "starter_dynamics_of_machines.tex"
        File(vaultDir, fileName).writeText(starterLatex, Charsets.UTF_8)

        val now = System.currentTimeMillis()
        vaultDao.insertDocument(
            VaultDocumentEntity(
                title = "Day 03: Dynamics of Machines & Machine Design I",
                fileName = fileName,
                folderId = dynamicsFolderId,
                isFavorite = true,
                sectionCount = parsed.sectionCount,
                equationCount = parsed.equationCount,
                readingProgress = 0f,
                lastSectionId = parsed.toc.firstOrNull()?.id,
                contentPreview = parsed.plainTextPreview,
                searchableText = parsed.searchableText,
                createdAt = now,
                lastReadAt = now,
                updatedAt = now
            )
        )

        readerPreferences.markStarterSeeded()
    }

    suspend fun createFolder(name: String, accentHex: String = "#0F3460"): Long =
        withContext(Dispatchers.IO) {
            vaultDao.insertFolder(
                VaultFolderEntity(
                    name = name.trim(),
                    accentHex = accentHex
                )
            )
        }

    suspend fun deleteFolder(folderId: Long) = withContext(Dispatchers.IO) {
        vaultDao.deleteFolderById(folderId)
    }

    /**
     * Imports a .tex / .ltx / .txt file via Android SAF into private internal storage (`filesDir/vault/`).
     */
    suspend fun importDocumentFromUri(uri: Uri, folderId: Long? = null): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawLatex = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Unable to read selected file.")

                val displayFileName = queryDisplayName(uri)
                val parsed = LatexReflowParser.parse(rawLatex)
                val resolvedTitle = displayFileName
                    ?.substringBeforeLast('.')
                    ?.replace('_', ' ')
                    ?.replace('-', ' ')
                    ?.trim()
                    ?.takeIf { it.isNotBlank() && parsed.suggestedTitle == "Untitled LaTeX Note" }
                    ?: parsed.suggestedTitle.ifBlank {
                        displayFileName?.substringBeforeLast('.') ?: "Imported LaTeX Document"
                    }

                saveDocumentInternal(
                    title = resolvedTitle,
                    rawLatex = rawLatex,
                    folderId = folderId,
                    parsed = parsed
                )
            }
        }

    suspend fun savePastedDocument(
        title: String,
        rawLatex: String,
        folderId: Long?
    ): Long = withContext(Dispatchers.IO) {
        val parsed = LatexReflowParser.parse(rawLatex)
        val finalTitle = title.trim().ifBlank { parsed.suggestedTitle }
        saveDocumentInternal(
            title = finalTitle,
            rawLatex = rawLatex,
            folderId = folderId,
            parsed = parsed
        )
    }

    private suspend fun saveDocumentInternal(
        title: String,
        rawLatex: String,
        folderId: Long?,
        parsed: com.example.domain.parser.ParsedLatexDocument
    ): Long {
        val uniqueFileName = "doc_${UUID.randomUUID().toString().replace("-", "").take(12)}.tex"
        File(vaultDir, uniqueFileName).writeText(rawLatex, Charsets.UTF_8)
        val now = System.currentTimeMillis()
        return vaultDao.insertDocument(
            VaultDocumentEntity(
                title = title,
                fileName = uniqueFileName,
                folderId = folderId,
                isFavorite = false,
                sectionCount = parsed.sectionCount,
                equationCount = parsed.equationCount,
                readingProgress = 0f,
                lastSectionId = parsed.toc.firstOrNull()?.id,
                contentPreview = parsed.plainTextPreview,
                searchableText = parsed.searchableText,
                createdAt = now,
                lastReadAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun readRawLatex(fileName: String): String = withContext(Dispatchers.IO) {
        val file = File(vaultDir, fileName)
        if (file.exists()) file.readText(Charsets.UTF_8) else ""
    }

    suspend fun updateDocumentSource(
        docId: Long,
        newTitle: String,
        newRawLatex: String,
        newFolderId: Long?
    ) = withContext(Dispatchers.IO) {
        val existing = vaultDao.getDocumentById(docId)?.document ?: return@withContext
        File(vaultDir, existing.fileName).writeText(newRawLatex, Charsets.UTF_8)
        val parsed = LatexReflowParser.parse(newRawLatex)
        val finalTitle = newTitle.trim().ifBlank { parsed.suggestedTitle }
        vaultDao.updateDocument(
            existing.copy(
                title = finalTitle,
                folderId = newFolderId,
                sectionCount = parsed.sectionCount,
                equationCount = parsed.equationCount,
                contentPreview = parsed.plainTextPreview,
                searchableText = parsed.searchableText,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun renameDocument(docId: Long, newTitle: String) = withContext(Dispatchers.IO) {
        if (newTitle.isNotBlank()) {
            vaultDao.renameDocument(docId, newTitle.trim())
        }
    }

    suspend fun moveDocumentToFolder(docId: Long, folderId: Long?) = withContext(Dispatchers.IO) {
        vaultDao.moveDocumentToFolder(docId, folderId)
    }

    suspend fun toggleFavorite(docId: Long, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        vaultDao.setFavorite(docId, isFavorite)
    }

    suspend fun updateReadingPosition(docId: Long, progress: Float, lastSectionId: String?) =
        withContext(Dispatchers.IO) {
            vaultDao.updateReadingPosition(
                docId = docId,
                progress = progress.coerceIn(0f, 1f),
                lastSectionId = lastSectionId
            )
        }

    suspend fun deleteDocument(doc: VaultDocumentEntity) = withContext(Dispatchers.IO) {
        val file = File(vaultDir, doc.fileName)
        if (file.exists()) file.delete()
        vaultDao.deleteDocumentById(doc.id)
    }

    /**
     * Creates a cleanly named temporary copy inside cache/exports/ and returns a FileProvider URI
     * suitable for Android Share/Export sheets.
     */
    suspend fun prepareShareableTexUri(doc: VaultDocumentEntity): Result<Uri> =
        withContext(Dispatchers.IO) {
            runCatching {
                val sourceFile = File(vaultDir, doc.fileName)
                val exportDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
                val safeBase = doc.title
                    .replace(Regex("[^a-zA-Z0-9._ -]"), "")
                    .trim()
                    .replace(Regex("\\s+"), "_")
                    .take(50)
                    .ifBlank { "texread_document" }
                val exportFile = File(exportDir, "$safeBase.tex")
                sourceFile.copyTo(exportFile, overwrite = true)
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    exportFile
                )
            }
        }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }
}
