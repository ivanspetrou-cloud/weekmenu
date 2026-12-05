import SwiftUI

/// Фильтры списка рецептов (общие для выбора блюд и вкладки «Рецепты»).
enum RecipeFilter: String, CaseIterable {
    case all, b, main, soup, s, match, mine

    var title: String {
        t(["all": "Все", "b": "Завтраки", "main": "Обеды и ужины", "soup": "Супы", "s": "Перекусы", "match": "Совпадения", "mine": "Мои ♥"][rawValue]!)
    }

    static func apply(_ list: [Recipe], filter f: RecipeFilter, satiety: Satiety?, query: String, voter: String?, planner pl: Planner) -> [Recipe] {
        let q = query.trimmingCharacters(in: .whitespaces).lowercased()
        return list.filter { r in
            let byKind: Bool
            switch f {
            case .all: byKind = true
            case .b: byKind = r.isBreakfast
            case .main: byKind = r.isMain && !r.isSoup
            case .soup: byKind = r.isSoup
            case .s: byKind = r.isSnack
            case .match: byKind = pl.isMatch(r)
            case .mine: byKind = voter.map { pl.vote($0, r.id) == 1 } ?? false
            }
            return byKind && (satiety == nil || r.satiety == satiety) && (q.isEmpty || r.name.lowercased().contains(q))
        }
    }
}

/// Кто сейчас ставит оценки (для двоих и больше).
/// Как у сегментов: плашка выбранного переезжает к новому человеку.
struct VoterBar: View {
    let people: [Person]
    let selected: String
    /// Числа, а не функция: SwiftUI сравнивает поля вида, и с одной лишь функцией
    /// счётчики не перерисовывались после лайка.
    let counts: [String: Int]
    let onSelect: (String) -> Void
    @Namespace private var pill

    init(people: [Person], selected: String, likes: (String) -> Int, onSelect: @escaping (String) -> Void) {
        self.people = people
        self.selected = selected
        var c: [String: Int] = [:]
        for p in people { c[p.id] = likes(p.id) }
        self.counts = c
        self.onSelect = onSelect
    }

    var body: some View {
        HStack(spacing: 4) {
            ForEach(Array(people.enumerated()), id: \.element.id) { i, p in
                let on = p.id == selected
                Button {
                    if !on { Haptics.play(.tick) }
                    withAnimation(.spring(response: 0.32, dampingFraction: 0.82)) { onSelect(p.id) }
                } label: {
                    HStack(spacing: 6) {
                        Avatar(name: p.name, index: i, size: 26)
                        Text(p.name).font(Theme.body(14.5, .bold)).lineLimit(1)
                        Text("♥ \(counts[p.id] ?? 0)").contentTransition(.numericText()).font(Theme.body(12, .semibold)).opacity(0.75)
                    }
                    .foregroundColor(on ? Theme.onInk : Theme.ink)
                    .padding(.vertical, 6).padding(.horizontal, 8)
                    .frame(maxWidth: .infinity)
                    .background {
                        if on { Capsule().fill(Theme.ink).matchedGeometryEffect(id: "pill", in: pill) }
                    }
                    .contentShape(Capsule())
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(on ? .isSelected : [])
            }
        }
        .padding(4)
        .background(Capsule().fill(Theme.paper).overlay(Capsule().strokeBorder(Theme.edge, lineWidth: 2)))
        .animation(.spring(response: 0.32, dampingFraction: 0.82), value: selected)
        .accessibilityLabel(t("Кто сейчас выбирает"))
    }
}

/// Строка рецепта с оценкой текущего человека.
struct RecipeRow: View {
    let recipe: Recipe
    let planner: Planner
    let voter: String?
    var showVotes = true
    let onOpen: () -> Void
    let onVote: (Int) -> Void

