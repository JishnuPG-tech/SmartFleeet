package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppPreferences
import com.example.data.local.UserEntity
import com.example.data.remote.SyncBackendMode
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.VahanButton
import com.example.ui.components.VahanButtonStyle
import com.example.ui.components.VahanGroupedCard
import com.example.ui.components.VahanStatusChip
import com.example.ui.theme.LocalVahanColors
import com.example.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    user: UserEntity? = null,
    preferences: AppPreferences,
    backendMode: SyncBackendMode,
    isSyncing: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onLargeTextChange: (Boolean) -> Unit,
    onOfflineModeChange: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current
    var showSignOutDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        strings.tabSettings,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    titleContentColor = colors.text,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Profile Avatar Card
                if (user != null) {
                    VahanGroupedCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(colors.brandLight),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = user.name.firstOrNull()?.uppercase() ?: "U",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = colors.brand,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (user.role == "driver") {
                                        "${user.vehiclePlate} • Driver"
                                    } else {
                                        "${user.company ?: "SmartFleet"} • Dispatch Hub"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            VahanStatusChip(
                                status = if (user.status == "active") "completed" else "waiting",
                                label = if (user.role == "admin") "Fleet Admin" else "Active",
                            )
                        }
                    }

                    // Account Details
                    VahanGroupedCard(title = strings.accountHeader) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                strings.phoneLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                user.phone,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.text,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (user.role == "driver") {
                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    strings.licenseLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    user.licenseNumber ?: "KL-07-2021-0089",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        } else {
                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    strings.hubLocationLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    user.hub ?: "Kochi Central Hub",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                // Preferences Card
                VahanGroupedCard(title = strings.preferencesHeader) {
                    // Language selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Language, contentDescription = null, tint = colors.brand, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(strings.langToggle, style = MaterialTheme.typography.titleSmall, color = colors.text, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = preferences.language == lang,
                                onClick = { onLanguageChange(lang) },
                                label = {
                                    Text(
                                        lang.displayLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                },
                                modifier = Modifier.testTag("settings_lang_${lang.code}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.brand,
                                    selectedLabelColor = colors.onBrand,
                                ),
                            )
                        }
                    }

                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 12.dp))

                    // Theme appearance
                    Text(strings.appearance, style = MaterialTheme.typography.titleSmall, color = colors.text, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.LIGHT to strings.themeLight,
                            ThemeMode.DARK to strings.themeDark,
                            ThemeMode.SYSTEM to strings.themeSystem,
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                label = {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                },
                                modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.brand,
                                    selectedLabelColor = colors.onBrand,
                                ),
                            )
                        }
                    }

                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 12.dp))

                    // Large Text toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.FormatSize, contentDescription = null, tint = colors.brand, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(strings.largeTextToggle, style = MaterialTheme.typography.bodyMedium, color = colors.text, fontWeight = FontWeight.Bold)
                        }
                        Switch(
                            checked = preferences.largeText,
                            onCheckedChange = onLargeTextChange,
                            modifier = Modifier.testTag("settings_large_text_switch"),
                        )
                    }

                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                    // Offline toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.WifiOff, contentDescription = null, tint = colors.brand, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(strings.offlineToggle, style = MaterialTheme.typography.bodyMedium, color = colors.text, fontWeight = FontWeight.Bold)
                        }
                        Switch(
                            checked = preferences.offlineMode,
                            onCheckedChange = onOfflineModeChange,
                            modifier = Modifier.testTag("settings_offline_switch"),
                        )
                    }
                }

                // Backend Sync Status Card
                VahanGroupedCard(
                    title = strings.backendSyncHeader,
                    trailing = {
                        val (chipStatus, label) = when {
                            preferences.offlineMode -> "waiting" to "Offline"
                            backendMode == SyncBackendMode.NEXTJS_API -> "active" to "Next.js API"
                            backendMode == SyncBackendMode.SUPABASE_DIRECT -> "active" to "Supabase"
                            else -> "waiting" to "Local Cache"
                        }
                        VahanStatusChip(status = chipStatus, label = label)
                    },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (backendMode == SyncBackendMode.OFFLINE_LOCAL || preferences.offlineMode) {
                                Icons.Filled.CloudOff
                            } else {
                                Icons.Filled.CloudDone
                            },
                            contentDescription = null,
                            tint = colors.brand,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = when (backendMode) {
                                SyncBackendMode.NEXTJS_API -> "Connected to Next.js API & Supabase."
                                SyncBackendMode.SUPABASE_DIRECT -> "Connected directly to Supabase cloud."
                                SyncBackendMode.OFFLINE_LOCAL -> "Room SQLite Cache • Cloud Sync Ready."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    VahanButton(
                        text = if (isSyncing) "Syncing..." else strings.btnSyncNow,
                        style = VahanButtonStyle.SECONDARY,
                        icon = Icons.Filled.Sync,
                        enabled = !isSyncing,
                        onClick = onSyncNow,
                        tag = "settings_sync_now_button",
                    )
                }

                // App Version & Enterprise Info
                VahanGroupedCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = colors.brand, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                strings.versionLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Text(
                            strings.appVersionValue,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.text,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // Sign Out Button
                VahanButton(
                    text = strings.btnSignOut,
                    style = VahanButtonStyle.DESTRUCTIVE,
                    icon = Icons.AutoMirrored.Filled.Logout,
                    tag = "settings_sign_out_button",
                    onClick = { showSignOutDialog = true },
                )
            }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = {
                Text(
                    strings.btnSignOut,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    strings.confirmSignOutDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    modifier = Modifier.testTag("confirm_sign_out_button"),
                ) {
                    Text(
                        strings.btnSignOut,
                        color = colors.destructive,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text(
                        strings.btnCancel,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
        )
    }
}
