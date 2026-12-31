package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.backup.BackupManager
import com.example.database.CoolTechDatabase
import com.example.database.CustomerEntity
import com.example.database.ExpenseEntity
import com.example.database.InvoiceEntity
import com.example.database.InvoiceItemEntity
import com.example.database.JobEntity
import com.example.database.JobItemEntity
import com.example.database.ServiceEntity
import com.example.models.PaymentStatus
import com.example.repositories.CoolTechRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CoolTechDatabaseAndBackupTest {

    private lateinit var context: Context
    private lateinit var db: CoolTechDatabase
    private lateinit var repo: CoolTechRepository
    private lateinit var backupManager: BackupManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CoolTechDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = CoolTechRepository(db)
        backupManager = BackupManager(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun seeding_createsNineDefaultCategoriesAndNoFakeData() = runBlocking {
        CoolTechDatabase.seedDefaultsIfEmpty(db)
        val categories = db.serviceCategoryDao().getAllOnce()
        assertEquals(9, categories.size)
        assertTrue(categories.any { it.name == "Air Conditioner" })
        assertTrue(categories.any { it.name == "Bulbs and Lighting" })
        assertEquals(0, db.customerDao().getAllOnce().size)
        assertEquals(0, db.serviceDao().getAllOnce().size)
        assertEquals(0, db.jobDao().getAllOnce().size)
        assertEquals(0, db.invoiceDao().getAllOnce().size)
        val settings = repo.getSettingsOnce()
        assertEquals("Cool Tech", settings.businessName)
        assertEquals("", settings.phone)
        assertEquals("", settings.address)
    }

    @Test
    fun fullWorkflow_customerJobInvoicePaymentsExpensesAndBackupRestore() = runBlocking {
        CoolTechDatabase.seedDefaultsIfEmpty(db)
        val acCategory = db.serviceCategoryDao().getAllOnce().first { it.name == "Air Conditioner" }

        // Add service
        val svcId = repo.saveService(
            ServiceEntity(
                categoryId = acCategory.id,
                categoryName = acCategory.name,
                name = "AC Service",
                defaultPricePkr = 2500.0,
                estimatedCostPkr = 400.0
            )
        )

        // Add customer
        val custId = repo.saveCustomer(
            CustomerEntity(name = "Ahmed Test", phone = "03000000000", address = "Street 1")
        )

        // Create job with multiple services/parts
        val jobId = repo.saveJob(
            JobEntity(
                jobNumber = "JOB-001",
                customerId = custId,
                customerName = "Ahmed Test",
                customerPhone = "03000000000",
                labourCharges = 500.0,
                partsCharges = 0.0,
                discount = 200.0,
                amountPaid = 0.0
            ),
            listOf(
                JobItemEntity(jobId = 0, serviceId = svcId, name = "AC Service", itemType = "SERVICE", quantity = 1.0, unitPrice = 2500.0, estimatedCost = 400.0, lineTotal = 2500.0),
                JobItemEntity(jobId = 0, name = "Capacitor", itemType = "PART", quantity = 1.0, unitPrice = 700.0, estimatedCost = 500.0, lineTotal = 700.0)
            )
        )
        val savedJob = repo.getJobWithItems(jobId)!!
        assertEquals(3500.0, savedJob.job.totalAmount, 0.001)
        assertEquals(2, savedJob.items.size)

        // Create invoice with partial payment
        val invId = repo.saveInvoice(
            InvoiceEntity(
                invoiceNumber = "INV-001",
                jobId = jobId,
                customerId = custId,
                customerName = "Ahmed Test",
                labourCharges = 500.0,
                discount = 200.0,
                amountReceived = 1500.0
            ),
            listOf(
                InvoiceItemEntity(invoiceId = 0, serviceId = svcId, description = "AC Service", quantity = 1.0, unitPrice = 2500.0, estimatedCost = 400.0, lineTotal = 2500.0),
                InvoiceItemEntity(invoiceId = 0, description = "Capacitor", quantity = 1.0, unitPrice = 700.0, estimatedCost = 500.0, lineTotal = 700.0)
            ),
            initialPaymentMethod = "Cash"
        )
        var inv = repo.getInvoiceWithItems(invId)!!
        assertEquals(3500.0, inv.invoice.grandTotal, 0.001)
        assertEquals(1500.0, inv.invoice.amountReceived, 0.001)
        assertEquals(2000.0, inv.invoice.remainingBalance, 0.001)
        assertEquals(PaymentStatus.PARTIALLY_PAID.name, inv.invoice.paymentStatus)

        // Record remaining payment
        repo.recordPayment(inv.invoice, 2000.0, "JazzCash", "Final settlement")
        inv = repo.getInvoiceWithItems(invId)!!
        assertEquals(3500.0, inv.invoice.amountReceived, 0.001)
        assertEquals(0.0, inv.invoice.remainingBalance, 0.001)
        assertEquals(PaymentStatus.PAID.name, inv.invoice.paymentStatus)
        assertEquals(2, inv.payments.size)

        // Add linked expense
        repo.saveExpense(
            ExpenseEntity(
                title = "Capacitor Purchase",
                category = "Spare Parts",
                amount = 500.0,
                relatedJobId = jobId,
                relatedJobNumber = "JOB-001"
            )
        )

        // Export JSON backup
        val json = backupManager.exportFullBackupJson()
        val validation = backupManager.validateBackupJson(json)
        assertTrue(validation.isSuccess)
        assertEquals(1, validation.getOrThrow().customersCount)
        assertEquals(1, validation.getOrThrow().jobsCount)
        assertEquals(1, validation.getOrThrow().invoicesCount)
        assertEquals(2, validation.getOrThrow().paymentsCount)
        assertEquals(1, validation.getOrThrow().expensesCount)

        // Wipe DB and restore from JSON
        db.paymentDao().deleteAll()
        db.invoiceDao().deleteAllItems()
        db.invoiceDao().deleteAllInvoices()
        db.jobDao().deleteAllItems()
        db.jobDao().deleteAllJobs()
        db.expenseDao().deleteAll()
        db.customerDao().deleteAll()
        db.serviceDao().deleteAll()

        val restoreResult = backupManager.restoreFromJson(json)
        assertTrue(restoreResult.isSuccess)
        assertEquals(1, repo.customers.first().size)
        assertEquals(1, repo.jobsWithItems.first().size)
        assertEquals(1, repo.invoicesWithItems.first().size)
        assertEquals(2, repo.payments.first().size)
        assertEquals(1, repo.expenses.first().size)

        // Reject invalid backup
        assertTrue(backupManager.validateBackupJson("{ \"bad\": true }").isFailure)

        // Export CSV
        val customersCsv = backupManager.exportCustomersCsv()
        assertTrue(customersCsv.contains("Ahmed Test"))
        val invoicesCsv = backupManager.exportInvoicesCsv()
        assertTrue(invoicesCsv.contains("INV-001"))
    }
}
