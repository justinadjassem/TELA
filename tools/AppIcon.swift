// Génère les icônes bitmap (Android avant 8.0, iOS) à partir du même tracé que
// androidApp/src/main/res/drawable/ic_launcher_foreground.xml.
// Usage : swift tools/AppIcon.swift   (depuis la racine du projet)
import AppKit

let accent = NSColor(srgbRed: 0xF5 / 255.0, green: 0xA3 / 255.0, blue: 0x00 / 255.0, alpha: 1)
let ink = NSColor(srgbRed: 0x11 / 255.0, green: 0x11 / 255.0, blue: 0x11 / 255.0, alpha: 1)

enum Shape { case square, rounded, circle }

/// Dessine l'icône ; `inset` = part du canevas adaptatif de 108 coupée de chaque côté.
func render(_ px: Int, _ shape: Shape, inset: CGFloat, to path: String) {
    let opaque = shape == .square
    let rep = NSBitmapImageRep(bitmapDataPlanes: nil, pixelsWide: px, pixelsHigh: px, bitsPerSample: 8,
                               samplesPerPixel: opaque ? 3 : 4, hasAlpha: !opaque, isPlanar: false,
                               colorSpaceName: .deviceRGB, bytesPerRow: 0, bitsPerPixel: 32)!
    NSGraphicsContext.saveGraphicsState()
    NSGraphicsContext.current = NSGraphicsContext(bitmapImageRep: rep)
    let s = CGFloat(px)
    let full = NSRect(x: 0, y: 0, width: s, height: s)
    accent.setFill()
    switch shape {
    case .square: full.fill()
    case .rounded: NSBezierPath(roundedRect: full, xRadius: s * 0.18, yRadius: s * 0.18).fill()
    case .circle: NSBezierPath(ovalIn: full).fill()
    }
    // Repère 108 × 108, origine en haut à gauche comme le vecteur Android.
    let k = s / (108 - 2 * inset)
    func r(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat) -> NSRect {
        NSRect(x: (x - inset) * k, y: s - (y - inset + h) * k, width: w * k, height: h * k)
    }
    ink.setFill()
    NSBezierPath(roundedRect: r(33, 33, 42, 12), xRadius: 2 * k, yRadius: 2 * k).fill()
    NSBezierPath(roundedRect: r(48, 40, 12, 36), xRadius: 2 * k, yRadius: 2 * k).fill()
    NSGraphicsContext.restoreGraphicsState()
    try! rep.representation(using: .png, properties: [:])!.write(to: URL(fileURLWithPath: path))
}

let res = "androidApp/src/main/res"
for (dir, px) in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)] {
    render(px, .rounded, inset: 18, to: "\(res)/mipmap-\(dir)/ic_launcher.png")
    render(px, .circle, inset: 18, to: "\(res)/mipmap-\(dir)/ic_launcher_round.png")
}
// iOS applique lui-même l'arrondi ; image carrée sans transparence.
render(1024, .square, inset: 18, to: "iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png")
// Logo de l'écran de démarrage iOS (120 pt, en @3x).
render(360, .rounded, inset: 18, to: "iosApp/iosApp/Assets.xcassets/LaunchLogo.imageset/launch-logo.png")
