/**
 * GAC International Standalone API Bridge & Telemetry Engine
 * Implements wattferry/gac-connect v0.5.0 protocol (no official AION app required!)
 * Supports Android Native bridge AND local PC `/api/gac/*` standalone bridge with Demo fallback.
 */

import {
  AION_V_COLORS,
  GAC_THAILAND_MODELS,
  matchGacModelFromApi,
  matchGacColorFromApi,
  resolveVehicleVisual,
} from './vehicle-catalog.js';

export const DEFAULT_GAC_CONFIG = {
  mode: 'demo', // 'demo' | 'gac_native' | 'gac_direct' | 'proxy_bridge'
  region: 'TH',
  baseUrl: 'https://sg-app-api.gac-international.com',
  proxyUrl: 'http://localhost:8787/proxy',
  useLocalProxy: false,
  vin: 'LGWEE4A50R0088168',
  selectedModelId: 'AION_V_602',
  selectedColorCode: 'VOLCANO_ORANGE',
  accountId: '',
  phone: '',
  countryCode: '66',
  authMethod: 'otp', // 'otp' | 'token'
  gacAuthenticated: false,
  vehicles: [],
  selectedPlate: '',
  accessToken: '',
  refreshToken: '',
  deviceId: 'aion-v-aibox-launcher-01',
  pollIntervalSec: 30,
  endpoints: {
    login: '/app/api/v1/auth/login',
    requestOtp: '/app/api/v1/auth/sms/send',
    verifyOtp: '/app/api/v1/auth/login/sms',
    vehicleList: '/app/api/v1/vehicle/list',
    vehicleStatus: '/app/api/v1/vehicle/status',
    remoteControl: '/app/api/v1/vehicle/control',
  },
  // Flexible JSONPath-style field mapper covering GAC TSP vehicle identity, images & telemetry
  fieldMap: {
    // Vehicle Identity & Image fields returned by GAC API (/vehicle/list or /vehicle/status)
    modelCode: 'data.vehicle.modelCode',
    modelName: 'data.vehicle.modelName',
    seriesName: 'data.vehicle.seriesName',
    colorCode: 'data.vehicle.colorCode',
    colorName: 'data.vehicle.colorName',
    vehicleImg34: 'data.vehicle.vehicleImg',
    vehicleImgAlt: 'data.vehicle.modelImgUrl',
    vehicleImgSide: 'data.vehicle.sideImgUrl',
    // Telemetry fields
    soc: 'data.battery.soc',
    rangeKm: 'data.battery.remainRange',
    isCharging: 'data.battery.chargingStatus',
    chargePowerKw: 'data.battery.chargePower',
    chargeRemainMin: 'data.battery.remainChargeTime',
    batteryTempC: 'data.battery.temperature',
    voltageV: 'data.battery.voltage',
    odometerKm: 'data.vehicle.odometer',
    isLocked: 'data.doors.centralLock',
    trunkOpen: 'data.doors.trunk',
    chargePortOpen: 'data.doors.chargePort',
    doorFL: 'data.doors.frontLeft',
    doorFR: 'data.doors.frontRight',
    doorRL: 'data.doors.rearLeft',
    doorRR: 'data.doors.rearRight',
    windowsOpen: 'data.windows.isOpen',
    acOn: 'data.hvac.power',
    acTempC: 'data.hvac.targetTemp',
    cabinTempC: 'data.hvac.interiorTemp',
    fridgeOn: 'data.fridge.power',
    fridgeTempC: 'data.fridge.temp',
    tireFL_Psi: 'data.tpms.flPressure',
    tireFR_Psi: 'data.tpms.frPressure',
    tireRL_Psi: 'data.tpms.rlPressure',
    tireRR_Psi: 'data.tpms.rrPressure',
    tireFL_Temp: 'data.tpms.flTemp',
    tireFR_Temp: 'data.tpms.frTemp',
    tireRL_Temp: 'data.tpms.rlTemp',
    tireRR_Temp: 'data.tpms.rrTemp',
  },
};

function getByPath(obj, path, fallback = undefined) {
  if (!obj || !path) return fallback;
  const parts = path.split('.');
  let cur = obj;
  for (const p of parts) {
    if (cur && Object.prototype.hasOwnProperty.call(cur, p)) {
      cur = cur[p];
    } else {
      return fallback;
    }
  }
  return (cur !== undefined && cur !== null) ? cur : fallback;
}

/**
 * Searches multiple common GAC TSP JSON keys on a vehicle object so even if the endpoint
 * nests under `data.list[0]`, `data.vehicleInfo`, or root `data`, we automatically find it!
 */
function findFirstValue(obj, candidatePaths = []) {
  for (const p of candidatePaths) {
    const val = getByPath(obj, p, undefined);
    if (val !== undefined && val !== null && val !== '') {
      return val;
    }
  }
  return undefined;
}

export class GacCloudClient {
  constructor() {
    this.config = this.loadConfig();
    this.listeners = new Set();
    this.profileSyncedFromApi = false;
    this.pendingOtpSession = null;
    this.pendingNativeRequests = new Map();
    this.mockPuzzleTargetX = null;
    this.pendingSmsPhone = '';
    this.pendingSmsRegion = 'TH';
    this.connectionStatus = {
      connected: true,
      mode: this.config.mode,
      lastSync: new Date(),
      latencyMs: 38,
      error: null,
    };

    if (typeof window !== 'undefined' && !window.__aionGacNativeListenerBound) {
      window.__aionGacNativeListenerBound = true;
      window.addEventListener('aion-gac-native-reply', (ev) => {
        const detail = ev && ev.detail;
        if (!detail || !detail.requestId) return;
        const pending = this.pendingNativeRequests.get(detail.requestId);
        if (pending) {
          this.pendingNativeRequests.delete(detail.requestId);
          clearTimeout(pending.timer);
          pending.resolve(detail.result);
        }
      });
    }

    const initialModel =
      GAC_THAILAND_MODELS[this.config.selectedModelId] || GAC_THAILAND_MODELS.AION_V_602;
    const initialColor =
      this.config.selectedColorCode || initialModel.defaultColor || 'VOLCANO_ORANGE';

    this.state = {
      spec: {
        modelId: initialModel.id,
        modelName: initialModel.displayName,
        tagline: initialModel.tagline,
        vin: this.config.vin || 'LGWEE4A50R0088168',
        batteryCapacityKwh: initialModel.batteryCapacityKwh,
        maxRangeNEDC: initialModel.maxRangeNEDC,
        maxRangeWLTP: initialModel.maxRangeWLTP,
        colorCode: initialColor,
        colorName: (AION_V_COLORS[initialColor] && AION_V_COLORS[initialColor].nameTh) ? AION_V_COLORS[initialColor].nameTh : initialColor,
        apiImageUrl34: '',
        apiImageUrlSide: '',
        cameraAngle: '34', // '34' (3/4 front-left) | 'side' (side profile)
        detectedFromApi: false,
      },
      soc: 82,
      rangeKm: Math.round(0.82 * initialModel.maxRangeNEDC),
      rangeWltpKm: Math.round(0.82 * initialModel.maxRangeWLTP),
      soh: 99.4,
      isCharging: false,
      chargePowerKw: 0,
      chargeRemainMin: 0,
      batteryTempC: 31.2,
      hvVoltage: 396.4,
      auxVoltage: 12.6,
      pm25: 12,
      powerKw: 0,
      consumptionKwh100: 14.2,
      outsideTempC: 32.0,
      gear: 'P',
      odometerKm: 4286,
      isLocked: true,
      doors: {
        fl: false,
        fr: false,
        rl: false,
        rr: false,
        trunk: false,
        hood: false,
        chargePort: false,
      },
      windowsOpen: false,
      hazardOn: false,
      hvac: {
        acOn: true,
        targetTempC: 23.0,
        cabinTempC: 24.5,
      },
      fridge: {
        on: true,
        mode: 'COOL', // 'FREEZE' (-15°C) | 'COOL' (3°C) | 'WARM' (42°C)
        tempC: 3.0,
        keepMode: 'unlimited',
        keepMinutes: null,
      },
      tpmsUnit: 'PSI',
      tpms: {
        fl: { psi: 36.2, tempC: 33 },
        fr: { psi: 36.0, tempC: 33 },
        rl: { psi: 36.5, tempC: 32 },
        rr: { psi: 35.8, tempC: 32 },
      },
    };

    this.pollTimer = null;
    this.fetchInFlight = false;
    this.consecutiveFailures = 0;
    this.backoffUntilMs = 0;
    this.rateLimitUntilMs = 0;
  }

