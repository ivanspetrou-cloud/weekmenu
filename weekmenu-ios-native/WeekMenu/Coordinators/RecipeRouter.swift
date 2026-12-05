import UIKit

/// Шторки, которые открываются с разных экранов: рецепт и замена блюда.
final class RecipeRouter {
    private let env: AppEnvironment
    private weak var presenter: UIViewController?

    init(env: AppEnvironment, presenter: UIViewController) {
        self.env = env
        self.presenter = presenter
    }

    func showRecipe(_ id: String, batch: Int? = nil) {
        guard env.catalog[id] != nil, let presenter else { return }
        let vm = RecipeDetailViewModel(env: env, recipeId: id, batchId: batch)
        let vc = HostingController(rootView: RecipeDetailView(vm: vm))
        vm.onClose = { [weak vc] in vc?.dismiss(animated: true) }
        vm.onOpenLink = { url in UIApplication.shared.open(url) }
        vm.onSwap = { [weak vc] batch in
            vc?.dismiss(animated: true) { self.showSwap(batch: batch) }
        }
        presenter.presentSheet(vc)
    }

    func showSwap(batch: Int) {
        guard let presenter else { return }
        let vm = SwapViewModel(env: env, batchId: batch)
        let vc = HostingController(rootView: SwapView(vm: vm))
        vm.onClose = { [weak vc] in vc?.dismiss(animated: true) }
        presenter.presentSheet(vc, detents: [.medium(), .large()])
    }
}
