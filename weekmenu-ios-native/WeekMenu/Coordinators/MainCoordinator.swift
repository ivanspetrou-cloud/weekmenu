import SwiftUI
import UIKit

/// Основное приложение: вкладки «Меню», «Покупки», «Готовка», «Рецепты» и общие шторки.
final class MainCoordinator: Coordinator {
    var children: [Coordinator] = []
    let tabBar = UITabBarController()

    /// Открыть шаг настройки для правки (люди, цели, кухня, предпочтения, оценка блюд).
    var onEdit: ((Step) -> Void)?
    /// Пересобрать меню — к вариантам.
    var onRebuild: (() -> Void)?
    /// Перезапустить интерфейс (смена языка, сброс).
    var onRestart: (() -> Void)?

    private let env: AppEnvironment
    private let tabHaptics = TabHaptics()
    private lazy var router = RecipeRouter(env: env, presenter: tabBar)

    init(env: AppEnvironment) { self.env = env }

    func start() {
        let menuVM = MenuViewModel(env: env)
        menuVM.onOpenRecipe = { [weak self] id, batch in self?.router.showRecipe(id, batch: batch) }
        menuVM.onSwap = { [weak self] batch in self?.router.showSwap(batch: batch) }
        menuVM.onRebuild = { [weak self] in self?.onRebuild?() }

        let shopVM = ShoppingViewModel(env: env)
        shopVM.onOpenHome = { [weak self] in self?.showHome() }

        let cookVM = CookingViewModel(env: env)
        cookVM.onOpenRecipe = { [weak self] id, batch in self?.router.showRecipe(id, batch: batch) }

        let recipesVM = RecipesViewModel(env: env)
        recipesVM.onOpenRecipe = { [weak self] id in self?.router.showRecipe(id) }
        recipesVM.onBrowse = { [weak self] in self?.showBrowse() }

        tabBar.viewControllers = [
            tab(MenuView(vm: menuVM), title: t("Меню на неделю"), tab: t("Меню"), icon: "list.bullet.rectangle"),
            tab(ShoppingView(vm: shopVM), title: t("Список покупок"), tab: t("Покупки"), icon: "basket"),
            tab(CookingView(vm: cookVM), title: t("План готовки"), tab: t("Готовка"), icon: "frying.pan"),
            tab(RecipesView(vm: recipesVM), title: t("Рецепты"), tab: t("Рецепты"), icon: "book.closed"),
        ]
        tabBar.view.backgroundColor = Theme.uiButter
        tabBar.delegate = tabHaptics
    }

    private func tab<V: View>(_ view: V, title: String, tab: String, icon: String) -> UINavigationController {
        let vc = HostingController(rootView: view)
        vc.title = title
        vc.navigationItem.largeTitleDisplayMode = .never
        let settings = UIBarButtonItem(image: UIImage(systemName: "slider.horizontal.3"), style: .plain, target: nil, action: nil)
        settings.accessibilityLabel = t("Настройки")
        settings.primaryAction = UIAction(image: UIImage(systemName: "slider.horizontal.3")) { [weak self] _ in self?.showSettings() }
        vc.navigationItem.rightBarButtonItem = settings
        let nav = UINavigationController(rootViewController: vc)
        nav.tabBarItem = UITabBarItem(title: tab, image: UIImage(systemName: icon), selectedImage: UIImage(systemName: icon + ".fill") ?? UIImage(systemName: icon))
        return nav
    }

    // MARK: свайпы из «Рецептов»

