/**
 * Android AI Box Native Bridge & App Launcher Engine
 * Talks to native Kotlin JavascriptInterface (`window.AionAndroid`) when running as an APK
 * on CarlinKit / Ottocast AI Box, and provides seamless intent:// + visual simulation on Web/PWA.
 */

export const SELF_LAUNCHER_PKG = 'com.gacaion.vlauncher';
export const SELF_LAUNCHER_APP = {
  id: 'aion_v_vehicle_self',
  name: 'AION V ข้อมูลรถ',
  subtitle: 'แสดงเฉพาะข้อมูลรถ GAC (Launcher)',
  packageName: SELF_LAUNCHER_PKG,
  webUrl: '#self-split',
  accent: '#67D4F0',
  category: 'vehicle',
  pinned: false,
  installed: true,
  resizable: true,
  iconUrl: 'assets/icon-512.png?v=2.10.0',
  iconSvg: `<svg viewBox="0 0 24 24" fill="none"><rect x="2" y="2" width="20" height="20" rx="5.5" fill="#17202B" stroke="#67D4F0" stroke-width="1.5"/><path d="M12 5.2L4.8 15.2h3.9L12 10.6l3.3 4.6h3.9L12 5.2z" fill="#E6ECF2"/><polygon points="12,12.7 15,15.7 12,18.7 9,15.7" fill="#67D4F0"/></svg>`,
};

export const PRESET_CAR_APPS = [
  {
    id: 'gmaps',
    name: 'Google Maps',
    subtitle: 'นำทาง & จุดชาร์จ EV',
    packageName: 'com.google.android.apps.maps',
    webUrl: 'https://www.google.com/maps/search/EV+Charging+Station/',
    accent: '#34A853',
    category: 'nav',
    pinned: true,
    iconSvg: `<svg viewBox="0 0 24 24" fill="none"><path d="M12 2C7.58 2 4 5.58 4 10c0 5.25 8 12 8 12s8-6.75 8-12c0-4.42-3.58-8-8-8z" fill="#34A853"/><circle cx="12" cy="10" r="3.2" fill="#fff"/></svg>`,
  },
  {
    id: 'spotify',
    name: 'Spotify',
    subtitle: 'เพลง & พอดแคสต์',
    packageName: 'com.spotify.music',
    webUrl: 'https://open.spotify.com',
    accent: '#1ED760',
    category: 'media',
    pinned: true,
    iconSvg: `<svg viewBox="0 0 24 24" fill="none"><circle cx="12" cy="12" r="10" fill="#1ED760"/><path d="M7.5 10.2c3.2-1 6.8-.8 9.6.8M8.2 13.2c2.6-.7 5.5-.5 7.7.7M8.9 16c2-.5 4.2-.4 5.9.5" stroke="#061209" stroke-width="1.8" stroke-linecap="round"/></svg>`,
  },
  {
    id: 'youtube',
    name: 'YouTube',
    subtitle: 'วิดีโอความละเอียดสูง',
    packageName: 'com.google.android.youtube',
    webUrl: 'https://www.youtube.com',
    accent: '#FF0033',
    category: 'video',
    pinned: true,
    iconSvg: `<svg viewBox="0 0 24 24" fill="none"><rect x="2" y="5" width="20" height="14" rx="4.5" fill="#FF0033"/><polygon points="10,8.5 16,12 10,15.5" fill="#fff"/></svg>`,
  },
  {
    id: 'netflix',
    name: 'Netflix',
    subtitle: 'ภาพยนตร์ & ซีรีส์',
    packageName: 'com.netflix.mediaclient',
    webUrl: 'https://www.netflix.com',
    accent: '#E50914',
    category: 'video',
    pinned: true,
    iconSvg: `<svg viewBox="0 0 24 24" fill="none"><rect x="3" y="3" width="18" height="18" rx="4" fill="#141414"/><path d="M8.5 6v12M15.5 6v12M8.5 6l7 12" stroke="#E50914" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/></svg>`,
  },
  {
    id: 'play_store',
    name: 'Play Store',
    subtitle: 'ดาวน์โหลดและอัปเดตแอป',
    packageName: 'com.android.vending',
    webUrl: 'https://play.google.com/store',
    accent: '#00E5FF',
    category: 'system',
    pinned: true,
    iconSvg: `<svg viewBox="0 0 24 24" fill="none"><rect x="2.5" y="2.5" width="19" height="19" rx="5" fill="#071A26" stroke="#00E5FF" stroke-width="1.5"/><polygon points="8,6.5 18,12 8,17.5" fill="#00E5FF"/></svg>`,
  },
  {
    id: 'ytmusic',
    name: 'YT Music',
    subtitle: 'สตรีมเพลงออนไลน์',
    packageName: 'com.google.android.apps.youtube.music',
    webUrl: 'https://music.youtube.com',
    accent: '#FF2E55',
    category: 'media',
    pinned: true,
    iconSvg: `<svg viewBox="0 0 24 24" fill="none"><circle cx="12" cy="12" r="10" fill="#FF2E55"/><circle cx="12" cy="12" r="5.5" stroke="#fff" stroke-width="1.4"/><polygon points="10.6,9.5 15,12 10.6,14.5" fill="#fff"/></svg>`,
  },
  {
    id: 'plugshare',
    name: 'PlugShare',
    subtitle: 'ค้นหาสถานีชาร์จทั่วไทย',
    packageName: 'com.xatori.plugshare',
    webUrl: 'https://www.plugshare.com',
    accent: '#2979FF',
    category: 'nav',
    pinned: true,
    iconSvg: `<svg viewBox="0 0 24 24" fill="none"><rect x="3" y="3" width="18" height="18" rx="5" fill="#1E56C5"/><path d="M13 6l-5 7h4l-1 5 5-7h-4l1-5z" fill="#fff"/></svg>`,
  },
  {
    id: 'pea_volta',
    name: 'PEA VOLTA',
    subtitle: 'สถานีชาร์จ กฟภ.',
    packageName: 'com.pea.ev',
    webUrl: 'https://peavoltaev.pea.co.th',
    accent: '#8E24AA',
    category: 'nav',
    pinned: true,
    iconSvg: `<svg viewBox="0 0 24 24" fill="none"><rect x="3" y="3" width="18" height="18" rx="5" fill="#6A1B9A"/><path d="M12.8 6L8 13h3.6l-.8 5L16 11h-3.6l.4-5z" fill="#FFD54F"/></svg>`,
  },
  {
    id: 'disney',
    name: 'Disney+',
    subtitle: 'Disney+ Hotstar',
    packageName: 'in.startv.hotstar.dplus',
    webUrl: 'https://www.apps.disneyplus.com',
    accent: '#113CCF',
    category: 'video',
    pinned: false,
    iconSvg: `<svg viewBox="0 0 24 24" fill="none"><rect x="3" y="3" width="18" height="18" rx="5" fill="#0B1D69"/><path d="M7 14.5c2-4.8 8.8-6.5 10.2-2.6 1 2.8-2.8 4.6-6.2 4.6-2 0-3.5-.8-4-2z" stroke="#5CE1E6" stroke-width="1.7" fill="none"/><path d="M15.5 7v4M13.5 9h4" stroke="#fff" stroke-width="1.6" stroke-linecap="round"/></svg>`,
  },
  {
    id: 'chrome',
    name: 'Chrome',
    subtitle: 'เว็บเบราว์เซอร์',
    packageName: 'com.android.chrome',
    webUrl: 'https://www.google.com',
    accent: '#4285F4',
    category: 'system',
    pinned: true,
    iconSvg: `<svg viewBox="0 0 24 24" fill="none"><circle cx="12" cy="12" r="9.5" fill="#4285F4"/><circle cx="12" cy="12" r="4" fill="#fff"/><circle cx="12" cy="12" r="2.8" fill="#1A73E8"/></svg>`,
  },
  {
    id: 'playstore',
    name: 'Play Store',
    subtitle: 'ดาวน์โหลดแอป AI Box',
    packageName: 'com.android.vending',
    webUrl: 'https://play.google.com/store',
    accent: '#00C853',
    category: 'system',
    pinned: false,
    iconSvg: `<svg viewBox="0 0 24 24" fill="none"><polygon points="5,4 19,12 5,20" fill="#00E676"/></svg>`,
  },
  {
    id: 'settings',
    name: 'ตั้งค่า AI Box',
    subtitle: 'Wi-Fi, Bluetooth, ระบบ',
    packageName: 'com.android.settings',
    webUrl: '#settings',
    accent: '#90A4AE',
    category: 'system',
    pinned: false,
    iconSvg: `<svg viewBox="0 0 24 24" fill="none"><circle cx="12" cy="12" r="3.2" stroke="#CFD8DC" stroke-width="2"/><circle cx="12" cy="12" r="8" stroke="#78909C" stroke-width="2" stroke-dasharray="3 2.5"/></svg>`,
  },
];

export function parseSplitLeftPercent(ratioOrPct) {
  if (typeof ratioOrPct === 'number' && Number.isFinite(ratioOrPct)) {
    return Math.min(75, Math.max(25, Math.round(ratioOrPct)));
  }
  if (typeof ratioOrPct === 'string') {
    const m = ratioOrPct.match(/(\d{1,3})/);
    if (m) {
      const n = Number(m[1]);
      if (Number.isFinite(n)) return Math.min(75, Math.max(25, Math.round(n)));
    }
  }
  return 50;
}

export function formatSplitRatio(leftPct, sep = '/') {
  const p = parseSplitLeftPercent(leftPct);
  return `${p}${sep}${100 - p}`;
}

export const DEFAULT_SPLIT_PRESETS = [
  {
    id: 'nav_aion_vehicle',
    label: 'นำทาง + ข้อมูลรถ AION V',
    leftPkg: 'com.google.android.apps.maps',
    rightPkg: SELF_LAUNCHER_PKG,
    leftName: 'Google Maps',
    rightName: 'AION V ข้อมูลรถ',
    leftPercent: 60,
    ratio: '60:40',
    adaptToHandDrive: false,
  },
  {
    id: 'nav_spotify',
    label: 'นำทาง + เพลง',
    leftPkg: 'com.google.android.apps.maps',
    rightPkg: 'com.spotify.music',
    leftName: 'Google Maps',
    rightName: 'Spotify',
    leftPercent: 60,
    ratio: '60:40',
    adaptToHandDrive: false,
  },
  {
    id: 'nav_youtube',
    label: 'นำทาง + YouTube',
    leftPkg: 'com.google.android.apps.maps',
    rightPkg: 'com.google.android.youtube',
    leftName: 'Google Maps',
    rightName: 'YouTube',
    leftPercent: 50,
    ratio: '50:50',
    adaptToHandDrive: false,
  },
];

export const SPLIT_SCREEN_COMBOS = DEFAULT_SPLIT_PRESETS;

