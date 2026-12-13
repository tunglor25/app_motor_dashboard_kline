import Foundation
import SwiftUI

struct DiagnosticsScreen: View {
    let reading: EcuReading
    var unitTemp: String = "c"
    let onBack: () -> Void
    var onClearDtc: () -> Void = {}
    var onNavigateLogs: () -> Void = {}

    @State private var showRawHex = false

    private var columns: [GridItem] {
        [GridItem(.flexible(), spacing: 8), GridItem(.flexible(), spacing: 8)]
    }

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                ScreenHeader(title: "Chẩn đoán ECU", onBack: onBack)
                Button(action: onNavigateLogs) {
                    Text("Nhật ký")
                        .foregroundColor(.dashCyan)
                        .font(.system(size: 13, weight: .semibold))
                        .padding(.horizontal, 12)
                        .frame(height: 36)
                        .background(Color.dashCardBackground)
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(Color.dashCardBorder, lineWidth: 1))
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                }
                .buttonStyle(.plain)
            }
            .padding(.horizontal, 16)
            .padding(.top, 8)
            .padding(.bottom, 10)
            .background(Color.dashBackground)

            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    EcuHeroCard(reading: reading, onClearDtc: onClearDtc)

                    DiagSectionTitle("Động cơ & Nhiệt độ")
                    LazyVGrid(columns: columns, spacing: 8) {
                        DiagBarTile(
                            label: "Vòng tua",
                            value: reading.rpm.map { "\($0) RPM" } ?? "--",
                            fraction: min(max(Double(reading.rpm ?? 0) / 11000.0, 0), 1),
                            accent: (reading.rpm ?? 0) >= 9000 ? .dashRed : .dashCyan
                        )
                        DiagBarTile(
                            label: "Tốc độ xe",
                            value: reading.speed.map { "\($0) km/h" } ?? "--",
                            fraction: min(max(Double(reading.speed ?? 0) / 120.0, 0), 1),
                            accent: .dashCyan
                        )
                        let ectVal = reading.ect ?? 0
                        DiagBarTile(
                            label: "Nước mát (ECT)",
                            value: reading.ect.map { UnitConversions.tempText($0, unitTemp: unitTemp) + UnitConversions.tempUnitLabel(unitTemp) } ?? "--",
                            fraction: reading.ect != nil ? min(max(Double(ectVal) / 115.0, 0.04), 1) : 0,
                            accent: ectVal >= 105 ? .dashRed : (ectVal > 0 && ectVal < 45 ? .dashAmber : .dashGreen)
                        )
                        DiagBarTile(
                            label: "Khí nạp (IAT)",
                            value: reading.iat.map { UnitConversions.tempText($0, unitTemp: unitTemp) + UnitConversions.tempUnitLabel(unitTemp) } ?? "--",
                            fraction: reading.iat != nil ? min(max(Double(reading.iat ?? 0) / 80.0, 0.04), 1) : 0,
                            accent: .dashCyan
                        )
                    }

                    DiagSectionTitle("Nhiên liệu & Đánh lửa")
                    VStack(spacing: 10) {
                        DiagInlineMeterRow(
                            label: "Bướm ga (TPS)",
                            value: reading.tps.map { "\($0)%" } ?? "--",
                            fraction: min(max(Double(reading.tps ?? 0) / 100.0, 0), 1),
                            accent: (reading.tps ?? 0) >= 85 ? .dashRed : .dashCyan
                        )
                        Divider().background(Color.dashDivider)
                        HStack(spacing: 12) {
                            DiagKeyVal(label: "Áp suất MAP", value: reading.mapKpa.map { "\($0) kPa" } ?? "--", color: .white)
                            DiagKeyVal(label: "Phun xăng (Ti)", value: reading.injectorTi.map { String(format: "%.2f ms", Double($0) / 1000.0) } ?? "--", color: .dashCyan)
                        }
                        HStack(spacing: 12) {
                            DiagKeyVal(label: "Góc đánh lửa", value: reading.ignitionTiming.map { "\($0)° BTDC" } ?? "--", color: .white)
                            DiagKeyVal(label: "Cảm biến O2", value: reading.o2Voltage.map { String(format: "%.2f V", $0) } ?? "--", color: .dashCyan)
                        }
                        HStack(spacing: 12) {
                            DiagKeyVal(label: "Hòa khí (STFT)", value: reading.stft.map { String(format: "%+d%%", $0) } ?? "--", color: .white)
                            DiagKeyVal(label: "Tải động cơ", value: reading.engineLoad.map { "\($0)%" } ?? "--", color: .dashGreen)
                        }
                    }
                    .padding(14)
                    .background(Color.dashCardBackground)
                    .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashCardBorder, lineWidth: 1))
                    .clipShape(RoundedRectangle(cornerRadius: 14))

                    DiagSectionTitle("Hệ thống điện & Công tắc")
                    VStack(spacing: 12) {
                        let battAccent: Color = {
                            guard let b = reading.battery else { return .dashTextSecondary }
                            if b > 15.2 || b < 11.4 { return .dashRed }
                            if b < 12.0 { return .dashAmber }
                            return .dashGreen
                        }()
                        DiagInlineMeterRow(
                            label: "Điện áp Ắc quy (ACG)",
                            value: reading.battery.map { String(format: "%.2f V", $0) } ?? "--",
                            fraction: reading.battery.map { min(max((Double($0) - 10.0) / 5.0, 0.05), 1) } ?? 0,
                            accent: battAccent
                        )
                        HStack(spacing: 8) {
                            SwitchPill(label: reading.sideStandDown ? "Chống: Hạ" : "Chống: Gạt", active: reading.sideStandDown, accent: .dashAmber)
                            SwitchPill(label: reading.brakePressed ? "Phanh: Bóp" : "Phanh: Nhả", active: reading.brakePressed, accent: .dashCyan)
                            SwitchPill(label: reading.idlingStopActive ? "ISS: Bật" : "ISS: Tắt", active: reading.idlingStopActive, accent: .dashGreen)
                        }
                    }
                    .padding(14)
                    .background(Color.dashCardBackground)
                    .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashCardBorder, lineWidth: 1))
                    .clipShape(RoundedRectangle(cornerRadius: 14))

                    if !reading.rawHex.isEmpty {
                        Button(action: { showRawHex.toggle() }) {
                            VStack(alignment: .leading, spacing: 8) {
                                HStack {
                                    Text("Dữ liệu khung thô BLE (#\(reading.packetCount))")
                                        .foregroundColor(.dashTextSecondary)
                                        .font(.system(size: 12, weight: .medium))
                                    Spacer()
                                    Image(systemName: showRawHex ? "chevron.up" : "chevron.down")
                                        .font(.system(size: 12, weight: .semibold))
                                        .foregroundColor(.dashTextSecondary)
                                }
                                if showRawHex {
                                    Text(reading.rawHex)
                                        .foregroundColor(.dashCyan)
                                        .font(.system(size: 11, weight: .semibold).monospaced())
                                }
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(14)
                            .background(Color.dashCardBackground)
                            .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashCardBorder, lineWidth: 1))
                            .clipShape(RoundedRectangle(cornerRadius: 14))
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(.horizontal, 16)
                .padding(.bottom, 24)
            }
        }
        .dashboardBackground()
    }
}

