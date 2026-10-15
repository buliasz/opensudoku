import Foundation
import CoreGraphics
import CoreText
import ImageIO
import UniformTypeIdentifiers

// Helper to create solid RGB image context without alpha
func createOpaqueContext(width: Int, height: Int) -> CGContext? {
    let colorSpace = CGColorSpaceCreateDeviceRGB()
    guard let ctx = CGContext(
        data: nil,
        width: width,
        height: height,
        bitsPerComponent: 8,
        bytesPerRow: 0,
        space: colorSpace,
        bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue
    ) else { return nil }
    ctx.setAllowsAntialiasing(true)
    ctx.setShouldAntialias(true)
    ctx.interpolationQuality = .high
    return ctx
}

func saveOpaquePNG(ctx: CGContext, to path: String) -> Bool {
    guard let img = ctx.makeImage() else { return false }
    let url = URL(fileURLWithPath: path)
    guard let dest = CGImageDestinationCreateWithURL(url as CFURL, UTType.png.identifier as CFString, 1, nil) else {
        return false
    }
    CGImageDestinationAddImage(dest, img, nil)
    let ok = CGImageDestinationFinalize(dest)
    if ok {
        print("✓ Created \(path) (\(ctx.width)x\(ctx.height))")
    } else {
        print("✗ Failed to finalize \(path)")
    }
    return ok
}

func loadBannerImage() -> CGImage? {
    let url = URL(fileURLWithPath: "shared/src/commonMain/composeResources/drawable/main_banner.png")
    guard let src = CGImageSourceCreateWithURL(url as CFURL, nil),
          let img = CGImageSourceCreateImageAtIndex(src, 0, nil) else {
        return nil
    }
    return img
}

// Drawing helpers
func drawLinearGradient(ctx: CGContext, rect: CGRect, startColor: CGColor, endColor: CGColor, startPoint: CGPoint, endPoint: CGPoint) {
    let colorSpace = CGColorSpaceCreateDeviceRGB()
    let colors = [startColor, endColor] as CFArray
    guard let gradient = CGGradient(colorsSpace: colorSpace, colors: colors, locations: [0.0, 1.0]) else { return }
    ctx.saveGState()
    ctx.addRect(rect)
    ctx.clip()
    ctx.drawLinearGradient(gradient, start: startPoint, end: endPoint, options: [.drawsBeforeStartLocation, .drawsAfterEndLocation])
    ctx.restoreGState()
}

func drawRadialGradient(ctx: CGContext, center: CGPoint, startRadius: CGFloat, endRadius: CGFloat, startColor: CGColor, endColor: CGColor) {
    let colorSpace = CGColorSpaceCreateDeviceRGB()
    let colors = [startColor, endColor] as CFArray
    guard let gradient = CGGradient(colorsSpace: colorSpace, colors: colors, locations: [0.0, 1.0]) else { return }
    ctx.saveGState()
    ctx.drawRadialGradient(gradient, startCenter: center, startRadius: startRadius, endCenter: center, endRadius: endRadius, options: [.drawsBeforeStartLocation, .drawsAfterEndLocation])
    ctx.restoreGState()
}

func drawText(
    ctx: CGContext,
    text: String,
    x: CGFloat,
    y: CGFloat,
    fontSize: CGFloat,
    bold: Bool = false,
    color: CGColor,
    alignCenter: Bool = false,
    tracking: CGFloat = 0.0
) {
    let fontName = bold ? "HelveticaNeue-Bold" : "HelveticaNeue"
    let font = CTFontCreateWithName(fontName as CFString, fontSize, nil)
    
    var attributes: [NSAttributedString.Key: Any] = [
        NSAttributedString.Key(kCTFontAttributeName as String): font,
        NSAttributedString.Key(kCTForegroundColorAttributeName as String): color,
    ]
    if tracking != 0 {
        attributes[NSAttributedString.Key(kCTKernAttributeName as String)] = tracking
    }
    
    let attrStr = NSAttributedString(string: text, attributes: attributes)
    let line = CTLineCreateWithAttributedString(attrStr)
    let bounds = CTLineGetImageBounds(line, ctx)
    
    var drawX = x
    if alignCenter {
        drawX = x - bounds.width / 2.0
    }
    
    ctx.saveGState()
    ctx.textPosition = CGPoint(x: drawX, y: y)
    CTLineDraw(line, ctx)
    ctx.restoreGState()
}

