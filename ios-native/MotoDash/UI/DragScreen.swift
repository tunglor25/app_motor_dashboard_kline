import SwiftUI

struct DragScreen: View {
    @ObservedObject var recorder: DragRecorder
    let onBack: () -> Void

    private var shown40: Int64? {
        switch recorder.state {
        case .running: return recorder.to40Ms
        case .finished: return recorder.lastRun?.to40Ms
        default: return recorder.lastRun?.to40Ms ?? recorder.bestRun?.to40Ms
        }
    }

    private var shown60: Int64? {
        switch recorder.state {
        case .running: return recorder.to60Ms
        case .finished: return recorder.lastRun?.to60Ms
        default: return recorder.lastRun?.to60Ms ?? recorder.bestRun?.to60Ms
        }
    }

    private var shown100m: Int64? {
        switch recorder.state {
        case .running: return recorder.to100mMs
        case .finished: return recorder.lastRun?.to100mMs
        default: return recorder.lastRun?.to100mMs ?? recorder.bestRun?.to100mMs
        }
    }

    private var shownElapsed: Int64 {
        switch recorder.state {
        case .running: return recorder.elapsedMs
        case .finished: return recorder.lastRun?.to60Ms ?? recorder.lastRun?.to100mMs ?? recorder.lastRun?.to40Ms ?? recorder.elapsedMs
        default: return 0
        }
    }

    var body: some View {
        VStack(spacing: 0) {
            ScreenHeader(title: "Đo gia tốc Chrono", onBack: onBack)
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .padding(.bottom, 12)
                .background(Color.dashBackground)

            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    ChronoHeroCard(
                        state: recorder.state,
                        elapsedMs: shownElapsed,
                        isNewRecord: recorder.state == .finished && recorder.isNewRecord
                    )

                    HStack(spacing: 8) {
                        SplitMetricCard(label: "0–40 km/h", timeMs: shown40, accent: .dashCyan)
                        SplitMetricCard(label: "0–60 km/h", timeMs: shown60, accent: .dashAmber)
                        SplitMetricCard(label: "0–100 m", timeMs: shown100m, accent: .dashGreen)
                    }

                    if recorder.state == .finished, let run = recorder.lastRun, run.samples.count > 1 {
                        VStack(alignment: .leading, spacing: 8) {
                            HStack {
                                Text("Biểu đồ tăng tốc (ECU)")
                                    .foregroundColor(.white)
                                    .font(.system(size: 13, weight: .semibold))
                                Spacer()
                                Text("Tốc độ · RPM")
                                    .foregroundColor(.dashTextSecondary)
                                    .font(.system(size: 11))
                            }
                            DragChart(samples: run.samples)
                        }
                        .padding(12)
                        .background(Color.dashCardBackground)
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashCardBorder, lineWidth: 1))
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                    }

                    PersonalBestCard(best: recorder.bestRun)

                    LaunchGuideStrip()

                    Group {
                        switch recorder.state {
                        case .idle:
                            DragActionButton(text: "Bắt đầu đo — Sẵn sàng xuất phát", color: .dashCyan, filled: true, onClick: recorder.arm)
                        case .staged:
                            DragActionButton(text: "Hủy chờ xuất phát", color: .dashAmber, filled: false, onClick: recorder.cancel)
                        case .running:
                            DragActionButton(text: "Dừng lượt chạy", color: .dashRed, filled: true, onClick: recorder.cancel)
                        case .finished:
                            HStack(spacing: 10) {
                                DragActionButton(text: "Đo lượt mới", color: .dashCyan, filled: true, onClick: recorder.arm)
                                DragActionButton(text: "Đặt lại", color: .dashTextSecondary, filled: false, onClick: recorder.cancel)
                            }
                        }
                    }
                    .padding(.top, 4)
                }
                .padding(16)
            }
        }
        .dashboardBackground()
    }
}

private struct ChronoHeroCard: View {
    let state: DragState
    let elapsedMs: Int64
    let isNewRecord: Bool

    private var statusMeta: (String, Color) {
        switch state {
        case .idle: return ("Sẵn sàng", .dashTextSecondary)
        case .staged: return ("Chờ xuất phát — Dừng < 3 km/h", .dashAmber)
        case .running: return ("Đang bấm giờ", .dashGreen)
        case .finished: return (isNewRecord ? "Kỷ lục mới" : "Hoàn thành", isNewRecord ? .dashGreen : .dashCyan)
        }
    }

    var body: some View {
        let (label, color) = statusMeta
        let borderColor: Color = state == .running ? .dashGreen.opacity(0.55) : (state == .staged ? .dashAmber.opacity(0.55) : .dashCardBorder)

        VStack(spacing: 10) {
            HStack(spacing: 10) {
                StartTreeLamp(active: state == .staged || state == .running, color: .dashAmber)
                StartTreeLamp(active: state == .staged || state == .running, color: .dashAmber)
                StartTreeLamp(active: state == .running || state == .finished, color: .dashGreen)
            }

            Text(String(format: "%.2f s", Double(elapsedMs) / 1000.0))
                .foregroundColor(.white)
                .font(.system(size: 54, weight: .bold).monospacedDigit())

            HStack(spacing: 6) {
                if isNewRecord {
                    Image(systemName: "trophy.fill")
                        .font(.system(size: 12))
                        .foregroundColor(.dashGreen)
                }
                Text(label)
                    .foregroundColor(color)
                    .font(.system(size: 12, weight: .semibold))
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 5)
            .background(color.opacity(0.14))
            .overlay(Capsule().stroke(color.opacity(0.45), lineWidth: 1))
            .clipShape(Capsule())
        }
        .frame(maxWidth: .infinity)
        .padding(.horizontal, 16)
        .padding(.vertical, 18)
        .background(Color.dashCardBackground)
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(borderColor, lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: 16))
    }
}

