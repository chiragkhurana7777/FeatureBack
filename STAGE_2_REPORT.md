# FeatureBack — Stage 2 Technical Report
## Device Intelligence & Compatibility Engine

### 1. Overview
Stage 2 extends FeatureBack's Stage 1 non-root foundation (`com.featureback.app`, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`) with an evidence-based device intelligence pipeline and compatibility engine while preserving all existing Stage 1 screens, navigation, and dark Material 3 styling.

---

### 2. Architecture Changes & New Files

#### Core Device, Camera & Compatibility (`app/src/main/kotlin/com/featureback/app/core/`)
- `core/device/DeviceDetector.kt` *(preserved from Stage 1)*: Public `android.os.Build` hardware/OS metadata detector.
- `core/device/OEMDetector.kt`: Reuses `DeviceDetector` and adds public `Build` hardware/board/SoC inspection (`Build.HARDWARE`, `Build.BOARD`, `Build.SOC_MANUFACTURER`, `Build.SOC_MODEL` on API 31+) plus OEM family classification without reflection, hidden APIs, or root.
- `core/device/HardwareInspector.kt`: Inspects `PackageManager.hasSystemFeature(...)` flags (`FEATURE_CAMERA_ANY`, `FEATURE_CAMERA`, `FEATURE_CAMERA_FRONT`, `FEATURE_CAMERA_EXTERNAL`, `FEATURE_CAMERA_FLASH`, `FEATURE_CAMERA_AUTOFOCUS`, `FEATURE_CAMERA_LEVEL_FULL`, `FEATURE_CAMERA_CAPABILITY_MANUAL_SENSOR`, `FEATURE_CAMERA_CAPABILITY_MANUAL_POST_PROCESSING`, `FEATURE_CAMERA_CAPABILITY_RAW`, `FEATURE_HOME_SCREEN`, `FEATURE_APP_WIDGETS`) via an injectable `HardwareFeatureSource`.
- `core/device/AndroidCapabilityChecker.kt`: Checks public Android platform service & API availability (`CameraManager`, `LauncherApps`, `RoleManager.ROLE_HOME`, `MediaStore`, Android Photo Picker via `ACTION_PICK_IMAGES` / `SdkExtensions`, `BatteryManager`, and `ACTION_BATTERY_CHANGED`) via an injectable `PlatformCapabilitySource`.
- `core/camera/CameraCapabilityScanner.kt`: Enumerates every Camera2 camera ID via `CameraManager.getCameraIdList()` and `CameraManager.getCameraCharacteristics(id)` without opening any camera or capturing images. Collects lens facing, hardware level, capabilities, output formats, max output sizes, flash, focal lengths, sensor orientation, RAW/manual sensor/manual post-processing flags, and `getKeysNeedingPermission()` (API 29+). Also verifies actual CameraX runtime integration (`ClasspathCameraXIntegrationChecker`) rather than inferring CameraX support from Camera2.
- `core/compatibility/CompatibilityEngine.kt`: Deterministic, evidence-based evaluator assigning `COMPATIBLE`, `LIMITED`, `UNSUPPORTED`, or `EXPERIMENTAL` to all four modules (`Camera Restoration`, `Launcher Restoration`, `Gallery Restoration`, `Battery Experience`).

#### Domain Layer (`app/src/main/kotlin/com/featureback/app/domain/`)
- `domain/models/CapabilityAvailability.kt`: `SUPPORTED`, `UNSUPPORTED`, `UNAVAILABLE`, `ACCESS_DENIED`, `NOT_TESTED`.
- `domain/models/OemProfile.kt`: Public OEM hardware/SoC identifiers with `"Unknown"` fallbacks.
- `domain/models/HardwareProfile.kt`: Aggregated system feature status snapshot.
- `domain/models/CameraCapabilityModels.kt`: `CameraScanResult`, `CameraCapabilityDetail`, `CameraLensFacing`, `CameraHardwareLevel`, `CameraOutputSize`, `CameraScanStatus`, `CameraXIntegrationStatus`.
- `domain/models/AndroidPlatformCapabilities.kt`: Public Android service & permission state snapshot.
- `domain/models/CompatibilityReport.kt`: `CompatibilityStatus`, `CompatibilityReport`, and `DeviceDiagnosticsSnapshot` (omitting `buildFingerprint` from summary diagnostics).
- `domain/repository/DiagnosticsRepository.kt`: Repository contract and `DiagnosticsScanState` (`Idle`, `Scanning`, `Ready`, `Failed`).
- `domain/usecase/RunDeviceDiagnosticsUseCase.kt`: Orchestrates all Stage 2 inspectors off the main thread (`Dispatchers.Default`).

#### Data Layer (`app/src/main/kotlin/com/featureback/app/data/`)
- `data/datasource/DeviceDiagnosticsDataSource.kt`: Wires Android system service implementations into `RunDeviceDiagnosticsUseCase`.
- `data/repository/DiagnosticsRepositoryImpl.kt`: Mutex-protected caching repository exposing `StateFlow<DiagnosticsScanState>` and manual refresh (`forceRefresh = true`).

