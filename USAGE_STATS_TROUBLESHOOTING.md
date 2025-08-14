# Usage Stats Troubleshooting Guide

## Why You're Getting 0 Minutes

The usage stats showing 0 minutes is a common issue with Android's UsageStatsManager. Here are the most likely causes and solutions:

## 🔍 Common Causes

### 1. **Usage Access Permission Not Granted**
- **Problem**: The app doesn't have permission to access usage statistics
- **Solution**: User must manually grant permission in Android Settings
- **How to check**: Use the debug button in the app to see permission status

### 2. **Fresh App Install**
- **Problem**: No usage data available yet for newly installed apps
- **Solution**: Use the phone for a while, then check again
- **Timeline**: Data typically appears after 15-30 minutes of usage

### 3. **Android Version Differences**
- **Problem**: Different Android versions handle usage stats differently
- **Solution**: The updated code now tries multiple intervals (DAILY, WEEKLY, BEST)
- **Affected versions**: Android 6.0+ required, some variations on Android 10+

### 4. **Time Zone/Calendar Issues**
- **Problem**: "Today" calculation might not match device timezone
- **Solution**: Updated code now falls back to "last 24 hours" if "today" returns 0
- **Fix**: Uses multiple time ranges for better data retrieval

## 🛠️ Implemented Fixes

### Enhanced UsageStatsHelper
```kotlin
// Now tries multiple approaches:
1. Today's usage (midnight to now)
2. Last 24 hours if today returns 0
3. Multiple intervals (DAILY, WEEKLY, BEST)
4. Better error handling
```

### Debug Information
- Added debug button to show:
  - Permission status
  - Total apps found
  - Apps with usage data
  - Top 3 apps with usage

### Robust Permission Check
- Updated permission check to handle SecurityException properly
- Uses 24-hour window instead of 1-minute window
- Better error handling for edge cases

## 📱 User Instructions

### Step 1: Grant Usage Access Permission
1. Open Android Settings
2. Go to "Apps" or "Application Manager"
3. Find "Ctrl-Me" app
4. Tap "Permissions" or "App permissions"
5. Look for "Usage access" or "Device usage"
6. Enable the permission

**Alternative path:**
1. Settings → Privacy → Permission manager → Device usage
2. Find "Ctrl-Me" and enable it

### Step 2: Use Your Phone Normally
- Use various apps for at least 15-30 minutes
- The system needs time to collect usage data
- Data might not appear immediately

### Step 3: Test with Debug Button
1. Open Ctrl-Me app
2. Tap "Debug Usage Stats" button
3. Check if permission shows "✅ Granted"
4. Look for apps with usage data

## 🔧 Technical Details

### Why Usage Stats Can Be Tricky

1. **Privacy Protection**: Android restricts access to prevent abuse
2. **System Delays**: Usage data isn't updated in real-time
3. **Manufacturer Variations**: Different Android skins handle it differently
4. **Battery Optimization**: Some devices disable background data collection

### What the Updated Code Does

```kotlin
// Multiple fallback strategies:
1. Try today's usage first
2. Fall back to last 24 hours
3. Try different query intervals
4. Handle all exceptions gracefully
5. Provide detailed debug information
```

## 🎯 Expected Behavior

### After Fixes:
- **Fresh install**: May still show 0 initially (normal)
- **After usage**: Should show data within 30 minutes
- **Permission denied**: Debug will show "❌ Not granted"
- **Permission granted**: Debug will show "✅ Granted" and app counts

### Debug Output Examples:
```
✅ Good: "Permission: ✅ Granted, Total apps: 45, Apps with usage: 12, Top apps: chrome: 85m, youtube: 60m, instagram: 45m"

❌ Bad: "Permission: ❌ Not granted, Total apps: 0, Apps with usage: 0"

⚠️ Partial: "Permission: ✅ Granted, Total apps: 45, Apps with usage: 0" (need to wait for data)
```

## 🚀 Next Steps

1. **Test the debug button** to see current status
2. **Grant permission** if not already granted
3. **Use phone normally** for 30+ minutes
4. **Check again** - data should appear
5. **Report specific debug output** if still having issues

The updated code is much more robust and should handle most edge cases that cause 0-minute readings.