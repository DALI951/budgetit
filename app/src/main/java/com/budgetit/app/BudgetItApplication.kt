package com.budgetit.app

import android.app.Application
import com.budgetit.app.data.db.BudgetItDatabase
import com.budgetit.app.data.prefs.PreferencesManager
import com.budgetit.app.data.repository.BudgetRepository
import com.budgetit.app.update.UpdateManager
import com.budgetit.app.worker.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BudgetItApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: BudgetItDatabase
        private set
    lateinit var preferencesManager: PreferencesManager
        private set
    lateinit var repository: BudgetRepository
        private set
    lateinit var updateManager: UpdateManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = BudgetItDatabase.getInstance(this)
        preferencesManager = PreferencesManager(this)
        repository = BudgetRepository(database, preferencesManager)
        updateManager = UpdateManager(this)

        ReminderScheduler.ensureChannel(this)
        ReminderScheduler.ensureRecurringWorker(this)

        applicationScope.launch {
            repository.ensureInitialized()
            repository.processDueRecurringTransactions()
        }
    }
}
