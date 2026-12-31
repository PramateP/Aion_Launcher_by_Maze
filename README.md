# AION V Cockpit Launcher v2.18.2 (Universal GAC Multi-Model • Native Kotlin + Jetpack Compose)

Custom **Android AI Box Home Launcher** ออกแบบเฉพาะสำหรับหน้าจอกลางแนวนอน **14.6 นิ้ว** ของรถยนต์ไฟฟ้า **GAC** ในประเทศไทย (**RHD Locked — Zero-Scroll Single Page**): ซ้าย **Media Control + Shuffle** • กลาง–ขวา **ผังโครงสร้างรถ + TPMS 4 ล้อ + แบตเตอรี่ + มาตรวัด 7-Segment Digital + Trip A/B (`tabular-nums`)** • ด้านล่าง **แถบ 2 โซนแยกชัดเจน: `แอปด่วนเดี่ยว (8 ช่อง)` | `คู่แอปแบ่ง 2 จอ`** เชื่อมต่อตรงกับ **GAC International** แบบ **Standalone 100%** ตามโปรโตคอล [`wattferry/gac-connect`](https://github.com/wattferry/gac-connect):

- **Clean Cyan Neon Digits & Crisp Aero Glass HUD (`v2.18.2`)**: ถอดเส้นแกนขาวกลางตัวเลข Digital ในธีม `Cyber Neon` ออกทั้งหมด และเพิ่มความคมชัดคอนทราสต์ตัวเลข/สเกล/พื้นการ์ดในธีม `Aero Glass HUD` ทั้งโหมดมืดและสว่าง (Android + Web)
- **True 1:1 Square Album Artwork Frame (`v2.18.1`)**: ล็อกกรอบปกอัลบั้มใน Media Player เป็นสี่เหลี่ยมจัตุรัส **`1:1`** จัดกึ่งกลางด้วยขอบสมมาตร (แก้ปัญหาภาพยืด/ล้นขอบทั้งโหมดเต็มจอ, Bottom Dock ซ่อน/แสดง และ Web Companion) พร้อม `ContentScale.Fit` อัตโนมัติสำหรับ Thumbnail แนวนอนอย่าง YouTube
- **Full-Line Trip Cards, Theme Stage Backgrounds & Pure Cyan Cyber Neon (`v2.18.0`)**: แก้ข้อความ `Trip A / Trip B` ในโหมด Full Cockpit ให้แสดงครบเต็มบรรทัดไร้ `...`, ลบวงแสง Aura ใต้ตัวรถออกทั้งหมดแล้วแทนด้วยภาพฉากหลังสถาปัตยกรรมตามธีมทั้ง 6 ภาพ (JPEG `960×720` ใน `res/drawable-nodpi/` & `web/assets/backgrounds/`) และปรับ `Cyber Neon` เป็น **Electric Cyan ล้วน (`#00F5FF`)** ไม่มีสี Magenta/ม่วง
- **Complete Theme Architecture Overhaul (`v2.17.0`)**: รื้อระบบ Theme ใหม่ทั้งหมด — ใช้ **Material Design 3 เฉพาะ `M3 Minimal`** ส่วนธีมอื่นแยกฉากหลัง รูปทรง วัสดุ ปุ่ม ฉากรถ และหน้าปัดจริง 4 สไตล์ (**`Cyber Neon`** หลอดนีออนเรืองแสงจริง + ตารางเลเซอร์ไซเบอร์, **`Executive Gold`** ออบซิเดียนขอบทอง 24K สองชั้น, **`RS Track Carbon`** คาร์บอนมุมตัด 45° + F1 Shift Lights, **`Aero Glass HUD`** กระจกฝ้าออโรร่าโปร่งแสง) พร้อม **Visual Theme Studio Gallery** ทั้ง Android & Web Companion
- **Cyber Neon Theme Style (`v2.16.0`)**: เพิ่มธีม **`Cyber Neon (นีออนเรืองแสง)`** (`#00F5FF` Cyan + `#E879F9` Magenta + `#FF2A85` Hot Pink) พร้อมขอบการ์ดเรืองแสง, ฉากออร่ารถ 2 ชั้น, แสง Bloom รอบผังตัวรถ, มาตรวัด 7-Segment LED แบบหลอดพลาสม่า และแถบความเร็วไล่สีทั้ง Android & Web Companion (เลือกได้ใน `⚙️ ตั้งค่า`)
- **7-Segment Automotive Digital Speedometer (`v2.15.0`)**: เปลี่ยนมาตรวัดเข็มอนาล็อกเป็น **เลขดิจิทัล 7-Segment LED/LCD (`888` Ghost Matrix + แถบ LED `0–180`)** แก้ปัญหาตัวเลขบังเข็มในโหมด Split-Screen ถาวร พร้อมทดสอบจริงบน Android Virtual Device (`Pixel_Tablet` API 34) ทั้งโหมดเต็มจอและ Multi-Window Split-Screen
- **Real Multi-Layer MediaSession Shuffle Control (`v2.14.0`)**: เพิ่มปุ่มสุ่มเพลง **`Shuffle 🔀`** ใน Media Player ฝั่งขวาใกล้มือคนขับ RHD โดยคงปุ่ม `Play/Pause` กึ่งกลางสมมาตร (รองรับโหมดย่อบนจอแคบไม่ทับกัน) ขับเคลื่อนด้วยระบบสั่งงาน 4 ชั้น (`PlaybackState.CustomAction`, `Media3 MediaController`, `MediaControllerCompat` Extra Binder, และ `Notification.Action` fallback) พร้อมสุ่มเพลงจริงบน PC Preview (`http://localhost:8787`)
- **Integrated Battery Blueprint, Hero Speedometer & Zero Remote Buttons (`v2.13.0`)**: รวม **`% แบต`** เป็น Capsule คอนทราสต์สูงกลางตัวรถ Top-Down + แถบสรุประยะทางวิ่งได้ / อุณหภูมิแบต / HV / 12V ด้านล่างกรอบตัวรถ, ย้ายป้ายทะเบียนไทยแตะซ่อนเลขขึ้นแถบหัวรถ, ลบปุ่มสั่งงานรีโมตทั้งหมด และขยาย **Hero Speedometer `250°` (`36 sp`)** เต็มกรอบขวาบนทั้งโหมดเต็มจอ, Split-Screen และ Web Companion
- **Blueprint-Only Top-Down View + Ambient Aura (`v2.12.0`)**: ยกเลิกการแสดงรูปรถจริง, 3/4 silhouette, เมนูเลือกสีรถ และการอัปโหลดรูปรถเองทั้งหมด (ลบ `assets/vehicles/` ออกจาก APK ด้วย) ใช้เฉพาะผังโครงสร้างรถ **Top-Down Blueprint + TPMS 4 ล้อ** คู่ฉากหลัง **Ambient Aura** และป้ายทะเบียนไทยแตะเพื่อซ่อนเลขทั้งโหมดเต็มจอ, Split-Screen, หน้าตั้งค่ารถ และ Web Companion
- **Ringless Ambient Aura Showroom Stage (`v2.11.1`)**: ยกเลิกวงแหวนโพเดียม 3D และเส้นขอบฟ้าใต้ตัวรถ ปรับเป็นฉากหลัง **Ambient Aura** แบบฟุ้งนุ่มนวลหลายชั้นทั้ง Dark / Light / Pure Minimal คู่กับเงาสัมผัสใต้ล้อธรรมชาติ (ทั้ง Android `VehicleShowroomStage.kt` และ Web `cockpit.css`)
- **Universal GAC Multi-Model, M3 + Pure Minimal Theme & Showroom Stage (`v2.11.0`)**:
  - รองรับรถ GAC ในไทย 7 รุ่น (**AION V, AION Y Plus, AION UT, AION ES, HYPTEC HT, HYPTEC SSR, GAC M8**) พร้อม **Dynamic Brand Wordmarks/Emblems** (`GacBrandLogos.kt`), ชื่อเล่นรถ และ **ป้ายทะเบียนไทยแตะเพื่อซ่อนเลข (`••• ••••`)**
  - **Post-Login Vehicle Confirmation Modal**: เปิดให้ยืนยันรุ่นรถ/Trim/สี/รูปรถ/โลโก้/ธีม/ชื่อเล่น/ทะเบียนอัตโนมัติหลังล็อกอิน GAC Cloud ผูกกับ `VIN` พร้อม Live Showroom Preview Card
  - **Material 3 Theme Engine (`CockpitTheme.kt`)**: โหมดแสง **Dark / Light / Auto (ตามเวลาจริง 06:30–18:29 น.)** และ **8 Theme Swatches** รวมถึง **`PURE_MINIMAL` (Monochrome Zen)** และฉาก **`VehicleShowroomStage`** (Daylight Studio / Night Cyber-Lounge / Architectural Matte Zen)
  - **Decluttered RHD Top Bar & Settings Hub**: รวบเมนูรองทั้งหมด (บัญชี GAC, แต่งรถ/โลโก้/ทะเบียน, ธีม M3, เครือข่าย, เรทค่าไฟ, OTA Updater, สิทธิ์ WI, กู้คืน/สำรองข้อมูล) เข้าปุ่ม **`⚙️ ตั้งค่า`** เดียว พร้อมปุ่มควบคุมหลักขนาดใหญ่ที่กรองตาม `supportedFeatures` ของรุ่นรถ และซิงค์ `GacVehicleSplitScreen` + Web Companion 1:1
- **Zero-Clip Split-Screen & Trip Cost Estimator 2569 (`v2.10.0`)**: แก้ปัญหาข้อความและลมยางคู่หลังโดนตัดขอบในโหมด Split-Screen (สัดส่วน `30:35:13:22`, `weight(1f)` 50:50 สำหรับล้อหน้า–หลัง, ย่อหัวข้อ `ในรถ / ภายนอก / กินไฟ` และซ่อน Scrollbar Fallback) พร้อมคำนวณ **`💰 ค่าไฟ (บาท & ฿/กม.)`** ใน **ทริป A/B** รองรับ 4 โหมดเรทปี 2569 (`🌙 TOU Off-Peak 3.00 ฿`, `☀️ TOU On-Peak 6.38 ฿`, `⚡ DC Fast 8.00 ฿`, `✏️ กำหนดเอง Custom`) และแนบยอดเงินลงประวัติทริปถาวร
- **Trip A/B Electricity & Friendly Thai EV Labels (`v2.9.0`)**: คำนวณการใช้ไฟฟ้าของ **`🛣️ ทริป A` / `🧭 ทริป B`** (`🔋 ใช้แบต %`, `⚡ kWh`, `📊 กม./kWh` + `kWh/100 กม.` อิงแบต `75.3 kWh` เทียบ `SoC` จริงจาก GAC Cloud) พร้อมป้าย `🌿 ประหยัด / 👍 ปกติ / 🔥 กินไฟสูง` และปรับทุกส่วนของรถให้มี Emoji + คำอธิบายภาษาไทยเข้าใจง่าย (`แบตคงเหลือ`, `วิ่งได้อีก`, `ล้อหน้าซ้าย/ขวา`, `ไมล์สะสม`, `อัตรากินไฟ`, `อุณหภูมิในรถ`, `อากาศนอกรถ`)
- **Official Brand Logo Lockup (`v2.8.1`)**: แทนที่ชื่อรุ่นข้อความธรรมดาในหัวการ์ดรายละเอียดรถด้วยโลโก้จริงพื้นหลังโปร่งใส **`(G) GAC | AION V 602 LUXURY`** (`1520×173 px`) ทั้งใน **โหมดเต็มจอ (`23 dp / px`)** และ **โหมด Split-Screen (`15–20 dp` / `clamp(15px, 1.9vw, 19px)`)** ปรับสีอัตโนมัติทั้ง Dark / Light Mode พร้อมสคริปต์สร้างซ้ำได้ `tools/generate-brand-logo.ps1`
- **Self Split-Screen & GAC Vehicle-Only Split Layout (`v2.8.0`)**: กด **`◫ แบ่งจอข้อมูลรถ`** เพื่อเปิดแผงเลือกแอปคู่คลิกเดียว (แอปคู่ล่าสุด, แนะนำ `Google Maps / Spotify / YT Music / YouTube`, ค้นหาแอปทั้งหมดบนกล่อง, เลือกฝั่ง RHD & สัดส่วน `60/40 · 50/50 · 40/60`) และเพิ่ม **`AION V ข้อมูลรถ`** ใน Split Presets — ใช้ `VehicleSplitActivity` (`ACTIVITY_TYPE_STANDARD`) รองรับทุกเฟิร์มแวร์ เมื่ออยู่ใน Split Mode จะซ่อน Media/Quick Apps/Split Presets/Bottom Dock ทั้งหมด เหลือเฉพาะข้อมูลรถ GAC (รองรับจำลองบน PC Preview `?split=1` และ `?split=1&single=1`)
- **Twin Instrument Cluster & Center 4-Metric Strip (`v2.7.1`)**: ย้ายแถว **`ไมล์สะสม | สิ้นเปลือง | ในรถ | ภายนอก`** ไปใต้ผังรถ & TPMS ในคอลัมน์กลาง พร้อมขยายการ์ดขวาบนเป็นคู่หน้าปัด **`SoC Ring`** ขนาดใหญ่ (12 ขีด + วงแสง glow) และ **มาตรวัดความเร็วเข็มอนาล็อก `250°` (`0–180 กม./ชม.`, ขีดสเกล 19 ขีด + ตัวเลขย่อย, เข็มเรืองแสง)** คู่ตัวเลขดิจิทัลด้านล่างทั้ง Android และ PC Preview (`http://localhost:8787`)
- **Auto-Refresh, App Recovery, GAC Session & Backup/Restore (`v2.7.0`)**: รีเฟรชอัตโนมัติหลังต่อเน็ต/ฟื้นจากพักเครื่อง + โหมดประหยัดดาต้า Cellular (`30s/90s/3m/manual`), หน้าต่าง **`🛠 เครื่องมือ`** กู้คืนหน้าโฮม/รีสตาร์ท/เปิด Force Stop แอปค้าง, แยกสถานะเซสชัน GAC 4 แบบ (`Cloud / รอเน็ต / ยืนยันใหม่! / Demo`) และ **`Backup & Restore` JSON** (Quick Apps, Split Presets, Trip A/B + ประวัติ)
- **Adaptive App Icon (`v2.6.2`)**: ใช้ไอคอน AION LAUNCHER ชุดใหม่ครบทั้ง `mipmap-anydpi-v26` + `mipmap-{mdpi..xxxhdpi}` (safe inset `66%`, `ic_launcher` & `ic_launcher_round`) พร้อมสคริปต์สร้างอัตโนมัติ `tools/generate-android-icons.ps1` และ `web/assets/icon-512.png`
- **1:1 Web & Native Parity + `"AION V 602 Luxury"` (`v2.6.1`)**: แสดงชื่อรุ่น **`AION V 602 Luxury`** ทั้งบน `.apk` จริงและหลังเชื่อมต่อ GAC Cloud พร้อมรื้อหน้าเว็บ PC Preview (`http://localhost:8787`) ให้สีเลย์เอาต์และทุกการ์ดตรงกับ Native Jetpack Compose แบบ **1:1** (พร้อม `?v=2.6.2` กัน Cache)
- **Symmetrical Cockpit UX & Collapsible Icon-Only Dock (`v2.6.0`)**: สมมาตรซ้าย–ขวา `38:62` ขอบการ์ดตรงระนาบเดียว (`36 dp`), ผังรถ SUV สมส่วน **`aspectRatio(0.49f)`** + TPMS **`24 sp`**, ย้ายความเร็ว GPS (`34 sp`) คู่แบตเตอรี่ `SoC 82 dp`, ขยายฟอนต์ทั้งหน้า, แถบแอปด่วน **Icon-Only** + คู่แอป **Split แถวเดียว** ไม่ตัดขอบ และปุ่ม **`▾ ซ่อนทางลัด / ▴ ทางลัด`** บน Top Bar
- **Half-Card Album Artwork Showcase (`v2.5.2`)**: ขยายภาพปกอัลบั้มในการ์ด Media Control ให้ใหญ่ประมาณครึ่งหนึ่งของ Card (~50–54%) พร้อมเว้น Margin จากขอบการ์ดอย่างสมมาตรทั้ง Android และ PC Preview (`http://localhost:8787`)
- **Clean Full-Scale Immersive & Inline Full Date (`v2.5.1`)**: ลบปุ่มทดสอบ/จำลอง (Mock) ทั้งหมด, ลบปุ่มปรับ `dp` และปุ่มขยายเต็มจอมุมบนขวา ใช้ขนาด `dp` เต็มสเกลและ **Sticky Immersive Fullscreen** ตลอดเวลา พร้อมแสดงเวลาและวันที่ภาษาไทยแบบเต็มในบรรทัดเดียวกันแนวนอน (เช่น `19:35  วันศุกร์ที่ 25 ธันวาคม 2569`)
- **Zero-Scroll Proportions & Structural TPMS Blueprint (`v2.5.0`)**: ลบปุ่มปรับเสียง (Volume Up/Down/Slider/DSP) และรูปตัวรถจริงออกทั้งหมด แสดง **Top-Down EV Blueprint** คู่กับแรงดัน + อุณหภูมิยาง 4 ล้อ, แบตเตอรี่ `SoC %`/HV/12V, ไมล์สะสม, อัตราสิ้นเปลือง, อุณหภูมิในรถ/ภายนอก และ Trip A/B ครบในหน้าเดียวไม่ต้อง Scroll พร้อม `tabular-nums` ทุกตัวเลข (รองรับ PC Preview `http://localhost:8787`)
- **Distinct Two-Zone Bottom Dock (`v2.4.1`)**: แยกแถบด้านล่างเป็น 2 การ์ดโซนชัดเจน — ซ้าย **`📱 แอปด่วนเดี่ยว`** (โทนเข้ม ปุ่มแนวตั้ง `72×56 dp` ไอคอนเดี่ยว `30 dp` 8 ช่อง เลื่อนแนวนอน) และขวา **`◫ คู่แอปแบ่ง 2 จอ (Split)`** (โทนฟ้า Cockpit Tinted แคปซูลกว้าง `≥178×56 dp` กรอบ 2 ไอคอนพร้อมเส้นแบ่งสีฟ้า ปุ่มสลับสัดส่วน `50/50 · 60/40 · 40/60` และ `⇄` กดง่ายไม่ลั่น)
- **Fix GAC SMS `1001` (`v2.2.0`)**: อัปเดต `fnc-fnc-os-version-type` เป็น **`2.0.33`** พร้อมช่องแก้ไขเวอร์ชันแอปบนหน้า Login เพื่อผ่านเกต SMS ของ GAC International
- **Standalone `wattferry/gac-connect` v0.5.0 (`v2.1.0`)**: ลบการอ้างอิง `com.aionauto.www` ออกทั้งหมด รองรับ **24 ภูมิภาค** (รวมไทย `TH +66` และ UK `GB` profile พร้อม `gac_material_uk.pem`), **Offline-Safe Token Rotation** + **Compare-and-Swap**, Rate Limiter, ฟิลด์ **`averageElectricityConsumption` (kWh/100 กม.)** และ **`/api/gac/*`** บนเซิร์ฟเวอร์ PC (`http://localhost:8787`)
- **Git App Updater (`v2.18.2`)**: เข้าเมนู **`⚙️ ตั้งค่า` → `อัปเดตแอป OTA`** เพื่อเช็กอัปเดตจาก GitHub Releases API หรือ `version.json` บน Branch พร้อมดาวน์โหลด `.apk` และติดตั้งผ่าน **`FileProvider` + `REQUEST_INSTALL_PACKAGES`**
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
