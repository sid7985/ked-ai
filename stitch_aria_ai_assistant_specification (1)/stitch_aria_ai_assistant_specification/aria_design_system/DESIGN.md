---
name: Aria Design System
colors:
  surface: '#10131b'
  surface-dim: '#10131b'
  surface-bright: '#363941'
  surface-container-lowest: '#0b0e15'
  surface-container-low: '#181b23'
  surface-container: '#1d2027'
  surface-container-high: '#272a32'
  surface-container-highest: '#32353d'
  on-surface: '#e0e2ed'
  on-surface-variant: '#c8c4d7'
  inverse-surface: '#e0e2ed'
  inverse-on-surface: '#2d3038'
  outline: '#928fa0'
  outline-variant: '#474554'
  surface-tint: '#c5c0ff'
  primary: '#c5c0ff'
  on-primary: '#2500a2'
  primary-container: '#8a80ff'
  on-primary-container: '#1f008f'
  inverse-primary: '#5546d7'
  secondary: '#45f0cf'
  on-secondary: '#00382e'
  secondary-container: '#00d3b3'
  on-secondary-container: '#005547'
  tertiary: '#ffb950'
  on-tertiary: '#452b00'
  tertiary-container: '#c28418'
  on-tertiary-container: '#3c2500'
  error: '#ffb4ab'
  on-error: '#690005'
  error-container: '#93000a'
  on-error-container: '#ffdad6'
  primary-fixed: '#e3dfff'
  primary-fixed-dim: '#c5c0ff'
  on-primary-fixed: '#140067'
  on-primary-fixed-variant: '#3c28bf'
  secondary-fixed: '#55fcda'
  secondary-fixed-dim: '#27dfbe'
  on-secondary-fixed: '#00201a'
  on-secondary-fixed-variant: '#005143'
  tertiary-fixed: '#ffddb3'
  tertiary-fixed-dim: '#ffb950'
  on-tertiary-fixed: '#291800'
  on-tertiary-fixed-variant: '#633f00'
  background: '#10131b'
  on-background: '#e0e2ed'
  surface-variant: '#32353d'
typography:
  display-xl:
    fontFamily: Inter
    fontSize: 32px
    fontWeight: '700'
    lineHeight: 40px
    letterSpacing: -0.02em
  display-lg:
    fontFamily: Inter
    fontSize: 26px
    fontWeight: '600'
    lineHeight: 32px
    letterSpacing: -0.01em
  body-lg:
    fontFamily: Inter
    fontSize: 15px
    fontWeight: '400'
    lineHeight: 24px
  body-md:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  code-block:
    fontFamily: JetBrains Mono
    fontSize: 13px
    fontWeight: '400'
    lineHeight: 20px
  label-sm:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '500'
    lineHeight: 16px
    letterSpacing: 0.05em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  base: 4px
  xs: 8px
  sm: 12px
  md: 16px
  lg: 24px
  xl: 32px
  gutter: 16px
  margin-mobile: 20px
---

## Brand & Style
The design system is engineered for a premium AI personal assistant, prioritizing a futuristic, high-utility aesthetic. The brand personality is intelligent, precise, and sophisticated, aiming to evoke a sense of calm reliability and advanced technological capability. 

The visual style blends **Modern Corporate** structure with **Glassmorphism** accents. It utilizes a deep-space dark mode as the foundation to reduce eye strain and provide a canvas for vibrant, glowing focal points. High-clarity typography and subtle depth effects ensure the interface feels expansive yet organized, bridging the gap between a tool and a digital companion.

## Colors
The color palette is built on a hierarchy of deep navy and charcoal tones to establish depth and focus. 

- **Foundation:** `surface-0` is reserved for the global background. Successive surface levels (1-3) are used to indicate elevation and interactive depth.
- **Action & Identity:** The `primary` violet-blue is the signature color for intent and action. It is often accompanied by a `primary-glow` for soft illumination around active AI states.
- **Functional Accents:** `accent-teal` signals success and biological data, `accent-amber` for system warnings, and `accent-rose` for destructive or error states.
- **Typography:** Contrast is strictly managed from `text-primary` for high-impact readability to `text-tertiary` for metadata and disabled states.

## Typography
The typography system uses **Inter** for all primary UI interactions to ensure maximum legibility and a contemporary feel. **JetBrains Mono** is utilized as a secondary functional font for technical data, AI reasoning processes, and code snippets, providing a distinct visual "voice" for the AI's internal logic.

- **Scale:** Large display sizes use tight tracking and bold weights to command attention. 
- **Readability:** Body text is set at 15px to optimize for high-density information displays on mobile devices.
- **Hierarchy:** Use weight shifts (Semi-bold to Regular) rather than drastic size changes to maintain a sophisticated, balanced layout.

## Layout & Spacing
This design system utilizes a **fluid grid** model with a base-4 rhythm. The standard screen margin is 20px to provide a premium, airy feel that avoids content crowding against the device edges.

- **Grid:** A 4-column grid is used for mobile, with 16px gutters.
- **Vertical Rhythm:** Components are spaced using 8px increments. Use 16px (md) for internal component padding and 24px (lg) for separating distinct content sections.
- **Adaptation:** On larger displays, cards should cap at a maximum width and center, while side margins expand to maintain focus on the central AI conversation thread.

## Elevation & Depth
Depth is communicated through a combination of **Tonal Layering** and **Glassmorphism**. 

- **Layering:** Backgrounds use `surface-0`. Standard cards use `surface-1`. Active or floating elements use `surface-2`.
- **Glassmorphism:** Bottom sheets, overlays, and top navigation bars use a semi-transparent blur effect. These elements must have a 70% opacity fill of their respective surface color, a 20px backdrop blur, and a 1px subtle border (`text-tertiary` at 20% opacity) to define the edge against the background.
- **Shadows:** Avoid heavy black shadows. Instead, use soft, colored glows for primary buttons and high-priority AI notifications to suggest luminance rather than physical weight.

## Shapes
The shape language is consistently "Rounded" to soften the technical nature of the AI.

- **Cards & Sheets:** 16px radius for a substantial, friendly presence.
- **Action Elements:** Buttons use a specific 14px radius to distinguish them from structural cards. 
- **Selection Elements:** Chips use a 12px radius, creating a tighter, more pill-like appearance for filtering and tags.
- **Icons:** Use Lucide Icons with a 24dp bounding box and a 2px stroke weight. All icon corners should follow a subtle roundness to match the UI.

## Components
- **Buttons:** Primary buttons use a solid `primary` fill with `text-primary`. High-emphasis buttons should include a soft `primary-glow` outer shadow. 14px corner radius.
- **Cards:** Use `surface-1` or `surface-2`. For AI responses, cards should feature a subtle gradient border or a left-accent line in `primary`. 16px corner radius.
- **Input Fields:** Use `surface-3` with `text-secondary` for placeholders. The active state should feature a 1px `primary` border and a soft inner glow. 12px corner radius.
- **Chips:** Used for suggested replies or categories. Outlined with `text-tertiary` or filled with `surface-2`. 12px corner radius.
- **Lists:** Clean, borderless rows with 16px vertical padding. Use `text-secondary` for supporting text and Lucide Icons for leading elements.
- **AI Progress/Voice:** Use a pulsing `primary-glow` animation. Transitions between states should use spring physics (stiffness: 300, damping: 30) for a fluid, natural feel.