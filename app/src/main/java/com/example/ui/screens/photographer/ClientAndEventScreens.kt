package com.example.ui.screens.photographer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ClientEntity
import com.example.data.local.EventEntity
import com.example.data.repository.CreatedClientBundle
import com.example.security.PasswordHasher
import com.example.ui.components.CredentialsShareDialog
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceVariant
import com.example.ui.theme.DeepBronzeContainer
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.WarmGoldHighlight
import com.example.ui.theme.WarmSilver

private val EVENT_TYPES = listOf(
    "Wedding", "Pre-Wedding", "Engagement", "Portrait", "Maternity", "Birthday", "Corporate", "Editorial"
)

@Composable
fun ClientsScreen(
    clients: List<ClientEntity>,
    events: List<EventEntity>,
    studioName: String,
    createdBundle: CreatedClientBundle?,
    regeneratedPassword: Pair<String, String>?,
    onDismissCreatedBundle: () -> Unit,
    onDismissRegeneratedPassword: () -> Unit,
    onOpenAddClientForm: () -> Unit,
    onToggleClientAccess: (String, Boolean) -> Unit,
    onRegeneratePassword: (ClientEntity) -> Unit,
    onCreateEventForClient: (String) -> Unit
) {
    val context = LocalContext.current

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
                    Text("Client Accounts", style = MaterialTheme.typography.headlineMedium, color = IvoryWhite)
                    Text(
                        "${clients.size} registered client(s) • Access & credential control",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSilver
                    )
                }
                GoldPrimaryButton(
                    text = "New Client",
                    icon = Icons.Default.Add,
                    testTag = "clients_new_client_button",
                    onClick = onOpenAddClientForm
                )
            }
        }

        if (clients.isEmpty()) {
            item {
                StudioEmptyState(
                    title = "No Clients Added",
                    subtitle = "Create a private client account with Login ID and secure invitation code. A private event gallery will be generated automatically.",
                    actionLabel = "Add New Client",
                    onAction = onOpenAddClientForm
                )
            }
        } else {
            items(clients, key = { it.id }) { client ->
                val clientEvents = events.filter { it.clientId == client.id }
                StudioCard(highlightGold = client.accessEnabled) {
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
                                Text(client.name, style = MaterialTheme.typography.titleLarge, color = IvoryWhite)
                                Text(
                                    "ID: ${client.loginId} • ${client.mobileNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold
                                )
                                if (!client.email.isNullOrBlank()) {
                                    Text(client.email, style = MaterialTheme.typography.bodySmall, color = WarmSilver)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Switch(
                                    checked = client.accessEnabled,
                                    onCheckedChange = { onToggleClientAccess(client.id, it) },
                                    modifier = Modifier.testTag("toggle_client_access_${client.id}"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianBlack,
                                        checkedTrackColor = StatusSuccess,
                                        uncheckedTrackColor = StatusError.copy(alpha = 0.4f)
                                    )
                                )
                                Text(
                                    text = if (client.accessEnabled) "Active" else "Disabled",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (client.accessEnabled) StatusSuccess else StatusError
                                )
                            }
                        }

                        HorizontalDivider(color = HairlineBorder)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${clientEvents.size} Event Gallery(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSilver
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onRegeneratePassword(client) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Key, null, modifier = Modifier.size(15.dp), tint = ChampagneGold)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reset Code", style = MaterialTheme.typography.labelMedium, color = WarmGoldHighlight)
                                }
                                OutlinedButton(
                                    onClick = { onCreateEventForClient(client.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Event, null, modifier = Modifier.size(15.dp), tint = IvoryWhite)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add Event", style = MaterialTheme.typography.labelMedium, color = IvoryWhite)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (createdBundle != null) {
        CredentialsShareDialog(
            bundle = createdBundle,
            studioName = studioName,
            onDismiss = onDismissCreatedBundle
        )
    }

    if (regeneratedPassword != null) {
        val (loginId, newCode) = regeneratedPassword
        val shareText = "Photo Select Pro — Updated Client Login\nClient ID: $loginId\nNew Invitation Code: $newCode"
        AlertDialog(
            onDismissRequest = onDismissRegeneratedPassword,
            containerColor = CharcoalSurface,
            title = { Text("New Invitation Code Issued", color = IvoryWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Client ID: $loginId", color = WarmGoldHighlight, style = MaterialTheme.typography.titleMedium)
                    Text("New Code: $newCode", color = IvoryWhite, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Stored securely as a salted hash. Share this code with your client now.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSilver
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Client Code", shareText))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy")
                        }
                        GoldPrimaryButton(
                            text = "Share",
                            icon = Icons.Default.Share,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Updated Code"))
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissRegeneratedPassword) { Text("Done", color = ChampagneGold) }
            }
        )
    }
}

@Composable
fun AddClientScreen(
    isBusy: Boolean,
    onBack: () -> Unit,
    onCreateClient: (
        clientName: String,
        mobile: String,
        email: String,
        eventName: String,
        eventDate: String,
        eventType: String,
        loginId: String,
        password: String,
        maxFav: Int,
        maxAlbum: Int,
        maxEdit: Int
    ) -> Unit
) {
    var clientName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var eventName by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf("") }
    var eventType by remember { mutableStateOf(EVENT_TYPES.first()) }
    var loginId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf(PasswordHasher.generateInvitationCode()) }
    var maxFavorites by remember { mutableStateOf("0") }
    var maxAlbum by remember { mutableStateOf("40") }
    var maxEditing by remember { mutableStateOf("25") }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("add_client_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_navigate_back), tint = IvoryWhite)
                }
                Text("Add New Client & Gallery", style = MaterialTheme.typography.headlineSmall, color = IvoryWhite)
            }

            StudioCard(highlightGold = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("CLIENT DETAILS", style = MaterialTheme.typography.labelSmall, color = ChampagneGold, letterSpacing = 1.4.sp)
                    OutlinedTextField(
                        value = clientName,
                        onValueChange = {
                            clientName = it
                            if (loginId.isBlank() && it.length >= 3) {
                                loginId = PasswordHasher.generateClientLoginId(it)
                            }
                        },
                        label = { Text("Client Name *") },
                        leadingIcon = { Icon(Icons.Default.Person, null, tint = ChampagneGold) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_client_name_input")
                    )
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it },
                        label = { Text("Mobile Number *") },
                        leadingIcon = { Icon(Icons.Default.Phone, null, tint = ChampagneGold) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_client_mobile_input")
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address (Optional)") },
                        leadingIcon = { Icon(Icons.Default.Email, null, tint = ChampagneGold) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_client_email_input")
                    )
                }
            }

            StudioCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("PRIVATE EVENT GALLERY", style = MaterialTheme.typography.labelSmall, color = ChampagneGold, letterSpacing = 1.4.sp)
                    OutlinedTextField(
                        value = eventName,
                        onValueChange = { eventName = it },
                        label = { Text("Event Name * (e.g. Royal Wedding Reception)") },
                        leadingIcon = { Icon(Icons.Default.Event, null, tint = ChampagneGold) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_client_event_name_input")
                    )
                    OutlinedTextField(
                        value = eventDate,
                        onValueChange = { eventDate = it },
                        label = { Text("Event Date (e.g. 14 Dec 2026)") },
                        leadingIcon = { Icon(Icons.Default.CalendarMonth, null, tint = ChampagneGold) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_client_event_date_input")
                    )
                    Text("Event Type", style = MaterialTheme.typography.labelMedium, color = WarmSilver)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EVENT_TYPES.forEach { type ->
                            FilterChip(
                                selected = eventType == type,
                                onClick = { eventType = type },
                                label = { Text(type) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DeepBronzeContainer,
                                    selectedLabelColor = WarmGoldHighlight
                                )
                            )
                        }
                    }

                    Text("Optional Selection Limits (0 = Unlimited)", style = MaterialTheme.typography.labelMedium, color = WarmSilver)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = maxAlbum,
                            onValueChange = { maxAlbum = it.filter(Char::isDigit).take(4) },
                            label = { Text("Album") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxEditing,
                            onValueChange = { maxEditing = it.filter(Char::isDigit).take(4) },
                            label = { Text("Editing") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxFavorites,
                            onValueChange = { maxFavorites = it.filter(Char::isDigit).take(4) },
                            label = { Text("Favorites") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            StudioCard(highlightGold = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("CLIENT ACCESS CREDENTIALS", style = MaterialTheme.typography.labelSmall, color = ChampagneGold, letterSpacing = 1.4.sp)
                    OutlinedTextField(
                        value = loginId,
                        onValueChange = { loginId = it.uppercase() },
                        label = { Text("Client Login ID") },
                        trailingIcon = {
                            IconButton(onClick = { loginId = PasswordHasher.generateClientLoginId(clientName) }) {
                                Icon(Icons.Default.Refresh, "Generate Login ID", tint = ChampagneGold)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_client_login_id_input")
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Temporary Password / Invitation Code") },
                        trailingIcon = {
                            IconButton(onClick = { password = PasswordHasher.generateInvitationCode() }) {
                                Icon(Icons.Default.Refresh, "Generate Invitation Code", tint = ChampagneGold)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_client_password_input")
                    )
                    Text(
                        "Password is salted & hashed with PBKDF2-SHA256 before saving. You will receive a share card immediately after creation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSilver
                    )
                }
            }

            GoldPrimaryButton(
                text = "Create Client & Private Gallery",
                enabled = !isBusy,
                testTag = "submit_add_client_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onCreateClient(
                        clientName,
                        mobile,
                        email,
                        eventName,
                        eventDate,
                        eventType,
                        loginId,
                        password,
                        maxFavorites.toIntOrNull() ?: 0,
                        maxAlbum.toIntOrNull() ?: 40,
                        maxEditing.toIntOrNull() ?: 25
                    )
                }
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun CreateEventScreen(
    clients: List<ClientEntity>,
    preselectedClientId: String?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onAddClientFirst: () -> Unit,
    onCreateEvent: (
        clientId: String,
        eventName: String,
        eventDate: String,
        eventType: String,
        maxFav: Int,
        maxAlbum: Int,
        maxEdit: Int
    ) -> Unit
) {
    var selectedClientId by remember(clients, preselectedClientId) {
        mutableStateOf(preselectedClientId ?: clients.firstOrNull()?.id.orEmpty())
    }
    var eventName by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf("") }
    var eventType by remember { mutableStateOf(EVENT_TYPES.first()) }
    var maxFavorites by remember { mutableStateOf("0") }
    var maxAlbum by remember { mutableStateOf("40") }
    var maxEditing by remember { mutableStateOf("25") }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("create_event_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_navigate_back), tint = IvoryWhite)
                }
                Text("Create New Event", style = MaterialTheme.typography.headlineSmall, color = IvoryWhite)
            }

            if (clients.isEmpty()) {
                StudioEmptyState(
                    title = "Add a Client First",
                    subtitle = "Create a client account before creating additional event galleries.",
                    actionLabel = "Add New Client",
                    onAction = onAddClientFirst
                )
            } else {
                StudioCard(highlightGold = true) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("SELECT CLIENT", style = MaterialTheme.typography.labelSmall, color = ChampagneGold, letterSpacing = 1.4.sp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            clients.forEach { client ->
                                FilterChip(
                                    selected = selectedClientId == client.id,
                                    onClick = { selectedClientId = client.id },
                                    label = { Text("${client.name} (${client.loginId})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DeepBronzeContainer,
                                        selectedLabelColor = WarmGoldHighlight
                                    )
                                )
                            }
                        }

                        OutlinedTextField(
                            value = eventName,
                            onValueChange = { eventName = it },
                            label = { Text("Event Name *") },
                            leadingIcon = { Icon(Icons.Default.Event, null, tint = ChampagneGold) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_event_name_input")
                        )
                        OutlinedTextField(
                            value = eventDate,
                            onValueChange = { eventDate = it },
                            label = { Text("Event Date") },
                            leadingIcon = { Icon(Icons.Default.CalendarMonth, null, tint = ChampagneGold) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_event_date_input")
                        )
                        Text("Event Type", style = MaterialTheme.typography.labelMedium, color = WarmSilver)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EVENT_TYPES.forEach { type ->
                                FilterChip(
                                    selected = eventType == type,
                                    onClick = { eventType = type },
                                    label = { Text(type) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DeepBronzeContainer,
                                        selectedLabelColor = WarmGoldHighlight
                                    )
                                )
                            }
                        }
                        Text("Selection Limits (0 = Unlimited)", style = MaterialTheme.typography.labelMedium, color = WarmSilver)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = maxAlbum,
                                onValueChange = { maxAlbum = it.filter(Char::isDigit).take(4) },
                                label = { Text("Album") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = maxEditing,
                                onValueChange = { maxEditing = it.filter(Char::isDigit).take(4) },
                                label = { Text("Editing") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = maxFavorites,
                                onValueChange = { maxFavorites = it.filter(Char::isDigit).take(4) },
                                label = { Text("Favorites") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        GoldPrimaryButton(
                            text = "Create Private Event Gallery",
                            enabled = !isBusy,
                            testTag = "submit_create_event_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onCreateEvent(
                                    selectedClientId,
                                    eventName,
                                    eventDate,
                                    eventType,
                                    maxFavorites.toIntOrNull() ?: 0,
                                    maxAlbum.toIntOrNull() ?: 40,
                                    maxEditing.toIntOrNull() ?: 25
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