func drawPill(ctx: CGContext, text: String, rect: CGRect, bgColor: CGColor, textColor: CGColor, fontSize: CGFloat) {
    ctx.saveGState()
    let radius = rect.height / 2.0
    let path = CGPath(roundedRect: rect, cornerWidth: radius, cornerHeight: radius, transform: nil)
    ctx.addPath(path)
    ctx.setFillColor(bgColor)
    ctx.fillPath()
    
    // Border
    ctx.addPath(path)
    ctx.setStrokeColor(red: 1.0, green: 1.0, blue: 1.0, alpha: 0.15)
    ctx.setLineWidth(2.0)
    ctx.strokePath()
    
    drawText(ctx: ctx, text: text, x: rect.midX, y: rect.minY + (rect.height - fontSize) / 2.0 + 3.0, fontSize: fontSize, bold: true, color: textColor, alignCenter: true)
    ctx.restoreGState()
}

func drawWrappedText(
    ctx: CGContext,
    text: String,
    rect: CGRect,
    fontSize: CGFloat,
    bold: Bool = false,
    color: CGColor,
    lineHeight: CGFloat
) {
    let fontName = bold ? "HelveticaNeue-Bold" : "HelveticaNeue"
    let font = CTFontCreateWithName(fontName as CFString, fontSize, nil)
    let attrStr = NSAttributedString(string: text, attributes: [
        NSAttributedString.Key(kCTFontAttributeName as String): font,
        NSAttributedString.Key(kCTForegroundColorAttributeName as String): color
    ])
    let framesetter = CTFramesetterCreateWithAttributedString(attrStr as CFAttributedString)
    let path = CGPath(rect: CGRect(x: 0, y: 0, width: rect.width, height: rect.height), transform: nil)
    let frame = CTFramesetterCreateFrame(framesetter, CFRangeMake(0, attrStr.length), path, nil)
    let lines = CTFrameGetLines(frame) as! [CTLine]
    
    for (i, line) in lines.enumerated() {
        let lineY = rect.maxY - fontSize - CGFloat(i) * lineHeight
        ctx.saveGState()
        ctx.textPosition = CGPoint(x: rect.minX, y: lineY)
        CTLineDraw(line, ctx)
        ctx.restoreGState()
    }
}

func drawFaintSudokuWatermark(ctx: CGContext, rect: CGRect, alpha: CGFloat = 0.06) {
    ctx.saveGState()
    ctx.setStrokeColor(red: 0.0, green: 0.75, blue: 0.68, alpha: alpha)
    let cellSize = rect.width / 9.0
    for i in 0...9 {
        let isThick = (i % 3 == 0)
        ctx.setLineWidth(isThick ? 4.0 : 1.5)
        // Vertical line
        ctx.move(to: CGPoint(x: rect.minX + CGFloat(i) * cellSize, y: rect.minY))
        ctx.addLine(to: CGPoint(x: rect.minX + CGFloat(i) * cellSize, y: rect.maxY))
        ctx.strokePath()
        
        // Horizontal line
        ctx.move(to: CGPoint(x: rect.minX, y: rect.minY + CGFloat(i) * cellSize))
        ctx.addLine(to: CGPoint(x: rect.maxX, y: rect.minY + CGFloat(i) * cellSize))
        ctx.strokePath()
    }
    ctx.restoreGState()
}

