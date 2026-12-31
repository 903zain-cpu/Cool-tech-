package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.HomeRepairService
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.backup.BackupSummary
import com.example.database.BusinessSettingsEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CoolCard
import com.example.ui.components.CoolPrimaryButton
import com.example.ui.components.CoolSecondaryButton
import com.example.ui.components.CoolTextField
import com.example.ui.components.CoolTopBar
import com.example.ui.theme.CoolBackground
import com.example.ui.theme.CoolBlueLight
import com.example.ui.theme.CoolBluePrimary
import com.example.ui.theme.CoolDivider
import com.example.ui.theme.CoolError
import com.example.ui.theme.CoolSuccess
import com.example.ui.theme.CoolSuccessBg
import com.example.ui.theme.CoolSurface
import com.example.ui.theme.CoolTextPrimary
import com.example.ui.theme.CoolTextSecondary
import com.example.utilities.Formatters
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.io.File
import java.io.FileOutputStream

@Composable
fun MoreScreen(
    settings: BusinessSettingsEntity,
    onOpenServices: () -> Unit,
    onOpenInvoices: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBusinessProfile: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    Scaffold(
        containerColor = CoolBackground,
        topBar = {
            CoolTopBar(
                title = "More",
                subtitle = settings.businessName.ifBlank { "Cool Tech" }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CoolCard(contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CoolBlueLight,
                        modifier = Modifier.size(54.dp)
                    ) {
                        if (settings.logoUri.isNotBlank()) {
                            AsyncImage(
                                model = Uri.parse(settings.logoUri),
                                contentDescription = "Business Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.ic_cool_tech_logo),
                                contentDescription = "Cool Tech Logo",
                                modifier = Modifier.padding(6.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            settings.businessName.ifBlank { "Cool Tech" },
                            style = MaterialTheme.typography.titleLarge,
                            color = CoolTextPrimary
                        )
                        Text(
                            settings.tagline.ifBlank { "Home Appliance Repair & Maintenance" },
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolTextSecondary
                        )
                    }
                }
            }

            // Licence status is also visible directly from the More tab.
            LicenseStatusCard()

            CoolCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                MenuRow("Services & Categories", "Manage custom services and PKR prices", Icons.Outlined.HomeRepairService, onOpenServices)
                HorizontalDivider(color = CoolDivider)
                MenuRow("Invoices & Billing", "View, print & share PDF invoices", Icons.AutoMirrored.Filled.ReceiptLong, onOpenInvoices)
                HorizontalDivider(color = CoolDivider)
                MenuRow("Expenses", "Track spare parts, tools, bills & more", Icons.Outlined.MoneyOff, onOpenExpenses)
                HorizontalDivider(color = CoolDivider)
                MenuRow("Customer & Job History", "All previous records and spending", Icons.Outlined.History, onOpenHistory)
            }

            CoolCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                MenuRow("Business Profile", "Name, logo, phone, WhatsApp & address", Icons.Outlined.Business, onOpenBusinessProfile)
                HorizontalDivider(color = CoolDivider)
                MenuRow("Backup & Restore", "Export JSON backup, CSV & restore data", Icons.Outlined.Backup, onOpenBackupRestore)
                HorizontalDivider(color = CoolDivider)
                MenuRow("Settings", "Currency, numbering & PDF appearance", Icons.Outlined.Settings, onOpenSettings)
                HorizontalDivider(color = CoolDivider)
                MenuRow("About Cool Tech", "App information & contact", Icons.Outlined.Info, onOpenAbout)
            }
        }
    }
}

@Composable
private fun MenuRow(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CoolBlueLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = CoolBluePrimary, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = CoolTextSecondary)
        }
    }
}

