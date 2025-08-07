package com.ctrlme

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repository for managing app control data and settings
 */
class AppControlRepository(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("ctrl_me_prefs", Context.MODE_PRIVATE)
    
    private val _controlledApps = MutableStateFlow<Set<String>>(emptySet())
    val controlledApps: StateFlow<Set<String>> = _controlledApps.asStateFlow()
    
    private val _timeLimits = MutableStateFlow<Map<String, Int>>(emptyMap())
    val timeLimits: StateFlow<Map<String, Int>> = _timeLimits.asStateFlow()
    
    init {
        loadData()
    }
    
    fun addControlledApp(packageName: String, timeLimitMinutes: Int = 60) {
        val currentApps = _controlledApps.value.toMutableSet()
        currentApps.add(packageName)
        _controlledApps.value = currentApps
        
        val currentLimits = _timeLimits.value.toMutableMap()
        currentLimits[packageName] = timeLimitMinutes
        _timeLimits.value = currentLimits
        
        saveData()
    }
    
    fun removeControlledApp(packageName: String) {
        val currentApps = _controlledApps.value.toMutableSet()
        currentApps.remove(packageName)
        _controlledApps.value = currentApps
        
        val currentLimits = _timeLimits.value.toMutableMap()
        currentLimits.remove(packageName)
        _timeLimits.value = currentLimits
        
        saveData()
    }
    
    fun updateTimeLimit(packageName: String, timeLimitMinutes: Int) {
        val currentLimits = _timeLimits.value.toMutableMap()
        currentLimits[packageName] = timeLimitMinutes
        _timeLimits.value = currentLimits
        
        saveData()
    }
    
    fun isAppControlled(packageName: String): Boolean {
        return _controlledApps.value.contains(packageName)
    }
    
    fun getTimeLimit(packageName: String): Int {
        return _timeLimits.value[packageName] ?: 60
    }
    
    private fun loadData() {
        val controlledAppsSet = prefs.getStringSet("controlled_apps", emptySet()) ?: emptySet()
        _controlledApps.value = controlledAppsSet
        
        val timeLimitsMap = mutableMapOf<String, Int>()
        for (packageName in controlledAppsSet) {
            val timeLimit = prefs.getInt("time_limit_$packageName", 60)
            timeLimitsMap[packageName] = timeLimit
        }
        _timeLimits.value = timeLimitsMap
    }
    
    private fun saveData() {
        prefs.edit().apply {
            putStringSet("controlled_apps", _controlledApps.value)
            for ((packageName, timeLimit) in _timeLimits.value) {
                putInt("time_limit_$packageName", timeLimit)
            }
            apply()
        }
    }
    
    fun clearAllData() {
        _controlledApps.value = emptySet()
        _timeLimits.value = emptyMap()
        prefs.edit().clear().apply()
    }
}