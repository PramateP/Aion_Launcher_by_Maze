# Changelog — GAC Cockpit Launcher

All notable changes to this project will be documented in this file.

---

## [2.22.0] - 2027-01-02

### Added (In-App & Web User Feedback, Bug Reporting & Sanitized Crash Diagnostics)
- **ระบบรับ Feedback / แจ้งปัญหาเข้า Google Sheets & Google Form (`feedback-config.json`, `tools/google-sheets-feedback-webhook.gs`):**
  - ตั้งค่าปลายทางแบบรีโมตผ่าน `feedback-config.json` (เปลี่ยนหรือเปิดใช้ URL ได้ทันทีโดยไม่ต้อง Rebuild APK)
  - แนบสคริปต์ Google Apps Script (`google-sheets-feedback-webhook.gs`) ที่สร้างชีต `Feedback & Bugs`, ป้องกัน Formula Injection และไฮไลต์แถว `bug`/`crash` อัตโนมัติ
- **Android App (`FeedbackReporter.kt`, `MainActivity.kt`, `CockpitModels.kt`, `CockpitViewModel.kt`, `CockpitDialogs.kt`):**
  - เพิ่ม `UncaughtExceptionHandler` และ Ring Buffer เก็บ Non-Fatal Error ล่าสุด (ตัดเบอร์โทร, Token/รหัสผ่าน และ VIN 17 หลักออกอัตโนมัติ) พร้อมแจ้งให้ผู้ใช้กดรายงานได้เมื่อเปิดแอปหลังแอปเด้ง
  - เพิ่มหน้าต่าง **`FeedbackReportDialog`** เข้าถึงจาก **`⚙️ ตั้งค่า` → `ส่งความคิดเห็น / แจ้งปัญหา`** และ **`ดูแลระบบ` → `💬 แจ้งปัญหา`** (เลือกประเภท, ให้คะแนน 1–5 ดาว, แตะหัวข้อยอดนิยม, เปิด/ปิดการแนบข้อมูลวินิจฉัย, คัดลอกข้อความ และคิวส่งอัตโนมัติเมื่อต่อเน็ต)
- **One-Page Website (`index.html#feedback`, `site-assets/style.css`, `site-assets/main.js`):**
  - เพิ่มฟอร์มส่งข้อเสนอแนะและแจ้งปัญหาบนหน้าเว็บที่อ่านปลายทางจาก `feedback-config.json` พร้อม Fallback บันทึกในเครื่องและลิงก์เปิด GitHub Issues อัตโนมัติ

---

## [2.21.0] - 2027-01-02

### Changed (Rebrand to **GAC Cockpit Launcher** / Icon Label: **GAC Cockpit**)
- **เปลี่ยนชื่อแอปและบริการทั้งหมดให้ครอบคลุมรถในเครือ GAC ทุกรุ่น (`strings.xml`, `AndroidManifest.xml`, `CockpitModels.kt`, `CockpitViewModel.kt`, `SplitScreenAccessibilityService.kt`):**
  - ชื่อแอปเต็ม: `AION V Launcher` → **`GAC Cockpit Launcher`** (`@string/app_name`)
  - ป้ายชื่อใต้ไอคอนหน้าโฮม (`MainActivity`): **`GAC Cockpit`** (`@string/app_short_name`)
  - ชื่อหน้าจอ Split: `AION V ข้อมูลรถ` → **`ข้อมูลรถ GAC`**
  - ชื่อบริการ Accessibility / Media Bridge: **`GAC Cockpit Quick Assist & Split`** และ **`GAC Cockpit Media Bridge`**
  - ชื่อ Split Preset เริ่มต้น: `นำทาง + ข้อมูลรถ AION V` → **`นำทาง + ข้อมูลรถ`** (คง `id` เดิม)
  - ป้ายกลับหน้าโฮมใน Overlay และ Toast: **`⌂ กลับหน้าโฮม`** / **`กลับหน้าหลัก GAC Cockpit แล้ว`**
- **ไฟล์สำรองข้อมูล & ระบบ Build/OTA (`CockpitViewModel.kt`, `GitAppUpdater.kt`, `Build_APK.bat`, `.github/workflows/build-apk.yml`, `version.json`):**
  - ชื่อไฟล์สำรองข้อมูลใหม่: **`GAC_Cockpit_Launcher_Backup.json`** (ยังคงค้นหาและกู้คืนไฟล์ชื่อเดิม `AION_V_Launcher_Backup.json` ได้อัตโนมัติ)
  - ชื่อไฟล์ APK ใหม่: **`GAC-Cockpit-Launcher-v2.21.0.apk`**
  - **คง Package ID (`com.gacaion.vlauncher`) และลายเซ็น Release Keystore เดิม** เพื่อให้ผู้ใช้เวอร์ชันก่อนหน้าสามารถอัปเดตทับได้ทันทีโดยข้อมูลไม่สูญหาย

---

## [2.20.0] - 2027-01-02

### Changed (Consumer-Ready Public Release UI Polish)
- **หน้าอัปเดตแอป (`CockpitDialogs.kt`, `GitAppUpdater.kt`, `CockpitViewModel.kt`):**
  - ลบช่องกรอก `Owner`, `Repo`, `Branch`, `GitHub Token`, ปุ่ม `บันทึกตั้งค่า` และปุ่ม `เปิด Git` ออกจาก UI ผู้ใช้ทั่วไป และล็อก `GitAppUpdater` ให้ชี้ไปยังช่องทางอัปเดตทางการเสมอ
  - ปรับหัวข้อ/ข้อความแจ้งเตือนทั้งหมดเป็นภาษาไทยที่เข้าใจง่าย (ซ่อน `GitHub Releases`, `version.json`, `build.gradle.kts`, `FileProvider`, ชื่อผู้พัฒนา/Repository)
- **หน้าเข้าสู่ระบบบัญชีรถ GAC (`CockpitDialogs.kt`, `GacConnectNativeClient.kt`, `CockpitViewModel.kt`):**
  - ลบช่องแก้ไข `เวอร์ชันแอป (2.0.36)`, บรรทัดวินิจฉัย `เซิร์ฟเวอร์: ... • แอป v...` และตัวนับพิกเซล `X = ... px` บนจิ๊กซอว์ (ระบบยังคงส่ง `2.0.36` และ Auto-Upgrade อัตโนมัติเบื้องหลัง)
  - ซ่อนเลขกลางของ VIN เป็น `•••XXXXXX` และปรับข้อความ Error จากเซิร์ฟเวอร์/เครือข่ายให้เข้าใจง่าย โดยไม่โชว์ชื่อ Hostname, Path, หรือชื่อ Java Exception บนหน้าจอผู้ใช้ (เก็บรายละเอียดเทคนิคไว้ใน Logcat)
- **เก็บรายละเอียดทุกหน้าต่างสำหรับผู้ใช้ทั่วไป (`CockpitDialogs.kt`, `CockpitModels.kt`, `CockpitViewModel.kt`, `GacVehicleSplitScreen.kt`):**
  - `AppDrawerDialog`, `AppActionDialog`, `SystemToolsDialog`: ซ่อนชื่อ Android package (`com.xxx.yyy`), ตัดคำศัพท์เทคนิค (`Uninstall`, `Quick Apps`, `Force Stop`, `killBackgroundProcesses`, `JSON`, `Export/Import`)
  - `SetupWizardDialog` & `refreshWizardStatus()`: เปลี่ยนรหัส `WI-01`..`WI-09` เป็น `ขั้นที่ 1`..`ขั้นที่ 9` และตัดคำอธิบายแผนที่กลางรุ่นเก่าออก
  - `SettingsHubDialog`, `VehiclePersonalizeDialog`, `ChargingPlannerDialog`, `NetworkSwitcherDialog`: แสดง `โหมดตัวอย่าง` แทน `VIN _LOCAL` / `Demo`, แสดงชื่อเครือข่ายอ่านง่ายแทน `NONE`, ปรับคำอธิบาย `Privacy Mask`, `API ของ GAC` และ `RHD Thailand` ให้กระชับเป็นมิตรกับผู้ใช้ทั่วไป

---

## [2.19.2] - 2027-01-02

### Fixed (AI Box TLS `GlobalSign Root E46` Rotation & Cyber Neon Dialog Button Contrast)
- **แก้ไขปัญหา `การเชื่อมต่อปลอดภัย TLS กับ sg-app-api.gac-international.com ล้มเหลว` บนกล่อง Android AI Box:**
  - GAC International หมุนใบรับรอง `*.gac-international.com` เมื่อ **28 ธ.ค. 2026** ไปใช้ `GlobalSign GCC E46 OV TLS CA 2025` → **`GlobalSign Root E46`** ซึ่งเฟิร์มแวร์กล่อง Android AI Box ที่ไม่ได้อัปเดต Mainline Conscrypt ไม่มี Root CA ตัวนี้ (ขณะที่ Android 14 Emulator มีอยู่แล้ว)
  - ส่งออกใบรับรอง Root CA สาธารณะ 5 ไฟล์ลง `android/app/src/main/res/raw/` (`globalsign_root_e46.pem`, `globalsign_root_r46.pem`, `globalsign_ecc_root_r5.pem`, `isrg_root_x1.pem`, `isrg_root_x2.pem`) และทดสอบ handshake แยกแบบไร้ system `cacerts` ผ่านครบทุกโฮสต์
  - เพิ่ม `res/xml/network_security_config.xml`, ผูกใน `AndroidManifest.xml`, และสร้าง `ModernTlsHelper.kt` (Composite `X509TrustManager` + เปิด TLS 1.3/1.2 โดยคงการตรวจ X.509 chain/hostname เต็ม 100% ไม่ใช้ trust-all) ใช้งานครอบคลุม `GacConnectNativeClient.kt`, `GitAppUpdater.kt` และ weather fetch ใน `CockpitViewModel.kt`
  - ปรับข้อความ error ใน `catch (e: SSLException)` ให้ระบุสาเหตุ (`e.javaClass.simpleName` / คำเตือนวันที่กล่องไม่ตรง) ชัดเจนขึ้น
- **แก้ไขความคมชัดปุ่มทึบในธีม `Cyber Neon` (`CockpitTheme.kt`, `CockpitDialogs.kt`):**
  - แยกสีตัวอักษร `darkColorScheme.onPrimary` เป็น **`#001822`** เมื่อ `isNeon = true` (คง `#E8FFFF` ไว้เฉพาะปุ่มกลวง `CockpitPrimaryButton`) ทำให้ปุ่ม `โหลด Captcha`, `ยืนยัน OTP`, `ตั้งค่าเครือข่าย` และปุ่มทึบสีฟ้าใน Dialog อ่านคมชัด

---

## [2.19.1] - 2027-01-01

### Changed (Studio-Grade Realistic Vector Top-Down Car Renderer — All 8 Models)
- **`RightVehicleColumn.kt` (`StructuralChassisCanvas`), `GacVehicleSplitScreen.kt`, `CockpitDialogs.kt`:**
  - เปลี่ยนผังสี่เหลี่ยมมุมโค้งเดิมเป็นเวกเตอร์ **Compose `Canvas` Bezier + ไล่แสงเมทัลลิกสตูดิโอ 5 จุด** คมชัดสูงสุดบนจอ 14.6 นิ้ว (`2560×1600`) ไม่เบลอและไม่ใช้ AI Gen
  - แยกสัดส่วนตัวถังเฉพาะรุ่นครบทั้ง 8 รุ่น (`SUV_BOXY` สำหรับ `AION V` / `AION i60`, `COUPE_SUV` สำหรับ `HYPTEC HT`, `CROSSOVER_MPV` สำหรับ `AION Y Plus`, `HATCHBACK` สำหรับ `AION UT`, `SEDAN` สำหรับ `AION ES`, `HYPERCAR` สำหรับ `HYPTEC SSR` + สปอยเลอร์หลังคาร์บอน, `LUXURY_MPV` สำหรับ `M8 PHEV` + รางประตูสไลด์)
  - เพิ่มรายละเอียดสมจริง 8 ชั้น: เงาซ้อนใต้ท้องรถ, แสงไฟหน้าแบบไล่ระดับ, ยางมีดอกยางและแถบ TPMS, กระจกมองข้างทรงหยดน้ำพร้อมไฟเลี้ยว, สันฝากระโปรง 3D, มือจับประตูเรียบ, กระจกบังลมหน้าเผยคอนโซลและ **พวงมาลัยขวา RHD**, หลังคาพาโนรามิกมีแสงสะท้อนเฉียง, ราวหลังคาโลหะ/ครีบฉลาม, แกนแบต Magazine Pack มีเส้นแบ่งเซลล์, ไฟหน้า LED DRL & ไฟท้ายแกนขาว + ไฟเบรก CHMSL และวงแหวนช่องชาร์จที่แก้มหน้าขวา

---

## [2.19.0] - 2027-01-01

### Added (Real-World EV Charging Time Calculator & Direct GAC Cloud AC Schedule)
- **Zero-Clutter Entry Points (`RightVehicleColumn.kt`, `CockpitScreen.kt`, `GacVehicleSplitScreen.kt`, `CockpitDialogs.kt`):**
  - ไม่เพิ่มปุ่ม/แถบใดๆ บนหน้าจอหลักและโหมด Split-Screen — แตะที่แถบ **`BatteryDetailsFooterBar`** (`🔋 วิ่งได้ ...`) หรือป้าย **`% SoC`** กลางตัวรถ หรือกด **`⚡ คำนวณเวลาชาร์จ`** ใน `⚙️ ตั้งค่า`
- **Charging Calculator & Data Models (`CockpitModels.kt`, `CockpitViewModel.kt`):**
  - เพิ่ม `ChargingPlannerState`, `ChargingPlanEstimate`, `resolveChargingStartClock()`, `computeChargingPlan()` และบันทึกค่าตั้งค่าถาวร (`chg_plan_*`)
  - คำนวณเวลาหยุดชาร์จ (`HH:mm` + ป้าย `พรุ่งนี้` หากข้ามคืน), ระยะเวลา (`ชม. / นาที`), พลังงานเติมเข้าแบต/จากตู้ (`kWh`), คิดสูญเสีย OBC AC 8% และชะลอท้าย >95% บนตู้ ≥5 kW, พร้อมค่าไฟประมาณการตามเรทที่ตั้งไว้
