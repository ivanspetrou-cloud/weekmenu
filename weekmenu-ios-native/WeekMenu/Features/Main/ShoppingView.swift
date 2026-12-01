import SwiftUI
import UIKit

final class ShoppingViewModel: StoreViewModel {
    @Published var collapsed: Set<String> = []
    @Published var newItem = ""

    struct ShopGroup: Identifiable {
        let cat: String
        let title: String
        let icon: String
        let items: [ShopItem]
        var id: String { cat }
    }

    var groups: [ShopGroup] {
        guard let plan = state.plan else { return [] }
        return planner.shopping(plan).map { g in
            ShopGroup(cat: g.cat, title: g.cat == "pantry" ? t("Проверь, есть ли дома") : (catalog.categories[g.cat]?.current ?? g.cat),
                  icon: shopCategoryIcon[g.cat] ?? "", items: g.items)
        }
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
    func toggle(_ k: String) {
        Haptics.select()
        update { s in if s.checked[k] == true { s.checked[k] = nil } else { s.checked[k] = true } }
    }
    func toggleGroup(_ c: String) { if collapsed.contains(c) { collapsed.remove(c) } else { collapsed.insert(c) } }

    func addExtra() {
        let text = newItem.trimmingCharacters(in: .whitespaces)
        guard !text.isEmpty else { return }
        update { $0.extra.append(ExtraItem(id: String(Int(Date().timeIntervalSince1970 * 1000), radix: 36), text: String(text.prefix(60)))) }
        newItem = ""
        collapsed.remove("mine")
    }
    func removeExtra(_ id: String) { update { s in s.extra.removeAll { $0.id == id }; s.checked["x:" + id] = nil } }

    func quantity(_ item: ShopItem) -> (String, String?) { planner.quantity(item.key, item.grams) }
    func name(_ k: String) -> String { catalog.ingredientName(k) }

    /// Текст для заметок или мессенджера — только то, что ещё не куплено.
    func copyList() {
        var parts: [String] = []
        let own = state.extra.filter { !isChecked("x:" + $0.id) }
        if !own.isEmpty { parts.append(t("Своё") + ":\n" + own.map { "— " + $0.text }.joined(separator: "\n")) }
        for g in groups {
            let lines = g.items.filter { !isChecked($0.key) }.map { "— \(name($0.key)): \(planner.quantityText($0.key, $0.grams))" }
            if !lines.isEmpty { parts.append((g.cat == "pantry" ? t("Проверить дома") : g.title) + ":\n" + lines.joined(separator: "\n")) }
        }
        UIPasteboard.general.string = parts.joined(separator: "\n\n")
        Haptics.success()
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
                mine
                ForEach(vm.groups) { g in category(g) }
            }
            .padding(.horizontal, Theme.gutter).padding(.vertical, 10)
        }
        .scrollDismissesKeyboard(.interactively)
        .screenBackground()
    }

    private var head: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text(Txt.bought(vm.doneCount, of: vm.totalCount)).font(Theme.body(16, .bold)).foregroundColor(Theme.ink)
                    .contentTransition(.numericText())
                Spacer()
                Button(t("Скопировать"), action: vm.copyList).buttonStyle(SecondaryButtonStyle())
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

    private func header(_ cat: String, _ icon: String, _ title: String, done: Int, total: Int) -> some View {
        Button { withAnimation(.spring(response: 0.35, dampingFraction: 0.85)) { vm.toggleGroup(cat) } } label: {
            HStack(spacing: 10) {
                Text(icon).font(.system(size: 20))
                Text(title).font(Theme.body(16, .bold)).foregroundColor(Theme.ink)
                Spacer()
                Text("\(done)/\(total)").font(Theme.body(13.5, .semibold)).foregroundColor(Theme.inkSoft)
                Image(systemName: "chevron.down").font(.system(size: 13, weight: .heavy)).foregroundColor(Theme.ink)
                    .rotationEffect(.degrees(vm.collapsed.contains(cat) ? -90 : 0))
            }
            .padding(.vertical, 6)
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(.isHeader)
    }

    private var mine: some View {
        VStack(alignment: .leading, spacing: 6) {
            header("mine", "📝", t("Своё"), done: vm.state.extra.filter { vm.isChecked("x:" + $0.id) }.count, total: vm.state.extra.count)
            if !vm.collapsed.contains("mine") {
                VStack(spacing: 0) {
                    ForEach(vm.state.extra) { x in
                        HStack(spacing: 0) {
                            row(key: "x:" + x.id, title: x.text, qty: nil, extra: nil)
                            Button { withAnimation { vm.removeExtra(x.id) } } label: {
                                Image(systemName: "xmark").font(.system(size: 13, weight: .heavy)).foregroundColor(Theme.inkSoft).frame(width: 40, height: 40)
                            }
                            .buttonStyle(.plain)
                            .accessibilityLabel(t("Удалить"))
                        }
                        Divider().overlay(Theme.line)
                    }
                    HStack(spacing: 8) {
                        TextField(t("Добавить своё, например кофе"), text: $vm.newItem)
                            .focused($adding)
                            .submitLabel(.done)
                            .onSubmit { vm.addExtra(); adding = true }
                            .font(Theme.body(15.5)).padding(.horizontal, 12).frame(height: 44)
                            .background(RoundedRectangle(cornerRadius: 12).fill(Theme.butter.opacity(0.6)).overlay(RoundedRectangle(cornerRadius: 12).stroke(Theme.ink, lineWidth: 1.5)))
                        Button { withAnimation { vm.addExtra() } } label: {
                            Image(systemName: "plus").font(.system(size: 17, weight: .heavy)).foregroundColor(.white)
                                .frame(width: 44, height: 44).background(Circle().fill(Theme.cherry).overlay(Circle().stroke(Theme.ink, lineWidth: 2)))
                        }
                        .buttonStyle(PressableStyle())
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
        let open: [ShopItem] = g.items.filter { !vm.isChecked($0.key) }
        let bought: [ShopItem] = g.items.filter { vm.isChecked($0.key) }
        let sorted: [ShopItem] = open + bought
        return VStack(alignment: .leading, spacing: 6) {
            header(g.cat, g.icon, g.title, done: done, total: real.count)
            if !vm.collapsed.contains(g.cat) {
                VStack(spacing: 0) {
                    ForEach(sorted) { item in
                        let q = vm.quantity(item)
                        row(key: item.key, title: vm.name(item.key), qty: q.0, extra: q.1)
                        if item.id != sorted.last?.id { Divider().overlay(Theme.line) }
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
                    RoundedRectangle(cornerRadius: 7).fill(on ? Theme.leaf : Theme.paper).overlay(RoundedRectangle(cornerRadius: 7).stroke(Theme.ink, lineWidth: 2))
                    if on { Image(systemName: "checkmark").font(.system(size: 12, weight: .black)).foregroundColor(.white).transition(.scale) }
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
