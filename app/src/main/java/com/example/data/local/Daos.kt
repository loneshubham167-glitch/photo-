package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotographerDao {
    @Query("SELECT * FROM photographers WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getByEmail(email: String): PhotographerEntity?

    @Query("SELECT * FROM photographers WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<PhotographerEntity?>

    @Query("SELECT * FROM photographers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PhotographerEntity?

    @Query("SELECT COUNT(*) FROM photographers")
    suspend fun countPhotographers(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(photographer: PhotographerEntity)

    @Update
    suspend fun update(photographer: PhotographerEntity)
}

@Dao
interface ClientDao {
    @Query("SELECT * FROM clients WHERE photographerId = :photographerId ORDER BY createdAt DESC")
    fun observeByPhotographer(photographerId: String): Flow<List<ClientEntity>>

    @Query("SELECT * FROM clients WHERE id = :clientId LIMIT 1")
    fun observeById(clientId: String): Flow<ClientEntity?>

    @Query("SELECT * FROM clients WHERE id = :clientId LIMIT 1")
    suspend fun getById(clientId: String): ClientEntity?

    @Query("SELECT * FROM clients WHERE UPPER(loginId) = UPPER(:loginId) LIMIT 1")
    suspend fun getByLoginId(loginId: String): ClientEntity?

    @Query("SELECT * FROM clients WHERE normalizedPhone = :normalizedPhone LIMIT 1")
    suspend fun getByNormalizedPhone(normalizedPhone: String): ClientEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(client: ClientEntity)

    @Update
    suspend fun update(client: ClientEntity)

    @Query("UPDATE clients SET accessEnabled = :enabled WHERE id = :clientId")
    suspend fun setAccessEnabled(clientId: String, enabled: Boolean)

    @Query("UPDATE clients SET passwordHash = :passwordHash WHERE id = :clientId")
    suspend fun updatePasswordHash(clientId: String, passwordHash: String)
}

@Dao
interface EventDao {
    @Query("SELECT * FROM events WHERE photographerId = :photographerId ORDER BY createdAt DESC")
    fun observeByPhotographer(photographerId: String): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE clientId = :clientId ORDER BY createdAt DESC")
    fun observeByClient(clientId: String): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE id = :eventId LIMIT 1")
    fun observeById(eventId: String): Flow<EventEntity?>

    @Query("SELECT * FROM events WHERE id = :eventId LIMIT 1")
    suspend fun getById(eventId: String): EventEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(event: EventEntity)

    @Update
    suspend fun update(event: EventEntity)
}

@Dao
interface PhotoDao {
    @Query("SELECT * FROM photos WHERE eventId = :eventId ORDER BY photoNumber ASC")
    fun observeByEvent(eventId: String): Flow<List<PhotoEntity>>

    @Query(
        """
        SELECT p.* FROM photos p
        INNER JOIN events e ON p.eventId = e.id
        WHERE e.photographerId = :photographerId
        ORDER BY p.createdAt DESC
        """
    )
    fun observeAllByPhotographer(photographerId: String): Flow<List<PhotoEntity>>

    @Query(
        """
        SELECT p.* FROM photos p
        INNER JOIN events e ON p.eventId = e.id
        WHERE e.clientId = :clientId
        ORDER BY p.photoNumber ASC
        """
    )
    fun observeAllByClient(clientId: String): Flow<List<PhotoEntity>>

    @Query("SELECT COALESCE(MAX(photoNumber), 0) FROM photos WHERE eventId = :eventId")
    suspend fun getMaxPhotoNumber(eventId: String): Int

    @Query("SELECT * FROM photos WHERE id = :photoId LIMIT 1")
    suspend fun getById(photoId: String): PhotoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(photos: List<PhotoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(photo: PhotoEntity)

    @Update
    suspend fun update(photo: PhotoEntity)

    @Query(
        """
        UPDATE photos
        SET uploadStatus = :status, uploadProgress = :progress, bytesUploaded = :bytesUploaded,
            uploadError = :error, driveFileId = :driveFileId, resumableSessionUri = :sessionUri
        WHERE id = :photoId
        """
    )
    suspend fun updateUploadState(
        photoId: String,
        status: String,
        progress: Float,
        bytesUploaded: Long,
        error: String?,
        driveFileId: String?,
        sessionUri: String?
    )

    @Query("DELETE FROM photos WHERE id = :photoId")
    suspend fun deleteById(photoId: String)
}

@Dao
interface NotificationDao {
    @Query(
        """
        SELECT * FROM notifications
        WHERE recipientRole = :role AND recipientId = :recipientId
        ORDER BY createdAt DESC
        """
    )
    fun observeForRecipient(role: String, recipientId: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE recipientRole = :role AND recipientId = :recipientId")
    suspend fun markAllRead(role: String, recipientId: String)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE eventId = :eventId ORDER BY createdAt ASC")
    fun observeByEvent(eventId: String): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: MessageEntity)
}
