import SwiftUI

struct PickView: View {
    @ObservedObject var vm: PickViewModel
    let header: WizardHeader

    var body: some View {
        VStack(spacing: 0) {
            HStack(alignment: .center, spacing: 0) {
                header
                CircleIconButton(systemName: "line.3.horizontal.decrease", label: t("Фильтры"), size: 44,
                                 fill: vm.hasFilters ? Theme.lemon : Theme.paper) { vm.onOpenFilters?() }
                    .padding(.trailing, Theme.gutter)
            }
            VStack(alignment: .leading, spacing: 12) {
                Text(t("Что хочется?")).font(Theme.display(26)).foregroundColor(Theme.ink)
                if vm.twoOrMore {
                    VoterBar(people: vm.people, selected: vm.voter, likes: vm.likeCount, onSelect: vm.selectVoter)
                }
            }
            .padding(.horizontal, Theme.gutter).padding(.bottom, 8)

            if vm.mode == .deck {
                DeckView(vm: vm).padding(.horizontal, Theme.gutter)
            } else {
                listView
            }
            BottomBar {
                Button(action: vm.next) {
                    HStack(spacing: 8) {
                        Text(vm.browsing ? Loc.pick("Готово", "Done", "Fertig") : t("Собрать меню"))
                        if !vm.counter.isEmpty {
                            Text(vm.counter).font(Theme.body(13, .bold)).padding(.horizontal, 8).padding(.vertical, 3)
                                .background(Capsule().fill(Color.white.opacity(0.25)))
                                .transition(.scale.combined(with: .opacity))
                        }
                    }
                    .animation(.spring(response: 0.35), value: vm.counter)
                }
                .buttonStyle(PrimaryButtonStyle())
            }
        }
        .screenBackground()
    }

    private var listView: some View {
        ScrollView {
            LazyVStack(spacing: 10) {
                let items = vm.list
                if items.isEmpty {
                    SmallText(text: t("Здесь пусто. Попробуй другой фильтр.")).padding(.top, 30)
                }
                ForEach(items) { r in
                    RecipeRow(recipe: r, planner: vm.planner, voter: vm.voter, onOpen: { vm.onOpenRecipe?(r.id) }, onVote: { vm.vote(r.id, $0) })
                }
            }
            .padding(.horizontal, Theme.gutter).padding(.vertical, 6)
        }
    }
}

/// Колода карточек: свайп вправо — хочу, влево — нет.
///
/// Как устроено (чтобы ничего не прыгало):
///  - брошенная карточка сразу уходит из стопки в слой «улетающих» (та же вьюшка, тот же id — без вспышки)
///    и летит до конца сама, со скоростью пальца, за край целиком;
///  - стопка поднимается на ступень в момент броска, плавно, от того положения, где была во время свайпа;
///  - оценка записывается, когда карточка уже за экраном, — на картинку это не влияет:
///    улетевшая карточка к этому времени уже исключена из стопки.
private struct DeckView: View {
    @ObservedObject var vm: PickViewModel

    /// Карточка, которую уже бросили: пересчёт колоды её больше не касается.
    private struct Flyer {
        let recipe: Recipe
        let like: Bool
        /// Кому показывали карточку в момент броска — ему и засчитываем.
        let person: String
        var id: String { recipe.id }
    }

    /// Что рисуем: карточки стопки и улетающие — в одном списке, чтобы брошенная оставалась той же вьюшкой.
    private struct Entry: Identifiable {
        let recipe: Recipe
        /// 0 — верхняя, 1–2 — ниже в стопке, -1 — брошенная и улетающая.
        let depth: Int
        let voter: String
        var id: String { recipe.id }
    }

    @State private var drag: CGSize = .zero
    @State private var pastThreshold = false
    @State private var flyers: [Flyer] = []
    @State private var flyOffset: [String: CGSize] = [:]
    /// Сдвиг карточки, которая возвращается по «вернуть»: прилетает с той стороны, куда улетела.
    @State private var enterX: [String: CGFloat] = [:]
    @State private var wentRight: [String: Bool] = [:]
    @State private var area = CGSize(width: 360, height: 520)

    private let threshold: CGFloat = 100
    private let maxTilt: Double = 14

    var body: some View {
        let deck = vm.deck
        let away = Set(flyers.map { $0.id })
        let shown = Array(deck.filter { !away.contains($0.id) }.prefix(3))
        let entries = makeEntries(shown)
        VStack(spacing: 12) {
            GeometryReader { g in
                ZStack(alignment: .top) {
                    if shown.isEmpty && flyers.isEmpty {
                        done.frame(width: g.size.width, height: g.size.height)
                    }
                    ForEach(entries) { e in
                        card(e, size: g.size)
                    }
                }
                .frame(width: g.size.width, height: g.size.height, alignment: .top)
                .onAppear { area = g.size }
                .onChange(of: g.size) { s in area = s }
            }
            controls(top: shown.first)
        }
        .frame(maxHeight: .infinity)
    }

