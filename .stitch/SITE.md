---
stitch-project-id: pending-stitch-creation
---

# Project Vision & Constitution

> **AGENT INSTRUCTION:** Read this file before every iteration. It serves as the project's "Long-Term Memory." If `next-prompt.md` is empty, pick the highest priority item from Section 5 OR invent a new page that fits the project vision.

## 1. Core Identity
* **Project Name:** Monee (Offline UPI)
* **Stitch Project ID:** pending-stitch-creation
* **Mission:** A premium dark-luxury offline UPI app for credit card management, credit score tracking, and rewards — payments run over *99# USSD voice channel with no internet permission.
* **Target Audience:** Credit card users who want offline-first financial management with CRED-like aesthetics.
* **Voice:** Sophisticated, trustworthy, minimal, premium.

## 2. Visual Language (Stitch Prompt Strategy)
*Strictly adhere to these descriptive rules when prompting Stitch. Do NOT use code.*

* **The "Vibe" (Adjectives):**
    * *Primary:* **Dark luxury** (Deep blacks, gold accents, premium feel).
    * *Secondary:* **Minimal** (Clean layouts, breathing room, generous whitespace).
    * *Tertiary:* **Sophisticated** (High-contrast, deliberate typography, subtle animations).

* **Color Philosophy (Semantic):**
    * **Backgrounds:** Near-black (#0A0A0A) — deep black canvas.
    * **Surfaces:** Slightly lighter dark (#121212) for surfaces, (#1C1C1C) for cards.
    * **Accents:** Gold (#D4AF37) for CTAs, primary buttons, highlights.
    * **Text:** Pure white (#FFFFFF) for headlines, light gray (#B3B3B3) for body.

## 3. Architecture & File Structure
* **Root:** `app/src/main/java/com/v/monee/ui/screens/` (Jetpack Compose screens)
* **Theme:** `app/src/main/java/com/v/monee/ui/theme/CredTheme.kt`
* **UI Kit:** `app/src/main/java/com/v/monee/ui/kit/UiKit.kt`
* **Navigation Strategy:** Bottom Navigation with 6 tabs (Home, Cards, Pay, Rewards, Settings, Credit Score)

## 4. Live Sitemap (Current State)
*The Agent MUST update this section when a new screen is successfully merged.*

* [x] `HomeScreen` - Credit score, Monee balance, credit cards, quick actions
* [x] `CreditCardScreen` - Credit card management, add card dialog
* [x] `PayScreen` - USSD payment initiation
* [x] `RewardsScreen` - Monee balance and rewards catalog
* [x] `CreditScoreScreen` - Credit score with circular gauge
* [x] `SettingsScreen` - Appearance, privacy, security, export, app update
* [x] `OnboardingScreen` - 3-slide intro with PIN setup
* [x] `AppLockScreen` - PIN + biometric unlock
* [x] `ContactsScreen` - Contact picker for payees
* [x] `VoiceCommandsScreen` - Speech-to-text commands
* [x] `ScheduledPaymentsScreen` - Offline payment queue
* [x] `HistoryScreen` - Transaction history with filters

## 5. The Roadmap (Backlog)
*If `next-prompt.md` is empty or completed, pick the next task from here.*

### High Priority
- [ ] Redesign HomeScreen using Stitch-generated visual spec
- [ ] Redesign CreditCardScreen using Stitch-generated visual spec
- [ ] Redesign PayScreen using Stitch-generated visual spec

### Medium Priority
- [ ] Redesign RewardsScreen using Stitch-generated visual spec
- [ ] Redesign SettingsScreen using Stitch-generated visual spec

## 6. Creative Freedom Guidelines
*When the backlog is empty, follow these guidelines to innovate.*

1. **Stay On-Brand:** New screens must fit the "Dark luxury + Minimal + Sophisticated" vibe.
2. **Enhance the Core:** Support the offline UPI payment experience.
3. **Naming Convention:** Use PascalCase for Compose screen names, descriptive filenames.

### Ideas to Explore
*Pick one, build it, then REMOVE it from this list.*

- [ ] Bank accounts dashboard with *99# balance lookup
- [ ] Emergency payment mode screen
- [ ] Transaction detail bottom sheet redesign
- [ ] Currency converter screen
- [ ] Expense splitting screen

## 7. Rules of Engagement
1. Do not recreate screens in Section 4 unless redesigning them.
2. Always update `next-prompt.md` before completing.
3. Consume ideas from Section 6 when you use them.
4. Keep the loop moving.
