import SwiftUI
import UIKit

/// Показ экрана Pro поверх всего, что сейчас открыто (в том числе поверх шторок).
enum PaywallPresenter {
    static func show() {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        let windows = scenes.flatMap { $0.windows }
        guard let root = (windows.first(where: { $0.isKeyWindow }) ?? windows.first)?.rootViewController else { return }
        // уже открыт — второй раз не показываем
        if root.topPresented is HostingController<PaywallView> { return }
        var dismiss: (() -> Void)?
        let vc = HostingController(rootView: PaywallView(onClose: { dismiss?() }))
        dismiss = { [weak vc] in vc?.dismiss(animated: true) }
        root.presentSheet(vc)
    }
}

/// Экран Pro: что даёт, три тарифа (месяц, год, навсегда), пробная неделя, восстановление покупок.
struct PaywallView: View {
    let onClose: () -> Void
    @ObservedObject private var pro = Pro.shared
    @State private var picked = Pro.yearly
    /// Открыт ли Pro был при показе: если откроется сейчас (купили) — закрываемся сами.
    @State private var wasActive = Pro.shared.active

    /// Показываем только тарифы, у которых есть настоящая цена.
    private var offered: [String] { Pro.all.filter { pro.price($0) != nil } }
    private var plan: String { offered.contains(picked) ? picked : (offered.first ?? picked) }