- **Direct GAC International Schedule API (`GacConnectNativeClient.kt`):**
  - อ่านตารางชาร์จปัจจุบันของรถใน `getStatus()` (`chargingMode`, `chargeWindowStart`, `chargeWindowStop`, `chargeWeekly`, `chargeEndType`) ตรงตามสเปก `wattferry/gac-connect/models.py`
  - เพิ่มคำสั่ง `charge-schedule-once` (`chargingMode = 1`, `chargingEndType = 0`, dated `startTime`/`stopTime`) และ `charge-schedule-loop` (`chargingMode = 2`, `weeklyReservation = 127`, `dailyReservationStartTime`/`StopTime` + `startTime`/`stopTime`) ผ่าน `/charging/reservation` (ไม่ต้องใช้ PIN) พร้อมปุ่ม `⚡ ชาร์จทันที` (`chargingMode = 0`)

---

## [2.18.7] - 2027-01-01

### Fixed (GAC International Login, Version Gate `2.0.36`, Keystore AI Box Safety & Login UX)
- **`GacConnectNativeClient.kt` & `CockpitModels.kt`:**
  - อัปเดต `DEFAULT_APP_VERSION` (`fnc-fnc-os-version-type`) จาก `2.0.33` → **`2.0.36`** ตามแอป GAC International ล่าสุดบน Google Play (แก้ปัญหา `1004002015` / `(1001)` ตอนส่ง SMS OTP)
  - เพิ่ม `isVersionOlder()` ใน `getClientAppVersion()` เพื่อ Auto-Upgrade ค่าที่บันทึกค้างไว้จากเวอร์ชันเก่า (`2.0.25` / `2.0.33` / `2.0.35`) โดยคงค่าที่ผู้ใช้ตั้งสูงกว่าไว้
  - เพิ่ม `keystoreHealthy` self-test และ round-trip decrypt check ใน `getOrCreateStorageKey()` / `encryptForStorage()` พร้อม `memorySessionJson` cache และการล้าง blob เสียหายอัตโนมัติใน `loadSessionObj()` ป้องกัน session หายบนกล่อง Android AI Box ที่ Keymaster HAL มีปัญหา (พร้อม guard ใน `loginSms()`)
  - ใน `requestSms()` เมื่อถูกปฏิเสธด้วย `1004002015` / `(1001)`: บันทึก log (`host`, `appVer`, `code`, `msg`), ล้าง captcha เก่า, โหลดจิ๊กซอว์ชุดใหม่อัตโนมัติ และคืน `versionRefused = true` พร้อมข้อความอธิบายชัดเจน
- **`CockpitViewModel.kt` & `CockpitDialogs.kt`:**
  - แก้ `submitGacCaptchaAndSendOtp()` ไม่ให้เขียนทับข้อความ error เฉพาะ (เช่น `versionRefused` / `1004002015`) ด้วยข้อความ `"ตำแหน่งจิ๊กซอว์ยังไม่ตรงช่อง"`
  - อัปเดต placeholder ช่อง `เวอร์ชันแอป` เป็น `2.0.36`, เพิ่มบรรทัดแสดง `เซิร์ฟเวอร์: ... • แอป v...` และย้ายแบนเนอร์ `st.statusMessage` (มีกรอบสีเด่นชัด) ขึ้นมาเหนือภาพจิ๊กซอว์เพื่อให้มองเห็น error ทันทีโดยไม่ต้องเลื่อนหน้าจอ

---

## [2.18.6] - 2026-12-31

### Added & Changed (Contextual Card Backgrounds, TPMS Watermarks, Frosted Readability Pills & Decluttered Labels)
- **ภาพพื้นหลังสื่อความหมาย 6 ภาพ (`res/drawable-nodpi/bg_card_*.jpg`, รวม `129.1 KB`, ไร้ข้อความ/ลายน้ำ):**
  - `bg_card_odometer.jpg` (`360×480`, ทางหลวงโค้งเรืองแสงสำหรับเลขไมล์สะสม)
  - `bg_card_energy.jpg` (`360×480`, สายฟ้าและคลื่นพลังงานสีเขียวมรกต-ฟ้าสำหรับอัตราสิ้นเปลือง)
  - `bg_card_cabin_temp.jpg` (`360×480`, กลับด้านแนวนอนเป็นห้องโดยสาร **RHD** พร้อมริ้วลมแอร์สีฟ้า)
  - `bg_card_outside_temp.jpg` (`360×480`, ดวงอาทิตย์สีอำพันและชั้นเมฆสำหรับอุณหภูมิภายนอก)
  - `bg_card_trip_route.jpg` (`480×480`, แผนที่เส้นทาง GPS เรืองแสงสำหรับ `ทริป A / ทริป B`)
  - `bg_card_speedometer.jpg` (`640×360`, เส้นแสงความเร็วตามขอบซ้าย-ขวาสำหรับมาตรวัด 7-Segment Digital)
- **`RightVehicleColumn.kt` & `GacVehicleSplitScreen.kt`:**
  - เพิ่ม `MetricCardBackdrop` และปรับระดับความชัดให้เห็นภาพเด่นชัดทั้งโหมดมืดและสว่าง (Sub-Metrics `0.90f`/`0.82f`, Trip A/B `0.80f`/`0.65f` และ Split `0.74f`/`0.58f`, Speedometer `0.72f`/`0.48f` และ Split `0.68f`/`0.42f`)
  - เพิ่มลายน้ำหน้ายาง `TpmsTireWatermark` (`0.24f` Dark / `0.20f` Light) บนการ์ด TPMS ทั้ง 4 ล้อ และลดสถานะยางปกติเป็นจุดเขียว `● 33°C`
  - เพิ่มแคปซูลกระจกฝ้า (`RoundedCornerShape(10.dp)`) รองหลังตัวเลขใน `SubMetricBox` และแถวพลังงาน/ค่าไฟทริปเพื่อรักษาคอนทราสต์คมชัด
  - ตัดป้ายข้อความซ้ำซ้อน (`ไมล์สะสม`, `กินไฟ`, `ในรถ`, `ภายนอก`, `วิ่งรวมทั้งหมด`, `เย็นสบาย`, `อบอุ่น`, คำว่า `ล้อ`) เพื่อให้ภาพพื้นหลังสื่อความหมายได้เอง

---

## [2.18.5] - 2026-12-31

### Added & Changed (Official Model Logos for All 8 Models, No `GAC` Prefix & `AION i60`)
- **โลโก้ทางการแท้ครบทั้ง 8 รุ่น (`res/drawable-nodpi/`, `GacBrandLogos.kt`, `RightVehicleColumn.kt`):**
  - นำเข้าโลโก้ทางการสีขาวโปร่งใสจาก `gacgroup.com/th-th` และ `aionthai.com` (รองรับ `ColorFilter.tint` ตามโหมดมืด/สว่างอัตโนมัติ): `logo_aion_v.png`, `logo_aion_i60.png`, `logo_aion_y_plus.webp`, `logo_aion_ut.png`, `logo_aion_es.webp`, `logo_hyptec_ht.png`, `logo_hyptec_brand.png` (คู่ข้อความ `SSR` สำหรับ `HYPTEC SSR`) และ `logo_m8_phev.png`
  - ถอดคำนำหน้า/ตรา `(G) GAC` ออกจากทุกสไตล์ (`OFFICIAL_LOCKUP`, `BRAND_WORDMARK`, `MINIMAL_BADGE`) และลบไฟล์เดิม `res/drawable/gac_aion_v_602_luxury_logo.png` รวมถึงค่าคงที่ `GAC_AION_V_LOGO_ASPECT`
- **เพิ่มรุ่น `AION i60` (`CockpitModels.kt`):** สเปกไทย (`MAX` / `602 MAX`, แบต `77.6 kWh`, 4 สีมาตรฐาน, จับคู่คำค้น `i60`)
- **ปรับรุ่น MPV เป็น `M8 PHEV` (`CockpitModels.kt`, `GacBrandLogos.kt`):** ใช้ชื่อ/โลโก้ทางการ `M8 PHEV` (`Master` / `GX Lounge`, ตัดคำซ้ำ `PHEV` อัตโนมัติบนป้าย Trim, รองรับจับคู่ทั้ง `m8` และ `gn8`)

---

## [2.18.4] - 2026-12-31

### Fixed (Smooth Concentric Cyber Neon Corners & 90° Arcs)
- **`CockpitTheme.kt` (`CockpitPanelSurface`, `CockpitSubCard`, `CockpitPrimaryButton`):**
  - ย้าย `.drawWithContent` ขึ้นไปก่อน `.clip(shape)` เพื่อให้เนื้อหาและพื้นหลังถูกตัดตามมุมโค้ง ขณะที่เส้นนีออนด้านนอกคมชัดไม่โดนตัดครึ่ง (ใน `CockpitPrimaryButton` คง `.clickable` ไว้หลัง `.clip`)
  - คำนวณ `inset = strokePx / 2f` และ `innerCr = (crPx - inset).coerceAtLeast(1f)` ให้เส้นฟุ้ง `BlurMaskFilter`, เส้นนีออนหลัก และเส้นแกนขาวร่วมจุดศูนย์กลางเดียวกัน
  - เปลี่ยนเส้นตรงมุมรูปตัว L ที่ถูกตัดเฉียงใน `CockpitPanelSurface` เป็นส่วนโค้ง 90° (`drawArc`, `#70FAFF`, `StrokeCap.Round`) ทั้ง 4 มุม และปรับท่อไฟหลักให้สม่ำเสมอเท่ากันทุกด้าน

---

## [2.18.3] - 2026-12-31

### Changed & Hardened (UI Readability, GAC Sync/Keystore Security, AI Box Fallbacks & Native-Only Scope)
- **UI Readability & RHD Ergonomics (`CockpitTheme.kt`, `CockpitScreen.kt`, `RightVehicleColumn.kt`, `GacVehicleSplitScreen.kt`, `LeftMediaAppsColumn.kt`, `BottomAppsSplitDock.kt`, `web/css/cockpit.css`):** ปรับคอนทราสต์ ลำดับสายตา และพื้นที่สัมผัสบนจอแนวนอน 14.6 นิ้ว ทั้งโหมดมืด/สว่าง, `Aero Glass HUD`, `Cyber Neon` (`#00F5FF`), มาตรวัด 7-Segment, TPMS 4 ล้อ, แถบแบตเตอรี่ และ Trip A/B (ทั้งโหมดเต็มจอและ Split-Screen)
- **Safe Token Storage & Error Metadata (`GacConnectNativeClient.kt`, `AndroidManifest.xml`, `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`):** เข้ารหัส `session_json` และ `pending_verify_ticket` ด้วย Android Keystore AES-256-GCM (`enc_v1:`, migrate อัตโนมัติจาก plaintext เดิม + fallback บน ROM ที่ Keystore ใช้ไม่ได้), ยกเว้น `aion_v_gac_session_v2.xml` จาก Auto Backup / device transfer, เพิ่ม `getRateLimitRemainingSec()` และจำแนก error (`DNS`/`Timeout`/`TLS`/`5xx`/`429`/`authExpired`) อย่างชัดเจน
- **GAC Cloud Sync Guardrails (`CockpitViewModel.kt`, `web/js/gac-client.js`):** เพิ่ม Single-flight guard (`AtomicBoolean`), Offline short-circuit, เคารพ HTTP `429` / `Retry-After`, และ Exponential Backoff (`30s → 60s → 120s → 240s → 300s`) พร้อมรีเซ็ตเมื่อสำเร็จ/ต่อเน็ตใหม่/ล็อกอิน/ออกจากระบบ
- **AI Box Multi-Window & Accessibility Fallbacks (`SplitScreenAccessibilityService.kt`, `CockpitViewModel.kt`, `MainActivity.kt`, `VehicleSplitActivity.kt`):** ป้องกัน `wm.addView` overlay crash บน ROM ที่จำกัดสิทธิ์, คืนค่า `Boolean` จาก `toggleQuickAssistMenu()`, เพิ่ม fallback `BoundsLaunchResult` และ cancellable split-step runnables, พร้อมครอบ `WindowMetrics` ด้วย `try/catch`
- **Build Reliability & Native-Only Scope (`Build_APK.bat`, `.github/workflows/build-apk.yml`, `README.md`, `tools/generate-brand-logo.ps1`, `tools/generate-android-icons.ps1`):** `Build_APK.bat` อ่าน `versionName` จาก Gradle อัตโนมัติและตรวจไฟล์ APK/copy errorlevel; CI ตรวจความตรงกันของ `version.json` กับ `build.gradle.kts`, ใช้ `--no-daemon`, และ `if-no-files-found: error`; ปรับ `README.md` และ `tools/*.ps1` ให้มุ่งเน้น Native Kotlin + Jetpack Compose (`android/`) เท่านั้น

---

## [2.18.2] - 2026-12-31

### Fixed (Clean Cyber Neon Digital Digits & Crisp Aero Glass HUD)
- **Cyber Neon (`RightVehicleColumn.kt`, `web/js/app.js`):** ลบเส้นแกนสีขาว (`neonFilamentCoreColor` / `rgba(255,255,255,0.94)`) ภายในตัวเลข Digital Speedometer 7-Segment ออกทั้งหมด เหลือแสงเรือง Electric Cyan `#00F5FF` สะอาดคมชัด
- **Aero Glass HUD (`RightVehicleColumn.kt`, `CockpitTheme.kt`, `web/css/cockpit.css`, `web/js/app.js`):** ลบขอบฟุ้งเบลอ (`glowStroke` / `drop-shadow`) บนตัวเลขดิจิทัล ปรับสีตัวเลขให้คมชัดคอนทราสต์สูง (`#7EE8FF` โหมดมืด / `#0369A1` โหมดสว่าง), ปรับสี `HOLO HUD` และสเกล `0–180` รวมถึงเพิ่มความทึบพื้นรองการ์ด `CockpitSubCard(lowSurface = true)` เพื่อให้อ่านตัวเลขทุกจุดได้อย่างชัดเจน

---

## [2.18.1] - 2026-12-31