export const AI_BOX_PERMISSION_STEPS = [
  {
    key: 'location',
    stepNum: 1,
    wiCode: 'WI-01',
    icon: '📍',
    title: 'สิทธิ์ตำแหน่งพิกัด GPS ความแม่นยำสูง',
    shortLabel: 'พิกัด GPS & Trip',
    androidPerm: 'ACCESS_FINE_LOCATION',
    targetScreen: 'หน้าต่างระบบ: Location Permission / ตั้งค่า Location (GPS)',
    whyNeeded:
      'ใช้อ่านความเร็วรถจริง (KM/H) คำนวณระยะทาง Trip A / Trip B และดึงสภาพอากาศสดตามตำแหน่งรถ AION V',
    howToGrant:
      'เลือก "While using the app" หรือ "Allow all the time" และตรวจสอบว่าเปิด Location / GPS ของกล่องแล้ว',
    wiSteps: [
      'อ่านคำแนะนำนี้ให้ครบ แล้วกดปุ่ม "เข้าใจขั้นตอน — เปิดหน้าตั้งค่าสิทธิ์นี้"',
      'หากหน้าต่างระบบเด้งขึ้น ให้เลือก "While using the app" (ขณะใช้แอป) หรือ "Allow all the time"',
      'ถ้ากล่องเคยปิดป๊อปอัปไว้ ระบบจะพาไปหน้า App Info → เข้าเมนู Permissions → Location → เลือก Allow',
      'กดย้อนกลับ (Back) เพื่อกลับมาดูสถานะสีเขียวและทำ Step WI-02 ต่อ',
    ],
  },
  {
    key: 'restrictedSettings',
    stepNum: 2,
    wiCode: 'WI-02',
    icon: '🔓',
    title: 'ปลดล็อก Restricted Settings (สำคัญสำหรับ Android 13+)',
    shortLabel: 'ปลดล็อก Restricted Settings',
    androidPerm: 'ALLOW_RESTRICTED_SETTINGS (App Info ⋮)',
    targetScreen: 'Settings > Apps > AION V Launcher > เมนู 3 จุด (⋮) > Allow restricted settings',
    whyNeeded:
      'แอปที่ติดตั้งจากไฟล์ APK นอก Play Store บน Android 13–14 จะถูกระบบล็อกสวิตช์ Accessibility, ปุ่มลอย และสิทธิ์อ่านเพลง Spotify ไว้จนกว่าจะกดปลดล็อกขั้นตอนนี้ก่อน',
    howToGrant:
      'เข้าหน้า App Info ของ AION V Launcher แล้วแตะไอคอน 3 จุด (⋮) มุมขวาบน → เลือก "Allow restricted settings"',
    wiSteps: [
      'กดปุ่มด้านล่างเพื่อเปิดหน้า App Info ของแอป AION V Launcher โดยตรง',
      'มองหาไอคอนจุด 3 จุด (⋮) ที่มุมขวาบนของหน้า App Info แล้วแตะ 1 ครั้ง',
      'เลือกคำสั่ง "Allow restricted settings" (อนุญาตการตั้งค่าที่จำกัด) แล้วยืนยัน (สำหรับ Android 8–12 ข้ามขั้นนี้ได้)',
      'กดย้อนกลับ (Back) กลับมาเพื่อเปิดสิทธิ์ปุ่มลอย, Accessibility และตัวคุมเพลงในขั้น WI-03 ถึง WI-05 ได้ทันที',
    ],
  },
  {
    key: 'overlay',
    stepNum: 3,
    wiCode: 'WI-03',
    icon: '🪟',
    title: 'สิทธิ์แสดงผลทับแอปอื่น (Overlay สำหรับ Multi-Window)',
    shortLabel: 'แสดงทับแอปอื่น (Overlay)',
    androidPerm: 'SYSTEM_ALERT_WINDOW',
    targetScreen: 'Settings > Special app access > Display over other apps',
    whyNeeded:
      'ช่วยให้การเปิดหน้าต่างแผนที่ฝังกลางจอและโหมดแบ่ง 2 หน้าจอบนเฟิร์มแวร์กล่อง AI Box ทำงานได้เสถียรไม่ถูกบล็อก (ส่วนปุ่ม Home / Back ใช้ผ่าน Accessibility Shortcut ใน WI-04 ได้ทันที)',
    howToGrant:
      'ค้นหาชื่อแอป "AION V Launcher" ในรายการ แล้วเลื่อนสวิตช์เป็น ON (อนุญาต)',
    wiSteps: [
      'ต้องปลดล็อก Restricted Settings (WI-02) ก่อน หากสวิตช์กดเปิดไม่ได้',
      'กดปุ่มด้านล่างเพื่อกระโดดไปหน้า Display over other apps แล้วเลื่อนหา "AION V Launcher"',
      'กดเปิดสวิตช์ "Allow display over other apps" ให้เป็นสีฟ้า / ON',
      'กดปุ่มย้อนกลับ (Back) กลับมาที่ Launcher เพื่อเช็กสถานะอัตโนมัติ',
    ],
  },
  {
    key: 'splitHelper',
    stepNum: 4,
    wiCode: 'WI-04',
    icon: '🧩',
    title: 'บริการ Accessibility Shortcut (ปุ่มทางลัด Home / Back & แบ่ง 2 จอ)',
    shortLabel: 'ทางลัด Accessibility (Home/Back/Split)',
    androidPerm: 'BIND_ACCESSIBILITY_SERVICE • flagRequestAccessibilityButton',
    targetScreen: 'Settings > Accessibility > AION V Quick Assist & Split',
    whyNeeded:
      'รวมปุ่มลัดระบบของ Android สำหรับสั่ง Home / Back จากทุกหน้าจอแอป (ไม่พึ่งปุ่มลอยแยก) และช่วยเปิดโหมด Split-Screen 2 หน้าจออัตโนมัติบนกล่อง AI Box',
    howToGrant:
      'แตะ "AION V Quick Assist & Split" → เปิดสวิตช์ "Use service" (Allow) → และเปิดสวิตช์ "Shortcut / ปุ่มทางลัด Accessibility"',
    wiSteps: [
      'ปลดล็อก Restricted Settings (WI-02) ก่อน มิฉะนั้น Android 13+ จะล็อกสวิตช์นี้',
      'กดปุ่มด้านล่างเพื่อเข้าสู่หน้า Settings > Accessibility > Downloaded apps / Installed services',
      'แตะ "AION V Quick Assist & Split" → เปิดสวิตช์ Use service (กด Allow) และเปิดสวิตช์ "Shortcut" (ทางลัดปุ่มลอยของระบบ)',
      'กดย้อนกลับเพื่อตรวจสถานะสีเขียว เมื่อแตะปุ่ม Accessibility ของระบบจะได้เมนู ◁ Back / ⌂ Home / ⊞ Split ทันที',
    ],
  },
  {
    key: 'mediaListener',
    stepNum: 5,
    wiCode: 'WI-05',
    icon: '🎵',
    title: 'สิทธิ์เชื่อมต่อ Media Player (Spotify & YouTube Music)',
    shortLabel: 'ควบคุมเพลง Spotify / YT Music',
    androidPerm: 'BIND_NOTIFICATION_LISTENER_SERVICE',
    targetScreen: 'Settings > Special app access > Notification access > AION V Media Bridge',
    whyNeeded:
      'ใช้อ่านชื่อเพลง, ศิลปิน, ปกอัลบั้ม และสั่งเล่น/หยุด/ข้ามเพลงจริงจาก Spotify และ YouTube Music บนหน้าจอ Cockpit',
    howToGrant:
      'เปิดสวิตช์อนุญาตให้ "AION V Media Bridge" ในหน้า Notification access (Notification read, reply & control)',
    wiSteps: [
      'ปลดล็อก Restricted Settings (WI-02) ก่อนหากใช้ Android 13+',
      'กดปุ่มด้านล่างเพื่อเข้าสู่หน้า Notification Access (การเข้าถึงการแจ้งเตือน)',
      'ค้นหาชื่อ "AION V Media Bridge" หรือ "AION V Launcher" → กดเปิดสวิตช์ → กด Allow',
      'กดย้อนกลับ หน้าจอเพลงจะซิงค์กับ Spotify / YouTube Music บนกล่องโดยอัตโนมัติ',
    ],
  },
  {
    key: 'battery',
    stepNum: 6,
    wiCode: 'WI-06',
    icon: '🔋',
    title: 'ยกเว้นการจำกัดพลังงานเบื้องหลัง (No Battery Limit)',
    shortLabel: 'ทำงานเบื้องหลังไม่หลุด',
    androidPerm: 'REQUEST_IGNORE_BATTERY_OPTIMIZATIONS',
    targetScreen: 'Settings > Apps > AION V Launcher > Battery (Unrestricted)',
    whyNeeded:
      'ป้องกันระบบกล่อง Carlinkit สั่งปิดตัว Launcher, ปุ่มลอย หรือตัวนับระยะทาง Trip A/B ขณะขับรถทางไกลหรือสลับไปเปิด Maps',
    howToGrant:
      'กด "Allow (อนุญาต)" หรือเลือกโหมดแบตเตอรี่เป็น "Unrestricted (ไม่จำกัด)"',
    wiSteps: [
      'กดปุ่มด้านล่างเพื่อเปิดหน้าจัดการแบตเตอรี่ของแอป',
      'หากขึ้นป๊อปอัป Let app always run in background ให้กดปุ่ม "Allow (อนุญาต)" ทันที',
      'หากเข้าหน้ารายการ Battery Optimization ให้เปลี่ยนเป็น "All apps" → แตะ AION V Launcher → เลือก "Don\'t optimize / Unrestricted"',
      'กดย้อนกลับเพื่อตรวจสถานะสีเขียวแล้วไป Step WI-07',
    ],
  },
  {
    key: 'notifications',
    stepNum: 7,
    wiCode: 'WI-07',
    icon: '🔔',
    title: 'สิทธิ์การแจ้งเตือนสถานะรถ & แบตเตอรี่',
    shortLabel: 'แจ้งเตือนสถานะรถ',
    androidPerm: 'POST_NOTIFICATIONS',
    targetScreen: 'หน้าต่างระบบ: Notifications / Settings > App Notifications',
    whyNeeded:
      'ใช้แจ้งเตือนเมื่อชาร์จไฟ DC ถึงเป้าหมาย, แรงดันลมยาง TPMS ผิดปกติ หรือสถานะการสลับเครือข่าย',
    howToGrant:
      'กด "Allow (อนุญาต)" ในหน้าต่างแจ้งเตือน หรือเปิดสวิตช์ Show notifications ใน Settings',
    wiSteps: [
      'กดปุ่มด้านล่างเพื่อเรียกหน้าสิทธิ์แจ้งเตือน',
      'สำหรับ Android 13+: แตะ "Allow (อนุญาต)" บนหน้าต่างที่เด้งขึ้นมา',
      'สำหรับ Android 11–12 หรือถ้าเคยกดปฏิเสธ: ระบบจะเปิดหน้า Notifications ให้เลื่อนสวิตช์เป็น ON',
      'กดย้อนกลับกลับมาหน้า Cockpit เพื่อเช็กผลลัพธ์',
    ],
  },
  {
    key: 'defaultHome',
    stepNum: 8,
    wiCode: 'WI-08',
    icon: '🏠',
    title: 'ตั้งเป็นหน้าโฮมหลักของกล่อง AI Box (Default Home)',
    shortLabel: 'ตั้งเป็น Default Home',
    androidPerm: 'ROLE_HOME / ACTION_HOME_SETTINGS',
    targetScreen: 'Settings > Apps > Default apps > Home app',
    whyNeeded:
      'เมื่อสตาร์ทรถ AION V หรือแตะปุ่ม Home บนจอกลาง 14.6 นิ้ว (หรือปุ่มลอย Quick Assist) กล่องจะกลับมาหน้า AION V Cockpit ทันที',
    howToGrant:
      'เลือก "AION V Launcher" ในหน้า Home App / Default Home App แล้วเลือก "Always (ใช้เสมอ)"',
    wiSteps: [
      'กดปุ่มด้านล่างเพื่อเปิดหน้าเลือก Home App ของกล่อง',
      'ในรายการ Launcher / Home app ให้แตะเลือก "AION V Launcher"',
      'หากขึ้นให้ยืนยัน Set as default / Always ให้กดยืนยันทันที',
      'หมายเหตุ: บางกล่อง Carlinkit OEM ล็อก Launcher โรงงานไว้ สามารถใช้งานแบบเปิดจากแอปปกติได้เช่นกัน',
    ],
  },
  {
    key: 'gacLogin',
    stepNum: 9,
    wiCode: 'WI-09',
    icon: '🚗',
    title: 'ล็อกอินเชื่อมต่อบัญชีรถ GAC AION Cloud',
    shortLabel: 'ล็อกอินบัญชี GAC AION',
    androidPerm: 'GAC INTERNATIONAL DIRECT AUTH (wattferry v0.5.0)',
    targetScreen: 'หน้าล็อกอินบัญชี GAC AION Cloud (เบอร์โทร + OTP หรือ Access Token)',
    whyNeeded:
      'ใช้ซิงค์ข้อมูลรถ AION V ของคุณแบบเรียลไทม์ (SoC, ระยะทาง, ลมยาง TPMS, ตู้เย็น, ล็อกรถ, แอร์) ผ่านโปรโตคอล GAC International โดยตรงจากกล่อง AI Box',
    howToGrant:
      'ล็อกอินบัญชี AION 3 ขั้นตอน: (1) เลือกประเทศ TH + กรอกเบอร์มือถือ (2) เลื่อนจิ๊กซอว์ Captcha (3) กรอกรหัส SMS OTP',
    wiSteps: [
      'กดปุ่ม "เข้าใจขั้นตอน — เปิดหน้าล็อกอิน GAC AION (WI-09)" เพื่อเปิดหน้าต่างล็อกอิน',
      'เลือกประเทศ 🇹🇭 TH (+66) แล้วกรอกเบอร์มือถือบัญชี AION จากนั้นกด "🧩 เริ่มยืนยันตัวตน (โหลดจิ๊กซอว์)"',
      'ลากชิ้นจิ๊กซอว์ Captcha ให้ตรงช่อง แล้วกด "📨 ตรวจสอบจิ๊กซอว์และส่ง SMS OTP"',
      'กรอกรหัส OTP ที่ได้รับทาง SMS แล้วกด "✅ ยืนยัน OTP และเชื่อมต่อรถ" เพื่อเปลี่ยนสถานะ WI-09 เป็นสีเขียว',
    ],
  },
];