// -------------------------------------------------------------
// 1. GENERATE PRODUCT PAGE HEADER ASSET (3840 x 1646)
// -------------------------------------------------------------
func generateHeaderAsset(bannerImg: CGImage) {
    let width = 3840
    let height = 1646
    guard let ctx = createOpaqueContext(width: width, height: height) else { return }
    
    // Base gradient: dark teal background
    let bgDark = CGColor(red: 0.03, green: 0.08, blue: 0.10, alpha: 1.0)
    let bgDeepTeal = CGColor(red: 0.05, green: 0.18, blue: 0.20, alpha: 1.0)
    drawLinearGradient(ctx: ctx, rect: CGRect(x: 0, y: 0, width: width, height: height),
                       startColor: bgDeepTeal, endColor: bgDark,
                       startPoint: CGPoint(x: 0, y: height), endPoint: CGPoint(x: width, y: 0))
    
    // Radial ambient glows
    let glowCenter = CGPoint(x: 1000, y: 823)
    let glowTeal = CGColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 0.28)
    let glowClear = CGColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 0.0)
    drawRadialGradient(ctx: ctx, center: glowCenter, startRadius: 100, endRadius: 900, startColor: glowTeal, endColor: glowClear)
    
    let glowCenter2 = CGPoint(x: 3200, y: 1200)
    let glowTeal2 = CGColor(red: 0.27, green: 0.78, blue: 0.74, alpha: 0.15)
    drawRadialGradient(ctx: ctx, center: glowCenter2, startRadius: 50, endRadius: 800, startColor: glowTeal2, endColor: glowClear)
    
    // Faint decorative Sudoku watermarks on right and left
    drawFaintSudokuWatermark(ctx: ctx, rect: CGRect(x: 2700, y: -200, width: 1400, height: 1400), alpha: 0.05)
    drawFaintSudokuWatermark(ctx: ctx, rect: CGRect(x: -300, y: 600, width: 1200, height: 1200), alpha: 0.04)
    
    // Main Squircle Emblem
    let emblemSize: CGFloat = 860
    let emblemX: CGFloat = 450
    let emblemY: CGFloat = CGFloat(height) / 2.0 - emblemSize / 2.0
    
    // Shadow under emblem
    ctx.saveGState()
    ctx.setShadow(offset: CGSize(width: 0, height: -20), blur: 50, color: CGColor(red: 0.0, green: 0.0, blue: 0.0, alpha: 0.6))
    // Solid background for emblem squircle
    let emblemBgRect = CGRect(x: emblemX, y: emblemY, width: emblemSize, height: emblemSize)
    let emblemCornerRadius: CGFloat = emblemSize * 0.22
    let emblemPath = CGPath(roundedRect: emblemBgRect, cornerWidth: emblemCornerRadius, cornerHeight: emblemCornerRadius, transform: nil)
    ctx.addPath(emblemPath)
    ctx.setFillColor(red: 70.0/255.0, green: 198.0/255.0, blue: 189.0/255.0, alpha: 1.0)
    ctx.fillPath()
    ctx.restoreGState()
    
    // Draw emblem
    ctx.draw(bannerImg, in: emblemBgRect)
    
    // Typography block on the right
    let textStartX: CGFloat = 1450
    let textCenterY: CGFloat = CGFloat(height) / 2.0
    
    // 1. Tag / Badge
    let badgeRect = CGRect(x: textStartX, y: textCenterY + 280, width: 440, height: 60)
    let badgeBg = CGColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 0.35)
    let badgeText = CGColor(red: 0.30, green: 0.88, blue: 0.82, alpha: 1.0)
    drawPill(ctx: ctx, text: "OPEN SOURCE • COMMUNITY EDITION", rect: badgeRect, bgColor: badgeBg, textColor: badgeText, fontSize: 20)
    
    // 2. Main Title: "OpenSudoku"
    let white = CGColor(red: 1.0, green: 1.0, blue: 1.0, alpha: 1.0)
    drawText(ctx: ctx, text: "OpenSudoku", x: textStartX, y: textCenterY + 120, fontSize: 135, bold: true, color: white)
    
    // 3. Subtitle
    let cyan = CGColor(red: 0.30, green: 0.88, blue: 0.82, alpha: 1.0)
    drawText(ctx: ctx, text: "Pure Logic • Zero Ads • Infinite Solves", x: textStartX, y: textCenterY + 45, fontSize: 44, bold: false, color: cyan, tracking: 1.5)
    
    // 4. Feature Pills
    let pills = [
        "✓ 100% Free & Open Source",
        "✓ Dual Pencil Marks",
        "✓ Step-by-Step Hints",
        "✓ Custom Folders"
    ]
    var pillX = textStartX
    let pillY = textCenterY - 90
    let pillH: CGFloat = 64
    let pillBg = CGColor(red: 0.07, green: 0.22, blue: 0.24, alpha: 0.75)
    let pillText = CGColor(red: 0.92, green: 0.97, blue: 0.97, alpha: 1.0)
    
    for (i, p) in pills.enumerated() {
        let pWidth: CGFloat = (i == 0) ? 410 : (i == 1 ? 320 : (i == 2 ? 330 : 270))
        if pillX + pWidth > CGFloat(width) - 150 {
            // start next row if needed
            break
        }
        drawPill(ctx: ctx, text: p, rect: CGRect(x: pillX, y: pillY, width: pWidth, height: pillH), bgColor: pillBg, textColor: pillText, fontSize: 24)
        pillX += pWidth + 24
    }
    
    // Second row of pills
    let pillsRow2 = [
        "✓ 3 Input Methods",
        "✓ SUID Puzzle Sharing",
        "✓ Rich Color Themes",
        "✓ Tactile Haptics"
    ]
    var pill2X = textStartX
    let pill2Y = textCenterY - 180
    for (i, p) in pillsRow2.enumerated() {
        let pWidth: CGFloat = (i == 0) ? 310 : (i == 1 ? 360 : (i == 2 ? 330 : 270))
        if pill2X + pWidth > CGFloat(width) - 150 {
            break
        }
        drawPill(ctx: ctx, text: p, rect: CGRect(x: pill2X, y: pill2Y, width: pWidth, height: pillH), bgColor: pillBg, textColor: pillText, fontSize: 24)
        pill2X += pWidth + 24
    }
    
    _ = saveOpaquePNG(ctx: ctx, to: "assets/app_store/AppStore_Header_Asset_3840x1646.png")
}

