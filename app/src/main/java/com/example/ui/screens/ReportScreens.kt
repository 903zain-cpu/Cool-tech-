package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.models.CustomerSummary
import com.example.models.DateRangeFilter
import com.example.models.FinancialSummary
import com.example.models.JobStatus
import com.example.models.TransactionRow
import com.example.pdf.InvoicePdfGenerator
import com.example.pdf.ReportPdfGenerator
import com.example.ui.components.CoolCard
import com.example.ui.components.CoolDateField
import com.example.ui.components.CoolPrimaryButton
import com.example.ui.components.CoolSearchBar
import com.example.ui.components.CoolSecondaryButton
import com.example.ui.components.CoolTopBar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.JobStatusBadge
import com.example.ui.components.MetricTile
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.SummaryAmountRow
import com.example.ui.components.TrendLineChart
import com.example.ui.theme.CoolBackground
import com.example.ui.theme.CoolBlueLight
import com.example.ui.theme.CoolBluePrimary
import com.example.ui.theme.CoolDivider
import com.example.ui.theme.CoolError
import com.example.ui.theme.CoolErrorBg
import com.example.ui.theme.CoolPurple
import com.example.ui.theme.CoolPurpleBg
import com.example.ui.theme.CoolSuccess
import com.example.ui.theme.CoolSuccessBg
import com.example.ui.theme.CoolTextPrimary
import com.example.ui.theme.CoolTextSecondary
import com.example.ui.theme.CoolWarning
import com.example.ui.theme.CoolWarningBg
import com.example.utilities.DateRangeUtils
import com.example.utilities.FinancialCalculator
import com.example.utilities.Formatters
import com.example.viewmodels.CoolTechAppData