    private func makeEntries(_ shown: [Recipe]) -> [Entry] {
        let voter = vm.voter
        var list: [Entry] = []
        for (i, r) in shown.enumerated() { list.append(Entry(recipe: r, depth: i, voter: voter)) }
        for f in flyers { list.append(Entry(recipe: f.recipe, depth: -1, voter: f.person)) }
        return list
    }

    /// Наклон по смещению: не больше 14°.
    private func tilt(_ x: CGFloat) -> Double { max(-maxTilt, min(maxTilt, Double(x / 16))) }

    /// За край целиком: ширина плюс то, на что выступает верхний угол при наклоне.
    private var edge: CGFloat { area.width * 1.05 + area.height * CGFloat(sin(maxTilt * .pi / 180)) + Theme.gutter }

    // Одна и та же структура вью для всех ролей (без if) — иначе SwiftUI пересоздаёт карточку при броске.
    private func card(_ e: Entry, size: CGSize) -> some View {
        let r = e.recipe
        let flying = e.depth < 0
        let isTop = e.depth == 0
        let moving = flying || isTop
        let ex = enterX[r.id] ?? 0
        // смещение: у верхней — палец (и прилёт по «вернуть»), у брошенной — её полёт
        let off: CGSize = flying ? (flyOffset[r.id] ?? .zero)
            : isTop ? CGSize(width: drag.width + ex, height: drag.height)
            : CGSize(width: ex, height: 0)
        // во время свайпа нижние карточки приподнимаются навстречу
        let progress = min(1, abs(drag.width) / threshold)
        let d: CGFloat = moving ? 0 : max(0, CGFloat(e.depth) - progress)
        let swipe: CGFloat = moving ? max(-1, min(1, off.width / threshold)) : 0
        let enter: AnyTransition = enterX[r.id] != nil ? .identity
            : .asymmetric(insertion: AnyTransition.opacity.combined(with: .scale(scale: 0.95, anchor: .bottom)).combined(with: .offset(y: 14)),
                          removal: .opacity)
        return DeckCard(recipe: r, planner: vm.planner, voter: e.voter, swipe: swipe)
            // нижние карточки выглядывают на 14/28 pt — оставляем им место, чтобы колода не наезжала на кнопки
            .frame(width: size.width, height: max(0, size.height - 34))
            .scaleEffect(1 - 0.05 * d, anchor: .bottom)
            .rotationEffect(.degrees(moving ? tilt(off.width) : 0), anchor: .bottom)
            .offset(x: off.width, y: 14 * d + (moving ? off.height * 0.25 : 0))
            .zIndex(flying ? 100 : Double(10 - e.depth))
            .transition(enter)
            .allowsHitTesting(isTop)
            .gesture(dragGesture(r))
            .onTapGesture {
                guard isTop && drag == .zero else { return }
                Haptics.play(.tick)
                vm.onOpenRecipe?(r.id)
            }
            .accessibilityAction(named: Text(t("Нравится"))) { if isTop { fly(r, like: true) } }
            .accessibilityAction(named: Text(t("Не нравится"))) { if isTop { fly(r, like: false) } }
    }

    private func dragGesture(_ r: Recipe) -> some Gesture {
        DragGesture(minimumDistance: 8)
            .onChanged { v in
                drag = v.translation
                // дотянули до порога (или вернули назад) — лёгкий щелчок: «отпускай, засчитается»
                let past = abs(v.translation.width) > threshold
                if past != pastThreshold {
                    pastThreshold = past
                    Haptics.play(.threshold)
                }
            }
            .onEnded { v in
                pastThreshold = false
                let w = v.translation.width
                // скорость пальца, pt/с: UIKit предсказывает остановку примерно через полсекунды торможения
                let velocity = (v.predictedEndTranslation.width - w) * 2
                let predicted = w + velocity * 0.25
                if abs(w) > threshold {
                    fly(r, like: w > 0, velocity: velocity)
                } else if abs(predicted) > threshold * 2.6 {
                    fly(r, like: predicted > 0, velocity: velocity)
                } else {
                    withAnimation(.spring(response: 0.4, dampingFraction: 0.7)) { drag = .zero }
                }
            }
    }