// -------------------------------------------------------------
// 2. GENERATE SEARCH RESULT ASSET (3840 x 2560)
// -------------------------------------------------------------
func drawBoardCell(
    ctx: CGContext,
    rect: CGRect,
    value: String?,
    isGiven: Bool,
    isSelected: Bool = false,
    primaryMarks: [Int] = [],
    secondaryMarks: [Int] = []
) {
    ctx.saveGState()
    
    // Cell background
    if isSelected {
        ctx.setFillColor(red: 0.88, green: 0.97, blue: 0.0, alpha: 1.0) // neon electric lime
        ctx.fill(rect)
    } else if isGiven {
        ctx.setFillColor(red: 0.82, green: 0.99, blue: 0.98, alpha: 1.0) // #D1FDF9
        ctx.fill(rect)
    } else {
        ctx.setFillColor(red: 1.0, green: 1.0, blue: 1.0, alpha: 1.0) // White
        ctx.fill(rect)
    }
    
    // Thin cell border
    ctx.setStrokeColor(red: 0.70, green: 0.85, blue: 0.83, alpha: 1.0)
    ctx.setLineWidth(1.5)
    ctx.stroke(rect)
    
    // Draw value if present
    if let v = value, !v.isEmpty {
        let fontColor = isSelected ? CGColor(red: 0.0, green: 0.0, blue: 0.0, alpha: 1.0) :
            (isGiven ? CGColor(red: 0.25, green: 0.43, blue: 0.52, alpha: 1.0) : CGColor(red: 0.0, green: 0.0, blue: 0.0, alpha: 1.0))
        drawText(ctx: ctx, text: v, x: rect.midX, y: rect.minY + rect.height * 0.20, fontSize: rect.height * 0.62, bold: true, color: fontColor, alignCenter: true)
    } else {
        // Primary pencil marks (centered)
        if !primaryMarks.isEmpty {
            let marksStr = primaryMarks.map { String($0) }.joined(separator: " ")
            let pColor = CGColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 1.0)
            drawText(ctx: ctx, text: marksStr, x: rect.midX, y: rect.minY + rect.height * 0.35, fontSize: rect.height * 0.24, bold: true, color: pColor, alignCenter: true)
        }
        // Secondary pencil marks (corners)
        if !secondaryMarks.isEmpty {
            let sColor = CGColor(red: 0.35, green: 0.40, blue: 0.45, alpha: 1.0)
            for m in secondaryMarks {
                let cornerPos: CGPoint
                let cornerSize = rect.height * 0.20
                switch m {
                case 1: cornerPos = CGPoint(x: rect.minX + 16, y: rect.maxY - cornerSize - 6)
                case 2: cornerPos = CGPoint(x: rect.midX, y: rect.maxY - cornerSize - 6)
                case 3: cornerPos = CGPoint(x: rect.maxX - 16, y: rect.maxY - cornerSize - 6)
                case 7: cornerPos = CGPoint(x: rect.minX + 16, y: rect.minY + 6)
                case 8: cornerPos = CGPoint(x: rect.midX, y: rect.minY + 6)
                case 9: cornerPos = CGPoint(x: rect.maxX - 16, y: rect.minY + 6)
                default: cornerPos = CGPoint(x: rect.minX + 16, y: rect.minY + 6)
                }
                drawText(ctx: ctx, text: String(m), x: cornerPos.x, y: cornerPos.y, fontSize: cornerSize, bold: true, color: sColor, alignCenter: (m == 2 || m == 8))
            }
        }
    }
    
    ctx.restoreGState()
}

