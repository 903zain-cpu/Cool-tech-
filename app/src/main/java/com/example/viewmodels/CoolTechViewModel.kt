package com.example.viewmodels

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.backup.BackupManager
import com.example.backup.BackupSummary
import com.example.database.BusinessSettingsEntity
import com.example.database.CustomerEntity
import com.example.database.ExpenseEntity
import com.example.database.InvoiceEntity
import com.example.database.InvoiceItemEntity
import com.example.database.JobEntity
import com.example.database.JobItemEntity
import com.example.database.PaymentEntity
import com.example.database.ServiceCategoryEntity
import com.example.database.ServiceEntity
import com.example.models.ChartPoint
import com.example.models.CustomerSummary
import com.example.models.DateRangeFilter
import com.example.models.FinancialSummary
import com.example.models.InvoiceWithItems
import com.example.models.JobStatus
import com.example.models.JobWithItems
import com.example.models.PaymentStatus
import com.example.models.TransactionRow
import com.example.repositories.CoolTechRepository
import com.example.utilities.DateRangeUtils
import com.example.utilities.FinancialCalculator
import com.example.utilities.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CoolTechAppData(
    val categories: List<ServiceCategoryEntity> = emptyList(),
    val services: List<ServiceEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val jobs: List<JobWithItems> = emptyList(),
    val invoices: List<InvoiceWithItems> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val settings: BusinessSettingsEntity = BusinessSettingsEntity()
) {
    val currency: String get() = settings.currencySymbol.ifBlank { "Rs." }
}

data class DashboardState(
    val todaySales: Double = 0.0,
    val todayCashReceived: Double = 0.0,
    val todayExpenses: Double = 0.0,
    val todayEstProfit: Double = 0.0,
    val monthSales: Double = 0.0,
    val monthExpenses: Double = 0.0,
    val monthEstProfit: Double = 0.0,
    val totalCustomers: Int = 0,
    val pendingJobs: Int = 0,
    val completedJobs: Int = 0,
    val unpaidBills: Int = 0,
    val recentJobs: List<JobWithItems> = emptyList(),
    val recentTransactions: List<TransactionRow> = emptyList(),
    val chartPoints: List<ChartPoint> = emptyList(),
    val settings: BusinessSettingsEntity = BusinessSettingsEntity()
)

