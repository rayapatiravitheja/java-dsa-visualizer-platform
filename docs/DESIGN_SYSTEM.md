# AlgoViz Java — UI/UX Design System

**Document ID:** AVJ-DOC-15  
**Version:** 1.0  
**Date:** 2026-12-05  
**Target Stack:** React 19 + Tailwind CSS + shadcn/ui + Monaco Editor + D3.js/SVG + Framer Motion  
**Project:** AlgoViz Java – AI-Powered Interactive Java Data Structures and Algorithms Learning Platform  
**Author:** Individual Capstone Developer  
**Status:** Approved & Implemented (Step 9 Baseline)  

---

## 1. Design Philosophy & Visual Identity

AlgoViz Java blends **technical developer clarity** (inspired by modern IDEs and clean documentation workspaces) with **high-signal algorithmic visualization** (unambiguous semantic state colors for comparisons, swaps, pivots, pointers, and sorted regions).

### Core Principles
1. **Code & State Side-by-Side:** On desktop, visualizations never hide the Java code they illustrate; synchronized line highlights and variable watch tables sit adjacent to the canvas.
2. **Semantic Color Discipline:** Visualization states use consistent, colorblind-aware hues paired with shape/badge indicators (never color alone).
3. **Calm Surfaces, High-Contrast Focus:** Neutral slate surfaces keep attention on the algorithm canvas, Monaco editor, and console output.
4. **Zero-Friction Keyboard & Theme Parity:** Full light and dark theme parity via CSS custom properties (`hsl(...)`) mapped directly into `shadcn/ui` tokens, plus full keyboard shortcuts.

---

## 2. Color Palette & Light / Dark Themes

All semantic tokens map to CSS variables (`:root` for Light Theme, `.dark` for Dark Theme) consumed by Tailwind CSS and `shadcn/ui`.

### 2.1 Core Surface & Brand Tokens

| Token | Role | Light Mode (Hex / Contrast) | Dark Mode (Hex / Contrast) |
| :--- | :--- | :--- | :--- |
| `--background` | App canvas background | `#F8FAFC` (Slate 50) | `#090D16` (Deep Midnight Slate) |
| `--surface` / `--card` | Elevated panels & cards | `#FFFFFF` | `#111827` (Slate 900) |
| `--surface-muted` | Secondary containers / code chrome | `#F1F5F9` (Slate 100) | `#1E293B` (Slate 800) |
| `--border` | Hairline dividers & panel borders | `#E2E8F0` (Slate 200) | `#283548` |
| `--foreground` | Primary body & heading text | `#0F172A` (Slate 900, >= 14:1 on white) | `#F1F5F9` (Slate 100, >= 13:1 on `#090D16`) |
| `--muted-foreground` | Secondary labels & metadata | `#475569` (Slate 600, >= 5.7:1) | `#94A3B8` (Slate 400, >= 6.1:1) |
| `--primary` | Primary CTA, active nav, Java brand accent | `#2563EB` (Cobalt Blue 600) | `#3B82F6` (Blue 500) |
| `--primary-foreground` | Text on primary button | `#FFFFFF` | `#FFFFFF` |
| `--accent` | Interactive highlights & AI tutor accent | `#4F46E5` (Indigo 600) | `#818CF8` (Indigo 400) |
| `--success` | Passed tests, completed lessons, sorted state | `#15803D` (Green 700) | `#22C55E` (Green 500) |
| `--warning` | Paused/rate-limit notice, fallback AI badge | `#B45309` (Amber 700) | `#F59E0B` (Amber 500) |
| `--destructive` | Compile/runtime errors, timeout, security fail | `#B91C1C` (Red 700) | `#EF4444` (Red 500) |

### 2.2 Algorithm Visualization Semantic Tokens

| Visualization State | Meaning | Light Hex | Dark Hex | Non-Color Cue |
| :--- | :--- | :--- | :--- | :--- |
| `DEFAULT` | Unprocessed element/node | `#CBD5E1` | `#334155` | Solid border |
| `ACTIVE_COMPARE` | Elements currently compared (`COMPARE`) | `#D97706` | `#FBBF24` | Top pointer badge `i/j` + dashed ring |
| `ACTIVE_SWAP` | Elements swapping (`SWAP` / `ROTATE`) | `#DC2626` | `#F87171` | Swap arc arrow + bold label |
| `PIVOT_KEY` | Pivot / search target / root focus | `#7C3AED` | `#A78BFA` | Star/pin marker (`pivot`) |
| `VISITED` | Traversed node/edge (`BFS`/`DFS`/`BST`) | `#0284C7` | `#38BDF8` | Check/order index badge |
| `SORTED_FOUND` | Finalized position or target match | `#16A34A` | `#4ADE80` | Lock/check icon |

---

## 3. Typography

| Role | Font Family | Weights | Scale & Line Height |
| :--- | :--- | :--- | :--- |
| **UI & Headings** | `Inter`, system sans-serif fallback | `400`, `500`, `600`, `700` | `H1: 30px/1.2`, `H2: 24px/1.25`, `H3: 18px/1.35`, `Body: 14px–16px/1.6`, `Caption: 12px/1.4` |
| **Code & Technical** | `JetBrains Mono`, `Fira Code`, monospace | `400`, `500`, `600` | `Monaco: 13px–14px/1.55`, `Variable Watch / Badges: 12px/1.4`, `tabular-nums` enabled |

- **Tabular Numbers (`font-variant-numeric: tabular-nums`):** Mandatory on all comparison/swap counters, array indices, execution timers (`ms`), and analytics percentages so numbers never jitter during step animations.

---

## 4. Spacing, Layout Grid & Responsive Breakpoints

