package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.repository.PendingOtpChallenge
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.StudioCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceVariant
import com.example.ui.theme.DeepBronzeContainer
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.WarmGoldHighlight
import com.example.ui.theme.WarmSilver

@Composable
fun RoleSelectionScreen(
    onSelectPhotographer: () -> Unit,
    onSelectClient: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Editorial Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_studio_hero),
                    contentDescription = stringResource(R.string.cd_studio_hero),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianBlack.copy(alpha = 0.45f),
                                    ObsidianBlack.copy(alpha = 0.72f),
                                    ObsidianBlack
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandLogoMark(sizeDp = 54)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.brand_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = WarmGoldHighlight,
                                letterSpacing = 1.6.sp
                            )
                            Text(
                                text = stringResource(R.string.brand_tagline),
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSilver
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "Curate timeless albums with studio precision.",
                        style = MaterialTheme.typography.displaySmall,
                        color = IvoryWhite
                    )
                }
            }

            // Role Cards
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "CHOOSE YOUR PORTAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold,
                    letterSpacing = 2.sp
                )

                RolePortalCard(
                    title = stringResource(R.string.role_photographer_title),
                    subtitle = stringResource(R.string.role_photographer_subtitle),
                    icon = Icons.Default.CameraAlt,
                    highlightGold = true,
                    testTag = "portal_photographer_card",
                    onClick = onSelectPhotographer
                )

                RolePortalCard(
                    title = stringResource(R.string.role_client_title),
                    subtitle = stringResource(R.string.role_client_subtitle),
                    icon = Icons.Default.PhotoLibrary,
                    highlightGold = false,
                    testTag = "portal_client_card",
                    onClick = onSelectClient
                )

                Spacer(Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, GoldHairline.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Role-isolated private galleries, salted password protection, and private Google Drive resumable storage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSilver
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RolePortalCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    highlightGold: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    StudioCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        highlightGold = highlightGold,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (highlightGold) DeepBronzeContainer else CharcoalSurfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = ChampagneGold,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = IvoryWhite
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSilver
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = ChampagneGold
            )
        }
    }
}

