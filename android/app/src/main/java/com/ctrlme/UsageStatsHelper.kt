package com.ctrlme

import android.app.usage.UsageStatsManager
import android.content.Context
import java.util.*
import java.util.concurrent.TimeUnit

/** Helper class for managing app usage statistics */
class UsageStatsHelper(private val context: Context) {

    private val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    /** Get today's usage time for a specific app in minutes */
    fun getTodayUsageTime(packageName: String): Long {
        return try {
            // Try multiple time ranges to get usage data
            val usageTime = getTodayUsageTimeInternal(packageName)
            if (usageTime > 0) {
                usageTime
            } else {
                // Fallback: try last 24 hours if today returns 0
                getLast24HoursUsageTime(packageName)
            }
        } catch (e: Exception) {
            // If there's any error, return 0
            0L
        }
    }

    private fun getTodayUsageTimeInternal(packageName: String): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val startTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()

        val usageStats =
                usageStatsManager.queryUsageStats(
                        UsageStatsManager.INTERVAL_DAILY,
                        startTime,
                        endTime
                )

        val appUsage = usageStats.find { it.packageName == packageName }
        return TimeUnit.MILLISECONDS.toMinutes(appUsage?.totalTimeInForeground ?: 0)
    }

    private fun getLast24HoursUsageTime(packageName: String): Long {
        val endTime = System.currentTimeMillis()
        val startTime = endTime - TimeUnit.HOURS.toMillis(24)

        // Try different intervals to get usage data
        val intervals =
                listOf(
                        UsageStatsManager.INTERVAL_DAILY,
                        UsageStatsManager.INTERVAL_WEEKLY,
                        UsageStatsManager.INTERVAL_BEST
                )

        for (interval in intervals) {
            try {
                val usageStats = usageStatsManager.queryUsageStats(interval, startTime, endTime)

                val appUsage = usageStats.find { it.packageName == packageName }
                val usageTime =
                        TimeUnit.MILLISECONDS.toMinutes(appUsage?.totalTimeInForeground ?: 0)

                if (usageTime > 0) {
                    return usageTime
                }
            } catch (e: Exception) {
                // Continue to next interval
                continue
            }
        }

        return 0L
    }

    /** Get usage statistics for all apps today */
    fun getTodayUsageStats(): Map<String, Long> {
        return try {
            val todayStats = getTodayUsageStatsInternal()
            if (todayStats.values.any { it > 0 }) {
                todayStats
            } else {
                // Fallback: try last 24 hours if today returns empty
                getLast24HoursUsageStats()
            }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun getTodayUsageStatsInternal(): Map<String, Long> {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val startTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()

        val usageStats =
                usageStatsManager.queryUsageStats(
                        UsageStatsManager.INTERVAL_DAILY,
                        startTime,
                        endTime
                )

        return usageStats
                .associate {
                    it.packageName to TimeUnit.MILLISECONDS.toMinutes(it.totalTimeInForeground)
                }
                .filter { it.value > 0 }
    }

    private fun getLast24HoursUsageStats(): Map<String, Long> {
        val endTime = System.currentTimeMillis()
        val startTime = endTime - TimeUnit.HOURS.toMillis(24)

        val usageStats =
                usageStatsManager.queryUsageStats(
                        UsageStatsManager.INTERVAL_DAILY,
                        startTime,
                        endTime
                )

        return usageStats
                .associate {
                    it.packageName to TimeUnit.MILLISECONDS.toMinutes(it.totalTimeInForeground)
                }
                .filter { it.value > 0 }
    }

    /** Check if usage stats permission is properly granted */
    fun hasUsageStatsPermission(): Boolean {
        return try {
            val endTime = System.currentTimeMillis()
            val startTime = endTime - TimeUnit.HOURS.toMillis(1) // Check last hour

            val usageStats =
                    usageStatsManager.queryUsageStats(
                            UsageStatsManager.INTERVAL_DAILY,
                            startTime,
                            endTime
                    )

            // If we can query stats, permission is granted
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Get debug information about usage stats */
    fun getDebugInfo(): String {
        return try {
            val endTime = System.currentTimeMillis()
            val startTime = endTime - TimeUnit.DAYS.toMillis(7) // Last 7 days for better data

            val usageStats =
                    usageStatsManager.queryUsageStats(
                            UsageStatsManager.INTERVAL_BEST,
                            startTime,
                            endTime
                    )

            val totalApps = usageStats.size
            val appsWithUsage = usageStats.count { it.totalTimeInForeground > 0 }
            val topApps =
                    usageStats
                            .filter { it.totalTimeInForeground > 0 }
                            .sortedByDescending { it.totalTimeInForeground }
                            .take(3)
                            .map {
                                val minutes =
                                        TimeUnit.MILLISECONDS.toMinutes(it.totalTimeInForeground)
                                val appName = it.packageName.substringAfterLast(".")
                                "$appName: ${minutes}m"
                            }

            val permissionStatus = if (hasUsageStatsPermission()) "✅ Granted" else "❌ Not granted"

            "Permission: $permissionStatus\nTotal apps: $totalApps\nApps with usage: $appsWithUsage\nTop apps (7 days): ${topApps.joinToString(", ")}"
        } catch (e: Exception) {
            "Error: ${e.message}"
        }
    }

    /** Check if an app has exceeded its time limit today */
    fun hasExceededTimeLimit(packageName: String, timeLimitMinutes: Int): Boolean {
        val usageTime = getTodayUsageTime(packageName)
        return usageTime >= timeLimitMinutes
    }

    /** Get remaining time for an app in minutes */
    fun getRemainingTime(packageName: String, timeLimitMinutes: Int): Long {
        val usageTime = getTodayUsageTime(packageName)
        return maxOf(0, timeLimitMinutes - usageTime)
    }

    /** Get usage statistics for the past week */
    fun getWeeklyUsageStats(packageName: String): List<DailyUsage> {
        val calendar = Calendar.getInstance()
        val endTime = System.currentTimeMillis()

        // Go back 7 days
        calendar.add(Calendar.DAY_OF_YEAR, -7)
        val startTime = calendar.timeInMillis

        val usageStats =
                usageStatsManager.queryUsageStats(
                        UsageStatsManager.INTERVAL_DAILY,
                        startTime,
                        endTime
                )

        val dailyUsage = mutableListOf<DailyUsage>()
        val usageByDay =
                usageStats.filter { it.packageName == packageName }.groupBy {
                    val cal = Calendar.getInstance()
                    cal.timeInMillis = it.firstTimeStamp
                    cal.get(Calendar.DAY_OF_YEAR)
                }

        for (i in 0..6) {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -i)
            val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)

            val dayUsage = usageByDay[dayOfYear]?.sumOf { it.totalTimeInForeground } ?: 0
            dailyUsage.add(
                    DailyUsage(
                            date = cal.time,
                            usageMinutes = TimeUnit.MILLISECONDS.toMinutes(dayUsage)
                    )
            )
        }

        return dailyUsage.reversed()
    }
}

data class DailyUsage(val date: Date, val usageMinutes: Long)
