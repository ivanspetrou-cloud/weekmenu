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
    /// «Совпадение» — маленькая плашка сверху, где свободно: сердце «бьётся», через пару секунд плашка уезжает.
    func showMatch(dish: String) {
        guard let window else { return }
        current?.removeFromSuperview()
        hideWork?.cancel()
        let title = Loc.pick("Совпадение!", "It’s a match!", "Treffer!")
        Haptics.success()
        UIAccessibility.post(notification: .announcement, argument: title + " " + dish)

        let heart = UIImageView(image: UIImage(systemName: "heart.fill", withConfiguration: UIImage.SymbolConfiguration(pointSize: 17, weight: .bold)))
        heart.tintColor = Theme.uiCherry
        heart.setContentHuggingPriority(.required, for: .horizontal)
        let t = UILabel()
        t.text = title
        t.font = UIFont.systemFont(ofSize: 15, weight: .heavy).rounded()
        t.textColor = Theme.uiInk
        t.setContentCompressionResistancePriority(.required, for: .horizontal)
        let d = UILabel()
        d.text = dish
        d.font = UIFont.systemFont(ofSize: 14, weight: .semibold).rounded()
        d.textColor = Theme.uiInk.withAlphaComponent(0.65)
        d.lineBreakMode = .byTruncatingTail
        let row = UIStackView(arrangedSubviews: [heart, t, d])
        row.axis = .horizontal
        row.alignment = .center
        row.spacing = 8
        row.translatesAutoresizingMaskIntoConstraints = false

        let box = UIView()
        box.backgroundColor = Theme.uiPaper
        box.layer.cornerRadius = 20
        box.layer.cornerCurve = .continuous
        box.layer.borderWidth = 2
        box.layer.borderColor = Theme.uiInk.cgColor
        box.layer.shadowColor = Theme.uiInk.cgColor
        box.layer.shadowOpacity = 1
        box.layer.shadowRadius = 0
        box.layer.shadowOffset = CGSize(width: 0, height: 3)
        box.isUserInteractionEnabled = false
        box.translatesAutoresizingMaskIntoConstraints = false
        box.addSubview(row)
        window.addSubview(box)
        NSLayoutConstraint.activate([
            row.leadingAnchor.constraint(equalTo: box.leadingAnchor, constant: 12),
            row.trailingAnchor.constraint(equalTo: box.trailingAnchor, constant: -16),
            row.topAnchor.constraint(equalTo: box.topAnchor, constant: 9),
            row.bottomAnchor.constraint(equalTo: box.bottomAnchor, constant: -9),
            box.centerXAnchor.constraint(equalTo: window.centerXAnchor),
            box.leadingAnchor.constraint(greaterThanOrEqualTo: window.leadingAnchor, constant: 40),
            box.trailingAnchor.constraint(lessThanOrEqualTo: window.trailingAnchor, constant: -40),
            box.topAnchor.constraint(equalTo: window.safeAreaLayoutGuide.topAnchor, constant: 8),
        ])
        current = box

        box.alpha = 0
        box.transform = CGAffineTransform(translationX: 0, y: -40)
        heart.transform = CGAffineTransform(scaleX: 0.5, y: 0.5)
        UIView.animate(withDuration: 0.5, delay: 0, usingSpringWithDamping: 0.7, initialSpringVelocity: 0.6) {
            box.alpha = 1
            box.transform = .identity
        }
        UIView.animate(withDuration: 0.45, delay: 0.1, usingSpringWithDamping: 0.35, initialSpringVelocity: 1) {
            heart.transform = .identity
        }
        UIView.animate(withDuration: 0.14, delay: 0.7, options: [.autoreverse, .curveEaseInOut], animations: {
            heart.transform = CGAffineTransform(scaleX: 1.2, y: 1.2)
        }, completion: { _ in heart.transform = .identity })
        let work = DispatchWorkItem { [weak box] in
            UIView.animate(withDuration: 0.25, animations: {
                box?.alpha = 0
                box?.transform = CGAffineTransform(translationX: 0, y: -30)
            }, completion: { _ in box?.removeFromSuperview() })
        }
        hideWork = work
        DispatchQueue.main.asyncAfter(deadline: .now() + 2.2, execute: work)
    }
}

extension UIFont {
    /// Округлый вариант системного шрифта.
    func rounded() -> UIFont {
        guard let d = fontDescriptor.withDesign(.rounded) else { return self }
        return UIFont(descriptor: d, size: pointSize)
    }
}
