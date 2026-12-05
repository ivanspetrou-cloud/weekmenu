import SwiftUI
import UIKit

final class ShoppingViewModel: StoreViewModel {
    @Published var collapsed: Set<String> = []
    @Published var newItem = ""
    /// «Уже есть дома» по умолчанию свёрнуто.
    @Published var homeOpen = false
    /// Отметки, по которым сортируем строки. Обновляются с задержкой: сначала видно, что пункт зачёркнут,
    /// потом он плавно уезжает в конец своей группы.
    @Published private(set) var sortChecked: [String: Bool] = [:]
    private var sortWork: DispatchWorkItem?
    /// Открыть шторку «Что есть дома».
    var onOpenHome: (() -> Void)?

    override init(env: AppEnvironment) {
        super.init(env: env)
        sortChecked = env.store.state.checked
    }

    struct ShopGroup: Identifiable {
        let cat: String
        let title: String
        let icon: String
        let items: [ShopItem]
        var id: String { cat }
    }

    private var shop: [(cat: String, items: [ShopItem])] {
        guard let plan = state.plan else { return [] }
        return planner.shopping(plan)
    }

    /// Группы списка без того, что уже есть дома.
    var groups: [ShopGroup] {
        let home = Set(state.home)
        return shop.compactMap { g in
            let items = g.items.filter { !home.contains($0.key) }
            guard !items.isEmpty else { return nil }
            return ShopGroup(cat: g.cat, title: g.cat == "pantry" ? t("Проверь, есть ли дома") : (catalog.categories[g.cat]?.current ?? g.cat),
                             icon: shopCategoryIcon[g.cat] ?? "", items: items)
        }
    }

    /// Уже есть дома — покупать не нужно; нажатие возвращает продукт в список.
    var atHome: [ShopItem] {
        let home = Set(state.home)
        return shop.flatMap { $0.items }.filter { home.contains($0.key) }
    }

    var homeLine: String {
        let n = state.home.count
        if n == 0 { return t("Отметь продукты из холодильника — их не будет в списке, а меню соберётся с ними") }
        let removed = atHome.count
        return Loc.pick("Отмечено: \(n)", "Marked: \(n)", "Markiert: \(n)")
            + (removed > 0 ? " · " + Loc.pick("из списка убрано: \(removed)", "removed from list: \(removed)", "aus der Liste: \(removed)") : "")
    }

    /// Все пункты, которые можно отметить.
    private var allKeys: [String] {
        groups.flatMap { $0.items.filter { $0.grams > 0 }.map(\.key) } + state.extra.map { "x:" + $0.id }
    }
    var doneCount: Int { allKeys.filter { state.checked[$0] == true }.count }
    var totalCount: Int { allKeys.count }
    var shopCost: String {
        guard let plan = state.plan else { return "" }
        let pl = planner
        return Txt.shopTotal(pl.money(pl.planCost(plan, shopOnly: true)), country: pl.countryName)
    }

    func isChecked(_ k: String) -> Bool { state.checked[k] == true }

    /// Порядок строк группы: сначала не купленное, потом купленное; внутри — как было.
    func sorted(_ items: [ShopItem]) -> [ShopItem] {
        items.filter { sortChecked[$0.key] != true } + items.filter { sortChecked[$0.key] == true }
    }

    func toggle(_ k: String) {
        let on = isChecked(k)
        Haptics.play(on ? .off : .on)
        update { s in if s.checked[k] == true { s.checked[k] = nil } else { s.checked[k] = true } }
        scheduleSort()
    }

    /// Через мгновение после отметки строка переезжает на своё место.
    private func scheduleSort() {
        sortWork?.cancel()
        let w = DispatchWorkItem { [weak self] in
            guard let self else { return }
            withAnimation(.easeInOut(duration: 0.45)) { self.sortChecked = self.state.checked }
        }
        sortWork = w
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.32, execute: w)
    }

    /// Если отметки поменялись где-то ещё (замена блюда, новое меню) — порядок без анимации.
    func syncSort() {
        if sortChecked != state.checked { sortChecked = state.checked }
    }

    func toggleGroup(_ c: String) { if collapsed.contains(c) { collapsed.remove(c) } else { collapsed.insert(c) } }

    func addExtra() {
        let text = newItem.trimmingCharacters(in: .whitespaces)
        guard !text.isEmpty else { return }
        Haptics.play(.on)
        update { $0.extra.append(ExtraItem(id: String(Int(Date().timeIntervalSince1970 * 1000), radix: 36), text: String(text.prefix(60)))) }
        newItem = ""
        collapsed.remove("mine")
    }
    func removeExtra(_ id: String) { update { s in s.extra.removeAll { $0.id == id }; s.checked["x:" + id] = nil } }

    func removeFromHome(_ k: String) { update { s in s.home.removeAll { $0 == k } } }

    func quantity(_ item: ShopItem) -> (String, String?) { planner.quantity(item.key, item.grams) }
    func name(_ k: String) -> String { catalog.ingredientName(k) }

    /// Текст для заметок или мессенджера — только то, что ещё не куплено и чего нет дома.
    var listText: String {
        var parts: [String] = []
        let own = state.extra.filter { !isChecked("x:" + $0.id) }
        if !own.isEmpty { parts.append(t("Своё") + ":\n" + own.map { "— " + $0.text }.joined(separator: "\n")) }
        for g in groups {
            let lines = g.items.filter { !isChecked($0.key) }.map { "— \(name($0.key)): \(planner.quantityText($0.key, $0.grams))" }
            if !lines.isEmpty { parts.append((g.cat == "pantry" ? t("Проверить дома") : g.title) + ":\n" + lines.joined(separator: "\n")) }
        }
        return parts.joined(separator: "\n\n")
    }

    func copyList() {
        UIPasteboard.general.string = listText
        Haptics.play(.success)
        toast(t("Список скопирован — вставь его в заметки или мессенджер"))
    }
}