private struct StartTreeLamp: View {
    let active: Bool
    let color: Color

    var body: some View {
        Circle()
            .fill(active ? color : Color.dashSurfaceRaised)
            .frame(width: 14, height: 14)
            .overlay(Circle().stroke(active ? color : Color.dashCardBorder, lineWidth: 1))
    }
}

private struct SplitMetricCard: View {
    let label: String
    let timeMs: Int64?
    let accent: Color

    var body: some View {
        VStack(alignment: .leading) {
            Text(label)
                .foregroundColor(.dashTextSecondary)
                .font(.system(size: 11, weight: .semibold))
                .lineLimit(1)
            Spacer()
            Text(timeMs.map { String(format: "%.2fs", Double($0) / 1000.0) } ?? "--.--")
                .foregroundColor(timeMs != nil ? .white : .dashTextSecondary)
                .font(.system(size: 20, weight: .bold).monospacedDigit())
                .lineLimit(1)
                .minimumScaleFactor(0.8)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .frame(height: 78)
        .padding(.horizontal, 10)
        .padding(.vertical, 10)
        .background(Color.dashCardBackground)
        .overlay(RoundedRectangle(cornerRadius: 13).stroke(timeMs != nil ? accent.opacity(0.4) : Color.dashCardBorder, lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: 13))
    }
}

private struct PersonalBestCard: View {
    let best: DragRun?

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 8) {
                Image(systemName: "trophy.fill")
                    .font(.system(size: 15))
                    .foregroundColor(.dashAmber)
                Text("Kỷ lục cá nhân (ECU)")
                    .foregroundColor(.white)
                    .font(.system(size: 14, weight: .semibold))
            }
            if let best {
                HStack {
                    BestInlineStat(label: "0–40", value: best.to40Ms.map { String(format: "%.2fs", Double($0) / 1000.0) } ?? "--")
                    Spacer()
                    BestInlineStat(label: "0–60", value: best.to60Ms.map { String(format: "%.2fs", Double($0) / 1000.0) } ?? "--")
                    Spacer()
                    BestInlineStat(label: "100m", value: best.to100mMs.map { String(format: "%.2fs", Double($0) / 1000.0) } ?? "--")
                }
            } else {
                Text("Chưa có lượt chạy nào được lưu. Bấm Bắt đầu đo để thiết lập thành tích đầu tiên.")
                    .foregroundColor(.dashTextSecondary)
                    .font(.system(size: 12))
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(14)
        .background(Color.dashCardBackground)
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashCardBorder, lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }
}

private struct BestInlineStat: View {
    let label: String
    let value: String

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(label)
                .foregroundColor(.dashTextSecondary)
                .font(.system(size: 11))
            Text(value)
                .foregroundColor(.dashAmber)
                .font(.system(size: 16, weight: .bold).monospacedDigit())
        }
    }
}

private struct LaunchGuideStrip: View {
    var body: some View {
        HStack {
            GuideStep(step: "1", text: "Dừng < 3 km/h")
            Spacer()
            GuideStep(step: "2", text: "Vặn ga >= 80%")
            Spacer()
            GuideStep(step: "3", text: "Tự bấm giờ")
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 10)
        .background(Color.dashCardBackground)
        .overlay(RoundedRectangle(cornerRadius: 13).stroke(Color.dashCardBorder, lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: 13))
    }
}

private struct GuideStep: View {
    let step: String
    let text: String

    var body: some View {
        VStack(spacing: 3) {
            Text(step)
                .foregroundColor(.dashCyan)
                .font(.system(size: 12, weight: .bold).monospacedDigit())
            Text(text)
                .foregroundColor(.dashTextSecondary)
                .font(.system(size: 11))
                .lineLimit(1)
        }
    }
}

private struct DragActionButton: View {
    let text: String
    let color: Color
    var filled: Bool = false
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            Text(text)
                .foregroundColor(filled && color == .dashCyan ? Color(argb: 0xFF05070A) : (filled ? .white : color))
                .font(.system(size: 15, weight: .bold))
                .frame(maxWidth: .infinity)
                .frame(height: 52)
                .background(filled ? color : color.opacity(0.14))
                .overlay(RoundedRectangle(cornerRadius: 13).stroke(filled ? color : color.opacity(0.45), lineWidth: 1))
                .clipShape(RoundedRectangle(cornerRadius: 13))
        }
        .buttonStyle(.plain)
    }
}

private struct DragChart: View {
    let samples: [DragSample]

    var body: some View {
        let maxTime = Double(max(samples.last?.timeMs ?? 1, 1))
        let maxSpeed = Double(max(samples.map(\.speedKmh).max() ?? 1, 1))
        let maxRpm = Double(max(samples.map(\.rpm).max() ?? 1, 1))

        Canvas { context, size in
            func points(_ valueOf: (DragSample) -> Double, maxValue: Double) -> [CGPoint] {
                samples.map { s in
                    CGPoint(
                        x: (Double(s.timeMs) / maxTime) * size.width,
                        y: size.height - (valueOf(s) / maxValue) * size.height
                    )
                }
            }
            func drawSeries(_ pts: [CGPoint], color: Color) {
                guard pts.count > 1 else { return }
                var path = Path()
                path.addLines(pts)
                context.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: 3, lineCap: .round, lineJoin: .round))
            }
            drawSeries(points({ Double($0.rpm) }, maxValue: maxRpm), color: Color.dashAmber.opacity(0.65))
            drawSeries(points({ Double($0.speedKmh) }, maxValue: maxSpeed), color: .dashCyan)
        }
        .frame(height: 148)
        .padding(10)
        .background(Color.dashBackground)
        .clipShape(RoundedRectangle(cornerRadius: 10))
    }
}