class CoolTechViewModel(
    val repository: CoolTechRepository,
    val backupManager: BackupManager
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>()
    val messages = _messages.asSharedFlow()

    val isLoading = MutableStateFlow(false)

    private val coreA = combine(
        repository.categories,
        repository.services,
        repository.customers,
        repository.settings
    ) { cats, svcs, custs, sets -> CoreA(cats, svcs, custs, sets) }

    private val coreB = combine(
        repository.jobsWithItems,
        repository.invoicesWithItems,
        repository.payments,
        repository.expenses
    ) { jobs, invs, pays, exps -> CoreB(jobs, invs, pays, exps) }

    val appData: StateFlow<CoolTechAppData> = combine(coreA, coreB) { a, b ->
        CoolTechAppData(
            categories = a.categories,
            services = a.services,
            customers = a.customers,
            jobs = b.jobs,
            invoices = b.invoices,
            payments = b.payments,
            expenses = b.expenses,
            settings = a.settings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CoolTechAppData()
    )

    val dashboardState: StateFlow<DashboardState> = appData.combine(MutableStateFlow(Unit)) { data, _ ->
        computeDashboard(data)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardState()
    )

    val customerSummaries: StateFlow<List<CustomerSummary>> = appData.combine(MutableStateFlow(Unit)) { data, _ ->
        data.customers.map { c ->
            val custJobs = data.jobs.map { it.job }.filter { it.customerId == c.id }
            val custInvoices = data.invoices.map { it.invoice }.filter { it.customerId == c.id }
            val invoicedJobIds = custInvoices.mapNotNull { it.jobId }.toSet()
            val nonInvoicedJobs = custJobs.filter { it.id !in invoicedJobIds && it.status != JobStatus.CANCELLED.name }
            val totalBilled = custInvoices.sumOf { it.grandTotal } + nonInvoicedJobs.sumOf { it.totalAmount }
            val totalPaid = data.payments.filter { it.customerId == c.id }.sumOf { it.amount }
                .ifZero { custInvoices.sumOf { it.amountReceived } + nonInvoicedJobs.sumOf { it.amountPaid } }
            val outstanding = custInvoices.sumOf { it.remainingBalance.coerceAtLeast(0.0) } +
                nonInvoicedJobs.sumOf { it.remainingBalance.coerceAtLeast(0.0) }
            CustomerSummary(
                customer = c,
                jobCount = custJobs.size,
                invoiceCount = custInvoices.size,
                totalBilled = totalBilled,
                totalPaid = totalPaid,
                outstandingBalance = outstanding
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private fun Double.ifZero(fallback: () -> Double): Double = if (this <= 0.004) fallback() else this

    private fun computeDashboard(data: CoolTechAppData): DashboardState {
        val now = System.currentTimeMillis()
        val todayBounds = DateRangeUtils.getBounds(DateRangeFilter.TODAY, nowMillis = now)
        val monthBounds = DateRangeUtils.getBounds(DateRangeFilter.THIS_MONTH, nowMillis = now)

        val allJobs = data.jobs.map { it.job }
        val jobItemsMap = data.jobs.associate { it.job.id to it.items }
        val allInvoices = data.invoices.map { it.invoice }
        val invoiceItemsMap = data.invoices.associate { it.invoice.id to it.items }

        val todaySummary = FinancialCalculator.computeSummary(
            invoicesInRange = allInvoices.filter { DateRangeUtils.isInRange(it.invoiceDate, todayBounds) },
            invoiceItemsByInvoiceId = invoiceItemsMap,
            jobsInRange = allJobs.filter { DateRangeUtils.isInRange(it.serviceDate, todayBounds) },
            jobItemsByJobId = jobItemsMap,
            paymentsInRange = data.payments.filter { DateRangeUtils.isInRange(it.paymentDate, todayBounds) },
            expensesInRange = data.expenses.filter { DateRangeUtils.isInRange(it.date, todayBounds) },
            allExpenses = data.expenses,
            allInvoices = allInvoices
        )

        val monthSummary = FinancialCalculator.computeSummary(
            invoicesInRange = allInvoices.filter { DateRangeUtils.isInRange(it.invoiceDate, monthBounds) },
            invoiceItemsByInvoiceId = invoiceItemsMap,
            jobsInRange = allJobs.filter { DateRangeUtils.isInRange(it.serviceDate, monthBounds) },
            jobItemsByJobId = jobItemsMap,
            paymentsInRange = data.payments.filter { DateRangeUtils.isInRange(it.paymentDate, monthBounds) },
            expensesInRange = data.expenses.filter { DateRangeUtils.isInRange(it.date, monthBounds) },
            allExpenses = data.expenses,
            allInvoices = allInvoices
        )

        val pendingTotal = allJobs.count {
            it.status == JobStatus.PENDING.name ||
                it.status == JobStatus.SCHEDULED.name ||
                it.status == JobStatus.IN_PROGRESS.name
        }
        val completedTotal = allJobs.count { it.status == JobStatus.COMPLETED.name }
        val unpaidBillsTotal = allInvoices.count {
            it.remainingBalance > 0.009 && it.paymentStatus != PaymentStatus.PAID.name
        }

        val transactions = buildTransactionsList(data, null).take(6)
        val chartPoints = FinancialCalculator.buildDailyChartPoints(
            invoices = allInvoices,
            expenses = data.expenses,
            daysCount = 7,
            endMillis = now
        )

        return DashboardState(
            todaySales = todaySummary.totalInvoicedSales,
            todayCashReceived = todaySummary.cashReceived,
            todayExpenses = todaySummary.totalRecordedExpenses,
            todayEstProfit = todaySummary.estimatedNetProfit,
            monthSales = monthSummary.totalInvoicedSales,
            monthExpenses = monthSummary.totalRecordedExpenses,
            monthEstProfit = monthSummary.estimatedNetProfit,
            totalCustomers = data.customers.size,
            pendingJobs = pendingTotal,
            completedJobs = completedTotal,
            unpaidBills = unpaidBillsTotal,
            recentJobs = data.jobs.take(5),
            recentTransactions = transactions,
            chartPoints = chartPoints,
            settings = data.settings
        )
    }

    fun computeReportSummary(
        data: CoolTechAppData,
        filter: DateRangeFilter,
        customStart: Long? = null,
        customEnd: Long? = null
    ): Pair<FinancialSummary, List<TransactionRow>> {
        val bounds = DateRangeUtils.getBounds(filter, customStart, customEnd)
        val allJobs = data.jobs.map { it.job }
        val jobItemsMap = data.jobs.associate { it.job.id to it.items }
        val allInvoices = data.invoices.map { it.invoice }
        val invoiceItemsMap = data.invoices.associate { it.invoice.id to it.items }

        val summary = FinancialCalculator.computeSummary(
            invoicesInRange = allInvoices.filter { DateRangeUtils.isInRange(it.invoiceDate, bounds) },
            invoiceItemsByInvoiceId = invoiceItemsMap,
            jobsInRange = allJobs.filter { DateRangeUtils.isInRange(it.serviceDate, bounds) },
            jobItemsByJobId = jobItemsMap,
            paymentsInRange = data.payments.filter { DateRangeUtils.isInRange(it.paymentDate, bounds) },
            expensesInRange = data.expenses.filter { DateRangeUtils.isInRange(it.date, bounds) },
            allExpenses = data.expenses,
            allInvoices = allInvoices
        )
        val tx = buildTransactionsList(data, bounds)
        return summary to tx
    }

    private fun buildTransactionsList(
        data: CoolTechAppData,
        bounds: com.example.utilities.DateRangeBounds?
    ): List<TransactionRow> {
        val rows = mutableListOf<TransactionRow>()
        val invoiceMap = data.invoices.associate { it.invoice.id to it.invoice }
        val customerMap = data.customers.associate { it.id to it.name }

        data.payments.forEach { p ->
            if (bounds == null || DateRangeUtils.isInRange(p.paymentDate, bounds)) {
                val inv = p.invoiceId?.let { invoiceMap[it] }
                val title = inv?.let { "Payment • ${it.invoiceNumber}" } ?: "Customer Payment"
                val who = inv?.customerName ?: p.customerId?.let { customerMap[it] } ?: p.method
                rows.add(
                    TransactionRow(
                        id = "pay_${p.id}",
                        title = title,
                        subtitle = "$who • ${p.method}",
                        amount = p.amount,
                        timestamp = p.paymentDate,
                        isIncome = true,
                        badgeText = "Received"
                    )
                )
            }
        }
        data.expenses.forEach { e ->
            if (bounds == null || DateRangeUtils.isInRange(e.date, bounds)) {
                rows.add(
                    TransactionRow(
                        id = "exp_${e.id}",
                        title = e.title,
                        subtitle = e.category + (e.relatedJobNumber?.let { " • $it" } ?: ""),
                        amount = e.amount,
                        timestamp = e.date,
                        isIncome = false,
                        badgeText = "Expense"
                    )
                )
            }
        }
        return rows.sortedByDescending { it.timestamp }
    }

    fun emitMessage(msg: String) {
        viewModelScope.launch { _messages.emit(msg) }
    }

    // --- Categories ---
    fun addCategory(name: String) {
        if (name.isBlank()) {
            emitMessage("Please enter a category name.")
            return
        }
        viewModelScope.launch {
            repository.addCategory(name)
            emitMessage("Category added.")
        }
    }

    fun renameCategory(category: ServiceCategoryEntity, newName: String) {
        if (newName.isBlank()) {
            emitMessage("Category name cannot be empty.")
            return
        }
        viewModelScope.launch {
            repository.renameCategory(category, newName)
            emitMessage("Category updated.")
        }
    }

    fun deleteCategory(category: ServiceCategoryEntity) {
        viewModelScope.launch {
            repository.deleteCategory(category)
            emitMessage("Category deleted.")
        }
    }

    // --- Services ---
    fun saveService(service: ServiceEntity, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveService(service)
            emitMessage(if (service.id == 0L) "Service added." else "Service updated.")
            onDone(id)
        }
    }

    fun toggleServiceActive(service: ServiceEntity) {
        viewModelScope.launch {
            repository.toggleServiceActive(service)
            emitMessage(if (service.isActive) "Service deactivated." else "Service activated.")
        }
    }

    fun deleteService(service: ServiceEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteService(service)
            emitMessage("Service deleted.")
            onDone()
        }
    }

    // --- Customers ---
    fun saveCustomer(customer: CustomerEntity, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveCustomer(customer)
            emitMessage(if (customer.id == 0L) "Customer added." else "Customer updated.")
            onDone(id)
        }
    }

    fun deleteCustomer(customer: CustomerEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            emitMessage("Customer deleted.")
            onDone()
        }
    }

    // --- Jobs ---
    fun saveJob(job: JobEntity, items: List<JobItemEntity>, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveJob(job, items)
            emitMessage(if (job.id == 0L) "Job created." else "Job updated.")
            onDone(id)
        }
    }

    fun updateJobStatus(job: JobEntity, newStatus: JobStatus) {
        viewModelScope.launch {
            repository.updateJobStatus(job, newStatus.name)
            emitMessage("Status updated to ${newStatus.displayName}.")
        }
    }

    fun deleteJob(job: JobEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteJob(job)
            emitMessage("Job deleted.")
            onDone()
        }
    }

    // --- Invoices & Payments ---
    fun saveInvoice(
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity>,
        initialPaymentMethod: String,
        onDone: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val id = repository.saveInvoice(invoice, items, initialPaymentMethod)
            emitMessage(if (invoice.id == 0L) "Invoice saved." else "Invoice updated.")
            onDone(id)
        }
    }

    fun recordPayment(invoice: InvoiceEntity, amount: Double, method: String, note: String, paymentDate: Long) {
        viewModelScope.launch {
            repository.recordPayment(invoice, amount, method, note, paymentDate)
            emitMessage("Payment of ${Formatters.formatCurrency(amount, appData.value.currency)} recorded.")
        }
    }

    fun deleteInvoice(invoice: InvoiceEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteInvoice(invoice)
            emitMessage("Invoice deleted.")
            onDone()
        }
    }

    // --- Expenses ---
    fun saveExpense(expense: ExpenseEntity, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveExpense(expense)
            emitMessage(if (expense.id == 0L) "Expense saved." else "Expense updated.")
            onDone(id)
        }
    }

    fun deleteExpense(expense: ExpenseEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            emitMessage("Expense deleted.")
            onDone()
        }
    }

    // --- Settings ---
    fun saveSettings(settings: BusinessSettingsEntity, message: String = "Settings saved.") {
        viewModelScope.launch {
            repository.saveSettings(settings)
            emitMessage(message)
        }
    }

    // --- Backup & Export ---
    fun writeBackupToUri(context: Context, uri: Uri, onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            isLoading.value = true
            try {
                val json = backupManager.exportFullBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open selected file for writing.")
                }
                emitMessage("Backup exported successfully.")
                onComplete(true, "Backup saved successfully.")
            } catch (e: Exception) {
                val msg = "Backup failed: ${e.message}"
                emitMessage(msg)
                onComplete(false, msg)
            } finally {
                isLoading.value = false
            }
        }
    }

    fun validateBackupFromUri(context: Context, uri: Uri, onResult: (Result<Pair<String, BackupSummary>>) -> Unit) {
        viewModelScope.launch {
            isLoading.value = true
            try {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("Could not read backup file.")
                }
                val summary = backupManager.validateBackupJson(raw)
                if (summary.isSuccess) {
                    onResult(Result.success(raw to summary.getOrThrow()))
                } else {
                    onResult(Result.failure(summary.exceptionOrNull() ?: IllegalArgumentException("Invalid backup")))
                }
            } catch (e: Exception) {
                onResult(Result.failure(e))
            } finally {
                isLoading.value = false
            }
        }
    }

    fun restoreBackupFromJson(rawJson: String, onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            isLoading.value = true
            try {
                val result = backupManager.restoreFromJson(rawJson)
                if (result.isSuccess) {
                    val s = result.getOrThrow()
                    val msg = "Restored ${s.customersCount} customers, ${s.jobsCount} jobs, ${s.invoicesCount} invoices & ${s.expensesCount} expenses."
                    emitMessage("Backup restored successfully.")
                    onComplete(true, msg)
                } else {
                    val msg = result.exceptionOrNull()?.message ?: "Restore failed."
                    emitMessage(msg)
                    onComplete(false, msg)
                }
            } finally {
                isLoading.value = false
            }
        }
    }

    fun exportCsvToUri(context: Context, uri: Uri, type: String, onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            isLoading.value = true
            try {
                val csv = when (type) {
                    "customers" -> backupManager.exportCustomersCsv()
                    "jobs" -> backupManager.exportJobsCsv()
                    "invoices" -> backupManager.exportInvoicesCsv()
                    "expenses" -> backupManager.exportExpensesCsv()
                    else -> ""
                }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open file for writing.")
                }
                emitMessage("${type.replaceFirstChar { it.uppercase() }} exported to CSV.")
                onComplete(true, "${type.replaceFirstChar { it.uppercase() }} CSV exported.")
            } catch (e: Exception) {
                val msg = "CSV export failed: ${e.message}"
                emitMessage(msg)
                onComplete(false, msg)
            } finally {
                isLoading.value = false
            }
        }
    }

    private data class CoreA(
        val categories: List<ServiceCategoryEntity>,
        val services: List<ServiceEntity>,
        val customers: List<CustomerEntity>,
        val settings: BusinessSettingsEntity
    )

    private data class CoreB(
        val jobs: List<JobWithItems>,
        val invoices: List<InvoiceWithItems>,
        val payments: List<PaymentEntity>,
        val expenses: List<ExpenseEntity>
    )

    class Factory(
        private val repository: CoolTechRepository,
        private val backupManager: BackupManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CoolTechViewModel(repository, backupManager) as T
        }
    }
}
