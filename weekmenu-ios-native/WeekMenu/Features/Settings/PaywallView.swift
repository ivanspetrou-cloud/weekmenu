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
    @State private var plan = Pro.yearly
    /// Открыт ли Pro был при показе: если откроется сейчас (купили) — закрываемся сами.
    @State private var wasActive = Pro.shared.active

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
                    HStack {
                        Spacer()
                        LinkButton(title: t("Управлять подпиской в App Store")) { ProStore.shared.manageSubscriptions() }
                        Spacer()
                    }
                    .padding(.top, 6)
                }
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
        return pro.hasTrial(plan) ? t("Первые 7 дней бесплатно, потом — выбранный тариф.") : t("Один платёж — и всё открыто навсегда.")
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

    private var plans: some View {
        VStack(alignment: .leading, spacing: 10) {
            planRow(Pro.monthly, title: t("На месяц"), per: t("в месяц"), badge: nil)
            planRow(Pro.yearly, title: t("На год"), per: t("в год"), badge: t("Выгоднее всего"))
            planRow(Pro.lifetime, title: t("Навсегда"), per: t("один платёж"), badge: nil)
            Button(pro.hasTrial(plan) ? t("Попробовать 7 дней бесплатно") : t("Купить навсегда")) { buy() }
                .buttonStyle(PrimaryButtonStyle())
                .padding(.top, 6)
            SmallText(text: finePrint)
        }
    }

    private var finePrint: String {
        let price = pro.price(plan)
        switch plan {
        case Pro.monthly:
            return Loc.pick("Потом \(price) в месяц. Отменить можно когда угодно в App Store — до конца пробной недели ничего не спишется.",
                            "Then \(price) a month. Cancel anytime in the App Store — you won’t be charged during the free week.",
                            "Danach \(price) im Monat. Jederzeit im App Store kündbar — in der Probewoche wird nichts abgebucht.")
        case Pro.yearly:
            return Loc.pick("Потом \(price) в год. Отменить можно когда угодно в App Store — до конца пробной недели ничего не спишется.",
                            "Then \(price) a year. Cancel anytime in the App Store — you won’t be charged during the free week.",
                            "Danach \(price) im Jahr. Jederzeit im App Store kündbar — in der Probewoche wird nichts abgebucht.")
        default:
            return t("Без подписки: платишь один раз, Pro остаётся с тобой и на новом телефоне с тем же Apple ID.")
        }
    }

    private func planRow(_ id: String, title: String, per: String, badge: String?) -> some View {
        let selected = plan == id
        return Button {
            if !selected { Haptics.play(.tick) }
            withAnimation(.easeOut(duration: 0.18)) { plan = id }
        } label: {
            HStack(spacing: 12) {
                Text(title).font(Theme.body(16, .bold)).foregroundColor(Theme.fg(selected))
                Spacer(minLength: 8)
                VStack(alignment: .trailing, spacing: 1) {
                    Text(pro.price(id)).font(Theme.body(17, .heavy)).foregroundColor(Theme.fg(selected))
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

    private func buy() {
        if ProStore.shared.buy(plan) { return }
        if Pro.debugBuild {
            pro.forceDebug(true)
            ProStore.shared.say(t("Отладка: магазина нет, Pro включён"))
        } else {
            ProStore.shared.say(t("Покупки пока недоступны. Проверь, что вошёл в App Store, и попробуй позже."))
        }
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