  loadConfig() {
    try {
      const saved = localStorage.getItem('aion_v_gac_config');
      if (saved) {
        const parsed = JSON.parse(saved);
        return {
          ...DEFAULT_GAC_CONFIG,
          ...parsed,
          endpoints: { ...DEFAULT_GAC_CONFIG.endpoints, ...(parsed.endpoints || {}) },
          fieldMap: { ...DEFAULT_GAC_CONFIG.fieldMap, ...(parsed.fieldMap || {}) },
        };
      }
    } catch (e) {
      console.warn('Failed to load GAC config:', e);
    }
    return { ...DEFAULT_GAC_CONFIG };
  }

  isNativeGacSupported() {
    return (
      typeof window !== 'undefined' &&
      Boolean(window.AionAndroid) &&
      typeof window.AionAndroid.isGacNativeSupported === 'function' &&
      Boolean(window.AionAndroid.isGacNativeSupported()) &&
      typeof window.AionAndroid.gacAsyncRequest === 'function'
    );
  }

  getNativeSessionStatus() {
    if (
      typeof window !== 'undefined' &&
      window.AionAndroid &&
      typeof window.AionAndroid.getGacSessionStatus === 'function'
    ) {
      try {
        return JSON.parse(window.AionAndroid.getGacSessionStatus());
      } catch (_) {}
    }
    return null;
  }

  callNativeGac(action, payload = {}, timeoutMs = 25000) {
    if (!this.isNativeGacSupported()) {
      return Promise.resolve({ ok: false, error: 'ไม่ได้ทำงานบน Android AI Box APK' });
    }
    const reqId = `gac_${Date.now()}_${Math.floor(Math.random() * 100000)}`;
    return new Promise((resolve) => {
      const timer = setTimeout(() => {
        if (this.pendingNativeRequests.has(reqId)) {
          this.pendingNativeRequests.delete(reqId);
          resolve({ ok: false, error: 'การเชื่อมต่อ GAC ใช้เวลานานเกินกำหนด (Timeout)' });
        }
      }, timeoutMs);
      this.pendingNativeRequests.set(reqId, { resolve, timer });
      try {
        window.AionAndroid.gacAsyncRequest(reqId, action, JSON.stringify(payload || {}));
      } catch (err) {
        clearTimeout(timer);
        this.pendingNativeRequests.delete(reqId);
        resolve({ ok: false, error: err && err.message ? err.message : 'เรียก Native bridge ไม่สำเร็จ' });
      }
    });
  }

  isAuthenticated() {
    const ns = this.getNativeSessionStatus();
    if (ns && ns.authenticated) return true;
    if (this.config.mode === 'gac_direct' && Boolean(this.config.accessToken)) return true;
    if (this.config.mode === 'gac_native' && Boolean(this.config.gacAuthenticated)) return true;
    if (this.config.mode === 'proxy_bridge' && Boolean(this.config.gacAuthenticated || this.config.accessToken)) return true;
    return Boolean(this.config.gacAuthenticated && this.config.mode !== 'demo');
  }

  saveConfig(newConfig) {
    const merged = {
      ...this.config,
      ...newConfig,
      endpoints: { ...this.config.endpoints, ...(newConfig.endpoints || {}) },
      fieldMap: { ...this.config.fieldMap, ...(newConfig.fieldMap || {}) },
    };
    const ns = this.getNativeSessionStatus();
    merged.gacAuthenticated = Boolean(
      (ns && ns.authenticated) ||
      (merged.mode === 'gac_direct' && merged.accessToken) ||
      (merged.mode === 'gac_native' && Boolean(newConfig.gacAuthenticated || this.config.gacAuthenticated)) ||
      (merged.mode === 'proxy_bridge' && (merged.accessToken || newConfig.gacAuthenticated))
    );
    this.config = merged;
    this.profileSyncedFromApi = false;
    this.consecutiveFailures = 0;
    this.backoffUntilMs = 0;
    this.applyLocalModelAndColor(this.config.selectedModelId, this.config.selectedColorCode);
    this.state.spec.vin = this.config.vin || this.state.spec.vin;
    localStorage.setItem('aion_v_gac_config', JSON.stringify(this.config));
    if (typeof window !== 'undefined') {
      window.dispatchEvent(new CustomEvent('aion-gac-auth-changed'));
    }
    this.restartPolling();
    this.notify();
  }

  // ==================== GAC Auth Adapter Layer (Native Captcha+OTP / Token) ====================

  normalizePhoneDigits(rawPhone) {
    return String(rawPhone || '').replace(/[\s\-()]/g, '').trim();
  }

  generateMockSlidePuzzle(region = 'TH') {
    const W = 310;
    const H = 155;
    const PW = 47;
    const targetX = 110 + Math.floor(Math.random() * 100);
    const slotY = 52;
    const slotSize = 44;
    this.mockPuzzleTargetX = targetX;

    if (typeof document === 'undefined') {
      return { ok: true, isMock: true, region, background: '', piece: '', width: W, height: H, pieceWidth: PW, maxX: W - PW };
    }

    const bgCanvas = document.createElement('canvas');
    bgCanvas.width = W;
    bgCanvas.height = H;
    const ctx = bgCanvas.getContext('2d');

    const grad = ctx.createLinearGradient(0, 0, W, H);
    grad.addColorStop(0, '#0c2334');
    grad.addColorStop(0.55, '#0f5069');
    grad.addColorStop(1, '#1d84a6');
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, W, H);

    // Scenic EV cockpit stripes
    ctx.fillStyle = 'rgba(255,255,255,0.08)';
    for (let i = -40; i < W + 40; i += 36) {
      ctx.beginPath();
      ctx.moveTo(i, H);
      ctx.lineTo(i + 28, H);
      ctx.lineTo(i + 68, 0);
      ctx.lineTo(i + 40, 0);
      ctx.closePath();
      ctx.fill();
    }
    ctx.fillStyle = '#ff9d3b';
    ctx.beginPath();
    ctx.arc(62, 46, 20, 0, Math.PI * 2);
    ctx.fill();
    ctx.fillStyle = 'rgba(255,255,255,0.85)';
    ctx.font = 'bold 13px sans-serif';
    ctx.fillText(`GAC AION ${region} • PUZZLE CHECK`, 14, 138);

    // Draw piece canvas from the exact target region before cutting the hole
    const pCanvas = document.createElement('canvas');
    pCanvas.width = PW;
    pCanvas.height = H;
    const pCtx = pCanvas.getContext('2d');
    pCtx.drawImage(bgCanvas, targetX, 0, PW, H, 0, 0, PW, H);
    pCtx.globalCompositeOperation = 'destination-in';
    pCtx.fillStyle = '#000';
    pCtx.beginPath();
    pCtx.roundRect(1, slotY, slotSize, slotSize, 8);
    pCtx.fill();
    pCtx.globalCompositeOperation = 'source-over';
    pCtx.strokeStyle = '#ffffff';
    pCtx.lineWidth = 2;
    pCtx.beginPath();
    pCtx.roundRect(2, slotY + 1, slotSize - 2, slotSize - 2, 7);
    pCtx.stroke();

    // Dark cutout gap on background
    ctx.fillStyle = 'rgba(8, 14, 20, 0.72)';
    ctx.beginPath();
    ctx.roundRect(targetX + 1, slotY, slotSize, slotSize, 8);
    ctx.fill();
    ctx.strokeStyle = 'rgba(255,255,255,0.7)';
    ctx.lineWidth = 1.5;
    ctx.stroke();

