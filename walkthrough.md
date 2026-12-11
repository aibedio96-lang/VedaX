# Security Summary

A full security review and hardening pass was completed across VedaX's authentication gate, exported system entry points (Share-Sheet `MainActivity` and NFC HCE `VedaXHostApduService`), offline Nearby P2P ingestion, sanitization engines, clipboard timer coordination, and backup/data-extraction configuration.

**Reviewed Files**

- `/app/src/main/AndroidManifest.xml`
- `/app/src/main/java/com/example/MainActivity.kt`
- `/app/src/main/java/com/example/viewmodel/VedaXViewModel.kt`
- `/app/src/main/java/com/example/ui/screens/BiometricLockScreen.kt`
- `/app/src/main/java/com/example/crypto/KeystoreCryptoManager.kt`
- `/app/src/main/java/com/example/data/VedaXRepository.kt`
- `/app/src/main/java/com/example/data/SecurityPreferences.kt`
- `/app/src/main/java/com/example/data/VedaXDao.kt`
- `/app/src/main/java/com/example/engine/NearbyP2pManager.kt`
- `/app/src/main/java/com/example/engine/SanitizerEngine.kt`
- `/app/src/main/java/com/example/engine/OcrRedactionEngine.kt`
- `/app/src/main/java/com/example/services/NfcPayloadBridge.kt`
- `/app/src/main/java/com/example/services/VedaXHostApduService.kt`
- `/app/src/main/java/com/example/services/ClipboardShieldController.kt`
- `/app/src/main/java/com/example/services/ClipboardShieldService.kt`
- `/app/src/main/res/xml/aid_list.xml`
- `/app/src/main/res/xml/file_paths.xml`
- `/app/src/main/res/xml/backup_rules.xml`
- `/app/src/main/res/xml/data_extraction_rules.xml`

**Issues Resolved**: 6 hardening fixes applied across lock enforcement, NFC HCE disclosure, Nearby P2P authentication and integrity checks, incoming URI validation, sanitizer completeness, and backup/transfer exclusions.

### Issues Resolved

| Severity | Issue | Fix Applied | Location |
| --- | --- | --- | --- |
| High | Cancelling or failing `BiometricPrompt` displayed the `"Continue without enrolled device lock"` bypass button, and backgrounding did not re-lock the vault | Separated `noDeviceLockEnrolled` (set only on `BIOMETRIC_ERROR_NONE_ENROLLED` / `BIOMETRIC_ERROR_NO_HARDWARE`) from prompt errors, removed unconditional fallback unlock, and added `MainActivity.onStop()` re-locking with single-shot suppression for intentional pickers/choosers | `BiometricLockScreen.kt`, `MainActivity.kt`, `VedaXViewModel.kt` |
| High | Exported NFC HCE service served active persona JSON unconditionally whenever unlocked, even when the NFC broadcast modal was closed or the vault was locked | Cleared `NfcPayloadBridge` unless NFC broadcast is explicitly active, gated `SELECT AID` and `READ BINARY` on `getActiveBroadcastPayloadOrNull()` (returning `0x6985` when unarmed), and cleared NFC state on vault lock | `NfcPayloadBridge.kt`, `VedaXHostApduService.kt`, `VedaXViewModel.kt` |
| High | Nearby P2P Ghost wire ingestion did not verify the SHA-256 digest or ECDSA sender signature, trusted peer-supplied `tokenId` and `expiresAt` values, and auto-accepted connections regardless of role | Added `verifyGhostWireEnvelope()` enforcing SHA-256 match, ECDSA P-256 + `did:vedax:` binding, payload size and TTL bounds, strict `tokenId` regex, fresh local `RX-` token allocation, and explicit `TransferRole` connection/payload filtering | `KeystoreCryptoManager.kt`, `VedaXRepository.kt`, `NearbyP2pManager.kt` |
| Medium | Incoming `ACTION_SEND` / `ACTION_SEND_MULTIPLE` file URIs were opened without checking whether a `file://` or `content://` URI pointed at VedaX's own private storage or `FileProvider` | Added `SanitizerEngine.isAllowedExternalUri()` rejecting VedaX's own `FileProvider` authority and canonical paths inside `filesDir`/`cacheDir`/`noBackupFilesDir`/app root, plus 25 MB PDF and positive-dimension bitmap guards | `SanitizerEngine.kt`, `VedaXViewModel.kt` |
| Medium | URL cleaner stripped trackers only from the first URL in shared text, and PDF inspection read only the head of the file, missing EOF `/Info` trailers | Updated `SanitizerEngine.cleanUrls()` to sanitize all `http`/`https` URLs and tracker-style fragments, and updated `inspectPdfMetadata()` to inspect both 64 KB head and 64 KB tail chunks | `SanitizerEngine.kt` |
| Low | Sample backup/extraction XML templates did not explicitly exclude Room DB, encrypted preferences, and internal files during Android 12+ device-to-device transfers; dual clipboard timers could double-wipe | Configured `<exclude domain="database|sharedpref|file" path="."/>` in `backup_rules.xml` and `data_extraction_rules.xml`, and guarded `wipeClipboardNow(fromAutoTimer = true)` against duplicate timer fires | `backup_rules.xml`, `data_extraction_rules.xml`, `ClipboardShieldController.kt`, `ClipboardShieldService.kt` |

