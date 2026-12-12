package com.mahn.mony.data.local.db.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.mahn.mony.core.theme.AnimationIntensity
import com.mahn.mony.core.theme.AppThemeId
import com.mahn.mony.core.theme.BackgroundStyle
import com.mahn.mony.core.theme.BalanceDisplayMode
import com.mahn.mony.core.theme.CardVisualStyle
import com.mahn.mony.core.theme.DashboardSection
import com.mahn.mony.core.theme.IconPackStyle
import com.mahn.mony.core.theme.ThemeAppearanceMode
import java.util.UUID

@Entity(
    tableName = "user_accounts",
    indices = [
        Index(value = ["username"], unique = true),
        Index(value = ["syncId"], unique = true)
    ]
)
data class UserAccountEntity(
    @PrimaryKey val accountId: String = UUID.randomUUID().toString(),
    val username: String,
    val passwordHash: String,
    val passwordSalt: String,
    val avatarPath: String? = null,
    val logoId: String = "CROWN_GOLD",
    val failedLoginAttempts: Int = 0,
    val lockedUntilEpochMs: Long = 0L,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val syncId: String = UUID.randomUUID().toString(),
    val syncVersion: Long = 1L,
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "account_preferences",
    foreignKeys = [
        ForeignKey(
            entity = UserAccountEntity::class,
            parentColumns = ["accountId"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class AccountPreferencesEntity(
    @PrimaryKey val accountId: String,
    val themeId: String = AppThemeId.BLACK_GOLD.name,
    val appearanceMode: String = ThemeAppearanceMode.DARK.name,
    val backgroundStyle: String = BackgroundStyle.RADIAL_GLOW.name,
    val cardStyle: String = CardVisualStyle.METALLIC_3D.name,
    val balanceDisplayMode: String = BalanceDisplayMode.FULL.name,
    val animationIntensity: String = AnimationIntensity.CINEMATIC_3D.name,
    val iconPackStyle: String = IconPackStyle.FILLED_3D.name,
    val sectionOrderCsv: String = DashboardSection.entries.joinToString(",") { it.name },
    val primaryDisplayCurrency: String = "SYP",
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.65f,
    val autoLockSeconds: Int = 120,
    val autoLogoutMinutes: Int = 15,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)
