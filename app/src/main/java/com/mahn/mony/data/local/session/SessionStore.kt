package com.mahn.mony.data.local.session

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mahn.mony.core.security.KeystoreCryptoManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sessionDataStore by preferencesDataStore(name = "mahn_mony_secure_session")

@Singleton
class SessionStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cryptoManager: KeystoreCryptoManager
) {
    private object Keys {
        val LAST_SELECTED_ACCOUNT_ID = stringPreferencesKey("enc_last_account_id")
        val ACTIVE_LOGGED_IN_ACCOUNT_ID = stringPreferencesKey("enc_active_account_id")
    }

    val activeAccountIdFlow: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_LOGGED_IN_ACCOUNT_ID]?.let { cryptoManager.decrypt(it) }
    }

    val lastSelectedAccountIdFlow: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.LAST_SELECTED_ACCOUNT_ID]?.let { cryptoManager.decrypt(it) }
    }

    suspend fun getActiveAccountId(): String? = activeAccountIdFlow.first()

    suspend fun setLastSelectedAccountId(accountId: String) {
        val encrypted = cryptoManager.encrypt(accountId)
        context.sessionDataStore.edit { it[Keys.LAST_SELECTED_ACCOUNT_ID] = encrypted }
    }

    suspend fun setActiveAccountId(accountId: String?) {
        context.sessionDataStore.edit { prefs ->
            if (accountId == null) {
                prefs.remove(Keys.ACTIVE_LOGGED_IN_ACCOUNT_ID)
            } else {
                val enc = cryptoManager.encrypt(accountId)
                prefs[Keys.ACTIVE_LOGGED_IN_ACCOUNT_ID] = enc
                prefs[Keys.LAST_SELECTED_ACCOUNT_ID] = enc
            }
        }
    }
}
