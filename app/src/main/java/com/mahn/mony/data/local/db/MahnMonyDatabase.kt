package com.mahn.mony.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.mahn.mony.data.local.db.dao.AccountDao
import com.mahn.mony.data.local.db.dao.FinanceDao
import com.mahn.mony.data.local.db.entities.*

@Database(
    entities = [
        UserAccountEntity::class, AccountPreferencesEntity::class, ExchangeRateSnapshotEntity::class,
        WalletEntity::class, CategoryEntity::class, TransactionEntity::class,
        WalletTransferEntity::class, ActivityLogEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class MahnMonyDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun financeDao(): FinanceDao
}
