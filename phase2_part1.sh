#!/usr/bin/env bash
set -e

mkdir -p app/src/main/res/mipmap-anydpi-v26
mkdir -p app/src/main/res/drawable
mkdir -p app/src/main/res/xml
mkdir -p app/src/main/java/com/mahn/mony/core/finance
mkdir -p app/src/main/java/com/mahn/mony/core/storage
mkdir -p app/src/main/java/com/mahn/mony/data/local/db/dao
mkdir -p app/src/main/java/com/mahn/mony/data/local/db
mkdir -p app/src/main/java/com/mahn/mony/data/repository
mkdir -p app/src/main/java/com/mahn/mony/di

# ---------------------------------------------------------
# 1. أيقونة التطبيق الرسمية الفاخرة (التاج الذهبي وأوراق الغار)
# ---------------------------------------------------------
cat << 'EOF_MAHN' > app/src/main/res/drawable/ic_launcher_background.xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:pathData="M0,0h108v108h-108z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:type="radial"
                android:centerX="54"
                android:centerY="46"
                android:gradientRadius="68"
                android:startColor="#1A2C4E"
                android:centerColor="#0B1324"
                android:endColor="#05070B" />
        </aapt:attr>
    </path>
    <path
        android:pathData="M54,10 A44,44 0 1,1 53.99,10 Z"
        android:strokeWidth="1.6"
        android:strokeColor="#66D4AF37" />
</vector>
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/res/drawable/ic_launcher_foreground.xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">

    <!-- هالة ذهبية خلف الشعار -->
    <path android:pathData="M54,54m-28,0a28,28 0,1 1,56 0a28,28 0,1 1,-56 0">
        <aapt:attr name="android:fillColor">
            <gradient
                android:type="radial"
                android:centerX="54"
                android:centerY="54"
                android:gradientRadius="28"
                android:startColor="#44FFD700"
                android:endColor="#00FFD700" />
        </aapt:attr>
    </path>

    <!-- إكليل أوراق الغار الأيمن والأيسر -->
    <path
        android:pathData="M31,70 C24,62 23,49 29,39 C30,44 31,49 34,53 C30,57 30,63 34,68 Z"
        android:fillColor="#D4AF37" />
    <path
        android:pathData="M77,70 C84,62 85,49 79,39 C78,44 77,49 74,53 C78,57 78,63 74,68 Z"
        android:fillColor="#D4AF37" />

    <!-- التاج الملكي الذهبي -->
    <path
        android:pathData="M39,38 L42,27 L49,33 L54,24 L59,33 L66,27 L69,38 Z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:type="linear"
                android:startX="39"
                android:startY="24"
                android:endX="69"
                android:endY="38"
                android:startColor="#FFF3B0"
                android:centerColor="#FFD700"
                android:endColor="#B8860B" />
        </aapt:attr>
    </path>

    <!-- درع الحفظ الفاخر -->
    <path
        android:pathData="M36,42 L72,42 L72,61 C72,72 54,82 54,82 C54,82 36,72 36,61 Z"
        android:fillColor="#0E1729"
        android:strokeWidth="2.4"
        android:strokeColor="#FFD700" />

    <!-- حرف M الذهبي ثلاثي الأبعاد -->
    <path
        android:pathData="M43,68 L43,49 L48.5,49 L54,58.5 L59.5,49 L65,49 L65,68 L60.2,68 L60.2,57 L55.4,65 L52.6,65 L47.8,57 L47.8,68 Z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:type="linear"
                android:startX="43"
                android:startY="49"
                android:endX="65"
                android:endY="68"
                android:startColor="#FFF5C0"
                android:centerColor="#F5C542"
                android:endColor="#B8860B" />
        </aapt:attr>
    </path>
</vector>
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/res/xml/file_paths.xml
<?xml version="1.0" encoding="utf-8"?>
<paths>
    <files-path name="private_vault" path="private_vault/" />
</paths>
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/AndroidManifest.xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:name=".MahnMonyApp"
        android:allowBackup="false"
        android:fullBackupContent="false"
        android:icon="@mipmap/ic_launcher"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.MahnMony">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <provider
            android:name="androidx.core.content.FileProvider"
            android:authorities="${applicationId}.fileprovider"
            android:exported="false"
            android:grantUriPermissions="true">
            <meta-data
                android:name="android.support.FILE_PROVIDER_PATHS"
                android:resource="@xml/file_paths" />
        </provider>
    </application>
