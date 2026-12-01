package com.budgetit.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.budgetit.app.BuildConfig
import com.budgetit.app.data.db.ProfileEntity
import com.budgetit.app.data.model.Currencies
import com.budgetit.app.ui.BudgetUiState
import com.budgetit.app.ui.components.BudgetCard
import com.budgetit.app.ui.components.IconRegistry
import com.budgetit.app.ui.components.ProfileAvatarBadge
import com.budgetit.app.ui.theme.BudgetColors

@Composable
fun PreferencesScreen(
    state: BudgetUiState,
    hasUpdateAvailable: Boolean,
    onOpenProfileSwitcher: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenTags: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenGeneralSettings: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenAppLock: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BudgetColors.Background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "hdr") {
            Column {
                Text(
                    text = "Preferences",
                    color = BudgetColors.TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Manage",
                    color = BudgetColors.TextSecondary,
                    fontSize = 14.sp
                )
            }
        }

        // Profile Switcher Card (matches Screenshot_20261201_180839.png)
        item(key = "profile_card") {
            BudgetCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                onClick = onOpenProfileSwitcher
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatarBadge(
                        initial = state.activeProfile.initial,
                        accentColor = Color(state.activeProfile.accentColorHex),
                        size = 46.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.activeProfile.name,
                            color = BudgetColors.TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Tap to switch profile • ${state.activeProfile.currencyCode}",
                            color = BudgetColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Switch profile",
                        tint = BudgetColors.TextSecondary
                    )
                }
            }
        }

        // 2x3 Grid (Accounts, Budgets, Categories, Tags, Templates, Recurring)
        item(key = "manage_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ManageTile(Icons.Rounded.AccountBalance, "Accounts", onOpenAccounts, Modifier.weight(1f))
                    ManageTile(Icons.Rounded.AccountBalanceWallet, "Budgets", onOpenBudgets, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ManageTile(Icons.Rounded.Category, "Categories", onOpenCategories, Modifier.weight(1f))
                    ManageTile(Icons.AutoMirrored.Rounded.Label, "Tags", onOpenTags, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ManageTile(Icons.Rounded.Description, "Templates", onOpenTemplates, Modifier.weight(1f))
                    ManageTile(Icons.Rounded.Repeat, "Recurring", onOpenRecurring, Modifier.weight(1f))
                }
            }
        }

        // Settings Card (ALL UNLOCKED — no paywalls or Ultimate badges!)
        item(key = "settings_list") {
            BudgetCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                Column {
                    SettingsRow(
                        icon = Icons.Rounded.Settings,
                        title = "General Settings",
                        subtitle = "Currency, Backup & Export",
                        onClick = onOpenGeneralSettings
                    )
                    HorizontalDivider(color = BudgetColors.Divider, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsRow(
                        icon = Icons.Rounded.Widgets,
                        title = "Widgets",
                        subtitle = "Home screen summary widget",
                        onClick = onOpenWidgets
                    )
                    HorizontalDivider(color = BudgetColors.Divider, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsRow(
                        icon = Icons.Rounded.Notifications,
                        title = "Reminders",
                        subtitle = if (state.prefs.remindersEnabled) {
                            "Daily at %02d:%02d".format(state.prefs.reminderHour, state.prefs.reminderMinute)
                        } else "Off",
                        onClick = onOpenReminders
                    )
                    HorizontalDivider(color = BudgetColors.Divider, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsRow(
                        icon = Icons.Rounded.Lock,
                        title = "App Lock",
                        subtitle = when {
                            !state.prefs.appLockEnabled -> "Off"
                            state.prefs.biometricEnabled && state.prefs.pinHash.isNotBlank() -> "Fingerprint / Face + PIN"
                            state.prefs.biometricEnabled -> "Fingerprint / Face"
                            state.prefs.pinHash.isNotBlank() -> "4-Digit PIN"
                            else -> "Off"
                        },
                        onClick = onOpenAppLock
                    )
                    HorizontalDivider(color = BudgetColors.Divider, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsRow(
                        icon = Icons.Rounded.SystemUpdate,
                        title = "App Updates",
                        subtitle = if (hasUpdateAvailable) "New version available!" else "Version v${BuildConfig.VERSION_NAME}",
                        highlightBadge = if (hasUpdateAvailable) "NEW" else null,
                        onClick = onCheckUpdates
                    )
                }
            }
        }
    }
}

@Composable
private fun ManageTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BudgetCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = BudgetColors.TextSecondary,
                modifier = Modifier.size(21.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                color = BudgetColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    highlightBadge: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = BudgetColors.TextSecondary,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = BudgetColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = if (highlightBadge != null) BudgetColors.AccentYellow else BudgetColors.TextMuted,
                    fontSize = 12.sp
                )
            }
        }
        if (highlightBadge != null) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = BudgetColors.AccentYellow
            ) {
                Text(
                    text = highlightBadge,
                    color = BudgetColors.OnAccentYellow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = BudgetColors.TextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSwitcherSheet(
    profiles: List<ProfileEntity>,
    activeProfileId: Long,
    onSelect: (Long) -> Unit,
    onCreate: (name: String, currencyCode: String, colorHex: Long) -> Unit,
    onDelete: (ProfileEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BudgetColors.SurfaceCard,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Profiles", color = BudgetColors.TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Surface(
                    shape = CircleShape,
                    color = BudgetColors.AccentYellowMuted,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { showCreateDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = BudgetColors.AccentYellow, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Profile", color = BudgetColors.AccentYellow, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            profiles.forEach { profile ->
                val active = profile.id == activeProfileId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onSelect(profile.id)
                            onDismiss()
                        }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatarBadge(
                        initial = profile.initial,
                        accentColor = Color(profile.accentColorHex),
                        size = 42.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.name, color = BudgetColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("${profile.currencyCode} (${profile.currencySymbol})", color = BudgetColors.TextSecondary, fontSize = 12.sp)
                    }
                    if (active) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = BudgetColors.AccentYellow, modifier = Modifier.size(22.dp))
                    } else if (profiles.size > 1) {
                        IconButton(onClick = { onDelete(profile) }) {
                            Icon(Icons.Rounded.Delete, "Delete profile", tint = BudgetColors.TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                HorizontalDivider(color = BudgetColors.Divider)
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var currencyCode by remember { mutableStateOf("TND") }
        var colorHex by remember { mutableLongStateOf(0xFFF4F06BL) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = BudgetColors.SurfaceCard,
            title = { Text("Create Profile", color = BudgetColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Profile name (e.g. Business, Family)") },
                        singleLine = true
                    )
                    Text("Currency", color = BudgetColors.TextSecondary, fontSize = 12.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Currencies.all.take(8).forEach { cur ->
                            FilterChip(
                                selected = currencyCode == cur.code,
                                onClick = { currencyCode = cur.code },
                                label = { Text("${cur.code} ${cur.symbol}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BudgetColors.AccentYellowMuted,
                                    selectedLabelColor = BudgetColors.AccentYellow
                                )
                            )
                        }
                    }
                    Text("Accent Color", color = BudgetColors.TextSecondary, fontSize = 12.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconRegistry.colorPalette.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .then(
                                        if (colorHex == hex) Modifier.border(2.dp, Color.White, CircleShape) else Modifier
                                    )
                                    .clickable { colorHex = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onCreate(name.trim(), currencyCode, colorHex)
                        showCreateDialog = false
                        onDismiss()
                    }
                }) { Text("Create", color = BudgetColors.AccentYellow, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}
