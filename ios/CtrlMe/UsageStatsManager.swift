import Foundation
import DeviceActivity
import FamilyControls

/**
 * Manager for tracking and analyzing app usage statistics
 */
class UsageStatsManager: ObservableObject {
    @Published var dailyUsageStats: [String: TimeInterval] = [:]
    @Published var weeklyUsageStats: [String: [DailyUsage]] = [:]
    
    private let center = DeviceActivityCenter()
    
    struct DailyUsage {
        let date: Date
        let usageTime: TimeInterval
    }
    
    /**
     * Get today's usage time for controlled apps
     */
    func getTodayUsage(for apps: Set<ApplicationToken>) -> [ApplicationToken: TimeInterval] {
        // In a real implementation, this would query DeviceActivity data
        // For now, we'll return mock data
        var usage: [ApplicationToken: TimeInterval] = [:]
        
        for app in apps {
            // Mock usage data - in reality this would come from DeviceActivity
            usage[app] = TimeInterval.random(in: 300...7200) // 5 minutes to 2 hours
        }
        
        return usage
    }
    
    /**
     * Check if an app has exceeded its time limit
     */
    func hasExceededLimit(app: ApplicationToken, limit: TimeInterval) -> Bool {
        let usage = getTodayUsage(for: [app])[app] ?? 0
        return usage >= limit
    }
    
    /**
     * Get remaining time for an app
     */
    func getRemainingTime(app: ApplicationToken, limit: TimeInterval) -> TimeInterval {
        let usage = getTodayUsage(for: [app])[app] ?? 0
        return max(0, limit - usage)
    }
    
    /**
     * Get weekly usage statistics for an app
     */
    func getWeeklyUsage(for app: ApplicationToken) -> [DailyUsage] {
        var weeklyData: [DailyUsage] = []
        let calendar = Calendar.current
        
        for i in 0..<7 {
            let date = calendar.date(byAdding: .day, value: -i, to: Date()) ?? Date()
            // Mock data - in reality this would come from DeviceActivity
            let usage = TimeInterval.random(in: 0...10800) // 0 to 3 hours
            
            weeklyData.append(DailyUsage(date: date, usageTime: usage))
        }
        
        return weeklyData.reversed()
    }
    
    /**
     * Format time interval to readable string
     */
    func formatTime(_ timeInterval: TimeInterval) -> String {
        let hours = Int(timeInterval) / 3600
        let minutes = (Int(timeInterval) % 3600) / 60
        
        if hours > 0 {
            return "\(hours)h \(minutes)m"
        } else {
            return "\(minutes)m"
        }
    }
    
    /**
     * Get usage percentage of limit
     */
    func getUsagePercentage(app: ApplicationToken, limit: TimeInterval) -> Double {
        let usage = getTodayUsage(for: [app])[app] ?? 0
        return min(1.0, usage / limit)
    }
    
    /**
     * Start monitoring usage for apps
     */
    func startMonitoring(apps: Set<ApplicationToken>, limit: TimeInterval) {
        let schedule = DeviceActivitySchedule(
            intervalStart: DateComponents(hour: 0, minute: 0),
            intervalEnd: DateComponents(hour: 23, minute: 59),
            repeats: true
        )
        
        let activityName = DeviceActivityName("AppUsageMonitoring")
        
        do {
            try center.startMonitoring(
                activityName,
                during: schedule,
                events: [
                    DeviceActivityEvent.Name("UsageThresholdReached"): DeviceActivityEvent(
                        applications: apps,
                        threshold: DateComponents(second: Int(limit))
                    )
                ]
            )
            print("Started monitoring \(apps.count) apps with \(limit/60) minute limit")
        } catch {
            print("Failed to start monitoring: \(error)")
        }
    }
    
    /**
     * Stop all monitoring
     */
    func stopMonitoring() {
        let activities = center.activities.compactMap { $0.key }
        for activity in activities {
            center.stopMonitoring([activity])
        }
        print("Stopped all usage monitoring")
    }
}