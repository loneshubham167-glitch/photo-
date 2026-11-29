package com.example.ui.screens.client

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ClientEntity
import com.example.data.local.EventEntity
import com.example.data.local.EventStatus
import com.example.data.local.MessageEntity
import com.example.data.local.NotificationRole
import com.example.data.local.PhotoEntity
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.EventMessagesDialog
import com.example.ui.components.EventStatusBadge
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CharcoalSurfaceVariant
import com.example.ui.theme.EditingTeal
import com.example.ui.theme.HeartRose
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.WarmGoldHighlight
import com.example.ui.theme.WarmSilver

@Composable
fun ClientDashboardScreen(
    client: ClientEntity?,
    events: List<EventEntity>,
    allPhotos: List<PhotoEntity>,
    unreadNotifications: Int,
    onOpenGallery: (eventId: String, initialFilter: String) -> Unit,
    onOpenNotifications: () -> Unit,
    onLogout: () -> Unit
) {
    val primaryEvent = events.firstOrNull()
    val favCount = allPhotos.count { it.favorite }
    val albumCount = allPhotos.count { it.selectedForAlbum }
    val editingCount = allPhotos.count { it.selectedForEditing }
    val totalSelected = allPhotos.count { it.favorite || it.selectedForAlbum || it.selectedForEditing }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandLogoMark(sizeDp = 44)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Welcome, ${client?.name ?: "Client"}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = WarmGoldHighlight
                        )
                        Text(
                            text = "Private Client Portal • ${client?.loginId.orEmpty()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSilver
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("client_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifications > 0) {
                                    Badge(containerColor = HeartRose) { Text(unreadNotifications.toString()) }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Notifications, "Notifications", tint = IvoryWhite)
                        }
                    }
                    IconButton(
                        onClick = onLogout,
                        modifier = Modifier.testTag("client_logout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, stringResource(R.string.secure_logout), tint = StatusError)
                    }
                }
            }
        }

        // Client Selection Summary KPIs (My Photos, Selected Photos, Album Selection, Editing Selection)
        item {
            Text(
                "YOUR CURATION SUMMARY",
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneGold,
                letterSpacing = 1.6.sp
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        label = "My Photos",
                        value = allPhotos.size.toString(),
                        icon = Icons.Default.PhotoLibrary,
                        accent = WarmGoldHighlight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("client_kpi_my_photos")
                    )
                    KpiMetricCard(
                        label = "Selected Photos",
                        value = totalSelected.toString(),
                        icon = Icons.Default.Favorite,
                        accent = HeartRose,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("client_kpi_selected_photos")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        label = "Album Selection",
                        value = albumCount.toString(),
                        icon = Icons.Default.PhotoAlbum,
                        accent = ChampagneGold,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("client_kpi_album")
                    )
                    KpiMetricCard(
                        label = "Editing Selection",
                        value = editingCount.toString(),
                        icon = Icons.Default.AutoFixHigh,
                        accent = EditingTeal,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("client_kpi_editing")
                    )
                }
            }
        }

        // Quick Category Shortcuts
        if (primaryEvent != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onOpenGallery(primaryEvent.id, "FAVORITES") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HeartRose.copy(alpha = 0.5f))
                    ) {
                        Text("Favorites ($favCount)", color = HeartRose, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onOpenGallery(primaryEvent.id, "ALBUM") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f))
                    ) {
                        Text("Album ($albumCount)", color = WarmGoldHighlight, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onOpenGallery(primaryEvent.id, "EDITING") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EditingTeal.copy(alpha = 0.5f))
                    ) {
                        Text("Editing ($editingCount)", color = EditingTeal, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // My Events
        item {
            Text(
                "MY PRIVATE EVENTS",
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneGold,
                letterSpacing = 1.6.sp
            )
        }

        if (events.isEmpty()) {
            item {
                StudioEmptyState(
                    title = "No Galleries Assigned Yet",
                    subtitle = "Your photographer has not published an event gallery to your account yet. Please check back shortly."
                )
            }
        } else {
            items(events, key = { it.id }) { ev ->
                val evPhotos = allPhotos.filter { it.eventId == ev.id }
                StudioCard(
                    highlightGold = true,
                    onClick = { onOpenGallery(ev.id, "ALL") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_event_card_${ev.id}")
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
                                Text("${ev.eventType} • ${ev.eventDate}", style = MaterialTheme.typography.bodySmall, color = WarmSilver)
                            }
                            EventStatusBadge(status = ev.parsedStatus())
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${evPhotos.size} Photos Available • Tap to review & select",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmGoldHighlight
                            )
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ClientSelectionStatusScreen(
    events: List<EventEntity>,
    allPhotos: List<PhotoEntity>,
    messagesByEvent: (String) -> List<MessageEntity>,
    onSendMessage: (eventId: String, body: String) -> Unit,
    onOpenGallery: (String) -> Unit
) {
    var messageTargetEvent by remember { mutableStateOf<EventEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Selection & Album Status", style = MaterialTheme.typography.headlineMedium, color = IvoryWhite)
            Text(
                "Track every stage from photo selection to final album delivery",
                style = MaterialTheme.typography.bodySmall,
                color = WarmSilver
            )
        }

        if (events.isEmpty()) {
            item {
                StudioEmptyState(
                    title = "No Active Events",
                    subtitle = "Once your photographer creates a gallery, your album progress timeline will appear here."
                )
            }
        } else {
            items(events, key = { it.id }) { ev ->
                val evPhotos = allPhotos.filter { it.eventId == ev.id }
                val currentStep = when (ev.parsedStatus()) {
                    EventStatus.OPEN -> 0
                    EventStatus.SELECTION_COMPLETED -> 1
                    EventStatus.EDITING_COMPLETED -> 2
                    EventStatus.ALBUM_COMPLETED -> 3
                }
                StudioCard(highlightGold = true) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.eventName, style = MaterialTheme.typography.titleLarge, color = IvoryWhite)
                                Text(
                                    ev.submittedAt?.let { "Submitted ${formatTimestamp(it)}" } ?: "Selection currently open",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSilver
                                )
                            }
                            EventStatusBadge(status = ev.parsedStatus())
                        }

                        // 4-Stage Milestone Timeline
                        val stages = listOf(
                            "Gallery Open for Selection",
                            "Final Selection Submitted & Locked",
                            "Photo Editing Completed",
                            "Album Completed"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            stages.forEachIndexed { index, label ->
                                val reached = index <= currentStep
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(if (reached) StatusSuccess.copy(alpha = 0.2f) else CharcoalSurfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            null,
                                            tint = if (reached) StatusSuccess else WarmSilver.copy(alpha = 0.3f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (reached) IvoryWhite else WarmSilver
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenGallery(ev.id) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Open Gallery (${evPhotos.size})", color = WarmGoldHighlight)
                            }
                            OutlinedButton(
                                onClick = { messageTargetEvent = ev },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("client_status_message_${ev.id}"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, null, tint = EditingTeal, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Message Studio", color = EditingTeal)
                            }
                        }
                    }
                }
            }
        }
    }

    messageTargetEvent?.let { ev ->
        EventMessagesDialog(
            eventName = ev.eventName,
            messages = messagesByEvent(ev.id),
            currentRole = NotificationRole.CLIENT,
            onSend = { text -> onSendMessage(ev.id, text) },
            onDismiss = { messageTargetEvent = null }
        )
    }
}