@Composable
private fun DateRangeSelectorBar(
    selectedFilter: DateRangeFilter,
    customStart: Long,
    customEnd: Long,
    onSelectFilter: (DateRangeFilter) -> Unit,
    onCustomStartChange: (Long) -> Unit,
    onCustomEndChange: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DateRangeFilter.entries.forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onSelectFilter(filter) },
                    label = { Text(filter.displayName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CoolBluePrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
        if (selectedFilter == DateRangeFilter.CUSTOM) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CoolDateField("From", customStart, onCustomStartChange, modifier = Modifier.weight(1f))
                CoolDateField("To", customEnd, onCustomEndChange, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun ReportsDashboardScreen(
    data: CoolTechAppData,
    computeReport: (DateRangeFilter, Long?, Long?) -> Pair<FinancialSummary, List<TransactionRow>>,
    onOpenSalesReport: () -> Unit,
    onOpenExpenseReport: () -> Unit,
    onOpenProfitReport: () -> Unit,
    onOpenCustomerHistory: () -> Unit,
    onExportCsv: (String, android.net.Uri) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val currency = data.currency
    var selectedFilter by remember { mutableStateOf(DateRangeFilter.THIS_MONTH) }
    var customStart by remember { mutableLongStateOf(DateRangeUtils.getBounds(DateRangeFilter.THIS_MONTH).startMillis) }
    var customEnd by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val bounds = remember(selectedFilter, customStart, customEnd) {
        DateRangeUtils.getBounds(selectedFilter, customStart, customEnd)
    }
    val (summary, transactions) = remember(data, selectedFilter, customStart, customEnd) {
        computeReport(selectedFilter, customStart, customEnd)
    }
    val chartPoints = remember(data.invoices, data.expenses, bounds) {
        FinancialCalculator.buildDailyChartPoints(
            invoices = data.invoices.map { it.invoice },
            expenses = data.expenses,
            daysCount = 7,
            endMillis = bounds.endMillis.coerceAtMost(System.currentTimeMillis())
        )
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            onExportCsv("invoices", uri)
        }
    }

    Scaffold(
        containerColor = CoolBackground,
        topBar = {
            CoolTopBar(
                title = "Reports",
                subtitle = bounds.label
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
                DateRangeSelectorBar(
                    selectedFilter = selectedFilter,
                    customStart = customStart,
                    customEnd = customEnd,
                    onSelectFilter = { selectedFilter = it },
                    onCustomStartChange = { customStart = it },
                    onCustomEndChange = { customEnd = it }
                )
            }

            // 2x2 Summary grid matching Design 1 Reports
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            label = "Sales (Invoiced)",
                            value = Formatters.formatCurrency(summary.totalInvoicedSales, currency),
                            icon = Icons.Outlined.Assessment,
                            tint = CoolSuccess,
                            backgroundColor = CoolSuccessBg,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenSalesReport
                        )
                        MetricTile(
                            label = "Expenses",
                            value = Formatters.formatCurrency(summary.totalRecordedExpenses, currency),
                            icon = Icons.Outlined.MoneyOff,
                            tint = CoolError,
                            backgroundColor = CoolErrorBg,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenExpenseReport
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            label = "Profit (Est.)",
                            value = Formatters.formatCurrency(summary.estimatedNetProfit, currency),
                            icon = Icons.Outlined.TrendingUp,
                            tint = CoolPurple,
                            backgroundColor = CoolPurpleBg,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenProfitReport
                        )
                        MetricTile(
                            label = "Cash Received",
                            value = Formatters.formatCurrency(summary.cashReceived, currency),
                            icon = Icons.Outlined.Payments,
                            tint = CoolBluePrimary,
                            backgroundColor = CoolBlueLight,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenSalesReport
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            label = "Outstanding",
                            value = Formatters.formatCurrency(summary.outstandingBalances, currency),
                            icon = Icons.Outlined.AccountBalanceWallet,
                            tint = CoolWarning,
                            backgroundColor = CoolWarningBg,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Jobs (Done/Act.)",
                            value = "${summary.completedJobsCount} / ${summary.pendingJobsCount}",
                            icon = Icons.Outlined.Build,
                            tint = CoolBluePrimary,
                            backgroundColor = CoolBlueLight,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (summary.hasIncompleteCosts) {
                item {
                    CoolCard(backgroundColor = CoolWarningBg, contentPadding = PaddingValues(12.dp)) {
                        Text(
                            "Note: Profit figures are shown as estimates because some invoices/jobs do not have linked expense or estimated cost records.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolWarning
                        )
                    }
                }
            }

            item {
                CoolCard {
                    Text("Sales Trend", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                    Text("Daily invoiced sales ending ${bounds.label}", style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                    Spacer(Modifier.height(10.dp))
                    TrendLineChart(points = chartPoints, lineColor = CoolBluePrimary)
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CoolPrimaryButton(
                        text = "Export PDF",
                        icon = Icons.Outlined.PictureAsPdf,
                        onClick = {
                            try {
                                val file = ReportPdfGenerator.generateReportPdf(
                                    context = context,
                                    title = "Financial Report",
                                    periodLabel = bounds.label,
                                    summary = summary,
                                    transactions = transactions,
                                    settings = data.settings
                                )
                                InvoicePdfGenerator.sharePdf(context, file, "Share Report PDF")
                            } catch (e: Exception) {
                                onMessage("Report export failed: ${e.message}")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    CoolSecondaryButton(
                        text = "Export CSV",
                        icon = Icons.Outlined.TableChart,
                        onClick = {
                            csvLauncher.launch("CoolTech_Invoices_${Formatters.formatFileTimestamp()}.csv")
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Detailed report links
            item {
                CoolCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    ReportLinkRow("Sales & Payment Report", "Invoiced sales vs cash collected", onOpenSalesReport)
                    HorizontalDivider(color = CoolDivider)
                    ReportLinkRow("Expense Report", "Breakdown by expense category", onOpenExpenseReport)
                    HorizontalDivider(color = CoolDivider)
                    ReportLinkRow("Profit Report (Est.)", "Gross & net profit without double counting", onOpenProfitReport)
                    HorizontalDivider(color = CoolDivider)
                    ReportLinkRow("Customer & Job History", "All previous jobs, invoices & spending", onOpenCustomerHistory)
                }
            }

            item {
                CoolCard {
                    Text("Transactions in Period (${transactions.size})", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                    Spacer(Modifier.height(8.dp))
                    if (transactions.isEmpty()) {
                        Text("No payments or expenses in this date range.", style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                    } else {
                        transactions.take(15).forEachIndexed { idx, row ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(row.title, style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${row.subtitle} • ${Formatters.formatDate(row.timestamp)}", style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary, maxLines = 1)
                                }
                                Text(
                                    "${if (row.isIncome) "+" else "-"}${Formatters.formatCurrency(row.amount, currency)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (row.isIncome) CoolSuccess else CoolError
                                )
                            }
                            if (idx < transactions.take(15).lastIndex) HorizontalDivider(color = CoolDivider)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ReportLinkRow(title: String, subtitle: String, onClick: () -> Unit) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = CoolTextSecondary)
        }
    }
}

@Composable
fun SalesReportScreen(
    data: CoolTechAppData,
    computeReport: (DateRangeFilter, Long?, Long?) -> Pair<FinancialSummary, List<TransactionRow>>,
    onBack: () -> Unit,
    onOpenInvoice: (Long) -> Unit
) {
    var filter by remember { mutableStateOf(DateRangeFilter.THIS_MONTH) }
    var customStart by remember { mutableLongStateOf(DateRangeUtils.getBounds(DateRangeFilter.THIS_MONTH).startMillis) }
    var customEnd by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val bounds = remember(filter, customStart, customEnd) { DateRangeUtils.getBounds(filter, customStart, customEnd) }
    val (summary, _) = remember(data, filter, customStart, customEnd) { computeReport(filter, customStart, customEnd) }
    val invoicesInRange = remember(data.invoices, bounds) {
        data.invoices.filter { DateRangeUtils.isInRange(it.invoice.invoiceDate, bounds) }
    }
    val currency = data.currency

    Scaffold(
        containerColor = CoolBackground,
        topBar = { CoolTopBar("Sales Report", bounds.label, onNavigateBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DateRangeSelectorBar(filter, customStart, customEnd, { filter = it }, { customStart = it }, { customEnd = it })
            }
            item {
                CoolCard {
                    SummaryAmountRow("Total Invoiced Sales", Formatters.formatCurrency(summary.totalInvoicedSales, currency), CoolBluePrimary, isBold = true)
                    SummaryAmountRow("Cash Actually Received", Formatters.formatCurrency(summary.cashReceived, currency), CoolSuccess, isBold = true)
                    SummaryAmountRow("Outstanding Balances", Formatters.formatCurrency(summary.outstandingBalances, currency), CoolError, isBold = true)
                }
            }
            if (invoicesInRange.isEmpty()) {
                item { EmptyStateView(Icons.Outlined.Assessment, "No invoices in range", "Select a wider date range to see sales records.") }
            } else {
                items(invoicesInRange, key = { it.invoice.id }) { iw ->
                    val inv = iw.invoice
                    CoolCard(onClick = { onOpenInvoice(inv.id) }, contentPadding = PaddingValues(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${inv.invoiceNumber} • ${inv.customerName}", style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                                Text(Formatters.formatDate(inv.invoiceDate), style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                            }
                            PaymentStatusBadge(inv.paymentStatus)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Billed: ${Formatters.formatCurrency(inv.grandTotal, currency)}", style = MaterialTheme.typography.bodySmall, color = CoolTextPrimary)
                            Text("Paid: ${Formatters.formatCurrency(inv.amountReceived, currency)}", style = MaterialTheme.typography.bodySmall, color = CoolSuccess)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpenseReportScreen(
    data: CoolTechAppData,
    onBack: () -> Unit,
    onOpenExpense: (Long) -> Unit
) {
    var filter by remember { mutableStateOf(DateRangeFilter.THIS_MONTH) }
    var customStart by remember { mutableLongStateOf(DateRangeUtils.getBounds(DateRangeFilter.THIS_MONTH).startMillis) }
    var customEnd by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val bounds = remember(filter, customStart, customEnd) { DateRangeUtils.getBounds(filter, customStart, customEnd) }
    val expensesInRange = remember(data.expenses, bounds) {
        data.expenses.filter { DateRangeUtils.isInRange(it.date, bounds) }
    }
    val byCategory = remember(expensesInRange) {
        expensesInRange.groupBy { it.category }.mapValues { it.value.sumOf { e -> e.amount } }.entries.sortedByDescending { it.value }
    }
    val total = expensesInRange.sumOf { it.amount }
    val currency = data.currency

    Scaffold(
        containerColor = CoolBackground,
        topBar = { CoolTopBar("Expense Report", bounds.label, onNavigateBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DateRangeSelectorBar(filter, customStart, customEnd, { filter = it }, { customStart = it }, { customEnd = it })
            }
            item {
                CoolCard {
                    SummaryAmountRow("Total Recorded Expenses", Formatters.formatCurrency(total, currency), CoolError, isBold = true)
                    Spacer(Modifier.height(8.dp))
                    byCategory.forEach { (cat, sum) ->
                        SummaryAmountRow(cat, Formatters.formatCurrency(sum, currency))
                    }
                }
            }
            if (expensesInRange.isEmpty()) {
                item { EmptyStateView(Icons.Outlined.MoneyOff, "No expenses in range", "Log expenses to analyze business spending.") }
            } else {
                items(expensesInRange, key = { it.id }) { e ->
                    CoolCard(onClick = { onOpenExpense(e.id) }, contentPadding = PaddingValues(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(e.title, style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                                Text("${e.category} • ${Formatters.formatDate(e.date)}", style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                            }
                            Text(Formatters.formatCurrency(e.amount, currency), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = CoolError)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfitReportScreen(
    data: CoolTechAppData,
    computeReport: (DateRangeFilter, Long?, Long?) -> Pair<FinancialSummary, List<TransactionRow>>,
    onBack: () -> Unit
) {
    var filter by remember { mutableStateOf(DateRangeFilter.THIS_MONTH) }
    var customStart by remember { mutableLongStateOf(DateRangeUtils.getBounds(DateRangeFilter.THIS_MONTH).startMillis) }
    var customEnd by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val bounds = remember(filter, customStart, customEnd) { DateRangeUtils.getBounds(filter, customStart, customEnd) }
    val (summary, _) = remember(data, filter, customStart, customEnd) { computeReport(filter, customStart, customEnd) }
    val currency = data.currency

    Scaffold(
        containerColor = CoolBackground,
        topBar = { CoolTopBar("Profit Report (Est.)", bounds.label, onNavigateBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DateRangeSelectorBar(filter, customStart, customEnd, { filter = it }, { customStart = it }, { customEnd = it })
            }
            item {
                CoolCard {
                    Text("Financial Breakdown", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
                    Spacer(Modifier.height(10.dp))
                    SummaryAmountRow("Total Invoiced Sales", Formatters.formatCurrency(summary.totalInvoicedSales, currency))
                    SummaryAmountRow("Recognized Revenue", Formatters.formatCurrency(summary.recognizedRevenue, currency), CoolBluePrimary, isBold = true)
                    SummaryAmountRow("Cash Actually Received", Formatters.formatCurrency(summary.cashReceived, currency), CoolSuccess)
                    SummaryAmountRow("Outstanding Customer Balances", Formatters.formatCurrency(summary.outstandingBalances, currency), CoolWarning)
                    HorizontalDivider(color = CoolDivider, modifier = Modifier.padding(vertical = 8.dp))
                    SummaryAmountRow("Recorded Business Expenses", "- ${Formatters.formatCurrency(summary.totalRecordedExpenses, currency)}", CoolError)
                    SummaryAmountRow("Est. Service & Material Costs*", "- ${Formatters.formatCurrency(summary.estimatedServiceCosts, currency)}", CoolError)
                    HorizontalDivider(color = CoolDivider, modifier = Modifier.padding(vertical = 8.dp))
                    SummaryAmountRow("Estimated Gross Profit", Formatters.formatCurrency(summary.estimatedGrossProfit, currency), CoolTextPrimary, isBold = true)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (summary.estimatedNetProfit >= 0) CoolSuccessBg else CoolErrorBg)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        SummaryAmountRow(
                            "Estimated Net Profit",
                            Formatters.formatCurrency(summary.estimatedNetProfit, currency),
                            if (summary.estimatedNetProfit >= 0) CoolSuccess else CoolError,
                            isBold = true
                        )
                    }
                }
            }
            item {
                CoolCard(backgroundColor = CoolBlueLight, contentPadding = PaddingValues(14.dp)) {
                    Text("How profit is calculated", style = MaterialTheme.typography.titleSmall, color = CoolBluePrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "• Cash Received sums actual payment records only — unpaid invoices are never counted as cash.\n" +
                            "• Estimated Net Profit = Recognized Revenue − Recorded Expenses − Estimated Service/Material Costs.\n" +
                            "• Costs linked to a job via Expenses are excluded from estimated service costs so they are never subtracted twice.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolTextPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun CustomerHistoryScreen(
    data: CoolTechAppData,
    summaries: List<CustomerSummary>,
    onBack: () -> Unit,
    onOpenCustomer: (Long) -> Unit,
    onOpenJob: (Long) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(DateRangeFilter.THIS_YEAR) }
    var customStart by remember { mutableLongStateOf(DateRangeUtils.getBounds(DateRangeFilter.THIS_YEAR).startMillis) }
    var customEnd by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val bounds = remember(filter, customStart, customEnd) { DateRangeUtils.getBounds(filter, customStart, customEnd) }
    val currency = data.currency

    val filteredJobs = remember(data.jobs, search, bounds) {
        data.jobs.filter { jw ->
            val j = jw.job
            DateRangeUtils.isInRange(j.serviceDate, bounds) && (
                search.isBlank() ||
                    j.customerName.contains(search, true) ||
                    j.jobNumber.contains(search, true) ||
                    jw.items.any { it.name.contains(search, true) }
                )
        }
    }

    val filteredCustomers = remember(summaries, search) {
        if (search.isBlank()) summaries else summaries.filter {
            it.customer.name.contains(search, true) || it.customer.phone.contains(search, true)
        }
    }

    Scaffold(
        containerColor = CoolBackground,
        topBar = { CoolTopBar("History", "Customers & completed service records", onNavigateBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CoolSearchBar(search, { search = it }, "Search customer, job #, or service...")
            }
            item {
                DateRangeSelectorBar(filter, customStart, customEnd, { filter = it }, { customStart = it }, { customEnd = it })
            }
            item {
                Text("Customer Spending (${filteredCustomers.size})", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
            }
            if (filteredCustomers.isEmpty()) {
                item { Text("No customer history found.", color = CoolTextSecondary) }
            } else {
                items(filteredCustomers.take(10), key = { "c_${it.customer.id}" }) { cs ->
                    CoolCard(onClick = { onOpenCustomer(cs.customer.id) }, contentPadding = PaddingValues(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(cs.customer.name, style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                                Text("${cs.jobCount} jobs • ${cs.invoiceCount} invoices", style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Spent: ${Formatters.formatCurrency(cs.totalBilled, currency)}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = CoolBluePrimary)
                                if (cs.outstandingBalance > 0.009) {
                                    Text("Due: ${Formatters.formatCurrency(cs.outstandingBalance, currency)}", style = MaterialTheme.typography.labelSmall, color = CoolError)
                                }
                            }
                        }
                    }
                }
            }
            item {
                Text("Job History in Range (${filteredJobs.size})", style = MaterialTheme.typography.titleMedium, color = CoolTextPrimary)
            }
            if (filteredJobs.isEmpty()) {
                item { EmptyStateView(Icons.Outlined.History, "No jobs in this period", "Change the date range or search query to inspect earlier jobs.") }
            } else {
                items(filteredJobs, key = { "j_${it.job.id}" }) { jw ->
                    val j = jw.job
                    CoolCard(onClick = { onOpenJob(j.id) }, contentPadding = PaddingValues(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${j.jobNumber} • ${j.customerName}", style = MaterialTheme.typography.titleSmall, color = CoolTextPrimary)
                                Text(Formatters.formatDate(j.serviceDate), style = MaterialTheme.typography.bodySmall, color = CoolTextSecondary)
                            }
                            JobStatusBadge(j.status)
                        }
                    }
                }
            }
        }
    }
}
