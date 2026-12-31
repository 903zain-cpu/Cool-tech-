package com.example.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.models.DefaultServiceCategories
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        ServiceCategoryEntity::class,
        ServiceEntity::class,
        CustomerEntity::class,
        JobEntity::class,
        JobItemEntity::class,
        InvoiceEntity::class,
        InvoiceItemEntity::class,
        PaymentEntity::class,
        ExpenseEntity::class,
        BusinessSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CoolTechDatabase : RoomDatabase() {
    abstract fun serviceCategoryDao(): ServiceCategoryDao
    abstract fun serviceDao(): ServiceDao
    abstract fun customerDao(): CustomerDao
    abstract fun jobDao(): JobDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun paymentDao(): PaymentDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun businessSettingsDao(): BusinessSettingsDao

    companion object {
        const val DATABASE_NAME = "cool_tech_db"

        @Volatile
        private var INSTANCE: CoolTechDatabase? = null

        fun getInstance(context: Context): CoolTechDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): CoolTechDatabase {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            return Room.databaseBuilder(
                context,
                CoolTechDatabase::class.java,
                DATABASE_NAME
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        scope.launch {
                            INSTANCE?.let { database ->
                                seedDefaultsIfEmpty(database)
                            }
                        }
                    }

                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        scope.launch {
                            INSTANCE?.let { database ->
                                seedDefaultsIfEmpty(database)
                            }
                        }
                    }
                })
                .build()
        }

        /**
         * Seeds ONLY the requested default service categories and blank Cool Tech business profile.
         * Never inserts fake customers, sales, jobs, invoices, or hardcoded service prices.
         */
        suspend fun seedDefaultsIfEmpty(db: CoolTechDatabase) {
            val settingsDao = db.businessSettingsDao()
            if (settingsDao.getOnce() == null) {
                settingsDao.upsert(BusinessSettingsEntity())
            }
            val categoryDao = db.serviceCategoryDao()
            if (categoryDao.count() == 0) {
                val defaults = DefaultServiceCategories.ALL.mapIndexed { index, name ->
                    ServiceCategoryEntity(
                        name = name,
                        isDefault = true,
                        sortOrder = index
                    )
                }
                categoryDao.insertAll(defaults)
            }
        }
    }
}
