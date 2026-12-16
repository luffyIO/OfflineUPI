A premium dark-luxury finance app for Monee — offline-first credit card management with *99# USSD payments, credit score tracking, and rewards. Sophisticated, minimal, high-contrast design with deep blacks and gold accents.

**DESIGN SYSTEM (REQUIRED):**
- Platform: Mobile (Android), Jetpack Compose
- Theme: Dark, luxury, minimal, sophisticated
- Background: Near-black (#0A0A0A)
- Surface: Slightly lighter dark (#121212)
- Surface Variant: Card surface (#1C1C1C)
- Surface Elevated: (#222222)
- Text Primary: Pure white (#FFFFFF)
- Text Secondary: Light gray (#B3B3B3)
- Text Tertiary: Muted gray (#808080)
- Primary Accent: Gold (#D4AF37) for primary buttons, active states, accents
- Gold Light: (#E6C26E) for pressed states
- Gold Dark: (#B8902F) for disabled states
- Secondary: Royal Blue (#1B263B)
- Success: Green (#4CAF50)
- Error: Red (#F44336)
- Warning: Orange (#FFFF9800)
- Border Radius: Small (10dp), Medium (16dp), Large (24dp), Pill (50dp)
- Spacing: Xs (4dp), Sm (8dp), Md (16dp), Lg (24dp), Xl (32dp)
- Animation: Fast (150ms), Normal (300ms), Slow (500ms), FastOutSlowIn easing
- Typography: Bold headings, SemiBold labels, Medium body, Regular secondary text

**Page Structure:**

1. **Home Screen:**
   - Header: "Monee" wordmark (top-left)
   - Credit Score Card: Large score value (56sp), category label below, circular ring progress indicator
   - Balance Row: Monee Balance (left) and Total Outstanding (right) side-by-side
   - Credit Cards List: Row-based cards with bank initial avatar, bank name, masked number, outstanding balance, due date — clickable, with subtle dividers
   - Quick Actions: Two rows of secondary buttons (Pay Bill, Add Card, Check Score, Rewards)
   - Floating Action: Offline Shield badge (WifiOff icon, tappable to toggle offline mode)

2. **Credit Cards Screen:**
   - Header: "Credit Cards" title
   - Summary Row: Outstanding amount + Utilization percentage side-by-side with thin progress line
   - Cards List: Individual card rows (same as home, clickable to pay), each with "Pay Now" gradient button
   - Empty State: MoneeEmptyState with CreditCard icon, "No credit cards", "Add a card to track dues and earn Monee balance", "Add Card" primary button
   - Add Card Dialog: Card Holder Name, Card Number (16 digits), MM/YY expiry, CVV, Bank fields — "Add Card" confirm

3. **Pay Screen:**
   - Header: "Make Payment" with back arrow
   - UPI ID Input field
   - Amount Input field with quick-amount chips (100, 200, 500, 1000)
   - Remarks field
   - Primary "Pay via USSD (*99#)" button with phone icon
   - Info text: "Runs over cellular voice network — no internet used"
   - Success State: Check icon, "Payment Initiated", amount, recipient, "Receipt saved", "Make Another Payment" button

4. **Rewards Screen:**
   - Header: "Monee Balance" title
   - Balance Card: Large balance value with gold gradient background
   - Rewards Catalog: Grid/list of rewards with title, description, coins required, brand name, "Redeem" button
   - Empty states for no rewards / no redemptions

5. **Credit Score Screen:**
   - Header: "Credit Score" with back arrow
   - Circular Gauge: Large score in center of ring, score range (300-900) below
   - Score Change: Previous vs current with up/down trend indicator
   - Score Factors: List of factors with check icons
   - Primary "Refresh Score" button with loading state

6. **Settings Screen:**
   - Sections: Appearance (theme chips), Privacy (hide balances toggle), Security (app lock toggle, biometric), Language, Export (CSV), SMS Auto-Detection, Receipts, Data (Clear All), About
   - Bottom: App Update section with check/download/install buttons and progress bar
   - Footer: Version number

7. **Onboarding Screen (3 slides):**
   - Slide 1: "Pay anyone, anywhere" — offline USSD capability
   - Slide 2: "Offline by design" — no internet permission
   - Slide 3: "Set your PIN" — 4-digit PIN setup with confirmation
   - Progress dots, slide navigation, skip option

8. **App Lock Screen:**
   - Centered lock icon, "Welcome back to Monee", "Unlock to access your payments"
   - Biometric button (primary), "Use PIN instead" text link
   - PIN dots (4 circles that fill), hidden PIN input field
   - Error state banner

9. **Contacts Screen:**
   - Header: "Choose a contact" with back arrow
   - Search field with magnifying glass icon
   - Permission request state if contacts not granted
   - Contact list: avatar circle, name, phone number, chevron — clickable to select payee
   - Empty state for no contacts

10. **Voice Commands Screen:**
    - Header: "Voice commands" with back arrow
    - Explainer card with mic icon
    - State indicator (listening dot + status text)
    - Large circular mic button (gradient background, toggles listening/stop)
    - Confirm/Cancel buttons when in confirming state
    - Example commands list

11. **Scheduled Payments Screen:**
    - Header: "Scheduled payments"
    - Explainer card about offline payment queue
    - "Schedule a payment" primary button
    - Queue list with retry/cancel buttons per item
    - Schedule dialog: UPI ID, amount, remarks, repeat interval days

12. **History Screen:**
    - Header: "History"
    - Summary cards: Spent, Received (respects hide balances)
    - Search bar with clear button
    - Filter chips: All, Payments, Received, Failed
    - Transaction list grouped by day headers
    - Transaction items: icon, recipient name, time, amount, status badge
    - Bottom sheet detail view with share receipt option

**Design Details:**
- Bottom Navigation: Row-based with 5-6 tabs (Home, Cards, Pay, Rewards, Settings, Credit Score), active state highlighted in gold
- Cards: Subtle surface variant background, no heavy shadows, rounded corners (16dp-24dp)
- Buttons: Primary buttons use gold gradient, secondary buttons are outlined with thin border
- Dividers: Very subtle (alpha 0.08 on surface)
- Empty states: Centered icon in soft background circle, centered title/description, optional primary action

---
💡 **Tip:** For consistent designs across multiple screens, create a DESIGN.md file using the `design-md` skill. This ensures all generated pages share the same visual language.