### 4.1 Spacing Scale (`4px` Base Unit)
- `xs = 4px` (`gap-1`), `sm = 8px` (`gap-2`), `md = 16px` (`p-4`), `lg = 24px` (`p-6`), `xl = 32px` (`p-8`), `2xl = 48px` (`py-12`).
- Consistent pane padding: `16px` inside dense IDE/visualizer panels, `24px` inside dashboard cards and lesson prose.
- Border radii: `6px` (`rounded-md`) for inputs/buttons, `10px` (`rounded-lg`) for cards/panels, `12px` (`rounded-xl`) for modals.

### 4.2 Responsive Breakpoints (Tailwind Standard)
| Breakpoint | Width | Layout Behavior |
| :--- | :--- | :--- |
| **Mobile (`< 768px`, default/`sm`)** | `< 768px` | Single-column stacked layout; collapsible drawer sidebar; Visualization/IDE uses **Canvas / Code / Console** tab switcher to preserve touch ergonomics. |
| **Tablet (`768px – 1023px`, `md`)** | `>= 768px` | Collapsible icon rail + stacked split panes (Visualizer top, Synchronized Code + Watch bottom). |
| **Desktop (`1024px – 1279px`, `lg`)** | `>= 1024px` | Persistent sidebar (`240px`, collapsible) + **55/45 split-pane** workspace (Canvas left, Monaco + Watch right). |
| **Wide Desktop (`>= 1280px`, `xl`/`2xl`)** | `>= 1280px` | Comfortable 3-column capability when AI Tutor drawer is docked (`360px` right drawer) without squeezing code lines below ~55 characters. |

---

## 5. Core UI Component Contracts (`shadcn/ui` Mapping)

### 5.1 Buttons
- **Variants:**
  - `primary` (Solid Cobalt Blue) — single primary action per panel (`Run Code`, `Submit`, `Play`, `Register`).
  - `secondary` (Muted Slate surface) — stepping controls (`Step Next`, `Step Prev`, `Reset`, `Save Draft`).
  - `outline` / `ghost` — toolbar controls, theme toggle, speed selector, secondary navigation.
  - `destructive` — admin user suspension, delete draft/content confirmation.
- **Sizes:** `sm` (`32px` height for dense IDE/viz toolbars), `md` (`36px–40px` default), `lg` (`44px` landing CTAs), `icon` (`36px × 36px` minimum touch/click target, `>= 44px` on mobile).
- **States:** Explicit `disabled`, `loading` (inline spinner + `aria-busy="true"`), and `focus-visible` `2px` ring.

### 5.2 Cards
- **Standard Card:** `1px` border (`--border`), `--card` background, subtle shadow in light mode only, clear `CardHeader` (title + priority/difficulty badge), `CardContent`, and optional `CardFooter` action bar.
- **Usage:** Course cards, Topic progress cards, Challenge summary cards, KPI summary tiles (Student/Instructor/Admin dashboards).

### 5.3 Forms & Validation
- Every input carries an explicit `<label>`, `aria-describedby` helper/error message, inline validation state (`--destructive` border + concise explanation), and `disabled` submit state while pending.
- Custom Visualizer Input Bar includes instant syntax/bound hints (`1–30 comma-separated integers`, e.g. `5, 1, 4, 2, 8`) matching backend `BR-002` validation.

### 5.4 Modals, Dialogs & Drawers
- **Confirmation Modal (`AlertDialog`):** Destructive actions (suspend user, demote role, discard unsaved code reset) require explicit title, impact statement, and focus-trapped Confirm/Cancel actions.
- **AI Tutor Slide-Over Drawer (`Sheet`):** Non-blocking right-side drawer (desktop) / bottom-up sheet (mobile) retaining active lesson/challenge/error context without navigating away from the editor or visualizer.
- **Shortcut / Info Modal:** Triggered via `?` button showing keyboard shortcuts for Visualizer and IDE.

### 5.5 Badges & Status Indicators
- **Difficulty:** `EASY` (Green), `MEDIUM` (Amber), `HARD` (Red).
- **Sandbox Verdicts:** `QUEUED`/`RUNNING` (Blue pulse), `ACCEPTED`/`COMPLETED` (Green), `WRONG_ANSWER` (Amber/Red), `COMPILE_ERROR`/`RUNTIME_ERROR`/`TIMEOUT`/`SECURITY_VIOLATION` (Red).
- **AI Source Indicator:** `Live Gemini` (Indigo), `Cached` (Slate/Teal), `Fallback Mode` (Amber notice banner when quota/API degraded).

---

## 6. Accessibility Guidelines (WCAG 2.1 AA Compliance)

1. **Color Contrast:** All text/background pairs meet >= `4.5:1` (`3:1` for large text and graphical visualization borders) across both Light and Dark themes.
2. **Non-Color State Redundancy:** Algorithm visualizations pair color highlights with text badges (`pivot`, `i`, `j`), numeric values inside bars/nodes, and live screen-reader step narration (`aria-live="polite"` summary on step change).
3. **Keyboard Navigation & Focus Management:**
   - Visible `2px` `--primary` focus outline on all interactive elements (`focus-visible`).
   - Full keyboard support for Visualization playback when focused on player container:
     - `Space`: Play / Pause
     - `ArrowRight`: Step Forward
     - `ArrowLeft`: Step Backward
     - `Home` / `End`: Jump to Step 0 / Final Step
   - Full keyboard trap & `Escape` close on all Modals and Drawers.
4. **Reduced Motion Support:** Respect `@media (prefers-reduced-motion: reduce)` by disabling bouncy Framer Motion transitions while keeping crisp instantaneous state updates.
5. **Semantic Landmarks:** Proper `<header>`, `<nav>`, `<main>`, `<aside>`, single `<h1>` per route, and descriptive `aria-label` on all icon-only buttons.
