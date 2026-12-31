package com.example

import com.example.database.ExpenseEntity
import com.example.database.InvoiceEntity
import com.example.database.InvoiceItemEntity
import com.example.database.JobEntity
import com.example.database.JobItemEntity
import com.example.database.PaymentEntity
import com.example.models.DateRangeFilter
import com.example.models.JobStatus
import com.example.models.PaymentStatus
import com.example.utilities.DateRangeUtils
import com.example.utilities.FinancialCalculator
import com.example.utilities.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialCalculatorTest {

    @Test
    fun invoiceTotals_calculatesSubtotalGrandTotalAndBalance() {
        val line1 = FinancialCalculator.calculateLineTotal(2.0, 1500.0) // 3000
        val line2 = FinancialCalculator.calculateLineTotal(1.0, 800.0)  // 800
        val totals = FinancialCalculator.calculateInvoiceTotals(
            lineTotals = listOf(line1, line2),
            labourCharges = 500.0,
            partsCharges = 700.0,
            additionalCharges = 200.0,
            discount = 200.0,
            amountPaid = 2000.0
        )

        assertEquals(3800.0, totals.subtotal, 0.001)
        assertEquals(5000.0, totals.grandTotal, 0.001)
        assertEquals(3000.0, totals.remainingBalance, 0.001)
        assertEquals(PaymentStatus.PARTIALLY_PAID, totals.paymentStatus)
    }

    @Test
    fun invoiceTotals_handlesUnpaidAndFullPaymentAndNegativeProtection() {
        val unpaid = FinancialCalculator.calculateInvoiceTotals(
            lineTotals = listOf(2500.0),
            labourCharges = -100.0,
            partsCharges = 0.0,
            additionalCharges = 0.0,
            discount = 0.0,
            amountPaid = 0.0
        )
        assertEquals(2500.0, unpaid.grandTotal, 0.001)
        assertEquals(PaymentStatus.UNPAID, unpaid.paymentStatus)

        val paid = FinancialCalculator.calculateInvoiceTotals(
            lineTotals = listOf(2500.0),
            labourCharges = 0.0,
            partsCharges = 0.0,
            additionalCharges = 0.0,
            discount = 500.0,
            amountPaid = 2000.0
        )
        assertEquals(2000.0, paid.grandTotal, 0.001)
        assertEquals(0.0, paid.remainingBalance, 0.001)
        assertEquals(PaymentStatus.PAID, paid.paymentStatus)
    }

    @Test
    fun computeSummary_distinguishesCashFromInvoicedAndAvoidsDoubleCounting() {
        val now = System.currentTimeMillis()
        val job1 = JobEntity(
            id = 1L,
            jobNumber = "JOB-001",
            customerName = "Ahmed",
            serviceDate = now,
            partsCharges = 1000.0,
            totalAmount = 5000.0,
            amountPaid = 2000.0,
            remainingBalance = 3000.0,
            status = JobStatus.COMPLETED.name
        )
        val inv1 = InvoiceEntity(
            id = 10L,
            invoiceNumber = "INV-001",
            jobId = 1L,
            customerName = "Ahmed",
            invoiceDate = now,
            subtotal = 4000.0,
            partsCharges = 1000.0,
            grandTotal = 5000.0,
            amountReceived = 2000.0,
            remainingBalance = 3000.0,
            paymentStatus = PaymentStatus.PARTIALLY_PAID.name
        )
        val inv1Items = listOf(
            InvoiceItemEntity(invoiceId = 10L, description = "AC Service", quantity = 1.0, unitPrice = 4000.0, estimatedCost = 500.0, lineTotal = 4000.0)
        )
        // Actual expense recorded and linked to jobId=1L — estimated cost/parts on inv1 must NOT be subtracted again!
        val expLinked = ExpenseEntity(
            id = 100L,
            title = "AC Capacitor",
            category = "Spare Parts",
            amount = 1200.0,
            date = now,
            relatedJobId = 1L,
            relatedJobNumber = "JOB-001"
        )
        // Partial cash payment actually received
        val payment = PaymentEntity(
            id = 50L,
            invoiceId = 10L,
            jobId = 1L,
            amount = 2000.0,
            paymentDate = now
        )

        val summary = FinancialCalculator.computeSummary(
            invoicesInRange = listOf(inv1),
            invoiceItemsByInvoiceId = mapOf(10L to inv1Items),
            jobsInRange = listOf(job1),
            jobItemsByJobId = mapOf(1L to emptyList<JobItemEntity>()),
            paymentsInRange = listOf(payment),
            expensesInRange = listOf(expLinked),
            allExpenses = listOf(expLinked),
            allInvoices = listOf(inv1)
        )

        assertEquals(5000.0, summary.totalInvoicedSales, 0.001)
        assertEquals(2000.0, summary.cashReceived, 0.001) // ONLY actual payment!
        assertEquals(3000.0, summary.outstandingBalances, 0.001)
        assertEquals(1200.0, summary.totalRecordedExpenses, 0.001)
        assertEquals(0.0, summary.estimatedServiceCosts, 0.001) // NOT double-counted!
        assertEquals(3800.0, summary.estimatedNetProfit, 0.001)
        assertEquals(1, summary.completedJobsCount)
        assertEquals(1, summary.unpaidInvoicesCount)
    }

    @Test
    fun formatters_andDateRangeUtils_workCorrectly() {
        assertEquals("Rs. 18,500", Formatters.formatCurrency(18500.0))
        assertEquals("Rs. 0", Formatters.formatCurrency(0.0))
        assertEquals("INV-001", Formatters.formatDocNumber("INV-", 1))
        assertEquals("\"Lahore, PK\"", Formatters.escapeCsv("Lahore, PK"))

        val today = DateRangeUtils.getBounds(DateRangeFilter.TODAY)
        assertTrue(DateRangeUtils.isInRange(System.currentTimeMillis(), today))
        assertFalse(DateRangeUtils.isInRange(today.startMillis - 10_000L, today))
    }
}
