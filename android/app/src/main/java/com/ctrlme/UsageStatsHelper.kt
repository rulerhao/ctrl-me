package com.ctrlme

import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import java.util.*
import java.util.concurrent.TimeUnit

/**
 * Helper class for managing app usage statistics
 */
class UsageStatsHelper(private val context: Context) {
    
    private val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    
    /**
     * Get today's usage time for a specific app in minutes
     */
    fun getTodayUsageTime(packageName: String): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        
        val startTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()
        
        val usageStats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            startTime,
            endTime
        )
        
        val appUsage = usageStats.find { it.packageName == packageName }
        return TimeUnit.MILLISECONDS.toMinutes(appUsage?.totalTimeInForeground ?: 0)
    }
    
    /**
     * Get usage statistics for all apps today
     */
    fun getTodayUsageStats(): Map<String, Long> {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        
        val startTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()
        
        val usageStats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            startTime,
            endTime
        )
        
        return usageStats.associate { 
            it.packageName to TimeUnit.MILLISECONDS.toMinutes(it.totalTimeInForeground)
        }
    }
    
    /**
     * Check if an app has exceeded its time limit today
     */
    fun hasExceededTimeLimit(packageName: String, timeLimitMinutes: Int): Boolean {
        val usageTime = getTodayUsageTime(packageName)
        return usageTime >= timeLimitMinutes
    }
    
    /**
     * Get remaining time for an app in minutes
     */
    fun getRemainingTime(packageName: String, timeLimitMinutes: Int): Long {
        val usageTime = getTodayUsageTime(packageName)
        return maxOf(0, timeLimitMinutes - usageTime)
    }
    
    /**
     * Get usage statistics for the past week
     */
    fun getWeeklyUsageStats(packageName: String): List<DailyUsage> {
        val calendar = Calendar.getInstance()
        val endTime = System.currentTimeMillis()
        
        // Go back 7 days
        calendar.add(Calendar.DAY_OF_YEAR, -7)
        val startTime = calendar.timeInMillis
        
        val usageStats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            startTime,
            endTime
        )
        
        val dailyUsage = mutableListOf<DailyUsage>()
        val usageByDay = usageStats
            .filter { it.packageName == packageName }
            .groupBy { 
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

data class DailyUsage(
    val date: Date,
    val usageMinutes: Long
)