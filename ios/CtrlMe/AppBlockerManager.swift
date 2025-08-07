import Foundation
import FamilyControls
import DeviceActivity

class AppBlockerManager: ObservableObject {
    @Published var isAuthorized = false
    
    init() {
        updateAuthorizationStatus()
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
    
    private func updateAuthorizationStatus() {
        isAuthorized = AuthorizationCenter.shared.authorizationStatus == .approved
    }
}