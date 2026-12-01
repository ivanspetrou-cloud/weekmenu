import UIKit

/// Тактильный отклик — как вибрация на Андроиде. Генераторы заранее «прогреты», чтобы отклик был без задержки.
enum Haptics {
    private static let light = UIImpactFeedbackGenerator(style: .light)
    private static let medium = UIImpactFeedbackGenerator(style: .medium)
    private static let selection = UISelectionFeedbackGenerator()
    private static let notify = UINotificationFeedbackGenerator()

    /// Нажатие кнопки.
    static func tap() { light.impactOccurred(); light.prepare() }
    /// Сильнее — «хочу» в колоде.
    static func bump() { medium.impactOccurred(); medium.prepare() }
    /// Переключение: вкладки, дни, сегменты, чипы.
    static func select() { selection.selectionChanged(); selection.prepare() }
    static func success() { notify.notificationOccurred(.success); notify.prepare() }
}
