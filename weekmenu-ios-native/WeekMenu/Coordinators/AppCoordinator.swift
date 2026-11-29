import UIKit

/// Корневой координатор: выбирает между первичной настройкой и основным приложением,
/// перезапускает интерфейс при смене языка и сбросе.
final class AppCoordinator: Coordinator {
    var children: [Coordinator] = []
    private let window: UIWindow
    private let env: AppEnvironment

    init(window: UIWindow, env: AppEnvironment) {
        self.window = window
        self.env = env
        env.toast.window = window
    }

    func start() {
        let s = env.store.state
        if s.step == .app, s.plan != nil {
            showMain(animated: false)
        } else {
            showOnboarding(at: s.step == .app ? .variants : s.step, editing: false, animated: false)
        }
        window.makeKeyAndVisible()
    }

    // MARK: переходы

    private func showOnboarding(at step: Step, editing: Bool, animated: Bool) {
        children.removeAll()
        let c = OnboardingCoordinator(env: env, start: step, editing: editing)
        c.onFinish = { [weak self] in self?.showMain(animated: true) }
        c.onCancelEditing = { [weak self] in
            self?.env.store.update { $0.step = .app }
            self?.showMain(animated: true)
        }
        addChild(c)
        c.start()
        setRoot(c.navigation, animated: animated)
    }

    private func showMain(animated: Bool) {
        children.removeAll()
        let c = MainCoordinator(env: env)
        c.onEdit = { [weak self] step in
            self?.env.store.update { $0.step = step }
            self?.showOnboarding(at: step, editing: true, animated: true)
        }
        c.onRebuild = { [weak self] in
            self?.env.store.update { $0.step = .variants }
            self?.showOnboarding(at: .variants, editing: true, animated: true)
        }
        c.onRestart = { [weak self] in self?.restart() }
        addChild(c)
        c.start()
        setRoot(c.tabBar, animated: animated)
    }

    /// Пересобрать весь интерфейс (новый язык или сброс).
    func restart() {
        start()
    }

    private func setRoot(_ vc: UIViewController, animated: Bool) {
        guard animated, window.rootViewController != nil else {
            window.rootViewController = vc
            return
        }
        UIView.transition(with: window, duration: 0.35, options: .transitionCrossDissolve) {
            let was = UIView.areAnimationsEnabled
            UIView.setAnimationsEnabled(false)
            self.window.rootViewController = vc
            UIView.setAnimationsEnabled(was)
        }
    }
}