@Composable
fun BackupRestoreScreen(
    onBack: () -> Unit,
    onCreateBackup: (Uri, (Boolean, String) -> Unit) -> Unit,
    onValidateBackup: (Uri, (Result<Pair<String, BackupSummary>>) -> Unit) -> Unit,
    onConfirmRestore: (String, (Boolean, String) -> Unit) -> Unit,
    onExportCsv: (String, Uri, (Boolean, String) -> Unit) -> Unit
) {
    var statusText by remember { mutableStateOf<String?>(null) }
    var isSuccessStatus by remember { mutableStateOf(true) }
    var pendingRestore by remember { mutableStateOf<Pair<String, BackupSummary>?>(null) }
    var pendingCsvType by remember { mutableStateOf("customers") }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onCreateBackup(uri) { ok, msg ->
                isSuccessStatus = ok
                statusText = msg
            }
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onValidateBackup(uri) { result ->
                if (result.isSuccess) {
                    pendingRestore = result.getOrThrow()
                } else {
                    isSuccessStatus = false
                    statusText = result.exceptionOrNull()?.message ?: "Invalid backup file."
                }
            }
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            onExportCsv(pendingCsvType, uri) { ok, msg ->
                isSuccessStatus = ok
                statusText = msg
            }
        }
    }

    Scaffold(
        containerColor = CoolBackground,
        topBar = { CoolTopBar("Backup & Restore", "Versioned offline backup (v1)", onNavigateBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            statusText?.let { msg ->
                CoolCard(backgroundColor = if (isSuccessStatus) CoolSuccessBg else Color(0xFFFDEAEA), contentPadding = PaddingValues(12.dp)) {
                    Text(msg, style = MaterialTheme.typography.bodyMedium, color = if (isSuccessStatus) CoolSuccess else CoolError)
                }
            }

            CoolCard {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(CoolSuccessBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = CoolSuccess, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Backup Data", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                    Text(
                        "Export all customers, services, jobs, invoices, payments, expenses, and settings to a versioned JSON backup file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolTextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    CoolPrimaryButton(
                        text = "Create Full Backup",
                        containerColor = CoolSuccess,
                        onClick = {
                            createBackupLauncher.launch("CoolTech_Backup_${Formatters.formatFileTimestamp()}.json")
                        }
                    )
                }
            }

            CoolCard {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(CoolBlueLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.CloudDownload, contentDescription = null, tint = CoolBluePrimary, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Restore Data", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                    Text(
                        "Validate and restore a previously exported Cool Tech backup file. You will be asked to confirm before replacing existing records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolTextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    CoolPrimaryButton(
                        text = "Restore from Backup",
                        onClick = { openBackupLauncher.launch(arrayOf("application/json", "*/*")) }
                    )
                }
            }

            CoolCard {
                Text("Export Records as CSV", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoolSecondaryButton(
                            text = "Customers",
                            icon = Icons.Outlined.TableChart,
                            onClick = {
                                pendingCsvType = "customers"
                                csvLauncher.launch("CoolTech_Customers_${Formatters.formatFileTimestamp()}.csv")
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CoolSecondaryButton(
                            text = "Jobs",
                            icon = Icons.Outlined.TableChart,
                            onClick = {
                                pendingCsvType = "jobs"
                                csvLauncher.launch("CoolTech_Jobs_${Formatters.formatFileTimestamp()}.csv")
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoolSecondaryButton(
                            text = "Invoices",
                            icon = Icons.Outlined.TableChart,
                            onClick = {
                                pendingCsvType = "invoices"
                                csvLauncher.launch("CoolTech_Invoices_${Formatters.formatFileTimestamp()}.csv")
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CoolSecondaryButton(
                            text = "Expenses",
                            icon = Icons.Outlined.TableChart,
                            onClick = {
                                pendingCsvType = "expenses"
                                csvLauncher.launch("CoolTech_Expenses_${Formatters.formatFileTimestamp()}.csv")
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    pendingRestore?.let { (rawJson, summary) ->
        ConfirmDeleteDialog(
            title = "Restore Backup (v${summary.formatVersion})?",
            message = "This backup contains:\n" +
                "• ${summary.customersCount} customers\n" +
                "• ${summary.servicesCount} services (${summary.categoriesCount} categories)\n" +
                "• ${summary.jobsCount} jobs\n" +
                "• ${summary.invoicesCount} invoices (${summary.paymentsCount} payments)\n" +
                "• ${summary.expensesCount} expenses\n\n" +
                "Existing records on this device will be replaced.",
            confirmText = "Restore & Replace",
            onConfirm = {
                pendingRestore = null
                onConfirmRestore(rawJson) { ok, msg ->
                    isSuccessStatus = ok
                    statusText = msg
                }
            },
            onDismiss = { pendingRestore = null }
        )
    }
}

@Composable
fun BusinessProfileScreen(
    settings: BusinessSettingsEntity,
    onBack: () -> Unit,
    onSave: (BusinessSettingsEntity) -> Unit
) {
    val context = LocalContext.current
    var name by remember(settings) { mutableStateOf(settings.businessName) }
    var tagline by remember(settings) { mutableStateOf(settings.tagline) }
    var phone by remember(settings) { mutableStateOf(settings.phone) }
    var whatsapp by remember(settings) { mutableStateOf(settings.whatsapp) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var footer by remember(settings) { mutableStateOf(settings.invoiceFooter) }
    var logoUri by remember(settings) { mutableStateOf(settings.logoUri) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                val logosDir = File(context.filesDir, "logos").apply { mkdirs() }
                val dest = File(logosDir, "business_logo.png")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                logoUri = Uri.fromFile(dest).toString()
            } catch (_: Exception) {
                logoUri = uri.toString()
            }
        }
    }

    Scaffold(
        containerColor = CoolBackground,
        topBar = { CoolTopBar("Business Profile", onNavigateBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CoolCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CoolBlueLight,
                        modifier = Modifier.size(64.dp)
                    ) {
                        if (logoUri.isNotBlank()) {
                            AsyncImage(
                                model = Uri.parse(logoUri),
                                contentDescription = "Business Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.ic_cool_tech_logo),
                                contentDescription = "Cool Tech Logo",
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Business Logo", style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }) {
                                Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Choose Logo")
                            }
                            if (logoUri.isNotBlank()) {
                                TextButton(onClick = { logoUri = "" }) {
                                    Text("Reset", color = CoolError)
                                }
                            }
                        }
                    }
                }
            }

            CoolCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CoolTextField(name, { name = it }, "Business Name")
                    CoolTextField(tagline, { tagline = it }, "Tagline / Subtitle")
                    CoolTextField(phone, { phone = it }, "Phone Number", keyboardType = KeyboardType.Phone, placeholder = "Enter your business phone")
                    CoolTextField(whatsapp, { whatsapp = it }, "WhatsApp Number (optional)", keyboardType = KeyboardType.Phone)
                    CoolTextField(address, { address = it }, "Business Address", placeholder = "Enter your business address", singleLine = false, minLines = 2)
                    CoolTextField(footer, { footer = it }, "Invoice Footer Message", singleLine = false, minLines = 2)
                }
            }

            CoolPrimaryButton(
                text = "Save Business Profile",
                onClick = {
                    onSave(
                        settings.copy(
                            businessName = name.trim().ifBlank { "Cool Tech" },
                            tagline = tagline.trim(),
                            phone = phone.trim(),
                            whatsapp = whatsapp.trim(),
                            address = address.trim(),
                            invoiceFooter = footer.trim(),
                            logoUri = logoUri
                        )
                    )
                    onBack()
                }
            )
        }
    }
}

@Composable
fun SettingsScreen(
    settings: BusinessSettingsEntity,
    onBack: () -> Unit,
    onSave: (BusinessSettingsEntity) -> Unit,
    onOpenBusinessProfile: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenAbout: () -> Unit
) {
    var currencyCode by remember(settings) { mutableStateOf(settings.currencyCode) }
    var currencySymbol by remember(settings) { mutableStateOf(settings.currencySymbol) }
    var invoicePrefix by remember(settings) { mutableStateOf(settings.invoicePrefix) }
    var jobPrefix by remember(settings) { mutableStateOf(settings.jobPrefix) }
    var showLogo by remember(settings) { mutableStateOf(settings.pdfShowLogo) }
    var showTagline by remember(settings) { mutableStateOf(settings.pdfShowTagline) }
    var showPhone by remember(settings) { mutableStateOf(settings.pdfShowPhone) }
    var showAddress by remember(settings) { mutableStateOf(settings.pdfShowAddress) }

    Scaffold(
        containerColor = CoolBackground,
        topBar = { CoolTopBar("Settings", "Manage your app", onNavigateBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LicenseStatusCard()

            SettingsSectionHeading("ACCOUNT & APP")
            CoolCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                MenuRow("Business Information", "Name, logo, phone & address", Icons.Outlined.Business, onOpenBusinessProfile)
                HorizontalDivider(color = CoolDivider)
                MenuRow("Backup & Restore", "Full JSON backup & CSV export", Icons.Outlined.Backup, onOpenBackupRestore)
                HorizontalDivider(color = CoolDivider)
                MenuRow("About Cool Tech", "App information & contact", Icons.Outlined.Info, onOpenAbout)
            }

            SettingsSectionHeading("PREFERENCES")
            CoolCard {
                Text("Currency & Numbering", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CoolTextField(currencyCode, { currencyCode = it }, "Currency Code", modifier = Modifier.weight(1f))
                        CoolTextField(currencySymbol, { currencySymbol = it }, "Symbol", modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CoolTextField(invoicePrefix, { invoicePrefix = it }, "Invoice Prefix", modifier = Modifier.weight(1f))
                        CoolTextField(jobPrefix, { jobPrefix = it }, "Job Prefix", modifier = Modifier.weight(1f))
                    }
                }
            }

            CoolCard {
                Text("PDF Invoice Appearance", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                Spacer(Modifier.height(6.dp))
                SettingToggleRow("Show Logo on PDF", showLogo) { showLogo = it }
                SettingToggleRow("Show Tagline on PDF", showTagline) { showTagline = it }
                SettingToggleRow("Show Phone / WhatsApp on PDF", showPhone) { showPhone = it }
                SettingToggleRow("Show Business Address on PDF", showAddress) { showAddress = it }
            }

            CoolPrimaryButton(
                text = "Save Settings",
                onClick = {
                    onSave(
                        settings.copy(
                            currencyCode = currencyCode.trim().ifBlank { "PKR" },
                            currencySymbol = currencySymbol.trim().ifBlank { "Rs." },
                            invoicePrefix = invoicePrefix.trim().ifBlank { "INV-" },
                            jobPrefix = jobPrefix.trim().ifBlank { "JOB-" },
                            pdfShowLogo = showLogo,
                            pdfShowTagline = showTagline,
                            pdfShowPhone = showPhone,
                            pdfShowAddress = showAddress
                        )
                    )
                    onBack()
                }
            )
        }
    }
}

@Composable
private fun SettingsSectionHeading(title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(CoolBluePrimary)
        )
        Spacer(Modifier.width(9.dp))
        Text(title, style = MaterialTheme.typography.labelLarge, color = CoolTextSecondary, fontWeight = FontWeight.Bold)
    }
}

private data class LicenceDisplay(
    val title: String,
    val detail: String,
    val remaining: String,
    val active: Boolean
)

@Composable
private fun LicenseStatusCard() {
    val context = LocalContext.current
    var licence by remember { mutableStateOf<LicenceDisplay?>(null) }

    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("cool_tech_licensing", android.content.Context.MODE_PRIVATE)
        val id = prefs.getString("license_document_id", null)
        if (id.isNullOrBlank()) {
            licence = LicenceDisplay("No active licence", "Activate a licence to see its validity here.", "NOT ACTIVE", false)
        } else {
            fun display(plan: String, duration: Long?, activatedAt: Long): LicenceDisplay {
                val planName = when (plan) {
                    "monthly" -> "Monthly plan"
                    "yearly" -> "Yearly plan"
                    "lifetime" -> "Lifetime plan"
                    "free" -> "Free access"
                    else -> "Licence plan"
                }
                if (plan == "lifetime" || plan == "free" && duration == null) {
                    return LicenceDisplay(planName, "No expiry date", "NO EXPIRY", true)
                }
                val days = duration ?: 0L
                val expiry = activatedAt + days * 86_400_000L
                val remaining = if (expiry <= System.currentTimeMillis()) 0L
                    else (expiry - System.currentTimeMillis() + 86_399_999L) / 86_400_000L
                val date = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(expiry))
                return LicenceDisplay(
                    planName,
                    if (remaining == 0L) "Expired on $date" else "Valid until $date",
                    if (remaining == 0L) "EXPIRED" else "$remaining DAYS LEFT",
                    remaining > 0L
                )
            }

            val cachedPlan = prefs.getString("cached_plan_type", null)
            val cachedAt = prefs.getLong("cached_activated_at_ms", 0L)
            if (!cachedPlan.isNullOrBlank() && cachedAt > 0L) {
                val cachedDuration = prefs.getLong("cached_duration_days", -1L).takeIf { it >= 0L }
                licence = display(cachedPlan, cachedDuration, cachedAt)
            } else {
                licence = LicenceDisplay("Licence status", "Loading your activation details…", "CHECKING", true)
            }

            FirebaseFirestore.getInstance().collection("licenses").document(id).get()
                .addOnSuccessListener { snapshot ->
                    if (!snapshot.exists() || snapshot.getString("status") != "active") {
                        licence = LicenceDisplay("Licence inactive", "Contact the Cool Tech owner for assistance.", "INACTIVE", false)
                    } else {
                        val plan = snapshot.getString("planType") ?: return@addOnSuccessListener
                        val activatedAt = snapshot.getTimestamp("activatedAt")?.toDate()?.time
                            ?: return@addOnSuccessListener
                        val duration = snapshot.getLong("durationDays")
                        prefs.edit()
                            .putString("cached_plan_type", plan)
                            .putLong("cached_duration_days", duration ?: -1L)
                            .putLong("cached_activated_at_ms", activatedAt)
                            .apply()
                        licence = display(plan, duration, activatedAt)
                    }
                }
                .addOnFailureListener {
                    if (licence == null) {
                        licence = LicenceDisplay("Licence details unavailable", "Connect to the internet once to load your expiry date.", "OFFLINE", false)
                    }
                }
        }
    }

    val info = licence
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF101A35),
        border = BorderStroke(1.dp, Color(0xFF12BCEB).copy(alpha = 0.8f)),
        shadowElevation = 6.dp
    ) {
        Column(Modifier.fillMaxWidth().padding(17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF123D62)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = Color(0xFF43E8FF), modifier = Modifier.size(25.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("LICENCE STATUS", color = Color(0xFF47EAFF), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(info?.title ?: "Checking licence…", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (info?.active == true) Color(0xFF123F3C) else Color(0xFF49313B)
                ) {
                    Text(
                        if (info?.active == true) "ACTIVE" else info?.remaining ?: "CHECKING",
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        color = if (info?.active == true) Color(0xFF64E8B7) else Color(0xFFFFA7B6),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(13.dp))
            Text(
                info?.remaining ?: "LOADING",
                color = Color(0xFF47EAFF),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                info?.detail ?: "Your plan and expiry information will appear here.",
                color = Color(0xFFB8C9E8),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Licence access is checked online when a connection is available.",
                color = Color(0xFF8295B8),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = CoolTextPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = CoolBluePrimary)
        )
    }
}

@Composable
fun AboutScreen(
    settings: BusinessSettingsEntity,
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    Scaffold(
        containerColor = CoolBackground,
        topBar = { CoolTopBar("About Cool Tech", onNavigateBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CoolSurface,
                shadowElevation = 4.dp,
                modifier = Modifier.size(96.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_cool_tech_logo),
                        contentDescription = "Cool Tech Logo",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Text(
                settings.businessName.ifBlank { "Cool Tech" },
                style = MaterialTheme.typography.headlineMedium,
                color = CoolBluePrimary
            )
            Text(
                settings.tagline.ifBlank { "Home Appliance Repair & Maintenance" },
                style = MaterialTheme.typography.bodyMedium,
                color = CoolTextSecondary,
                textAlign = TextAlign.Center
            )
            Text("Version 1.2.0", style = MaterialTheme.typography.labelLarge, color = CoolTextPrimary)
            Text(
                "Built by Crazy Gamers",
                style = MaterialTheme.typography.titleSmall,
                color = CoolBluePrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Powered by Crazy Gamers",
                style = MaterialTheme.typography.bodySmall,
                color = CoolTextSecondary
            )

            CoolCard {
                Text(
                    "Professional offline business management built for home appliance repair and maintenance teams. Manage customers, custom services, jobs, PKR invoices, PDF printing/sharing, expenses, financial reports, and local backups — all stored securely on your device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoolTextSecondary,
                    textAlign = TextAlign.Center
                )
            }

            if (settings.phone.isNotBlank()) {
                CoolPrimaryButton(
                    text = "Call ${settings.phone}",
                    icon = Icons.Outlined.Phone,
                    onClick = {
                        try {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${settings.phone}"))
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            onMessage("Unable to open phone dialer.")
                        }
                    }
                )
            }
        }
    }
}
