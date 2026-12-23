# AION V Cockpit Launcher v2.3.1 (Native Kotlin + Jetpack Compose)

Custom **Android AI Box Home Launcher** (Material Design 3 Light & Dark) ออกแบบเฉพาะสำหรับหน้าจอกลางแนวนอน **14.6 นิ้ว** ของรถยนต์ไฟฟ้า **GAC AION V** ในประเทศไทย (**RHD Locked — เลย์เอาต์ 3 คอลัมน์เต็มพื้นที่ `34% | 34% | 32%`**) ซ้ายคุมเพลงพร้อมสลับ Source / Split-Screen / แอปด่วน • กลาง **เปิดแอป Google Maps จริง (`com.google.android.apps.maps`) พร้อมปุ่มลอยกลับโฮม & Fallback ไร้ลายน้ำ** • ขวา **การ์ดสถานะรถ AION V รวมศูนย์** เชื่อมต่อตรงกับ **GAC International** แบบ **Standalone 100%** ตามโปรโตคอล [`wattferry/gac-connect`](https://github.com/wattferry/gac-connect) (**ไม่ต้องติดตั้งแอป AION บนกล่อง AI Box**):

- **Responsive Controls & 3-Layer Volume Engine (`v2.3.1`)**: ปรับปุ่มทั้งหมดให้ยืดหดและเว้น Margin ชัดเจนไม่ทับกัน (แยกแถว Transport / Volume ด้วย `ResponsiveVolumeTrack`, รองรับหน้าจอแคบ `< 760dp`, `FlowRow` บน Dialogs และ `flex-wrap` บน PC Preview) พร้อมระบบปรับเสียงจริง 3 ชั้น (`STREAM_MUSIC` + `MediaController` + **Software DSP Gain Attenuation** ด้วย `DynamicsProcessing` / `Equalizer` สำหรับกล่อง CarPlay ที่ล็อกเสียงคงที่)
- **Real Google Maps Windowing & Zero-Watermark Fallback (`v2.3.0`)**: คอลัมน์กลางเรียกเปิดแอป **Google Maps จริง** ได้ 3 โหมด (**วางกลางจอ Freeform**, **แบ่งจอคู่ Split-Screen**, **เต็มจอ Fullscreen**) พร้อมปุ่มลัด **บ้าน / ที่ทำงาน / สถานีชาร์จ**, ปุ่ม **`⌂ โฮม`**, และ **Floating Return-to-Home Pill** (`TYPE_ACCESSIBILITY_OVERLAY` / `TYPE_APPLICATION_OVERLAY`) ลบ `CartoDB` (`API KEY REQUIRED`) และ `output=embed` ออกทั้งหมด ใช้ Dark-filtered OpenStreetMap + Vector GPS Grid ที่สะอาดแทน
- **Fix GAC SMS `1001` (`v2.2.0`)**: อัปเดต `fnc-fnc-os-version-type` เป็น **`2.0.33`** พร้อมช่องแก้ไขเวอร์ชันแอปบนหน้า Login เพื่อผ่านเกต SMS ของ GAC International
- **Media Source Switcher & Full-Width Layout (`v2.2.0`)**: คืนปุ่มสลับแหล่งเพลง (`Spotify` / `YT Music` / `YouTube`), นำแถบแนวตั้งซ้ายสุดออก และปรับอัตราส่วนปุ่ม Split-Screen, แอปด่วน `3×2`, TPMS 4 ล้อ, Trip A/B และหน้า GAC Login ให้สมดุลบนจอ 14.6 นิ้ว
- **Standalone `wattferry/gac-connect` v0.5.0 (`v2.1.0`)**: ลบการอ้างอิง `com.aionauto.www` ออกทั้งหมด รองรับ **24 ภูมิภาค** (รวมไทย `TH +66` และ UK `GB` profile พร้อม `gac_material_uk.pem`), **Offline-Safe Token Rotation** + **Compare-and-Swap**, Rate Limiter, ฟิลด์ **`averageElectricityConsumption` (kWh/100 กม.)** และ **`/api/gac/*`** บนเซิร์ฟเวอร์ PC (`http://localhost:8787`)
- **Git App Updater (`v2.3.1`)**: แตะปุ่มเวอร์ชัน **`v2.3.1`** บน Top Bar เพื่อเช็กอัปเดตจาก GitHub Releases API หรือ `version.json` บน Branch พร้อมดาวน์โหลด `.apk` และติดตั้งผ่าน **`FileProvider` + `REQUEST_INSTALL_PACKAGES`**
- **Right-Column Odometer & Temperature Strip + Auto-Collapsible Car Color Picker**: รวม **เลขไมล์สะสม + อุณหภูมิห้องโดยสาร + อุณหภูมิภายนอก** ไว้ใต้มาตรวัดความเร็วฝั่งขวาอย่างเป็นระเบียบ และพับแถบเลือกสีรถลงอัตโนมัติหลังเลือกสี (กดค้างที่รูปรถเพื่อเปิดเมนูสีรถขึ้นมาใหม่และบันทึกถาวรได้ทุกเมื่อ)
- **Unified Accessibility Shortcut (Home / Back / Split)**: รวมปุ่มทางลัดเข้ากับ **Accessibility Shortcut / Floating Accessibility Button** ของระบบ Android (`AION V Quick Assist & Split`) แสดงแผงควบคุม `TYPE_ACCESSIBILITY_OVERLAY` กด **Home / Back / Split** ได้จริงจากทุกแอป without needing extra overlay setup (รองรับพรีวิวจำลองบน PC)

- **Center Full-Area Google Maps Navigation**: คอลัมน์กลางเป็นหน้าต่างนำทาง Google Maps พร้อมช่องค้นหา, ปุ่มหมวดหมู่ด่วน (สถานีชาร์จ EV / จุดพักรถ / คาเฟ่), ปุ่ม **⛶ เต็มจอ**, ปุ่ม **📌 ฝัง Maps** (ส่งพิกัดขอบเขต `ActivityOptions.setLaunchBounds` / Freeform บน Android AI Box พร้อม Fallback เปิดแอปเต็มจอเมื่อเฟิร์มแวร์ล็อก Multi-Window) และหน้าจอ Offline GPS Fallback
- **Merged Right RHD Telemetry Column**: รวม **มาตรวัดความเร็ว GPS + kW** ด้านบนสุด, แท็บ **มุมมองรถจริง / โครงสร้าง & ลมยาง TPMS** (ตัดการ์ดลมยางซ้ำซ้อนออก), **แบตเตอรี่แบบกระชับ** และ **Trip A / Trip B** ด้านล่างสุด ใกล้มือคนขับฝั่งขวา

- **Native GAC International Login (Captcha + SMS OTP)**: เข้ารหัส RSA+AES และเซ็น HMAC-SHA256 บน Kotlin โดยตรง รองรับหน้าจอ **เลื่อนจิ๊กซอว์ Captcha** + กรอก **SMS OTP** สำหรับบัญชีไทย (`TH • +66 • sg-app-api.gac-international.com`) พร้อม **ควบคุมตู้เย็น AION V** (แช่เย็น / อุ่น / แช่แข็ง / ปิด), ดึงแบตเตอรี่/ลมยาง TPMS/ประตู/แอร์ และสลับใช้ Access Token เดิมได้ด้วย
- **9-Step AI Box Setup Wizard (`WI-01` – `WI-09`)**: มีขั้นตอนปลดล็อก **Restricted Settings** (`App Info -> ⋮ -> Allow restricted settings` สำหรับ Android 13+) ใน `WI-02` ก่อนขอ Accessibility / Overlay / Media Listener พร้อมปุ่มกระโดดตรงไปหน้าตั้งค่าระบบและขั้นตอน **GAC Login (`WI-09`)**
- **Floating Quick Assist Overlay**: ปุ่มลอยอัจฉริยะลากย้ายตำแหน่งได้บนหน้าจอทุกแอป กดเรียก **Home** และ **Back** ผ่าน `AccessibilityService` ได้จริง (รองรับ Mock Preview บน PC)
- **Real Media Player + Volume Control**: เชื่อมต่อ **`NotificationListenerService` + `MediaSessionManager` + `AudioManager`** ดึงปกเพลง ชื่อเพลง ศิลปิน และควบคุม Play/Pause/Next/Prev + เพิ่ม/ลดเสียงจาก **Spotify**, **YouTube Music**, และ **YouTube** ได้จริง
- **GAC Phone + OTP Login & Access Token**: รองรับการขอ OTP / ยืนยัน OTP ด้วยเบอร์มือถือในไทย (+66) รวมถึงสลับใช้ Access Token เดิมได้ในหน้าต่างเดียว (`gac-client.js`)
- **Custom 3×3 (9-Slot) Quick Apps & App Drawer Long-Press Menu**: กดค้างที่แอปด่วนเพื่อลบออกเป็นช่อง `+` และแตะ `+` เพื่อเลือกแอปจากเครื่องมาใส่ใหม่; กดค้างที่แอปใน App Drawer เพื่อเลือก **เพิ่มในแอปด่วน** หรือ **ถอนการติดตั้ง (`Uninstall`)**
- **Trip A / Trip B Computer & Permanent Archive**: คำนวณระยะทางจริงจาก GPS / Drive Simulator พร้อมปุ่ม **Reset** และ **บันทึกประวัติทริปถาวร**
- **Custom Split-Screen Presets & Network Status Switcher**: เปิดคู่แอปซ้าย-ขวาอัตโนมัติพร้อม Swap & Split Ratio (RHD Locked) และควบคุม Wi-Fi / Cellular 4G/5G บน AI Box

ดูรายละเอียดการอัปเดตทั้งหมดได้ที่ [CHANGELOG.md](./CHANGELOG.md)

---

## โครงสร้างโปรเจกต์

- `web/` — หน้าจอ Cockpit HMI 3 คอลัมน์ (`24% | 48% | 28%`) Material Design 3: ซ้าย (Media + Split + Quick Apps), กลาง (**Interactive Google Maps + Fullscreen + Native Bounds**), ขวา (**GPS Speedo + มุมมองรถ 3D/TPMS + แบต + Trip A/B**)
- `gac-bridge/start-launcher-server.ps1` — เซิร์ฟเวอร์จำลองบน Windows และตัวกลาง CORS Proxy สำหรับยิงทดสอบ API ไปยังคลาวด์ของ GAC (ทำงานได้ทันทีบน Windows โดยไม่ต้องลง Node.js หรือ Python)
- `android/` — โปรเจกต์ Native Android Home Launcher (Kotlin + WebView Bridge `window.AionAndroid`) ลงทะเบียนเป็น `android.intent.category.HOME` สำหรับตั้งเป็นหน้าโฮมหลักของ CarlinKit / Ottocast AI Box
- `.github/workflows/build-apk.yml` — ระบบ Build ไฟล์ `.apk` อัตโนมัติบนคลาวด์ของ GitHub Actions (ไม่ต้องติดตั้ง Android Studio ลงเครื่อง)
- `เปิดทดสอบ_AION_V_Launcher.bat` — ดับเบิลคลิกเพื่อเปิดหน้าจอ AION V Launcher ทดสอบบนคอมพิวเตอร์ได้ทันที (`http://localhost:8787`)

---

## 1. วิธีเปิดทดสอบทันทีบนเครื่องคอมพิวเตอร์ (Windows)

ดับเบิลคลิกไฟล์ `เปิดทดสอบ_AION_V_Launcher.bat` หรือรันคำสั่งใน PowerShell:

```powershell
powershell -ExecutionPolicy Bypass -File .\gac-bridge\start-launcher-server.ps1 -Port 8787
```

จากนั้นเปิดเบราว์เซอร์ไปที่ **http://localhost:8787**

---

## 2. วิธีเชื่อมต่อกับรถ AION V ของคุณเอง (GAC International Native Login)

ในเวอร์ชัน `v1.2.0` คุณสามารถล็อกอินตรงจากหน้าจอรถได้ **โดยไม่ต้องดัก Token ผ่าน Reqable ก่อน**:

1. บนหน้าจอ **AION V Launcher** แตะปุ่ม **`GAC AION | ...`** มุมซ้ายบน (หรือผ่าน **Step `WI-09`**)
2. ในแท็บ **`📱 เบอร์มือถือ + OTP`**:
   - เลือกประเทศ **`🇹🇭 ไทย (+66 • TH)`** และกรอกเบอร์มือถือที่ผูกกับแอป AION (เช่น `0812345678`)
   - กด **`🧩 โหลดจิ๊กซอว์ยืนยัน`** แล้วลากสไลเดอร์ให้ชิ้นจิ๊กซอว์ลงช่องว่าง จากนั้นกด **`📨 ตรวจสอบจิ๊กซอว์และส่ง SMS OTP`**
   - กรอกรหัส OTP ที่ได้รับทาง SMS แล้วกด **`✅ ยืนยัน OTP และเชื่อมต่อรถ`** (รองรับโหมดทดสอบ `123456` บน PC Preview)
   - *หมายเหตุ:* การล็อกอินครั้งแรกจะดีดแอป AION บนมือถือออก 1 ครั้ง จากนั้นคุณสามารถล็อกอินแอปบนมือถือกลับเข้าไปใช้งานคู่กันได้ตามปกติ
3. หรือเลือกแท็บ **`🔑 Access Token เดิม / VIN`** เพื่อวาง Token จาก Reqable / HTTP Toolkit และปรับ Mapping ได้ที่ `web/js/gac-client.js`

---

## 3. วิธีแปลงเป็นไฟล์ `.apk` เพื่อติดตั้งลง Android AI Box (CarlinKit / Ottocast)

### วิธีที่ A: Build `.apk` ในคลิกเดียวบนเครื่องของคุณ (ไม่ต้องลง Android Studio)
- หากคุณแก้ไขหน้าจอในโฟลเดอร์ `web/` หรือ `android/` แล้วต้องการสร้างไฟล์ `.apk` ใหม่ สามารถดับเบิลคลิกไฟล์ **`Build_APK.bat`** ได้ทันที ระบบจะคอมไพล์และอัปเดตไฟล์ `AION-V-Cockpit-Launcher-v2.2.1.apk` ให้อัตโนมัติ

### วิธีที่ B: Build `.apk` ฟรีบน GitHub Actions
1. อัปโหลดโฟลเดอร์โปรเจกต์ `MazeLauncher` ทั้งหมดขึ้น GitHub Repository (แบบ Private ก็ได้)
2. ไปที่แท็บ **Actions** บน GitHub -> เลือก Workflow **`Build AION V Android AI Box Launcher APK`** -> กด **Run workflow**
3. รอประมาณ 2 นาที ดาวน์โหลดไฟล์ **`AION-V-Cockpit-Launcher-APK`** (ข้างในจะมี `app-debug.apk`)
4. นำไฟล์ `AION-V-Cockpit-Launcher-v2.2.1.apk` (หรือ `app-debug.apk`) ใส่ Flash Drive หรือติดตั้งผ่าน ADB ลง **Android AI Box** บนรถ Aion V แล้วเปิดแอป
5. เมื่อเปิดแอปครั้งแรก หน้าต่าง **ตั้งค่าสิทธิ์กล่อง AI Box 9 ขั้นตอน (`WI-01` ถึง `WI-09`)** จะแสดงขึ้นมาให้อ่าน WI ก่อนกดตั้งค่า:
   - **`WI-01` (`ACCESS_FINE_LOCATION`)**: พิกัด GPS ความแม่นยำสูง สำหรับ Trip A/B, มาตรวัดความเร็ว และสภาพอากาศ
   - **`WI-02` (Restricted Settings Unlock — Android 13+)**: ปลดล็อกเมนู **Allow restricted settings** (`App Info -> ⋮`) เพื่อให้เปิด Accessibility, Overlay และ Notification Listener ได้
   - **`WI-03` (`SYSTEM_ALERT_WINDOW`)**: แสดงผลทับแอปอื่น สำหรับการเปิดหน้าต่าง Multi-Window / Embedded Maps บน AI Box
   - **`WI-04` (`BIND_ACCESSIBILITY_SERVICE`)**: เปิด **AION V Quick Assist & Split** และสวิตช์ **Shortcut (ทางลัด Accessibility)** สำหรับแผงทางลัด **Home / Back / Split** และแบ่ง 2 จออัตโนมัติ
   - **`WI-05` (`BIND_NOTIFICATION_LISTENER_SERVICE`)**: เปิด **AION V Media Bridge** เพื่ออ่านปกเพลง/ชื่อเพลงและควบคุม **Spotify / YouTube Music** จริง
   - **`WI-06` (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`)**: ยกเว้นการประหยัดแบตเตอรี่เบื้องหลัง ป้องกันระบบปิดตัวซิงค์ GAC Cloud
   - **`WI-07` (`POST_NOTIFICATIONS`)**: การแจ้งเตือนสถานะรถ/ชาร์จไฟเต็มบน Android 13+
   - **`WI-08` (`ROLE_HOME`)**: ตั้ง **AION V Launcher** เป็นหน้าโฮมหลัก (Default Home App) ทันทีที่รถสตาร์ท
   - **`WI-09` (GAC AION Login)**: ล็อกอินบัญชีรถด้วย **เบอร์มือถือ + OTP** หรือ **Access Token** ผ่านหน้าตั้งค่า GAC Cloud

### วิธีที่ B: Build ด้วย Android Studio บนเครื่อง
1. เปิดโปรแกรม **Android Studio** -> เลือก **Open** ไปที่โฟลเดอร์ `android/`
2. ระบบ Gradle จะคัดลอกไฟล์ใน `web/` เข้าไปใน `assets/web/` ให้อัตโนมัติ (`syncWebCockpitAssets`)
3. เลือกเมนู **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**
