package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.database.CustomerEntity
import com.example.database.InvoiceEntity
import com.example.database.JobEntity
import com.example.database.PaymentEntity
import com.example.models.CustomerSummary
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CoolCard
import com.example.ui.components.CoolPrimaryButton
import com.example.ui.components.CoolSearchBar
import com.example.ui.components.CoolSecondaryButton
import com.example.ui.components.CoolTextField
import com.example.ui.components.CoolTopBar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.JobStatusBadge
import com.example.ui.components.MetricTile
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.theme.CoolBackground
import com.example.ui.theme.CoolBlueLight
import com.example.ui.theme.CoolBluePrimary
import com.example.ui.theme.CoolDivider
import com.example.ui.theme.CoolError
import com.example.ui.theme.CoolErrorBg
import com.example.ui.theme.CoolSuccess
import com.example.ui.theme.CoolSuccessBg
import com.example.ui.theme.CoolSurface
import com.example.ui.theme.CoolTextPrimary
import com.example.ui.theme.CoolTextSecondary
import com.example.utilities.Formatters

@Composable
fun CustomersListScreen(
    summaries: List<CustomerSummary>,
    currency: String,
    onAddCustomer: () -> Unit,
    onOpenCustomer: (Long) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(summaries, search) {
        if (search.isBlank()) summaries else summaries.filter {
            it.customer.name.contains(search, true) || it.customer.phone.contains(search, true)
        }
    }

    Scaffold(
        containerColor = CoolBackground,
        topBar = {
            CoolTopBar(
                title = "Customers",
                subtitle = "${summaries.size} total customers"
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddCustomer,
                containerColor = CoolBluePrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_add_customer")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add customer")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(modifier = Modifier.padding(16.dp)) {
                CoolSearchBar(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Search by name or phone..."
                )
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.People,
                    title = if (summaries.isEmpty()) "No customers yet" else "No matching customers",
                    subtitle = "Save customer contact details to track jobs, invoices, and balances.",
                    actionText = "Add Customer",
                    onAction = onAddCustomer
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.customer.id }) { summary ->
                        val c = summary.customer
                        CoolCard(
                            onClick = { onOpenCustomer(c.id) },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(CoolBlueLight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = c.name.trim().take(1).uppercase().ifBlank { "C" },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = CoolBluePrimary
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        c.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CoolTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        c.phone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoolTextSecondary
                                    )
                                    if (summary.outstandingBalance > 0.009) {
                                        Text(
                                            "Balance: ${Formatters.formatCurrency(summary.outstandingBalance, currency)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = CoolError
                                        )
                                    } else if (summary.jobCount > 0 || summary.invoiceCount > 0) {
                                        Text(
                                            "${summary.jobCount} jobs • ${summary.invoiceCount} invoices",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CoolTextSecondary
                                        )
                                    }
                                }
                                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = CoolTextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerFormScreen(
    existing: CustomerEntity?,
    onBack: () -> Unit,
    onSave: (CustomerEntity) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var phone by remember(existing) { mutableStateOf(existing?.phone ?: "") }
    var whatsapp by remember(existing) { mutableStateOf(existing?.whatsapp ?: "") }
    var address by remember(existing) { mutableStateOf(existing?.address ?: "") }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = CoolBackground,
        topBar = {
            CoolTopBar(
                title = if (existing == null) "Add Customer" else "Edit Customer",
                onNavigateBack = onBack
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
            CoolCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CoolTextField(
                        value = name,
                        onValueChange = { name = it; nameError = null },
                        label = "Customer Name *",
                        leadingIcon = Icons.Outlined.Person,
                        isError = nameError != null,
                        supportingText = nameError,
                        testTag = "customer_name_input"
                    )
                    CoolTextField(
                        value = phone,
                        onValueChange = { phone = it; phoneError = null },
                        label = "Phone Number *",
                        leadingIcon = Icons.Outlined.Phone,
                        keyboardType = KeyboardType.Phone,
                        isError = phoneError != null,
                        supportingText = phoneError,
                        testTag = "customer_phone_input"
                    )
                    CoolTextField(
                        value = whatsapp,
                        onValueChange = { whatsapp = it },
                        label = "WhatsApp Number (optional)",
                        keyboardType = KeyboardType.Phone
                    )
                    CoolTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = "Full Address",
                        leadingIcon = Icons.Outlined.LocationOn,
                        singleLine = false,
                        minLines = 2
                    )
                    CoolTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = "Additional Notes",
                        singleLine = false,
                        minLines = 2
                    )
                }
            }

            CoolPrimaryButton(
                text = if (existing == null) "Save Customer" else "Update Customer",
                onClick = {
                    var valid = true
                    if (name.isBlank()) {
                        nameError = "Customer name is required"
                        valid = false
                    }
                    if (phone.isBlank()) {
                        phoneError = "Phone number is required"
                        valid = false
                    }
                    if (!valid) return@CoolPrimaryButton
                    val entity = (existing ?: CustomerEntity(name = name, phone = phone)).copy(
                        name = name.trim(),
                        phone = phone.trim(),
                        whatsapp = whatsapp.trim(),
                        address = address.trim(),
                        notes = notes.trim()
                    )
                    onSave(entity)
                },
                testTag = "save_customer_button"
            )
        }
    }
}

