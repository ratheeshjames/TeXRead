package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {

    @Query("SELECT * FROM vault_folders ORDER BY name COLLATE NOCASE ASC")
    fun observeAllFolders(): Flow<List<VaultFolderEntity>>

    @Query("SELECT * FROM vault_folders ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllFoldersOnce(): List<VaultFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: VaultFolderEntity): Long

    @Update
    suspend fun updateFolder(folder: VaultFolderEntity)

    @Query("DELETE FROM vault_folders WHERE id = :folderId")
    suspend fun deleteFolderById(folderId: Long)

    @Transaction
    @Query("SELECT * FROM vault_documents ORDER BY lastReadAt DESC, updatedAt DESC")
    fun observeAllDocuments(): Flow<List<VaultDocumentWithFolder>>

    @Transaction
    @Query("SELECT * FROM vault_documents WHERE id = :docId LIMIT 1")
    fun observeDocumentById(docId: Long): Flow<VaultDocumentWithFolder?>

    @Transaction
    @Query("SELECT * FROM vault_documents WHERE id = :docId LIMIT 1")
    suspend fun getDocumentById(docId: Long): VaultDocumentWithFolder?

    @Query("SELECT COUNT(*) FROM vault_documents")
    suspend fun getDocumentCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(doc: VaultDocumentEntity): Long

    @Update
    suspend fun updateDocument(doc: VaultDocumentEntity)

    @Query("UPDATE vault_documents SET title = :newTitle, updatedAt = :updatedAt WHERE id = :docId")
    suspend fun renameDocument(docId: Long, newTitle: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE vault_documents SET folderId = :folderId, updatedAt = :updatedAt WHERE id = :docId")
    suspend fun moveDocumentToFolder(docId: Long, folderId: Long?, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE vault_documents SET isFavorite = :isFavorite WHERE id = :docId")
    suspend fun setFavorite(docId: Long, isFavorite: Boolean)

    @Query(
        """
        UPDATE vault_documents
        SET readingProgress = :progress,
            lastSectionId = :lastSectionId,
            lastReadAt = :lastReadAt
        WHERE id = :docId
        """
    )
    suspend fun updateReadingPosition(
        docId: Long,
        progress: Float,
        lastSectionId: String?,
        lastReadAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM vault_documents WHERE id = :docId")
    suspend fun deleteDocumentById(docId: Long)
}