### Fixed (True 1:1 Square Album Artwork Frame — Zero Stretch / Zero Overflow)
- **ล็อกกรอบ Album Artwork เป็นสี่เหลี่ยมจัตุรัส `1:1` (`LeftMediaAppsColumn.kt`, `web/index.html`, `web/css/cockpit.css`)**:
  - เปลี่ยนกรอบปกอัลบั้มทั้งโหมดเต็มจอและโหมดย่อ Split-Pane ให้คำนวณขนาดจัตุรัสใหญ่สุดพอดีพื้นที่ด้วย `BoxWithConstraints` (`minOf(maxWidth - 16.dp, maxHeight - 4.dp)`) และ CSS Container Query (`min(100cqw, 100cqh)`) จัดกึ่งกลางพร้อมขอบสมมาตร ไม่ยืดสูง/กว้างจนภาพล้นเมื่อซ่อนหรือเปิด Bottom Dock
  - เพิ่ม `AlbumArtworkContent`: ปกสี่เหลี่ยมจัตุรัส (`0.85..1.18`) ใช้ `ContentScale.Crop` คมเต็มกรอบ ส่วน Thumbnail แนวนอน/แนวตั้ง (เช่น YouTube `16:9`) แสดงภาพเต็มใบด้วย `ContentScale.Fit` บนพื้นหลังจางเพื่อไม่ให้ตัดขอบ

---

## [2.18.0] - 2026-12-31

### Changed & Fixed (Full-Line Trip Cards, Theme Stage Backgrounds & Pure Cyan Cyber Neon)
- **Trip A / Trip B Full Cockpit แสดงครบทุกบรรทัด (`RightVehicleColumn.kt`, `cockpit.css`, `app.js`)**:
  - จัดลำดับ `TripCompactCard` ใหม่ ย้ายป้ายประสิทธิภาพ (`🌿 ประหยัด`) ไปชิดขวาเหนือเวลา/ความเร็วสูงสุด ไม่ถูกตัดเป็น `🌿 ประหยั` อีกต่อไป
  - ปรับขนาดตัวอักษรแบบ responsive (`BoxWithConstraints` `lineSp`) และช่องไฟแถบพลังงาน/ค่าไฟ ให้แสดงข้อความเต็มครบทุกตัวอักษรในบรรทัดเดียว (`🔋 26.9% • ⚡ 20.3 kWh • 7.0 กม./kWh` และ `💰 ค่าไฟ 60.83 บาท (0.43 ฿/กม.)`) ไม่มี `...`
- **ยกเลิก Aura ใต้ตัวรถ และเพิ่มภาพฉากหลังตามแต่ละธีม (`RightVehicleColumn.kt`, `GacVehicleSplitScreen.kt`, `CockpitTheme.kt`, `web/`)**:
  - ลบ `BlueprintAmbientAura` และ radial aura ใน `.svg-car-wrap` ออกทั้งหมด
  - เพิ่ม `VehicleThemeStageBackdrop` ใช้ภาพฉากหลังสถาปัตยกรรมความละเอียดคมชัดขนาดกะทัดรัด (JPEG 960×720, ~44–103 KB/ภาพ) ครบทั้ง 6 ภาพใน `res/drawable-nodpi/` และ `web/assets/backgrounds/`: `Cyber Neon`, `RS Track Carbon`, `Executive Gold`, `Aero Glass`, `M3 Minimal Dark` และ `M3 Minimal Light` พร้อม Scrim ช่วยให้อ่านค่า TPMS และแบตเตอรี่ได้คมชัด
  - ปรับ `TpmsWheelPod`, `SplitTpmsPod` และ `BatteryDetailsFooterBar` ให้โปร่งแสงเล็กน้อยกลมกลืนกับฉากหลัง
- **`Cyber Neon` เป็นสีฟ้า Electric Cyan ล้วน (`CockpitModels.kt`, `CockpitTheme.kt`, `RightVehicleColumn.kt`, `CockpitDialogs.kt`, `web/`)**:
  - ถอดสีชมพู/Magenta (`#FF00AA`) และโทนม่วงทั้งหมดออกจาก `Cyber Neon` (ฉากหลัง, ท่อไฟ Neon, L-corner brackets, กรอบ Highlight, เลข 7-Segment, แถบความเร็ว LED และการ์ดพรีวิวใน Theme Studio) ใช้โทนฟ้า Electric Cyan `#00F5FF` / `#00B8E6` / `#70FAFF` คู่แกนหลอดสีขาว `#FFFFFF` ล้วน

---

## [2.17.0] - 2026-12-31

### Changed (Complete Theme Architecture Overhaul — 5 Truly Distinct Cockpit Styles)
- **รื้อระบบ Theme ใหม่ทั้งหมด (`CockpitModels.kt`, `CockpitTheme.kt`, `CockpitScreen.kt`, `LeftMediaAppsColumn.kt`, `RightVehicleColumn.kt`, `BottomAppsSplitDock.kt`, `GacVehicleSplitScreen.kt`, `CockpitDialogs.kt`, `web/`)**:
  - จำกัด Material Design 3 ไว้เฉพาะ **`M3 Minimal`** (`m3_minimal`) เท่านั้น และยกเลิกสีจุด M3 clones เดิมทั้งหมด (รองรับ migrate ค่าเก่าอัตโนมัติ)
  - **`Cyber Neon` (`cyber_neon`) — True Emissive Neon:** ฉากหลัง `#020308` + **Synthwave Perspective Laser Grid**, แสงฟุ้ง `BlurMaskFilter` นอกกรอบ (unclipped `drawBehind`), หลอดนีออน Cyan `#00F5FF` + Hot Magenta `#FF00AA` แกนขาว **`#FFFFFF` filament core** + มุมวงเล็บเรืองแสง, ปุ่มหลักแบบกลวงเรืองแสง, ไฟใต้ท้องรถนีออน และเลข 7-Segment พลาสม่าแกนขาว
  - **`Executive Gold` (`luxury_gold`):** พื้นหลังออบซิเดียนขัดเงา + ขอบทองแชมเปญ 24K สองชั้น (Inset Pinstripe) + ปุ่มโลหะทองและตัวเลขแชมเปญ
  - **`RS Track Carbon` (`sport_carbon`):** **มุมตัด 45° (`CutCornerShape`)**, ลายคาร์บอนไฟเบอร์, แถบ Racing Red ด้านบน, เรดาร์ crosshair รอบผังรถ และแถบ LED **F1 Shift-Light (Green → Amber → Red)**
  - **`Aero Glass HUD` (`aero_glass`):** ลูกแก้ว **Aurora Mesh** 3 สีส่องทะลุการ์ดกระจกฝ้าโปร่งแสงพร้อมขอบสะท้อนแสงทแยง (รองรับทั้งโหมดมืดและสว่าง)
  - เปลี่ยนตัวเลือกธีมใน `⚙️ ตั้งค่า` และหน้ายืนยันรถเป็น **Visual Theme Studio Gallery** การ์ดตัวอย่างรูปร่าง/โทนสีจริง 3 คอลัมน์

---

## [2.16.0] - 2026-12-31

### Added & Fixed (Cyber Neon Theme Style + Full Cockpit Text Fit Polish)
- **เพิ่มธีม `Cyber Neon (นีออนเรืองแสง)` (`CockpitModels.kt`, `CockpitTheme.kt`, `RightVehicleColumn.kt`, `GacVehicleSplitScreen.kt`, `web/`)**:
  - เพิ่ม `CockpitThemeSwatch.CYBER_NEON` (`"cyber_neon"`) เลือกได้ใน `⚙️ ตั้งค่า` และหน้ายืนยันรถหลังล็อกอิน (รองรับทั้งโหมดมืด `#04060C` + `#00F5FF` / `#E879F9` / `#FF2A85` และโหมดสว่าง)
  - ฉากหลังรถ **Dual-Tone Neon Aura** (Cyan + Magenta), แสง **Chassis Bloom** รอบผังรถ/ไฟ DRL/ไฟท้าย, การ์ดพื้นหลังไล่เฉดนีออน และ **Plasma 7-Segment Digital Speedometer** พร้อมแถบ LED ไล่สี Cyan → Magenta (`>102`) → Hot Pink (`>150`)
  - รองรับ 1:1 บน Web Companion (`web/css/cockpit.css`, `web/js/vehicle-catalog.js`, `web/js/app.js`)
- **Full Cockpit Fit Polish (`RightVehicleColumn.kt`)**:
  - ปรับ padding/ขนาดฟอนต์ `BatteryDetailsFooterBar` และ `TpmsWheelPod` เพื่อไม่ให้ตัวท้าย `12.6V` และ `°C` ชิด/ถูกตัดขอบขวาในโหมดเต็มจอ

---

## [2.15.0] - 2026-12-31

### Changed & Fixed (7-Segment Automotive Digital Speedometer — Zero Split Overlap)
- **เปลี่ยนมาตรวัดความเร็วเป็นแบบดิจิทัล 7-Segment (`RightVehicleColumn.kt`, `GacVehicleSplitScreen.kt`, `web/`)**:
  - แก้ปัญหาตัวเลขความเร็วบังเข็มในโหมด Split-Screen โดยแทนที่ `AnalogDigitalSpeedometerGauge` ด้วย **`DigitalSpeedometerGauge`** (และ SVG 7-Segment บน Web Companion)
  - แยก 2 โซนชัดเจนไม่ทับกัน: **โซนบน** ตัวเลข LED/LCD 7-Segment 3 หลัก (`888` Ghost Matrix + ป้าย `DIGITAL / KM/H / กม./ชม.`) • **โซนล่าง** แถบความเร็ว LED เอียง 24–30 ช่อง (`0–180 กม./ชม.`) พร้อมตัวเลขสเกล `0–180` จัดชิดขอบปลอดภัย
  - เปลี่ยนสีอัตโนมัติตามช่วงความเร็ว (สีธีมหลัก / เหลือง ≥125 / แดง ≥150) และปิดแสง Glow อัตโนมัติในโหมด `PURE_MINIMAL`
- **Virtual Device Verification Hooks (`CockpitViewModel.kt`, `MainActivity.kt`, `VehicleSplitActivity.kt`)**:
  - รองรับ Intent Extra แบบ headless สำหรับทดสอบความเร็วและโหมด Split-Screen บน Emulator โดยไม่เพิ่มปุ่มทดสอบใดๆ บน UI

---

## [2.14.0] - 2026-12-30

### Added (Real Multi-Layer MediaSession Shuffle Control)
- **ปุ่มสุ่มเพลง (Shuffle 🔀) ใน Media Player (`LeftMediaAppsColumn.kt`, `web/`)**:
  - เพิ่มปุ่ม `ShuffleControlButton` / `#btn-media-shuffle` ด้านขวาของแถบปุ่มควบคุมเพลง (ใกล้มือคนขับ RHD) โดยคง `Prev / Play / Next` ไว้กึ่งกลางการ์ดสมมาตร พร้อมจุดสถานะ `Active` และรองรับทั้ง Light/Dark และ `PURE_MINIMAL`
  - เพิ่มโหมด Responsive Compact (`maxWidth < 340.dp` / `@media (max-width: 1120px)`) เพื่อไม่ให้ปุ่มทับกันบนหน้าจอแคบ
- **ระบบสั่งสุ่มเพลงจริง 4 ชั้น (`MediaPlaybackListenerService.kt`, `CockpitViewModel.kt`, `build.gradle.kts`, `AndroidManifest.xml`)**:
  - เพิ่มไลบรารี `androidx.media:media:1.7.0` และ `androidx.media3:media3-session:1.3.1` (เข้ากันได้กับ `compileSdk = 34` / `minSdk = 26`) พร้อม `<queries>` สำหรับ `MediaBrowserService` และ `MediaSessionService`
  - ตรวจจับและสั่งงานครบทั้ง 4 ชั้น: (1) `PlaybackState.CustomAction` (Spotify / YT Music), (2) `Media3` `MediaController.shuffleModeEnabled` (รันบน Main Looper อย่างปลอดภัย), (3) `MediaControllerCompat.TransportControls.setShuffleMode` พร้อม Extra Binder handshake ล่วงหน้า, และ (4) `Notification.Action` + `SET_SHUFFLE_MODE` fallback พร้อมตรวจยืนยันผลลัพธ์จริงหลัง 280–620 ms และแจ้งเตือนชัดเจนเมื่อแอปสื่อล็อกโหมดสุ่ม
- **Web Companion PC Preview (`web/js/app.js`)**:
  - รองรับการสุ่มเพลงถัดไปจริงไม่ซ้ำเพลงเดิมทั้งกดปุ่ม Next และเล่นต่อเนื่องอัตโนมัติ พร้อมบันทึกสถานะใน `localStorage` (`aion_v_media_shuffle`)

---

## [2.13.0] - 2026-12-30

### Changed & Removed (Integrated Car+Battery Blueprint, Hero Speedometer & Zero Remote Buttons)
- **รวมข้อมูลแบตเตอรี่ไว้ในการ์ดตัวรถ & ลมยาง (`RightVehicleColumn.kt`, `GacVehicleSplitScreen.kt`, `CockpitDialogs.kt`, `web/`)**:
  - แสดง **`% แบตเตอรี่`** ในกรอบ Capsule คอนทราสต์สูง (`CarCenterBatteryBadge` / `.car-center-soc-pill`) กลางแพ็กแบตในผังโครงสร้างรถ Top-Down ทั้งหน้าหลัก, Split-Screen และหน้า Preview
  - เพิ่มแถบสรุปแบตเตอรี่ด้านล่างของการ์ดตัวรถ (`BatteryDetailsFooterBar` / `.blueprint-battery-footer`): **ซ้าย** ระยะทางวิ่งได้ตัวใหญ่ + สถานะพร้อมวิ่ง/ชาร์จ • **ขวา** `อุณหภูมิแบต • HV Voltage • 12V`
  - ย้าย **ป้ายทะเบียนไทยแตะซ่อนเลข (`••• ••••`)** ไปไว้ที่แถบหัวรถด้านบนข้างชื่อเล่นรถ
- **ยกเลิกปุ่มสั่งงานรีโมตทั้งหมด (`CockpitScreen.kt`, `RightVehicleColumn.kt`, `web/`)**:
  - ลบ `QuickVehicleControlsRow` / `#rhd-quick-controls-row` และยกเลิก click listener คำสั่งรีโมตบนชิปสถานะ/ผัง SVG เพื่อให้หน้าจอแสดงข้อมูลอ่านอย่างเดียวที่สะอาดและไม่สับสน
