package com.ctrlme

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap

@Composable
fun UsageStatsScreen(
    controlledApps: Set<String>,
    repository: AppControlRepository
) {
    val context = LocalContext.current
    val usageHelper = remember { UsageStatsHelper(context) }
    var usageStats by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var installedApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    
    LaunchedEffect(controlledApps) {
        // Get fresh installed apps list
        installedApps = getInstalledApps(context)
        
        // Get usage stats for all controlled apps individually
        val freshUsageStats = mutableMapOf<String, Long>()
        for (packageName in controlledApps) {
            freshUsageStats[packageName] = usageHelper.getTodayUsageTime(packageName)
        }
        usageStats = freshUsageStats
    }
    
    Column(modifier = Modifier.fillMaxSize()) {
        // Header with refresh button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Usage Statistics",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            
            Button(
                onClick = {
                    // Refresh usage stats
                    val freshUsageStats = mutableMapOf<String, Long>()
                    for (packageName in controlledApps) {
                        freshUsageStats[packageName] = usageHelper.getTodayUsageTime(packageName)
                    }
                    usageStats = freshUsageStats
                }
            ) {
                Text("Refresh")
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        if (controlledApps.isEmpty()) {
            EmptyUsageState()
        } else {
            // Debug info card
            var showDebug by remember { mutableStateOf(false) }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Button(
                        onClick = { showDebug = !showDebug }
                    ) {
                        Text("Debug Usage Stats")
                    }
                    
                    if (showDebug) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = usageHelper.getDebugInfo(),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Controlled apps: ${controlledApps.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Usage data: ${usageStats.entries.joinToString(", ") { "${it.key.substringAfterLast(".")}: ${it.value}m" }}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(controlledApps.toList()) { packageName ->
                    val app = installedApps.find { it.packageName == packageName }
                    if (app != null) {
                        UsageStatsCard(
                            app = app,
                            usageMinutes = usageStats[packageName] ?: 0,
                            timeLimitMinutes = repository.getTimeLimit(packageName),
                            usageHelper = usageHelper
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyUsageState() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Info,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No Controlled Apps",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Add apps to control to see usage statistics",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun UsageStatsCard(
    app: AppInfo,
    usageMinutes: Long,
    timeLimitMinutes: Int,
    usageHelper: UsageStatsHelper
) {
    // Get fresh usage data for this specific app
    var actualUsageMinutes by remember { mutableStateOf(usageMinutes) }
    
    LaunchedEffect(app.packageName) {
        actualUsageMinutes = usageHelper.getTodayUsageTime(app.packageName)
    }
    
    val isOverLimit = actualUsageMinutes >= timeLimitMinutes
    val usagePercentage = (actualUsageMinutes.toFloat() / timeLimitMinutes.toFloat()).coerceAtMost(1f)
    val remainingMinutes = maxOf(0, timeLimitMinutes - actualUsageMinutes.toInt())
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isOverLimit) 
                MaterialTheme.colorScheme.errorContainer 
            else 
                MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // App header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                app.icon?.let { icon ->
                    Image(
                        bitmap = icon.toBitmap(32, 32).asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Limit: ${timeLimitMinutes}m",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                if (isOverLimit) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = "Over limit",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Usage progress
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Used: ${actualUsageMinutes}m",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (isOverLimit) "OVER LIMIT" else "Remaining: ${remainingMinutes}m",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isOverLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                LinearProgressIndicator(
                    progress = usagePercentage,
                    modifier = Modifier.fillMaxWidth(),
                    color = if (isOverLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
            
            // Status text
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when {
                    isOverLimit -> "⛔ App usage limit exceeded"
                    usagePercentage > 0.8f -> "⚠️ Approaching limit"
                    else -> "✅ Within limit"
                },
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    isOverLimit -> MaterialTheme.colorScheme.error
                    usagePercentage > 0.8f -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.primary
                }
            )
        }
    }
}