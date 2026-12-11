# VedaX

**100% Offline, Hardware-Locked Android Privacy Proxy & Identity Firewall**

VedaX intercepts outgoing photos, PDFs, links, and contact handshakes before they leave your device—stripping hidden metadata, redacting sensitive on-screen PII with on-device ML Kit OCR, isolating contextual identity personas over QR and NFC HCE, delivering self-destructing Ghost containers over Nearby P2P, and auto-wiping sensitive clipboard secrets.

---

## Core Architecture & Modules

VedaX is built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, and **Android Keystore** with **zero `INTERNET` permission**—all cryptographic operations, OCR, QR rendering, and P2P transfers execute locally on-device.

### 1. Share-Sheet Privacy Interceptor (`SanitizerEngine` & `OcrRedactionEngine`)
- **System Share Target**: Intercepts `ACTION_SEND` and `ACTION_SEND_MULTIPLE` intents (`image/*`, `application/pdf`, `text/plain`, `*/*`) from `MainActivity` as well as in-app picks via Android Photo Picker (`PickVisualMedia`) and `OpenDocument`.
- **Image EXIF Scrubbing & On-Device OCR Redaction**:
  - Inspects and strips sensitive EXIF tags (GPS coordinates/timestamps, device make/model, software, camera/lens serial numbers, owner/artist, copyright, user comments) via `androidx.exifinterface`.
  - Runs on-device **ML Kit Text Recognition** (`OcrRedactionEngine`) to locate phone numbers, emails, Luhn-validated payment cards, UPI IDs, government IDs (SSN/Aadhaar/PAN patterns), and street addresses, baking permanent **Solid Black-Out** or **Mosaic Blur** overlays onto exported JPEGs.
- **PDF Flattening & Metadata Inspection**:
  - Scans both header and EOF trailer regions (`64 KB` head + `64 KB` tail) for `/Author`, `/Creator`, `/Producer`, `/Title`, `/Subject`, `/CreationDate`, and `/ModDate`.
  - Flattens up to 20 pages via Android `PdfRenderer` into bitmap-backed pages inside a fresh `PdfDocument`, stripping embedded document properties.
- **Multi-URL Tracking Cleaner**:
  - Cleans every `http://` and `https://` link inside shared text, stripping tracking query and tracker-fragment parameters (`utm_*`, `hsa_*`, `mtm_*`, `pk_*`, `fbclid`, `gclid`, `si`, `ttclid`, `mc_cid`, etc.) while keeping functional query parameters intact.
- **Confused-Deputy URI Guard**: Validates external URIs with `SanitizerEngine.isAllowedExternalUri()` so `MainActivity` never exposes its own `FileProvider` authority or private data directories.

### 2. Contextual Identity Firewall (`VedaXRepository`, `QrCodeEngine`, `VedaXHostApduService`)
- **Encrypted Persona Isolation**: Stores contextual personas (starter profiles: *Work*, *Marketplace Buyer*, *Delivery / Courier*, *Social*, plus custom profiles) in Room (`vedax_vault.db`) with per-field **AES-256-GCM** encryption backed by Android Keystore.
- **Dynamic QR Handshakes**: Generates high-contrast Error-Correction-Level-H QR passes (`ZXing`) with the VedaX V+X watermark in **Universal vCard 3.0** or **Signed DID Token (`VEDAX-1`)** format, updating live as individual fields are toggled.
- **Tap-to-Share NFC HCE (`VedaXHostApduService`)**: ISO 7816-4 Host-Based Card Emulation service (`AID F0564544415801`, `android:requireDeviceUnlock="true"`). Strictly gated by `NfcPayloadBridge.isBroadcasting` so APDU `SELECT` and `READ BINARY` commands return `0x6985` (Conditions Not Satisfied) whenever the NFC broadcast sheet is closed or the vault is locked.
- **Tamper-Evident Audit Ledger**: Records every sanitize, QR, NFC, P2P, clipboard wipe, and kill-switch action in a **SHA-256 hash-chained** log signed with hardware-backed **ECDSA P-256** (`SHA256withECDSA`) and verifiable end-to-end in the UI.