- **ขยายหน้าปัดความเร็วขนาดใหญ่ (`HeroSpeedometerCard` / `SplitHeroSpeedometerCard` / `.hero-speedo-card`)**:
  - ขยายมาตรวัดเข็มอนาล็อก `250°` + ตัวเลขดิจิทัล **`36 sp`** เต็มพื้นที่กรอบขวาบน (`57%`) และเต็มความกว้างในโหมด Split-Screen พร้อมป้าย **`🅿️ จอดนิ่ง` / `🟢 กำลังขับ`**, เข็มทิศ, `MAX Speed` ของทริป และค่าเฉลี่ยกินไฟ

---

## [2.12.0] - 2026-12-30

### Changed & Removed (Blueprint-Only Top-Down View + Ambient Aura — Zero Real Car Images)
- **ยกเลิกการแสดงรูปรถจริงทุกรูปแบบทั้ง Android และ Web Companion**:
  - ลบ `VehicleShowroomStage.kt`, ลบโฟลเดอร์ `android/app/src/main/assets/vehicles/` และปรับ `build.gradle.kts` (`cleanLegacyVehicleAssets`) ไม่ให้แพ็กไฟล์รูปรถ PNG/WebP ลงใน APK
  - ลบ `GacVectorVehicleSilhouette` ออกจาก `GacBrandLogos.kt`
  - ลบปุ่มสลับมุมมอง, Compact TPMS Strip, เมนูเลือกสีตัวรถ และการอัปโหลดรูปรถเองออกจาก `RightVehicleColumn.kt`, `GacVehicleSplitScreen.kt`, `CockpitDialogs.kt` (`VehiclePersonalizeDialog`), `web/index.html` และ `web/js/app.js`
  - **มาตรฐานเดียว:** แสดงเฉพาะ **ผังโครงสร้างรถ Top-Down (`StructuralChassisCanvas` / `#aion-topdown-svg`) + TPMS 4 ล้อ** พร้อมฉากหลัง **`BlueprintAmbientAura`** ฟุ้งนุ่มนวลและป้ายทะเบียนไทยแตะเพื่อซ่อนเลข (`••• ••••`)

---

## [2.11.1] - 2026-12-30

### Changed (Ringless Ambient Aura Showroom Stage)
- **ยกเลิกวงแหวนโพเดียม 3D และเส้นขอบฟ้าใต้ตัวรถ (`VehicleShowroomStage.kt`, `web/css/cockpit.css`)**:
  - ถอดเส้นวงรีคู่ (`Stroke` ovals) และเส้นขอบฟ้าใต้ท้องรถออกทั้งหมด เปลี่ยนเป็นฉากหลัง **Ambient Aura** แบบฟุ้งนุ่มนวลหลายชั้นด้านหลังตัวรถ คู่กับเงาสัมผัสใต้ล้อธรรมชาติ
  - **Dark Mode:** Obsidian base + multi-stop elliptical Ambient Aura (`0.28` → `0.11` → `0.03` → transparent) + soft inner core mist (หายใจเป็นสีเขียวมรกตเบาๆ ขณะชาร์จ)
  - **Light Mode:** Pearl-alabaster base + overhead soft key-light + swatch-tinted Daylight Aura นุ่มนวลตามโทนสีธีม
  - **`PURE_MINIMAL`:** Pure matte plane + หมอกโมโนโครมบางเบา (ไร้แสงนีออนและไร้วงแหวน เรืองเขียวอ่อนเฉพาะขณะชาร์จ)

---

## [2.11.0] - 2026-12-29

### Added & Changed (Universal GAC Multi-Model, M3 + Pure Minimal Theme Engine, Showroom Stage & Decluttered RHD HMI)
- **Phase 1 — Universal GAC Model Profile, Dynamic Logos & Post-Login Confirmation (`CockpitModels.kt`, `GacBrandLogos.kt`, `CockpitViewModel.kt`, `CockpitDialogs.kt`, `web/js/vehicle-catalog.js`)**:
  - รองรับรถ GAC ในไทย 7 รุ่น: **AION V**, **AION Y Plus**, **AION UT**, **AION ES**, **HYPTEC HT**, **HYPTEC SSR**, **GAC M8** พร้อม `defaultTrimBadges` (แก้ข้อความเองได้), ความจุแบตเตอรี่ต่อรุ่น, สีตัวรถ, `supportedFeatures` และ Vector Silhouettes สำหรับรุ่นที่ไม่มี PNG
  - เพิ่ม `OwnerVehicleCustomization` ผูกตาม `VIN` (`carNickname`, `licensePlate`, `plateProvince`, `plateMasked` แตะที่ตัวป้ายเพื่อซ่อน/แสดงเลข `••• ••••`, เลือกรูปรถเองจากเครื่อง)
  - เพิ่ม **Dynamic Brand Wordmark / Emblem** (`GacDynamicModelLogo` / `renderGacModelLogoSvg`) และ **Post-Login Vehicle Confirmation Modal** ที่เปิดอัตโนมัติหลังล็อกอิน GAC Cloud หรือสลับไป `VIN` ที่ยังไม่ยืนยัน พร้อม Live Showroom Preview Card
- **Phase 2 — Material 3 Theme Engine (`PURE_MINIMAL`) & Adaptive `VehicleShowroomStage` (`CockpitTheme.kt`, `VehicleShowroomStage.kt`, `MainActivity.kt`, `VehicleSplitActivity.kt`)**:
  - รองรับโหมดแสง **Dark / Light / Auto (06:30–18:29 น.)** และ **8 Swatches**: `AUTO_MODEL`, **`PURE_MINIMAL` (Monochrome Zen: `#09090B`/`#FAFAFA`, ไร้แสงนีออนและวงแหวนเรืองแสง)**, `AION_CYAN`, `SUNSET_ORANGE`, `HYPTEC_CHAMPAGNE`, `EMERALD_MINT`, `TITANIUM_SLATE`, `NEBULA_PURPLE` พร้อม `animateColorAsState`
  - สร้าง `VehicleShowroomStage` แบบ GPU-friendly Canvas/Gradients: **Daylight Studio** (Light), **Night Cyber-Lounge** (Dark), และ **Architectural Matte Zen Stage** (`PURE_MINIMAL`)
- **Phase 3 — Decluttered Cockpit & EV Visual Hierarchy (`CockpitScreen.kt`, `RightVehicleColumn.kt`, `CockpitDialogs.kt`)**:
  - ลดความรกของ Top Bar (ล็อก RHD Thailand อย่างเดียว ไม่มีปุ่มสลับ LHD/RHD) รวบการตั้งค่ารองทั้งหมดเข้าสู่ **`SettingsHubDialog` (`⚙️ ตั้งค่า`)** จุดเดียว
  - ยกระดับ **Battery SoC (%)** และ **Remaining Range (กม.)** เป็น Hero Typography พร้อมปุ่มควบคุมหลักขนาดใหญ่ที่กรองตาม `supportedFeatures` และมีสถานะ inline (`กำลังส่ง...` → `สำเร็จ`)
- **Phase 4 — Split-Screen Sync, Quiet Status & Web Companion Parity (`GacVehicleSplitScreen.kt`, `web/index.html`, `web/css/cockpit.css`, `web/js/app.js`)**:
  - ซิงค์โลโก้ไดนามิก, ชื่อเล่นรถ, ฉาก `VehicleShowroomStage`, ป้ายทะเบียนแตะซ่อนเลข, `PURE_MINIMAL` Zen Mode และสถานะเน็ตแบบเงียบ (`Online` / `อัปเดต X นาทีที่แล้ว`) ทั้งบน Android Split-Screen และ Web Companion (`web/`)

---

## [2.10.0] - 2026-12-28

### Fixed & Added (Split-Screen Zero-Clip Rebalance + Trip A/B Cost Estimator 2569)
- **แก้ปัญหาข้อมูลโดนตัด/หายในโหมด Split-Screen (`GacVehicleSplitScreen.kt`, `RightVehicleColumn.kt`, `web/css/cockpit.css`)**:
  - **ส่วนหัว (Top Status Strip):** ลดความสูงโลโก้เป็น `13–16.5 dp` / `clamp(13px, 1.55vw, 16.5px)` และย่อข้อความซิงค์เป็นเวลาสั้น (`HH:mm` / `Demo`) ทำให้ป้ายสถานะ **`🔓 ไม่ล็อก` / `🔒 ล็อก` / `🚪 เปิด!`** ไม่โดนตัดเป็น `ไม่ล...`
  - **สัดส่วน 4 ชั้นแนวตั้ง:** ปรับเป็น **`30%` (Twin Gauges) : `35%` (ตัวรถ & ลมยาง) : `13%` (4 สถิติย่อย) : `22%` (ทริป A/B + ค่าไฟ)** ลด `padding` แนวตั้ง ย่อผังรถเป็น `88%` และใส่ **`Modifier.weight(1f)`** / `flex: 1 1 0` ให้กล่องยางคู่หน้า–หลังแบ่งความสูง `50:50` เท่ากัน ทำให้บรรทัดสถานะและอุณหภูมิของ **หลังซ้าย / หลังขวา** แสดงครบ 100%
  - **แถวการ์ดย่อย 4 ช่อง:** ย่อหัวข้อเป็น **`🛣️ ไมล์สะสม` | `⚡ กินไฟ` | `❄️ ในรถ` | `🌤️ ภายนอก`** พร้อมบรรทัดรองกระชับ (`วิ่งรวม`, `🌿 X.X กม./kWh`, `🌤️ อุ่น`, `🔥 ร้อน`) ไม่ขึ้น `...`
  - **Fallback Scroll:** เปิด Vertical Scroll แบบซ่อน Scrollbar อัตโนมัติเมื่อหน้าต่าง Split เตี้ยกว่า `490 dp` (`500 px` บน Web)
- **เพิ่มฟีเจอร์คำนวณค่าเดินทางใน Trip A / Trip B (`CockpitModels.kt`, `CockpitViewModel.kt`, `CockpitDialogs.kt`, `web/`)**:
  - แสดง **`💰 ค่าไฟ X.XX บาท (X.XX ฿/กม.)`** แบบ `tabular-nums` ในการ์ดทริป A/B ทั้งโหมดเต็มจอและ Split-Screen
  - เพิ่มหน้าต่างตั้งค่าเรทค่าไฟปี 2569 (`ActiveDialog.TARIFF_SETTINGS` / `#tariff-settings-modal`) รองรับ 4 โหมด: **`🌙 TOU Off-Peak (3.00 ฿/kWh)`**, **`☀️ TOU On-Peak (6.38 ฿/kWh)`**, **`⚡ DC Fast Charge (8.00 ฿/kWh)`** และ **`✏️ กำหนดเอง (Custom)`** บันทึกถาวรลง `SharedPreferences` / `localStorage`, แนบยอดเงิน+เรทลง **ประวัติทริป (Trip Archive)** และรวมใน `Backup & Restore JSON`

---

## [2.9.0] - 2026-12-27

### Added & Changed (Trip A/B Electricity & Efficiency Calculator + Friendly Thai EV Labels)
- **Trip A / Trip B คำนวณการใช้ไฟฟ้าและอัตรากินไฟอัตโนมัติ (`CockpitModels.kt`, `CockpitViewModel.kt`, `CockpitDialogs.kt`, `web/js/app.js`, `web/js/android-bridge.js`)**:
  - ขยาย `TripSlot` และ `SavedTripEntry` (อิงความจุแบต **75.3 kWh**) เพิ่ม `usedSocPct` (`%`), `usedEnergyKwh` (`kWh`) และ `lastObservedSocPct` สำหรับเทียบค่า `SoC %` จริงจาก GAC Cloud ร่วมกับระยะทาง GPS (รองรับแวะชาร์จระหว่างทริปโดยไม่หักลบไฟที่ใช้ไปแล้ว)
  - แสดงผลในการ์ด **`🛣️ ทริป A`** / **`🧭 ทริป B`**, Split Mode และหน้าประวัติทริป: ป้าย **`🌿 ประหยัด` / `👍 ปกติ` / `🔥 กินไฟสูง`**, **`🔋 ใช้แบต X.X% • ⚡ X.X kWh`**, **`📊 กินไฟ X.X กม./kWh (XX.X kWh/100)`** และปุ่ม **`🔄 เริ่มใหม่`** / **`💾 บันทึก`**
- **ปรับข้อความและ Emoji ทุกส่วนของรถให้เข้าใจง่ายสำหรับผู้ใช้ทั่วไป (`RightVehicleColumn.kt`, `GacVehicleSplitScreen.kt`, `web/index.html`, `web/css/cockpit.css`)**:
  - **สถานะรถด้านบน:** `🔒 รถล็อกอยู่`, `🔓 ยังไม่ล็อก`, `🚪 ประตูเปิด!`, `🧳 ฝาท้ายเปิด!`, `❄️ แอร์เย็น`, `⚡ กำลังชาร์จ`, `🔌 เสียบสายชาร์จ`, `📡 รอสัญญาณเน็ต`
  - **แบตเตอรี่ & ความเร็ว:** `🔋 แบตเตอรี่รถ` (`🟢 พร้อมวิ่ง` / `🟡 ควรชาร์จ` / `🔴 แบตต่ำ!`), `แบตคงเหลือ`, `🛣️ วิ่งได้อีก`, `🌡️ แบต • ⚡ ไฟหลัก • 🔋 แบตเล็ก`, `🚀 ความเร็วรถ` + ทิศภาษาไทย (`🧭 ทิศเหนือ N`)
  - **ผังรถ & ลมยาง 4 ล้อ:** `🚗 สถานะตัวรถ & ลมยาง 4 ล้อ`, `🔄 หน่วย: PSI`, `🛞 ล้อหน้าซ้าย / ล้อหน้าขวา / ล้อหลังซ้าย / ล้อหลังขวา` พร้อมสถานะ `✅ ปกติ` / `⚠️ ลมอ่อน!` / `⚠️ ลมแข็ง` / `🔥 ยางร้อน!`
  - **แถวสถิติ 4 ช่อง:** `🛣️ ไมล์สะสม` (`วิ่งรวมทั้งหมด`), `⚡ อัตรากินไฟ` (`~กม./หน่วย` + ป้ายความประหยัด), `❄️ อุณหภูมิในรถ` (`🧊 เย็นฉ่ำ` / `😊 เย็นสบาย` / `🌤️ อุ่น`), `🌤️ อากาศนอกรถ` (`🔥 อากาศร้อน` / `☀️ อบอุ่น` / `🍃 เย็นสบาย`)

