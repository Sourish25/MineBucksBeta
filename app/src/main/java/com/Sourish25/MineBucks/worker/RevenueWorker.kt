package com.Sourish25.MineBucks.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.Sourish25.MineBucks.ModRevenueApplication
import com.Sourish25.MineBucks.data.database.RevenueSnapshot
import com.Sourish25.MineBucks.ui.RevenueViewModel
import kotlinx.coroutines.flow.first

class RevenueWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val application = applicationContext as ModRevenueApplication
        val repository = application.repository
        val dataStoreManager = application.dataStoreManager
        val revenueDao = application.database.revenueDao()

        return try {
            // 0. Rate Limiting Check
            val lastCallTime = dataStoreManager.lastApiCallTime.first()
            if (System.currentTimeMillis() - lastCallTime < dataStoreManager.RATE_LIMIT_MS) {
                return Result.retry()
            }
            dataStoreManager.saveLastApiCallTime(System.currentTimeMillis())

            // 1. Fetch Data
            val modResult = try {
                repository.getModrinthRevenue()
            } catch (e: Exception) {
                android.util.Log.e("RevenueWorker", "Error fetching Modrinth revenue", e)
                null
            }

            val cfRevenue = try {
                repository.getCurseForgeRevenueInUSD()
            } catch (e: Exception) {
                android.util.Log.e("RevenueWorker", "Error fetching CurseForge revenue", e)
                null
            }

            // 2. Validate User Context
            val token = dataStoreManager.modrinthToken.first()
            if (token.isNullOrBlank()) {
                return Result.failure()
            }

            // 3. Get Robust User ID
            val userId = dataStoreManager.userId.first() ?: ""

            val cleanUserId = if (userId.isBlank()) {
                val tokenForHash = token ?: ""
                val hash = try {
                    val digest = java.security.MessageDigest.getInstance("SHA-256")
                    val bytes = digest.digest(tokenForHash.toByteArray())
                    bytes.joinToString("") { "%02x".format(it) }
                } catch (e: Exception) {
                    dataStoreManager.getOrCreateDeviceId()
                }
                "auto_generated_$hash"
            } else {
                userId
            }

            // 4. Create Snapshot Object
            if (modResult != null || cfRevenue != null) {
                val safeMod = modResult?.totalAmount ?: 0.0
                val safeCf = cfRevenue ?: 0.0

                // Basic validation
                if (safeMod > 10000000 || safeCf > 10000000) {
                    android.util.Log.e("RevenueWorker", "Unreasonably large amount detected: mod=$safeMod, cf=$safeCf")
                    return@try Result.failure()
                }
                if (safeMod < 0 || safeCf < 0) {
                    android.util.Log.w("RevenueWorker", "Negative revenue rejected (possible refund): mod=$safeMod, cf=$safeCf")
                    application.auditManager.logError("RevenueWorker", "Negative revenue rejected: mod=$safeMod, cf=$safeCf")
                    return@try Result.failure()
                }

                val snapshot = RevenueSnapshot(
                    timestamp = System.currentTimeMillis(),
                    modrinthRevenue = safeMod,
                    curseForgeRevenue = safeCf,
                    currency = "USD",
                    userId = cleanUserId
                )

                // 5. Smart Save (Debounce)
                val lastSnapshot = revenueDao.getLatestSnapshot(userId)
                val currentTotalUSD = safeMod + safeCf
                val lastTotalUSD = (lastSnapshot?.modrinthRevenue ?: 0.0) + (lastSnapshot?.curseForgeRevenue ?: 0.0)
                val timeDiff = System.currentTimeMillis() - (lastSnapshot?.timestamp ?: 0L)

                // Cleanup old snapshots (older than 1 year) - always run, not just on save
                val oneYearAgo = System.currentTimeMillis() - (RevenueViewModel.DAY_MILLIS * 365)
                val deletedCount = revenueDao.deleteOldSnapshots(oneYearAgo)
                application.auditManager.logDBCleanup(deletedCount)

                var snapshotSaved = false
                if (lastSnapshot == null || kotlin.math.abs(currentTotalUSD - lastTotalUSD) > 0.001 || timeDiff > 3600000) {
                    revenueDao.insertSnapshot(snapshot)
                    application.auditManager.logSnapshotSaved(currentTotalUSD, "Modrinth+CurseForge")
                    snapshotSaved = true

                    // Save last known total and timestamps in a single batched edit
                    dataStoreManager.saveSnapshotMetadata(currentTotalUSD, System.currentTimeMillis())

                    // NOTIFICATION
                    if (lastSnapshot != null && currentTotalUSD > lastTotalUSD) {
                        val notificationsEnabled = dataStoreManager.notificationsEnabled.first()
                        if (notificationsEnabled) {
                            val diffUSD = currentTotalUSD - lastTotalUSD
                            val threshold = dataStoreManager.notificationThreshold.first()
                            if (diffUSD >= threshold) {
                                val targetCurrency = dataStoreManager.targetCurrency.first()
                                val diffConverted = repository.convertCurrency(diffUSD) ?: diffUSD
                                sendRevenueNotification(applicationContext, diffConverted, if (diffConverted == diffUSD) "USD" else targetCurrency)
                            }
                        }
                    }
                }

                // WIDGET UPDATE (only if new snapshot saved)
                if (snapshotSaved) {
                    val targetCurrency = dataStoreManager.targetCurrency.first()
                    val totalConverted = repository.convertCurrency(currentTotalUSD)
                    val displayCurrency = if (totalConverted != null) targetCurrency else "USD"
                    val totalForWidget = totalConverted ?: currentTotalUSD
                    updateWidget(applicationContext, totalForWidget, displayCurrency)
                }
            }

            Result.success()
        } catch (e: Exception) {
            android.util.Log.e("RevenueWorker", "Worker error", e)
            application.auditManager.logError("RevenueWorker", e.message ?: "")
            if (e is java.io.IOException || e is java.net.SocketTimeoutException || e is java.net.UnknownHostException) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }

    private suspend fun updateWidget(context: Context, total: Double, currency: String) {
        com.Sourish25.MineBucks.widget.RevenueWidget.updateRevenueWidget(context, total, currency)
    }

    private fun sendRevenueNotification(context: Context, amountDiff: Double, currency: String) {
        val channelId = "revenue_updates"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                channelId, "Revenue Updates", android.app.NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val formatted = if (currency == "USD") "$%.2f".format(amountDiff) else "$amountDiff $currency"

        val intent = android.content.Intent(context, com.Sourish25.MineBucks.MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = android.app.PendingIntent.getActivity(
            context, 0, intent, android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val notificationTitle = context.getString(com.Sourish25.MineBucks.R.string.notification_title_revenue_increase)
        val notificationText = context.getString(com.Sourish25.MineBucks.R.string.notification_text_revenue_increase, formatted)

        val notification = androidx.core.app.NotificationCompat.Builder(context, channelId)
            .setSmallIcon(com.Sourish25.MineBucks.R.drawable.ic_notification_pixel)
            .setContentTitle(notificationTitle)
            .setContentText(notificationText)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }
}

