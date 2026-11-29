import SwiftUI

final class CookingViewModel: StoreViewModel {
    var onOpenRecipe: ((String, Int?) -> Void)?

    struct Item: Identifiable {
        let batch: Batch
        let recipe: Recipe
        let line: String
        var id: Int { batch.id }
    }
    struct Session: Identifiable {
        let day: Int
        let title: String
        let duration: String
        let items: [Item]
        let advice: String?
        var id: Int { day }
    }

    var sessions: [Session] {
        guard let plan = state.plan else { return [] }
        let pl = planner
        var byDay: [Int: [Batch]] = [:]
        for b in plan.batches {
            guard !b.eat.isEmpty, let r = catalog[b.rid], !r.isTakeaway else { continue }
            byDay[b.cookDay, default: []].append(b)
        }
        return byDay.keys.sorted().map { d in
            let list = byDay[d]!.sorted { (Slot.allCases.firstIndex(of: $0.slot) ?? 0) < (Slot.allCases.firstIndex(of: $1.slot) ?? 0) }
            let times = list.map { catalog[$0.rid]?.time ?? 0 }.sorted(by: >)
            let est = Int((Double(times.first ?? 0) + times.dropFirst().reduce(0.0) { $0 + Double($1) * 0.45 }).rounded())
            let big = list.contains { $0.eat.count > 2 }
            let date = DateUtil.date(start: plan.start, plus: d)
            let items: [Item] = list.compactMap { b in
                guard let r = catalog[b.rid] else { return nil }
                let ppl = pl.peopleOf(b)
                let when = b.eat.map { "\($0.s.lower) \(Loc.weekdayShort(DateUtil.date(start: plan.start, plus: $0.d)).lowercased())" }.joined(separator: ", ")
                let forWho = ppl.count < state.people.count ? ppl.map(\.name).joined(separator: ", ") : nil
                return Item(batch: b, recipe: r, line: Txt.cookLine(servings: pl.servings(b), forWho: forWho, time: r.time, when: when))
            }
            return Session(day: d, title: Txt.sessionTitle(date, prep: big), duration: "≈ " + Txt.hoursMinutes(est), items: items,
                           advice: big ? Txt.prepAdvice(reheat: StepRenderer.reheat(kitchen: state.kitchen)) : nil)
        }
    }
}

struct CookingView: View {
    @ObservedObject var vm: CookingViewModel

    var body: some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 14) {
                SmallText(text: t("Когда и что готовить, на сколько порций. Нажми на блюдо — откроется рецепт с уже пересчитанными граммами."))
                ForEach(vm.sessions) { s in
                    VStack(alignment: .leading, spacing: 10) {
                        HStack(alignment: .firstTextBaseline) {
                            Text(s.title).font(Theme.title(18)).foregroundColor(Theme.ink)
                            Spacer()
                            Text(s.duration).font(Theme.body(13.5, .semibold)).foregroundColor(Theme.inkSoft)
                        }
                        ForEach(s.items) { item in
                            Button { vm.onOpenRecipe?(item.recipe.id, item.batch.id) } label: {
                                HStack(spacing: 12) {
                                    DishImage(id: item.recipe.id, corner: 12).frame(width: 56, height: 56)
                                        .overlay(RoundedRectangle(cornerRadius: 12).stroke(Theme.ink, lineWidth: 1.5))
                                    VStack(alignment: .leading, spacing: 3) {
                                        Text(item.recipe.name).font(Theme.body(15, .bold)).foregroundColor(Theme.ink).multilineTextAlignment(.leading)
                                        Text(item.line).font(Theme.body(12.5)).foregroundColor(Theme.inkSoft).multilineTextAlignment(.leading)
                                    }
                                    Spacer(minLength: 0)
                                    Image(systemName: "chevron.right").font(.system(size: 13, weight: .bold)).foregroundColor(Theme.inkSoft)
                                }
                                .contentShape(Rectangle())
                            }
                            .buttonStyle(PressableStyle())
                        }
                        if let a = s.advice { SmallText(text: a) }
                    }
                    .inkCard()
                }
            }
            .padding(.horizontal, Theme.gutter).padding(.vertical, 10)
        }
        .screenBackground()
    }
}
