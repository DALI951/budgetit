package com.budgetit.app.ui.screens

import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.budgetit.app.BuildConfig
import com.budgetit.app.data.model.Currencies
import com.budgetit.app.data.prefs.PreferencesManager
import com.budgetit.app.ui.BudgetUiState
import com.budgetit.app.ui.UpdateUiState
import com.budgetit.app.ui.components.BudgetCard
import com.budgetit.app.ui.theme.BudgetColors
import com.budgetit.app.widget.BudgetWidgetReceiver

// =========================================================================
// GENERAL SETTINGS SCREEN (Currency, Backup/Restore, Exports, Updates)
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneralSettingsScreen(
    state: BudgetUiState,
    updateState: UpdateUiState,
    onBack: () -> Unit,
    onChangeCurrency: (String) -> Unit,
    onSetWeekStartsMonday: (Boolean) -> Unit,
    onSetHideBalances: (Boolean) -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    var showCurrencySheet by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(BudgetColors.Background)) {
        SubScreenTopBar(title = "General Settings", onBack = onBack)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text("Display & Regional", color = BudgetColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                BudgetCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCurrencySheet = true }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Currency", color = BudgetColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                                Text("Applies to active profile (${state.activeProfile.name})", color = BudgetColors.TextMuted, fontSize = 12.sp)
                            }
                            Text(
                                "${state.activeProfile.currencyCode} (${state.activeProfile.currencySymbol})",
                                color = BudgetColors.AccentYellow,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        HorizontalDivider(color = BudgetColors.Divider)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Week Starts on Monday", color = BudgetColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                                Text("Used for calendar grids and weekly reports", color = BudgetColors.TextMuted, fontSize = 12.sp)
                            }
                            Switch(
                                checked = state.prefs.weekStartsMonday,
                                onCheckedChange = onSetWeekStartsMonday,
                                colors = SwitchDefaults.colors(checkedThumbColor = BudgetColors.OnAccentYellow, checkedTrackColor = BudgetColors.AccentYellow)
                            )
                        }
                        HorizontalDivider(color = BudgetColors.Divider)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Hide Balances", color = BudgetColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                                Text("Mask all monetary figures across the app", color = BudgetColors.TextMuted, fontSize = 12.sp)
                            }
                            Switch(
                                checked = state.prefs.hideBalances,
                                onCheckedChange = onSetHideBalances,
                                colors = SwitchDefaults.colors(checkedThumbColor = BudgetColors.OnAccentYellow, checkedTrackColor = BudgetColors.AccentYellow)
                            )
                        }
                    }
                }
            }

            item {
                Text("Backup & Export", color = BudgetColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                BudgetCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        ActionSettingRow(
                            icon = Icons.Rounded.Save,
                            title = "Backup Data (JSON)",
                            subtitle = "Save all profiles, accounts, budgets & transactions locally or to Drive",
                            onClick = onExportJsonBackup
                        )
                        HorizontalDivider(color = BudgetColors.Divider)
                        ActionSettingRow(
                            icon = Icons.Rounded.Restore,
                            title = "Restore Backup (JSON)",
                            subtitle = "Import a previously saved BudgetIt backup file",
                            onClick = onImportJsonBackup
                        )
                        HorizontalDivider(color = BudgetColors.Divider)
                        ActionSettingRow(
                            icon = Icons.Rounded.PictureAsPdf,
                            title = "Export Full PDF Report",
                            subtitle = "Generate a printable PDF report for ${state.activeProfile.name}",
                            onClick = onExportPdf
                        )
                        HorizontalDivider(color = BudgetColors.Divider)
                        ActionSettingRow(
                            icon = Icons.Rounded.TableChart,
                            title = "Export Transactions (CSV)",
                            subtitle = "Spreadsheet-friendly CSV export",
                            onClick = onExportCsv
                        )
                    }
                }
            }

            item {
                Text("App Updates (GitHub Releases)", color = BudgetColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                BudgetCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("BudgetIt v${BuildConfig.VERSION_NAME}", color = BudgetColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text("${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}", color = BudgetColors.TextMuted, fontSize = 12.sp)
                            }
                            if (updateState.checking) {
                                CircularProgressIndicator(color = BudgetColors.AccentYellow, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            } else {
                                Button(
                                    onClick = onCheckUpdates,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BudgetColors.AccentYellow,
                                        contentColor = BudgetColors.OnAccentYellow
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.SystemUpdate, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Check", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        updateState.statusMessage?.let { msg ->
                            Text(msg, color = BudgetColors.AccentYellow, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }

    if (showCurrencySheet) {
        ModalBottomSheet(onDismissRequest = { showCurrencySheet = false }, containerColor = BudgetColors.SurfaceCard) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(420.dp).padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    Text("Select Currency", color = BudgetColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
                }
                items(Currencies.all) { cur ->
                    val selected = cur.code == state.activeProfile.currencyCode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onChangeCurrency(cur.code)
                                showCurrencySheet = false
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(cur.symbol, color = BudgetColors.AccentYellow, fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cur.name, color = BudgetColors.TextPrimary, fontWeight = FontWeight.Medium)
                            Text(cur.code, color = BudgetColors.TextMuted, fontSize = 12.sp)
                        }
                        if (selected) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = BudgetColors.AccentYellow)
                        }
                    }
                    HorizontalDivider(color = BudgetColors.Divider)
                }
            }
        }
    }
}

