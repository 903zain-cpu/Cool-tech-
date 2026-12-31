package com.example.backup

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
import com.example.utilities.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupSummary(
    val formatVersion: Int,
    val appName: String,
    val exportedAt: Long,
    val categoriesCount: Int,
    val servicesCount: Int,
    val customersCount: Int,
    val jobsCount: Int,
    val invoicesCount: Int,
    val paymentsCount: Int,
    val expensesCount: Int
)

/**
 * Versioned JSON backup/restore engine + CSV exporters for Cool Tech.
 * Schema formatVersion = 1. Forward-compatible: optional keys use opt*() defaults
 * so older backups restore cleanly in future versions.
 */
class BackupManager(private val db: CoolTechDatabase) {

    companion object {
        const val FORMAT_VERSION = 1
        const val BACKUP_APP_ID = "pk.cooltech.app"
    }

    suspend fun exportFullBackupJson(): String = withContext(Dispatchers.IO) {
        val categories = db.serviceCategoryDao().getAllOnce()
        val services = db.serviceDao().getAllOnce()
        val customers = db.customerDao().getAllOnce()
        val jobs = db.jobDao().getAllOnce()
        val jobItems = db.jobDao().getAllItemsOnce()
        val invoices = db.invoiceDao().getAllOnce()
        val invoiceItems = db.invoiceDao().getAllItemsOnce()
        val payments = db.paymentDao().getAllOnce()
        val expenses = db.expenseDao().getAllOnce()
        val settings = db.businessSettingsDao().getOnce() ?: BusinessSettingsEntity()

        val root = JSONObject().apply {
            put("appId", BACKUP_APP_ID)
            put("appName", "Cool Tech")
            put("formatVersion", FORMAT_VERSION)
            put("exportedAt", System.currentTimeMillis())

            put("settings", JSONObject().apply {
                put("businessName", settings.businessName)
                put("tagline", settings.tagline)
                put("phone", settings.phone)
                put("whatsapp", settings.whatsapp)
                put("address", settings.address)
                put("logoUri", settings.logoUri)
                put("invoiceFooter", settings.invoiceFooter)
                put("currencyCode", settings.currencyCode)
                put("currencySymbol", settings.currencySymbol)
                put("invoicePrefix", settings.invoicePrefix)
                put("jobPrefix", settings.jobPrefix)
                put("nextInvoiceNumber", settings.nextInvoiceNumber)
                put("nextJobNumber", settings.nextJobNumber)
                put("pdfShowLogo", settings.pdfShowLogo)
                put("pdfShowTagline", settings.pdfShowTagline)
                put("pdfShowPhone", settings.pdfShowPhone)
                put("pdfShowAddress", settings.pdfShowAddress)
                put("pdfAccentColorHex", settings.pdfAccentColorHex)
                put("updatedAt", settings.updatedAt)
            })

            put("categories", JSONArray().apply {
                categories.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("isDefault", c.isDefault)
                        put("sortOrder", c.sortOrder)
                        put("createdAt", c.createdAt)
                    })
                }
            })

            put("services", JSONArray().apply {
                services.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("categoryId", s.categoryId ?: JSONObject.NULL)
                        put("categoryName", s.categoryName)
                        put("name", s.name)
                        put("description", s.description)
                        put("defaultPricePkr", s.defaultPricePkr)
                        put("estimatedCostPkr", s.estimatedCostPkr)
                        put("isActive", s.isActive)
                        put("createdAt", s.createdAt)
                    })
                }
            })

            put("customers", JSONArray().apply {
                customers.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("phone", c.phone)
                        put("whatsapp", c.whatsapp)
                        put("address", c.address)
                        put("notes", c.notes)
                        put("createdAt", c.createdAt)
                    })
                }
            })

            put("jobs", JSONArray().apply {
                jobs.forEach { j ->
                    put(JSONObject().apply {
                        put("id", j.id)
                        put("jobNumber", j.jobNumber)
                        put("customerId", j.customerId ?: JSONObject.NULL)
                        put("customerName", j.customerName)
                        put("customerPhone", j.customerPhone)
                        put("customerAddress", j.customerAddress)
                        put("serviceDate", j.serviceDate)
                        put("description", j.description)
                        put("technician", j.technician)
                        put("labourCharges", j.labourCharges)
                        put("partsCharges", j.partsCharges)
                        put("discount", j.discount)
                        put("totalAmount", j.totalAmount)
                        put("amountPaid", j.amountPaid)
                        put("remainingBalance", j.remainingBalance)
                        put("paymentMethod", j.paymentMethod)
                        put("status", j.status)
                        put("notes", j.notes)
                        put("createdAt", j.createdAt)
                        put("updatedAt", j.updatedAt)
                    })
                }
            })

            put("jobItems", JSONArray().apply {
                jobItems.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("jobId", item.jobId)
                        put("serviceId", item.serviceId ?: JSONObject.NULL)
                        put("name", item.name)
                        put("itemType", item.itemType)
                        put("quantity", item.quantity)
                        put("unitPrice", item.unitPrice)
                        put("estimatedCost", item.estimatedCost)
                        put("lineTotal", item.lineTotal)
                    })
                }
            })

            put("invoices", JSONArray().apply {
                invoices.forEach { inv ->
                    put(JSONObject().apply {
                        put("id", inv.id)
                        put("invoiceNumber", inv.invoiceNumber)
                        put("jobId", inv.jobId ?: JSONObject.NULL)
                        put("customerId", inv.customerId ?: JSONObject.NULL)
                        put("customerName", inv.customerName)
                        put("customerPhone", inv.customerPhone)
                        put("customerAddress", inv.customerAddress)
                        put("invoiceDate", inv.invoiceDate)
                        put("subtotal", inv.subtotal)
                        put("labourCharges", inv.labourCharges)
                        put("partsCharges", inv.partsCharges)
                        put("additionalCharges", inv.additionalCharges)
                        put("discount", inv.discount)
                        put("grandTotal", inv.grandTotal)
                        put("amountReceived", inv.amountReceived)
                        put("remainingBalance", inv.remainingBalance)
                        put("paymentStatus", inv.paymentStatus)
                        put("notes", inv.notes)
                        put("createdAt", inv.createdAt)
                        put("updatedAt", inv.updatedAt)
                    })
                }
            })

            put("invoiceItems", JSONArray().apply {
                invoiceItems.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("invoiceId", item.invoiceId)
                        put("serviceId", item.serviceId ?: JSONObject.NULL)
                        put("description", item.description)
                        put("quantity", item.quantity)
                        put("unitPrice", item.unitPrice)
                        put("estimatedCost", item.estimatedCost)
                        put("lineTotal", item.lineTotal)
                    })
                }
            })

            put("payments", JSONArray().apply {
                payments.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("invoiceId", p.invoiceId ?: JSONObject.NULL)
                        put("jobId", p.jobId ?: JSONObject.NULL)
                        put("customerId", p.customerId ?: JSONObject.NULL)
                        put("amount", p.amount)
                        put("paymentDate", p.paymentDate)
                        put("method", p.method)
                        put("note", p.note)
                        put("createdAt", p.createdAt)
                    })
                }
            })

            put("expenses", JSONArray().apply {
                expenses.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("title", e.title)
                        put("category", e.category)
                        put("amount", e.amount)
                        put("date", e.date)
                        put("description", e.description)
                        put("relatedJobId", e.relatedJobId ?: JSONObject.NULL)
                        put("relatedJobNumber", e.relatedJobNumber ?: JSONObject.NULL)
                        put("createdAt", e.createdAt)
                    })
                }
            })
        }
        root.toString(2)
    }

    fun validateBackupJson(rawJson: String): Result<BackupSummary> {
        return try {
            val root = JSONObject(rawJson)
            val appId = root.optString("appId", "")
            val formatVersion = root.optInt("formatVersion", 0)
            if (appId != BACKUP_APP_ID || formatVersion < 1) {
                return Result.failure(IllegalArgumentException("This file is not a valid Cool Tech backup."))
            }
            if (!root.has("customers") || !root.has("jobs") || !root.has("invoices") || !root.has("expenses")) {
                return Result.failure(IllegalArgumentException("Backup file is missing required data sections."))
            }
            Result.success(
                BackupSummary(
                    formatVersion = formatVersion,
                    appName = root.optString("appName", "Cool Tech"),
                    exportedAt = root.optLong("exportedAt", 0L),
                    categoriesCount = root.optJSONArray("categories")?.length() ?: 0,
                    servicesCount = root.optJSONArray("services")?.length() ?: 0,
                    customersCount = root.optJSONArray("customers")?.length() ?: 0,
                    jobsCount = root.optJSONArray("jobs")?.length() ?: 0,
                    invoicesCount = root.optJSONArray("invoices")?.length() ?: 0,
                    paymentsCount = root.optJSONArray("payments")?.length() ?: 0,
                    expensesCount = root.optJSONArray("expenses")?.length() ?: 0
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid backup file format: ${e.message}"))
        }
    }

    suspend fun restoreFromJson(rawJson: String): Result<BackupSummary> = withContext(Dispatchers.IO) {
        val validation = validateBackupJson(rawJson)
        if (validation.isFailure) return@withContext validation

        try {
            val root = JSONObject(rawJson)

            val categories = parseArray(root.optJSONArray("categories")) { o ->
                ServiceCategoryEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    isDefault = o.optBoolean("isDefault", false),
                    sortOrder = o.optInt("sortOrder", 0),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
            val validCatIds = categories.map { it.id }.toSet()

            val services = parseArray(root.optJSONArray("services")) { o ->
                val catId = if (o.isNull("categoryId")) null else o.optLong("categoryId")
                ServiceEntity(
                    id = o.getLong("id"),
                    categoryId = catId?.takeIf { it in validCatIds },
                    categoryName = o.optString("categoryName", ""),
                    name = o.getString("name"),
                    description = o.optString("description", ""),
                    defaultPricePkr = o.optDouble("defaultPricePkr", 0.0).coerceAtLeast(0.0),
                    estimatedCostPkr = o.optDouble("estimatedCostPkr", 0.0).coerceAtLeast(0.0),
                    isActive = o.optBoolean("isActive", true),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val customers = parseArray(root.optJSONArray("customers")) { o ->
                CustomerEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    phone = o.optString("phone", ""),
                    whatsapp = o.optString("whatsapp", ""),
                    address = o.optString("address", ""),
                    notes = o.optString("notes", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val jobs = parseArray(root.optJSONArray("jobs")) { o ->
                JobEntity(
                    id = o.getLong("id"),
                    jobNumber = o.getString("jobNumber"),
                    customerId = if (o.isNull("customerId")) null else o.optLong("customerId"),
                    customerName = o.optString("customerName", ""),
                    customerPhone = o.optString("customerPhone", ""),
                    customerAddress = o.optString("customerAddress", ""),
                    serviceDate = o.optLong("serviceDate", System.currentTimeMillis()),
                    description = o.optString("description", ""),
                    technician = o.optString("technician", ""),
                    labourCharges = o.optDouble("labourCharges", 0.0).coerceAtLeast(0.0),
                    partsCharges = o.optDouble("partsCharges", 0.0).coerceAtLeast(0.0),
                    discount = o.optDouble("discount", 0.0).coerceAtLeast(0.0),
                    totalAmount = o.optDouble("totalAmount", 0.0).coerceAtLeast(0.0),
                    amountPaid = o.optDouble("amountPaid", 0.0).coerceAtLeast(0.0),
                    remainingBalance = o.optDouble("remainingBalance", 0.0).coerceAtLeast(0.0),
                    paymentMethod = o.optString("paymentMethod", "Cash"),
                    status = o.optString("status", "PENDING"),
                    notes = o.optString("notes", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            }
            val validJobIds = jobs.map { it.id }.toSet()

            val jobItems = parseArray(root.optJSONArray("jobItems")) { o ->
                JobItemEntity(
                    id = o.getLong("id"),
                    jobId = o.getLong("jobId"),
                    serviceId = if (o.isNull("serviceId")) null else o.optLong("serviceId"),
                    name = o.optString("name", ""),
                    itemType = o.optString("itemType", "SERVICE"),
                    quantity = o.optDouble("quantity", 1.0).coerceAtLeast(0.0),
                    unitPrice = o.optDouble("unitPrice", 0.0).coerceAtLeast(0.0),
                    estimatedCost = o.optDouble("estimatedCost", 0.0).coerceAtLeast(0.0),
                    lineTotal = o.optDouble("lineTotal", 0.0).coerceAtLeast(0.0)
                )
            }.filter { it.jobId in validJobIds }

            val invoices = parseArray(root.optJSONArray("invoices")) { o ->
                InvoiceEntity(
                    id = o.getLong("id"),
                    invoiceNumber = o.getString("invoiceNumber"),
                    jobId = if (o.isNull("jobId")) null else o.optLong("jobId"),
                    customerId = if (o.isNull("customerId")) null else o.optLong("customerId"),
                    customerName = o.optString("customerName", ""),
                    customerPhone = o.optString("customerPhone", ""),
                    customerAddress = o.optString("customerAddress", ""),
                    invoiceDate = o.optLong("invoiceDate", System.currentTimeMillis()),
                    subtotal = o.optDouble("subtotal", 0.0).coerceAtLeast(0.0),
                    labourCharges = o.optDouble("labourCharges", 0.0).coerceAtLeast(0.0),
                    partsCharges = o.optDouble("partsCharges", 0.0).coerceAtLeast(0.0),
                    additionalCharges = o.optDouble("additionalCharges", 0.0).coerceAtLeast(0.0),
                    discount = o.optDouble("discount", 0.0).coerceAtLeast(0.0),
                    grandTotal = o.optDouble("grandTotal", 0.0).coerceAtLeast(0.0),
                    amountReceived = o.optDouble("amountReceived", 0.0).coerceAtLeast(0.0),
                    remainingBalance = o.optDouble("remainingBalance", 0.0).coerceAtLeast(0.0),
                    paymentStatus = o.optString("paymentStatus", "UNPAID"),
                    notes = o.optString("notes", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            }
            val validInvoiceIds = invoices.map { it.id }.toSet()

            val invoiceItems = parseArray(root.optJSONArray("invoiceItems")) { o ->
                InvoiceItemEntity(
                    id = o.getLong("id"),
                    invoiceId = o.getLong("invoiceId"),
                    serviceId = if (o.isNull("serviceId")) null else o.optLong("serviceId"),
                    description = o.optString("description", ""),
                    quantity = o.optDouble("quantity", 1.0).coerceAtLeast(0.0),
                    unitPrice = o.optDouble("unitPrice", 0.0).coerceAtLeast(0.0),
                    estimatedCost = o.optDouble("estimatedCost", 0.0).coerceAtLeast(0.0),
                    lineTotal = o.optDouble("lineTotal", 0.0).coerceAtLeast(0.0)
                )
            }.filter { it.invoiceId in validInvoiceIds }

            val payments = parseArray(root.optJSONArray("payments")) { o ->
                val invId = if (o.isNull("invoiceId")) null else o.optLong("invoiceId")
                PaymentEntity(
                    id = o.getLong("id"),
                    invoiceId = invId?.takeIf { it in validInvoiceIds },
                    jobId = if (o.isNull("jobId")) null else o.optLong("jobId"),
                    customerId = if (o.isNull("customerId")) null else o.optLong("customerId"),
                    amount = o.optDouble("amount", 0.0).coerceAtLeast(0.0),
                    paymentDate = o.optLong("paymentDate", System.currentTimeMillis()),
                    method = o.optString("method", "Cash"),
                    note = o.optString("note", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val expenses = parseArray(root.optJSONArray("expenses")) { o ->
                ExpenseEntity(
                    id = o.getLong("id"),
                    title = o.getString("title"),
                    category = o.optString("category", "Other Expenses"),
                    amount = o.optDouble("amount", 0.0).coerceAtLeast(0.0),
                    date = o.optLong("date", System.currentTimeMillis()),
                    description = o.optString("description", ""),
                    relatedJobId = if (o.isNull("relatedJobId")) null else o.optLong("relatedJobId"),
                    relatedJobNumber = if (o.isNull("relatedJobNumber")) null else o.optString("relatedJobNumber"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val settingsObj = root.optJSONObject("settings")
            val settings = if (settingsObj != null) {
                BusinessSettingsEntity(
                    id = 1,
                    businessName = settingsObj.optString("businessName", "Cool Tech"),
                    tagline = settingsObj.optString("tagline", "Home Appliance Repair & Maintenance"),
                    phone = settingsObj.optString("phone", ""),
                    whatsapp = settingsObj.optString("whatsapp", ""),
                    address = settingsObj.optString("address", ""),
                    logoUri = settingsObj.optString("logoUri", ""),
                    invoiceFooter = settingsObj.optString("invoiceFooter", "Thank you for choosing Cool Tech!"),
                    currencyCode = settingsObj.optString("currencyCode", "PKR"),
                    currencySymbol = settingsObj.optString("currencySymbol", "Rs."),
                    invoicePrefix = settingsObj.optString("invoicePrefix", "INV-"),
                    jobPrefix = settingsObj.optString("jobPrefix", "JOB-"),
                    nextInvoiceNumber = settingsObj.optInt("nextInvoiceNumber", 1).coerceAtLeast(1),
                    nextJobNumber = settingsObj.optInt("nextJobNumber", 1).coerceAtLeast(1),
                    pdfShowLogo = settingsObj.optBoolean("pdfShowLogo", true),
                    pdfShowTagline = settingsObj.optBoolean("pdfShowTagline", true),
                    pdfShowPhone = settingsObj.optBoolean("pdfShowPhone", true),
                    pdfShowAddress = settingsObj.optBoolean("pdfShowAddress", true),
                    pdfAccentColorHex = settingsObj.optString("pdfAccentColorHex", "#1565C0"),
                    updatedAt = settingsObj.optLong("updatedAt", System.currentTimeMillis())
                )
            } else {
                BusinessSettingsEntity()
            }

            db.withTransaction {
                db.paymentDao().deleteAll()
                db.invoiceDao().deleteAllItems()
                db.invoiceDao().deleteAllInvoices()
                db.jobDao().deleteAllItems()
                db.jobDao().deleteAllJobs()
                db.expenseDao().deleteAll()
                db.customerDao().deleteAll()
                db.serviceDao().deleteAll()
                db.serviceCategoryDao().deleteAll()

                if (categories.isNotEmpty()) db.serviceCategoryDao().insertAll(categories)
                if (services.isNotEmpty()) db.serviceDao().insertAll(services)
                if (customers.isNotEmpty()) db.customerDao().insertAll(customers)
                if (jobs.isNotEmpty()) db.jobDao().insertAllJobs(jobs)
                if (jobItems.isNotEmpty()) db.jobDao().insertItems(jobItems)
                if (invoices.isNotEmpty()) db.invoiceDao().insertAllInvoices(invoices)
                if (invoiceItems.isNotEmpty()) db.invoiceDao().insertItems(invoiceItems)
                if (payments.isNotEmpty()) db.paymentDao().insertAll(payments)
                if (expenses.isNotEmpty()) db.expenseDao().insertAll(expenses)
                db.businessSettingsDao().upsert(settings)
            }
            CoolTechDatabase.seedDefaultsIfEmpty(db)
            validation
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Restore failed: ${e.message}"))
        }
    }

    suspend fun exportCustomersCsv(): String = withContext(Dispatchers.IO) {
        val rows = db.customerDao().getAllOnce()
        buildString {
            appendLine("ID,Name,Phone,WhatsApp,Address,Notes,Date Added")
            rows.forEach { c ->
                appendLine(
                    listOf(
                        c.id.toString(),
                        Formatters.escapeCsv(c.name),
                        Formatters.escapeCsv(c.phone),
                        Formatters.escapeCsv(c.whatsapp),
                        Formatters.escapeCsv(c.address),
                        Formatters.escapeCsv(c.notes),
                        Formatters.escapeCsv(Formatters.formatDate(c.createdAt))
                    ).joinToString(",")
                )
            }
        }
    }

    suspend fun exportJobsCsv(): String = withContext(Dispatchers.IO) {
        val rows = db.jobDao().getAllOnce()
        buildString {
            appendLine("Job Number,Date,Customer,Phone,Address,Status,Technician,Labour,Parts,Discount,Total,Paid,Balance,Payment Method,Description")
            rows.forEach { j ->
                appendLine(
                    listOf(
                        Formatters.escapeCsv(j.jobNumber),
                        Formatters.escapeCsv(Formatters.formatDate(j.serviceDate)),
                        Formatters.escapeCsv(j.customerName),
                        Formatters.escapeCsv(j.customerPhone),
                        Formatters.escapeCsv(j.customerAddress),
                        Formatters.escapeCsv(j.status),
                        Formatters.escapeCsv(j.technician),
                        j.labourCharges.toString(),
                        j.partsCharges.toString(),
                        j.discount.toString(),
                        j.totalAmount.toString(),
                        j.amountPaid.toString(),
                        j.remainingBalance.toString(),
                        Formatters.escapeCsv(j.paymentMethod),
                        Formatters.escapeCsv(j.description)
                    ).joinToString(",")
                )
            }
        }
    }

    suspend fun exportInvoicesCsv(): String = withContext(Dispatchers.IO) {
        val rows = db.invoiceDao().getAllOnce()
        buildString {
            appendLine("Invoice Number,Date,Customer,Phone,Subtotal,Labour,Parts,Additional,Discount,Grand Total,Amount Received,Balance,Payment Status")
            rows.forEach { i ->
                appendLine(
                    listOf(
                        Formatters.escapeCsv(i.invoiceNumber),
                        Formatters.escapeCsv(Formatters.formatDate(i.invoiceDate)),
                        Formatters.escapeCsv(i.customerName),
                        Formatters.escapeCsv(i.customerPhone),
                        i.subtotal.toString(),
                        i.labourCharges.toString(),
                        i.partsCharges.toString(),
                        i.additionalCharges.toString(),
                        i.discount.toString(),
                        i.grandTotal.toString(),
                        i.amountReceived.toString(),
                        i.remainingBalance.toString(),
                        Formatters.escapeCsv(i.paymentStatus)
                    ).joinToString(",")
                )
            }
        }
    }

    suspend fun exportExpensesCsv(): String = withContext(Dispatchers.IO) {
        val rows = db.expenseDao().getAllOnce()
        buildString {
            appendLine("ID,Date,Title,Category,Amount,Related Job,Description")
            rows.forEach { e ->
                appendLine(
                    listOf(
                        e.id.toString(),
                        Formatters.escapeCsv(Formatters.formatDate(e.date)),
                        Formatters.escapeCsv(e.title),
                        Formatters.escapeCsv(e.category),
                        e.amount.toString(),
                        Formatters.escapeCsv(e.relatedJobNumber),
                        Formatters.escapeCsv(e.description)
                    ).joinToString(",")
                )
            }
        }
    }

    private fun <T> parseArray(array: JSONArray?, mapper: (JSONObject) -> T): List<T> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                add(mapper(array.getJSONObject(i)))
            }
        }
    }
}
