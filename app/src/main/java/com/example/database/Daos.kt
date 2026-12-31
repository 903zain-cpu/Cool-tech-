package com.example.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.models.InvoiceWithItems
import com.example.models.JobWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface ServiceCategoryDao {
    @Query("SELECT * FROM service_categories ORDER BY sortOrder ASC, name ASC")
    fun getAll(): Flow<List<ServiceCategoryEntity>>

    @Query("SELECT * FROM service_categories ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllOnce(): List<ServiceCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: ServiceCategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<ServiceCategoryEntity>)

    @Update
    suspend fun update(category: ServiceCategoryEntity)

    @Delete
    suspend fun delete(category: ServiceCategoryEntity)

    @Query("SELECT COUNT(*) FROM service_categories")
    suspend fun count(): Int

    @Query("DELETE FROM service_categories")
    suspend fun deleteAll()
}

@Dao
interface ServiceDao {
    @Query("SELECT * FROM services ORDER BY isActive DESC, name ASC")
    fun getAll(): Flow<List<ServiceEntity>>

    @Query("SELECT * FROM services ORDER BY isActive DESC, name ASC")
    suspend fun getAllOnce(): List<ServiceEntity>

    @Query("SELECT * FROM services WHERE id = :id")
    suspend fun getById(id: Long): ServiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(service: ServiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(services: List<ServiceEntity>)

    @Update
    suspend fun update(service: ServiceEntity)

    @Delete
    suspend fun delete(service: ServiceEntity)

    @Query("UPDATE services SET categoryName = :newName WHERE categoryId = :categoryId")
    suspend fun updateCategoryName(categoryId: Long, newName: String)

    @Query("DELETE FROM services")
    suspend fun deleteAll()
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY createdAt DESC, name ASC")
    fun getAll(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY name ASC")
    suspend fun getAllOnce(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :id")
    fun observeById(id: Long): Flow<CustomerEntity?>

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun getById(id: Long): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(customers: List<CustomerEntity>)

    @Update
    suspend fun update(customer: CustomerEntity)

    @Delete
    suspend fun delete(customer: CustomerEntity)

    @Query("DELETE FROM customers")
    suspend fun deleteAll()
}

@Dao
interface JobDao {
    @Transaction
    @Query("SELECT * FROM jobs ORDER BY serviceDate DESC, createdAt DESC")
    fun getAllWithItems(): Flow<List<JobWithItems>>

    @Query("SELECT * FROM jobs ORDER BY serviceDate DESC, createdAt DESC")
    fun getAll(): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs ORDER BY serviceDate DESC, createdAt DESC")
    suspend fun getAllOnce(): List<JobEntity>

    @Query("SELECT * FROM job_items")
    fun getAllItems(): Flow<List<JobItemEntity>>

    @Query("SELECT * FROM job_items")
    suspend fun getAllItemsOnce(): List<JobItemEntity>

    @Transaction
    @Query("SELECT * FROM jobs WHERE id = :id")
    fun observeWithItems(id: Long): Flow<JobWithItems?>

    @Transaction
    @Query("SELECT * FROM jobs WHERE id = :id")
    suspend fun getWithItems(id: Long): JobWithItems?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJob(job: JobEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllJobs(jobs: List<JobEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<JobItemEntity>)

    @Update
    suspend fun updateJob(job: JobEntity)

    @Delete
    suspend fun deleteJob(job: JobEntity)

    @Query("DELETE FROM job_items WHERE jobId = :jobId")
    suspend fun deleteItemsByJobId(jobId: Long)

    @Query("DELETE FROM job_items")
    suspend fun deleteAllItems()

    @Query("DELETE FROM jobs")
    suspend fun deleteAllJobs()

    @Query("SELECT COUNT(*) FROM jobs WHERE jobNumber = :jobNumber")
    suspend fun countByNumber(jobNumber: String): Int
}

@Dao
interface InvoiceDao {
    @Transaction
    @Query("SELECT * FROM invoices ORDER BY invoiceDate DESC, createdAt DESC")
    fun getAllWithItems(): Flow<List<InvoiceWithItems>>

    @Query("SELECT * FROM invoices ORDER BY invoiceDate DESC, createdAt DESC")
    fun getAll(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices ORDER BY invoiceDate DESC, createdAt DESC")
    suspend fun getAllOnce(): List<InvoiceEntity>

    @Query("SELECT * FROM invoice_items")
    fun getAllItems(): Flow<List<InvoiceItemEntity>>

    @Query("SELECT * FROM invoice_items")
    suspend fun getAllItemsOnce(): List<InvoiceItemEntity>

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :id")
    fun observeWithItems(id: Long): Flow<InvoiceWithItems?>

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :id")
    suspend fun getWithItems(id: Long): InvoiceWithItems?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: InvoiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllInvoices(invoices: List<InvoiceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<InvoiceItemEntity>)

    @Update
    suspend fun updateInvoice(invoice: InvoiceEntity)

    @Delete
    suspend fun deleteInvoice(invoice: InvoiceEntity)

    @Query("DELETE FROM invoice_items WHERE invoiceId = :invoiceId")
    suspend fun deleteItemsByInvoiceId(invoiceId: Long)

    @Query("DELETE FROM invoice_items")
    suspend fun deleteAllItems()

    @Query("DELETE FROM invoices")
    suspend fun deleteAllInvoices()

    @Query("SELECT COUNT(*) FROM invoices WHERE invoiceNumber = :invoiceNumber")
    suspend fun countByNumber(invoiceNumber: String): Int
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments ORDER BY paymentDate DESC, createdAt DESC")
    fun getAll(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY paymentDate DESC, createdAt DESC")
    suspend fun getAllOnce(): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE invoiceId = :invoiceId ORDER BY paymentDate DESC")
    suspend fun getByInvoiceId(invoiceId: Long): List<PaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: PaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<PaymentEntity>)

    @Delete
    suspend fun delete(payment: PaymentEntity)

    @Query("DELETE FROM payments")
    suspend fun deleteAll()
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY date DESC, createdAt DESC")
    fun getAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY date DESC, createdAt DESC")
    suspend fun getAllOnce(): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun getById(id: Long): ExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<ExpenseEntity>)

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}

@Dao
interface BusinessSettingsDao {
    @Query("SELECT * FROM business_settings WHERE id = 1")
    fun observe(): Flow<BusinessSettingsEntity?>

    @Query("SELECT * FROM business_settings WHERE id = 1")
    suspend fun getOnce(): BusinessSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: BusinessSettingsEntity)
}
