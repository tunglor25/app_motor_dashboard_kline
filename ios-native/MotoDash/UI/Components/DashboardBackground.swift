import SwiftUI

private struct DashboardBackgroundView: View {
    var body: some View {
        Color.dashBackground
            .ignoresSafeArea()
    }
}

extension View {
    func dashboardBackground() -> some View {
        self.background(DashboardBackgroundView())
    }
}