---

## [2.8.1] - 2026-12-27

### Changed & Added (Official `GAC | AION V 602 LUXURY` Brand Logo Lockup)
- **สกัดไฟล์โลโก้จริงพื้นหลังโปร่งใส (`tools/generate-brand-logo.ps1`, `tools/logo_source_crops.png`)**:
  - สกัดโลโก้ **`(G) GAC`** และ **`AION V 602 LUXURY`** (ตัว `A` ไม่มีขีดกลาง + ตัว `V` เอียงหนาเด่น + `602` ซ้อนบน `LUXURY`) ด้วย Luminance Seed + Dilation Halo Mask (`±4 px`) ให้ขอบ Anti-aliasing คมชัดไร้จุดดาวตกค้าง จัดเรียงเป็นแนวนอนความละเอียด **`1520×173 px`**
  - บันทึกไว้ที่ `android/app/src/main/res/drawable/gac_aion_v_602_luxury_logo.png` และ `web/assets/gac-aion-v-602-luxury-logo.png`
- **แทนที่ชื่อรุ่นข้อความธรรมดาในหัวการ์ดข้อมูลรถ (`RightVehicleColumn.kt`, `GacVehicleSplitScreen.kt`, `web/index.html`, `web/css/cockpit.css`)**:
  - **โหมดเต็มจอ (Normal Cockpit):** แสดงโลโก้สูง `23 dp / 23 px` พร้อมปรับสีอัตโนมัติในโหมดสว่าง/มืด (`ColorFilter.tint(p.textPrimary)` และ CSS `[data-theme="light"]` filter) ไม่กินพื้นที่ผังรถและ TPMS
  - **โหมด Split-Screen (GAC Vehicle-Only):** ย่อขนาดอัตโนมัติตามความกว้างหน้าต่าง Split (`15–20 dp` / `clamp(15px, 1.9vw, 19px)`) โดยคงความคมชัดของ `GAC | AION V 602 LUXURY`

---

## [2.8.0] - 2026-12-27

### Added (Self Split-Screen, One-Tap Partner App Picker & GAC Vehicle-Only Split Layout)
- **Self Split-Screen Architecture (`AndroidManifest.xml`, `VehicleSplitActivity.kt`, `MainActivity.kt`, `SplitScreenAccessibilityService.kt`)**:
  - เพิ่ม **`VehicleSplitActivity`** (`ACTIVITY_TYPE_STANDARD`, `resizeableActivity="true"`, `taskAffinity` แยก และไม่ใส่ `CATEGORY_HOME` / `screenOrientation`) เพื่อให้กล่อง AI Box ที่ล็อก Home Launcher สามารถเปิดแบ่ง 2 หน้าจอคู่กับแอปอื่นได้จริงผ่าน `ActivityOptions.setLaunchBounds` (อ้างอิงขนาดจอจริงด้วย `maximumWindowMetrics.bounds` / `getRealMetrics`) + `FLAG_ACTIVITY_LAUNCH_ADJACENT` + Accessibility `GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN`
  - ตรวจจับ `isInMultiWindowMode` และอัตราส่วนความกว้างหน้าต่างเทียบจอจริง (`windowWidth < fullScreenWidth * 0.78f`) ทั้งใน `MainActivity` และ `VehicleSplitActivity` เพื่อสลับ UI เป็น **GAC Vehicle-Only Split Layout** อัตโนมัติ และคืนกลับหน้า Cockpit เต็มจอทันทีเมื่อออกจาก Split Mode
  - ปรับ `SplitScreenAccessibilityService` ให้ปุ่ม `⌂ Home` ปิดหน้าต่าง Split ได้อย่างสะอาด และปุ่ม `⊞ Split` เปลี่ยนเป็น `⊞ ออก Split` เมื่อกำลังอยู่ใน `VehicleSplitActivity`
- **One-Tap Partner App Picker & `"AION V ข้อมูลรถ"` ใน Split Presets (`CockpitModels.kt`, `CockpitViewModel.kt`, `CockpitDialogs.kt`, `BottomAppsSplitDock.kt`)**:
  - เพิ่มปุ่ม **`◫ แบ่งจอข้อมูลรถ`** บน Top Bar เปิดแผงเลือกแอปคู่ในคลิกเดียว: แสดงปุ่มเปิดซ้ำ **แอปคู่ล่าสุด**, ปุ่ม **`⭐ บันทึก Preset`**, ตัวเลือกฝั่ง (`ข้อมูลรถอยู่ขวา RHD` / `อยู่ซ้าย`), สัดส่วน (`60/40`, `50/50`, `40/60`), แอปแนะนำ (`Google Maps`, `Spotify`, `YT Music`, `YouTube` + แอปด่วน/ล่าสุด) และรายการค้นหาแอปทั้งหมดบนกล่อง AI Box
  - เพิ่ม **`AION V ข้อมูลรถ` (`com.gacaion.vlauncher`)** พร้อมไอคอนแอปจริงใน `splitSelectableApps` และเพิ่ม Default Preset **`นำทาง + ข้อมูลรถ AION V (60/40)`** โดยไม่ปะปนใน App Drawer หรือ Quick Apps เดี่ยว
- **GAC Vehicle-Only Split Layout (`GacVehicleSplitScreen.kt`, `RightVehicleColumn.kt`, `web/`)**:
  - ซ่อน **Media Player**, **Quick Apps**, **Split Presets**, **App Drawer / `+ เพิ่มแอป` / `ซ่อนทางลัด`** และ **Bottom Dock** ทั้งหมดเมื่ออยู่ใน Split Mode
  - แสดงเฉพาะข้อมูลรถ GAC (`AION V 602 Luxury`, `SoC %` + ระยะทางวิ่ง + `Temp/HV/12V`, หน้าปัดความเร็วเข็ม+ดิจิทัล, ผังรถ + TPMS 4 ล้อ, สถิติย่อย 4 ช่อง และ `Trip A/B` แบบ `tabular-nums` Zero-Scroll) พร้อมปุ่ม **`🔄 แอปคู่`**, **`⇄ สลับฝั่ง`** และ **`⛶ ออก Split`**
  - รองรับโหมดจำลอง Split-Screen และ **`?split=1` / `?split=1&single=1`** บน PC Preview (`http://localhost:8787`) แบบ 1:1 และบันทึก `selfSplit` ใน Backup & Restore JSON

---

## [2.7.1] - 2026-12-27

### Changed & Added (Center 4-Metric Strip + Enlarged Twin Instrument Cluster: SoC Ring & Analog-Digital Speedometer)
- **ย้ายแถวสถิติย่อย 4 ช่องไปคอลัมน์กลาง (`RightVehicleColumn.kt`, `web/index.html`, `web/css/cockpit.css`)**:
  - ย้ายการ์ด **`ไมล์สะสม | สิ้นเปลือง | ในรถ | ภายนอก`** ไปวางใต้ผังโครงสร้างรถ & TPMS ในคอลัมน์กลาง (`49%`: `78%` Blueprint/TPMS + `22%` 4 Sub-Metrics) พร้อมปรับขนาดฟอนต์ Responsive ด้วย `BoxWithConstraints` (Android) และ `clamp()` (Web)
- **ขยาย `SoC` และ `ความเร็ว GPS` เป็น Twin Cockpit Instrument Cluster (`RightVehicleColumn.kt`, `web/index.html`, `web/css/cockpit.css`, `web/js/app.js`)**:
  - **ฝั่งซ้าย (`48%` — SoC Pod):** ขยายวงแหวน **`SoC`** (`84–136 dp` / `viewBox 112×112`) พร้อมขีดสเกลย่อย 12 ขีด วงแสงเรือง (glow arc) แอนิเมชันนุ่มนวล ตัวเลข `SoC %` ใหญ่ขึ้น และแสดงระยะทางวิ่ง + `Temp • HV • 12V` ด้านล่างอย่างสมมาตร
  - **ฝั่งขวา (`52%` — Analog-Digital Speedometer Pod):** อัปเกรดเป็นหน้าปัดเข็มอนาล็อก `250°` (`0–180 กม./ชม.`, `startAngle = 145°`, `90 กม./ชม.` อยู่ตำแหน่ง 12 นาฬิกา) มีขีดสเกล 19 ขีด ตัวเลขย่อย (`0, 30, 60, 90, 120, 150, 180` พร้อม Redline โซน `150–180`), แถบโค้งเรืองแสง, เข็มปลายเรียวแบบแอนิเมชัน (`animateFloatAsState` / SVG `rotate`) + ดุมเข็ม 2 ชั้น และตัวเลขความเร็วดิจิทัลคมชัดด้านล่าง
  - ซิงค์ทั้ง **Light & Dark Theme** แบบ 1:1 และอัปเดต `versionCode = 23` / `versionName = "2.7.1"`

---

## [2.7.0] - 2026-12-27

### Added (Auto-Refresh & Cellular Data-Saver, Home/App Recovery, GAC Session States & Backup/Restore)
- **Auto-Refresh หลังต่อเน็ต & โหมดประหยัดดาต้า Cellular (`CockpitViewModel.kt`, `CockpitModels.kt`, `CockpitDialogs.kt`, `web/`)**:
  - ทริกเกอร์ซิงค์ข้อมูลรถ (GAC Cloud) และสภาพอากาศอัตโนมัติเมื่อเครือข่ายกลับมาเชื่อมต่อหรือฟื้นจากพักเครื่อง (debounce `10–20` วินาที, เปิด/ปิดได้)
  - เพิ่มตัวเลือกปรับความถี่การซิงค์ GAC เมื่ออยู่บนเครือข่าย Cellular (`30 วิ`, `90 วิ (แนะนำ)`, `3 นาที`, `กดซิงค์เอง`) ในหน้าต่างเครือข่าย
- **ปุ่มกู้คืนหน้าโฮม & จัดการแอปค้าง (`AndroidManifest.xml`, `CockpitViewModel.kt`, `CockpitDialogs.kt`, `web/`)**:
  - เพิ่มสิทธิ์ `KILL_BACKGROUND_PROCESSES` และหน้าต่าง **`🛠 เครื่องมือ`** (`ActiveDialog.SYSTEM_TOOLS` / `#system-tools-modal`) พร้อมปุ่ม **`🏠 กลับหน้าโฮมทันที`**
  - เพิ่มปุ่ม **`🔄 รีสตาร์ท`** (`killBackgroundProcesses` + เปิดแอปใหม่ด้วย `FLAG_ACTIVITY_CLEAR_TASK`) และ **`⛔ Force Stop`** (เปิดหน้า App Info ของระบบ) ทั้งในเมนูเครื่องมือและเมนูเมื่อกดค้างแอปใน App Drawer
- **สถานะเซสชัน GAC Cloud ชัดเจน 4 แบบ (`CockpitScreen.kt`, `RightVehicleColumn.kt`, `CockpitViewModel.kt`, `web/`)**:
  - แยกชัดระหว่าง **`GAC Cloud` (เชื่อมต่อสำเร็จ)**, **`GAC (รอเน็ต)` (ไม่มีเน็ต/ชั่วคราว)**, **`GAC ยืนยันใหม่!` (เซสชันหมดอายุ — สีแดงพร้อมปุ่มลัด `🔑 ยืนยันบัญชีใหม่`)** และ **`GAC (Demo)`**
- **สำรองและกู้คืนค่าตั้งค่า (`Backup & Restore`) (`CockpitViewModel.kt`, `CockpitDialogs.kt`, `web/`)**:
  - ส่งออก (`Export`) และนำเข้า (`Import`) ไฟล์ `AION_V_Launcher_Backup.json` (บันทึกใน `Documents`/`Downloads` + Clipboard บน Android และดาวน์โหลด/อัปโหลดไฟล์บน Web) ครอบคลุม **Quick Apps, Split-Screen Presets, Trip A/B, ประวัติทริป, การตั้งค่าซิงค์ และธีม** (ไม่รวม Token รหัสผ่าน GAC)

---

## [2.6.2] - 2026-12-27

### Changed & Added (New AION Launcher Adaptive App Icon & Multi-Density Mipmap Set)
- **สร้างชุดไอคอน Adaptive Icon และ Mipmap ครบ 5 ความละเอียด (`tools/generate-android-icons.ps1`, `tools/icon_source.jpg`)**:
  - ตัดกรอบตาราง mockup ด้านนอกออก เหลือเฉพาะไอคอนหลักคมชัดพร้อม **safe inset `66%`** (`ic_launcher_foreground.png`: `108`–`432 px`) และ alpha feather `3%` เพื่อผสานเข้ากับพื้นหลัง gradient (`ic_launcher_background.xml`: `#293243 → #17202B`) โดยไม่ตัดส่วนสัญลักษณ์หรือข้อความ `"AION LAUNCHER"`
  - สร้าง `ic_launcher.png` (rounded-square `22%`) และ `ic_launcher_round.png` (circle `82%`) ครบทั้ง `mipmap-mdpi`, `hdpi`, `xhdpi`, `xxhdpi`, `xxxhdpi` และ `web/assets/icon-512.png`
- **อัปเดต `AndroidManifest.xml`, `mipmap-anydpi-v26/` และลบ `drawable/ic_launcher.xml` เก่า**:
  - เปลี่ยน `android:icon="@mipmap/ic_launcher"` และ `android:roundIcon="@mipmap/ic_launcher_round"`
  - อัปเดต `web/index.html` (`<link rel="icon">`, `?v=2.6.2`) และ `web/manifest.webmanifest` ให้ชี้ไปที่ `assets/icon-512.png`

---

## [2.6.1] - 2026-12-27

### Changed (1:1 Web & Native APK Visual Parity + `"AION V 602 Luxury"` Display)
- **แสดงชื่อรุ่น `"AION V 602 Luxury"` บนแอป Android จริง (`CockpitModels.kt`, `CockpitViewModel.kt`)**:
  - เปลี่ยนค่าเริ่มต้น `VehicleState.modelName` เป็น **`"AION V 602 Luxury"`** และเพิ่ม `formatAionModelDisplayName()` เพื่อคงชื่อรุ่น **`"AION V 602 Luxury"`** ไว้เสมอแม้หลังเชื่อมต่อ GAC International Cloud (ซึ่งส่งคืนเพียง `"AION V"`)
