import SwiftUI
import UIKit

// MARK: - Картинки блюд

/// Картинки блюд лежат в бандле (DishImages/<id>.webp) — кешируем декодированные.
enum DishImages {
    private static let cache = NSCache<NSString, UIImage>()

    static func image(_ id: String) -> UIImage? {
        if let img = cache.object(forKey: id as NSString) { return img }
        guard let path = Bundle.main.path(forResource: id, ofType: "webp", inDirectory: "DishImages"),
              let img = UIImage(contentsOfFile: path) else { return nil }
        cache.setObject(img, forKey: id as NSString)
        return img
    }
}

struct DishImage: View {
    let id: String
    var corner: CGFloat = 16

    var body: some View {
        // Color.clear берёт ровно предложенный размер, а картинка заполняет его поверх —
        // иначе scaledToFill раздувает ширину родителя (карточка вылезала за экран)
        Color.clear
            .overlay {
                if let ui = DishImages.image(id) {
                    Image(uiImage: ui).resizable().scaledToFill()
                } else {
                    ZStack { Theme.lemon; Image(systemName: "fork.knife").font(.title2).foregroundColor(Theme.ink) }
                }
            }
            .clipped()
            .clipShape(RoundedRectangle(cornerRadius: corner, style: .continuous))
        .accessibilityHidden(true)
    }
}

// MARK: - Карточка с чернильной обводкой и сдвинутой тенью

struct InkCard: ViewModifier {
    var fill: Color = Theme.paper
    var radius: CGFloat = Theme.cardRadius
    var padding: CGFloat = 16
    var shadow: CGFloat = 4

    func body(content: Content) -> some View {
        content
            .padding(padding)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(
                // под полупрозрачной заливкой — цвет фона экрана, иначе сквозь неё просвечивает тёмная тень (карточка выглядела серой)
                RoundedRectangle(cornerRadius: radius, style: .continuous).fill(fill)
                    .background(RoundedRectangle(cornerRadius: radius, style: .continuous).fill(Theme.butter))
                    .overlay(RoundedRectangle(cornerRadius: radius, style: .continuous).strokeBorder(Theme.edge, lineWidth: 2))
                    .background(RoundedRectangle(cornerRadius: radius, style: .continuous).fill(Theme.edge).offset(y: shadow))
            )
            .padding(.bottom, shadow)
    }
}

extension View {
    func inkCard(fill: Color = Theme.paper, radius: CGFloat = Theme.cardRadius, padding: CGFloat = 16, shadow: CGFloat = 4) -> some View {
        modifier(InkCard(fill: fill, radius: radius, padding: padding, shadow: shadow))
    }

    /// Фон экрана.
    func screenBackground() -> some View { background(Theme.butter.ignoresSafeArea()) }
}

// MARK: - Кнопки

struct PrimaryButtonStyle: ButtonStyle {
    var color: Color = Theme.cherry
    var foreground: Color = .white

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(Theme.body(17, .bold))
            .foregroundColor(foreground)
            .frame(maxWidth: .infinity, minHeight: 56)
            .background(
                RoundedRectangle(cornerRadius: 18, style: .continuous).fill(color)
                    .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).strokeBorder(Theme.edge, lineWidth: 2))
                    .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(Theme.edge).offset(y: configuration.isPressed ? 1 : 4))
            )
            .offset(y: configuration.isPressed ? 3 : 0)
            .padding(.bottom, 4)
            .animation(.spring(response: 0.25, dampingFraction: 0.6), value: configuration.isPressed)
            .onChange(of: configuration.isPressed) { down in if down { Haptics.tap() } }
    }
}

struct SecondaryButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(Theme.body(15, .semibold))
            .foregroundColor(Theme.ink)
            .padding(.horizontal, 16).padding(.vertical, 10)
            .background(Capsule().fill(Theme.paper).overlay(Capsule().strokeBorder(Theme.edge, lineWidth: 2)))
            .scaleEffect(configuration.isPressed ? 0.96 : 1)
            .animation(.spring(response: 0.25, dampingFraction: 0.6), value: configuration.isPressed)
            .onChange(of: configuration.isPressed) { down in if down { Haptics.tap() } }
    }
}

