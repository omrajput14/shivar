# KrishiMitra Design System (Redesign v2)

Built with **`ux-researcher-designer`**, **`ui-design-system`**, and **`ui-ux-pro-max`** (Organic Biophilic — Earth Canopy + Sunlit Linen + Harvest Gold) for farmers in Wade village (Chalisgaon, Jalgaon).

## 1. UX Persona & Key Fixes (`ux-researcher-designer`)

- **Primary Persona:** Village grower (Banana, Onion, Tomato, Cotton, Maize) on a budget `720×1600` Android phone, patchy 3G/4G, bright outdoor sunlight, Marathi/Hindi first.
- **Jobs-to-be-done & v2 Fixes:**
  1. **Compare nearby mandi rates fast** → Compact pinned Canopy header (Crop segmented tabs + Search + Sort toggle); regional pills (`सर्व / महाराष्ट्र / मध्य प्रदेश / गुजरात`); nearest-first sorting across all varieties so `Chalisgaon`, `Nandgaon`, `Jalgaon`, `Yawal`, and `Lasalgaon` appear immediately.
  2. **Check spray timing in 2 seconds** → Full-color atmospheric weather hero (Deep Canopy when safe, Warm Amber when rain/wind risk) + unified single-card 7-day forecast with thermal bars and `योग्य / टाळा` badges.
  3. **Scan a sick plant without jargon** → Camera-first Canopy hero (`Take Photo` / `Gallery`) + 3-step visual guide + 2-column Water/Fertilizer cards + health status ribbon + offline history + `expo-speech` readout.
  4. **Track crop stages without typing** → Task-first Planner overview + 1-tap quick-start crop cards + modal bottom sheet + live weather spray warnings + crop progress bar.

## 2. Color Tokens (`ui-design-system`, WCAG AA >= 4.5:1)

| Role | Light | Dark |
| --- | --- | --- |
| Background (`bg`) | `#F3F1EB` | `#0E1210` |
| Surface (`surface`) | `#FFFFFF` | `#161C19` |
| Subtle Surface (`surfaceSubtle`) | `#EAE6DC` | `#1F2723` |
| Tinted Surface (`surfaceTint`) | `#EBF5EE` | `#14291E` |
| Border (`border`) | `#DFDBD0` | `#27312C` |
| Text (`text`) | `#111814` | `#F3F6F4` |
| Muted Text (`textMuted`) | `#4B5550` | `#9BA8A1` |
| Deep Canopy Hero (`heroBg`) | `#14532D` | `#0D2B1B` |
| Warning Hero (`heroWarnBg`) | `#92400E` | `#78350F` |
| Primary Accent (`accent`) | `#15803D` | `#34D399` |
| Harvest Gold (`gold` / `goldBright`) | `#B45309` / `#F59E0B` | `#FBBF24` |
| Alert (`neg`) | `#DC2626` | `#F87171` |

## 3. Shape, Rhythm & Accessibility (`ui-ux-pro-max`)

- **Shape Scale (`borderCurve: 'continuous'`):** `xl: 22`, `card: 18`, `input: 14`, `pill: 9999`, `tag: 8`.
- **Spacing:** 4/8dp rhythm (`xs: 4`, `sm: 8`, `md: 12`, `lg: 16`, `xl: 20`, `xxl: 24`).
- **Touch targets:** Minimum `44–52dp` on primary buttons, generous `hitSlop` on compact header/icon controls.
- **Navigation:** 4 peer tabs (`बाजार`, `हवामान`, `स्कॅन`, `नियोजन`) with Material 3 active pill indicator around crisp `Ionicons` (zero emoji in chrome).
- **Numbers:** `fontVariant: ['tabular-nums']` everywhere, `selectable` on prices.
