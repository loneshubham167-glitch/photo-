package com.example.ui.screens.photographer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.drive.DriveConnectionState
import com.example.data.drive.GoogleDriveManager
import com.example.data.local.ClientEntity
import com.example.data.local.EventEntity
import com.example.data.local.PhotoEntity
import com.example.data.local.PhotoFolderType
import com.example.data.local.PhotoUploadStatus
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CharcoalSurfaceVariant
import com.example.ui.theme.DeepBronzeContainer
import com.example.ui.theme.EditingTeal
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.WarmGoldHighlight
import com.example.ui.theme.WarmSilver
import java.io.File

@Composable
fun UploadPhotosScreen(
    events: List<EventEntity>,
    clients: List<ClientEntity>,
    allPhotos: List<PhotoEntity>,
    driveState: DriveConnectionState,
    preselectedEventId: String?,
    isBusy: Boolean,
    onOpenDriveSettings: () -> Unit,
    onCreateClientFirst: () -> Unit,
    onPickPhotos: (eventId: String, uris: List<Uri>, folderType: PhotoFolderType) -> Unit,
    onPauseUpload: (String) -> Unit,
    onResumeOrRetryUpload: (String) -> Unit,
    onSyncAllPending: (List<PhotoEntity>) -> Unit
) {
    val clientById = clients.associateBy { it.id }
    var selectedEventId by remember(events, preselectedEventId) {
        mutableStateOf(preselectedEventId?.takeIf { id -> events.any { it.id == id } } ?: events.firstOrNull()?.id.orEmpty())
    }
    var selectedFolder by remember { mutableStateOf(PhotoFolderType.ORIGINAL) }

    // Zero-permission Android Photo Picker supporting large multi-select batches
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50)
    ) { uris ->
        if (uris.isNotEmpty() && selectedEventId.isNotBlank()) {
            onPickPhotos(selectedEventId, uris, selectedFolder)
        }
    }

    val eventPhotos = remember(allPhotos, selectedEventId) {
        allPhotos.filter { it.eventId == selectedEventId }.sortedByDescending { it.photoNumber }
    }
    val syncedCount = eventPhotos.count { it.parsedUploadStatus() == PhotoUploadStatus.UPLOADED }
    val pendingDriveCount = eventPhotos.count {
        val st = it.parsedUploadStatus()
        st != PhotoUploadStatus.UPLOADED
    }
    val overallProgress = if (eventPhotos.isEmpty()) 0f else {
        eventPhotos.map { it.uploadProgress }.average().toFloat().coerceIn(0f, 1f)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Upload Studio Photos", style = MaterialTheme.typography.headlineMedium, color = IvoryWhite)
                    Text(
                        "Resumable Google Drive batch uploads & local thumbnails",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSilver
                    )
                }
                IconButton(
                    onClick = onOpenDriveSettings,
                    modifier = Modifier.testTag("upload_open_drive_button")
                ) {
                    Icon(
                        imageVector = if (driveState.isConnected) Icons.Default.CloudDone else Icons.Default.CloudOff,
                        contentDescription = "Google Drive Status",
                        tint = if (driveState.isConnected) StatusSuccess else ChampagneGold
                    )
                }
            }
        }

        if (events.isEmpty()) {
            item {
                StudioEmptyState(
                    title = "Create a Client Gallery First",
                    subtitle = "Add a client and event before importing or uploading photoshoot images.",
                    actionLabel = "Add New Client",
                    onAction = onCreateClientFirst
                )
            }
        } else {
            item {
                StudioCard(highlightGold = true) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("TARGET EVENT GALLERY", style = MaterialTheme.typography.labelSmall, color = ChampagneGold, letterSpacing = 1.4.sp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            events.forEach { ev ->
                                val cName = clientById[ev.clientId]?.name ?: "Client"
                                FilterChip(
                                    selected = selectedEventId == ev.id,
                                    onClick = { selectedEventId = ev.id },
                                    label = { Text("${ev.eventName} ($cName)") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DeepBronzeContainer,
                                        selectedLabelColor = WarmGoldHighlight
                                    )
                                )
                            }
                        }

                        Text("DESTINATION DRIVE FOLDER", style = MaterialTheme.typography.labelSmall, color = ChampagneGold, letterSpacing = 1.4.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PhotoFolderType.entries.forEach { folder ->
                                FilterChip(
                                    selected = selectedFolder == folder,
                                    onClick = { selectedFolder = folder },
                                    label = { Text(folder.driveFolderName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DeepBronzeContainer,
                                        selectedLabelColor = WarmGoldHighlight
                                    )
                                )
                            }
                        }

                        GoldPrimaryButton(
                            text = if (isBusy) "Importing Batch..." else "Select Photos from Device",
                            icon = Icons.Default.AddPhotoAlternate,
                            enabled = !isBusy && selectedEventId.isNotBlank(),
                            testTag = "pick_photos_batch_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )

                        if (eventPhotos.isNotEmpty()) {
                            HorizontalDivider(color = HairlineBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${eventPhotos.size} photos • $syncedCount Drive-synced",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WarmSilver
                                )
                                Text(
                                    text = "${(overallProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { overallProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = ChampagneGold,
                                trackColor = CharcoalSurfaceVariant
                            )
                            if (pendingDriveCount > 0) {
                                OutlinedButton(
                                    onClick = {
                                        if (driveState.isConnected) onSyncAllPending(eventPhotos)
                                        else onOpenDriveSettings()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sync_all_drive_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, GoldHairline)
                                ) {
                                    Icon(Icons.Default.CloudUpload, null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (driveState.isConnected) {
                                            "Upload / Resume $pendingDriveCount Photo(s) to Drive"
                                        } else {
                                            "Connect Google Drive to Sync $pendingDriveCount Photo(s)"
                                        },
                                        color = WarmGoldHighlight
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (eventPhotos.isNotEmpty()) {
                item {
                    Text(
                        "UPLOAD QUEUE & THUMBNAILS",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold,
                        letterSpacing = 1.4.sp
                    )
                }
                items(eventPhotos, key = { it.id }) { photo ->
                    UploadQueueItemCard(
                        photo = photo,
                        driveConnected = driveState.isConnected,
                        onPause = { onPauseUpload(photo.id) },
                        onResumeOrRetry = { onResumeOrRetryUpload(photo.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun UploadQueueItemCard(
    photo: PhotoEntity,
    driveConnected: Boolean,
    onPause: () -> Unit,
    onResumeOrRetry: () -> Unit
) {
    val status = photo.parsedUploadStatus()
    val statusColor = when (status) {
        PhotoUploadStatus.UPLOADED -> StatusSuccess
        PhotoUploadStatus.UPLOADING -> ChampagneGold
        PhotoUploadStatus.PAUSED -> StatusWarning
        PhotoUploadStatus.FAILED -> StatusError
        PhotoUploadStatus.LOCAL_ONLY -> EditingTeal
        PhotoUploadStatus.QUEUED -> WarmSilver
    }

    StudioCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = File(photo.thumbnailPath),
                contentDescription = photo.fileName,
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CharcoalSurfaceVariant),
                contentScale = ContentScale.Crop
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(photo.formattedNumber(), style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    Text(
                        photo.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        color = IvoryWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    "${photo.parsedFolderType().driveFolderName} • ${status.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor
                )
                if (!photo.uploadError.isNullOrBlank()) {
                    Text(
                        photo.uploadError,
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusError,
                        maxLines = 2
                    )
                }
                if (status == PhotoUploadStatus.UPLOADING || status == PhotoUploadStatus.PAUSED) {
                    LinearProgressIndicator(
                        progress = { photo.uploadProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = statusColor,
                        trackColor = CharcoalSurfaceVariant
                    )
                }
            }
            when (status) {
                PhotoUploadStatus.UPLOADING -> {
                    IconButton(onClick = onPause, modifier = Modifier.testTag("pause_upload_${photo.id}")) {
                        Icon(Icons.Default.Pause, "Pause upload", tint = StatusWarning)
                    }
                }
                PhotoUploadStatus.PAUSED -> {
                    IconButton(onClick = onResumeOrRetry, modifier = Modifier.testTag("resume_upload_${photo.id}")) {
                        Icon(Icons.Default.PlayArrow, "Resume upload", tint = ChampagneGold)
                    }
                }
                PhotoUploadStatus.FAILED -> {
                    IconButton(onClick = onResumeOrRetry, modifier = Modifier.testTag("retry_upload_${photo.id}")) {
                        Icon(Icons.Default.Refresh, "Retry upload", tint = StatusError)
                    }
                }
                PhotoUploadStatus.UPLOADED -> {
                    Icon(Icons.Default.CheckCircle, "Synced", tint = StatusSuccess)
                }
                PhotoUploadStatus.LOCAL_ONLY, PhotoUploadStatus.QUEUED -> {
                    if (driveConnected) {
                        IconButton(onClick = onResumeOrRetry) {
                            Icon(Icons.Default.CloudUpload, "Upload to Drive", tint = ChampagneGold)
                        }
                    } else {
                        Icon(Icons.Default.ErrorOutline, "Local only", tint = EditingTeal, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun GoogleDriveScreen(
    driveState: DriveConnectionState,
    events: List<EventEntity>,
    clients: List<ClientEntity>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onConnectWithToken: (String) -> Unit,
    onConnectViaBackend: (String) -> Unit,
    onDisconnect: () -> Unit,
    onSyncEventFolders: (String) -> Unit
) {
    var oauthAccessToken by remember { mutableStateOf("") }
    var studioBackendToken by remember { mutableStateOf("") }
    val clientById = clients.associateBy { it.id }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("drive_screen_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_navigate_back), tint = IvoryWhite)
                }
                Text("Google Drive Storage", style = MaterialTheme.typography.headlineSmall, color = IvoryWhite)
            }

            // Connection Status Card
            StudioCard(highlightGold = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(
                            imageVector = if (driveState.isConnected) Icons.Default.CloudDone else Icons.Default.Cloud,
                            contentDescription = null,
                            tint = if (driveState.isConnected) StatusSuccess else ChampagneGold,
                            modifier = Modifier.size(30.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (driveState.isConnected) "Connected to Google Drive" else "Google Drive Authorization",
                                style = MaterialTheme.typography.titleLarge,
                                color = IvoryWhite
                            )
                            Text(
                                text = driveState.accountEmail ?: driveState.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (driveState.isConnected) StatusSuccess else WarmSilver
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CharcoalSurfaceVariant,
                        border = BorderStroke(1.dp, GoldHairline.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Lock, null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                            Text(
                                "Zero client secrets in APK. Tokens remain strictly in RAM and Drive files stay 100% private (never shared publicly).",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSilver
                            )
                        }
                    }

                    if (driveState.isConnected) {
                        OutlinedButton(
                            onClick = onDisconnect,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("disconnect_drive_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StatusError)
                        ) {
                            Text("Disconnect Google Drive Session", color = StatusError)
                        }
                    } else {
                        if (driveState.backendConfigured) {
                            OutlinedTextField(
                                value = studioBackendToken,
                                onValueChange = { studioBackendToken = it },
                                label = { Text("Studio Backend Session Token") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            GoldPrimaryButton(
                                text = "Authorize via Secure Studio Backend",
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onConnectViaBackend(studioBackendToken) }
                            )
                            HorizontalDivider(color = HairlineBorder)
                        }

                        Text(
                            "Paste a short-lived Google OAuth 2.0 Drive Access Token (scope: drive.file) issued by your backend or Google OAuth Playground to verify & connect immediately:",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSilver
                        )
                        OutlinedTextField(
                            value = oauthAccessToken,
                            onValueChange = { oauthAccessToken = it },
                            label = { Text("Google OAuth 2.0 Access Token") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drive_access_token_input")
                        )
                        GoldPrimaryButton(
                            text = "Verify & Connect Google Drive",
                            icon = Icons.Default.CloudDone,
                            enabled = !isBusy && oauthAccessToken.isNotBlank(),
                            testTag = "connect_drive_token_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onConnectWithToken(oauthAccessToken) }
                        )
                    }
                }
            }

            // Automatic Drive Folder Hierarchy Preview
            StudioCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "AUTOMATIC DRIVE FOLDER STRUCTURE",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold,
                        letterSpacing = 1.4.sp
                    )
                    DriveFolderNode(depth = 0, name = GoogleDriveManager.ROOT_FOLDER_NAME, highlight = true)
                    DriveFolderNode(depth = 1, name = GoogleDriveManager.CLIENTS_FOLDER_NAME)
                    DriveFolderNode(depth = 2, name = "<Client Name>")
                    DriveFolderNode(depth = 3, name = "<Event Name>")
                    DriveFolderNode(depth = 4, name = GoogleDriveManager.ORIGINAL_PHOTOS_FOLDER, accent = EditingTeal)
                    DriveFolderNode(depth = 4, name = GoogleDriveManager.ALBUM_SELECTED_FOLDER, accent = ChampagneGold)
                    DriveFolderNode(depth = 4, name = GoogleDriveManager.EDITING_SELECTED_FOLDER, accent = EditingTeal)
                    DriveFolderNode(depth = 4, name = GoogleDriveManager.FINAL_EDITED_FOLDER, accent = StatusSuccess)
                }
            }

            // Per-Event Folder Sync Controls
            if (events.isNotEmpty()) {
                Text(
                    "EVENT FOLDER SYNC",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold,
                    letterSpacing = 1.4.sp
                )
                events.forEach { ev ->
                    val clientName = clientById[ev.clientId]?.name ?: "Client"
                    val isSynced = !ev.driveOriginalFolderId.isNullOrBlank()
                    StudioCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ev.eventName} ($clientName)", style = MaterialTheme.typography.titleSmall, color = IvoryWhite)
                                Text(
                                    if (isSynced) "4 Private Subfolders Created in Drive" else "Pending Drive Folder Provisioning",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSynced) StatusSuccess else WarmSilver
                                )
                            }
                            OutlinedButton(
                                onClick = { onSyncEventFolders(ev.id) },
                                enabled = driveState.isConnected && !isBusy,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Sync, null, modifier = Modifier.size(16.dp), tint = ChampagneGold)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isSynced) "Re-Sync" else "Create Folders", color = WarmGoldHighlight)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DriveFolderNode(
    depth: Int,
    name: String,
    highlight: Boolean = false,
    accent: androidx.compose.ui.graphics.Color = WarmSilver
) {
    Row(
        modifier = Modifier.padding(start = (depth * 18).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (highlight) Icons.Default.FolderSpecial else Icons.Default.Folder,
            contentDescription = null,
            tint = if (highlight) ChampagneGold else accent,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = name,
            style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (highlight) WarmGoldHighlight else IvoryWhite
        )
    }
}
