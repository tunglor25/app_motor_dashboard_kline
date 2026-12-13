import Foundation
import SwiftUI

struct DiagnosticsScreen: View {
    let reading: EcuReading
    var unitTemp: String = "c"
    let onBack: () -> Void
    var onClearDtc: () -> Void = {}
    var onNavigateLogs: () -> Void = {}

    private var columns: [GridItem] {
        [GridItem(.flexible(), spacing: 10), GridItem(.flexible(), spacing: 10)]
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
                    HStack(spacing: 10) {
                        Image(systemName: reading.ecuConnected ? "checkmark.circle.fill" : "clock")
                            .foregroundColor(reading.ecuConnected ? .dashGreen : .dashAmber)
                        Text(reading.ecuConnected ? "K-Line ECU đã kết nối" : "Đang chờ phản hồi ECU Honda")
                            .foregroundColor(reading.ecuConnected ? .dashGreen : .dashAmber)
                            .font(.system(size: 13, weight: .semibold))
                        Spacer()
                        Text(String(format: "%.1f Hz", reading.packetHz))
                            .foregroundColor(.dashTextSecondary)
                            .font(.system(size: 12, weight: .medium).monospacedDigit())
                    }
                    .padding(14)
                    .background(Color.dashCardBackground)
                    .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashCardBorder, lineWidth: 1))
                    .clipShape(RoundedRectangle(cornerRadius: 14))

                    LazyVGrid(columns: columns, spacing: 10) {
                        DiagParamTile(label: "Vòng tua", value: reading.rpm.map { "\($0) RPM" } ?? "--", color: .white)
                        DiagParamTile(label: "Tốc độ xe", value: reading.speed.map { "\($0) km/h" } ?? "--", color: .white)
                        DiagParamTile(
                            label: "Nước mát (ECT)",
                            value: reading.ect.map { UnitConversions.tempText($0, unitTemp: unitTemp) + UnitConversions.tempUnitLabel(unitTemp) } ?? "--",
                            color: (reading.ect ?? 0) >= 105 ? .dashRed : .dashGreen
                        )
                        DiagParamTile(
                            label: "Khí nạp (IAT)",
                            value: reading.iat.map { UnitConversions.tempText($0, unitTemp: unitTemp) + UnitConversions.tempUnitLabel(unitTemp) } ?? "--",
                            color: .white
                        )
                        DiagParamTile(label: "Bướm ga (TPS)", value: reading.tps.map { "\($0)%" } ?? "--", color: .dashCyan)
                        DiagParamTile(label: "Áp suất MAP", value: reading.mapKpa.map { "\($0) kPa" } ?? "--", color: .white)
                        DiagParamTile(label: "Ắc quy", value: reading.battery.map { String(format: "%.2f V", $0) } ?? "--", color: .dashGreen)
                        DiagParamTile(label: "Cảm biến O2", value: reading.o2Voltage.map { String(format: "%.2f V", $0) } ?? "--", color: .dashCyan)
                        DiagParamTile(label: "Góc đánh lửa", value: reading.ignitionTiming.map { "\($0)° BTDC" } ?? "--", color: .white)
                        DiagParamTile(label: "Phun xăng (Ti)", value: reading.injectorTi.map { String(format: "%.2f ms", Double($0) / 1000.0) } ?? "--", color: .dashCyan)
                        DiagParamTile(label: "Hòa khí (STFT)", value: reading.stft.map { String(format: "%+d%%", $0) } ?? "--", color: .white)
                        DiagParamTile(
                            label: "Chân chống / Tải",
                            value: reading.engineLoad.map { (reading.sideStandDown ? "Hạ · " : "Gạt · ") + "\($0)%" } ?? "--",
                            color: reading.sideStandDown ? .dashAmber : .dashGreen
                        )
                    }

                    DtcCard(dtcCodes: reading.dtcCodes, onClearDtc: onClearDtc)

                    if !reading.rawHex.isEmpty {
                        VStack(alignment: .leading, spacing: 6) {
                            Text("Khung dữ liệu BLE (#\(reading.packetCount))")
                                .foregroundColor(.dashTextSecondary)
                                .font(.system(size: 12, weight: .medium))
                            Text(reading.rawHex)
                                .foregroundColor(.dashCyan)
                                .font(.system(size: 12, weight: .semibold).monospaced())
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(14)
                        .background(Color.dashCardBackground)
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashCardBorder, lineWidth: 1))
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                    }
                }
                .padding(.horizontal, 16)
                .padding(.bottom, 24)
            }
        }
        .dashboardBackground()
    }
}

private struct DiagParamTile: View {
    let label: String
    let value: String
    let color: Color

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(label)
                .foregroundColor(.dashTextSecondary)
                .font(.system(size: 12, weight: .medium))
                .lineLimit(1)
            Text(value)
                .foregroundColor(color)
                .font(.system(size: 18, weight: .bold).monospacedDigit())
                .lineLimit(1)
                .minimumScaleFactor(0.8)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .frame(height: 68)
        .padding(.horizontal, 14)
        .background(Color.dashCardBackground)
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashCardBorder, lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }
}

private struct DtcCard: View {
    let dtcCodes: [String]
    let onClearDtc: () -> Void
    @State private var confirmClear = false

    var body: some View {
        let hasDtc = !dtcCodes.isEmpty
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 12) {
                Image(systemName: hasDtc ? "exclamationmark.triangle.fill" : "checkmark.circle.fill")
                    .font(.system(size: 22))
                    .foregroundColor(hasDtc ? .dashRed : .dashGreen)
                    .frame(width: 40, height: 40)
                    .background((hasDtc ? Color.dashRed : Color.dashGreen).opacity(0.14))
                    .clipShape(RoundedRectangle(cornerRadius: 10))

                VStack(alignment: .leading, spacing: 2) {
                    Text("Mã lỗi ECU (DTC)")
                        .foregroundColor(.dashTextSecondary)
                        .font(.system(size: 12, weight: .medium))
                    Text(hasDtc ? dtcCodes.joined(separator: ", ") : "Không có mã lỗi")
                        .foregroundColor(hasDtc ? .dashRed : .dashGreen)
                        .font(.system(size: 16, weight: .bold))
                }
                Spacer()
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
                    Text(confirmClear ? "Chạm lần nữa để xác nhận xóa" : "Xóa mã lỗi ECU (0x60 / Mode 04)")
                        .foregroundColor(.white)
                        .font(.system(size: 13, weight: .semibold))
                        .frame(maxWidth: .infinity)
                        .frame(height: 42)
                        .background(Color.dashRed.opacity(confirmClear ? 0.85 : 0.25))
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(Color.dashRed.opacity(0.6), lineWidth: 1))
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                }
                .buttonStyle(.plain)
            }
        }
        .padding(14)
        .background(Color.dashCardBackground)
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(hasDtc ? Color.dashRed.opacity(0.4) : Color.dashCardBorder, lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }
}
