package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.EventStatus
import com.example.data.local.MessageEntity
import com.example.data.local.NotificationRole
import com.example.data.repository.CreatedClientBundle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceVariant
import com.example.ui.theme.DeepBronzeContainer
import com.example.ui.theme.EditingTeal
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.WarmGoldHighlight
import com.example.ui.theme.WarmSilver
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatTimestamp(millis: Long): String {
    val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    return formatter.format(Date(millis))
}

fun formatShortTime(millis: Long): String {
    val formatter = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    return formatter.format(Date(millis))
}

@Composable
fun BrandLogoMark(
    modifier: Modifier = Modifier,
    sizeDp: Int = 44
) {
    Image(
        painter = painterResource(id = R.drawable.ic_photoselect_logo),
        contentDescription = stringResource(R.string.cd_brand_logo),
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .border(1.5.dp, ChampagneGold.copy(alpha = 0.7f), CircleShape),
        contentScale = ContentScale.Crop
    )
}

@Composable
fun GoldPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val baseModifier = if (testTag != null) modifier.testTag(testTag) else modifier
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = baseModifier.heightIn(min = 50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ChampagneGold,
            contentColor = OnGoldDark,
            disabledContainerColor = ChampagneGold.copy(alpha = 0.35f),
            disabledContentColor = OnGoldDark.copy(alpha = 0.6f)
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    highlightGold: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val border = BorderStroke(
        width = 1.dp,
        color = if (highlightGold) GoldHairline else HairlineBorder
    )
    val colors = CardDefaults.cardColors(containerColor = CharcoalSurface)
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(18.dp),
            colors = colors,
            border = border
        ) { content() }
    } else {
        Card(
            modifier = modifier,
            shape = RoundedCornerShape(18.dp),
            colors = colors,
            border = border
        ) { content() }
    }
}

@Composable
fun EventStatusBadge(
    status: EventStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (status) {
        EventStatus.OPEN -> DeepBronzeContainer to WarmGoldHighlight
        EventStatus.SELECTION_COMPLETED -> Color(0xFF1F2B1D) to StatusSuccess
        EventStatus.EDITING_COMPLETED -> Color(0xFF112A27) to EditingTeal
        EventStatus.ALBUM_COMPLETED -> Color(0xFF2E2611) to ChampagneGold
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun KpiMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color = ChampagneGold,
    modifier: Modifier = Modifier
) {
    StudioCard(modifier = modifier, highlightGold = accent == ChampagneGold) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.08f), Color.Transparent)
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryWhite,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = WarmSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StudioEmptyState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    StudioCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_gallery),
                contentDescription = stringResource(R.string.cd_empty_gallery),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = IvoryWhite,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = WarmSilver,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                GoldPrimaryButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

@Composable
fun CredentialsShareDialog(
    bundle: CreatedClientBundle,
    studioName: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val shareText = buildString {
        appendLine("PHOTO SELECT PRO — Private Client Gallery")
        appendLine("Studio: $studioName")
        appendLine("Client: ${bundle.client.name}")
        appendLine("Event: ${bundle.event.eventName} (${bundle.event.eventDate})")
        appendLine("")
        appendLine("Client Login ID: ${bundle.client.loginId}")
        appendLine("Invitation Code: ${bundle.oneTimePassword}")
        appendLine("Mobile Login: ${bundle.client.mobileNumber} (OTP Supported)")
        appendLine("")
        append("Open Photo Select Pro -> Client Gallery to review and select your photos.")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        titleContentColor = IvoryWhite,
        textContentColor = WarmSilver,
        icon = {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = ChampagneGold,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = "Private Gallery Ready",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Share these credentials with ${bundle.client.name}. For security, the password is stored hashed and shown only once.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CharcoalSurfaceVariant,
                    border = BorderStroke(1.dp, GoldHairline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Client Login ID", style = MaterialTheme.typography.labelMedium, color = WarmSilver)
                        Text(
                            bundle.client.loginId,
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmGoldHighlight
                        )
                        HorizontalDivider(color = HairlineBorder)
                        Text("Invitation Password", style = MaterialTheme.typography.labelMedium, color = WarmSilver)
                        Text(
                            bundle.oneTimePassword,
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryWhite
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Client Credentials", shareText))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_credentials_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                    GoldPrimaryButton(
                        text = "Share",
                        icon = Icons.Default.Share,
                        testTag = "share_credentials_button",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Your Private Photo Gallery — $studioName")
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Client Login Details"))
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = ChampagneGold)
            }
        }
    )
}

@Composable
fun EventMessagesDialog(
    eventName: String,
    messages: List<MessageEntity>,
    currentRole: NotificationRole,
    onSend: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Column {
                Text("Studio Messages", style = MaterialTheme.typography.titleLarge, color = IvoryWhite)
                Text(eventName, style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    Text(
                        text = "No messages yet. Start a conversation about photo selections or album edits.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmSilver,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            val isMine = msg.senderRole == currentRole.name
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isMine) DeepBronzeContainer else CharcoalElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isMine) GoldHairline else HairlineBorder
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = msg.senderName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isMine) WarmGoldHighlight else EditingTeal
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = msg.body,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = IvoryWhite
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = formatShortTime(msg.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmSilver,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Write a message...") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("event_message_input"),
                        maxLines = 3
                    )
                    IconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onSend(draft)
                                draft = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ChampagneGold)
                            .testTag("send_message_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message",
                            tint = OnGoldDark
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = ChampagneGold)
            }
        }
    )
}

@Composable
fun LockedSelectionBanner(submittedAt: Long?, status: EventStatus) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = DeepBronzeContainer,
        border = BorderStroke(1.dp, GoldHairline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = StatusWarning
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${status.label} — Selections Locked",
                    style = MaterialTheme.typography.titleSmall,
                    color = WarmGoldHighlight
                )
                val timeStr = submittedAt?.let { "Submitted on ${formatTimestamp(it)}." }
                    ?: "Final selection submitted."
                Text(
                    text = "$timeStr Ask your photographer to reopen if you need changes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSilver
                )
            }
        }
    }
}
