package com.ctrlme

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CtrlMeApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CtrlMeApp() {
    val context = LocalContext.current
    var hasUsagePermission by remember { mutableStateOf(hasUsageStatsPermission(context)) }
    
    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(title = { Text("Ctrl-Me") })
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (hasUsagePermission) {
                    AppControlScreen()
                } else {
                    PermissionScreen {
                        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                        context.startActivity(intent)
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionScreen(onRequestPermission: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "Enable Usage Access",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text("Grant permission to monitor app usage")
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onRequestPermission) {
            Text("Open Settings")
        }
    }
}

@Composable
fun AppControlScreen() {
    val context = LocalContext.current
    var installedApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var selectedApps by remember { mutableStateOf<Set<String>>(emptySet()) }
    var timeLimitHours by remember { mutableStateOf(1) }
    
    LaunchedEffect(Unit) {
        installedApps = getInstalledApps(context)
    }
    
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Select Apps to Control",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        // Time limit selector
        Card(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Daily Time Limit: $timeLimitHours hour(s)")
                Slider(
                    value = timeLimitHours.toFloat(),
                    onValueChange = { timeLimitHours = it.toInt() },
                    valueRange = 1f..8f,
                    steps = 6
                )
            }
        }
        
        // App list
        LazyColumn {
            items(installedApps) { app ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable {
                            selectedApps = if (selectedApps.contains(app.packageName)) {
                                selectedApps - app.packageName
                            } else {
                                selectedApps + app.packageName
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = selectedApps.contains(app.packageName),
                            onCheckedChange = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(app.name)
                    }
                }
            }
        }
        
        // Apply button
        if (selectedApps.isNotEmpty()) {
            Button(
                onClick = {
                    // Here we would implement the actual blocking logic
                    // For now, just show a confirmation
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                Text("Apply Limits to ${selectedApps.size} app(s)")
            }
        }
    }
}

data class AppInfo(
    val name: String,
    val packageName: String
)

fun getInstalledApps(context: Context): List<AppInfo> {
    val packageManager = context.packageManager
    val apps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
    
    return apps
        .filter { it.flags and ApplicationInfo.FLAG_SYSTEM == 0 } // Only user apps
        .map { appInfo ->
            AppInfo(
                name = packageManager.getApplicationLabel(appInfo).toString(),
                packageName = appInfo.packageName
            )
        }
        .sortedBy { it.name }
}

fun hasUsageStatsPermission(context: Context): Boolean {
    val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    val time = System.currentTimeMillis()
    val stats = usageStatsManager.queryUsageStats(
        UsageStatsManager.INTERVAL_DAILY,
        time - 1000 * 60,
        time
    )
    return stats.isNotEmpty()
}