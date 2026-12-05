import SwiftUI

final class PeopleViewModel: StoreViewModel {
    let onNext: () -> Void

    init(env: AppEnvironment, onNext: @escaping () -> Void) {
        self.onNext = onNext
        super.init(env: env)
    }

    var people: [Person] { state.people }
    var canAdd: Bool { people.count < Pro.maxPeople }
    /// В бесплатной версии — двое; третий и дальше — в Pro.
    var addLocked: Bool { !Pro.shared.active && people.count >= Pro.freePeople }
    var canRemove: Bool { people.count > 1 }

    func edit(_ i: Int, _ change: (inout Person) -> Void) {
        update { s in
            guard s.people.indices.contains(i) else { return }
            change(&s.people[i])
        }
    }
    func add() { update { $0.people.append(Person.new()) } }
    func remove(_ i: Int) { update { s in if s.people.indices.contains(i) && s.people.count > 1 { s.people.remove(at: i) } } }

    func calories(_ p: Person) -> Calories? { Planner.calc(p) }

    func next() {
        update { s in for i in s.people.indices { s.people[i].name = s.people[i].name.trimmingCharacters(in: .whitespaces) } }
        let ppl = state.people
        if ppl.contains(where: { $0.name.isEmpty }) { return toast(t("Впиши имя каждому")) }
        if Set(ppl.map { $0.name.lowercased() }).count < ppl.count { return toast(t("Имена должны отличаться")) }
        if ppl.contains(where: { $0.sex != "m" && $0.sex != "f" }) { return toast(t("Выбери пол у каждого — от него зависит расчёт калорий")) }
        for p in ppl {
            if let issue = Planner.rangeIssue(p) { return toast(p.name + ": " + issue) }
        }
        if let p = ppl.first(where: { !Planner.isComplete($0) }) { return toast(p.name + ": " + t("Заполни возраст, рост и вес у всех")) }
        onNext()
    }
}

struct PeopleView: View {
    @ObservedObject var vm: PeopleViewModel
    let header: WizardHeader

    var body: some View {
        VStack(spacing: 0) {
            header
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    ScreenTitle(title: t("Кто ест?"), subtitle: t("Данные нужны только для расчёта калорий и остаются в этом плане."))
                    ForEach(Array(vm.people.enumerated()), id: \.element.id) { i, p in
                        PersonCard(vm: vm, index: i, person: p)
                            .transition(.asymmetric(insertion: .scale(scale: 0.9).combined(with: .opacity), removal: .opacity))
                    }
                    if vm.canAdd {
                        Button {
                            if vm.addLocked { PaywallPresenter.show() } else { withAnimation(.spring()) { vm.add() } }
                        } label: {
                            Label(t("Добавить человека") + (vm.addLocked ? " · Pro" : ""), systemImage: vm.addLocked ? "lock.fill" : "plus")
                        }
                        .buttonStyle(SecondaryButtonStyle())
                    }
                }
                .padding(.horizontal, Theme.gutter).padding(.vertical, 12)
            }
            .scrollDismissesKeyboard(.interactively)
            BottomBar { Button(t("Дальше: цели"), action: vm.next).buttonStyle(PrimaryButtonStyle()) }
        }
        .screenBackground()
    }
}

