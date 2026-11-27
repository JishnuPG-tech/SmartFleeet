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
import androidx.compose.ui.text.style.TextOverflow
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
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            modifier = Modifier.size(20.dp),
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
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(colors.brandLight),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = user.name.firstOrNull()?.uppercase() ?: "U",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.brand,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(1.dp))
                                Text(
                                    text = if (user.role == "driver") {
                                        "${user.vehiclePlate} · Driver"
                                    } else {
                                        "Owner · Kerala Fleet"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                            VahanStatusChip(
                                status = if (user.status == "active") "delivered" else "waiting",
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
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                            Text(
                                user.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.text,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 8.dp))
                        if (user.role == "driver") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    strings.licenseLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                                Text(
                                    user.licenseNumber,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    strings.hubLocationLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    user.hub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                // Preferences Card
                VahanGroupedCard(title = strings.preferencesHeader) {
                    // Language
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            strings.langToggle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.text,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = preferences.language == lang,
                                    onClick = { onLanguageChange(lang) },
                                    label = {
                                        Text(
                                            lang.displayLabel,
                                            style = MaterialTheme.typography.labelSmall,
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
                    }

                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 8.dp))

                    // Theme Appearance
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            strings.appearance,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.text,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                            style = MaterialTheme.typography.labelSmall,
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
                    }

                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 8.dp))

                    // Large Text switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            strings.largeTextToggle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.text,
                            fontWeight = FontWeight.Medium,
                        )
                        Switch(
                            checked = preferences.largeText,
                            onCheckedChange = onLargeTextChange,
                            modifier = Modifier.testTag("settings_large_text_switch"),
                        )
                    }

                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 6.dp))

                    // Offline Cache switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            strings.offlineToggle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.text,
                            fontWeight = FontWeight.Medium,
                        )
                        Switch(
                            checked = preferences.offlineMode,
                            onCheckedChange = onOfflineModeChange,
                            modifier = Modifier.testTag("settings_offline_switch"),
                        )
                    }
                }

                // Backend & Sync Status Card
                VahanGroupedCard(
                    title = strings.backendSyncHeader,
                    trailing = {
                        val (chipStatus, label) = when {
                            preferences.offlineMode -> "waiting" to "Offline"
                            backendMode == SyncBackendMode.NEXTJS_API -> "active" to "API Sync"
                            backendMode == SyncBackendMode.SUPABASE_DIRECT -> "active" to "Supabase"
                            else -> "waiting" to "Local Cache"
                        }
                        VahanStatusChip(status = chipStatus, label = label)
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (preferences.offlineMode) "Offline Cache Active" else "Room DB · Ready",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                        VahanButton(
                            text = if (isSyncing) "Syncing…" else strings.btnSyncNow,
                            style = VahanButtonStyle.SECONDARY,
                            icon = Icons.Filled.Sync,
                            enabled = !isSyncing,
                            onClick = onSyncNow,
                            modifier = Modifier.width(130.dp),
                            tag = "settings_sync_now_button",
                        )
                    }
                }

                // App Version
                VahanGroupedCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            strings.versionLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                        Text(
                            "v2.6.1 Enterprise",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.text,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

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
