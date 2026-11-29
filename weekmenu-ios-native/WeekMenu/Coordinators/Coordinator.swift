import SwiftUI
import UIKit

/// Координатор отвечает за навигацию: какие экраны показать, в каком порядке и как их собрать.
/// Экраны (SwiftUI) и вью-модели о навигации не знают — только вызывают колбэки.
protocol Coordinator: AnyObject {
    var children: [Coordinator] { get set }
    func start()
}

extension Coordinator {
    func addChild(_ c: Coordinator) { children.append(c) }
    func removeChild(_ c: Coordinator) { children.removeAll { $0 === c } }
}

/// UIHostingController с фоном приложения и без системной навигационной панели (если нужно).
final class HostingController<Content: View>: UIHostingController<Content> {
    var hidesNavigationBar = false

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = Theme.uiButter
    }

    override func viewWillAppear(_ animated: Bool) {
        super.viewWillAppear(animated)
        navigationController?.setNavigationBarHidden(hidesNavigationBar, animated: animated)
    }
}

extension UIViewController {
    /// Показать как шторку снизу.
    func presentSheet(_ vc: UIViewController, detents: [UISheetPresentationController.Detent] = [.large()], grabber: Bool = true) {
        vc.modalPresentationStyle = .pageSheet
        if let sheet = vc.sheetPresentationController {
            sheet.detents = detents
            sheet.prefersGrabberVisible = grabber
            sheet.preferredCornerRadius = 28
            sheet.prefersScrollingExpandsWhenScrolledToEdge = true
        }
        topPresented.present(vc, animated: true)
    }

    /// Самый верхний показанный контроллер — чтобы шторка открывалась поверх другой шторки.
    var topPresented: UIViewController {
        var c: UIViewController = self
        while let p = c.presentedViewController, !p.isBeingDismissed { c = p }
        return c
    }
}

enum NavigationStyle {
    /// Внешний вид навигационных панелей и таб-бара в цветах приложения.
    static func apply() {
        let nav = UINavigationBarAppearance()
        nav.configureWithOpaqueBackground()
        nav.backgroundColor = Theme.uiButter
        nav.shadowColor = .clear
        nav.titleTextAttributes = [.foregroundColor: Theme.uiInk, .font: UIFont.systemFont(ofSize: 18, weight: .heavy).rounded()]
        nav.largeTitleTextAttributes = [.foregroundColor: Theme.uiInk, .font: UIFont.systemFont(ofSize: 32, weight: .black).rounded()]
        UINavigationBar.appearance().standardAppearance = nav
        UINavigationBar.appearance().scrollEdgeAppearance = nav
        UINavigationBar.appearance().compactAppearance = nav
        UINavigationBar.appearance().tintColor = Theme.uiInk

        let tab = UITabBarAppearance()
        tab.configureWithOpaqueBackground()
        tab.backgroundColor = Theme.uiPaper
        tab.shadowColor = Theme.uiInk.withAlphaComponent(0.25)
        let item = UITabBarItemAppearance()
        item.normal.iconColor = Theme.uiInk.withAlphaComponent(0.55)
        item.normal.titleTextAttributes = [.foregroundColor: Theme.uiInk.withAlphaComponent(0.55), .font: UIFont.systemFont(ofSize: 11, weight: .semibold).rounded()]
        item.selected.iconColor = Theme.uiCherry
        item.selected.titleTextAttributes = [.foregroundColor: Theme.uiCherry, .font: UIFont.systemFont(ofSize: 11, weight: .bold).rounded()]
        tab.stackedLayoutAppearance = item
        tab.inlineLayoutAppearance = item
        tab.compactInlineLayoutAppearance = item
        UITabBar.appearance().standardAppearance = tab
        UITabBar.appearance().scrollEdgeAppearance = tab
    }
}