private struct PersonCard: View {
    @ObservedObject var vm: PeopleViewModel
    let index: Int
    let person: Person

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack(spacing: 10) {
                Avatar(name: person.name, index: index, size: 38)
                TextField(t("Имя"), text: Binding(get: { person.name }, set: { v in vm.edit(index) { $0.name = String(v.prefix(24)) } }))
                    .font(Theme.body(18, .bold)).foregroundColor(Theme.ink)
                    .textInputAutocapitalization(.words).autocorrectionDisabled()
                    .padding(.horizontal, 12).frame(height: 46)
                    .background(RoundedRectangle(cornerRadius: 14).fill(Theme.butter.opacity(0.6)).overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(Theme.edge, lineWidth: 1.5)))
                if vm.canRemove {
                    LinkButton(title: t("Убрать")) { withAnimation(.spring()) { vm.remove(index) } }
                }
            }
            Segmented(options: [("f", t("Женщина")), ("m", t("Мужчина"))], selection: person.sex) { v in vm.edit(index) { $0.sex = v } }
                .accessibilityLabel(t("Пол"))
            HStack(spacing: 10) {
                NumberField(label: t("Возраст"), placeholder: t("лет"), value: person.age.map { Double($0) }, decimal: false, invalid: Planner.ageIssue(person.age) != nil) { v in vm.edit(index) { $0.age = v.map { Int($0) } } }
                NumberField(label: t("Рост, см"), placeholder: t("см"), value: person.height, decimal: false, invalid: Planner.heightIssue(person.height) != nil) { v in vm.edit(index) { $0.height = v } }
                NumberField(label: t("Вес, кг"), placeholder: t("кг"), value: person.weight, decimal: true, invalid: Planner.weightIssue(person.weight) != nil) { v in vm.edit(index) { $0.weight = v } }
            }
            VStack(alignment: .leading, spacing: 6) {
                Text(t("Активность в среднем за день")).font(Theme.body(13.5, .semibold)).foregroundColor(Theme.inkSoft)
                Menu {
                    // выбранный пункт отмечен галочкой
                    ForEach(Activity.all, id: \.factor) { a in
                        Button {
                            Haptics.play(.tick)
                            vm.edit(index) { $0.activity = a.factor }
                        } label: {
                            if a.factor == Activity.of(person.activity).factor {
                                Label(a.title, systemImage: "checkmark")
                            } else {
                                Text(a.title)
                            }
                        }
                    }
                } label: {
                    HStack {
                        Text(Activity.of(person.activity).title).font(Theme.body(16, .semibold))
                        Spacer()
                        Image(systemName: "chevron.up.chevron.down").font(.system(size: 13, weight: .bold))
                    }
                    .foregroundColor(Theme.ink).padding(.horizontal, 12).frame(height: 46)
                    .background(RoundedRectangle(cornerRadius: 14).fill(Theme.butter.opacity(0.6)).overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(Theme.edge, lineWidth: 1.5)))
                }
                SmallText(text: Activity.of(person.activity).hint)
            }
            calcBox
        }
        .inkCard()
    }

    @ViewBuilder private var calcBox: some View {
        if let issue = Planner.rangeIssue(person) {
            Text(issue).font(Theme.body(14, .bold)).foregroundColor(Theme.cherry)
        } else if let c = vm.calories(person) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(t("Расход в день")).font(Theme.small)
                    Text(Txt.kcal(c.tdee)).font(Theme.body(18, .heavy))
                }
                Spacer()
                VStack(alignment: .trailing, spacing: 2) {
                    Text(t("Базовый обмен")).font(Theme.small)
                    Text(Txt.kcal(c.bmr)).font(Theme.body(18, .heavy))
                }
            }
            .foregroundColor(Theme.ink).padding(12)
            .background(RoundedRectangle(cornerRadius: 14).fill(Theme.lemon.opacity(0.5)))
        } else {
            SmallText(text: t("Заполни возраст, рост и вес — посчитаю расход калорий."))
        }
    }
}

/// Поле для числа: хранит набранный текст, наружу отдаёт число (или nil).
private struct NumberField: View {
    let label: String
    let placeholder: String
    let value: Double?
    let decimal: Bool
    var invalid: Bool = false
    let onChange: (Double?) -> Void
    @State private var text = ""

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(label).font(Theme.body(13, .semibold)).foregroundColor(Theme.inkSoft).lineLimit(1).minimumScaleFactor(0.8)
            TextField(placeholder, text: $text)
                .keyboardType(decimal ? .decimalPad : .numberPad)
                .font(Theme.body(18, .bold)).foregroundColor(Theme.ink)
                .padding(.horizontal, 10).frame(height: 46)
                .background(RoundedRectangle(cornerRadius: 14).fill(Theme.butter.opacity(0.6)).overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(invalid ? Theme.cherry : Theme.edge, lineWidth: invalid ? 2.5 : 1.5)))
                .onChange(of: text) { s in
                    let v = Double(s.replacingOccurrences(of: ",", with: "."))
                    if v != value { onChange(v) }
                }
        }
        .frame(maxWidth: .infinity)
        .onAppear { if let value { text = decimal ? Loc.dec(value) : String(Int(value)) } }
    }
}