    private func fly(_ r: Recipe, like: Bool, velocity: CGFloat = 0) {
        guard !flyers.contains(where: { $0.id == r.id }) else { return }
        Haptics.play(like ? .like : .nope)
        let person = vm.voter
        let start = CGSize(width: drag.width + (enterX[r.id] ?? 0), height: drag.height)
        let dir: CGFloat = like ? 1 : -1
        let target = CGSize(width: dir * edge, height: start.height + 60)
        let speed = max(abs(velocity), 900)
        let duration = min(0.28, max(0.17, Double(abs(target.width - start.width) / speed)))
        wentRight[r.id] = like
        // карточка переходит в слой улетающих там же, где её отпустили; стопка поднимается на ступень плавно
        withAnimation(.easeOut(duration: 0.24)) {
            flyOffset[r.id] = start
            enterX[r.id] = nil
            flyers.append(Flyer(recipe: r, like: like, person: person))
            drag = .zero
        }
        // а сама она летит со скоростью пальца до конца — со следующего кадра, своей анимацией
        DispatchQueue.main.async {
            withAnimation(.linear(duration: duration)) { flyOffset[r.id] = target }
            DispatchQueue.main.asyncAfter(deadline: .now() + duration + 0.02) {
                // карточка за экраном: записываем оценку и убираем слой — стопку это не трогает
                vm.swipe(r.id, like: like, person: person)
                flyers.removeAll { $0.id == r.id }
                flyOffset[r.id] = nil
            }
        }
    }

    /// «Вернуть»: карточка прилетает с той стороны, куда улетела, сразу наверх стопки.
    private func undo() {
        guard flyers.isEmpty, let rid = vm.undoTarget else { return }
        let dir: CGFloat = wentRight[rid] == false ? -1 : 1
        withAnimation(.easeOut(duration: 0.28)) {
            enterX[rid] = dir * edge
            vm.undo()
        }
        // через кадр: карточка должна сперва появиться за краем, иначе SwiftUI сразу нарисует её на месте
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.02) {
            withAnimation(.easeOut(duration: 0.28)) { enterX[rid] = 0 }
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.3) {
                if enterX[rid] == 0 { enterX[rid] = nil }
            }
        }
    }

    private func controls(top: Recipe?) -> some View {
        HStack(spacing: 18) {
            roundButton("xmark", color: Theme.paper, fg: Theme.ink, label: t("Не нравится"), enabled: top != nil) {
                if let r = top { fly(r, like: false) }
            }
            VStack(spacing: 4) {
                Text(t("← не хочу · хочу →")).font(Theme.body(13, .semibold)).foregroundColor(Theme.inkSoft)
                // место под «вернуть» есть всегда — появляется только прозрачностью;
                // иначе при первой оценке блок становился выше и подпись над ним подпрыгивала
                Button(action: undo) {
                    Label(t("↶ вернуть").replacingOccurrences(of: "↶ ", with: ""), systemImage: "arrow.uturn.backward")
                        .font(Theme.body(13.5, .bold)).foregroundColor(Theme.cherry)
                        .padding(.horizontal, 6).padding(.vertical, 2)
                        .contentShape(Capsule())
                }
                .buttonStyle(PressableStyle())
                .opacity(vm.canUndo ? 1 : 0)
                .animation(.easeOut(duration: 0.18), value: vm.canUndo)
                .disabled(!vm.canUndo || !flyers.isEmpty)
                .accessibilityHidden(!vm.canUndo)
            }
            .frame(maxWidth: .infinity)
            roundButton("heart.fill", color: Theme.cherry, fg: .white, label: t("Нравится"), enabled: top != nil) {
                if let r = top { fly(r, like: true) }
            }
        }
        .padding(.bottom, 8)
    }

    // Отклик даёт сам бросок (.like / .nope), поэтому у кнопки свой щелчок выключен.
    private func roundButton(_ icon: String, color: Color, fg: Color, label: String, enabled: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: icon).font(.system(size: 22, weight: .heavy)).foregroundColor(fg)
                .frame(width: 58, height: 58)
                .background(Circle().fill(color).overlay(Circle().strokeBorder(Theme.edge, lineWidth: 2)))
                .background(Circle().fill(Theme.edge).offset(y: 3))
                .contentShape(Circle())
        }
        .buttonStyle(PressableStyle(haptic: false))
        .disabled(!enabled)
        .opacity(enabled ? 1 : 0.5)
        .accessibilityLabel(label)
    }

    private var done: some View {
        VStack(spacing: 10) {
            Text("🎉").font(.system(size: 44))
            Text(Txt.allRated(vm.currentVoter?.name ?? "")).font(Theme.title(20)).foregroundColor(Theme.ink).multilineTextAlignment(.center)
            Text(Txt.allRatedHint(passPhone: vm.twoOrMore)).font(Theme.body(14.5)).foregroundColor(Theme.inkSoft).multilineTextAlignment(.center)
        }
        .padding(24)
        .inkCard()
    }
}