/// Нажатие с лёгким сжатием — для карточек-кнопок.
struct PressableStyle: ButtonStyle {
    /// false — отклик играет само действие (например, «отметили» или «сняли»).
    var haptic = true
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? 0.97 : 1)
            .animation(.spring(response: 0.25, dampingFraction: 0.7), value: configuration.isPressed)
            .onChange(of: configuration.isPressed) { down in if down && haptic { Haptics.tap() } }
    }
}

struct LinkButton: View {
    let title: String
    var color: Color = Theme.cherry
    let action: () -> Void
    var body: some View {
        Button(action: action) { Text(title).font(Theme.body(15, .semibold)).foregroundColor(color).underline() }
            .buttonStyle(.plain)
    }
}

// MARK: - Чипы, теги, сегменты

struct Chip: View {
    let title: String
    let selected: Bool
    /// Красная отметка «не ест» вместо зелёной.
    var negative = false
    let action: () -> Void

    var body: some View {
        Button(action: { Haptics.play(selected ? .off : .on); action() }) {
            HStack(spacing: 6) {
                if selected { Image(systemName: negative ? "xmark" : "checkmark").font(.system(size: 11, weight: .black)) }
                Text(title).font(Theme.body(14.5, .semibold))
            }
            .foregroundColor(selected ? (negative ? .white : Theme.fg(true)) : Theme.ink)
            .padding(.horizontal, 13).padding(.vertical, 8)
            .background(Capsule().fill(selected ? (negative ? Theme.cherry : Theme.selected) : Theme.paper))
            .overlay(Capsule().strokeBorder(Theme.edge, lineWidth: 2))
            .animation(.easeOut(duration: 0.18), value: selected)
        }
        .buttonStyle(PressableStyle(haptic: false))
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}

struct Pill: View {
    let text: String
    var fill: Color = Theme.paper
    var icon: String?

    var body: some View {
        HStack(spacing: 4) {
            if let icon { Image(systemName: icon).font(.system(size: 10, weight: .bold)) }
            Text(text).font(Theme.body(12, .semibold)).lineLimit(1)
        }
        .foregroundColor(Theme.ink)
        .padding(.horizontal, 8).padding(.vertical, 3)
        .background(Capsule().fill(fill))
        .overlay(Capsule().strokeBorder(Theme.edge, lineWidth: 1.5))
    }
}

struct TimeTag: View {
    let minutes: Int
    var body: some View { Pill(text: Txt.minutes(minutes), icon: "clock") }
}

/// Сегментированный выбор в стиле приложения: выбранная «пилюля» плавно переезжает к новому пункту.
/// compact — ниже и с мелким шрифтом (переключатель «Кратко/Подробно» рядом с заголовком).
struct Segmented<T: Hashable>: View {
    let options: [(T, String)]
    let selection: T
    var compact = false
    var haptic = true
    let onSelect: (T) -> Void
    @Namespace private var pill

    init(options: [(T, String)], selection: T, compact: Bool = false, haptic: Bool = true, onSelect: @escaping (T) -> Void) {
        self.options = options
        self.selection = selection
        self.compact = compact
        self.haptic = haptic
        self.onSelect = onSelect
    }

    var body: some View {
        HStack(spacing: compact ? 2 : 4) {
            ForEach(options.indices, id: \.self) { i in
                let v = options[i].0
                let title = options[i].1
                let on = v == selection
                Button {
                    if !on && haptic { Haptics.play(.tick) }
                    withAnimation(.spring(response: 0.32, dampingFraction: 0.82)) { onSelect(v) }
                } label: {
                    Text(title).font(Theme.body(compact ? 12.5 : 14, .semibold)).lineLimit(1).minimumScaleFactor(0.75)
                        .foregroundColor(on ? Theme.onInk : Theme.ink)
                        .padding(.horizontal, compact ? 10 : 0)
                        .frame(maxWidth: compact ? nil : .infinity, minHeight: compact ? 28 : 38)
                        .background {
                            if on { Capsule().fill(Theme.ink).matchedGeometryEffect(id: "pill", in: pill) }
                        }
                        .contentShape(Capsule())
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(on ? .isSelected : [])
            }
        }
        .padding(compact ? 3 : 4)
        .background(Capsule().fill(Theme.paper).overlay(Capsule().strokeBorder(Theme.edge, lineWidth: 2)))
        .fixedSize(horizontal: compact, vertical: false)
    }
}

/// Строка с переключателем: заголовок, подсказка и сглаженный тумблер в цветах приложения.
struct ToggleRow: View {
    let title: String
    var hint: String?
    let isOn: Bool
    let onChange: (Bool) -> Void