    /// Колода карточек поверх приложения; «Готово» и «Назад» просто закрывают её.
    private func showBrowse() {
        let vm = PickViewModel(env: env)
        vm.browsing = true
        let nav = UINavigationController()
        let pickRouter = RecipeRouter(env: env, presenter: nav)
        let close: () -> Void = { [weak nav] in nav?.dismiss(animated: true) }
        vm.onNext = close
        vm.onOpenRecipe = { id in pickRouter.showRecipe(id) }
        vm.onOpenFilters = { [weak nav, weak vm] in
            guard let nav, let vm else { return }
            var closeSheet: (() -> Void)?
            let sheet = HostingController(rootView: PickFiltersView(vm: vm, onDone: { closeSheet?() }))
            closeSheet = { [weak sheet] in sheet?.dismiss(animated: true) }
            nav.presentSheet(sheet, detents: [.medium(), .large()])
        }
        let vc = HostingController(rootView: PickView(vm: vm, header: WizardHeader(index: 0, total: 0, onBack: close)))
        vc.hidesNavigationBar = true
        nav.viewControllers = [vc]
        nav.modalPresentationStyle = .fullScreen
        tabBar.present(nav, animated: true)
    }

    // MARK: что есть дома

    private func showHome() {
        var dismiss: (() -> Void)?
        let vc = HostingController(rootView: HomeSheet(env: env, onClose: { dismiss?() }))
        dismiss = { [weak vc] in vc?.dismiss(animated: true) }
        tabBar.presentSheet(vc, detents: [.medium(), .large()])
    }

    // MARK: настройки

    private func showSettings() {
        let vm = SettingsViewModel(env: env)
        let vc = HostingController(rootView: SettingsView(vm: vm))
        vm.onEdit = { [weak self, weak vc] step in
            vc?.dismiss(animated: true) { self?.onEdit?(step) }
        }
        vm.onLanguage = { [weak self, weak vc] in
            vc?.dismiss(animated: true) { self?.showLanguage() }
        }
        vm.onCountry = { [weak self, weak vc] in
            vc?.dismiss(animated: true) { self?.showCountry() }
        }
        vm.onReset = { [weak self, weak vc] in
            vc?.dismiss(animated: true) { self?.onRestart?() }
        }
        vm.onClose = { [weak vc] in vc?.dismiss(animated: true) }
        tabBar.presentSheet(vc, detents: [.medium(), .large()])
    }

    private func showLanguage() {
        let current = Loc.lang
        var dismiss: (() -> Void)?
        let view = ChoiceListView(title: "Язык · Language · Sprache", subtitle: nil,
                                  options: Lang.allCases.map { ChoiceListView.Option(id: $0.rawValue, title: $0.title, subtitle: nil) },
                                  selected: current.rawValue,
                                  onSelect: { [weak self] id in
                                      guard let l = Lang(rawValue: id) else { return }
                                      dismiss?()
                                      if l != current {
                                          Loc.set(l)
                                          DispatchQueue.main.asyncAfter(deadline: .now() + 0.35) { self?.onRestart?() }
                                      }
                                  },
                                  onClose: { dismiss?() })
        let vc = HostingController(rootView: view)
        dismiss = { [weak vc] in vc?.dismiss(animated: true) }
        tabBar.presentSheet(vc, detents: [.medium()])
    }

    private func showCountry() {
        let pl = env.planner
        var dismiss: (() -> Void)?
        let options = ["de", "ru", "it"].compactMap { k -> ChoiceListView.Option? in
            guard let c = env.catalog.countries[k] else { return nil }
            return ChoiceListView.Option(id: k, title: c.name.current, subtitle: c.cur)
        }
        let view = ChoiceListView(title: t("Страна для цен"),
                                  subtitle: t("Цены продуктов примерные — чтобы сравнивать блюда и прикидывать бюджет недели."),
                                  options: options, selected: pl.country,
                                  onSelect: { [weak self] id in
                                      self?.env.store.update { $0.prefs.country = id }
                                      dismiss?()
                                  },
                                  onClose: { dismiss?() })
        let vc = HostingController(rootView: view)
        dismiss = { [weak vc] in vc?.dismiss(animated: true) }
        tabBar.presentSheet(vc, detents: [.medium()])
    }
}

/// Отклик при переключении вкладок — как на Андроиде.
private final class TabHaptics: NSObject, UITabBarControllerDelegate {
    func tabBarController(_ c: UITabBarController, shouldSelect vc: UIViewController) -> Bool {
        if vc !== c.selectedViewController { Haptics.play(.tick) }
        return true
    }
}