### 3. Ghost Vault, Offline Nearby P2P & Cryptographic Kill-Switch (`NearbyP2pManager`)
- **Per-Container Ephemeral Keys**: Each Ghost container (`IMAGE`, `PDF`, `TEXT`, `PERSONA`) is sealed with its own dedicated Keystore AES-256-GCM alias (`vedax_ghost_<TOKEN_ID>`).
- **Cryptographic Kill-Switch**: Revoking or expiring a Ghost share permanently deletes its Keystore wrapping key (`KeystoreCryptoManager.destroyKey`), clears encrypted payloads and temporary cache files, and logs the destruction on the audit ledger.
- **View-Once & `FLAG_SECURE`**: Ghost viewer dialogs enforce `WindowManager.LayoutParams.FLAG_SECURE` to block screenshots and screen recordings, and destroy View-Once keys immediately on close.
- **Offline Nearby P2P (`Nearby.getConnectionsClient`)**: Transfers signed `GhostPayloadWireEnvelope` JSON over Wi-Fi Direct / BLE (`Strategy.P2P_POINT_TO_POINT`) with role isolation (`ADVERTISING` vs `DISCOVERING`), payload size caps, SHA-256 verification, ECDSA P-256 + `did:vedax:` sender verification, bounded TTL clamping, and isolated local `RX-` token allocation.

### 4. Ephemeral Clipboard Shield (`ClipboardShieldController`, `ClipboardShieldService`, `VedaXClipboardTileService`)
- **Pattern Classification**: Detects crypto wallets (ETH `0x...`, BTC `bc1`/`1`/`3`), recovery seed phrases, IBAN/card numbers, OTPs, and high-entropy tokens/passwords.
- **Sensitive Marking & Timed Auto-Wipe**: Marks copied secrets with `ClipDescription.EXTRA_IS_SENSITIVE` (Android 13+), runs a configurable countdown (`15s`–`120s`) with a live foreground notification (`ClipboardShieldService`) and **Wipe Now** action (`ClipboardWipeReceiver`), and overwrites the system clipboard via `clearPrimaryClip()` + empty `ClipData`.
- **Quick Settings Tile**: `VedaXClipboardTileService` lets users inspect or scrub the clipboard directly from the Android Quick Settings shade.

### 5. Vault Lock & Dual-Mode Luxury UI (`BiometricLockScreen`, `VedaXTheme`)
- **Biometric / Device Credential Gate**: Uses `androidx.biometric.BiometricPrompt` (`BIOMETRIC_STRONG | BIOMETRIC_WEAK | DEVICE_CREDENTIAL`) and automatically re-locks in `MainActivity.onStop()` when enabled (suppressed only during intentional system picker/chooser handoffs).
- **Encrypted Settings**: Stores preferences via `EncryptedSharedPreferences` (`AES256_SIV` keys + `AES256_GCM` values) and disables cloud backup and device-to-device data extraction (`android:allowBackup="false"`, `backup_rules.xml`, `data_extraction_rules.xml`).
- **Adaptive Dual-Mode Theme**: `#663399` twilight dark palette and Light Lavender mode, responsive `NavigationRail` on `>= 600dp` widths vs. floating pill dock (`Home`, `Identity`, `Vault`) on phones, plus directional spring transitions.

---

## Tech Stack

