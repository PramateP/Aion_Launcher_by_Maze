# Changelog — AION V Cockpit Launcher

All notable changes to this project will be documented in this file.

---

## [1.6.0] - 2026-12-19

### Added & Changed
- **Git App Updater (`android/` + `web/` via `window.AionAndroid`)**:
  - เพิ่ม `GitAppUpdater.kt` รองรับเช็กเวอร์ชันใหม่จาก Git แบบ 2 ชั้น: **GitHub Releases API** (`/releases/latest` + `/releases?per_page=3`) และ **Branch Metadata Fallback** (`version.json` หรือ `android/app/build.gradle.kts` + `CHANGELOG.md`) พร้อมเปรียบเทียบ SemVer
  - รองรับดาวน์โหลดไฟล์ `.apk` แบบ Streaming พร้อมส่งความคืบหน้า (`%` และขนาด `MB`) ผ่าน Event `aion-git-update-progress`, จัดการ Redirect ข้ามโดเมนโดยตัด `Authorization` header เมื่อย้ายไป `githubusercontent.com`, ตรวจสอบ Magic Bytes (`PK`) และลบไฟล์เก่าอัตโนมัติ
  - รองรับติดตั้งไฟล์ `.apk` ผ่าน **`FileProvider`** (`${applicationId}.fileprovider` + `@xml/file_provider_paths`) และสิทธิ์ **`REQUEST_INSTALL_PACKAGES`** พร้อมตรวจสอบ `canRequestPackageInstalls()` และปุ่มเปิดหน้าตั้งค่า `Install unknown apps` เมื่อยังไม่เปิดสิทธิ์ (เก็บไฟล์ที่โหลดไว้ให้กดติดตั้งซ้ำได้ทันทีโดยไม่ต้องโหลดใหม่)
  - เปลี่ยนป้ายเวอร์ชันบน Top Bar เป็นปุ่มเปิด Modal **`#git-updater-modal`** พร้อมจุดแจ้งเตือนสีเขียวเมื่อพบเวอร์ชันใหม่, แสดง Release Notes, ช่องตั้งค่า **Owner / Repo / Branch / Private Token / Auto-check interval**, ปุ่มเปิดหน้า Release/Commit บน Git และโหมด **Mock / PC Fallback** สำหรับทดสอบบน `http://localhost:8787`
- **Metadata & Build Scripts**:
  - เพิ่ม `version.json` ที่ Root Repository สำหรับการตรวจสอบเวอร์ชันจาก Branch
  - อัปเดต `android/app/build.gradle.kts` เพิ่ม `androidx.core:core:1.13.1`, ปรับ `versionCode = 7`, `versionName = "1.6.0"`, อัปเดต `Build_APK.bat` และปรับ `gac-bridge/install-aibox-autogrant.ps1` ให้เลือกไฟล์ `AION-V-Cockpit-Launcher-v*.apk` ล่าสุดอัตโนมัติ
  - อัปเดต UI badge เป็น `v1.6.0` และสร้างไฟล์ `AION-V-Cockpit-Launcher-v1.6.0.apk`

---

## [1.5.0] - 2026-12-18

### Added & Changed
- **Reordered & Balanced Right RHD Telemetry Column (`web/`)**:
  - จัดเรียงการ์ดในคอลัมน์ขวาใหม่จากบนลงล่างสำหรับหน้าจอแนวนอน **14.6 นิ้ว** (RHD): **1) แถบสรุปไมล์สะสม + อุณหภูมิห้องโดยสาร/ภายนอก** (แถวบนสุดแบบกระชับ `1.25fr 1fr 0.9fr`) → **2) มาตรวัดความเร็ว GPS + กำลังไฟ kW** → **3) การ์ดมุมมองรถ / โครงสร้าง & ลมยาง TPMS** (พร้อมแถบสีรถพับเก็บอัตโนมัติ) → **4) การ์ดแบตเตอรี่แบบกระชับ** → **5) Trip A / Trip B** ด้านล่างสุด
  - ปรับ `gap`, `padding`, `line-height` และขนาดฟอนต์ของข้อมูลรองให้สมดุลสม่ำเสมอ ไม่ล้นขอบและไม่บีบปุ่ม **รีเซ็ต / บันทึก** บนความละเอียด `1280×800` และ `1600×900`
