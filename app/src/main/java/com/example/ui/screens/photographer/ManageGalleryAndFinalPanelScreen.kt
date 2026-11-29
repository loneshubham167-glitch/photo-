package com.example.ui.screens.photographer

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ClientEntity
import com.example.data.local.EventEntity
import com.example.data.local.EventStatus
import com.example.data.local.MessageEntity
import com.example.data.local.NotificationRole
import com.example.data.local.PhotoEntity
import com.example.data.local.PhotoFolderType
import com.example.ui.components.EventMessagesDialog
import com.example.ui.components.EventStatusBadge
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceVariant
import com.example.ui.theme.DeepBronzeContainer
import com.example.ui.theme.EditingTeal
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HeartRose
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.WarmGoldHighlight
import com.example.ui.theme.WarmSilver
import java.io.File

@Composable
fun ManageGalleriesScreen(
    events: List<EventEntity>,
    clients: List<ClientEntity>,
    photos: List<PhotoEntity>,
    initialOnlyCompletedSelections: Boolean,
    onCreateEvent: () -> Unit,
    onOpenFinalPanel: (String) -> Unit
) {
    val clientById = clients.associateBy { it.id }
    var statusFilter by remember(initialOnlyCompletedSelections) {
        mutableStateOf<EventStatus?>(if (initialOnlyCompletedSelections) EventStatus.SELECTION_COMPLETED else null)
    }

    val filteredEvents = remember(events, statusFilter) {
        if (statusFilter == null) events else events.filter { it.parsedStatus() == statusFilter }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Client Galleries", style = MaterialTheme.typography.headlineMedium, color = IvoryWhite)
                    Text(
                        "Inspect client selections, export originals & complete albums",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSilver
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("All (${events.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DeepBronzeContainer,
                        selectedLabelColor = WarmGoldHighlight
                    )
                )
                EventStatus.entries.forEach { st ->
                    val count = events.count { it.parsedStatus() == st }
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text("${st.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeepBronzeContainer,
                            selectedLabelColor = WarmGoldHighlight
                        )
                    )
                }
            }
        }

        if (filteredEvents.isEmpty()) {
            item {
                StudioEmptyState(
                    title = "No Galleries Match Filter",
                    subtitle = "Create a new event gallery or clear the status filter to inspect all client sessions.",
                    actionLabel = if (events.isEmpty()) "Create New Event" else "Show All Galleries",
                    onAction = {
                        if (events.isEmpty()) onCreateEvent() else statusFilter = null
                    }
                )
            }
        } else {
            items(filteredEvents, key = { it.id }) { ev ->
                val clientName = clientById[ev.clientId]?.name ?: "Client"
                val evPhotos = photos.filter { it.eventId == ev.id }
                val favCount = evPhotos.count { it.favorite }
                val albumCount = evPhotos.count { it.selectedForAlbum }
                val editCount = evPhotos.count { it.selectedForEditing }
                val finalEditedCount = evPhotos.count { it.parsedFolderType() == PhotoFolderType.FINAL_EDITED }

                StudioCard(
                    highlightGold = ev.parsedStatus() == EventStatus.SELECTION_COMPLETED,
                    onClick = { onOpenFinalPanel(ev.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manage_gallery_card_${ev.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.eventName, style = MaterialTheme.typography.titleLarge, color = IvoryWhite)
                                Text("$clientName • ${ev.eventType} • ${ev.eventDate}", style = MaterialTheme.typography.bodySmall, color = WarmSilver)
                            }
                            EventStatusBadge(status = ev.parsedStatus())
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${evPhotos.size} Total", style = MaterialTheme.typography.labelSmall, color = WarmSilver)
                            Text("♥ $favCount Fav", style = MaterialTheme.typography.labelSmall, color = HeartRose)
                            Text("Album $albumCount", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            Text("Edit $editCount", style = MaterialTheme.typography.labelSmall, color = EditingTeal)
                            Text("Final $finalEditedCount", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                        }
                    }
                }
            }
        }
    }
}

private enum class FinalPanelTab(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    ALBUM("Album"),
    EDITING("Editing"),
    FINAL_EDITED("Final Edited")
}

