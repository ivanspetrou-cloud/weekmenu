import Foundation

/// Выбор блюд: каждый по очереди отмечает, что хочет (свайп вправо) и что нет (влево).
final class PickViewModel: StoreViewModel {
    enum Mode { case deck, list }

    /// Кто сейчас оценивает; если этого человека удалили — первый из оставшихся
    /// (иначе колода показывалась одному, а оценки писались удалённому, и карточка «возвращалась»).
    @Published private var picked: String = ""
    var voter: String {
        get { people.first { $0.id == picked }?.id ?? people.first?.id ?? "" }
        set { picked = newValue }
    }
    @Published var filter: RecipeFilter = .all
    @Published var satiety: Satiety?
    @Published var mode: Mode = .deck

    var onNext: (() -> Void)?
    /// Открыто из «Рецептов»: кнопка «Готово» вместо «Собрать меню», меню не пересобирается.
    var browsing = false
    var onOpenRecipe: ((String) -> Void)?
    var onOpenFilters: (() -> Void)?

    private struct Undo { let pid: String; let rid: String; let prev: Int }
    private var undoStack: [Undo] = []
    @Published private(set) var canUndo = false

    override init(env: AppEnvironment) {
        super.init(env: env)
        picked = env.store.state.people.first?.id ?? ""
    }

    var people: [Person] { state.people }
    var twoOrMore: Bool { people.count > 1 }
    var currentVoter: Person? { people.first { $0.id == voter } ?? people.first }
    var hasFilters: Bool { filter != .all || satiety != nil }

    private var base: [Recipe] { planner.available(ignoreVotes: true) }

    func likeCount(_ pid: String) -> Int { (state.votes[pid] ?? [:]).values.filter { $0 == 1 }.count }

    /// Колода: ещё не оценённое этим человеком и то, что он вообще ест; сначала — что понравилось другим.
    var deck: [Recipe] {
        guard let me = currentVoter else { return [] }
        let pl = planner
        let others = people.filter { $0.id != me.id }.map(\.id)
        let list = RecipeFilter.apply(base, filter: filter, satiety: satiety, query: "", voter: me.id, planner: pl)
            .filter { pl.vote(me.id, $0.id) == 0 && pl.okFor($0, me) }
        func liked(_ r: Recipe) -> Int { others.contains { pl.vote($0, r.id) == 1 } ? 1 : 0 }
        func hash(_ s: String) -> UInt32 {
            var x: UInt32 = 2_166_136_261
            for ch in s.unicodeScalars { x ^= UInt32(ch.value & 0xFFFF); x = x &* 16_777_619 }
            return x
        }
        return list.sorted { a, b in
            let la = liked(a), lb = liked(b)
            if la != lb { return la > lb }
            return hash(a.id + me.id) < hash(b.id + me.id)
        }
    }

    var list: [Recipe] { RecipeFilter.apply(base, filter: filter, satiety: satiety, query: "", voter: voter, planner: planner) }

    /// Счётчик на кнопке «Собрать меню».
    var counter: String {
        let pl = planner
        let av = base
        if twoOrMore {
            let n = av.filter { pl.isMatch($0) }.count
            return n > 0 ? Txt.matches(n) : ""
        }
        let n = av.filter { pl.vote(voter, $0.id) == 1 }.count
        return n > 0 ? Txt.dishes(n) : ""
    }

    func selectVoter(_ id: String) { voter = id }

    /// Оценка из колоды — с возможностью вернуть.
    /// person — кому засчитать: колода записывает оценку, когда карточка уже за экраном,
    /// и передаёт того, кому карточку показывали в момент броска.
    func swipe(_ rid: String, like: Bool, person: String? = nil) {
        let pid = person.flatMap { id in people.first { $0.id == id }?.id } ?? voter
        guard !pid.isEmpty else { return }
        undoStack.append(Undo(pid: pid, rid: rid, prev: state.vote(pid, rid)))
        if undoStack.count > 30 { undoStack.removeFirst() }
        canUndo = true
        setVote(person: pid, recipe: rid, value: like ? 1 : -1)
    }

    /// Возвращает id карточки, которую вернули (чтобы колода показала, как она прилетает обратно).
    @discardableResult
    func undo() -> String? {
        guard let u = undoStack.popLast() else { return nil }
        canUndo = !undoStack.isEmpty
        voter = u.pid
        setVote(person: u.pid, recipe: u.rid, value: u.prev)
        return u.rid
    }

    /// Какую карточку вернёт «вернуть».
    var undoTarget: String? { undoStack.last?.rid }

    func vote(_ rid: String, _ v: Int) { setVote(person: voter, recipe: rid, value: v) }

    func next() { onNext?() }
}