- **รื้อโครงสร้างหน้าเว็บ PC Preview ให้ตรงกับ Native Jetpack Compose แบบ 1:1 (`web/index.html`, `web/css/cockpit.css`, `web/js/app.js`)**:
  - ซิงค์ชุดสี `:root` และ `[data-theme="light"]` ให้ตรงกับ `DarkCockpitPalette` / `LightCockpitPalette` ใน `CockpitTheme.kt`
  - **Top Bar:** แคปซูลสถานะชั้นเดียวจุดสี, สภาพอากาศแนวนอน, ปุ่ม `▾ ซ่อนทางลัด` และปุ่มสลับธีมวงกลม `34×34 px`
  - **Media Card (38%):** แท็บ `Spotify | YT Music | YouTube` + ปุ่มขยายวงกลม `36 px`, ปกอัลบั้มตัวอย่าง SVG, ชื่อเพลง/ศิลปิน/ป้ายแหล่งเสียง และแถบ `Progress` แยกบรรทัดเวลาซ้าย-ขวา
  - **Vehicle Card (62%):** หัวการ์ด **`AION V 602 Luxury` + VIN + สถานะ + ซิงค์**, ผัง SUV `220×450` (`aspect-ratio: 0.49`) + TPMS 4 ล้อ, **วงแหวน `SoC 82 px` คู่ `ความเร็ว GPS` HUD**, แถว 4 การ์ดสถิติ, `TRIP A / B` (`⏱ เวลา • Max กม./ชม.` + ปุ่ม `Reset` / `บันทึก` สูง `36 px`) และเพิ่ม query `?v=2.6.1` กัน browser cache

---

## [2.6.0] - 2026-12-27

### Changed & Added (Symmetrical Cockpit UX, True SUV Blueprint Ratio, Larger Driving Fonts, Icon-Only Dock & Collapsible Shortcuts)
- **แก้ผังรถไม่ให้ยืด + ขยาย TPMS 4 ล้อ (`RightVehicleColumn.kt`, `web/css/cockpit.css`)**:
  - ล็อกสัดส่วนตัวรถเป็น SUV จริง **`aspectRatio(0.49f)` (`~1 : 2.04`)** พร้อมวาดกระจกมองข้าง เส้นฝากระโปรง กระจกหน้า-หลังเรียวสมส่วน และขยายยาง/กรอบ **TPMS 4 ล้อ** (ตัวเลขลมยาง **`24 sp`**, อุณหภูมิยาง **`12.5 sp`**, ป้ายตำแหน่ง **`11.5 sp`**)
- **ใช้พื้นที่ว่างการ์ดแบตเตอรี่ + ขยายตัวอักษรทั้งฝั่งขวา (`RightVehicleColumn.kt`, `web/css/cockpit.css`)**:
  - ย้าย **ความเร็ว GPS (`34 sp` + ทิศทาง `🧭` + สถานะชาร์จ/โหมด)** มาไว้ครึ่งขวาของการ์ดแบตเตอรี่คู่กับวงแหวน **`SoC 82 dp` (`19.5 sp`)** และระยะทางวิ่ง **`34 sp`** + **`Temp / HV / 12V` (`11 sp`)**
  - ขยาย **แถวสถิติ 4 ช่อง** (หัวข้อ `11.5 sp` / ตัวเลขหลัก **`19 sp`** แยกหน่วยอ่านชัด) และ **การ์ด `TRIP A / B`** (ระยะทาง **`27 sp`** + เพิ่ม `⏱ เวลาเดินทาง • Max กม./ชม.` + ปุ่ม `Reset` / `บันทึก` สูง **`36 dp`**)
- **แถบด้านล่าง 50:50 — Icon-Only & แคปซูลคู่แอปแถวเดียว (`BottomAppsSplitDock.kt`, `web/js/app.js`, `web/css/cockpit.css`)**:
  - **แอปด่วนเดี่ยว:** ซ่อนชื่อแอปในหน้า Home เปลี่ยนเป็นปุ่ม **Icon-Only Squircle `56×56 dp`** (ไอคอน `38 dp`, ไม่โดนตัดขอบ 100%)
  - **คู่แอป Split:** ปรับเป็น **แถวแนวนอนชั้นเดียว `56 dp`** (`[ไอคอน 30 dp | เส้นแบ่งฟ้า | ไอคอน 30 dp]` + ป้ายสัดส่วน **`34 dp / 12 sp`** + ปุ่มสลับ **`34×34 dp`**)
- **สมมาตรซ้าย–ขวา `38:62` + ขยายฟอนต์ Media (`CockpitScreen.kt`, `LeftMediaAppsColumn.kt`, `web/css/cockpit.css`)**:
  - ปรับความสูงแถบหัวการ์ดซ้ายและขวาให้เท่ากันที่ **`36 dp`**, ขอบการ์ด `14×12 dp`, gap `10 dp` ให้ขอบบนของ **ปกอัลบั้ม — ผังรถ — การ์ดแบตเตอรี่/ความเร็ว** ตรงกันเป็นเส้นระนาบเดียว และขยายฟอนต์ชื่อเพลง (`19 sp`), ศิลปิน (`13.5 sp`), แหล่งเสียง (`12 sp`), เวลาเพลง (`12 sp`)
- **ปุ่ม "ซ่อน / แสดงทางลัด" (`CockpitViewModel.kt`, `CockpitScreen.kt`, `web/index.html`, `web/js/app.js`)**:
  - เพิ่มปุ่ม **`▾ ซ่อนทางลัด` / `▴ ทางลัด`** บน Top Bar ฝั่งขวา (บันทึกสถานะถาวร) เพื่อพับแถบด้านล่างและขยายการ์ด Media + ข้อมูลรถเต็มหน้าจอได้ทันที

---

## [2.5.2] - 2026-12-25

### Changed (Half-Card Album Artwork Showcase with Balanced Margins)
- **ขยายกรอบแสดงภาพ Album Artwork ให้ใหญ่ประมาณครึ่งหนึ่งของ Card (`LeftMediaAppsColumn.kt`, `web/index.html`, `web/css/cockpit.css`)**:
  - **Android (`LeftMediaAppsColumn.kt`)**: ถอดการจำกัดขนาดสี่เหลี่ยม `196 dp` เดิม แล้วใช้ `Box` ที่กินพื้นที่ **`weight(1f)`** (~50–54% ของความสูงการ์ด) ภายในกรอบโค้งมน `22 dp` เว้นระยะขอบซ้าย-ขวาสมมาตร **`22 dp`** (`16 dp` Card padding + `6 dp` Artwork inset) และปรับโหมด Split-Pane แคบ (`< 270 dp`) ให้ภาพปกกิน **`weight(0.46f)`** ฝั่งซ้ายคู่กับปุ่มควบคุมฝั่งขวา
  - **Web / PC Preview (`web/index.html`, `web/css/cockpit.css`)**: จัดโครงสร้างแถบเลือก Source ไว้ด้านบนสุด แล้วขยาย `#media-artwork` ด้วย `flex: 1 1 52%`, `width: calc(100% - 12px)` พร้อมเว้น Margin ซ้าย-ขวา `24 px` และวงกลม Placeholder สวยงามเมื่อยังไม่มีปกอัลบั้ม (พร้อม `z-index: 2` บน `.media-artwork-img`)

---

## [2.5.1] - 2026-12-25

### Changed & Removed (Remove Test/DP/Fullscreen Buttons, Always Full-Scale Immersive & Inline Full Thai Date)
- **ลบปุ่มทดสอบ/จำลองออกจากหน้าหลักและหน้าต่างทั้งหมด (`CockpitScreen.kt`, `RightVehicleColumn.kt`, `CockpitDialogs.kt`, `CockpitViewModel.kt`, `CockpitModels.kt`, `web/index.html`, `web/js/app.js`, `web/js/android-bridge.js`)**:
  - ถอดปุ่ม **`▶ ทดสอบขับ`** (`#btn-drive-sim`) และการแตะป้ายความเร็ว GPS เพื่อจำลองขับ (`toggleMockDrive` / `mockDriveActive`)
  - ถอดปุ่ม **`🧪 Mock`** (`triggerMockGitUpdate` / `#btn-mock-git-update`) ใน Git App Updater, ปุ่ม **`▶ ทดสอบเปิด`** (`#btn-test-preset`) ใน Split Preset Manager, ปุ่ม **`🧪 ทดสอบจำลอง (PC)`** (`#btn-gac-demo-otp`) ในหน้าเข้าสู่ระบบ GAC และปุ่มรีเซ็ต/จำลองสิทธิ์ 9 ขั้นตอน (`#btn-reset-perms`, `#btn-grant-all-perms`) ใน Setup Wizard
  - คงการทำงานของ PC Preview (`http://localhost:8787`) ให้เปิดใช้งานได้ปกติโดยไม่มี Error (`?.` optional chaining)
- **ลบปุ่มปรับระยะ `dp` และปุ่มขยายเต็มจอมุมบนขวา — ใช้เต็มสเกลและเต็มจอตลอด (`MainActivity.kt`, `CockpitScreen.kt`, `CockpitViewModel.kt`, `web/index.html`, `web/css/cockpit.css`)**:
  - ลบปุ่ม **`${bottomSafeDp}dp`** (`cycleBottomSafePadding`) และปุ่มขยายเต็มจอ (`#btn-fullscreen`) ออกจากมุมบนขวา
  - ปรับขอบจอให้ใช้ขนาด **`dp` เต็มสเกล** (`padding = sysInsets + 8.dp` บน Android และ `100vw × 100dvh` / `padding-bottom: 0` บน Web)
  - เพิ่ม `onWindowFocusChanged(hasFocus)` ใน `MainActivity.kt` เพื่อบังคับ **Sticky Immersive Fullscreen** ค้างไว้ตลอดเวลาแม้ปิด Dialog หรือสลับหน้าต่าง
- **แสดงเวลาและวันที่ภาษาไทยแบบเต็มในแนวยาวบรรทัดเดียว (`CockpitViewModel.kt`, `CockpitScreen.kt`, `web/index.html`, `web/css/cockpit.css`, `web/js/app.js`)**:
  - ปรับรูปแบบวันที่เป็นแบบเต็ม เช่น **`วันศุกร์ที่ 25 ธันวาคม 2569`** วางเคียงข้างเวลาในบรรทัดเดียวกันแนวนอน (`flex-direction: row; align-items: baseline; white-space: nowrap;`) และแสดงตลอดโดยไม่ซ่อนในหน้าจอแคบ

---

## [2.5.0] - 2026-12-25

### Changed & Removed (Zero-Scroll Proportions, Remove Volume UI & Real Car Photo, Blueprint TPMS + `tabular-nums`)
- **ลบปุ่มปรับเสียง (Volume Up/Down/Slider/DSP) ออกทั้งหมด (`LeftMediaAppsColumn.kt`, `CockpitViewModel.kt`, `MediaPlaybackListenerService.kt`, `CockpitModels.kt`, `AndroidManifest.xml`, `web/`)**:
  - ถอดสิทธิ์ `MODIFY_AUDIO_SETTINGS`, โค้ด `DynamicsProcessing`/`Equalizer`, `volumeReceiver`, `setVolumePercent`/`adjustVolume` และ UI ปรับเสียงทั้ง Android และ Web คงไว้เฉพาะปุ่มควบคุมหลักที่ทำงานได้จริง (`Prev`, `Play/Pause`, `Next`, `Progress`, สลับแหล่งสื่อ, เปิดเต็มจอ)
  - ปรับขนาดปกอัลบั้มและระยะห่างภายในคอลัมน์ Media ให้รับกับความสูงจริง (`BoxWithConstraints` แนวตั้ง/แนวนอนอัตโนมัติ) พร้อม `maxLines` + `ellipsis` ไม่ดันปุ่มชิดขอบล่าง
- **ยกเลิกรูปตัวรถจริง → ผังโครงสร้างรถ + TPMS 4 ล้อ (`RightVehicleColumn.kt`, `web/index.html`, `web/js/app.js`)**:
  - ลบไฟล์ภาพ `aion-v-custom-cutout.png` (Android & Web), `VehicleCutoutHeroStage`, `_carHeroBitmap`, `#view-showroom`, `.stage-tabs` ออกทั้งหมด
  - แสดง **ผังโครงสร้างรถมุมบน (Top-Down EV Blueprint `Canvas`/`SVG`)** คู่กับ **TPMS 4 ล้อ (แรงดัน + อุณหภูมิยางแต่ละล้อ `°C`)**, `SoC %`, ระยะทางวิ่ง, อุณหภูมิแบต, `HV Volt`, `12V`, ไมล์สะสม, อัตราสิ้นเปลือง, อุณหภูมิในรถ/ภายนอก และ `Trip A / Trip B` (`Reset`/`บันทึก`/`ประวัติ`) ครบจบในหน้าเดียวโดยไม่ต้อง Scroll
- **จัดสัดส่วนความสูง & `tabular-nums` (`CockpitScreen.kt`, `BottomAppsSplitDock.kt`, `web/css/cockpit.css`)**:
  - ใช้ `fontFeatureSettings = "tnum"` (Compose) และ `font-variant-numeric: tabular-nums` (CSS) กับตัวเลขทุกจุดเพื่อไม่ให้การ์ดขยับกระตุกเวลาตัวเลขเปลี่ยน
  - ปรับความสูง Top Bar (`46 dp` / `46 px`) และแถบด้านล่าง 2 โซน (`88 dp` /ปุ่ม `56 px`) เพื่อคืนพื้นที่แนวตั้งและไม่เกิด Scrollbar เกินจำเป็นบนจอ 14.6 นิ้ว

---

## [2.4.1] - 2026-12-25

