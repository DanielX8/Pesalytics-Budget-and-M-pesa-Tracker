package com.pesalytics

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.pesalytics.data.AppDatabase
import com.pesalytics.data.PesaRepository
import com.pesalytics.workers.DailySpendWorker
import com.pesalytics.workers.WeeklyReportWorker
import com.pesalytics.workers.MonthlyReportWorker
import java.util.Calendar
import java.util.concurrent.TimeUnit

class PesalyticsApplication : Application(), androidx.work.Configuration.Provider {
    // Lets WorkManager initialise on demand (also what makes Robolectric tests start).
    override val workManagerConfiguration: androidx.work.Configuration
        get() = androidx.work.Configuration.Builder().build()

    val database by lazy { AppDatabase.getDatabase(this) }
    val repository by lazy {
        PesaRepository(
            database.transactionDao(),
            database.billDao(),
            database.budgetDao(),
            database.customRuleDao(),
            database.goalDao(),
            database
        )
    }
    val subscriptionManager by lazy { com.pesalytics.data.billing.SubscriptionManager(this) }

    override fun onCreate() {
        super.onCreate()
        scheduleWorkers()
    }

    private fun scheduleWorkers() {
        val wm = WorkManager.getInstance(this)

        // Daily spend & smart insights briefing (alternates between 8:00 AM morning and 7:30 PM evening).
        // Uses a OneTimeWorkRequest to avoid DST drift (re-schedules itself in doWork).
        val nextSlotDelay = minOf(delayUntilTime(8, 0), delayUntilTime(19, 30))
        wm.enqueueUniqueWork(
            "daily_spend_notification",
            androidx.work.ExistingWorkPolicy.KEEP,
            androidx.work.OneTimeWorkRequestBuilder<DailySpendWorker>()
                .setInitialDelay(nextSlotDelay, TimeUnit.MILLISECONDS)
                .addTag("daily_spend_notification")
                .build()
        )

        // Weekly on Sunday at 8:00 PM — weekly recap + upcoming bills
        wm.enqueueUniquePeriodicWork(
            "weekly_report",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<WeeklyReportWorker>(7, TimeUnit.DAYS)
                .setInitialDelay(delayUntilWeekday(Calendar.SUNDAY, 20, 0), TimeUnit.MILLISECONDS)
                .addTag("weekly_report")
                .build()
        )

        // Monthly on the 1st at 9:00 AM — monthly summary + goal progress.
        // We use a OneTimeWorkRequest (not Periodic) because WorkManager's periodic
        // scheduler counts elapsed time (30 days) rather than calendar days. Over
        // several months the report would drift and arrive on the wrong date.
        // MonthlyReportWorker re-enqueues itself at the end of each run, always
        // computing the exact delay to the 1st of the next calendar month.
        wm.enqueueUniqueWork(
            "monthly_report",
            androidx.work.ExistingWorkPolicy.KEEP,
            androidx.work.OneTimeWorkRequestBuilder<MonthlyReportWorker>()
                .setInitialDelay(delayUntilFirstOfNextMonth(9, 0), TimeUnit.MILLISECONDS)
                .addTag("monthly_report")
                .build()
        )
    }

    /** Delay in ms until the next occurrence of [hour]:[minute] today or tomorrow. */
    private fun delayUntilTime(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis - now.timeInMillis
    }

    /** Delay in ms until the next [dayOfWeek] at [hour]:[minute]. */
    private fun delayUntilWeekday(dayOfWeek: Int, hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, dayOfWeek)
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) add(Calendar.WEEK_OF_YEAR, 1)
        }
        return target.timeInMillis - now.timeInMillis
    }

    /** Delay in ms until the 1st of next month at [hour]:[minute]. */
    private fun delayUntilFirstOfNextMonth(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, 1)
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        return target.timeInMillis - now.timeInMillis
    }
}
