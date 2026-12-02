import SwiftUI

final class KitchenViewModel: StoreViewModel {
    let onNext: () -> Void
    init(env: AppEnvironment, onNext: @escaping () -> Void) {
        self.onNext = onNext
        super.init(env: env)
    }

    var availableCount: Int { planner.available().count }
    var total: Int { catalog.all.filter { !$0.isTakeaway }.count }
    func has(_ d: String) -> Bool { state.has(d) }
    func toggle(_ d: String) { update { $0.kitchen[d] = !($0.kitchen[d] ?? false) } }

    func next() {
        if availableCount < 12 { return toast(t("С таким набором почти нечего готовить. Отметь хотя бы плиту.")) }
        onNext()
    }
}

struct KitchenView: View {
    @ObservedObject var vm: KitchenViewModel
    let header: WizardHeader
    private let cols = [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)]

    var body: some View {
        VStack(spacing: 0) {
            header
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    ScreenTitle(title: t("Что есть на кухне?"),
                                subtitle: t("Отметь приборы. Похожие подменяют друг друга: аэрогриль ⇄ духовка, пароварка ⇄ мультиварка ⇄ кастрюля с дуршлагом, блендер ⇄ погружной. Рецепты покажут время и температуру для того, что есть у вас."))
                    LazyVGrid(columns: cols, spacing: 12) {
                        ForEach(Device.all) { d in tile(d) }
                    }
                    Text(Txt.recipesFit(vm.availableCount, of: vm.total)).font(Theme.body(14, .semibold)).foregroundColor(Theme.inkSoft)
                        .contentTransition(.numericText())
                        .animation(.default, value: vm.availableCount)
                }
                .padding(.horizontal, Theme.gutter).padding(.vertical, 12)
            }
            BottomBar { Button(t("Дальше: предпочтения"), action: vm.next).buttonStyle(PrimaryButtonStyle()) }
        }
        .screenBackground()
    }

    private func tile(_ d: Device) -> some View {
        let on = vm.has(d.id)
        return Button {
            // переключатель: отклик «отметили» / «сняли», без общего щелчка кнопки
            Haptics.play(on ? .off : .on)
            withAnimation(.spring(response: 0.3, dampingFraction: 0.65)) { vm.toggle(d.id) }
        } label: {
            VStack(alignment: .leading, spacing: 6) {
                HStack {
                    DeviceIcon(id: d.id, size: 30)
                    Spacer()
                    ZStack {
                        Circle().fill(on ? Theme.leaf : Theme.paper).overlay(Circle().strokeBorder(Theme.edge, lineWidth: 2))
                        if on { Image(systemName: "checkmark").font(.system(size: 11, weight: .black)).foregroundColor(Theme.onLeaf) }
                    }
                    .frame(width: 24, height: 24)
                    .scaleEffect(on ? 1 : 0.85)
                }
                Text(d.title).font(Theme.body(15.5, .bold)).lineLimit(1).minimumScaleFactor(0.8)
                Text(d.subtitle).font(Theme.body(12.5)).foregroundColor(Theme.fgSoft(on)).lineLimit(2).multilineTextAlignment(.leading)
            }
            // на выбранной плитке (в тёмной теме — кремовая подсветка) текст и значок тёмные
            .foregroundColor(Theme.fg(on))
            .frame(maxWidth: .infinity, minHeight: 118, alignment: .topLeading)
            .inkCard(fill: on ? Theme.selected : Theme.paper, radius: 18, padding: 12, shadow: on ? 4 : 2)
        }
        .buttonStyle(PressableStyle(haptic: false))
        .accessibilityAddTraits(on ? .isSelected : [])
    }
}