export class AndroidBoxBridge {
  constructor() {
    this.isNativeApk = typeof window !== 'undefined' && Boolean(window.AionAndroid);
    this.isAndroidBrowser = /Android/i.test(navigator.userAgent || '');
    this.installedApps = [...PRESET_CAR_APPS];
    this.previewGacSimulated = false;
    this.permissionsState = this.loadSavedWebPermissions();
    this.lastActivePresetId = null;
    this.lastJumpResult = null;
  }

  checkGacLoginStored() {
    try {
      if (this.isNativeApk && typeof window.AionAndroid.getGacSessionStatus === 'function') {
        const ns = JSON.parse(window.AionAndroid.getGacSessionStatus());
        if (ns && ns.authenticated) return true;
      }
    } catch (_) {}
    try {
      const raw = localStorage.getItem('aion_v_gac_config');
      if (raw) {
        const parsed = JSON.parse(raw);
        if (parsed && parsed.mode === 'gac_direct' && Boolean(parsed.accessToken)) return true;
        if (parsed && parsed.mode === 'gac_native' && Boolean(parsed.gacAuthenticated)) return true;
        if (parsed && parsed.mode === 'proxy_bridge' && Boolean(parsed.gacAuthenticated || parsed.accessToken)) return true;
        if (parsed && Boolean(parsed.gacAuthenticated) && parsed.mode !== 'demo') return true;
      }
    } catch (_) {}
    return Boolean(this.previewGacSimulated);
  }

  notifyWebReady() {
    try {
      if (this.isNativeApk && typeof window.AionAndroid.notifyWebReady === 'function') {
        window.AionAndroid.notifyWebReady();
      }
    } catch (_) {
      // ignore
    }
  }

  isAutoPopupMuted() {
    try {
      return localStorage.getItem('aion_v_perm_wizard_muted') === '1';
    } catch (_) {
      return false;
    }
  }

  setAutoPopupMuted(muted) {
    try {
      if (muted) {
        localStorage.setItem('aion_v_perm_wizard_muted', '1');
      } else {
        localStorage.removeItem('aion_v_perm_wizard_muted');
      }
    } catch (_) {
      // ignore
    }
  }

  shouldAutoOpenPermissionWizard() {
    try {
      if (typeof window !== 'undefined' && window.location && window.location.search.indexOf('wi=1') !== -1) {
        return true;
      }
      if (!this.isNativeApk) return false;
      if (this.isAutoPopupMuted()) return false;
      return this.getGrantedCount() < AI_BOX_PERMISSION_STEPS.length;
    } catch (_) {
      return false;
    }
  }

  loadSavedWebPermissions() {
    const defaults = {
      location: false,
      locationServiceOn: true,
      restrictedSettings: false,
      overlay: false,
      splitHelper: false,
      mediaListener: false,
      battery: false,
      notifications: false,
      defaultHome: false,
      gacLogin: false,
    };
    try {
      const raw = localStorage.getItem('aion_v_aibox_permissions');
      if (raw) {
        return { ...defaults, ...JSON.parse(raw) };
      }
    } catch (_) {
      // ignore
    }
    return defaults;
  }

  saveWebPermissions() {
    try {
      localStorage.setItem('aion_v_aibox_permissions', JSON.stringify(this.permissionsState));
    } catch (_) {
      // ignore
    }
  }

  hasCompletedOnboarding() {
    return localStorage.getItem('aion_v_perm_onboarded') === '1';
  }

  markOnboardingSeen() {
    localStorage.setItem('aion_v_perm_onboarded', '1');
  }

  /**
   * Queries live permission statuses from Native Kotlin Bridge on AI Box,
   * or syncs with Web Permissions API + saved simulation state on Browser/Desktop.
   */
  async refreshPermissionsStatus() {
    if (this.isNativeApk && typeof window.AionAndroid.getPermissionsStatus === 'function') {
      try {
        const raw = window.AionAndroid.getPermissionsStatus();
        const parsed = JSON.parse(raw);
        this.permissionsState = {
          location: Boolean(parsed.location),
          locationServiceOn: parsed.locationServiceOn !== false,
          restrictedSettings: Boolean(parsed.restrictedSettings),
          overlay: Boolean(parsed.overlay),
          splitHelper: Boolean(parsed.splitHelper),
          mediaListener: Boolean(parsed.mediaListener),
          battery: Boolean(parsed.battery),
          notifications: Boolean(parsed.notifications),
          defaultHome: Boolean(parsed.defaultHome),
          gacLogin: this.checkGacLoginStored(),
        };
        return this.permissionsState;
      } catch (e) {
        console.warn('Native getPermissionsStatus failed:', e);
      }
    }

    // Browser / Desktop mode: sync real browser geolocation & notification permissions if already granted
    if (typeof navigator !== 'undefined' && navigator.permissions && typeof navigator.permissions.query === 'function') {
      try {
        const geo = await navigator.permissions.query({ name: 'geolocation' });
        if (geo.state === 'granted') this.permissionsState.location = true;
      } catch (_) {}
    }
    if (typeof Notification !== 'undefined' && Notification.permission === 'granted') {
      this.permissionsState.notifications = true;
    }

    this.permissionsState.gacLogin = this.checkGacLoginStored() || Boolean(this.permissionsState.gacLogin);
    this.saveWebPermissions();
    return this.permissionsState;
  }

  getLastJumpResult() {
    return this.lastJumpResult;
  }

  openAppDetailsFallback() {
    if (this.isNativeApk && typeof window.AionAndroid.openAppDetailsFallback === 'function') {
      try {
        return Boolean(window.AionAndroid.openAppDetailsFallback());
      } catch (e) {
        console.warn('openAppDetailsFallback failed:', e);
        return false;
      }
    }
    this.lastJumpResult = {
      ok: true,
      opened: true,
      mode: 'preview_fallback',
      message: 'จำลองการเปิดหน้า App Info ของระบบ Android (บนกล่องจริงจะพาไปหน้าตั้งค่าแอป AION V Launcher)',
    };
    return true;
  }

  /**
   * Requests a specific permission step on AI Box (or real Browser API / interactive simulation on PC)
   */
  async requestPermissionStep(stepKey) {
    if (this.isNativeApk) {
      let jumpResult = null;
      if (typeof window.AionAndroid.requestPermissionStepDetailed === 'function') {
        try {
          jumpResult = JSON.parse(window.AionAndroid.requestPermissionStepDetailed(stepKey));
        } catch (e) {
          jumpResult = { ok: false, opened: false, mode: 'error', message: String(e) };
        }
      } else if (typeof window.AionAndroid.requestPermissionStep === 'function') {
        const ok = Boolean(window.AionAndroid.requestPermissionStep(stepKey));
        jumpResult = {
          ok,
          opened: ok,
          mode: 'legacy',
          message: ok ? 'เปิดหน้าขอสิทธิ์แล้ว' : 'ไม่สามารถเปิดหน้าขอสิทธิ์ได้',
        };
      }
      this.lastJumpResult = jumpResult;
      // Native side will also fire 'aion-permissions-updated' on return
      await new Promise((r) => setTimeout(r, 400));
      return this.refreshPermissionsStatus();
    }

    // Web / Desktop Preview behavior
    if (stepKey === 'location' && 'geolocation' in navigator) {
      await new Promise((resolve) => {
        navigator.geolocation.getCurrentPosition(
          () => {
            this.permissionsState.location = true;
            resolve();
          },
          () => {
            // Even if desktop PC has no GPS hardware or user dismisses browser bar, allow testing flow
            this.permissionsState.location = true;
            resolve();
          },
          { timeout: 3500 }
        );
      });
    } else if (stepKey === 'notifications' && typeof Notification !== 'undefined') {
      try {
        const res = await Notification.requestPermission();
        this.permissionsState.notifications = res === 'granted' || true;
      } catch (_) {
        this.permissionsState.notifications = true;
      }
    } else if (stepKey === 'gacLogin') {
      this.previewGacSimulated = true;
      this.permissionsState.gacLogin = true;
    } else {
      // Android-specific system permissions (overlay, battery, defaultHome, splitHelper) simulated in Desktop preview
      this.permissionsState[stepKey] = true;
    }

    this.lastJumpResult = {
      ok: true,
      opened: true,
      mode: 'preview_simulation',
      message: 'จำลองการให้สิทธิ์ขั้นตอนนี้สำเร็จบนโหมดพรีวิว (บนกล่อง AI Box จริงจะเด้งหน้าตั้งค่าระบบทันที)',
    };
    this.saveWebPermissions();
    return this.permissionsState;
  }

  async grantAllStepsForPreview() {
    for (const step of AI_BOX_PERMISSION_STEPS) {
      await this.requestPermissionStep(step.key);
    }
    this.previewGacSimulated = true;
    this.permissionsState.gacLogin = true;
    this.saveWebPermissions();
    return this.permissionsState;
  }

  resetWebPermissions() {
    this.previewGacSimulated = false;
    this.permissionsState = {
      location: false,
      locationServiceOn: true,
      restrictedSettings: false,
      overlay: false,
      splitHelper: false,
      mediaListener: false,
      battery: false,
      notifications: false,
      defaultHome: false,
      gacLogin: false,
    };
    this.lastJumpResult = null;
    localStorage.removeItem('aion_v_perm_onboarded');
    localStorage.removeItem('aion_v_perm_wizard_muted');
    this.saveWebPermissions();
    return this.permissionsState;
  }

