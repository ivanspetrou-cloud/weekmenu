import Foundation
import StoreKit
import UIKit

/// Платная версия. owned — куплено (подписка или навсегда), по данным App Store; запоминается,
/// чтобы без сети Pro не пропадал. debug — переключатель для проверки в отладочной сборке.
/// Все изменения — на главном потоке.
final class Pro: ObservableObject {
    static let shared = Pro()

    /// Сколько людей в бесплатной версии.
    static let freePeople = 2
    static let maxPeople = 6
    /// Варианты меню, которые есть только в Pro.
    static let proVariants: Set<String> = ["protein", "fast"]

    // товары в App Store
    static let monthly = "pro_monthly"
    static let yearly = "pro_yearly"
    static let lifetime = "pro_lifetime"
    static let subs = [monthly, yearly]
    static let all = [monthly, yearly, lifetime]

    /// Отладочная сборка: можно включать и выключать Pro без покупки.
    static var debugBuild: Bool {
        #if DEBUG
        return true
        #else
        return false
        #endif
    }

    private let d = UserDefaults.standard

    @Published private(set) var owned: Bool
    @Published private(set) var debug: Bool?
    /// Цены из App Store в валюте покупателя: товар → «2,99 €». Пусто, пока магазин не ответил.
    @Published private(set) var prices: [String: String] = [:]
    /// Товары с пробным периодом (который положен этому покупателю).
    @Published private(set) var trials: [String: Bool] = [:]

    var active: Bool { debug ?? owned }

    private init() {
        // свойство d ещё нельзя трогать, пока не заданы все поля — читаем напрямую
        let ud = UserDefaults.standard
        owned = ud.bool(forKey: "pro.owned")
        if Pro.debugBuild, ud.object(forKey: "pro.debug") != nil {
            debug = ud.bool(forKey: "pro.debug")
        } else {
            debug = nil
        }
    }

    func markOwned(_ v: Bool) {
        if owned != v { owned = v }
        d.set(v, forKey: "pro.owned")
    }

    /// Только в отладочной сборке; nil — как в магазине.
    func forceDebug(_ v: Bool?) {
        guard Pro.debugBuild else { return }
        debug = v
        if let v { d.set(v, forKey: "pro.debug") } else { d.removeObject(forKey: "pro.debug") }
    }

    func setStore(prices: [String: String], trials: [String: Bool]) {
        self.prices = prices
        self.trials = trials
    }

    /// Цена для показа: из App Store, а пока его нет — запасная в евро.
    func price(_ id: String) -> String {
        if let p = prices[id] { return p }
        switch id {
        case Pro.monthly: return Loc.pick("2,99 €", "€2.99", "2,99 €")
        case Pro.yearly: return Loc.pick("19,99 €", "€19.99", "19,99 €")
        default: return Loc.pick("39,99 €", "€39.99", "39,99 €")
        }
    }

    func hasTrial(_ id: String) -> Bool { trials[id] ?? (id != Pro.lifetime) }

    /// Функция из Pro: если открыт — выполнить, иначе показать экран оплаты.
    static func gate(_ action: () -> Void) {
        if shared.active { action() } else { PaywallPresenter.show() }
    }
}

/// Покупки через App Store (StoreKit 2): подписка на месяц или год (с пробной неделей) и покупка навсегда.
/// Pro открыт, пока у пользователя есть действующая покупка любого из трёх товаров.
final class ProStore {
    static let shared = ProStore()

    /// Показать короткое сообщение (подключается к тостам при запуске).
    var onMessage: ((String) -> Void)?
    /// Товары из App Store; читаются и пишутся на главном потоке.
    private var products: [String: Product] = [:]
    private var listener: Task<Void, Never>?

    private init() {}

    /// Слушать покупки (в том числе сделанные на другом устройстве и продления), загрузить товары и проверить, что куплено.
    func start() {
        guard listener == nil else { return }
        listener = Task.detached {
            for await result in Transaction.updates {
                if case .verified(let tr) = result {
                    await tr.finish()
                }
                _ = await ProStore.shared.refresh()
            }
        }
        Task {
            await self.loadProducts()
            _ = await self.refresh()
        }
    }

    private func loadProducts() async {
        let list: [Product]
        do { list = try await Product.products(for: Pro.all) } catch { return }
        var prices: [String: String] = [:]
        var trials: [String: Bool] = [:]
        var byId: [String: Product] = [:]
        for p in list {
            byId[p.id] = p
            prices[p.id] = p.displayPrice
            if let sub = p.subscription {
                var trial = false
                if let offer = sub.introductoryOffer, offer.paymentMode == .freeTrial {
                    trial = await sub.isEligibleForIntroOffer
                }
                trials[p.id] = trial
            } else {
                trials[p.id] = false
            }
        }
        let pr = prices, tr = trials, found = byId
        await MainActor.run {
            self.products = found
            Pro.shared.setStore(prices: pr, trials: tr)
        }
    }

    /// Спросить у App Store, что куплено (работает и без сети — по сохранённым данным). Возвращает, есть ли Pro.
    @discardableResult
    func refresh() async -> Bool {
        var has = false
        for await result in Transaction.currentEntitlements {
            if case .verified(let tr) = result, Pro.all.contains(tr.productID), tr.revocationDate == nil {
                has = true
            }
        }
        let value = has
        await MainActor.run { Pro.shared.markOwned(value) }
        return value
    }

    /// «Восстановить покупки»: синхронизировать с App Store. nil — магазин недоступен.
    func restore() async -> Bool? {
        do {
            try await AppStore.sync()
        } catch {
            let has = await refresh()
            return has ? true : nil
        }
        return await refresh()
    }

    /// Открыть окно оплаты App Store. false — товара нет (магазин не ответил или товар не заведён).
    /// Вызывать с главного потока.
    func buy(_ id: String) -> Bool {
        guard let product = products[id] else { return false }
        Task { await self.purchase(product) }
        return true
    }

    private func purchase(_ product: Product) async {
        do {
            let result = try await product.purchase()
            switch result {
            case .success(let verification):
                if case .verified(let tr) = verification {
                    await tr.finish()
                    if await refresh() { say(t("Pro открыт. Спасибо!")) }
                } else {
                    say(t("Не получилось оплатить. Попробуй ещё раз."))
                }
            case .pending:
                say(t("Оплата ещё идёт — Pro откроется, как только она пройдёт."))
            case .userCancelled:
                break
            @unknown default:
                break
            }
        } catch {
            say(t("Не получилось оплатить. Попробуй ещё раз."))
        }
    }

    /// Показать сообщение на главном потоке.
    func say(_ text: String) {
        DispatchQueue.main.async { self.onMessage?(text) }
    }

    /// «Управлять подпиской»: системный экран подписок, а если не вышло — страница подписок App Store.
    func manageSubscriptions() {
        Task { @MainActor in
            let active = UIApplication.shared.connectedScenes.first(where: { $0.activationState == .foregroundActive })
            if let scene = active as? UIWindowScene {
                do {
                    try await AppStore.showManageSubscriptions(in: scene)
                    return
                } catch {}
            }
            if let url = URL(string: "https://apps.apple.com/account/subscriptions") {
                _ = await UIApplication.shared.open(url, options: [:])
            }
        }
    }
}