private struct DeckCard: View {
    let recipe: Recipe
    let planner: Planner
    let voter: String
    /// Насколько дотянули: знак — направление (+ хочу, − нет), модуль — от 0 до 1.
    let swipe: CGFloat

    var body: some View {
        let like = Double(max(0, swipe))
        let nope = Double(max(0, -swipe))
        ZStack(alignment: .bottom) {
            DishImage(id: recipe.id, corner: 26)
            VStack(alignment: .leading, spacing: 6) {
                Text(recipe.name).font(Theme.title(20)).foregroundColor(Theme.ink).lineLimit(2).minimumScaleFactor(0.85)
                Text(recipe.desc).font(Theme.body(13.5)).foregroundColor(Theme.inkSoft).lineLimit(1)
                // метки переносятся на вторую строку, а не обрезаются
                FlowLayout(spacing: 6) {
                    Pill(text: recipe.isSoup ? t("Суп") : recipe.isMain ? t("Обед и ужин") : recipe.isBreakfast ? t("Завтрак") : t("Перекус"))
                    TimeTag(minutes: recipe.time)
                    Pill(text: Txt.kcal(recipe.kcal), fill: Theme.satietyColor(recipe.satiety))
                }
            }
            .padding(14)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(Theme.paper)
                .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).strokeBorder(Theme.edge, lineWidth: 2)))
            .padding(12)
        }
        // как оценили другие; при свайпе плашки уступают место штампу
        .overlay(alignment: .topLeading) { others.padding(14).opacity(1 - max(like, nope)) }
        .overlay(alignment: .topLeading) { stamp(t("ХОЧУ"), Theme.leaf, -14).opacity(like).padding(22) }
        .overlay(alignment: .topTrailing) { stamp(t("НЕТ"), Theme.cherry, 14).opacity(nope).padding(22) }
        .overlay(RoundedRectangle(cornerRadius: 26, style: .continuous).strokeBorder(Theme.edge, lineWidth: 2.5))
        .background(RoundedRectangle(cornerRadius: 26, style: .continuous).fill(Theme.paper))
        .background(RoundedRectangle(cornerRadius: 26, style: .continuous).fill(Theme.edge).offset(y: 5))
        .accessibilityElement(children: .combine)
    }

    @ViewBuilder private var others: some View {
        let list = planner.people.enumerated().filter { $0.element.id != voter && planner.vote($0.element.id, recipe.id) != 0 }
        if !list.isEmpty {
            VStack(alignment: .leading, spacing: 6) {
                ForEach(list, id: \.element.id) { _, p in
                    let yes = planner.vote(p.id, recipe.id) == 1
                    Text(Txt.wants(p.name, yes)).font(Theme.body(13, .bold)).foregroundColor(Theme.ink)
                        .padding(.horizontal, 10).padding(.vertical, 5)
                        .background(Capsule().fill(yes ? Theme.pink : Theme.paper).overlay(Capsule().strokeBorder(Theme.edge, lineWidth: 1.5)))
                }
            }
        }
    }

    private func stamp(_ s: String, _ c: Color, _ angle: Double) -> some View {
        Text(s).font(Theme.display(30)).foregroundColor(c)
            .padding(.horizontal, 12).padding(.vertical, 4)
            .background(RoundedRectangle(cornerRadius: 10).fill(Theme.paper.opacity(0.85)))
            .overlay(RoundedRectangle(cornerRadius: 10).strokeBorder(c, lineWidth: 4))
            .rotationEffect(.degrees(angle))
    }
}

/// Шторка фильтров выбора блюд.
struct PickFiltersView: View {
    @ObservedObject var vm: PickViewModel
    let onDone: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                Text(t("Фильтры")).font(Theme.display(24)).foregroundColor(Theme.ink).padding(.top, 18)
                SectionLabel(text: t("Что показывать"))
                FlowLayout {
                    ForEach(RecipeFilter.allCases.filter { vm.twoOrMore || $0 != .match }, id: \.self) { f in
                        Chip(title: f.title, selected: vm.filter == f) { vm.filter = f }
                    }
                }
                SectionLabel(text: t("Сытность"))
                FlowLayout {
                    ForEach([Satiety.light, .mid, .heavy], id: \.self) { s in
                        Chip(title: s.title, selected: vm.satiety == s) { vm.satiety = vm.satiety == s ? nil : s }
                    }
                }
                SectionLabel(text: t("Вид"))
                Segmented(options: [(PickViewModel.Mode.deck, t("Карточками")), (.list, t("Списком"))], selection: vm.mode) { vm.mode = $0 }
                Button(t("Готово"), action: onDone).buttonStyle(PrimaryButtonStyle()).padding(.top, 6)
            }
            .padding(.horizontal, Theme.gutter).padding(.bottom, 20)
        }
        .screenBackground()
    }
}
