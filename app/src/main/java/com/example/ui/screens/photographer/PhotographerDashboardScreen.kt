package com.example.ui.screens.photographer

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
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.drive.DriveConnectionState
import com.example.data.local.ClientEntity
import com.example.data.local.EventEntity
import com.example.data.local.PhotoEntity
import com.example.data.local.PhotographerEntity
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.EventStatusBadge
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CharcoalSurfaceVariant
import com.example.ui.theme.DeepBronzeContainer
import com.example.ui.theme.EditingTeal
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HeartRose
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.WarmGoldHighlight
import com.example.ui.theme.WarmSilver
import com.example.ui.viewmodel.PhotographerStats

@Composable
fun PhotographerDashboardScreen(
    photographer: PhotographerEntity?,
    stats: PhotographerStats,
    events: List<EventEntity>,
    clients: List<ClientEntity>,
    photos: List<PhotoEntity>,
    unreadNotifications: Int,
    driveState: DriveConnectionState,
    onAddClient: () -> Unit,
    onCreateEvent: () -> Unit,
    onUploadPhotos: () -> Unit,
    onGoogleDrive: () -> Unit,
    onManageGalleries: () -> Unit,
    onViewClientSelections: () -> Unit,
    onNotifications: () -> Unit,
    onSettings: () -> Unit,
    onOpenEventDetail: (String) -> Unit
) {
    val clientById = clients.associateBy { it.id }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Studio Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    BrandLogoMark(sizeDp = 46)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = photographer?.studioName ?: "PHOTO SELECT PRO",
                            style = MaterialTheme.typography.headlineSmall,
                            color = WarmGoldHighlight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Studio Console • ${photographer?.fullName ?: "Photographer"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSilver
                        )
                    }
                }
                IconButton(
                    onClick = onNotifications,
                    modifier = Modifier.testTag("dashboard_notifications_icon")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadNotifications > 0) {
                                Badge(containerColor = HeartRose) {
                                    Text(unreadNotifications.coerceAtMost(99).toString())
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = stringResource(R.string.action_notifications),
                            tint = IvoryWhite
                        )
                    }
                }
            }
        }

        // Google Drive Live Status Pill
        item {
            StudioCard(
                highlightGold = driveState.isConnected,
                onClick = onGoogleDrive,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_drive_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (driveState.isConnected) StatusSuccess.copy(alpha = 0.16f)
                                else DeepBronzeContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (driveState.isConnected) Icons.Default.CloudDone else Icons.Default.Cloud,
                            contentDescription = null,
                            tint = if (driveState.isConnected) StatusSuccess else ChampagneGold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (driveState.isConnected) "Google Drive Connected" else "Connect Google Drive Storage",
                            style = MaterialTheme.typography.titleSmall,
                            color = IvoryWhite
                        )
                        Text(
                            text = driveState.accountEmail ?: "Tap to authorize private Drive folder sync",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (driveState.isConnected) "SYNC" else "SETUP",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                }
            }
        }

        // 6 Studio KPI Cards
        item {
            Text(
                text = "STUDIO OVERVIEW",
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneGold,
                letterSpacing = 1.6.sp
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        label = "Total Clients",
                        value = stats.totalClients.toString(),
                        icon = Icons.Default.Groups,
                        accent = ChampagneGold,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Total Events",
                        value = stats.totalEvents.toString(),
                        icon = Icons.Default.Event,
                        accent = EditingTeal,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        label = "Uploaded Photos",
                        value = stats.totalUploadedPhotos.toString(),
                        icon = Icons.Default.PhotoLibrary,
                        accent = WarmGoldHighlight,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Client Selected",
                        value = stats.clientSelectedPhotos.toString(),
                        icon = Icons.Default.Favorite,
                        accent = HeartRose,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        label = "Pending Selections",
                        value = stats.pendingSelections.toString(),
                        icon = Icons.Default.HourglassTop,
                        accent = StatusWarning,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Completed Albums",
                        value = stats.completedAlbums.toString(),
                        icon = Icons.Default.TaskAlt,
                        accent = StatusSuccess,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 8 Requested Quick Action Buttons
        item {
            Text(
                text = "STUDIO ACTIONS",
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneGold,
                letterSpacing = 1.6.sp
            )
            Spacer(Modifier.height(10.dp))
            val actions = listOf(
                QuickActionItem(stringResource(R.string.action_add_client), Icons.Default.PersonAdd, ChampagneGold, "action_add_client", onAddClient),
                QuickActionItem(stringResource(R.string.action_create_event), Icons.Default.EventAvailable, EditingTeal, "action_create_event", onCreateEvent),
                QuickActionItem(stringResource(R.string.action_upload_photos), Icons.Default.CloudUpload, WarmGoldHighlight, "action_upload_photos", onUploadPhotos),
                QuickActionItem(stringResource(R.string.action_google_drive), Icons.Default.Cloud, StatusSuccess, "action_google_drive", onGoogleDrive),
                QuickActionItem(stringResource(R.string.action_manage_gallery), Icons.Default.Collections, ChampagneGold, "action_manage_gallery", onManageGalleries),
                QuickActionItem(stringResource(R.string.action_view_selections), Icons.Default.PhotoAlbum, HeartRose, "action_view_selections", onViewClientSelections),
                QuickActionItem(stringResource(R.string.action_notifications), Icons.Default.Notifications, StatusWarning, "action_notifications", onNotifications),
                QuickActionItem(stringResource(R.string.action_settings), Icons.Default.Settings, WarmSilver, "action_settings", onSettings)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { item ->
                            QuickActionCard(item = item, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Recent Event Galleries
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECENT CLIENT GALLERIES",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold,
                    letterSpacing = 1.6.sp
                )
                Text(
                    text = "${events.size} Total",
                    style = MaterialTheme.typography.labelMedium,
                    color = WarmSilver
                )
            }
        }

        if (events.isEmpty()) {
            item {
                StudioEmptyState(
                    title = "No Client Galleries Yet",
                    subtitle = "Add your first client to automatically create a private event gallery and share login details.",
                    actionLabel = "Add New Client",
                    onAction = onAddClient
                )
            }
        } else {
            items(events.take(5), key = { it.id }) { event ->
                val clientName = clientById[event.clientId]?.name ?: "Client"
                val eventPhotos = photos.filter { it.eventId == event.id }
                val albumCount = eventPhotos.count { it.selectedForAlbum }
                val editCount = eventPhotos.count { it.selectedForEditing }
                StudioCard(
                    onClick = { onOpenEventDetail(event.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_event_card_${event.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = event.eventName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IvoryWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$clientName • ${event.eventType} • ${event.eventDate}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSilver
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            EventStatusBadge(status = event.parsedStatus())
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${eventPhotos.size} Photos",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmSilver
                            )
                            Text(
                                "$albumCount Album",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Text(
                                "$editCount Editing",
                                style = MaterialTheme.typography.labelSmall,
                                color = EditingTeal
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class QuickActionItem(
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
private fun QuickActionCard(
    item: QuickActionItem,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = item.onClick,
        modifier = modifier
            .height(64.dp)
            .testTag(item.testTag),
        shape = RoundedCornerShape(15.dp),
        color = CharcoalSurfaceVariant,
        border = BorderStroke(1.dp, GoldHairline.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(item.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = item.accent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = IvoryWhite,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
