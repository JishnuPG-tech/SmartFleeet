package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.UserEntity
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.VahanButton
import com.example.ui.components.VahanButtonStyle
import com.example.ui.components.VahanGroupedCard
import com.example.ui.theme.LocalVahanColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    LaunchedEffect(Unit) {
        delay(1200L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(20.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.brand,
                modifier = Modifier.size(60.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.LocalShipping,
                        contentDescription = stringResource(R.string.cd_vahan_logo),
                        tint = colors.onBrand,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Vahan",
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = colors.brandLight,
                ) {
                    Text(
                        text = "വാഹൻ",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.brand,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Text(
                text = "Kerala Fleet Dispatch",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                fontWeight = FontWeight.Medium,
            )

            Spacer(Modifier.height(24.dp))

            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = colors.brand,
            )

            Spacer(Modifier.height(28.dp))

            Text(
                text = "v2.6.1 · Ready",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
fun OnboardingScreen(
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onGetStarted: () -> Unit,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current
    var currentStep by remember { mutableIntStateOf(0) }

    val stepTitles = listOf(strings.onboardingTitle1, strings.onboardingTitle2, strings.onboardingTitle3)
    val stepSubs = listOf(strings.onboardingSub1, strings.onboardingSub2, strings.onboardingSub3)
    val stepBullets = listOf(
        listOf(strings.onboardingFeature1, "Instant load assignments for NH-66 corridor"),
        listOf(strings.onboardingFeature2, "Continuous corridor tracking with speed telematics"),
        listOf(strings.onboardingFeature3, "Digital consignee signature & instant settlement"),
    )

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
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                // Top Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.brand,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.LocalShipping,
                                    contentDescription = stringResource(R.string.cd_vahan_logo),
                                    tint = colors.onBrand,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Vahan",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.text,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AssistChip(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("onboarding_language_toggle"),
                            label = { Text(if (language == AppLanguage.EN) "മലയാളം" else "English", style = MaterialTheme.typography.labelSmall) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = colors.surfaceElevated,
                                labelColor = colors.text,
                            ),
                        )
                        if (currentStep < 2) {
                            Spacer(Modifier.width(4.dp))
                            TextButton(onClick = onGetStarted) {
                                Text(
                                    text = strings.btnSkip,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Hero Illustration
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_vahan_hero_1795781757616),
                        contentDescription = stringResource(R.string.cd_hero_illustration),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Step Content
                Text(
                    text = stepTitles[currentStep],
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stepSubs[currentStep],
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )

                Spacer(Modifier.height(12.dp))

                VahanGroupedCard {
                    stepBullets[currentStep].forEachIndexed { idx, bullet ->
                        if (idx > 0) Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = colors.brand,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = bullet,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.text,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(top = 14.dp)) {
                // Step Indicator Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (i in 0..2) {
                        val isActive = i == currentStep
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(5.dp)
                                .width(if (isActive) 18.dp else 6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (isActive) colors.brand else colors.divider),
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (currentStep < 2) {
                    VahanButton(
                        text = strings.btnNext,
                        onClick = { currentStep++ },
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        tag = "onboarding_next_button",
                    )
                } else {
                    VahanButton(
                        text = strings.btnGetStarted,
                        onClick = onGetStarted,
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        tag = "onboarding_get_started_button",
                    )
                }
            }
        }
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

    var selectedRole by remember { mutableStateOf("driver") }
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
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.brand,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.LocalShipping,
                                contentDescription = stringResource(R.string.cd_vahan_logo),
                                tint = colors.onBrand,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Vahan",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.text,
                        fontWeight = FontWeight.Bold,
                    )
                }

                AssistChip(
                    onClick = onToggleLanguage,
                    modifier = Modifier.testTag("login_language_toggle"),
                    label = { Text(if (language == AppLanguage.EN) "മലയാളം" else "English", style = MaterialTheme.typography.labelSmall) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = colors.surfaceElevated,
                        labelColor = colors.text,
                    ),
                )
            }

            Spacer(Modifier.height(14.dp))

            // Role Segmented Tabs (36.dp height)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(2.dp),
                ) {
                    val isDriver = selectedRole == "driver"
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDriver) colors.brand else colors.surfaceElevated)
                            .clickable {
                                selectedRole = "driver"
                                phone = "9847012345"
                                pin = "1234"
                                errorMsg = null
                            }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.roleDriverTab,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isDriver) colors.onBrand else colors.text,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (!isDriver) colors.brand else colors.surfaceElevated)
                            .clickable {
                                selectedRole = "admin"
                                phone = "9446000001"
                                pin = "1234"
                                errorMsg = null
                            }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.roleAdminTab,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (!isDriver) colors.onBrand else colors.text,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Main Login Card
            VahanGroupedCard {
                Text(
                    text = if (selectedRole == "driver") "Driver Sign In" else "Fleet Admin Sign In",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it.filter(Char::isDigit).take(10)
                        errorMsg = null
                    },
                    label = { Text(strings.phoneLabel, style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_phone_input"),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter(Char::isDigit).take(4)
                        errorMsg = null
                    },
                    label = { Text(strings.pinLabel, style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        IconButton(onClick = { showPin = !showPin }) {
                            Icon(
                                if (showPin) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle PIN",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_pin_input"),
                )

                if (errorMsg != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.destructive,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(Modifier.height(12.dp))

                VahanButton(
                    text = strings.btnSignIn,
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

            Spacer(Modifier.height(10.dp))

            // Inline Demo Chips (Clean, minimal, no huge outer card!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Demo: ",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.width(4.dp))
                if (selectedRole == "driver") {
                    AssistChip(
                        onClick = {
                            phone = "9847012345"
                            pin = "1234"
                            errorMsg = null
                        },
                        modifier = Modifier.testTag("demo_driver_chip"),
                        label = { Text(strings.demoDriverChip, style = MaterialTheme.typography.labelSmall) },
                    )
                    Spacer(Modifier.width(6.dp))
                    AssistChip(
                        onClick = {
                            phone = "9744045678"
                            pin = "1234"
                            errorMsg = null
                        },
                        modifier = Modifier.testTag("demo_pending_chip"),
                        label = { Text("Pending", style = MaterialTheme.typography.labelSmall) },
                    )
                } else {
                    AssistChip(
                        onClick = {
                            phone = "9446000001"
                            pin = "1234"
                            errorMsg = null
                        },
                        modifier = Modifier.testTag("demo_admin_chip"),
                        label = { Text(strings.demoAdminChip, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            if (selectedRole == "driver") {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = onGoToRegister,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("go_to_register_button"),
                ) {
                    Text(
                        strings.btnNewDriverRegister,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.brand,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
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
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                strings.registerTitle,
                style = MaterialTheme.typography.titleLarge,
                color = colors.text,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                strings.registerSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(12.dp))

            VahanGroupedCard {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text(strings.fullNameLabel, style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_name_input"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter(Char::isDigit).take(10); errorMsg = null },
                    label = { Text(strings.phoneLabel, style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_phone_input"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it.uppercase(); errorMsg = null },
                    label = { Text(strings.vehiclePlateLabel, style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Filled.DirectionsBus, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_plate_input"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = license,
                    onValueChange = { license = it.uppercase(); errorMsg = null },
                    label = { Text(strings.licenseLabel, style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_license_input"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit).take(4); errorMsg = null },
                    label = { Text(strings.pinLabel, style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_pin_input"),
                )

                if (errorMsg != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.destructive,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(Modifier.height(12.dp))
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

            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = onBackToLogin,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("register_back_login_button"),
            ) {
                Text(
                    strings.btnBackToLogin,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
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
                .widthIn(max = 440.dp)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(colors.statusWaitingSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.HourglassTop,
                    contentDescription = null,
                    tint = colors.statusWaiting,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = strings.waitingTitle,
                style = MaterialTheme.typography.titleLarge,
                color = colors.text,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.waitingDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            VahanGroupedCard {
                Text(
                    user.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${user.vehiclePlate} · ${user.phone}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Spacer(Modifier.height(12.dp))
            VahanButton(
                text = strings.btnCheckStatus,
                icon = Icons.Filled.Refresh,
                onClick = onCheckStatus,
                tag = "waiting_check_status_button",
            )
            Spacer(Modifier.height(8.dp))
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
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onSignOut, modifier = Modifier.testTag("waiting_sign_out_button")) {
                Text(
                    strings.btnSignOut,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.destructive,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
