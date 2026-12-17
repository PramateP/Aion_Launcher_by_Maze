# AION V Cockpit Launcher v1.1.0 (GAC Cloud Edition)

Custom **Android AI Box Home Launcher** (Material Design 3 Light & Dark) ออกแบบเฉพาะสำหรับหน้าจอกลางแนวนอน **14.6 นิ้ว** ของรถยนต์ไฟฟ้า **GAC AION V** ในประเทศไทย (**RHD Locked — พวงมาลัยขวาถาวร**) เชื่อมต่อข้อมูลกับ **GAC AION Thailand App (`com.aionauto.www`)** พร้อมฟีเจอร์หลักครบชุดสำหรับใช้งานจริงบนกล่อง Android AI Box:

- **9-Step AI Box Setup Wizard (`WI-01` – `WI-09`)**: มีขั้นตอนปลดล็อก **Restricted Settings** (`App Info -> ⋮ -> Allow restricted settings` สำหรับ Android 13+) ใน `WI-02` ก่อนขอ Accessibility / Overlay / Media Listener พร้อมปุ่มกระโดดตรงไปหน้าตั้งค่าระบบและขั้นตอน **GAC Login (`WI-09`)**
- **Floating Quick Assist Overlay**: ปุ่มลอยอัจฉริยะลากย้ายตำแหน่งได้บนหน้าจอทุกแอป กดเรียก **Home** และ **Back** ผ่าน `AccessibilityService` ได้จริง (รองรับ Mock Preview บน PC)
- **Real Media Player + Volume Control**: เชื่อมต่อ **`NotificationListenerService` + `MediaSessionManager` + `AudioManager`** ดึงปกเพลง ชื่อเพลง ศิลปิน และควบคุม Play/Pause/Next/Prev + เพิ่ม/ลดเสียงจาก **Spotify**, **YouTube Music**, และ **YouTube** ได้จริง
- **GAC Phone + OTP Login & Access Token**: รองรับการขอ OTP / ยืนยัน OTP ด้วยเบอร์มือถือในไทย (+66) รวมถึงสลับใช้ Access Token เดิมได้ในหน้าต่างเดียว (`gac-client.js`)
- **Custom 6-Slot Quick Apps & App Drawer Long-Press Menu**: กดค้างที่แอปด่วนเพื่อลบออกเป็นช่อง `+` และแตะ `+` เพื่อเลือกแอปจากเครื่องมาใส่ใหม่; กดค้างที่แอปใน App Drawer เพื่อเลือก **เพิ่มในแอปด่วน** หรือ **ถอนการติดตั้ง (`Uninstall`)**
- **Trip A / Trip B Computer & Permanent Archive**: คำนวณระยะทางจริงจาก GPS / Drive Simulator พร้อมปุ่ม **Reset** และ **บันทึกประวัติทริปถาวร**
- **Custom Split-Screen Presets & Network Status Switcher**: เปิดคู่แอปซ้าย-ขวาอัตโนมัติพร้อม Swap & Split Ratio (RHD Locked) และควบคุม Wi-Fi / Cellular 4G/5G บน AI Box

ดูรายละเอียดการอัปเดตทั้งหมดได้ที่ [CHANGELOG.md](./CHANGELOG.md)

---

## โครงสร้างโปรเจกต์

- `web/` — หน้าจอ Cockpit HMI Material Design 3 (มุมมองรถ 3D + ลมยาง TPMS 4 ล้อ, แบตเตอรี่ Magazine Battery 2.0, **Trip A / Trip B + Trip Archive**, มาตรวัดความเร็ว GPS, สภาพอากาศสด, **Real Media Widget + Volume**, **Custom Quick Apps 6 ช่อง**, Split-Screen Presets และ App Drawer พร้อมเมนู Long-Press)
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

## 2. วิธีเชื่อมต่อกับรถ AION V ของคุณเองผ่านบัญชีแอป AION (`com.aionauto.www`)

เนื่องจาก GAC Aion ยังไม่เปิด Public Developer Portal ให้ขอ API Key โดยตรง วิธีที่ปลอดภัยและใช้งานได้จริงเหมือนแอปศูนย์คือการนำ **Access Token** และ **Endpoint** จากแอป **AION** บนมือถือของคุณมาใส่ในหน้าตั้งค่าของ Launcher:

1. ติดตั้งแอปวิเคราะห์ HTTPS เช่น **Reqable** หรือ **HTTP Toolkit** บนมือถือที่ล็อกอินแอป **AION (`com.aionauto.www`)** ของคุณอยู่
2. เปิดการดักจับ HTTPS เฉพาะแอป `com.aionauto.www` แล้วเปิดแอป AION ดึงหน้าจอลงเพื่อรีเฟรชสถานะรถ 1 ครั้ง
3. สังเกต Request ที่เรียกข้อมูลสถานะรถ (เช่น `/app/api/v1/vehicle/status` หรือโดเมน TSP ของ GAC Overseas) แล้วคัดลอก:
   - **Base URL** (เช่น `https://api-overseas.aionauto.com`)
   - **Endpoint Path** ของสถานะรถและการสั่งงาน
   - **Header `Authorization` / `token`** (Access Token)
   - **หมายเลขตัวถัง `VIN`** 17 หลักของรถคุณ
