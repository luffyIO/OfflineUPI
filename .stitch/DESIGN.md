# Design System: Monee (Offline UPI)
**Project ID:** pending-stitch-creation

## 1. Visual Theme & Atmosphere
Dark luxury finance app — deep blacks, gold accents, minimal typography. Sophisticated, minimal, high-contrast design with generous whitespace and subtle animations. Offline-first credit card management with *99# USSD payments.

## 2. Color Palette & Roles
- **Background** (#0A0A0A) – Near-black background, deep black canvas
- **Surface** (#121212) – Slightly lighter dark surface
- **Surface Variant** (#1C1C1C) – Card surface, elevated containers
- **Surface Elevated** (#222222) – Elevated card surfaces
- **Text Primary** (#FFFFFF) – Pure white for headings and primary text
- **Text Secondary** (#B3B3B3) – Light gray for secondary text
- **Text Tertiary** (#808080) – Muted gray for captions and metadata
- **Primary Accent** (#D4AF37) – Gold for primary buttons, active states, accents
- **Gold Light** (#E6C26E) – Pressed states for gold elements
- **Gold Dark** (#B8902F) – Disabled states for gold elements
- **Secondary** (#1B263B) – Royal blue for secondary actions
- **Success** (#4CAF50) – Green for success states, positive balances
- **Error** (#F44336) – Red for error states, outstanding balances
- **Warning** (#FFFF9800) – Orange for warnings

## 3. Typography Rules
- Headings: Bold, large sizes (28-56sp), primary color
- Labels: SemiBold, 14-16sp, primary color with high contrast
- Body: Medium, 12-14sp, text secondary
- Captions: Regular, 10-12sp, text tertiary

## 4. Component Stylings
* **Buttons (Primary):** Gradient background (Gold → GoldLight), rounded corners (24dp/RadiusLg), white text, SemiBold, height 48-56dp
* **Buttons (Secondary):** Outlined, thin border (1.5dp, 50% alpha primary), transparent fill, primary text, SemiBold
* **Cards:** Surface variant background, rounded corners (12-24dp), no heavy shadows, subtle dividers
* **Inputs:** Outlined, rounded corners (12dp), labeled, primary text color
* **Icons:** Filled material icons, sized 20-24dp, tinted to primary/secondary

## 5. Layout Principles
- Bottom Navigation: Row-based with 5-6 tabs, active state highlighted in gold
- Whitespace: Generous, Xs(4dp)/Sm(8dp)/Md(16dp)/Lg(24dp)/Xl(32dp)
- Dividers: Very subtle (alpha 0.08 on surface)
- Empty states: Centered icon in soft background circle, centered title/description, optional primary action
- Animations: FastOutSlowIn easing, durations Fast(150ms)/Normal(300ms)/Slow(500ms)

## 6. Design System Notes for Stitch Generation
**Copy this block into every baton prompt:**

**DESIGN SYSTEM (REQUIRED):**
- Platform: Mobile, Compose-first
- Theme: Dark, luxury, minimal, sophisticated
- Background: Near-black (#0A0A0A)
- Primary Accent: Gold (#D4AF37) for buttons, accents, active states
- Text Primary: Pure white (#FFFFFF)
- Text Secondary: Light gray (#B3B3B3)
- Surface: Slightly lighter dark (#121212)
- Surface Variant: Card surface (#1C1C1C)
- Font: System sans-serif, clean and modern
- Layout: Rounded corners (10dp-24dp), generous whitespace, subtle dividers
- Buttons: Primary = gold gradient, Secondary = outlined thin border
- Cards: Surface variant, no heavy shadows, rounded corners