@Composable
private fun ActionSettingRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = BudgetColors.AccentYellow, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = BudgetColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(subtitle, color = BudgetColors.TextSecondary, fontSize = 12.sp)
        }
    }
}

// =========================================================================
// WIDGETS SCREEN
// =========================================================================
@Composable
fun WidgetsScreen(
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().background(BudgetColors.Background)) {
        SubScreenTopBar(title = "Widgets", onBack = onBack)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            BudgetCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Widgets, null, tint = BudgetColors.AccentYellow)
                        Spacer(Modifier.width(10.dp))
                        Text("Monthly Summary Widget", color = BudgetColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Text(
                        "See this month's income, expenses, and net balance right on your Android home screen and open BudgetIt with one tap.",
                        color = BudgetColors.TextSecondary,
                        fontSize = 13.sp
                    )
                    Button(
                        onClick = {
                            val awm = AppWidgetManager.getInstance(context)
                            val provider = ComponentName(context, BudgetWidgetReceiver::class.java)
                            if (awm.isRequestPinAppWidgetSupported) {
                                awm.requestPinAppWidget(provider, null, null)
                            } else {
                                onMessage("Long-press your home screen → Widgets → BudgetIt Summary")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BudgetColors.AccentYellow,
                            contentColor = BudgetColors.OnAccentYellow
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add Widget to Home Screen", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// =========================================================================
// REMINDERS SCREEN
// =========================================================================
@Composable
fun RemindersScreen(
    state: BudgetUiState,
    onBack: () -> Unit,
    onSaveReminder: (Boolean, Int, Int) -> Unit
) {
    val context = LocalContext.current
    val enabled = state.prefs.remindersEnabled
    val hour = state.prefs.reminderHour
    val minute = state.prefs.reminderMinute

    Column(modifier = Modifier.fillMaxSize().background(BudgetColors.Background)) {
        SubScreenTopBar(title = "Reminders", onBack = onBack)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            BudgetCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Expense Reminder", color = BudgetColors.TextPrimary, fontWeight = FontWeight.Bold)
                            Text("Get a gentle daily nudge to log your transactions", color = BudgetColors.TextSecondary, fontSize = 12.sp)
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = { onSaveReminder(it, hour, minute) },
                            colors = SwitchDefaults.colors(checkedThumbColor = BudgetColors.OnAccentYellow, checkedTrackColor = BudgetColors.AccentYellow)
                        )
                    }
                    HorizontalDivider(color = BudgetColors.Divider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> onSaveReminder(true, h, m) },
                                    hour,
                                    minute,
                                    false
                                ).show()
                            }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Reminder Time", color = BudgetColors.TextPrimary, fontWeight = FontWeight.Medium)
                        Text(
                            "%02d:%02d".format(hour, minute),
                            color = BudgetColors.AccentYellow,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// APP LOCK SETTINGS SCREEN (FINGERPRINT + FACE + 4-DIGIT PIN + AUTO-LOCK)
// =========================================================================
@Composable
fun AppLockSettingsScreen(
    state: BudgetUiState,
    onBack: () -> Unit,
    onVerifyAndEnableBiometric: () -> Unit,
    onDisableBiometric: () -> Unit,
    onSetPin: (String) -> Unit,
    onClearPin: () -> Unit,
    onSetAutoLockDelay: (Int) -> Unit
) {
    val context = LocalContext.current
    var showPinSetup by remember { mutableStateOf(false) }

    val biometricAuthenticators =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
    val bioStatus = remember(context) {
        BiometricManager.from(context).canAuthenticate(biometricAuthenticators)
    }
    val biometricReady = bioStatus == BiometricManager.BIOMETRIC_SUCCESS
    val biometricNeedsEnroll = bioStatus == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED

    val hasPin = state.prefs.pinHash.isNotBlank()
    val hasAnyLock = state.prefs.appLockEnabled && (state.prefs.biometricEnabled || hasPin)

    Column(modifier = Modifier.fillMaxSize().background(BudgetColors.Background)) {
        SubScreenTopBar(title = "App Lock", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Biometric status card
            item {
                BudgetCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (biometricReady) BudgetColors.IncomeGreenBg else BudgetColors.AccentYellowMuted),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                tint = if (biometricReady) BudgetColors.IncomeGreen else BudgetColors.AccentYellow,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    biometricReady -> "Fingerprint & Face Ready"
                                    biometricNeedsEnroll -> "No Biometrics Enrolled"
                                    else -> "Biometrics Unavailable"
                                },
                                color = BudgetColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = when {
                                    biometricReady -> "Your device supports Fingerprint & Face unlock"
                                    biometricNeedsEnroll -> "Enroll a fingerprint or face in Android Settings first"
                                    else -> "Use a 4-digit PIN to lock BudgetIt"
                                },
                                color = BudgetColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        if (biometricNeedsEnroll) {
                            TextButton(onClick = {
                                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                                        putExtra(Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED, biometricAuthenticators)
                                    }
                                } else {
                                    Intent(Settings.ACTION_SECURITY_SETTINGS)
                                }
                                runCatching { context.startActivity(intent) }
                            }) {
                                Text("Setup", color = BudgetColors.AccentYellow, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Fingerprint / Face & PIN toggles
            item {
                BudgetCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Face, null, tint = BudgetColors.AccentYellow, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Fingerprint & Face Lock", color = BudgetColors.TextPrimary, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Unlock BudgetIt with fingerprint or face recognition",
                                        color = BudgetColors.TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = state.prefs.biometricEnabled,
                                enabled = biometricReady || state.prefs.biometricEnabled,
                                onCheckedChange = { enable ->
                                    if (enable) onVerifyAndEnableBiometric() else onDisableBiometric()
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = BudgetColors.OnAccentYellow,
                                    checkedTrackColor = BudgetColors.AccentYellow
                                )
                            )
                        }

                        HorizontalDivider(color = BudgetColors.Divider)

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Lock, null, tint = BudgetColors.TextSecondary, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("4-Digit PIN Lock", color = BudgetColors.TextPrimary, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Use a 4-digit passcode (works as fallback with biometrics)",
                                        color = BudgetColors.TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = hasPin && state.prefs.appLockEnabled,
                                onCheckedChange = { wantPin ->
                                    if (wantPin) showPinSetup = true else onClearPin()
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = BudgetColors.OnAccentYellow,
                                    checkedTrackColor = BudgetColors.AccentYellow
                                )
                            )
                        }

                        if (hasPin) {
                            HorizontalDivider(color = BudgetColors.Divider)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showPinSetup = true }
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Change 4-Digit PIN", color = BudgetColors.TextPrimary, fontWeight = FontWeight.Medium)
                                Text("Update", color = BudgetColors.AccentYellow, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Auto-Lock Delay selector
            if (hasAnyLock) {
                item {
                    BudgetCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Auto-Lock When Leaving App", color = BudgetColors.TextPrimary, fontWeight = FontWeight.Bold)
                            Text("Lock BudgetIt automatically when you switch apps", color = BudgetColors.TextSecondary, fontSize = 12.sp)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    0 to "Immediately",
                                    60 to "After 1 min",
                                    300 to "After 5 min"
                                ).forEach { (sec, label) ->
                                    FilterChip(
                                        selected = state.prefs.autoLockDelaySeconds == sec,
                                        onClick = { onSetAutoLockDelay(sec) },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BudgetColors.AccentYellowMuted,
                                            selectedLabelColor = BudgetColors.AccentYellow
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPinSetup) {
        var entered by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinSetup = false },
            containerColor = BudgetColors.SurfaceCard,
            title = { Text("Set 4-Digit PIN", color = BudgetColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    PinDotsRow(count = entered.length)
                    PinNumericPad(
                        onDigit = { d -> if (entered.length < 4) entered += d },
                        onBackspace = { if (entered.isNotEmpty()) entered = entered.dropLast(1) }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = entered.length == 4,
                    onClick = {
                        onSetPin(entered)
                        showPinSetup = false
                    }
                ) { Text("Save PIN", color = BudgetColors.AccentYellow, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showPinSetup = false }) { Text("Cancel") } }
        )
    }
}

// =========================================================================
// APP LOCK GATE SCREEN (SUPPORTS BIOMETRIC-ONLY OR BIOMETRIC + PIN)
// =========================================================================
@Composable
fun AppLockGateScreen(
    expectedPinHash: String,
    biometricEnabled: Boolean,
    onRequestBiometric: () -> Unit,
    onUnlocked: () -> Unit
) {
    val hasPin = expectedPinHash.isNotBlank()
    var entered by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudgetColors.Background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(BudgetColors.AccentYellowMuted)
                    .clickable(enabled = biometricEnabled) { onRequestBiometric() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (biometricEnabled) Icons.Rounded.Fingerprint else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = BudgetColors.AccentYellow,
                    modifier = Modifier.size(32.dp)
                )
            }
            if (biometricEnabled) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(BudgetColors.AccentYellowMuted)
                        .clickable { onRequestBiometric() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Face,
                        contentDescription = null,
                        tint = BudgetColors.AccentYellow,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("BudgetIt Locked", color = BudgetColors.TextPrimary, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(6.dp))
        Text(
            text = when {
                error -> "Incorrect PIN, try again"
                biometricEnabled && hasPin -> "Use Fingerprint, Face, or your 4-digit PIN"
                biometricEnabled -> "Verify with Fingerprint or Face to unlock"
                else -> "Enter your 4-digit PIN"
            },
            color = if (error) BudgetColors.ExpenseRed else BudgetColors.TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )

        if (hasPin) {
            Spacer(Modifier.height(24.dp))
            PinDotsRow(count = entered.length)
            Spacer(Modifier.height(26.dp))
            PinNumericPad(
                onDigit = { d ->
                    error = false
                    if (entered.length < 4) {
                        entered += d
                        if (entered.length == 4) {
                            if (PreferencesManager.hashPin(entered) == expectedPinHash) {
                                onUnlocked()
                            } else {
                                error = true
                                entered = ""
                            }
                        }
                    }
                },
                onBackspace = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
                leftExtra = if (biometricEnabled) {
                    {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(BudgetColors.AccentYellowMuted)
                                .clickable(onClick = onRequestBiometric),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Fingerprint, "Fingerprint or Face unlock", tint = BudgetColors.AccentYellow, modifier = Modifier.size(30.dp))
                        }
                    }
                } else null
            )
        } else if (biometricEnabled) {
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = onRequestBiometric,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BudgetColors.AccentYellow,
                    contentColor = BudgetColors.OnAccentYellow
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(0.78f).height(54.dp)
            ) {
                Icon(Icons.Rounded.Fingerprint, null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text("Unlock with Fingerprint / Face", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
fun VerifyPinDialog(
    expectedPinHash: String,
    title: String = "Enter 4-Digit PIN",
    onVerified: () -> Unit,
    onDismiss: () -> Unit
) {
    var entered by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BudgetColors.SurfaceCard,
        title = { Text(title, color = BudgetColors.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (error) "Incorrect PIN, try again" else "Verify your PIN to reveal numbers",
                    color = if (error) BudgetColors.ExpenseRed else BudgetColors.TextSecondary,
                    fontSize = 13.sp
                )
                PinDotsRow(count = entered.length)
                PinNumericPad(
                    onDigit = { d ->
                        error = false
                        if (entered.length < 4) {
                            entered += d
                            if (entered.length == 4) {
                                if (PreferencesManager.hashPin(entered) == expectedPinHash) {
                                    onVerified()
                                } else {
                                    error = true
                                    entered = ""
                                }
                            }
                        }
                    },
                    onBackspace = { if (entered.isNotEmpty()) entered = entered.dropLast(1) }
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = BudgetColors.TextSecondary) }
        }
    )
}

@Composable
private fun PinDotsRow(count: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(4) { i ->
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (i < count) BudgetColors.AccentYellow else Color.Transparent)
                    .border(1.5.dp, if (i < count) BudgetColors.AccentYellow else BudgetColors.TextMuted, CircleShape)
            )
        }
    }
}

@Composable
private fun PinNumericPad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    leftExtra: (@Composable () -> Unit)? = null
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { d ->
                    Surface(
                        modifier = Modifier.size(68.dp).clip(CircleShape).clickable { onDigit(d) },
                        shape = CircleShape,
                        color = BudgetColors.SurfaceCard,
                        border = BorderStroke(1.dp, BudgetColors.CardBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(d, color = BudgetColors.TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (leftExtra != null) {
                leftExtra()
            } else {
                Spacer(Modifier.size(68.dp))
            }
            Surface(
                modifier = Modifier.size(68.dp).clip(CircleShape).clickable { onDigit("0") },
                shape = CircleShape,
                color = BudgetColors.SurfaceCard,
                border = BorderStroke(1.dp, BudgetColors.CardBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("0", color = BudgetColors.TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
            }
            Surface(
                modifier = Modifier.size(68.dp).clip(CircleShape).clickable(onClick = onBackspace),
                shape = CircleShape,
                color = BudgetColors.SurfaceCard,
                border = BorderStroke(1.dp, BudgetColors.CardBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.Backspace, "Delete", tint = BudgetColors.TextPrimary)
                }
            }
        }
    }
}

// =========================================================================
// IN-APP UPDATE DIALOG (Auto-Downloaded, Clean New Features, Ready to Install)
// =========================================================================
@Composable
fun UpdateAvailableDialog(
    updateState: UpdateUiState,
    onInstallNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val info = updateState.availableUpdate ?: return
    val isReady = updateState.downloadedApk != null && !updateState.downloading

    AlertDialog(
        onDismissRequest = { if (!updateState.downloading) onDismiss() },
        containerColor = BudgetColors.SurfaceCard,
        icon = {
            Icon(
                imageVector = if (isReady) Icons.Rounded.SystemUpdate else Icons.Rounded.CloudDownload,
                contentDescription = null,
                tint = BudgetColors.AccentYellow,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = if (isReady) "Update Ready (${info.versionTag})" else "Update Available (${info.versionTag})",
                color = BudgetColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "New Features",
                    color = BudgetColors.AccentYellow,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    info.newFeatures.forEach { feature ->
                        Row(verticalAlignment = Alignment.Top) {
                            Text("•  ", color = BudgetColors.AccentYellow, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(feature, color = BudgetColors.TextPrimary, fontSize = 13.sp)
                        }
                    }
                }
                if (updateState.downloading) {
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { updateState.downloadProgress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = BudgetColors.AccentYellow,
                        trackColor = BudgetColors.SurfaceCardElevated
                    )
                    Text(
                        "Downloading update... ${(updateState.downloadProgress * 100).toInt()}%",
                        color = BudgetColors.TextSecondary,
                        fontSize = 12.sp
                    )
                } else if (isReady) {
                    Text(
                        "Downloaded and ready — tap Install Now to update.",
                        color = BudgetColors.IncomeGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !updateState.downloading,
                onClick = onInstallNow,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BudgetColors.AccentYellow,
                    contentColor = BudgetColors.OnAccentYellow
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = when {
                        updateState.downloading -> "Downloading..."
                        isReady -> "Install Now"
                        else -> "Download & Install"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            if (!updateState.downloading) {
                TextButton(onClick = onDismiss) {
                    Text("Later", color = BudgetColors.TextSecondary)
                }
            }
        }
    )
}
