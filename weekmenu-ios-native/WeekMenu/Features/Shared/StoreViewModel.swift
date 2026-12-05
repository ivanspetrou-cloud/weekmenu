import Combine
import Foundation

/// База вью-моделей: держит окружение и перерисовывает экран при любом изменении состояния.
class StoreViewModel: ObservableObject {
    let env: AppEnvironment
    private var bag: AnyCancellable?
    private var proBag: AnyCancellable?

    init(env: AppEnvironment) {
        self.env = env
        bag = env.store.objectWillChange.sink { [weak self] _ in self?.objectWillChange.send() }
        // открыли или закрыли Pro — экраны перерисовываются (замочки, рецепты)
        proBag = Pro.shared.objectWillChange.sink { [weak self] _ in self?.objectWillChange.send() }
    }

    var state: AppState { env.store.state }
    var planner: Planner { env.planner }
    var catalog: Catalog { env.catalog }

    func update(_ change: (inout AppState) -> Void) { env.store.update(change) }
    func toast(_ text: String) { env.toast.show(text) }

    /// Поставить оценку; если вышло совпадение — показать сердечко.
    func setVote(person pid: String, recipe rid: String, value: Int) {
        update { s in
            var m = s.votes[pid] ?? [:]
            if value == 0 { m[rid] = nil } else { m[rid] = value }
            s.votes[pid] = m
        }
        if value == 1, state.people.count > 1, let r = catalog[rid], planner.isMatch(r) { env.toast.showMatch(dish: r.name) }
    }
}
