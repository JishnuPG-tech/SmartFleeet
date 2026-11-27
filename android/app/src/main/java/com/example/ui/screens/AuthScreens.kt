package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.UserEntity
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.VahanButton
import com.example.ui.components.VahanButtonStyle
import com.example.ui.components.VahanGroupedCard
import com.example.ui.theme.LocalVahanColors

@Composable
fun OnboardingScreen(
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onGetStarted: () -> Unit,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.brand,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.LocalShipping,
                                    contentDescription = stringResource(R.string.cd_vahan_logo),
                                    tint = colors.onBrand,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.text,
                            )
                            Text(
                                text = strings.brandBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.brand,
                            )
                        }
                    }

                    AssistChip(
                        onClick = onToggleLanguage,
                        modifier = Modifier.testTag("onboarding_language_toggle"),
                        label = { Text(if (language == AppLanguage.EN) "മലയാളം" else "English") },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.Language,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = colors.brand,
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = colors.surfaceElevated,
                            labelColor = colors.text,
                        ),
                    )
                }

                Spacer(Modifier.height(20.dp))

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_vahan_hero_1795781757616),
                        contentDescription = stringResource(R.string.cd_hero_illustration),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Spacer(Modifier.height(24.dp))

                Text(
                    text = strings.onboardingTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.text,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.onboardingSubtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary,
                )

                Spacer(Modifier.height(20.dp))

                VahanGroupedCard {
                    FeatureRow(strings.onboardingFeature1)
                    Spacer(Modifier.height(12.dp))
                    FeatureRow(strings.onboardingFeature2)
                    Spacer(Modifier.height(12.dp))
                    FeatureRow(strings.onboardingFeature3)
                }
            }

            Spacer(Modifier.height(24.dp))

            VahanButton(
                text = strings.btnGetStarted,
                onClick = onGetStarted,
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                tag = "onboarding_get_started_button",
            )
        }
    }
}

@Composable
private fun FeatureRow(text: String) {
    val colors = LocalVahanColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = colors.brand,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.text,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoginScreen(
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onLogin: (phone: String, pin: String, onError: (String) -> Unit) -> Unit,
    onGoToRegister: () -> Unit,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    var phone by remember { mutableStateOf("9847012345") }
    var pin by remember { mutableStateOf("1234") }
    var showPin by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.brand,
                        modifier = Modifier.size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.LocalShipping,
                                contentDescription = stringResource(R.string.cd_vahan_logo),
                                tint = colors.onBrand,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(strings.appName, style = MaterialTheme.typography.titleLarge, color = colors.text)
                        Text(strings.appTagline, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }

                AssistChip(
                    onClick = onToggleLanguage,
                    modifier = Modifier.testTag("login_language_toggle"),
                    label = { Text(if (language == AppLanguage.EN) "മലയാളം" else "EN") },
                    leadingIcon = {
                        Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                )
            }

            Spacer(Modifier.height(24.dp))

            Text(strings.loginTitle, style = MaterialTheme.typography.headlineLarge, color = colors.text)
            Spacer(Modifier.height(6.dp))
            Text(strings.loginSubtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

            Spacer(Modifier.height(20.dp))

            VahanGroupedCard {
                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it.filter(Char::isDigit).take(10)
                        errorMsg = null
                    },
                    label = { Text(strings.phoneLabel) },
                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_phone_input"),
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter(Char::isDigit).take(4)
                        errorMsg = null
                    },
                    label = { Text(strings.pinLabel) },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showPin = !showPin }) {
                            Icon(
                                if (showPin) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle PIN visibility",
                            )
                        }
                    },
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_pin_input"),
                )

                if (errorMsg != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.destructive,
                    )
                }

                Spacer(Modifier.height(18.dp))

                VahanButton(
                    text = strings.btnSignIn,
                    icon = Icons.Filled.Shield,
                    tag = "login_submit_button",
                    onClick = {
                        if (phone.length < 10 || pin.length != 4) {
                            errorMsg = strings.requiredFieldsError
                        } else {
                            onLogin(phone, pin) { err -> errorMsg = err }
                        }
                    },
                )
            }

            Spacer(Modifier.height(16.dp))

            VahanGroupedCard(title = strings.quickDemoLabel) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AssistChip(
                        onClick = {
                            phone = "9847012345"
                            pin = "1234"
                            errorMsg = null
                        },
                        modifier = Modifier.testTag("demo_driver_chip"),
                        label = { Text(strings.demoDriverChip) },
                    )
                    AssistChip(
                        onClick = {
                            phone = "9446000001"
                            pin = "1234"
                            errorMsg = null
                        },
                        modifier = Modifier.testTag("demo_admin_chip"),
                        label = { Text(strings.demoAdminChip) },
                    )
                    AssistChip(
                        onClick = {
                            phone = "9744045678"
                            pin = "1234"
                            errorMsg = null
                        },
                        modifier = Modifier.testTag("demo_pending_chip"),
                        label = { Text(strings.demoPendingChip) },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            VahanButton(
                text = strings.btnNewDriverRegister,
                style = VahanButtonStyle.OUTLINE,
                onClick = onGoToRegister,
                tag = "go_to_register_button",
            )
        }
    }
}

