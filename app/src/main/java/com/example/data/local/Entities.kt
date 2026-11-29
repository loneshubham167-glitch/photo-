package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

enum class EventStatus(val label: String) {
    OPEN("Selection Open"),
    SELECTION_COMPLETED("Selection Completed"),
    EDITING_COMPLETED("Editing Completed"),
    ALBUM_COMPLETED("Album Completed")
}

enum class PhotoFolderType(val driveFolderName: String) {
    ORIGINAL("Original Photos"),
    FINAL_EDITED("Final Edited Photos")
}

enum class PhotoUploadStatus(val label: String) {
    QUEUED("Queued"),
    UPLOADING("Uploading"),
    PAUSED("Paused"),
    UPLOADED("Synced to Drive"),
    LOCAL_ONLY("Saved Locally"),
    FAILED("Failed")
}

enum class NotificationRole {
    PHOTOGRAPHER,
    CLIENT
}

enum class NotificationType(val label: String) {
    GALLERY_CREATED("New Gallery Created"),
    PHOTOS_UPLOADED("Photos Uploaded"),
    CLIENT_OPENED_GALLERY("Client Opened Gallery"),
    CLIENT_SELECTED_PHOTOS("Client Selected Photos"),
    FINAL_SELECTION_SUBMITTED("Final Selection Completed"),
    EDITED_PHOTOS_UPLOADED("Edited Photos Uploaded"),
    ALBUM_COMPLETED("Album Completed"),
    MESSAGE("Studio Message")
}

@Entity(
    tableName = "photographers",
    indices = [Index(value = ["email"], unique = true)]
)
data class PhotographerEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val fullName: String,
    val studioName: String,
    val email: String,
    val mobileNumber: String,
    val passwordHash: String,
    val logoPath: String? = null,
    val googleDriveEmail: String? = null,
    val driveRootFolderId: String? = null,
    val driveClientsFolderId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "clients",
    foreignKeys = [
        ForeignKey(
            entity = PhotographerEntity::class,
            parentColumns = ["id"],
            childColumns = ["photographerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["photographerId"]),
        Index(value = ["loginId"], unique = true),
        Index(value = ["normalizedPhone"])
    ]
)
data class ClientEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val photographerId: String,
    val name: String,
    val mobileNumber: String,
    val normalizedPhone: String,
    val email: String? = null,
    val loginId: String,
    val passwordHash: String,
    val accessEnabled: Boolean = true,
    val driveFolderId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "events",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PhotographerEntity::class,
            parentColumns = ["id"],
            childColumns = ["photographerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["clientId"]),
        Index(value = ["photographerId"])
    ]
)
data class EventEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val photographerId: String,
    val clientId: String,
    val eventName: String,
    val eventDate: String,
    val eventType: String,
    val status: String = EventStatus.OPEN.name,
    val maxFavorites: Int = 0, // 0 = unlimited
    val maxAlbumSelections: Int = 40,
    val maxEditingSelections: Int = 25,
    val submittedAt: Long? = null,
    val clientOpenedOnce: Boolean = false,
    val driveEventFolderId: String? = null,
    val driveOriginalFolderId: String? = null,
    val driveAlbumSelectedFolderId: String? = null,
    val driveEditingSelectedFolderId: String? = null,
    val driveFinalEditedFolderId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun parsedStatus(): EventStatus =
        EventStatus.entries.firstOrNull { it.name == status } ?: EventStatus.OPEN

    fun isSelectionLocked(): Boolean =
        parsedStatus() != EventStatus.OPEN
}

@Entity(
    tableName = "photos",
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["eventId"])]
)
data class PhotoEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val eventId: String,
    val photoNumber: Int,
    val fileName: String,
    val localPath: String,
    val thumbnailPath: String,
    val mimeType: String = "image/jpeg",
    val totalBytes: Long = 0L,
    val bytesUploaded: Long = 0L,
    val uploadProgress: Float = 0f,
    val uploadStatus: String = PhotoUploadStatus.LOCAL_ONLY.name,
    val uploadError: String? = null,
    val resumableSessionUri: String? = null,
    val driveFileId: String? = null,
    val folderType: String = PhotoFolderType.ORIGINAL.name,
    val favorite: Boolean = false,
    val selectedForAlbum: Boolean = false,
    val selectedForEditing: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun parsedUploadStatus(): PhotoUploadStatus =
        PhotoUploadStatus.entries.firstOrNull { it.name == uploadStatus } ?: PhotoUploadStatus.LOCAL_ONLY

    fun parsedFolderType(): PhotoFolderType =
        PhotoFolderType.entries.firstOrNull { it.name == folderType } ?: PhotoFolderType.ORIGINAL

    fun formattedNumber(): String = "#${photoNumber.toString().padStart(3, '0')}"
}

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["recipientRole", "recipientId"])]
)
data class NotificationEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val recipientRole: String,
    val recipientId: String,
    val eventId: String? = null,
    val type: String,
    val title: String,
    val message: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun parsedType(): NotificationType =
        NotificationType.entries.firstOrNull { it.name == type } ?: NotificationType.MESSAGE
}

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["eventId"])]
)
data class MessageEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val eventId: String,
    val senderRole: String,
    val senderName: String,
    val body: String,
    val createdAt: Long = System.currentTimeMillis()
)