func drawInteractiveBoard(ctx: CGContext, boardRect: CGRect) {
    ctx.saveGState()
    
    // Outer shadow
    ctx.setShadow(offset: CGSize(width: 0, height: -25), blur: 60, color: CGColor(red: 0.0, green: 0.0, blue: 0.0, alpha: 0.5))
    let bgPath = CGPath(roundedRect: boardRect.insetBy(dx: -16, dy: -16), cornerWidth: 28, cornerHeight: 28, transform: nil)
    ctx.addPath(bgPath)
    ctx.setFillColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 1.0) // Board border teal
    ctx.fillPath()
    ctx.restoreGState()
    
    // Board content
    let cellSize = boardRect.width / 9.0
    
    // Classic uniquely solvable Sudoku puzzle clues:
    // "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
    let puzzleClues = [
        [5, 3, 0, 0, 7, 0, 0, 0, 0],
        [6, 0, 0, 1, 9, 5, 0, 0, 0],
        [0, 9, 8, 0, 0, 0, 0, 6, 0],
        [8, 0, 0, 0, 6, 0, 0, 0, 3],
        [4, 0, 0, 8, 0, 3, 0, 0, 1],
        [7, 0, 0, 0, 2, 0, 0, 0, 6],
        [0, 6, 0, 0, 0, 0, 2, 8, 0],
        [0, 0, 0, 4, 1, 9, 0, 0, 5],
        [0, 0, 0, 0, 8, 0, 0, 7, 9]
    ]
    
    // Player entered some values
    let userEntries: [String: Int] = [
        "0,2": 4,
        "0,3": 6,
        "2,0": 1,
        "4,1": 5,
        "4,4": 9,
        "4,7": 2
    ]
    
    for row in 0..<9 {
        for col in 0..<9 {
            // Note: in CoreGraphics, y=0 is at bottom
            // We want row 0 at top, row 8 at bottom
            let drawRow = 8 - row
            let cellRect = CGRect(
                x: boardRect.minX + CGFloat(col) * cellSize,
                y: boardRect.minY + CGFloat(drawRow) * cellSize,
                width: cellSize,
                height: cellSize
            )
            
            let clue = puzzleClues[row][col]
            if clue > 0 {
                drawBoardCell(ctx: ctx, rect: cellRect, value: String(clue), isGiven: true)
            } else if let u = userEntries["\(row),\(col)"] {
                let isSel = (row == 4 && col == 4) // Highlight active cell
                drawBoardCell(ctx: ctx, rect: cellRect, value: String(u), isGiven: false, isSelected: isSel)
            } else {
                // Show dual pencil marks on selected empty cells
                var pMarks: [Int] = []
                var sMarks: [Int] = []
                if row == 0 && col == 6 {
                    pMarks = [1, 2]
                    sMarks = [1, 4]
                } else if row == 1 && col == 1 {
                    pMarks = [2, 4]
                    sMarks = [2, 7]
                } else if row == 3 && col == 3 {
                    pMarks = [5, 9]
                } else if row == 5 && col == 5 {
                    sMarks = [4, 8]
                }
                drawBoardCell(ctx: ctx, rect: cellRect, value: nil, isGiven: false, primaryMarks: pMarks, secondaryMarks: sMarks)
            }
        }
    }
    
    // Thick sector lines (3x3 grid)
    ctx.saveGState()
    ctx.setStrokeColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 1.0)
    ctx.setLineWidth(5.0)
    for i in 0...3 {
        let offset = CGFloat(i * 3) * cellSize
        // Vertical
        ctx.move(to: CGPoint(x: boardRect.minX + offset, y: boardRect.minY))
        ctx.addLine(to: CGPoint(x: boardRect.minX + offset, y: boardRect.maxY))
        ctx.strokePath()
        // Horizontal
        ctx.move(to: CGPoint(x: boardRect.minX, y: boardRect.minY + offset))
        ctx.addLine(to: CGPoint(x: boardRect.maxX, y: boardRect.minY + offset))
        ctx.strokePath()
    }
    ctx.restoreGState()
}

func drawKeypadPreview(ctx: CGContext, keypadRect: CGRect) {
    ctx.saveGState()
    let keyW = (keypadRect.width - 4.0 * 16.0) / 5.0
    let keyH = (keypadRect.height - 2.0 * 16.0) / 3.0
    
    // 5x3 buttons: digits 1-9, erase, modes
    let buttons = [
        ["1", "2", "3", "4", "5"],
        ["6", "7", "8", "9", "⌫"],
        ["Value", "Primary", "Secondary", "Hint", "Undo"]
    ]
    
    for row in 0..<3 {
        let drawRow = 2 - row
        for col in 0..<5 {
            let kRect = CGRect(
                x: keypadRect.minX + CGFloat(col) * (keyW + 16.0),
                y: keypadRect.minY + CGFloat(drawRow) * (keyH + 16.0),
                width: keyW,
                height: keyH
            )
            let text = buttons[row][col]
            let isActive = (text == "9" || text == "Primary")
            
            let path = CGPath(roundedRect: kRect, cornerWidth: 16, cornerHeight: 16, transform: nil)
            ctx.addPath(path)
            if isActive {
                ctx.setFillColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 1.0)
            } else {
                ctx.setFillColor(red: 0.10, green: 0.28, blue: 0.30, alpha: 0.9)
            }
            ctx.fillPath()
            
            // Key text
            let textColor = isActive ? CGColor(red: 1.0, green: 1.0, blue: 1.0, alpha: 1.0) : CGColor(red: 0.85, green: 0.95, blue: 0.95, alpha: 1.0)
            let fSize: CGFloat = (text.count > 2) ? 22 : 36
            drawText(ctx: ctx, text: text, x: kRect.midX, y: kRect.minY + (keyH - fSize) / 2.0 + 3.0, fontSize: fSize, bold: true, color: textColor, alignCenter: true)
        }
    }
    ctx.restoreGState()
}

