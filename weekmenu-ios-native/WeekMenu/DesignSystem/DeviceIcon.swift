import SwiftUI

/// Иконки приборов — те же рисунки, что в веб-версии (сетка 48×48, линии 2.6).
struct DeviceIcon: View {
    let id: String
    var size: CGFloat = 28

    var body: some View {
        DeviceGlyph(id: id)
            .stroke(style: StrokeStyle(lineWidth: 2.6 * size / 48, lineCap: .round, lineJoin: .round))
            .frame(width: size, height: size)
            .accessibilityHidden(true)
    }
}

private enum IconEl {
    case rect(CGFloat, CGFloat, CGFloat, CGFloat, CGFloat)
    case circle(CGFloat, CGFloat, CGFloat)
    case path(String)
}

private struct DeviceGlyph: Shape {
    let id: String

    static let icons: [String: [IconEl]] = [
        "stove": [.rect(6, 8, 36, 32, 5), .circle(16, 18, 4.5), .circle(32, 18, 4.5), .circle(16, 30, 4.5), .circle(32, 30, 4.5)],
        "oven": [.rect(6, 6, 36, 36, 5), .rect(12, 18, 24, 17, 3), .circle(14, 12, 1.8), .circle(21, 12, 1.8), .path("M30 12h6")],
        "airfryer": [.path("M12 10c0-3 3-4 12-4s12 1 12 4v26c0 4-4 6-12 6s-12-2-12-6z"), .path("M12 24h24"), .path("M20 30h8"), .circle(24, 15, 3)],
        "microwave": [.rect(4, 10, 40, 28, 4), .rect(9, 15, 22, 18, 2), .circle(38, 19, 2.2), .path("M36 28h4")],
        "multicooker": [.path("M8 20h32v14c0 5-5 8-16 8s-16-3-16-8z"), .path("M6 20c2-7 9-11 18-11s16 4 18 11z"), .path("M20 9h8")],
        "steamer": [.path("M10 16h28v8H10zM10 24h28v8H10z"), .path("M8 32h32v4c0 3-3 5-16 5S8 39 8 36z"), .path("M18 11c0-2 2-2 2-4M28 11c0-2 2-2 2-4")],
        "blender": [.path("M14 6h20l-3 24H17z"), .rect(13, 30, 22, 12, 3), .circle(24, 36, 2), .path("M19 14h10")],
        "handblender": [.rect(19, 4, 10, 20, 4), .path("M22 24h4v12h-4z"), .path("M16 36h16l-3 6h-10z")],
        "grillpan": [.rect(5, 12, 28, 24, 5), .path("M33 24h11"), .path("M11 18l16 12M11 26l10 8M17 14l12 9")],
        "toaster": [.rect(6, 18, 36, 22, 6), .path("M15 18v-9h8v9M25 18v-9h8v9"), .path("M40 26h4")],
    ]

    func path(in rect: CGRect) -> Path {
        var p = Path()
        for el in Self.icons[id] ?? [] {
            switch el {
            case let .rect(x, y, w, h, r):
                p.addRoundedRect(in: CGRect(x: x, y: y, width: w, height: h), cornerSize: CGSize(width: r, height: r))
            case let .circle(cx, cy, r):
                p.addEllipse(in: CGRect(x: cx - r, y: cy - r, width: 2 * r, height: 2 * r))
            case let .path(d):
                SVGPath.add(d, to: &p)
            }
        }
        let k = min(rect.width, rect.height) / 48
        return p.applying(CGAffineTransform(scaleX: k, y: k).concatenating(CGAffineTransform(translationX: rect.minX, y: rect.minY)))
    }
}

/// Мини-разбор SVG-путей: M L H V C S Z (и строчные).
private enum SVGPath {
    static func add(_ d: String, to p: inout Path) {
        var tokens: [String] = []
        var cur = ""
        for ch in d {
            if ch.isLetter {
                if !cur.isEmpty { tokens.append(cur); cur = "" }
                tokens.append(String(ch))
            } else if ch == "-" {
                if !cur.isEmpty { tokens.append(cur) }
                cur = "-"
            } else if ch == " " || ch == "," {
                if !cur.isEmpty { tokens.append(cur); cur = "" }
            } else {
                cur.append(ch)
            }
        }
        if !cur.isEmpty { tokens.append(cur) }

        var i = 0
        var cmd: Character = "M"
        var pt = CGPoint.zero
        var start = CGPoint.zero
        var lastCtrl: CGPoint?
        func n() -> CGFloat { defer { i += 1 }; return CGFloat(Double(tokens[i]) ?? 0) }
        while i < tokens.count {
            if let c = tokens[i].first, c.isLetter { cmd = c; i += 1 }
            let rel = cmd.isLowercase
            let base: CGPoint = rel ? pt : .zero
            switch cmd.uppercased().first! {
            case "M":
                let x = n(), y = n()
                pt = CGPoint(x: base.x + x, y: base.y + y); start = pt
                p.move(to: pt); lastCtrl = nil
                cmd = rel ? "l" : "L"
            case "L":
                let x = n(), y = n()
                pt = CGPoint(x: base.x + x, y: base.y + y); p.addLine(to: pt); lastCtrl = nil
            case "H":
                let x = n(); pt = CGPoint(x: rel ? pt.x + x : x, y: pt.y); p.addLine(to: pt); lastCtrl = nil
            case "V":
                let y = n(); pt = CGPoint(x: pt.x, y: rel ? pt.y + y : y); p.addLine(to: pt); lastCtrl = nil
            case "C":
                let x1 = n(), y1 = n(), x2 = n(), y2 = n(), x = n(), y = n()
                let c1 = CGPoint(x: base.x + x1, y: base.y + y1)
                let c2 = CGPoint(x: base.x + x2, y: base.y + y2)
                pt = CGPoint(x: base.x + x, y: base.y + y)
                p.addCurve(to: pt, control1: c1, control2: c2); lastCtrl = c2
            case "S":
                let x2 = n(), y2 = n(), x = n(), y = n()
                let c1 = lastCtrl.map { CGPoint(x: 2 * pt.x - $0.x, y: 2 * pt.y - $0.y) } ?? pt
                let c2 = CGPoint(x: base.x + x2, y: base.y + y2)
                pt = CGPoint(x: base.x + x, y: base.y + y)
                p.addCurve(to: pt, control1: c1, control2: c2); lastCtrl = c2
            case "Z":
                p.closeSubpath(); pt = start; lastCtrl = nil
            default:
                i += 1
            }
        }
    }
}
