package com.example.ui.screens.photographer

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.NotificationEntity
import com.example.data.local.NotificationType
import com.example.data.local.PhotographerEntity
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.formatShortTime
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepBronzeContainer
import com.example.ui.theme.EditingTeal
import com.example.ui.theme.HeartRose
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.WarmGoldHighlight
import com.example.ui.theme.WarmSilver
import java.io.File

@Composable
fun NotificationsScreen(
    notifications: List<NotificationEntity>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenEvent: (String) -> Unit
) {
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("notifications_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_navigate_back), tint = IvoryWhite)
                    }
                    Text("Notifications", style = MaterialTheme.typography.headlineSmall, color = IvoryWhite)
                }
                if (notifications.any { !it.isRead }) {
                    TextButton(
                        onClick = onMarkAllRead,
                        modifier = Modifier.testTag("mark_all_notifications_read")
                    ) {
                        Icon(Icons.Default.DoneAll, null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Mark all read", color = ChampagneGold)
                    }
                }
            }
        }

        if (notifications.isEmpty()) {
            item {
                StudioEmptyState(
                    title = "No Notifications Yet",
                    subtitle = "Alerts for new galleries, photo uploads, client visits, selections, edited uploads, and completed albums appear here."
                )
            }
        } else {
            items(notifications, key = { it.id }) { notif ->
                val type = notif.parsedType()
                val (icon, tint) = when (type) {
                    NotificationType.GALLERY_CREATED -> Icons.Default.PhotoAlbum to ChampagneGold
                    NotificationType.PHOTOS_UPLOADED -> Icons.Default.CloudUpload to WarmGoldHighlight
                    NotificationType.CLIENT_OPENED_GALLERY -> Icons.Default.Visibility to EditingTeal
                    NotificationType.CLIENT_SELECTED_PHOTOS -> Icons.Default.Favorite to HeartRose
                    NotificationType.FINAL_SELECTION_SUBMITTED -> Icons.Default.CheckCircle to StatusSuccess
                    NotificationType.EDITED_PHOTOS_UPLOADED -> Icons.Default.AutoFixHigh to EditingTeal
                    NotificationType.ALBUM_COMPLETED -> Icons.Default.PhotoAlbum to StatusSuccess
                    NotificationType.MESSAGE -> Icons.Default.MarkEmailRead to ChampagneGold
                }

                StudioCard(
                    highlightGold = !notif.isRead,
                    onClick = {
                        onMarkRead(notif.id)
                        notif.eventId?.let { onOpenEvent(it) }
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tint.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(notif.title, style = MaterialTheme.typography.titleSmall, color = IvoryWhite)
                                if (!notif.isRead) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(ChampagneGold)
                                    )
                                }
                            }
                            Text(notif.message, style = MaterialTheme.typography.bodySmall, color = WarmSilver)
                            Text(
                                "${type.label} • ${formatShortTime(notif.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PhotographerSettingsScreen(
    photographer: PhotographerEntity?,
    deviceAlertsEnabled: Boolean,
    isBusy: Boolean,
    onSaveProfile: (fullName: String, studioName: String, mobile: String, logoUri: Uri?) -> Unit,
    onToggleDeviceAlerts: (Boolean) -> Unit,
    onOpenGoogleDrive: () -> Unit,
    onLogout: () -> Unit
) {
    var fullName by remember(photographer) { mutableStateOf(photographer?.fullName.orEmpty()) }
    var studioName by remember(photographer) { mutableStateOf(photographer?.studioName.orEmpty()) }
    var mobile by remember(photographer) { mutableStateOf(photographer?.mobileNumber.orEmpty()) }
    var pickedLogoUri by remember { mutableStateOf<Uri?>(null) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedLogoUri = uri
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleDeviceAlerts(granted)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 580.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Studio Profile & Settings", style = MaterialTheme.typography.headlineMedium, color = IvoryWhite)

            // Studio Logo & Identity
            StudioCard(highlightGold = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val logoModel: Any? = pickedLogoUri ?: photographer?.logoPath?.let { File(it) }
                    if (logoModel != null) {
                        AsyncImage(
                            model = logoModel,
                            contentDescription = "Studio logo",
                            modifier = Modifier
                                .size(86.dp)
                                .clip(CircleShape)
                                .border(2.dp, ChampagneGold, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        BrandLogoMark(sizeDp = 86)
                    }

                    OutlinedButton(
                        onClick = {
                            logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("change_studio_logo_button")
                    ) {
                        Icon(Icons.Default.CameraAlt, null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Update Studio Logo", color = WarmGoldHighlight)
                    }

                    OutlinedTextField(
                        value = studioName,
                        onValueChange = { studioName = it },
                        label = { Text("Studio Name") },
                        leadingIcon = { Icon(Icons.Default.Storefront, null, tint = ChampagneGold) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_studio_name_input")
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Photographer Name") },
                        leadingIcon = { Icon(Icons.Default.Person, null, tint = ChampagneGold) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_fullname_input")
                    )
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it },
                        label = { Text("Mobile Number") },
                        leadingIcon = { Icon(Icons.Default.Phone, null, tint = ChampagneGold) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_mobile_input")
                    )
                    Text(
                        "Account Email: ${photographer?.email.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSilver,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    GoldPrimaryButton(
                        text = "Save Profile Changes",
                        enabled = !isBusy,
                        testTag = "settings_save_profile_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onSaveProfile(fullName, studioName, mobile, pickedLogoUri) }
                    )
                }
            }

            // Preferences & Integrations
            StudioCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("INTEGRATIONS & ALERTS", style = MaterialTheme.typography.labelSmall, color = ChampagneGold, letterSpacing = 1.4.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.Notifications, null, tint = ChampagneGold)
                            Column {
                                Text("Device Notification Alerts", style = MaterialTheme.typography.titleSmall, color = IvoryWhite)
                                Text("Post status-bar alerts on gallery updates", style = MaterialTheme.typography.bodySmall, color = WarmSilver)
                            }
                        }
                        Switch(
                            checked = deviceAlertsEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onToggleDeviceAlerts(enable)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBlack,
                                checkedTrackColor = ChampagneGold
                            )
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenGoogleDrive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_drive_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Cloud, null, tint = ChampagneGold)
                        Spacer(Modifier.width(8.dp))
                        Text("Configure Google Drive Integration", color = WarmGoldHighlight)
                    }
                }
            }

            // Secure Logout
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("photographer_logout_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, StatusError)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, tint = StatusError)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.secure_logout), color = StatusError)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
