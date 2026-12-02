import UIKit

/// Тактильный отклик по смыслу действия — как на Андроиде. Сила из настроек (`Look.haptics`):
/// 0 — выкл, 1 — слабый, 2 — средний, 3 — сильный. Генераторы заранее «прогреты», чтобы отклик был без задержки.
enum Haptics {
    enum Kind {
        /// Переключение: вкладка, день, пункт переключателя, чип.
        case tick
        /// Отметили (куплено, прибор есть).
        case on
        /// Сняли отметку.
        case off
        /// Карточку дотянули до порога «хочу/нет» — отпускай.
        case threshold
        /// Карточка улетела вправо.
        case like
        /// Карточка улетела влево.
        case nope
        /// Совпадение.
        case match
        /// Готово: список скопирован, всё куплено.
        case success
    }

    private static let light = UIImpactFeedbackGenerator(style: .light)
    private static let rigid = UIImpactFeedbackGenerator(style: .rigid)
    private static let soft = UIImpactFeedbackGenerator(style: .soft)
    private static let medium = UIImpactFeedbackGenerator(style: .medium)
    private static let selection = UISelectionFeedbackGenerator()
    private static let notify = UINotificationFeedbackGenerator()

    private static var level: Int { Look.shared.haptics }
    private static var k: CGFloat { level == 1 ? 0.45 : level == 3 ? 1 : 0.75 }

    static func play(_ kind: Kind) {
        guard level > 0 else { return }
        switch kind {
        case .tick:
            if level >= 2 { selection.selectionChanged(); selection.prepare() } else { hit(light, 0.6) }
        case .on: hit(rigid, 0.8)
        case .off: hit(soft, 0.8)
        case .threshold: hit(rigid, 1)
        case .like:
            hit(soft, 0.6)
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.04) { hit(rigid, 1) }
        case .nope: hit(medium, 0.9)
        case .match:
            notify.notificationOccurred(.success); notify.prepare()
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.13) { hit(rigid, 0.8) }
        case .success:
            hit(rigid, 0.8)
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.07) { hit(light, 0.8) }
        }
    }

    private static func hit(_ g: UIImpactFeedbackGenerator, _ scale: CGFloat) {
        g.impactOccurred(intensity: min(1, max(0.05, scale * k)))
        g.prepare()
    }

    // Короткие имена, которыми пользуется старый код
    /// Нажатие кнопки.
    static func tap() { play(.tick) }
    /// Сильнее — «хочу» в колоде.
    static func bump() { play(.like) }
    /// Переключение: вкладки, дни, сегменты, чипы.
    static func select() { play(.tick) }
    static func success() { play(.success) }
}
