package com.example.data.repository

import android.net.Uri
import com.example.data.drive.EventDriveFolders
import com.example.data.drive.GoogleDriveManager
import com.example.data.local.AppDatabase
import com.example.data.local.ClientEntity
import com.example.data.local.EventEntity
import com.example.data.local.EventStatus
import com.example.data.local.MessageEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.NotificationRole
import com.example.data.local.NotificationType
import com.example.data.local.PhotoEntity
import com.example.data.local.PhotoFolderType
import com.example.data.local.PhotoUploadStatus
import com.example.data.local.PhotographerEntity
import com.example.data.local.SessionRole
import com.example.data.local.SessionStore
import com.example.data.local.UserSession
import com.example.data.media.LocalPhotoStorage
import com.example.data.media.StudioNotificationDispatcher
import com.example.security.PasswordHasher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.File

data class CreatedClientBundle(
    val client: ClientEntity,
    val event: EventEntity,
    val oneTimePassword: String
)

data class PendingOtpChallenge(
    val clientId: String,
    val clientName: String,
    val mobileNumber: String,
    val otpCode: String,
    val expiresAtMillis: Long
)

class PhotoSelectRepository(
    private val db: AppDatabase,
    private val sessionStore: SessionStore,
    private val mediaStorage: LocalPhotoStorage,
    private val driveManager: GoogleDriveManager,
    private val notificationDispatcher: StudioNotificationDispatcher
) {
    private val photographerDao = db.photographerDao()
    private val clientDao = db.clientDao()
    private val eventDao = db.eventDao()
    private val photoDao = db.photoDao()
    private val notificationDao = db.notificationDao()
    private val messageDao = db.messageDao()

    // In-memory short-lived OTP challenges (expires in 5 minutes)
    private val activeOtpChallenges = mutableMapOf<String, PendingOtpChallenge>()

    val sessionFlow: Flow<UserSession> = sessionStore.sessionFlow
    val driveConnectionState = driveManager.connectionState

    // -------------------------------------------------------------------------
    // Photographer Auth & Profile
    // -------------------------------------------------------------------------

    suspend fun hasAnyPhotographerAccount(): Boolean = photographerDao.countPhotographers() > 0

    suspend fun registerPhotographer(
        fullName: String,
        studioName: String,
        email: String,
        mobileNumber: String,
        password: String
    ): Result<PhotographerEntity> {
        val cleanEmail = email.trim().lowercase()
        if (fullName.isBlank() || studioName.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your name and studio name."))
        }
        if (!PasswordHasher.isValidEmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        if (PasswordHasher.normalizePhone(mobileNumber).length < 7) {
            return Result.failure(IllegalArgumentException("Enter a valid mobile number."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        if (photographerDao.getByEmail(cleanEmail) != null) {
            return Result.failure(IllegalArgumentException("An account with this email already exists."))
        }
        val entity = PhotographerEntity(
            fullName = fullName.trim(),
            studioName = studioName.trim(),
            email = cleanEmail,
            mobileNumber = mobileNumber.trim(),
            passwordHash = PasswordHasher.hashSecret(password)
        )
        photographerDao.insert(entity)
        sessionStore.saveSession(SessionRole.PHOTOGRAPHER, entity.id)
        return Result.success(entity)
    }

    suspend fun loginPhotographer(email: String, password: String): Result<PhotographerEntity> {
        val cleanEmail = email.trim().lowercase()
        val photographer = photographerDao.getByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("No photographer account found for this email."))
        if (!PasswordHasher.verifySecret(password, photographer.passwordHash)) {
            return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
        }
        sessionStore.saveSession(SessionRole.PHOTOGRAPHER, photographer.id)
        return Result.success(photographer)
    }

    suspend fun resetPhotographerPassword(
        email: String,
        mobileNumber: String,
        newPassword: String
    ): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        val photographer = photographerDao.getByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("No studio account matches that email."))
        if (PasswordHasher.normalizePhone(photographer.mobileNumber) != PasswordHasher.normalizePhone(mobileNumber)) {
            return Result.failure(IllegalArgumentException("Mobile number does not match our studio record."))
        }
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("New password must be at least 6 characters."))
        }
        photographerDao.update(
            photographer.copy(passwordHash = PasswordHasher.hashSecret(newPassword))
        )
        return Result.success(Unit)
    }

    suspend fun updatePhotographerProfile(
        photographerId: String,
        fullName: String,
        studioName: String,
        mobileNumber: String,
        logoUri: Uri?
    ): Result<PhotographerEntity> {
        val current = photographerDao.getById(photographerId)
            ?: return Result.failure(IllegalStateException("Photographer profile not found."))
        if (fullName.isBlank() || studioName.isBlank()) {
            return Result.failure(IllegalArgumentException("Name and Studio Name cannot be empty."))
        }
        val logoPath = if (logoUri != null) {
            mediaStorage.importStudioLogo(logoUri, photographerId)
        } else {
            current.logoPath
        }
        val updated = current.copy(
            fullName = fullName.trim(),
            studioName = studioName.trim(),
            mobileNumber = mobileNumber.trim(),
            logoPath = logoPath
        )
        photographerDao.update(updated)
        return Result.success(updated)
    }

    suspend fun logout() {
        driveManager.disconnect()
        sessionStore.clearSession()
    }

    suspend fun setDeviceAlertsEnabled(enabled: Boolean) {
        sessionStore.setDeviceAlertsEnabled(enabled)
    }

    // -------------------------------------------------------------------------
    // Client Auth (Client ID + Password OR Mobile + OTP)
    // -------------------------------------------------------------------------

    suspend fun loginClientWithCredentials(loginId: String, password: String): Result<ClientEntity> {
        val client = clientDao.getByLoginId(loginId.trim())
            ?: return Result.failure(IllegalArgumentException("Invalid Client Login ID."))
        if (!client.accessEnabled) {
            return Result.failure(IllegalStateException("Your gallery access has been temporarily disabled by your photographer."))
        }
        if (!PasswordHasher.verifySecret(password.trim(), client.passwordHash)) {
            return Result.failure(IllegalArgumentException("Incorrect password or invitation code."))
        }
        sessionStore.saveSession(SessionRole.CLIENT, client.id)
        return Result.success(client)
    }

    suspend fun requestClientOtp(mobileNumber: String): Result<PendingOtpChallenge> {
        val normalized = PasswordHasher.normalizePhone(mobileNumber)
        if (normalized.length < 7) {
            return Result.failure(IllegalArgumentException("Enter a valid mobile number."))
        }
        val client = clientDao.getByNormalizedPhone(normalized)
            ?: return Result.failure(IllegalArgumentException("No client gallery is linked to this mobile number."))
        if (!client.accessEnabled) {
            return Result.failure(IllegalStateException("Your gallery access has been disabled by your photographer."))
        }
        val challenge = PendingOtpChallenge(
            clientId = client.id,
            clientName = client.name,
            mobileNumber = client.mobileNumber,
            otpCode = PasswordHasher.generateSixDigitOtp(),
            expiresAtMillis = System.currentTimeMillis() + 5 * 60 * 1000L
        )
        activeOtpChallenges[normalized] = challenge
        return Result.success(challenge)
    }

    suspend fun verifyClientOtp(mobileNumber: String, otpInput: String): Result<ClientEntity> {
        val normalized = PasswordHasher.normalizePhone(mobileNumber)
        val challenge = activeOtpChallenges[normalized]
            ?: return Result.failure(IllegalArgumentException("Request a new OTP code first."))
        if (System.currentTimeMillis() > challenge.expiresAtMillis) {
            activeOtpChallenges.remove(normalized)
            return Result.failure(IllegalStateException("OTP expired. Please request a fresh code."))
        }
        if (challenge.otpCode != otpInput.trim()) {
            return Result.failure(IllegalArgumentException("Invalid OTP code. Please check and try again."))
        }
        activeOtpChallenges.remove(normalized)
        val client = clientDao.getById(challenge.clientId)
            ?: return Result.failure(IllegalStateException("Client record not found."))
        if (!client.accessEnabled) {
            return Result.failure(IllegalStateException("Gallery access has been disabled by your photographer."))
        }
        sessionStore.saveSession(SessionRole.CLIENT, client.id)
        return Result.success(client)
    }

    // -------------------------------------------------------------------------
    // Observers
    // -------------------------------------------------------------------------

    fun observePhotographer(id: String): Flow<PhotographerEntity?> = photographerDao.observeById(id)
    fun observeClients(photographerId: String): Flow<List<ClientEntity>> = clientDao.observeByPhotographer(photographerId)
    fun observeClient(clientId: String): Flow<ClientEntity?> = clientDao.observeById(clientId)
    fun observeEventsForPhotographer(photographerId: String): Flow<List<EventEntity>> = eventDao.observeByPhotographer(photographerId)
    fun observeEventsForClient(clientId: String): Flow<List<EventEntity>> = eventDao.observeByClient(clientId)
    fun observeEvent(eventId: String): Flow<EventEntity?> = eventDao.observeById(eventId)
    fun observePhotosForEvent(eventId: String): Flow<List<PhotoEntity>> = photoDao.observeByEvent(eventId)
    fun observeAllPhotosForPhotographer(photographerId: String): Flow<List<PhotoEntity>> = photoDao.observeAllByPhotographer(photographerId)
    fun observeAllPhotosForClient(clientId: String): Flow<List<PhotoEntity>> = photoDao.observeAllByClient(clientId)
    fun observeNotifications(role: NotificationRole, recipientId: String): Flow<List<NotificationEntity>> =
        notificationDao.observeForRecipient(role.name, recipientId)
    fun observeMessages(eventId: String): Flow<List<MessageEntity>> = messageDao.observeByEvent(eventId)

    // -------------------------------------------------------------------------
    // Client & Event Creation + Security Controls
    // -------------------------------------------------------------------------

    suspend fun createClientWithInitialEvent(
        photographerId: String,
        clientName: String,
        mobileNumber: String,
        email: String?,
        eventName: String,
        eventDate: String,
        eventType: String,
        customLoginId: String?,
        customPassword: String?,
        maxFavorites: Int,
        maxAlbumSelections: Int,
        maxEditingSelections: Int
    ): Result<CreatedClientBundle> {
        if (clientName.isBlank() || eventName.isBlank()) {
            return Result.failure(IllegalArgumentException("Client Name and Event Name are required."))
        }
        val normalizedPhone = PasswordHasher.normalizePhone(mobileNumber)
        if (normalizedPhone.length < 7) {
            return Result.failure(IllegalArgumentException("Enter a valid client mobile number."))
        }
        val loginId = customLoginId?.trim()?.uppercase()?.ifBlank { null }
            ?: PasswordHasher.generateClientLoginId(clientName)
        if (clientDao.getByLoginId(loginId) != null) {
            return Result.failure(IllegalArgumentException("Client Login ID '$loginId' is already in use."))
        }
        val rawPassword = customPassword?.trim()?.ifBlank { null }
            ?: PasswordHasher.generateInvitationCode()
        if (rawPassword.length < 4) {
            return Result.failure(IllegalArgumentException("Invitation password must be at least 4 characters."))
        }

        val client = ClientEntity(
            photographerId = photographerId,
            name = clientName.trim(),
            mobileNumber = mobileNumber.trim(),
            normalizedPhone = normalizedPhone,
            email = email?.trim()?.ifBlank { null },
            loginId = loginId,
            passwordHash = PasswordHasher.hashSecret(rawPassword),
            accessEnabled = true
        )
        clientDao.insert(client)

        val event = EventEntity(
            photographerId = photographerId,
            clientId = client.id,
            eventName = eventName.trim(),
            eventDate = eventDate.trim().ifBlank { "Upcoming" },
            eventType = eventType.trim().ifBlank { "Wedding" },
            maxFavorites = maxFavorites.coerceAtLeast(0),
            maxAlbumSelections = maxAlbumSelections.coerceAtLeast(0),
            maxEditingSelections = maxEditingSelections.coerceAtLeast(0)
        )
        eventDao.insert(event)

        // Attempt silent Drive folder hierarchy sync if Google Drive is already authorized
        if (driveManager.isAuthorized()) {
            syncDriveFoldersForEvent(event.id)
        }

        dispatchNotification(
            role = NotificationRole.CLIENT,
            recipientId = client.id,
            eventId = event.id,
            type = NotificationType.GALLERY_CREATED,
            title = "New Private Gallery Ready",
            message = "Your gallery for ${event.eventName} has been created. Sign in to view your photos."
        )
        dispatchNotification(
            role = NotificationRole.PHOTOGRAPHER,
            recipientId = photographerId,
            eventId = event.id,
            type = NotificationType.GALLERY_CREATED,
            title = "Gallery Created for ${client.name}",
            message = "${event.eventName} (${event.eventType}) private gallery initialized."
        )

        return Result.success(CreatedClientBundle(client, event, rawPassword))
    }

    suspend fun createEventForExistingClient(
        photographerId: String,
        clientId: String,
        eventName: String,
        eventDate: String,
        eventType: String,
        maxFavorites: Int,
        maxAlbumSelections: Int,
        maxEditingSelections: Int
    ): Result<EventEntity> {
        val client = clientDao.getById(clientId)
            ?: return Result.failure(IllegalArgumentException("Select a valid client."))
        if (client.photographerId != photographerId) {
            return Result.failure(IllegalStateException("Unauthorized client access."))
        }
        if (eventName.isBlank()) {
            return Result.failure(IllegalArgumentException("Event Name is required."))
        }
        val event = EventEntity(
            photographerId = photographerId,
            clientId = clientId,
            eventName = eventName.trim(),
            eventDate = eventDate.trim().ifBlank { "Upcoming" },
            eventType = eventType.trim().ifBlank { "Wedding" },
            maxFavorites = maxFavorites.coerceAtLeast(0),
            maxAlbumSelections = maxAlbumSelections.coerceAtLeast(0),
            maxEditingSelections = maxEditingSelections.coerceAtLeast(0)
        )
        eventDao.insert(event)

        if (driveManager.isAuthorized()) {
            syncDriveFoldersForEvent(event.id)
        }

        dispatchNotification(
            role = NotificationRole.CLIENT,
            recipientId = client.id,
            eventId = event.id,
            type = NotificationType.GALLERY_CREATED,
            title = "New Event Gallery Added",
            message = "Your photographer created a new gallery: ${event.eventName}."
        )
        return Result.success(event)
    }

    suspend fun setClientAccessEnabled(photographerId: String, clientId: String, enabled: Boolean): Result<Unit> {
        val client = clientDao.getById(clientId)
            ?: return Result.failure(IllegalArgumentException("Client not found."))
        if (client.photographerId != photographerId) {
            return Result.failure(IllegalStateException("Unauthorized operation."))
        }
        clientDao.setAccessEnabled(clientId, enabled)
        return Result.success(Unit)
    }

    suspend fun regenerateClientInvitationCode(photographerId: String, clientId: String): Result<String> {
        val client = clientDao.getById(clientId)
            ?: return Result.failure(IllegalArgumentException("Client not found."))
        if (client.photographerId != photographerId) {
            return Result.failure(IllegalStateException("Unauthorized operation."))
        }
        val newCode = PasswordHasher.generateInvitationCode()
        clientDao.updatePasswordHash(clientId, PasswordHasher.hashSecret(newCode))
        return Result.success(newCode)
    }

    suspend fun updateEventSelectionLimits(
        photographerId: String,
        eventId: String,
        maxFavorites: Int,
        maxAlbum: Int,
        maxEditing: Int
    ): Result<Unit> {
        val event = eventDao.getById(eventId)
            ?: return Result.failure(IllegalArgumentException("Event not found."))
        if (event.photographerId != photographerId) {
            return Result.failure(IllegalStateException("Unauthorized operation."))
        }
        eventDao.update(
            event.copy(
                maxFavorites = maxFavorites.coerceAtLeast(0),
                maxAlbumSelections = maxAlbum.coerceAtLeast(0),
                maxEditingSelections = maxEditing.coerceAtLeast(0)
            )
        )
        return Result.success(Unit)
    }

    // -------------------------------------------------------------------------
    // Google Drive Connection & Folder Sync
    // -------------------------------------------------------------------------

    suspend fun connectGoogleDriveWithToken(photographerId: String, token: String): Result<Unit> {
        val result = driveManager.connectWithAccessToken(token)
        return result.map { state ->
            val p = photographerDao.getById(photographerId)
            if (p != null) {
                photographerDao.update(p.copy(googleDriveEmail = state.accountEmail))
            }
        }
    }

    suspend fun connectGoogleDriveViaBackend(photographerId: String, studioToken: String): Result<Unit> {
        val result = driveManager.connectViaSecureBackend(studioToken)
        return result.map { state ->
            val p = photographerDao.getById(photographerId)
            if (p != null) {
                photographerDao.update(p.copy(googleDriveEmail = state.accountEmail))
            }
        }
    }

    fun disconnectGoogleDrive() = driveManager.disconnect()

    suspend fun syncDriveFoldersForEvent(eventId: String): Result<EventDriveFolders> {
        val event = eventDao.getById(eventId)
            ?: return Result.failure(IllegalArgumentException("Event not found."))
        val client = clientDao.getById(event.clientId)
            ?: return Result.failure(IllegalArgumentException("Client not found."))

        val folderResult = driveManager.ensureEventFolderHierarchy(client.name, event.eventName)
        return folderResult.onSuccess { folders ->
            val photographer = photographerDao.getById(event.photographerId)
            if (photographer != null) {
                photographerDao.update(
                    photographer.copy(
                        driveRootFolderId = folders.rootFolderId,
                        driveClientsFolderId = folders.clientsFolderId
                    )
                )
            }
            clientDao.update(client.copy(driveFolderId = folders.clientFolderId))
            eventDao.update(
                event.copy(
                    driveEventFolderId = folders.eventFolderId,
                    driveOriginalFolderId = folders.originalPhotosFolderId,
                    driveAlbumSelectedFolderId = folders.albumSelectedFolderId,
                    driveEditingSelectedFolderId = folders.editingSelectedFolderId,
                    driveFinalEditedFolderId = folders.finalEditedFolderId
                )
            )
        }
    }

    // -------------------------------------------------------------------------
    // Photo Import, Resumable Upload, Pause, Resume, Retry
    // -------------------------------------------------------------------------

    suspend fun queuePhotosFromPicker(
        photographerId: String,
        eventId: String,
        uris: List<Uri>,
        folderType: PhotoFolderType
    ): Result<List<PhotoEntity>> {
        if (uris.isEmpty()) return Result.success(emptyList())
        val event = eventDao.getById(eventId)
            ?: return Result.failure(IllegalArgumentException("Select a valid event first."))
        if (event.photographerId != photographerId) {
            return Result.failure(IllegalStateException("Unauthorized upload attempt."))
        }

        var nextNum = photoDao.getMaxPhotoNumber(eventId)
        val created = mutableListOf<PhotoEntity>()
        val isDriveReady = driveManager.isAuthorized()

        for (uri in uris) {
            val imported = mediaStorage.importPickedPhoto(
                sourceUri = uri,
                eventId = eventId,
                folderSegment = folderType.name.lowercase()
            )
            nextNum += 1
            val entity = PhotoEntity(
                eventId = eventId,
                photoNumber = nextNum,
                fileName = imported.fileName,
                localPath = imported.localPath,
                thumbnailPath = imported.thumbnailPath,
                mimeType = imported.mimeType,
                totalBytes = imported.fileSizeBytes,
                bytesUploaded = if (isDriveReady) 0L else imported.fileSizeBytes,
                uploadProgress = if (isDriveReady) 0f else 1f,
                uploadStatus = if (isDriveReady) PhotoUploadStatus.QUEUED.name else PhotoUploadStatus.LOCAL_ONLY.name,
                folderType = folderType.name
            )
            created.add(entity)
        }
        photoDao.insertAll(created)

        val notifType = if (folderType == PhotoFolderType.FINAL_EDITED) {
            NotificationType.EDITED_PHOTOS_UPLOADED
        } else {
            NotificationType.PHOTOS_UPLOADED
        }
        val title = if (folderType == PhotoFolderType.FINAL_EDITED) {
            "Final Edited Photos Ready"
        } else {
            "New Photos Uploaded"
        }
        dispatchNotification(
            role = NotificationRole.CLIENT,
            recipientId = event.clientId,
            eventId = event.id,
            type = notifType,
            title = title,
            message = "${created.size} photo(s) added to ${event.eventName} (${folderType.driveFolderName})."
        )
        return Result.success(created)
    }

    suspend fun uploadSinglePhotoToDrive(photoId: String): Result<Unit> {
        val photo = photoDao.getById(photoId)
            ?: return Result.failure(IllegalArgumentException("Photo not found."))
        val event = eventDao.getById(photo.eventId)
            ?: return Result.failure(IllegalArgumentException("Event not found."))

        if (!driveManager.isAuthorized()) {
            photoDao.updateUploadState(
                photoId = photo.id,
                status = PhotoUploadStatus.LOCAL_ONLY.name,
                progress = 1f,
                bytesUploaded = photo.totalBytes,
                error = null,
                driveFileId = photo.driveFileId,
                sessionUri = photo.resumableSessionUri
            )
            return Result.success(Unit)
        }

        // Ensure target Drive folder exists
        var targetFolderId = when (photo.parsedFolderType()) {
            PhotoFolderType.ORIGINAL -> event.driveOriginalFolderId
            PhotoFolderType.FINAL_EDITED -> event.driveFinalEditedFolderId
        }
        if (targetFolderId.isNullOrBlank()) {
            val synced = syncDriveFoldersForEvent(event.id).getOrElse { err ->
                photoDao.updateUploadState(
                    photoId = photo.id,
                    status = PhotoUploadStatus.FAILED.name,
                    progress = photo.uploadProgress,
                    bytesUploaded = photo.bytesUploaded,
                    error = err.localizedMessage ?: "Drive folder sync failed",
                    driveFileId = null,
                    sessionUri = photo.resumableSessionUri
                )
                return Result.failure(err)
            }
            targetFolderId = when (photo.parsedFolderType()) {
                PhotoFolderType.ORIGINAL -> synced.originalPhotosFolderId
                PhotoFolderType.FINAL_EDITED -> synced.finalEditedFolderId
            }
        }

        photoDao.updateUploadState(
            photoId = photo.id,
            status = PhotoUploadStatus.UPLOADING.name,
            progress = photo.uploadProgress,
            bytesUploaded = photo.bytesUploaded,
            error = null,
            driveFileId = photo.driveFileId,
            sessionUri = photo.resumableSessionUri
        )

        var activeSessionUri = photo.resumableSessionUri
        return try {
            val outcome = driveManager.uploadFileResumable(
                file = File(photo.localPath),
                fileName = "${photo.formattedNumber()}_${photo.fileName}",
                mimeType = photo.mimeType,
                parentFolderId = targetFolderId,
                existingSessionUri = activeSessionUri,
                onSessionCreated = { session ->
                    activeSessionUri = session
                    photoDao.updateUploadState(
                        photoId = photo.id,
                        status = PhotoUploadStatus.UPLOADING.name,
                        progress = photo.uploadProgress,
                        bytesUploaded = photo.bytesUploaded,
                        error = null,
                        driveFileId = null,
                        sessionUri = session
                    )
                },
                onProgress = { uploaded, total ->
                    val pct = if (total > 0) (uploaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                    photoDao.updateUploadState(
                        photoId = photo.id,
                        status = PhotoUploadStatus.UPLOADING.name,
                        progress = pct,
                        bytesUploaded = uploaded,
                        error = null,
                        driveFileId = null,
                        sessionUri = activeSessionUri
                    )
                }
            ).getOrElse { err ->
                photoDao.updateUploadState(
                    photoId = photo.id,
                    status = PhotoUploadStatus.FAILED.name,
                    progress = photo.uploadProgress,
                    bytesUploaded = photo.bytesUploaded,
                    error = err.localizedMessage ?: "Upload failed",
                    driveFileId = null,
                    sessionUri = activeSessionUri
                )
                return Result.failure(err)
            }

            photoDao.updateUploadState(
                photoId = photo.id,
                status = PhotoUploadStatus.UPLOADED.name,
                progress = 1f,
                bytesUploaded = outcome.bytesUploaded,
                error = null,
                driveFileId = outcome.driveFileId,
                sessionUri = null
            )
            Result.success(Unit)
        } catch (ce: CancellationException) {
            photoDao.updateUploadState(
                photoId = photo.id,
                status = PhotoUploadStatus.PAUSED.name,
                progress = photo.uploadProgress,
                bytesUploaded = photo.bytesUploaded,
                error = null,
                driveFileId = null,
                sessionUri = activeSessionUri
            )
            throw ce
        }
    }

    suspend fun markPhotoPaused(photoId: String) {
        val photo = photoDao.getById(photoId) ?: return
        photoDao.updateUploadState(
            photoId = photo.id,
            status = PhotoUploadStatus.PAUSED.name,
            progress = photo.uploadProgress,
            bytesUploaded = photo.bytesUploaded,
            error = null,
            driveFileId = photo.driveFileId,
            sessionUri = photo.resumableSessionUri
        )
    }

    // -------------------------------------------------------------------------
    // Client Gallery Selections, Limits & Final Submission
    // -------------------------------------------------------------------------

    suspend fun recordClientOpenedGallery(clientId: String, eventId: String) {
        val event = eventDao.getById(eventId) ?: return
        if (event.clientId != clientId || event.clientOpenedOnce) return
        val client = clientDao.getById(clientId) ?: return
        eventDao.update(event.copy(clientOpenedOnce = true))
        dispatchNotification(
            role = NotificationRole.PHOTOGRAPHER,
            recipientId = event.photographerId,
            eventId = event.id,
            type = NotificationType.CLIENT_OPENED_GALLERY,
            title = "${client.name} Opened Gallery",
            message = "${client.name} opened ${event.eventName} for photo review."
        )
    }

    suspend fun togglePhotoSelection(
        clientId: String,
        photoId: String,
        category: SelectionCategory
    ): Result<PhotoEntity> {
        val photo = photoDao.getById(photoId)
            ?: return Result.failure(IllegalArgumentException("Photo not found."))
        val event = eventDao.getById(photo.eventId)
            ?: return Result.failure(IllegalArgumentException("Gallery not found."))
        val client = clientDao.getById(clientId)
            ?: return Result.failure(IllegalStateException("Client session invalid."))

        if (event.clientId != clientId || !client.accessEnabled) {
            return Result.failure(IllegalStateException("You do not have permission to modify this gallery."))
        }
        if (event.isSelectionLocked()) {
            return Result.failure(IllegalStateException("Selection is locked after final submission. Ask your photographer to reopen if needed."))
        }

        val allPhotos = photoDao.observeByEvent(event.id).first()
        val hadAnySelectionBefore = allPhotos.any { it.favorite || it.selectedForAlbum || it.selectedForEditing }

        val updated = when (category) {
            SelectionCategory.FAVORITE -> {
                val next = !photo.favorite
                if (next && event.maxFavorites > 0) {
                    val currentCount = allPhotos.count { it.favorite }
                    if (currentCount >= event.maxFavorites) {
                        return Result.failure(IllegalStateException("Favorite limit reached (${event.maxFavorites} photos max)."))
                    }
                }
                photo.copy(favorite = next)
            }
            SelectionCategory.ALBUM -> {
                val next = !photo.selectedForAlbum
                if (next && event.maxAlbumSelections > 0) {
                    val currentCount = allPhotos.count { it.selectedForAlbum }
                    if (currentCount >= event.maxAlbumSelections) {
                        return Result.failure(IllegalStateException("Album selection limit reached (${event.maxAlbumSelections} photos max)."))
                    }
                }
                photo.copy(selectedForAlbum = next)
            }
            SelectionCategory.EDITING -> {
                val next = !photo.selectedForEditing
                if (next && event.maxEditingSelections > 0) {
                    val currentCount = allPhotos.count { it.selectedForEditing }
                    if (currentCount >= event.maxEditingSelections) {
                        return Result.failure(IllegalStateException("Editing selection limit reached (${event.maxEditingSelections} photos max)."))
                    }
                }
                photo.copy(selectedForEditing = next)
            }
        }

        photoDao.update(updated)

        if (!hadAnySelectionBefore && (updated.favorite || updated.selectedForAlbum || updated.selectedForEditing)) {
            dispatchNotification(
                role = NotificationRole.PHOTOGRAPHER,
                recipientId = event.photographerId,
                eventId = event.id,
                type = NotificationType.CLIENT_SELECTED_PHOTOS,
                title = "${client.name} Started Selecting",
                message = "${client.name} began curating photos in ${event.eventName}."
            )
        }
        return Result.success(updated)
    }

    suspend fun submitFinalSelection(clientId: String, eventId: String): Result<EventEntity> {
        val event = eventDao.getById(eventId)
            ?: return Result.failure(IllegalArgumentException("Gallery not found."))
        val client = clientDao.getById(clientId)
            ?: return Result.failure(IllegalStateException("Client not found."))
        if (event.clientId != clientId || !client.accessEnabled) {
            return Result.failure(IllegalStateException("Unauthorized gallery submission."))
        }
        if (event.isSelectionLocked()) {
            return Result.failure(IllegalStateException("Final selection has already been submitted."))
        }

        val photos = photoDao.observeByEvent(eventId).first()
        val albumCount = photos.count { it.selectedForAlbum }
        val editingCount = photos.count { it.selectedForEditing }
        val favCount = photos.count { it.favorite }
        if (albumCount == 0 && editingCount == 0 && favCount == 0) {
            return Result.failure(IllegalArgumentException("Select at least one photo before submitting."))
        }

        val updated = event.copy(
            status = EventStatus.SELECTION_COMPLETED.name,
            submittedAt = System.currentTimeMillis()
        )
        eventDao.update(updated)

        dispatchNotification(
            role = NotificationRole.PHOTOGRAPHER,
            recipientId = event.photographerId,
            eventId = event.id,
            type = NotificationType.FINAL_SELECTION_SUBMITTED,
            title = "Final Selection Completed",
            message = "${client.name} submitted ${event.eventName}: $albumCount Album, $editingCount Editing, $favCount Favorites."
        )
        dispatchNotification(
            role = NotificationRole.CLIENT,
            recipientId = client.id,
            eventId = event.id,
            type = NotificationType.FINAL_SELECTION_SUBMITTED,
            title = "Selection Submitted & Locked",
            message = "Your final selections for ${event.eventName} have been sent to your photographer."
        )
        return Result.success(updated)
    }

    // -------------------------------------------------------------------------
    // Photographer Final Panel Status Actions & Messaging
    // -------------------------------------------------------------------------

    suspend fun updateEventStatusByPhotographer(
        photographerId: String,
        eventId: String,
        newStatus: EventStatus
    ): Result<EventEntity> {
        val event = eventDao.getById(eventId)
            ?: return Result.failure(IllegalArgumentException("Event not found."))
        if (event.photographerId != photographerId) {
            return Result.failure(IllegalStateException("Unauthorized operation."))
        }
        val updated = event.copy(
            status = newStatus.name,
            submittedAt = if (newStatus == EventStatus.OPEN) null else event.submittedAt
        )
        eventDao.update(updated)

        when (newStatus) {
            EventStatus.OPEN -> dispatchNotification(
                role = NotificationRole.CLIENT,
                recipientId = event.clientId,
                eventId = event.id,
                type = NotificationType.GALLERY_CREATED,
                title = "Selection Reopened",
                message = "Your photographer reopened ${event.eventName}. You can now adjust your selections."
            )
            EventStatus.EDITING_COMPLETED -> dispatchNotification(
                role = NotificationRole.CLIENT,
                recipientId = event.clientId,
                eventId = event.id,
                type = NotificationType.EDITED_PHOTOS_UPLOADED,
                title = "Photo Editing Completed",
                message = "Editing is complete for ${event.eventName}."
            )
            EventStatus.ALBUM_COMPLETED -> dispatchNotification(
                role = NotificationRole.CLIENT,
                recipientId = event.clientId,
                eventId = event.id,
                type = NotificationType.ALBUM_COMPLETED,
                title = "Your Album Is Completed",
                message = "Congratulations! Your final album for ${event.eventName} is marked completed."
            )
            EventStatus.SELECTION_COMPLETED -> Unit
        }
        return Result.success(updated)
    }

    suspend fun sendMessage(
        eventId: String,
        senderRole: NotificationRole,
        senderName: String,
        body: String
    ): Result<Unit> {
        val trimmed = body.trim()
        if (trimmed.isBlank()) return Result.failure(IllegalArgumentException("Enter a message."))
        val event = eventDao.getById(eventId)
            ?: return Result.failure(IllegalArgumentException("Event not found."))
        messageDao.insert(
            MessageEntity(
                eventId = eventId,
                senderRole = senderRole.name,
                senderName = senderName,
                body = trimmed
            )
        )
        val recipientRole = if (senderRole == NotificationRole.PHOTOGRAPHER) {
            NotificationRole.CLIENT
        } else {
            NotificationRole.PHOTOGRAPHER
        }
        val recipientId = if (recipientRole == NotificationRole.CLIENT) event.clientId else event.photographerId
        dispatchNotification(
            role = recipientRole,
            recipientId = recipientId,
            eventId = eventId,
            type = NotificationType.MESSAGE,
            title = "Message from $senderName",
            message = trimmed.take(120)
        )
        return Result.success(Unit)
    }

    suspend fun markNotificationRead(id: String) = notificationDao.markRead(id)

    suspend fun markAllNotificationsRead(role: NotificationRole, recipientId: String) =
        notificationDao.markAllRead(role.name, recipientId)

    fun getShareablePhotoUri(localPath: String): Uri? = mediaStorage.getShareableUri(localPath)

    private suspend fun dispatchNotification(
        role: NotificationRole,
        recipientId: String,
        eventId: String?,
        type: NotificationType,
        title: String,
        message: String
    ) {
        notificationDao.insert(
            NotificationEntity(
                recipientRole = role.name,
                recipientId = recipientId,
                eventId = eventId,
                type = type.name,
                title = title,
                message = message
            )
        )
        val session = sessionStore.sessionFlow.first()
        if (session.deviceNotificationsEnabled) {
            notificationDispatcher.postLocalAlert(title, message)
        }
    }
}

enum class SelectionCategory {
    FAVORITE,
    ALBUM,
    EDITING
}
