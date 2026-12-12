# Offline UPI - Gen-Z Edition 🚀💎

<p align="center">
  <img src="docs/app-icon.png" alt="Offline UPI" width="120"/>
</p>

<p align="center">
  <b>The Ultimate Offline Payment Experience</b><br>
  No Internet? No Problem! Pay anywhere, anytime using USSD *99#
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-7.0%2B-brightgreen" alt="Android 7.0+">
  <img src="https://img.shields.io/badge/Kotlin-1.9-blue" alt="Kotlin">
  <img src="https://img.shields.io/badge/Compose-1.5-purple" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Material-3-pink" alt="Material 3">
  <img src="https://img.shields.io/badge/Offline-USSD-orange" alt="Offline USSD">
</p>

---

## ✨ What's New in Gen-Z Edition

### 🎨 **Visual Revolution**
- **Glassmorphism UI** - Frosted glass cards with depth
- **Neon Aesthetics** - Cyan, Pink & Purple gradients
- **Dark Mode First** - Eye-friendly, battery-saving design
- **Micro-animations** - Smooth 60fps transitions
- **Glowing Effects** - Animated text & button glows

### 🚀 **Supercharged Features**

#### 🔐 **Biometric Security**
- Fingerprint authentication
- Face unlock support
- Encrypted transaction signing
- Fraud pattern detection

#### 🎙️ **Voice Commands**
- "Pay 500 to mom"
- "Check my balance"
- "Emergency payment"
- Multi-language support (Hindi, English)

#### 📄 **Cryptographic Receipts**
- QR-coded receipts
- PDF generation
- Offline verification
- Tamper-proof signatures

#### 🚨 **Emergency Mode**
- One-tap panic button
- Trusted contacts
- Fast payments (no auth)
- SOS notifications

#### 💰 **Split Bills**
- Equal splits
- Percentage splits
- Custom shares
- Offline tracking

---

## 🏗️ Architecture

```
📦 offline-upi-app
├── 🎨 UI Layer (Jetpack Compose)
│   ├── Theme (Neon Colors + Glassmorphism)
│   ├── Components (Animated Buttons, Cards)
│   └── Screens (Dashboard, Scanner, Payment)
│
├── 🔒 Security Layer
│   ├── BiometricManager (Auth)
│   ├── SecurityManager (Encryption)
│   └── FraudDetector (Pattern Analysis)
│
├── 🎤 Voice Layer
│   ├── VoiceCommandProcessor (Speech-to-Text)
│   ├── CommandParser (NLP)
│   └── TextToSpeech (Feedback)
│
├── 💾 Data Layer
│   ├── Models (User, Transaction, Receipt)
│   ├── ReceiptGenerator (PDF + QR)
│   ├── SplitBillManager (Group payments)
│   └── EmergencyManager (Quick payments)
│
└── 📞 USSD Layer
    ├── USSDHelper (*99# dialer)
    ├── TransactionQueue (Offline sync)
    └── NetworkDetector (Smart routing)
```

---

## 🎯 Key Features

### 1. **Offline USSD Payments** 📱
```
*99# - Main Menu
*99*1*1# - Send Money (UPI ID)
*99*1*2# - Send Money (Mobile)
*99*3# - Check Balance
*99*7# - Change UPI PIN
```

### 2. **QR Code Scanner** 📷
- **Scan**: Extract UPI ID from merchant QR
- **Generate**: Create payment QR codes
- **Verify**: Offline receipt validation

### 3. **Voice Commands** 🗣️
```kotlin
"Send 500 rupees to Rahul"
"Check balance"
"Emergency payment 1000"
"Split dinner bill"
```

### 4. **Security** 🔒
- **Biometric**: Fingerprint/Face ID
- **PIN**: 4-6 digit secure PIN
- **Encryption**: AES-256 for data
- **Fraud Detection**: ML-based patterns

### 5. **Receipts** 📄
- **PDF**: Shareable receipts
- **QR Code**: Verify authenticity
- **Signature**: Cryptographic signing
- **History**: Complete transaction log

---

## 🚀 Getting Started

### Prerequisites
- Android 7.0 (API 24) or higher
- Active SIM with UPI-enabled bank
- Android Studio Hedgehog or later
- JDK 17+

### Installation

1. **Clone the repository**
```bash
git clone https://github.com/yourusername/offline-upi.git
cd offline-upi
```

2. **Open in Android Studio**
   - File → Open → Select project folder
   - Let Gradle sync complete

