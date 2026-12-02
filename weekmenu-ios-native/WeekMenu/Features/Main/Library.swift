import SwiftUI

/// Заголовок шторки: крупное название и круглая кнопка «Закрыть».
fileprivate struct SheetHeader: View {
    let title: String
    let onClose: () -> Void

    var body: some View {
        HStack(alignment: .center) {
            Text(title).font(Theme.display(22)).foregroundColor(Theme.ink)
            Spacer()
            CircleIconButton(systemName: "xmark", label: t("Закрыть"), action: onClose)
        }
        .padding(.top, 20)
    }
}

/// Поле ввода в стиле приложения с круглой кнопкой справа.
fileprivate struct InputWithButton: View {
    @Binding var text: String
    let hint: String
    let buttonLabel: String
    let onSubmit: () -> Void
    @FocusState private var focused: Bool

    var body: some View {
        HStack(spacing: 8) {
            TextField(hint, text: $text)
                .focused($focused)
                .submitLabel(.done)
                .onSubmit { onSubmit() }
                .font(Theme.body(15.5)).foregroundColor(Theme.ink)
                .padding(.horizontal, 12).frame(height: 44)
                .background(RoundedRectangle(cornerRadius: 12).fill(Theme.butter.opacity(0.6))
                    .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(Theme.edge, lineWidth: 1.5)))
            Button(action: onSubmit) {
                Image(systemName: "plus").font(.system(size: 17, weight: .heavy)).foregroundColor(.white)
                    .frame(width: 44, height: 44)
                    .background(Circle().fill(Theme.cherry).overlay(Circle().strokeBorder(Theme.edge, lineWidth: 2)))
                    .contentShape(Circle())
            }
            .buttonStyle(PressableStyle())
            .accessibilityLabel(buttonLabel)
        }
    }
}

/// «3 рецепта», «5 recipes», «1 Rezept».
fileprivate func recipesCount(_ n: Int) -> String {
    let ru: String
    if n % 10 == 1 && n % 100 != 11 { ru = "рецепт" }
    else if (2...4).contains(n % 10) && !(12...14).contains(n % 100) { ru = "рецепта" }
    else { ru = "рецептов" }
    return Loc.pick("\(n) \(ru)", "\(n) recipe" + (n == 1 ? "" : "s"), "\(n) " + (n == 1 ? "Rezept" : "Rezepte"))
}

// MARK: - Подборки

/// Шторка «В подборку»: отметить подборки для рецепта или создать новую.
struct CollectSheet: View {
    let rid: String
    @ObservedObject var store: StateStore
    let onClose: () -> Void
    @State private var name = ""

    init(rid: String, store: StateStore, onClose: @escaping () -> Void) {
        self.rid = rid
        self.store = store
        self.onClose = onClose
    }

    var body: some View {
        let folders = store.state.folders
        ScrollView {
            VStack(alignment: .leading, spacing: 10) {
                SheetHeader(title: t("Подборки"), onClose: onClose)
                SmallText(text: folders.isEmpty
                          ? t("Собирай рецепты в свои подборки: «Быстрые ужины», «На праздник». Они появятся во вкладке «Рецепты».")
                          : t("Отметь, в какие подборки положить рецепт."))
                    .padding(.bottom, 4)
                ForEach(folders) { f in
                    folderRow(f)
                }
                Text(t("Новая подборка")).font(Theme.body(15, .semibold)).foregroundColor(Theme.ink).padding(.top, 6)
                InputWithButton(text: $name, hint: t("Например, быстрые ужины"), buttonLabel: t("Создать подборку"), onSubmit: create)
            }
            .padding(.horizontal, Theme.gutter).padding(.bottom, 24)
        }
        .scrollDismissesKeyboard(.interactively)
        .screenBackground()
    }

    private func folderRow(_ f: Folder) -> some View {
        let on = f.rids.contains(rid)
        return Button { toggle(f) } label: {
            HStack(spacing: 12) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(f.name).font(Theme.body(16, .bold)).foregroundColor(Theme.fg(on)).lineLimit(1)
                    Text(recipesCount(f.rids.count)).font(Theme.body(13.5)).foregroundColor(Theme.fgSoft(on))
                }
                Spacer(minLength: 8)
                if on {
                    Image(systemName: "checkmark").font(.system(size: 17, weight: .heavy)).foregroundColor(Theme.fg(on))
                        .transition(.scale.combined(with: .opacity))
                }
            }
            .contentShape(Rectangle())
            .inkCard(fill: on ? Theme.selected : Theme.paper, radius: 18, padding: 14, shadow: 3)
        }
        .buttonStyle(PressableStyle(haptic: false))
        .accessibilityAddTraits(on ? .isSelected : [])
    }

    private func toggle(_ f: Folder) {
        let on = f.rids.contains(rid)
        Haptics.play(on ? .off : .on)
        withAnimation(.easeOut(duration: 0.18)) {
            store.update { s in
                guard let i = s.folders.firstIndex(where: { $0.id == f.id }) else { return }
                if on { s.folders[i].rids.removeAll { $0 == rid } } else { s.folders[i].rids.append(rid) }
            }
        }
    }

    private func create() {
        let n = String(name.trimmingCharacters(in: .whitespacesAndNewlines).prefix(40))
        guard !n.isEmpty else { return }
        Haptics.play(.on)
        let id = String(Int(Date().timeIntervalSince1970 * 1000), radix: 36)
        let r = rid
        withAnimation(.spring(response: 0.35, dampingFraction: 0.85)) {
            store.update { s in s.folders.append(Folder(id: id, name: n, rids: [r])) }
        }
        name = ""
    }
}

