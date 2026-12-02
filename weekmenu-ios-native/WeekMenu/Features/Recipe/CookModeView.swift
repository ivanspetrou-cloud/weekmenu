import SwiftUI
import UIKit

// MARK: - Экран не гаснет, пока открыт рецепт

/// Счётчик экранов, которые держат экран включённым (рецепт и пошаговый режим поверх него).
enum ScreenAwake {
    private static var holders = 0

    static func hold() { holders += 1; apply() }
    static func release() { holders = max(0, holders - 1); apply() }
    static func apply() { UIApplication.shared.isIdleTimerDisabled = holders > 0 && Look.shared.keepAwake }
}

private struct KeepAwakeModifier: ViewModifier {
    @ObservedObject private var look = Look.shared

    func body(content: Content) -> some View {
        content
            .onAppear { ScreenAwake.hold() }
            .onDisappear { ScreenAwake.release() }
            .onChange(of: look.keepAwake) { _ in ScreenAwake.apply() }
    }
}

extension View {
    /// Пока экран виден — телефон не гаснет (если это включено в настройках).
    func keepScreenAwake() -> some View { modifier(KeepAwakeModifier()) }
}

// MARK: - Картинка шага

/// Картинки шагов лежат в бандле (steps/<рецепт>-<номер>.webp — папка из Android-пакета steps_pack, номер с 1) — кешируем декодированные.
enum StepImages {
    private static let cache = NSCache<NSString, UIImage>()

    static func image(_ rid: String, _ n: Int) -> UIImage? {
        let name = "\(rid)-\(n)"
        if let img = cache.object(forKey: name as NSString) { return img }
        guard let path = Bundle.main.path(forResource: name, ofType: "webp", inDirectory: "steps"),
              let img = UIImage(contentsOfFile: path) else { return nil }
        cache.setObject(img, forKey: name as NSString)
        return img
    }
}

/// Картинка шага (index — номер шага с 0), если она есть; иначе ничего.
struct StepPicture: View {
    let rid: String
    let index: Int

    var body: some View {
        if let ui = StepImages.image(rid, index + 1) {
            Color.clear
                .aspectRatio(1, contentMode: .fit)
                .frame(maxWidth: .infinity)
                .overlay { Image(uiImage: ui).resizable().interpolation(.high).scaledToFill() }
                .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
                .overlay(RoundedRectangle(cornerRadius: 22, style: .continuous).strokeBorder(Theme.edge, lineWidth: 2))
                .accessibilityHidden(true)
        }
    }
}

// MARK: - Готовка по шагам

/// Готовка по шагам: один шаг на экран крупным шрифтом, листается свайпом или кнопками.
/// «Готово, дальше» отмечает шаг сделанным (как нажатие на шаг в рецепте) и открывает следующий.
/// Таймеры и отметки — общие с обычным видом рецепта.
struct CookModeView: View {
    @ObservedObject var vm: RecipeDetailViewModel
    @ObservedObject var timers: StepTimers
    let onExit: () -> Void
    @State private var page: Int

    init(vm: RecipeDetailViewModel, onExit: @escaping () -> Void) {
        self.vm = vm
        self.timers = vm.timers
        self.onExit = onExit
        let d = vm.detailed ? vm.detail : nil
        let hasPrep = !(d?.prep.isEmpty ?? true)
        let count = d?.steps.count ?? vm.recipe.steps.count
        let pages = count + (hasPrep ? 1 : 0)
        // открываемся на первом несделанном шаге
        var first = 0
        if !vm.doneSteps.isEmpty, let undone = (0..<count).first(where: { !vm.doneSteps.contains($0) }) {
            first = undone + (hasPrep ? 1 : 0)
        }
        _page = State(initialValue: min(max(0, first), max(0, pages - 1)))
    }

