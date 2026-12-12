import UIKit

@main
final class AppDelegate: UIResponder, UIApplicationDelegate {
    /// Общие зависимости: каталог читается один раз при запуске.
    lazy var env = AppEnvironment()

    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
        NavigationStyle.apply()
        // покупки: сообщения — тостами, слушаем App Store с самого запуска
        let toast = env.toast
        ProStore.shared.onMessage = { toast.show($0) }
        ProStore.shared.start()
        return true
    }

    func application(_ application: UIApplication, configurationForConnecting session: UISceneSession, options: UIScene.ConnectionOptions) -> UISceneConfiguration {
        let c = UISceneConfiguration(name: "Default Configuration", sessionRole: session.role)
        c.delegateClass = SceneDelegate.self
        return c
    }
}

final class SceneDelegate: UIResponder, UIWindowSceneDelegate {
    var window: UIWindow?
    private var coordinator: AppCoordinator?

    func scene(_ scene: UIScene, willConnectTo session: UISceneSession, options connectionOptions: UIScene.ConnectionOptions) {
        guard let ws = scene as? UIWindowScene, let app = UIApplication.shared.delegate as? AppDelegate else { return }
        let window = UIWindow(windowScene: ws)
        window.backgroundColor = Theme.uiButter
        window.tintColor = Theme.uiCherry
        window.overrideUserInterfaceStyle = Look.shared.style
        self.window = window
        // тап по любому пустому месту убирает клавиатуру; нажатия на кнопки и поля проходят как обычно
        let tap = UITapGestureRecognizer(target: self, action: #selector(hideKeyboard))
        tap.cancelsTouchesInView = false
        tap.delegate = self
        window.addGestureRecognizer(tap)
        let c = AppCoordinator(window: window, env: app.env)
        coordinator = c
        c.start()
        #if DEBUG
        showPaywallForShots()
        #endif
    }

    #if DEBUG
    /// Для снимков экрана без App Store: запуск с «-paywall ready», «-paywall owned» или «-paywall failed».
    private func showPaywallForShots() {
        guard let mode = UserDefaults.standard.string(forKey: "paywall") else { return }
        DispatchQueue.main.asyncAfter(deadline: .now() + 2.5) {
            if mode != "failed" {
                Pro.shared.setStore(prices: [Pro.monthly: "€2.99", Pro.yearly: "€19.99", Pro.lifetime: "€39.99"],
                                    trials: [Pro.monthly: true, Pro.yearly: true])
            }
            if mode == "owned" { Pro.shared.markOwned(true, forever: false, subRenews: true) }
            PaywallPresenter.show()
        }
    }
    #endif

    @objc private func hideKeyboard() { window?.endEditing(true) }

    // покупка могла пройти или закончиться, пока приложение было в фоне
    func sceneWillEnterForeground(_ scene: UIScene) {
        Task { _ = await ProStore.shared.refresh() }
    }

    func sceneDidEnterBackground(_ scene: UIScene) {
        (UIApplication.shared.delegate as? AppDelegate)?.env.store.flush()
    }
}

extension SceneDelegate: UIGestureRecognizerDelegate {
    /// Тап по самому полю ввода клавиатуру не прячет.
    func gestureRecognizer(_ g: UIGestureRecognizer, shouldReceive touch: UITouch) -> Bool {
        var v = touch.view
        while let cur = v {
            if cur is UITextField || cur is UITextView { return false }
            v = cur.superview
        }
        return true
    }
    func gestureRecognizer(_ g: UIGestureRecognizer, shouldRecognizeSimultaneouslyWith other: UIGestureRecognizer) -> Bool { true }
}
