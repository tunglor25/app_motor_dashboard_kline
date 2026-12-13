import SwiftUI

struct ScreenHeader: View {
    let title: String
    let onBack: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            Button(action: onBack) {
                Image(systemName: "chevron.left")
                    .font(.system(size: 16, weight: .semibold))
                    .foregroundColor(.white)
                    .frame(width: 40, height: 40)
                    .background(Color.dashCardBackground)
                    .overlay(
                        RoundedRectangle(cornerRadius: 11)
                            .stroke(Color.dashCardBorder, lineWidth: 1)
                    )
                    .clipShape(RoundedRectangle(cornerRadius: 11))
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)

            Text(title)
                .foregroundColor(.white)
                .font(.system(size: 20, weight: .bold))
                .lineLimit(1)
                .minimumScaleFactor(0.8)

            Spacer(minLength: 0)
        }
        .padding(.vertical, 4)
    }
}
