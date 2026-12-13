import SwiftUI

struct DragScreen: View {
    @ObservedObject var recorder: DragRecorder
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            ScreenHeader(title: "Đo gia tốc", onBack: onBack)
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .padding(.bottom, 12)
                .background(Color.dashBackground)

            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    switch recorder.state {
                    case .idle:
                        IdleContent(onArm: recorder.arm)
                    case .staged:
                        StagedContent(onCancel: recorder.cancel)
                    case .running:
                        RunningContent(
                            elapsedMs: recorder.elapsedMs,
                            to40Ms: recorder.to40Ms,
                            to60Ms: recorder.to60Ms,
                            to100mMs: recorder.to100mMs,
                            onCancel: recorder.cancel
                        )
                    case .finished:
                        FinishedContent(
                            run: recorder.lastRun,
                            best: recorder.bestRun,
                            isNewRecord: recorder.isNewRecord,
                            onRetry: recorder.arm,
                            onCancel: recorder.cancel
                        )
                    }
                }
                .padding(16)
            }
        }
        .dashboardBackground()
    }
}

private struct IdleContent: View {
    let onArm: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("Đo thời gian tăng tốc 0–40, 0–60 km/h và 100m đầu tiên trực tiếp bằng dữ liệu tốc độ và bướm ga thật từ ECU.")
                .foregroundColor(.dashTextSecondary)
                .font(.system(size: 14))
                .padding(14)
                .background(Color.dashCardBackground)
                .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashCardBorder, lineWidth: 1))
                .clipShape(RoundedRectangle(cornerRadius: 14))

            DragActionButton(text: "Bắt đầu đo", color: .dashCyan, onClick: onArm)
        }
    }
}

private struct StagedContent: View {
    let onCancel: () -> Void

    var body: some View {
        VStack(spacing: 16) {
            VStack(spacing: 6) {
                Image(systemName: "flag.checkered")
                    .font(.system(size: 28))
                    .foregroundColor(.dashAmber)
                Text("Sẵn sàng xuất phát")
                    .foregroundColor(.white)
                    .font(.system(size: 18, weight: .bold))
                Text("Dừng hẳn xe về 0 km/h, sau đó vặn ga để đồng hồ tự động bấm giờ.")
                    .foregroundColor(.dashTextSecondary)
                    .font(.system(size: 13))
                    .multilineTextAlignment(.center)
            }
            .frame(maxWidth: .infinity)
            .padding(24)
            .background(Color.dashCardBackground)
            .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashAmber.opacity(0.45), lineWidth: 1))
            .clipShape(RoundedRectangle(cornerRadius: 14))

            DragActionButton(text: "Hủy", color: .dashTextSecondary, onClick: onCancel)
        }
    }
}

private struct RunningContent: View {
    let elapsedMs: Int64
    let to40Ms: Int64?
    let to60Ms: Int64?
    let to100mMs: Int64?
    let onCancel: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(String(format: "%.2fs", Double(elapsedMs) / 1000.0))
                .foregroundColor(.white)
                .font(.system(size: 52, weight: .bold).monospacedDigit())
                .frame(maxWidth: .infinity, alignment: .center)
                .padding(.vertical, 10)

            SplitRow(label: "0–40 km/h", timeMs: to40Ms)
            SplitRow(label: "0–60 km/h", timeMs: to60Ms)
            SplitRow(label: "100m đầu", timeMs: to100mMs)

            DragActionButton(text: "Dừng lượt chạy", color: .dashRed, onClick: onCancel)
                .padding(.top, 6)
        }
    }
}

private struct FinishedContent: View {
    let run: DragRun?
    let best: DragRun?
    let isNewRecord: Bool
    let onRetry: () -> Void
    let onCancel: () -> Void

    var body: some View {
        if let run {
            VStack(alignment: .leading, spacing: 12) {
                if isNewRecord {
                    HStack(spacing: 8) {
                        Image(systemName: "trophy.fill").foregroundColor(.dashGreen)
                        Text("Kỷ lục mới")
                            .foregroundColor(.dashGreen)
                            .font(.system(size: 16, weight: .bold))
                    }
                    .padding(.bottom, 4)
                }
                SplitRow(label: "0–40 km/h", timeMs: run.to40Ms, best: best?.to40Ms)
                SplitRow(label: "0–60 km/h", timeMs: run.to60Ms, best: best?.to60Ms)
                SplitRow(label: "100m đầu", timeMs: run.to100mMs, best: best?.to100mMs)

                if run.samples.count > 1 {
                    Text("Biểu đồ tốc độ / vòng tua")
                        .foregroundColor(.dashTextSecondary)
                        .font(.system(size: 13, weight: .semibold))
                        .padding(.top, 8)
                    DragChart(samples: run.samples)
                }

                HStack(spacing: 10) {
                    DragActionButton(text: "Thử lại", color: .dashCyan, onClick: onRetry)
                    DragActionButton(text: "Thoát", color: .dashTextSecondary, onClick: onCancel)
                }
                .padding(.top, 8)
            }
        }
    }
}

private struct SplitRow: View {
    let label: String
    let timeMs: Int64?
    var best: Int64?

    var body: some View {
        HStack {
            Text(label)
                .foregroundColor(.dashTextSecondary)
                .font(.system(size: 14, weight: .medium))
            Spacer()
            if let best, timeMs != nil {
                Text(String(format: "Kỷ lục %.2fs", Double(best) / 1000.0))
                    .foregroundColor(.dashTextSecondary)
                    .font(.system(size: 12).monospacedDigit())
                    .padding(.trailing, 8)
            }
            Text(timeMs.map { String(format: "%.2fs", Double($0) / 1000.0) } ?? "--")
                .foregroundColor(timeMs != nil ? .white : .dashTextSecondary)
                .font(.system(size: 20, weight: .bold).monospacedDigit())
        }
        .padding(.horizontal, 14)
        .frame(height: 58)
        .background(Color.dashCardBackground)
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashCardBorder, lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }
}

private struct DragActionButton: View {
    let text: String
    let color: Color
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            Text(text)
                .foregroundColor(color)
                .font(.system(size: 15, weight: .semibold))
                .frame(maxWidth: .infinity)
                .frame(height: 48)
                .background(color.opacity(0.14))
                .overlay(RoundedRectangle(cornerRadius: 12).stroke(color.opacity(0.45), lineWidth: 1))
                .clipShape(RoundedRectangle(cornerRadius: 12))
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
            drawSeries(points({ Double($0.rpm) }, maxValue: maxRpm), color: Color.dashAmber.opacity(0.6))
            drawSeries(points({ Double($0.speedKmh) }, maxValue: maxSpeed), color: .dashCyan)
        }
        .frame(height: 160)
        .padding(12)
        .background(Color.dashCardBackground)
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.dashCardBorder, lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }
}
