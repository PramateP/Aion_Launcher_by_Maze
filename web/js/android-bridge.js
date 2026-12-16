/**
 * Android AI Box Native Bridge & App Launcher Engine
 * Talks to native Kotlin JavascriptInterface (`window.AionAndroid`) when running as an APK
 * on CarlinKit / Ottocast AI Box, and provides seamless intent:// + visual simulation on Web/PWA.
 */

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
    id: 'aion_app',
    name: 'AION App',
    subtitle: 'GAC AION Thailand',
    packageName: 'com.aionauto.www',
    webUrl: 'https://www.aionauto.com/th',
    accent: '#00E5FF',
    category: 'vehicle',
    pinned: true,
    iconSvg: `<svg viewBox="0 0 24 24" fill="none"><rect x="2.5" y="2.5" width="19" height="19" rx="5" fill="#071A26" stroke="#00E5FF" stroke-width="1.5"/><path d="M12 6L6.5 17.5h2.6l1.2-2.7h3.4l1.2 2.7h2.6L12 6zm-1 6.6L12 9.9l1 2.7h-2z" fill="#00E5FF"/></svg>`,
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
    pinned: false,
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
    pinned: false,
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
    pinned: false,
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
  {
    id: 'aion_maps',
    label: 'เช็ครถ + จุดชาร์จ',
    leftPkg: 'com.aionauto.www',
    rightPkg: 'com.xatori.plugshare',
    leftName: 'AION App',
    rightName: 'PlugShare',
    leftPercent: 40,
    ratio: '40:60',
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
    shortLabel: 'พิกัด GPS ความเร็วรถ',
    androidPerm: 'ACCESS_FINE_LOCATION',
    targetScreen: 'หน้าต่างระบบ: Location Permission / ตั้งค่า Location (GPS)',
    whyNeeded:
      'ใช้อ่านความเร็วรถจริง (KM/H) บนมาตรวัด GPS Speedometer, ทิศทางเข็มทิศ, แผนที่นำทาง และดึงสภาพอากาศสดตามตำแหน่งรถ AION V',
    howToGrant:
      'เลือก "While using the app (ขณะใช้งานแอป)" หรือ "Allow all the time (อนุญาตตลอดเวลา)" และตรวจสอบว่าเปิด Location / GPS ของกล่องแล้ว',
    wiSteps: [
      'อ่านคำแนะนำนี้ให้ครบ แล้วกดปุ่ม "เข้าใจขั้นตอน — เปิดหน้าตั้งค่าสิทธิ์นี้"',
      'หากหน้าต่างระบบเด้งขึ้น ให้เลือก "While using the app" (ขณะใช้แอป) หรือ "Allow all the time"',
      'ถ้ากล่องเคยปิดป๊อปอัปไว้ ระบบจะพาไปหน้า App Info → เข้าเมนู Permissions → Location → เลือก Allow',
      'กดย้อนกลับ (Back) เพื่อกลับมาดูสถานะสีเขียวและทำ Step WI-02 ต่อ',
    ],
  },
  {
    key: 'overlay',
    stepNum: 2,
    wiCode: 'WI-02',
    icon: '🪟',
    title: 'สิทธิ์แสดงผลทับแอปอื่น (Display Over Other Apps)',
    shortLabel: 'แสดงทับแอปอื่น (Overlay)',
    androidPerm: 'SYSTEM_ALERT_WINDOW',
    targetScreen: 'Settings > Special app access > Display over other apps',
    whyNeeded:
      'จำเป็นสำหรับกล่อง Carlinkit / AI Box เพื่อให้ Launcher เรียกสลับหน้าต่างและปุ่มลอยบนหน้าจอ 14.6 นิ้วได้โดยไม่ถูกระบบบล็อก',
    howToGrant:
      'ค้นหาชื่อแอป "AION V Launcher" ในรายการ แล้วเลื่อนสวิตช์เป็น ON (อนุญาต)',
    wiSteps: [
      'กดปุ่ม "เข้าใจขั้นตอน — เปิดหน้าตั้งค่าสิทธิ์นี้" ระบบจะกระโดดไปหน้า Display over other apps',
      'เลื่อนหารายชื่อแอป "AION V Launcher" (บางกล่องต้องรอโหลดรายการแอป 1-2 วินาที)',
      'กดเปิดสวิตช์ "Allow display over other apps" ให้เป็นสีฟ้า / ON',
      'กดปุ่มย้อนกลับ (Back) กลับมาที่ Launcher เพื่อเช็กสถานะอัตโนมัติ',
    ],
  },
  {
    key: 'battery',
    stepNum: 3,
    wiCode: 'WI-03',
    icon: '🔋',
    title: 'ยกเว้นการจำกัดพลังงานเบื้องหลัง (No Battery Limit)',
    shortLabel: 'ทำงานเบื้องหลังไม่หลุด',
    androidPerm: 'REQUEST_IGNORE_BATTERY_OPTIMIZATIONS',
    targetScreen: 'Settings > Apps > AION V Launcher > Battery (Unrestricted)',
    whyNeeded:
      'ป้องกันระบบกล่อง Carlinkit สั่งปิดตัว Launcher หรือตัดการซิงค์ GAC Cloud อัตโนมัติขณะขับรถทางไกลหรือสลับไปเปิด YouTube / Maps',
    howToGrant:
      'กด "Allow (อนุญาต)" หรือเลือกโหมดแบตเตอรี่เป็น "Unrestricted (ไม่จำกัด)"',
    wiSteps: [
      'กดปุ่ม "เข้าใจขั้นตอน — เปิดหน้าตั้งค่าสิทธิ์นี้" เพื่อเปิดหน้าจัดการแบตเตอรี่ของแอป',
      'หากขึ้นป๊อปอัป Let app always run in background ให้กดปุ่ม "Allow (อนุญาต)" ทันที',
      'หากพาเข้าหน้ารายการ Battery Optimization ให้เปลี่ยนเป็น "All apps" → แตะ AION V Launcher → เลือก "Don\'t optimize / Unrestricted"',
      'กดย้อนกลับเพื่อตรวจสถานะสีเขียวแล้วไป Step WI-04',
    ],
  },
  {
    key: 'notifications',
    stepNum: 4,
    wiCode: 'WI-04',
    icon: '🔔',
    title: 'สิทธิ์การแจ้งเตือนสถานะรถ & แบตเตอรี่',
    shortLabel: 'แจ้งเตือนสถานะรถ',
    androidPerm: 'POST_NOTIFICATIONS',
    targetScreen: 'หน้าต่างระบบ: Notifications / Settings > App Notifications',
    whyNeeded:
      'ใช้แจ้งเตือนเมื่อชาร์จไฟ DC ถึงเป้าหมาย, แรงดันลมยาง TPMS ผิดปกติ หรือสถานะการสลับเครือข่ายและ Split-Screen',
    howToGrant:
      'กด "Allow (อนุญาต)" ในหน้าต่างแจ้งเตือน หรือเปิดสวิตช์ Show notifications ใน Settings',
    wiSteps: [
      'กดปุ่ม "เข้าใจขั้นตอน — เปิดหน้าตั้งค่าสิทธิ์นี้" เพื่อเรียกหน้าสิทธิ์แจ้งเตือน',
      'สำหรับ Android 13+: แตะ "Allow (อนุญาต)" บนหน้าต่างที่เด้งขึ้นมา',
      'สำหรับ Android 11–12 หรือถ้าเคยกดปฏิเสธ: ระบบจะเปิดหน้า Notifications ให้เลื่อนสวิตช์ "All AION V Launcher notifications" เป็น ON',
      'กดย้อนกลับกลับมาหน้า Cockpit เพื่อเช็กผลลัพธ์',
    ],
  },
  {
    key: 'defaultHome',
    stepNum: 5,
    wiCode: 'WI-05',
    icon: '🏠',
    title: 'ตั้งเป็นหน้าโฮมหลักของกล่อง AI Box (Default Home)',
    shortLabel: 'ตั้งเป็น Default Home',
    androidPerm: 'ROLE_HOME / ACTION_HOME_SETTINGS',
    targetScreen: 'Settings > Apps > Default apps > Home app',
    whyNeeded:
      'เมื่อสตาร์ทรถ AION V หรือแตะปุ่ม Home บนจอกลาง 14.6 นิ้ว กล่อง Carlinkit จะเข้าสู่ AION V Cockpit ทันที',
    howToGrant:
      'เลือก "AION V Launcher" ในหน้า Home App / Default Home App แล้วเลือก "Always (ใช้เสมอ)"',
    wiSteps: [
      'กดปุ่ม "เข้าใจขั้นตอน — เปิดหน้าตั้งค่าสิทธิ์นี้" เพื่อเปิดหน้าเลือก Home App ของกล่อง',
      'ในรายการ Launcher / Home app ให้แตะเลือก "AION V Launcher"',
      'หากขึ้นให้ยืนยัน Set as default / Always ให้กดยืนยันทันที',
      'หมายเหตุ: บางกล่อง Carlinkit OEM ล็อก Launcher โรงงานไว้ สามารถใช้งานแบบเปิดจากแอปปกติได้เช่นกัน',
    ],
  },
  {
    key: 'splitHelper',
    stepNum: 6,
    wiCode: 'WI-06',
    icon: '🧩',
    title: 'บริการช่วยเปิด Split-Screen อัตโนมัติ (Accessibility)',
    shortLabel: 'ผู้ช่วยแบ่ง 2 หน้าจอ',
    androidPerm: 'BIND_ACCESSIBILITY_SERVICE',
    targetScreen: 'Settings > Accessibility > AION V Split-Screen Helper',
    whyNeeded:
      'ช่วยให้กล่อง Carlinkit Android 11/12/13 สั่งเปิดคู่แอป 2 จอ (เช่น Maps + Spotify) พร้อมกันได้แม่นยำขึ้นบนเฟิร์มแวร์ที่ปิด API แบ่งจอปกติ',
    howToGrant:
      'ในหน้า Accessibility ให้แตะ "AION V Split-Screen Helper" แล้วเปิดสวิตช์ Use service → กด Allow',
    wiSteps: [
      'กดปุ่ม "เข้าใจขั้นตอน — เปิดหน้าตั้งค่าสิทธิ์นี้" เพื่อเข้าสู่หน้า Settings > Accessibility',
      'เลื่อนหาหมวด Downloaded services / Installed services แล้วแตะ "AION V Split-Screen Helper"',
      'เปิดสวิตช์ "Use AION V Split-Screen Helper" เป็น ON และกด "Allow" เพื่อยืนยัน',
      'กดย้อนกลับเพื่อดูสถานะ แล้วไป Step WI-07 เพื่อเชื่อมต่อบัญชีรถ GAC AION',
    ],
  },
  {
    key: 'gacLogin',
    stepNum: 7,
    wiCode: 'WI-07',
    icon: '🚗',
    title: 'ล็อกอินเชื่อมต่อบัญชีรถ GAC AION Cloud',
    shortLabel: 'ล็อกอินบัญชี GAC AION',
    androidPerm: 'GAC AION CLOUD AUTH (com.aionauto.www)',
    targetScreen: 'หน้าล็อกอินบัญชี GAC AION Cloud & ผูกเลขตัวถัง VIN',
    whyNeeded:
      'ใช้ซิงค์ข้อมูลรถ AION V ของคุณแบบเรียลไทม์ ทั้งแบตเตอรี่ (SoC), ระยะทางวิ่ง, ลมยาง TPMS 4 ล้อ, รุ่นและสีรถจริง รวมถึงสั่งล็อกรถและเปิดแอร์จากหน้าจอ',
    howToGrant:
      'ล็อกอินด้วยเบอร์มือถือ/อีเมลบัญชี AION หรือนำ Access Token + VIN จากแอป AION มาบันทึกในหน้าตั้งค่า GAC Cloud',
    wiSteps: [
      'กดปุ่ม "เข้าใจขั้นตอน — เปิดหน้าล็อกอิน GAC AION (WI-07)" เพื่อเปิดหน้าต่างล็อกอินและผูกข้อมูลรถ',
      'ทางเลือกที่ 1 (ล็อกอินบัญชีตรง): กรอกรหัสประเทศ (+66) เบอร์โทร/อีเมล และรหัสผ่านแอป AION แล้วกด "🔑 ล็อกอินเข้าบัญชี GAC"',
      'ทางเลือกที่ 2 (ผ่านแอป AION / Token): กดปุ่มเปิดแอป AION หรือคัดลอก Access Token + เลขตัวถัง VIN 17 หลักมาวาง แล้วกด "⚡ ทดสอบยิง API ตอนนี้"',
      'กด "💾 บันทึกและเชื่อมต่อรถ" (และกดปุ่มกลับสู่คู่มือ WI) เพื่อเปลี่ยนสถานะ WI-07 เป็นสีเขียวครบทั้ง 7 ขั้นตอน',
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
      const raw = localStorage.getItem('aion_v_gac_config');
      if (raw) {
        const parsed = JSON.parse(raw);
        if (parsed && parsed.mode === 'gac_direct' && Boolean(parsed.accessToken)) return true;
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
      overlay: false,
      battery: false,
      notifications: false,
      defaultHome: false,
      splitHelper: false,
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
          overlay: Boolean(parsed.overlay),
          battery: Boolean(parsed.battery),
          notifications: Boolean(parsed.notifications),
          defaultHome: Boolean(parsed.defaultHome),
          splitHelper: Boolean(parsed.splitHelper),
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
      overlay: false,
      battery: false,
      notifications: false,
      defaultHome: false,
      splitHelper: false,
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

  getAppByPackage(pkg) {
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

  updateSplitPresetRatio(id, newLeftPercent, layout = 'rhd') {
    const list = this.loadSplitPresets();
    const idx = list.findIndex((p) => p.id === id);
    if (idx < 0) return null;
    const old = list[idx];
    const clamped = parseSplitLeftPercent(newLeftPercent);
    const swappedForLhd = Boolean(old.adaptToHandDrive && layout === 'lhd');
    const storedPct = swappedForLhd ? 100 - clamped : clamped;
    const updated = this.normalizePreset({
      ...old,
      leftPercent: storedPct,
      ratio: formatSplitRatio(storedPct, ':'),
    });
    list[idx] = updated;
    this.saveSplitPresets(list);
    return updated;
  }

  // ==================== RHD / LHD Driver Layout Persistence ====================

  loadDriverLayout() {
    const LS_KEY = 'aion_v_driver_layout';
    if (this.isNativeApk && typeof window.AionAndroid.getDriverLayout === 'function') {
      try {
        const nativeMode = window.AionAndroid.getDriverLayout();
        if (nativeMode === 'lhd' || nativeMode === 'rhd') {
          try {
            localStorage.setItem(LS_KEY, nativeMode);
          } catch (_) {}
          return nativeMode;
        }
      } catch (_) {}
    }
    try {
      const saved = localStorage.getItem(LS_KEY);
      if (saved === 'lhd' || saved === 'rhd') return saved;
    } catch (_) {}
    return 'rhd';
  }

  saveDriverLayout(mode) {
    const valid = mode === 'lhd' ? 'lhd' : 'rhd';
    try {
      localStorage.setItem('aion_v_driver_layout', valid);
    } catch (_) {}
    if (this.isNativeApk && typeof window.AionAndroid.saveDriverLayout === 'function') {
      try {
        window.AionAndroid.saveDriverLayout(valid);
      } catch (_) {}
    }
    return valid;
  }

  resolvePresetForLayout(preset, layout = 'rhd') {
    const norm = this.normalizePreset(preset);
    const shouldSwap = Boolean(norm.adaptToHandDrive && layout === 'lhd');
    const effLeftPct = shouldSwap ? 100 - norm.leftPercent : norm.leftPercent;
    return {
      ...norm,
      effectiveLeftPkg: shouldSwap ? norm.rightPkg : norm.leftPkg,
      effectiveRightPkg: shouldSwap ? norm.leftPkg : norm.rightPkg,
      effectiveLeftName: shouldSwap ? norm.rightName : norm.leftName,
      effectiveRightName: shouldSwap ? norm.leftName : norm.rightName,
      effectiveLeftPercent: effLeftPct,
      effectiveRightPercent: 100 - effLeftPct,
      effectiveRatio: formatSplitRatio(effLeftPct, '/'),
      effectiveRatioColon: formatSplitRatio(effLeftPct, ':'),
      swappedForLhd: shouldSwap,
      layout,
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
        if (nativeMode === 'light' || nativeMode === 'dark') return nativeMode;
      } catch (_) {}
    }
    try {
      return localStorage.getItem('aion_v_theme_mode') === 'light' ? 'light' : 'dark';
    } catch (_) {
      return 'dark';
    }
  }

  saveThemeMode(mode) {
    const normalized = mode === 'light' ? 'light' : 'dark';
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

  openSystemSettings(section = 'WIFI', onFeedback) {
    if (this.isNativeApk && typeof window.AionAndroid.openSystemSetting === 'function') {
      window.AionAndroid.openSystemSetting(section);
      return;
    }
    if (onFeedback) {
      onFeedback(`เปิดตั้งค่าระบบ Android AI Box (${section})`);
    }
  }
}
