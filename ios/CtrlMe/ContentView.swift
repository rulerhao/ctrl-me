import SwiftUI
import DeviceActivity
import FamilyControls

struct ContentView: View {
    @StateObject private var appBlocker = AppBlockerManager()
    
    var body: some View {
        if appBlocker.isAuthorized {
            TabView {
                AppControlView()
                    .environmentObject(appBlocker)
                    .tabItem {
                        Image(systemName: "apps.iphone")
                        Text("Apps")
                    }
                
                UsageStatsView()
                    .environmentObject(appBlocker)
                    .tabItem {
                        Image(systemName: "chart.bar")
                        Text("Usage")
                    }
            }
        } else {
            NavigationView {
                AuthorizationView()
                    .environmentObject(appBlocker)
                    .navigationTitle("Ctrl-Me")
                    .navigationBarTitleDisplayMode(.large)
            }
        }
    }
}

struct AuthorizationView: View {
    @EnvironmentObject var appBlocker: AppBlockerManager
    
    var body: some View {
        VStack(spacing: 24) {
            Image(systemName: "shield.checkered")
                .font(.system(size: 80))
                .foregroundColor(.blue)
            
            Text("App Control Center")
                .font(.title)
                .fontWeight(.bold)
            
            Text("Grant permission to monitor and control app usage for addiction prevention")
                .multilineTextAlignment(.center)
                .foregroundColor(.secondary)
            
            Button("Enable App Control") {
                appBlocker.requestAuthorization()
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
        }
        .padding()
    }
}

struct AppControlView: View {
    @EnvironmentObject var appBlocker: AppBlockerManager
    @State private var selectedApps = FamilyActivitySelection()
    @State private var timeLimit: TimeInterval = 3600 // 1 hour default
    @State private var showingTimePicker = false
    @State private var showingAppDetails = false
    