func generateSearchResultAsset(bannerImg: CGImage) {
    let width = 3840
    let height = 2560
    guard let ctx = createOpaqueContext(width: width, height: height) else { return }
    
    // Background gradient
    let bgDark = CGColor(red: 0.02, green: 0.07, blue: 0.09, alpha: 1.0)
    let bgDeep = CGColor(red: 0.04, green: 0.16, blue: 0.18, alpha: 1.0)
    drawLinearGradient(ctx: ctx, rect: CGRect(x: 0, y: 0, width: width, height: height),
                       startColor: bgDeep, endColor: bgDark,
                       startPoint: CGPoint(x: 0, y: height), endPoint: CGPoint(x: width, y: 0))
    
    // Ambient radial glow behind board
    drawRadialGradient(ctx: ctx, center: CGPoint(x: 1300, y: 1200), startRadius: 150, endRadius: 1400,
                       startColor: CGColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 0.30),
                       endColor: CGColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 0.0))
    
    // Header Banner Section (top)
    let headerY: CGFloat = 2100
    let emblemSize: CGFloat = 270
    let emblemRect = CGRect(x: 280, y: headerY, width: emblemSize, height: emblemSize)
    
    // Emblem background squircle
    ctx.saveGState()
    ctx.setShadow(offset: CGSize(width: 0, height: -10), blur: 30, color: CGColor(red: 0.0, green: 0.0, blue: 0.0, alpha: 0.5))
    let emblemRadius = emblemSize * 0.22
    let emblemPath = CGPath(roundedRect: emblemRect, cornerWidth: emblemRadius, cornerHeight: emblemRadius, transform: nil)
    ctx.addPath(emblemPath)
    ctx.setFillColor(red: 70.0/255.0, green: 198.0/255.0, blue: 189.0/255.0, alpha: 1.0)
    ctx.fillPath()
    ctx.restoreGState()
    ctx.draw(bannerImg, in: emblemRect)
    
    // Header text
    let titleX: CGFloat = 600
    let white = CGColor(red: 1.0, green: 1.0, blue: 1.0, alpha: 1.0)
    let cyan = CGColor(red: 0.30, green: 0.88, blue: 0.82, alpha: 1.0)
    
    let titleFont = CTFontCreateWithName("HelveticaNeue-Bold" as CFString, 88, nil)
    let titleAttr = NSAttributedString(string: "OpenSudoku", attributes: [
        NSAttributedString.Key(kCTFontAttributeName as String): titleFont,
        NSAttributedString.Key(kCTForegroundColorAttributeName as String): white
    ])
    let titleLine = CTLineCreateWithAttributedString(titleAttr as CFAttributedString)
    var ascent: CGFloat = 0, descent: CGFloat = 0, leading: CGFloat = 0
    let titleWidth = CTLineGetTypographicBounds(titleLine, &ascent, &descent, &leading)
    
    // Draw "OpenSudoku" title
    ctx.saveGState()
    ctx.textPosition = CGPoint(x: titleX, y: headerY + 140)
    CTLineDraw(titleLine, ctx)
    ctx.restoreGState()
    
    // Draw "COMMUNITY EDITION" badge pill with clean spacing to prevent any overlap
    let badgeX = titleX + titleWidth + 35
    let badgeW: CGFloat = 430
    let badgeH: CGFloat = 54
    let badgeY = headerY + 140 + (ascent - descent - badgeH) / 2.0
    drawPill(ctx: ctx, text: "COMMUNITY EDITION", rect: CGRect(x: badgeX, y: badgeY, width: badgeW, height: badgeH),
             bgColor: CGColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 0.40),
             textColor: cyan, fontSize: 22)
    
    drawText(ctx: ctx, text: "The Pure, Ad-Free Sudoku Experience • 100% Free & Offline",
             x: titleX, y: headerY + 65, fontSize: 34, bold: false,
             color: CGColor(red: 0.84, green: 0.94, blue: 0.94, alpha: 1.0))
    
    // Top Right Badges
    let badge1 = CGRect(x: 2460, y: headerY + 80, width: 440, height: 60)
    let badge2 = CGRect(x: 2940, y: headerY + 80, width: 620, height: 60)
    drawPill(ctx: ctx, text: "ZERO ADS & TRACKERS", rect: badge1, bgColor: CGColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 0.4), textColor: cyan, fontSize: 20)
    drawPill(ctx: ctx, text: "DUAL PENCIL MARKS & HINTS", rect: badge2, bgColor: CGColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 0.4), textColor: cyan, fontSize: 20)
    
    // Left: Realistic Sudoku Board Mockup
    let boardSize: CGFloat = 1450
    let boardRect = CGRect(x: 280, y: 440, width: boardSize, height: boardSize)
    drawInteractiveBoard(ctx: ctx, boardRect: boardRect)
    
    // Bottom: Keypad Preview under board
    let keypadRect = CGRect(x: 280, y: 140, width: boardSize, height: 240)
    drawKeypadPreview(ctx: ctx, keypadRect: keypadRect)
    
    // Right Side: Feature Highlight Cards
    let cardX: CGFloat = 1860
    let cardW: CGFloat = 1700
    let cardH: CGFloat = 330
    let cardSpacing: CGFloat = 40
    let startCardY: CGFloat = 1650
    
    struct FeatureCard {
        let title: String
        let desc: String
        let tag: String
    }
    
    let features: [FeatureCard] = [
        FeatureCard(
            title: "Dual Pencil Marks System",
            desc: "Primary centered marks for candidates and Secondary corner marks for edge techniques. Fully customizable with Positional and Corners-First modes.",
            tag: "ADVANCED SOLVING"
        ),
        FeatureCard(
            title: "Step-by-Step Intelligent Hints",
            desc: "Never get stuck again. Progressive guidance explains the logical deduction—from Naked Singles and Pairs to X-Wing, Swordfish, and Turbot Skyscraper.",
            tag: "SMART SOLVER"
        ),
        FeatureCard(
            title: "Custom Folders & SUID Sharing",
            desc: "Browse and manage unlimited puzzle collections. Share and import exact boards instantly with Sudoku Unique IDs (SUID) and .opensudoku XML files.",
            tag: "FOLDER MANAGEMENT"
        ),
        FeatureCard(
            title: "Multiple Ergonomic Input Modes",
            desc: "Choose your play style: Cell-first ('Select on tap'), Digit-first ('Insert on tap'), or convenient Pop-up dial. Complete with tactile haptics & audio chimes.",
            tag: "TAILORED CONTROLS"
        ),
        FeatureCard(
            title: "Authentic Themes & Full Parity",
            desc: "Enjoy the iconic OpenSudoku Teal palette, AMOLED Dark, Paper, and High Contrast themes. Completely free and open-source forever.",
            tag: "100% FREE & PRIVACY"
        )
    ]
    
    for (idx, f) in features.enumerated() {
        let currentY = startCardY - CGFloat(idx) * (cardH + cardSpacing)
        let cRect = CGRect(x: cardX, y: currentY, width: cardW, height: cardH)
        
        ctx.saveGState()
        let cPath = CGPath(roundedRect: cRect, cornerWidth: 26, cornerHeight: 26, transform: nil)
        ctx.addPath(cPath)
        ctx.setFillColor(red: 0.05, green: 0.17, blue: 0.20, alpha: 0.90)
        ctx.fillPath()
        
        // Border
        ctx.addPath(cPath)
        ctx.setStrokeColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 0.40)
        ctx.setLineWidth(2.5)
        ctx.strokePath()
        ctx.restoreGState()
        
        // Category Tag
        let tagRect = CGRect(x: cardX + 45, y: currentY + cardH - 68, width: 280, height: 44)
        drawPill(ctx: ctx, text: f.tag, rect: tagRect, bgColor: CGColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 0.35), textColor: cyan, fontSize: 17)
        
        // Title
        drawText(ctx: ctx, text: f.title, x: cardX + 45, y: currentY + cardH - 126, fontSize: 40, bold: true, color: white)
        
        // Wrapped Description (larger font, cleanly wrapped inside card box)
        let descRect = CGRect(x: cardX + 45, y: currentY + 24, width: cardW - 90, height: 115)
        drawWrappedText(ctx: ctx, text: f.desc, rect: descRect, fontSize: 32, bold: false, color: CGColor(red: 0.86, green: 0.94, blue: 0.94, alpha: 1.0), lineHeight: 44)
    }
    
    _ = saveOpaquePNG(ctx: ctx, to: "assets/app_store/AppStore_SearchResult_Asset_3840x2560.png")
}