### Changed (Distinct Two-Zone Bottom Dock: Single Quick Apps vs Dual-Icon Split Presets)
- **แยกโครงสร้างและอัตลักษณ์ปุ่มแถบด้านล่างเป็น 2 โซนชัดเจน (`BottomAppsSplitDock.kt`, `CockpitViewModel.kt`, `CockpitScreen.kt`)**:
  - **โซนซ้าย (~52%) — `📱 แอปด่วนเดี่ยว`:** การ์ดโทนเข้มเรียบ (`surface` + `outline`), ปุ่ม **`ทั้งหมด` (`66×60 dp`)** และปุ่มแอปเดี่ยวทรงสี่เหลี่ยมมนแนวตั้ง **`72×60 dp` (ห่าง `8 dp`)** แสดงไอคอนเดี่ยวใหญ่ `30 dp` ขยายเป็น **8 ช่อง** (migrate ข้อมูลเดิม 6 ช่องอัตโนมัติไม่สูญหาย) พร้อมเลื่อนแนวนอน กดค้างลบเป็นช่อง `+ เพิ่มแอป` และแตะ `+` เพื่อเลือกแอปบันทึกถาวร
  - **โซนขวา (~48% ใกล้มือคนขับ RHD) — `◫ คู่แอปแบ่ง 2 จอ (Split)`:** การ์ดโทนฟ้า Cockpit Tinted (`primaryContainer` + ขอบสีฟ้า `primary`), ปุ่มคู่แอปทรงแคปซูลแนวนอนกว้าง **`min-width 178 dp × 60 dp` (ห่าง `8 dp`)** แสดง **กรอบจำลอง 2 หน้าจอ `[ไอคอนซ้าย | เส้นแบ่งสีฟ้า | ไอคอนขวา]`** พร้อมปุ่ม **สัดส่วน `50/50`, `60/40`, `40/60` (`height 24 dp`)** และปุ่ม **สลับซ้าย-ขวา `⇄` (`30×24 dp`, ห่าง `6 dp`)** ปิดท้ายด้วยปุ่ม `+ เพิ่มคู่` และ `จัดการ` (`64×60 dp`)
  - รองรับการแรปเป็น 2 แถวอัตโนมัติเมื่อหน้าจอแคบ (`< 760 dp` / `< 980 px`) และคงระยะเผื่อขอบล่างพ้นแถบควบคุมแอร์รถเสมอ (ปรับระยะ Toast ขึ้นเป็น `bottom = 104 dp`)
- **ซิงค์ PC Preview (`web/index.html`, `web/js/app.js`, `web/css/cockpit.css`, `web/js/android-bridge.js`)**:
  - ปรับ `#bottom-apps-dock` เป็น 2 การ์ดโซน (`.dock-zone-single` และ `.dock-zone-split`) พร้อม `.combo-dual-frame` / `.combo-split-bar` และเพิ่ม event กดสลับสัดส่วน `50/50 · 60/40 · 40/60` โดยตรงบนปุ่มคู่แอป

---

## [2.4.0] - 2026-12-23

### Changed (Custom Cutout Vehicle Dashboard, Full-Height Media Control & Bottom Quick/Split Dock)
- **ยกเลิกแผนที่ตรงกลาง → โซนรายละเอียดรถยนต์ GAC AION V + รูปรถตัดฉากหลัง (`RightVehicleColumn.kt`, `CockpitModels.kt`, `CockpitViewModel.kt`)**:
  - ลบ `CenterMapsColumn.kt`, `android/app/src/main/assets/cockpit_map.html`, `web/cockpit_map.html`, `MapsNavState`, `AionVColors`, และ `ActiveDialog.HOME_WORK_CONFIG` ออกทั้งหมด
  - ตัดฉากหลังสีขาวจากภาพรถที่แนบ แปลงเงาพื้นเป็นเงาโปร่งใส ลบขอบขาว (white-matte decontamination) และปรับความคมชัด/คอนทราสต์ด้วย unsharp mask & micro-contrast บันทึกเป็น **`aion-v-custom-cutout.png`** (ทั้ง `web/assets/vehicles/` และ `android/app/src/main/assets/vehicles/`)
  - **ยกเลิกฟีเจอร์เปลี่ยนสีรถทั้งหมด** ใช้ภาพตัดฉากหลังที่แนบมาแสดงเพียงภาพเดียว พร้อมข้อมูลรวมศูนย์ไม่ซ้ำซ้อน: ความเร็ว GPS, สถานะล็อก/ประตู/ฝาท้าย/แอร์/ชาร์จ, วงแหวนแบตเตอรี่ `SoC %` + ระยะทางวิ่ง + HV Volt, แผนผังลมยาง TPMS 4 ล้อ, ไมล์สะสม, อัตราสิ้นเปลือง (`kWh/100`), แบต 12V, อุณหภูมิแบต/ในรถ/ภายนอก และ Trip A / Trip B (`Reset` / `บันทึก` / `ประวัติ`)
- **ขยาย Media Control เต็มความสูงด้านซ้าย (`LeftMediaAppsColumn.kt`)**:
  - ขยายการ์ด Media Player (`Spotify` / `YT Music` / `YouTube`) เต็มคอลัมน์ซ้าย (~36%) พร้อมปกอัลบั้มขนาดใหญ่, ชื่อเพลง/ศิลปิน, แถบเวลา, ปุ่ม `Prev / Play-Pause / Next` และแถบปรับเสียง 3 ชั้น (`Vol −` / `ResponsiveVolumeTrack` / `Vol +` / `%`)
- **ย้ายแอปด่วน + คู่แอป (Split Presets) ลงแถบแนวนอนด้านล่าง (`BottomAppsSplitDock.kt`)**:
  - สร้าง `BottomAppsSplitDock` เต็มความกว้างเหนือระยะขอบแอร์รถ รวม **แอปด่วน (Quick Apps)** (แตะเปิด, กดค้างลบเป็น `+`, แตะ `+` เลือกแอปบันทึกถาวร, ปุ่ม `แอปทั้งหมด`) และ **คู่แอป (Split-Screen Presets)** (กดเปิดคู่แอป, ปุ่มสลับซ้าย-ขวา `⇄`, สัดส่วน `50/50`, `60/40`, `40/60`, ปุ่ม `คู่แอป` เพื่อจัดการ/แก้ไข)
- **ซิงค์ PC Preview (`web/index.html`, `web/css/cockpit.css`, `web/js/app.js`, `web/js/android-bridge.js`)**:
  - ยกเลิก `maps-center-zone` และตัวเลือกสีรถ เปลี่ยนเป็น `36fr | 64fr` + `#bottom-apps-dock` แสดง `aion-v-custom-cutout.png` และย้ายไมล์สะสม/อัตราสิ้นเปลืองจาก Top Bar ลงมาในการ์ดรายละเอียดรถ

---

## [2.3.1] - 2026-12-19

### Fixed & Changed (Responsive Non-Overlapping Controls & 3-Layer Real Volume Engine)
- **3-Layer Real Volume Engine (`AndroidManifest.xml`, `MediaPlaybackListenerService.kt`, `CockpitViewModel.kt`, `CockpitModels.kt`)**:
  - เพิ่มสิทธิ์ `MODIFY_AUDIO_SETTINGS` (normal permission) และเปลี่ยนเป็นระบบปรับเสียง 3 ชั้นสำหรับกล่อง Android AI Box / CarPlay:
    1. **`AudioManager` (`STREAM_MUSIC`):** ส่ง `FLAG_SHOW_UI` และ fallback ด้วย `setStreamVolume` แบบระบุ index ตรงๆ ปัดเศษ `.roundToInt()`
    2. **`MediaController` Volume:** ส่งคำสั่ง `adjustVolume` / `setVolumeTo` ให้แอปสื่อที่รองรับ remote/absolute volume
    3. **Software DSP Gain Attenuation (`DynamicsProcessing` / `Equalizer` session 0):** เมื่อเฟิร์มแวร์กล่อง AI Box หรือ CarPlay ล็อกเสียงระบบไว้คงที่ (`isVolumeFixed == true` หรือค้าง 100%) ระบบจะลด/เพิ่ม gain หน่วย dB ในระดับ global output mix และจำค่าถาวร (แสดงป้าย `DSP` เล็กๆ บนการ์ด Media) หรือเปิด System Volume Panel / แจ้งให้ปรับที่ปุ่มพวงมาลัยหากเฟิร์มแวร์ล็อก DSP ด้วย
  - เพิ่ม `BroadcastReceiver` รับ `android.media.VOLUME_CHANGED_ACTION` เพื่อซิงค์เปอร์เซ็นต์เสียงสดเมื่อกดปุ่มฮาร์ดแวร์
- **Responsive Non-Overlapping Buttons (`LeftMediaAppsColumn.kt`, `CockpitScreen.kt`, `CenterMapsColumn.kt`, `RightVehicleColumn.kt`, `CockpitDialogs.kt`)**:
  - แยก **Media Control** เป็น 2 แถวอิสระชัดเจน (Row 1: Transport `Prev / Play / Next` ด้วยกล่อง hitbox ชัดเจน, Row 2: ปุ่ม `Vol − 38×34dp` + `ResponsiveVolumeTrack` ที่ clamp thumb ให้อยู่ภายในกรอบเสมอไม่ทับปุ่มข้างเคียง + `Vol + 38×34dp` + ป้าย `%` กว้างขั้นต่ำ `36dp`)
  - ปรับ `CockpitScreen` ให้ **Top Bar** ฝั่งซ้ายเลื่อนแนวนอนได้และมี `Spacer(8dp)` คั่นจากฝั่งขวา พร้อมรองรับโหมดหน้าจอแคบ (`< 760dp` เช่น Split-Screen) โดยเรียงการ์ดแนวตั้งพร้อมความสูงชัดเจน
  - ปรับ Split-Screen Presets (`horizontalScroll` เมื่อแคบ), Quick Apps `3×2` (สลับจัดแนวตั้งเมื่อกว้าง `< 96dp`), Center Maps (เพิ่มระยะห่าง Dock Card จากปุ่มลอยด้านขวา + ใช้ `AutoMirrored` icons ลด warning), Right Vehicle (ย่อวงแหวน SoC/TPMS อัตโนมัติ, กันข้อความทับปุ่มสีและปุ่มประวัติ) และ Dialogs (`FlowRow` + ขยาย `widthFraction` เมื่อจอแคบ)
- **Responsive PC Preview CSS (`web/css/cockpit.css`, `web/index.html`, `web/js/android-bridge.js`)**:
  - ปรับ `.media-controls-row`, `.maps-window-actions`, `.maps-quick-chips` ให้ `flex-wrap: wrap` พร้อมขยาย `.vol-step-btn` เป็น `32×32px` และ `.vol-pct-label` เป็น `min-width: 34px`

---

## [2.3.0] - 2026-12-19

### Added & Changed (Real Google Maps App Windowing, Floating Return Pill & Zero-Carto Fallback)
- **Real Google Maps App Windowing (`CockpitViewModel.kt`, `SplitScreenAccessibilityService.kt`, `CenterMapsColumn.kt`, `CockpitScreen.kt`)**:
  - เปลี่ยนคอลัมน์กลางให้เรียกเปิด **แอป Google Maps จริง (`com.google.android.apps.maps`)** ผ่าน Intent จริง (`geo:0,0?q=...` และ `google.navigation:q=...&mode=d`) ได้ 3 โหมด:
    1. **วางกลางจอ (`Freeform Bounds`):** ชดเชยพิกัดจริงบนหน้าจอด้วย `decorView.getLocationOnScreen` + `boundsInWindow` แล้วส่ง `ActivityOptions.setLaunchBounds` + `setLaunchWindowingMode(5)` + `FLAG_ACTIVITY_LAUNCH_ADJACENT | FLAG_ACTIVITY_MULTIPLE_TASK`
    2. **แบ่งจอคู่ (`Split-Screen`):** เรียก `SplitScreenAccessibilityService.triggerSplitDock()` แล้วเปิด Google Maps คู่ด้านข้างอัตโนมัติ
    3. **เต็มจอ (`Fullscreen`):** เปิดเต็มหน้าจอด้วย `setLaunchWindowingMode(1)` พร้อมสลับ fallback อัตโนมัติหากเฟิร์มแวร์กล่อง AI Box ปิด Freeform (`enable_freeform_support = 0`)
- **Floating Return-to-Home Pill (`SplitScreenAccessibilityService.kt`, `CockpitViewModel.kt`)**:
  - เพิ่มแถบปุ่มลอย **`⌂ กลับโฮม AION V` / `⊞ แบ่งจอ` / `✕`** ผ่าน `TYPE_ACCESSIBILITY_OVERLAY` (และ fallback เป็น `TYPE_APPLICATION_OVERLAY` หากอนุญาต `SYSTEM_ALERT_WINDOW`) เมื่อเปิดแอป Google Maps จริง เพื่อให้กลับหน้าโฮมได้ใน 1 แตะ และซ่อนอัตโนมัติเมื่อกลับมาที่ Launcher
- **Quick Intent Shortcuts & Clean Center UI (`CenterMapsColumn.kt`, `CockpitModels.kt`)**:
  - ปุ่ม **`บ้าน`**, **`ที่ทำงาน`**, และ **`สถานีชาร์จ`** ยิง Intent ตรงไปยังแอป Google Maps จริงตามโหมดหน้าต่างที่เลือกไว้ (เปิดหน้าตั้งค่าถ้ายังไม่ระบุบ้าน/ที่ทำงาน)
  - แสดงสถานะเฟิร์มแวร์ (`Freeform OK` / `Split-Screen / เต็มจอ`) พร้อมปุ่มเด่น **`เปิดแอป Google Maps จริง`**, ปุ่ม **`⌂ โฮม`**, และ Live Google Maps Notification HUD (`maps.navActive`)
- **Zero-Carto / Zero-Watermark Fallback (`cockpit_map.html`, `web/js/app.js`, `web/js/android-bridge.js`, `web/index.html`)**:
  - ลบการเรียก `basemaps.cartocdn.com` (`© CARTO` ที่ขึ้นลายน้ำ `API KEY REQUIRED`) และลบ `maps.google.com/...&output=embed` ใน PC Preview ออกทั้งหมด
  - ใช้ **Dark-filtered OpenStreetMap (`tile.openstreetmap.org`) + Vector GPS Grid** ที่สะอาดและไม่มีลายน้ำแทน

---

## [2.2.1] - 2026-12-19

