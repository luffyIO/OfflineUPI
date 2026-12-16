package com.v.monee.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.v.monee.R
import com.v.monee.data.AppRepository
import com.v.monee.receipt.ReceiptManager
import com.v.monee.security.SecurityManager as MoneeSecurityManager
import com.v.monee.ui.theme.CredThemeMode
import com.v.monee.ui.kit.MoneePrimaryButton
import com.v.monee.ui.kit.MoneeSecondaryButton
import com.v.monee.ui.kit.MoneeEmptyState
import com.v.monee.utils.CsvExport
import com.v.monee.utils.UpdateManager
import com.v.monee.utils.UpdateInfo
import com.v.monee.utils.formatCurrency
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    receiptManager: ReceiptManager,
    repository: AppRepository,
    securityManager: MoneeSecurityManager,
    appState: AppState,
    onCheckBalance: () -> Unit = {}
) {
    val context = LocalContext.current
    var showClearDialog by remember { mutableStateOf(false) }
    var showBiometricDialog by remember { mutableStateOf(false) }
    var showCsvDialog by remember { mutableStateOf(false) }
    var smsAutoDetectEnabled by remember { mutableStateOf(false) }
    var smsPermissionGranted by remember { mutableStateOf(false) }

    // App update state
    var isCheckingForUpdates by remember { mutableStateOf(false) }
    var updateAvailable by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var downloadProgress by remember { mutableStateOf(0) }
    var isDownloading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        smsPermissionGranted = granted
        prefs.edit().putBoolean("sms_permission_granted", granted).apply()
    }

    // Load persisted SMS settings
    LaunchedEffect(Unit) {
        smsAutoDetectEnabled = prefs.getBoolean("sms_auto_detect", false)
        smsPermissionGranted = prefs.getBoolean("sms_permission_granted", false)
            && (ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Header
        Text(
            text = "Settings",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Appearance Section
        SettingsSection(title = "Appearance") {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Theme",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CredThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = appState.themeMode == mode,
                            onClick = { appState.onThemeModeChange(mode) },
                            label = { Text(mode.label) },
                            leadingIcon = if (appState.themeMode == mode) {
                                { Icon(Icons.Default.Check, contentDescription = null, Modifier.size(16.dp)) }
                            } else null
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Privacy Section
        SettingsSection(title = "Privacy") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        appState.onHideBalancesChange(!appState.hideBalances)
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (appState.hideBalances) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hide balances",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Mask amounts on Home and History",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Switch(
                    checked = appState.hideBalances,
                    onCheckedChange = { appState.onHideBalancesChange(it) }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            // Check balance via *99*3# — voice network, no internet
            SettingsItem(
                icon = Icons.Default.AccountBalance,
                title = "Check Bank Balance",
                subtitle = "Dials *99*3# — PIN entered in the USSD session",
                onClick = onCheckBalance
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Security Section
        SettingsSection(title = "Security") {
            Column(modifier = Modifier.padding(16.dp)) {
                // App lock toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            appState.onAppLockChange(!appState.appLockEnabled)
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "App lock",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Require PIN or biometric to open Monee",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    Switch(
                        checked = appState.appLockEnabled,
                        onCheckedChange = { appState.onAppLockChange(it) }
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                // Biometric toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showBiometricDialog = true
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Biometric unlock",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Use fingerprint or face to authorize payments",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Language Section
        SettingsSection(title = "Language") {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            appState.onLanguageChange(if (appState.language == "en") "hi" else "en")
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Language",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (appState.language == "en") "English (default)" else "Hindi (हिंदी)",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Export Section
        SettingsSection(title = "Export") {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCsvDialog = true }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Export transactions to CSV",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Save a CSV copy of your transaction history on-device",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // SMS Auto-Detection Section
        SettingsSection(title = "SMS Auto-Detection") {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            smsAutoDetectEnabled = !smsAutoDetectEnabled
                            prefs.edit().putBoolean("sms_auto_detect", smsAutoDetectEnabled).apply()
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Sms,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SMS transaction auto-detection",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Automatically record bank debit/credit SMS as transactions",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    Switch(
                        checked = smsAutoDetectEnabled,
                        onCheckedChange = { smsAutoDetectEnabled = it
                            prefs.edit().putBoolean("sms_auto_detect", it).apply()
                        }
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                // SMS permission request
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            smsPermissionLauncher.launch(Manifest.permission.RECEIVE_SMS)
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SMS permission",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (smsPermissionGranted) "Granted — auto-detection active"
                            else "Required — allow Monee to read incoming bank SMS",
                            fontSize = 14.sp,
                            color = if (smsPermissionGranted) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Receipts Section
        SettingsSection(title = "Receipts") {
            SettingsItem(
                icon = Icons.Default.Receipt,
                title = "View Saved Receipts",
                subtitle = "PDF receipts of your transactions",
                onClick = {
                    val receipts = receiptManager.getAllReceipts()
                    if (receipts.isEmpty()) {
                        Toast.makeText(context, "No receipts saved", Toast.LENGTH_SHORT).show()
                    } else {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    receipts.first()
                                )
                                setDataAndType(uri, "application/pdf")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Cannot open PDF viewer", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Data Section
        SettingsSection(title = "Data") {
            SettingsItem(
                icon = Icons.Default.Delete,
                title = "Clear All Data",
                subtitle = "Delete all transactions, groups, receipts and bank accounts",
                onClick = { showClearDialog = true }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // About Section
        SettingsSection(title = "About") {
            SettingsItem(
                icon = Icons.Default.Info,
                title = "About Offline UPI",
                subtitle = "v${com.v.monee.BuildConfig.VERSION_NAME} • offline by design",
                onClick = {
                    Toast.makeText(context, "All data stays on this device. Payments run over USSD *99# (voice network).", Toast.LENGTH_LONG).show()
                }
            )

            SettingsItem(
                icon = Icons.Default.Share,
                title = "Tell friends about Offline UPI",
                subtitle = "Share this app with others",
                onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Check out Offline UPI - Pay anyone without internet using USSD *99#")
                    }
                    context.startActivity(Intent.createChooser(intent, "Share"))
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // App Update Section
        SettingsSection(title = "App Update") {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (!isCheckingForUpdates && !isDownloading) {
                                scope.launch {
                                    isCheckingForUpdates = true
                                    val info = UpdateManager.checkForUpdates(context)
                                    isCheckingForUpdates = false
                                    if (info != null) {
                                        updateInfo = info
                                        updateAvailable = true
                                    } else {
                                        Toast.makeText(context, context.getString(R.string.update_up_to_date), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isCheckingForUpdates) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDownloading)
                                stringResource(id = R.string.update_installing)
                            else
                                stringResource(id = R.string.update_check_for_updates),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isCheckingForUpdates) "Checking GitHub releases…"
                            else if (updateAvailable && updateInfo != null)
                                "${stringResource(id = R.string.update_new_version)} ${updateInfo!!.versionName}"
                            else
                                stringResource(id = R.string.update_current_version).format(com.v.monee.BuildConfig.VERSION_NAME),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    if (!isCheckingForUpdates && !isDownloading && updateAvailable) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (updateAvailable && updateInfo != null && !isDownloading) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MoneeSecondaryButton(
                            text = stringResource(id = R.string.update_later),
                            onClick = { updateAvailable = false; updateInfo = null },
                            modifier = Modifier.weight(0.4f).height(44.dp)
                        )
                        MoneePrimaryButton(
                            text = stringResource(id = R.string.update_install_now),
                            onClick = {
                                scope.launch {
                                    isDownloading = true
                                    updateAvailable = false
                                    val success = UpdateManager.downloadAndInstall(
                                        context,
                                        updateInfo!!,
                                        onProgress = { progress ->
                                            downloadProgress = progress
                                        }
                                    )
                                    isDownloading = false
                                    if (!success) {
                                        Toast.makeText(context, context.getString(R.string.update_failed), Toast.LENGTH_SHORT).show()
                                    }
                                    updateInfo = null
                                }
                            },
                            modifier = Modifier.weight(0.6f).height(44.dp)
                        )
                    }
                }

                if (isDownloading) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        progress = downloadProgress / 100f,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${downloadProgress}%",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Footer
        Text(
            text = "Offline UPI v${com.v.monee.BuildConfig.VERSION_NAME}",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear All Data?") },
            text = { Text("This will delete all transactions, groups, receipts and bank accounts. This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            repository.allTransactions.first().forEach {
                                repository.deleteTransaction(it)
                            }
                            repository.allGroups.first().forEach {
                                repository.deleteGroup(it)
                            }
                            repository.deleteAllBankAccounts()
                            receiptManager.getAllReceipts().forEach {
                                receiptManager.deleteReceipt(it.absolutePath)
                            }
                        }
                        Toast.makeText(context, "Data cleared", Toast.LENGTH_SHORT).show()
                        showClearDialog = false
                    }
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Biometric setup dialog
    if (showBiometricDialog) {
        AlertDialog(
            onDismissRequest = { showBiometricDialog = false },
            title = { Text("Biometric Unlock") },
            text = {
                Column {
                    Text(
                        text = "Enable fingerprint or face unlock to authorize payments quickly. " +
                            "Your biometric data is handled by Android's secure hardware — never stored by this app.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (securityManager.canUseBiometric()) "Biometric sensor available on this device"
                        else "No biometric sensor found — PIN will be used instead",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (securityManager.canUseBiometric()) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showBiometricDialog = false
                    securityManager.authenticateWithBiometric(
                        activity = context as androidx.fragment.app.FragmentActivity,
                        onSuccess = {
                            Toast.makeText(context, "Biometric unlock enabled", Toast.LENGTH_SHORT).show()
                        },
                        onError = { msg ->
                            Toast.makeText(context, "Biometric setup failed: $msg", Toast.LENGTH_SHORT).show()
                        }
                    )
                }) {
                    Text("Enable", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBiometricDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // CSV export dialog
    if (showCsvDialog) {
        AlertDialog(
            onDismissRequest = { showCsvDialog = false },
            title = { Text("Export to CSV") },
            text = {
                Column {
                    Text(
                        text = "Export your transaction history to a CSV file stored on this device only. " +
                            "The file can be shared via the system share sheet.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showCsvDialog = false
                    scope.launch {
                        val allTxns = repository.allTransactions.first()
                        CsvExport.exportTransactions(context, allTxns) { success, path ->
                            if (success && path != null) {
                                Toast.makeText(context, "Exported to $path", Toast.LENGTH_LONG).show()
                                // Share the CSV
                                try {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/csv"
                                        val uri = androidx.core.content.FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            java.io.File(path)
                                        )
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share CSV"))
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Cannot share CSV", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }) {
                    Text("Export", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCsvDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column {
        Text(
            text = title.uppercase(),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier.size(24.dp)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
            modifier = Modifier.size(20.dp)
        )
    }
}