// -------------------------------------------------------------
// 3. GENERATE UNIVERSAL CREATIVE ASSET (5244 x 2950)
// -------------------------------------------------------------
func generateUniversalAsset(bannerImg: CGImage) {
    let width = 5244
    let height = 2950
    guard let ctx = createOpaqueContext(width: width, height: height) else { return }
    
    // Gradient
    let bgDark = CGColor(red: 0.02, green: 0.06, blue: 0.08, alpha: 1.0)
    let bgDeep = CGColor(red: 0.04, green: 0.17, blue: 0.19, alpha: 1.0)
    drawLinearGradient(ctx: ctx, rect: CGRect(x: 0, y: 0, width: width, height: height),
                       startColor: bgDeep, endColor: bgDark,
                       startPoint: CGPoint(x: 0, y: height), endPoint: CGPoint(x: width, y: 0))
    
    // Ambient radial glow
    drawRadialGradient(ctx: ctx, center: CGPoint(x: 1800, y: 1500), startRadius: 200, endRadius: 2200,
                       startColor: CGColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 0.35),
                       endColor: CGColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 0.0))
    
    // Decorative watermark
    drawFaintSudokuWatermark(ctx: ctx, rect: CGRect(x: 3600, y: -200, width: 2000, height: 2000), alpha: 0.04)
    drawFaintSudokuWatermark(ctx: ctx, rect: CGRect(x: -400, y: 1200, width: 1800, height: 1800), alpha: 0.04)
    
    // Main Brand Section (Left)
    let emblemSize: CGFloat = 1100
    let emblemX: CGFloat = 450
    let emblemY: CGFloat = CGFloat(height) / 2.0 - emblemSize / 2.0
    
    ctx.saveGState()
    ctx.setShadow(offset: CGSize(width: 0, height: -25), blur: 60, color: CGColor(red: 0.0, green: 0.0, blue: 0.0, alpha: 0.6))
    let emblemRadius = emblemSize * 0.22
    let emblemRect = CGRect(x: emblemX, y: emblemY, width: emblemSize, height: emblemSize)
    let emblemPath = CGPath(roundedRect: emblemRect, cornerWidth: emblemRadius, cornerHeight: emblemRadius, transform: nil)
    ctx.addPath(emblemPath)
    ctx.setFillColor(red: 70.0/255.0, green: 198.0/255.0, blue: 189.0/255.0, alpha: 1.0)
    ctx.fillPath()
    ctx.restoreGState()
    ctx.draw(bannerImg, in: emblemRect)
    
    // Center/Right Content
    let textX: CGFloat = 1750
    let centerY: CGFloat = CGFloat(height) / 2.0
    
    let white = CGColor(red: 1.0, green: 1.0, blue: 1.0, alpha: 1.0)
    let cyan = CGColor(red: 0.30, green: 0.88, blue: 0.82, alpha: 1.0)
    
    let badgeRect = CGRect(x: textX, y: centerY + 420, width: 560, height: 74)
    drawPill(ctx: ctx, text: "OFFICIAL COMMUNITY EDITION", rect: badgeRect, bgColor: CGColor(red: 0.0, green: 0.58, blue: 0.53, alpha: 0.4), textColor: cyan, fontSize: 26)
    
    drawText(ctx: ctx, text: "OpenSudoku", x: textX, y: centerY + 220, fontSize: 175, bold: true, color: white)
    drawText(ctx: ctx, text: "Pure Logic • 100% Free • Zero Ads", x: textX, y: centerY + 120, fontSize: 58, bold: false, color: cyan, tracking: 1.5)
    
    // Feature Grid
    let pills = [
        "✓ 100% Free & Open Source",
        "✓ Dual Pencil Marks (Center & Corners)",
        "✓ Step-by-Step Solver Hints",
        "✓ Custom Folders & SUID Sharing",
        "✓ 3 Ergonomic Input Methods",
        "✓ Offline Play & Full Privacy"
    ]
    
    for (idx, p) in pills.enumerated() {
        let col = idx % 2
        let row = idx / 2
        let px = textX + CGFloat(col) * 720.0
        let py = centerY - 60 - CGFloat(row) * 110.0
        drawPill(ctx: ctx, text: p, rect: CGRect(x: px, y: py, width: 680, height: 80), bgColor: CGColor(red: 0.07, green: 0.22, blue: 0.24, alpha: 0.8), textColor: white, fontSize: 30)
    }
    
    _ = saveOpaquePNG(ctx: ctx, to: "assets/app_store/AppStore_Universal_Asset_5244x2950.png")
}

// -------------------------------------------------------------
// MAIN EXECUTION
// -------------------------------------------------------------
print("==> Loading main banner...")
guard let banner = loadBannerImage() else {
    print("Failed to load main banner")
    exit(1)
}

print("==> Generating Product Page Header Asset (3840x1646)...")
generateHeaderAsset(bannerImg: banner)

print("==> Generating Search Result Asset (3840x2560)...")
generateSearchResultAsset(bannerImg: banner)

print("==> Generating Universal Creative Asset (5244x2950)...")
generateUniversalAsset(bannerImg: banner)

print("==> Finished generating App Store Connect assets!")
