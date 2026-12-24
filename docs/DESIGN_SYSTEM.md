# KrishiMitra Design System (Expo + React Native + TypeScript)

An offline-first **Android** mobile app built for farmers in Wade village (Chalisgaon, Jalgaon) using **Expo Router + React Native + TypeScript** — zero AI-slop gradients, zero emoji chrome, full light/dark parity, continuous corners, Reanimated UI-thread motion, and Marathi/Hindi/English support.

## 1. Color Tokens (1 Locked Accent + 1 Warm-Stone Grey Family)

| Role | Light | Dark | Notes |
| --- | --- | --- | --- |
| Background (`bg`) | `#F7F5F0` | `#12110F` | Warm paper / charcoal-stone |
| Surface (`surface`) | `#FFFFFF` | `#1C1B18` | Cards, inputs, bottom sheet |
| Subtle Surface (`surfaceSubtle`) | `#EFECE5` | `#262420` | Segmented tracks, tags, skeletons |
| Border (`border`) | `#E2DDD3` | `#33302B` | Warm hairline dividers |
| Text (`text`) | `#1A1916` | `#F4F1EA` | High-contrast primary copy |
| Muted Text (`textMuted`) | `#5E5A52` | `#A8A298` | Secondary metadata |
| **Locked Accent (`accent`)** | `#156A4E` | `#4CD4A4` | Deep forest-teal / mint-teal (`onAccent`: `#FFFFFF` / `#0A241B`) |
| Caution / Avoid Spray (`warn`) | `#B45309` | `#FBBF24` | Functional status only |
| Negative Trend / Alert (`neg`) | `#B91C1C` | `#F87171` | Functional status only |

## 2. Shape Lock Scale (`borderCurve: 'continuous'`)

| Element | Radius |
| --- | --- |
| Cards & bottom sheet | `16` |
| Search & filter inputs | `12` |
| Buttons, pills, segmented controls | `9999` |
| Small metadata tags | `8` |

## 3. Offline Cartography CVD-Safe Palette (`react-native-svg`)

- **Origin:** Wade Village (`20.46°N, 75.01°E`) rendered with a diamond origin pin in `accent` and concentric `50 km`, `100 km`, `200 km` dashed range rings.
- **Regional context:** Simplified Maharashtra / MP / Gujarat border reference lines + graticule + scale bar + north arrow.
- **Sequential Price Quantiles (Blue → Gold, never red-green):**
  - Light: Low `#6BAED6`, Mid `#2171B5`, High `#084594`
  - Dark: Low `#38BDF8`, Mid `#60A5FA`, High `#FDE047`
- **Interaction:** `Gesture.Simultaneous(Gesture.Pan(), Gesture.Pinch())` driven on the UI thread via Reanimated shared values, 1-tap Reset to Wade button, tap any marker for `MarketDetailSheet`.

## 4. Typography & Native Craft

- **System typeface** with comfortable line heights for Devanagari matras (`22pt` on `15pt` body).
- **Display tracking:** `-0.4` on headings/prices.
- **Numbers:** `fontVariant: ['tabular-nums']` on every price, distance, temperature, and date; `selectable` on prices.
- **Icons:** `Ionicons` exclusively (filled active tab / outline inactive tab). Zero emoji in UI chrome.
- **Touch targets:** Minimum `44–48dp` on interactive controls.
- **Lists:** `@shopify/flash-list` with `RefreshControl` for smooth scrolling on budget Android devices.

## 5. Motion Vocabulary & Gate Table (`find-animation-opportunities`)

Shared vocabulary in `mobile/theme/motion.ts`:
- `SNAP = { duration: 350, dampingRatio: 1 }` (critically damped, no overshoot)
- `SHEET = { duration: 300, dampingRatio: 0.85 }` (momentum-aware sheet settle)
- `PRESS_MS = 120`

### Approved Motions (5)

| # | Location | Purpose | Frequency | Recipe |
| --- | --- | --- | --- | --- |
| 1 | Buttons & filter chips (`PressScale`) | Feedback | Tens/day | Reanimated scale `0.97` on `onPressIn` (`120ms` ease-out) + `Haptics.impactAsync(Light)` |
| 2 | `MarketDetailSheet` drag-to-dismiss | Spatial consistency | Occasional | `Gesture.Pan()` on UI thread, rubber-band upward, velocity handoff into `withSpring`, dismiss when `offset > H * 0.28 \|\| velocityY > 800`, cross-fade when `useReducedMotion()` is true |
| 3 | Map pan & pinch zoom | Direct manipulation | Occasional | `Gesture.Simultaneous(Pan, Pinch)` via Reanimated shared values on UI thread |
| 4 | Loading skeleton cards | State indication | Occasional | Gentle opacity pulse (disabled when `useReducedMotion()` is true) |
| 5 | Language & sort segmented selection | Feedback + state indication | Tens/day | `Haptics.selectionAsync()` + crisp active fill transition |

### Rejected Candidates (4)

- **Tab bar view switching** — *Rejected: 100+/day core navigation. Instant swap, never slide.*
- **Market list card staggered entrances** — *Rejected: delays reading live prices.*
- **Market list row `:active` scale** — *Rejected: background highlight only, never scale on list rows.*
- **Decorative map marker bounce / bar growth** — *Rejected: functional data the user is scanning.*
