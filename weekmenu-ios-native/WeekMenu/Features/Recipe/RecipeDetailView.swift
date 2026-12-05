import SwiftUI

final class RecipeDetailViewModel: StoreViewModel {
    let recipeId: String
    let batchId: Int?
    @Published var servings: Double
    @Published var doneSteps: Set<Int> = []
    var onClose: (() -> Void)?
    var onOpenLink: ((URL) -> Void)?
    /// Закрыть рецепт и открыть замену блюда (для рецептов из Pro в бесплатной версии).
    var onSwap: ((Int) -> Void)?
    /// Подробный рецепт, если он уже написан для этого блюда.
    let detail: RecipeDetail?
    let timers: StepTimers
    /// Режим «Подробно» запоминается для всех рецептов.
    @Published var detailed: Bool {
        didSet { UserDefaults.standard.set(detailed, forKey: "weekmenu.detailMode") }
    }

    init(env: AppEnvironment, recipeId: String, batchId: Int?) {
        self.recipeId = recipeId
        self.batchId = batchId
        let s = env.store.state
        if let id = batchId, let plan = s.plan, plan.batches.indices.contains(id) {
            servings = (env.planner.servings(plan.batches[id]) * 2).rounded(.up) / 2
        } else {
            servings = Double(max(1, s.people.count))
        }
        detail = RecipeDetails.detail(recipeId)
        timers = StepTimers(recipeName: env.catalog[recipeId]?.name ?? "")
        detailed = UserDefaults.standard.object(forKey: "weekmenu.detailMode") as? Bool ?? true
        super.init(env: env)
        timers.onFinish = { [weak self] i in
            self?.toast(Loc.pick("Шаг \(i + 1): время вышло", "Step \(i + 1): time’s up", "Schritt \(i + 1): Zeit ist um"))
        }
    }

    var recipe: Recipe { catalog[recipeId]! }
    /// Рецепт из Pro, а Pro не открыт: продукты и шаги закрыты.
    var locked: Bool { !Pro.shared.active && !catalog.isFree(recipe) }

    // MARK: подробный режим

    /// Количество продукта на выбранные порции: «240 г», «2 шт».
    func amount(_ key: String, _ frac: Double) -> String {
        guard let a = recipe.ingredients.first(where: { $0.k == key }), a.g > 0 else { return t("по вкусу") }
        return planner.quantity(key, a.g * servings * frac).main
    }

    func render(_ text: String, sentence: Bool = true) -> DetailRenderer.Rendered {
        DetailRenderer.render(text, kitchen: state.kitchen, servings: servings, sentence: sentence) { [unowned self] k, f in self.amount(k, f) }
    }

    struct PrepRow: Identifiable {
        let id: Int
        let name: String
        let qty: String?
        let how: DetailRenderer.Rendered
    }

    var prepRows: [PrepRow] {
        guard let d = detail else { return [] }
        return d.prep.enumerated().map { i, row in
            let key = row.first ?? "", how = row.count > 1 ? row[1] : ""
            if key.isEmpty { return PrepRow(id: i, name: "", qty: nil, how: render(how)) }
            let g = recipe.ingredients.first { $0.k == key }?.g ?? 0
            return PrepRow(id: i, name: catalog.ingredientName(key), qty: g > 0 ? planner.quantityText(key, g * servings) : nil, how: render(how))
        }
    }

    /// Минуты подготовки ~ по числу продуктов (для заголовка «Перед началом»).
    var prepMinutes: Int { max(5, ((detail?.prep.count ?? 0) * 2 + 2) / 5 * 5) }

    func toggleTimer(_ i: Int, minutes: Int) {
        timers.toggle(i, minutes: minutes, title: Loc.pick("Шаг \(i + 1): время вышло", "Step \(i + 1): time’s up", "Schritt \(i + 1): Zeit ist um"))
    }
    var batch: Batch? {
        guard let id = batchId, let plan = state.plan, plan.batches.indices.contains(id) else { return nil }
        return plan.batches[id]
    }

    var missing: String? {
        let m = planner.missingDevices(recipe)
        guard !m.isEmpty else { return nil }
        let text = m.map { op in (StepRenderer.devices[op] ?? []).compactMap { Device.byId($0)?.nominative }.joined(separator: Loc.pick(" или ", " or ", " oder ")) }
            .joined(separator: "; ")
        return Txt.missing(text)
    }