@Composable
fun CustomerProfileScreen(
    customer: CustomerEntity?,
    jobs: List<JobEntity>,
    invoices: List<InvoiceEntity>,
    payments: List<PaymentEntity>,
    currency: String,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (CustomerEntity) -> Unit,
    onNewJob: (Long) -> Unit,
    onNewInvoice: (Long) -> Unit,
    onOpenJob: (Long) -> Unit,
    onOpenInvoice: (Long) -> Unit
) {
    if (customer == null) {
        Scaffold(
            topBar = { CoolTopBar(title = "Customer Profile", onNavigateBack = onBack) }
        ) { p ->
            Box(Modifier.padding(p)) {
                EmptyStateView(Icons.Outlined.People, "Customer not found", "This customer record may have been deleted.")
            }
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showDelete by remember { mutableStateOf(false) }

    val invoicedJobIds = invoices.mapNotNull { it.jobId }.toSet()
    val nonInvoicedJobs = jobs.filter { it.id !in invoicedJobIds }
    val totalBilled = invoices.sumOf { it.grandTotal } + nonInvoicedJobs.sumOf { it.totalAmount }
    val outstanding = invoices.sumOf { it.remainingBalance } + nonInvoicedJobs.sumOf { it.remainingBalance }

    Scaffold(
        containerColor = CoolBackground,
        topBar = {
            CoolTopBar(
                title = "Customer Profile",
                onNavigateBack = onBack,
                actions = {
                    IconButton(onClick = { onEdit(customer.id) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit customer", tint = Color.White)
                    }
                    IconButton(onClick = { showDelete = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete customer", tint = Color.White)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CoolCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(CoolBlueLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                customer.name.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = CoolBluePrimary
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(customer.name, style = MaterialTheme.typography.titleLarge, color = CoolTextPrimary)
                            Text(customer.phone, style = MaterialTheme.typography.bodyMedium, color = CoolBluePrimary)
                            if (customer.whatsapp.isNotBlank()) {
                                Text("WhatsApp: ${customer.whatsapp}", style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                            }
                        }
                    }
                    if (customer.address.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = CoolDivider)
                        Spacer(Modifier.height(8.dp))
                        Text(customer.address, style = MaterialTheme.typography.bodyMedium, color = CoolTextSecondary)
                    }
                    if (customer.notes.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text("Notes: ${customer.notes}", style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Added: ${Formatters.formatDate(customer.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoolTextSecondary
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        label = "Total Billed",
                        value = Formatters.formatCurrency(totalBilled, currency),
                        icon = Icons.Outlined.Person,
                        tint = CoolSuccess,
                        backgroundColor = CoolSuccessBg,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Outstanding",
                        value = Formatters.formatCurrency(outstanding, currency),
                        icon = Icons.Outlined.Person,
                        tint = if (outstanding > 0) CoolError else CoolBluePrimary,
                        backgroundColor = if (outstanding > 0) CoolErrorBg else CoolBlueLight,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CoolPrimaryButton(
                        text = "New Job",
                        onClick = { onNewJob(customer.id) },
                        modifier = Modifier.weight(1f)
                    )
                    CoolSecondaryButton(
                        text = "New Invoice",
                        onClick = { onNewInvoice(customer.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = CoolSurface,
                    indicator = { positions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                            color = CoolBluePrimary
                        )
                    }
                ) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Jobs (${jobs.size})") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Invoices (${invoices.size})") })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Payments (${payments.size})") })
                }
            }

            when (selectedTab) {
                0 -> {
                    if (jobs.isEmpty()) {
                        item { Text("No jobs for this customer yet.", color = CoolTextSecondary, modifier = Modifier.padding(16.dp)) }
                    } else {
                        items(jobs, key = { it.id }) { job ->
                            CoolCard(onClick = { onOpenJob(job.id) }, contentPadding = PaddingValues(14.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(job.jobNumber, style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                                        Text(Formatters.formatDate(job.serviceDate), style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                                        Text(Formatters.formatCurrency(job.totalAmount, currency), style = MaterialTheme.typography.titleSmall, color = CoolBluePrimary)
                                    }
                                    JobStatusBadge(job.status)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (invoices.isEmpty()) {
                        item { Text("No invoices for this customer yet.", color = CoolTextSecondary, modifier = Modifier.padding(16.dp)) }
                    } else {
                        items(invoices, key = { it.id }) { inv ->
                            CoolCard(onClick = { onOpenInvoice(inv.id) }, contentPadding = PaddingValues(14.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(inv.invoiceNumber, style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                                        Text(Formatters.formatDate(inv.invoiceDate), style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                                        Text("Total: ${Formatters.formatCurrency(inv.grandTotal, currency)}", style = MaterialTheme.typography.titleSmall, color = CoolBluePrimary)
                                    }
                                    PaymentStatusBadge(inv.paymentStatus)
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (payments.isEmpty()) {
                        item { Text("No payments recorded yet.", color = CoolTextSecondary, modifier = Modifier.padding(16.dp)) }
                    } else {
                        items(payments, key = { it.id }) { pay ->
                            CoolCard(contentPadding = PaddingValues(14.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(pay.method, style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                                        Text(Formatters.formatDate(pay.paymentDate), style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                                        if (pay.note.isNotBlank()) Text(pay.note, style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                                    }
                                    Text(
                                        Formatters.formatCurrency(pay.amount, currency),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = CoolSuccess
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDelete) {
        ConfirmDeleteDialog(
            title = "Delete Customer",
            message = "Delete \"${customer.name}\"? Existing jobs and invoices will keep their saved customer snapshot.",
            onConfirm = {
                showDelete = false
                onDelete(customer)
            },
            onDismiss = { showDelete = false }
        )
    }
}