@Composable
fun RegisterDriverScreen(
    onRegister: (name: String, phone: String, plate: String, license: String, pin: String) -> Unit,
    onBackToLogin: () -> Unit,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var plate by remember { mutableStateOf("") }
    var license by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(strings.registerTitle, style = MaterialTheme.typography.headlineLarge, color = colors.text)
            Spacer(Modifier.height(6.dp))
            Text(strings.registerSubtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            Spacer(Modifier.height(18.dp))

            VahanGroupedCard {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text(strings.fullNameLabel) },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("register_name_input"),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter(Char::isDigit).take(10); errorMsg = null },
                    label = { Text(strings.phoneLabel) },
                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("register_phone_input"),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it.uppercase(); errorMsg = null },
                    label = { Text(strings.vehiclePlateLabel) },
                    leadingIcon = { Icon(Icons.Filled.DirectionsBus, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("register_plate_input"),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = license,
                    onValueChange = { license = it.uppercase(); errorMsg = null },
                    label = { Text(strings.licenseLabel) },
                    leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("register_license_input"),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit).take(4); errorMsg = null },
                    label = { Text(strings.pinLabel) },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("register_pin_input"),
                )

                if (errorMsg != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(errorMsg!!, style = MaterialTheme.typography.bodyMedium, color = colors.destructive)
                }

                Spacer(Modifier.height(18.dp))
                VahanButton(
                    text = strings.btnSubmitRegistration,
                    tag = "register_submit_button",
                    onClick = {
                        if (name.isBlank() || phone.length < 10 || plate.isBlank() || pin.length != 4) {
                            errorMsg = strings.requiredFieldsError
                        } else {
                            onRegister(name, phone, plate, license, pin)
                        }
                    },
                )
            }

            Spacer(Modifier.height(12.dp))
            TextButton(
                onClick = onBackToLogin,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("register_back_login_button"),
            ) {
                Text(strings.btnBackToLogin)
            }
        }
    }
}

@Composable
fun WaitingApprovalScreen(
    user: UserEntity,
    onCheckStatus: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(colors.statusWaitingSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.HourglassTop,
                    contentDescription = null,
                    tint = colors.statusWaiting,
                    modifier = Modifier.size(40.dp),
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = strings.waitingTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = colors.text,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = strings.waitingDesc,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            VahanGroupedCard {
                Text(user.name, style = MaterialTheme.typography.titleMedium, color = colors.text)
                Spacer(Modifier.height(4.dp))
                Text("${user.vehiclePlate} • ${user.phone}", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
            Spacer(Modifier.height(20.dp))
            VahanButton(
                text = strings.btnCheckStatus,
                icon = Icons.Filled.Refresh,
                onClick = onCheckStatus,
                tag = "waiting_check_status_button",
            )
            Spacer(Modifier.height(10.dp))
            VahanButton(
                text = strings.btnCallAdmin,
                style = VahanButtonStyle.SECONDARY,
                icon = Icons.Filled.Phone,
                tag = "waiting_call_admin_button",
                onClick = {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:9446000001"))
                    runCatching { context.startActivity(intent) }
                },
            )
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onSignOut, modifier = Modifier.testTag("waiting_sign_out_button")) {
                Text(strings.btnSignOut, color = colors.destructive)
            }
        }
    }
}
