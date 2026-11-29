package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.drive.DriveConnectionState
import com.example.data.local.ClientEntity
import com.example.data.local.EventEntity
import com.example.data.local.EventStatus
import com.example.data.local.MessageEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.NotificationRole
import com.example.data.local.PhotoEntity
import com.example.data.local.PhotoFolderType
import com.example.data.local.PhotoUploadStatus
import com.example.data.local.PhotographerEntity
import com.example.data.local.SessionRole
import com.example.data.local.UserSession
import com.example.data.repository.CreatedClientBundle
import com.example.data.repository.PendingOtpChallenge
import com.example.data.repository.PhotoSelectRepository
import com.example.data.repository.SelectionCategory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PhotographerStats(
    val totalClients: Int = 0,
    val totalEvents: Int = 0,
    val totalUploadedPhotos: Int = 0,
    val clientSelectedPhotos: Int = 0,
    val pendingSelections: Int = 0,
    val completedAlbums: Int = 0
)

data class UiFeedback(
    val message: String,
    val isError: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class PhotoSelectViewModel(
    private val repository: PhotoSelectRepository
) : ViewModel() {

    val session: StateFlow<UserSession> = repository.sessionFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UserSession()
    )

    val driveConnectionState: StateFlow<DriveConnectionState> = repository.driveConnectionState

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedback = MutableStateFlow<UiFeedback?>(null)
    val feedback: StateFlow<UiFeedback?> = _feedback.asStateFlow()

    private val _hasPhotographerAccount = MutableStateFlow(false)
    val hasPhotographerAccount: StateFlow<Boolean> = _hasPhotographerAccount.asStateFlow()

    private val _lastCreatedClientBundle = MutableStateFlow<CreatedClientBundle?>(null)
    val lastCreatedClientBundle: StateFlow<CreatedClientBundle?> = _lastCreatedClientBundle.asStateFlow()

    private val _pendingOtpChallenge = MutableStateFlow<PendingOtpChallenge?>(null)
    val pendingOtpChallenge: StateFlow<PendingOtpChallenge?> = _pendingOtpChallenge.asStateFlow()

    private val _regeneratedPasswordBanner = MutableStateFlow<Pair<String, String>?>(null)
    val regeneratedPasswordBanner: StateFlow<Pair<String, String>?> = _regeneratedPasswordBanner.asStateFlow()

    // Active upload coroutines keyed by photoId to support Pause / Resume / Retry
    private val activeUploadJobs = mutableMapOf<String, Job>()

    init {
        refreshPhotographerAccountCheck()
    }

    fun refreshPhotographerAccountCheck() {
        viewModelScope.launch {
            _hasPhotographerAccount.value = repository.hasAnyPhotographerAccount()
        }
    }

    // -------------------------------------------------------------------------
    // Reactive Photographer Streams
    // -------------------------------------------------------------------------

    val currentPhotographer: StateFlow<PhotographerEntity?> = session.flatMapLatest { s ->
        if (s.role == SessionRole.PHOTOGRAPHER && s.userId.isNotBlank()) {
            repository.observePhotographer(s.userId)
        } else {
            flowOf(null)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val photographerClients: StateFlow<List<ClientEntity>> = session.flatMapLatest { s ->
        if (s.role == SessionRole.PHOTOGRAPHER && s.userId.isNotBlank()) {
            repository.observeClients(s.userId)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val photographerEvents: StateFlow<List<EventEntity>> = session.flatMapLatest { s ->
        if (s.role == SessionRole.PHOTOGRAPHER && s.userId.isNotBlank()) {
            repository.observeEventsForPhotographer(s.userId)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val photographerPhotos: StateFlow<List<PhotoEntity>> = session.flatMapLatest { s ->
        if (s.role == SessionRole.PHOTOGRAPHER && s.userId.isNotBlank()) {
            repository.observeAllPhotosForPhotographer(s.userId)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val photographerStats: StateFlow<PhotographerStats> = combine(
        photographerClients,
        photographerEvents,
        photographerPhotos
    ) { clients, events, photos ->
        PhotographerStats(
            totalClients = clients.size,
            totalEvents = events.size,
            totalUploadedPhotos = photos.size,
            clientSelectedPhotos = photos.count { it.favorite || it.selectedForAlbum || it.selectedForEditing },
            pendingSelections = events.count { it.parsedStatus() == EventStatus.OPEN },
            completedAlbums = events.count { it.parsedStatus() == EventStatus.ALBUM_COMPLETED }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PhotographerStats())

    // -------------------------------------------------------------------------
    // Reactive Client Streams (Strict Client-Only Scoping)
    // -------------------------------------------------------------------------

    val currentClient: StateFlow<ClientEntity?> = session.flatMapLatest { s ->
        if (s.role == SessionRole.CLIENT && s.userId.isNotBlank()) {
            repository.observeClient(s.userId)
        } else {
            flowOf(null)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val clientEvents: StateFlow<List<EventEntity>> = session.flatMapLatest { s ->
        if (s.role == SessionRole.CLIENT && s.userId.isNotBlank()) {
            repository.observeEventsForClient(s.userId)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val clientAllPhotos: StateFlow<List<PhotoEntity>> = session.flatMapLatest { s ->
        if (s.role == SessionRole.CLIENT && s.userId.isNotBlank()) {
            repository.observeAllPhotosForClient(s.userId)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // -------------------------------------------------------------------------
    // Notifications (Role-Scoped)
    // -------------------------------------------------------------------------

    val notifications: StateFlow<List<NotificationEntity>> = session.flatMapLatest { s ->
        when (s.role) {
            SessionRole.PHOTOGRAPHER -> if (s.userId.isNotBlank()) {
                repository.observeNotifications(NotificationRole.PHOTOGRAPHER, s.userId)
            } else flowOf(emptyList())
            SessionRole.CLIENT -> if (s.userId.isNotBlank()) {
                repository.observeNotifications(NotificationRole.CLIENT, s.userId)
            } else flowOf(emptyList())
            SessionRole.NONE -> flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun observeEvent(eventId: String): Flow<EventEntity?> = repository.observeEvent(eventId)
    fun observePhotosForEvent(eventId: String): Flow<List<PhotoEntity>> = repository.observePhotosForEvent(eventId)
    fun observeMessages(eventId: String): Flow<List<MessageEntity>> = repository.observeMessages(eventId)

    // -------------------------------------------------------------------------
    // Auth Actions
    // -------------------------------------------------------------------------

    fun clearFeedback() {
        _feedback.value = null
    }

    fun clearCreatedClientBundle() {
        _lastCreatedClientBundle.value = null
    }

    fun clearRegeneratedPassword() {
        _regeneratedPasswordBanner.value = null
    }

    fun registerPhotographer(
        fullName: String,
        studioName: String,
        email: String,
        mobileNumber: String,
        password: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.registerPhotographer(fullName, studioName, email, mobileNumber, password)
                .onSuccess {
                    _hasPhotographerAccount.value = true
                    emitInfo("Welcome to ${it.studioName}!")
                }
                .onFailure { emitError(it.message ?: "Registration failed.") }
            _isBusy.value = false
        }
    }

    fun loginPhotographer(email: String, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.loginPhotographer(email, password)
                .onSuccess { emitInfo("Signed in to ${it.studioName}") }
                .onFailure { emitError(it.message ?: "Sign in failed.") }
            _isBusy.value = false
        }
    }

    fun resetPhotographerPassword(email: String, mobileNumber: String, newPassword: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.resetPhotographerPassword(email, mobileNumber, newPassword)
                .onSuccess {
                    emitInfo("Password updated. You can now sign in.")
                    onSuccess()
                }
                .onFailure { emitError(it.message ?: "Password reset failed.") }
            _isBusy.value = false
        }
    }

    fun loginClientWithCredentials(loginId: String, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.loginClientWithCredentials(loginId, password)
                .onSuccess { emitInfo("Welcome, ${it.name}") }
                .onFailure { emitError(it.message ?: "Client sign in failed.") }
            _isBusy.value = false
        }
    }

    fun requestClientOtp(mobileNumber: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.requestClientOtp(mobileNumber)
                .onSuccess { challenge ->
                    _pendingOtpChallenge.value = challenge
                    emitInfo("Verification code issued for ${challenge.mobileNumber}")
                }
                .onFailure { emitError(it.message ?: "Could not generate OTP.") }
            _isBusy.value = false
        }
    }

    fun verifyClientOtp(mobileNumber: String, otp: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.verifyClientOtp(mobileNumber, otp)
                .onSuccess {
                    _pendingOtpChallenge.value = null
                    emitInfo("Welcome, ${it.name}")
                }
                .onFailure { emitError(it.message ?: "OTP verification failed.") }
            _isBusy.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            activeUploadJobs.values.forEach { it.cancel() }
            activeUploadJobs.clear()
            _pendingOtpChallenge.value = null
            repository.logout()
            emitInfo("Signed out securely.")
        }
    }

    // -------------------------------------------------------------------------
    // Photographer Management Actions
    // -------------------------------------------------------------------------

    fun createClientAndEvent(
        clientName: String,
        mobileNumber: String,
        email: String,
        eventName: String,
        eventDate: String,
        eventType: String,
        customLoginId: String,
        customPassword: String,
        maxFavorites: Int,
        maxAlbum: Int,
        maxEditing: Int,
        onCreated: () -> Unit = {}
    ) {
        val photographerId = session.value.userId
        if (photographerId.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createClientWithInitialEvent(
                photographerId = photographerId,
                clientName = clientName,
                mobileNumber = mobileNumber,
                email = email,
                eventName = eventName,
                eventDate = eventDate,
                eventType = eventType,
                customLoginId = customLoginId,
                customPassword = customPassword,
                maxFavorites = maxFavorites,
                maxAlbumSelections = maxAlbum,
                maxEditingSelections = maxEditing
            ).onSuccess { bundle ->
                _lastCreatedClientBundle.value = bundle
                emitInfo("Private gallery created for ${bundle.client.name}")
                onCreated()
            }.onFailure { emitError(it.message ?: "Failed to create client.") }
            _isBusy.value = false
        }
    }

    fun createEventForClient(
        clientId: String,
        eventName: String,
        eventDate: String,
        eventType: String,
        maxFavorites: Int,
        maxAlbum: Int,
        maxEditing: Int,
        onCreated: () -> Unit
    ) {
        val photographerId = session.value.userId
        if (photographerId.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createEventForExistingClient(
                photographerId = photographerId,
                clientId = clientId,
                eventName = eventName,
                eventDate = eventDate,
                eventType = eventType,
                maxFavorites = maxFavorites,
                maxAlbumSelections = maxAlbum,
                maxEditingSelections = maxEditing
            ).onSuccess {
                emitInfo("Event '${it.eventName}' created.")
                onCreated()
            }.onFailure { emitError(it.message ?: "Failed to create event.") }
            _isBusy.value = false
        }
    }

    fun toggleClientAccess(clientId: String, enabled: Boolean) {
        val photographerId = session.value.userId
        if (photographerId.isBlank()) return
        viewModelScope.launch {
            repository.setClientAccessEnabled(photographerId, clientId, enabled)
                .onSuccess {
                    emitInfo(if (enabled) "Client access enabled." else "Client access disabled.")
                }
                .onFailure { emitError(it.message ?: "Failed to update client access.") }
        }
    }

    fun regenerateClientPassword(client: ClientEntity) {
        val photographerId = session.value.userId
        if (photographerId.isBlank()) return
        viewModelScope.launch {
            repository.regenerateClientInvitationCode(photographerId, client.id)
                .onSuccess { newCode ->
                    _regeneratedPasswordBanner.value = client.loginId to newCode
                    emitInfo("New invitation code generated for ${client.name}")
                }
                .onFailure { emitError(it.message ?: "Could not regenerate password.") }
        }
    }

    fun updateSelectionLimits(eventId: String, maxFav: Int, maxAlbum: Int, maxEdit: Int) {
        val photographerId = session.value.userId
        if (photographerId.isBlank()) return
        viewModelScope.launch {
            repository.updateEventSelectionLimits(photographerId, eventId, maxFav, maxAlbum, maxEdit)
                .onSuccess { emitInfo("Selection limits updated.") }
                .onFailure { emitError(it.message ?: "Failed to update limits.") }
        }
    }

    fun updatePhotographerProfile(fullName: String, studioName: String, mobile: String, logoUri: Uri?) {
        val photographerId = session.value.userId
        if (photographerId.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updatePhotographerProfile(photographerId, fullName, studioName, mobile, logoUri)
                .onSuccess { emitInfo("Studio profile saved.") }
                .onFailure { emitError(it.message ?: "Could not save profile.") }
            _isBusy.value = false
        }
    }

    fun setDeviceAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDeviceAlertsEnabled(enabled)
            emitInfo(if (enabled) "Device notification alerts enabled." else "Device alerts muted.")
        }
    }

    // -------------------------------------------------------------------------
    // Google Drive & Resumable Batch Upload Queue
    // -------------------------------------------------------------------------

    fun connectDriveWithToken(token: String) {
        val photographerId = session.value.userId
        if (photographerId.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.connectGoogleDriveWithToken(photographerId, token)
                .onSuccess { emitInfo("Google Drive connected securely.") }
                .onFailure { emitError(it.message ?: "Drive connection failed.") }
            _isBusy.value = false
        }
    }

    fun connectDriveViaBackend(studioAuthToken: String) {
        val photographerId = session.value.userId
        if (photographerId.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.connectGoogleDriveViaBackend(photographerId, studioAuthToken)
                .onSuccess { emitInfo("Google Drive authorized via backend.") }
                .onFailure { emitError(it.message ?: "Backend authorization failed.") }
            _isBusy.value = false
        }
    }

    fun disconnectDrive() {
        repository.disconnectGoogleDrive()
        emitInfo("Google Drive disconnected.")
    }

    fun syncEventFoldersToDrive(eventId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.syncDriveFoldersForEvent(eventId)
                .onSuccess { emitInfo("Google Drive folder hierarchy synced.") }
                .onFailure { emitError(it.message ?: "Folder sync failed.") }
            _isBusy.value = false
        }
    }

    fun uploadPickedPhotos(eventId: String, uris: List<Uri>, folderType: PhotoFolderType) {
        val photographerId = session.value.userId
        if (photographerId.isBlank() || uris.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.queuePhotosFromPicker(photographerId, eventId, uris, folderType)
                .onSuccess { queued ->
                    if (driveConnectionState.value.isConnected) {
                        emitInfo("Queued ${queued.size} photo(s) for Google Drive resumable upload.")
                        queued.forEach { startDriveUploadJob(it.id) }
                    } else {
                        emitInfo("Imported ${queued.size} photo(s) to private studio gallery. Connect Google Drive anytime to cloud-sync.")
                    }
                }
                .onFailure { emitError(it.message ?: "Photo import failed.") }
            _isBusy.value = false
        }
    }

    fun startDriveUploadJob(photoId: String) {
        if (activeUploadJobs[photoId]?.isActive == true) return
        val job = viewModelScope.launch {
            repository.uploadSinglePhotoToDrive(photoId)
                .onFailure { emitError(it.message ?: "Upload failed for photo.") }
            activeUploadJobs.remove(photoId)
        }
        activeUploadJobs[photoId] = job
    }

    fun pauseUpload(photoId: String) {
        activeUploadJobs.remove(photoId)?.cancel()
        viewModelScope.launch {
            repository.markPhotoPaused(photoId)
        }
    }

    fun retryAllPendingUploads(photos: List<PhotoEntity>) {
        if (!driveConnectionState.value.isConnected) {
            emitError("Connect Google Drive first to cloud-sync photos.")
            return
        }
        val targets = photos.filter {
            val st = it.parsedUploadStatus()
            st == PhotoUploadStatus.FAILED || st == PhotoUploadStatus.PAUSED ||
                st == PhotoUploadStatus.QUEUED || st == PhotoUploadStatus.LOCAL_ONLY
        }
        if (targets.isEmpty()) {
            emitInfo("All photos are already synced to Google Drive.")
            return
        }
        emitInfo("Syncing ${targets.size} photo(s) to Google Drive...")
        targets.forEach { startDriveUploadJob(it.id) }
    }

    // -------------------------------------------------------------------------
    // Client Gallery Actions & Photographer Final Panel
    // -------------------------------------------------------------------------

    fun onClientOpenedEvent(eventId: String) {
        val s = session.value
        if (s.role != SessionRole.CLIENT || s.userId.isBlank()) return
        viewModelScope.launch {
            repository.recordClientOpenedGallery(s.userId, eventId)
        }
    }

    fun toggleClientSelection(photoId: String, category: SelectionCategory) {
        val s = session.value
        if (s.role != SessionRole.CLIENT || s.userId.isBlank()) return
        viewModelScope.launch {
            repository.togglePhotoSelection(s.userId, photoId, category)
                .onFailure { emitError(it.message ?: "Selection could not be updated.") }
        }
    }

    fun submitFinalSelection(eventId: String) {
        val s = session.value
        if (s.role != SessionRole.CLIENT || s.userId.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitFinalSelection(s.userId, eventId)
                .onSuccess { emitInfo("Final selection submitted and locked!") }
                .onFailure { emitError(it.message ?: "Submission failed.") }
            _isBusy.value = false
        }
    }

    fun setEventStatusByPhotographer(eventId: String, status: EventStatus) {
        val photographerId = session.value.userId
        if (photographerId.isBlank()) return
        viewModelScope.launch {
            repository.updateEventStatusByPhotographer(photographerId, eventId, status)
                .onSuccess { emitInfo("Event status updated to ${status.label}.") }
                .onFailure { emitError(it.message ?: "Could not update status.") }
        }
    }

    fun sendEventMessage(eventId: String, text: String) {
        val s = session.value
        val role = when (s.role) {
            SessionRole.PHOTOGRAPHER -> NotificationRole.PHOTOGRAPHER
            SessionRole.CLIENT -> NotificationRole.CLIENT
            SessionRole.NONE -> return
        }
        val senderName = when (s.role) {
            SessionRole.PHOTOGRAPHER -> currentPhotographer.value?.studioName ?: "Photographer"
            SessionRole.CLIENT -> currentClient.value?.name ?: "Client"
            SessionRole.NONE -> "User"
        }
        viewModelScope.launch {
            repository.sendMessage(eventId, role, senderName, text)
                .onFailure { emitError(it.message ?: "Message failed to send.") }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        val s = session.value
        val role = when (s.role) {
            SessionRole.PHOTOGRAPHER -> NotificationRole.PHOTOGRAPHER
            SessionRole.CLIENT -> NotificationRole.CLIENT
            SessionRole.NONE -> return
        }
        if (s.userId.isBlank()) return
        viewModelScope.launch { repository.markAllNotificationsRead(role, s.userId) }
    }

    fun getShareablePhotoUri(localPath: String): Uri? = repository.getShareablePhotoUri(localPath)

    private fun emitInfo(msg: String) {
        _feedback.value = UiFeedback(msg, isError = false)
    }

    private fun emitError(msg: String) {
        _feedback.value = UiFeedback(msg, isError = true)
    }

    class Factory(private val repository: PhotoSelectRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PhotoSelectViewModel(repository) as T
        }
    }
}
