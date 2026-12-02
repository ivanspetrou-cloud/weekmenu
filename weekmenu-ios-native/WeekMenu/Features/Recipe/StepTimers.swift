import AudioToolbox
import Combine
import Foundation
import UIKit
import UserNotifications

/// Таймеры шагов рецепта. Один таймер на шаг; по окончании — звук, вибрация, уведомление
/// (если приложение свёрнуто) и сообщение на экране.
final class StepTimers: ObservableObject {
    struct Running {
        let start: Date
        let end: Date
        var total: TimeInterval { end.timeIntervalSince(start) }
    }

    @Published private(set) var running: [Int: Running] = [:]
    @Published private(set) var finished: Set<Int> = []
    @Published private(set) var now = Date()

    let recipeName: String
    var onFinish: ((Int) -> Void)?
    private var tick: AnyCancellable?

    init(recipeName: String) {
        self.recipeName = recipeName
        tick = Timer.publish(every: 0.5, on: .main, in: .common).autoconnect().sink { [weak self] d in self?.update(d) }
    }

    deinit {
        let ids = running.keys.map { "step-\(recipeName)-\($0)" }
        UNUserNotificationCenter.current().removePendingNotificationRequests(withIdentifiers: ids)
    }

    func isRunning(_ step: Int) -> Bool { running[step] != nil }

    /// Доля прошедшего времени (для кольца вокруг номера шага).
    func progress(_ step: Int) -> Double {
        if finished.contains(step) { return 1 }
        guard let r = running[step], r.total > 0 else { return 0 }
        return min(1, max(0, now.timeIntervalSince(r.start) / r.total))
    }

    /// «5:42» — сколько осталось.
    func remaining(_ step: Int) -> String? {
        guard let r = running[step] else { return nil }
        let s = max(0, Int(r.end.timeIntervalSince(now).rounded(.up)))
        return String(format: "%d:%02d", s / 60, s % 60)
    }

    func toggle(_ step: Int, minutes: Int, title: String) {
        if running[step] != nil {
            Haptics.play(.off)
            running[step] = nil
            UNUserNotificationCenter.current().removePendingNotificationRequests(withIdentifiers: [id(step)])
            return
        }
        finished.remove(step)
        let start = Date()
        running[step] = Running(start: start, end: start.addingTimeInterval(TimeInterval(minutes * 60)))
        Haptics.play(.on)
        schedule(step, minutes: minutes, title: title)
    }

    private func update(_ d: Date) {
        guard !running.isEmpty else { return }
        now = d
        for (step, r) in running where r.end <= d {
            running[step] = nil
            finished.insert(step)
            AudioServicesPlaySystemSound(1005)
            Haptics.success()
            onFinish?(step)
        }
    }

    private func id(_ step: Int) -> String { "step-\(recipeName)-\(step)" }

    /// Уведомление на случай, если телефон заблокирован или приложение свёрнуто.
    private func schedule(_ step: Int, minutes: Int, title: String) {
        let center = UNUserNotificationCenter.current()
        center.requestAuthorization(options: [.alert, .sound]) { ok, _ in
            guard ok else { return }
            let c = UNMutableNotificationContent()
            c.title = self.recipeName
            c.body = title
            c.sound = .default
            let trigger = UNTimeIntervalNotificationTrigger(timeInterval: TimeInterval(max(1, minutes * 60)), repeats: false)
            center.add(UNNotificationRequest(identifier: self.id(step), content: c, trigger: trigger))
        }
    }
}