private struct DiagSectionTitle: View {
    let text: String
    init(_ text: String) { self.text = text }
    var body: some View {
        Text(text)
            .foregroundColor(.dashTextSecondary)
            .font(.system(size: 12, weight: .semibold))
            .padding(.top, 4)
            .padding(.leading, 2)
    }
}

private struct EcuHeroCard: View {
    let reading: EcuReading
    let onClearDtc: () -> Void
    @State private var confirmClear = false

    var body: some View {
        let hasDtc = !reading.dtcCodes.isEmpty
        let statusColor: Color = hasDtc ? .dashRed : (reading.ecuConnected ? .dashGreen : .dashAmber)

        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 10) {
                Image(systemName: hasDtc ? "exclamationmark.triangle.fill" : (reading.ecuConnected ? "checkmark.circle.fill" : "clock"))
                    .font(.system(size: 20))
                    .foregroundColor(statusColor)

                VStack(alignment: .leading, spacing: 2) {
                    Text(hasDtc ? "Phát hiện \(reading.dtcCodes.count) mã lỗi DTC" : (reading.ecuConnected ? "K-Line Honda ECU ổn định" : "Đang chờ phản hồi ECU Honda"))
                        .foregroundColor(statusColor)
                        .font(.system(size: 14, weight: .bold))
                    Text(hasDtc ? reading.dtcCodes.joined(separator: ", ") : "Mã lỗi DTC: Không có lỗi")
                        .foregroundColor(.dashTextSecondary)
                        .font(.system(size: 12))
                }
                Spacer()
                Text(String(format: "%.1f Hz", reading.packetHz))
                    .foregroundColor(.dashCyan)
                    .font(.system(size: 12, weight: .bold).monospacedDigit())
            }

