import SwiftUI

/// Номер шага в кружке; во время таймера вокруг него заполняется красное кольцо.
struct StepNumber: View {
    let n: Int
    let done: Bool
    let progress: Double

    var body: some View {
        ZStack {
            if progress > 0 && !done {
                Circle().stroke(Theme.ink.opacity(0.12), lineWidth: 3)
                Circle().trim(from: 0, to: progress).stroke(Theme.cherry, style: StrokeStyle(lineWidth: 3, lineCap: .round))
                    .rotationEffect(.degrees(-90))
                    .animation(.linear(duration: 0.5), value: progress)
            }
            Circle().fill(done ? Theme.leaf : Theme.ink).padding(4)
            if done {
                Image(systemName: "checkmark").font(.system(size: 12, weight: .black)).foregroundColor(Theme.onLeaf)
            } else {
                Text("\(n)").font(Theme.body(13, .heavy)).foregroundColor(Theme.onInk)
            }
        }
        .frame(width: 34, height: 34)
        .animation(.spring(response: 0.35, dampingFraction: 0.7), value: done)
        .accessibilityHidden(true)
    }
}

extension View {
    /// Значок слева от текста — центром на середину строчных букв первой строки
    /// (базовая линия минус половина высоты строчных), а не «на глаз» отступом сверху.
    /// Ставится на значок внутри HStack(alignment: .firstTextBaseline).
    func leadOnFirstLine(_ textSize: CGFloat) -> some View {
        alignmentGuide(.firstTextBaseline) { d in d.height / 2 + textSize * 0.265 }
    }
}

