import SwiftUI

final class VariantsViewModel: StoreViewModel {
    struct Item: Identifiable {
        let id: String
        let variant: MenuVariant
        let plan: Plan
        let stats: PlanStats
        let images: [String]
        let cost: String
    }

    @Published private(set) var items: [Item] = []
    @Published private(set) var loading = true
    var onChosen: (() -> Void)?
    private var seed = 1

    override init(env: AppEnvironment) {
        super.init(env: env)
        seed = (env.store.state.plan?.seed ?? 0) + 1
        build()
    }

    /// Генерация четырёх вариантов в фоне — на слабых телефонах она заметна.
    func build() {
        loading = true
        let pl = planner, seed = self.seed
        DispatchQueue.global(qos: .userInitiated).async {
            let result: [Item] = MenuVariant.all.map { v in
                let plan = MenuGenerator.generate(planner: pl, key: v.id, seed: seed)
                var ids: [String] = []
                for b in plan.batches where b.slot != .s && !ids.contains(b.rid) { ids.append(b.rid) }
                return Item(id: v.id, variant: v, plan: plan, stats: pl.stats(plan), images: Array(ids.prefix(8)),
                            cost: Txt.perWeek(pl.money(pl.planCost(plan), approx: true)))
            }
            DispatchQueue.main.async {
                withAnimationSpring { self.items = result; self.loading = false }
            }
        }
    }

    func reroll() {
        seed += 1
        build()
    }

    func choose(_ item: Item) {
        update { s in
            s.setPlan(item.plan)
            s.checked = s.checked.filter { $0.key.hasPrefix("x:") }
        }
        onChosen?()
    }

    /// Вариант меню только для Pro, а Pro не открыт.
    func locked(_ item: Item) -> Bool { !Pro.shared.active && Pro.proVariants.contains(item.variant.id) }

    func proteinLine(_ st: PlanStats) -> String {
        Txt.proteinPerDay(state.people.enumerated().map { i, p in "\(p.name) \(i < st.proteinPerPerson.count ? st.proteinPerPerson[i] : 0) " + Loc.unit("г") }.joined(separator: ", "))
    }
}

struct VariantsView: View {
    @ObservedObject var vm: VariantsViewModel
    let header: WizardHeader

    var body: some View {
        VStack(spacing: 0) {
            header
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    ScreenTitle(title: Loc.pick("Четыре варианта меню", "Four menu options", "Vier Menüvarianten"),
                                subtitle: Loc.pick("Все попадают в калораж каждого — отличаются акцентом. Выбери, какой ближе.",
                                                   "All of them fit everyone’s calories — they differ in focus. Pick the one you like.",
                                                   "Alle passen zu den Kalorien jedes Einzelnen — sie setzen nur andere Schwerpunkte. Wählt eure Variante."))
                    if vm.loading && vm.items.isEmpty {
                        ForEach(0..<4, id: \.self) { _ in
                            RoundedRectangle(cornerRadius: Theme.cardRadius).fill(Theme.paper.opacity(0.6)).frame(height: 190)
                                .overlay(ProgressView().tint(Theme.ink))
                        }
                    }
                    ForEach(Array(vm.items.enumerated()), id: \.element.id) { i, item in
                        Button {
                            if vm.locked(item) { PaywallPresenter.show() } else { vm.choose(item) }
                        } label: { card(item) }
                            .buttonStyle(PressableStyle())
                            .transition(.move(edge: .bottom).combined(with: .opacity))
                            .animation(.spring(response: 0.5, dampingFraction: 0.8).delay(Double(i) * 0.06), value: vm.items.count)
                    }
                    HStack {
                        Spacer()
                        LinkButton(title: t("Показать другие варианты")) { vm.reroll() }
                        Spacer()
                    }
                    .padding(.top, 4)
                }
                .padding(.horizontal, Theme.gutter).padding(.vertical, 12)
            }
        }
        .screenBackground()
        .opacity(vm.loading && !vm.items.isEmpty ? 0.6 : 1)
    }

    private func card(_ item: VariantsViewModel.Item) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .firstTextBaseline) {
                VStack(alignment: .leading, spacing: 3) {
                    HStack(spacing: 8) {
                        Text(item.variant.title).font(Theme.title(21)).foregroundColor(Theme.ink)
                        if vm.locked(item) { Pill(text: "Pro", fill: Theme.lilac, icon: "lock.fill") }
                    }
                    Text(item.variant.hint).font(Theme.body(13.5)).foregroundColor(Theme.inkSoft).multilineTextAlignment(.leading)
                }
                Spacer()
                Image(systemName: "chevron.right").font(.system(size: 15, weight: .heavy)).foregroundColor(Theme.ink)
            }
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: -10) {
                    ForEach(item.images, id: \.self) { id in
                        DishImage(id: id, corner: 14).frame(width: 64, height: 64)
                            .overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(Theme.edge, lineWidth: 2))
                    }
                }
                .padding(.leading, 2)
            }
            .allowsHitTesting(false)
            VStack(alignment: .leading, spacing: 4) {
                Text("\(Txt.dishes(item.stats.uniqueDishes)) · \(Txt.hoursAtStove(item.stats.hours))")
                Text(vm.proteinLine(item.stats))
                Text(item.cost).fontWeight(.bold)
            }
            .font(Theme.body(13.5)).foregroundColor(Theme.ink)
        }
        .inkCard()
    }
}

/// Анимация пружиной для изменений из вью-моделей.
func withAnimationSpring(_ body: () -> Void) {
    withAnimation(.spring(response: 0.5, dampingFraction: 0.82), body)
}