</manifest>
EOF_MAHN

# ---------------------------------------------------------
# 2. محرك العملات وأسعار الصرف والتصنيف التلقائي والمرفقات الخاصة
# ---------------------------------------------------------
cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/core/finance/CurrencyConverter.kt
package com.mahn.mony.core.finance

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

enum class AppCurrency(
    val code: String,
    val arabicName: String,
    val symbol: String
) {
    SYP("SYP", "الليرة السورية", "ل.س"),
    USD("USD", "الدولار الأمريكي", "$"),
    EUR("EUR", "اليورو", "€");

    companion object {
        fun fromCode(code: String): AppCurrency =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYP
    }
}

object CurrencyConverter {

    fun toSyp(amount: Double, currency: AppCurrency, usdToSyp: Double, eurToSyp: Double): Double {
        return when (currency) {
            AppCurrency.SYP -> amount
            AppCurrency.USD -> if (usdToSyp > 0.0) amount * usdToSyp else 0.0
            AppCurrency.EUR -> if (eurToSyp > 0.0) amount * eurToSyp else 0.0
        }
    }

    fun fromSyp(amountInSyp: Double, target: AppCurrency, usdToSyp: Double, eurToSyp: Double): Double {
        return when (target) {
            AppCurrency.SYP -> amountInSyp
            AppCurrency.USD -> if (usdToSyp > 0.0) amountInSyp / usdToSyp else 0.0
            AppCurrency.EUR -> if (eurToSyp > 0.0) amountInSyp / eurToSyp else 0.0
        }
    }

    fun convert(
        amount: Double,
        from: AppCurrency,
        to: AppCurrency,
        usdToSyp: Double,
        eurToSyp: Double
    ): Double {
        if (from == to) return amount
        val inSyp = toSyp(amount, from, usdToSyp, eurToSyp)
        return fromSyp(inSyp, to, usdToSyp, eurToSyp)
    }

    fun format(amount: Double, currency: AppCurrency, compact: Boolean = false): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        val pattern = if (currency == AppCurrency.SYP) "#,##0" else "#,##0.00"
        val formatted = if (compact && kotlin.math.abs(amount) >= 1_000_000.0) {
            DecimalFormat("#,##0.##", symbols).format(amount / 1_000_000.0) + "M"
        } else {
            DecimalFormat(pattern, symbols).format(amount)
        }
        return when (currency) {
            AppCurrency.SYP -> "$formatted ل.س"
            AppCurrency.USD -> "$$formatted"
            AppCurrency.EUR -> "€$formatted"
        }
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/core/finance/AutoCategoryClassifier.kt
package com.mahn.mony.core.finance

import com.mahn.mony.data.local.db.entities.CategoryEntity

/**
 * محرك التصنيف التلقائي الذكي للمصروفات بناءً على الوصف والملاحظة
 * (يعمل محلياً دون إنترنت بسرعة عالية مع إمكانية التعديل اليدوي قبل الحفظ).
 */
object AutoCategoryClassifier {

    private val keywordRules: List<Pair<String, List<String>>> = listOf(
        "الطعام" to listOf("طعام", "اكل", "أكل", "غداء", "فطور", "عشاء", "خبز", "لحم", "فروج", "مطعم", "شاورما", "فلافل", "بقالة", "خضار", "فواكه", "سندويش", "food", "pizza"),
        "الشراب" to listOf("شراب", "قهوة", "شاي", "عصير", "ماء", "مياه", "كافيه", "نسكافيه", "بيبسي", "كولا", "حليب", "لبن", "coffee", "tea"),
        "المواصلات" to listOf("مواصلات", "تكسي", "تاكسي", "سرفيس", "باص", "بولمان", "بنزين", "مازوت", "كراج", "سيارة", "توصيل", "اجرة", "أجرة", "نقل", "uber"),
        "الملابس" to listOf("ملابس", "لباس", "قميص", "بنطال", "حذاء", "كنزة", "جاكيت", "عباية", "فستان", "ثياب", "بنطلون", "جوارب", "clothes"),
        "الدراسة" to listOf("دراسة", "جامعة", "مدرسة", "كتاب", "دفتر", "قلم", "قرطاسية", "دورة", "معهد", "قسط", "محاضرة", "طبع", "تصوير ورق", "study"),
        "الصحة" to listOf("صحة", "دواء", "صيدلية", "طبيب", "دكتور", "مشفى", "مستشفى", "تحليل", "اشعة", "أشعة", "أسنان", "اسنان", "علاج", "فيتامين"),
        "الترفيه" to listOf("ترفيه", "سينما", "لعبة", "العاب", "ألعاب", "رحلة", "سفر", "حديقة", "نزهة", "ملعب", "مسبح", "تذكرة", "اشتراك لعبة"),
        "المشتريات" to listOf("مشتريات", "تسوق", "سوبرماركت", "مول", "هاتف", "شاحن", "سماعة", "هدية", "ساعة", "اكسسوار", "أغراض"),
        "المنزل" to listOf("منزل", "بيت", "ايجار", "إيجار", "كهرباء", "انترنت", "إنترنت", "واي فاي", "غاز", "تنظيف", "مسحوق", "صيانة", "أثاث", "فواتير")
    )

