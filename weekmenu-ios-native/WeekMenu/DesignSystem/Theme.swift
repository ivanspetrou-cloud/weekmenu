import SwiftUI
import UIKit

/// Цвета и шрифты из веб-версии: тёплый «масляный» фон, чернильные обводки, вишнёвая главная кнопка.
/// Все цвета динамические: светлая тема — из веб-версии, тёмная — глубокий фиолетовый фон, кремовый текст, тёмные обводки
/// (те же значения, что на Андроиде). Какая тема сейчас — решает `Look.theme` через overrideUserInterfaceStyle окна.
enum Theme {
    static let uiButter = dyn(0xFFF0C4, 0x1A1330)
    static let uiPaper = dyn(0xFFFBEF, 0x2A2148)
    static let uiInk = dyn(0x2B1B55, 0xFFF0C4)
    static let uiEdge = dyn(0x2B1B55, 0x0E0A1C)
    static let uiCherry = dyn(0xD91E46, 0xE8455F)
    static let uiOnInk = dyn(0xFFFFFF, 0x1A1330)

    static let butter = Color(uiButter)
    static let paper = Color(uiPaper)
    /// Цвет текста и тёмных заливок.
    static let ink = Color(uiInk)
    /// Обводки и «тени» карточек — в тёмной теме остаются тёмными.
    static let edge = Color(uiEdge)
    static let inkSoft = Color(dyn(0x5C4F86, 0xD2C9EE))
    /// Текст и значки поверх заливки ink (выбранная вкладка, номер шага, тост).
    static let onInk = Color(uiOnInk)
    /// Текст и значки поверх заливки leaf (галочки «готово»/«куплено»).
    static let onLeaf = Color(dyn(0xFFFFFF, 0x0E2A1E))
    static let line = Color(dyn(0x2B1B55, 0xFFF0C4, lightAlpha: 0.14, darkAlpha: 0.16))
    static let cherry = Color(uiCherry)
    static let leaf = Color(dyn(0x137A55, 0x5ED3A0))
    static let pink = Color(dyn(0xFFC6D5, 0x5A2638))
    static let mint = Color(dyn(0xA6E6C8, 0x1F4A3A))
    static let lemon = Color(dyn(0xFFE27A, 0x5B48A8))
    static let lilac = Color(dyn(0xDCD0FF, 0x3B2F68))
    static let peach = Color(dyn(0xFFCDA8, 0x6A2E45))
    static let sky = Color(dyn(0xC6E6FF, 0x1F3C5A))
    static let money = Color(dyn(0xCFEBD6, 0x1F4732))

    /// Выбранный вариант (карточка, чип, пункт списка): в светлой теме мятный, в тёмной — кремовая подсветка,
    /// как у переключателей, чтобы «выбрано» везде выглядело одинаково.
    static let selected = Color(dyn(0xA6E6C8, 0xFFF0C4))
    /// Текст и значки на выбранном варианте.
    static func fg(_ sel: Bool) -> Color { sel ? Color(dyn(0x2B1B55, 0x1A1330)) : ink }
    /// Второстепенный текст на выбранном варианте.
    static func fgSoft(_ sel: Bool) -> Color { sel ? Color(dyn(0x5C4F86, 0x5C4F86)) : inkSoft }

    /// Цвета аватаров людей по порядку.
    static let personColors: [Color] = [peach, sky, mint, pink, lilac, lemon]
    static func personColor(_ i: Int) -> Color { personColors[((i % 6) + 6) % 6] }

    static func satietyColor(_ s: Satiety) -> Color { s == .light ? mint : s == .mid ? lemon : peach }

    // Шрифты: крупные заголовки — плотный округлый, текст — системный округлый
    static func display(_ size: CGFloat) -> Font { .system(size: size, weight: .black, design: .rounded) }
    static func title(_ size: CGFloat = 20) -> Font { .system(size: size, weight: .heavy, design: .rounded) }
    static func body(_ size: CGFloat = 16, _ weight: Font.Weight = .regular) -> Font { .system(size: size, weight: weight, design: .rounded) }
    static let small = Font.system(size: 13.5, weight: .regular, design: .rounded)

    static let cardRadius: CGFloat = 22
    static let gutter: CGFloat = 18

    private static func dyn(_ light: UInt32, _ dark: UInt32, lightAlpha: CGFloat = 1, darkAlpha: CGFloat = 1) -> UIColor {
        UIColor { tc in
            tc.userInterfaceStyle == .dark ? UIColor(hex: dark, alpha: darkAlpha) : UIColor(hex: light, alpha: lightAlpha)
        }
    }
}

extension UIColor {
    convenience init(hex: UInt32, alpha: CGFloat = 1) {
        self.init(red: CGFloat((hex >> 16) & 0xFF) / 255, green: CGFloat((hex >> 8) & 0xFF) / 255, blue: CGFloat(hex & 0xFF) / 255, alpha: alpha)
    }
}

extension Color {
    init(hex: UInt32) {
        self.init(.sRGB, red: Double((hex >> 16) & 0xFF) / 255, green: Double((hex >> 8) & 0xFF) / 255, blue: Double(hex & 0xFF) / 255, opacity: 1)
    }
}

/// Оформление и поведение, которые выбирает пользователь: тема, сила отклика, не гасить экран.
/// Хранится отдельно от состояния меню (как на Андроиде), чтобы «Начать всё с нуля» его не сбрасывало.
final class Look: ObservableObject {
    static let shared = Look()
    private let d = UserDefaults.standard

    /// system, light или dark.
    @Published private(set) var theme: String
    /// 0 — выкл, 1 — слабый, 2 — средний, 3 — сильный.
    @Published private(set) var haptics: Int
    /// Не гасить экран, пока открыт рецепт.
    @Published private(set) var keepAwake: Bool

    private init() {
        theme = d.string(forKey: "look.theme") ?? "system"
        haptics = d.object(forKey: "look.haptics") == nil ? 2 : min(3, max(0, d.integer(forKey: "look.haptics")))
        keepAwake = d.object(forKey: "look.keepAwake") == nil ? true : d.bool(forKey: "look.keepAwake")
    }

    var style: UIUserInterfaceStyle { theme == "dark" ? .dark : theme == "light" ? .light : .unspecified }

    func chooseTheme(_ v: String) {
        theme = v; d.set(v, forKey: "look.theme")
        applyStyle()
    }
    func chooseHaptics(_ v: Int) { haptics = min(3, max(0, v)); d.set(haptics, forKey: "look.haptics") }
    func chooseKeepAwake(_ v: Bool) { keepAwake = v; d.set(v, forKey: "look.keepAwake") }

    /// Применить тему ко всем окнам приложения — с плавным перетеканием цветов.
    func applyStyle() {
        for scene in UIApplication.shared.connectedScenes {
            guard let ws = scene as? UIWindowScene else { continue }
            for w in ws.windows {
                UIView.transition(with: w, duration: 0.3, options: [.transitionCrossDissolve, .allowUserInteraction]) {
                    w.overrideUserInterfaceStyle = self.style
                }
            }
        }
    }
}
