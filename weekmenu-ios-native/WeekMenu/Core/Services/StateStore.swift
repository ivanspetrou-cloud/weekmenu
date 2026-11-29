import Combine
import Foundation

/// Единственный источник правды о состоянии: люди, кухня, оценки, план, покупки.
/// Хранится JSON-файлом в Application Support, сохраняется с небольшой задержкой.
final class StateStore: ObservableObject {
    @Published private(set) var state: AppState

    private let url: URL
    private var saveWork: DispatchWorkItem?

    init(fileName: String = "state.json") {
        let dir = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        url = dir.appendingPathComponent(fileName)
        if let data = try? Data(contentsOf: url), let s = try? JSONDecoder().decode(AppState.self, from: data) {
            state = s
        } else {
            state = AppState()
        }
    }

    /// Изменить состояние и сохранить.
    func update(_ change: (inout AppState) -> Void) {
        var s = state
        change(&s)
        guard s != state else { return }
        state = s
        scheduleSave()
    }

    func reset() {
        state = AppState()
        scheduleSave()
    }

    /// Сразу записать на диск (при уходе приложения в фон).
    func flush() {
        saveWork?.cancel()
        write()
    }

    private func scheduleSave() {
        saveWork?.cancel()
        let w = DispatchWorkItem { [weak self] in self?.write() }
        saveWork = w
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.4, execute: w)
    }

    private func write() {
        guard let data = try? JSONEncoder().encode(state) else { return }
        try? data.write(to: url, options: .atomic)
    }
}
