import SwiftUI

final class SettingsViewModel: StoreViewModel {
    var onEdit: ((Step) -> Void)?
    var onLanguage: (() -> Void)?
    var onCountry: (() -> Void)?
    var onReset: (() -> Void)?
    var onClose: (() -> Void)?
    @Published var resetArmed = false

    var peopleLine: String { state.people.map(\.name).joined(separator: ", ") }
    var goalsLine: String { state.people.map { "\($0.name): \(Txt.kcal(Planner.calc($0)?.kcal ?? 0))" }.joined(separator: " · ") }
    var kitchenLine: String { Device.all.filter { state.has($0.id) }.map(\.title).joined(separator: ", ") }
    var prefsLine: String { CookStyle.of(state.prefs.style).title }
    var matchesLine: String { Txt.matchCount(planner.available(ignoreVotes: true).filter { planner.isMatch($0) }.count) }
    var countryLine: String { "\(planner.countryName), \(planner.currency)" }

    func reset() {
        if !resetArmed { withAnimationSpring { resetArmed = true }; return }
        env.store.reset()
        onReset?()
    }
}

struct SettingsView: View {
    @ObservedObject var vm: SettingsViewModel
    @ObservedObject private var look = Look.shared

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 10) {
                HStack {
                    Text(t("Настройки")).font(Theme.display(24)).foregroundColor(Theme.ink)
                    Spacer()
                    CircleIconButton(systemName: "xmark", label: t("Закрыть")) { vm.onClose?() }
                }
                .padding(.top, 20)
                // Group: больше 10 элементов в одном ViewBuilder до iOS 17 не собирается
                Group {
                    OptionRow(title: "Pro", subtitle: Pro.shared.active ? t("Открыт — спасибо!") : t("Все рецепты, готовка по шагам, вся семья"),
                              selected: Pro.shared.active, action: { PaywallPresenter.show() })
                    SmallText(text: t("После изменений меню соберётся заново.")).padding(.top, 6).padding(.bottom, 6)
                }
                OptionRow(title: t("Люди"), subtitle: vm.peopleLine, action: { vm.onEdit?(.people) })
                OptionRow(title: t("Цели и калораж"), subtitle: vm.goalsLine, action: { vm.onEdit?(.goals) })
                OptionRow(title: t("Кухня"), subtitle: vm.kitchenLine, action: { vm.onEdit?(.kitchen) })
                OptionRow(title: t("Предпочтения"), subtitle: vm.prefsLine, action: { vm.onEdit?(.prefs) })
                OptionRow(title: t("Оценить блюда"), subtitle: vm.matchesLine, action: { vm.onEdit?(.pick) })
                // Group: больше 10 элементов в одном ViewBuilder до iOS 17 не собирается
                Group {
                    OptionRow(title: "Язык · Language · Sprache", subtitle: Loc.lang.title, action: { vm.onLanguage?() })
                    OptionRow(title: t("Страна для цен"), subtitle: vm.countryLine, action: { vm.onCountry?() })
                }
                // оформление — только для этого устройства, меню не пересобирает
                VStack(alignment: .leading, spacing: 8) {
                    SectionLabel(text: t("Оформление"))
                    Text(t("Тема")).font(Theme.body(15, .semibold)).foregroundColor(Theme.ink)
                    Segmented(options: [("system", t("Система")), ("light", t("Светлая")), ("dark", t("Тёмная"))], selection: look.theme) { look.chooseTheme($0) }
                    Text(t("Вибрация")).font(Theme.body(15, .semibold)).foregroundColor(Theme.ink).padding(.top, 6)
                    Segmented(options: [(0, t("Выкл")), (1, t("Слабая")), (2, t("Средняя")), (3, t("Сильная"))], selection: look.haptics, haptic: false) {
                        // показываем выбранную силу тем же откликом, что при лайке
                        look.chooseHaptics($0)
                        Haptics.play(.like)
                    }
                    SmallText(text: t("При выборе телефон коротко вибрирует — так сразу понятна сила."))
                    ToggleRow(title: t("Не гасить экран при готовке"),
                              hint: t("Пока открыт рецепт, экран не выключается — не нужно трогать телефон грязными руками."),
                              isOn: look.keepAwake) { look.chooseKeepAwake($0) }
                }
                .padding(.top, 10)
                HStack {
                    Spacer()
                    LinkButton(title: vm.resetArmed ? t("Точно? Нажми ещё раз — всё сотрётся") : t("Начать всё с нуля")) { vm.reset() }
                    Spacer()
                }
                .padding(.top, 14)
            }
            .padding(.horizontal, Theme.gutter).padding(.bottom, 24)
        }
        .screenBackground()
    }
}

/// Шторка выбора одного варианта (язык, страна).
struct ChoiceListView: View {
    struct Option: Identifiable {
        let id: String
        let title: String
        let subtitle: String?
    }
    let title: String
    let subtitle: String?
    let options: [Option]
    let selected: String
    let onSelect: (String) -> Void
    let onClose: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 10) {
                HStack {
                    Text(title).font(Theme.display(22)).foregroundColor(Theme.ink)
                    Spacer()
                    CircleIconButton(systemName: "xmark", label: t("Закрыть"), action: onClose)
                }
                .padding(.top, 20)
                if let subtitle { SmallText(text: subtitle).padding(.bottom, 6) }
                ForEach(options) { o in
                    OptionRow(title: o.title, subtitle: o.subtitle, selected: o.id == selected, action: { onSelect(o.id) })
                }
            }
            .padding(.horizontal, Theme.gutter).padding(.bottom, 24)
        }
        .screenBackground()
    }
}