| Layer | Technology / Library |
| --- | --- |
| Language & Build | Kotlin (`2.4.21`), Android Gradle Plugin (`9.1.1`), Gradle Kotlin DSL, KSP |
| UI & Navigation | Jetpack Compose (BOM `2024.09.00`), Material 3, Type-Safe Navigation Compose (`2.8.9`) with `kotlinx.serialization` |
| Local Persistence | Room (`2.7.0`), `EncryptedSharedPreferences` (`security-crypto 1.1.0-alpha06`) |
| Cryptography & Lock | Android Keystore (`AES/GCM/NoPadding`, `EC secp256r1` / `SHA256withECDSA`, `SHA-256`), `androidx.biometric` (`1.1.0`) |
| Media & On-Device ML | `androidx.exifinterface` (`1.4.0`), Android `PdfRenderer` / `PdfDocument`, ML Kit Text Recognition (`16.0.1`) |
| Offline Exchange | ZXing Core (`3.5.3`), Android NFC HCE (`HostApduService`), Google Play Services Nearby (`19.3.0`) |
| Testing | JUnit 4 (`4.13.2`), Coroutines Test (`1.10.2`), Robolectric (`4.16.1`) |

---

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml
├── java/com/example/
│   ├── MainActivity.kt                        # Navigation host, Share intent receiver, auto-lock lifecycle
│   ├── crypto/KeystoreCryptoManager.kt        # Keystore AES-256-GCM, ECDSA P-256, SHA-256 hash chain
│   ├── data/
│   │   ├── SecurityPreferences.kt             # EncryptedSharedPreferences settings store
│   │   ├── VedaXDao.kt                        # Room queries & updates
│   │   ├── VedaXDatabase.kt                   # Room database singleton
│   │   ├── VedaXEntities.kt                   # Persona, field, audit block, and ghost token entities
│   │   └── VedaXRepository.kt                 # Domain facade, audit verification, Ghost wire verification
│   ├── engine/
│   │   ├── NearbyP2pManager.kt                # Role-isolated Nearby Connections P2P manager
│   │   ├── OcrRedactionEngine.kt              # ML Kit PII classifier & blackout/mosaic baker
│   │   ├── QrCodeEngine.kt                    # ZXing QR generator + VedaX emblem watermark
│   │   └── SanitizerEngine.kt                 # EXIF, PDF, multi-URL cleaner & external URI validator
│   ├── services/
│   │   ├── ClipboardShieldController.kt       # Sensitive clip classification, countdown & wipe
│   │   ├── ClipboardShieldService.kt          # Foreground countdown notification service
│   │   ├── ClipboardWipeReceiver.kt           # Notification "Wipe Now" broadcast receiver
│   │   ├── NfcPayloadBridge.kt                # Armed-only in-memory HCE payload bridge
│   │   ├── VedaXClipboardTileService.kt       # Android Quick Settings scrub tile
│   │   └── VedaXHostApduService.kt            # ISO 7816-4 NFC HCE service
│   ├── ui/
│   │   ├── components/VedaXComponents.kt      # Vector V+X logo, security ring, FlagSecure effect
│   │   ├── screens/                           # Home, Identity, Vault, Settings, Share Studio, QR/NFC, Lock
│   │   └── theme/                             # Theme.kt, Color.kt, Type.kt
│   └── viewmodel/VedaXViewModel.kt            # App state coordinator & sanitization workflows
└── res/xml/
    ├── aid_list.xml                           # NFC HCE AID F0564544415801 (requireDeviceUnlock=true)
    ├── backup_rules.xml                       # Excludes DB, encrypted prefs & files from Auto Backup
    ├── data_extraction_rules.xml              # Excludes DB, encrypted prefs & files from cloud/D2D transfer
    └── file_paths.xml                         # Scoped FileProvider cache paths (sanitized_exports, ghost_cache)
```

---

## Permissions & Privacy Posture

- **No Network Access**: `android.permission.INTERNET` is intentionally omitted.
- **Zero Broad Media Storage Access**: Uses Android Photo Picker (`PickVisualMedia`) and Storage Access Framework (`OpenDocument`) rather than `READ_MEDIA_*` or `READ_EXTERNAL_STORAGE`.
- **Hardware & Runtime Permissions**:
  - `NFC`, `USE_BIOMETRIC`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` (normal/manifest permissions).
  - `POST_NOTIFICATIONS` (Android 13+), `NEARBY_WIFI_DEVICES` (`neverForLocation`, Android 13+), `BLUETOOTH_ADVERTISE` / `BLUETOOTH_CONNECT` / `BLUETOOTH_SCAN` (`neverForLocation`, Android 12+), and `ACCESS_FINE_LOCATION` (`maxSdkVersion="32"`).

