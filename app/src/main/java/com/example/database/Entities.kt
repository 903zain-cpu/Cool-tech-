package com.example.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "service_categories")
data class ServiceCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "services",
    foreignKeys = [
        ForeignKey(
            entity = ServiceCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("categoryId")]
)
data class ServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long? = null,
    val categoryName: String = "",
    val name: String,
    val description: String = "",
    val defaultPricePkr: Double = 0.0,
    val estimatedCostPkr: Double = 0.0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val whatsapp: String = "",
    val address: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "jobs",
    indices = [Index("customerId"), Index("jobNumber", unique = true)]
)
data class JobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobNumber: String,
    val customerId: Long? = null,
    val customerName: String,
    val customerPhone: String = "",
    val customerAddress: String = "",
    val serviceDate: Long = System.currentTimeMillis(),
    val description: String = "",
    val technician: String = "",
    val labourCharges: Double = 0.0,
    val partsCharges: Double = 0.0,
    val discount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val amountPaid: Double = 0.0,
    val remainingBalance: Double = 0.0,
    val paymentMethod: String = "Cash",
    val status: String = "PENDING",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "job_items",
    foreignKeys = [
        ForeignKey(
            entity = JobEntity::class,
            parentColumns = ["id"],
            childColumns = ["jobId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("jobId")]
)
data class JobItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobId: Long,
    val serviceId: Long? = null,
    val name: String,
    val itemType: String = "SERVICE",
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0,
    val estimatedCost: Double = 0.0,
    val lineTotal: Double = 0.0
)

@Entity(
    tableName = "invoices",
    indices = [Index("customerId"), Index("jobId"), Index("invoiceNumber", unique = true)]
)
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val jobId: Long? = null,
    val customerId: Long? = null,
    val customerName: String,
    val customerPhone: String = "",
    val customerAddress: String = "",
    val invoiceDate: Long = System.currentTimeMillis(),
    val subtotal: Double = 0.0,
    val labourCharges: Double = 0.0,
    val partsCharges: Double = 0.0,
    val additionalCharges: Double = 0.0,
    val discount: Double = 0.0,
    val grandTotal: Double = 0.0,
    val amountReceived: Double = 0.0,
    val remainingBalance: Double = 0.0,
    val paymentStatus: String = "UNPAID",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "invoice_items",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("invoiceId")]
)
data class InvoiceItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val serviceId: Long? = null,
    val description: String,
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0,
    val estimatedCost: Double = 0.0,
    val lineTotal: Double = 0.0
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("invoiceId"), Index("jobId"), Index("customerId")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long? = null,
    val jobId: Long? = null,
    val customerId: Long? = null,
    val amount: Double,
    val paymentDate: Long = System.currentTimeMillis(),
    val method: String = "Cash",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expenses",
    indices = [Index("relatedJobId"), Index("date")]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val amount: Double,
    val date: Long = System.currentTimeMillis(),
    val description: String = "",
    val relatedJobId: Long? = null,
    val relatedJobNumber: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "business_settings")
data class BusinessSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val businessName: String = "Cool Tech",
    val tagline: String = "Home Appliance Repair & Maintenance",
    val phone: String = "",
    val whatsapp: String = "",
    val address: String = "",
    val logoUri: String = "",
    val invoiceFooter: String = "Thank you for choosing Cool Tech!",
    val currencyCode: String = "PKR",
    val currencySymbol: String = "Rs.",
    val invoicePrefix: String = "INV-",
    val jobPrefix: String = "JOB-",
    val nextInvoiceNumber: Int = 1,
    val nextJobNumber: Int = 1,
    val pdfShowLogo: Boolean = true,
    val pdfShowTagline: Boolean = true,
    val pdfShowPhone: Boolean = true,
    val pdfShowAddress: Boolean = true,
    val pdfAccentColorHex: String = "#1565C0",
    val updatedAt: Long = System.currentTimeMillis()
)