4. บนหน้าจอ **AION V Launcher** แตะปุ่มมุมซ้ายบน **`GAC AION | ...`** เพื่อเปิดหน้าต่างตั้งค่า
5. เลือกโหมด **`เชื่อมต่อ GAC AION Cloud API โดยตรง (ใช้ Access Token)`** วางค่าที่คัดลอกมา แล้วกด **`⚡ ทดสอบยิง API ตอนนี้`** และ **`💾 บันทึกและเชื่อมต่อรถ`**
   - *หมายเหตุ:* หาก JSON Key จากแอปเวอร์ชันใหม่มีการเปลี่ยนชื่อฟิลด์ สามารถปรับ Path การแมปข้อมูลได้ที่ `DEFAULT_GAC_CONFIG.fieldMap` ในไฟล์ `web/js/gac-client.js`

---

## 3. วิธีแปลงเป็นไฟล์ `.apk` เพื่อติดตั้งลง Android AI Box (CarlinKit / Ottocast)

### วิธีที่ A: Build `.apk` ในคลิกเดียวบนเครื่องของคุณ (ไม่ต้องลง Android Studio)
- หากคุณแก้ไขหน้าจอในโฟลเดอร์ `web/` แล้วต้องการสร้างไฟล์ `.apk` ใหม่ สามารถดับเบิลคลิกไฟล์ **`Build_APK.bat`** ได้ทันที ระบบจะคอมไพล์และอัปเดตไฟล์ `AION-V-Cockpit-Launcher-v1.1.0.apk` ให้อัตโนมัติ

### วิธีที่ B: Build `.apk` ฟรีบน GitHub Actions
1. อัปโหลดโฟลเดอร์โปรเจกต์ `MazeLauncher` ทั้งหมดขึ้น GitHub Repository (แบบ Private ก็ได้)
2. ไปที่แท็บ **Actions** บน GitHub -> เลือก Workflow **`Build AION V Android AI Box Launcher APK`** -> กด **Run workflow**
3. รอประมาณ 2 นาที ดาวน์โหลดไฟล์ **`AION-V-Cockpit-Launcher-APK`** (ข้างในจะมี `app-debug.apk`)
4. นำไฟล์ `AION-V-Cockpit-Launcher-v1.1.0.apk` (หรือ `app-debug.apk`) ใส่ Flash Drive หรือติดตั้งผ่าน ADB ลง **Android AI Box** บนรถ Aion V แล้วเปิดแอป
5. เมื่อเปิดแอปครั้งแรก หน้าต่าง **ตั้งค่าสิทธิ์กล่อง AI Box 9 ขั้นตอน (`WI-01` ถึง `WI-09`)** จะแสดงขึ้นมาให้อ่าน WI ก่อนกดตั้งค่า:
   - **`WI-01` (`ACCESS_FINE_LOCATION`)**: พิกัด GPS ความแม่นยำสูง สำหรับ Trip A/B, มาตรวัดความเร็ว และสภาพอากาศ
   - **`WI-02` (Restricted Settings Unlock — Android 13+)**: ปลดล็อกเมนู **Allow restricted settings** (`App Info -> ⋮`) เพื่อให้เปิด Accessibility, Overlay และ Notification Listener ได้
   - **`WI-03` (`SYSTEM_ALERT_WINDOW`)**: แสดงผลทับแอปอื่น สำหรับปุ่มลอย **Floating Quick Assist (Home / Back)** และ Split-Screen
   - **`WI-04` (`BIND_ACCESSIBILITY_SERVICE`)**: เปิด **AION V Split & Assist Helper** สำหรับสั่ง **Back** (`GLOBAL_ACTION_BACK`) และแบ่ง 2 หน้าจออัตโนมัติ
   - **`WI-05` (`BIND_NOTIFICATION_LISTENER_SERVICE`)**: เปิด **AION V Media Bridge** เพื่ออ่านปกเพลง/ชื่อเพลงและควบคุม **Spotify / YouTube Music** จริง
   - **`WI-06` (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`)**: ยกเว้นการประหยัดแบตเตอรี่เบื้องหลัง ป้องกันระบบปิดตัวซิงค์ GAC Cloud
   - **`WI-07` (`POST_NOTIFICATIONS`)**: การแจ้งเตือนสถานะรถ/ชาร์จไฟเต็มบน Android 13+
   - **`WI-08` (`ROLE_HOME`)**: ตั้ง **AION V Launcher** เป็นหน้าโฮมหลัก (Default Home App) ทันทีที่รถสตาร์ท
   - **`WI-09` (GAC AION Login)**: ล็อกอินบัญชีรถด้วย **เบอร์มือถือ + OTP** หรือ **Access Token** ผ่านหน้าตั้งค่า GAC Cloud

### วิธีที่ B: Build ด้วย Android Studio บนเครื่อง
1. เปิดโปรแกรม **Android Studio** -> เลือก **Open** ไปที่โฟลเดอร์ `android/`
2. ระบบ Gradle จะคัดลอกไฟล์ใน `web/` เข้าไปใน `assets/web/` ให้อัตโนมัติ (`syncWebCockpitAssets`)
3. เลือกเมนู **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**
