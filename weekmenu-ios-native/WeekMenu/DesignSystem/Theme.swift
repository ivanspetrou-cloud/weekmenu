import SwiftUI
import UIKit

/// Цвета и шрифты из веб-версии: тёплый «масляный» фон, чернильные обводки, вишнёвая главная кнопка.
enum Theme {
    static let butter = Color(hex: 0xFFF0C4)
    static let paper = Color(hex: 0xFFFBEF)
    static let ink = Color(hex: 0x2B1B55)
    static let inkSoft = Color(hex: 0x5C4F86)
    static let line = Color(hex: 0x2B1B55).opacity(0.14)
    static let cherry = Color(hex: 0xD91E46)
    static let leaf = Color(hex: 0x137A55)
    static let pink = Color(hex: 0xFFC6D5)
    static let mint = Color(hex: 0xA6E6C8)
    static let lemon = Color(hex: 0xFFE27A)
    static let lilac = Color(hex: 0xDCD0FF)
    static let peach = Color(hex: 0xFFCDA8)
    static let sky = Color(hex: 0xC6E6FF)
    static let money = Color(hex: 0xCFEBD6)

    /// Цвета аватаров людей по порядку.
    static let personColors: [Color] = [peach, sky, mint, pink, lilac, lemon]
    static func personColor(_ i: Int) -> Color { personColors[((i % 6) + 6) % 6] }

    static func satietyColor(_ s: Satiety) -> Color { s == .light ? mint : s == .mid ? lemon : peach }

    // UIKit-версии для навигации и таб-бара
    static let uiButter = UIColor(red: 1, green: 0.941, blue: 0.769, alpha: 1)
    static let uiInk = UIColor(red: 0.169, green: 0.106, blue: 0.333, alpha: 1)
    static let uiCherry = UIColor(red: 0.851, green: 0.118, blue: 0.275, alpha: 1)
    static let uiPaper = UIColor(red: 1, green: 0.984, blue: 0.937, alpha: 1)

    // Шрифты: крупные заголовки — плотный округлый, текст — системный округлый
    static func display(_ size: CGFloat) -> Font { .system(size: size, weight: .black, design: .rounded) }
    static func title(_ size: CGFloat = 20) -> Font { .system(size: size, weight: .heavy, design: .rounded) }
    static func body(_ size: CGFloat = 16, _ weight: Font.Weight = .regular) -> Font { .system(size: size, weight: weight, design: .rounded) }
    static let small = Font.system(size: 13.5, weight: .regular, design: .rounded)

    static let cardRadius: CGFloat = 22
    static let gutter: CGFloat = 18
}

extension Color {
    init(hex: UInt32) {
        self.init(.sRGB, red: Double((hex >> 16) & 0xFF) / 255, green: Double((hex >> 8) & 0xFF) / 255, blue: Double(hex & 0xFF) / 255, opacity: 1)
    }
}