    var priceTag: String {
        let pl = planner
        let m = pl.money(pl.costPortion(recipe), approx: true)
        return recipe.isTakeaway ? m : Txt.perServing(m)
    }

    var perBaseNote: String {
        Txt.perBase(weight: recipe.weight > 0 ? Planner.grams(Double(recipe.weight)) : nil, notFor: planner.whoCant(recipe).map(\.name))
    }

    struct PortionRow: Identifiable {
        let person: Person
        let index: Int
        let parts: [String]
        var id: String { person.id }
    }

    /// «Кому сколько»: множитель, граммы готового и ккал каждому.
    var portions: (rows: [PortionRow], total: String?, hint: String?)? {
        guard let b = batch, let plan = state.plan else { return nil }
        let pl = planner, r = recipe
        let ppl = pl.peopleOf(b)
        var slots: [Slot] = []
        for e in b.eat where !slots.contains(e.s) { slots.append(e.s) }
        let tot = pl.servings(b)
        let rows = ppl.map { p -> PortionRow in
            var seen: [Double] = []
            var parts: [String] = []
            for s in slots {
                let m = pl.mult(p, r, s, plan: plan)
                if seen.contains(m) { continue }
                seen.append(m)
                var txt = Txt.portion(m)
                if r.weight > 0 { txt += " · ≈ " + Planner.grams(Double(r.weight) * m) }
                txt += " · " + Txt.kcal(Double(r.kcal) * m)
                parts.append(txt)
            }
            if parts.count > 1 {
                var i = 0
                parts = parts.map { s in defer { i += 1 }; return s + " (\(slots[min(i, slots.count - 1)].lower))" }
            }
            return PortionRow(person: p, index: state.people.firstIndex(of: p) ?? 0, parts: parts)
        }
        let total = r.weight > 0 ? Txt.totalWeight(Planner.grams(Double(r.weight) * tot), meals: b.eat.count) : nil
        var hint: String?
        if !r.isTakeaway {
            let split = ppl.map { p in
                let share = b.eat.reduce(0.0) { $0 + pl.mult(p, r, $1.s, plan: plan) } / max(0.01, tot) * 100
                return "\(p.name) \(Int(share.rounded())) %"
            }.joined(separator: ", ")
            hint = Txt.weighHint(split)
        }
        return (rows, total, hint)
    }

    func ingredients() -> [(name: String, qty: String, extra: String?)] {
        let pl = planner
        var out: [(name: String, qty: String, extra: String?)] = []
        for a in recipe.ingredients {
            let name = catalog.ingredientName(a.k)
            if a.g > 0 {
                let q = pl.quantity(a.k, a.g * servings)
                out.append((name: name, qty: q.main, extra: q.extra))
            } else {
                out.append((name: name, qty: t("по вкусу"), extra: nil))
            }
        }
        return out
    }

    func step(_ i: Int) -> StepRenderer.Rendered { StepRenderer.render(recipe.steps[i], kitchen: state.kitchen) }

    func changeServings(_ d: Double) { servings = min(30, max(0.5, servings + d)) }
    func toggleStep(_ i: Int) { if doneSteps.contains(i) { doneSteps.remove(i) } else { doneSteps.insert(i) } }

    var storageNote: String? {
        let r = recipe
        if r.keeps >= 7 { return t("Храни в морозилке до месяца, вари сразу из замороженного.") }
        if r.keeps > 0 { return Txt.storeFridge(r.keeps, reheat: StepRenderer.reheat(kitchen: state.kitchen)) }
        return nil
    }

    /// Подборки, в которых уже лежит это блюдо.
    var folderNames: [String] { state.folders.filter { $0.rids.contains(recipeId) }.map(\.name) }

    var people: [Person] { state.people }
    func vote(_ pid: String) -> Int { state.vote(pid, recipeId) }
    func setVote(_ pid: String, _ v: Int) { setVote(person: pid, recipe: recipeId, value: vote(pid) == v ? 0 : v) }
}

struct RecipeDetailView: View {
    @ObservedObject var vm: RecipeDetailViewModel
    /// Пошаговый режим поверх рецепта; отметки, таймеры и прокрутка рецепта сохраняются.
    @State private var cooking = false
    @State private var collecting = false