// MARK: - Что есть дома

/// Шторка «Что есть дома»: продукты по разделам, поиск. Отмеченное не попадает в список покупок,
/// а при следующей сборке меню блюда из этих продуктов пойдут первыми.
struct HomeSheet: View {
    @ObservedObject var store: StateStore
    let catalog: Catalog
    let onClose: () -> Void
    @State private var query = ""
    /// Продукты по разделам, по алфавиту — считаем один раз.
    private let all: [String: [Ingredient]]

    init(env: AppEnvironment, onClose: @escaping () -> Void) {
        store = env.store
        catalog = env.catalog
        self.onClose = onClose
        let loc = Loc.lang.locale
        var groups: [String: [Ingredient]] = [:]
        for ing in env.catalog.ingredients.values { groups[ing.cat, default: []].append(ing) }
        for (k, list) in groups {
            groups[k] = list.sorted { (a: Ingredient, b: Ingredient) -> Bool in
                a.name.current.compare(b.name.current, locale: loc) == .orderedAscending
            }
        }
        all = groups
    }

    var body: some View {
        let home = Set(store.state.home)
        let q = query.trimmingCharacters(in: .whitespaces).lowercased()
        let loc = Loc.lang.locale
        ScrollView {
            VStack(alignment: .leading, spacing: 10) {
                SheetHeader(title: t("Что есть дома"), onClose: onClose)
                SmallText(text: t("Отметь продукты, которые уже лежат дома. Их не будет в списке покупок, а при следующей сборке меню блюда из них пойдут первыми."))
                HStack(spacing: 8) {
                    Image(systemName: "magnifyingglass").foregroundColor(Theme.inkSoft)
                    TextField(t("Найти продукт"), text: $query).font(Theme.body(16)).foregroundColor(Theme.ink).autocorrectionDisabled()
                    if !query.isEmpty {
                        Button { query = "" } label: { Image(systemName: "xmark.circle.fill").foregroundColor(Theme.inkSoft) }
                            .buttonStyle(.plain)
                            .accessibilityLabel(Loc.pick("Очистить", "Clear", "Leeren"))
                    }
                }
                .padding(.horizontal, 12).frame(height: 46)
                .background(RoundedRectangle(cornerRadius: 14).fill(Theme.paper).overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(Theme.edge, lineWidth: 2)))
                // сначала то, что уже отмечено, — чтобы было видно и легко снять
                if q.isEmpty && !home.isEmpty {
                    let marked = home.sorted { (a: String, b: String) -> Bool in
                        catalog.ingredientName(a).compare(catalog.ingredientName(b), locale: loc) == .orderedAscending
                    }
                    SectionLabel(text: t("Уже дома") + " · \(home.count)").padding(.top, 6)
                    FlowLayout(spacing: 6) {
                        ForEach(marked, id: \.self) { k in
                            Chip(title: catalog.ingredientName(k), selected: true) { toggle(k) }
                        }
                    }
                }
                ForEach(shopCategories, id: \.self) { cat in
                    let items = (all[cat] ?? []).filter { q.isEmpty || $0.name.current.lowercased().contains(q) }
                    if !items.isEmpty {
                        SectionLabel(text: cat == "pantry" ? t("Специи и прочее") : (catalog.categories[cat]?.current ?? cat)).padding(.top, 6)
                        FlowLayout(spacing: 6) {
                            ForEach(items, id: \.key) { ing in
                                Chip(title: ing.name.current, selected: home.contains(ing.key)) { toggle(ing.key) }
                            }
                        }
                    }
                }
            }
            .padding(.horizontal, Theme.gutter).padding(.bottom, 24)
        }
        .scrollDismissesKeyboard(.interactively)
        .screenBackground()
    }

    /// Вибро играет сам чип.
    private func toggle(_ k: String) {
        store.update { s in
            if s.home.contains(k) { s.home.removeAll { $0 == k } } else { s.home.append(k) }
        }
    }
}
