# Gradient direction

Read this before you mirror a gradient in an Arabic layout, or "fix" one that looks wrong in a
right-to-left frame.

Every gradient in this app is anchored to the physical top-left of the surface it fills, in both
languages. That is the convention, it is not a defect, and most of the time it is the correct
behaviour. This page says why, so the next direction pass does not undo it one card at a time.

## Why this page exists

While rebuilding the notifications screen, the hero card's unread bar measured 2.92:1 against the
card's own emerald edge, just under the 3:1 a state mark needs. The obvious fix was to mirror the
card's gradient in Arabic so its navy end sat under the mint bar: that measured 7.80:1. It was
rejected, because the card would then have been the only surface in the app whose gradient ran the
other way from the avatars directly beneath it. The bar went white instead (5.51:1) and the card
was left exactly as it was drawn.

The lesson is the rule: when a mark does not read on a gradient, change the mark, not the surface.

## How Compose anchors a gradient

`Brush.linearGradient(colors)` with no `start` and no `end` resolves to the drawing area's top-left
and bottom-right in physical pixels. Layout direction does not move it: an Arabic screen mirrors the
composition, not the brush's coordinates. The only gradients in this app that set `start` and `end`
explicitly are the icon fills, where both are in the artwork's own viewport.

## The five kinds

Twenty call sites in eight files at the time of writing. Each kind has a reason of its own.

### 1. Icon artwork (8 sites, `ui/components/YpIcons.kt`)

The gradient is a fill inside vector path data: the Talk mark's three paths, the wordmark's chevron,
and the other logo mark. Its direction is baked into the artwork's viewport, and one path is a
deliberate "glass overlap" gradient that makes two bubbles read as overlapping.

- Wrong: mirroring these in Arabic. It flips the artwork's own light and, on two of them, the brand
  mark itself.
- Right: leave them. A logo is not a layout element.

### 2. Animated shimmer (1 site, `ui/components/RedesignedComponents.kt:48`)

The skeleton loader's sweep. Its gradient is translated along x by an animation, so its direction
belongs to the animation, not to the layout. Nothing to decide.

### 3. Card sheens (4 sites: `DetailTokens.kt:175` and `:218`, `FourTheme.kt:159` and `:185`)

The glass cards' white-to-transparent fill, 9% to 3% on dark and 74% to 48% on light. These encode
a light source: a sheet lit from the top-left. That is not a claim about reading order, so mirroring
it would be wrong for a reason that has nothing to do with Arabic, and it would put the sheen out of
step with the header's own top edge.

- Wrong: mirroring a sheen "because the app is in Arabic now".
- Right: leave it. A highlight is light, not text.

These four are also theme tokens: one change here repaints every glass card in the app.

### 4. Near-flat avatar fills (3 sites: `EditAccountScreen.kt:542`, `ProfileScreen.kt:290`,
`UserProfileScreen.kt:211`)

Fallbacks behind an avatar image, inside a circle: crimson to crimson ten values apart, mint to navy,
pale mint to pale mint. Mirroring them changes nothing visible.

### 5. Direction-neutral surfaces (4 sites: `ProfileScreen.kt:268`, `UserProfileScreen.kt:194`,
`NotificationsScreen.kt:667` and `:865`)

The 112dp cover banners (green, green, indigo) and the two on the notifications screen, the Talk
avatar and the hero card. No text on any of them, nothing to read left to right. These are the only
surfaces where a mirroring argument even applies, and it is a brand choice rather than a defect:
mirroring a banner would put the indigo end where an Arabic reader's eye starts instead of where it
leaves. Do not change them in a direction pass; if that choice is ever made, it is made deliberately
and in one place.

## Checking a gradient without guessing

Render a frame in Arabic and sample pixels on both edges of the surface.

- Right: the card's left edge reads navy and its right edge emerald, in a right-to-left frame, so
  the brush is anchored physically.
- Wrong: assuming the gradient mirrored because the layout did. It did not, and a contrast decision
  built on that assumption changes the design for no gain.

The counts above are call sites, not visible surfaces: the sheens are shared theme tokens, and the
two banner gradients are duplicated verbatim in two screens.
