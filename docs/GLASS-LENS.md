# 1.5.1: live optical tab lens

The user's reference showed a raised circular/oval lens inside the floating navigation bar, bending the underlying icons and labels. The previous bar had backdrop frost and rim lighting only; it did **not** have this inner optical object.

## New rendering path (Apple-inspired theme only)

1. Capture the **current bar surface and actual accessible Material destination children** into a reusable, bar-sized bitmap. This does not replace semantics or paint fake icon copies detached from the tab state.
2. Draw that scene normally.
3. Within a small circular/elliptical selection lens, redraw the scene with a 96×24 convex texture mesh. Central source vertices expand by up to 1.33× under touch, smoothly returning to identity at the rim. This geometrically magnifies and bends actual icon/label/background pixels, rather than filling a translucent selection circle.
4. Add restrained body tint, curved inner shade, gradient rim reflection and a narrow shoulder glint. No proprietary Apple renderer, physical Snell simulation, environment/camera reflections or chromatic dispersion is claimed.
5. Tapping moves the lens to the selected item's **measured** center with a bounded 380 ms overshoot settle and mild stretch. Horizontal drag follows the finger and commits the nearest tab on release; cancel returns without committing. Measured child positions preserve RTL behavior. TalkBack touch exploration retains standard menu handling instead of interpreting exploration as dragging.

The bar scene is erased for every capture; the lens and previous output are never sampled. Scratch storage is reused until size changes, then released/recreated, and released on detach. No screenshot permissions, screen-recording service, background thread, sensor or native dependency is added. At the 440 dp width cap, storage is proportional to the small bar rectangle, not the full screen. Device frame timing is not benchmarked here; live software child capture has a cost and should be checked on a physical phone.

## Fallbacks and access

- Material You, ColorOS and Xiaomi retain their existing navigation rendering.
- **Reduce glass transparency** disables both backdrop capture and the inner optical lens, retaining opaque accessible navigation.
- **Reduce in-app interface motion** or disabled system animators make tab changes immediate, without automatic overshoot/stretch. A user-controlled drag remains direct manipulation.
- Android 12/API31 uses the same Canvas mesh path; no API33-only RuntimeShader requirement.
- Content cards remain non-glass. Only the navigation layer receives this treatment.

## Evidence and limits

Apple's own WWDC25 session describes lensing as the defining distinction from earlier scattered/blurred materials, and its HIG reserves the material for navigation/control layers:

- https://developer.apple.com/videos/play/wwdc2025/219/ (1:55–2:55)
- https://developer.apple.com/design/human-interface-guidelines/materials

Android's Canvas texture-mesh API supplies the independent implementation primitive:

- https://developer.android.com/reference/android/graphics/Canvas#drawBitmapMesh(android.graphics.Bitmap,int,int,float%5B%5D,int,int%5B%5D,int,android.graphics.Paint)

Search also located third-party recreations describing movable magnifying lenses. Their marketing claims/measurements were not treated as Apple's algorithm, and no implementation code/assets were copied.

Tests check convex-mesh enlargement, finite/non-folding geometry and edge clamps; drag selection/cancellation; API31 opaque/reduced-motion navigation; and real native-Skia pixels proving a bright source stripe is displaced into an originally dark pixel, with unchanged out-of-lens pixels and deterministic repeated rendering. These are stronger than merely checking a view inflates, but do **not** certify identical UIKit optics or physical-device performance. Launcher hooks are unrelated and unchanged by this UI feature.
