package com.mahn.mony.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.mahn.mony.data.local.db.dao.AccountDao
import com.mahn.mony.data.local.db.entities.AccountPreferencesEntity
import com.mahn.mony.data.local.db.entities.ActivityLogEntity
import com.mahn.mony.data.local.db.entities.CategoryEntity
import com.mahn.mony.data.local.db.entities.ExchangeRateSnapshotEntity
import com.mahn.mony.data.local.db.entities.TransactionEntity
import com.mahn.mony.data.local.db.entities.UserAccountEntity
import com.mahn.mony.data.local.db.entities.WalletEntity
import com.mahn.mony.data.local.db.entities.WalletTransferEntity

@Database(
    entities = [
        UserAccountEntity::class,
        AccountPreferencesEntity::class,
        ExchangeRateSnapshotEntity::class,
        WalletEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        WalletTransferEntity::class,
        ActivityLogEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class MahnMonyDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
}