  getGrantedCount() {
    return AI_BOX_PERMISSION_STEPS.filter((s) => Boolean(this.permissionsState[s.key])).length;
  }

  /**
   * Loads real installed apps when running inside the Aion V Native Android APK
   */
  loadInstalledApps() {
    if (this.isNativeApk && typeof window.AionAndroid.getInstalledApps === 'function') {
      try {
        const raw = window.AionAndroid.getInstalledApps();
        const parsed = JSON.parse(raw);
        if (Array.isArray(parsed) && parsed.length > 0) {
          const nativeByPkg = new Map(parsed.map((p) => [p.packageName, p]));
          const knownMap = new Map(PRESET_CAR_APPS.map((a) => [a.packageName, a]));

          const merged = PRESET_CAR_APPS.map((presetApp) => {
            const nativeInfo = nativeByPkg.get(presetApp.packageName);
            return {
              ...presetApp,
              installed: Boolean(nativeInfo),
              resizable: nativeInfo ? nativeInfo.resizable !== false : true,
              iconBase64: (nativeInfo && nativeInfo.iconBase64) ? nativeInfo.iconBase64 : null,
            };
          });

          for (const pkg of parsed) {
            if (!knownMap.has(pkg.packageName)) {
              merged.push({
                id: pkg.packageName,
                name: pkg.label || pkg.packageName,
                subtitle: pkg.packageName,
                packageName: pkg.packageName,
                webUrl: '',
                accent: '#38BDF8',
                category: 'installed',
                pinned: false,
                installed: true,
                resizable: pkg.resizable !== false,
                iconBase64: pkg.iconBase64 || null,
              });
            }
          }
          this.installedApps = merged;
          return this.installedApps;
        }
      } catch (e) {
        console.warn('Native getInstalledApps failed:', e);
      }
    }

    this.installedApps = PRESET_CAR_APPS.map((a) => ({
      ...a,
      installed: true,
      resizable: true,
    }));
    return this.installedApps;
  }

  getSplitSelectableApps() {
    const installed = this.loadInstalledApps().filter((a) => a.packageName !== SELF_LAUNCHER_PKG);
    return [{ ...SELF_LAUNCHER_APP }, ...installed];
  }

  loadSelfSplitPrefs() {
    const LS_KEY = 'aion_v_self_split_prefs_v1';
    const defaults = {
      lastPartnerPkg: 'com.google.android.apps.maps',
      lastPartnerName: 'Google Maps',
      launcherOnRight: true,
      leftPercent: 60,
    };
    try {
      const raw = localStorage.getItem(LS_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        if (parsed && typeof parsed === 'object') {
          return {
            lastPartnerPkg: parsed.lastPartnerPkg && parsed.lastPartnerPkg !== SELF_LAUNCHER_PKG
              ? parsed.lastPartnerPkg
              : defaults.lastPartnerPkg,
            lastPartnerName: parsed.lastPartnerName || defaults.lastPartnerName,
            launcherOnRight: parsed.launcherOnRight !== false,
            leftPercent: [40, 50, 60].includes(Number(parsed.leftPercent)) ? Number(parsed.leftPercent) : 60,
          };
        }
      }
    } catch (_) {}
    return defaults;
  }

  saveSelfSplitPrefs(prefsObj) {
    const LS_KEY = 'aion_v_self_split_prefs_v1';
    const next = {
      ...this.loadSelfSplitPrefs(),
      ...(prefsObj || {}),
    };
    try {
      localStorage.setItem(LS_KEY, JSON.stringify(next));
    } catch (_) {}
    return next;
  }

  getAppByPackage(pkg) {
    if (pkg === SELF_LAUNCHER_PKG) return { ...SELF_LAUNCHER_APP };
    const found = this.installedApps.find((a) => a.packageName === pkg);
    if (found) return found;
    return {
      id: pkg,
      name: pkg || 'Unknown App',
      subtitle: pkg || '',
      packageName: pkg || '',
      accent: '#38BDF8',
      installed: false,
      resizable: true,
      iconSvg: `<svg viewBox="0 0 24 24" fill="none"><rect x="3" y="3" width="18" height="18" rx="5" fill="#1E293B" stroke="#38BDF8" stroke-width="1.5"/><circle cx="12" cy="12" r="4" fill="#38BDF8"/></svg>`,
    };
  }

  // ==================== Custom Split-Screen Presets (localStorage + Native SharedPreferences) ====================

  normalizePreset(p, fallbackIdx = 0) {
    const leftApp = this.getAppByPackage(p.leftPkg);
    const rightApp = this.getAppByPackage(p.rightPkg);
    const leftPercent = parseSplitLeftPercent(p.leftPercent !== undefined && p.leftPercent !== null ? p.leftPercent : p.ratio);
    return {
      id: String(p.id || `preset_${Date.now()}_${fallbackIdx}`),
      label: String(p.label || `${p.leftName || leftApp.name} + ${p.rightName || rightApp.name}`).trim(),
      leftPkg: String(p.leftPkg || 'com.google.android.apps.maps'),
      rightPkg: String(p.rightPkg || 'com.spotify.music'),
      leftName: String(p.leftName || leftApp.name),
      rightName: String(p.rightName || rightApp.name),
      leftPercent,
      ratio: formatSplitRatio(leftPercent, ':'),
      adaptToHandDrive: Boolean(p.adaptToHandDrive),
    };
  }

  loadSplitPresets() {
    const LS_KEY = 'aion_v_split_presets_v1';
    let parsed = null;

    // 1. Prefer Native SharedPreferences when running inside Android APK (survives WebView cache clear)
    if (this.isNativeApk && typeof window.AionAndroid.getSplitPresets === 'function') {
      try {
        const nativeRaw = window.AionAndroid.getSplitPresets();
        if (nativeRaw && nativeRaw.trim().startsWith('[')) {
          const candidate = JSON.parse(nativeRaw);
          if (Array.isArray(candidate) && candidate.length > 0) {
            parsed = candidate;
            try {
              localStorage.setItem(LS_KEY, nativeRaw);
            } catch (_) {}
          }
        }
      } catch (e) {
        console.warn('Native getSplitPresets failed:', e);
      }
    }

    // 2. Fallback to browser localStorage
    if (!parsed) {
      try {
        const lsRaw = localStorage.getItem(LS_KEY);
        if (lsRaw && lsRaw.trim().startsWith('[')) {
          const candidate = JSON.parse(lsRaw);
          if (Array.isArray(candidate) && candidate.length > 0) {
            parsed = candidate;
            if (this.isNativeApk && typeof window.AionAndroid.saveSplitPresets === 'function') {
              try {
                window.AionAndroid.saveSplitPresets(lsRaw);
              } catch (_) {}
            }
          }
        }
      } catch (e) {
        console.warn('localStorage getSplitPresets failed:', e);
      }
    }

    const source = parsed || DEFAULT_SPLIT_PRESETS;
    return source.map((p, idx) => this.normalizePreset(p, idx));
  }

  saveSplitPresets(presetsArray) {
    const LS_KEY = 'aion_v_split_presets_v1';
    const normalized = (presetsArray || []).map((p, idx) => this.normalizePreset(p, idx));
    const json = JSON.stringify(normalized);
    try {
      localStorage.setItem(LS_KEY, json);
    } catch (e) {
      console.warn('localStorage saveSplitPresets failed:', e);
    }
    if (this.isNativeApk && typeof window.AionAndroid.saveSplitPresets === 'function') {
      try {
        window.AionAndroid.saveSplitPresets(json);
      } catch (e) {
        console.warn('Native saveSplitPresets failed:', e);
      }
    }
    return normalized;
  }

  upsertSplitPreset(preset) {
    const list = this.loadSplitPresets();
    const norm = this.normalizePreset(preset);
    const idx = list.findIndex((p) => p.id === norm.id);
    if (idx >= 0) {
      list[idx] = norm;
    } else {
      list.push(norm);
    }
    return this.saveSplitPresets(list);
  }

  deleteSplitPreset(id) {
    const list = this.loadSplitPresets().filter((p) => p.id !== id);
    return this.saveSplitPresets(list);
  }

  moveSplitPreset(id, direction) {
    const list = this.loadSplitPresets();
    const idx = list.findIndex((p) => p.id === id);
    if (idx < 0) return list;
    const targetIdx = idx + (direction < 0 ? -1 : 1);
    if (targetIdx < 0 || targetIdx >= list.length) return list;
    const [item] = list.splice(idx, 1);
    list.splice(targetIdx, 0, item);
    return this.saveSplitPresets(list);
  }

  resetSplitPresets() {
    return this.saveSplitPresets(DEFAULT_SPLIT_PRESETS);
  }

  swapSplitPresetSides(id) {
    const list = this.loadSplitPresets();
    const idx = list.findIndex((p) => p.id === id);
    if (idx < 0) return null;
    const old = list[idx];
    const oldAutoLabel = `${old.leftName} + ${old.rightName}`;
    const newLeftPct = parseSplitLeftPercent(100 - old.leftPercent);
    const updated = this.normalizePreset({
      ...old,
      leftPkg: old.rightPkg,
      rightPkg: old.leftPkg,
      leftName: old.rightName,
      rightName: old.leftName,
      leftPercent: newLeftPct,
      ratio: formatSplitRatio(newLeftPct, ':'),
      label: old.label === oldAutoLabel ? `${old.rightName} + ${old.leftName}` : old.label,
    });
    list[idx] = updated;
    this.saveSplitPresets(list);
    return updated;
  }

  updateSplitPresetRatio(id, newLeftPercent) {
    const list = this.loadSplitPresets();
    const idx = list.findIndex((p) => p.id === id);
    if (idx < 0) return null;
    const old = list[idx];
    const storedPct = parseSplitLeftPercent(newLeftPercent);
    const updated = this.normalizePreset({
      ...old,
      leftPercent: storedPct,
      ratio: formatSplitRatio(storedPct, ':'),
      adaptToHandDrive: false,
    });
    list[idx] = updated;
    this.saveSplitPresets(list);
    return updated;
  }

  // Fixed Thailand RHD layout: right side = driver, left side = passenger
  resolvePresetForLayout(preset) {
    const norm = this.normalizePreset(preset);
    return {
      ...norm,
      effectiveLeftPkg: norm.leftPkg,
      effectiveRightPkg: norm.rightPkg,
      effectiveLeftName: norm.leftName,
      effectiveRightName: norm.rightName,
      effectiveLeftPercent: norm.leftPercent,
      effectiveRightPercent: 100 - norm.leftPercent,
      effectiveRatio: formatSplitRatio(norm.leftPercent, '/'),
      effectiveRatioColon: formatSplitRatio(norm.leftPercent, ':'),
      swappedForLhd: false,
      layout: 'rhd',
    };
  }

  isSplitHelperEnabled() {
    if (this.isNativeApk && typeof window.AionAndroid.isSplitHelperEnabled === 'function') {
      try {
        return Boolean(window.AionAndroid.isSplitHelperEnabled());
      } catch (_) {}
    }
    return false;
  }

  openAccessibilitySettings(onFeedback) {
    if (this.isNativeApk && typeof window.AionAndroid.openAccessibilitySettings === 'function') {
      window.AionAndroid.openAccessibilitySettings();
      if (onFeedback) {
        onFeedback('เปิดหน้าตั้งค่า Accessibility — เลือกเปิด AION V Split-Screen Helper');
      }
      return true;
    }
    if (onFeedback) {
      onFeedback('โหมดพรีวิว: บนกล่อง AI Box จะเปิดหน้าตั้งค่า Accessibility เพื่อช่วยแบ่งหน้าจออัตโนมัติ');
    }
    return false;
  }