    /// Подробный рецепт — только в режиме «Подробно»: в кратком номера шагов другие.
    private var detail: RecipeDetail? { vm.detailed ? vm.detail : nil }
    private var hasPrep: Bool { !(detail?.prep.isEmpty ?? true) }
    private var stepCount: Int { detail?.steps.count ?? vm.recipe.steps.count }
    private var pages: Int { stepCount + (hasPrep ? 1 : 0) }
    private func stepOf(_ p: Int) -> Int { p - (hasPrep ? 1 : 0) }

    var body: some View {
        VStack(spacing: 0) {
            header
            progress
            TabView(selection: $page) {
                ForEach(0..<pages, id: \.self) { p in
                    ScrollView {
                        VStack(alignment: .leading, spacing: 14) { pageContent(p) }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(.horizontal, Theme.gutter).padding(.vertical, 8).padding(.bottom, 12)
                    }
                    .tag(p)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
            .onChange(of: page) { _ in Haptics.play(.tick) }
            buttons
        }
        .screenBackground()
        .keepScreenAwake()
    }

    // шапка: выйти, название, номер шага
    private var header: some View {
        HStack(spacing: 10) {
            CircleIconButton(systemName: "xmark", label: t("Выйти из пошагового режима"), size: 40) { onExit() }
            Text(vm.recipe.name).font(Theme.body(15, .bold)).foregroundColor(Theme.inkSoft)
                .lineLimit(1).truncationMode(.tail)
                .frame(maxWidth: .infinity)
            let s = stepOf(page)
            Text(s < 0 ? t("Подготовка") : "\(s + 1) / \(stepCount)")
                .font(Theme.body(14, .bold)).monospacedDigit().foregroundColor(Theme.inkSoft)
        }
        .padding(.horizontal, Theme.gutter).padding(.top, 14)
    }

    // прогресс — где ты сейчас: до текущего шага включительно; назад — полоска укорачивается
    private var progress: some View {
        HStack(spacing: 5) {
            ForEach(0..<stepCount, id: \.self) { i in
                Capsule().fill(i <= stepOf(page) ? Theme.cherry : Theme.ink.opacity(0.15))
                    .frame(height: 6).frame(maxWidth: .infinity)
            }
        }
        .animation(.easeOut(duration: 0.2), value: page)
        .padding(.horizontal, Theme.gutter).padding(.vertical, 14)
        .accessibilityHidden(true)
    }

    @ViewBuilder
    private func pageContent(_ p: Int) -> some View {
        let i = stepOf(p)
        if let d = detail {
            if i < 0 {
                prepPage
            } else {
                // картинки нарисованы по подробным шагам
                StepPicture(rid: vm.recipe.id, index: i)
                detailedPage(i, d.steps[i])
            }
        } else if i >= 0 {
            let st = vm.step(i)
            Text(st.text).font(Theme.body(21)).foregroundColor(Theme.ink).fixedSize(horizontal: false, vertical: true)
            if !st.substitutions.isEmpty {
                FlowLayout(spacing: 6) { ForEach(st.substitutions, id: \.self) { Pill(text: $0, fill: Theme.sky) } }
            }
        }
    }

    private var prepPage: some View {
        VStack(alignment: .leading, spacing: 14) {
            Text(Loc.pick("Перед началом", "Before you start", "Vorbereitung")).font(Theme.display(26)).foregroundColor(Theme.ink)
            ForEach(vm.prepRows) { row in
                VStack(alignment: .leading, spacing: 4) {
                    if !row.name.isEmpty {
                        HStack(alignment: .firstTextBaseline) {
                            Text(row.name).font(Theme.body(18, .bold)).foregroundColor(Theme.ink)
                            Spacer(minLength: 8)
                            if let q = row.qty { Text(q).font(Theme.body(16, .heavy)).foregroundColor(Theme.cherry) }
                        }
                    }
                    RichText(rendered: row.how, size: 17, color: row.name.isEmpty ? Theme.ink : Theme.inkSoft)
                }
                if row.id < vm.prepRows.count - 1 { Divider().overlay(Theme.line) }
            }
        }
    }

    private func detailedPage(_ i: Int, _ s: RecipeDetail.Step) -> some View {
        let main = DetailRenderer.withFire(vm.render(s.t), s.fire)
        let subs = (s.sub ?? []).map { vm.render($0) }
        let minutes = main.minutes + subs.reduce(0) { $0 + $1.minutes }
        let chips = main.substitutions + subs.flatMap(\.substitutions)
        return VStack(alignment: .leading, spacing: 14) {
            if let tool = s.tool {
                HStack(spacing: 6) {
                    Image(systemName: "frying.pan").font(.system(size: 16))
                    Text(tool).font(Theme.body(15, .semibold)).italic()
                }
                .foregroundColor(Theme.inkSoft)
            }
            RichText(rendered: main, size: 22)
            ForEach(subs.indices, id: \.self) { k in
                LeadRow(size: 19, gap: 10) {
                    Circle().fill(Theme.ink).frame(width: 6, height: 6)
                } content: {
                    RichText(rendered: subs[k], size: 19)
                }
            }
            if s.fire != nil || minutes > 0 || !chips.isEmpty {
                FlowLayout(spacing: 8) {
                    if let f = s.fire { Pill(text: RecipeDetail.fireTitle(f), fill: Theme.peach, icon: "flame") }
                    if minutes > 0 { StepTimerButton(timers: timers, index: i, minutes: minutes, big: true) { vm.toggleTimer(i, minutes: minutes) } }
                    ForEach(chips, id: \.self) { Pill(text: $0, fill: Theme.sky) }
                }
            }
            if let ok = s.ok {
                LeadRow(size: 17, gap: 8) {
                    Image(systemName: "checkmark.circle.fill").font(.system(size: 17)).foregroundColor(Theme.leaf)
                } content: {
                    RichText(rendered: vm.render(ok), size: 17, color: Theme.leaf)
                }
            }
            if let warn = s.warn {
                LeadRow(size: 17, gap: 8) {
                    Image(systemName: "exclamationmark.triangle.fill").font(.system(size: 16)).foregroundColor(Theme.cherry)
                } content: {
                    RichText(rendered: vm.render(warn), size: 17, color: Theme.cherry)
                }
            }
            if let why = s.why { RichText(rendered: vm.render(why), size: 16, color: Theme.inkSoft).italic() }
            if let par = s.par {
                RichText(rendered: vm.render(par), size: 16)
                    .padding(.horizontal, 12).padding(.vertical, 9)
                    .background(RoundedRectangle(cornerRadius: 14).fill(Theme.lilac))
            }
        }
    }

    // кнопки: «Назад» и «Готово, дальше»
    private var buttons: some View {
        let i = stepOf(page)
        let last = page >= pages - 1
        let canBack = page > 0
        let label: String = i < 0 ? t("Начать") + " →" : (last ? t("Готово") : t("Готово, дальше") + " →")
        return GeometryReader { g in
            let w = max(0, g.size.width - 12)
            HStack(spacing: 12) {
                // на первом экране «Назад» некуда — кнопка заметно приглушена
                Button { withAnimation { page = max(0, page - 1) } } label: { Text("← " + t("Назад")).lineLimit(1).minimumScaleFactor(0.8) }
                    .buttonStyle(PrimaryButtonStyle(color: Theme.paper, foreground: Theme.ink))
                    .disabled(!canBack)
                    .opacity(canBack ? 1 : 0.35)
                    .frame(width: w * 0.38)
                Button {
                    if i >= 0 && !vm.doneSteps.contains(i) {
                        Haptics.play(.on)
                        vm.doneSteps.insert(i)
                    }
                    if last { onExit() } else { withAnimation { page = min(pages - 1, page + 1) } }
                } label: { Text(label).lineLimit(1).minimumScaleFactor(0.8) }
                    .buttonStyle(PrimaryButtonStyle())
                    .frame(width: w * 0.62)
            }
        }
        .frame(height: 60)
        .padding(.horizontal, Theme.gutter).padding(.top, 8).padding(.bottom, 12)
    }
}