@Composable
fun PhotographerFinalPanelScreen(
    event: EventEntity?,
    client: ClientEntity?,
    photos: List<PhotoEntity>,
    messages: List<MessageEntity>,
    onBack: () -> Unit,
    onUploadPhotosForEvent: (List<Uri>, PhotoFolderType) -> Unit,
    onUpdateEventStatus: (EventStatus) -> Unit,
    onUpdateLimits: (Int, Int, Int) -> Unit,
    onSendMessage: (String) -> Unit,
    onGetShareUri: (String) -> Uri?
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(FinalPanelTab.ALBUM) }
    var showMessages by remember { mutableStateOf(false) }
    var showLimitsDialog by remember { mutableStateOf(false) }

    val editedPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onUploadPhotosForEvent(uris, PhotoFolderType.FINAL_EDITED)
        }
    }

    val originalPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onUploadPhotosForEvent(uris, PhotoFolderType.ORIGINAL)
        }
    }

    if (event == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack),
            contentAlignment = Alignment.Center
        ) {
            Text("Gallery not found", color = WarmSilver)
        }
        return
    }

    val filteredPhotos = remember(photos, activeTab) {
        when (activeTab) {
            FinalPanelTab.ALL -> photos
            FinalPanelTab.FAVORITES -> photos.filter { it.favorite }
            FinalPanelTab.ALBUM -> photos.filter { it.selectedForAlbum }
            FinalPanelTab.EDITING -> photos.filter { it.selectedForEditing }
            FinalPanelTab.FINAL_EDITED -> photos.filter { it.parsedFolderType() == PhotoFolderType.FINAL_EDITED }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("final_panel_back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_navigate_back), tint = IvoryWhite)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    event.eventName,
                    style = MaterialTheme.typography.titleLarge,
                    color = IvoryWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${client?.name ?: "Client"} • ${event.eventDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSilver
                )
            }
            IconButton(
                onClick = { showLimitsDialog = true },
                modifier = Modifier.testTag("final_panel_limits_button")
            ) {
                Icon(Icons.Default.Tune, "Configure selection limits", tint = ChampagneGold)
            }
            IconButton(
                onClick = { showMessages = true },
                modifier = Modifier.testTag("final_panel_messages_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Chat, "Message client", tint = EditingTeal)
            }
        }

        // Status & Workflow Control Bar
        StudioCard(highlightGold = true) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EventStatusBadge(status = event.parsedStatus())
                    event.submittedAt?.let {
                        Text(
                            "Submitted ${formatTimestamp(it)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSilver
                        )
                    }
                }

                // Photographer Final Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            originalPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("final_panel_upload_originals")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(16.dp), tint = ChampagneGold)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Originals", color = IvoryWhite)
                    }
                    OutlinedButton(
                        onClick = {
                            editedPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("final_panel_upload_edited")
                    ) {
                        Icon(Icons.Default.AutoFixHigh, null, modifier = Modifier.size(16.dp), tint = EditingTeal)
                        Spacer(Modifier.width(6.dp))
                        Text("Upload Edited", color = EditingTeal)
                    }
                    OutlinedButton(
                        onClick = { onUpdateEventStatus(EventStatus.EDITING_COMPLETED) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("final_panel_mark_editing_done")
                    ) {
                        Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(16.dp), tint = EditingTeal)
                        Spacer(Modifier.width(6.dp))
                        Text("Editing Done", color = IvoryWhite)
                    }
                    GoldPrimaryButton(
                        text = "Complete Album",
                        icon = Icons.Default.PhotoAlbum,
                        testTag = "final_panel_mark_album_done",
                        onClick = { onUpdateEventStatus(EventStatus.ALBUM_COMPLETED) }
                    )
                    if (event.isSelectionLocked()) {
                        OutlinedButton(
                            onClick = { onUpdateEventStatus(EventStatus.OPEN) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ChampagneGold),
                            modifier = Modifier.testTag("final_panel_reopen_selection")
                        ) {
                            Icon(Icons.Default.LockOpen, null, modifier = Modifier.size(16.dp), tint = ChampagneGold)
                            Spacer(Modifier.width(6.dp))
                            Text("Reopen Selection", color = WarmGoldHighlight)
                        }
                    }
                }
            }
        }

        // Category Filter Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FinalPanelTab.entries.forEach { tab ->
                val count = when (tab) {
                    FinalPanelTab.ALL -> photos.size
                    FinalPanelTab.FAVORITES -> photos.count { it.favorite }
                    FinalPanelTab.ALBUM -> photos.count { it.selectedForAlbum }
                    FinalPanelTab.EDITING -> photos.count { it.selectedForEditing }
                    FinalPanelTab.FINAL_EDITED -> photos.count { it.parsedFolderType() == PhotoFolderType.FINAL_EDITED }
                }
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text("${tab.label} ($count)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DeepBronzeContainer,
                        selectedLabelColor = WarmGoldHighlight
                    )
                )
            }
        }

        // Photo Selection Grid with Original Export/Download
        if (filteredPhotos.isEmpty()) {
            StudioEmptyState(
                title = "No Photos in ${activeTab.label}",
                subtitle = "Upload original or edited photos, or switch category tabs to review client choices."
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 148.dp),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredPhotos, key = { it.id }) { photo ->
                    StudioCard {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .background(CharcoalSurfaceVariant)
                            ) {
                                AsyncImage(
                                    model = File(photo.thumbnailPath),
                                    contentDescription = photo.fileName,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = ObsidianBlack.copy(alpha = 0.78f)
                                ) {
                                    Text(
                                        photo.formattedNumber(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmGoldHighlight,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                                // Share / Access Original Photo button
                                IconButton(
                                    onClick = {
                                        val shareUri = onGetShareUri(photo.localPath)
                                        if (shareUri != null) {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = photo.mimeType
                                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(shareIntent, "Export Original ${photo.formattedNumber()}")
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ObsidianBlack.copy(alpha = 0.75f))
                                ) {
                                    Icon(
                                        Icons.Default.Download,
                                        contentDescription = "Export original photo",
                                        tint = IvoryWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    photo.fileName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmSilver,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (photo.favorite) {
                                        Icon(Icons.Default.Favorite, null, tint = HeartRose, modifier = Modifier.size(14.dp))
                                    }
                                    if (photo.selectedForAlbum) {
                                        Icon(Icons.Default.PhotoAlbum, null, tint = ChampagneGold, modifier = Modifier.size(14.dp))
                                    }
                                    if (photo.selectedForEditing) {
                                        Icon(Icons.Default.AutoFixHigh, null, tint = EditingTeal, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMessages) {
        EventMessagesDialog(
            eventName = event.eventName,
            messages = messages,
            currentRole = NotificationRole.PHOTOGRAPHER,
            onSend = onSendMessage,
            onDismiss = { showMessages = false }
        )
    }

    if (showLimitsDialog) {
        var maxAlbum by remember { mutableStateOf(event.maxAlbumSelections.toString()) }
        var maxEdit by remember { mutableStateOf(event.maxEditingSelections.toString()) }
        var maxFav by remember { mutableStateOf(event.maxFavorites.toString()) }
        AlertDialog(
            onDismissRequest = { showLimitsDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Selection Limits", color = IvoryWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Set maximum allowed selections per category (0 = unlimited).", style = MaterialTheme.typography.bodySmall, color = WarmSilver)
                    OutlinedTextField(
                        value = maxAlbum,
                        onValueChange = { maxAlbum = it.filter(Char::isDigit).take(4) },
                        label = { Text("Max Album Photos") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = maxEdit,
                        onValueChange = { maxEdit = it.filter(Char::isDigit).take(4) },
                        label = { Text("Max Editing Photos") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = maxFav,
                        onValueChange = { maxFav = it.filter(Char::isDigit).take(4) },
                        label = { Text("Max Favorite Photos") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                GoldPrimaryButton(
                    text = "Save Limits",
                    onClick = {
                        onUpdateLimits(
                            maxFav.toIntOrNull() ?: 0,
                            maxAlbum.toIntOrNull() ?: 0,
                            maxEdit.toIntOrNull() ?: 0
                        )
                        showLimitsDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showLimitsDialog = false }) { Text("Cancel", color = WarmSilver) }
            }
        )
    }
}
