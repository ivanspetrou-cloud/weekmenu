import SwiftUI

/// Верх шагов настройки: «назад» и полоска прогресса.
struct WizardHeader: View {
    let index: Int
    let total: Int
    let onBack: () -> Void

    var body: some View {
        HStack(spacing: 14) {
            Button(action: onBack) {
                Image(systemName: "chevron.left").font(.system(size: 17, weight: .heavy))
                    .foregroundColor(Theme.ink)
                    .frame(width: 44, height: 44)
                    .background(Circle().fill(Theme.paper).overlay(Circle().stroke(Theme.ink, lineWidth: 2)))
            }
            .buttonStyle(PressableStyle())
            .accessibilityLabel(t("Назад"))
            HStack(spacing: 5) {
                ForEach(0..<total, id: \.self) { k in
                    Capsule().fill(k <= index ? Theme.cherry : Theme.ink.opacity(0.15)).frame(height: 6)
                }
            }
            .animation(.spring(response: 0.5, dampingFraction: 0.8), value: index)
            .accessibilityElement()
            .accessibilityLabel("\(index + 1) / \(total)")
        }
        .padding(.horizontal, Theme.gutter).padding(.top, 6).padding(.bottom, 4)
    }
}

struct WelcomeView: View {
    let onStart: () -> Void
    @State private var appeared = false

    private let heroes = ["teriyaki", "shakshuka", "salmon-sweetpotato"]

    var body: some View {
        VStack(spacing: 0) {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    hero.padding(.top, 12)
                    Text(t("Меню на неделю")).font(Theme.display(36)).foregroundColor(Theme.ink)
                    Text(t("Выберите, что хочется съесть, и получите готовый план: блюда на каждый день, порции под калораж каждого, список покупок и график готовки."))
                        .font(Theme.body(16)).foregroundColor(Theme.inkSoft).fixedSize(horizontal: false, vertical: true)
                    VStack(alignment: .leading, spacing: 12) {
                        bullet(1, "Рост, вес и активность — чтобы посчитать калории для каждого")
                        bullet(2, "Что есть на кухне — рецепты подстроятся под ваши приборы")
                        bullet(3, "Каждый отмечает, что ему нравится, — совпадения попадут в меню первыми")
                    }
                    HStack(alignment: .top, spacing: 10) {
                        Image(systemName: "lock").font(.system(size: 15, weight: .bold))
                        Text(t("Без регистрации и интернета: всё хранится только на этом телефоне. Настройка займёт пару минут."))
                            .font(Theme.body(14)).fixedSize(horizontal: false, vertical: true)
                    }
                    .foregroundColor(Theme.inkSoft)
                    .padding(14)
                    .overlay(RoundedRectangle(cornerRadius: 16).stroke(Theme.inkSoft.opacity(0.5), style: StrokeStyle(lineWidth: 1.5, dash: [5, 4])))
                }
                .padding(.horizontal, Theme.gutter).padding(.bottom, 16)
            }
            BottomBar {
                Button(t("Начать"), action: onStart).buttonStyle(PrimaryButtonStyle())
            }
        }
        .screenBackground()
        .onAppear { withAnimation(.spring(response: 0.7, dampingFraction: 0.6).delay(0.1)) { appeared = true } }
    }

    /// Три карточки блюд веером.
    private var hero: some View {
        GeometryReader { g in
            let w = min(g.size.width / 2.4, 170)
            ZStack {
                let spread: CGFloat = appeared ? w * 0.72 : 0
                let angle: Double = appeared ? 8 : 0
                let lift: CGFloat = appeared ? -4 : 10
                card(heroes[0], w).rotationEffect(.degrees(-angle)).offset(x: -spread, y: 14)
                card(heroes[2], w).rotationEffect(.degrees(angle)).offset(x: spread, y: 14)
                card(heroes[1], w * 1.08).offset(y: lift)
            }
            .frame(width: g.size.width, height: g.size.height)
        }
        .frame(height: 210)
        .accessibilityHidden(true)
    }

    private func card(_ id: String, _ w: CGFloat) -> some View {
        DishImage(id: id, corner: 22)
            .frame(width: w, height: w)
            .overlay(RoundedRectangle(cornerRadius: 22, style: .continuous).stroke(Theme.ink, lineWidth: 2.5))
            .background(RoundedRectangle(cornerRadius: 22, style: .continuous).fill(Theme.ink).offset(y: 5))
    }

    private func bullet(_ n: Int, _ text: String) -> some View {
        HStack(alignment: .top, spacing: 12) {
            Text("\(n)").font(Theme.body(14, .heavy)).foregroundColor(Theme.ink)
                .frame(width: 28, height: 28).background(Circle().fill(Theme.lemon).overlay(Circle().stroke(Theme.ink, lineWidth: 2)))
            Text(t(text)).font(Theme.body(15.5)).foregroundColor(Theme.ink).fixedSize(horizontal: false, vertical: true)
        }
    }
}
