import Foundation

/// Неразрывные пробелы там, где перенос строки выглядит ошибкой: между числом и единицей
/// («160 °C», «15 мин», «200 г»), а также «при 160», «at 160», «bei 160».
private let nbUnit = try! NSRegularExpression(pattern: #"(\d) (?=(°C|°|ккал|kcal|мин\p{L}*|min\p{L}*|Min\p{L}*|ч|час\p{L}*|h|hour\p{L}*|Std\p{L}*|Stunde\p{L}*|г|g|мл|ml|кг|kg|л|l|шт|Stk|pcs|EL|TL|ст|tbsp|tsp|%|×)(?!\p{L}))"#)
private let nbBefore = try! NSRegularExpression(pattern: #"(?<!\p{L})(при|до|at|bei|auf|ca\.|≈|~) (?=\d)"#)

func nb(_ s: String) -> String {
    let r1 = NSRange(s.startIndex..., in: s)
    let a = nbUnit.stringByReplacingMatches(in: s, range: r1, withTemplate: "$1\u{00A0}")
    let r2 = NSRange(a.startIndex..., in: a)
    return nbBefore.stringByReplacingMatches(in: a, range: r2, withTemplate: "$1\u{00A0}")
}
