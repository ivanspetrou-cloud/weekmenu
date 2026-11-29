import SwiftUI
import UIKit

/// Первичная настройка: приветствие → люди → цели → кухня → предпочтения → выбор блюд → варианты меню.
/// Тот же поток открывается из настроек для правки одного шага (editing): «Дальше» ведёт сразу к вариантам,
/// «Назад» возвращает в приложение.
final class OnboardingCoordinator: NSObject, Coordinator {
    var children: [Coordinator] = []
    let navigation = UINavigationController()
    var onFinish: (() -> Void)?
    var onCancelEditing: (() -> Void)?

    private let env: AppEnvironment
    private let startStep: Step
    private let editing: Bool
    private var steps: [ObjectIdentifier: Step] = [:]
    private lazy var router = RecipeRouter(env: env, presenter: navigation)

    init(env: AppEnvironment, start: Step, editing: Bool) {
        self.env = env
        self.startStep = start
        self.editing = editing
        super.init()
    }

    func start() {
        navigation.setNavigationBarHidden(true, animated: false)
        navigation.delegate = self
        navigation.interactivePopGestureRecognizer?.delegate = self
        navigation.setViewControllers([make(startStep)], animated: false)
    }

    // MARK: сборка экранов

    private func make(_ step: Step) -> UIViewController {
        let vc: UIViewController
        switch step {
        case .welcome, .app:
            vc = host(WelcomeView(onStart: { [weak self] in self?.go(to: .people) }))
        case .people:
            vc = host(PeopleView(vm: PeopleViewModel(env: env, onNext: { [weak self] in self?.next(from: .people) }), header: header(.people)))
        case .goals:
            vc = host(GoalsView(vm: GoalsViewModel(env: env, onNext: { [weak self] in self?.next(from: .goals) }), header: header(.goals)))
        case .kitchen:
            vc = host(KitchenView(vm: KitchenViewModel(env: env, onNext: { [weak self] in self?.next(from: .kitchen) }), header: header(.kitchen)))
        case .prefs:
            vc = host(PrefsView(vm: PrefsViewModel(env: env, onNext: { [weak self] in self?.next(from: .prefs) }), header: header(.prefs)))
        case .pick:
            let vm = PickViewModel(env: env)
            vm.onNext = { [weak self] in self?.go(to: .variants) }
            vm.onOpenRecipe = { [weak self] id in self?.router.showRecipe(id) }
            vm.onOpenFilters = { [weak self, weak vm] in
                guard let self, let vm else { return }
                var close: (() -> Void)?
                let sheet = HostingController(rootView: PickFiltersView(vm: vm, onDone: { close?() }))
                close = { [weak sheet] in sheet?.dismiss(animated: true) }
                self.navigation.presentSheet(sheet, detents: [.medium(), .large()])
            }
            vc = host(PickView(vm: vm, header: header(.pick)))
        case .variants:
            let vm = VariantsViewModel(env: env)
            vm.onChosen = { [weak self] in self?.finish() }
            vc = host(VariantsView(vm: vm, header: header(.variants)))
        }
        steps[ObjectIdentifier(vc)] = step
        return vc
    }

    private func host<V: View>(_ view: V) -> UIViewController {
        let vc = HostingController(rootView: view)
        vc.hidesNavigationBar = true
        return vc
    }

    private func header(_ step: Step) -> WizardHeader {
        WizardHeader(index: Step.wizard.firstIndex(of: step) ?? 0, total: Step.wizard.count, onBack: { [weak self] in self?.back(from: step) })
    }

    // MARK: переходы

    private func next(from step: Step) {
        if editing { go(to: .variants); return }
        guard let i = Step.wizard.firstIndex(of: step), i + 1 < Step.wizard.count else { return }
        go(to: Step.wizard[i + 1])
    }

    private func go(to step: Step) {
        env.store.update { $0.step = step }
        navigation.pushViewController(make(step), animated: true)
    }

    private func back(from step: Step) {
        if editing, env.store.state.plan != nil, navigation.viewControllers.count <= 1 || step == startStep {
            onCancelEditing?()
            return
        }
        if navigation.viewControllers.count > 1 {
            navigation.popViewController(animated: true)
            return
        }
        // экран открыт сразу (после перезапуска) — подкладываем предыдущий шаг и уходим на него
        let i = Step.wizard.firstIndex(of: step) ?? 0
        let prev: Step = i > 0 ? Step.wizard[i - 1] : .welcome
        let prevVC = make(prev)
        navigation.setViewControllers([prevVC] + navigation.viewControllers, animated: false)
        navigation.popViewController(animated: true)
    }

    private func finish() {
        env.store.update { $0.step = .app }
        env.toast.show(t("Меню готово. Приятного аппетита!"))
        onFinish?()
    }
}

extension OnboardingCoordinator: UINavigationControllerDelegate, UIGestureRecognizerDelegate {
    /// Свайп «назад» от края экрана тоже меняет сохранённый шаг.
    func navigationController(_ nav: UINavigationController, didShow vc: UIViewController, animated: Bool) {
        if let step = steps[ObjectIdentifier(vc)], env.store.state.step != step {
            env.store.update { $0.step = step }
        }
        steps = steps.filter { key, _ in nav.viewControllers.contains { ObjectIdentifier($0) == key } }
    }

    func gestureRecognizerShouldBegin(_ g: UIGestureRecognizer) -> Bool { navigation.viewControllers.count > 1 }
}
