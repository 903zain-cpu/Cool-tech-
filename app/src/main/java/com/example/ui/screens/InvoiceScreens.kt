package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Payment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.database.BusinessSettingsEntity
import com.example.database.CustomerEntity
import com.example.database.InvoiceEntity
import com.example.database.InvoiceItemEntity
import com.example.database.ServiceEntity
import com.example.models.EditableLineItem
import com.example.models.InvoiceWithItems
import com.example.models.JobItemType
import com.example.models.JobWithItems
import com.example.models.PaymentMethods
import com.example.models.PaymentStatus
import com.example.pdf.InvoicePdfGenerator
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
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.RecordPaymentDialog
import com.example.ui.components.ServicePickerDialog
import com.example.ui.components.SummaryAmountRow
import com.example.ui.theme.CoolBackground
import com.example.ui.theme.CoolBlueLight
import com.example.ui.theme.CoolBluePrimary
import com.example.ui.theme.CoolDivider
import com.example.ui.theme.CoolError
import com.example.ui.theme.CoolSuccess
import com.example.ui.theme.CoolTextPrimary
import com.example.ui.theme.CoolTextSecondary
import com.example.utilities.FinancialCalculator
import com.example.utilities.Formatters

@Composable
fun InvoicesListScreen(
    invoices: List<InvoiceWithItems>,
    currency: String,
    onBack: () -> Unit,
    onCreateInvoice: () -> Unit,
    onOpenInvoice: (Long) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<PaymentStatus?>(null) }

    val filtered = remember(invoices, search, selectedFilter) {
        invoices.filter { iw ->
            val i = iw.invoice
            val matchesStatus = selectedFilter == null || i.paymentStatus == selectedFilter?.name
            val matchesSearch = search.isBlank() ||
                i.invoiceNumber.contains(search, true) ||
                i.customerName.contains(search, true) ||
                i.customerPhone.contains(search, true)
            matchesStatus && matchesSearch
        }
    }

    Scaffold(
        containerColor = CoolBackground,
        topBar = {
            CoolTopBar(
                title = "Invoices",
                subtitle = "${invoices.size} saved invoices",
                onNavigateBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateInvoice,
                containerColor = CoolBluePrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_create_invoice")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Create invoice")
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
                    placeholder = "Search invoice # or customer..."
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoolBluePrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                    PaymentStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedFilter == st,
                            onClick = { selectedFilter = st },
                            label = { Text(st.displayName) },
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
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = if (invoices.isEmpty()) "No invoices yet" else "No matching invoices",
                    subtitle = "Create a professional PKR invoice and share it as PDF.",
                    actionText = "Create Invoice",
                    onAction = onCreateInvoice
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.invoice.id }) { iw ->
                        val inv = iw.invoice
                        CoolCard(onClick = { onOpenInvoice(inv.id) }, contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    inv.invoiceNumber,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CoolBluePrimary
                                )
                                PaymentStatusBadge(inv.paymentStatus)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                inv.customerName,
                                style = MaterialTheme.typography.titleMedium,
                                color = CoolTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                Formatters.formatDate(inv.invoiceDate),
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolTextSecondary
                            )
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = CoolDivider)
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "Total: ${Formatters.formatCurrency(inv.grandTotal, currency)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CoolTextPrimary
                                )
                                Text(
                                    if (inv.remainingBalance > 0.009) "Due: ${Formatters.formatCurrency(inv.remainingBalance, currency)}" else "Paid in Full",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (inv.remainingBalance > 0.009) CoolError else CoolSuccess
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InvoiceFormScreen(
    existing: InvoiceWithItems?,
    sourceJob: JobWithItems?,
    preselectedCustomerId: Long?,
    customers: List<CustomerEntity>,
    services: List<ServiceEntity>,
    suggestedInvoiceNumber: String,
    currency: String,
    onBack: () -> Unit,
    onSave: (InvoiceEntity, List<InvoiceItemEntity>, String) -> Unit
) {
    val initialCustomer = remember(existing, sourceJob, preselectedCustomerId, customers) {
        existing?.invoice?.customerId?.let { id -> customers.firstOrNull { it.id == id } }
            ?: sourceJob?.job?.customerId?.let { id -> customers.firstOrNull { it.id == id } }
            ?: preselectedCustomerId?.let { id -> customers.firstOrNull { it.id == id } }
    }

    var invoiceNumber by remember(existing, suggestedInvoiceNumber) {
        mutableStateOf(existing?.invoice?.invoiceNumber ?: suggestedInvoiceNumber)
    }
    var selectedCustomerId by remember(existing, sourceJob, initialCustomer) {
        mutableStateOf(existing?.invoice?.customerId ?: sourceJob?.job?.customerId ?: initialCustomer?.id)
    }
    var customerName by remember(existing, sourceJob, initialCustomer) {
        mutableStateOf(existing?.invoice?.customerName ?: sourceJob?.job?.customerName ?: initialCustomer?.name ?: "")
    }
    var customerPhone by remember(existing, sourceJob, initialCustomer) {
        mutableStateOf(existing?.invoice?.customerPhone ?: sourceJob?.job?.customerPhone ?: initialCustomer?.phone ?: "")
    }
    var customerAddress by remember(existing, sourceJob, initialCustomer) {
        mutableStateOf(existing?.invoice?.customerAddress ?: sourceJob?.job?.customerAddress ?: initialCustomer?.address ?: "")
    }
    var invoiceDate by remember(existing) { mutableLongStateOf(existing?.invoice?.invoiceDate ?: System.currentTimeMillis()) }
    var labourText by remember(existing, sourceJob) {
        mutableStateOf(
            Formatters.formatEditableNumber(existing?.invoice?.labourCharges ?: sourceJob?.job?.labourCharges ?: 0.0)
        )
    }
    var partsText by remember(existing, sourceJob) {
        mutableStateOf(
            Formatters.formatEditableNumber(existing?.invoice?.partsCharges ?: sourceJob?.job?.partsCharges ?: 0.0)
        )
    }
    var additionalText by remember(existing) {
        mutableStateOf(Formatters.formatEditableNumber(existing?.invoice?.additionalCharges ?: 0.0))
    }
    var discountText by remember(existing, sourceJob) {
        mutableStateOf(
            Formatters.formatEditableNumber(existing?.invoice?.discount ?: sourceJob?.job?.discount ?: 0.0)
        )
    }
    var paidText by remember(existing, sourceJob) {
        mutableStateOf(
            Formatters.formatEditableNumber(existing?.invoice?.amountReceived ?: sourceJob?.job?.amountPaid ?: 0.0)
        )
    }
    var paymentMethod by remember(sourceJob) { mutableStateOf(sourceJob?.job?.paymentMethod ?: PaymentMethods.ALL.first()) }
    var notes by remember(existing, sourceJob) { mutableStateOf(existing?.invoice?.notes ?: sourceJob?.job?.notes ?: "") }

    val lineItems = remember { mutableStateListOf<EditableLineItem>() }
    LaunchedEffect(existing, sourceJob) {
        if (lineItems.isEmpty()) {
            if (existing != null) {
                existing.items.forEach {
                    lineItems.add(
                        EditableLineItem(
                            serviceId = it.serviceId,
                            description = it.description,
                            itemType = JobItemType.SERVICE,
                            quantity = Formatters.formatEditableNumber(it.quantity),
                            unitPrice = Formatters.formatEditableNumber(it.unitPrice),
                            estimatedCost = Formatters.formatEditableNumber(it.estimatedCost)
                        )
                    )
                }
            } else if (sourceJob != null) {
                sourceJob.items.forEach {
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
    }

    var showCustomerPicker by remember { mutableStateOf(false) }
    var showServicePicker by remember { mutableStateOf(false) }
    var showCustomItemDialog by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }

    val totals = FinancialCalculator.calculateInvoiceTotals(
        lineTotals = lineItems.map { it.lineTotal },
        labourCharges = Formatters.parseNonNegativeDouble(labourText),
        partsCharges = Formatters.parseNonNegativeDouble(partsText),
        additionalCharges = Formatters.parseNonNegativeDouble(additionalText),
        discount = Formatters.parseNonNegativeDouble(discountText),
        amountPaid = Formatters.parseNonNegativeDouble(paidText)
    )

    Scaffold(
        containerColor = CoolBackground,
        topBar = {
            CoolTopBar(
                title = if (existing == null) "New Invoice" else "Edit Invoice",
                subtitle = invoiceNumber,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Customer", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                    TextButton(onClick = { showCustomerPicker = true }) {
                        Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Select Customer")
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
                        testTag = "invoice_customer_name_input"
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
                    CoolDateField(
                        label = "Invoice Date",
                        dateMillis = invoiceDate,
                        onDateSelected = { invoiceDate = it }
                    )
                }
            }

            CoolCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Services", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                    TextButton(onClick = { showServicePicker = true }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Service")
                    }
                }
                if (lineItems.isEmpty()) {
                    Text(
                        "Add one or more services or custom line items.",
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
                                Text(item.description, style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                                Text(
                                    "${item.quantity} × ${Formatters.formatCurrency(item.unitPriceValue, currency)} = ${Formatters.formatCurrency(item.lineTotal, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolTextSecondary
                                )
                            }
                            IconButton(onClick = { lineItems.removeAt(idx) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete item", tint = CoolError)
                            }
                        }
                        if (idx < lineItems.lastIndex) HorizontalDivider(color = CoolDivider)
                    }
                }
            }

            CoolCard {
                Text("Charges & Summary", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CoolTextField(labourText, { labourText = it }, "Labour ($currency)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        CoolTextField(partsText, { partsText = it }, "Spare Parts ($currency)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CoolTextField(additionalText, { additionalText = it }, "Additional ($currency)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        CoolTextField(discountText, { discountText = it }, "Discount ($currency)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    }
                    if (existing == null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CoolTextField(paidText, { paidText = it }, "Paid Amount ($currency)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                            CoolDropdownField(
                                label = "Method",
                                selectedValue = paymentMethod,
                                options = PaymentMethods.ALL,
                                onOptionSelected = { paymentMethod = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Text(
                            "Received payments are managed from Invoice Details (\"Record Payment\").",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolTextSecondary
                        )
                    }
                    CoolTextField(notes, { notes = it }, "Notes (optional)", singleLine = false, minLines = 2)
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = CoolDivider)
                Spacer(Modifier.height(8.dp))
                SummaryAmountRow("Subtotal", Formatters.formatCurrency(totals.subtotal, currency))
                SummaryAmountRow("Labour Charges", Formatters.formatCurrency(Formatters.parseNonNegativeDouble(labourText), currency))
                SummaryAmountRow("Material / Spare Parts", Formatters.formatCurrency(Formatters.parseNonNegativeDouble(partsText), currency))
                SummaryAmountRow("Additional Charges", Formatters.formatCurrency(Formatters.parseNonNegativeDouble(additionalText), currency))
                SummaryAmountRow("Discount", "- ${Formatters.formatCurrency(Formatters.parseNonNegativeDouble(discountText), currency)}", CoolSuccess)
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CoolBlueLight)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    SummaryAmountRow("Grand Total", Formatters.formatCurrency(totals.grandTotal, currency), CoolBluePrimary, isBold = true)
                }
                Spacer(Modifier.height(6.dp))
                SummaryAmountRow(
                    "Remaining Balance",
                    Formatters.formatCurrency(totals.remainingBalance, currency),
                    if (totals.remainingBalance > 0.009) CoolError else CoolSuccess,
                    isBold = true
                )
            }

            CoolPrimaryButton(
                text = if (existing == null) "Save Invoice" else "Update Invoice",
                onClick = {
                    if (customerName.isBlank()) {
                        nameError = "Customer name is required"
                        return@CoolPrimaryButton
                    }
                    val inv = (existing?.invoice ?: InvoiceEntity(invoiceNumber = invoiceNumber, customerName = customerName)).copy(
                        invoiceNumber = invoiceNumber,
                        jobId = existing?.invoice?.jobId ?: sourceJob?.job?.id,
                        customerId = selectedCustomerId,
                        customerName = customerName.trim(),
                        customerPhone = customerPhone.trim(),
                        customerAddress = customerAddress.trim(),
                        invoiceDate = invoiceDate,
                        labourCharges = Formatters.parseNonNegativeDouble(labourText),
                        partsCharges = Formatters.parseNonNegativeDouble(partsText),
                        additionalCharges = Formatters.parseNonNegativeDouble(additionalText),
                        discount = Formatters.parseNonNegativeDouble(discountText),
                        amountReceived = if (existing == null) Formatters.parseNonNegativeDouble(paidText) else existing.invoice.amountReceived,
                        notes = notes.trim()
                    )
                    val items = lineItems.map {
                        InvoiceItemEntity(
                            invoiceId = inv.id,
                            serviceId = it.serviceId,
                            description = it.description,
                            quantity = it.qtyValue,
                            unitPrice = it.unitPriceValue,
                            estimatedCost = it.estCostValue,
                            lineTotal = it.lineTotal
                        )
                    }
                    onSave(inv, items, paymentMethod)
                },
                testTag = "save_invoice_button"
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
                showCustomItemDialog = true
            },
            onDismiss = { showServicePicker = false }
        )
    }

    if (showCustomItemDialog) {
        CustomLineItemDialog(
            onSave = {
                lineItems.add(it)
                showCustomItemDialog = false
            },
            onDismiss = { showCustomItemDialog = false }
        )
    }
}

