import UIKit

@main
final class AppDelegate: UIResponder, UIApplicationDelegate {
    /// Общие зависимости: каталог читается один раз при запуске.
    lazy var env = AppEnvironment()

    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
        NavigationStyle.apply()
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
        window.overrideUserInterfaceStyle = .light
        self.window = window
        let c = AppCoordinator(window: window, env: app.env)
        coordinator = c
        c.start()
    }

    func sceneDidEnterBackground(_ scene: UIScene) {
        (UIApplication.shared.delegate as? AppDelegate)?.env.store.flush()
    }
}
