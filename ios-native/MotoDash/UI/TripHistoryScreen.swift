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

    private var totalKm: Double {
        trips.reduce(0) { $0 + $1.totalDistance }
    }

    private var peakSpeed: Int {
        Int(trips.map(\.maxSpeedECU).max() ?? 0)
    }

    var body: some View {
        VStack(spacing: 0) {
            ScreenHeader(title: "Hành trình", onBack: onBack)
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .padding(.bottom, 12)
                .background(Color.dashBackground)

            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    HStack(spacing: 8) {
                        TripSummaryStat(label: "Tổng quãng", value: String(format: "%.1f km", totalKm), color: .dashCyan)
                        TripSummaryStat(label: "Số chuyến", value: "\(trips.count)", color: .white)
                        TripSummaryStat(label: "Đỉnh tốc", value: peakSpeed > 0 ? "\(peakSpeed) km/h" : "--", color: .dashAmber)
                    }

                    VStack(alignment: .leading, spacing: 12) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(isTripRecording ? "Đang ghi hành trình GPS + ECU" : "Ghi lộ trình trực tiếp")
                                .foregroundColor(isTripRecording ? .dashRed : .white)
                                .font(.system(size: 15, weight: .bold))
                            Text(
                                isTripRecording
                                ? String(format: "%.2f km · %@ · Đỉnh %d km/h", liveStats.distanceKm, Self.formatElapsed(liveStats.elapsedMs), Int(liveStats.maxSpeedGpsKmh))
                                : "Lưu tốc độ thực, nhiệt độ máy và bản đồ lộ trình"
                            )
                            .foregroundColor(.dashTextSecondary)
                            .font(.system(size: 12))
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
                                        .font(.system(size: 14, weight: .bold))
                                        .frame(maxWidth: .infinity)
                                        .frame(height: 46)
                                        .background(Color.dashRed)
                                        .clipShape(RoundedRectangle(cornerRadius: 11))
                                }
                                .buttonStyle(.plain)

                                Button(action: onCancelTrip) {
                                    Text("Hủy")
                                        .foregroundColor(.dashTextSecondary)
                                        .font(.system(size: 14, weight: .semibold))
                                        .padding(.horizontal, 18)
                                        .frame(height: 46)
                                        .background(Color.dashSurfaceRaised)
                                        .clipShape(RoundedRectangle(cornerRadius: 11))
                                }
                                .buttonStyle(.plain)
                            } else {
                                Button(action: onStartTrip) {
                                    Text("Bắt đầu ghi hành trình")
                                        .foregroundColor(Color(argb: 0xFF05070A))
                                        .font(.system(size: 14, weight: .bold))
                                        .frame(maxWidth: .infinity)
                                        .frame(height: 48)
                                        .background(Color.dashCyan)
                                        .clipShape(RoundedRectangle(cornerRadius: 11))
                                }
                                .buttonStyle(.plain)
                            }
                        }
                    }
                    .padding(14)
                    .background(Color.dashCardBackground)
                    .overlay(RoundedRectangle(cornerRadius: 14).stroke(isTripRecording ? Color.dashRed.opacity(0.55) : Color.dashCardBorder, lineWidth: 1))
                    .clipShape(RoundedRectangle(cornerRadius: 14))

                    Text("Chuyến đi đã lưu")
                        .foregroundColor(.dashTextSecondary)
                        .font(.system(size: 12, weight: .semibold))
                        .padding(.top, 2)
                        .padding(.leading, 2)

                    if trips.isEmpty {
                        VStack(spacing: 8) {
                            Image(systemName: "map")
                                .font(.system(size: 26))
                                .foregroundColor(.dashCyan)
                            Text("Chưa có chuyến đi nào")
                                .foregroundColor(.white)
                                .font(.system(size: 15, weight: .semibold))
                            Text("Nhấn Bắt đầu ghi hành trình ở trên hoặc từ màn hình Đồng hồ để tự động ghi lại lộ trình chạy xe.")
                                .foregroundColor(.dashTextSecondary)
                                .font(.system(size: 12))
                                .multilineTextAlignment(.center)
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.horizontal, 20)
                        .padding(.vertical, 34)
                        .background(Color.dashCardBackground)
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashCardBorder, lineWidth: 1))
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                    } else {
                        LazyVStack(spacing: 8) {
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

private struct TripSummaryStat: View {
    let label: String
    let value: String
    let color: Color

    var body: some View {
        VStack(alignment: .leading) {
            Text(label)
                .foregroundColor(.dashTextSecondary)
                .font(.system(size: 11, weight: .medium))
                .lineLimit(1)
            Spacer()
            Text(value)
                .foregroundColor(color)
                .font(.system(size: 16, weight: .bold).monospacedDigit())
                .lineLimit(1)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .frame(height: 70)
        .padding(.horizontal, 10)
        .padding(.vertical, 10)
        .background(Color.dashCardBackground)
        .overlay(RoundedRectangle(cornerRadius: 13).stroke(Color.dashCardBorder, lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: 13))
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
            Image(systemName: "point.topleft.down.to.point.bottomright.curvepath.fill")
                .foregroundColor(confirmingDelete ? .dashRed : .dashCyan)
                .font(.system(size: 17))
                .frame(width: 24)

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
                .foregroundColor(confirmingDelete ? .dashRed : .dashGreen)
                .font(.system(size: 13, weight: .bold).monospacedDigit())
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
