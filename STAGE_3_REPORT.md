# FeatureBack — Stage 3 Technical Report
## OS Experience Restoration Framework

### 1. Overview
Stage 3 builds FeatureBack's **OS Experience Restoration Framework** on top of Stage 1 (`Non-Root Foundation`) and Stage 2 (`Device Intelligence & Compatibility Engine`) without implementing Stage 4 active feature modules, introducing root/firmware operations, or modifying any system application.

---

### 2. Architecture Changes & New Files

#### Core Restoration Engine (`app/src/main/kotlin/com/featureback/app/core/restoration/`)
- `OSExperienceCatalogue.kt`: Catalogue of selectable Android experience preference profiles from **Android 8 (API 26, Oreo)** through **Android 16 (API 36, Baklava)**, with explicit unverified historical parity notes (`isHistoricalParityVerified = false`).
- `RestorationCompatibilityChecker.kt`: Consumes Stage 2 `DeviceDiagnosticsSnapshot` and `CompatibilityReport` without duplicating hardware detection logic. Reports un-scanned diagnostics as `"Not Tested"` / `"Unknown"` rather than inferring compatibility from OS version.
- `RestorationMethodResolver.kt`: Maps `(RestorationFeatureType, OSExperienceProfile, RestorationCompatibilityEvaluation)` to `FeatureVersionMapping` and classifies every request into `ALTERNATIVE_APPLICATION`, `PUBLIC_API_RECREATION`, `REVERSIBLE_CONFIGURATION`, or `UNSUPPORTED_SYSTEM_COMPONENT`.
- `RestorationPlanner.kt`: Generates a pre-execution `RestorationPlan` detailing `whatWouldChange`, `whatRemainsUnchanged`, `requiredCapabilities`, `requiredPermissions`, `reversibilityInfo`, `rollbackProcedure`, `uninstallImpactNote`, and `knownRisks`.
- `RestorationStateManager.kt`: Preserves the previous isolated `ActiveRestorationPreference` snapshot before saving or restoring a feature preference.
- `RollbackManager.kt`: Validates rollback eligibility (`PREFERENCE_APPLIED` and matching active preference), restores previous preferences, supports `restoreDefaults()`, and returns `RollbackResult`.
- `RestorationEngine.kt`: Central orchestrator enforcing plan generation before execution, explicit user approval (`userApproved = true`), blocking of `UNSUPPORTED_SYSTEM_COMPONENT` / `UNSUPPORTED` plans, and history logging.

#### Domain Models & Repository (`app/src/main/kotlin/com/featureback/app/domain/`)
- `domain/models/OSExperienceProfile.kt`
- `domain/models/RestorationMethod.kt`
- `domain/models/FeatureVersionMapping.kt`
- `domain/models/RestorationPlan.kt`
- `domain/models/RestorationResult.kt` (`RestorationResult`, `RollbackResult`)
- `domain/models/RestorationHistory.kt` (`RestorationOperationState`, `ActiveRestorationPreference`, `RestorationHistoryEntry`)
- `domain/repository/RestorationRepository.kt`

#### Local Persistence & Data Layer (`app/src/main/kotlin/com/featureback/app/data/`)
- `data/local/RestorationPreferencesStore.kt`: `SharedPreferencesRestorationStore` using private `Context.MODE_PRIVATE` `SharedPreferences` and `org.json` serialization (zero cloud storage, zero analytics, zero tracking, zero added Gradle dependencies).
- `data/repository/RestorationRepositoryImpl.kt`: Thread-safe `Mutex`-protected repository exposing `StateFlow`s for `selectedPreferredVersion`, `activePreferences`, and `history`.

#### Presentation & Navigation (`app/src/main/kotlin/com/featureback/app/`)
- `features/restoration/RestorationUiState.kt`
- `features/restoration/RestorationViewModel.kt`
- `features/restoration/RestorationScreen.kt`: Contains the Current Installed OS vs Preferred Experience banner, OS Experience Selector (`Android 8`–`Android 16`), Feature Selector (`Camera`, `Launcher`, `Gallery`, `Battery`), Restoration Details, and `Experience Planner` / `History & Rollback` tabs.
- `features/restoration/RestorationPreviewSheet.kt`: Explicit approval sheet (`Cancel` / `Continue`) showing what changes, what remains unchanged, required permissions, and uninstall behavior.
- `features/restoration/RestorationHistoryTab.kt`: Displays active saved preferences, historical entries (`PREFERENCE_APPLIED`, `ROLLED_BACK`, `CANCELLED`, `BLOCKED_UNSUPPORTED`), per-entry **Rollback**, and **Restore Defaults**.
- Navigation integration in `presentation/navigation/FeatureBackDestination.kt`, `FeatureBackNavHost.kt`, `features/dashboard/DashboardScreen.kt`, `features/featurecatalogue/FeatureCatalogueScreen.kt`, and `presentation/components/FeatureBackTopHeader.kt`.

---

