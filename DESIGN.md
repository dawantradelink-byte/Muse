# Muse Studio design notes

## Visual direction
A calm premium workspace: midnight navy, restrained lime accents, soft ivory surfaces and a purpose-built 3D multi-profile icon. Avoid default neon gradients and decorative glass.

## Palette
- Ink: #102B4F
- Deep navy: #07182E
- Lime: #B8EA45
- Canvas: #F3F6EA
- Muted: #718092
- Mint surface: #E5F6EC

## Interaction rules
- Account cards use a short 220 ms scale/size response.
- Navigation remains Material 3 native.
- Grid is capped at four live WebViews to keep memory predictable.
- Unsupported isolation blocks session launch and explains the recovery step.
- Load errors show a retry action.
- Account deletion requests profile data cleanup and explains WebView's asynchronous behavior.