    var body: some View {
        Button {
            Haptics.play(isOn ? .off : .on)
            withAnimation(.spring(response: 0.3, dampingFraction: 0.75)) { onChange(!isOn) }
        } label: {
            HStack(spacing: 12) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(title).font(Theme.body(15, .semibold)).foregroundColor(Theme.ink)
                    if let hint { Text(hint).font(Theme.small).foregroundColor(Theme.inkSoft).fixedSize(horizontal: false, vertical: true) }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                ZStack(alignment: isOn ? .trailing : .leading) {
                    Capsule().fill(Theme.edge)
                    Capsule().fill(isOn ? Theme.ink : Theme.paper).padding(2)
                    Circle().fill(isOn ? Theme.onInk : Theme.ink).padding(6)
                }
                .frame(width: 52, height: 32)
            }
            .padding(.vertical, 4)
            .contentShape(Rectangle())
        }
        .buttonStyle(PressableStyle(haptic: false))
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(isOn ? [.isSelected, .isButton] : .isButton)
    }
}

/// Круглая кнопка со значком: закрыть, назад, поделиться — везде одна и та же.
struct CircleIconButton: View {
    let systemName: String
    let label: String
    var size: CGFloat = 38
    var fill: Color = Theme.paper
    var foreground: Color = Theme.ink
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: systemName).font(.system(size: size * 0.37, weight: .heavy)).foregroundColor(foreground)
                .frame(width: size, height: size)
                .background(Circle().fill(fill).overlay(Circle().strokeBorder(Theme.edge, lineWidth: 2)))
                .contentShape(Circle())
        }
        .buttonStyle(PressableStyle())
        .accessibilityLabel(label)
    }
}

/// Перенос чипов по строкам.
struct FlowLayout: Layout {
    var spacing: CGFloat = 8

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let width = proposal.width ?? .infinity
        var x: CGFloat = 0, y: CGFloat = 0, rowH: CGFloat = 0, maxX: CGFloat = 0
        for v in subviews {
            let s = v.sizeThatFits(.unspecified)
            if x > 0 && x + s.width > width { x = 0; y += rowH + spacing; rowH = 0 }
            x += s.width + spacing
            rowH = max(rowH, s.height)
            maxX = max(maxX, x - spacing)
        }
        return CGSize(width: proposal.width ?? maxX, height: y + rowH)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var x = bounds.minX, y = bounds.minY, rowH: CGFloat = 0
        for v in subviews {
            let s = v.sizeThatFits(.unspecified)
            if x > bounds.minX && x + s.width > bounds.maxX { x = bounds.minX; y += rowH + spacing; rowH = 0 }
            v.place(at: CGPoint(x: x, y: y), proposal: ProposedViewSize(s))
            x += s.width + spacing
            rowH = max(rowH, s.height)
        }
    }
}

// MARK: - Люди

struct Avatar: View {
    let name: String
    let index: Int
    var size: CGFloat = 34

    var body: some View {
        Text(String(name.trimmingCharacters(in: .whitespaces).prefix(1)).uppercased().ifEmpty("?"))
            .font(.system(size: size * 0.45, weight: .heavy, design: .rounded))
            .foregroundColor(Theme.ink)
            .frame(width: size, height: size)
            .background(Circle().fill(Theme.personColor(index)))
            .overlay(Circle().strokeBorder(Theme.edge, lineWidth: 2))
            .accessibilityHidden(true)
    }
}