@Composable
fun InvoiceDetailScreen(
    invoiceWithItems: InvoiceWithItems?,
    settings: BusinessSettingsEntity,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onPreviewPdf: (Long) -> Unit,
    onRecordPayment: (InvoiceEntity, Double, String, String, Long) -> Unit,
    onDelete: (InvoiceEntity) -> Unit,
    onMessage: (String) -> Unit
) {
    if (invoiceWithItems == null) {
        Scaffold(topBar = { CoolTopBar("Invoice Details", onNavigateBack = onBack) }) { p ->
            Box(Modifier.padding(p)) {
                EmptyStateView(Icons.AutoMirrored.Filled.ReceiptLong, "Invoice not found", "This invoice may have been deleted.")
            }
        }
        return
    }

    val context = LocalContext.current
    val inv = invoiceWithItems.invoice
    val currency = settings.currencySymbol.ifBlank { "Rs." }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = CoolBackground,
        topBar = {
            CoolTopBar(
                title = "Invoice Details",
                subtitle = inv.invoiceNumber,
                onNavigateBack = onBack,
                actions = {
                    IconButton(onClick = { onEdit(inv.id) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit invoice", tint = Color.White)
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete invoice", tint = Color.White)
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
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Invoice #${inv.invoiceNumber}",
                        style = MaterialTheme.typography.titleLarge,
                        color = CoolTextPrimary
                    )
                    Text(Formatters.formatDate(inv.invoiceDate), style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                    Spacer(Modifier.height(6.dp))
                    PaymentStatusBadge(inv.paymentStatus)
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = CoolDivider)
                Spacer(Modifier.height(10.dp))
                Text(inv.customerName, style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                if (inv.customerPhone.isNotBlank()) Text(inv.customerPhone, style = MaterialTheme.typography.bodySmall, color = CoolBluePrimary)
                if (inv.customerAddress.isNotBlank()) Text(inv.customerAddress, style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
            }

            CoolCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Service", style = MaterialTheme.typography.labelMedium, color = CoolTextSecondary, modifier = Modifier.weight(1.8f))
                    Text("Qty", style = MaterialTheme.typography.labelMedium, color = CoolTextSecondary, textAlign = TextAlign.End, modifier = Modifier.weight(0.5f))
                    Text("Price", style = MaterialTheme.typography.labelMedium, color = CoolTextSecondary, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                    Text("Total", style = MaterialTheme.typography.labelMedium, color = CoolTextSecondary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                }
                HorizontalDivider(color = CoolDivider, modifier = Modifier.padding(vertical = 6.dp))
                invoiceWithItems.items.forEach { item ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = CoolTextPrimary, modifier = Modifier.weight(1.8f))
                        Text(Formatters.formatEditableNumber(item.quantity), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(0.5f))
                        Text(Formatters.formatCurrency(item.unitPrice, currency), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                        Text(Formatters.formatCurrency(item.lineTotal, currency), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = CoolDivider)
                Spacer(Modifier.height(8.dp))
                SummaryAmountRow("Subtotal", Formatters.formatCurrency(inv.subtotal, currency))
                if (inv.labourCharges > 0) SummaryAmountRow("Labour Charges", Formatters.formatCurrency(inv.labourCharges, currency))
                if (inv.partsCharges > 0) SummaryAmountRow("Material / Spare Parts", Formatters.formatCurrency(inv.partsCharges, currency))
                if (inv.additionalCharges > 0) SummaryAmountRow("Additional Charges", Formatters.formatCurrency(inv.additionalCharges, currency))
                if (inv.discount > 0) SummaryAmountRow("Discount", "- ${Formatters.formatCurrency(inv.discount, currency)}", CoolSuccess)
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CoolBlueLight)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    SummaryAmountRow("Grand Total", Formatters.formatCurrency(inv.grandTotal, currency), CoolBluePrimary, isBold = true)
                }
                Spacer(Modifier.height(6.dp))
                SummaryAmountRow("Amount Received", Formatters.formatCurrency(inv.amountReceived, currency), CoolSuccess)
                SummaryAmountRow(
                    "Remaining Balance",
                    Formatters.formatCurrency(inv.remainingBalance, currency),
                    if (inv.remainingBalance > 0.009) CoolError else CoolSuccess,
                    isBold = true
                )
            }

            if (invoiceWithItems.payments.isNotEmpty()) {
                CoolCard {
                    Text("Payment History", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                    Spacer(Modifier.height(6.dp))
                    invoiceWithItems.payments.forEachIndexed { idx, p ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(p.method, style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                                Text(Formatters.formatDate(p.paymentDate) + if (p.note.isNotBlank()) " • ${p.note}" else "", style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                            }
                            Text(Formatters.formatCurrency(p.amount, currency), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = CoolSuccess)
                        }
                        if (idx < invoiceWithItems.payments.lastIndex) HorizontalDivider(color = CoolDivider)
                    }
                }
            }

            if (inv.remainingBalance > 0.009) {
                CoolPrimaryButton(
                    text = "Record Payment",
                    icon = Icons.Outlined.Payment,
                    onClick = { showPaymentDialog = true }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CoolSecondaryButton(
                    text = "PDF Preview",
                    icon = Icons.Outlined.PictureAsPdf,
                    onClick = { onPreviewPdf(inv.id) },
                    modifier = Modifier.weight(1f)
                )
                CoolSecondaryButton(
                    text = "Share PDF",
                    icon = Icons.Outlined.Share,
                    onClick = {
                        try {
                            val file = InvoicePdfGenerator.generateInvoicePdf(context, invoiceWithItems, settings)
                            InvoicePdfGenerator.sharePdf(context, file, "Share ${inv.invoiceNumber}")
                        } catch (e: Exception) {
                            onMessage("Failed to share PDF: ${e.message}")
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            CoolSecondaryButton(
                text = "Print Invoice",
                icon = Icons.Outlined.Print,
                onClick = {
                    try {
                        val file = InvoicePdfGenerator.generateInvoicePdf(context, invoiceWithItems, settings)
                        InvoicePdfGenerator.printPdf(context, file, inv.invoiceNumber)
                    } catch (e: Exception) {
                        onMessage("Failed to print: ${e.message}")
                    }
                }
            )
        }
    }

    if (showPaymentDialog) {
        RecordPaymentDialog(
            remainingBalance = inv.remainingBalance,
            currency = currency,
            onRecord = { amount, method, note, dateMillis ->
                onRecordPayment(inv, amount, method, note, dateMillis)
                showPaymentDialog = false
            },
            onDismiss = { showPaymentDialog = false }
        )
    }

    if (showDeleteDialog) {
        ConfirmDeleteDialog(
            title = "Delete Invoice",
            message = "Delete invoice ${inv.invoiceNumber} and its payment history?",
            onConfirm = {
                showDeleteDialog = false
                onDelete(inv)
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}