    var body: some View {
        NavigationView {
            ScrollView {
                VStack(spacing: 20) {
                    // Header
                    VStack(alignment: .leading, spacing: 8) {
                        HStack {
                            Text("App Control Center")
                                .font(.title2)
                                .fontWeight(.bold)
                            Spacer()
                        }
                        
                        Text("Select apps and categories to add addiction control")
                            .font(.subheadline)
                            .foregroundColor(.secondary)
                    }
                    
                    // Statistics card
                    HStack(spacing: 16) {
                        StatCard(
                            title: "Apps",
                            value: "\(selectedApps.applications.count)",
                            icon: "app.fill",
                            color: .blue
                        )
                        
                        StatCard(
                            title: "Categories",
                            value: "\(selectedApps.categories.count)",
                            icon: "folder.fill",
                            color: .green
                        )
                        
                        StatCard(
                            title: "Time Limit",
                            value: formatTimeLimit(timeLimit),
                            icon: "clock.fill",
                            color: .orange
                        )
                    }
                    
                    // Time limit configuration
                    VStack(alignment: .leading, spacing: 12) {
                        HStack {
                            Text("Default Daily Time Limit")
                                .font(.headline)
                            Spacer()
                            Button("Change") {
                                showingTimePicker = true
                            }
                            .font(.caption)
                            .foregroundColor(.blue)
                        }
                        
                        HStack {
                            Image(systemName: "clock")
                                .foregroundColor(.blue)
                            Text(formatTimeLimit(timeLimit))
                                .font(.title3)
                                .fontWeight(.medium)
                                .foregroundColor(.blue)
                            Spacer()
                            
                            Text("per day")
                                .font(.caption)
                                .foregroundColor(.secondary)
                        }
                    }
                    .padding()
                    .background(Color.blue.opacity(0.1))
                    .cornerRadius(12)
                    
                    // Controlled apps status
                    if !selectedApps.applications.isEmpty || !selectedApps.categories.isEmpty {
                        VStack(alignment: .leading, spacing: 8) {
                            HStack {
                                Image(systemName: "checkmark.circle.fill")
                                    .foregroundColor(.green)
                                Text("Control Active")
                                    .font(.headline)
                                    .fontWeight(.medium)
                                Spacer()
                                
                                Button("Details") {
                                    showingAppDetails = true
                                }
                                .font(.caption)
                                .foregroundColor(.blue)
                            }
                            
                            if selectedApps.applications.count > 0 {
                                Text("\(selectedApps.applications.count) apps selected")
                                    .font(.subheadline)
                                    .foregroundColor(.secondary)
                            }
                            
                            if selectedApps.categories.count > 0 {
                                Text("\(selectedApps.categories.count) categories selected")
                                    .font(.subheadline)
                                    .foregroundColor(.secondary)
                            }
                        }
                        .padding()
                        .background(Color.green.opacity(0.1))
                        .cornerRadius(12)
                    }
                    
                    // App picker section
                    VStack(alignment: .leading, spacing: 12) {
                        HStack {
                            Text("Select Apps & Categories")
                                .font(.headline)
                            Spacer()
                            
                            Text("Tap to select")
                                .font(.caption)
                                .foregroundColor(.secondary)
                        }
                        
                        Text("Choose individual apps or entire categories to control. Categories include Social Media, Games, Entertainment, and more.")
                            .font(.caption)
                            .foregroundColor(.secondary)
                            .padding(.bottom, 8)
                        
                        FamilyActivityPicker(selection: $selectedApps)
                            .frame(height: 350)
                            .background(Color(.systemGray6))
                            .cornerRadius(12)
                    }
                    
                    // Apply button
                    Button(action: {
                        appBlocker.applyRestrictions(
                            selection: selectedApps,
                            timeLimit: timeLimit
                        )
                    }) {
                        HStack {
                            Image(systemName: "shield.fill")
                            Text("Apply Control Settings")
                        }
                        .frame(maxWidth: .infinity)
                        .padding()
                        .background(selectedApps.applications.isEmpty && selectedApps.categories.isEmpty ? Color.gray : Color.blue)
                        .foregroundColor(.white)
                        .cornerRadius(12)
                    }
                    .disabled(selectedApps.applications.isEmpty && selectedApps.categories.isEmpty)
                    
                    Spacer(minLength: 20)
                }
                .padding()
            }
            .navigationTitle("App Control")
            .navigationBarTitleDisplayMode(.large)
            .sheet(isPresented: $showingTimePicker) {
                TimeLimitPicker(timeLimit: $timeLimit)
            }
            .sheet(isPresented: $showingAppDetails) {
                AppDetailsView(selectedApps: selectedApps)
            }
        }
    }
    
    private func formatTimeLimit(_ timeInterval: TimeInterval) -> String {
        let hours = Int(timeInterval) / 3600
        let minutes = (Int(timeInterval) % 3600) / 60
        
        if hours > 0 && minutes > 0 {
            return "\(hours)h \(minutes)m"
        } else if hours > 0 {
            return "\(hours)h"
        } else {
            return "\(minutes)m"
        }
    }
}

struct StatCard: View {
    let title: String
    let value: String
    let icon: String
    let color: Color
    
    var body: some View {
        VStack(spacing: 8) {
            Image(systemName: icon)
                .font(.title2)
                .foregroundColor(color)
            
            Text(value)
                .font(.title3)
                .fontWeight(.bold)
                .foregroundColor(color)
            
            Text(title)
                .font(.caption)
                .foregroundColor(.secondary)
        }
        .frame(maxWidth: .infinity)
        .padding()
        .background(color.opacity(0.1))
        .cornerRadius(12)
    }
}

struct AppDetailsView: View {
    let selectedApps: FamilyActivitySelection
    @Environment(\.dismiss) private var dismiss
    @StateObject private var usageManager = UsageStatsManager()
    
