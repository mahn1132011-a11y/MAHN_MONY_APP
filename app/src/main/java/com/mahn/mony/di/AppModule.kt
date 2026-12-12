package com.mahn.mony.di

import android.content.Context
import androidx.room.Room
import com.mahn.mony.data.local.db.MahnMonyDatabase
import com.mahn.mony.data.local.db.dao.AccountDao
import com.mahn.mony.data.local.db.dao.FinanceDao
import com.mahn.mony.data.repository.*
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MahnMonyDatabase =
        Room.databaseBuilder(context, MahnMonyDatabase::class.java, "mahn_mony_secure.db").build()

    @Provides fun provideAccountDao(db: MahnMonyDatabase): AccountDao = db.accountDao()
    @Provides fun provideFinanceDao(db: MahnMonyDatabase): FinanceDao = db.financeDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindAccountRepository(impl: AccountRepositoryImpl): AccountRepository
    @Binds @Singleton abstract fun bindFinanceRepository(impl: FinanceRepositoryImpl): FinanceRepository
}
