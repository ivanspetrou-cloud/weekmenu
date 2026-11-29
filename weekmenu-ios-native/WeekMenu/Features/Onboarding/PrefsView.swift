import SwiftUI

final class PrefsViewModel: StoreViewModel {
    let onNext: () -> Void
    init(env: AppEnvironment, onNext: @escaping () -> Void) {
        self.onNext = onNext
        super.init(env: env)
    }

    var prefs: Prefs { state.prefs }
    var people: [Person] { state.people }
    var availableCount: Int { planner.available().count }

    func toggleMeal(_ s: Slot) {
        update { st in
            st.prefs.meals[s.rawValue] = !st.prefs.has(s)
            if !Slot.allCases.contains(where: { st.prefs.has($0) }) { st.prefs.meals[s.rawValue] = true }
        }
    }
    func setStyle(_ id: String) { update { $0.prefs.style = id } }
    func toggleExclusion(person i: Int, _ x: String) {
        update { s in
            guard s.people.indices.contains(i) else { return }
            if let k = s.people[i].exclude.firstIndex(of: x) { s.people[i].exclude.remove(at: k) } else { s.people[i].exclude.append(x) }
        }
    }
    func setMaxTime(_ v: Int) { update { $0.prefs.maxTime = v } }
    func setFastFood(_ v: Int) { update { $0.prefs.fastFood = v } }
    func setStart(_ s: String) { update { $0.prefs.start = s } }

    /// С понедельника / с завтра / с сегодня.
    var startOptions: [(String, String)] {
        let now = Date()
        let dates = [DateUtil.nextMonday(), Loc.calendar.date(byAdding: .day, value: 1, to: now) ?? now, now]
        return dates.enumerated().map { (DateUtil.iso($0.element), Txt.startOption($0.offset, $0.element)) }
    }

    func next() {
        if availableCount < 12 { return toast(t("Слишком строгие фильтры: подходит меньше 12 рецептов")) }
        onNext()
    }
}

struct PrefsView: View {
    @ObservedObject var vm: PrefsViewModel
    let header: WizardHeader

    var body: some View {
        VStack(spacing: 0) {
            header
            ScrollView {
                VStack(alignment: .leading, spacing: 22) {
                    ScreenTitle(title: t("Как вы едите?"), subtitle: t("Под это подстроится расписание готовки и порции."))

                    section(t("Приёмы пищи")) {
                        FlowLayout {
                            ForEach(Slot.allCases, id: \.self) { s in
                                Chip(title: s.title, selected: vm.prefs.has(s)) { withAnimation(.spring(response: 0.3)) { vm.toggleMeal(s) } }
                            }
                        }
                    }
                    section(t("Как готовим")) {
                        VStack(spacing: 10) {
                            ForEach(CookStyle.all, id: \.id) { st in
                                OptionRow(title: st.title, subtitle: st.hint, selected: vm.prefs.style == st.id, action: { withAnimation(.spring(response: 0.35)) { vm.setStyle(st.id) } })
                            }
                        }
                    }
                    section(t("Кто что не ест")) {
                        VStack(alignment: .leading, spacing: 12) {
                            SmallText(text: t("Если блюдо не подходит одному, ему подберётся своё, а остальным оставим выбранное."))
                            ForEach(Array(vm.people.enumerated()), id: \.element.id) { i, p in
                                VStack(alignment: .leading, spacing: 10) {
                                    HStack(spacing: 10) {
                                        Avatar(name: p.name, index: i)
                                        Text(Loc.pick("\(p.name) не ест", "\(p.name) doesn’t eat", "\(p.name) isst nicht")).font(Theme.title(17)).foregroundColor(Theme.ink)
                                    }
                                    FlowLayout {
                                        ForEach(Exclusion.all, id: \.id) { x in
                                            Chip(title: x.title, selected: p.exclude.contains(x.id), negative: true) { vm.toggleExclusion(person: i, x.id) }
                                        }
                                    }
                                }
                                .inkCard()
                            }
                        }
                    }
                    section(t("Сколько времени готовить одно блюдо")) {
                        Segmented(options: [(30, t("до 30 мин")), (60, t("до часа")), (999, t("не важно"))], selection: vm.prefs.maxTime, onSelect: vm.setMaxTime)
                    }
                    section(t("Фастфуд в варианте «Экономно»")) {
                        VStack(alignment: .leading, spacing: 8) {
                            Segmented(options: [0, 1, 2, 3].map { ($0, Txt.fastFoodTimes($0)) }, selection: vm.prefs.fastFood, onSelect: vm.setFastFood)
                            SmallText(text: t("В неделю: еда из заведения и домашний фастфуд. Калории остальных блюд подстроятся."))
                        }
                    }
                    section(t("Начало недели")) {
                        FlowLayout {
                            let opts = vm.startOptions
                            ForEach(opts.indices, id: \.self) { k in
                                Chip(title: opts[k].1, selected: vm.prefs.start == opts[k].0) { vm.setStart(opts[k].0) }
                            }
                        }
                    }
                    Text(Txt.recipesFit(vm.availableCount)).font(Theme.body(14, .semibold)).foregroundColor(Theme.inkSoft)
                }
                .padding(.horizontal, Theme.gutter).padding(.vertical, 12)
            }
            BottomBar { Button(t("Дальше: выбрать блюда"), action: vm.next).buttonStyle(PrimaryButtonStyle()) }
        }
        .screenBackground()
    }

    private func section<C: View>(_ title: String, @ViewBuilder _ content: () -> C) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            SectionLabel(text: title)
            content()
        }
    }
}
