import Foundation

/// Зависимости приложения: каталог, хранилище и показ уведомлений. Передаётся координаторам и вью-моделям.
final class AppEnvironment {
    let catalog: Catalog
    let store: StateStore
    let toast: ToastPresenter

    init(catalog: Catalog = Catalog(), store: StateStore = StateStore(), toast: ToastPresenter = ToastPresenter()) {
        self.catalog = catalog
        self.store = store
        self.toast = toast
    }

    /// Снимок предметной логики на текущее состояние.
    var planner: Planner { Planner(catalog: catalog, state: store.state) }
}