            if hasDtc {
                Button(action: {
                    if confirmClear {
                        onClearDtc()
                        confirmClear = false
                    } else {
                        confirmClear = true
                    }
                }) {
                    Text(confirmClear ? "Chạm lần nữa để xác nhận xóa" : "Xóa mã lỗi ECU (Lệnh 0x60)")
                        .foregroundColor(.white)
                        .font(.system(size: 13, weight: .semibold))
                        .frame(maxWidth: .infinity)
                        .frame(height: 42)
                        .background(confirmClear ? Color.dashRed : Color.dashRed.opacity(0.18))
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(Color.dashRed.opacity(0.6), lineWidth: 1))
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                }
                .buttonStyle(.plain)
            }
        }
        .padding(14)
        .background(Color.dashCardBackground)
        .overlay(RoundedRectangle(cornerRadius: 15).stroke(statusColor.opacity(0.42), lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: 15))
    }
}

private struct DiagBarTile: View {
    let label: String
    let value: String
    let fraction: Double
    let accent: Color

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(label)
                .foregroundColor(.dashTextSecondary)
                .font(.system(size: 11, weight: .medium))
                .lineLimit(1)
            Text(value)
                .foregroundColor(.white)
                .font(.system(size: 17, weight: .bold).monospacedDigit())
                .lineLimit(1)
                .minimumScaleFactor(0.8)
            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    RoundedRectangle(cornerRadius: 99).fill(Color.dashSurfaceRaised)
                    RoundedRectangle(cornerRadius: 99).fill(accent)
                        .frame(width: geo.size.width * min(max(fraction, 0), 1))
                }
            }
            .frame(height: 4)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .frame(height: 74)
        .padding(.horizontal, 12)
        .padding(.vertical, 10)
        .background(Color.dashCardBackground)
        .overlay(RoundedRectangle(cornerRadius: 13).stroke(Color.dashCardBorder, lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: 13))
    }
}

private struct DiagInlineMeterRow: View {
    let label: String
    let value: String
    let fraction: Double
    let accent: Color

    var body: some View {
        VStack(spacing: 6) {
            HStack {
                Text(label)
                    .foregroundColor(.dashTextSecondary)
                    .font(.system(size: 12, weight: .medium))
                Spacer()
                Text(value)
                    .foregroundColor(.white)
                    .font(.system(size: 15, weight: .bold).monospacedDigit())
            }
            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    RoundedRectangle(cornerRadius: 99).fill(Color.dashSurfaceRaised)
                    RoundedRectangle(cornerRadius: 99).fill(accent)
                        .frame(width: geo.size.width * min(max(fraction, 0), 1))
                }
            }
            .frame(height: 5)
        }
    }
}

private struct DiagKeyVal: View {
    let label: String
    let value: String
    let color: Color

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(label)
                .foregroundColor(.dashTextSecondary)
                .font(.system(size: 11))
                .lineLimit(1)
            Text(value)
                .foregroundColor(color)
                .font(.system(size: 15, weight: .bold).monospacedDigit())
                .lineLimit(1)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct SwitchPill: View {
    let label: String
    let active: Bool
    let accent: Color

    var body: some View {
        Text(label)
            .foregroundColor(active ? accent : .dashTextSecondary)
            .font(.system(size: 11, weight: .semibold))
            .lineLimit(1)
            .frame(maxWidth: .infinity)
            .frame(height: 34)
            .background(active ? accent.opacity(0.16) : Color.dashSurfaceRaised)
            .overlay(RoundedRectangle(cornerRadius: 9).stroke(active ? accent.opacity(0.5) : Color.dashCardBorder, lineWidth: 1))
            .clipShape(RoundedRectangle(cornerRadius: 9))
    }
}
