package com.example.utilities

import com.example.database.ExpenseEntity
import com.example.database.InvoiceEntity
import com.example.database.InvoiceItemEntity
import com.example.database.JobEntity
import com.example.database.JobItemEntity
import com.example.database.PaymentEntity
import com.example.models.ChartPoint
import com.example.models.FinancialSummary
import com.example.models.JobStatus
import com.example.models.PaymentStatus
import java.util.Calendar

data class InvoiceTotals(
    val subtotal: Double,
    val grandTotal: Double,
    val remainingBalance: Double,
    val paymentStatus: PaymentStatus
)

object FinancialCalculator {

    fun calculateLineTotal(quantity: Double, unitPrice: Double): Double {
        return (quantity.coerceAtLeast(0.0) * unitPrice.coerceAtLeast(0.0))
    }

    fun calculateInvoiceTotals(
        lineTotals: List<Double>,
        labourCharges: Double,
        partsCharges: Double,
        additionalCharges: Double,
        discount: Double,
        amountPaid: Double
    ): InvoiceTotals {
        val subtotal = lineTotals.sumOf { it.coerceAtLeast(0.0) }
        val rawGrand = subtotal +
            labourCharges.coerceAtLeast(0.0) +
            partsCharges.coerceAtLeast(0.0) +
            additionalCharges.coerceAtLeast(0.0) -
            discount.coerceAtLeast(0.0)
        val grandTotal = rawGrand.coerceAtLeast(0.0)
        val safePaid = amountPaid.coerceAtLeast(0.0)
        val remaining = (grandTotal - safePaid).coerceAtLeast(0.0)
        val status = when {
            safePaid <= 0.004 && grandTotal > 0.004 -> PaymentStatus.UNPAID
            remaining <= 0.009 -> PaymentStatus.PAID
            else -> PaymentStatus.PARTIALLY_PAID
        }
        return InvoiceTotals(
            subtotal = subtotal,
            grandTotal = grandTotal,
            remainingBalance = remaining,
            paymentStatus = status
        )
    }

    fun calculateJobTotals(
        lineTotals: List<Double>,
        labourCharges: Double,
        partsCharges: Double,
        discount: Double,
        amountPaid: Double
    ): InvoiceTotals {
        return calculateInvoiceTotals(
            lineTotals = lineTotals,
            labourCharges = labourCharges,
            partsCharges = partsCharges,
            additionalCharges = 0.0,
            discount = discount,
            amountPaid = amountPaid
        )
    }

