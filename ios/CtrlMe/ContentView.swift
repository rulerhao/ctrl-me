import SwiftUI
import DeviceActivity
import FamilyControls

struct ContentView: View {
    @StateObject private var appBlocker = AppBlockerManager()
    
    var body: some View {
        NavigationView {
            VStack(spacing: 20) {
                Text("Ctrl-Me")
                    .font(.largeTitle)
                    .fontWeight(.bold)
                
                if appBlocker.isAuthorized {
                    AppSelectionView()
                } else {
                    Button("Enable App Control") {
                        appBlocker.requestAuthorization()
                    }
                    .buttonStyle(.borderedProminent)
                }
            }
            .padding()
            .navigationTitle("Ctrl-Me")
        }
    }
}

struct AppSelectionView: View {
    @State private var selectedApps = FamilyActivitySelection()
    @State private var timeLimit: TimeInterval = 3600 // 1 hour default
    
    var body: some View {
        VStack {
            FamilyActivityPicker(selection: $selectedApps)
                .frame(height: 300)
            
            HStack {
                Text("Time Limit:")
                Picker("Hours", selection: $timeLimit) {
                    Text("30 min").tag(TimeInterval(1800))
                    Text("1 hour").tag(TimeInterval(3600))
                    Text("2 hours").tag(TimeInterval(7200))
                }
                .pickerStyle(.segmented)
            }
            
            Button("Set Limits") {
                // Apply restrictions
            }
            .buttonStyle(.borderedProminent)
        }
    }
}