import SwiftUI

/// Замена блюда в меню на похожее по калориям и БЖУ.
final class SwapViewModel: StoreViewModel {
    let batchId: Int
    var onClose: (() -> Void)?

    init(env: AppEnvironment, batchId: Int) {
        self.batchId = batchId
        super.init(env: env)
    }

    var batch: Batch? {
        guard let plan = state.plan, plan.batches.indices.contains(batchId) else { return nil }
        return plan.batches[batchId]
    }
    var current: Recipe? { batch.flatMap { catalog[$0.rid] } }

    var nowLine: String {
        guard let b = batch else { return "" }
        let ppl = planner.peopleOf(b)
        return Txt.swapNow(meals: b.eat.count, forWho: ppl.count < state.people.count ? ppl.map(\.name).joined(separator: ", ") : nil)
    }

    /// Ближе всего по калориям и БЖУ; совпадения и то, что нравится, — чуть выше; повторы в плане — ниже.
    var alternatives: [Recipe] {
        guard let b = batch, let cur = current, let plan = state.plan else { return [] }
        let pl = planner
        let ppl = pl.peopleOf(b)
        let minKeeps = b.eat.count - (state.prefs.style == "leftovers" ? 1 : 0)
        let av = pl.available().filter { r in
            r.id != b.rid
                && (b.slot == .b ? r.isBreakfast : b.slot == .s ? r.isSnack : r.isMain)
                && (b.eat.count < 2 || r.keeps >= minKeeps)
                && ppl.allSatisfy { pl.okEat(r, $0) }
        }
        func d(_ a: Int, _ c: Int, _ floor: Double) -> Double { abs(Double(a - c)) / max(floor, Double(c)) }
        func dist(_ r: Recipe) -> Double {
            let macros: Double = d(r.kcal, cur.kcal, 150) * 3 + d(r.p, cur.p, 10) + d(r.f, cur.f, 8) * 0.6 + d(r.c, cur.c, 15) * 0.6
            let liked: Double = pl.isMatch(r) ? 0.35 : (pl.likers(r).isEmpty ? 0 : 0.15)
            let repeats: Double = Double(plan.batches.filter { $0.rid == r.id }.count) * 0.3
            return macros - liked + repeats
        }
        var scored: [(Recipe, Double)] = []
        for r in av { scored.append((r, dist(r))) }
        scored.sort { (a: (Recipe, Double), b: (Recipe, Double)) -> Bool in a.1 < b.1 }
        return scored.prefix(12).map { (x: (Recipe, Double)) -> Recipe in x.0 }
    }

    func isMatch(_ r: Recipe) -> Bool { state.people.count > 1 && planner.isMatch(r) }

    func pick(_ r: Recipe) {
        update { s in
            guard var plan = s.plan, plan.batches.indices.contains(batchId) else { return }
            plan.batches[batchId].rid = r.id
            s.plan = plan
            s.checked = s.checked.filter { $0.key.hasPrefix("x:") }
        }
        onClose?()
        toast(t("Заменено. Список покупок обновлён."))
    }
}

struct SwapView: View {
    @ObservedObject var vm: SwapViewModel

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                HStack {
                    Text(t("Чем заменить?")).font(Theme.display(24)).foregroundColor(Theme.ink)
                    Spacer()
                    Button { vm.onClose?() } label: {
                        Image(systemName: "xmark").font(.system(size: 14, weight: .heavy)).foregroundColor(Theme.ink)
                            .frame(width: 38, height: 38).background(Circle().fill(Theme.paper).overlay(Circle().stroke(Theme.ink, lineWidth: 2)))
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(t("Закрыть"))
                }
                .padding(.top, 20)
                SmallText(text: t("Похожие по калориям и БЖУ — сверху. Цифры на 1 базовую порцию, порции каждому пересчитаются сами."))
                if let cur = vm.current {
                    row(cur, cur: cur, header: vm.nowLine).inkCard(fill: Theme.lemon.opacity(0.45), radius: 18, padding: 10, shadow: 3)
                    let alts = vm.alternatives
                    if alts.isEmpty { Note(text: t("Подходящих замен нет — попробуй ослабить фильтры в настройках.")) }
                    ForEach(Array(alts.enumerated()), id: \.element.id) { i, r in
                        Button { vm.pick(r) } label: { row(r, cur: cur, header: nil).inkCard(radius: 18, padding: 10, shadow: 3) }
                            .buttonStyle(PressableStyle())
                            .transition(.opacity)
                            .animation(.spring(response: 0.4).delay(Double(i) * 0.03), value: alts.count)
                    }
                }
            }
            .padding(.horizontal, Theme.gutter).padding(.bottom, 24)
        }
        .screenBackground()
    }

    private func row(_ r: Recipe, cur: Recipe, header: String?) -> some View {
        HStack(spacing: 12) {
            DishImage(id: r.id, corner: 12).frame(width: 64, height: 64).overlay(RoundedRectangle(cornerRadius: 12).stroke(Theme.ink, lineWidth: 1.5))
            VStack(alignment: .leading, spacing: 4) {
                if let header { Text(header).font(Theme.body(12, .bold)).foregroundColor(Theme.inkSoft) }
                Text(r.name).font(Theme.body(15, .bold)).foregroundColor(Theme.ink).multilineTextAlignment(.leading).lineLimit(2)
                HStack(spacing: 8) {
                    value(Txt.kcal(r.kcal), r.kcal - cur.kcal, header == nil)
                    value(t("Б") + " \(r.p)", r.p - cur.p, header == nil)
                    value(t("Ж") + " \(r.f)", r.f - cur.f, header == nil)
                    value(t("У") + " \(r.c)", r.c - cur.c, header == nil)
                }
                if header == nil {
                    HStack(spacing: 5) {
                        TimeTag(minutes: r.time)
                        if vm.isMatch(r) { Pill(text: "♥ " + Loc.pick("совпадение", "match", "Treffer"), fill: Theme.pink) }
                    }
                }
            }
            Spacer(minLength: 0)
        }
    }

    private func value(_ text: String, _ delta: Int, _ show: Bool) -> some View {
        HStack(spacing: 2) {
            Text(text).font(Theme.body(12.5, .semibold)).foregroundColor(Theme.ink)
            if show && delta != 0 {
                Text((delta > 0 ? "+" : "−") + "\(abs(delta))").font(Theme.body(11, .bold)).foregroundColor(delta > 0 ? Theme.cherry : Theme.leaf)
            }
        }
    }
}
