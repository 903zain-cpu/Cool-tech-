package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.database.JobEntity
import com.example.database.JobItemEntity
import com.example.database.ServiceEntity
import com.example.models.EditableLineItem
import com.example.models.JobItemType
import com.example.models.JobStatus
import com.example.models.JobWithItems
import com.example.models.PaymentMethods
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CoolCard
import com.example.ui.components.CoolDateField
import com.example.ui.components.CoolDropdownField
import com.example.ui.components.CoolPrimaryButton
import com.example.ui.components.CoolSearchBar
import com.example.ui.components.CoolSecondaryButton
import com.example.ui.components.CoolTextField
import com.example.ui.components.CoolTopBar
import com.example.ui.components.CustomLineItemDialog
import com.example.ui.components.CustomerPickerDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.JobStatusBadge
import com.example.ui.components.ServicePickerDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.SummaryAmountRow
import com.example.ui.theme.CoolBackground
import com.example.ui.theme.CoolBlueLight
import com.example.ui.theme.CoolBluePrimary
import com.example.ui.theme.CoolDivider
import com.example.ui.theme.CoolError
import com.example.ui.theme.CoolSuccess
import com.example.ui.theme.CoolSurface
import com.example.ui.theme.CoolTextPrimary
import com.example.ui.theme.CoolTextSecondary
import com.example.utilities.FinancialCalculator
import com.example.utilities.Formatters

