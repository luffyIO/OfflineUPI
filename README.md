# Offline UPI

<p align="center">
  <b>Pay anyone, anywhere — even with zero internet.</b><br>
  An offline-first UPI payments app for Android built on NPCI's *99# USSD service.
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
over the cellular voice network) so payments go through with **no mobile data at all**, and
falls back to standard UPI intent / QR flows when you're online.

## Features

### Payments
- **USSD *99# payments** — send money, check balance, no internet required
- **UPI intent payments** — deep-link into any installed UPI app when online
- **QR scanning** — live camera (ML Kit) *and* pick-from-gallery decode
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
| Transaction signing | AndroidKeyStore AES-256-GCM |
| App PIN | PBKDF2WithHmacSHA256, 120k iterations |
| Fraud screening | Velocity + amount + new-recipient heuristics before initiation |
| Cloud backup | Security prefs excluded from auto-backup & device transfer |
| Permissions | Least-privilege: only CALL_PHONE, CAMERA, READ_PHONE_STATE |

## Honest limitations

- **Status reflects initiation, not settlement.** A transaction marked *pending/success*
  means the USSD session or UPI intent fired — there is no NPCI callback confirming the
  money actually moved. Receipts document what you *sent*.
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