3. **Build the APK**
```bash
./gradlew assembleDebug
```

4. **Install on device**
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

---

## 🎨 Design System

### Colors
```kotlin
// Neon Palette
val NeonCyan = Color(0xFF00F5FF)      // Primary
val NeonPink = Color(0xFFFF00FF)      // Secondary
val NeonPurple = Color(0xFFB24CFF)    // Tertiary
val NeonGreen = Color(0xFF39FF14)     // Success
val NeonOrange = Color(0xFFFF6B35)    // Warning

// Dark Theme
val DarkBackground = Color(0xFF0A0A0F)
val DarkSurface = Color(0xFF12121A)
val GlassWhite = Color(0x20FFFFFF)
```

### Typography
- **Display**: Space Grotesk (Bold, Headings)
- **Body**: Inter (Readable, Content)
- **Titles**: Outfit (Medium, Labels)

### Components
- `GlassmorphismCard` - Frosted glass containers
- `NeonButton` - Gradient animated buttons
- `GlowingText` - Animated neon text
- `ShimmerLoading` - Skeleton loading states

---

## 🔧 Configuration

### Enable Biometric
```kotlin
securityManager.authenticateWithBiometric(
    activity = this,
    onSuccess = { /* Proceed */ },
    onError = { /* Handle error */ }
)
```

### Add Emergency Contact
```kotlin
val contact = EmergencyContact(
    name = "Mom",
    mobileNumber = "+91XXXXXXXXXX",
    isTrusted = true,
    maxEmergencyAmount = 5000.0
)
emergencyManager.addEmergencyContact(contact)
```

### Create Split Bill
```kotlin
splitBillManager.createEqualSplit(
    title = "Dinner",
    totalAmount = 2400.0,
    participantNames = listOf("Rahul", "Priya", "Amit")
)
```

---

## 🛡️ Security Features

### Fraud Detection
- **Velocity Check**: Max 10 transactions/hour
- **Amount Pattern**: Unusual amount detection
- **Recipient Analysis**: New recipient alerts
- **Time-Based**: Unusual hour warnings

### Encryption
- **Data**: AES-256-GCM
- **Signatures**: HMAC-SHA256
- **Keys**: Android Keystore
- **PIN**: PBKDF2 hashing

---

## 📱 Screenshots

<p align="center">
  <img src="docs/screenshot-dashboard.png" width="200" alt="Dashboard"/>
  <img src="docs/screenshot-payment.png" width="200" alt="Payment"/>
  <img src="docs/screenshot-receipt.png" width="200" alt="Receipt"/>
  <img src="docs/screenshot-split.png" width="200" alt="Split Bill"/>
</p>

---

## 🌐 Supported Languages

- 🇮🇳 English
- 🇮🇳 हिंदी (Hindi)
- 🇮🇳 தமிழ் (Tamil)
- 🇮🇳 తెలుగు (Telugu)
- 🇮🇳 मराठी (Marathi)
- 🇮🇳 বাংলা (Bengali)
- 🇮🇳 ગુજરાતી (Gujarati)
- 🇮🇳 ಕನ್ನಡ (Kannada)
- 🇮🇳 മലയാളം (Malayalam)
- 🇮🇳 ਪੰਜਾਬੀ (Punjabi)

---

## 🤝 Contributing

We welcome contributions! Please see our [Contributing Guide](CONTRIBUTING.md) for details.

### Development Setup
```bash
# Install dependencies
./gradlew dependencies

# Run tests
./gradlew test

# Check code style
./gradlew ktlintCheck
```

---

## 📄 License

```
Copyright 2024 Offline UPI Team

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

---

## 🙏 Acknowledgments

- **NPCI** - *99# USSD Service
- **Material Design 3** - Design system
- **Jetpack Compose** - UI framework
- **ML Kit** - QR scanning
- **BouncyCastle** - Cryptography

---

## 📞 Support

Having issues? We're here to help!

- 📧 Email: support@offlineupi.app
- 💬 Discord: [Join our server](https://discord.gg/offlineupi)
- 🐦 Twitter: [@OfflineUPI](https://twitter.com/OfflineUPI)
- 📱 WhatsApp: +91-XXXXXXXXXX

---

<p align="center">
  <b>Made with 💜 for India's Digital Payment Revolution</b><br>
  <i>No Internet, No Problem!</i>
</p>

<p align="center">
  ⭐ Star us on GitHub if you find this useful!
</p>