- **Quick Apps 3×3 Grid (`web/`)**:
  - เปลี่ยนเลย์เอาต์ส่วน **แอปด่วน (Quick Apps)** คอลัมน์ซ้ายจากเดิม 6 ช่อง (3×2) เป็น **3×3 (9 ช่อง)** พร้อมเพิ่มแอปเริ่มต้น (`PlugShare`, `PEA VOLTA`, `Chrome`) และปรับขนาดไอคอน/ระยะห่างให้วางได้พอดีในจอเดียวโดยไม่กระทบคอลัมน์กลาง (Google Maps)
- **Versioning**:
  - อัปเดต `android/app/build.gradle.kts` เป็น `versionCode = 6`, `versionName = "1.5.0"`, UI badge `v1.5.0` และไฟล์ `AION-V-Cockpit-Launcher-v1.5.0.apk`

---

## [1.4.0] - 2026-12-18

### Added & Changed
- **Right-Column Odometer & Temperatures (`web/`)**:
  - ย้าย **เลขไมล์สะสม (`#hud-odometer`)** และ **อุณหภูมิห้องโดยสาร (`#hud-cabin-temp`)** ออกจากแถบด้านบน และเพิ่ม **อุณหภูมิภายนอก (`#hud-outside-temp`)** มารวมไว้เป็นแถบ 3 ช่อง (`.right-odo-temp-strip`) ใต้มาตรวัดความเร็ว GPS ในคอลัมน์ขวา (`.vehicle-telemetry-zone`)
  - ปรับระยะห่างและขนาดองค์ประกอบในคอลัมน์ขวาให้กระชับ อ่านง่าย ไม่มีข้อความล้นบนจอ 14.6 นิ้ว (`1280×800` และ `1600×900`)
- **Auto-Collapsible Car Color Picker + Long-Press Car (`web/` + `android/`)**:
  - ซ่อนแถบเลือกสีรถอัตโนมัติใน `#car-color-picker-tray` หลังผู้ใช้เลือกสีเสร็จ เพื่อให้พื้นที่แสดงตัวรถและ TPMS กว้างและสะอาดขึ้น
  - รองรับการ **กดค้าง (หรือคลิกขวาบน PC)** ที่รูปรถ (`#hero-car-img`) รวมถึงปุ่มลัด `#btn-car-color-trigger` เพื่อเปิดเมนูเลือกสีรถขึ้นมาใหม่ได้ทุกเมื่อ พร้อมบันทึกสีถาวรทั้ง `localStorage` และ Android `SharedPreferences` (`getVehicleColor` / `saveVehicleColor`)
- **Unified Accessibility Shortcut Home / Back / Split (`android/` + `web/`)**:
  - รวมฟีเจอร์ปุ่มลอยพิเศษเข้ากับ **ปุ่มทางลัดของระบบ (`AccessibilityButtonController` + `flagRequestAccessibilityButton`)** บน `SplitScreenAccessibilityService` (`AION V Quick Assist & Split`) โดยเปิดแผงเมนูผ่าน `WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY` (ไม่ต้องพึ่งสิทธิ์ Display over other apps แยกสำหรับปุ่มทางลัด)
  - กดสั่ง **Back** (`GLOBAL_ACTION_BACK`), **Home** (`GLOBAL_ACTION_HOME` + `Intent.ACTION_MAIN` / `CATEGORY_HOME` Fallback) และ **Split** (`GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN`) ได้จริงจากทุกแอป และอัปเดตคำแนะนำใน Setup Wizard **`WI-03`** / **`WI-04`** พร้อมคงปุ่มพรีวิวบน PC (`http://localhost:8787`)