    var body: some View {
        let r = vm.recipe
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                DishImage(id: r.id, corner: 0)
                    .aspectRatio(1, contentMode: .fit).frame(maxWidth: .infinity).clipped()  // квадрат, как сами рисунки
                    .overlay(alignment: .topTrailing) {
                        CircleIconButton(systemName: "xmark", label: t("Закрыть"), size: 40) { vm.onClose?() }
                            .padding(16)
                    }
                VStack(alignment: .leading, spacing: 16) {
                    Text(r.name).font(Theme.display(26)).foregroundColor(Theme.ink).fixedSize(horizontal: false, vertical: true)
                    Text(r.desc).font(Theme.body(15.5)).foregroundColor(Theme.inkSoft).fixedSize(horizontal: false, vertical: true)
                    FlowLayout(spacing: 6) {
                        Pill(text: r.satiety.title, fill: Theme.satietyColor(r.satiety))
                        if !r.isTakeaway { TimeTag(minutes: r.time) }
                        Pill(text: Cuisine.title(r.cuisine))
                        Pill(text: vm.priceTag, fill: Theme.money)
                        if r.keeps > 0 { Pill(text: Txt.keeps(r.keeps)) }
                    }
                    if let m = vm.missing { Note(text: m) }
                    // Group: больше 10 элементов в одном ViewBuilder до iOS 17 не собирается
                    Group {
                        macros(r)
                        collectButton
                    }
                    if !r.isTakeaway { SmallText(text: vm.perBaseNote) }
                    if let p = vm.portions { portionBlock(p) }
                    if vm.locked {
                        lockedCard
                    } else if r.isTakeaway {
                        Note(text: t("Это готовая еда из заведения — покупать продукты и готовить не нужно. Чтобы неделя осталась в норме по калориям, порции остальных блюд чуть меньше."))
                    } else {
                        ingredientsBlock
                        stepsBlock(r)
                        if let s = vm.storageNote { SmallText(text: s) }
                    }
                    if let src = r.source, let u = src.url, u.hasPrefix("https://"), let url = URL(string: u) {
                        Button { vm.onOpenLink?(url) } label: {
                            sourceLabel(title: src.title ?? t("источник"), license: src.license)
                        }
                        .font(Theme.small).foregroundColor(Theme.inkSoft).buttonStyle(.plain)
                    }
                    rating
                }
                .padding(.horizontal, Theme.gutter).padding(.bottom, 30)
            }
        }
        .ignoresSafeArea(edges: .top)
        .screenBackground()
        .keepScreenAwake()
        .fullScreenCover(isPresented: $cooking) {
            CookModeView(vm: vm) { cooking = false }
        }
        .sheet(isPresented: $collecting) {
            CollectSheet(rid: vm.recipeId, store: vm.env.store, onClose: { collecting = false })
        }
    }

    /// «В подборку» / «В подборках: …» — открывает список подборок. Подборки — в Pro.
    private var collectButton: some View {
        let names = vm.folderNames
        let pro = Pro.shared.active
        var title: String
        if names.isEmpty {
            title = t("В подборку")
            if !pro { title += " · Pro" }
        } else {
            title = t("В подборках") + ": " + names.joined(separator: ", ")
        }
        let icon: String
        if !pro { icon = "lock.fill" } else { icon = names.isEmpty ? "bookmark" : "bookmark.fill" }
        return Button { Pro.gate { collecting = true } } label: {
            Label {
                Text(title).lineLimit(2).multilineTextAlignment(.leading)
            } icon: {
                Image(systemName: icon).font(.system(size: 14, weight: .bold))
            }
        }
        .buttonStyle(SecondaryButtonStyle())
    }

    /// Рецепт из Pro в бесплатной версии: продукты и шаги закрыты, можно открыть Pro или заменить блюдо.
    private var lockedCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 10) {
                Image(systemName: "lock.fill").font(.system(size: 19, weight: .bold)).foregroundColor(Theme.ink)
                Text(t("Рецепт из Pro")).font(Theme.title(19)).foregroundColor(Theme.ink)
            }
            Text(t("Продукты и шаги этого блюда открываются в Pro. В бесплатной версии — 150 рецептов, и меню собирается из них."))
                .font(Theme.body(14.5)).foregroundColor(Theme.inkSoft).fixedSize(horizontal: false, vertical: true)
            Button(t("Открыть Pro")) { PaywallPresenter.show() }
                .buttonStyle(PrimaryButtonStyle())
            if let b = vm.batchId, vm.batch != nil {
                Button { vm.onSwap?(b) } label: {
                    Text(t("Заменить блюдо")).frame(maxWidth: .infinity)
                }
                .buttonStyle(SecondaryButtonStyle())
            }
        }
        .inkCard(fill: Theme.lilac)
    }

    private func sourceLabel(title: String, license: String?) -> Text {
        let lead: Text = Text(t("По мотивам рецепта") + " ")
        let name: Text = Text(title).underline()
        let lic: String = license.map { " (" + $0 + ")" } ?? ""
        return lead + name + Text(lic)
    }

    private func macros(_ r: Recipe) -> some View {
        HStack(spacing: 8) {
            macro(Loc.nf(r.kcal), t("ккал"), Theme.lemon)
            macro("\(r.p)", t("белки, г"), Theme.sky)
            macro("\(r.f)", t("жиры, г"), Theme.peach)
            macro("\(r.c)", t("углев., г"), Theme.mint)
        }
    }

    private func macro(_ v: String, _ label: String, _ c: Color) -> some View {
        VStack(spacing: 2) {
            Text(v).font(Theme.body(20, .heavy)).foregroundColor(Theme.ink)
            Text(label).font(Theme.body(11.5, .semibold)).foregroundColor(Theme.inkSoft).lineLimit(1).minimumScaleFactor(0.8)
        }
        .frame(maxWidth: .infinity).padding(.vertical, 10)
        .background(RoundedRectangle(cornerRadius: 14).fill(c).overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(Theme.edge, lineWidth: 1.5)))
    }

    private func portionBlock(_ p: (rows: [RecipeDetailViewModel.PortionRow], total: String?, hint: String?)) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(alignment: .firstTextBaseline) {
                Text(t("Кому сколько")).font(Theme.title(17)).foregroundColor(Theme.ink)
                Spacer()
                if let tot = p.total { Text(tot).font(Theme.small).foregroundColor(Theme.inkSoft) }
            }
            ForEach(p.rows) { row in
                HStack(alignment: .top, spacing: 10) {
                    Avatar(name: row.person.name, index: row.index, size: 28)
                    Text(row.person.name).font(Theme.body(15, .bold)).foregroundColor(Theme.ink).frame(minWidth: 50, alignment: .leading)
                    VStack(alignment: .leading, spacing: 2) {
                        ForEach(row.parts, id: \.self) { Text($0).font(Theme.body(14, .semibold)).foregroundColor(Theme.ink) }
                    }
                }
            }
            if let h = p.hint { SmallText(text: h) }
        }
        .inkCard(fill: Theme.lemon.opacity(0.35))
    }

    private var ingredientsBlock: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(t("Ингредиенты")).font(Theme.title(20)).foregroundColor(Theme.ink)
            HStack(spacing: 12) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(t("Сколько порций")).font(Theme.body(16, .bold)).foregroundColor(Theme.ink)
                    Text(vm.batch != nil ? t("как в плане — всем на все приёмы") : t("граммы ниже пересчитаются"))
                        .font(Theme.small).foregroundColor(Theme.inkSoft)
                }
                Spacer(minLength: 8)
                HStack(spacing: 0) {
                    stepper("minus", t("Меньше порций")) { vm.changeServings(-0.5) }
                    Text(Loc.dec(vm.servings)).font(Theme.body(17, .heavy)).foregroundColor(Theme.ink).frame(minWidth: 40)
                        .contentTransition(.numericText())
                    stepper("plus", t("Больше порций")) { vm.changeServings(0.5) }
                }
                .background(Capsule().fill(Theme.butter).overlay(Capsule().strokeBorder(Theme.edge, lineWidth: 2)))
            }
            .padding(.vertical, 10).padding(.leading, 16).padding(.trailing, 10)
            .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(Theme.paper).overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).strokeBorder(Theme.edge, lineWidth: 2)))
            VStack(spacing: 0) {
                let list = vm.ingredients()
                ForEach(list.indices, id: \.self) { i in
                    HStack(alignment: .firstTextBaseline) {
                        Text(list[i].name).font(Theme.body(15)).foregroundColor(Theme.ink)
                        Spacer(minLength: 8)
                        VStack(alignment: .trailing, spacing: 0) {
                            Text(list[i].qty).font(Theme.body(15, .bold)).foregroundColor(Theme.ink)
                            if let e = list[i].extra { Text(e).font(Theme.body(12)).foregroundColor(Theme.inkSoft) }
                        }
                    }
                    .padding(.vertical, 8)
                    if i < list.count - 1 { Divider().overlay(Theme.line) }
                }
            }
            .inkCard(radius: 18, padding: 12, shadow: 3)
            .animation(.spring(response: 0.3), value: vm.servings)
        }
    }

    private func stepper(_ icon: String, _ label: String, _ action: @escaping () -> Void) -> some View {
        Button {
            withAnimation(.spring(response: 0.3)) { action() }
        } label: {
            Image(systemName: icon).font(.system(size: 14, weight: .heavy)).foregroundColor(Theme.ink).frame(width: 40, height: 38)
                .contentShape(Rectangle())
        }
        .buttonStyle(PressableStyle())
        .accessibilityLabel(label)
    }

    private func stepsBlock(_ r: Recipe) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            // переключатель компактный и с отступом от заголовка: длинные заголовки (Zubereitung) не прилипают к нему
            HStack(alignment: .center, spacing: 12) {
                Text(t("Как готовить")).font(Theme.title(20)).foregroundColor(Theme.ink).lineLimit(1).minimumScaleFactor(0.8)
                    .frame(maxWidth: .infinity, alignment: .leading)
                if vm.detail != nil {
                    Segmented(options: [(false, Loc.pick("Кратко", "Short", "Kurz")), (true, Loc.pick("Подробно", "Detailed", "Ausführlich"))],
                              selection: vm.detailed, compact: true) { v in withAnimation(.easeInOut(duration: 0.28)) { vm.detailed = v } }
                }
            }
            SmallText(text: t("Нажимай на шаг, когда он сделан, — так не собьёшься."))
            Button { Pro.gate { cooking = true } } label: {
                Label(t("Готовить по шагам") + (Pro.shared.active ? "" : " · Pro"), systemImage: Pro.shared.active ? "play.fill" : "lock.fill")
            }
            .buttonStyle(SecondaryButtonStyle())
            if vm.detailed, let d = vm.detail {
                DetailedSteps(vm: vm, timers: vm.timers, detail: d)
                    .transition(modeSwap)
            } else {
                shortSteps(r).transition(modeSwap)
            }
        }
    }

    /// Старый текст быстро гаснет, новый проявляется чуть позже и слегка подъезжает — без наложения двух списков.
    private var modeSwap: AnyTransition {
        .asymmetric(
            insertion: .opacity.combined(with: .offset(y: 10)).animation(.easeOut(duration: 0.25).delay(0.1)),
            removal: .opacity.animation(.easeIn(duration: 0.1))
        )
    }

    private func shortSteps(_ r: Recipe) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            ForEach(r.steps.indices, id: \.self) { i in
                let st = vm.step(i), done = vm.doneSteps.contains(i)
                Button {
                    Haptics.play(done ? .off : .on)
                    withAnimation(.spring(response: 0.35, dampingFraction: 0.75)) { vm.toggleStep(i) }
                } label: {
                    // номер — напротив первой строки текста
                    HStack(alignment: .firstTextBaseline, spacing: 12) {
                        StepNumber(n: i + 1, done: done, progress: 0).leadOnFirstLine(15.5)
                        VStack(alignment: .leading, spacing: 6) {
                            Text(st.text).font(Theme.body(15.5)).foregroundColor(Theme.ink).multilineTextAlignment(.leading)
                                .fixedSize(horizontal: false, vertical: true)
                                .strikethrough(done, color: Theme.inkSoft)
                            if !st.substitutions.isEmpty {
                                HStack(spacing: 5) { ForEach(st.substitutions, id: \.self) { Pill(text: $0, fill: Theme.sky) } }
                            }
                        }
                        Spacer(minLength: 0)
                    }
                    .opacity(done ? 0.5 : 1)
                    .padding(.vertical, 6)
                    .contentShape(Rectangle())
                }
                .buttonStyle(PressableStyle(haptic: false))
                .accessibilityAddTraits(done ? .isSelected : [])
            }
        }
    }

    private var rating: some View {
        VStack(alignment: .leading, spacing: 10) {
            SectionLabel(text: vm.people.count > 1 ? t("Кому нравится") : t("Оценка"))
            ForEach(Array(vm.people.enumerated()), id: \.element.id) { i, p in
                let v = vm.vote(p.id)
                HStack(spacing: 10) {
                    Avatar(name: p.name, index: i, size: 30)
                    Text(p.name).font(Theme.body(15.5, .bold)).foregroundColor(Theme.ink)
                    Spacer()
                    VoteButton(kind: .like, on: v == 1) { vm.setVote(p.id, 1) }
                    VoteButton(kind: .nope, on: v == -1) { vm.setVote(p.id, -1) }
                }
            }
        }
        .inkCard()
    }
}
