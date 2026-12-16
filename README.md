# AION V Cockpit Launcher (GAC Cloud Edition)

Custom **Android AI Box Home Launcher** ออกแบบเฉพาะสำหรับหน้าจอกลางแนวนอน **14.6 นิ้ว** ของรถยนต์ไฟฟ้า **GAC AION V** (จัดวางตามสรีระรถพวงมาลัยขวา RHD ในประเทศไทย พร้อมปุ่มสลับ RHD/LHD) เชื่อมต่อโครงสร้างข้อมูลกับ **GAC AION Thailand App (`com.aionauto.www`)**

---

## โครงสร้างโปรเจกต์

- `web/` — หน้าจอ Cockpit HMI ความละเอียดสูง (มุมมองรถ 3D + มุมมองโครงสร้างตัวถังและลมยาง TPMS 4 ล้อ, แบตเตอรี่ Magazine Battery 2.0, ปุ่มสั่งล็อก/ฝาท้าย/แอร์, มาตรวัดความเร็ว GPS, สภาพอากาศสด, Media Widget, App Launcher และ Split-Screen)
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
- หากคุณแก้ไขหน้าจอในโฟลเดอร์ `web/` แล้วต้องการสร้างไฟล์ `.apk` ใหม่ สามารถดับเบิลคลิกไฟล์ **`Build_APK.bat`** ได้ทันที ระบบจะคอมไพล์และอัปเดตไฟล์ `AION-V-Cockpit-Launcher-v1.0.0.apk` ให้อัตโนมัติ

### วิธีที่ B: Build `.apk` ฟรีบน GitHub Actions
1. อัปโหลดโฟลเดอร์โปรเจกต์ `MazeLauncher` ทั้งหมดขึ้น GitHub Repository (แบบ Private ก็ได้)
2. ไปที่แท็บ **Actions** บน GitHub -> เลือก Workflow **`Build AION V Android AI Box Launcher APK`** -> กด **Run workflow**
3. รอประมาณ 2 นาที ดาวน์โหลดไฟล์ **`AION-V-Cockpit-Launcher-APK`** (ข้างในจะมี `app-debug.apk`)
4. นำไฟล์ `app-debug.apk` ใส่ Flash Drive หรือ MicroSD เสียบเข้า **Android AI Box** บนรถ Aion V แล้วกดติดตั้ง
5. เมื่อเปิดแอปครั้งแรก หน้าต่าง **ตั้งค่าสิทธิ์กล่อง AI Box 5 ขั้นตอน (Step-by-Step Setup Wizard)** จะแสดงขึ้นมาให้อัตโนมัติ:
   - **ขั้นตอนที่ 1 (`ACCESS_FINE_LOCATION`)**: พิกัด GPS ความแม่นยำสูง สำหรับมาตรวัดความเร็วรถและสภาพอากาศ
   - **ขั้นตอนที่ 2 (`SYSTEM_ALERT_WINDOW`)**: แสดงผลทับแอปอื่น เพื่อรองรับการเปิดโหมดแบ่ง 2 หน้าจอ (Split-Screen)
   - **ขั้นตอนที่ 3 (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`)**: ยกเว้นการประหยัดแบตเตอรี่เบื้องหลัง ป้องกันกล่อง AI Box สั่งปิดตัวซิงค์ข้อมูลรถ GAC Cloud
   - **ขั้นตอนที่ 4 (`POST_NOTIFICATIONS`)**: การแจ้งเตือนสถานะรถ/ชาร์จไฟเต็มบน Android 13+
   - **ขั้นตอนที่ 5 (`ROLE_HOME`)**: ตั้งค่าให้ **AION V Launcher** เป็นหน้าโฮมหลัก (Default Home App) ของกล่อง AI Box ทันทีที่รถสตาร์ท

### วิธีที่ B: Build ด้วย Android Studio บนเครื่อง
1. เปิดโปรแกรม **Android Studio** -> เลือก **Open** ไปที่โฟลเดอร์ `android/`
2. ระบบ Gradle จะคัดลอกไฟล์ใน `web/` เข้าไปใน `assets/web/` ให้อัตโนมัติ (`syncWebCockpitAssets`)
3. เลือกเมนู **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**