### Safeguards Verified

| Control | Verification |
| --- | --- |
| Offline-only posture | Confirmed zero `INTERNET` permission in `AndroidManifest.xml` and no outbound network clients in project dependencies |
| Least-privilege media selection | Confirmed photo and PDF selection use `PickVisualMedia` and `OpenDocument` with no `READ_EXTERNAL_STORAGE` or `READ_MEDIA_*` permissions |
| Keystore-backed encryption & kill-switch | Confirmed persona fields and Ghost payloads use Android Keystore `AES/GCM/NoPadding` with randomized IVs and `destroyKey()` deletion on revocation/expiry |
| Screenshot protection | Confirmed `GhostViewerDialog` invokes `EnforceFlagSecureEffect()` (`WindowManager.LayoutParams.FLAG_SECURE`) and clears View-Once containers on close |
| Scoped file sharing | Confirmed `FileProvider` exports only `cache/sanitized_exports/` and `cache/ghost_cache/` with `android:exported="false"` |

---

## PoC Verification

All verification checks were executed against the patched codebase via Gradle compilation (`compile_applet`) and JVM unit tests (`gradle :app:testDebugUnitTest --tests "com.example.VedaXCoreEngineTest"`).

1. **Biometric Prompt Cancellation & Background Auto-Lock**
   - **Verified behavior**: In `BiometricLockScreen.kt`, `onAuthenticationError` and `onAuthenticationFailed` set `noDeviceLockEnrolled = false`. The `"Continue without enrolled device lock"` button renders only when `noDeviceLockEnrolled && errorMessage != null` (when `BiometricManager.canAuthenticate` reports `BIOMETRIC_ERROR_NONE_ENROLLED` or `BIOMETRIC_ERROR_NO_HARDWARE`). `MainActivity.onStop()` calls `viewModel.lockVaultIfEnabled()` when `!isChangingConfigurations`, closing active QR/NFC/Ghost modals and stopping P2P radios.
2. **NFC HCE Unarmed Gate (`NfcPayloadBridge` & `VedaXHostApduService`)**
   - **Test**: `nfc payload bridge refuses reads unless explicitly broadcasting` in `VedaXCoreEngineTest.kt` passes after the fix: calling `NfcPayloadBridge.updateActivePayload(...)` while `isBroadcasting == false` returns `null` from `getActiveBroadcastPayloadOrNull()`; arming via `setBroadcasting(true)` returns the payload; calling `setBroadcasting(false)` immediately wipes the in-memory `AtomicReference` back to `null` (causing `VedaXHostApduService.processCommandApdu` to respond with `0x6985`).
3. **Nearby P2P Ghost Wire Envelope Tampering & Forgery Rejection**
   - **Test**: `ghost wire envelope verifier rejects tampered digest, forged did, and expired payloads` in `VedaXCoreEngineTest.kt` passes after the fix:
     - Valid signed `GhostPayloadWireEnvelope` with matching `senderPublicKeyBase64`, `senderDid`, ECDSA signature, and SHA-256 digest is accepted.
     - Modified `contentBase64` with original `sha256Digest` is rejected (`null`).
     - Spoofed `senderDid` mismatched against `senderPublicKeyBase64` is rejected (`null`).
     - Expired `expiresAt` (`now > expiresAt`) is rejected (`null`).
     - Malformed `tokenId` (`"../../evil"`) is rejected (`null`).
4. **Multi-URL & Fragment Tracker Stripping**
   - **Test**: `url sanitizer cleans multiple urls and tracker fragments in shared text` in `VedaXCoreEngineTest.kt` passes, verifying two separate URLs in a single shared string (`utm_medium`, `fbclid`, and `#utm_campaign`) have all 3 trackers stripped while functional parameter `id=1` is preserved.
5. **External URI & Internal Storage Boundary**
   - **Verified behavior**: `VedaXViewModel.interceptFileUri` invokes `SanitizerEngine.isAllowedExternalUri(app, uri)` before opening any `InputStream` or `ParcelFileDescriptor`, blocking `content://${packageName}.fileprovider/...` self-URIs, non-`content`/`file` schemes, and canonical `file://` paths under the app's private data/files/cache directories.
