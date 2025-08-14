import SwiftUI
import FamilyControls

struct UsageStatsView: View {
    @EnvironmentObject var appBlocker: AppBlockerManager
    @StateObject private var usageManager = UsageStatsManager()
    
    var body: some View {
        NavigationView {
            VStack(spacing: 20) {
                if appBlocker.controlledApps.isEmpty {
                    EmptyUsageView()
                } else {
                    UsageListView()
                        .environmentObject(usageManager)
                }
            }
            .navigationTitle("Usage Stats")
            .navigationBarTitleDisplayMode(.large)
        }
    }
}

struct EmptyUsageView: View {
    var body: some View {
        VStack(spacing: 16) {
            Image(systemName: "chart.bar")
                .font(.system(size: 64))
                .foregroundColor(.gray)
            
            Text("No Usage Data")
                .font(.title2)
                .fontWeight(.medium)
            
            Text("Add apps to control to see usage statistics")
                .multilineTextAlignment(.center)
                .foregroundColor(.secondary)
        }
        .padding()
    }
}

struct UsageListView: View {
    @EnvironmentObject var appBlocker: AppBlockerManager
    @EnvironmentObject var usageManager: UsageStatsManager
    
    var body: some View {
        ScrollView {
            LazyVStack(spacing: 16) {
                // Summary card
                SummaryCard()
                
                // Individual app usage cards
                ForEach(Array(appBlocker.controlledApps), id: \.self) { app in
                    UsageCard(app: app)
                }
            }
            .padding()
        }
    }
}

struct SummaryCard: View {
    @EnvironmentObject var appBlocker: AppBlockerManager
    @EnvironmentObject var usageManager: UsageStatsManager
    
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Image(systemName: "chart.pie.fill")
                    .foregroundColor(.blue)
                Text("Today's Summary")
                    .font(.headline)
                    .fontWeight(.medium)
                Spacer()
            }
            
            HStack(spacing: 20) {
                VStack(alignment: .leading) {
                    Text("\(appBlocker.controlledApps.count)")
                        .font(.title2)
                        .fontWeight(.bold)
                        .foregroundColor(.blue)
                    Text("Apps Controlled")
                        .font(.caption)
                        .foregroundColor(.secondary)
                }
                
                Divider()
                    .frame(height: 30)
                
                VStack(alignment: .leading) {
                    Text(appBlocker.isBlockingActive ? "Active" : "Inactive")
                        .font(.title2)
                        .fontWeight(.bold)
                        .foregroundColor(appBlocker.isBlockingActive ? .green : .orange)
                    Text("Control Status")
                        .font(.caption)
                        .foregroundColor(.secondary)
                }
                
                Spacer()
            }
        }
        .padding()
        .background(Color(.systemGray6))
        .cornerRadius(12)
    }
}

struct UsageCard: View {
    let app: ApplicationToken
    @EnvironmentObject var usageManager: UsageStatsManager
    @State private var todayUsage: TimeInterval = 0
    
    // Mock data - in a real app this would come from DeviceActivity
    private let mockTimeLimit: TimeInterval = 3600 // 1 hour
    
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            // App header
            HStack {
                // In a real app, you'd display the app icon here
                Image(systemName: "app.fill")
                    .font(.title2)
                    .foregroundColor(.blue)
                
                VStack(alignment: .leading) {
                    Text("Controlled App")
                        .font(.headline)
                        .fontWeight(.medium)
                    Text("Limit: \(usageManager.formatTime(mockTimeLimit))")
                        .font(.caption)
                        .foregroundColor(.secondary)
                    
                    // Today's usage time prominently displayed
                    HStack {
                        Image(systemName: "clock.fill")
                            .font(.caption2)
                            .foregroundColor(.orange)
                        Text("Today: \(usageManager.formatTime(todayUsage))")
                            .font(.caption)
                            .foregroundColor(.orange)
                            .fontWeight(.bold)
                    }
                }
                
                Spacer()
                
                VStack(alignment: .trailing) {
                    if todayUsage >= mockTimeLimit {
                        Image(systemName: "exclamationmark.triangle.fill")
                            .foregroundColor(.red)
                    }
                    
                    // Large usage time display
                    Text(usageManager.formatTime(todayUsage))
                        .font(.title3)
                        .fontWeight(.bold)
                        .foregroundColor(todayUsage >= mockTimeLimit ? .red : .blue)
                }
            }
            
            // Usage progress
            VStack(alignment: .leading, spacing: 8) {
                HStack {
                    Text("Used: \(usageManager.formatTime(todayUsage))")
                        .font(.subheadline)
                        .fontWeight(.medium)
                    
                    Spacer()
                    
                    if todayUsage >= mockTimeLimit {
                        Text("OVER LIMIT")
                            .font(.caption)
                            .fontWeight(.bold)
                            .foregroundColor(.red)
                    } else {
                        Text("Remaining: \(usageManager.formatTime(mockTimeLimit - todayUsage))")
                            .font(.caption)
                            .foregroundColor(.blue)
                    }
                }
                
                ProgressView(value: min(1.0, todayUsage / mockTimeLimit))
                    .tint(todayUsage >= mockTimeLimit ? .red : .blue)
            }
            
            // Status
            HStack {
                Image(systemName: todayUsage >= mockTimeLimit ? "xmark.circle.fill" : 
                      todayUsage > mockTimeLimit * 0.8 ? "exclamationmark.circle.fill" : "checkmark.circle.fill")
                    .foregroundColor(todayUsage >= mockTimeLimit ? .red : 
                                   todayUsage > mockTimeLimit * 0.8 ? .orange : .green)
                
                Text(todayUsage >= mockTimeLimit ? "App usage limit exceeded" :
                     todayUsage > mockTimeLimit * 0.8 ? "Approaching limit" : "Within limit")
                    .font(.caption)
                    .foregroundColor(todayUsage >= mockTimeLimit ? .red : 
                                   todayUsage > mockTimeLimit * 0.8 ? .orange : .green)
                
                Spacer()
            }
        }
        .padding()
        .background(todayUsage >= mockTimeLimit ? Color.red.opacity(0.1) : Color(.systemBackground))
        .cornerRadius(12)
        .overlay(
            RoundedRectangle(cornerRadius: 12)
                .stroke(todayUsage >= mockTimeLimit ? Color.red.opacity(0.3) : Color.clear, lineWidth: 1)
        )
        .onAppear {
            // Get today's usage for this app
            let usage = usageManager.getTodayUsage(for: [app])
            todayUsage = usage[app] ?? 0
        }
    }
}