    const bgB64 = bgCanvas.toDataURL('image/png').replace(/^data:image\/png;base64,/, '');
    const pieceB64 = pCanvas.toDataURL('image/png').replace(/^data:image\/png;base64,/, '');
    return {
      ok: true,
      isMock: true,
      region,
      mainHost: 'sg-app-api.gac-international.com',
      iovHost: 'sea-public-iov-sdk-access.gac-international.com',
      background: bgB64,
      piece: pieceB64,
      width: W,
      height: H,
      pieceWidth: PW,
      maxX: W - PW,
    };
  }

  async callPcBridgeGac(endpoint, body = null, timeoutMs = 25000) {
    if (typeof fetch !== 'function') return null;
    const ctrl = typeof AbortController === 'function' ? new AbortController() : null;
    const timer = ctrl ? setTimeout(() => ctrl.abort(), timeoutMs) : null;
    try {
      const opts = {
        method: body === null ? 'GET' : 'POST',
        headers: { 'Content-Type': 'application/json' },
        ...(ctrl ? { signal: ctrl.signal } : {}),
      };
      if (body !== null) opts.body = JSON.stringify(body);
      const res = await fetch(`/api/gac/${endpoint}`, opts);
      if (!res.ok) return null;
      return await res.json();
    } catch (_) {
      return null;
    } finally {
      if (timer) clearTimeout(timer);
    }
  }

  async startGacCaptcha(region = 'TH') {
    const reg = String(region || this.config.region || 'TH').toUpperCase();
    this.pendingSmsRegion = reg;
    if (this.isNativeGacSupported()) {
      return await this.callNativeGac('startCaptcha', { region: reg });
    }
    const bridgeRes = await this.callPcBridgeGac('start-captcha', { region: reg });
    if (bridgeRes && typeof bridgeRes.ok === 'boolean') {
      return bridgeRes;
    }
    return this.generateMockSlidePuzzle(reg);
  }

  async submitGacPuzzleAndRequestSms(region, phone, xOffset) {
    const cleanPhone = this.normalizePhoneDigits(phone);
    const reg = String(region || this.config.region || 'TH').toUpperCase();
    if (!cleanPhone || cleanPhone.length < 6) {
      return { ok: false, error: 'กรุณากรอกเบอร์มือถือที่ลงทะเบียนกับบัญชี GAC (เช่น 0812345678)' };
    }
    this.pendingSmsRegion = reg;
    this.pendingSmsPhone = cleanPhone;

    if (this.isNativeGacSupported()) {
      return await this.callNativeGac('requestSms', {
        region: reg,
        phone: cleanPhone,
        x: Math.round(Number(xOffset) || 0),
      });
    }

    const bridgeRes = await this.callPcBridgeGac('request-sms', {
      region: reg,
      phone: cleanPhone,
      x: Math.round(Number(xOffset) || 0),
    });
    if (bridgeRes && typeof bridgeRes.ok === 'boolean') {
      return bridgeRes;
    }

    // PC Preview validation: verify user actually aligned the puzzle piece within ±8 px
    if (this.mockPuzzleTargetX !== null && Math.abs(Number(xOffset) - this.mockPuzzleTargetX) > 8) {
      return {
        ok: false,
        retryPuzzle: true,
        error: 'ตำแหน่งจิ๊กซอว์บนพรีวิวยังไม่ตรงช่อง — ระบบโหลดภาพใหม่ให้ลองเลื่อนอีกครั้งครับ',
      };
    }
    this.pendingOtpSession = { sessionId: `mock_gac_${Date.now()}`, phone: cleanPhone, region: reg };
    return {
      ok: true,
      isMock: true,
      region: reg,
      message: `พรีวิว PC: ตรวจสอบจิ๊กซอว์ผ่านแล้ว! กรอกรหัสทดสอบ 123456 เพื่อจำลองล็อกอิน GAC (${reg})`,
    };
  }

  async completeGacSmsLogin(region, phone, otpCode, { forceMock = false } = {}) {
    const cleanPhone = this.normalizePhoneDigits(phone || this.pendingSmsPhone);
    const cleanCode = String(otpCode || '').trim();
    const reg = String(region || this.pendingSmsRegion || this.config.region || 'TH').toUpperCase();

    if (!forceMock && (this.isNativeGacSupported() || !this.pendingOtpSession)) {
      if (!cleanPhone || cleanPhone.length < 6) {
        return { ok: false, error: 'กรุณากรอกเบอร์มือถือให้ครบถ้วน' };
      }
      if (!cleanCode || cleanCode.length < 4) {
        return { ok: false, error: 'กรุณากรอกรหัส OTP ที่ได้รับจาก SMS' };
      }
      const res = this.isNativeGacSupported()
        ? await this.callNativeGac('loginSms', { region: reg, phone: cleanPhone, code: cleanCode })
        : await this.callPcBridgeGac('login-sms', { region: reg, phone: cleanPhone, code: cleanCode });
      if (res && typeof res.ok === 'boolean') {
        if (res.ok) {
          const vehicles = Array.isArray(res.vehicles) ? res.vehicles : [];
          const pickedVin = res.vin || (vehicles[0] && vehicles[0].vin) || this.config.vin;
          const firstVeh = vehicles.find((v) => v.vin === pickedVin) || vehicles[0] || null;
          this.saveConfig({
            mode: 'gac_native',
            authMethod: 'otp',
            region: reg,
            phone: cleanPhone,
            accountId: res.mobile || `+${this.config.countryCode || '66'} ${cleanPhone}`,
            vin: pickedVin,
            selectedPlate: (firstVeh && firstVeh.plate) || '',
            vehicles,
            gacAuthenticated: true,
          });
          if (firstVeh) {
            this.extractVehicleIdentityFromApi({ data: { vehicle: firstVeh } });
          }
          await this.fetchVehicleStatus();
        }
        return res;
      }
      if (this.isNativeGacSupported()) {
        return { ok: false, error: 'ยืนยัน OTP ไม่สำเร็จ' };
      }
    }

    // PC Preview fallback / explicit mock test
    if (!forceMock && (!cleanPhone || cleanPhone.length < 8)) {
      return { ok: false, error: 'กรุณากรอกเบอร์มือถือให้ครบถ้วน' };
    }
    const usePhone = cleanPhone || '0812345678';
    const mockVehicles = [
      {
        vin: this.config.vin || 'LGWEE4A50R0088168',
        plate: 'กข 8168 กทม',
        model: 'AION V 602 Luxury',
        color: 'Volcano Orange',
        isDefault: true,
      },
    ];
    this.pendingOtpSession = null;
    this.saveConfig({
      mode: 'gac_native',
      authMethod: 'otp',
      region: reg,
      phone: usePhone,
      accountId: `+66 ${usePhone}`,
      vin: mockVehicles[0].vin,
      selectedPlate: mockVehicles[0].plate,
      vehicles: mockVehicles,
      gacAuthenticated: true,
    });
    return {
      ok: true,
      isMock: true,
      region: reg,
      vin: mockVehicles[0].vin,
      vehicles: mockVehicles,
      message: `ยืนยัน OTP สำเร็จ (โหมดทดสอบ PC) สำหรับ ${usePhone} (${reg}) — เชื่อมต่อรถ AION V แล้ว`,
    };
  }

  async fetchNativeVehicles() {
    if (this.isNativeGacSupported()) {
      const res = await this.callNativeGac('listVehicles', {});
      if (res && res.ok && Array.isArray(res.vehicles)) {
        this.saveConfig({ vehicles: res.vehicles });
      }
      return res;
    }
    const bridgeRes = await this.callPcBridgeGac('vehicles', {});
    if (bridgeRes && bridgeRes.ok && Array.isArray(bridgeRes.vehicles)) {
      this.saveConfig({ vehicles: bridgeRes.vehicles });
      return bridgeRes;
    }
    return { ok: true, isMock: true, vehicles: this.config.vehicles || [] };
  }

  selectVehicle(vin) {
    const cleanVin = String(vin || '').trim();
    if (!cleanVin) return;
    const list = Array.isArray(this.config.vehicles) ? this.config.vehicles : [];
    const matched = list.find((v) => v.vin === cleanVin) || null;
    this.saveConfig({
      vin: cleanVin,
      selectedPlate: matched ? (matched.plate || '') : '',
    });
    if (!this.isNativeGacSupported()) {
      this.callPcBridgeGac('select-vin', { vin: cleanVin });
    }
    if (matched) {
      this.extractVehicleIdentityFromApi({ data: { vehicle: matched } });
      this.notify();
    }
  }

  async logoutGacNative() {
    if (this.isNativeGacSupported()) {
      await this.callNativeGac('logout', {});
    } else {
      await this.callPcBridgeGac('logout', {});
    }
    this.pendingOtpSession = null;
    this.mockPuzzleTargetX = null;
    this.saveConfig({
      mode: 'demo',
      accessToken: '',
      refreshToken: '',
      gacAuthenticated: false,
      vehicles: [],
    });
    return { ok: true, message: 'ออกจากระบบ GAC Cloud แล้ว' };
  }

  buildOtpRequestPayload(countryCode, phone) {
    const cleanPhone = this.normalizePhoneDigits(phone);
    const intlPhone = cleanPhone.startsWith('0') ? cleanPhone.slice(1) : cleanPhone;
    return {
      mobile: cleanPhone,
      phone: cleanPhone,
      phoneNo: intlPhone,
      countryCode: countryCode || '66',
      areaCode: countryCode || '66',
      scene: 'LOGIN',
      region: this.config.region || 'TH',
      deviceId: this.config.deviceId,
    };
  }

  buildOtpVerifyPayload(countryCode, phone, otpCode, sessionMeta) {
    const cleanPhone = this.normalizePhoneDigits(phone);
    const intlPhone = cleanPhone.startsWith('0') ? cleanPhone.slice(1) : cleanPhone;
    return {
      mobile: cleanPhone,
      phone: cleanPhone,
      phoneNo: intlPhone,
      countryCode: countryCode || '66',
      areaCode: countryCode || '66',
      smsCode: otpCode,
      verifyCode: otpCode,
      otp: otpCode,
      code: otpCode,
      sessionId: (sessionMeta && sessionMeta.sessionId) ? sessionMeta.sessionId : '',
      region: this.config.region || 'TH',
      deviceId: this.config.deviceId,
    };
  }

  extractAuthTokenFromResponse(json) {
    return findFirstValue(json, [
      'data.accessToken',
      'data.token',
      'data.authToken',
      'accessToken',
      'token',
      'data.jwt',
    ]);
  }

  async requestOtp({ countryCode, phone, requestOtpEndpoint, useLocalProxy } = {}) {
    const cleanPhone = this.normalizePhoneDigits(phone);
    const cleanCode = String(countryCode || '66').replace(/^\+/, '').trim() || '66';
    const ep = String(
      requestOtpEndpoint ||
        (this.config.endpoints && this.config.endpoints.requestOtp) ||
        '/app/api/v1/auth/sms/send'
    ).trim();

    if (!cleanPhone || cleanPhone.length < 8) {
      return { ok: false, status: 0, error: 'กรุณากรอกเบอร์มือถือให้ถูกต้อง (เช่น 0812345678)' };
    }

    this.config.countryCode = cleanCode;
    this.config.phone = cleanPhone;
    this.config.accountId = `+${cleanCode} ${cleanPhone}`;
    this.config.authMethod = 'otp';
    if (useLocalProxy !== undefined) {
      this.config.useLocalProxy = Boolean(useLocalProxy);
    }
    this.config.endpoints.requestOtp = ep;

    try {
      const res = await this.gacFetch(this.buildUrl(ep), {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Accept': 'application/json',
          'X-Region': this.config.region || 'TH',
          'X-Device-Id': this.config.deviceId,
        },
        body: JSON.stringify(this.buildOtpRequestPayload(cleanCode, cleanPhone)),
      });

      let json = null;
      try {
        json = await res.json();
      } catch (_) {
        json = null;
      }

      if (!res.ok) {
        const apiMsg = json ? findFirstValue(json, ['message', 'msg', 'error', 'data.message']) : '';
        return {
          ok: false,
          status: res.status || 0,
          canSimulateMock: true,
          error:
            apiMsg ||
            `GAC API ปฏิเสธคำขอ OTP (HTTP ${res.status || 'Error'}) — อาจติด Slider Captcha หรือ Signature ฝั่งแอปศูนย์ สามารถใช้โหมด Access Token หรือทดสอบ OTP จำลอง 123456 ได้ครับ`,
        };
      }

      const sid = json ? findFirstValue(json, ['data.sessionId', 'sessionId', 'data.requestId']) : '';
      this.pendingOtpSession = { sessionId: sid || '', phone: cleanPhone, countryCode: cleanCode };
      return {
        ok: true,
        status: res.status,
        sessionId: sid || '',
        message: `ส่งคำขอ OTP ไปยัง +${cleanCode} ${cleanPhone} สำเร็จ กรุณากรอกรหัส OTP ที่ได้รับ`,
      };
    } catch (err) {
      const isNative = typeof window !== 'undefined' && Boolean(window.AionAndroid);
      if (!isNative) {
        this.pendingOtpSession = { sessionId: `mock_${Date.now()}`, phone: cleanPhone, countryCode: cleanCode };
        return {
          ok: true,
          isMock: true,
          status: 0,
          message: `โหมดทดสอบบน PC: จำลองส่งรหัส OTP ไปที่ +${cleanCode} ${cleanPhone} แล้ว (กรอกรหัส 123456 เพื่อทดสอบ)`,
        };
      }
      return {
        ok: false,
        status: 0,
        error:
          'ส่งคำขอ OTP ไปยัง GAC Cloud ไม่สำเร็จ (' +
          (err && err.message ? err.message : 'Network error') +
          ') — สามารถสลับไปใช้แท็บ Access Token เดิมได้ทันที',
      };
    }
  }

  async verifyOtpLogin({ countryCode, phone, otpCode, verifyOtpEndpoint, useLocalProxy, forceMock } = {}) {
    const cleanPhone = this.normalizePhoneDigits(phone);
    const cleanCode = String(countryCode || '66').replace(/^\+/, '').trim() || '66';
    const cleanOtp = String(otpCode || '').trim();
    const ep = String(
      verifyOtpEndpoint ||
        (this.config.endpoints && this.config.endpoints.verifyOtp) ||
        '/app/api/v1/auth/login/sms'
    ).trim();

    if (!cleanPhone || cleanPhone.length < 8) {
      return { ok: false, status: 0, error: 'กรุณากรอกเบอร์มือถือให้ครบถ้วน' };
    }
    if (!cleanOtp || cleanOtp.length < 4) {
      return { ok: false, status: 0, error: 'กรุณากรอกรหัส OTP ที่ได้รับ (4-6 หลัก)' };
    }

    this.config.countryCode = cleanCode;
    this.config.phone = cleanPhone;
    this.config.accountId = `+${cleanCode} ${cleanPhone}`;
    this.config.authMethod = 'otp';
    if (useLocalProxy !== undefined) {
      this.config.useLocalProxy = Boolean(useLocalProxy);
    }
    this.config.endpoints.verifyOtp = ep;

    const completeMockOtp = () => {
      const mockToken = `gac_th_otp_${Date.now()}`;
      this.saveConfig({
        mode: 'gac_direct',
        authMethod: 'otp',
        countryCode: cleanCode,
        phone: cleanPhone,
        accountId: `+${cleanCode} ${cleanPhone}`,
        accessToken: mockToken,
        gacAuthenticated: true,
      });
      this.pendingOtpSession = null;
      return {
        ok: true,
        isMock: true,
        token: mockToken,
        vin: this.state.spec.vin,
        message: `ยืนยัน OTP (โหมดทดสอบ 123456) สำเร็จสำหรับ +${cleanCode} ${cleanPhone}`,
      };
    };

    if (forceMock) {
      return completeMockOtp();
    }

    try {
      const res = await this.gacFetch(this.buildUrl(ep), {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Accept': 'application/json',
          'X-Region': this.config.region || 'TH',
          'X-Device-Id': this.config.deviceId,
        },
        body: JSON.stringify(
          this.buildOtpVerifyPayload(cleanCode, cleanPhone, cleanOtp, this.pendingOtpSession)
        ),
      });

      let json = null;
      try {
        json = await res.json();
      } catch (_) {
        json = null;
      }

      if (!res.ok || !json) {
        const apiMsg = json ? findFirstValue(json, ['message', 'msg', 'error', 'data.message']) : '';
        return {
          ok: false,
          status: res.status || 0,
          error:
            apiMsg ||
            `ยืนยัน OTP กับ GAC Cloud ไม่สำเร็จ (HTTP ${res.status || 'Error'}) — กรุณาตรวจสอบรหัส OTP หรือใช้ Access Token เดิม`,
        };
      }

      const extractedToken = this.extractAuthTokenFromResponse(json);
      if (!extractedToken || typeof extractedToken !== 'string') {
        const apiMsg = findFirstValue(json, ['message', 'msg', 'error', 'data.message']);
        return {
          ok: false,
          status: res.status,
          error: apiMsg || 'ไม่ได้รับ Access Token จากเซิร์ฟเวอร์ GAC หลังยืนยัน OTP',
        };
      }

      this.pendingOtpSession = null;
      this.saveConfig({
        mode: 'gac_direct',
        authMethod: 'otp',
        countryCode: cleanCode,
        phone: cleanPhone,
        accountId: `+${cleanCode} ${cleanPhone}`,
        accessToken: extractedToken,
        gacAuthenticated: true,
      });
      await this.fetchVehicleProfileFromGac();
      await this.fetchVehicleStatus();
      return {
        ok: true,
        token: extractedToken,
        vin: this.state.spec.vin,
        message: 'ยืนยัน OTP และเชื่อมต่อรถ AION V สำเร็จแล้ว!',
      };
    } catch (err) {
      const isNative = typeof window !== 'undefined' && Boolean(window.AionAndroid);
      if (!isNative && cleanOtp === '123456') {
        return completeMockOtp();
      }
      return {
        ok: false,
        status: 0,
        error:
          'เชื่อมต่อยืนยัน OTP กับ GAC Cloud ไม่สำเร็จ (' +
          (err && err.message ? err.message : 'Network error') +
          ') — สามารถสลับไปใช้ Access Token เดิมได้ทันที',
      };
    }
  }

  async loginWithAccount({ countryCode, account, password, loginEndpoint, useLocalProxy } = {}) {
    const cleanAccount = String(account || '').trim();
    const cleanPass = String(password || '');
    const cleanCode = String(countryCode || '66').replace(/^\+/, '').trim() || '66';
    const ep = String(loginEndpoint || (this.config.endpoints && this.config.endpoints.login) || '/app/api/v1/auth/login').trim();

    if (!cleanAccount || !cleanPass) {
      return { ok: false, status: 0, error: 'กรุณากรอกเบอร์มือถือ/อีเมล และรหัสผ่านบัญชี AION ให้ครบถ้วน' };
    }

    this.config.countryCode = cleanCode;
    this.config.accountId = cleanAccount;
    if (useLocalProxy !== undefined) {
      this.config.useLocalProxy = Boolean(useLocalProxy);
    }
    this.config.endpoints.login = ep;

    try {
      const url = this.buildUrl(ep);
      const payload = {
        account: cleanAccount,
        username: cleanAccount,
        mobile: cleanAccount,
        email: cleanAccount,
        countryCode: cleanCode,
        areaCode: cleanCode,
        password: cleanPass,
        region: this.config.region || 'TH',
        deviceId: this.config.deviceId,
      };
      const res = await this.gacFetch(url, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Accept': 'application/json',
          'X-Region': this.config.region || 'TH',
          'X-Device-Id': this.config.deviceId,
        },
        body: JSON.stringify(payload),
      });

      let json = null;
      try {
        json = await res.json();
      } catch (_) {
        json = null;
      }

      if (!res.ok || !json) {
        const apiMsg = json
          ? findFirstValue(json, ['message', 'msg', 'error', 'data.message'])
          : '';
        return {
          ok: false,
          status: res.status || 0,
          error:
            apiMsg ||
            'เซิร์ฟเวอร์ GAC ต้องยืนยัน OTP/Captcha บนแอปมือถือ หรือ Endpoint เปลี่ยนไป กรุณาล็อกอินผ่านแอป AION แล้ววาง Access Token ด้านล่าง',
        };
      }

      const extractedToken = findFirstValue(json, [
        'data.accessToken',
        'data.token',
        'data.authToken',
        'accessToken',
        'token',
        'data.jwt',
      ]);

      if (!extractedToken || typeof extractedToken !== 'string') {
        const apiMsg = findFirstValue(json, ['message', 'msg', 'error', 'data.message']);
        return {
          ok: false,
          status: res.status,
          error:
            apiMsg ||
            'เซิร์ฟเวอร์ GAC ต้องยืนยัน OTP/Captcha บนแอปมือถือ กรุณาล็อกอินผ่านแอป AION แล้ววาง Access Token ด้านล่าง',
        };
      }

      this.saveConfig({
        mode: 'gac_direct',
        countryCode: cleanCode,
        accountId: cleanAccount,
        accessToken: extractedToken,
        gacAuthenticated: true,
      });

      await this.fetchVehicleProfileFromGac();
      await this.fetchVehicleStatus();
      return {
        ok: true,
        token: extractedToken,
        vin: this.state.spec.vin,
      };
    } catch (err) {
      return {
        ok: false,
        status: 0,
        error:
          'เชื่อมต่อหน้า Auth ของ GAC Cloud ไม่สำเร็จ (' +
          (err && err.message ? err.message : 'Network error') +
          ') — หากระบบ GAC ใช้ OTP/Captcha ให้ใช้เมนูเบอร์โทร + Snap Captcha + SMS OTP ด้านบนครับ',
      };
    }
  }

  /**
   * Updates model spec & exterior color (either manually in Demo/Settings or automatically from GAC API)
   */
  applyLocalModelAndColor(modelId, colorCode, fromApi = false) {
    const model = GAC_THAILAND_MODELS[modelId] || GAC_THAILAND_MODELS.AION_V_602;
    const validColor =
      colorCode && AION_V_COLORS[colorCode] ? colorCode : model.defaultColor || 'VOLCANO_ORANGE';

    this.state.spec.modelId = model.id;
    this.state.spec.modelName = model.displayName;
    this.state.spec.tagline = model.tagline;
    this.state.spec.batteryCapacityKwh = model.batteryCapacityKwh;
    this.state.spec.maxRangeNEDC = model.maxRangeNEDC;
    this.state.spec.maxRangeWLTP = model.maxRangeWLTP;
    this.state.spec.colorCode = validColor;
    this.state.spec.colorName = (AION_V_COLORS[validColor] && AION_V_COLORS[validColor].nameTh) ? AION_V_COLORS[validColor].nameTh : validColor;
    this.state.spec.detectedFromApi = fromApi;

    if (!fromApi) {
      this.config.selectedModelId = model.id;
      this.config.selectedColorCode = validColor;
      this.state.rangeKm = Math.round((this.state.soc / 100) * model.maxRangeNEDC);
      this.state.rangeWltpKm = Math.round((this.state.soc / 100) * model.maxRangeWLTP);
      localStorage.setItem('aion_v_gac_config', JSON.stringify(this.config));
    }
  }

  setCameraAngle(angle) {
    this.state.spec.cameraAngle = angle === 'side' ? 'side' : '34';
    this.notify();
  }

  getResolvedVisual() {
    return resolveVehicleVisual({
      modelId: this.state.spec.modelId,
      colorCode: this.state.spec.colorCode,
      cameraAngle: this.state.spec.cameraAngle,
      apiImageUrl34: this.state.spec.apiImageUrl34,
      apiImageUrlSide: this.state.spec.apiImageUrlSide,
    });
  }

  subscribe(cb) {
    this.listeners.add(cb);
    cb(this.state, this.connectionStatus);
    return () => this.listeners.delete(cb);
  }

  notify() {
    for (const cb of this.listeners) {
      cb(this.state, this.connectionStatus);
    }
  }

  startPolling() {
    this.stopPolling();
    this.fetchVehicleStatus();
    const rawSec = Number(this.config.pollIntervalSec) || 30;
    const minSec = this.config.mode === 'gac_native' ? 30 : 5;
    const ms = Math.max(minSec, rawSec) * 1000;
    this.pollTimer = setInterval(() => this.fetchVehicleStatus(), ms);
  }

  stopPolling() {
    if (this.pollTimer) {
      clearInterval(this.pollTimer);
      this.pollTimer = null;
    }
  }

  restartPolling() {
    this.startPolling();
  }

  buildUrl(endpointPath) {
    const targetUrl = `${this.config.baseUrl.replace(/\/$/, '')}${endpointPath}`;
    if (typeof window !== 'undefined' && window.AionAndroid && typeof window.AionAndroid.httpRequest === 'function') {
      return targetUrl;
    }
    if (this.config.useLocalProxy && this.config.proxyUrl) {
      return `${this.config.proxyUrl}?url=${encodeURIComponent(targetUrl)}`;
    }
    return targetUrl;
  }

  async gacFetch(url, options = {}) {
    if (typeof window !== 'undefined' && window.AionAndroid && typeof window.AionAndroid.httpRequest === 'function') {
      const raw = window.AionAndroid.httpRequest(
        url,
        options.method || 'GET',
        JSON.stringify(options.headers || {}),
        options.body || ''
      );
      const parsed = JSON.parse(raw);
      if (parsed.error && parsed.status === 0) {
        throw new Error(parsed.error);
      }
      return {
        ok: Boolean(parsed.ok),
        status: parsed.status,
        statusText: parsed.statusText || '',
        json: async () => JSON.parse(parsed.body),
      };
    }
    return fetch(url, options);
  }

  buildHeaders() {
    return {
      'Content-Type': 'application/json',
      'Accept': 'application/json',
      'Authorization': this.config.accessToken ? `Bearer ${this.config.accessToken}` : '',
      'token': this.config.accessToken || '',
      'X-Region': this.config.region || 'TH',
      'X-Device-Id': this.config.deviceId,
      'X-VIN': this.config.vin,
    };
  }

  /**
   * Fetches bound vehicle profile (/app/api/v1/vehicle/list) from GAC Cloud
   * to discover VIN, exact model trim (AION V 602 / 500 / Y Plus / Hyptec HT), exterior color, and GAC CDN car image URL!
   */
  async fetchVehicleProfileFromGac() {
    if (this.config.mode === 'demo' || !this.config.endpoints.vehicleList) return;
    try {
      const res = await this.gacFetch(this.buildUrl(this.config.endpoints.vehicleList), {
        method: 'GET',
        headers: this.buildHeaders(),
      });
      if (!res.ok) return;
      const json = await res.json();
      this.extractVehicleIdentityFromApi(json);
      this.profileSyncedFromApi = true;
    } catch (_) {
      // Non-fatal: vehicle/status response can also carry vehicle metadata
    }
  }

  /**
   * Auto-detects vehicle model, color, VIN, and official car render URLs from GAC API JSON
   * Works whether the payload comes from `/vehicle/list` (array of vehicles) or `/vehicle/status`!
   */
  extractVehicleIdentityFromApi(json) {
    if (!json || typeof json !== 'object') return;
    const fm = this.config.fieldMap;

    // If `/vehicle/list` returned a list of bound vehicles, pick matching VIN or first bound car
    let vehicleNode = json;
    const listCandidates =
      getByPath(json, 'data.list') ||
      getByPath(json, 'data.vehicles') ||
      (Array.isArray(json.data) ? json.data : null);

    if (Array.isArray(listCandidates) && listCandidates.length > 0) {
      const matchedByVin = listCandidates.find(
        (v) => v && v.vin && String(v.vin).toUpperCase() === String(this.config.vin).toUpperCase()
      );
      vehicleNode = { data: { vehicle: matchedByVin || listCandidates[0] }, ...(matchedByVin || listCandidates[0]) };
    }

    // 1. Auto-populate VIN if API returned it
    const apiVin = findFirstValue(vehicleNode, ['vin', 'data.vehicle.vin', 'data.vin']);
    if (apiVin && typeof apiVin === 'string' && apiVin.length >= 10) {
      this.state.spec.vin = apiVin;
    }

    // 2. Extract direct official car image URLs from GAC TSP response
    const img34 = findFirstValue(vehicleNode, [
      fm.vehicleImg34,
      fm.vehicleImgAlt,
      'vehicleImg',
      'carImg',
      'modelImgUrl',
      'carImageUrl',
      'picUrl',
      'exteriorImgUrl',
      'data.vehicleImg',
      'data.carImg',
      'data.modelImgUrl',
      'data.vehicle.carImg',
      'data.vehicle.picUrl',
    ]);
    if (typeof img34 === 'string' && /^https?:\/\//i.test(img34)) {
      this.state.spec.apiImageUrl34 = img34;
    }

    const imgSide = findFirstValue(vehicleNode, [
      fm.vehicleImgSide,
      'sideImgUrl',
      'profileImgUrl',
      'data.sideImgUrl',
      'data.vehicle.sideImgUrl',
    ]);
    if (typeof imgSide === 'string' && /^https?:\/\//i.test(imgSide)) {
      this.state.spec.apiImageUrlSide = imgSide;
    }

    // 3. Extract model / series name & match to Official GAC Thailand spec
    const rawModel = findFirstValue(vehicleNode, [
      fm.modelName,
      fm.seriesName,
      fm.modelCode,
      'modelName',
      'seriesName',
      'vehicleModelName',
      'modelCode',
      'seriesCode',
      'vehicleType',
      'data.modelName',
      'data.seriesName',
      'data.vehicle.vehicleModelName',
    ]);

    const rawColor = findFirstValue(vehicleNode, [
      fm.colorName,
      fm.colorCode,
      'colorName',
      'exteriorColor',
      'bodyColor',
      'colorCode',
      'data.colorName',
      'data.vehicle.exteriorColor',
    ]);

    const matchedModel = matchGacModelFromApi(rawModel, this.state.rangeKm);
    const matchedColor = matchGacColorFromApi(rawColor);

    if (matchedModel || matchedColor) {
      this.applyLocalModelAndColor(
        matchedModel ? matchedModel.id : this.state.spec.modelId,
        matchedColor || this.state.spec.colorCode,
        true
      );
      // Preserve exact trim string from GAC API if provided (e.g. "AION V 602 Luxury")
      if (typeof rawModel === 'string' && rawModel.trim().length > 2) {
        this.state.spec.modelName = rawModel.trim();
      }
    }
  }

  applyNativeTelemetry(s) {
    if (!s || typeof s !== 'object') return;
    if (typeof s.soc === 'number') {
      this.state.soc = s.soc;
      this.state.rangeKm = typeof s.rangeKm === 'number'
        ? Math.round(s.rangeKm)
        : Math.round((s.soc / 100) * this.state.spec.maxRangeNEDC);
      this.state.rangeWltpKm = Math.round(
        this.state.rangeKm * (this.state.spec.maxRangeWLTP / this.state.spec.maxRangeNEDC)
      );
    } else if (typeof s.rangeKm === 'number') {
      this.state.rangeKm = Math.round(s.rangeKm);
    }
    if (typeof s.odometerKm === 'number') this.state.odometerKm = Math.round(s.odometerKm);
    if (typeof s.consumptionKwh100 === 'number') this.state.consumptionKwh100 = s.consumptionKwh100;
    if (typeof s.outsideTempC === 'number') this.state.outsideTempC = s.outsideTempC;
    if (typeof s.isCharging === 'boolean') this.state.isCharging = s.isCharging;
    if (typeof s.chargePowerKw === 'number') this.state.chargePowerKw = s.chargePowerKw;
    if (typeof s.hvVoltage === 'number') this.state.hvVoltage = s.hvVoltage;
    if (typeof s.chargeRemainMin === 'number') this.state.chargeRemainMin = s.chargeRemainMin;
    if (typeof s.batteryTempC === 'number') this.state.batteryTempC = s.batteryTempC;
    if (typeof s.auxVoltage === 'number') this.state.auxVoltage = s.auxVoltage;
    if (typeof s.pm25 === 'number') this.state.pm25 = s.pm25;
    if (typeof s.cabinTempC === 'number') this.state.hvac.cabinTempC = s.cabinTempC;
    if (typeof s.isLocked === 'boolean') this.state.isLocked = s.isLocked;
    if (typeof s.windowsOpen === 'boolean') this.state.windowsOpen = s.windowsOpen;
    if (typeof s.acOn === 'boolean') this.state.hvac.acOn = s.acOn;
    if (typeof s.acTargetTempC === 'number') this.state.hvac.targetTempC = s.acTargetTempC;

    if (s.doors && typeof s.doors === 'object') {
      for (const k of ['fl', 'fr', 'rl', 'rr', 'trunk', 'hood']) {
        if (typeof s.doors[k] === 'boolean') this.state.doors[k] = s.doors[k];
      }
    }
    if (typeof s.pluggedIn === 'boolean') {
      this.state.doors.chargePort = s.pluggedIn;
    }

    if (s.fridgeFitted) {
      if (s.fridgeMode === 'off') {
        this.state.fridge.on = false;
      } else if (s.fridgeMode) {
        this.state.fridge.on = true;
        this.state.fridge.mode =
          s.fridgeMode === 'freeze' ? 'FREEZE' : s.fridgeMode === 'heat' ? 'WARM' : 'COOL';
      }
      if (typeof s.fridgeTempC === 'number') this.state.fridge.tempC = s.fridgeTempC;
      if (s.fridgeKeepMode) this.state.fridge.keepMode = s.fridgeKeepMode;
      if (typeof s.fridgeKeepMinutes === 'number') this.state.fridge.keepMinutes = s.fridgeKeepMinutes;
    }

    if (s.tpms && typeof s.tpms === 'object') {
      for (const slot of ['fl', 'fr', 'rl', 'rr']) {
        const t = s.tpms[slot];
        if (!t) continue;
        if (typeof t.psi === 'number') this.state.tpms[slot].psi = t.psi;
        if (typeof t.tempC === 'number') this.state.tpms[slot].tempC = t.tempC;
      }
    }
  }

  async fetchVehicleStatus(options = {}) {
    const manual = Boolean(options && options.manual);
    if (this.fetchInFlight) {
      return { ok: false, skipped: true, reason: 'in_flight' };
    }
    const now = Date.now();
    if (this.config.mode !== 'demo') {
      if (typeof navigator !== 'undefined' && navigator.onLine === false) {
        this.connectionStatus = {
          connected: false,
          mode: this.config.mode,
          lastSync: this.connectionStatus.lastSync,
          latencyMs: 0,
          error: 'ออฟไลน์ — แสดงข้อมูลล่าสุดที่บันทึกไว้',
        };
        this.notify();
        return { ok: false, offline: true, error: this.connectionStatus.error };
      }
      if (now < this.rateLimitUntilMs) {
        const waitSec = Math.max(1, Math.ceil((this.rateLimitUntilMs - now) / 1000));
        this.connectionStatus = {
          connected: false,
          mode: this.config.mode,
          lastSync: this.connectionStatus.lastSync,
          latencyMs: 0,
          error: `GAC จำกัดความถี่ชั่วคราว — กรุณารออีก ${waitSec} วินาที`,
        };
        this.notify();
        return { ok: false, rateLimited: true, retryAfterSec: waitSec, error: this.connectionStatus.error };
      }
      if (!manual && now < this.backoffUntilMs) {
        return { ok: false, skipped: true, reason: 'backoff' };
      }
    }

    const start = performance.now();
    this.fetchInFlight = true;
    try {

    if (this.config.mode === 'gac_native') {
      if (this.isNativeGacSupported()) {
        const ns = this.getNativeSessionStatus();
        if (!ns || !ns.authenticated) {
          this.connectionStatus = {
            connected: false,
            mode: 'gac_native',
            lastSync: new Date(),
            latencyMs: 0,
            error: 'กรุณาล็อกอิน GAC International (เบอร์โทร + จิ๊กซอว์ + OTP)',
          };
          this.notify();
          return { ok: false, error: this.connectionStatus.error };
        }
        const res = await this.callNativeGac('getStatus', { vin: this.config.vin });
        const latencyMs = Math.round(performance.now() - start);
        if (res && res.ok && res.status) {
          this.consecutiveFailures = 0;
          this.backoffUntilMs = 0;
          this.rateLimitUntilMs = 0;
          this.applyNativeTelemetry(res.status);
          this.connectionStatus = {
            connected: true,
            mode: 'gac_native',
            lastSync: new Date(),
            latencyMs,
            error: null,
          };
          this.notify();
          return { ok: true, source: 'gac_native', status: res.status };
        }
        if (res && res.rateLimited) {
          const waitSec = Math.max(10, Math.min(3600, Number(res.retryAfterSec) || 60));
          this.rateLimitUntilMs = Date.now() + waitSec * 1000;
          this.backoffUntilMs = Math.max(this.backoffUntilMs, this.rateLimitUntilMs);
        } else if (!res || !res.authExpired) {
          this.consecutiveFailures += 1;
          const backoffSec = Math.min(300, 30 * (2 ** Math.min(this.consecutiveFailures - 1, 4)));
          this.backoffUntilMs = Date.now() + backoffSec * 1000;
        }
        this.connectionStatus = {
          connected: false,
          mode: 'gac_native',
          lastSync: new Date(),
          latencyMs,
          error: (res && res.error) ? res.error : 'ดึงสถานะรถจาก GAC ไม่สำเร็จ',
        };
        this.notify();
        return { ok: false, error: this.connectionStatus.error };
      }

      // Standalone PC bridge (/api/gac/status) when running on http://localhost:8787
      const bridgeRes = await this.callPcBridgeGac('status', { vin: this.config.vin });
      if (bridgeRes && bridgeRes.ok && bridgeRes.status) {
        this.consecutiveFailures = 0;
        this.backoffUntilMs = 0;
        this.rateLimitUntilMs = 0;
        this.applyNativeTelemetry(bridgeRes.status);
        this.connectionStatus = {
          connected: true,
          mode: 'gac_native',
          lastSync: new Date(),
          latencyMs: Math.round(performance.now() - start),
          error: null,
        };
        this.notify();
        return { ok: true, source: 'gac_pc_bridge', status: bridgeRes.status };
      }

      // PC Preview fallback when running on http://localhost:8787
      this.connectionStatus = {
        connected: true,
        mode: 'gac_native',
        lastSync: new Date(),
        latencyMs: Math.round(35 + Math.random() * 20),
        error: null,
      };
      this.notify();
      return { ok: true, source: 'gac_native_mock', state: this.state };
    }

    if (this.config.mode === 'demo') {
      if (this.state.isCharging && this.state.soc < 100) {
        this.state.chargePowerKw = 68.4 + Number((Math.random() * 1.8 - 0.9).toFixed(1));
        this.state.soc = Math.min(100, Number((this.state.soc + 0.1).toFixed(1)));
        this.state.rangeKm = Math.round((this.state.soc / 100) * this.state.spec.maxRangeNEDC);
        this.state.rangeWltpKm = Math.round((this.state.soc / 100) * this.state.spec.maxRangeWLTP);
        const remainKwh = ((100 - this.state.soc) / 100) * this.state.spec.batteryCapacityKwh;
        this.state.chargeRemainMin = Math.max(1, Math.round((remainKwh / this.state.chargePowerKw) * 60));
      } else if (!this.state.isCharging) {
        this.state.chargePowerKw = 0;
        this.state.chargeRemainMin = 0;
      }

      if (this.state.hvac.acOn) {
        const diff = this.state.hvac.targetTempC - this.state.hvac.cabinTempC;
        if (Math.abs(diff) > 0.2) {
          this.state.hvac.cabinTempC = Number((this.state.hvac.cabinTempC + Math.sign(diff) * 0.2).toFixed(1));
        }
      }

      this.connectionStatus = {
        connected: true,
        mode: 'demo',
        lastSync: new Date(),
        latencyMs: Math.round(28 + Math.random() * 20),
        error: null,
      };
      this.notify();
      return { ok: true, source: 'demo', state: this.state };
    }

    if (!this.config.accessToken && this.config.mode === 'gac_direct') {
      this.connectionStatus = {
        connected: false,
        mode: this.config.mode,
        lastSync: new Date(),
        latencyMs: 0,
        error: 'กรุณาเข้าสู่ระบบ GAC International ด้วยเบอร์โทร + Snap Captcha + SMS OTP หรือสลับเป็นโหมด Demo',
      };
      this.notify();
      return { ok: false, error: this.connectionStatus.error };
    }

    try {
      // First sync vehicle profile (/vehicle/list) once per session to fetch modelCode, colorCode, and vehicleImg URL
      if (!this.profileSyncedFromApi) {
        await this.fetchVehicleProfileFromGac();
      }

      const url = `${this.buildUrl(this.config.endpoints.vehicleStatus)}${
        this.config.endpoints.vehicleStatus.includes('?') ? '&' : '?'
      }vin=${encodeURIComponent(this.config.vin)}`;

      const res = await this.gacFetch(url, {
        method: 'GET',
        headers: this.buildHeaders(),
      });

      const latencyMs = Math.round(performance.now() - start);
      if (res.status === 429) {
        const retryHdr = res.headers && typeof res.headers.get === 'function' ? res.headers.get('Retry-After') : null;
        const parsedSec = Number(retryHdr);
        const waitSec = Number.isFinite(parsedSec) && parsedSec > 0 ? Math.min(3600, Math.max(10, Math.ceil(parsedSec))) : 60;
        this.rateLimitUntilMs = Date.now() + waitSec * 1000;
        this.backoffUntilMs = Math.max(this.backoffUntilMs, this.rateLimitUntilMs);
        throw new Error(`HTTP 429 (จำกัดความถี่ รอ ${waitSec} วิ)`);
      }
      if (!res.ok) {
        throw new Error(`HTTP ${res.status} (${res.statusText})`);
      }

      const json = await res.json();
      this.consecutiveFailures = 0;
      this.backoffUntilMs = 0;
      this.rateLimitUntilMs = 0;
      this.extractVehicleIdentityFromApi(json);
      this.applyRemotePayload(json);

      this.connectionStatus = {
        connected: true,
        mode: this.config.mode,
        lastSync: new Date(),
        latencyMs,
        error: null,
        lastRawSample: json,
      };
      this.notify();
      return { ok: true, source: this.config.mode, raw: json };
    } catch (err) {
      if (Date.now() >= this.rateLimitUntilMs) {
        this.consecutiveFailures += 1;
        const backoffSec = Math.min(300, 30 * (2 ** Math.min(this.consecutiveFailures - 1, 4)));
        this.backoffUntilMs = Date.now() + backoffSec * 1000;
      }
      this.connectionStatus = {
        connected: false,
        mode: this.config.mode,
        lastSync: new Date(),
        latencyMs: Math.round(performance.now() - start),
        error: `เชื่อมต่อ GAC Cloud ไม่สำเร็จ: ${err.message}`,
      };
      this.notify();
      return { ok: false, error: err.message };
    }
    } finally {
      this.fetchInFlight = false;
    }
  }

  applyRemotePayload(json) {
    const fm = this.config.fieldMap;
    const soc = Number(getByPath(json, fm.soc, this.state.soc));
    this.state.soc = Number.isFinite(soc) ? soc : this.state.soc;

    const rangeKm = Number(
      getByPath(json, fm.rangeKm, Math.round((this.state.soc / 100) * this.state.spec.maxRangeNEDC))
    );
    this.state.rangeKm = Number.isFinite(rangeKm) ? rangeKm : this.state.rangeKm;
    this.state.rangeWltpKm = Math.round(
      this.state.rangeKm * (this.state.spec.maxRangeWLTP / this.state.spec.maxRangeNEDC)
    );

    const chargingRaw = getByPath(json, fm.isCharging, this.state.isCharging);
    this.state.isCharging = chargingRaw === true || chargingRaw === 1 || chargingRaw === 'CHARGING';

    this.state.chargePowerKw = Number(getByPath(json, fm.chargePowerKw, this.state.chargePowerKw)) || 0;
    this.state.chargeRemainMin = Number(getByPath(json, fm.chargeRemainMin, this.state.chargeRemainMin)) || 0;
    this.state.batteryTempC = Number(getByPath(json, fm.batteryTempC, this.state.batteryTempC)) || 31;
    this.state.hvVoltage = Number(getByPath(json, fm.voltageV, this.state.hvVoltage)) || 396;
    this.state.odometerKm = Number(getByPath(json, fm.odometerKm, this.state.odometerKm)) || this.state.odometerKm;

    const locked = getByPath(json, fm.isLocked, undefined);
    if (locked !== undefined) this.state.isLocked = Boolean(locked === true || locked === 1 || locked === 'LOCKED');

    const doorKeys = [
      ['fl', fm.doorFL],
      ['fr', fm.doorFR],
      ['rl', fm.doorRL],
      ['rr', fm.doorRR],
      ['trunk', fm.trunkOpen],
      ['chargePort', fm.chargePortOpen],
    ];
    for (const [key, path] of doorKeys) {
      const val = getByPath(json, path, undefined);
      if (val !== undefined) this.state.doors[key] = Boolean(val === true || val === 1 || val === 'OPEN');
    }

    const win = getByPath(json, fm.windowsOpen, undefined);
    if (win !== undefined) this.state.windowsOpen = Boolean(win);

    const acOn = getByPath(json, fm.acOn, undefined);
    if (acOn !== undefined) this.state.hvac.acOn = Boolean(acOn);
    const acTemp = Number(getByPath(json, fm.acTempC, NaN));
    if (Number.isFinite(acTemp)) this.state.hvac.targetTempC = acTemp;
    const cabinTemp = Number(getByPath(json, fm.cabinTempC, NaN));
    if (Number.isFinite(cabinTemp)) this.state.hvac.cabinTempC = cabinTemp;

    const tires = [
      ['fl', fm.tireFL_Psi, fm.tireFL_Temp],
      ['fr', fm.tireFR_Psi, fm.tireFR_Temp],
      ['rl', fm.tireRL_Psi, fm.tireRL_Temp],
      ['rr', fm.tireRR_Psi, fm.tireRR_Temp],
    ];
    for (const [tKey, pPath, tempPath] of tires) {
      let pVal = Number(getByPath(json, pPath, NaN));
      if (Number.isFinite(pVal)) {
        if (pVal > 100) pVal = Number((pVal * 0.145038).toFixed(1));
        else if (pVal < 10) pVal = Number((pVal * 14.5038).toFixed(1));
        this.state.tpms[tKey].psi = pVal;
      }
      const tVal = Number(getByPath(json, tempPath, NaN));
      if (Number.isFinite(tVal)) {
        this.state.tpms[tKey].tempC = tVal;
      }
    }
  }

  async sendCommand(command, params = {}) {
    const prevLock = this.state.isLocked;
    const prevTrunk = this.state.doors.trunk;
    const prevWindows = this.state.windowsOpen;
    const prevAcOn = this.state.hvac.acOn;
    const prevAcTemp = this.state.hvac.targetTempC;
    const prevHazard = this.state.hazardOn;
    const prevFridge = { ...this.state.fridge };

    this.applyOptimisticCommand(command, params);
    this.notify();

    if (this.config.mode === 'demo') {
      return { ok: true, simulated: true, command };
    }

    if (this.config.mode === 'gac_native') {
      if (!this.isNativeGacSupported()) {
        return { ok: true, simulated: true, command };
      }
      let nativeCmd = null;
      let nativeParams = {};
      if (command === 'TOGGLE_LOCK') nativeCmd = this.state.isLocked ? 'lock' : 'unlock';
      else if (command === 'TOGGLE_TRUNK') nativeCmd = this.state.doors.trunk ? 'tailgate-open' : 'tailgate-close';
      else if (command === 'TOGGLE_WINDOWS') nativeCmd = this.state.windowsOpen ? 'window-open' : 'window-close';
      else if (command === 'TOGGLE_AC') {
        nativeCmd = this.state.hvac.acOn ? 'aircon-on' : 'aircon-off';
        nativeParams = { temperature: this.state.hvac.targetTempC, minutes: 30 };
      } else if (command === 'SET_AC_TEMP') {
        nativeCmd = 'aircon-temperature';
        nativeParams = { temperature: this.state.hvac.targetTempC };
      } else if (command === 'TOGGLE_HAZARD') nativeCmd = this.state.hazardOn ? 'flash-on' : 'flash-off';
      else if (command === 'SET_FRIDGE') {
        if (!this.state.fridge.on) {
          nativeCmd = 'fridge-off';
        } else {
          nativeCmd = 'fridge-on';
          nativeParams = {
            mode: this.state.fridge.mode === 'WARM' ? 'heat' : this.state.fridge.mode === 'FREEZE' ? 'freeze' : 'refrigerate',
            temperature: this.state.fridge.tempC,
          };
        }
      } else if (command === 'CYCLE_TPMS_UNIT') {
        return { ok: true, local: true, command };
      }

      if (!nativeCmd) {
        return { ok: true, local: true, command };
      }
      const res = await this.callNativeGac('sendCommand', {
        vin: this.config.vin,
        command: nativeCmd,
        params: nativeParams,
      });
      if (!res || !res.ok) {
        // Roll back optimistic state when the car refuses the command
        this.state.isLocked = prevLock;
        this.state.doors.trunk = prevTrunk;
        this.state.windowsOpen = prevWindows;
        this.state.hvac.acOn = prevAcOn;
        this.state.hvac.targetTempC = prevAcTemp;
        this.state.hazardOn = prevHazard;
        this.state.fridge = prevFridge;
        this.notify();
        return { ok: false, error: (res && res.error) ? res.error : 'สั่งงานรถไม่สำเร็จ' };
      }
      return res;
    }

    try {
      const url = this.buildUrl(this.config.endpoints.remoteControl);
      const res = await this.gacFetch(url, {
        method: 'POST',
        headers: this.buildHeaders(),
        body: JSON.stringify({
          vin: this.config.vin,
          command,
          params,
          timestamp: Date.now(),
        }),
      });
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const data = await res.json();
      return { ok: true, data };
    } catch (err) {
      return { ok: false, error: err.message };
    }
  }

  applyOptimisticCommand(command, params) {
    switch (command) {
      case 'TOGGLE_LOCK':
        this.state.isLocked = !this.state.isLocked;
        if (this.state.isLocked) {
          this.state.doors.fl = false;
          this.state.doors.fr = false;
          this.state.doors.rl = false;
          this.state.doors.rr = false;
        }
        break;
      case 'TOGGLE_TRUNK':
        this.state.doors.trunk = !this.state.doors.trunk;
        break;
      case 'TOGGLE_CHARGE_PORT':
        this.state.doors.chargePort = !this.state.doors.chargePort;
        if (!this.state.doors.chargePort) this.state.isCharging = false;
        break;
      case 'TOGGLE_CHARGING_SIM':
        this.state.isCharging = !this.state.isCharging;
        if (this.state.isCharging) {
          this.state.doors.chargePort = true;
          this.state.chargePowerKw = 68.5;
          const remainKwh = ((100 - this.state.soc) / 100) * this.state.spec.batteryCapacityKwh;
          this.state.chargeRemainMin = Math.max(1, Math.round((remainKwh / 68.5) * 60));
        } else {
          this.state.chargePowerKw = 0;
          this.state.chargeRemainMin = 0;
        }
        break;
      case 'TOGGLE_DOOR':
        if (params.door && Object.prototype.hasOwnProperty.call(this.state.doors, params.door)) {
          this.state.doors[params.door] = !this.state.doors[params.door];
          if (this.state.doors[params.door]) this.state.isLocked = false;
        }
        break;
      case 'TOGGLE_WINDOWS':
        this.state.windowsOpen = !this.state.windowsOpen;
        break;
      case 'TOGGLE_AC':
        this.state.hvac.acOn = !this.state.hvac.acOn;
        break;
      case 'SET_AC_TEMP':
        if (typeof params.temp === 'number') {
          this.state.hvac.targetTempC = Math.min(30, Math.max(16, Number(params.temp.toFixed(1))));
        }
        break;
      case 'TOGGLE_HAZARD':
        this.state.hazardOn = !this.state.hazardOn;
        break;
      case 'CYCLE_TPMS_UNIT': {
        const order = ['PSI', 'BAR', 'KPA'];
        const idx = order.indexOf(this.state.tpmsUnit);
        this.state.tpmsUnit = order[(idx + 1) % order.length];
        break;
      }
      case 'SET_FRIDGE': {
        if (params && params.cycle) {
          if (!this.state.fridge.on) {
            this.state.fridge = { ...this.state.fridge, on: true, mode: 'COOL', tempC: 3.0 };
          } else if (this.state.fridge.mode === 'COOL') {
            this.state.fridge = { ...this.state.fridge, on: true, mode: 'WARM', tempC: 42.0 };
          } else if (this.state.fridge.mode === 'WARM') {
            this.state.fridge = { ...this.state.fridge, on: true, mode: 'FREEZE', tempC: -12.0 };
          } else {
            this.state.fridge = { ...this.state.fridge, on: false };
          }
        } else if (params) {
          this.state.fridge = {
            ...this.state.fridge,
            on: params.on !== undefined ? Boolean(params.on) : true,
            mode: params.mode || this.state.fridge.mode,
            tempC: typeof params.tempC === 'number' ? params.tempC : this.state.fridge.tempC,
          };
        }
        break;
      }
      default:
        break;
    }
  }

  formatPressure(psi) {
    if (this.state.tpmsUnit === 'BAR') return (psi / 14.5038).toFixed(2);
    if (this.state.tpmsUnit === 'KPA') return Math.round(psi * 6.89476).toString();
    return psi.toFixed(1);
  }
}