@Composable
fun JobsListScreen(
    jobs: List<JobWithItems>,
    currency: String,
    onNewJob: () -> Unit,
    onOpenJob: (Long) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<JobStatus?>(null) }

    val filtered = remember(jobs, search, selectedStatus) {
        jobs.filter { jw ->
            val j = jw.job
            val matchesStatus = selectedStatus == null || j.status == selectedStatus?.name
            val matchesSearch = search.isBlank() ||
                j.jobNumber.contains(search, true) ||
                j.customerName.contains(search, true) ||
                j.customerPhone.contains(search, true) ||
                j.description.contains(search, true) ||
                jw.items.any { it.name.contains(search, true) }
            matchesStatus && matchesSearch
        }
    }

    Scaffold(
        containerColor = CoolBackground,
        topBar = {
            CoolTopBar(
                title = "Jobs",
                subtitle = "${jobs.size} total jobs"
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewJob,
                containerColor = CoolBluePrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_add_job")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "New job")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CoolSearchBar(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Search job #, customer, or service..."
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { selectedStatus = null },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoolBluePrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                    JobStatus.entries.forEach { status ->
                        FilterChip(
                            selected = selectedStatus == status,
                            onClick = { selectedStatus = status },
                            label = { Text(status.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CoolBluePrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.Build,
                    title = if (jobs.isEmpty()) "No jobs yet" else "No matching jobs",
                    subtitle = "Create a job to track services, spare parts, technician, and payment status.",
                    actionText = "New Job",
                    onAction = onNewJob
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.job.id }) { jw ->
                        val job = jw.job
                        val servicesSummary = jw.items.joinToString(", ") { it.name }.ifBlank { job.description }
                        CoolCard(
                            onClick = { onOpenJob(job.id) },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    job.jobNumber,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CoolBluePrimary
                                )
                                JobStatusBadge(job.status)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                job.customerName,
                                style = MaterialTheme.typography.titleMedium,
                                color = CoolTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (servicesSummary.isNotBlank()) {
                                Text(
                                    servicesSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = CoolDivider)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    Formatters.formatDate(job.serviceDate),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoolTextSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        "Total: ${Formatters.formatCurrency(job.totalAmount, currency)}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = CoolTextPrimary
                                    )
                                    if (job.remainingBalance > 0.009) {
                                        Text(
                                            "Due: ${Formatters.formatCurrency(job.remainingBalance, currency)}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = CoolError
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
}

@Composable
fun JobFormScreen(
    existing: JobWithItems?,
    preselectedCustomerId: Long?,
    customers: List<CustomerEntity>,
    services: List<ServiceEntity>,
    suggestedJobNumber: String,
    currency: String,
    onBack: () -> Unit,
    onSave: (JobEntity, List<JobItemEntity>) -> Unit
) {
    val initialCustomer = remember(existing, preselectedCustomerId, customers) {
        existing?.job?.customerId?.let { id -> customers.firstOrNull { it.id == id } }
            ?: preselectedCustomerId?.let { id -> customers.firstOrNull { it.id == id } }
    }

    var jobNumber by remember(existing, suggestedJobNumber) {
        mutableStateOf(existing?.job?.jobNumber ?: suggestedJobNumber)
    }
    var selectedCustomerId by remember(existing, initialCustomer) {
        mutableStateOf(existing?.job?.customerId ?: initialCustomer?.id)
    }
    var customerName by remember(existing, initialCustomer) {
        mutableStateOf(existing?.job?.customerName ?: initialCustomer?.name ?: "")
    }
    var customerPhone by remember(existing, initialCustomer) {
        mutableStateOf(existing?.job?.customerPhone ?: initialCustomer?.phone ?: "")
    }
    var customerAddress by remember(existing, initialCustomer) {
        mutableStateOf(existing?.job?.customerAddress ?: initialCustomer?.address ?: "")
    }
    var serviceDate by remember(existing) { mutableLongStateOf(existing?.job?.serviceDate ?: System.currentTimeMillis()) }
    var description by remember(existing) { mutableStateOf(existing?.job?.description ?: "") }
    var technician by remember(existing) { mutableStateOf(existing?.job?.technician ?: "") }
    var labourText by remember(existing) { mutableStateOf(existing?.let { Formatters.formatEditableNumber(it.job.labourCharges) } ?: "0") }
    var partsText by remember(existing) { mutableStateOf(existing?.let { Formatters.formatEditableNumber(it.job.partsCharges) } ?: "0") }
    var discountText by remember(existing) { mutableStateOf(existing?.let { Formatters.formatEditableNumber(it.job.discount) } ?: "0") }
    var paidText by remember(existing) { mutableStateOf(existing?.let { Formatters.formatEditableNumber(it.job.amountPaid) } ?: "0") }
    var paymentMethod by remember(existing) { mutableStateOf(existing?.job?.paymentMethod ?: PaymentMethods.ALL.first()) }
    var status by remember(existing) { mutableStateOf(JobStatus.fromString(existing?.job?.status)) }
    var notes by remember(existing) { mutableStateOf(existing?.job?.notes ?: "") }

    val lineItems = remember { mutableStateListOf<EditableLineItem>() }
    LaunchedEffect(existing) {
        if (existing != null && lineItems.isEmpty()) {
            existing.items.forEach {
                lineItems.add(
                    EditableLineItem(
                        serviceId = it.serviceId,
                        description = it.name,
                        itemType = it.itemType,
                        quantity = Formatters.formatEditableNumber(it.quantity),
                        unitPrice = Formatters.formatEditableNumber(it.unitPrice),
                        estimatedCost = Formatters.formatEditableNumber(it.estimatedCost)
                    )
                )
            }
        }
    }

    var showCustomerPicker by remember { mutableStateOf(false) }
    var showServicePicker by remember { mutableStateOf(false) }
    var showCustomItemDialog by remember { mutableStateOf<String?>(null) }
    var nameError by remember { mutableStateOf<String?>(null) }

    val totals = FinancialCalculator.calculateJobTotals(
        lineTotals = lineItems.map { it.lineTotal },
        labourCharges = Formatters.parseNonNegativeDouble(labourText),
        partsCharges = Formatters.parseNonNegativeDouble(partsText),
        discount = Formatters.parseNonNegativeDouble(discountText),
        amountPaid = Formatters.parseNonNegativeDouble(paidText)
    )

    Scaffold(
        containerColor = CoolBackground,
        topBar = {
            CoolTopBar(
                title = if (existing == null) "New Job" else "Edit Job",
                subtitle = jobNumber,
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
            // Customer card
            CoolCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Customer Details", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                    TextButton(onClick = { showCustomerPicker = true }) {
                        Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Select Saved")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CoolTextField(
                        value = customerName,
                        onValueChange = { customerName = it; nameError = null },
                        label = "Customer Name *",
                        isError = nameError != null,
                        supportingText = nameError,
                        testTag = "job_customer_name_input"
                    )
                    CoolTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it },
                        label = "Phone Number",
                        keyboardType = KeyboardType.Phone
                    )
                    CoolTextField(
                        value = customerAddress,
                        onValueChange = { customerAddress = it },
                        label = "Address",
                        singleLine = false,
                        minLines = 2
                    )
                }
            }

            // Services & Spare parts card
            CoolCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Services & Parts", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                    Row {
                        TextButton(onClick = { showServicePicker = true }) {
                            Text("+ Service")
                        }
                        TextButton(onClick = { showCustomItemDialog = JobItemType.PART }) {
                            Text("+ Part")
                        }
                    }
                }

                if (lineItems.isEmpty()) {
                    Text(
                        "Tap \"+ Service\" or \"+ Part\" to add multiple services or spare parts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolTextSecondary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    lineItems.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(item.description, style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                                    if (item.itemType == JobItemType.PART) {
                                        StatusPill("Part", CoolBlueLight, CoolBluePrimary)
                                    }
                                }
                                Text(
                                    "${item.quantity} × ${Formatters.formatCurrency(item.unitPriceValue, currency)} = ${Formatters.formatCurrency(item.lineTotal, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolTextSecondary
                                )
                            }
                            IconButton(onClick = { lineItems.removeAt(idx) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove item", tint = CoolError)
                            }
                        }
                        if (idx < lineItems.lastIndex) HorizontalDivider(color = CoolDivider)
                    }
                }
            }

            // Job info card
            CoolCard {
                Text("Job Information", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CoolDateField(
                        label = "Service Date",
                        dateMillis = serviceDate,
                        onDateSelected = { serviceDate = it }
                    )
                    CoolDropdownField(
                        label = "Job Status",
                        selectedValue = status.displayName,
                        options = JobStatus.entries.map { it.displayName },
                        onOptionSelected = { picked ->
                            status = JobStatus.entries.first { it.displayName == picked }
                        }
                    )
                    CoolTextField(
                        value = technician,
                        onValueChange = { technician = it },
                        label = "Assigned Technician (optional)"
                    )
                    CoolTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = "Job Description",
                        singleLine = false,
                        minLines = 2
                    )
                }
            }

            // Charges & Payment Card
            CoolCard {
                Text("Charges & Payment", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CoolTextField(
                            value = labourText,
                            onValueChange = { labourText = it },
                            label = "Labour ($currency)",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                        CoolTextField(
                            value = partsText,
                            onValueChange = { partsText = it },
                            label = "Extra Parts ($currency)",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CoolTextField(
                            value = discountText,
                            onValueChange = { discountText = it },
                            label = "Discount ($currency)",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                        CoolTextField(
                            value = paidText,
                            onValueChange = { paidText = it },
                            label = "Amount Paid ($currency)",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    CoolDropdownField(
                        label = "Payment Method",
                        selectedValue = paymentMethod,
                        options = PaymentMethods.ALL,
                        onOptionSelected = { paymentMethod = it }
                    )
                    CoolTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = "Internal Notes",
                        singleLine = false,
                        minLines = 2
                    )
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = CoolDivider)
                Spacer(Modifier.height(8.dp))
                SummaryAmountRow("Items Subtotal", Formatters.formatCurrency(totals.subtotal, currency))
                SummaryAmountRow("Total Amount", Formatters.formatCurrency(totals.grandTotal, currency), CoolBluePrimary, isBold = true)
                SummaryAmountRow(
                    "Remaining Balance",
                    Formatters.formatCurrency(totals.remainingBalance, currency),
                    if (totals.remainingBalance > 0.009) CoolError else CoolSuccess,
                    isBold = true
                )
            }

            CoolPrimaryButton(
                text = if (existing == null) "Save Job" else "Update Job",
                onClick = {
                    if (customerName.isBlank()) {
                        nameError = "Customer name is required"
                        return@CoolPrimaryButton
                    }
                    val jobEntity = (existing?.job ?: JobEntity(jobNumber = jobNumber, customerName = customerName)).copy(
                        jobNumber = jobNumber,
                        customerId = selectedCustomerId,
                        customerName = customerName.trim(),
                        customerPhone = customerPhone.trim(),
                        customerAddress = customerAddress.trim(),
                        serviceDate = serviceDate,
                        description = description.trim(),
                        technician = technician.trim(),
                        labourCharges = Formatters.parseNonNegativeDouble(labourText),
                        partsCharges = Formatters.parseNonNegativeDouble(partsText),
                        discount = Formatters.parseNonNegativeDouble(discountText),
                        amountPaid = Formatters.parseNonNegativeDouble(paidText),
                        paymentMethod = paymentMethod,
                        status = status.name,
                        notes = notes.trim()
                    )
                    val items = lineItems.map {
                        JobItemEntity(
                            jobId = jobEntity.id,
                            serviceId = it.serviceId,
                            name = it.description,
                            itemType = it.itemType,
                            quantity = it.qtyValue,
                            unitPrice = it.unitPriceValue,
                            estimatedCost = it.estCostValue,
                            lineTotal = it.lineTotal
                        )
                    }
                    onSave(jobEntity, items)
                },
                testTag = "save_job_button"
            )
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showCustomerPicker) {
        CustomerPickerDialog(
            customers = customers,
            onSelect = { c ->
                selectedCustomerId = c.id
                customerName = c.name
                customerPhone = c.phone
                customerAddress = c.address
                nameError = null
                showCustomerPicker = false
            },
            onDismiss = { showCustomerPicker = false }
        )
    }

    if (showServicePicker) {
        ServicePickerDialog(
            services = services,
            currency = currency,
            onSelect = { s ->
                lineItems.add(
                    EditableLineItem(
                        serviceId = s.id,
                        description = s.name,
                        itemType = JobItemType.SERVICE,
                        quantity = "1",
                        unitPrice = Formatters.formatEditableNumber(s.defaultPricePkr),
                        estimatedCost = Formatters.formatEditableNumber(s.estimatedCostPkr)
                    )
                )
                showServicePicker = false
            },
            onAddCustom = {
                showServicePicker = false
                showCustomItemDialog = JobItemType.SERVICE
            },
            onDismiss = { showServicePicker = false }
        )
    }

    showCustomItemDialog?.let { initType ->
        CustomLineItemDialog(
            initialType = initType,
            showTypeSelector = true,
            onSave = { item ->
                lineItems.add(item)
                showCustomItemDialog = null
            },
            onDismiss = { showCustomItemDialog = null }
        )
    }
}

@Composable
fun JobDetailScreen(
    jobWithItems: JobWithItems?,
    linkedInvoiceId: Long?,
    currency: String,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onUpdateStatus: (JobEntity, JobStatus) -> Unit,
    onDelete: (JobEntity) -> Unit,
    onCreateInvoice: (Long) -> Unit,
    onViewInvoice: (Long) -> Unit
) {
    if (jobWithItems == null) {
        Scaffold(topBar = { CoolTopBar("Job Details", onNavigateBack = onBack) }) { p ->
            Box(Modifier.padding(p)) {
                EmptyStateView(Icons.Outlined.Build, "Job not found", "This job may have been deleted.")
            }
        }
        return
    }

    val job = jobWithItems.job
    var showStatusDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = CoolBackground,
        topBar = {
            CoolTopBar(
                title = "Job Details",
                subtitle = job.jobNumber,
                onNavigateBack = onBack,
                actions = {
                    IconButton(onClick = { onEdit(job.id) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit job", tint = Color.White)
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete job", tint = Color.White)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CoolCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Job #${job.jobNumber}",
                        style = MaterialTheme.typography.titleLarge,
                        color = CoolTextPrimary
                    )
                    JobStatusBadge(job.status)
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = CoolDivider)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CoolBlueLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Person, contentDescription = null, tint = CoolBluePrimary)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(job.customerName, style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                        if (job.customerPhone.isNotBlank()) {
                            Text(job.customerPhone, style = MaterialTheme.typography.bodySmall, color = CoolBluePrimary)
                        }
                        if (job.customerAddress.isNotBlank()) {
                            Text(job.customerAddress, style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Service Date: ${Formatters.formatDate(job.serviceDate)}", style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                if (job.technician.isNotBlank()) {
                    Text("Technician: ${job.technician}", style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                }
                if (job.description.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(job.description, style = MaterialTheme.typography.bodyMedium, color = CoolTextPrimary)
                }
            }

            CoolCard {
                Text("Services & Spare Parts", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                Spacer(Modifier.height(8.dp))
                if (jobWithItems.items.isEmpty()) {
                    Text("No line items added.", style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                } else {
                    jobWithItems.items.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                                Text(
                                    "${Formatters.formatEditableNumber(item.quantity)} × ${Formatters.formatCurrency(item.unitPrice, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolTextSecondary
                                )
                            }
                            Text(
                                Formatters.formatCurrency(item.lineTotal, currency),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = CoolTextPrimary
                            )
                        }
                        if (idx < jobWithItems.items.lastIndex) HorizontalDivider(color = CoolDivider)
                    }
                }
            }

            CoolCard {
                SummaryAmountRow("Labour Charges", Formatters.formatCurrency(job.labourCharges, currency))
                SummaryAmountRow("Parts / Materials", Formatters.formatCurrency(job.partsCharges, currency))
                SummaryAmountRow("Discount", "- ${Formatters.formatCurrency(job.discount, currency)}", CoolSuccess)
                HorizontalDivider(color = CoolDivider, modifier = Modifier.padding(vertical = 6.dp))
                SummaryAmountRow("Total Amount", Formatters.formatCurrency(job.totalAmount, currency), CoolBluePrimary, isBold = true)
                SummaryAmountRow("Amount Paid (${job.paymentMethod})", Formatters.formatCurrency(job.amountPaid, currency), CoolSuccess)
                SummaryAmountRow(
                    "Balance",
                    Formatters.formatCurrency(job.remainingBalance, currency),
                    if (job.remainingBalance > 0.009) CoolError else CoolSuccess,
                    isBold = true
                )
            }

            CoolPrimaryButton(
                text = "Update Status",
                onClick = { showStatusDialog = true }
            )
            CoolSecondaryButton(
                text = if (linkedInvoiceId != null) "View Invoice" else "Create Invoice from Job",
                icon = Icons.Outlined.ReceiptLong,
                onClick = {
                    if (linkedInvoiceId != null) onViewInvoice(linkedInvoiceId) else onCreateInvoice(job.id)
                }
            )
        }
    }

    if (showStatusDialog) {
        AlertDialog(
            onDismissRequest = { showStatusDialog = false },
            title = { Text("Update Job Status", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    JobStatus.entries.forEach { st ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onUpdateStatus(job, st)
                                    showStatusDialog = false
                                },
                            color = if (job.status == st.name) CoolBlueLight else CoolBackground,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = st.displayName,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                color = if (job.status == st.name) CoolBluePrimary else CoolTextPrimary,
                                fontWeight = if (job.status == st.name) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showStatusDialog = false }) { Text("Cancel") } },
            containerColor = CoolSurface
        )
    }

    if (showDeleteDialog) {
        ConfirmDeleteDialog(
            title = "Delete Job",
            message = "Are you sure you want to delete job ${job.jobNumber}?",
            onConfirm = {
                showDeleteDialog = false
                onDelete(job)
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}
