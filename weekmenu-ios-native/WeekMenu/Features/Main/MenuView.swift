import SwiftUI

final class MenuViewModel: StoreViewModel {
    @Published var day = 0
    var onOpenRecipe: ((String, Int?) -> Void)?
    var onSwap: ((Int) -> Void)?
    var onRebuild: (() -> Void)?

    var plan: Plan? { state.plan }
    var variantName: String? { plan.flatMap { MenuVariant.of($0.key)?.title } }

    func date(_ i: Int) -> Date { DateUtil.date(start: plan?.start ?? DateUtil.iso(Date()), plus: i) }

    /// Дни, когда что-то готовим (точка под днём).
    var cookDays: Set<Int> {
        guard let plan else { return [] }
        return Set(plan.batches.filter { (catalog[$0.rid]?.time ?? 0) > 6 && !(catalog[$0.rid]?.isTakeaway ?? false) }.map(\.cookDay))
    }

    var totals: [DayTotal] { plan.map { planner.dayTotals($0, day: day) } ?? [] }

    struct MealRow: Identifiable {
        let batch: Batch
        let recipe: Recipe
        let note: String?
        let portions: [(person: Person, index: Int, kcal: Int)]
        var id: Int { batch.id }
    }

    func meals(_ slot: Slot) -> [MealRow] {
        guard let plan else { return [] }
        let pl = planner
        return plan.ids(day: day, slot: slot).compactMap { id in
            let b = plan.batches[id]
            guard let r = catalog[b.rid] else { return nil }
            let note: String?
            if r.isTakeaway { note = Txt.takeaway(pl.money(pl.costPortion(r), approx: true)) }
            else if b.cookDay < day { note = Txt.cookedOn(date(b.cookDay)) }
            else if b.eat.count > 1 { note = Txt.cookOnceFor(b.eat.count) }
            else { note = nil }
            let portions = pl.peopleOf(b).map { p in
                (person: p, index: state.people.firstIndex(of: p) ?? 0, kcal: Int((Double(r.kcal) * pl.mult(p, r, slot, plan: plan)).rounded()))
            }
            return MealRow(batch: b, recipe: r, note: note, portions: portions)
        }
    }

    func setDay(_ d: Int) { day = max(0, min(6, d)) }

    // MARK: Календарь
    var todayIndex: Int? { plan.map { DateUtil.todayIndex(start: $0.start) } }
    var weekOver: Bool { (todayIndex ?? 0) > 6 }
    var notStarted: Bool { (todayIndex ?? 0) < 0 }
    private var autoKey: String?

    /// При первом показе за день открываем сегодняшний день плана.
    func syncToday() {
        guard let plan else { return }
        let key = "\(plan.key)|\(plan.start)|\(DateUtil.todayISO)"
        guard autoKey != key else { return }
        autoKey = key
        if let ti = todayIndex, (0...6).contains(ti) { day = ti } else { day = 0 }
    }

    /// Новые даты начала для кнопок «неделя закончилась».
    var newStartOptions: [(String, String)] {
        let now = Date(), mon = DateUtil.nextMonday()
        var out = [(DateUtil.iso(now), Txt.startOption(2, now))]
        if DateUtil.iso(mon) != DateUtil.iso(now) { out.append((DateUtil.iso(mon), Txt.startOption(0, mon))) }
        return out
    }

    func startNewWeek(_ start: String) {
        autoKey = nil
        update { $0.prefs.start = start }
        onRebuild?()
    }
}

