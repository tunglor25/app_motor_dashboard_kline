import SwiftUI

extension Color {
    /// ARGB hex initializer, e.g. 0xFF00D2FF (alpha, red, green, blue).
    init(argb: UInt32) {
        let a = Double((argb >> 24) & 0xFF) / 255.0
        let r = Double((argb >> 16) & 0xFF) / 255.0
        let g = Double((argb >> 8) & 0xFF) / 255.0
        let b = Double(argb & 0xFF) / 255.0
        self.init(.sRGB, red: r, green: g, blue: b, opacity: a)
    }

    static let dashCyan = Color(argb: 0xFF00D2FF)
    static let dashRed = Color(argb: 0xFFE5192B)
    static let dashAmber = Color(argb: 0xFFFFB020)
    static let dashGreen = Color(argb: 0xFF1ED760)
    static let dashDim = Color(argb: 0xFF8E9BB0)
    static let dashBackground = Color(argb: 0xFF05070A)

    static let dashCardBackground = Color(argb: 0xFF0D1118)
    static let dashCardBorder = Color(argb: 0xFF1E2636)
    static let dashSurfaceRaised = Color(argb: 0xFF151B26)
    static let dashDivider = Color(argb: 0x14FFFFFF)
    static let dashTextSecondary = Color(argb: 0xFF8E9BB0)
}
