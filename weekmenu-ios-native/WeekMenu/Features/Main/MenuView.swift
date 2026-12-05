import SwiftUI

final class MenuViewModel: StoreViewModel {
    /// Выбранный день вместе с ключом «план|начало|сегодня». Ключ сменился (новый план, наступил новый день) —
    /// снова показываем сегодня. День вычисляется сразу, без первого кадра с понедельником.
    @Published private var chosen: (key: String, day: Int)?
    @Published private var today = DateUtil.todayISO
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

    // MARK: Календарь
    var todayIndex: Int? { plan.map { DateUtil.todayIndex(start: $0.start) } }
    var weekOver: Bool { (todayIndex ?? 0) > 6 }
    var notStarted: Bool { (todayIndex ?? 0) < 0 }

    private var dayKey: String { plan.map { "\($0.key)|\($0.start)|\(today)" } ?? "" }

    /// Показанный день: выбранный вручную или сегодняшний (если неделя идёт), иначе первый.
    var day: Int {
        if let c = chosen, c.key == dayKey { return c.day }
        if let ti = todayIndex, (0...6).contains(ti) { return ti }
        return 0
    }

    func setDay(_ d: Int) { chosen = (key: dayKey, day: max(0, min(6, d))) }

    /// При возврате в приложение проверяем дату снова.
    func refreshToday() {
        let now = DateUtil.todayISO
        if now != today { today = now }
    }

    /// Новые даты начала для кнопок «неделя закончилась».
    var newStartOptions: [(String, String)] {
        let now = Date(), mon = DateUtil.nextMonday()
        var out = [(DateUtil.iso(now), Txt.startOption(2, now))]
        if DateUtil.iso(mon) != DateUtil.iso(now) { out.append((DateUtil.iso(mon), Txt.startOption(0, mon))) }
        return out
    }

    func startNewWeek(_ start: String) {
        chosen = nil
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
        .onAppear { vm.refreshToday() }
        .onReceive(NotificationCenter.default.publisher(for: UIApplication.willEnterForegroundNotification)) { _ in vm.refreshToday() }
        .simultaneousGesture(DragGesture(minimumDistance: 30).onEnded { v in
            guard abs(v.translation.width) > 70, abs(v.translation.width) > abs(v.translation.height) * 1.5 else { return }
            let next = max(0, min(6, vm.day + (v.translation.width < 0 ? 1 : -1)))
            guard next != vm.day else { return }
            Haptics.play(.tick)
            withAnimation(.spring(response: 0.4, dampingFraction: 0.85)) { vm.setDay(next) }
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
                                .background(Capsule().fill(Theme.lemon).overlay(Capsule().strokeBorder(Theme.edge, lineWidth: 1.5)))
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
                    guard !on else { return }
                    Haptics.play(.tick)
                    withAnimation(.spring(response: 0.4, dampingFraction: 0.85)) { vm.setDay(i) }
                } label: {
                    VStack(spacing: 2) {
                        Text(Loc.weekdayShort(d)).font(Theme.body(12.5, .bold))
                            .foregroundColor(on ? Theme.onInk : Theme.ink)
                        Text("\(Loc.calendar.component(.day, from: d))").font(Theme.body(17, .heavy))
                            .foregroundColor(on ? Theme.onInk : (isToday ? Theme.cherry : Theme.ink))
                        Circle().fill(vm.cookDays.contains(i) ? (on ? Theme.lemon : Theme.cherry) : Color.clear).frame(width: 5, height: 5)
                    }
                    .frame(maxWidth: .infinity).padding(.vertical, 8)
                    .background {
                        if on {
                            RoundedRectangle(cornerRadius: 14, style: .continuous).fill(isToday ? Theme.cherry : Theme.ink)
                                .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(Theme.edge, lineWidth: 1.5))
                                .matchedGeometryEffect(id: "day", in: ns)
                        } else {
                            RoundedRectangle(cornerRadius: 14, style: .continuous).fill(Theme.paper)
                                .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous)
                                    .strokeBorder(isToday ? Theme.cherry : Theme.edge, lineWidth: isToday ? 2.5 : 1.5))
                        }
                    }
                    .contentShape(Rectangle())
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

    // MARK: Итоги дня

    /// Итоги дня: по двое в ряд, между колонками и рядами — тонкие линии;
    /// один человек — во всю ширину, нечётный последний — в левой колонке.
    private var summary: some View {
        let totals = vm.totals
        let rows: [[DayTotal]] = stride(from: 0, to: totals.count, by: 2).map { Array(totals[$0..<min($0 + 2, totals.count)]) }
        return VStack(spacing: 0) {
            ForEach(Array(rows.enumerated()), id: \.offset) { ri, pair in
                if ri > 0 { Rectangle().fill(Theme.line).frame(height: 1.5).padding(.horizontal, 16) }
                HStack(spacing: 0) {
                    ForEach(Array(pair.enumerated()), id: \.offset) { ci, tot in
                        if ci > 0 { Rectangle().fill(Theme.line).frame(width: 1.5).frame(maxHeight: .infinity).padding(.vertical, 14) }
                        dayPerson(tot)
                    }
                    if pair.count == 1 && totals.count > 1 { Color.clear.frame(maxWidth: .infinity) }
                }
                .fixedSize(horizontal: false, vertical: true)
            }
        }
        .inkCard(padding: 0)
    }