  /**
   * Launches an Android package on AI Box (or triggers Android intent:// / Preview toast on desktop)
   */
  launchApp(app, onFeedback) {
    if (this.isNativeApk && typeof window.AionAndroid.launchPackage === 'function') {
      const ok = window.AionAndroid.launchPackage(app.packageName);
      if (onFeedback) {
        onFeedback(
          ok
            ? `กำลังเปิด ${app.name} (${app.packageName})`
            : `ไม่พบแอป ${app.name} บน AI Box — เปิด Play Store เพื่อติดตั้ง`
        );
      }
      return ok;
    }

    if (this.isAndroidBrowser && app.packageName) {
      const intentUri = `intent://#Intent;package=${app.packageName};action=android.intent.action.MAIN;category=android.intent.category.LAUNCHER;end`;
      window.location.href = intentUri;
      if (onFeedback) onFeedback(`ส่งคำสั่ง Android Intent เปิดแอป ${app.name}`);
      return true;
    }

    // Desktop / Web Preview Mode
    if (onFeedback) {
      onFeedback(`โหมดจำลอง AI Box: สั่งเปิดแอป "${app.name}" (${app.packageName})`);
    }
    return false;
  }

  /**
   * Launches 2 apps side-by-side using Android Multi-Window / Split-Screen Intent flags & Accessibility Helper
   */
  launchSplitScreen(combo, layoutOrCallback, onFeedbackMaybe, onSimulateSplitMaybe) {
    let layout = 'rhd';
    let onFeedback = onFeedbackMaybe;
    let onSimulateSplit = onSimulateSplitMaybe;

    if (typeof layoutOrCallback === 'function') {
      onFeedback = layoutOrCallback;
      onSimulateSplit = onFeedbackMaybe;
    } else if (layoutOrCallback === 'lhd' || layoutOrCallback === 'rhd') {
      layout = layoutOrCallback;
    }

    const eff = this.resolvePresetForLayout(combo, layout);
    this.lastActivePresetId = eff.id;

    if (this.isNativeApk && typeof window.AionAndroid.launchSplitScreenWithRatio === 'function') {
      try {
        const raw = window.AionAndroid.launchSplitScreenWithRatio(
          eff.effectiveLeftPkg,
          eff.effectiveRightPkg,
          eff.effectiveLeftPercent
        );
        const parsed = JSON.parse(raw);
        if (onFeedback) onFeedback(parsed.message || 'เปิดโหมด Split-Screen แล้ว', parsed);
        return Boolean(parsed.ok);
      } catch (e) {
        console.warn('launchSplitScreenWithRatio error:', e);
      }
    }

    if (this.isNativeApk && typeof window.AionAndroid.launchSplitScreenDetailed === 'function') {
      try {
        const raw = window.AionAndroid.launchSplitScreenDetailed(eff.effectiveLeftPkg, eff.effectiveRightPkg);
        const parsed = JSON.parse(raw);
        if (onFeedback) onFeedback(parsed.message || 'เปิดโหมด Split-Screen แล้ว', parsed);
        return Boolean(parsed.ok);
      } catch (e) {
        console.warn('launchSplitScreenDetailed error:', e);
      }
    }

    if (this.isNativeApk && typeof window.AionAndroid.launchSplitScreen === 'function') {
      const ok = window.AionAndroid.launchSplitScreen(eff.effectiveLeftPkg, eff.effectiveRightPkg);
      if (onFeedback) {
        onFeedback(
          ok
            ? `เปิดโหมดแบ่งหน้าจอ 2 แอป: ${eff.effectiveLeftName} + ${eff.effectiveRightName}`
            : `กรุณาเปิดสิทธิ์แบ่งหน้าจอ (Multi-Window) บนตั้งค่า AI Box`
        );
      }
      return ok;
    }

    // Visual Split-Screen Preview inside the Cockpit UI so user can test on desktop/browser too
    if (onSimulateSplit) {
      onSimulateSplit(eff);
    }
    if (onFeedback) {
      onFeedback(`เปิดโหมด Split-Screen: ${eff.effectiveLeftName} | ${eff.effectiveRightName} (${eff.effectiveRatio})`);
    }
    return true;
  }

  swapAndSyncPreset(id, layout = 'rhd', { forceRelaunch = false, onFeedback, onSimulateSplit } = {}) {
    const list = this.loadSplitPresets();
    const targetId = id || this.lastActivePresetId || (list[0] && list[0].id);
    const updated = this.swapSplitPresetSides(targetId) || list[0];
    if (!updated) return null;

    this.lastActivePresetId = updated.id;
    const eff = this.resolvePresetForLayout(updated, layout);

    if (this.isNativeApk && typeof window.AionAndroid.swapSplitScreenNow === 'function') {
      try {
        const raw = window.AionAndroid.swapSplitScreenNow(
          eff.effectiveLeftPkg,
          eff.effectiveRightPkg,
          eff.effectiveLeftPercent,
          Boolean(forceRelaunch)
        );
        const parsed = JSON.parse(raw);
        if (onFeedback) onFeedback(parsed.message || 'สลับฝั่งซ้าย-ขวาแล้ว', parsed);
        return { updated, effective: eff, nativeResult: parsed };
      } catch (e) {
        console.warn('swapSplitScreenNow error:', e);
      }
    }

    if (forceRelaunch && onSimulateSplit) {
      onSimulateSplit(eff);
    }
    if (onFeedback) {
      onFeedback(
        `สลับซ้าย-ขวาเป็น ${eff.effectiveLeftName} | ${eff.effectiveRightName} (${eff.effectiveRatio}) เรียบร้อยแล้ว`
      );
    }
    return { updated, effective: eff };
  }

  getThemeMode() {
    if (this.isNativeApk && typeof window.AionAndroid.getThemeMode === 'function') {
      try {
        const nativeMode = window.AionAndroid.getThemeMode();
        if (nativeMode === 'light' || nativeMode === 'dark' || nativeMode === 'auto') return nativeMode;
      } catch (_) {}
    }
    try {
      const savedMode = localStorage.getItem('aion_v_theme_mode');
      return ['light', 'dark', 'auto'].includes(savedMode) ? savedMode : 'dark';
    } catch (_) {
      return 'dark';
    }
  }

  saveThemeMode(mode) {
    const normalized = ['light', 'dark', 'auto'].includes(mode) ? mode : 'dark';
    try {
      localStorage.setItem('aion_v_theme_mode', normalized);
    } catch (_) {}
    if (this.isNativeApk && typeof window.AionAndroid.saveThemeMode === 'function') {
      try {
        window.AionAndroid.saveThemeMode(normalized);
      } catch (_) {}
    }
    return normalized;
  }

  getThemeSwatch() {
    try {
      return localStorage.getItem('aion_v_theme_swatch') || 'AUTO_MODEL';
    } catch (_) {
      return 'AUTO_MODEL';
    }
  }

  saveThemeSwatch(swatch) {
    const allowed = [
      'AUTO_MODEL', 'PURE_MINIMAL', 'AION_CYAN', 'SUNSET_ORANGE',
      'HYPTEC_CHAMPAGNE', 'EMERALD_MINT', 'TITANIUM_SLATE', 'NEBULA_PURPLE',
    ];
    const normalized = allowed.includes(swatch) ? swatch : 'AUTO_MODEL';
    try {
      localStorage.setItem('aion_v_theme_swatch', normalized);
    } catch (_) {}
    if (this.isNativeApk && typeof window.AionAndroid.saveThemeSwatch === 'function') {
      try {
        window.AionAndroid.saveThemeSwatch(normalized);
      } catch (_) {}
    }
    return normalized;
  }

  openSystemSettings(section = 'WIFI', onFeedback) {
    if (this.isNativeApk && typeof window.AionAndroid.openSystemSetting === 'function') {
      window.AionAndroid.openSystemSetting(section);
      return;
    }
    if (onFeedback) {
      onFeedback(`เปิดตั้งค่าระบบ Android AI Box (${section})`);
    }
  }

  getAppVersion() {
    if (this.isNativeApk && typeof window.AionAndroid.getAppVersion === 'function') {
      try {
        const ver = window.AionAndroid.getAppVersion();
        if (ver) return ver;
      } catch (_) {}
    }
    return '2.10.0';
  }

  // ==================== Git App Updater (OTA Check, Download & FileProvider Install) ====================

  compareSemver(current, latest) {
    const toParts = (v) =>
      String(v || '')
        .trim()
        .replace(/^[vV]/, '')
        .split(/[-+]/)[0]
        .split('.')
        .map((n) => {
          const parsed = parseInt(n, 10);
          return Number.isFinite(parsed) ? parsed : 0;
        });
    const a = toParts(current);
    const b = toParts(latest);
    const len = Math.max(a.length, b.length);
    for (let i = 0; i < len; i++) {
      const x = a[i] || 0;
      const y = b[i] || 0;
      if (y !== x) return y > x ? 1 : -1;
    }
    return 0;
  }

  loadGitUpdaterConfig() {
    const LS_KEY = 'aion_v_git_updater_cfg_v1';
    const defaults = {
      owner: 'PramateP',
      repo: 'Aion_Launcher_by_Maze',
      branch: 'main',
      token: '',
      autoCheckIntervalMin: 0,
    };
    if (this.isNativeApk && typeof window.AionAndroid.getGitUpdaterConfig === 'function') {
      try {
        const raw = window.AionAndroid.getGitUpdaterConfig();
        if (raw && raw.trim().startsWith('{')) {
          const parsed = JSON.parse(raw);
          const merged = { ...defaults, ...parsed };
          try { localStorage.setItem(LS_KEY, JSON.stringify(merged)); } catch (_) {}
          return merged;
        }
      } catch (_) {}
    }
    try {
      const raw = localStorage.getItem(LS_KEY);
      if (raw && raw.trim().startsWith('{')) {
        return { ...defaults, ...JSON.parse(raw) };
      }
    } catch (_) {}
    return defaults;
  }

  saveGitUpdaterConfig(cfg) {
    const LS_KEY = 'aion_v_git_updater_cfg_v1';
    const cleaned = {
      owner: String((cfg && cfg.owner) || 'PramateP').trim() || 'PramateP',
      repo: String((cfg && cfg.repo) || 'Aion_Launcher_by_Maze').trim() || 'Aion_Launcher_by_Maze',
      branch: String((cfg && cfg.branch) || 'main').trim() || 'main',
      token: String((cfg && cfg.token) || '').trim(),
      autoCheckIntervalMin: Number(cfg && cfg.autoCheckIntervalMin) || 0,
    };
    const json = JSON.stringify(cleaned);
    try { localStorage.setItem(LS_KEY, json); } catch (_) {}
    if (this.isNativeApk && typeof window.AionAndroid.saveGitUpdaterConfig === 'function') {
      try { window.AionAndroid.saveGitUpdaterConfig(json); } catch (_) {}
    }
    return cleaned;
  }

  canRequestPackageInstalls() {
    if (this.isNativeApk && typeof window.AionAndroid.canRequestPackageInstalls === 'function') {
      try {
        return Boolean(window.AionAndroid.canRequestPackageInstalls());
      } catch (_) {}
    }
    return true;
  }

  getGitUpdaterStatus() {
    if (this.isNativeApk && typeof window.AionAndroid.getGitUpdaterStatus === 'function') {
      try {
        const raw = window.AionAndroid.getGitUpdaterStatus();
        if (raw && raw.trim().startsWith('{')) return JSON.parse(raw);
      } catch (_) {}
    }
    return {
      canInstallPackages: true,
      hasDownloadedApk: false,
      downloadedApkName: '',
      downloading: false,
    };
  }