    var body: some View {
        let v = voter.map { planner.vote($0, recipe.id) } ?? 0
        HStack(spacing: 12) {
            DishImage(id: recipe.id, corner: 14).frame(width: 74, height: 74)
                .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(Theme.edge, lineWidth: 1.5))
            // одна высота у всех карточек: название до 2 строк, строка с калориями и временем, строка пометок
            VStack(alignment: .leading, spacing: 6) {
                Text(recipe.name).font(Theme.body(15.5, .bold)).foregroundColor(Theme.ink).lineLimit(2).multilineTextAlignment(.leading)
                HStack(spacing: 5) {
                    Pill(text: Txt.kcal(recipe.kcal), fill: Theme.satietyColor(recipe.satiety))
                    TimeTag(minutes: recipe.time)
                    // рецепт из Pro в бесплатной версии
                    if !planner.pro && !planner.catalog.isFree(recipe) { Pill(text: "Pro", fill: Theme.lilac, icon: "lock.fill") }
                }
                marks
            }
            .frame(maxWidth: .infinity, minHeight: 96, alignment: .leading)
            if showVotes && voter != nil {
                VStack(spacing: 8) {
                    VoteButton(kind: .like, on: v == 1) { onVote(v == 1 ? 0 : 1) }
                    VoteButton(kind: .nope, on: v == -1) { onVote(v == -1 ? 0 : -1) }
                }
            }
        }
        .contentShape(Rectangle())
        .onTapGesture {
            Haptics.play(.tick)
            onOpen()
        }
        .inkCard(radius: 18, padding: 10, shadow: 3)
        .opacity(v == -1 ? 0.6 : 1)
        .accessibilityElement(children: .contain)
        .accessibilityAddTraits(.isButton)
    }

    /// Пометки одной строкой: совпадение, кто не ест, как оценили другие.
    @ViewBuilder private var marks: some View {
        let match = planner.people.count > 1 && planner.isMatch(recipe)
        let cant = planner.whoCant(recipe)
        let showCant = !cant.isEmpty && cant.count < planner.people.count
        let others = planner.people.enumerated().filter { !match && $0.element.id != voter && planner.vote($0.element.id, recipe.id) != 0 }
        if match || showCant || !others.isEmpty {
            HStack(spacing: 8) {
                if match {
                    Text("♥ " + Loc.pick("совпадение", "match", "Treffer")).font(Theme.body(12.5, .bold)).foregroundColor(Theme.cherry).lineLimit(1)
                } else if showCant {
                    Text(Txt.doesntEat(cant.map(\.name))).font(Theme.body(12.5, .bold)).foregroundColor(Theme.cherry).lineLimit(1)
                }
                ForEach(others, id: \.element.id) { i, p in
                    let yes = planner.vote(p.id, recipe.id) == 1
                    HStack(spacing: 3) {
                        Avatar(name: p.name, index: i, size: 18)
                        Text(yes ? "♥" : Loc.pick("нет", "no", "nein")).font(Theme.body(12, .bold)).foregroundColor(yes ? Theme.cherry : Theme.inkSoft)
                    }
                    .accessibilityElement(children: .ignore)
                    .accessibilityLabel(Txt.wants(p.name, yes))
                }
            }
        }
    }
}

struct VoteButton: View {
    enum Kind { case like, nope }
    let kind: Kind
    let on: Bool
    let action: () -> Void
    @State private var bump = false

    var body: some View {
        Button {
            // сняли оценку — «выкл», поставили — как бросок карточки в колоде
            Haptics.play(on ? .off : kind == .like ? .like : .nope)
            withAnimation(.spring(response: 0.18, dampingFraction: 0.5)) { bump = true }
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.14) {
                withAnimation(.spring(response: 0.3, dampingFraction: 0.45)) { bump = false }
            }
            action()
        } label: {
            Image(systemName: kind == .like ? (on ? "heart.fill" : "heart") : "xmark")
                .font(.system(size: 16, weight: .heavy))
                .foregroundColor(on ? .white : (kind == .like ? Theme.cherry : Theme.ink))
                .frame(width: 38, height: 38)
                .background(Circle().fill(on ? (kind == .like ? Theme.cherry : Theme.edge) : Theme.paper))
                .overlay(Circle().strokeBorder(Theme.edge, lineWidth: 2))
                .contentShape(Circle())
                .scaleEffect(bump ? 1.25 : 1)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(kind == .like ? t("Нравится") : t("Не нравится"))
        .accessibilityAddTraits(on ? .isSelected : [])
    }
}
