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
    
    // Mock data - in a real app this would come from DeviceActivity
    private let mockTimeLimit: TimeInterval = 3600 // 1 hour
    private var mockUsage: TimeInterval {
        TimeInterval.random(in: 0...7200) // 0 to 2 hours
    }
    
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
                }
                
                Spacer()
                
                if mockUsage >= mockTimeLimit {
                    Image(systemName: "exclamationmark.triangle.fill")
                        .foregroundColor(.red)
                }
            }
            
            // Usage progress
            VStack(alignment: .leading, spacing: 8) {
                HStack {
                    Text("Used: \(usageManager.formatTime(mockUsage))")
                        .font(.subheadline)
                        .fontWeight(.medium)
                    
                    Spacer()
                    
                    if mockUsage >= mockTimeLimit {
                        Text("OVER LIMIT")
                            .font(.caption)
                            .fontWeight(.bold)
                            .foregroundColor(.red)
                    } else {
                        Text("Remaining: \(usageManager.formatTime(mockTimeLimit - mockUsage))")
                            .font(.caption)
                            .foregroundColor(.blue)
                    }
                }
                
                ProgressView(value: min(1.0, mockUsage / mockTimeLimit))
                    .tint(mockUsage >= mockTimeLimit ? .red : .blue)
            }
            
            // Status
            HStack {
                Image(systemName: mockUsage >= mockTimeLimit ? "xmark.circle.fill" : 
                      mockUsage > mockTimeLimit * 0.8 ? "exclamationmark.circle.fill" : "checkmark.circle.fill")
                    .foregroundColor(mockUsage >= mockTimeLimit ? .red : 
                                   mockUsage > mockTimeLimit * 0.8 ? .orange : .green)
                
                Text(mockUsage >= mockTimeLimit ? "App usage limit exceeded" :
                     mockUsage > mockTimeLimit * 0.8 ? "Approaching limit" : "Within limit")
                    .font(.caption)
                    .foregroundColor(mockUsage >= mockTimeLimit ? .red : 
                                   mockUsage > mockTimeLimit * 0.8 ? .orange : .green)
                
                Spacer()
            }
        }
        .padding()
        .background(mockUsage >= mockTimeLimit ? Color.red.opacity(0.1) : Color(.systemBackground))
        .cornerRadius(12)
        .overlay(
            RoundedRectangle(cornerRadius: 12)
                .stroke(mockUsage >= mockTimeLimit ? Color.red.opacity(0.3) : Color.clear, lineWidth: 1)
        )
    }
}