    /**
     * Computes accurate financial summary for a given date range without double-counting
     * costs that are already recorded as Expenses linked to a job.
     */
    fun computeSummary(
        invoicesInRange: List<InvoiceEntity>,
        invoiceItemsByInvoiceId: Map<Long, List<InvoiceItemEntity>>,
        jobsInRange: List<JobEntity>,
        jobItemsByJobId: Map<Long, List<JobItemEntity>>,
        paymentsInRange: List<PaymentEntity>,
        expensesInRange: List<ExpenseEntity>,
        allExpenses: List<ExpenseEntity>,
        allInvoices: List<InvoiceEntity>
    ): FinancialSummary {
        val totalInvoicedSales = invoicesInRange.sumOf { it.grandTotal }
        val invoicedJobIds = allInvoices.mapNotNull { it.jobId }.toSet()

        // Non-invoiced completed/active jobs (excluding cancelled) count toward recognized revenue
        val nonInvoicedJobs = jobsInRange.filter {
            it.id !in invoicedJobIds && it.status != JobStatus.CANCELLED.name
        }
        val recognizedRevenue = totalInvoicedSales + nonInvoicedJobs.sumOf { it.totalAmount }

        // Cash received MUST come strictly from recorded customer payments — unpaid invoices never count as cash
        val cashReceived = paymentsInRange.sumOf { it.amount }

        // Outstanding balance across all unpaid/partially paid invoices + non-invoiced non-cancelled jobs
        val invoiceOutstanding = allInvoices.sumOf { it.remainingBalance.coerceAtLeast(0.0) }
        val jobOutstanding = jobsInRange
            .filter { it.id !in invoicedJobIds && it.status != JobStatus.CANCELLED.name }
            .sumOf { it.remainingBalance.coerceAtLeast(0.0) }
        val outstandingBalances = invoiceOutstanding + jobOutstanding

        val totalRecordedExpenses = expensesInRange.sumOf { it.amount }

        // Track jobs that already have recorded expenses so we NEVER double-count their spare parts / costs
        val jobsWithRecordedExpenses = allExpenses.mapNotNull { it.relatedJobId }.toSet()

        var estimatedServiceCosts = 0.0
        var hasIncompleteCosts = false

        for (invoice in invoicesInRange) {
            val linkedJobHasExpense = invoice.jobId != null && invoice.jobId in jobsWithRecordedExpenses
            if (linkedJobHasExpense) continue

            val items = invoiceItemsByInvoiceId[invoice.id].orEmpty()
            val itemEstCost = items.sumOf { it.estimatedCost.coerceAtLeast(0.0) * it.quantity.coerceAtLeast(0.0) }
            val partsCost = invoice.partsCharges.coerceAtLeast(0.0)
            if (itemEstCost == 0.0 && partsCost == 0.0 && invoice.grandTotal > 0.0) {
                hasIncompleteCosts = true
            }
            estimatedServiceCosts += itemEstCost + partsCost
        }

        for (job in nonInvoicedJobs) {
            if (job.id in jobsWithRecordedExpenses) continue
            val items = jobItemsByJobId[job.id].orEmpty()
            val itemEstCost = items.sumOf { it.estimatedCost.coerceAtLeast(0.0) * it.quantity.coerceAtLeast(0.0) }
            val partsCost = job.partsCharges.coerceAtLeast(0.0)
            if (itemEstCost == 0.0 && partsCost == 0.0 && job.totalAmount > 0.0) {
                hasIncompleteCosts = true
            }
            estimatedServiceCosts += itemEstCost + partsCost
        }

        val estimatedGrossProfit = recognizedRevenue - estimatedServiceCosts
        val estimatedNetProfit = recognizedRevenue - totalRecordedExpenses - estimatedServiceCosts

        val completedJobsCount = jobsInRange.count { it.status == JobStatus.COMPLETED.name }
        val pendingJobsCount = jobsInRange.count {
            it.status == JobStatus.PENDING.name ||
                it.status == JobStatus.SCHEDULED.name ||
                it.status == JobStatus.IN_PROGRESS.name
        }
        val unpaidInvoicesCount = allInvoices.count {
            it.remainingBalance > 0.009 && it.paymentStatus != PaymentStatus.PAID.name
        }

        return FinancialSummary(
            totalInvoicedSales = totalInvoicedSales,
            recognizedRevenue = recognizedRevenue,
            cashReceived = cashReceived,
            outstandingBalances = outstandingBalances,
            totalRecordedExpenses = totalRecordedExpenses,
            estimatedServiceCosts = estimatedServiceCosts,
            estimatedGrossProfit = estimatedGrossProfit,
            estimatedNetProfit = estimatedNetProfit,
            hasIncompleteCosts = hasIncompleteCosts || (recognizedRevenue > 0 && totalRecordedExpenses == 0.0),
            completedJobsCount = completedJobsCount,
            pendingJobsCount = pendingJobsCount,
            totalJobsCount = jobsInRange.size,
            unpaidInvoicesCount = unpaidInvoicesCount
        )
    }

    /**
     * Generates a 6-bucket income vs expenses chart for Dashboard (last 6 days)
     * or Reports (across the selected range).
     */
    fun buildDailyChartPoints(
        invoices: List<InvoiceEntity>,
        expenses: List<ExpenseEntity>,
        daysCount: Int = 7,
        endMillis: Long = System.currentTimeMillis()
    ): List<ChartPoint> {
        val points = mutableListOf<ChartPoint>()
        val cal = Calendar.getInstance().apply { timeInMillis = endMillis }
        cal.add(Calendar.DAY_OF_YEAR, -(daysCount - 1))

        repeat(daysCount) {
            val start = (cal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val end = (cal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis

            val dayIncome = invoices.filter { it.invoiceDate in start..end }.sumOf { it.grandTotal }
            val dayExpense = expenses.filter { it.date in start..end }.sumOf { it.amount }
            val label = Formatters.formatShortDate(start).take(6)
            points.add(ChartPoint(label = label, income = dayIncome, expenses = dayExpense))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return points
    }
}