    var body: some View {
        NavigationView {
            List {
                if selectedApps.applications.count > 0 {
                    Section("Selected Apps (\(selectedApps.applications.count))") {
                        ForEach(Array(selectedApps.applications), id: \.self) { app in
                            AppDetailRow(app: app, usageManager: usageManager)
                        }
                    }
                }
                
                if selectedApps.categories.count > 0 {
                    Section("Selected Categories (\(selectedApps.categories.count))") {
                        ForEach(Array(selectedApps.categories), id: \.self) { category in
                            HStack {
                                Image(systemName: "folder.fill")
                                    .foregroundColor(.green)
                                
                                VStack(alignment: .leading) {
                                    Text("App Category")
                                        .font(.headline)
                                    Text("Controls all apps in this category")
                                        .font(.caption)
                                        .foregroundColor(.secondary)
                                }
                                
                                Spacer()
                                
                                Image(systemName: "checkmark.circle.fill")
                                    .foregroundColor(.green)
                            }
                            .padding(.vertical, 4)
                        }
                    }
                }
                
                if selectedApps.applications.isEmpty && selectedApps.categories.isEmpty {
                    Section {
                        VStack(spacing: 16) {
                            Image(systemName: "app.dashed")
                                .font(.system(size: 48))
                                .foregroundColor(.gray)
                            
                            Text("No Apps Selected")
                                .font(.headline)
                                .foregroundColor(.gray)
                            
                            Text("Go back and select apps or categories to control")
                                .font(.subheadline)
                                .foregroundColor(.secondary)
                                .multilineTextAlignment(.center)
                        }
                        .frame(maxWidth: .infinity)
                        .padding()
                    }
                }
            }
            .navigationTitle("Control Details")
            .navigationBarTitleDisplayMode(.inline)
            .navigationBarItems(
                trailing: Button("Done") {
                    dismiss()
                }
            )
        }
    }
}

struct AppDetailRow: View {
    let app: ApplicationToken
    let usageManager: UsageStatsManager
    @State private var todayUsage: TimeInterval = 0
    
    var body: some View {
        HStack {
            // App icon would be displayed here in a real implementation
            Image(systemName: "app.fill")
                .foregroundColor(.blue)
            
            VStack(alignment: .leading, spacing: 4) {
                Text("Selected App")
                    .font(.headline)
                Text("Individual app control")
                    .font(.caption)
                    .foregroundColor(.secondary)
                
                // Usage time today
                if todayUsage > 0 {
                    HStack {
                        Image(systemName: "clock.fill")
                            .font(.caption2)
                            .foregroundColor(.orange)
                        Text("Used today: \(usageManager.formatTime(todayUsage))")
                            .font(.caption)
                            .foregroundColor(.orange)
                            .fontWeight(.medium)
                    }
                }
            }
            
            Spacer()
            
            VStack(alignment: .trailing) {
                Image(systemName: "checkmark.circle.fill")
                    .foregroundColor(.green)
                
                if todayUsage > 0 {
                    Text(usageManager.formatTime(todayUsage))
                        .font(.caption)
                        .foregroundColor(.blue)
                        .fontWeight(.bold)
                }
            }
        }
        .padding(.vertical, 4)
        .onAppear {
            // Get today's usage for this app
            let usage = usageManager.getTodayUsage(for: [app])
            todayUsage = usage[app] ?? 0
        }
    }
}

struct TimeLimitPicker: View {
    @Binding var timeLimit: TimeInterval
    @Environment(\.dismiss) private var dismiss
    
    private let timeLimits: [(String, TimeInterval)] = [
        ("15 minutes", 900),
        ("30 minutes", 1800),
        ("1 hour", 3600),
        ("1.5 hours", 5400),
        ("2 hours", 7200),
        ("3 hours", 10800),
        ("4 hours", 14400),
        ("6 hours", 21600),
        ("8 hours", 28800)
    ]
    
    var body: some View {
        NavigationView {
            List {
                ForEach(timeLimits, id: \.1) { title, duration in
                    HStack {
                        Text(title)
                        Spacer()
                        if timeLimit == duration {
                            Image(systemName: "checkmark")
                                .foregroundColor(.blue)
                        }
                    }
                    .contentShape(Rectangle())
                    .onTapGesture {
                        timeLimit = duration
                        dismiss()
                    }
                }
            }
            .navigationTitle("Time Limit")
            .navigationBarTitleDisplayMode(.inline)
            .navigationBarItems(
                trailing: Button("Done") {
                    dismiss()
                }
            )
        }
    }
}