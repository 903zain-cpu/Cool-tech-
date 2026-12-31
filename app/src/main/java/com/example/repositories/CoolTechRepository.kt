package com.example.repositories

import androidx.room.withTransaction
import com.example.database.BusinessSettingsEntity
import com.example.database.CoolTechDatabase
import com.example.database.CustomerEntity
import com.example.database.ExpenseEntity
import com.example.database.InvoiceEntity
import com.example.database.InvoiceItemEntity
import com.example.database.JobEntity
import com.example.database.JobItemEntity
import com.example.database.PaymentEntity
import com.example.database.ServiceCategoryEntity
import com.example.database.ServiceEntity
import com.example.models.InvoiceWithItems
import com.example.models.JobWithItems
import com.example.models.PaymentStatus
import com.example.utilities.FinancialCalculator
import com.example.utilities.Formatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CoolTechRepository(private val db: CoolTechDatabase) {

    private val categoryDao = db.serviceCategoryDao()
    private val serviceDao = db.serviceDao()
    private val customerDao = db.customerDao()
    private val jobDao = db.jobDao()
    private val invoiceDao = db.invoiceDao()
    private val paymentDao = db.paymentDao()
    private val expenseDao = db.expenseDao()
    private val settingsDao = db.businessSettingsDao()

    val categories: Flow<List<ServiceCategoryEntity>> = categoryDao.getAll()
    val services: Flow<List<ServiceEntity>> = serviceDao.getAll()
    val customers: Flow<List<CustomerEntity>> = customerDao.getAll()
    val jobs: Flow<List<JobEntity>> = jobDao.getAll()
    val jobsWithItems: Flow<List<JobWithItems>> = jobDao.getAllWithItems()
    val jobItems: Flow<List<JobItemEntity>> = jobDao.getAllItems()
    val invoices: Flow<List<InvoiceEntity>> = invoiceDao.getAll()
    val invoicesWithItems: Flow<List<InvoiceWithItems>> = invoiceDao.getAllWithItems()
    val invoiceItems: Flow<List<InvoiceItemEntity>> = invoiceDao.getAllItems()
    val payments: Flow<List<PaymentEntity>> = paymentDao.getAll()
    val expenses: Flow<List<ExpenseEntity>> = expenseDao.getAll()
    val settings: Flow<BusinessSettingsEntity> = settingsDao.observe().map { it ?: BusinessSettingsEntity() }

    // --- Categories ---
    suspend fun addCategory(name: String): Long {
        val current = categoryDao.getAllOnce()
        return categoryDao.insert(
            ServiceCategoryEntity(
                name = name.trim(),
                isDefault = false,
                sortOrder = (current.maxOfOrNull { it.sortOrder } ?: 0) + 1
            )
        )
    }

    suspend fun renameCategory(category: ServiceCategoryEntity, newName: String) {
        val clean = newName.trim()
        db.withTransaction {
            categoryDao.update(category.copy(name = clean))
            serviceDao.updateCategoryName(category.id, clean)
        }
    }

    suspend fun deleteCategory(category: ServiceCategoryEntity) {
        categoryDao.delete(category)
    }

    // --- Services ---
    suspend fun getServiceById(id: Long): ServiceEntity? = serviceDao.getById(id)

    suspend fun saveService(service: ServiceEntity): Long {
        return serviceDao.insert(service.copy(name = service.name.trim(), description = service.description.trim()))
    }

    suspend fun toggleServiceActive(service: ServiceEntity) {
        serviceDao.update(service.copy(isActive = !service.isActive))
    }

    suspend fun deleteService(service: ServiceEntity) {
        serviceDao.delete(service)
    }

    // --- Customers ---
    fun observeCustomer(id: Long): Flow<CustomerEntity?> = customerDao.observeById(id)

    suspend fun getCustomerById(id: Long): CustomerEntity? = customerDao.getById(id)

    suspend fun saveCustomer(customer: CustomerEntity): Long {
        return customerDao.insert(
            customer.copy(
                name = customer.name.trim(),
                phone = customer.phone.trim(),
                whatsapp = customer.whatsapp.trim(),
                address = customer.address.trim(),
                notes = customer.notes.trim()
            )
        )
    }

    suspend fun deleteCustomer(customer: CustomerEntity) {
        customerDao.delete(customer)
    }

    // --- Jobs ---
    fun observeJobWithItems(id: Long): Flow<JobWithItems?> = jobDao.observeWithItems(id)

    suspend fun getJobWithItems(id: Long): JobWithItems? = jobDao.getWithItems(id)

    suspend fun generateNextJobNumber(): String {
        val s = settingsDao.getOnce() ?: BusinessSettingsEntity()
        var num = s.nextJobNumber
        var candidate = Formatters.formatDocNumber(s.jobPrefix, num)
        while (jobDao.countByNumber(candidate) > 0) {
            num++
            candidate = Formatters.formatDocNumber(s.jobPrefix, num)
        }
        return candidate
    }

    suspend fun saveJob(job: JobEntity, items: List<JobItemEntity>): Long {
        return db.withTransaction {
            val isNew = job.id == 0L
            val settings = settingsDao.getOnce() ?: BusinessSettingsEntity()
            val finalNumber = if (isNew) {
                var num = settings.nextJobNumber
                var candidate = job.jobNumber.ifBlank { Formatters.formatDocNumber(settings.jobPrefix, num) }
                while (jobDao.countByNumber(candidate) > 0) {
                    num++
                    candidate = Formatters.formatDocNumber(settings.jobPrefix, num)
                }
                settingsDao.upsert(settings.copy(nextJobNumber = num + 1, updatedAt = System.currentTimeMillis()))
                candidate
            } else {
                job.jobNumber
            }

            val lineTotals = items.map { it.lineTotal }
            val totals = FinancialCalculator.calculateJobTotals(
                lineTotals = lineTotals,
                labourCharges = job.labourCharges,
                partsCharges = job.partsCharges,
                discount = job.discount,
                amountPaid = job.amountPaid
            )

            val savedJobId = jobDao.insertJob(
                job.copy(
                    jobNumber = finalNumber,
                    totalAmount = totals.grandTotal,
                    remainingBalance = totals.remainingBalance,
                    updatedAt = System.currentTimeMillis()
                )
            )
            if (!isNew) {
                jobDao.deleteItemsByJobId(savedJobId)
            }
            if (items.isNotEmpty()) {
                jobDao.insertItems(items.map { it.copy(id = 0, jobId = savedJobId) })
            }
            savedJobId
        }
    }

    suspend fun updateJobStatus(job: JobEntity, newStatus: String) {
        jobDao.updateJob(job.copy(status = newStatus, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteJob(job: JobEntity) {
        jobDao.deleteJob(job)
    }

    // --- Invoices & Payments ---
    fun observeInvoiceWithItems(id: Long): Flow<InvoiceWithItems?> = invoiceDao.observeWithItems(id)

    suspend fun getInvoiceWithItems(id: Long): InvoiceWithItems? = invoiceDao.getWithItems(id)

    suspend fun generateNextInvoiceNumber(): String {
        val s = settingsDao.getOnce() ?: BusinessSettingsEntity()
        var num = s.nextInvoiceNumber
        var candidate = Formatters.formatDocNumber(s.invoicePrefix, num)
        while (invoiceDao.countByNumber(candidate) > 0) {
            num++
            candidate = Formatters.formatDocNumber(s.invoicePrefix, num)
        }
        return candidate
    }

    suspend fun saveInvoice(
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity>,
        initialPaymentMethod: String = "Cash"
    ): Long {
        return db.withTransaction {
            val isNew = invoice.id == 0L
            val settings = settingsDao.getOnce() ?: BusinessSettingsEntity()
            val finalNumber = if (isNew) {
                var num = settings.nextInvoiceNumber
                var candidate = invoice.invoiceNumber.ifBlank { Formatters.formatDocNumber(settings.invoicePrefix, num) }
                while (invoiceDao.countByNumber(candidate) > 0) {
                    num++
                    candidate = Formatters.formatDocNumber(settings.invoicePrefix, num)
                }
                settingsDao.upsert(settings.copy(nextInvoiceNumber = num + 1, updatedAt = System.currentTimeMillis()))
                candidate
            } else {
                invoice.invoiceNumber
            }

            val lineTotals = items.map { it.lineTotal }
            val existingPaid = if (isNew) {
                invoice.amountReceived.coerceAtLeast(0.0)
            } else {
                paymentDao.getByInvoiceId(invoice.id).sumOf { it.amount }
            }

            val totals = FinancialCalculator.calculateInvoiceTotals(
                lineTotals = lineTotals,
                labourCharges = invoice.labourCharges,
                partsCharges = invoice.partsCharges,
                additionalCharges = invoice.additionalCharges,
                discount = invoice.discount,
                amountPaid = existingPaid
            )

            val savedInvoiceId = invoiceDao.insertInvoice(
                invoice.copy(
                    invoiceNumber = finalNumber,
                    subtotal = totals.subtotal,
                    grandTotal = totals.grandTotal,
                    amountReceived = existingPaid,
                    remainingBalance = totals.remainingBalance,
                    paymentStatus = totals.paymentStatus.name,
                    updatedAt = System.currentTimeMillis()
                )
            )
            if (!isNew) {
                invoiceDao.deleteItemsByInvoiceId(savedInvoiceId)
            }
            if (items.isNotEmpty()) {
                invoiceDao.insertItems(items.map { it.copy(id = 0, invoiceId = savedInvoiceId) })
            }

            // Record initial payment as a real PaymentEntity so cash reports stay strictly accurate
            if (isNew && existingPaid > 0.0) {
                paymentDao.insert(
                    PaymentEntity(
                        invoiceId = savedInvoiceId,
                        jobId = invoice.jobId,
                        customerId = invoice.customerId,
                        amount = existingPaid,
                        paymentDate = invoice.invoiceDate,
                        method = initialPaymentMethod,
                        note = "Initial payment on $finalNumber"
                    )
                )
            }

            // Sync linked job balance if attached
            if (invoice.jobId != null) {
                jobDao.getWithItems(invoice.jobId)?.job?.let { linkedJob ->
                    jobDao.updateJob(
                        linkedJob.copy(
                            amountPaid = existingPaid,
                            remainingBalance = totals.remainingBalance,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
            savedInvoiceId
        }
    }

    suspend fun recordPayment(
        invoice: InvoiceEntity,
        amount: Double,
        method: String,
        note: String,
        paymentDate: Long = System.currentTimeMillis()
    ) {
        if (amount <= 0.0) return
        db.withTransaction {
            paymentDao.insert(
                PaymentEntity(
                    invoiceId = invoice.id,
                    jobId = invoice.jobId,
                    customerId = invoice.customerId,
                    amount = amount,
                    paymentDate = paymentDate,
                    method = method,
                    note = note.trim()
                )
            )
            val totalPaid = paymentDao.getByInvoiceId(invoice.id).sumOf { it.amount }
            val remaining = (invoice.grandTotal - totalPaid).coerceAtLeast(0.0)
            val status = when {
                totalPaid <= 0.004 && invoice.grandTotal > 0.004 -> PaymentStatus.UNPAID
                remaining <= 0.009 -> PaymentStatus.PAID
                else -> PaymentStatus.PARTIALLY_PAID
            }
            invoiceDao.updateInvoice(
                invoice.copy(
                    amountReceived = totalPaid,
                    remainingBalance = remaining,
                    paymentStatus = status.name,
                    updatedAt = System.currentTimeMillis()
                )
            )
            if (invoice.jobId != null) {
                jobDao.getWithItems(invoice.jobId)?.job?.let { linkedJob ->
                    jobDao.updateJob(
                        linkedJob.copy(
                            amountPaid = totalPaid,
                            remainingBalance = remaining,
                            paymentMethod = method,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }

    suspend fun deleteInvoice(invoice: InvoiceEntity) {
        invoiceDao.deleteInvoice(invoice)
    }

    // --- Expenses ---
    suspend fun getExpenseById(id: Long): ExpenseEntity? = expenseDao.getById(id)

    suspend fun saveExpense(expense: ExpenseEntity): Long {
        return expenseDao.insert(expense.copy(title = expense.title.trim(), description = expense.description.trim()))
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        expenseDao.delete(expense)
    }

    // --- Settings ---
    suspend fun getSettingsOnce(): BusinessSettingsEntity = settingsDao.getOnce() ?: BusinessSettingsEntity()

    suspend fun saveSettings(settings: BusinessSettingsEntity) {
        settingsDao.upsert(settings.copy(id = 1, updatedAt = System.currentTimeMillis()))
    }
}