    /// Условия — стандартное соглашение Apple, политика — наша страница (папка docs, GitHub Pages).
    private static let termsUrl = "https://www.apple.com/legal/internet-services/itunes/dev/stdeula/"
    private static var privacyUrl: String { "https://ivanspetrou-cloud.github.io/weekmenu/privacy-" + Loc.pick("ru", "en", "de") + ".html" }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                HStack {
                    CircleIconButton(systemName: "xmark", label: t("Закрыть"), action: onClose)
                    Spacer()
                    LinkButton(title: t("Восстановить покупки"), color: Theme.inkSoft) { restore() }
                }
                .padding(.top, 20)
                Text(t("Готовь больше,\nдумай меньше")).font(Theme.display(30)).foregroundColor(Theme.ink)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.top, 6)
                SmallText(text: subtitle)
                features
                if !pro.active {
                    plans
                } else if pro.owned {
                    ownedBlock
                }
                VStack(spacing: 6) {
                    LinkButton(title: t("Условия использования"), color: Theme.inkSoft) { open(Self.termsUrl) }
                    LinkButton(title: t("Политика конфиденциальности"), color: Theme.inkSoft) { open(Self.privacyUrl) }
                }
                .frame(maxWidth: .infinity)
                .padding(.top, 4)
                if Pro.debugBuild {
                    HStack {
                        Spacer()
                        LinkButton(title: pro.active ? t("Отладка: выключить Pro") : t("Отладка: включить Pro"), color: Theme.inkSoft) {
                            pro.forceDebug(!pro.active)
                        }
                        Spacer()
                    }
                    .padding(.top, 8)
                }
            }
            .padding(.horizontal, Theme.gutter).padding(.bottom, 24)
        }
        .screenBackground()
        .onAppear { if pro.store == .failed { reload() } }
        .onChange(of: pro.active) { now in
            // купили — закрываем сами: открытая функция уже доступна
            if now && !wasActive {
                Haptics.play(.match)
                onClose()
            }
        }
    }

    private var subtitle: String {
        if pro.active { return t("Pro уже открыт на этом iPhone. Спасибо, что поддерживаешь приложение!") }
        if !offered.contains(plan) { return t("Подписка на месяц или год либо один платёж навсегда.") }
        if pro.hasTrial(plan) { return t("Первые 7 дней бесплатно, потом — выбранный тариф.") }
        if Pro.subs.contains(plan) { return t("Подписка продлевается сама, отменить можно в любой момент.") }
        return t("Один платёж — и всё открыто навсегда.")
    }

    private var features: some View {
        VStack(alignment: .leading, spacing: 11) {
            feature("fork.knife", t("Все 500+ рецептов"), t("В бесплатной версии — 190"))
            feature("photo.on.rectangle", t("Готовка по шагам с картинками"), t("Каждый шаг крупно, с рисунком — не собьёшься"))
            feature("person.3", t("Вся семья — до 6 человек"), t("В бесплатной версии — двое"))
            feature("chart.bar", t("Меню «Больше белка» и «Быстро и просто»"), t("И белки, жиры, углеводы за каждый день"))
            feature("refrigerator", t("Что есть дома и подборки"), t("Меню из запасов и свои списки рецептов"))
        }
        .padding(.vertical, 6)
    }

    private func feature(_ icon: String, _ title: String, _ hint: String) -> some View {
        HStack(spacing: 12) {
            Image(systemName: icon).font(.system(size: 17, weight: .bold)).foregroundColor(Theme.ink)
                .frame(width: 40, height: 40)
                .background(RoundedRectangle(cornerRadius: 12, style: .continuous).fill(Theme.lemon)
                    .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).strokeBorder(Theme.edge, lineWidth: 2)))
            VStack(alignment: .leading, spacing: 1) {
                Text(title).font(Theme.body(15.5, .bold)).foregroundColor(Theme.ink).fixedSize(horizontal: false, vertical: true)
                Text(hint).font(Theme.small).foregroundColor(Theme.inkSoft).fixedSize(horizontal: false, vertical: true)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .accessibilityElement(children: .combine)
    }

    @ViewBuilder private var plans: some View {
        if !offered.isEmpty {
            VStack(alignment: .leading, spacing: 10) {
                ForEach(offered, id: \.self) { row($0) }
                Button(buyTitle) { buy(plan) }
                    .buttonStyle(PrimaryButtonStyle())
                    .padding(.top, 6)
                SmallText(text: finePrint)
            }
        } else if pro.store == .loading {
            SmallText(text: t("Загружаем цены из App Store…"))
        } else {
            VStack(alignment: .leading, spacing: 10) {
                SmallText(text: t("Не получилось загрузить цены из App Store. Проверь интернет и попробуй ещё раз."))
                Button(t("Попробовать ещё раз")) { reload() }
                    .buttonStyle(PrimaryButtonStyle())
                    .padding(.top, 6)
            }
        }
    }

    /// Уже куплено: предложение «навсегда» подписчику и предупреждение о двойной оплате.
    private var ownedBlock: some View {
        VStack(alignment: .leading, spacing: 10) {
            if pro.forever {
                if pro.subRenews {
                    notice(t("У тебя уже есть Pro навсегда, а подписка всё ещё продлевается. Отмени её, чтобы не платить дважды."))
                }
            } else if pro.price(Pro.lifetime) != nil {
                row(Pro.lifetime, selected: true)
                if pro.subRenews {
                    notice(t("Подписка сама не отменится. После покупки отмени её в App Store, иначе будешь платить дважды."))
                }
                Button(t("Купить навсегда")) { buy(Pro.lifetime) }
                    .buttonStyle(PrimaryButtonStyle())
                    .padding(.top, 6)
            }
            // у купивших навсегда без подписки управлять нечем
            if !pro.forever || pro.subRenews {
                LinkButton(title: t("Управлять подпиской в App Store")) { ProStore.shared.manageSubscriptions() }
                    .frame(maxWidth: .infinity)
            }
        }
        .padding(.top, 6)
    }

    private func notice(_ text: String) -> some View {
        Text(text).font(Theme.body(14.5, .semibold)).foregroundColor(Theme.ink)
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
            .inkCard(fill: Theme.paper, radius: 18, padding: 14, shadow: 3)
    }

    private func row(_ id: String, selected: Bool? = nil) -> some View {
        let on = selected ?? (plan == id)
        switch id {
        case Pro.monthly: return planRow(id, title: t("На месяц"), per: t("в месяц"), badge: nil, selected: on)
        case Pro.yearly: return planRow(id, title: t("На год"), per: t("в год"), badge: t("Выгоднее всего"), selected: on)
        default: return planRow(id, title: t("Навсегда"), per: t("один платёж"), badge: nil, selected: on)
        }
    }

    private var buyTitle: String {
        if pro.hasTrial(plan) { return t("Попробовать 7 дней бесплатно") }
        return Pro.subs.contains(plan) ? t("Оформить подписку") : t("Купить навсегда")
    }

    /// Условия под кнопкой: цена, автопродление, отмена.
    private var finePrint: String {
        guard Pro.subs.contains(plan) else {
            return t("Без подписки: платишь один раз, Pro остаётся с тобой и на новом телефоне с тем же Apple ID.")
        }
        let price = pro.price(plan) ?? ""
        let year = plan == Pro.yearly
        let ru = year ? "в год" : "в месяц", en = year ? "year" : "month", de = year ? "Jahr" : "Monat"
        if pro.hasTrial(plan) {
            return Loc.pick("Потом \(price) \(ru), подписка продлевается сама. Отменить можно когда угодно в App Store — если успеть хотя бы за сутки до конца пробной недели, ничего не спишется.",
                            "Then \(price) a \(en), renewing automatically. Cancel anytime in the App Store — you won’t be charged if you cancel at least a day before the free week ends.",
                            "Danach \(price) im \(de), verlängert sich automatisch. Jederzeit im App Store kündbar — wenn du spätestens einen Tag vor Ende der Probewoche kündigst, wird nichts abgebucht.")
        }
        return Loc.pick("\(price) \(ru), подписка продлевается сама. Отменить можно когда угодно в App Store.",
                        "\(price) a \(en), renewing automatically. Cancel anytime in the App Store.",
                        "\(price) im \(de), verlängert sich automatisch. Jederzeit im App Store kündbar.")
    }

    private func planRow(_ id: String, title: String, per: String, badge: String?, selected: Bool) -> some View {
        Button {
            if !selected { Haptics.play(.tick) }
            withAnimation(.easeOut(duration: 0.18)) { picked = id }
        } label: {
            HStack(spacing: 12) {
                Text(title).font(Theme.body(16, .bold)).foregroundColor(Theme.fg(selected))
                Spacer(minLength: 8)
                VStack(alignment: .trailing, spacing: 1) {
                    Text(pro.price(id) ?? "").font(Theme.body(17, .heavy)).foregroundColor(Theme.fg(selected))
                    Text(per).font(Theme.body(12.5)).foregroundColor(Theme.fgSoft(selected))
                }
            }
            .inkCard(fill: selected ? Theme.selected : Theme.paper, radius: 18, padding: 14, shadow: selected ? 4 : 3)
            .overlay(alignment: .topLeading) {
                if let badge {
                    Text(badge).font(Theme.body(11.5, .bold)).foregroundColor(.white)
                        .padding(.horizontal, 9).padding(.vertical, 2)
                        .background(RoundedRectangle(cornerRadius: 10, style: .continuous).fill(Theme.cherry)
                            .overlay(RoundedRectangle(cornerRadius: 10, style: .continuous).strokeBorder(Theme.edge, lineWidth: 1.5)))
                        .offset(x: 14, y: -10)
                }
            }
            .padding(.top, badge != nil ? 8 : 0)
        }
        .buttonStyle(PressableStyle(haptic: false))
        .accessibilityAddTraits(selected ? .isSelected : [])
    }

    private func buy(_ id: String) {
        if ProStore.shared.buy(id) { return }
        ProStore.shared.say(t("Покупки пока недоступны. Проверь, что вошёл в App Store, и попробуй позже."))
    }

    private func reload() { Task { await ProStore.shared.loadProducts() } }

    private func open(_ link: String) {
        if let url = URL(string: link) { UIApplication.shared.open(url) }
    }

    private func restore() {
        Task {
            let result = await ProStore.shared.restore()
            if let found = result {
                ProStore.shared.say(found ? t("Pro восстановлен") : t("Покупок на этом аккаунте App Store не найдено"))
            } else {
                ProStore.shared.say(t("App Store сейчас недоступен. Попробуй позже."))
            }
        }
    }
}