extension String {
    func ifEmpty(_ s: String) -> String { isEmpty ? s : self }
}

// MARK: - Кольцо прогресса калорий

struct Ring: View {
    let fraction: Double
    let color: Color
    var size: CGFloat = 52
    @State private var shown = 0.0

    var body: some View {
        ZStack {
            Circle().stroke(Theme.ink.opacity(0.12), lineWidth: 7)
            Circle().trim(from: 0, to: shown).stroke(color, style: StrokeStyle(lineWidth: 7, lineCap: .round)).rotationEffect(.degrees(-90))
        }
        .frame(width: size - 8, height: size - 8)
        .frame(width: size, height: size)
        .onAppear { withAnimation(.easeOut(duration: 0.7)) { shown = min(1, max(0, fraction)) } }
        .onChange(of: fraction) { v in withAnimation(.easeOut(duration: 0.7)) { shown = min(1, max(0, v)) } }
        .accessibilityHidden(true)
    }
}

// MARK: - Заголовки, заметки

struct ScreenTitle: View {
    let title: String
    var subtitle: String?
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(title).font(Theme.display(28)).foregroundColor(Theme.ink).fixedSize(horizontal: false, vertical: true)
            if let subtitle {
                Text(subtitle).font(Theme.body(15.5)).foregroundColor(Theme.inkSoft).fixedSize(horizontal: false, vertical: true)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

struct SectionLabel: View {
    let text: String
    var body: some View {
        Text(text.uppercased()).font(Theme.body(12.5, .bold)).foregroundColor(Theme.inkSoft).tracking(0.6)
            .frame(maxWidth: .infinity, alignment: .leading)
    }
}

struct Note: View {
    let text: String
    var body: some View {
        Text(text).font(Theme.body(14)).foregroundColor(Theme.ink)
            .padding(12).frame(maxWidth: .infinity, alignment: .leading)
            .background(RoundedRectangle(cornerRadius: 14).fill(Theme.pink.opacity(0.6)))
            .overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(Theme.edge, lineWidth: 1.5))
    }
}

struct SmallText: View {
    let text: String
    var body: some View {
        Text(text).font(Theme.small).foregroundColor(Theme.inkSoft).fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// Кнопка-вариант: заголовок, подсказка и необязательное значение справа.
struct OptionRow<Trailing: View>: View {
    let title: String
    var subtitle: String?
    var selected = false
    var disabled = false
    let action: () -> Void
    @ViewBuilder var trailing: () -> Trailing

    var body: some View {
        Button(action: action) {
            HStack(alignment: .center, spacing: 12) {
                VStack(alignment: .leading, spacing: 3) {
                    Text(title).font(Theme.body(16, .bold)).foregroundColor(Theme.fg(selected))
                    if let subtitle { Text(subtitle).font(Theme.body(13.5)).foregroundColor(Theme.fgSoft(selected)).multilineTextAlignment(.leading) }
                }
                Spacer(minLength: 8)
                trailing()
            }
            .inkCard(fill: selected ? Theme.selected : Theme.paper, radius: 18, padding: 14, shadow: selected ? 4 : 3)
        }
        .buttonStyle(PressableStyle())
        .disabled(disabled)
        .opacity(disabled ? 0.45 : 1)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}

extension OptionRow where Trailing == EmptyView {
    init(title: String, subtitle: String? = nil, selected: Bool = false, disabled: Bool = false, action: @escaping () -> Void) {
        self.init(title: title, subtitle: subtitle, selected: selected, disabled: disabled, action: action, trailing: { EmptyView() })
    }
}

/// Нижняя закреплённая область с главной кнопкой.
struct BottomBar<Content: View>: View {
    @ViewBuilder var content: () -> Content
    var body: some View {
        VStack(spacing: 0) { content() }
            .padding(.horizontal, Theme.gutter).padding(.top, 10).padding(.bottom, 6)
            .background(LinearGradient(colors: [Theme.butter.opacity(0), Theme.butter, Theme.butter], startPoint: .top, endPoint: .bottom).ignoresSafeArea())
    }
}