@Composable
fun PhotographerAuthScreen(
    hasExistingAccount: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onLogin: (email: String, password: String) -> Unit,
    onRegister: (fullName: String, studioName: String, email: String, mobile: String, password: String) -> Unit,
    onResetPassword: (email: String, mobile: String, newPassword: String, onDone: () -> Unit) -> Unit
) {
    var selectedTab by remember(hasExistingAccount) {
        mutableIntStateOf(if (hasExistingAccount) 0 else 1)
    }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var studioName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 540.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("photographer_auth_back")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_navigate_back),
                        tint = IvoryWhite
                    )
                }
                Spacer(Modifier.width(8.dp))
                BrandLogoMark(sizeDp = 36)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Photographer Studio",
                    style = MaterialTheme.typography.titleLarge,
                    color = WarmGoldHighlight
                )
            }

            Spacer(Modifier.height(16.dp))

            StudioCard(highlightGold = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = CharcoalSurfaceVariant,
                        contentColor = ChampagneGold,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp))
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Sign In") },
                            modifier = Modifier.testTag("tab_photographer_signin")
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("Create Studio") },
                            modifier = Modifier.testTag("tab_photographer_register")
                        )
                    }

                    if (selectedTab == 1) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("Photographer Name") },
                            leadingIcon = { Icon(Icons.Default.Person, null, tint = ChampagneGold) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("photographer_fullname_input")
                        )
                        OutlinedTextField(
                            value = studioName,
                            onValueChange = { studioName = it },
                            label = { Text("Studio Name") },
                            leadingIcon = { Icon(Icons.Default.Storefront, null, tint = ChampagneGold) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("photographer_studio_input")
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
                                .testTag("photographer_mobile_input")
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Studio Email") },
                        leadingIcon = { Icon(Icons.Default.Email, null, tint = ChampagneGold) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("photographer_email_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, null, tint = ChampagneGold) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("photographer_password_input")
                    )

                    if (selectedTab == 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { showForgotDialog = true },
                                modifier = Modifier.testTag("forgot_password_button")
                            ) {
                                Text(stringResource(R.string.forgot_password), color = ChampagneGold)
                            }
                        }
                    }

                    if (isBusy) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = ChampagneGold)
                        }
                    } else {
                        GoldPrimaryButton(
                            text = if (selectedTab == 0) "Sign In to Studio" else "Create Studio Account",
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "photographer_submit_auth_button",
                            onClick = {
                                if (selectedTab == 0) {
                                    onLogin(email, password)
                                } else {
                                    onRegister(fullName, studioName, email, mobile, password)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            onDismiss = { showForgotDialog = false },
            onReset = { resetEmail, resetMobile, newPass ->
                onResetPassword(resetEmail, resetMobile, newPass) {
                    showForgotDialog = false
                }
            }
        )
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
    onReset: (String, String, String) -> Unit
) {
    var email by remember { mutableStateOf(initialEmail) }
    var mobile by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = { Text("Reset Studio Password", color = IvoryWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Verify your registered studio email and mobile number to set a new password.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSilver
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Registered Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it },
                    label = { Text("Registered Mobile Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("New Password (6+ chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            GoldPrimaryButton(
                text = "Update Password",
                onClick = { onReset(email, mobile, newPassword) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = WarmSilver) }
        }
    )
}

@Composable
fun ClientAuthScreen(
    isBusy: Boolean,
    pendingOtp: PendingOtpChallenge?,
    onBack: () -> Unit,
    onLoginWithId: (loginId: String, password: String) -> Unit,
    onRequestOtp: (mobileNumber: String) -> Unit,
    onVerifyOtp: (mobileNumber: String, otp: String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var loginId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    var mobile by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 540.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("client_auth_back")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_navigate_back),
                        tint = IvoryWhite
                    )
                }
                Spacer(Modifier.width(8.dp))
                BrandLogoMark(sizeDp = 36)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.client_login_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = WarmGoldHighlight
                )
            }

            Spacer(Modifier.height(16.dp))

            StudioCard(highlightGold = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Sign in to view your private event gallery and select photos for editing and album printing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmSilver
                    )

                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = CharcoalSurfaceVariant,
                        contentColor = ChampagneGold,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp))
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Client ID") },
                            modifier = Modifier.testTag("tab_client_id_login")
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("Mobile & OTP") },
                            modifier = Modifier.testTag("tab_client_otp_login")
                        )
                    }

                    if (selectedTab == 0) {
                        OutlinedTextField(
                            value = loginId,
                            onValueChange = { loginId = it },
                            label = { Text("Client Login ID (e.g. PSP-ARJU-4821)") },
                            leadingIcon = { Icon(Icons.Default.Person, null, tint = ChampagneGold) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("client_login_id_input")
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password or Invitation Code") },
                            leadingIcon = { Icon(Icons.Default.Key, null, tint = ChampagneGold) },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle password visibility"
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("client_password_input")
                        )
                        if (isBusy) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = ChampagneGold)
                            }
                        } else {
                            GoldPrimaryButton(
                                text = "Open My Private Gallery",
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "client_id_submit_button",
                                onClick = { onLoginWithId(loginId, password) }
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = mobile,
                            onValueChange = { mobile = it },
                            label = { Text("Registered Mobile Number") },
                            leadingIcon = { Icon(Icons.Default.Phone, null, tint = ChampagneGold) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("client_otp_mobile_input")
                        )

                        OutlinedButton(
                            onClick = { onRequestOtp(mobile) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("client_request_otp_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ChampagneGold)
                        ) {
                            Icon(Icons.Default.Sms, null, tint = ChampagneGold)
                            Spacer(Modifier.width(8.dp))
                            Text("Send 6-Digit Verification OTP", color = WarmGoldHighlight)
                        }

                        AnimatedVisibility(visible = pendingOtp != null) {
                            pendingOtp?.let { challenge ->
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = DeepBronzeContainer,
                                        border = BorderStroke(1.dp, GoldHairline)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "Local OTP Dispatch (Device Mode)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = WarmGoldHighlight
                                            )
                                            Text(
                                                text = "Verification code for ${challenge.clientName}: ${challenge.otpCode} (valid 5 min)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = IvoryWhite
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = otpInput,
                                        onValueChange = { otpInput = it.filter { ch -> ch.isDigit() }.take(6) },
                                        label = { Text("Enter 6-Digit OTP") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("client_otp_code_input")
                                    )

                                    GoldPrimaryButton(
                                        text = "Verify OTP & Open Gallery",
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "client_verify_otp_button",
                                        onClick = { onVerifyOtp(mobile, otpInput) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
