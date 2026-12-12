package com.mahn.mony.data.local.db.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "exchange_rate_snapshots",
    foreignKeys = [ForeignKey(entity = UserAccountEntity::class, parentColumns = ["accountId"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["accountId", "effectiveAtEpochMs"])]
)
data class ExchangeRateSnapshotEntity(
    @PrimaryKey val rateId: String = UUID.randomUUID().toString(),
    val accountId: String,
    val usdToSyp: Double,
    val eurToSyp: Double,
    val effectiveAtEpochMs: Long = System.currentTimeMillis(),
    val syncId: String = UUID.randomUUID().toString(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "wallets",
    foreignKeys = [ForeignKey(entity = UserAccountEntity::class, parentColumns = ["accountId"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["accountId"])]
)
data class WalletEntity(
    @PrimaryKey val walletId: String = UUID.randomUUID().toString(),
    val accountId: String,
    val name: String,
    val walletType: String,
    val iconKey: String,
    val currencyCode: String,
    val balance: Double = 0.0,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val syncId: String = UUID.randomUUID().toString(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "categories",
    foreignKeys = [ForeignKey(entity = UserAccountEntity::class, parentColumns = ["accountId"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["accountId", "flowType"])]
)
data class CategoryEntity(
    @PrimaryKey val categoryId: String = UUID.randomUUID().toString(),
    val accountId: String,
    val name: String,
    val flowType: String,
    val iconKey: String,
    val colorHex: Long,
    val isDefault: Boolean = false,
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val syncId: String = UUID.randomUUID().toString(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "transactions",
    foreignKeys = [ForeignKey(entity = UserAccountEntity::class, parentColumns = ["accountId"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["accountId", "occurredAtEpochMs"]), Index(value = ["syncId"], unique = true)]
)
data class TransactionEntity(
    @PrimaryKey val transactionId: String = UUID.randomUUID().toString(),
    val accountId: String,
    val walletId: String,
    val categoryId: String,
    val flowType: String,
    val amount: Double,
    val currencyCode: String,
    val usdToSypAtTime: Double,
    val eurToSypAtTime: Double,
    val amountInSypAtTime: Double,
    val note: String? = null,
    val attachmentPath: String? = null,
    val isScheduled: Boolean = false,
    val isConfirmed: Boolean = true,
    val occurredAtEpochMs: Long,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val syncId: String = UUID.randomUUID().toString(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "wallet_transfers",
    foreignKeys = [ForeignKey(entity = UserAccountEntity::class, parentColumns = ["accountId"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["accountId", "occurredAtEpochMs"])]
)
data class WalletTransferEntity(
    @PrimaryKey val transferId: String = UUID.randomUUID().toString(),
    val accountId: String,
    val fromWalletId: String,
    val toWalletId: String,
    val sentAmount: Double,
    val sentCurrency: String,
    val receivedAmount: Double,
    val receivedCurrency: String,
    val usdToSypAtTime: Double,
    val eurToSypAtTime: Double,
    val note: String? = null,
    val occurredAtEpochMs: Long = System.currentTimeMillis(),
    val syncId: String = UUID.randomUUID().toString(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "activity_logs",
    foreignKeys = [ForeignKey(entity = UserAccountEntity::class, parentColumns = ["accountId"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["accountId", "createdAtEpochMs"])]
)
data class ActivityLogEntity(
    @PrimaryKey val logId: String = UUID.randomUUID().toString(),
    val accountId: String,
    val actionType: String,
    val descriptionArabic: String,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