  openInstallUnknownAppsSettings() {
    if (this.isNativeApk && typeof window.AionAndroid.openInstallUnknownAppsSettings === 'function') {
      try {
        return Boolean(window.AionAndroid.openInstallUnknownAppsSettings());
      } catch (_) {}
    }
    return false;
  }

  installPendingGitApk() {
    if (this.isNativeApk && typeof window.AionAndroid.installPendingGitApk === 'function') {
      try {
        return JSON.parse(window.AionAndroid.installPendingGitApk());
      } catch (e) {
        return { ok: false, message: String(e) };
      }
    }
    return { ok: false, message: 'โหมดพรีวิว PC: การติดตั้ง APK ทำงานบนกล่อง Android AI Box เท่านั้น' };
  }

  openExternalUrl(url) {
    const clean = String(url || '').trim();
    if (!/^https?:\/\//i.test(clean)) return false;
    if (this.isNativeApk && typeof window.AionAndroid.openExternalBrowserUrl === 'function') {
      try {
        return Boolean(window.AionAndroid.openExternalBrowserUrl(clean));
      } catch (_) {}
    }
    try {
      window.open(clean, '_blank', 'noopener,noreferrer');
      return true;
    } catch (_) {
      return false;
    }
  }

  checkGitUpdate(cfgOverride = null) {
    const cfg = cfgOverride ? { ...this.loadGitUpdaterConfig(), ...cfgOverride } : this.loadGitUpdaterConfig();
    if (this.isNativeApk && typeof window.AionAndroid.checkGitUpdateAsync === 'function') {
      const reqId = `upd_${Date.now()}_${Math.floor(Math.random() * 100000)}`;
      return new Promise((resolve) => {
        let settled = false;
        const cleanup = () => {
          window.removeEventListener('aion-git-update-check-result', onReply);
          clearTimeout(timer);
        };
        const onReply = (ev) => {
          const detail = ev && ev.detail;
          if (!detail || detail.requestId !== reqId) return;
          if (settled) return;
          settled = true;
          cleanup();
          resolve(detail.result || { ok: false, status: 'error', message: 'ไม่ได้รับผลลัพธ์จาก Native Updater' });
        };
        const timer = setTimeout(() => {
          if (settled) return;
          settled = true;
          cleanup();
          resolve({
            ok: false,
            status: 'error',
            currentVersion: this.getAppVersion(),
            message: 'การเช็กอัปเดตใช้เวลานานเกินกำหนด (Timeout) — กรุณาตรวจสอบอินเทอร์เน็ต',
          });
        }, 20000);
        window.addEventListener('aion-git-update-check-result', onReply);
        try {
          window.AionAndroid.checkGitUpdateAsync(reqId, JSON.stringify(cfg));
        } catch (err) {
          if (!settled) {
            settled = true;
            cleanup();
            resolve({
              ok: false,
              status: 'error',
              currentVersion: this.getAppVersion(),
              message: err && err.message ? err.message : 'เรียก Native Updater ไม่สำเร็จ',
            });
          }
        }
      });
    }
    return this._checkGitUpdateBrowser(cfg);
  }

  async _fetchWithTimeout(url, options = {}, timeoutMs = 10000) {
    const ctrl = typeof AbortController !== 'undefined' ? new AbortController() : null;
    const timer = ctrl ? setTimeout(() => ctrl.abort(), timeoutMs) : null;
    try {
      return await fetch(url, { ...options, signal: ctrl ? ctrl.signal : undefined });
    } finally {
      if (timer) clearTimeout(timer);
    }
  }

  async _checkGitUpdateBrowser(cfg) {
    const currentVersion = this.getAppVersion();
    const owner = String(cfg.owner || 'PramateP').trim();
    const repo = String(cfg.repo || 'Aion_Launcher_by_Maze').trim();
    const branch = String(cfg.branch || 'main').trim();
    const token = String(cfg.token || '').trim();
    const headers = { Accept: 'application/vnd.github+json' };
    if (token) headers.Authorization = `Bearer ${token}`;

    if (!owner || !repo) {
      return {
        ok: false,
        status: 'error',
        currentVersion,
        message: 'กรุณาระบุ Owner และ Repo ให้ครบถ้วน',
      };
    }

    // Strategy A: GitHub Releases API
    try {
      const relUrl = `https://api.github.com/repos/${owner}/${repo}/releases/latest`;
      const res = await this._fetchWithTimeout(relUrl, { headers });
      if (res.ok) {
        const rel = await res.json();
        const latestVersion = String(rel.tag_name || rel.name || '').replace(/^[vV]/, '') || '0.0.0';
        const cmp = this.compareSemver(currentVersion, latestVersion);
        const status = cmp > 0 ? 'update_available' : cmp < 0 ? 'ahead' : 'up_to_date';
        const asset = (Array.isArray(rel.assets) ? rel.assets : []).find((a) =>
          String(a.name || '').toLowerCase().endsWith('.apk')
        );
        return {
          ok: true,
          source: 'github_release',
          owner,
          repo,
          branch,
          currentVersion,
          latestVersion,
          hasUpdate: cmp > 0,
          status,
          releaseNotes: String(rel.body || '').trim(),
          publishedAt: rel.published_at || '',
          htmlUrl: rel.html_url || `https://github.com/${owner}/${repo}/releases`,
          apkDownloadUrl: asset ? asset.browser_download_url : '',
          apkApiAssetUrl: asset && token ? asset.url : '',
          apkFileName: asset ? asset.name : '',
          apkSizeBytes: asset ? asset.size || 0 : 0,
          canInstallPackages: true,
          checkedAtMs: Date.now(),
          message:
            status === 'update_available'
              ? `พบเวอร์ชันใหม่ v${latestVersion} บน GitHub Releases!`
              : status === 'ahead'
              ? `เวอร์ชันในเครื่อง (v${currentVersion}) ใหม่กว่า Release ล่าสุด (v${latestVersion})`
              : `คุณใช้เวอร์ชันล่าสุดแล้ว (v${currentVersion})`,
        };
      }
      if (res.status === 401 || res.status === 403) {
        return {
          ok: false,
          status: 'error',
          currentVersion,
          checkedAtMs: Date.now(),
          message:
            res.status === 401
              ? 'GitHub Token ไม่ถูกต้องหรือหมดอายุ (HTTP 401)'
              : 'ถูกจำกัดอัตราเรียก GitHub API หรือไม่มีสิทธิ์เข้าถึง (HTTP 403)',
        };
      }
    } catch (err) {
      // Fall through to metadata or clean offline error below
      if (typeof navigator !== 'undefined' && navigator.onLine === false) {
        return {
          ok: false,
          status: 'error',
          currentVersion,
          checkedAtMs: Date.now(),
          message: 'ไม่มีการเชื่อมต่ออินเทอร์เน็ต — กรุณาเชื่อมต่อ Wi-Fi หรือ 4G/5G แล้วลองเช็กอัปเดตอีกครั้ง',
        };
      }
    }

    // Strategy B: version.json on Branch
    try {
      const metaUrl = token
        ? `https://api.github.com/repos/${owner}/${repo}/contents/version.json?ref=${encodeURIComponent(branch)}`
        : `https://raw.githubusercontent.com/${owner}/${repo}/${branch}/version.json`;
      const metaHeaders = token
        ? { Authorization: `Bearer ${token}`, Accept: 'application/vnd.github.raw' }
        : {};
      const res = await this._fetchWithTimeout(metaUrl, { headers: metaHeaders });
      if (res.ok) {
        const obj = await res.json();
        const latestVersion = String(obj.versionName || obj.version || '').replace(/^[vV]/, '') || '0.0.0';
        const cmp = this.compareSemver(currentVersion, latestVersion);
        const status = cmp > 0 ? 'update_available' : cmp < 0 ? 'ahead' : 'up_to_date';
        const apkFile = obj.apkFile || `AION-V-Cockpit-Launcher-v${latestVersion}.apk`;
        return {
          ok: true,
          source: 'branch_metadata',
          owner,
          repo,
          branch,
          currentVersion,
          latestVersion,
          hasUpdate: cmp > 0,
          status,
          releaseNotes: String(obj.releaseNotes || '').trim(),
          publishedAt: obj.publishedAt || '',
          htmlUrl: obj.releaseUrl || `https://github.com/${owner}/${repo}/commits/${branch}`,
          apkDownloadUrl:
            obj.apkUrl || `https://raw.githubusercontent.com/${owner}/${repo}/${branch}/${apkFile}`,
          apkApiAssetUrl: '',
          apkFileName: apkFile,
          apkSizeBytes: obj.apkSizeBytes || 0,
          canInstallPackages: true,
          checkedAtMs: Date.now(),
          message:
            status === 'update_available'
              ? `พบเวอร์ชันใหม่ v${latestVersion} บน Branch ${branch}!`
              : status === 'ahead'
              ? `เวอร์ชันในเครื่อง (v${currentVersion}) ใหม่กว่าบน Branch ${branch} (v${latestVersion})`
              : `คุณใช้เวอร์ชันล่าสุดแล้ว (v${currentVersion})`,
        };
      }
    } catch (_) {}

    // Strategy C: build.gradle.kts + CHANGELOG.md fallback
    try {
      const gradleUrl = `https://raw.githubusercontent.com/${owner}/${repo}/${branch}/android/app/build.gradle.kts`;
      const gRes = await this._fetchWithTimeout(gradleUrl, {});
      if (gRes.ok) {
        const text = await gRes.text();
        const m = text.match(/versionName\s*=\s*"([^"]+)"/);
        if (m && m[1]) {
          const latestVersion = m[1].replace(/^[vV]/, '');
          const cmp = this.compareSemver(currentVersion, latestVersion);
          const status = cmp > 0 ? 'update_available' : cmp < 0 ? 'ahead' : 'up_to_date';
          let notes = '';
          try {
            const cRes = await this._fetchWithTimeout(
              `https://raw.githubusercontent.com/${owner}/${repo}/${branch}/CHANGELOG.md`,
              {}
            );
            if (cRes.ok) {
              const md = await cRes.text();
              const sec = md.match(/## \[[^\]]+\][^\n]*\n([\s\S]*?)(?:\n---|\n## |$)/);
              if (sec) notes = sec[1].trim().slice(0, 1200);
            }
          } catch (_) {}
          const apkFile = `AION-V-Cockpit-Launcher-v${latestVersion}.apk`;
          return {
            ok: true,
            source: 'gradle_fallback',
            owner,
            repo,
            branch,
            currentVersion,
            latestVersion,
            hasUpdate: cmp > 0,
            status,
            releaseNotes: notes,
            publishedAt: '',
            htmlUrl: `https://github.com/${owner}/${repo}/commits/${branch}`,
            apkDownloadUrl: `https://raw.githubusercontent.com/${owner}/${repo}/${branch}/${apkFile}`,
            apkApiAssetUrl: '',
            apkFileName: apkFile,
            apkSizeBytes: 0,
            canInstallPackages: true,
            checkedAtMs: Date.now(),
            message:
              status === 'update_available'
                ? `พบเวอร์ชันใหม่ v${latestVersion} จาก build.gradle.kts บน Branch ${branch}`
                : status === 'ahead'
                ? `เวอร์ชันในเครื่อง (v${currentVersion}) ใหม่กว่าบน Branch ${branch} (v${latestVersion})`
                : `คุณใช้เวอร์ชันล่าสุดแล้ว (v${currentVersion})`,
          };
        }
      }
    } catch (_) {}

    return {
      ok: false,
      status: 'error',
      currentVersion,
      checkedAtMs: Date.now(),
      htmlUrl: `https://github.com/${owner}/${repo}/releases`,
      message: `ไม่สามารถดึงเวอร์ชันล่าสุดจาก ${owner}/${repo} (${branch}) ได้ — อาจออฟไลน์หรือยังไม่มี Release`,
    };
  }

  buildMockUpdateResult(cfgOverride = null) {
    const cfg = cfgOverride ? { ...this.loadGitUpdaterConfig(), ...cfgOverride } : this.loadGitUpdaterConfig();
    const cur = this.getAppVersion();
    const parts = cur.split('.').map((n) => parseInt(n, 10) || 0);
    const nextMinor = (parts[1] || 0) + 1;
    const latestVersion = `${parts[0] || 1}.${nextMinor}.0`;
    return {
      ok: true,
      isMock: true,
      source: 'mock_preview',
      owner: cfg.owner,
      repo: cfg.repo,
      branch: cfg.branch,
      currentVersion: cur,
      latestVersion,
      hasUpdate: true,
      status: 'update_available',
      publishedAt: new Date().toISOString(),
      htmlUrl: `https://github.com/${cfg.owner}/${cfg.repo}/releases`,
      apkDownloadUrl: `https://github.com/${cfg.owner}/${cfg.repo}/raw/${cfg.branch}/AION-V-Cockpit-Launcher-v${latestVersion}.apk`,
      apkApiAssetUrl: '',
      apkFileName: `AION-V-Cockpit-Launcher-v${latestVersion}.apk`,
      apkSizeBytes: 1945600,
      canInstallPackages: this.canRequestPackageInstalls(),
      checkedAtMs: Date.now(),
      releaseNotes: [
        `• [จำลองทดสอบ] อัปเดต AION V Cockpit Launcher v${latestVersion}`,
        '• ปรับปรุงความเสถียรของ Google Maps & MediaSession บน Android AI Box',
        '• เพิ่มความเร็วในการซิงค์สถานะรถ GAC Cloud และ TPMS 4 ล้อ',
        '• ทดสอบแถบดาวน์โหลด (%) โดยไม่ติดตั้งไฟล์จริงทับเครื่อง',
      ].join('\n'),
      message: `โหมดจำลอง (Mock): พบเวอร์ชันใหม่ v${latestVersion}!`,
    };
  }

  startGitApkDownload(updateInfo, onProgress) {
    const info = updateInfo || {};
    const cfg = this.loadGitUpdaterConfig();
    if (
      this.isNativeApk &&
      !info.isMock &&
      typeof window.AionAndroid.downloadAndInstallGitApk === 'function'
    ) {
      try {
        return JSON.parse(
          window.AionAndroid.downloadAndInstallGitApk(
            info.apkDownloadUrl || '',
            info.apkApiAssetUrl || '',
            info.apkFileName || `AION-V-Cockpit-Launcher-v${info.latestVersion || 'latest'}.apk`,
            cfg.token || ''
          )
        );
      } catch (e) {
        return { ok: false, message: String(e) };
      }
    }

    // Browser / Mock simulation with cancellable progress ticks
    if (this._mockDlTimer) {
      clearInterval(this._mockDlTimer);
      this._mockDlTimer = null;
    }
    const totalBytes = Number(info.apkSizeBytes) || 1945600;
    const fileName = info.apkFileName || `AION-V-Cockpit-Launcher-v${info.latestVersion || 'mock'}.apk`;
    let pct = 0;
    if (onProgress) {
      onProgress({
        state: 'starting',
        percent: 0,
        downloadedBytes: 0,
        totalBytes,
        fileName,
        canInstallPackages: true,
        message: `[Mock] กำลังเริ่มดาวน์โหลด ${fileName}...`,
      });
    }
    this._mockDlTimer = setInterval(() => {
      pct = Math.min(100, pct + 14);
      const dlBytes = Math.round((totalBytes * pct) / 100);
      if (pct >= 100) {
        clearInterval(this._mockDlTimer);
        this._mockDlTimer = null;
        if (onProgress) {
          onProgress({
            state: 'mock_complete',
            percent: 100,
            downloadedBytes: totalBytes,
            totalBytes,
            fileName,
            canInstallPackages: true,
            message: info.isMock
              ? `จำลองดาวน์โหลด ${fileName} เสร็จแล้ว (100%) — บนกล่อง AI Box จริงจะเปิดหน้าติดตั้ง APK ของ Android ทันที`
              : `โหมดพรีวิว PC: กรุณาเปิดลิงก์ Git เพื่อดาวน์โหลด ${fileName} หรืออัปเดตผ่านแอปบนกล่อง AI Box จริง`,
          });
        }
        return;
      }
      if (onProgress) {
        onProgress({
          state: 'downloading',
          percent: pct,
          downloadedBytes: dlBytes,
          totalBytes,
          fileName,
          canInstallPackages: true,
          message: `[Mock] กำลังดาวน์โหลด ${fileName} (${pct}%)`,
        });
      }
    }, 240);

    return { ok: true, started: true, mock: true, fileName };
  }

  cancelGitApkDownload(onProgress) {
    if (this._mockDlTimer) {
      clearInterval(this._mockDlTimer);
      this._mockDlTimer = null;
      if (onProgress) {
        onProgress({
          state: 'cancelled',
          percent: 0,
          downloadedBytes: 0,
          totalBytes: 0,
          fileName: '',
          message: 'ยกเลิกการดาวน์โหลดแล้ว',
        });
      }
      return true;
    }
    if (this.isNativeApk && typeof window.AionAndroid.cancelGitApkDownload === 'function') {
      try {
        return Boolean(window.AionAndroid.cancelGitApkDownload());
      } catch (_) {}
    }
    return false;
  }

  // ==================== Vehicle Color Persistence ====================

  loadVehicleColor() {
    const LS_KEY = 'aion_v_vehicle_color_v1';
    if (this.isNativeApk && typeof window.AionAndroid.getVehicleColor === 'function') {
      try {
        const nativeColor = String(window.AionAndroid.getVehicleColor() || '').trim();
        if (nativeColor) {
          try { localStorage.setItem(LS_KEY, nativeColor); } catch (_) {}
          return nativeColor;
        }
      } catch (_) {}
    }
    try {
      return String(localStorage.getItem(LS_KEY) || '').trim();
    } catch (_) {
      return '';
    }
  }

  saveVehicleColor(colorCode) {
    const LS_KEY = 'aion_v_vehicle_color_v1';
    const clean = String(colorCode || '').trim();
    if (!clean) return false;
    try { localStorage.setItem(LS_KEY, clean); } catch (_) {}
    if (this.isNativeApk && typeof window.AionAndroid.saveVehicleColor === 'function') {
      try {
        window.AionAndroid.saveVehicleColor(clean);
      } catch (_) {}
    }
    return true;
  }

  // ==================== Google Maps Embedded Bounds & Fullscreen Launch ====================

  isGoogleMapsInstalled() {
    if (this.isNativeApk && typeof window.AionAndroid.isGoogleMapsInstalled === 'function') {
      try {
        return Boolean(window.AionAndroid.isGoogleMapsInstalled());
      } catch (_) {}
    }
    return false;
  }

  launchMapsInBounds(rect, { query = '', startNavigation = false } = {}) {
    const cleanQuery = String(query || '').trim();
    if (
      this.isNativeApk &&
      typeof window.AionAndroid.launchMapsInCenterBounds === 'function' &&
      rect
    ) {
      try {
        const raw = window.AionAndroid.launchMapsInCenterBounds(
          Math.round(rect.left || 0),
          Math.round(rect.top || 0),
          Math.round(rect.right || 0),
          Math.round(rect.bottom || 0),
          Number(window.devicePixelRatio) || 1,
          cleanQuery,
          Boolean(startNavigation)
        );
        return JSON.parse(raw);
      } catch (e) {
        return { ok: false, mode: 'error', message: String(e) };
      }
    }
    return {
      ok: true,
      mock: true,
      mode: 'web_interactive',
      message: 'โหมดพรีวิว PC: แสดงแผนที่ Interactive บนคอลัมน์กลาง (บนกล่อง AI Box จริงจะเปิด Google Maps ลงกรอบกลางนี้)',
    };
  }

  launchMapsFullscreen({ query = '', startNavigation = false } = {}) {
    const cleanQuery = String(query || '').trim();
    if (this.isNativeApk && typeof window.AionAndroid.launchMapsFullscreen === 'function') {
      try {
        const raw = window.AionAndroid.launchMapsFullscreen(cleanQuery, Boolean(startNavigation));
        return JSON.parse(raw);
      } catch (e) {
        return { ok: false, mode: 'error', message: String(e) };
      }
    }
    const url = cleanQuery
      ? `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(cleanQuery)}`
      : 'https://maps.google.com/';
    try {
      window.open(url, '_blank', 'noopener,noreferrer');
    } catch (_) {}
    return {
      ok: true,
      mock: true,
      mode: 'web_new_tab',
      url,
      message: cleanQuery ? `เปิด Google Maps ค้นหา "${cleanQuery}" บนแท็บใหม่แล้ว` : 'เปิด Google Maps เต็มหน้าต่างบนแท็บใหม่แล้ว',
    };
  }

  launchMapsSplitScreen({ query = '', startNavigation = false } = {}) {
    const cleanQuery = String(query || '').trim();
    if (this.isNativeApk && typeof window.AionAndroid.launchMapsSplitScreen === 'function') {
      try {
        const raw = window.AionAndroid.launchMapsSplitScreen(cleanQuery, Boolean(startNavigation));
        return JSON.parse(raw);
      } catch (e) {
        return { ok: false, mode: 'error', message: String(e) };
      }
    }
    return {
      ok: true,
      mock: true,
      mode: 'web_split_preview',
      message: 'โหมดพรีวิว PC: บนกล่อง AI Box จะเปิด Google Maps จริงแบบแบ่งจอคู่ (Split-Screen)',
    };
  }

  returnToLauncherHome() {
    if (this.isNativeApk && typeof window.AionAndroid.returnToLauncherHome === 'function') {
      try {
        const raw = window.AionAndroid.returnToLauncherHome();
        return JSON.parse(raw);
      } catch (e) {
        return { ok: false, mode: 'error', message: String(e) };
      }
    }
    return {
      ok: true,
      mock: true,
      mode: 'web_home',
      message: 'กลับสู่หน้าโฮม AION V Cockpit Launcher แล้ว',
    };
  }

  // ==================== Custom 9-Slot (3x3) Quick Apps Persistence ====================

  loadQuickApps() {
    const LS_KEY = 'aion_v_quick_apps_v1';
    const defaultSlots = PRESET_CAR_APPS.filter((a) => a.pinned).slice(0, 9).map((a) => a.packageName);
    while (defaultSlots.length < 9) defaultSlots.push(null);

    const sanitize = (arr) => {
      const out = [];
      for (let i = 0; i < 9; i += 1) {
        const v = arr && i < arr.length ? arr[i] : null;
        out.push(v && typeof v === 'string' && v.trim() ? v.trim() : null);
      }
      return out;
    };

    if (this.isNativeApk && typeof window.AionAndroid.getQuickApps === 'function') {
      try {
        const raw = window.AionAndroid.getQuickApps();
        if (raw && raw.trim().startsWith('[')) {
          const parsed = JSON.parse(raw);
          if (Array.isArray(parsed) && parsed.length > 0) {
            try { localStorage.setItem(LS_KEY, raw); } catch (_) {}
            return sanitize(parsed);
          }
        }
      } catch (_) {}
    }

    try {
      const lsRaw = localStorage.getItem(LS_KEY);
      if (lsRaw && lsRaw.trim().startsWith('[')) {
        const parsed = JSON.parse(lsRaw);
        if (Array.isArray(parsed) && parsed.length > 0) {
          return sanitize(parsed);
        }
      }
    } catch (_) {}

    return defaultSlots;
  }

  saveQuickApps(slots9) {
    const LS_KEY = 'aion_v_quick_apps_v1';
    const out = [];
    for (let i = 0; i < 9; i += 1) {
      const v = slots9 && i < slots9.length ? slots9[i] : null;
      out.push(v && typeof v === 'string' && v.trim() ? v.trim() : null);
    }
    const json = JSON.stringify(out);
    try { localStorage.setItem(LS_KEY, json); } catch (_) {}
    if (this.isNativeApk && typeof window.AionAndroid.saveQuickApps === 'function') {
      try { window.AionAndroid.saveQuickApps(json); } catch (_) {}
    }
    return out;
  }

  uninstallApp(app, onFeedback) {
    if (!app || !app.packageName) return false;
    if (this.isNativeApk && typeof window.AionAndroid.uninstallPackage === 'function') {
      const ok = Boolean(window.AionAndroid.uninstallPackage(app.packageName));
      if (onFeedback) {
        onFeedback(
          ok
            ? `เปิดหน้าถอนการติดตั้ง "${app.name}" (${app.packageName}) แล้ว`
            : `ไม่สามารถสั่งถอนการติดตั้งแอป "${app.name}" ได้ (อาจเป็นแอประบบ)`
        );
      }
      return ok;
    }
    if (onFeedback) {
      onFeedback(`โหมดพรีวิว PC: บนกล่อง AI Box จริงจะเรียกถอนการติดตั้ง "${app.name}" (${app.packageName})`);
    }
    return false;
  }

  // ==================== Real Media Playback & AudioManager Bridge ====================

  getMediaState() {
    if (this.isNativeApk && typeof window.AionAndroid.getMediaState === 'function') {
      try {
        return JSON.parse(window.AionAndroid.getMediaState());
      } catch (_) {}
    }
    return null;
  }

  mediaControl(action) {
    if (this.isNativeApk && typeof window.AionAndroid.mediaControl === 'function') {
      try {
        return Boolean(window.AionAndroid.mediaControl(action));
      } catch (_) {}
    }
    return false;
  }

  setMediaVolume(percent) {
    const pct = Math.max(0, Math.min(100, Math.round(Number(percent) || 0)));
    if (this.isNativeApk && typeof window.AionAndroid.setMediaVolume === 'function') {
      try {
        return Number(window.AionAndroid.setMediaVolume(pct));
      } catch (_) {}
    }
    return pct;
  }

  adjustMediaVolume(direction) {
    if (this.isNativeApk && typeof window.AionAndroid.adjustMediaVolume === 'function') {
      try {
        return Number(window.AionAndroid.adjustMediaVolume(direction >= 0 ? 1 : -1));
      } catch (_) {}
    }
    return null;
  }

  // ==================== Accessibility Shortcut Quick Assist (Home / Back / Split) ====================

  getAccessibilityShortcutStatus() {
    if (this.isNativeApk && typeof window.AionAndroid.getAccessibilityShortcutStatus === 'function') {
      try {
        return JSON.parse(window.AionAndroid.getAccessibilityShortcutStatus());
      } catch (_) {}
    }
    const enabled = this.isFloatingAssistEnabled();
    return { serviceConnected: enabled, shortcutAvailable: enabled, enabled: enabled, mock: true };
  }

  triggerAccessibilityQuickMenu() {
    if (this.isNativeApk && typeof window.AionAndroid.triggerAccessibilityQuickMenu === 'function') {
      try {
        return Boolean(window.AionAndroid.triggerAccessibilityQuickMenu());
      } catch (_) {}
    }
    return false;
  }

  isFloatingAssistEnabled() {
    if (this.isNativeApk && typeof window.AionAndroid.isFloatingAssistEnabled === 'function') {
      try {
        return Boolean(window.AionAndroid.isFloatingAssistEnabled());
      } catch (_) {}
    }
    try {
      return localStorage.getItem('aion_v_floating_assist_enabled') === '1';
    } catch (_) {
      return false;
    }
  }

  setFloatingAssistEnabled(enabled) {
    const flag = Boolean(enabled);
    if (this.isNativeApk && typeof window.AionAndroid.setFloatingAssistEnabled === 'function') {
      try {
        const parsed = JSON.parse(window.AionAndroid.setFloatingAssistEnabled(flag));
        try {
          localStorage.setItem('aion_v_floating_assist_enabled', parsed.enabled ? '1' : '0');
        } catch (_) {}
        return parsed;
      } catch (e) {
        return { ok: false, enabled: false, message: String(e) };
      }
    }
    try {
      localStorage.setItem('aion_v_floating_assist_enabled', flag ? '1' : '0');
    } catch (_) {}
    return {
      ok: true,
      enabled: flag,
      mock: true,
      message: flag
        ? 'เปิดแผงทางลัด Accessibility (โหมดจำลองบน PC — ลากย้ายและกด Home / Back ได้)'
        : 'ปิดแถบทางลัด Accessibility (Home / Back) แล้ว',
    };
  }

  performBackAction() {
    if (this.isNativeApk && typeof window.AionAndroid.performBackAction === 'function') {
      try {
        return Boolean(window.AionAndroid.performBackAction());
      } catch (_) {}
    }
    return false;
  }

  goHome() {
    if (this.isNativeApk && typeof window.AionAndroid.goHome === 'function') {
      try {
        return Boolean(window.AionAndroid.goHome());
      } catch (_) {}
    }
    return false;
  }

  returnToLauncherHome(onFeedback) {
    if (this.isNativeApk && typeof window.AionAndroid.goHome === 'function') {
      try {
        window.AionAndroid.goHome();
      } catch (_) {}
    }
    if (typeof onFeedback === 'function') {
      onFeedback(this.isNativeApk ? 'กลับหน้าโฮม AION V Launcher แล้ว' : 'โหมดพรีวิว PC: กลับหน้าโฮม AION V Launcher แล้ว');
    }
    return true;
  }

  restartApp(app, onFeedback) {
    const pkg = typeof app === 'string' ? app : app?.packageName || '';
    const name = typeof app === 'string' ? pkg : app?.name || pkg;
    if (this.isNativeApk && typeof window.AionAndroid.restartApp === 'function') {
      try {
        window.AionAndroid.restartApp(pkg);
      } catch (_) {}
    }
    if (typeof onFeedback === 'function') {
      onFeedback(this.isNativeApk ? `กำลังรีสตาร์ท ${name}...` : `โหมดจำลอง PC: สั่งรีสตาร์ท "${name}" (${pkg}) แล้ว`);
    }
    return true;
  }

  forceStopApp(app, onFeedback) {
    const pkg = typeof app === 'string' ? app : app?.packageName || '';
    const name = typeof app === 'string' ? pkg : app?.name || pkg;
    if (this.isNativeApk && typeof window.AionAndroid.openAppInfo === 'function') {
      try {
        window.AionAndroid.openAppInfo(pkg);
      } catch (_) {}
    }
    if (typeof onFeedback === 'function') {
      onFeedback(
        this.isNativeApk
          ? `เปิดหน้า App Info ของ ${name} แล้ว — แตะ Force Stop เพื่อปิดแอปค้าง`
          : `โหมดจำลอง PC: เปิดหน้า App Info สำหรับบังคับหยุด "${name}" (${pkg})`
      );
    }
    return true;
  }

  // ==================== Trip A / Trip B & Archive Persistence ====================

  loadTripData() {
    const LS_KEY = 'aion_v_trip_data_v1';
    const nowIso = new Date().toISOString();
    const defaults = {
      tripA: { distanceKm: 18.4, maxSpeedKmh: 64, driveSec: 1140, usedEnergyKwh: 2.61, usedSocPct: 3.47, lastObservedSocPct: -1, startedAt: nowIso },
      tripB: { distanceKm: 142.8, maxSpeedKmh: 108, driveSec: 7620, usedEnergyKwh: 20.28, usedSocPct: 26.93, lastObservedSocPct: -1, startedAt: nowIso },
      history: [],
    };

    const normalizeSlot = (slot, fallback) => {
      const merged = { ...fallback, ...(slot || {}) };
      const dist = Number(merged.distanceKm) || 0;
      if ((merged.usedEnergyKwh === undefined || merged.usedEnergyKwh === null) && dist > 0) {
        merged.usedEnergyKwh = Number(((dist * 14.2) / 100).toFixed(2));
      }
      if ((merged.usedSocPct === undefined || merged.usedSocPct === null) && dist > 0) {
        merged.usedSocPct = Number(((Number(merged.usedEnergyKwh || 0) / 75.3) * 100).toFixed(2));
      }
      return merged;
    };

    const mergeWithDefaults = (obj) => {
      if (!obj || typeof obj !== 'object') return defaults;
      return {
        tripA: normalizeSlot(obj.tripA, defaults.tripA),
        tripB: normalizeSlot(obj.tripB, defaults.tripB),
        history: Array.isArray(obj.history) ? obj.history : [],
      };
    };

    if (this.isNativeApk && typeof window.AionAndroid.getTripData === 'function') {
      try {
        const raw = window.AionAndroid.getTripData();
        if (raw && raw.trim().startsWith('{')) {
          try { localStorage.setItem(LS_KEY, raw); } catch (_) {}
          return mergeWithDefaults(JSON.parse(raw));
        }
      } catch (_) {}
    }

    try {
      const lsRaw = localStorage.getItem(LS_KEY);
      if (lsRaw && lsRaw.trim().startsWith('{')) {
        return mergeWithDefaults(JSON.parse(lsRaw));
      }
    } catch (_) {}

    return defaults;
  }

  saveTripData(data) {
    const LS_KEY = 'aion_v_trip_data_v1';
    const json = JSON.stringify(data);
    try { localStorage.setItem(LS_KEY, json); } catch (_) {}
    if (this.isNativeApk && typeof window.AionAndroid.saveTripData === 'function') {
      try { window.AionAndroid.saveTripData(json); } catch (_) {}
    }
    return data;
  }

  // ==================== Electricity Tariff Settings (2569 / 2026) ====================

  loadElectricityTariff() {
    const LS_KEY = 'aion_v_elec_tariff_v1';
    const defaults = { mode: 'tou_offpeak', customRate: 4.5 };
    try {
      const raw = localStorage.getItem(LS_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        const mode = ['tou_offpeak', 'tou_onpeak', 'dc_fast', 'custom'].includes(parsed.mode)
          ? parsed.mode
          : 'tou_offpeak';
        const customRate = Math.min(30, Math.max(0.5, Number(parsed.customRate) || 4.5));
        return { mode, customRate };
      }
    } catch (_) {}
    return defaults;
  }

  saveElectricityTariff(cfg) {
    const LS_KEY = 'aion_v_elec_tariff_v1';
    const cur = this.loadElectricityTariff();
    const mode = ['tou_offpeak', 'tou_onpeak', 'dc_fast', 'custom'].includes(cfg?.mode) ? cfg.mode : cur.mode;
    const customRate = Math.min(30, Math.max(0.5, Number(cfg?.customRate ?? cur.customRate) || 4.5));
    const next = { mode, customRate };
    try { localStorage.setItem(LS_KEY, JSON.stringify(next)); } catch (_) {}
    return next;
  }
}
