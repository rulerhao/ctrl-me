package com.ctrlme

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap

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
    var selectedTab by remember { mutableStateOf(0) }
    val repository = remember { AppControlRepository(context) }
    val controlledApps by repository.controlledApps.collectAsState()
    
    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Ctrl-Me") },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            },
            bottomBar = {
                if (hasUsagePermission) {
                    NavigationBar {
                        NavigationBarItem(
                            icon = { Icon(Icons.Default.Home, contentDescription = null) },
                            label = { Text("Apps") },
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 }
                        )
                        NavigationBarItem(
                            icon = { Icon(Icons.Default.Info, contentDescription = null) },
                            label = { Text("Usage") },
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 }
                        )
                    }
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
            ) {
                if (hasUsagePermission) {
                    when (selectedTab) {
                        0 -> AppControlScreen(repository = repository)
                        1 -> UsageStatsScreen(
                            controlledApps = controlledApps,
                            repository = repository
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        PermissionScreen {
                            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                            context.startActivity(intent)
                        }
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
fun AppControlScreen(repository: AppControlRepository) {
    val context = LocalContext.current
    val usageHelper = remember { UsageStatsHelper(context) }
    var installedApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var controlledApps by remember { mutableStateOf<Set<String>>(emptySet()) }
    var searchQuery by remember { mutableStateOf("") }
    var timeLimitMinutes by remember { mutableStateOf(60) }
    var isLoading by remember { mutableStateOf(true) }
    var showOnlyControlled by remember { mutableStateOf(false) }
    
    val repositoryControlledApps by repository.controlledApps.collectAsState()
    
    LaunchedEffect(isLoading) {
        if (isLoading) {
            // Try multiple methods to get apps
            var apps = getInstalledApps(context)
            
            // If we don't get many apps, try a more inclusive approach
            if (apps.size < 5) {
                apps = getAllAppsIncludingSystem(context)
            }
            
            // If still no apps, try the most inclusive method
            if (apps.isEmpty()) {
                apps = getAllAppsWithLauncherIntent(context)
            }
            
            installedApps = apps
            isLoading = false
        }
    }
    
    LaunchedEffect(repositoryControlledApps) {
        controlledApps = repositoryControlledApps
    }
    
    // Filter apps based on search query and filter options
    val filteredApps = installedApps.filter { app ->
        val matchesSearch = if (searchQuery.isBlank()) {
            true
        } else {
            app.name.contains(searchQuery, ignoreCase = true) || 
            app.packageName.contains(searchQuery, ignoreCase = true)
        }
        
        val matchesFilter = if (showOnlyControlled) {
            controlledApps.contains(app.packageName)
        } else {
            true
        }
        
        matchesSearch && matchesFilter
    }
    
    // Separate controlled and uncontrolled apps for better organization
    val controlledAppsList = filteredApps.filter { controlledApps.contains(it.packageName) }
    val uncontrolledAppsList = filteredApps.filter { !controlledApps.contains(it.packageName) }
    
    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Text(
            text = "App Control Center",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        Text(
            text = "Select apps to add addiction control",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        // Debug section (temporary for troubleshooting)
        var showDebugInfo by remember { mutableStateOf(false) }
        var debugInfo by remember { mutableStateOf("") }
        
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Button(
                    onClick = {
                        debugInfo = usageHelper.getDebugInfo()
                        showDebugInfo = !showDebugInfo
                    }
                ) {
                    Text("Debug Usage Stats")
                }
                
                if (showDebugInfo) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = debugInfo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
        
        // Search and filter section
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search apps by name or package") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                // Filter options and app count
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Showing ${filteredApps.size} of ${installedApps.size} apps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (installedApps.isEmpty() && !isLoading) {
                            Text(
                                text = "No apps found - tap to retry",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.clickable {
                                    isLoading = true
                                    // Retry loading apps
                                }
                            )
                        }
                    }
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.List,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Button(
                            onClick = { showOnlyControlled = !showOnlyControlled },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (showOnlyControlled) 
                                    MaterialTheme.colorScheme.primary 
                                else 
                                    MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Text(
                                "Controlled Only",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
        
        // Time limit selector
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Default Daily Time Limit",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${timeLimitMinutes} minutes",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Slider(
                    value = timeLimitMinutes.toFloat(),
                    onValueChange = { timeLimitMinutes = it.toInt() },
                    valueRange = 15f..480f, // 15 minutes to 8 hours
                    steps = 30
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("15 min", style = MaterialTheme.typography.bodySmall)
                    Text("8 hours", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        
        // Controlled apps summary
        if (controlledApps.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "${controlledApps.size} apps under control",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        
        // App list
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (filteredApps.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (searchQuery.isNotEmpty()) "No apps found" else if (installedApps.isEmpty()) "No apps detected" else "No apps match filter",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (searchQuery.isNotEmpty()) {
                            "Try a different search term or clear the search"
                        } else if (installedApps.isEmpty()) {
                            "The app may need additional permissions to detect installed apps"
                        } else {
                            "Try changing the filter settings above"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    if (installedApps.isEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                isLoading = true
                                // This will trigger the LaunchedEffect to reload
                            }
                        ) {
                            Text("Retry Loading Apps")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Show controlled apps first if any exist and we're not filtering
                if (controlledAppsList.isNotEmpty() && !showOnlyControlled) {
                    item {
                        SectionHeader(
                            title = "Controlled Apps",
                            count = controlledAppsList.size,
                            icon = Icons.Default.Check
                        )
                    }
                    items(controlledAppsList) { app ->
                        AppListItem(
                            app = app,
                            isControlled = true,
                            onToggleControl = { packageName ->
                                repository.removeControlledApp(packageName)
                            },
                            usageHelper = usageHelper
                        )
                    }
                    
                    if (uncontrolledAppsList.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            SectionHeader(
                                title = "All Apps",
                                count = uncontrolledAppsList.size,
                                icon = Icons.Default.Home
                            )
                        }
                    }
                }
                
                // Show uncontrolled apps or all apps if filtering
                val appsToShow = if (showOnlyControlled) controlledAppsList else 
                    if (controlledAppsList.isNotEmpty() && !showOnlyControlled) uncontrolledAppsList else filteredApps
                
                items(appsToShow) { app ->
                    AppListItem(
                        app = app,
                        isControlled = controlledApps.contains(app.packageName),
                        onToggleControl = { packageName ->
                            if (controlledApps.contains(packageName)) {
                                repository.removeControlledApp(packageName)
                            } else {
                                repository.addControlledApp(packageName, timeLimitMinutes)
                            }
                        },
                        usageHelper = usageHelper
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    count: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "$title ($count)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.weight(1f))
        Divider(
            modifier = Modifier.width(100.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
        )
    }
}

@Composable
fun AppListItem(
    app: AppInfo,
    isControlled: Boolean,
    onToggleControl: (String) -> Unit,
    usageHelper: UsageStatsHelper? = null
) {
    var todayUsageMinutes by remember { mutableStateOf(0L) }
    
    // Get today's usage for this app
    LaunchedEffect(app.packageName) {
        usageHelper?.let { helper ->
            todayUsageMinutes = helper.getTodayUsageTime(app.packageName)
        }
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleControl(app.packageName) },
        colors = CardDefaults.cardColors(
            containerColor = if (isControlled) 
                MaterialTheme.colorScheme.secondaryContainer 
            else 
                MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // App icon with fallback
            if (app.icon != null) {
                Image(
                    bitmap = app.icon.toBitmap(48, 48).asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                // Fallback icon for apps without icons
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = app.name.take(2).uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            // App info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isControlled) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                
                // Usage time today
                if (todayUsageMinutes > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Used today: ${todayUsageMinutes}m",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                
                if (isControlled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Under Control",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            
            // Control toggle
            Switch(
                checked = isControlled,
                onCheckedChange = { onToggleControl(app.packageName) }
            )
        }
    }
}

data class AppInfo(
    val name: String,
    val packageName: String,
    val icon: Drawable?
)

fun getInstalledApps(context: Context): List<AppInfo> {
    val packageManager = context.packageManager
    
    return try {
        // Get all installed applications
        val apps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
        
        // Filter and map to AppInfo
        apps
            .filter { appInfo ->
                // Include user apps and some system apps that have launcher activities
                val isUserApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0
                val isUpdatedSystemApp = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                val hasLauncherActivity = packageManager.getLaunchIntentForPackage(appInfo.packageName) != null
                
                // Include if it's a user app, updated system app, or has a launcher activity
                (isUserApp || isUpdatedSystemApp || hasLauncherActivity) && 
                appInfo.packageName != context.packageName // Exclude our own app
            }
            .mapNotNull { appInfo ->
                try {
                    AppInfo(
                        name = packageManager.getApplicationLabel(appInfo).toString(),
                        packageName = appInfo.packageName,
                        icon = try {
                            packageManager.getApplicationIcon(appInfo.packageName)
                        } catch (e: PackageManager.NameNotFoundException) {
                            null
                        }
                    )
                } catch (e: Exception) {
                    // Skip apps that cause errors
                    null
                }
            }
            .filter { it.name.isNotBlank() } // Only include apps with valid names
            .sortedBy { it.name }
    } catch (e: Exception) {
        // Return empty list if there's an error
        emptyList()
    }
}

fun getAllAppsIncludingSystem(context: Context): List<AppInfo> {
    val packageManager = context.packageManager
    
    return try {
        // Get all installed applications (including system apps)
        val apps = packageManager.getInstalledApplications(0)
        
        apps
            .filter { appInfo ->
                // Include apps that have a launcher intent or are commonly used apps
                val hasLauncherActivity = packageManager.getLaunchIntentForPackage(appInfo.packageName) != null
                val isNotOurApp = appInfo.packageName != context.packageName
                
                hasLauncherActivity && isNotOurApp
            }
            .mapNotNull { appInfo ->
                try {
                    val appName = packageManager.getApplicationLabel(appInfo).toString()
                    if (appName.isNotBlank() && appName != appInfo.packageName) {
                        AppInfo(
                            name = appName,
                            packageName = appInfo.packageName,
                            icon = try {
                                packageManager.getApplicationIcon(appInfo.packageName)
                            } catch (e: PackageManager.NameNotFoundException) {
                                null
                            }
                        )
                    } else null
                } catch (e: Exception) {
                    null
                }
            }
            .distinctBy { it.packageName } // Remove duplicates
            .sortedBy { it.name }
    } catch (e: Exception) {
        // Return a minimal list with some common apps if all else fails
        getCommonApps(context)
    }
}

fun getCommonApps(context: Context): List<AppInfo> {
    val packageManager = context.packageManager
    val commonPackages = listOf(
        "com.android.chrome",
        "com.google.android.youtube",
        "com.facebook.katana",
        "com.instagram.android",
        "com.twitter.android",
        "com.whatsapp",
        "com.spotify.music",
        "com.netflix.mediaclient",
        "com.google.android.gm",
        "com.google.android.apps.maps"
    )
    
    return commonPackages.mapNotNull { packageName ->
        try {
            val appInfo = packageManager.getApplicationInfo(packageName, 0)
            AppInfo(
                name = packageManager.getApplicationLabel(appInfo).toString(),
                packageName = packageName,
                icon = try {
                    packageManager.getApplicationIcon(packageName)
                } catch (e: PackageManager.NameNotFoundException) {
                    null
                }
            )
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
    }
}

fun getAllAppsWithLauncherIntent(context: Context): List<AppInfo> {
    val packageManager = context.packageManager
    
    return try {
        // Get all apps that have a launcher intent
        val mainIntent = Intent(Intent.ACTION_MAIN, null)
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER)
        
        val apps = packageManager.queryIntentActivities(mainIntent, 0)
        
        apps.mapNotNull { resolveInfo ->
            try {
                val packageName = resolveInfo.activityInfo.packageName
                if (packageName != context.packageName) {
                    val appInfo = packageManager.getApplicationInfo(packageName, 0)
                    AppInfo(
                        name = packageManager.getApplicationLabel(appInfo).toString(),
                        packageName = packageName,
                        icon = try {
                            packageManager.getApplicationIcon(packageName)
                        } catch (e: PackageManager.NameNotFoundException) {
                            null
                        }
                    )
                } else null
            } catch (e: Exception) {
                null
            }
        }
        .distinctBy { it.packageName }
        .sortedBy { it.name }
    } catch (e: Exception) {
        emptyList()
    }
}

fun hasUsageStatsPermission(context: Context): Boolean {
    return try {
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val endTime = System.currentTimeMillis()
        val startTime = endTime - (1000 * 60 * 60 * 24) // Last 24 hours
        
        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            startTime,
            endTime
        )
        
        // Permission is granted if we can query stats (even if empty)
        // The key is that no SecurityException is thrown
        true
    } catch (e: SecurityException) {
        // This specifically catches the permission denied case
        false
    } catch (e: Exception) {
        // For other exceptions, assume permission is granted but data might be unavailable
        true
    }
}