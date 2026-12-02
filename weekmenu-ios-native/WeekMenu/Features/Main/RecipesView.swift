import SwiftUI

final class RecipesViewModel: StoreViewModel {
    @Published var query = ""
    @Published var filter: RecipeFilter = .all
    @Published var voter = ""
    /// Выбранная подборка (id) — список показывает только её рецепты.
    @Published var folderId: String?
    var onOpenRecipe: ((String) -> Void)?
    /// Листать карточки со свайпами.
    var onBrowse: (() -> Void)?

    override init(env: AppEnvironment) {
        super.init(env: env)
        voter = env.store.state.people.first?.id ?? ""
    }

    var people: [Person] { state.people }
    var folders: [Folder] { state.folders }
    var folder: Folder? { folderId.flatMap { id in state.folders.first { $0.id == id } } }

    /// Сначала то, что можно приготовить на этой кухне, дальше по алфавиту.
    var recipes: [Recipe] {
        let pl: Planner = planner
        let loc: Locale = Loc.lang.locale
        let inFolder: Set<String>? = folder.map { Set($0.rids) }
        let own: [Recipe] = catalog.all.filter { (r: Recipe) -> Bool in !r.isTakeaway && (inFolder?.contains(r.id) ?? true) }
        let list: [Recipe] = RecipeFilter.apply(own, filter: filter, satiety: nil, query: query, voter: voter, planner: pl)
        var missing: [String: Int] = [:]
        for r in list { missing[r.id] = pl.missingDevices(r).count }
        return list.sorted { (a: Recipe, b: Recipe) -> Bool in
            let ma: Int = missing[a.id] ?? 0
            let mb: Int = missing[b.id] ?? 0
            if ma != mb { return ma < mb }
            return a.name.compare(b.name, locale: loc) == .orderedAscending
        }
    }

    func likeCount(_ pid: String) -> Int { (state.votes[pid] ?? [:]).values.filter { $0 == 1 }.count }
    func vote(_ rid: String, _ v: Int) { setVote(person: voter, recipe: rid, value: v) }

    /// Нажатие на подборку показывает только её рецепты, повторное — снимает.
    func toggleFolder(_ id: String) { folderId = folderId == id ? nil : id }

    func deleteFolder() {
        guard let f = folder else { return }
        Haptics.play(.off)
        update { s in s.folders.removeAll { $0.id == f.id } }
        folderId = nil
    }
}

struct RecipesView: View {
    @ObservedObject var vm: RecipesViewModel

    var body: some View {
        let list = vm.recipes
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 10) {
                OptionRow(
                    title: Loc.pick("Листать карточки", "Swipe through dishes", "Gerichte durchwischen"),
                    subtitle: Loc.pick("Вправо — хочу, влево — нет. Меню не изменится, оценки учтутся при следующей сборке.",
                                       "Right — want it, left — no. The menu stays as is; ratings count next time you build one.",
                                       "Rechts — will ich, links — nein. Das Menü bleibt, die Bewertungen zählen beim nächsten Mal."),
                    action: { vm.onBrowse?() }
                ) {
                    Image(systemName: "chevron.right").font(.system(size: 14, weight: .heavy)).foregroundColor(Theme.ink)
                }
                if vm.people.count > 1 {
                    VoterBar(people: vm.people, selected: vm.voter, likes: vm.likeCount) { vm.voter = $0 }
                }
                HStack(spacing: 8) {
                    Image(systemName: "magnifyingglass").foregroundColor(Theme.inkSoft)
                    TextField(t("Найти рецепт"), text: $vm.query).font(Theme.body(16)).foregroundColor(Theme.ink).autocorrectionDisabled()
                    if !vm.query.isEmpty {
                        Button { vm.query = "" } label: { Image(systemName: "xmark.circle.fill").foregroundColor(Theme.inkSoft) }
                        .buttonStyle(.plain)
                        .accessibilityLabel(Loc.pick("Очистить", "Clear", "Leeren"))
                    }
                }
                .padding(.horizontal, 12).frame(height: 46)
                .background(RoundedRectangle(cornerRadius: 14).fill(Theme.paper).overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(Theme.edge, lineWidth: 2)))
                .accessibilityLabel(t("Поиск рецепта"))
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(RecipeFilter.allCases.filter { vm.people.count > 1 || $0 != .match }, id: \.self) { f in
                            Chip(title: f.title, selected: vm.filter == f) { withAnimation(.spring(response: 0.3)) { vm.filter = f } }
                        }
                    }
                    .padding(.vertical, 2)
                }
                // свои подборки: нажатие показывает только её рецепты, повторное — снимает
                if !vm.folders.isEmpty {
                    VStack(alignment: .leading, spacing: 6) {
                        SectionLabel(text: t("Подборки"))
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                ForEach(vm.folders) { f in
                                    Chip(title: "\(f.name) · \(f.rids.count)", selected: vm.folderId == f.id) {
                                        withAnimation(.spring(response: 0.3)) { vm.toggleFolder(f.id) }
                                    }
                                }
                            }
                            .padding(.vertical, 2)
                        }
                    }
                }
                HStack(alignment: .firstTextBaseline) {
                    Text(Txt.recipes(list.count)).font(Theme.small).foregroundColor(Theme.inkSoft)
                    Spacer()
                    if vm.folder != nil {
                        LinkButton(title: t("Удалить подборку")) { withAnimation { vm.deleteFolder() } }
                    }
                }
                if list.isEmpty { SmallText(text: t("Ничего не нашлось.")).padding(.top, 20) }
                ForEach(list) { r in
                    RecipeRow(recipe: r, planner: vm.planner, voter: vm.voter, onOpen: { vm.onOpenRecipe?(r.id) }, onVote: { vm.vote(r.id, $0) })
                }
            }
            .padding(.horizontal, Theme.gutter).padding(.vertical, 10)
        }
        .scrollDismissesKeyboard(.immediately)
        .screenBackground()
    }
}
