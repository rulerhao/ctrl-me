import Foundation
import FamilyControls
import DeviceActivity
import ManagedSettings

class AppBlockerManager: ObservableObject {
    @Published var isAuthorized = false
    @Published var controlledApps: Set<ApplicationToken> = []
    @Published var isBlockingActive = false
    
    private let store = ManagedSettingsStore()
    private let center = DeviceActivityCenter()
    
    init() {
        updateAuthorizationStatus()
        loadControlledApps()
    }
    
    func requestAuthorization() {
        Task {
            do {
                try await AuthorizationCenter.shared.requestAuthorization(for: .individual)
                await MainActor.run {
                    updateAuthorizationStatus()
                }
            } catch {
                print("Authorization failed: \(error)")
            }
        }
    }
    
    func applyRestrictions(selection: FamilyActivitySelection, timeLimit: TimeInterval) {
        // Save controlled apps
        controlledApps = selection.applications
        saveControlledApps()
        
        // Apply app restrictions
        store.application.blockedApplications = selection.applications
        store.applicationCategory.blockedApplicationCategories = selection.categories
        
        // Set up device activity monitoring
        setupDeviceActivityMonitoring(timeLimit: timeLimit)
        
        isBlockingActive = true
        print("Applied restrictions to \(selection.applications.count) apps with \(timeLimit/60) minute limit")
    }
    
    func removeAllRestrictions() {
        store.clearAllSettings()
        controlledApps.removeAll()
        saveControlledApps()
        
        // Stop device activity monitoring
        let activities = center.activities.compactMap { $0.key }
        for activity in activities {
            center.stopMonitoring([activity])
        }
        
        isBlockingActive = false
        print("Removed all app restrictions")
    }
    
    private func setupDeviceActivityMonitoring(timeLimit: TimeInterval) {
        let schedule = DeviceActivitySchedule(
            intervalStart: DateComponents(hour: 0, minute: 0),
            intervalEnd: DateComponents(hour: 23, minute: 59),
            repeats: true
        )
        
        let activityName = DeviceActivityName("DailyAppLimit")
        
        do {
            try center.startMonitoring(
                activityName,
                during: schedule,
                events: [
                    DeviceActivityEvent.Name("AppLimitReached"): DeviceActivityEvent(
                        applications: controlledApps,
                        threshold: DateComponents(second: Int(timeLimit))
                    )
                ]
            )
        } catch {
            print("Failed to start monitoring: \(error)")
        }
    }
    
    private func updateAuthorizationStatus() {
        isAuthorized = AuthorizationCenter.shared.authorizationStatus == .approved
    }
    
    private func loadControlledApps() {
        // In a real app, you'd load this from UserDefaults or Core Data
        // For now, we'll just initialize as empty
        controlledApps = []
    }
    
    private func saveControlledApps() {
        // In a real app, you'd save this to UserDefaults or Core Data
        // For now, we'll just print the count
        print("Saved \(controlledApps.count) controlled apps")
    }
}