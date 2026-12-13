import SwiftUI

extension Color {
    /// ARGB hex initializer, e.g. 0xFF38BDF8 (alpha, red, green, blue).
    init(argb: UInt32) {
        let a = Double((argb >> 24) & 0xFF) / 255.0
        let r = Double((argb >> 16) & 0xFF) / 255.0
        let g = Double((argb >> 8) & 0xFF) / 255.0
        let b = Double(argb & 0xFF) / 255.0
        self.init(.sRGB, red: r, green: g, blue: b, opacity: a)
    }

    static let dashCyan = Color(argb: 0xFF38BDF8)
    static let dashRed = Color(argb: 0xFFE61E2A)
    static let dashAmber = Color(argb: 0xFFF59E0B)
    static let dashGreen = Color(argb: 0xFF22C55E)
    static let dashDim = Color(argb: 0xFF94A3B8)
    static let dashBackground = Color(argb: 0xFF090B10)

    static let dashCardBackground = Color(argb: 0xFF131720)
    static let dashCardBorder = Color(argb: 0x14FFFFFF)
    static let dashSurfaceRaised = Color(argb: 0xFF1C2230)
    static let dashDivider = Color(argb: 0x14FFFFFF)
    static let dashTextSecondary = Color(argb: 0xFF94A3B8)
}