struct MenuView: View {
    @ObservedObject var vm: MenuViewModel
    @Namespace private var ns

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                if let name = vm.variantName {
                    HStack(spacing: 6) {
                        Text(Txt.variantName(name)).font(Theme.small).foregroundColor(Theme.inkSoft)
                        LinkButton(title: t("Пересобрать")) { vm.onRebuild?() }
                    }
                }
                weekNote
                dayPicker
                dayContent
                    .id(vm.day)
                    .transition(.asymmetric(insertion: .opacity.combined(with: .offset(y: 12)), removal: .opacity))
            }
            .padding(.horizontal, Theme.gutter).padding(.vertical, 10)
        }
        .screenBackground()
        .onAppear { vm.syncToday() }
        .onReceive(NotificationCenter.default.publisher(for: UIApplication.willEnterForegroundNotification)) { _ in vm.syncToday() }
        .onChange(of: vm.plan?.start) { _ in vm.syncToday() }
        .simultaneousGesture(DragGesture(minimumDistance: 30).onEnded { v in
            guard abs(v.translation.width) > 70, abs(v.translation.width) > abs(v.translation.height) * 1.5 else { return }
            withAnimation(.spring(response: 0.4, dampingFraction: 0.85)) { vm.setDay(vm.day + (v.translation.width < 0 ? 1 : -1)) }
        })
    }

    @ViewBuilder private var weekNote: some View {
        if vm.weekOver {
            VStack(alignment: .leading, spacing: 10) {
                Text(Loc.pick("Неделя этого меню закончилась. Соберём новое?",
                              "This menu’s week is over. Build a new one?",
                              "Die Woche dieses Menüs ist vorbei. Ein neues erstellen?"))
                    .font(Theme.body(15, .bold)).foregroundColor(Theme.ink)
                FlowLayout(spacing: 8) {
                    ForEach(vm.newStartOptions, id: \.0) { opt in
                        Button { vm.startNewWeek(opt.0) } label: {
                            Text(opt.1).font(Theme.body(14, .semibold)).foregroundColor(Theme.ink)
                                .padding(.horizontal, 14).padding(.vertical, 8)
                                .background(Capsule().fill(Theme.lemon).overlay(Capsule().stroke(Theme.ink, lineWidth: 1.5)))
                        }
                        .buttonStyle(PressableStyle())
                    }
                }
            }
            .inkCard()
        } else if vm.notStarted {
            SmallText(text: Loc.pick("Меню ещё не началось — первый день впереди.",
                                     "This menu hasn’t started yet — day one is ahead.",
                                     "Dieses Menü hat noch nicht begonnen — der erste Tag liegt noch vor dir."))
        }
    }

    private var dayPicker: some View {
        HStack(spacing: 6) {
            ForEach(0..<7, id: \.self) { i in
                let d = vm.date(i), on = vm.day == i, isToday = vm.todayIndex == i
                Button {
                    UISelectionFeedbackGenerator().selectionChanged()
                    withAnimation(.spring(response: 0.4, dampingFraction: 0.85)) { vm.setDay(i) }
                } label: {
                    VStack(spacing: 2) {
                        Text(Loc.weekdayShort(d)).font(Theme.body(12.5, .bold))
                        Text("\(Loc.calendar.component(.day, from: d))").font(Theme.body(17, .heavy))
                            .foregroundColor(on ? Theme.paper : (isToday ? Theme.cherry : Theme.ink))
                        Circle().fill(vm.cookDays.contains(i) ? (on ? Theme.lemon : Theme.cherry) : Color.clear).frame(width: 5, height: 5)
                    }
                    .foregroundColor(on ? Theme.paper : Theme.ink)
                    .frame(maxWidth: .infinity).padding(.vertical, 8)
                    .background {
                        if on {
                            RoundedRectangle(cornerRadius: 14, style: .continuous).fill(isToday ? Theme.cherry : Theme.ink).matchedGeometryEffect(id: "day", in: ns)
                        } else {
                            RoundedRectangle(cornerRadius: 14, style: .continuous).fill(Theme.paper)
                                .overlay(RoundedRectangle(cornerRadius: 14).stroke(isToday ? Theme.cherry : Theme.ink, lineWidth: isToday ? 2.5 : 1.5))
                        }
                    }
                }
                .buttonStyle(.plain)
                .accessibilityLabel(isToday ? Txt.dayTitle(d) + ", " + Loc.pick("сегодня", "today", "heute") : Txt.dayTitle(d))
                .accessibilityAddTraits(on ? .isSelected : [])
            }
        }
    }

    @ViewBuilder private var dayContent: some View {
        VStack(alignment: .leading, spacing: 14) {
            Text(Txt.dayTitle(vm.date(vm.day))).font(Theme.title(22)).foregroundColor(Theme.ink)
            summary
            ForEach(Slot.allCases, id: \.self) { s in
                let rows = vm.meals(s)
                if !rows.isEmpty {
                    VStack(alignment: .leading, spacing: 10) {
                        SectionLabel(text: s.title)
                        ForEach(rows) { row in mealCard(row, slot: s) }
                    }
                }
            }
            SmallText(text: t("Калории в кружках — сколько съест каждый за день с учётом своей порции."))
        }
    }

    private var summary: some View {
        VStack(spacing: 12) {
            ForEach(vm.totals, id: \.person.id) { tot in
                let fr = Double(tot.kcal) / Double(max(1, tot.target))
                let ok = abs(1 - fr) <= 0.08
                HStack(spacing: 12) {
                    ZStack {
                        Ring(fraction: fr, color: ok ? Theme.leaf : Theme.cherry)
                        Avatar(name: tot.person.name, index: vm.state.people.firstIndex(of: tot.person) ?? 0, size: 28)
                    }
                    VStack(alignment: .leading, spacing: 1) {
                        Text(tot.person.name).font(Theme.body(14, .semibold)).foregroundColor(Theme.inkSoft)
                        Text(Loc.nf(tot.kcal)).font(Theme.body(22, .heavy)).foregroundColor(Theme.ink)
                        Text(Txt.ofWithProtein(tot.target, tot.protein)).font(Theme.small).foregroundColor(Theme.inkSoft)
                    }
                    Spacer()
                }
            }
        }
        .inkCard()
    }

    private func mealCard(_ row: MenuViewModel.MealRow, slot: Slot) -> some View {
        HStack(spacing: 12) {
            DishImage(id: row.recipe.id, corner: 14).frame(width: 70, height: 70)
                .overlay(RoundedRectangle(cornerRadius: 14).stroke(Theme.ink, lineWidth: 1.5))
            VStack(alignment: .leading, spacing: 5) {
                Text(row.recipe.name).font(Theme.body(15.5, .bold)).foregroundColor(Theme.ink).lineLimit(2).multilineTextAlignment(.leading)
                if let n = row.note { Text(n).font(Theme.body(12.5, .semibold)).foregroundColor(Theme.leaf) }
                FlowLayout(spacing: 5) {
                    ForEach(row.portions, id: \.person.id) { p in
                        HStack(spacing: 4) {
                            Avatar(name: p.person.name, index: p.index, size: 18)
                            Text(Txt.kcal(p.kcal)).font(Theme.body(12, .semibold))
                        }
                        .foregroundColor(Theme.ink)
                        .padding(.trailing, 6).padding(.leading, 2).padding(.vertical, 2)
                        .background(Capsule().fill(Theme.butter).overlay(Capsule().stroke(Theme.ink, lineWidth: 1)))
                    }
                    if !row.recipe.isTakeaway { TimeTag(minutes: row.recipe.time) }
                }
            }
            Spacer(minLength: 0)
            Button { vm.onSwap?(row.batch.id) } label: {
                Image(systemName: "arrow.left.arrow.right").font(.system(size: 14, weight: .heavy)).foregroundColor(Theme.ink)
                    .frame(width: 38, height: 38)
                    .background(Circle().fill(Theme.lemon).overlay(Circle().stroke(Theme.ink, lineWidth: 2)))
            }
            .buttonStyle(PressableStyle())
            .accessibilityLabel(t("Заменить блюдо"))
        }
        .contentShape(Rectangle())
        .onTapGesture { vm.onOpenRecipe?(row.recipe.id, row.batch.id) }
        .inkCard(radius: 18, padding: 10, shadow: 3)
        .accessibilityElement(children: .contain)
    }
}