struct ShoppingView: View {
    @ObservedObject var vm: ShoppingViewModel
    @FocusState private var adding: Bool

    var body: some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 12) {
                head
                OptionRow(title: t("Что есть дома") + (Pro.shared.active ? "" : " · Pro"), subtitle: vm.homeLine,
                          action: { Pro.gate { vm.onOpenHome?() } })
                mine
                ForEach(vm.groups) { g in category(g) }
                if !vm.atHome.isEmpty { homeGroup }
            }
            .padding(.horizontal, Theme.gutter).padding(.vertical, 10)
        }
        .scrollDismissesKeyboard(.interactively)
        .screenBackground()
        .onAppear { vm.syncSort() }
    }

    private var head: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 8) {
                Text(Txt.bought(vm.doneCount, of: vm.totalCount)).font(Theme.body(16, .bold)).foregroundColor(Theme.ink)
                    .contentTransition(.numericText())
                Spacer(minLength: 4)
                CircleIconButton(systemName: "doc.on.doc", label: t("Скопировать"), size: 40, action: vm.copyList)
                ShareLink(item: vm.listText, subject: Text(t("Список покупок"))) {
                    HStack(spacing: 6) {
                        Image(systemName: "square.and.arrow.up").font(.system(size: 14, weight: .bold))
                        Text(t("Поделиться"))
                    }
                }
                .buttonStyle(SecondaryButtonStyle())
                .accessibilityLabel(t("Отправить список покупок"))
            }
            GeometryReader { g in
                ZStack(alignment: .leading) {
                    Capsule().fill(Theme.ink.opacity(0.1))
                    Capsule().fill(Theme.leaf).frame(width: g.size.width * CGFloat(vm.doneCount) / CGFloat(max(1, vm.totalCount)))
                }
            }
            .frame(height: 10)
            .animation(.spring(response: 0.5, dampingFraction: 0.8), value: vm.doneCount)
            SmallText(text: t("На всю неделю, с учётом порций каждого."))
            SmallText(text: vm.shopCost)
        }
        .inkCard()
    }

    /// Заголовок группы: значок, название, счётчик и стрелка; нажатие сворачивает.
    private func header(_ icon: String, _ title: String, count: String, collapsed: Bool, onTap: @escaping () -> Void) -> some View {
        Button {
            Haptics.play(.tick)
            withAnimation(.spring(response: 0.35, dampingFraction: 0.85)) { onTap() }
        } label: {
            HStack(spacing: 10) {
                Text(icon).font(.system(size: 20))
                Text(title).font(Theme.body(16, .bold)).foregroundColor(Theme.ink)
                Spacer()
                Text(count).font(Theme.body(13.5, .semibold)).foregroundColor(Theme.inkSoft)
                Image(systemName: "chevron.down").font(.system(size: 13, weight: .heavy)).foregroundColor(Theme.ink)
                    .rotationEffect(.degrees(collapsed ? -90 : 0))
            }
            .padding(.vertical, 6)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(.isHeader)
    }

    private var mine: some View {
        let done = vm.state.extra.filter { vm.isChecked("x:" + $0.id) }.count
        return VStack(alignment: .leading, spacing: 6) {
            header("📝", t("Своё"), count: "\(done)/\(vm.state.extra.count)", collapsed: vm.collapsed.contains("mine")) { vm.toggleGroup("mine") }
            if !vm.collapsed.contains("mine") {
                VStack(spacing: 0) {
                    ForEach(vm.state.extra) { x in
                        HStack(spacing: 0) {
                            row(key: "x:" + x.id, title: x.text, qty: nil, extra: nil)
                            Button { withAnimation { vm.removeExtra(x.id) } } label: {
                                Image(systemName: "xmark").font(.system(size: 13, weight: .heavy)).foregroundColor(Theme.inkSoft)
                                    .frame(width: 40, height: 40).contentShape(Rectangle())
                            }
                            .buttonStyle(PressableStyle())
                            .accessibilityLabel(t("Удалить"))
                        }
                        Rectangle().fill(Theme.line).frame(height: 1)
                    }
                    HStack(spacing: 8) {
                        TextField(t("Например, кофе"), text: $vm.newItem)
                            .focused($adding)
                            .submitLabel(.done)
                            .onSubmit { withAnimation { vm.addExtra() }; adding = true }
                            .font(Theme.body(15.5)).foregroundColor(Theme.ink)
                            .padding(.horizontal, 12).frame(height: 44)
                            .background(RoundedRectangle(cornerRadius: 12).fill(Theme.butter.opacity(0.6))
                                .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(Theme.edge, lineWidth: 1.5)))
                        Button { withAnimation { vm.addExtra() } } label: {
                            Image(systemName: "plus").font(.system(size: 17, weight: .heavy)).foregroundColor(.white)
                                .frame(width: 44, height: 44)
                                .background(Circle().fill(Theme.cherry).overlay(Circle().strokeBorder(Theme.edge, lineWidth: 2)))
                                .contentShape(Circle())
                        }
                        .buttonStyle(PressableStyle(haptic: false))
                        .accessibilityLabel(t("Добавить"))
                    }
                    .padding(.top, 8)
                }
                .inkCard(radius: 18, padding: 12, shadow: 3)
                .transition(.opacity.combined(with: .move(edge: .top)))
            }
        }
    }

    private func category(_ g: ShoppingViewModel.ShopGroup) -> some View {
        let real = g.items.filter { $0.grams > 0 || g.cat == "pantry" }
        let done = real.filter { vm.isChecked($0.key) }.count
        let sorted: [ShopItem] = vm.sorted(g.items)
        let first = sorted.first?.key
        return VStack(alignment: .leading, spacing: 6) {
            header(g.icon, g.title, count: "\(done)/\(real.count)", collapsed: vm.collapsed.contains(g.cat)) { vm.toggleGroup(g.cat) }
            if !vm.collapsed.contains(g.cat) {
                VStack(spacing: 0) {
                    ForEach(sorted, id: \.key) { item in
                        let q = vm.quantity(item)
                        // разделитель — часть строки (сверху), чтобы ехал вместе с ней;
                        // фон как у карточки: проезжающая строка закрывает те, над которыми едет
                        row(key: item.key, title: vm.name(item.key), qty: q.0, extra: q.1)
                            .background(Theme.paper)
                            .overlay(alignment: .top) {
                                if item.key != first { Rectangle().fill(Theme.line).frame(height: 1) }
                            }
                            .zIndex(vm.isChecked(item.key) ? 1 : 0)
                    }
                }
                .inkCard(radius: 18, padding: 12, shadow: 3)
                .transition(.opacity.combined(with: .move(edge: .top)))
            }
        }
    }

    /// Уже есть дома: чипы, нажатие возвращает продукт в список покупок.
    private var homeGroup: some View {
        let items = vm.atHome
        return VStack(alignment: .leading, spacing: 6) {
            header("🏠", t("Уже есть дома"), count: "\(items.count)", collapsed: !vm.homeOpen) { vm.homeOpen.toggle() }
            if vm.homeOpen {
                VStack(alignment: .leading, spacing: 8) {
                    SmallText(text: t("Нажми, чтобы вернуть продукт в список покупок."))
                    FlowLayout(spacing: 6) {
                        ForEach(items, id: \.key) { item in
                            Chip(title: vm.name(item.key), selected: true) {
                                withAnimation(.spring(response: 0.35, dampingFraction: 0.85)) { vm.removeFromHome(item.key) }
                            }
                        }
                    }
                }
                .inkCard(radius: 18, padding: 12, shadow: 3)
                .transition(.opacity.combined(with: .move(edge: .top)))
            }
        }
    }

    private func row(key: String, title: String, qty: String?, extra: String?) -> some View {
        let on = vm.isChecked(key)
        return Button { withAnimation(.spring(response: 0.3, dampingFraction: 0.75)) { vm.toggle(key) } } label: {
            HStack(spacing: 12) {
                ZStack {
                    RoundedRectangle(cornerRadius: 7).fill(on ? Theme.leaf : Theme.paper)
                        .overlay(RoundedRectangle(cornerRadius: 7).strokeBorder(Theme.edge, lineWidth: 2))
                    if on { Image(systemName: "checkmark").font(.system(size: 12, weight: .black)).foregroundColor(Theme.onLeaf).transition(.scale) }
                }
                .frame(width: 24, height: 24)
                Text(title).font(Theme.body(15.5, .medium)).foregroundColor(Theme.ink)
                    .strikethrough(on, color: Theme.inkSoft).opacity(on ? 0.5 : 1)
                    .multilineTextAlignment(.leading)
                Spacer(minLength: 6)
                if let qty {
                    VStack(alignment: .trailing, spacing: 0) {
                        Text(qty).font(Theme.body(14.5, .bold)).foregroundColor(Theme.ink)
                        if let extra { Text(extra).font(Theme.body(12)).foregroundColor(Theme.inkSoft) }
                    }
                    .opacity(on ? 0.5 : 1)
                }
            }
            .padding(.vertical, 9)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(on ? .isSelected : [])
    }
}