---

## Live Test Results

Latest verified JVM test suite run (`com.example.VedaXCoreEngineTest` — **7 / 7 passed**, `0` failures, `0` skipped in `0.488s`):

| Test Case | Outcome | Duration | Verified Behavior |
| --- | --- | --- | --- |
| `url sanitizer strips tracking params while preserving functional params` | PASS | `0.001s` | Strips `utm_source`, `fbclid`, `si` while keeping `item` & `sort` |
| `url sanitizer cleans multiple urls and tracker fragments in shared text` | PASS | `0.028s` | Cleans every HTTP/HTTPS URL and `#` tracker fragment in multi-link text |
| `ocr classifier detects email, phone, upi, and govt id locally` | PASS | `0.003s` | Classifies PII locally while ignoring regular caption text |
| `keystore crypto computes sha256 hash chain and verifies ecdsa signatures` | PASS | `0.071s` | Verifies SHA-256 chain linking and `SHA256withECDSA` public-key checks |
| `nfc payload bridge refuses reads unless explicitly broadcasting` | PASS | `0.001s` | Blocks HCE payload reads when unarmed and wipes bytes on disarm |
| `ghost wire envelope verifier rejects tampered digest, forged did, and expired payloads` | PASS | `0.365s` | Rejects byte tampering, spoofed DIDs, expired TTLs, and unsafe token IDs |
| `clipboard classifier identifies otp and wallet addresses` | PASS | `0.010s` | Flags OTP passcodes and Ethereum wallet addresses for timed auto-wipe |

---

## App Preview (Screenshots & Demo Video)

> **Note:** Real emulator/device screen captures cannot be recorded automatically in a headless build container (no ADB/emulator access from the build agent). Capture directly from your Android Emulator or physical device and commit files under `docs/media/` using the commands and gallery template below.

### Capture from Emulator / Device via ADB

```bash
mkdir -p docs/media

# 1. Capture live screen PNGs while navigating VedaX
adb exec-out screencap -p > docs/media/home-hub.png
adb exec-out screencap -p > docs/media/identity-qr.png
adb exec-out screencap -p > docs/media/share-studio.png
adb exec-out screencap -p > docs/media/ghost-vault.png

# 2. Record a live MP4 walkthrough (press Ctrl+C to stop)
adb shell screenrecord /sdcard/vedax-demo.mp4
adb pull /sdcard/vedax-demo.mp4 docs/media/vedax-demo.mp4
adb shell rm /sdcard/vedax-demo.mp4
```

### Markdown Gallery Template (uncomment once files exist in `docs/media/`)

```markdown
<!-- Demo Video (GitHub natively renders MP4 attachments or repo video links) -->
https://github.com/<your-user>/<your-repo>/raw/main/docs/media/vedax-demo.mp4

| Home Control Hub | Identity Pass (QR / NFC) | Share Interceptor Studio | Ghost Vault & P2P |
| :---: | :---: | :---: | :---: |
| ![Home Control Hub](docs/media/home-hub.png) | ![Identity Pass](docs/media/identity-qr.png) | ![Share Studio](docs/media/share-studio.png) | ![Ghost Vault](docs/media/ghost-vault.png) |
```

---

## Build & Verification

- **Compile Debug APK**:
  ```bash
  gradle :app:assembleDebug
  ```
- **Run Live Core Engine & Security Unit Tests**:
  ```bash
  gradle :app:testDebugUnitTest --tests "com.example.VedaXCoreEngineTest"
  ```