/// Строка «значок + текст»: значок стоит напротив первой строки текста.
struct LeadRow<Lead: View, Content: View>: View {
    let size: CGFloat
    var gap: CGFloat = 8
    @ViewBuilder let lead: () -> Lead
    @ViewBuilder let content: () -> Content

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: gap) {
            lead().leadOnFirstLine(size)
            content().frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

/// Текст с выделенными количествами: «залей **200 мл** воды».
struct RichText: View {
    let rendered: DetailRenderer.Rendered
    var size: CGFloat = 15.5
    var color: Color = Theme.ink

    var body: some View {
        rendered.segments.reduce(Text("")) { acc, s in
            acc + (s.amount
                   ? Text(s.text).font(Theme.body(size, .heavy)).foregroundColor(Theme.cherry)
                   : Text(s.text).font(Theme.body(size)).foregroundColor(color))
        }
        .fixedSize(horizontal: false, vertical: true)
        .multilineTextAlignment(.leading)
    }
}

/// Кнопка таймера шага: «Таймер 5 мин» / «4:59» со стопом. Общая для рецепта и пошагового режима.
struct StepTimerButton: View {
    @ObservedObject var timers: StepTimers
    let index: Int
    let minutes: Int
    var big = false
    let toggle: () -> Void

    var body: some View {
        let running = timers.isRunning(index)
        return Button { withAnimation(.spring(response: 0.3)) { toggle() } } label: {
            HStack(spacing: 5) {
                Image(systemName: running ? "stop.fill" : "timer").font(.system(size: big ? 13 : 11, weight: .bold))
                Text(timers.remaining(index) ?? Loc.pick("Таймер \(Txt.minutes(minutes))", "Timer \(Txt.minutes(minutes))", "Timer \(Txt.minutes(minutes))"))
                    .font(Theme.body(big ? 14.5 : 12.5, .bold)).monospacedDigit()
            }
            .foregroundColor(Theme.ink)
            .padding(.horizontal, big ? 12 : 10).padding(.vertical, big ? 6 : 4)
            .background(Capsule().fill(running ? Theme.lemon : Theme.sky))
            .overlay(Capsule().strokeBorder(Theme.edge, lineWidth: 1.5))
        }
        .buttonStyle(PressableStyle(haptic: false))  // отклик — сам запуск или остановка таймера
        .accessibilityLabel(running ? Loc.pick("Остановить таймер", "Stop timer", "Timer stoppen") : Loc.pick("Запустить таймер", "Start timer", "Timer starten"))
    }
}

/// Режим «Подробно»: подготовка, шаги с подшагами, огнём, признаками готовности и таймерами.
struct DetailedSteps: View {
    @ObservedObject var vm: RecipeDetailViewModel
    @ObservedObject var timers: StepTimers
    let detail: RecipeDetail

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            if !detail.prep.isEmpty { prep }
            ForEach(detail.steps.indices, id: \.self) { i in step(i, detail.steps[i]) }
            if let fix = detail.fix { boxed(Loc.pick("Если что-то пошло не так", "If something goes wrong", "Wenn etwas schiefgeht"), fix) }
            if let swap = detail.swap { boxed(Loc.pick("Чем заменить", "Substitutes", "Ersatz"), swap) }
        }
    }

    private var prep: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack {
                Text(Loc.pick("Перед началом", "Before you start", "Vorbereitung")).font(Theme.title(16)).foregroundColor(Theme.ink)
                Spacer()
                Text("≈ " + Txt.minutes(vm.prepMinutes)).font(Theme.small).foregroundColor(Theme.inkSoft)
            }
            .padding(.bottom, 6)
            ForEach(vm.prepRows) { row in
                VStack(alignment: .leading, spacing: 2) {
                    if !row.name.isEmpty {
                        HStack(alignment: .firstTextBaseline) {
                            Text(row.name).font(Theme.body(14.5, .bold)).foregroundColor(Theme.ink)
                            Spacer()
                            if let q = row.qty { Text(q).font(Theme.body(13.5, .heavy)).foregroundColor(Theme.cherry) }
                        }
                    }
                    RichText(rendered: row.how, size: 14, color: row.name.isEmpty ? Theme.ink : Theme.inkSoft)
                }
                .padding(.vertical, 7)
                if row.id < vm.prepRows.count - 1 { Divider().overlay(Theme.line) }
            }
        }
        .inkCard(radius: 18, padding: 14, shadow: 3)
    }

    private func step(_ i: Int, _ s: RecipeDetail.Step) -> some View {
        let main = DetailRenderer.withFire(vm.render(s.t), s.fire)
        let subs = (s.sub ?? []).map { vm.render($0) }
        let minutes = main.minutes + subs.reduce(0) { $0 + $1.minutes }
        let done = vm.doneSteps.contains(i)
        return VStack(alignment: .leading, spacing: 7) {
            // посуда — над действием; номер стоит напротив первой строки действия, а не строки с посудой
            if let tool = s.tool {
                HStack(spacing: 5) {
                    Image(systemName: "frying.pan").font(.system(size: 13))
                    Text(tool).font(Theme.body(13, .semibold)).italic()
                }
                .foregroundColor(Theme.inkSoft)
                .padding(.leading, 46)
            }
            HStack(alignment: .firstTextBaseline, spacing: 12) {
                StepNumber(n: i + 1, done: done, progress: timers.progress(i)).leadOnFirstLine(15.5)
                VStack(alignment: .leading, spacing: 7) {
                    RichText(rendered: main).strikethrough(done, color: Theme.inkSoft)
                    if !subs.isEmpty {
                        VStack(alignment: .leading, spacing: 4) {
                            ForEach(subs.indices, id: \.self) { k in
                                LeadRow(size: 15, gap: 8) {
                                    Circle().fill(Theme.ink).frame(width: 5, height: 5)
                                } content: {
                                    RichText(rendered: subs[k], size: 15)
                                }
                            }
                        }
                    }
                    let chips = (main.substitutions + subs.flatMap(\.substitutions))
                    if s.fire != nil || minutes > 0 || !chips.isEmpty {
                        FlowLayout(spacing: 6) {
                            if let f = s.fire { Pill(text: RecipeDetail.fireTitle(f), fill: Theme.peach, icon: "flame") }
                            if minutes > 0 { StepTimerButton(timers: timers, index: i, minutes: minutes) { vm.toggleTimer(i, minutes: minutes) } }
                            ForEach(chips, id: \.self) { Pill(text: $0, fill: Theme.sky) }
                        }
                    }
                    if let ok = s.ok {
                        LeadRow(size: 13.5, gap: 6) {
                            Image(systemName: "checkmark.circle.fill").font(.system(size: 13)).foregroundColor(Theme.leaf)
                        } content: {
                            RichText(rendered: vm.render(ok), size: 13.5, color: Theme.leaf)
                        }
                    }
                    if let warn = s.warn {
                        LeadRow(size: 13.5, gap: 6) {
                            Image(systemName: "exclamationmark.triangle.fill").font(.system(size: 12)).foregroundColor(Theme.cherry)
                        } content: {
                            RichText(rendered: vm.render(warn), size: 13.5, color: Theme.cherry)
                        }
                    }
                    if let why = s.why { RichText(rendered: vm.render(why), size: 13.5, color: Theme.inkSoft).italic() }
                    if let par = s.par {
                        RichText(rendered: vm.render(par), size: 13.5)
                            .padding(.horizontal, 10).padding(.vertical, 7)
                            .background(RoundedRectangle(cornerRadius: 12).fill(Theme.lilac))
                    }
                }
                Spacer(minLength: 0)
            }
        }
        .padding(.vertical, 4)
        .opacity(done ? 0.55 : 1)
        .contentShape(Rectangle())
        .onTapGesture {
            Haptics.play(done ? .off : .on)
            withAnimation(.spring(response: 0.35, dampingFraction: 0.75)) { vm.toggleStep(i) }
        }
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(done ? [.isButton, .isSelected] : .isButton)
    }

    private func boxed(_ title: String, _ text: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title).font(Theme.body(14.5, .bold)).foregroundColor(Theme.ink)
            RichText(rendered: vm.render(text), size: 14)
        }
        .padding(12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(Theme.inkSoft, style: StrokeStyle(lineWidth: 1.5, dash: [5, 4])))
    }
}
