/**
 * Network Status & Connection Switcher
 *
 * - Native (Android AI Box APK): window.AionAndroid.getNetworkStatus / requestNetworkMode / openNetworkSettings,
 *   plus realtime pushes via the 'aion-network-changed' and 'aion-network-switch-result' window events.
 * - Browser preview (http://localhost:8787, no window.AionAndroid): navigator.onLine + Network Information API,
 *   with a safe simulated switch so the UI flow can be tested without breaking.
 */

export const NETWORK_MODES = ['auto', 'wifi', 'cellular'];

export const NETWORK_MODE_LABELS = {
  auto: 'อัตโนมัติ',
  wifi: 'Wi-Fi',
  cellular: 'Cellular',
};

export const NETWORK_SETTINGS_SECTIONS = {
  WIFI_PANEL: 'หน้าตั้งค่า Wi-Fi',
  MOBILE_DATA: 'หน้าตั้งค่าเครือข่ายมือถือ (Mobile Data / ซิม)',
  INTERNET_PANEL: 'แผงควบคุมอินเทอร์เน็ตด่วน',
};

// Native result -> UI phase
const RESULT_TO_PHASE = {
  switching: 'switching',
  success: 'success',
  settings_required: 'settings',
  unsupported: 'error',
  error: 'error',
};

const SWITCH_WATCHDOG_MS = 15000;

function baseStatus() {
  return {
    source: 'browser', // 'native' | 'browser' | 'preview-mock'
    online: false,
    validated: false,
    transport: 'unknown', // 'wifi' | 'cellular' | 'ethernet' | 'vpn' | 'none' | 'other' | 'unknown'
    networkName: '',
    carrier: '',
    cellularGen: '',
    signalLevel: -1, // 0..4, -1 = unknown
    linkDownMbps: 0,
    metered: false,
    wifiEnabled: false,
    wifiAvailable: false,
    cellularAvailable: false,
    hasTelephony: false,
    simReady: false,
    preferredMode: 'auto',
    boundTransport: 'none',
    ssidHidden: false,
    locationGranted: false,
    canToggleWifi: false,
    canToggleMobileData: false,
    sdkInt: 0,
    androidRelease: '',
    updatedAt: Date.now(),
    error: null,
  };
}

function parseMaybeJson(raw) {
  if (raw && typeof raw === 'object') return raw;
  if (typeof raw !== 'string') return null;
  try {
    return JSON.parse(raw);
  } catch (_) {
    return null;
  }
}

const delay = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

export class NetworkStatusManager {
  constructor() {
    this.bridge = typeof window !== 'undefined' ? window.AionAndroid : undefined;
    this.isNative = Boolean(this.bridge && typeof this.bridge.getNetworkStatus === 'function');
    this.listeners = new Set();
    this.status = baseStatus();
    this.switchState = { mode: null, phase: 'idle', message: '', at: 0 };
    this.mockMode = 'auto';
    this.pollTimer = null;
    this.watchdog = null;
    this.started = false;
  }

  start() {
    if (this.started) return;
    this.started = true;

    if (this.isNative) {
      window.addEventListener('aion-network-changed', (e) => this.applyNativeStatus(e.detail));
      window.addEventListener('aion-network-switch-result', (e) => this.applySwitchResult(e.detail));
    } else {
      window.addEventListener('online', () => this.refresh());
      window.addEventListener('offline', () => this.refresh());
      const conn = this.getBrowserConnection();
      if (conn && typeof conn.addEventListener === 'function') {
        conn.addEventListener('change', () => this.refresh());
      }
    }

    this.refresh();
    // Cellular signal changes don't always fire NetworkCallback -> light polling as safety net
    this.pollTimer = setInterval(() => this.refresh(), this.isNative ? 10000 : 15000);
  }

  subscribe(cb) {
    this.listeners.add(cb);
    cb(this.status, this.switchState);
    return () => this.listeners.delete(cb);
  }

  notify() {
    for (const cb of this.listeners) {
      try {
        cb(this.status, this.switchState);
      } catch (e) {
        console.warn('Network listener error:', e);
      }
    }
  }

  refresh() {
    if (this.isNative) {
      try {
        this.applyNativeStatus(this.bridge.getNetworkStatus());
      } catch (e) {
        this.status = { ...this.status, error: String((e && e.message) || e) };
        this.notify();
      }
      return;
    }
    this.status = this.buildBrowserStatus();
    this.notify();
  }

  applyNativeStatus(raw) {
    const data = parseMaybeJson(raw);
    if (!data) return;
    const level = Number(data.signalLevel);
    this.status = {
      ...baseStatus(),
      ...data,
      source: 'native',
      signalLevel: Number.isFinite(level) ? Math.max(-1, Math.min(4, level)) : -1,
      linkDownMbps: Number(data.linkDownMbps) || 0,
      updatedAt: Date.now(),
    };
    this.notify();
  }

  getBrowserConnection() {
    if (typeof navigator === 'undefined') return null;
    return navigator.connection || navigator.mozConnection || navigator.webkitConnection || null;
  }