    fun suggestCategory(note: String, expenseCategories: List<CategoryEntity>): CategoryEntity? {
        if (expenseCategories.isEmpty()) return null
        val normalized = note.trim().lowercase()
        if (normalized.isEmpty()) return null

        for ((targetName, keywords) in keywordRules) {
            if (keywords.any { kw -> normalized.contains(kw) }) {
                val match = expenseCategories.firstOrNull { it.name.contains(targetName) }
                if (match != null) return match
            }
        }
        // بحث مباشر عن اسم أي تصنيف مخصص أضافه المستخدم
        return expenseCategories.firstOrNull { cat ->
            normalized.contains(cat.name.trim().lowercase())
        }
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/core/storage/PrivateMediaManager.kt
package com.mahn.mony.core.storage

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrivateMediaManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private fun ensureVaultDir(accountId: String): File {
        val root = File(context.filesDir, "private_vault")
        if (!root.exists()) root.mkdirs()
        val noMedia = File(root, ".nomedia")
        if (!noMedia.exists()) noMedia.createNewFile()
        val accountDir = File(root, accountId)
        if (!accountDir.exists()) accountDir.mkdirs()
        return accountDir
    }

    suspend fun saveProfileAvatar(accountId: String, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val dir = ensureVaultDir(accountId)
                dir.listFiles { file -> file.name.startsWith("avatar_") }?.forEach { it.delete() }
                val dest = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                } ?: return@withContext null
                dest.absolutePath
            } catch (_: Exception) { null }
        }

    fun createPrivateCameraOutput(accountId: String, prefix: String): Pair<File, Uri> {
        val dir = ensureVaultDir(accountId)
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return file to uri
    }

    suspend fun copyPickedAttachment(accountId: String, sourceUri: Uri, prefix: String): String? =
        withContext(Dispatchers.IO) {
            try {
                val dir = ensureVaultDir(accountId)
                val dest = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                } ?: return@withContext null
                dest.absolutePath
            } catch (_: Exception) { null }
        }

    fun deleteAccountMedia(accountId: String) {
        val dir = File(File(context.filesDir, "private_vault"), accountId)
        if (dir.exists()) dir.deleteRecursively()
    }
}
EOF_MAHN

