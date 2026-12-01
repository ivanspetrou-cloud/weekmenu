import UIKit

/// Короткие уведомления сверху экрана поверх всего (в том числе поверх шторок). Сделано на UIKit:
/// отдельный слой в окне, не зависит от того, какой экран сейчас открыт.
final class ToastPresenter {
    weak var window: UIWindow?
    private var current: UIView?
    private var hideWork: DispatchWorkItem?

    func show(_ text: String, duration: TimeInterval = 2.6) {
        guard let window else { return }
        current?.removeFromSuperview()
        hideWork?.cancel()

        let label = UILabel()
        label.text = text
        label.numberOfLines = 0
        label.textAlignment = .center
        label.textColor = Theme.uiPaper
        label.font = UIFont.systemFont(ofSize: 15, weight: .semibold).rounded()

        let box = UIView()
        box.backgroundColor = Theme.uiInk
        box.layer.cornerRadius = 18
        box.layer.cornerCurve = .continuous
        box.isUserInteractionEnabled = false
        box.accessibilityLabel = text
        label.translatesAutoresizingMaskIntoConstraints = false
        box.addSubview(label)
        box.translatesAutoresizingMaskIntoConstraints = false
        window.addSubview(box)
        NSLayoutConstraint.activate([
            label.leadingAnchor.constraint(equalTo: box.leadingAnchor, constant: 16),
            label.trailingAnchor.constraint(equalTo: box.trailingAnchor, constant: -16),
            label.topAnchor.constraint(equalTo: box.topAnchor, constant: 12),
            label.bottomAnchor.constraint(equalTo: box.bottomAnchor, constant: -12),
            box.centerXAnchor.constraint(equalTo: window.centerXAnchor),
            box.leadingAnchor.constraint(greaterThanOrEqualTo: window.leadingAnchor, constant: 20),
            box.trailingAnchor.constraint(lessThanOrEqualTo: window.trailingAnchor, constant: -20),
            box.topAnchor.constraint(equalTo: window.safeAreaLayoutGuide.topAnchor, constant: 8),
        ])
        current = box
        UIAccessibility.post(notification: .announcement, argument: text)

        box.alpha = 0
        box.transform = CGAffineTransform(translationX: 0, y: -20).scaledBy(x: 0.96, y: 0.96)
        UIView.animate(withDuration: 0.45, delay: 0, usingSpringWithDamping: 0.75, initialSpringVelocity: 0.4) {
            box.alpha = 1
            box.transform = .identity
        }
        let work = DispatchWorkItem { [weak box] in
            UIView.animate(withDuration: 0.25, animations: {
                box?.alpha = 0
                box?.transform = CGAffineTransform(translationX: 0, y: -12)
            }, completion: { _ in box?.removeFromSuperview() })
        }
        hideWork = work
        DispatchQueue.main.asyncAfter(deadline: .now() + duration, execute: work)
    }
}

extension ToastPresenter {
    /// «Совпадение» — сердечко выскакивает по центру, пульсирует и улетает вверх.
    func showMatch() {
        guard let window else { return }
        let text = Loc.pick("Совпадение", "It’s a match", "Treffer")
        Haptics.success()
        UIAccessibility.post(notification: .announcement, argument: text)

        let heart = UIImageView(image: UIImage(systemName: "heart.fill", withConfiguration: UIImage.SymbolConfiguration(pointSize: 96, weight: .bold)))
        heart.tintColor = Theme.uiCherry
        heart.layer.shadowColor = Theme.uiInk.cgColor
        heart.layer.shadowOpacity = 1
        heart.layer.shadowRadius = 0
        heart.layer.shadowOffset = CGSize(width: 0, height: 4)

        let label = UILabel()
        label.text = text
        label.font = UIFont.systemFont(ofSize: 26, weight: .black).rounded()
        label.textColor = Theme.uiInk

        let stack = UIStackView(arrangedSubviews: [heart, label])
        stack.axis = .vertical
        stack.alignment = .center
        stack.spacing = 10
        stack.isUserInteractionEnabled = false
        stack.translatesAutoresizingMaskIntoConstraints = false
        window.addSubview(stack)
        NSLayoutConstraint.activate([
            stack.centerXAnchor.constraint(equalTo: window.centerXAnchor),
            stack.centerYAnchor.constraint(equalTo: window.centerYAnchor, constant: -40),
        ])

        // маленькие сердечки разлетаются в стороны
        var bits: [UIView] = []
        for i in 0..<8 {
            let b = UIImageView(image: UIImage(systemName: "heart.fill", withConfiguration: UIImage.SymbolConfiguration(pointSize: 18, weight: .bold)))
            b.tintColor = [Theme.uiCherry, UIColor(red: 1, green: 0.776, blue: 0.835, alpha: 1)][i % 2]
            b.isUserInteractionEnabled = false
            b.translatesAutoresizingMaskIntoConstraints = false
            window.insertSubview(b, belowSubview: stack)
            NSLayoutConstraint.activate([b.centerXAnchor.constraint(equalTo: heart.centerXAnchor), b.centerYAnchor.constraint(equalTo: heart.centerYAnchor)])
            b.alpha = 0
            bits.append(b)
        }
        window.layoutIfNeeded()

        stack.alpha = 0
        heart.transform = CGAffineTransform(scaleX: 0.2, y: 0.2)
        label.transform = CGAffineTransform(translationX: 0, y: 10)
        UIView.animate(withDuration: 0.55, delay: 0, usingSpringWithDamping: 0.45, initialSpringVelocity: 0.8) {
            stack.alpha = 1
            heart.transform = .identity
            label.transform = .identity
        }
        for (i, b) in bits.enumerated() {
            let angle = Double(i) / Double(bits.count) * 2 * .pi
            let dist: CGFloat = 90 + CGFloat(i % 3) * 14
            UIView.animate(withDuration: 0.7, delay: 0.08, options: .curveEaseOut, animations: {
                b.alpha = 1
                b.transform = CGAffineTransform(translationX: CGFloat(cos(angle)) * dist, y: CGFloat(sin(angle)) * dist).rotated(by: CGFloat(angle / 3))
            }, completion: { _ in
                UIView.animate(withDuration: 0.3, animations: { b.alpha = 0 }, completion: { _ in b.removeFromSuperview() })
            })
        }
        // пульс и уход
        UIView.animate(withDuration: 0.18, delay: 0.6, options: [.autoreverse, .curveEaseInOut], animations: {
            heart.transform = CGAffineTransform(scaleX: 1.12, y: 1.12)
        }, completion: { _ in heart.transform = .identity })
        UIView.animate(withDuration: 0.35, delay: 1.25, options: .curveEaseIn, animations: {
            stack.alpha = 0
            stack.transform = CGAffineTransform(translationX: 0, y: -40).scaledBy(x: 0.9, y: 0.9)
        }, completion: { _ in stack.removeFromSuperview() })
    }
}

extension UIFont {
    /// Округлый вариант системного шрифта.
    func rounded() -> UIFont {
        guard let d = fontDescriptor.withDesign(.rounded) else { return self }
        return UIFont(descriptor: d, size: pointSize)
    }
}