### Changed (Top Bar Odometer & Consumption + Remove Shortcut Button)
- นำปุ่มทางลัด Accessibility (`Icons.Rounded.AccessibilityNew` / `#btn-floating-assist-toggle`) ออกจาก Top Bar ทั้งฝั่ง Native Android (`CockpitScreen.kt`) และ PC Preview (`web/css/cockpit.css`)
- ย้าย **ระยะทางทั้งหมด (Odometer กม.)** และ **อัตราการสิ้นเปลืองเฉลี่ย (`kWh/100กม.`)** จากคอลัมน์ขวา (`RightVehicleColumn.kt`) ขึ้นไปแสดงเป็นแคปซูลรวมศูนย์บน **Top Bar** (`CockpitScreen.kt`, `web/index.html`, `web/js/app.js`)
- ลบ unused variable `activeDialog` ใน `CockpitScreen.kt` และลบ composable `BigStatBox` ที่ไม่ใช้แล้วใน `RightVehicleColumn.kt`

---

## [2.2.0] - 2026-12-19

### Fixed & Changed (GAC SMS `1001`, Dark Cockpit Navigation Map, Media Switcher, Full-Width Layout)
- **Fix GAC Login SMS OTP Error `1001` (`1004002015`)**:
  - อัปเดต `fnc-fnc-os-version-type` จาก `2.0.25` เป็น **`2.0.33`** ในทั้ง `GacConnectNativeClient.kt` และ `gac-bridge/start-launcher-server.ps1` (ตามสาเหตุที่ยืนยันใน `wattferry/gac-connect` Issue #6 & PR #7) และเพิ่มช่อง **"เวอร์ชันแอป"** ให้แก้เองได้บนหน้า Login
  - แสดงคำแนะนำชัดเจนเมื่อเซิร์ฟเวอร์ตอบ `1004002015` / `(1001)`
- **Dark Cockpit Navigation Map + Native Turn-by-Turn & Arrival SoC % HUD (`assets/cockpit_map.html`, `CenterMapsColumn.kt`)**:
  - แก้ปัญหา `"The Google Maps Embed API must be used in an iframe."` โดยเปลี่ยนเป็น `cockpit_map.html` (Dark Slippy Map `CartoDB Dark Matter @2x` พร้อม fallback `OpenStreetMap` โหมดมืด + เส้นทางสีฟ้า + หมุด `⚡` สถานีชาร์จ EV จาก Overpass API + ลูกศรนำทางหมุนตามทิศ)
  - รองรับการกรอก **Google Maps API Key** เพิ่มเติมในหน้าตั้งค่าแผนที่ เพื่อสลับเป็น Google Maps JS v3 + **`TrafficLayer` สภาพจราจรสด** ได้ทันทีโดยไม่ต้อง rebuild APK
  - เพิ่มป้ายบอกเลี้ยวสีเขียวด้านซ้ายบน, เสียงพูดบอกทางภาษาไทย (`TextToSpeech`), ปุ่มควบคุมลอย (`⤢`, `🔊/🔇`, `🧭`, `⚡`, `+`/`−`, `▲ กลับไปที่เส้นทาง`), ป้ายความเร็ว `กม./ชม.` และการ์ดสรุปเส้นทางด้านล่าง (`นาที • กม. · ถึง HH:mm • ถึงปลายทางเหลือ ~XX%` คำนวณจาก `% SoC` และ `kWh/100 กม.` จริงของรถ)
- **Media Source Switcher (`MediaPlaybackListenerService.kt`, `LeftMediaAppsColumn.kt`)**:
  - เพิ่มแถบชิปสลับแหล่งเล่นเพลง (`Spotify`, `YT Music`, `YouTube` และแอปเสียงที่กำลังเปิดใช้งาน) เพื่อล็อกการควบคุมไปยังแอปที่เลือกหรือเปิดแอปทันที
- **Remove Left Rail & Fix 14.6-Inch Proportions (`CockpitScreen.kt`, `LeftMediaAppsColumn.kt`, `RightVehicleColumn.kt`, `CockpitDialogs.kt`)**:
  - นำแถบแนวตั้งด้านซ้ายสุด (`Vertical Quick Rail`) ออก และย้ายปุ่มทางลัด/ระยะขอบล่าง (`dp`) ไปไว้ด้านขวาบนของ Top Bar ทำให้ 3 คอลัมน์กว้างขึ้น (`34% | 34% | 32%`)
  - เปลี่ยน Split-Screen Presets เป็น 3 คอลัมน์แนวนอนขนาดกะทัดรัด เพื่อให้ **แอปด่วน `3×2`** มีความสูงพอดี ไม่บีบไอคอนหรือข้อความ
  - ปรับ **TPMS 4 ล้อ** ให้แสดงครบ `FL/FR/RL/RR` ไม่ตัดขอบล่าง, เปลี่ยนป้าย `ห้องโดยสาร` เป็น `ในรถ`, ปรับปุ่ม `Reset` / `บันทึก` สูง `30dp` และจัดความสูงปุ่ม/ช่องกรอกหน้า GAC Login เท่ากัน **`52dp`**
  - ซิงค์ `web/` (`http://localhost:8787`) ให้ซ่อนแถบซ้าย, แสดง `cockpit_map.html` และอัปเดตเวอร์ชันเป็น `v2.2.0`

---

## [2.1.0] - 2026-12-19

### Added & Changed (Standalone `wattferry/gac-connect` v0.5.0 Parity & Zero AION App Dependency)
- **100% Standalone GAC International Protocol (`GacConnectNativeClient.kt`)**:
  - เทียบและปรับโค้ดให้ตรงกับ `wattferry/gac-connect` v0.5.0 และ `wattferry/ha-gac-connect` ทั้งหมด (ยืนยัน `gac_material.pem` ตรงกับ `_material.pem` แบบ byte-for-byte) — ไม่ต้องติดตั้งหรืออ้างอิงแอป `com.aionauto.www` บนกล่อง AI Box หรือมือถือ
  - เพิ่มไฟล์ `android/app/src/main/assets/gac_material_uk.pem` และรองรับ 24 ภูมิภาค (`LISTED_REGIONS` + `VN` + `GB` UK profile ซึ่งใช้ `app-api.aionauto.co.uk`, `iovAppId = "3"`, AES-192 `keySize = 24`, `@iov_response`) ค่าเริ่มต้นไทย `TH (+66)`
  - **Offline-Safe Single-Use Token Rotation**: แก้บั๊กที่เน็ตหลุด/Timeout/HTTP 429/5xx เคยทำให้ล้างเซสชันทิ้ง ตอนนี้จะ mark `expired = true` เฉพาะเมื่อ `rexpireTime <= now` หรือ `ACCOUNT.0015` และ renew จาก account token ไม่ผ่านจริงเท่านั้น พร้อมตรวจ `isCompleteIovTokens` ครบ 4 ฟิลด์ และ **Compare-and-Swap** กัน Background refresh เขียนทับการล็อกอินใหม่
  - **Account Token Lifecycle**: เพิ่ม `accountCall` สำหรับ `/icv/api/my-vehicle/list/sec` (ต่ออายุอัตโนมัติบน `4402`/`4421`, ไม่ดึง session คืนบน `4423`) + `resolveModelName` (`"1"` → `"AION V"`)
  - **Rate Limiter (`limits.py` parity)**: `MIN_REQUEST_GAP = 1s`, `REQUEST_BUDGETS` (20/นาที, 240/ชม., 3000/วัน), `COMMAND_BUDGETS` (6/นาที, 60/ชม.) และแปลง `Retry-After` (วินาทีหรือ HTTP-date)
  - **Telemetry Decoding (`models.py` v0.5.0 parity)**: แก้ฟิลด์อัตราสิ้นเปลืองเป็น **`averageElectricityConsumption`** (หน่วย kWh/100 กม. เมื่อ `electricityConsumptionUnit == 0`), กฎ `notInvalid`/`enabledFlag`, `_decode_door_locks` 4 บาน (+ AION UT pattern), TPMS duplicate & `(-1, -1)` placeholder guard, `powerOn`/`powerMode`, `chargingMode`, `chargeEnded`, `headlightsOn`, `brakeFluidLow`, และข้อความเงื่อนไข `13005` ภาษาไทย
- **Fix Compose Snap Captcha Geometry & Drag (`ui/CockpitDialogs.kt`, `CockpitViewModel.kt`, `CockpitModels.kt`)**:
  - แก้บั๊ก `pointerInput(Unit)` ที่อ่านค่า `st.captchaSliderX` เก่าค้าง และหาร `dragAmount` ด้วย `density` (`1 puzzle px = 1.dp`)
  - กำหนดขนาดภาพ `310.dp × 155.dp` และชิ้นจิ๊กซอว์ `47.dp × 155.dp` ด้วย `ContentScale.FillBounds` ให้ตรงพิกัดจริง 100%
  - ปรับ `secretKey` ให้แยก `@DS@` โดยไม่ trim ก่อน, ปรับ `localMobile` ตาม `phone.py`, และให้ `requestSms` โหลดภาพชุดใหม่อัตโนมัติเมื่อได้รหัส `6110`/`6111` (นับ `ครั้งที่ N`)
- **Standalone PC Bridge (`/api/gac/*`) & Removal of `com.aionauto.www` References**:
  - ลบปุ่ม `#btn-open-official-aion-app` และทุกการอ้างอิง `com.aionauto.www` ออกจาก `CockpitViewModel.kt`, `web/index.html`, `web/js/app.js`, `web/js/android-bridge.js`, `web/js/gac-client.js`, และ `web/js/vehicle-catalog.js`
  - เพิ่ม Standalone REST API `/api/gac/*` ใน `gac-bridge/start-launcher-server.ps1` (C# PKCS#8 RSA + AES-CBC + HMAC-SHA256) เพื่อให้ทดสอบล็อกอินและดึงข้อมูลจริงจาก PC (`http://localhost:8787`) ได้โดยตรง (ยังคงโหมด Mock/Demo fallback)
  - เพิ่ม `gac-bridge/.gac-session.json` ลงใน `.gitignore`

---

## [2.0.0] - 2026-12-19

### Added & Changed (Native Kotlin + Jetpack Compose Architecture)
- **Full Native Android Home Launcher (`android/`)**:
  - เปลี่ยน `MainActivity.kt` จาก WebView shell เป็น **`ComponentActivity` + Jetpack Compose (Material 3 Automotive Dark/Light)** เต็มรูปแบบ (`versionCode = 8`, `versionName = "2.0.0"`, Kotlin Compose Compiler `1.5.14`, Compose BOM `2024.06.00`)
  - ลบ `FloatingQuickAssistService.kt` แบบเดิม และผูกทางลัด **Home / Back / Split** เข้ากับ **Accessibility Shortcut ของระบบ** (`SplitScreenAccessibilityService`) เท่านั้น
  - เพิ่ม `syncVehicleAssets` ใน `build.gradle.kts` และลบ legacy `assets/web` ออกจาก APK เพื่อลดขนาดและเพิ่มความเร็วในการเปิดแอป
- **Top Bar + Vertical Quick Rail + 3-Column RHD Layout (`34% | 33% | 33%`)**:
  - **Top Bar (`CockpitScreen.kt`)**: ตัดสถานะ Gear ออก ย้ายเวลา/วันที่และสถานะระบบ/เครือข่าย/`WI`/`v2.0.0` ไปด้านซ้าย ด้านขวาแสดงสภาพอากาศสด (อุณหภูมิ, โอกาสฝน `%`, ช่วงอุณหภูมิพรุ่งนี้)
  - **Vertical Quick Rail**: ปุ่ม **หน้าแรก**, **แอปทั้งหมด**, **`+ เพิ่มแอป`**, **ทางลัด Accessibility** และปรับระยะขอบล่าง (`WindowInsets` + `bottomSafePaddingDp` ค่าเริ่มต้น `28dp`) ไม่ให้โดนแถบแอร์บัง
  - **คอลัมน์ซ้าย (`LeftMediaAppsColumn.kt`)**: Media Player (`MediaSessionManager` + `AudioManager` + ปุ่มขยายเปิดแอปเต็มจอ), Split-Screen Presets (`50/50`, `60/40`, `40/60` + Swap), และ Quick Apps `3×2` (กดค้างลบเป็น `+` แตะ `+` เลือกแอป)
  - **คอลัมน์กลาง (`CenterMapsColumn.kt`)**: Google Maps จริง (`setLaunchBounds`/Freeform + Fullscreen fallback), ทางลัด **บ้าน / ที่ทำงาน / สถานีชาร์จใกล้ฉัน** พร้อมหน้าตั้งค่าพิกัด, แสดง Turn-by-Turn & ETA จาก NotificationListener และ Offline GPS Radar fallback
  - **คอลัมน์ขวา (`RightVehicleColumn.kt`)**: เรียง 5 แถวกระชับ: **1)** วงแหวน `SoC %` + ระยะทาง คู่ผังลมยาง TPMS 4 ล้อ **2)** รูปรถ AION V กดค้างเปลี่ยนสีพับอัตโนมัติ **3)** เลขไมล์รวม | อัตราสิ้นเปลือง `kWh/100 กม.` **4)** `12V / แบตเตอรี่ / ภายนอก / ห้องโดยสาร` **5)** `Trip A / Trip B` (Reset/Save ประวัติ) + เวลาอัปเดตข้อมูลรถล่าสุด
- **Unified GAC Phone + Snap Captcha + SMS OTP Login (`GacConnectNativeClient.kt` + `CockpitDialogs.kt`)**:
  - รื้อวิธี Token / Proxy / Account เก่าออกทั้งหมด เหลือเฉพาะ **เบอร์โทร + Snap Captcha + SMS OTP**
  - เพิ่ม `encryptCaptchaValue` รองรับทั้ง `@DS@` CBC, wrapped `captchaKey`, และมาตรฐาน `anji-plus` AES-ECB รวมถึงรองรับรูปแบบเบอร์โทร `08x` / `668x` / `+668x` และบันทึก `verifyCodeTicket` ลง `SharedPreferences` กันหลุดระหว่างสลับแอป
- **Git App Updater (`GitAppUpdater.kt`) & Synchronized PC Mock (`web/`)**:
  - คงระบบเช็ก/ดาวน์โหลด/ติดตั้ง `.apk` ผ่าน `FileProvider` + `REQUEST_INSTALL_PACKAGES` ครบใน Compose
  - ปรับ `web/` (`http://localhost:8787`) ให้แสดง Top Bar, Vertical Quick Rail, ปุ่มบ้าน/ที่ทำงาน/สถานีชาร์จ, ข้อมูลอากาศพร้อมโอกาสฝน/พรุ่งนี้, ลบแท็บ Token เก่า และอัปเดตเป็น `v2.0.0`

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