#### Presentation & Features (`app/src/main/kotlin/com/featureback/app/`)
- `features/diagnostics/DiagnosticsUiState.kt`, `DiagnosticsViewModel.kt`, `DiagnosticsScreen.kt`: Device Diagnostics & Compatibility tab featuring a **Scan Device** button, real scanning progress, error banners, Compatibility Overview (4 status counts), Feature Compatibility cards, Camera2 Diagnostics, and Hardware & Platform Signals.
- `features/compatibility/CompatibilityDetailSheet.kt`: Modal bottom sheet displaying what was detected, supported evidence, missing requirements, limitations, rationale, and suggested next action.
- `presentation/components/CompatibilityBadge.kt`: Material 3 status badge for `Compatible`, `Limited`, `Unsupported`, and `Experimental`.
- `presentation/navigation/FeatureBackDestination.kt`, `BottomNavItem.kt`, `FeatureBackNavHost.kt`: Added the `Compat` bottom navigation tab (`FeatureBackDestination.Diagnostics`) while keeping `Home`, `Features`, `Device`, and `Settings` intact.
- `features/dashboard/DashboardScreen.kt` & `presentation/components/FeatureBackTopHeader.kt`: Added a quick-launch button to Compatibility & Camera2 Diagnostics and updated the header subtitle to `Stage 2 • Device Intelligence`.

---

### 3. Permissions
- **No new permissions were added to `AndroidManifest.xml`.**
- Verification against SDK 36 (`android.hardware.camera2.CameraManager`) and official Android Camera Enumeration documentation confirmed that `getCameraIdList()` and `getCameraCharacteristics(cameraId)` do not require `android.permission.CAMERA` (which is only required for `openCamera(...)` or restricted pose/calibration keys).
- `CameraCapabilityScanner` catches `SecurityException`, `CameraAccessException`, and inspects `CameraCharacteristics.getKeysNeedingPermission()` (API 29+) so restricted environments produce a safe `LIMITED_ACCESS` diagnostic result without crashing.

---

### 4. Compatibility Rules Summary
- **Camera Restoration:** Requires `Camera2` service + backward-compatible camera(s). `COMPATIBLE` when at least one backward-compatible camera reports `FULL` or `LEVEL_3` with `MANUAL_SENSOR`; `LIMITED` when hardware is `LIMITED`/`LEGACY`, lacks manual controls, has not been scanned yet, or was blocked by `SecurityException`; `UNSUPPORTED` when no camera service or backward-compatible camera exists. Always notes that OEM ISP post-processing cannot be restored and CameraX is not yet integrated.
- **Launcher Restoration:** `EXPERIMENTAL` when `FEATURE_HOME_SCREEN`, `LauncherApps`, and `RoleManager.ROLE_HOME` are supported (reflecting experimental status of non-system gestures/QuickStep recents); `LIMITED` when `RoleManager` or `LauncherApps` is partially unavailable; `UNSUPPORTED` when both Home screen feature and `LauncherApps` are unavailable.
- **Gallery Restoration:** `COMPATIBLE` when both `MediaStore` and Android Photo Picker (`ACTION_PICK_IMAGES`) are verified available (explicitly distinguishing zero-permission scoped Photo Picker access from opt-in full-library `MediaStore` permission); `LIMITED` when only one is available; `UNSUPPORTED` when neither is available.
- **Battery Experience:** `LIMITED` when `BatteryManager` or public `ACTION_BATTERY_CHANGED` telemetry is readable (because privileged per-app `BatteryStats` remain restricted to system apps on non-root Android); `UNSUPPORTED` when neither is readable.

---

### 5. Build & Test Results
Executed after final code edits using Android Studio's JBR (OpenJDK `25.0.4.1`):
- Command: `.\gradlew.bat clean testDebugUnitTest assembleDebug connectedDebugAndroidTest --no-daemon`
- **Build:** `BUILD SUCCESSFUL`
- **Unit Tests (`testDebugUnitTest`):** `17/17` passed (`0` failures, `0` errors, `0` skipped)
  - `CameraCapabilityScannerTest`: 4/4
  - `CompatibilityEngineTest`: 4/4
  - `DeviceDetectorTest`: 3/3
  - `OemAndCapabilityInspectorsTest`: 3/3
  - `DashboardViewModelTest`: 1/1
  - `DiagnosticsViewModelTest`: 2/2
- **Instrumented UI Tests (`connectedDebugAndroidTest` on `Medium_Phone_API_37.0` / Android 17, API 37):** `3/3` passed (`0` failures, `0` errors, `0` skipped) — `FeatureBackNavigationTest`
- **APK Location:** `app/build/outputs/apk/debug/app-debug.apk` (`19,132,781` bytes)

---

### 6. Physical Device Testing Instructions (Realme GT 6T — `RMX3853`, Android 16 / API 36)
Physical testing on `RMX3853` has not yet been executed in this session (no physical device attached over ADB). To test on your Realme GT 6T:
```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices -l
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r "app\build\outputs\apk\debug\app-debug.apk"
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell am start -n "com.featureback.app/.MainActivity"
```
Then open the **Compat** tab, tap **Scan Device**, inspect the detected Camera2 cameras, RAW/manual flags, and tap each of the 4 compatibility cards to verify evidence and limitations.

---

### 7. Known Limitations
- **Physical Device Validation Pending:** All live device runs in this session executed on `Medium_Phone_API_37.0` emulator; behavior on `RMX3853` (`RMX3853_16.0.5.1310(EX01)`) is implemented via dynamic public APIs but not yet physically verified.
- **CameraX Runtime Not Bundled:** Stage 2 reports CameraX as `Not Integrated`; CameraX vendor extension availability cannot be confirmed until CameraX artifacts are added in a later stage.
- **OEM Telemetry Boundaries:** Auxiliary physical camera IDs on some OEM ROMs, per-app historical `BatteryStats`, and vendor OTA firmware suffixes outside `Build.DISPLAY` are not exposed via public non-root Android APIs.
