package com.example.models

import androidx.room.Embedded
import androidx.room.Relation
import com.example.database.CustomerEntity
import com.example.database.InvoiceEntity
import com.example.database.InvoiceItemEntity
import com.example.database.JobEntity
import com.example.database.JobItemEntity
import com.example.database.PaymentEntity

data class JobWithItems(
    @Embedded val job: JobEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "jobId"
    )
    val items: List<JobItemEntity> = emptyList()
)

data class InvoiceWithItems(
    @Embedded val invoice: InvoiceEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val items: List<InvoiceItemEntity> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val payments: List<PaymentEntity> = emptyList()
)

data class CustomerSummary(
    val customer: CustomerEntity,
    val jobCount: Int = 0,
    val invoiceCount: Int = 0,
    val totalBilled: Double = 0.0,
    val totalPaid: Double = 0.0,
    val outstandingBalance: Double = 0.0
)

data class FinancialSummary(
    val totalInvoicedSales: Double = 0.0,
    val recognizedRevenue: Double = 0.0,
    val cashReceived: Double = 0.0,
    val outstandingBalances: Double = 0.0,
    val totalRecordedExpenses: Double = 0.0,
    val estimatedServiceCosts: Double = 0.0,
    val estimatedGrossProfit: Double = 0.0,
    val estimatedNetProfit: Double = 0.0,
    val hasIncompleteCosts: Boolean = false,
    val completedJobsCount: Int = 0,
    val pendingJobsCount: Int = 0,
    val totalJobsCount: Int = 0,
    val unpaidInvoicesCount: Int = 0
)

data class ChartPoint(
    val label: String,
    val income: Double,
    val expenses: Double
)

data class TransactionRow(
    val id: String,
    val title: String,
    val subtitle: String,
    val amount: Double,
    val timestamp: Long,
    val isIncome: Boolean,
    val badgeText: String
)

data class EditableLineItem(
    val tempId: String = java.util.UUID.randomUUID().toString(),
    val serviceId: Long? = null,
    val description: String = "",
    val itemType: String = JobItemType.SERVICE,
    val quantity: String = "1",
    val unitPrice: String = "0",
    val estimatedCost: String = "0"
) {
    val qtyValue: Double get() = quantity.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val unitPriceValue: Double get() = unitPrice.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val estCostValue: Double get() = estimatedCost.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val lineTotal: Double get() = qtyValue * unitPriceValue
}
