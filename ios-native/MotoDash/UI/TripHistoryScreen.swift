import Foundation
import SwiftUI

struct TripHistoryScreen: View {
    let tripRepository: TripRepository
    var isTripRecording: Bool = false
    var liveStats: LiveTripStats = LiveTripStats()
    var onStartTrip: () -> Void = {}
    var onStopTrip: () -> Void = {}
    var onCancelTrip: () -> Void = {}
    let onOpenTrip: (String) -> Void
    let onBack: () -> Void

    @State private var trips: [TripRecord] = []
    @State private var deleteConfirmId: String?

    var body: some View {
        VStack(spacing: 0) {
            ScreenHeader(title: "Lịch sử hành trình", onBack: onBack)
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .padding(.bottom, 12)
                .background(Color.dashBackground)

            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    VStack(alignment: .leading, spacing: 12) {
                        HStack {
                            Text(isTripRecording ? "Đang ghi hành trình" : "Ghi hành trình mới")
                                .foregroundColor(isTripRecording ? .dashRed : .white)
                                .font(.system(size: 15, weight: .semibold))
                            Spacer()
                            if isTripRecording {
                                Text(String(format: "%.2f km · %@", liveStats.distanceKm, Self.formatElapsed(liveStats.elapsedMs)))
                                    .foregroundColor(.dashTextSecondary)
                                    .font(.system(size: 13, weight: .medium).monospacedDigit())
                            }
                        }
                        HStack(spacing: 10) {
                            if isTripRecording {
                                Button(action: {
                                    onStopTrip()
                                    Task {
                                        try? await Task.sleep(nanoseconds: 350_000_000)
                                        await reload()
                                    }
                                }) {
                                    Text("Dừng và lưu")
                                        .foregroundColor(.white)
                                        .font(.system(size: 14, weight: .semibold))
                                        .frame(maxWidth: .infinity)
                                        .frame(height: 44)
                                        .background(Color.dashRed)
                                        .clipShape(RoundedRectangle(cornerRadius: 10))
                                }
                                .buttonStyle(.plain)

                                Button(action: onCancelTrip) {
                                    Text("Hủy")
                                        .foregroundColor(.dashTextSecondary)
                                        .font(.system(size: 14, weight: .semibold))
                                        .padding(.horizontal, 18)
                                        .frame(height: 44)
                                        .background(Color.dashSurfaceRaised)
                                        .clipShape(RoundedRectangle(cornerRadius: 10))
                                }
                                .buttonStyle(.plain)
                            } else {
                                Button(action: onStartTrip) {
                                    Text("Bắt đầu ghi hành trình")
                                        .foregroundColor(.dashCyan)
                                        .font(.system(size: 14, weight: .semibold))
                                        .frame(maxWidth: .infinity)
                                        .frame(height: 44)
                                        .background(Color.dashCyan.opacity(0.14))
                                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(Color.dashCyan.opacity(0.45), lineWidth: 1))
                                        .clipShape(RoundedRectangle(cornerRadius: 10))
                                }
                                .buttonStyle(.plain)
                            }
                        }
                    }
                    .padding(14)
                    .background(Color.dashCardBackground)
                    .overlay(RoundedRectangle(cornerRadius: 14).stroke(isTripRecording ? Color.dashRed.opacity(0.5) : Color.dashCardBorder, lineWidth: 1))
                    .clipShape(RoundedRectangle(cornerRadius: 14))

                    if trips.isEmpty {
                        VStack(spacing: 10) {
                            Image(systemName: "map")
                                .font(.system(size: 28))
                                .foregroundColor(.dashTextSecondary)
                            Text("Chưa có chuyến đi nào được lưu")
                                .foregroundColor(.dashTextSecondary)
                                .font(.system(size: 14))
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 48)
                        .background(Color.dashCardBackground)
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashCardBorder, lineWidth: 1))
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                    } else {
                        LazyVStack(spacing: 10) {
                            ForEach(trips) { trip in
                                TripRow(
                                    trip: trip,
                                    confirmingDelete: deleteConfirmId == trip.id,
                                    onClick: { onOpenTrip(trip.id) },
                                    onLongPress: { deleteConfirmId = trip.id },
                                    onConfirmDelete: {
                                        Task {
                                            await tripRepository.deleteTrip(trip.id)
                                            deleteConfirmId = nil
                                            await reload()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.bottom, 24)
            }
        }
        .dashboardBackground()
        .task { await reload() }
    }

    private func reload() async {
        trips = await tripRepository.getAllTrips()
    }

    private static func formatElapsed(_ ms: Int64) -> String {
        let totalSeconds = ms / 1000
        return String(format: "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
    }
}

private struct TripRow: View {
    let trip: TripRecord
    let confirmingDelete: Bool
    let onClick: () -> Void
    let onLongPress: () -> Void
    let onConfirmDelete: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            ZStack {
                RoundedRectangle(cornerRadius: 10).fill(Color.dashCyan.opacity(0.14))
                Image(systemName: "location.north.line.fill")
                    .foregroundColor(.dashCyan)
                    .font(.system(size: 16))
            }
            .frame(width: 40, height: 40)

            VStack(alignment: .leading, spacing: 2) {
                Text(Self.formatDate(trip.startTime))
                    .foregroundColor(.white)
                    .font(.system(size: 14, weight: .semibold))
                Text(String(format: "%.2f km · %@", trip.totalDistance, Self.formatDuration(trip.duration)))
                    .foregroundColor(.dashTextSecondary)
                    .font(.system(size: 12).monospacedDigit())
            }
            Spacer()
            Text(confirmingDelete ? "Chạm để xóa" : "\(Int(trip.maxSpeedECU)) km/h")
                .foregroundColor(confirmingDelete ? .dashRed : .white)
                .font(.system(size: 13, weight: .semibold).monospacedDigit())
        }
        .padding(.horizontal, 14)
        .frame(height: 68)
        .background(confirmingDelete ? Color.dashRed.opacity(0.14) : Color.dashCardBackground)
        .overlay(
            RoundedRectangle(cornerRadius: 14)
                .stroke(confirmingDelete ? Color.dashRed.opacity(0.5) : Color.dashCardBorder, lineWidth: 1)
        )
        .clipShape(RoundedRectangle(cornerRadius: 14))
        .contentShape(Rectangle())
        .onTapGesture { confirmingDelete ? onConfirmDelete() : onClick() }
        .onLongPressGesture { onLongPress() }
    }

    private static func formatDate(_ epochMs: Int64) -> String {
        let date = Date(timeIntervalSince1970: Double(epochMs) / 1000)
        let formatter = DateFormatter()
        formatter.dateFormat = "dd/MM/yyyy HH:mm"
        return formatter.string(from: date)
    }

    private static func formatDuration(_ ms: Int64) -> String {
        let totalSeconds = ms / 1000
        let h = totalSeconds / 3600
        let m = (totalSeconds % 3600) / 60
        let s = totalSeconds % 60
        return h > 0 ? String(format: "%d:%02d:%02d", h, m, s) : String(format: "%02d:%02d", m, s)
    }
}
