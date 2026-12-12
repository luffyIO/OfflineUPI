# Offline UPI

<p align="center">
  <b>Pay anyone, anywhere — even with zero internet. 100% offline, by design.</b><br>
  A truly offline UPI payments app for Android built on NPCI's *99# USSD service.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-7.0%2B-brightgreen" alt="Android 7.0+"/>
  <img src="https://img.shields.io/badge/Kotlin-1.9-blue" alt="Kotlin 1.9"/>
  <img src="https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.02-purple" alt="Compose"/>
  <img src="https://img.shields.io/badge/Material-3-pink" alt="Material 3"/>
</p>

---

## What it does

Most UPI apps fail the moment your data connection drops — metro rides, basement parking,
crowded markets, rural highways. This app dials **`*99#`** (NPCI's USSD channel, which runs
over the cellular voice network) so payments and balance checks go through with **no mobile
data at all**.

**Truly offline means truly offline:** the app has **no INTERNET permission** — Android
physically prevents it from opening any network socket. It never delegates to installed
UPI apps, never touches cloud backup (`allowBackup=false` — your data never leaves the
device, even on restore), and contains no analytics, tracking, or network libraries.

## Features

### Payments & balances
- **USSD *99# payments** — send money by UPI ID or phone number, no internet required
- **One-tap balance check** — dials `*99*3#`; PIN entry happens in the operator's USSD session, never in the app
- **Multi-bank balance dashboard** — add each bank linked to your *99# profile, record the balances the USSD session reports, see the total across banks (stored on-device only)
- **QR scanning** — live camera (ML Kit) *and* pick-from-gallery decode, parsed on-device
- **Quick-amount chips** — one-tap ₹100 / ₹200 / ₹500 / ₹1000
- **Pay again** — repeat a recent payee (UPI ID + amount + remarks pre-filled) in one tap

### History & receipts
- **Searchable history** — filter by payee, remarks, or UPI ID
- **Filter chips** — All / Payments / Received / Failed, with colored status badges
- **Date-grouped list** — Today / Yesterday / dd MMM headers
- **Transaction detail sheet** — full metadata for any payment
- **PDF receipts** — generated per transaction, shareable via system share sheet

### Insights & UI
- **Weekly spending chart** — 7-day bar chart with Indian-compact totals (₹12.3L / ₹1.2Cr)
- **Indian currency formatting** — proper lakh/crore grouping (₹1,23,456) everywhere
- **Privacy mode** — one tap hides every balance and amount (eye icon or Settings)
- **Theme picker** — System / Light / Dark, applied live and persisted
- **Expense splitting** — groups, equal splits, per-person "gets / owes" balances, settle-up

## Security

| Layer | Implementation |
|---|---|
| Network isolation | No INTERNET permission — socket-level offline, enforced by Android |
| Cloud backup | Disabled entirely (`allowBackup=false`); data never leaves the device |
| Transaction signing | AndroidKeyStore AES-256-GCM |
| App PIN | PBKDF2WithHmacSHA256, 120k iterations |
| Fraud screening | Velocity + amount + new-recipient heuristics before initiation |
| USSD input hardening | Recipient/amount sanitized before dialing (no menu-path injection) |
| Permissions | Least-privilege: only CALL_PHONE and CAMERA |

## Honest limitations

- **Status reflects initiation, not settlement.** A transaction marked *pending/success*
  means the USSD session fired — there is no NPCI callback confirming the money actually
  moved. Receipts document what you *sent*.
- **Recorded balances are manual.** *99# sessions can't be read programmatically by a
  third-party app, so bank balances are typed in by you after each USSD check — like a
  checkbook register, but with one-tap dialing.
- Voice commands, emergency SOS, and biometric unlock exist as classes in the codebase
  but are **not wired into the UI yet** (deliberately — see `voice/`, `EmergencyPaymentManager`).
- Debug builds only so far; release signing + R8 minification are untested.
- Not affiliated with NPCI. *99# requires an active SIM with a UPI-enabled bank account.

## Build it

```bash
git clone https://github.com/luffyIO/OfflineUPI.git
cd OfflineUPI
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

**Requirements:** Android 7.0+ device, JDK 17, Android SDK 34, Android Studio Hedgehog or newer.

**Local setup:** `local.properties` is auto-created by Android Studio with your SDK path
(kept out of version control).

## Tech stack

Kotlin 1.9 · Jetpack Compose (Material 3) · Room 2.6 · Navigation Compose ·
CameraX + ML Kit barcode · iText7 PDFs · AndroidKeyStore · coroutines/Flow

## License

Apache License 2.0 — see [LICENSE](LICENSE).