    /// Итог дня одного человека: имя, калории крупно, норма, БЖУ. Если день далеко от нормы — норма красным.
    private func dayPerson(_ tot: DayTotal) -> some View {
        let fr = Double(tot.kcal) / Double(max(1, tot.target))
        let ok = abs(1 - fr) <= 0.08
        let target = Loc.pick("из \(Loc.nf(tot.target)) ккал", "of \(Loc.nf(tot.target)) kcal", "von \(Loc.nf(tot.target)) kcal")
        let macros = "\(t("Б")) \(tot.protein) · \(t("Ж")) \(tot.fat) · \(t("У")) \(tot.carbs)"
        return VStack(alignment: .leading, spacing: 2) {
            HStack(spacing: 8) {
                Avatar(name: tot.person.name, index: vm.state.people.firstIndex(of: tot.person) ?? 0, size: 26)
                Text(tot.person.name).font(Theme.body(14.5, .semibold)).foregroundColor(Theme.ink).lineLimit(1)
            }
            Text(Loc.nf(tot.kcal)).font(Theme.body(28, .heavy)).foregroundColor(Theme.ink)
                .lineLimit(1).minimumScaleFactor(0.7)
                .padding(.top, 6)
            Text(target).font(Theme.small).foregroundColor(ok ? Theme.inkSoft : Theme.cherry)
                .lineLimit(1).minimumScaleFactor(0.8)
            // белки, жиры, углеводы за день — в Pro; в бесплатной версии — подсказка с замочком
            if Pro.shared.active {
                Text(macros)
                    .font(Theme.body(13.5, .semibold)).foregroundColor(Theme.inkSoft)
                    .lineLimit(1).minimumScaleFactor(0.75)
                    .padding(.top, 6)
            } else {
                Button { PaywallPresenter.show() } label: {
                    HStack(spacing: 4) {
                        Image(systemName: "lock.fill").font(.system(size: 11, weight: .bold))
                        Text("\(t("Б")) · \(t("Ж")) · \(t("У")) · Pro").lineLimit(1).minimumScaleFactor(0.75)
                    }
                    .font(Theme.body(13.5, .semibold)).foregroundColor(Theme.inkSoft)
                    .contentShape(Rectangle())
                }
                .buttonStyle(PressableStyle())
                .padding(.top, 6)
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .accessibilityElement(children: .combine)
    }

    // MARK: Карточка блюда

    /// Та же высота, что у карточек в «Рецептах»: картинка 74, текстовая часть не ниже 96.
    private func mealCard(_ row: MenuViewModel.MealRow, slot: Slot) -> some View {
        // двоим — «477 ккал», троим и больше — только числа, чтобы влезало в строку
        let compact = row.portions.count > 2
        let time: String? = row.recipe.isTakeaway ? nil : Txt.minutes(row.recipe.time)
        return HStack(spacing: 12) {
            DishImage(id: row.recipe.id, corner: 14).frame(width: 74, height: 74)
                .overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(Theme.edge, lineWidth: 1.5))
            VStack(alignment: .leading, spacing: 6) {
                Text(row.recipe.name).font(Theme.body(15.5, .bold)).foregroundColor(Theme.ink).lineLimit(2).multilineTextAlignment(.leading)
                FlowLayout(spacing: 5) {
                    ForEach(row.portions, id: \.person.id) { p in
                        HStack(spacing: 4) {
                            Avatar(name: p.person.name, index: p.index, size: 18)
                            Text(compact ? Loc.nf(p.kcal) : Txt.kcal(p.kcal)).font(Theme.body(12, .semibold))
                        }
                        .foregroundColor(Theme.ink)
                        .padding(.trailing, 6).padding(.leading, 2).padding(.vertical, 2)
                        .background(Capsule().fill(Theme.butter).overlay(Capsule().strokeBorder(Theme.edge, lineWidth: 1)))
                    }
                }
                if time != nil || row.note != nil {
                    noteLine(time: time, note: row.note)
                        .font(Theme.body(12.5, .semibold)).lineLimit(1)
                }
            }
            .frame(maxWidth: .infinity, minHeight: 96, alignment: .leading)
            CircleIconButton(systemName: "arrow.left.arrow.right", label: t("Заменить блюдо"), size: 40, fill: Theme.lemon) {
                vm.onSwap?(row.batch.id)
            }
        }
        .contentShape(Rectangle())
        .onTapGesture { Haptics.play(.tick); vm.onOpenRecipe?(row.recipe.id, row.batch.id) }
        .inkCard(radius: 18, padding: 10, shadow: 3)
        .accessibilityElement(children: .contain)
    }

    /// «25 мин · Приготовлено в пн»: время серым, пометка зелёным.
    private func noteLine(time: String?, note: String?) -> Text {
        var out = Text(time ?? "").foregroundColor(Theme.inkSoft)
        if let note {
            if time != nil { out = out + Text(" · ").foregroundColor(Theme.inkSoft) }
            out = out + Text(note).foregroundColor(Theme.leaf)
        }
        return out
    }
}