  /** Browser / PC preview fallback: never throws, always returns a complete status object. */
  buildBrowserStatus() {
    const conn = this.getBrowserConnection();
    const online = typeof navigator === 'undefined' ? true : navigator.onLine !== false;
    const s = baseStatus();

    let transport = online ? 'unknown' : 'none';
    if (online && conn && typeof conn.type === 'string') {
      if (['wifi', 'cellular', 'ethernet'].includes(conn.type)) transport = conn.type;
      else if (conn.type === 'wimax') transport = 'cellular';
      else if (conn.type === 'none') transport = 'none';
    }
    const eff = conn && conn.effectiveType ? String(conn.effectiveType) : '';
    const effLevel = { '4g': 4, '3g': 3, '2g': 2, 'slow-2g': 1 };

    s.online = online && transport !== 'none';
    s.validated = s.online;
    s.transport = transport;
    s.signalLevel = s.online ? (effLevel[eff] !== undefined ? effLevel[eff] : 3) : -1;
    s.linkDownMbps = conn && Number.isFinite(conn.downlink) ? conn.downlink : 0;
    s.metered = Boolean(conn && conn.saveData);
    s.networkName = s.online ? 'เครือข่ายของ PC (โหมดพรีวิว)' : '';
    s.cellularGen = transport === 'cellular' && eff ? eff.toUpperCase() : '';
    // Preview pretends the AI Box has both radios so the full switch flow can be exercised
    s.wifiEnabled = true;
    s.wifiAvailable = s.online;
    s.hasTelephony = true;
    s.simReady = true;
    s.cellularAvailable = transport === 'cellular';
    s.preferredMode = this.mockMode;

    if (s.online && this.mockMode !== 'auto') {
      s.source = 'preview-mock';
      s.transport = this.mockMode;
      s.boundTransport = this.mockMode;
      if (this.mockMode === 'wifi') {
        s.networkName = 'AION-V-HOTSPOT (จำลอง)';
        s.signalLevel = 4;
        s.wifiAvailable = true;
        s.metered = false;
      } else {
        s.networkName = 'AIS 5G (จำลอง)';
        s.carrier = 'AIS 5G (จำลอง)';
        s.cellularGen = '5G';
        s.signalLevel = 3;
        s.cellularAvailable = true;
        s.metered = true;
      }
    }
    return s;
  }

  isBusy() {
    return this.switchState.phase === 'switching';
  }

  setSwitchState(mode, phase, message) {
    clearTimeout(this.watchdog);
    this.switchState = { mode, phase, message, at: Date.now() };
    if (phase === 'switching') {
      this.watchdog = setTimeout(() => {
        if (this.switchState.phase === 'switching') {
          this.setSwitchState(
            mode,
            'error',
            'ไม่ได้รับการตอบกลับจากระบบภายในเวลาที่กำหนด — ลองใหม่หรือเปิดหน้าตั้งค่าเครือข่าย'
          );
        }
      }, SWITCH_WATCHDOG_MS);
    }
    this.notify();
  }

  applySwitchResult(raw) {
    const data = parseMaybeJson(raw);
    if (!data) return;
    const phase = RESULT_TO_PHASE[data.result] || 'error';
    if (data.preferredMode) {
      this.status = { ...this.status, preferredMode: data.preferredMode };
    }
    this.setSwitchState(data.mode || this.switchState.mode, phase, data.message || '');
    if (this.isNative && phase !== 'switching') this.refresh();
  }

  async requestMode(mode) {
    if (!NETWORK_MODES.includes(mode) || this.isBusy()) return;
    this.setSwitchState(mode, 'switching', `กำลังสลับไปใช้ ${NETWORK_MODE_LABELS[mode]}...`);

    if (this.isNative) {
      if (typeof this.bridge.requestNetworkMode !== 'function') {
        this.setSwitchState(mode, 'error', 'APK เวอร์ชันนี้ยังไม่รองรับการสลับเครือข่าย');
        return;
      }
      try {
        this.applySwitchResult(this.bridge.requestNetworkMode(mode));
      } catch (e) {
        this.setSwitchState(mode, 'error', `สลับเครือข่ายไม่สำเร็จ: ${(e && e.message) || e}`);
      }
      return;
    }

    // ---- Browser preview simulation (no window.AionAndroid) ----
    await delay(1200);
    const browserOnline = typeof navigator === 'undefined' || navigator.onLine !== false;
    if (!browserOnline && mode !== 'auto') {
      this.setSwitchState(
        mode,
        'settings',
        'โหมดพรีวิว: PC ออฟไลน์อยู่ — บนกล่อง AI Box ระบบจะเปิดหน้าตั้งค่าเครือข่ายให้อัตโนมัติ'
      );
      return;
    }
    this.mockMode = mode;
    this.status = this.buildBrowserStatus();
    this.setSwitchState(
      mode,
      'success',
      mode === 'auto'
        ? 'กลับไปใช้เครือข่ายอัตโนมัติแล้ว (โหมดพรีวิว)'
        : `จำลองการสลับเส้นทางข้อมูลไปใช้ ${NETWORK_MODE_LABELS[mode]} สำเร็จ (โหมดพรีวิว)`
    );
  }

  openSettings(section) {
    const label = NETWORK_SETTINGS_SECTIONS[section] || 'หน้าตั้งค่าเครือข่าย';

    if (this.isNative && typeof this.bridge.openNetworkSettings === 'function') {
      let ok = false;
      try {
        ok = Boolean(this.bridge.openNetworkSettings(section));
      } catch (_) {
        ok = false;
      }
      this.setSwitchState(
        null,
        ok ? 'settings' : 'error',
        ok
          ? `เปิด${label}ของ Android แล้ว — ปรับค่าเสร็จกดย้อนกลับเพื่อกลับมาที่ Launcher`
          : `ไม่พบ${label}บนกล่องนี้`
      );
      return ok;
    }

    this.setSwitchState(null, 'settings', `โหมดพรีวิว: บนกล่อง AI Box จะเปิด${label}ของระบบ Android`);
    return false;
  }
}