### 3. Supported Restoration Methods
1. **`PUBLIC_API_RECREATION`** (`Camera Experience`, `Gallery Experience` when compatible): Uses public `Camera2`, `MediaStore`, and Android Photo Picker APIs without touching OEM camera/gallery packages.
2. **`ALTERNATIVE_APPLICATION`** (`Launcher Experience` when compatible/experimental): Uses optional user-selected `ROLE_HOME` / `LauncherApps` / `AppWidgetHost` APIs without replacing OEM system gesture/recents providers.
3. **`REVERSIBLE_CONFIGURATION`** (`Battery Experience` when `BatteryManager` is readable, plus Stage 3 isolated preferences): App-level configuration isolated inside FeatureBack's private storage.
4. **`UNSUPPORTED_SYSTEM_COMPONENT`**: Assigned whenever Stage 2 reports `UNSUPPORTED` or a capability requires privileged OEM/system access; execution is blocked safely (`RestorationResult.BlockedUnsupported`).

---

### 4. OS Experience Selection & Compatibility Integration
- Supports **Android 8 through Android 16** (`APIs 26, 28, 29, 30, 31, 33, 34, 35, 36`).
- UI and `RestorationPlan` explicitly separate **Current Installed OS** (from Stage 2 `DeviceProfile`, unchanged) from **Preferred Experience** (user preference target).
- Historical OS parity notes are explicitly marked **Unverified** until Stage 4 modules are implemented and tested.
- Stage 2 `DeviceDiagnosticsSnapshot` / `CompatibilityReport` feeds directly into `RestorationCompatibilityChecker`; unscanned sessions report `"Not Tested"` / `"Unknown"` instead of assuming compatibility from Android version.

---

### 5. Permissions, Reversibility & Rollback
- **Permissions:** Zero new permissions added to `AndroidManifest.xml`. Only `com.featureback.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (auto-merged by AndroidX) exists in the APK.
- **Reversibility:** In Stage 3, the only state-changing operation is saving FeatureBack's isolated local preference profile (`ActiveRestorationPreference`) after explicit user confirmation in `RestorationPreviewSheet`.
- **Rollback Implementation:**
  - `RestorationStateManager` captures `previousPreference` before saving any new preference.
  - `RollbackManager.rollbackEntry(entryId)` verifies eligibility (`state == PREFERENCE_APPLIED` and active preference matches `appliedPreference`), restores `previousPreference` (or removes if `null`), and updates history state to `ROLLED_BACK`.
  - `RollbackManager.restoreDefaults()` clears all active preferences, resets preferred version to default (`Android 13`), and marks eligible entries as `ROLLED_BACK`.
- **Uninstall Transparency:** Plans explicitly state that uninstalling FeatureBack removes FeatureBack's private preferences and history, and would not automatically revert external user choices made outside FeatureBack's private storage.

---

### 6. Safety Audit Results
Verified across `app/src/main/AndroidManifest.xml` and all Kotlin sources under `app/src/main/`:
- Zero root (`su`), bootloader, fastboot, firmware, or system/recovery partition operations.
- Zero `Runtime.getRuntime`, `ProcessBuilder`, `SystemProperties`, `setAccessible`, hidden API reflection, or `CameraManager.openCamera` calls.
- Zero cloud storage, analytics, tracking, or internet permissions.
- Existing Stage 1 (`Home`, `Features`, `Device`, `Settings`) and Stage 2 (`Compat`) functionality preserved and verified passing.

---

### 7. Build & Test Results
Executed after the final code edit using Android Studio's bundled JBR (OpenJDK `25.0.4.1`):
- Command: `.\gradlew.bat clean testDebugUnitTest assembleDebug connectedDebugAndroidTest --no-daemon`
- **Build:** `BUILD SUCCESSFUL`
- **Unit Tests (`testDebugUnitTest`):** `24/24` passed (`0` failures, `0` errors, `0` skipped)
  - `CameraCapabilityScannerTest`: 4/4
  - `CompatibilityEngineTest`: 4/4
  - `DeviceDetectorTest`: 3/3
  - `OemAndCapabilityInspectorsTest`: 3/3
  - `RestorationEngineTest`: 6/6
  - `DashboardViewModelTest`: 1/1
  - `DiagnosticsViewModelTest`: 2/2
  - `RestorationViewModelTest`: 1/1
- **Instrumented UI Tests (`connectedDebugAndroidTest` on `Medium_Phone_API_37.0`):** `4/4` passed (`0` failures, `0` errors, `0` skipped) — `FeatureBackNavigationTest`
- **Debug APK Location:** `app/build/outputs/apk/debug/app-debug.apk` (`19,280,296` bytes; `com.featureback.app`, `minSdk = 26`, `targetSdk = 36`, `versionName = "0.1.0"`)

---

### 8. Known Limitations
- Stage 4 restoration execution modules (Camera capture UI, Home launcher UI, Gallery browser, Battery timeline) are intentionally not implemented in Stage 3.
- Historical OS parity across Android 8–16 remains marked unverified until Stage 4 modules are implemented and tested.
- Physical device testing on `RMX3853` (`Android 16`, `API 36`) was not run during this session (no physical ADB device attached; UI tests ran on `Medium_Phone_API_37.0` emulator).