# ---------------------------------------------------------
# 3. DAO + Database + Repository (المرحلة الثانية)
# ---------------------------------------------------------
cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/data/local/db/dao/FinanceDao.kt
package com.mahn.mony.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.mahn.mony.data.local.db.entities.ActivityLogEntity
import com.mahn.mony.data.local.db.entities.CategoryEntity
import com.mahn.mony.data.local.db.entities.ExchangeRateSnapshotEntity
import com.mahn.mony.data.local.db.entities.TransactionEntity
import com.mahn.mony.data.local.db.entities.WalletEntity
import com.mahn.mony.data.local.db.entities.WalletTransferEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {

    // أسعار الصرف
    @Query("SELECT * FROM exchange_rate_snapshots WHERE accountId = :accountId ORDER BY effectiveAtEpochMs DESC LIMIT 1")
    fun observeLatestExchangeRate(accountId: String): Flow<ExchangeRateSnapshotEntity?>

    @Query("SELECT * FROM exchange_rate_snapshots WHERE accountId = :accountId ORDER BY effectiveAtEpochMs DESC LIMIT 1")
    suspend fun getLatestExchangeRate(accountId: String): ExchangeRateSnapshotEntity?

    @Query("SELECT * FROM exchange_rate_snapshots WHERE accountId = :accountId ORDER BY effectiveAtEpochMs DESC LIMIT 30")
    fun observeExchangeRateHistory(accountId: String): Flow<List<ExchangeRateSnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExchangeRate(snapshot: ExchangeRateSnapshotEntity)

    // المحافظ
    @Query("SELECT * FROM wallets WHERE accountId = :accountId AND isDeleted = 0 ORDER BY createdAtEpochMs ASC")
    fun observeWallets(accountId: String): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets WHERE walletId = :walletId AND accountId = :accountId AND isDeleted = 0 LIMIT 1")
    suspend fun getWalletById(accountId: String, walletId: String): WalletEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallet(wallet: WalletEntity)

    @Update
    suspend fun updateWallet(wallet: WalletEntity)

    @Query("UPDATE wallets SET balance = balance + :delta, updatedAtEpochMs = :now WHERE walletId = :walletId AND accountId = :accountId")
    suspend fun adjustWalletBalance(accountId: String, walletId: String, delta: Double, now: Long = System.currentTimeMillis())

    @Query("UPDATE wallets SET isDeleted = 1, updatedAtEpochMs = :now WHERE walletId = :walletId AND accountId = :accountId")
    suspend fun softDeleteWallet(accountId: String, walletId: String, now: Long = System.currentTimeMillis())

    // التصنيفات ومصادر الدخل
    @Query("SELECT * FROM categories WHERE accountId = :accountId AND isDeleted = 0 ORDER BY isDefault DESC, name ASC")
    fun observeCategories(accountId: String): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories WHERE accountId = :accountId AND isDeleted = 0")
    suspend fun getCategoryCount(accountId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Query("UPDATE categories SET isDeleted = 1, updatedAtEpochMs = :now WHERE categoryId = :categoryId AND accountId = :accountId")
    suspend fun softDeleteCategory(accountId: String, categoryId: String, now: Long = System.currentTimeMillis())

    // المعاملات (الدخل والمصروفات)
    @Query("SELECT * FROM transactions WHERE accountId = :accountId AND isDeleted = 0 ORDER BY occurredAtEpochMs DESC")
    fun observeTransactions(accountId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE transactionId = :txId AND accountId = :accountId AND isDeleted = 0 LIMIT 1")
    suspend fun getTransactionById(accountId: String, txId: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: TransactionEntity)

    @Update
    suspend fun updateTransaction(tx: TransactionEntity)

    @Query("UPDATE transactions SET isDeleted = 1, updatedAtEpochMs = :now WHERE transactionId = :txId AND accountId = :accountId")
    suspend fun softDeleteTransaction(accountId: String, txId: String, now: Long = System.currentTimeMillis())

    // التحويلات بين المحافظ
    @Query("SELECT * FROM wallet_transfers WHERE accountId = :accountId AND isDeleted = 0 ORDER BY occurredAtEpochMs DESC")
    fun observeTransfers(accountId: String): Flow<List<WalletTransferEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransfer(transfer: WalletTransferEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLog(log: ActivityLogEntity)

    @Transaction
    suspend fun recordTransactionAndUpdateWallet(tx: TransactionEntity, log: ActivityLogEntity) {
        insertTransaction(tx)
        if (!tx.isScheduled && tx.isConfirmed) {
            val delta = if (tx.flowType == "INCOME") tx.amount else -tx.amount
            adjustWalletBalance(tx.accountId, tx.walletId, delta, tx.updatedAtEpochMs)
        }
        insertActivityLog(log)
    }

    @Transaction
    suspend fun updateTransactionAndAdjustWallets(
        oldTx: TransactionEntity,
        newTx: TransactionEntity,
        log: ActivityLogEntity
    ) {
        if (!oldTx.isScheduled && oldTx.isConfirmed) {
            val revertDelta = if (oldTx.flowType == "INCOME") -oldTx.amount else oldTx.amount
            adjustWalletBalance(oldTx.accountId, oldTx.walletId, revertDelta, newTx.updatedAtEpochMs)
        }
        updateTransaction(newTx)
     
