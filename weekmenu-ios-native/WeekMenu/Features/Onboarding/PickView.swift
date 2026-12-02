import SwiftUI

struct PickView: View {
    @ObservedObject var vm: PickViewModel
    let header: WizardHeader

    var body: some View {
        VStack(spacing: 0) {
            HStack(alignment: .center) {
                header
                Button(action: { vm.onOpenFilters?() }) {
                    Image(systemName: "line.3.horizontal.decrease")
                        .font(.system(size: 17, weight: .heavy)).foregroundColor(Theme.ink)
                        .frame(width: 44, height: 44)
                        .background(Circle().fill(vm.hasFilters ? Theme.lemon : Theme.paper).overlay(Circle().stroke(Theme.ink, lineWidth: 2)))
                }
                .buttonStyle(PressableStyle())
                .padding(.trailing, Theme.gutter)
                .accessibilityLabel(t("Фильтры"))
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
private struct DeckView: View {
    @ObservedObject var vm: PickViewModel
    @State private var drag: CGSize = .zero
    @State private var flying: String?

    var body: some View {
        let deck = vm.deck
        let top = Array(deck.prefix(3))
        VStack(spacing: 12) {
            GeometryReader { g in
                ZStack(alignment: .top) {
                    if top.isEmpty {
                        done.frame(width: g.size.width, height: g.size.height)
                    }
                    ForEach(Array(top.enumerated().reversed()), id: \.element.id) { i, r in
                        card(r, depth: i, size: g.size)
                    }
                }
            }
            controls(topId: top.first?.id)
        }
        .frame(maxHeight: .infinity)
    }

    private func card(_ r: Recipe, depth: Int, size: CGSize) -> some View {
        let isTop = depth == 0
        // смещение — только у карточки, которую тянут или которая улетает: новая верхняя не получает чужое смещение
        let moving = r.id == (flying ?? vm.deck.first?.id)
        let dx = isTop && moving ? drag.width : 0
        let progress = min(1, abs(dx) / 110)
        return DeckCard(recipe: r, planner: vm.planner, voter: vm.voter, likeOpacity: isTop && dx > 0 ? progress : 0, nopeOpacity: isTop && dx < 0 ? progress : 0)
            // нижние карточки выглядывают на 14/28 pt — оставляем им место, чтобы колода не наезжала на кнопки
            .frame(width: size.width, height: max(0, size.height - 34))
            .scaleEffect(scale(isTop: isTop, depth: depth))
            .offset(x: dx, y: offsetY(isTop: isTop, depth: depth))
            .rotationEffect(.degrees(Double(dx / 16)), anchor: .bottom)
            .opacity(depth > 2 ? 0 : 1)
            .zIndex(Double(10 - depth))
            // улетевшая карточка исчезает сразу (она уже за краем), новая в конце стопки — проявляется
            .transition(.asymmetric(insertion: .opacity.combined(with: .scale(scale: 0.92)), removal: .identity))
            .allowsHitTesting(isTop && flying == nil)
            .gesture(dragGesture(r.id, width: size.width))
            .onTapGesture { if isTop && drag == .zero { vm.onOpenRecipe?(r.id) } }
            .animation(.spring(response: 0.45, dampingFraction: 0.75), value: vm.deck.first?.id)
            .accessibilityAction(named: Text(t("Нравится"))) { fly(r.id, like: true, width: size.width) }
            .accessibilityAction(named: Text(t("Не нравится"))) { fly(r.id, like: false, width: size.width) }
    }

    private var progressFromDrag: CGFloat { min(1, abs(drag.width) / 110) }
    private func scale(isTop: Bool, depth: Int) -> CGFloat {
        if isTop { return 1 }
        if depth == 1 { return 0.95 + 0.05 * progressFromDrag }
        return 0.9
    }
    private func offsetY(isTop: Bool, depth: Int) -> CGFloat {
        if isTop { return drag.height * 0.25 }
        return CGFloat(depth) * 14
    }

    private func dragGesture(_ id: String, width: CGFloat) -> some Gesture {
        DragGesture(minimumDistance: 8)
            .onChanged { v in drag = v.translation }
            .onEnded { v in
                let predicted = v.predictedEndTranslation.width
                if abs(v.translation.width) > 100 || abs(predicted) > 260 {
                    fly(id, like: (abs(v.translation.width) > 100 ? v.translation.width : predicted) > 0, width: width)
                } else {
                    withAnimation(.spring(response: 0.4, dampingFraction: 0.6)) { drag = .zero }
                }
            }
    }

    private func fly(_ id: String, like: Bool, width: CGFloat) {
        guard flying == nil else { return }
        flying = id
        if like { Haptics.bump() } else { Haptics.tap() }
        let dir: CGFloat = like ? 1 : -1
        let target = CGSize(width: dir * (width + 200), height: drag.height + 40)
        withAnimation(.easeIn(duration: 0.25)) { drag = target }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.25) {
            vm.swipe(id, like: like)
            drag = .zero
            flying = nil
        }
    }

    private func controls(topId: String?) -> some View {
        HStack(spacing: 18) {
            roundButton("xmark", color: Theme.paper, fg: Theme.ink, label: t("Не нравится")) { if let id = topId { fly(id, like: false, width: 400) } }
                .disabled(topId == nil)
            VStack(spacing: 4) {
                Text(t("← не хочу · хочу →")).font(Theme.body(13, .semibold)).foregroundColor(Theme.inkSoft)
                if vm.canUndo {
                    Button { withAnimation(.spring()) { vm.undo() } } label: {
                        Label(t("↶ вернуть").replacingOccurrences(of: "↶ ", with: ""), systemImage: "arrow.uturn.backward")
                            .font(Theme.body(13.5, .bold)).foregroundColor(Theme.cherry)
                    }
                    .buttonStyle(.plain)
                    .transition(.opacity)
                }
            }
            .frame(maxWidth: .infinity)
            roundButton("heart.fill", color: Theme.cherry, fg: .white, label: t("Нравится")) { if let id = topId { fly(id, like: true, width: 400) } }
                .disabled(topId == nil)
        }
        .padding(.bottom, 8)
    }

    private func roundButton(_ icon: String, color: Color, fg: Color, label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: icon).font(.system(size: 22, weight: .heavy)).foregroundColor(fg)
                .frame(width: 58, height: 58)
                .background(Circle().fill(color).overlay(Circle().stroke(Theme.ink, lineWidth: 2)))
                .background(Circle().fill(Theme.ink).offset(y: 3))
        }
        .buttonStyle(PressableStyle())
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
    let likeOpacity: Double
    let nopeOpacity: Double

    var body: some View {
        ZStack(alignment: .bottom) {
            DishImage(id: recipe.id, corner: 26)
            VStack(alignment: .leading, spacing: 6) {
                Text(recipe.name).font(Theme.title(20)).foregroundColor(Theme.ink).lineLimit(2).minimumScaleFactor(0.85)
                Text(recipe.desc).font(Theme.body(13.5)).foregroundColor(Theme.inkSoft).lineLimit(1)
                HStack(spacing: 6) {
                    Pill(text: recipe.isSoup ? t("Суп") : recipe.isMain ? t("Обед и ужин") : recipe.isBreakfast ? t("Завтрак") : t("Перекус"))
                    TimeTag(minutes: recipe.time)
                    Pill(text: Txt.kcal(recipe.kcal), fill: Theme.satietyColor(recipe.satiety))
                }
            }
            .padding(14)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(Theme.paper).overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).stroke(Theme.ink, lineWidth: 2)))
            .padding(12)
        }
        .overlay(alignment: .topLeading) { others.padding(14).opacity(1 - max(likeOpacity, nopeOpacity)) }
        .overlay(alignment: .topLeading) { stamp(t("ХОЧУ"), Theme.leaf, -14).opacity(likeOpacity).padding(22) }
        .overlay(alignment: .topTrailing) { stamp(t("НЕТ"), Theme.cherry, 14).opacity(nopeOpacity).padding(22) }
        .overlay(RoundedRectangle(cornerRadius: 26, style: .continuous).stroke(Theme.ink, lineWidth: 2.5))
        .background(RoundedRectangle(cornerRadius: 26, style: .continuous).fill(Theme.ink).offset(y: 5))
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
                        .background(Capsule().fill(yes ? Theme.pink : Theme.paper).overlay(Capsule().stroke(Theme.ink, lineWidth: 1.5)))
                }
            }
        }
    }

    private func stamp(_ s: String, _ c: Color, _ angle: Double) -> some View {
        Text(s).font(Theme.display(30)).foregroundColor(c)
            .padding(.horizontal, 12).padding(.vertical, 4)
            .overlay(RoundedRectangle(cornerRadius: 10).stroke(c, lineWidth: 4))
            .background(RoundedRectangle(cornerRadius: 10).fill(Theme.paper.opacity(0.85)))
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
