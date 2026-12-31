package com.example.data

import android.content.Context
import com.example.backup.BackupManager
import com.example.database.CoolTechDatabase
import com.example.repositories.CoolTechRepository

class AppContainer(context: Context) {
    val database: CoolTechDatabase by lazy {
        CoolTechDatabase.getInstance(context)
    }

    val repository: CoolTechRepository by lazy {
        CoolTechRepository(database)
    }

    val backupManager: BackupManager by lazy {
        BackupManager(database)
    }
}