- **Versioning**:
  - อัปเดต `android/app/build.gradle.kts` เป็น `versionCode = 5`, `versionName = "1.4.0"`, UI badge `v1.4.0`, และไฟล์ `AION-V-Cockpit-Launcher-v1.4.0.apk`

---

## [1.3.0] - 2026-12-18

### Added & Changed
- **3-Column 14.6" RHD Cockpit Layout (`24% | 48% | 28%`)**:
  - **Left Column (~24%)**: Retained Media Player (Spotify / YT Music + Volume), Split-Screen Presets, and 6-slot Quick Apps.
  - **Center Column (~48% — Full-Area Google Maps)**: Added interactive Google Maps navigation workspace with destination search, quick POIs (`⚡ ชาร์จ EV`, `⛽ จุดพักรถ`, `☕ คาเฟ่`, `🏥 โรงพยาบาล`, `🏠 กลับบ้าน`), GPS recenter, turn-by-turn route preview, Fullscreen toggle (`⛶ เต็มจอ`), Offline GPS Radar fallback, and Android Native Bridge (`isGoogleMapsInstalled`, `launchMapsInCenterBounds`, `launchMapsFullscreen`) using Freeform/LaunchBounds with automatic fullscreen fallback when AI Box OEM ROMs lock Freeform mode.
  - **Right Column (~28% — Driver RHD Telemetry Stack)**: Consolidated GPS Speedometer + kW power arc, tabbed **มุมมองรถจริง / โครงสร้าง & TPMS**, compact **Battery Card**, and **Trip A / Trip B + History** from top to bottom cleanly without overflow.
- **Removed Redundant Cards**: Removed duplicate bottom-right `.mini-tpms-glance` 4-tire summary and redundant `.trip-stats-grid`.
- **Versioning**: Bumped Android `versionCode` to `4` / `versionName` to `1.3.0` (`getAppVersion()`, `v1.3.0` UI badge, `Build_APK.bat`).

---

## [1.2.0] - 2026-12-18

### Added
- **Native GAC International Protocol (`GacConnectNativeClient.kt`)**: Ported the `wattferry/gac-connect` protocol directly into Android Kotlin (`assets/gac_material.pem`, RSA-PKCS1v1.5 + AES-256-CBC envelope encryption, `fnc-*` + HMAC-SHA256 `sig` signing, encrypted `vin` header, regional gateway routing `sg-app-api.gac-international.com` & `sea-public-iov-sdk-access.gac-international.com` for `TH (+66)`).
- **Interactive Slide Puzzle Captcha + SMS OTP UI**: Upgraded GAC Login (`#gac-panel-otp`) into a 3-step touch flow: choose region (`TH` default) + mobile number -> slide `310×155` anji-plus puzzle piece (with `-1`/`+1 px` fine-nudge buttons & PC preview mock canvas) -> verify SMS OTP -> exchange SSO ticket & IoV session with single-use refresh token rotation.
- **Multi-Vehicle Selector & Session Management**: Automatic vehicle binding/authorization lookup (`listVehicles`) with selector dropdown and clean session logout.
- **AION V Fridge Control (`#badge-fridge-status`)**: Added floating Fridge badge cycling Off -> แช่เย็น (3°C) -> อุ่นร้อน (42°C) -> แช่แข็ง (-12°C) mapped to `/refrigerator/open` and `/refrigerator/close` in `gac_native` mode, plus full IoV telemetry & lock/AC/window/tailgate/flash command dispatch with automatic optimistic rollback on rejection.
- **Versioning**: Bumped Android `versionCode` to `3` / `versionName` to `1.2.0`, updated `Build_APK.bat` and `v1.2.0` UI/docs.

---

## [1.1.0] - 2026-12-17

