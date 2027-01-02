# GAC Cockpit Launcher v2.22.0 (Universal GAC Multi-Model • Native Kotlin + Jetpack Compose)

Custom **Android AI Box Home Launcher** (`android.intent.category.HOME`) ออกแบบเฉพาะสำหรับหน้าจอกลางแนวนอน **14.6 นิ้ว** ของรถยนต์ไฟฟ้า **GAC** ในประเทศไทย (**RHD Locked — Zero-Scroll Single Page**, Sticky Immersive Fullscreen, `tabular-nums` ทุกตัวเลข): ซ้าย **Media Control (`1:1` Album + Shuffle)** • กลาง–ขวา **ผังโครงสร้างรถ + TPMS 4 ล้อ + แบตเตอรี่ + มาตรวัด 7-Segment Digital + Trip A/B คำนวณค่าไฟ 2569** • ด้านล่าง **แถบ 2 โซนซ่อน/แสดงได้ (`แอปด่วนเดี่ยว 8 ช่อง` | `คู่แอปแบ่ง 2 จอ`)** เชื่อมต่อตรงกับ **GAC International** แบบ **Standalone 100%** ตามโปรโตคอล [`wattferry/gac-connect`](https://github.com/wattferry/gac-connect)

> **ขอบเขตการพัฒนา:** โปรเจกต์นี้พัฒนาและดูแลเฉพาะแอป **Native Android (Kotlin + Jetpack Compose)** ภายในโฟลเดอร์ `android/` เท่านั้น — หยุดการพัฒนาและหยุด mirror ฟีเจอร์/UI ไปยัง web companion รุ่นเก่า (`web/`, `gac-bridge/start-launcher-server.ps1`, `เปิดทดสอบ_AION_V_Launcher.bat`) แล้ว
>
> **หน้าเว็บดาวน์โหลด & คู่มือใช้งาน (One-Page Website):** เปิดไฟล์ [index.html](./index.html) หรือเปิด **GitHub Pages** (`Settings → Pages → Deploy from branch: main / (root)`) เพื่อเผยแพร่หน้าเว็บดาวน์โหลดพร้อมใช้งานจริงที่ซิงก์เวอร์ชันจาก `version.json` อัตโนมัติ (รวม `.nojekyll` และ `site-assets/`)

---

## ความสามารถหลักในเวอร์ชันปัจจุบัน (`v2.22.0`)

- **หน้าจอหลัก & ธีม 5 สถาปัตยกรรม (`Visual Theme Studio Gallery` ใน `⚙️ ตั้งค่า`):**
  - **`M3 Minimal`**: ใช้ Material Design 3 แท้เฉพาะโหมดนี้ (เรียบคลีน ไร้แสงเรือง รองรับ Dark / Light / Auto ตามเวลาจริง `06:30–18:29 น.`)
  - **`Cyber Neon`**: หลอดนีออนฟ้า **Electric Cyan ล้วน (`#00F5FF`)** ไร้สี Magenta/ม่วง พร้อมตารางเลเซอร์ไซเบอร์, L-corner brackets, ปุ่มกลวงเรืองแสง และเลข Digital 7-Segment แบบไม่มีเส้นแกนขาวตรงกลาง
  - **`Executive Gold`**: ออบซิเดียนขัดเงา ขอบทองแชมเปญ 24K สองชั้น (Inset Pinstripe) และปุ่มโลหะทอง
  - **`RS Track Carbon`**: ลายคาร์บอนไฟเบอร์ มุมตัด 45° (`CutCornerShape`), แถบแดง Racing Red และแถบไฟเปลี่ยนเกียร์ F1 (เขียว → เหลือง → แดง)
  - **`Aero Glass HUD`**: กระจกฝ้าโปร่งแสงลอยบน Aurora Mesh พร้อมตัวเลข/สเกล `0–180` คอนทราสต์สูง (Dark `#7EE8FF` / Light `#0369A1`) และพื้นรองการ์ด `lowSurface` คมชัดไร้ขอบฟุ้งเบลอ
- **Media Player & Shuffle จริง 4 ชั้น (`LeftMediaAppsColumn.kt`):**
  - กรอบปกอัลบั้มสี่เหลี่ยมจัตุรัส **`1:1`** จัดกึ่งกลางด้วยขอบสมมาตรทั้งตอนซ่อนและเปิด Bottom Dock (รองรับ `ContentScale.Fit` อัตโนมัติบนพื้นหลังจางสำหรับ Thumbnail แนวนอนอย่าง YouTube)
  - สลับแหล่งสื่อ (`Spotify` / `YT Music` / `YouTube`), ควบคุม `Prev / Play-Pause / Next` และปุ่ม **`Shuffle 🔀`** ผ่าน `NotificationListenerService` + `MediaSessionManager` 4 ชั้น (`PlaybackState.CustomAction`, `Media3 MediaController`, `MediaControllerCompat` Extra Binder, และ `Notification.Action` fallback)
- **ข้อมูลรถ GAC Multi-Model, ผังตัวรถ & ทริปคำนวณค่าไฟ 2569 (`RightVehicleColumn.kt`):**
  - รองรับรถในไทย **8 รุ่น** (`AION V`, `AION i60`, `AION Y Plus`, `AION UT`, `AION ES`, `HYPTEC HT`, `HYPTEC SSR`, `M8 PHEV`) พร้อม **โลโก้ทางการแท้ของแต่ละรุ่น (ไม่มีคำนำหน้า `GAC`)** จาก `gacgroup.com/th-th` และ `aionthai.com` (`GacBrandLogos.kt`, ปรับสีตาม Dark/Light Theme อัตโนมัติ), ชื่อเล่นรถ และ **ป้ายทะเบียนไทยแตะซ่อนเลข (`••• ••••`)**
  - **Post-Login Vehicle Confirmation Modal**: เปิดให้ยืนยันรุ่นรถ/Trim/โลโก้/ธีม/ชื่อเล่น/ทะเบียนอัตโนมัติหลังล็อกอิน GAC Cloud ผูกกับ `VIN` พร้อม Live Preview Card
  - ผังโครงสร้าง **Studio Vector Top-Down แยกทรงครบ 8 รุ่น** (Bezier + ไล่แสงเมทัลลิก 5 จุด คมชัดทุกความละเอียด ไม่ใช้ AI Gen พร้อมพวงมาลัย RHD, หลังคาพาโนรามิกมีแสงสะท้อน, ดอกยาง & ไฟ LED DRL/ไฟท้าย) รวม **`% SoC`** กลางตัวรถ + แถบแบตเตอรี่ (ระยะทางวิ่งได้ / อุณหภูมิแบต / HV / 12V) + ลมยาง **TPMS 4 ล้อ** (แรงดัน & อุณหภูมิ) บน **ภาพฉากหลังสถาปัตยกรรม 6 ภาพตามธีม** (`960×720` JPEG, ไม่มีวงแสง Aura)
  - แถบสถิติ 4 ช่องพร้อม **ภาพพื้นหลังสื่อความหมาย (`bg_card_*.jpg`, 129.1 KB รวม 6 ภาพ รวมถึง `bg_card_cabin_temp.jpg` กลับด้าน RHD) + แคปซูล Frosted Readability Pills** (ลดข้อความฟุ่มเฟือย), ลายน้ำยาง **TPMS 4 ล้อ** (`● 33°C`), **มาตรวัดความเร็ว 7-Segment Digital (`888` Ghost Matrix + แถบ LED `0–180`)**, **`ทริป A / ทริป B`** เต็มบรรทัดไร้ `...` (`%`, `kWh`, `กม./kWh`, ป้าย `🌿 ประหยัด / 👍 ปกติ / 🔥 กินไฟสูง`) พร้อมคำนวณค่าไฟปี 2569 (`🌙 TOU Off-Peak 3.00 ฿`, `☀️ TOU On-Peak 6.38 ฿`, `⚡ DC Fast 8.00 ฿`, `✏️ กำหนดเอง Custom`) และ **ระบบคำนวณเวลาชาร์จจริง + ตั้งเวลาลงรถผ่าน GAC Cloud** (แตะแถบแบตเตอรี่/`% SoC` กลางรถ หรือผ่าน `⚙️ ตั้งค่า` — รองรับ `Mode 1 Once`, `Mode 2 Loop Daily` และ `Mode 0 Charge Now` โดยไม่เพิ่มปุ่มบนหน้าจอหลัก)
- **Self Split-Screen, แถบ 2 โซน & เครื่องมือ AI Box (`VehicleSplitActivity.kt`, `BottomAppsSplitDock.kt`):**
  - ปุ่ม **`◫ แบ่งจอข้อมูลรถ`** เปิดแผงเลือกแอปคู่คลิกเดียว (แอปคู่ล่าสุด, แนะนำ `Google Maps / Spotify / YT Music / YouTube`, ค้นหาแอปทั้งหมดบนกล่อง, เลือกฝั่ง RHD & สัดส่วน `60/40 · 50/50 · 40/60`) และเพิ่ม `ข้อมูลรถ GAC` ใน Split Presets โดยเมื่ออยู่ใน Split Mode จะซ่อน Media/Dock ทั้งหมดเหลือเฉพาะข้อมูลรถ GAC
  - แถบด้านล่างซ่อน/แสดงได้ (`▾ ซ่อนทางลัด / ▴ ทางลัด`) แยก 2 โซนชัดเจน: ซ้าย **`📱 แอปด่วนเดี่ยว` (8 ช่อง, กดค้างลบ/แตะ `+` เพิ่ม)** | ขวา **`◫ คู่แอปแบ่ง 2 จอ (Split)`** พร้อม **App Drawer** (กดค้างเพิ่มในแอปด่วนหรือถอนการติดตั้ง)
  - ทางลัดระบบ **Android Accessibility Shortcut** (`GAC Cockpit Quick Assist & Split` กด `Home / Back / Split` จากทุกแอป), **Network Switcher & Auto-Refresh** หลังต่อเน็ต/ฟื้นจากพักเครื่อง + โหมดประหยัดดาต้า Cellular (`30s / 90s / 3m / manual`), หน้าต่าง **`🛠 เครื่องมือ`** (กู้คืนหน้าโฮม / รีสตาร์ท / เปิด Force Stop แอปค้าง + **Backup & Restore JSON**)
  - **Standalone GAC International (`GacConnectNativeClient.kt` + `ModernTlsHelper.kt`)**: รองรับ 24 ภูมิภาค (รวมไทย `TH +66`, `sg-app-api.gac-international.com`, UK `GB` profile พร้อม `gac_material_uk.pem`, เวอร์ชันแอป **`2.0.36`** พร้อม Auto-Upgrade แบบ Semver), ฝัง Root CA สาธารณะ **`GlobalSign Root E46 / R46 / ECC R5`** และ `ISRG Root X1/X2` (`network_security_config.xml`) แก้ปัญหา TLS บนกล่อง Android AI Box, Keystore self-test + fallback, Offline-Safe Token Rotation + Compare-and-Swap, Rate Limiter, RSA+AES & HMAC-SHA256
  - **App Updater (`GitAppUpdater.kt`)**: เช็กและติดตั้งอัปเดตอัตโนมัติผ่าน **`⚙️ ตั้งค่า` → `อัปเดตแอป`** (ล็อกช่องทางอัปเดตทางการ ซ่อนการตั้งค่า Repo/Token จากผู้ใช้ทั่วไป) พร้อมติดตั้งผ่าน **`FileProvider` + `REQUEST_INSTALL_PACKAGES`**

  - **User Feedback & Bug/Crash Reporting (`FeedbackReporter.kt` + `index.html#feedback`):** ส่งข้อเสนอแนะและแจ้งปัญหาได้ทันทีทั้งจาก **`⚙️ ตั้งค่า` → `ส่งความคิดเห็น / แจ้งปัญหา`** และบนหน้าเว็บ ดักจับ Error/Crash อัตโนมัติแบบตัดข้อมูลส่วนตัว (PII) พร้อมคิวส่งออฟไลน์ รองรับรับข้อมูลเข้า **Google Sheets** ผ่าน [google-sheets-feedback-webhook.gs](./tools/google-sheets-feedback-webhook.gs) และ [feedback-config.json](./feedback-config.json)

### สรุปประวัติการอัปเดตหลัก (`v2.x`)
- **`v2.22.0`**: เพิ่มระบบ **User Feedback & Bug/Crash Reporting** ทั้งในแอป Android (`FeedbackReporter.kt` + `FeedbackReportDialog`) และหน้าเว็บ (`index.html#feedback`) ส่งตรงเข้า **Google Sheets / Google Form** ผ่าน `feedback-config.json` แบบไม่ต้อง Rebuild APK พร้อมดักจับ Error/Crash อัตโนมัติแบบตัด PII และคิวส่งเมื่อออนไลน์
- **`v2.21.0`**: เปลี่ยนชื่อแอปจาก `AION V Launcher` เป็น **`GAC Cockpit Launcher`** (ป้ายไอคอน **`GAC Cockpit`**) ให้ครอบคลุมรถในเครือ GAC ทุกรุ่น (AION / HYPTEC / M8 PHEV) พร้อมปรับชื่อบริการ/ไฟล์ APK/ไฟล์สำรองข้อมูล (รองรับกู้คืนไฟล์สำรองชื่อเดิม และคง Package ID เดิมเพื่ออัปเดตทับได้ทันที)
- **`v2.20.0`**: ปรับ UI พร้อมปล่อยใช้งานจริง (Consumer-Ready) ซ่อนข้อมูลเทคนิค/ช่องตั้งค่าสำหรับนักพัฒนาทั้งหมด (ช่อง `Owner/Repo/Branch/Token` และปุ่มเปิด Git ในหน้าอัปเดต, ช่อง `เวอร์ชันแอป`, แถบ `เซิร์ฟเวอร์`, ตัวนับ `X = px` ในหน้าเข้าสู่ระบบ GAC, ชื่อ Android package, `VIN _LOCAL`, รหัส `WI-01..09`) และปรับข้อความ error/คำอธิบายเป็นภาษาไทยที่เข้าใจง่าย
- **`v2.17.0`–`v2.19.2`**: รื้อ Theme Engine เป็น 5 สถาปัตยกรรมแยกชัดเจน (M3 เฉพาะ `M3 Minimal`), ปรับ `Cyber Neon` เป็น Electric Cyan ล้วนไร้เส้นขาวกลางเลข Digital พร้อมมุมโค้งร่วมจุดศูนย์กลาง 90° และสีตัวอักษรปุ่มทึบ `#001822` อ่านชัด, นำเข้าโลโก้ทางการแท้ครบ 8 รุ่น (ไม่มีคำนำหน้า `GAC`) พร้อมเพิ่ม `AION i60` และใช้ `M8 PHEV`, ยกระดับตัวรถ Top-Down เป็นเวกเตอร์ 3D Studio แยกทรงครบ 8 รุ่น, เพิ่มภาพฉากหลังสถาปัตยกรรม 6 ภาพแทนวงแสง Aura, เพิ่มภาพพื้นหลังสื่อความหมายในการ์ดข้อมูลรถ 6 ภาพ (`bg_card_*.jpg`, กลับด้าน RHD สำหรับห้องโดยสาร) คู่ลายน้ำยาง TPMS และ Frosted Readability Pills พร้อมตัดป้ายข้อความซ้ำซ้อน, แก้ข้อความ `Trip A/B` เต็มบรรทัด, ล็อกกรอบปกอัลบั้ม `1:1`, เพิ่มความคมชัด `Aero Glass HUD` และ RHD readability, เข้ารหัส Token ด้วย Android Keystore AES-256-GCM พร้อม self-test/fallback สำหรับ AI Box, อัปเดตเวอร์ชันแอป GAC International เป็น `2.0.36` (Auto-Upgrade แบบ Semver), ฝัง Root CA `GlobalSign Root E46/R46/R5` + `ISRG Root X1/X2` แก้ปัญหา TLS Login บนกล่อง AI Box, เพิ่มระบบคำนวณเวลาชาร์จจริง & ตั้งเวลาชาร์จ AC ลงรถตรงผ่าน GAC Cloud (`charging/reservation` Mode 0/1/2) และ hardening multi-window/accessibility fallback
- **`v2.12.0`–`v2.16.0`**: เปลี่ยนเป็นผัง **Top-Down Blueprint** ล้วน (ยกเลิกรูปถ่ายรถจริง/3/4 silhouette/เมนูเปลี่ยนสี), ย้าย `% SoC` กลางตัวรถ, ถอดปุ่มสั่งงานรีโมตที่ใช้งานไม่ได้, เพิ่ม **Shuffle 4 ชั้น** และเปลี่ยนมาตรวัดเข็มอนาล็อกเป็น **7-Segment Digital Speedometer**
- **`v2.4.0`–`v2.11.1`**: พัฒนา Native Kotlin + Jetpack Compose เต็มรูปแบบ (RHD Zero-Scroll, ยกเลิกแผนที่กลาง, ปุ่มปรับเสียง และปุ่มลอยเดิม), เพิ่มแถบ 2 โซน, Adaptive Icon, โลโก้ทางการ, Self Split-Screen, Backup/Restore, Multi-Model 7 รุ่น และคำนวณค่าไฟทริป 2569

ดูรายละเอียดการเปลี่ยนแปลงและรายการที่ถอดออกทั้งหมดได้ที่ [CHANGELOG.md](./CHANGELOG.md)

---

## โครงสร้างโปรเจกต์ (Native Android เท่านั้น)

แอปในโฟลเดอร์ `android/` เป็น **Kotlin + Jetpack Compose 100%** และ **ไม่ใช้ `WebView`** (Gradle จะลบโฟลเดอร์เก่าใน `src/main/assets/web` และ `src/main/assets/vehicles` อัตโนมัติผ่าน `cleanLegacyWebAssets` / `cleanLegacyVehicleAssets` ก่อน Build และคงเหลือเฉพาะ `gac_material*.pem`)

- `android/` — โปรเจกต์ Native Android Home Launcher (`com.gacaion.vlauncher`, `android.intent.category.HOME`, `minSdk = 26`, `targetSdk = 34`, `res/drawable-nodpi/bg_vehicle_*.jpg`)
  - ไฟล์หลัก: `MainActivity.kt`, `VehicleSplitActivity.kt`, `CockpitViewModel.kt`, `GacConnectNativeClient.kt`, `MediaPlaybackListenerService.kt`, `SplitScreenAccessibilityService.kt`, `NetworkMonitor.kt`, `GitAppUpdater.kt`
- `Build_APK.bat` — สคริปต์ Build Signed Release `.apk` ในคลิกเดียวบน Windows (อ่าน `versionName` จาก `android/app/build.gradle.kts` อัตโนมัติ และสร้าง `GAC-Cockpit-Launcher-v2.22.0.apk`)
- `.github/workflows/build-apk.yml` — Workflow Build ไฟล์ `.apk` อัตโนมัติบน GitHub Actions (`Build GAC Cockpit Launcher APK`) พร้อมขั้นตอนตรวจสอบความตรงกันของ `version.json` กับ `build.gradle.kts`
- `tools/generate-brand-logo.ps1`, `tools/generate-android-icons.ps1` — สคริปต์สร้างโลโก้ทางการ (`res/drawable/`) และ Adaptive App Icon (`mipmap-*`) สำหรับ Android เท่านั้น
- `version.json` — เมทาดาตาเวอร์ชันสำหรับระบบอัปเดตแอป (`v2.22.0`, `versionCode = 49`)

> *หมายเหตุ:* โฟลเดอร์ `web/` และ `gac-bridge/` ที่ยังคงอยู่ใน repo เป็นไฟล์อ้างอิงรุ่นเก่าที่หยุดดูแล/หยุด mirror แล้ว

---

## 1. วิธีเชื่อมต่อกับรถ AION V ของคุณเอง (GAC International Native Login)

คุณสามารถล็อกอินตรงจากหน้าจอรถได้ **โดยไม่ต้องดัก Token ผ่าน Reqable ก่อน** (ไม่จำเป็นต้องติดตั้งแอป AION บนกล่อง AI Box):

1. บนหน้าจอ **GAC Cockpit** เปิด **`⚙️ ตั้งค่า` → `บัญชีรถ GAC`** (หรือผ่าน **ขั้นที่ 9** ในตั้งค่าสิทธิ์การใช้งาน)
2. เลือกภูมิภาค (รองรับ 24 ภูมิภาค รวมไทย **`🇹🇭 ไทย (+66 • TH)`**) และกรอกเบอร์มือถือที่ผูกกับรถ (เช่น `0812345678`) — ระบบจัดการเวอร์ชันโปรโตคอล GAC ให้อัตโนมัติเบื้องหลัง (ไม่ต้องกรอกเอง)
3. กด **`🧩 โหลดภาพยืนยัน`** แล้วลากสไลเดอร์ให้ชิ้นจิ๊กซอว์ลงช่องว่าง จากนั้นกด **`📨 ยืนยันและรับรหัส OTP`**
4. กรอกรหัส OTP ที่ได้รับทาง SMS แล้วกด **`✅ ยืนยัน OTP`**
   - *หมายเหตุ:* การล็อกอินครั้งแรกจะดีดแอป AION บนมือถือออก 1 ครั้ง จากนั้นคุณสามารถล็อกอินแอปบนมือถือกลับเข้าไปใช้งานคู่กันได้ตามปกติ

---

## 2. วิธีแปลงเป็นไฟล์ `.apk` เพื่อติดตั้งลง Android AI Box (CarlinKit / Ottocast)

### วิธีที่ A: Build `.apk` ในคลิกเดียวบนเครื่องของคุณ (ไม่ต้องลง Android Studio)
- ดับเบิลคลิกไฟล์ **`Build_APK.bat`** ได้ทันที ระบบจะอ่าน `versionName` จาก `android/app/build.gradle.kts`, คอมไพล์ Signed Release และอัปเดตไฟล์ **`GAC-Cockpit-Launcher-v2.22.0.apk`** ให้อัตโนมัติ

### วิธีที่ B: Build `.apk` ฟรีบน GitHub Actions
1. อัปโหลดโฟลเดอร์โปรเจกต์ `MazeLauncher` ทั้งหมดขึ้น GitHub Repository (แบบ Private ก็ได้)
2. ไปที่แท็บ **Actions** บน GitHub -> เลือก Workflow **`Build GAC Cockpit Launcher APK`** -> กด **Run workflow**
3. รอประมาณ 2 นาที ดาวน์โหลดไฟล์ **`GAC-Cockpit-Launcher-APK`** (ข้างในจะมี `app-debug.apk`)
4. นำไฟล์ **`GAC-Cockpit-Launcher-v2.22.0.apk`** (หรือ `app-debug.apk`) ใส่ Flash Drive หรือติดตั้งผ่าน ADB ลง **Android AI Box** บนรถในเครือ GAC แล้วเปิดแอป
5. เมื่อเปิดแอปครั้งแรก หน้าต่าง **ตั้งค่าสิทธิ์กล่อง AI Box 9 ขั้นตอน (`WI-01` ถึง `WI-09`)** จะแสดงขึ้นมาให้อ่าน WI ก่อนกดตั้งค่า:
   - **`WI-01` (`ACCESS_FINE_LOCATION`)**: พิกัด GPS ความแม่นยำสูง สำหรับ Trip A/B, มาตรวัดความเร็ว และสภาพอากาศ
   - **`WI-02` (Restricted Settings Unlock — Android 13+)**: ปลดล็อกเมนู **Allow restricted settings** (`App Info -> ⋮`) เพื่อให้เปิด Accessibility, Overlay และ Notification Listener ได้
   - **`WI-03` (`SYSTEM_ALERT_WINDOW`)**: แสดงผลทับแอปอื่น สำหรับการเปิดหน้าต่าง Multi-Window / Split บน AI Box
   - **`WI-04` (`BIND_ACCESSIBILITY_SERVICE`)**: เปิด **GAC Cockpit Quick Assist & Split** และสวิตช์ **Shortcut (ทางลัด Accessibility)** สำหรับแผงทางลัด **Home / Back / Split** และแบ่ง 2 จออัตโนมัติ
   - **`WI-05` (`BIND_NOTIFICATION_LISTENER_SERVICE`)**: เปิด **GAC Cockpit Media Bridge** เพื่ออ่านปกเพลง/ชื่อเพลงและควบคุม **Spotify / YouTube Music** จริง
   - **`WI-06` (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`)**: ยกเว้นการประหยัดแบตเตอรี่เบื้องหลัง ป้องกันระบบปิดตัวซิงค์ GAC Cloud
   - **`WI-07` (`POST_NOTIFICATIONS`)**: การแจ้งเตือนสถานะรถ/ชาร์จไฟเต็มบน Android 13+
   - **`WI-08` (`ROLE_HOME`)**: ตั้ง **GAC Cockpit** เป็นหน้าโฮมหลัก (Default Home App) ทันทีที่รถสตาร์ท
   - **`WI-09` (GAC AION Login)**: ล็อกอินบัญชีรถด้วย **เบอร์มือถือ + OTP** หรือ **Access Token** ผ่านหน้าตั้งค่า GAC Cloud

### วิธีที่ C: Build ด้วย Android Studio บนเครื่อง
1. เปิดโปรแกรม **Android Studio** -> เลือก **Open** ไปที่โฟลเดอร์ `android/`
2. ระบบ Gradle จะคอมไพล์โปรเจกต์ **Native Kotlin + Jetpack Compose** โดยตรง (และล้างไฟล์เก่าใน `src/main/assets/web` กับ `src/main/assets/vehicles` อัตโนมัติผ่าน `cleanLegacyWebAssets` / `cleanLegacyVehicleAssets`)
3. เลือกเมนู **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**
