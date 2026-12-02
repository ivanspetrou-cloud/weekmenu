import SwiftUI

final class GoalsViewModel: StoreViewModel {
    let onNext: () -> Void
    init(env: AppEnvironment, onNext: @escaping () -> Void) {
        self.onNext = onNext
        super.init(env: env)
    }

    var people: [Person] { state.people }

    func setGoal(_ i: Int, _ g: String) { update { s in if s.people.indices.contains(i) { s.people[i].goal = g } } }

    /// Подсказка под целями: белок, темп и предупреждения.
    func note(_ p: Person) -> (info: String, warning: String?)? {
        guard let c = Planner.calc(p) else { return nil }
        var info = Txt.proteinGoal(c.protein)
        if c.perWeek > 0.05 { info += " " + Txt.pace((c.perWeek * 10).rounded() / 10) }
        var warn: String?
        if c.minor { warn = t("До 18 лет — только «Баланс»: организм ещё растёт, дефицит калорий не нужен.") }
        else if c.bmi < 18.5 && p.goal != "balance" { warn = t("Индекс массы тела ниже нормы, худеть не стоит. Лучше выбрать «Баланс».") }
        else if p.goal == "intense" { warn = t("Интенсивный режим лучше держать не дольше 4–6 недель, потом перейти на «Похудение».") }
        return (info, warn)
    }
}

struct GoalsView: View {
    @ObservedObject var vm: GoalsViewModel
    let header: WizardHeader

    var body: some View {
        VStack(spacing: 0) {
            header
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    ScreenTitle(title: t("Какая цель у каждого?"), subtitle: t("От режима зависит калораж и то, какие блюда попадут в меню чаще."))
                    ForEach(Array(vm.people.enumerated()), id: \.element.id) { i, p in
                        card(i, p)
                    }
                }
                .padding(.horizontal, Theme.gutter).padding(.vertical, 12)
            }
            BottomBar { Button(t("Дальше: кухня"), action: vm.onNext).buttonStyle(PrimaryButtonStyle()) }
        }
        .screenBackground()
    }

    private func card(_ i: Int, _ p: Person) -> some View {
        let c0 = Planner.calc(p)
        return VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 10) {
                Avatar(name: p.name, index: i)
                Text(p.name).font(Theme.title(19)).foregroundColor(Theme.ink)
            }
            ForEach(Goal.all, id: \.id) { g in
                let c = Planner.calc(p, goal: g.id)
                OptionRow(title: g.title, subtitle: g.hint, selected: p.goal == g.id, disabled: (c0?.minor ?? false) && g.id != "balance",
                          action: { withAnimation(.spring(response: 0.35)) { vm.setGoal(i, g.id) } },
                          trailing: {
                              // на выбранной (подсвеченной) карточке — цвета текста выбранного
                              VStack(alignment: .trailing, spacing: 0) {
                                  Text(c.map { Loc.nf($0.kcal) } ?? "—").font(Theme.body(17, .heavy)).foregroundColor(Theme.fg(p.goal == g.id))
                                  Text(Loc.pick("ккал", "kcal", "kcal")).font(Theme.small).foregroundColor(Theme.fgSoft(p.goal == g.id))
                              }
                          })
            }
            if let n = vm.note(p) {
                SmallText(text: n.info)
                if let w = n.warning { Note(text: w) }
            }
        }
        .inkCard()
    }
}