### Added
- **Restricted Settings WI Guide (`WI-02`)**: Added Android 13+ **Restricted Settings** unlock instructions (`App Info -> ⋮ -> Allow restricted settings`) in the Setup Wizard before Overlay, Accessibility, and Notification Listener permission steps.
- **Floating Quick Assist Overlay (`FloatingQuickAssistService.kt`)**: Added draggable Material Design 3 floating assist pill on Android AI Box (plus draggable mock preview `#mock-floating-assist` on PC) with real **Home** (`ACTION_MAIN` + `CATEGORY_HOME`) and **Back** (`AccessibilityService.GLOBAL_ACTION_BACK`) actions.
- **GAC Phone + OTP Login (`web/js/gac-client.js`)**: Added selectable **เบอร์มือถือ + OTP** and **Access Token เดิม / VIN** tabs in GAC Settings, OTP request/verify endpoints (`buildOtpRequestPayload` / `buildOtpVerifyPayload`), 60s request cooldown, and demo OTP `123456` fallback on PC.
- **Real Media Player & Audio Volume (`MediaPlaybackListenerService.kt`)**: Added `NotificationListenerService` + `MediaSessionManager` + `AudioManager` bridge for **Spotify**, **YouTube Music**, and **YouTube** metadata, album artwork, Play/Pause/Next/Previous transport controls, and Volume `−`/`+` controls via `window.AionAndroid`.
- **Custom 6-Slot Quick Apps**: Added long-press (or right-click on PC) to remove any Quick App tile into a `+` slot, plus a live searchable **Quick App Picker** modal to assign any installed AI Box app and persist via `localStorage` + `SharedPreferences`.
- **App Drawer Long-Press Action Sheet**: Added long-press (or right-click on PC) menu on All Apps tiles with **Open**, **Add to Quick Apps**, and **Uninstall** (`Intent.ACTION_DELETE` via `REQUEST_DELETE_PACKAGES`).
- **Trip A / Trip B Computer & Archive History**: Replaced bottom vehicle control buttons under the battery card with **Trip A** and **Trip B** odometers (accumulating real GPS Haversine distance or Drive Simulator distance, max speed, drive time) with persistent **Reset** and **Save/Archive** history modal.
- **Versioning**: Bumped Android `versionCode` to `2` / `versionName` to `1.1.0`, added `v1.1.0` badge to top bar, updated `Build_APK.bat` and `/download-apk`.

### Changed
- **RHD Locked (Thailand Only)**: Removed RHD/LHD layout toggle button (`#btn-layout-flip`), removed LHD CSS overrides, and locked Split-Screen Editor and cockpit layout permanently to Right-Hand Drive (**RHD**).
- **Material Design 3 Clean Top Bar**: Removed the top-bar **Gear indicator** (`#gear-strip`) and related telemetry handlers.
- **9-Step Setup Wizard**: Expanded Onboarding WI Wizard from 7 steps to **9 steps** (`WI-01`..`WI-09`), including `WI-02` Restricted Settings and `WI-05` Media Notification Listener.

### New Android Permissions & Components (`AndroidManifest.xml`)
- Permission: `android.permission.REQUEST_DELETE_PACKAGES` (Uninstall apps from App Drawer long-press menu)
- Service: `MediaPlaybackListenerService` (`android.permission.BIND_NOTIFICATION_LISTENER_SERVICE`)
- Service: `FloatingQuickAssistService` (`SYSTEM_ALERT_WINDOW` draggable overlay)

---

## [1.0.0] - 2026-12-16
- Initial Material Design 3 Light/Dark AION V Cockpit Launcher release
- Custom Split-Screen Presets (Left/Right Swap + Draggable Ratio)
- Network Status HUD & Connection Switcher (Wi-Fi / 4G / 5G)
- 7-Step AI Box Permission & GAC Login Wizard
- GAC AION Cloud API telemetry & dynamic 3D/model vehicle visuals
