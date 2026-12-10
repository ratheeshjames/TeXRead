package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "vault_folders")
data class VaultFolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val accentHex: String = "#0F3460",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "vault_documents",
    foreignKeys = [
        ForeignKey(
            entity = VaultFolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["folderId"])]
)
data class VaultDocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val fileName: String,
    val folderId: Long? = null,
    val isFavorite: Boolean = false,
    val sectionCount: Int = 0,
    val equationCount: Int = 0,
    val readingProgress: Float = 0f,
    val lastSectionId: String? = null,
    val contentPreview: String = "",
    val searchableText: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastReadAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class VaultDocumentWithFolder(
    @Embedded val document: VaultDocumentEntity,
    @Relation(
        parentColumn = "folderId",
        entityColumn = "id"
    )
    val folder: VaultFolderEntity?
)
