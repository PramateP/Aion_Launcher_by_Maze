import { GacCloudClient } from './gac-client.js';
import { AION_V_COLORS, GAC_THAILAND_MODELS } from './vehicle-catalog.js';
import {
  AndroidBoxBridge,
  AI_BOX_PERMISSION_STEPS,
  parseSplitLeftPercent,
  formatSplitRatio,
} from './android-bridge.js';
import { NetworkStatusManager } from './network-manager.js';

const gac = new GacCloudClient();
const androidBridge = new AndroidBoxBridge();
const netManager = new NetworkStatusManager();
const APP_VERSION = androidBridge.getAppVersion();
const currentLayout = 'rhd';
let currentTheme = androidBridge.getThemeMode();

const appVersionTag = document.getElementById('app-version-tag');
if (appVersionTag) {
  appVersionTag.textContent = `v${APP_VERSION}`;
}

const THEME_SUN_SVG = '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41"/></svg>';
const THEME_MOON_SVG = '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>';

function applyThemeMode(mode) {
  currentTheme = mode === 'light' ? 'light' : 'dark';
  document.documentElement.setAttribute('data-theme', currentTheme);
  const metaTheme = document.getElementById('meta-theme-color');
  if (metaTheme) {
    metaTheme.setAttribute('content', currentTheme === 'light' ? '#F5FAFC' : '#0F1417');
  }
  const iconWrap = document.getElementById('theme-icon-wrap');
  const labelEl = document.getElementById('theme-toggle-label');
  const toggleBtn = document.getElementById('btn-theme-toggle');
  if (iconWrap) {
    iconWrap.innerHTML = currentTheme === 'light' ? THEME_SUN_SVG : THEME_MOON_SVG;
  }
  if (labelEl) {
    labelEl.textContent = currentTheme === 'light' ? 'โหมดสว่าง' : 'โหมดมืด';
  }
  if (toggleBtn) {
    toggleBtn.setAttribute('aria-pressed', currentTheme === 'light' ? 'true' : 'false');
  }
}

applyThemeMode(currentTheme);

// ==================== TOAST HELPER ====================
let toastTimer = null;
function showToast(msg) {
  const el = document.getElementById('cockpit-toast');
  if (!el) return;
  el.textContent = msg;
  el.classList.remove('hidden');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => el.classList.add('hidden'), 3200);
}

// ==================== CLOCK & THAI DATE ====================
const THAI_DAYS = ['อา.', 'จ.', 'อ.', 'พ.', 'พฤ.', 'ศ.', 'ส.'];
const THAI_MONTHS = ['ม.ค.', 'ก.พ.', 'มี.ค.', 'เม.ย.', 'พ.ค.', 'มิ.ย.', 'ก.ค.', 'ส.ค.', 'ก.ย.', 'ต.ค.', 'พ.ย.', 'ธ.ค.'];

function updateClock() {
  const now = new Date();
  const hh = String(now.getHours()).padStart(2, '0');
  const mm = String(now.getMinutes()).padStart(2, '0');
  document.getElementById('hud-time').textContent = `${hh}:${mm}`;
  document.getElementById('hud-date').textContent =
    `${THAI_DAYS[now.getDay()]} ${now.getDate()} ${THAI_MONTHS[now.getMonth()]}`;
}
setInterval(updateClock, 1000);
updateClock();

// ==================== LIVE WEATHER (OPEN-METEO) ====================
const WEATHER_MAP = {
  0: ['☀️', 'ท้องฟ้าแจ่มใส'],
  1: ['🌤️', 'แดดออกบางส่วน'],
  2: ['⛅', 'มีเมฆบางส่วน'],
  3: ['☁️', 'เมฆมาก'],
  45: ['🌫️', 'มีหมอก'],
  51: ['🌦️', 'ฝนปรอย'],
  61: ['🌧️', 'ฝนตก'],
  80: ['🌦️', 'ฝนฟ้าคะนองบางแห่ง'],
  95: ['⛈️', 'พายุฝนฟ้าคะนอง'],
};
let latestOutsideTempC = 32;

async function refreshWeather(lat = 13.7563, lon = 100.5018, cityName = 'กรุงเทพฯ') {
  try {
    const url = `https://api.open-meteo.com/v1/forecast?latitude=${lat}&longitude=${lon}&current=temperature_2m,weather_code,precipitation_probability&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto&forecast_days=2`;
    const res = await fetch(url);
    if (!res.ok) return;
    const data = await res.json();
    const cur = data && data.current;
    const daily = data && data.daily;
    if (cur) {
      const temp = Math.round(cur.temperature_2m);
      latestOutsideTempC = temp;
      const code = cur.weather_code;
      const rain = cur.precipitation_probability !== undefined ? cur.precipitation_probability : ((daily && daily.precipitation_probability_max && daily.precipitation_probability_max[0]) || 0);
      const tMin = daily && daily.temperature_2m_min && daily.temperature_2m_min.length > 1 ? Math.round(daily.temperature_2m_min[1]) : temp - 6;
      const tMax = daily && daily.temperature_2m_max && daily.temperature_2m_max.length > 1 ? Math.round(daily.temperature_2m_max[1]) : temp + 1;
      const [emoji] = WEATHER_MAP[code] || ['⛅', 'ปกติ'];
      document.getElementById('weather-icon').textContent = emoji;
      document.getElementById('weather-temp').textContent = `${temp}°C`;
      document.getElementById('weather-city').textContent = cityName;
      const rainEl = document.getElementById('weather-rain');
      if (rainEl) rainEl.textContent = `💧 ฝน ${rain}%`;
      const tomEl = document.getElementById('weather-tomorrow');
      if (tomEl) tomEl.textContent = `พรุ่งนี้ ${tMin}–${tMax}°C`;
      const outEl = document.getElementById('hud-outside-temp');
      if (outEl) {
        outEl.textContent = `${temp}°C`;
      }
    }
  } catch (_) {
    // Keep clean offline default if AI Box has no internet yet
  }
}
refreshWeather();

document.getElementById('weather-pill').addEventListener('click', () => {
  if ('geolocation' in navigator) {
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        refreshWeather(pos.coords.latitude, pos.coords.longitude, 'พิกัดรถปัจจุบัน');
        showToast('อัปเดตสภาพอากาศตามพิกัด GPS รถเรียบร้อย');
      },
      () => {
        refreshWeather(13.7563, 100.5018, 'กรุงเทพฯ');
        showToast('อัปเดตสภาพอากาศ (กรุงเทพฯ)');
      },
      { timeout: 4000 }
    );
  }
});

// ==================== RHD DRIVER ORIENTATION (THAILAND ONLY), FULLSCREEN & FLOATING ASSIST ====================
function applyDriverLayoutClass() {
  const shell = document.getElementById('cockpit-app');
  if (!shell) return;
  shell.classList.remove('lhd-layout');
  shell.classList.add('rhd-layout');
}

applyDriverLayoutClass();

document.getElementById('btn-theme-toggle').addEventListener('click', () => {
  const nextTheme = currentTheme === 'light' ? 'dark' : 'light';
  androidBridge.saveThemeMode(nextTheme);
  applyThemeMode(nextTheme);
  gac.notify();
  showToast(
    nextTheme === 'light'
      ? 'สลับเป็นโหมดสว่าง (Material Design 3 Light Mode)'
      : 'สลับเป็นโหมดมืด (Material Design 3 Dark Mode)'
  );
});

(function initFloatingQuickAssistUI() {
  const toggleBtn = document.getElementById('btn-floating-assist-toggle');
  const mockWrap = document.getElementById('mock-floating-assist');
  const mockOrb = document.getElementById('mock-assist-orb');
  const mockMenu = document.getElementById('mock-assist-menu');
  const mockBack = document.getElementById('mock-assist-back');
  const mockHome = document.getElementById('mock-assist-home');

  function syncFloatingAssistState() {
    const enabled = androidBridge.isFloatingAssistEnabled();
    if (toggleBtn) {
      toggleBtn.classList.toggle('active', enabled);
      toggleBtn.setAttribute('aria-pressed', enabled ? 'true' : 'false');
    }
    if (mockWrap) {
      mockWrap.classList.toggle('hidden', androidBridge.isNativeApk || !enabled);
    }
  }

  function closeTopmostModalForMock() {
    const modals = Array.from(document.querySelectorAll('.modal-backdrop'));
    for (let i = modals.length - 1; i >= 0; i -= 1) {
      if (!modals[i].classList.contains('hidden')) {
        modals[i].classList.add('hidden');
        return true;
      }
    }
    return false;
  }

  if (toggleBtn) {
    toggleBtn.addEventListener('click', () => {
      const next = !androidBridge.isFloatingAssistEnabled();
      const res = androidBridge.setFloatingAssistEnabled(next);
      syncFloatingAssistState();
      if (res && res.message) {
        showToast(res.message);
      }
      if (res && res.needsAccessibility) {
        openPermissionsWizard('splitHelper');
      } else if (res && res.needsOverlayPermission) {
        openPermissionsWizard('overlay');
      }
    });
  }

  window.addEventListener('aion-accessibility-changed', () => {
    syncFloatingAssistState();
  });

  if (mockWrap && mockOrb && mockMenu) {
    let dragging = false;
    let moved = false;
    let startX = 0;
    let startY = 0;
    let startLeft = 0;
    let startTop = 0;

    mockOrb.addEventListener('pointerdown', (e) => {
      dragging = true;
      moved = false;
      startX = e.clientX;
      startY = e.clientY;
      const rect = mockWrap.getBoundingClientRect();
      startLeft = rect.left;
      startTop = rect.top;
      mockWrap.style.right = 'auto';
      mockWrap.style.bottom = 'auto';
      mockWrap.style.left = `${Math.round(startLeft)}px`;
      mockWrap.style.top = `${Math.round(startTop)}px`;
      if (typeof mockOrb.setPointerCapture === 'function') {
        try { mockOrb.setPointerCapture(e.pointerId); } catch (_) {}
      }
    });

    window.addEventListener('pointermove', (e) => {
      if (!dragging) return;
      const dx = e.clientX - startX;
      const dy = e.clientY - startY;
      if (Math.abs(dx) > 6 || Math.abs(dy) > 6) {
        moved = true;
      }
      const nextLeft = Math.max(8, Math.min(window.innerWidth - 64, startLeft + dx));
      const nextTop = Math.max(8, Math.min(window.innerHeight - 64, startTop + dy));
      mockWrap.style.left = `${Math.round(nextLeft)}px`;
      mockWrap.style.top = `${Math.round(nextTop)}px`;
    });

    window.addEventListener('pointerup', () => {
      if (!dragging) return;
      dragging = false;
      if (!moved) {
        mockMenu.classList.toggle('hidden');
      }
    });
  }

  if (mockBack) {
    mockBack.addEventListener('click', () => {
      if (mockMenu) mockMenu.classList.add('hidden');
      if (androidBridge.isNativeApk) {
        androidBridge.performBackAction();
      } else {
        const closed = closeTopmostModalForMock();
        showToast(closed ? 'Accessibility Back: ปิดหน้าต่างล่าสุดแล้ว' : 'Accessibility Shortcut: Back (GLOBAL_ACTION_BACK)');
      }
    });
  }

  if (mockHome) {
    mockHome.addEventListener('click', () => {
      if (mockMenu) mockMenu.classList.add('hidden');
      if (androidBridge.isNativeApk) {
        androidBridge.goHome();
      } else {
        document.querySelectorAll('.modal-backdrop').forEach((m) => m.classList.add('hidden'));
        showToast('Accessibility Shortcut: Home — กลับหน้าหลัก AION V Launcher');
      }
    });
  }

  syncFloatingAssistState();
})();

document.getElementById('btn-fullscreen').addEventListener('click', () => {
  if (!document.fullscreenElement) {
    if (typeof document.documentElement.requestFullscreen === 'function') {
      document.documentElement.requestFullscreen().catch(() => {});
    }
    showToast('เข้าสู่โหมดเต็มหน้าจอ 14.6 นิ้ว');
  } else {
    if (typeof document.exitFullscreen === 'function') {
      document.exitFullscreen();
    }
  }
});

// ==================== MEDIA WIDGET CONTROLLER (REAL ANDROID MEDIA + PC MOCK) ====================
const MEDIA_SOURCES = ['SPOTIFY • AI BOX', 'YOUTUBE MUSIC', 'ADiGO BLUETOOTH'];
const PLAYLIST = [
  { title: 'Midnight City Cruise', artist: 'Synthwave EV Drive • ADiGO Spatial Audio', durSec: 228 },
  { title: 'Bangkok Neon Expressway', artist: 'AION Lounge Beats • Lossless Hi-Res', durSec: 204 },
  { title: 'Horizon Zero Emission', artist: 'Future Pop Collective • Dolby Atmos', durSec: 245 },
];

let mediaState = {
  playing: true,
  sourceIdx: 0,
  trackIdx: 0,
  elapsedSec: 102,
  volumePercent: 72,
};

let nativeMediaSnapshot = androidBridge.getMediaState();

function formatMMSS(sec) {
  const safeSec = Math.max(0, Math.floor(Number(sec) || 0));
  const m = String(Math.floor(safeSec / 60)).padStart(2, '0');
  const s = String(safeSec % 60).padStart(2, '0');
  return `${m}:${s}`;
}

function renderMedia() {
  const useNative = Boolean(nativeMediaSnapshot && nativeMediaSnapshot.hasSession);
  const artworkImg = document.getElementById('media-artwork-img');
  const eq = document.getElementById('eq-bars');
  const playSvg = document.getElementById('icon-play-svg');
  const volLabel = document.getElementById('media-vol-label');

  if (useNative) {
    const title = nativeMediaSnapshot.title || 'กำลังเล่นสื่อบนกล่อง AI Box';
    const artist = nativeMediaSnapshot.artist || nativeMediaSnapshot.album || nativeMediaSnapshot.sourceName || 'Media Session';
    const curSec = Math.floor((Number(nativeMediaSnapshot.positionMs) || 0) / 1000);
    const durSec = Math.max(1, Math.floor((Number(nativeMediaSnapshot.durationMs) || 0) / 1000));
    const isPlaying = Boolean(nativeMediaSnapshot.playing);
    if (typeof nativeMediaSnapshot.volumePercent === 'number') {
      mediaState.volumePercent = Math.max(0, Math.min(100, Math.round(nativeMediaSnapshot.volumePercent)));
    }

    document.getElementById('media-source-badge').textContent = (nativeMediaSnapshot.sourceName || 'ANDROID MEDIA').toUpperCase();
    document.getElementById('media-title').textContent = title;
    document.getElementById('media-artist').textContent = artist;
    document.getElementById('media-cur-time').textContent = formatMMSS(curSec);
    document.getElementById('media-dur-time').textContent = nativeMediaSnapshot.durationMs > 0 ? formatMMSS(durSec) : '--:--';
    const pct = nativeMediaSnapshot.durationMs > 0 ? Math.min(100, (curSec / durSec) * 100) : (isPlaying ? 50 : 0);
    document.getElementById('media-progress-fill').style.width = `${pct.toFixed(1)}%`;

    const b64 = nativeMediaSnapshot.artworkBase64 || '';
    if (artworkImg && b64) {
      artworkImg.src = `data:image/jpeg;base64,${b64}`;
      artworkImg.classList.remove('hidden');
      if (eq) eq.classList.add('hidden');
    } else {
      if (artworkImg) artworkImg.classList.add('hidden');
      if (eq) {
        eq.classList.remove('hidden');
        eq.classList.toggle('paused', !isPlaying);
      }
    }

    if (playSvg) {
      playSvg.innerHTML = isPlaying
        ? '<path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/>'
        : '<path d="M8 5v14l11-7z"/>';
    }
  } else {
    const track = PLAYLIST[mediaState.trackIdx];
    document.getElementById('media-source-badge').textContent = MEDIA_SOURCES[mediaState.sourceIdx];
    document.getElementById('media-title').textContent = track.title;
    document.getElementById('media-artist').textContent = track.artist;
    document.getElementById('media-cur-time').textContent = formatMMSS(mediaState.elapsedSec);
    document.getElementById('media-dur-time').textContent = formatMMSS(track.durSec);
    const pct = Math.min(100, (mediaState.elapsedSec / track.durSec) * 100);
    document.getElementById('media-progress-fill').style.width = `${pct.toFixed(1)}%`;

    if (artworkImg) artworkImg.classList.add('hidden');
    if (eq) {
      eq.classList.remove('hidden');
      eq.classList.toggle('paused', !mediaState.playing);
    }

    if (playSvg) {
      playSvg.innerHTML = mediaState.playing
        ? '<path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/>'
        : '<path d="M8 5v14l11-7z"/>';
    }
  }

  if (volLabel) {
    volLabel.textContent = `${mediaState.volumePercent}%`;
  }
}

window.addEventListener('aion-media-changed', (ev) => {
  if (ev && ev.detail) {
    nativeMediaSnapshot = ev.detail;
    renderMedia();
  }
});

setInterval(() => {
  if (nativeMediaSnapshot && nativeMediaSnapshot.hasSession) {
    if (nativeMediaSnapshot.playing && typeof nativeMediaSnapshot.positionMs === 'number') {
      nativeMediaSnapshot.positionMs += 1000;
      renderMedia();
    }
    return;
  }
  if (mediaState.playing) {
    const track = PLAYLIST[mediaState.trackIdx];
    mediaState.elapsedSec += 1;
    if (mediaState.elapsedSec >= track.durSec) {
      mediaState.trackIdx = (mediaState.trackIdx + 1) % PLAYLIST.length;
      mediaState.elapsedSec = 0;
    }
    renderMedia();
  }
}, 1000);

document.getElementById('btn-media-play').addEventListener('click', () => {
  if (androidBridge.isNativeApk && androidBridge.mediaControl('toggle')) {
    if (nativeMediaSnapshot && nativeMediaSnapshot.hasSession) {
      nativeMediaSnapshot.playing = !nativeMediaSnapshot.playing;
    }
    renderMedia();
    return;
  }
  mediaState.playing = !mediaState.playing;
  renderMedia();
});

document.getElementById('btn-media-next').addEventListener('click', () => {
  if (androidBridge.isNativeApk && androidBridge.mediaControl('next')) {
    return;
  }
  mediaState.trackIdx = (mediaState.trackIdx + 1) % PLAYLIST.length;
  mediaState.elapsedSec = 0;
  mediaState.playing = true;
  renderMedia();
});

document.getElementById('btn-media-prev').addEventListener('click', () => {
  if (androidBridge.isNativeApk && androidBridge.mediaControl('prev')) {
    return;
  }
  mediaState.trackIdx = (mediaState.trackIdx - 1 + PLAYLIST.length) % PLAYLIST.length;
  mediaState.elapsedSec = 0;
  mediaState.playing = true;
  renderMedia();
});

document.getElementById('btn-cycle-source').addEventListener('click', () => {
  if (nativeMediaSnapshot && nativeMediaSnapshot.hasSession && nativeMediaSnapshot.packageName) {
    const pkg = nativeMediaSnapshot.packageName;
    const targetPkg = pkg.indexOf('spotify') >= 0
      ? 'com.google.android.apps.youtube.music'
      : 'com.spotify.music';
    const targetApp = androidBridge.getAppByPackage(targetPkg);
    androidBridge.launchApp(targetApp, showToast);
    return;
  }
  mediaState.sourceIdx = (mediaState.sourceIdx + 1) % MEDIA_SOURCES.length;
  renderMedia();
  showToast(`สลับแหล่งเสียงเป็น ${MEDIA_SOURCES[mediaState.sourceIdx]}`);
});

function handleVolumeStep(dir) {
  if (androidBridge.isNativeApk) {
    const nextVol = androidBridge.adjustMediaVolume(dir);
    if (typeof nextVol === 'number' && !Number.isNaN(nextVol)) {
      mediaState.volumePercent = nextVol;
      if (nativeMediaSnapshot) nativeMediaSnapshot.volumePercent = nextVol;
      renderMedia();
      return;
    }
  }
  mediaState.volumePercent = Math.max(0, Math.min(100, mediaState.volumePercent + (dir >= 0 ? 8 : -8)));
  renderMedia();
  showToast(`ระดับเสียงสื่อ: ${mediaState.volumePercent}%`);
}

const volDownBtn = document.getElementById('btn-vol-down');
const volUpBtn = document.getElementById('btn-vol-up');
if (volDownBtn) volDownBtn.addEventListener('click', () => handleVolumeStep(-1));
if (volUpBtn) volUpBtn.addEventListener('click', () => handleVolumeStep(1));

renderMedia();

// ==================== APP LAUNCHER, QUICK APPS & SPLIT-SCREEN ====================
function attachLongPress(el, onLongPress) {
  if (!el || typeof onLongPress !== 'function') return;
  let timer = null;
  let startX = 0;
  let startY = 0;
  let triggered = false;

  const clear = () => {
    if (timer) {
      clearTimeout(timer);
      timer = null;
    }
    el.classList.remove('pressing');
  };

  el.addEventListener('pointerdown', (e) => {
    if (e.button !== undefined && e.button !== 0) return;
    triggered = false;
    startX = e.clientX;
    startY = e.clientY;
    el.classList.add('pressing');
    timer = setTimeout(() => {
      triggered = true;
      el.classList.remove('pressing');
      onLongPress(e);
    }, 550);
  });

  el.addEventListener('pointermove', (e) => {
    if (!timer) return;
    if (Math.abs(e.clientX - startX) > 10 || Math.abs(e.clientY - startY) > 10) {
      clear();
    }
  });

  el.addEventListener('pointerup', clear);
  el.addEventListener('pointercancel', clear);
  el.addEventListener('pointerleave', clear);

  el.addEventListener('contextmenu', (e) => {
    e.preventDefault();
    clear();
    onLongPress(e);
  });

  el.dataset.consumeLongPress = () => (triggered ? '1' : '0');
  el.addEventListener(
    'click',
    (e) => {
      if (triggered) {
        e.preventDefault();
        e.stopImmediatePropagation();
        triggered = false;
      }
    },
    true
  );
}

function createAppTile(app, { onClickOverride, onLongPress } = {}) {
  const btn = document.createElement('button');
  btn.className = 'app-tile';
  const iconHtml = app.iconBase64
    ? `<img src="data:image/png;base64,${app.iconBase64}" alt="${app.name}" />`
    : app.iconSvg;

  btn.innerHTML = `
    <div class="app-icon-box">${iconHtml}</div>
    <span class="app-tile-name">${app.name}</span>
  `;

  btn.addEventListener('click', () => {
    if (typeof onClickOverride === 'function') {
      onClickOverride(app);
      return;
    }
    if (app.id === 'settings') {
      androidBridge.openSystemSettings('SETTINGS', showToast);
      return;
    }
    androidBridge.launchApp(app, showToast);
    document.getElementById('app-drawer-modal').classList.add('hidden');
  });

  if (typeof onLongPress === 'function') {
    attachLongPress(btn, () => onLongPress(app));
  }
  return btn;
}

let activePickerSlotIdx = 0;
let activeActionSheetApp = null;

function openQuickAppPickerModal(slotIdx) {
  activePickerSlotIdx = slotIdx;
  const searchInput = document.getElementById('quick-picker-search');
  if (searchInput) searchInput.value = '';
  renderQuickPickerGrid('');
  const modal = document.getElementById('quick-app-picker-modal');
  if (modal) modal.classList.remove('hidden');
}

function renderQuickPickerGrid(queryText = '') {
  const grid = document.getElementById('quick-picker-grid');
  if (!grid) return;
  grid.innerHTML = '';
  const q = String(queryText || '').trim().toLowerCase();
  const allApps = androidBridge.loadInstalledApps().filter((app) => {
    if (!q) return true;
    return (
      String(app.name || '').toLowerCase().indexOf(q) >= 0 ||
      String(app.packageName || '').toLowerCase().indexOf(q) >= 0
    );
  });

  allApps.forEach((app) => {
    const tile = createAppTile(app, {
      onClickOverride: (chosen) => {
        const slots = androidBridge.loadQuickApps();
        slots[activePickerSlotIdx] = chosen.packageName;
        androidBridge.saveQuickApps(slots);
        document.getElementById('quick-app-picker-modal').classList.add('hidden');
        renderAppsAndSplitPresets();
        showToast(`เพิ่ม "${chosen.name}" ลงในช่องแอปด่วนที่ ${activePickerSlotIdx + 1} แล้ว`);
      },
    });
    grid.appendChild(tile);
  });
}

function openAppActionSheet(app) {
  if (!app) return;
  activeActionSheetApp = app;
  const iconBox = document.getElementById('action-sheet-icon');
  const titleEl = document.getElementById('action-sheet-title');
  const pkgEl = document.getElementById('action-sheet-pkg');
  if (iconBox) iconBox.innerHTML = renderMiniAppIcon(app);
  if (titleEl) titleEl.textContent = app.name || 'แอปพลิเคชัน';
  if (pkgEl) pkgEl.textContent = app.packageName || '';
  const modal = document.getElementById('app-action-sheet-modal');
  if (modal) modal.classList.remove('hidden');
}

(function initQuickAppAndActionSheetModals() {
  const closePickerBtn = document.getElementById('btn-close-quick-picker');
  const pickerModal = document.getElementById('quick-app-picker-modal');
  const pickerSearch = document.getElementById('quick-picker-search');
  if (closePickerBtn && pickerModal) {
    closePickerBtn.addEventListener('click', () => pickerModal.classList.add('hidden'));
  }
  if (pickerSearch) {
    pickerSearch.addEventListener('input', (e) => renderQuickPickerGrid(e.target.value));
  }

  const sheetModal = document.getElementById('app-action-sheet-modal');
  const closeSheetBtn = document.getElementById('btn-close-action-sheet');
  const openAppBtn = document.getElementById('btn-action-open-app');
  const addQuickBtn = document.getElementById('btn-action-add-quick');
  const uninstallBtn = document.getElementById('btn-action-uninstall');

  if (closeSheetBtn && sheetModal) {
    closeSheetBtn.addEventListener('click', () => sheetModal.classList.add('hidden'));
  }
  if (openAppBtn && sheetModal) {
    openAppBtn.addEventListener('click', () => {
      if (!activeActionSheetApp) return;
      sheetModal.classList.add('hidden');
      document.getElementById('app-drawer-modal').classList.add('hidden');
      androidBridge.launchApp(activeActionSheetApp, showToast);
    });
  }
  if (addQuickBtn && sheetModal) {
    addQuickBtn.addEventListener('click', () => {
      if (!activeActionSheetApp) return;
      const slots = androidBridge.loadQuickApps();
      const existingIdx = slots.indexOf(activeActionSheetApp.packageName);
      if (existingIdx >= 0) {
        sheetModal.classList.add('hidden');
        showToast(`"${activeActionSheetApp.name}" อยู่ในหน้าแอปด่วนช่องที่ ${existingIdx + 1} แล้ว`);
        return;
      }
      let targetIdx = slots.findIndex((p) => !p);
      if (targetIdx < 0) targetIdx = 8;
      slots[targetIdx] = activeActionSheetApp.packageName;
      androidBridge.saveQuickApps(slots);
      sheetModal.classList.add('hidden');
      renderAppsAndSplitPresets();
      showToast(`เพิ่ม "${activeActionSheetApp.name}" ในหน้าแอปด่วนช่องที่ ${targetIdx + 1} แล้ว`);
    });
  }
  if (uninstallBtn && sheetModal) {
    uninstallBtn.addEventListener('click', () => {
      if (!activeActionSheetApp) return;
      const targetApp = activeActionSheetApp;
      sheetModal.classList.add('hidden');
      androidBridge.uninstallApp(targetApp, showToast);
    });
  }
})();

function renderMiniAppIcon(app) {
  return (app && app.iconBase64)
    ? `<img src="data:image/png;base64,${app.iconBase64}" alt="${app.name || ''}" />`
    : (app && app.iconSvg) ? app.iconSvg : '';
}

function renderSplitPresetsBar() {
  const splitContainer = document.getElementById('split-combos-list');
  splitContainer.innerHTML = '';
  const presets = androidBridge.loadSplitPresets();

  presets.forEach((preset) => {
    const eff = androidBridge.resolvePresetForLayout(preset, currentLayout);
    const leftApp = androidBridge.getAppByPackage(eff.effectiveLeftPkg);
    const rightApp = androidBridge.getAppByPackage(eff.effectiveRightPkg);

    const btn = document.createElement('button');
    btn.className = 'split-combo-btn';
    btn.title = `${eff.label}: ${eff.effectiveLeftName} + ${eff.effectiveRightName} (${eff.effectiveRatio})`;
    btn.innerHTML = `
      <div class="combo-icons-pair">
        <span class="combo-mini-icon">${renderMiniAppIcon(leftApp)}</span>
        <span class="combo-mini-icon">${renderMiniAppIcon(rightApp)}</span>
        <span class="combo-ratio-chip">${eff.effectiveRatio}</span>
        <span class="combo-card-swap" role="button" tabindex="0" title="สลับแอปซ้าย ↔ ขวา">⇄</span>
      </div>
      <strong>${eff.label}</strong>
      <span class="combo-sub">${eff.effectiveLeftName} + ${eff.effectiveRightName}</span>
    `;
    btn.querySelector('.combo-card-swap').addEventListener('click', (e) => {
      e.stopPropagation();
      androidBridge.swapAndSyncPreset(preset.id, currentLayout, {
        forceRelaunch: false,
        onFeedback: showToast,
      });
      renderSplitPresetsBar();
      if (!document.getElementById('split-editor-modal').classList.contains('hidden')) {
        if (editingPresetId === preset.id) {
          const updated = androidBridge.loadSplitPresets().find((x) => x.id === preset.id);
          if (updated) loadFormFromPreset(updated);
        }
        renderSplitEditorModal();
      }
    });
    btn.addEventListener('click', () => {
      androidBridge.launchSplitScreen(preset, currentLayout, showToast, openSplitPreviewModal);
    });
    splitContainer.appendChild(btn);
  });

  if (presets.length < 3) {
    const addBtn = document.createElement('button');
    addBtn.className = 'split-combo-btn add-new-tile';
    addBtn.innerHTML = `
      <div class="combo-icons-pair">➕</div>
      <strong>เพิ่มคู่แอป</strong>
      <span class="combo-sub">ตั้งค่า Split-Screen</span>
    `;
    addBtn.addEventListener('click', () => openSplitEditorModal());
    splitContainer.appendChild(addBtn);
  }
}

function renderAppsAndSplitPresets() {
  const allApps = androidBridge.loadInstalledApps();
  const pinnedGrid = document.getElementById('pinned-apps-grid');
  const allGrid = document.getElementById('all-apps-grid');
  pinnedGrid.innerHTML = '';
  allGrid.innerHTML = '';

  const quickSlots = androidBridge.loadQuickApps();
  quickSlots.forEach((pkg, idx) => {
    const matched = pkg ? allApps.find((a) => a.packageName === pkg) || androidBridge.getAppByPackage(pkg) : null;
    if (pkg && matched) {
      pinnedGrid.appendChild(
        createAppTile(matched, {
          onLongPress: (removedApp) => {
            const updated = androidBridge.loadQuickApps();
            updated[idx] = null;
            androidBridge.saveQuickApps(updated);
            renderAppsAndSplitPresets();
            showToast(`นำ "${removedApp.name}" ออกจากช่องแอปด่วนแล้ว (กด + เพื่อเลือกแอปใหม่)`);
          },
        })
      );
    } else {
      const emptyBtn = document.createElement('button');
      emptyBtn.className = 'app-tile empty-slot';
      emptyBtn.title = `เลือกแอปใส่ช่องแอปด่วนที่ ${idx + 1}`;
      emptyBtn.innerHTML = `
        <div class="app-icon-box empty-plus">+</div>
        <span class="app-tile-name">เพิ่มแอป</span>
      `;
      emptyBtn.addEventListener('click', () => openQuickAppPickerModal(idx));
      pinnedGrid.appendChild(emptyBtn);
    }
  });

  allApps.forEach((app) => {
    allGrid.appendChild(
      createAppTile(app, {
        onLongPress: (chosenApp) => openAppActionSheet(chosenApp),
      })
    );
  });

  renderSplitPresetsBar();
}

function renderMockPaneCard(app, pct, isDriverSide) {
  const sideLabel = isDriverSide ? 'ฝั่งคนขับ (เข้าถึงง่าย)' : 'ฝั่งผู้โดยสาร';
  const resizeTag = app.resizable === false ? ' • แอปนี้อาจล็อกขนาดจอ' : '';
  return `
    <div style="width:58px;height:58px;display:grid;place-items:center;">${renderMiniAppIcon(app)}</div>
    <h3 style="font-size:1.15rem;margin-top:4px;">${app.name}</h3>
    <code class="mock-pkg-chip">${app.packageName}</code>
    <p class="mock-pane-sub">
      สัดส่วน ${pct}% • ${sideLabel}${resizeTag}
    </p>
  `;
}

let activePreviewPresetId = null;
let activePreviewCombo = null;

function applyPreviewPaneWidths(leftPct) {
  const pct = parseSplitLeftPercent(leftPct);
  const rightPct = 100 - pct;
  const panesEl = document.getElementById('split-sim-panes');
  panesEl.style.gridTemplateColumns = `${pct}fr 14px ${rightPct}fr`;

  const isLhd = false;
  document.getElementById('split-left-meta').textContent = `${pct}%`;
  document.getElementById('split-right-meta').textContent = `${rightPct}% • ฝั่งคนขับ RHD`;

  if (activePreviewCombo) {
    const leftApp = androidBridge.getAppByPackage(activePreviewCombo.effectiveLeftPkg);
    const rightApp = androidBridge.getAppByPackage(activePreviewCombo.effectiveRightPkg);
    document.getElementById('split-modal-title').textContent = `${activePreviewCombo.label} (${pct}/${rightPct})`;
    document.getElementById('split-left-body').innerHTML = renderMockPaneCard(leftApp, pct, isLhd);
    document.getElementById('split-right-body').innerHTML = renderMockPaneCard(rightApp, rightPct, !isLhd);
  }
}

function openSplitPreviewModal(combo) {
  const eff = combo.effectiveLeftPkg
    ? combo
    : androidBridge.resolvePresetForLayout(combo, currentLayout);
  activePreviewPresetId = eff.id || null;
  activePreviewCombo = eff;

  const leftApp = androidBridge.getAppByPackage(eff.effectiveLeftPkg);
  const rightApp = androidBridge.getAppByPackage(eff.effectiveRightPkg);
  document.getElementById('split-left-title').textContent = leftApp.name || eff.effectiveLeftName;
  document.getElementById('split-right-title').textContent = rightApp.name || eff.effectiveRightName;
  applyPreviewPaneWidths(eff.effectiveLeftPercent !== undefined && eff.effectiveLeftPercent !== null ? eff.effectiveLeftPercent : eff.effectiveRatio);
  document.getElementById('split-preview-modal').classList.remove('hidden');
}

// ==================== CUSTOM SPLIT-SCREEN PRESETS MANAGER ====================
const splitEditorModal = document.getElementById('split-editor-modal');
let editingPresetId = null;
let formLeftPct = 50;

function populateAppSelectOptions(selectEl, apps, selectedPkg) {
  selectEl.innerHTML = '';
  apps.forEach((app) => {
    const opt = document.createElement('option');
    opt.value = app.packageName;
    const statusNote = app.installed === false ? ' [ยังไม่ได้ติดตั้ง]' : app.resizable === false ? ' [ไม่รองรับแบ่งจอ]' : '';
    opt.textContent = `${app.name}${statusNote}`;
    selectEl.appendChild(opt);
  });
  if (selectedPkg && apps.some((a) => a.packageName === selectedPkg)) {
    selectEl.value = selectedPkg;
  }
}

function updateAppPickerPreviews() {
  const leftPkg = document.getElementById('preset-select-left').value;
  const rightPkg = document.getElementById('preset-select-right').value;
  const leftApp = androidBridge.getAppByPackage(leftPkg);
  const rightApp = androidBridge.getAppByPackage(rightPkg);

  document.getElementById('picker-left-preview').innerHTML = `
    <span class="combo-mini-icon">${renderMiniAppIcon(leftApp)}</span>
    <div class="picker-preview-meta">
      <strong>${leftApp.name}</strong>
      <span>${leftApp.packageName}</span>
    </div>
  `;
  document.getElementById('picker-right-preview').innerHTML = `
    <span class="combo-mini-icon">${renderMiniAppIcon(rightApp)}</span>
    <div class="picker-preview-meta">
      <strong>${rightApp.name}</strong>
      <span>${rightApp.packageName}</span>
    </div>
  `;
}

function updateRatioFormUI(ratioOrPct) {
  formLeftPct = parseSplitLeftPercent(ratioOrPct);
  const rightPct = 100 - formLeftPct;

  const slider = document.getElementById('preset-ratio-slider');
  if (slider) slider.value = String(formLeftPct);
  const readout = document.getElementById('preset-ratio-readout');
  if (readout) readout.textContent = `${formLeftPct} / ${rightPct}`;

  document.querySelectorAll('.ratio-btn').forEach((b) => {
    b.classList.toggle('active', Number(b.dataset.leftPct) === formLeftPct);
  });
  const barL = document.getElementById('ratio-bar-left');
  const barR = document.getElementById('ratio-bar-right');
  barL.style.width = `${formLeftPct}%`;
  barL.textContent = `ซ้าย ${formLeftPct}%`;
  barR.style.width = `${rightPct}%`;
  barR.textContent = `ขวา ${rightPct}%`;
}

function loadFormFromPreset(preset) {
  const apps = androidBridge.loadInstalledApps();
  const selLeft = document.getElementById('preset-select-left');
  const selRight = document.getElementById('preset-select-right');

  if (preset) {
    editingPresetId = preset.id;
    document.getElementById('preset-form-heading').textContent = `แก้ไข Preset: ${preset.label}`;
    document.getElementById('preset-input-label').value = preset.label;
    populateAppSelectOptions(selLeft, apps, preset.leftPkg);
    populateAppSelectOptions(selRight, apps, preset.rightPkg);
    updateRatioFormUI(preset.leftPercent !== undefined && preset.leftPercent !== null ? preset.leftPercent : preset.ratio);
  } else {
    editingPresetId = null;
    document.getElementById('preset-form-heading').textContent = 'สร้างคู่แอป Split-Screen ใหม่';
    document.getElementById('preset-input-label').value = '';
    populateAppSelectOptions(selLeft, apps, 'com.google.android.apps.maps');
    populateAppSelectOptions(selRight, apps, 'com.spotify.music');
    updateRatioFormUI(50);
  }
  updateAppPickerPreviews();
}

function readPresetFormDraft() {
  const leftPkg = document.getElementById('preset-select-left').value;
  const rightPkg = document.getElementById('preset-select-right').value;
  const leftApp = androidBridge.getAppByPackage(leftPkg);
  const rightApp = androidBridge.getAppByPackage(rightPkg);
  const rawLabel = document.getElementById('preset-input-label').value.trim();

  return {
    id: editingPresetId || `preset_${Date.now()}`,
    label: rawLabel || `${leftApp.name} + ${rightApp.name}`,
    leftPkg,
    rightPkg,
    leftName: leftApp.name,
    rightName: rightApp.name,
    leftPercent: formLeftPct,
    ratio: formatSplitRatio(formLeftPct, ':'),
    adaptToHandDrive: false,
  };
}

function renderSplitEditorModal() {
  const presets = androidBridge.loadSplitPresets();

  document.getElementById('saved-presets-count').textContent = `รายการบนหน้าแรก (${presets.length})`;
  document.getElementById('preset-layout-mode-chip').textContent = 'โหมดพวงมาลัยขวา (RHD)';
  document.getElementById('picker-left-caption').textContent = 'จอฝั่งซ้าย • ฝั่งผู้โดยสาร (RHD)';
  document.getElementById('picker-right-caption').textContent = 'จอฝั่งขวา • ใกล้มือคนขับ (RHD)';

  const helperDesc = document.getElementById('split-helper-desc');
  if (androidBridge.isNativeApk) {
    const enabled = androidBridge.isSplitHelperEnabled();
    helperDesc.textContent = enabled
      ? '✅ เปิดใช้งาน AION V Split-Screen Helper แล้ว — แบ่ง 2 หน้าจออัตโนมัติในคลิกเดียว'
      : '⚠️ ยังไม่ได้เปิด AION V Split-Screen Helper (ใช้ FLAG_ACTIVITY_LAUNCH_ADJACENT)';
  } else {
    helperDesc.textContent =
      'โหมดพรีวิวบนเบราว์เซอร์: ข้อมูล Preset จะถูกบันทึกไว้ในเบราว์เซอร์และทดสอบเปิด Split-Screen Preview ได้ทันที';
  }

  const listEl = document.getElementById('saved-presets-list');
  listEl.innerHTML = '';

  presets.forEach((p, idx) => {
    const leftApp = androidBridge.getAppByPackage(p.leftPkg);
    const rightApp = androidBridge.getAppByPackage(p.rightPkg);
    const row = document.createElement('div');
    row.className = `saved-preset-item${p.id === editingPresetId ? ' editing' : ''}`;
    row.innerHTML = `
      <div class="saved-preset-main">
        <div class="saved-preset-icons">
          <span class="combo-mini-icon">${renderMiniAppIcon(leftApp)}</span>
          <span class="combo-mini-icon">${renderMiniAppIcon(rightApp)}</span>
        </div>
        <div class="saved-preset-info">
          <strong>${p.label}</strong>
          <span>${p.leftName} + ${p.rightName} • ${formatSplitRatio(p.leftPercent !== undefined && p.leftPercent !== null ? p.leftPercent : p.ratio)} • RHD</span>
        </div>
      </div>
      <div class="saved-preset-actions">
        <button class="preset-act-btn act-up" ${idx === 0 ? 'disabled' : ''} title="เลื่อนขึ้น">▲</button>
        <button class="preset-act-btn act-down" ${idx === presets.length - 1 ? 'disabled' : ''} title="เลื่อนลง">▼</button>
        <button class="preset-act-btn act-swap" title="สลับซ้าย ↔ ขวา">⇄</button>
        <button class="preset-act-btn act-run" title="เปิดใช้งานคู่แอปนี้">▶</button>
        <button class="preset-act-btn act-edit" title="แก้ไข">✏️</button>
        <button class="preset-act-btn danger act-del" title="ลบ Preset">🗑️</button>
      </div>
    `;

    row.querySelector('.act-up').addEventListener('click', () => {
      androidBridge.moveSplitPreset(p.id, -1);
      renderSplitPresetsBar();
      renderSplitEditorModal();
    });
    row.querySelector('.act-down').addEventListener('click', () => {
      androidBridge.moveSplitPreset(p.id, 1);
      renderSplitPresetsBar();
      renderSplitEditorModal();
    });
    row.querySelector('.act-swap').addEventListener('click', () => {
      androidBridge.swapAndSyncPreset(p.id, currentLayout, {
        forceRelaunch: false,
        onFeedback: showToast,
      });
      if (editingPresetId === p.id) {
        const updated = androidBridge.loadSplitPresets().find((x) => x.id === p.id);
        if (updated) loadFormFromPreset(updated);
      }
      renderSplitPresetsBar();
      renderSplitEditorModal();
    });
    row.querySelector('.act-run').addEventListener('click', () => {
      splitEditorModal.classList.add('hidden');
      androidBridge.launchSplitScreen(p, currentLayout, showToast, openSplitPreviewModal);
    });
    row.querySelector('.act-edit').addEventListener('click', () => {
      loadFormFromPreset(p);
      renderSplitEditorModal();
    });
    row.querySelector('.act-del').addEventListener('click', () => {
      if (presets.length <= 1) {
        showToast('ควรมี Split-Screen Preset อย่างน้อย 1 คู่ หรือกด "↺ ค่าเริ่มต้น"');
        return;
      }
      androidBridge.deleteSplitPreset(p.id);
      if (editingPresetId === p.id) loadFormFromPreset(null);
      renderSplitPresetsBar();
      renderSplitEditorModal();
      showToast(`ลบคู่แอป "${p.label}" แล้ว`);
    });

    listEl.appendChild(row);
  });
}

function openSplitEditorModal() {
  androidBridge.loadInstalledApps();
  const presets = androidBridge.loadSplitPresets();
  if (!editingPresetId && presets.length > 0) {
    loadFormFromPreset(null);
  } else if (editingPresetId) {
    const existing = presets.find((x) => x.id === editingPresetId) || null;
    loadFormFromPreset(existing);
  } else {
    loadFormFromPreset(null);
  }
  renderSplitEditorModal();
  splitEditorModal.classList.remove('hidden');
}

document.getElementById('btn-manage-splits').addEventListener('click', openSplitEditorModal);
document.getElementById('btn-close-split-editor').addEventListener('click', () => {
  splitEditorModal.classList.add('hidden');
});
document.getElementById('btn-new-preset').addEventListener('click', () => {
  loadFormFromPreset(null);
  renderSplitEditorModal();
});
document.getElementById('btn-reset-presets').addEventListener('click', () => {
  androidBridge.resetSplitPresets();
  loadFormFromPreset(null);
  renderSplitPresetsBar();
  renderSplitEditorModal();
  showToast('คืนค่า Preset เริ่มต้นเรียบร้อยแล้ว');
});
document.getElementById('preset-select-left').addEventListener('change', updateAppPickerPreviews);
document.getElementById('preset-select-right').addEventListener('change', updateAppPickerPreviews);
document.getElementById('btn-swap-lr').addEventListener('click', () => {
  const selLeft = document.getElementById('preset-select-left');
  const selRight = document.getElementById('preset-select-right');
  const tmp = selLeft.value;
  selLeft.value = selRight.value;
  selRight.value = tmp;
  updateRatioFormUI(100 - formLeftPct);
  updateAppPickerPreviews();
});
document.querySelectorAll('.ratio-btn').forEach((btn) => {
  btn.addEventListener('click', () => updateRatioFormUI(Number(btn.dataset.leftPct)));
});
document.getElementById('preset-ratio-slider').addEventListener('input', (e) => {
  updateRatioFormUI(Number(e.target.value));
});
document.getElementById('btn-quick-swap-split').addEventListener('click', () => {
  const presets = androidBridge.loadSplitPresets();
  const targetId = androidBridge.lastActivePresetId || (presets[0] && presets[0].id);
  if (!targetId) return;
  androidBridge.swapAndSyncPreset(targetId, currentLayout, {
    forceRelaunch: true,
    onFeedback: showToast,
    onSimulateSplit: openSplitPreviewModal,
  });
  renderSplitPresetsBar();
});
document.getElementById('btn-preview-swap').addEventListener('click', () => {
  const targetId = activePreviewPresetId || androidBridge.lastActivePresetId;
  if (targetId) {
    androidBridge.swapAndSyncPreset(targetId, currentLayout, {
      forceRelaunch: true,
      onFeedback: showToast,
      onSimulateSplit: openSplitPreviewModal,
    });
    renderSplitPresetsBar();
  } else if (activePreviewCombo) {
    // Draft preset tested from editor before saving
    const swapped = {
      ...activePreviewCombo,
      effectiveLeftPkg: activePreviewCombo.effectiveRightPkg,
      effectiveRightPkg: activePreviewCombo.effectiveLeftPkg,
      effectiveLeftName: activePreviewCombo.effectiveRightName,
      effectiveRightName: activePreviewCombo.effectiveLeftName,
      effectiveLeftPercent: 100 - (activePreviewCombo.effectiveLeftPercent !== undefined && activePreviewCombo.effectiveLeftPercent !== null ? activePreviewCombo.effectiveLeftPercent : 50),
    };
    openSplitPreviewModal(swapped);
    showToast(`สลับซ้าย-ขวาเป็น ${swapped.effectiveLeftName} | ${swapped.effectiveRightName}`);
  }
});

// Interactive draggable center divider inside Split-Screen Preview Modal (25%–75%)
(function initDraggablePreviewDivider() {
  const handle = document.getElementById('split-divider-handle');
  const panesEl = document.getElementById('split-sim-panes');
  if (!handle || !panesEl) return;

  let dragging = false;
  let lastPct = 50;

  const updateFromClientX = (clientX) => {
    const rect = panesEl.getBoundingClientRect();
    if (!rect.width) return;
    lastPct = parseSplitLeftPercent(((clientX - rect.left) / rect.width) * 100);
    applyPreviewPaneWidths(lastPct);
  };

  handle.addEventListener('pointerdown', (e) => {
    dragging = true;
    handle.classList.add('dragging');
    if (typeof handle.setPointerCapture === 'function') {
      handle.setPointerCapture(e.pointerId);
    }
    updateFromClientX(e.clientX);
  });

  window.addEventListener('pointermove', (e) => {
    if (!dragging) return;
    updateFromClientX(e.clientX);
  });

  const finishDrag = () => {
    if (!dragging) return;
    dragging = false;
    handle.classList.remove('dragging');
    if (activePreviewPresetId) {
      androidBridge.updateSplitPresetRatio(activePreviewPresetId, lastPct, currentLayout);
      renderSplitPresetsBar();
      showToast(`ปรับสัดส่วนหน้าจอเป็น ${lastPct} / ${100 - lastPct} และบันทึกแล้ว`);
    }
  };

  window.addEventListener('pointerup', finishDrag);
  window.addEventListener('pointercancel', finishDrag);
})();
document.getElementById('btn-open-a11y-settings').addEventListener('click', () => {
  androidBridge.openAccessibilitySettings(showToast);
});
document.getElementById('btn-test-preset').addEventListener('click', () => {
  const draft = readPresetFormDraft();
  if (draft.leftPkg === draft.rightPkg) {
    showToast('กรุณาเลือกแอปฝั่งซ้ายและขวาให้ต่างกัน');
    return;
  }
  androidBridge.launchSplitScreen(draft, currentLayout, showToast, openSplitPreviewModal);
});
document.getElementById('btn-save-preset').addEventListener('click', () => {
  const draft = readPresetFormDraft();
  if (draft.leftPkg === draft.rightPkg) {
    showToast('กรุณาเลือกแอปฝั่งซ้ายและขวาให้ต่างกัน');
    return;
  }
  androidBridge.upsertSplitPreset(draft);
  editingPresetId = draft.id;
  renderSplitPresetsBar();
  renderSplitEditorModal();
  showToast(`บันทึกคู่แอป "${draft.label}" ไว้บนหน้าแรกแล้ว`);
});

document.getElementById('btn-open-drawer').addEventListener('click', () => {
  document.getElementById('app-drawer-modal').classList.remove('hidden');
});
document.getElementById('btn-close-drawer').addEventListener('click', () => {
  document.getElementById('app-drawer-modal').classList.add('hidden');
});
document.getElementById('btn-close-split').addEventListener('click', () => {
  document.getElementById('split-preview-modal').classList.add('hidden');
});

renderAppsAndSplitPresets();

// ==================== VEHICLE STAGE TABS & CONTROLS ====================
function switchCarView(viewName) {
  document.querySelectorAll('.stage-tab').forEach((t) => {
    t.classList.toggle('active', t.dataset.view === viewName);
  });
  document.getElementById('view-showroom').classList.toggle('active', viewName === 'showroom');
  document.getElementById('view-chassis').classList.toggle('active', viewName === 'chassis');
}

document.querySelectorAll('.stage-tab').forEach((tab) => {
  tab.addEventListener('click', () => switchCarView(tab.dataset.view));
});

// Floating Badges & Chassis Quick Tap
document.getElementById('badge-lock-status').addEventListener('click', () => {
  gac.sendCommand('TOGGLE_LOCK');
});

document.getElementById('badge-trunk-status').addEventListener('click', () => {
  gac.sendCommand('TOGGLE_TRUNK');
});
document.getElementById('svg-trunk').addEventListener('click', () => {
  gac.sendCommand('TOGGLE_TRUNK');
});

document.getElementById('badge-chargeport-status').addEventListener('click', () => {
  gac.sendCommand('TOGGLE_CHARGE_PORT');
});
document.getElementById('svg-charge-port').addEventListener('click', () => {
  gac.sendCommand('TOGGLE_CHARGING_SIM');
});

document.querySelectorAll('[data-door]').forEach((doorEl) => {
  doorEl.addEventListener('click', () => {
    const d = doorEl.getAttribute('data-door');
    gac.sendCommand('TOGGLE_DOOR', { door: d });
  });
});

document.getElementById('badge-ac-status').addEventListener('click', () => {
  gac.sendCommand('TOGGLE_AC');
});

const fridgeBadgeBtn = document.getElementById('badge-fridge-status');
if (fridgeBadgeBtn) {
  fridgeBadgeBtn.addEventListener('click', async () => {
    const res = await gac.sendCommand('SET_FRIDGE', { cycle: true });
    if (res && !res.ok && res.error) {
      showToast(res.error);
      return;
    }
    const fr = gac.state.fridge;
    if (!fr.on) {
      showToast('สั่งปิดตู้เย็น AION V แล้ว');
    } else if (fr.mode === 'WARM') {
      showToast(`ตั้งตู้เย็นโหมดอุ่นร้อน ${fr.tempC.toFixed(0)}°C`);
    } else if (fr.mode === 'FREEZE') {
      showToast(`ตั้งตู้เย็นโหมดแช่แข็ง ${fr.tempC.toFixed(0)}°C`);
    } else {
      showToast(`ตั้งตู้เย็นโหมดแช่เย็น ${fr.tempC.toFixed(0)}°C`);
    }
  });
}

document.getElementById('btn-tpms-unit').addEventListener('click', () => {
  gac.sendCommand('CYCLE_TPMS_UNIT');
});

document.getElementById('btn-sync-now').addEventListener('click', async () => {
  showToast('กำลังซิงค์ข้อมูลล่าสุดจาก GAC AION Cloud...');
  const res = await gac.fetchVehicleStatus();
  if (res.ok) {
    showToast('ซิงค์สถานะรถ AION V สำเร็จแล้ว');
  } else {
    showToast(res.error || 'ซิงค์ไม่สำเร็จ กรุณาตรวจสอบ Token');
  }
});

// ==================== VEHICLE CAMERA ANGLE & AUTO-COLLAPSIBLE COLOR PICKER ====================
const colorPickerTray = document.getElementById('car-color-picker-tray');
const colorTriggerBtn = document.getElementById('btn-car-color-trigger');
const colorTriggerDot = document.getElementById('car-color-trigger-dot');
const closeColorTrayBtn = document.getElementById('btn-close-color-tray');

function openColorPickerTray() {
  if (!colorPickerTray) return;
  const model = GAC_THAILAND_MODELS[gac.state.spec.modelId] || GAC_THAILAND_MODELS.AION_V_602;
  if (model.series !== 'AION_V') return;
  colorPickerTray.classList.remove('hidden');
  if (colorTriggerBtn) colorTriggerBtn.classList.add('open');
}

function closeColorPickerTray() {
  if (colorPickerTray) colorPickerTray.classList.add('hidden');
  if (colorTriggerBtn) colorTriggerBtn.classList.remove('open');
}

function toggleColorPickerTray() {
  if (!colorPickerTray) return;
  if (colorPickerTray.classList.contains('hidden')) {
    openColorPickerTray();
  } else {
    closeColorPickerTray();
  }
}

function renderColorSwatchesBar(state) {
  const bar = document.getElementById('color-swatches-bar');
  const model = GAC_THAILAND_MODELS[state.spec.modelId] || GAC_THAILAND_MODELS.AION_V_602;
  if (model.series !== 'AION_V') {
    if (bar) bar.classList.add('hidden');
    if (colorTriggerBtn) colorTriggerBtn.classList.add('hidden');
    closeColorPickerTray();
    return;
  }
  if (bar) bar.classList.remove('hidden');
  if (colorTriggerBtn) colorTriggerBtn.classList.remove('hidden');
  const activeColor = AION_V_COLORS[state.spec.colorCode];
  if (colorTriggerDot && activeColor) {
    colorTriggerDot.style.background = activeColor.swatch;
  }
  bar.innerHTML = '';

  Object.values(AION_V_COLORS).forEach((c) => {
    const dot = document.createElement('button');
    dot.className = `color-dot-btn${state.spec.colorCode === c.code ? ' active' : ''}`;
    dot.style.background = c.swatch;
    dot.title = c.nameTh;
    dot.addEventListener('click', (e) => {
      e.stopPropagation();
      gac.state.spec.apiImageUrl34 = '';
      gac.state.spec.apiImageUrlSide = '';
      gac.applyLocalModelAndColor(gac.state.spec.modelId, c.code, false);
      androidBridge.saveVehicleColor(c.code);
      gac.notify();
      closeColorPickerTray();
      showToast(`เปลี่ยนสีตัวถังรถ AION V: ${c.nameTh} (บันทึกและพับแถบสีแล้ว)`);
    });
    bar.appendChild(dot);
  });
}

if (colorTriggerBtn) {
  colorTriggerBtn.addEventListener('click', (e) => {
    e.stopPropagation();
    toggleColorPickerTray();
  });
}

if (closeColorTrayBtn) {
  closeColorTrayBtn.addEventListener('click', (e) => {
    e.stopPropagation();
    closeColorPickerTray();
  });
}

const heroCarFrame = document.querySelector('.hero-car-frame');
const heroCarImgEl = document.getElementById('hero-car-img');
if (heroCarImgEl) {
  attachLongPress(heroCarImgEl, () => {
    openColorPickerTray();
    showToast('กดค้างที่รูปรถ: เปิดเมนูเลือกสีตัวถัง (พับเก็บอัตโนมัติหลังเลือก)');
  });
  heroCarImgEl.addEventListener('contextmenu', (e) => {
    e.preventDefault();
    e.stopPropagation();
    toggleColorPickerTray();
  });
}
if (heroCarFrame) {
  document.addEventListener('click', (e) => {
    if (
      colorPickerTray &&
      !colorPickerTray.classList.contains('hidden') &&
      !e.target.closest('#car-color-picker-tray') &&
      !e.target.closest('#btn-car-color-trigger')
    ) {
      closeColorPickerTray();
    }
  });
}

document.getElementById('btn-angle-34').addEventListener('click', () => {
  gac.setCameraAngle('34');
});
document.getElementById('btn-angle-side').addEventListener('click', () => {
  gac.setCameraAngle('side');
});

// ==================== SUBSCRIBE TO GAC TELEMETRY STATE ====================
function renderVehicleTelemetry(state, conn) {
  // Connection bar
  const dot = document.getElementById('gac-dot');
  dot.classList.toggle('online', conn.connected);
  dot.classList.toggle('offline', !conn.connected);

  const modeNames = {
    demo: 'โหมดจำลอง AION V (Demo)',
    gac_native: conn.connected ? 'เชื่อมต่อ GAC International แล้ว' : 'รอเชื่อมต่อ GAC Native',
    gac_direct: conn.connected ? 'เชื่อมต่อ GAC Cloud แล้ว' : 'รอ Token GAC Cloud',
    proxy_bridge: conn.connected ? 'เชื่อมต่อ Proxy Bridge แล้ว' : 'Proxy ขัดข้อง',
  };
  document.getElementById('gac-mode-label').textContent = modeNames[conn.mode] || conn.mode;
  document.getElementById('vehicle-plate').textContent = state.spec.vin.slice(-8);

  // Resolve exact Official GAC vehicle render & spec from API / Catalog
  const visual = gac.getResolvedVisual();
  const heroImg = document.getElementById('hero-car-img');
  if (heroImg.getAttribute('src') !== visual.imgSrc) {
    heroImg.setAttribute('src', visual.imgSrc);
  }
  const isLightTheme = currentTheme === 'light';
  const baseDropShadow = isLightTheme
    ? 'drop-shadow(0 12px 18px rgba(15, 28, 36, 0.22))'
    : 'drop-shadow(0 16px 24px rgba(0, 0, 0, 0.56))';
  heroImg.style.filter =
    visual.cssFilter && visual.cssFilter !== 'none'
      ? `${visual.cssFilter} ${baseDropShadow}`
      : baseDropShadow;

  // Official Logo, Model Title, Eyebrow & Source Chip
  const logoEl = document.getElementById('official-model-logo');
  if (visual.model.logoImg) {
    logoEl.classList.remove('hidden');
    logoEl.setAttribute('src', visual.model.logoImg);
    // Avoid duplicating "AION V" text next to the official AION V wordmark logo
    const trimSuffix = state.spec.modelName.replace(/^GAC\s+/i, '').replace(/^AION\s+V\s*/i, '').trim();
    document.getElementById('car-model-title').textContent = trimSuffix || '602 Luxury';
  } else {
    logoEl.classList.add('hidden');
    document.getElementById('car-model-title').textContent = state.spec.modelName;
  }

  document.getElementById('model-eyebrow').textContent = state.spec.tagline || visual.model.tagline;
  document.getElementById('visual-source-chip').textContent = state.spec.detectedFromApi
    ? `ซิงค์รุ่นจาก GAC API • ${visual.colorObj ? visual.colorObj.nameTh : state.spec.modelName}`
    : visual.colorObj
    ? `Official GAC • ${visual.colorObj.nameTh}`
    : `Official GAC • ${visual.model.displayName}`;

  document.getElementById('btn-angle-34').classList.toggle('active', state.spec.cameraAngle !== 'side');
  document.getElementById('btn-angle-side').classList.toggle('active', state.spec.cameraAngle === 'side');
  renderColorSwatchesBar(state);

  const svgKwh = document.getElementById('svg-bat-kwh-text');
  if (svgKwh) svgKwh.textContent = `${state.spec.batteryCapacityKwh.toFixed(1)} kWh`;

  if (conn.lastSync) {
    const t = conn.lastSync.toLocaleTimeString('th-TH', { hour: '2-digit', minute: '2-digit', second: '2-digit' });
    const lsync = document.getElementById('last-sync-text');
    if (lsync) lsync.textContent = `ซิงค์ ${t} (${conn.latencyMs}ms)`;
    const rsync = document.getElementById('right-last-sync-text');
    if (rsync) rsync.textContent = `อัปเดตข้อมูลรถล่าสุด: ${t} • ${conn.mode === 'demo' ? 'Demo' : 'GAC Cloud'}`;
  }
  const chip12v = document.getElementById('hud-12v-chip');
  if (chip12v) {
    const v12 = typeof state.auxVoltage === 'number' ? state.auxVoltage.toFixed(1) : '12.6';
    chip12v.textContent = `12V: ${v12}V • 14.2 kWh/100`;
  }

  // Right-column Odometer + Cabin / Outside temperature strip
  const odoEl = document.getElementById('hud-odometer');
  if (odoEl) odoEl.textContent = `${state.odometerKm.toLocaleString()} กม.`;
  const consEl = document.getElementById('hud-consumption');
  if (consEl) consEl.textContent = `${Number(state.consumptionKwh100 || 14.2).toFixed(1)} kWh/100กม.`;
  document.getElementById('hud-cabin-temp').textContent = `${state.hvac.cabinTempC.toFixed(1)}°C`;
  const outsideEl = document.getElementById('hud-outside-temp');
  if (outsideEl) {
    if (state.hvac && typeof state.hvac.outsideTempC === 'number') {
      outsideEl.textContent = `${state.hvac.outsideTempC.toFixed(1)}°C`;
    } else if (typeof latestOutsideTempC === 'number') {
      outsideEl.textContent = `${latestOutsideTempC}°C`;
    }
  }

  // Battery & Charging
  document.getElementById('bat-soc-val').textContent = Math.round(state.soc);
  document.getElementById('bat-range-val').textContent = state.rangeKm;
  document.getElementById('bat-wltp-val').textContent = `(~${state.rangeWltpKm} km WLTP)`;
  document.getElementById('bat-bar-fill').style.width = `${state.soc}%`;
  document.getElementById('bat-temp-val').textContent = `${state.batteryTempC.toFixed(1)}°C`;
  document.getElementById('bat-volt-val').textContent = `${state.hvVoltage.toFixed(1)} V`;

  const chargePill = document.getElementById('charging-pill');
  const floorGlow = document.getElementById('charging-floor-glow');
  if (state.isCharging) {
    chargePill.classList.remove('hidden');
    chargePill.textContent = `⚡ กำลังชาร์จ DC ${state.chargePowerKw.toFixed(1)} kW • อีก ${state.chargeRemainMin} นาทีเต็ม`;
    floorGlow.classList.remove('hidden');
  } else {
    chargePill.classList.add('hidden');
    floorGlow.classList.add('hidden');
  }

  document.getElementById('hazard-glow-overlay').classList.toggle('hidden', !state.hazardOn);

  // 3D Showroom Floating Badges
  const anyDoorOpen = state.doors.fl || state.doors.fr || state.doors.rl || state.doors.rr;
  const lockDot = document.getElementById('badge-lock-dot');
  lockDot.classList.toggle('unlocked', !state.isLocked || anyDoorOpen);
  document.getElementById('badge-lock-text').textContent = anyDoorOpen
    ? 'มีประตูเปิดอยู่!'
    : state.isLocked
    ? 'ประตูล็อกทั้งหมด'
    : 'ปลดล็อกรถแล้ว';

  document.getElementById('badge-ac-text').textContent = state.hvac.acOn
    ? `แอร์เปิด ${state.hvac.targetTempC.toFixed(1)}°C`
    : 'แอร์ปิดอยู่';

  const fridgeTextEl = document.getElementById('badge-fridge-text');
  if (fridgeTextEl && state.fridge) {
    if (!state.fridge.on) {
      fridgeTextEl.textContent = 'ตู้เย็น ปิดอยู่';
    } else {
      const frLabel = state.fridge.mode === 'WARM' ? 'อุ่นร้อน' : state.fridge.mode === 'FREEZE' ? 'แช่แข็ง' : 'แช่เย็น';
      fridgeTextEl.textContent = `ตู้เย็น ${frLabel} ${Math.round(state.fridge.tempC)}°C`;
    }
  }

  document.getElementById('badge-charge-text').textContent = state.isCharging
    ? `กำลังชาร์จ ${state.chargePowerKw.toFixed(0)} kW`
    : state.doors.chargePort
    ? 'ฝาชาร์จเปิด'
    : 'พอร์ตชาร์จปิด';

  document.getElementById('badge-trunk-text').textContent = state.doors.trunk
    ? 'ฝาท้ายเปิดอยู่'
    : 'ฝาท้ายปิดสนิท';

  // SVG Chassis Interactive States
  const doorIds = [
    ['fl', 'svg-door-fl', -16, 45, 142],
    ['fr', 'svg-door-fr', 16, 195, 142],
    ['rl', 'svg-door-rl', -16, 45, 238],
    ['rr', 'svg-door-rr', 16, 195, 238],
  ];
  const svgClosedFill = isLightTheme ? '#D3E6EE' : '#252B2F';
  const svgLockedStroke = isLightTheme ? '#00677E' : '#7AD0E8';
  const svgUnlockedStroke = isLightTheme ? '#5A676D' : '#899296';
  const svgOpenFill = isLightTheme ? '#FFE4BD' : '#533B00';
  const svgOpenStroke = isLightTheme ? '#B25E00' : '#FFB95C';
  const svgChargeIdleFill = isLightTheme ? '#CFE0E8' : '#1B2024';
  const svgSuccessFill = isLightTheme ? '#186A3B' : '#6EDB97';

  for (const [key, elId, angle, cx, cy] of doorIds) {
    const gEl = document.getElementById(elId);
    const pathEl = gEl.querySelector('path');
    const isOpen = state.doors[key];
    gEl.setAttribute('transform', isOpen ? `rotate(${angle} ${cx} ${cy})` : '');
    pathEl.setAttribute('stroke', isOpen ? svgOpenStroke : state.isLocked ? svgLockedStroke : svgUnlockedStroke);
    pathEl.setAttribute('fill', isOpen ? svgOpenFill : svgClosedFill);
  }

  const trunkRect = document.querySelector('#svg-trunk rect');
  trunkRect.setAttribute('stroke', state.doors.trunk ? svgOpenStroke : svgLockedStroke);
  trunkRect.setAttribute('fill', state.doors.trunk ? svgOpenFill : svgClosedFill);

  const cpCircle = document.querySelector('#svg-charge-port circle');
  cpCircle.setAttribute('fill', state.isCharging ? svgSuccessFill : state.doors.chargePort ? svgOpenStroke : svgChargeIdleFill);

  // TPMS 4 Wheels (Inside Chassis & TPMS Tab)
  const unit = state.tpmsUnit;
  document.querySelectorAll('.tpms-unit').forEach((u) => (u.textContent = unit));

  let anyLowTire = false;
  for (const pos of ['fl', 'fr', 'rl', 'rr']) {
    const tire = state.tpms[pos];
    const formatted = gac.formatPressure(tire.psi);
    document.getElementById(`tpms-${pos}-val`).textContent = formatted;
    document.getElementById(`tpms-${pos}-temp`).textContent = `${tire.tempC}°C`;

    const low = tire.psi < 31.0;
    if (low) anyLowTire = true;
    document.getElementById(`tpms-card-${pos}`).classList.toggle('warn', low);
  }
  document.getElementById('btn-tpms-unit').textContent = anyLowTire
    ? `⚠ ลมยางอ่อน • ${unit} (แตะเปลี่ยน)`
    : `หน่วยวัด: ${unit} (แตะเพื่อเปลี่ยน)`;
}

const persistedVehicleColor = androidBridge.loadVehicleColor();
if (persistedVehicleColor && AION_V_COLORS[persistedVehicleColor]) {
  gac.applyLocalModelAndColor(gac.state.spec.modelId, persistedVehicleColor, false);
}

gac.subscribe(renderVehicleTelemetry);
gac.startPolling();

// ==================== GPS SPEEDOMETER, DRIVE SIMULATOR & TRIP A / TRIP B ====================
const MAX_GAUGE_SPEED = 180; // km/h full 240-deg sweep (r=48 -> 201px arc of 302px circumference)
const ARC_MAX_LEN = 201;

let tripData = androidBridge.loadTripData();
let lastGpsFix = null;
let lastTripSaveMs = 0;

let speedState = {
  speedKmh: 0,
  headingDeg: 0,
  maxSpeedKmh: tripData.tripA ? Number(tripData.tripA.maxSpeedKmh) || 0 : 0,
  tripKm: tripData.tripA ? Number(tripData.tripA.distanceKm) || 0 : 0,
  simRunning: false,
  simPhase: 0,
};

function haversineKm(lat1, lon1, lat2, lon2) {
  const toRad = (deg) => (deg * Math.PI) / 180;
  const R = 6371;
  const dLat = toRad(lat2 - lat1);
  const dLon = toRad(lon2 - lon1);
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

function formatDriveTime(totalSec) {
  const safe = Math.max(0, Math.floor(Number(totalSec) || 0));
  const hrs = Math.floor(safe / 3600);
  const mins = Math.floor((safe % 3600) / 60);
  return `${String(hrs).padStart(2, '0')}:${String(mins).padStart(2, '0')}`;
}

function persistTripData(force = false) {
  const now = Date.now();
  if (!force && now - lastTripSaveMs < 2000) return;
  lastTripSaveMs = now;
  androidBridge.saveTripData(tripData);
}

function accumulateTripSample(deltaKm, currentKmh, deltaSec, forceSave = false) {
  const safeKm = Math.max(0, Number(deltaKm) || 0);
  const safeKmh = Math.max(0, Math.round(Number(currentKmh) || 0));
  const safeSec = Math.max(0, Number(deltaSec) || 0);

  ['tripA', 'tripB'].forEach((slotKey) => {
    const slot = tripData[slotKey];
    if (!slot) return;
    slot.distanceKm = Number((Number(slot.distanceKm || 0) + safeKm).toFixed(2));
    if (safeKmh > (Number(slot.maxSpeedKmh) || 0)) {
      slot.maxSpeedKmh = safeKmh;
    }
    if (safeKmh > 0 || safeKm > 0) {
      slot.driveSec = (Number(slot.driveSec) || 0) + safeSec;
    }
  });

  speedState.tripKm = tripData.tripA ? Number(tripData.tripA.distanceKm) || 0 : speedState.tripKm;
  speedState.maxSpeedKmh = tripData.tripA ? Number(tripData.tripA.maxSpeedKmh) || 0 : speedState.maxSpeedKmh;
  persistTripData(forceSave);
  renderTripUI();
}

function renderTripUI() {
  const a = tripData.tripA || { distanceKm: 0, maxSpeedKmh: 0, driveSec: 0 };
  const b = tripData.tripB || { distanceKm: 0, maxSpeedKmh: 0, driveSec: 0 };
  const hist = Array.isArray(tripData.history) ? tripData.history : [];

  const aDistEl = document.getElementById('trip-a-dist');
  const aMetaEl = document.getElementById('trip-a-meta');
  const bDistEl = document.getElementById('trip-b-dist');
  const bMetaEl = document.getElementById('trip-b-meta');
  const histCountEl = document.getElementById('trip-history-count');

  if (aDistEl) aDistEl.textContent = Number(a.distanceKm || 0).toFixed(1);
  if (aMetaEl) aMetaEl.textContent = `${formatDriveTime(a.driveSec)} • max ${Math.round(a.maxSpeedKmh || 0)} km/h`;
  if (bDistEl) bDistEl.textContent = Number(b.distanceKm || 0).toFixed(1);
  if (bMetaEl) bMetaEl.textContent = `${formatDriveTime(b.driveSec)} • max ${Math.round(b.maxSpeedKmh || 0)} km/h`;
  if (histCountEl) histCountEl.textContent = String(hist.length);

  const statDist = document.getElementById('trip-dist-val');
  const statMax = document.getElementById('trip-max-speed');
  if (statDist) statDist.textContent = `${Number(a.distanceKm || 0).toFixed(1)} km`;
  if (statMax) statMax.textContent = `${Math.round(a.maxSpeedKmh || 0)} km/h`;
}

function resetTripSlot(slotKey, label) {
  tripData[slotKey] = {
    distanceKm: 0,
    maxSpeedKmh: 0,
    driveSec: 0,
    startedAt: new Date().toISOString(),
  };
  if (slotKey === 'tripA') {
    speedState.tripKm = 0;
    speedState.maxSpeedKmh = 0;
  }
  persistTripData(true);
  renderTripUI();
  showToast(`รีเซ็ตระยะทาง ${label} เป็น 0.0 km แล้ว`);
}

function saveTripSlotToArchive(slotKey, label) {
  const slot = tripData[slotKey] || { distanceKm: 0, maxSpeedKmh: 0, driveSec: 0 };
  if (!Array.isArray(tripData.history)) tripData.history = [];
  const entry = {
    id: `hist_${Date.now()}_${slotKey}`,
    label,
    distanceKm: Number(Number(slot.distanceKm || 0).toFixed(1)),
    maxSpeedKmh: Math.round(slot.maxSpeedKmh || 0),
    driveSec: Math.round(slot.driveSec || 0),
    savedAt: new Date().toISOString(),
  };
  tripData.history.unshift(entry);
  if (tripData.history.length > 50) {
    tripData.history = tripData.history.slice(0, 50);
  }
  persistTripData(true);
  renderTripUI();
  showToast(`บันทึก ${label} (${entry.distanceKm.toFixed(1)} km) ลงประวัติถาวรแล้ว`);
}

function renderTripHistoryModal() {
  const listEl = document.getElementById('trip-history-list');
  if (!listEl) return;
  const hist = Array.isArray(tripData.history) ? tripData.history : [];
  if (hist.length === 0) {
    listEl.innerHTML =
      '<div class="trip-history-empty">ยังไม่มีประวัติทริปที่บันทึก — กดปุ่ม "บันทึก" บนการ์ด Trip A หรือ Trip B เพื่อเก็บสถิติระยะทาง</div>';
    return;
  }

  listEl.innerHTML = hist
    .map((item) => {
      const dt = new Date(item.savedAt || Date.now());
      const dateStr = dt.toLocaleString('th-TH', {
        day: '2-digit',
        month: 'short',
        year: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
      });
      return `
        <div class="trip-history-row">
          <div class="trip-history-main">
            <span class="trip-badge-tag">${item.label || 'Trip'}</span>
            <div>
              <strong>${Number(item.distanceKm || 0).toFixed(1)} km</strong>
              <span>เวลาขับขี่ ${formatDriveTime(item.driveSec)} • ความเร็วสูงสุด ${Math.round(item.maxSpeedKmh || 0)} km/h</span>
            </div>
          </div>
          <span class="trip-history-date">${dateStr}</span>
        </div>
      `;
    })
    .join('');
}

document.getElementById('btn-trip-a-reset').addEventListener('click', () => resetTripSlot('tripA', 'Trip A'));
document.getElementById('btn-trip-a-save').addEventListener('click', () => saveTripSlotToArchive('tripA', 'Trip A'));
document.getElementById('btn-trip-b-reset').addEventListener('click', () => resetTripSlot('tripB', 'Trip B'));
document.getElementById('btn-trip-b-save').addEventListener('click', () => saveTripSlotToArchive('tripB', 'Trip B'));

document.getElementById('btn-trip-history').addEventListener('click', () => {
  renderTripHistoryModal();
  document.getElementById('trip-history-modal').classList.remove('hidden');
});
document.getElementById('btn-close-trip-history').addEventListener('click', () => {
  document.getElementById('trip-history-modal').classList.add('hidden');
});
document.getElementById('btn-clear-trip-history').addEventListener('click', () => {
  tripData.history = [];
  persistTripData(true);
  renderTripUI();
  renderTripHistoryModal();
  showToast('ล้างประวัติการเดินทางทั้งหมดแล้ว');
});

renderTripUI();

function headingToCompass(deg) {
  const dirs = ['N', 'NE', 'E', 'SE', 'S', 'SW', 'W', 'NW'];
  const idx = Math.round(((deg % 360) / 45)) % 8;
  return `🧭 ${dirs[idx]} ${Math.round(deg)}°`;
}

function updateSpeedometerUI(kmh, heading = 0, powerKw = 0) {
  const clamped = Math.max(0, Math.min(MAX_GAUGE_SPEED, kmh));
  const arcLen = (clamped / MAX_GAUGE_SPEED) * ARC_MAX_LEN;
  document.getElementById('speedo-arc').setAttribute('stroke-dasharray', `${arcLen.toFixed(1)} 302`);
  document.getElementById('speed-value').textContent = Math.round(kmh);
  document.getElementById('compass-badge').textContent = headingToCompass(heading);
  document.getElementById('power-kw-val').textContent = powerKw.toFixed(1);

  if (kmh > speedState.maxSpeedKmh) {
    speedState.maxSpeedKmh = Math.round(kmh);
  }
  renderTripUI();
}

// ==================== CENTER GOOGLE MAPS NAVIGATION CONTROLLER ====================
const mapState = {
  lat: 13.7563,
  lng: 100.5018,
  hasGps: false,
  query: '',
  routeMode: false,
  fullscreen: false,
};

function syncCockpitMapFrame(recenter = false) {
  const iframe = document.getElementById('maps-embed-iframe');
  if (!iframe || !iframe.contentWindow) return;
  try {
    if (typeof iframe.contentWindow.cockpitMapUpdate === 'function') {
      iframe.contentWindow.cockpitMapUpdate({
        lat: mapState.lat,
        lng: mapState.lng,
        heading: 0,
        follow: true,
      });
    }
    if (recenter && typeof iframe.contentWindow.cockpitMapRecenter === 'function') {
      iframe.contentWindow.cockpitMapRecenter();
    }
  } catch (_) {}
}

function refreshCenterMapsView(reloadIframe = true) {
  const iframe = document.getElementById('maps-embed-iframe');
  const offlineBox = document.getElementById('maps-offline-fallback');
  const offlineCoords = document.getElementById('maps-offline-coords');
  const offlineDest = document.getElementById('maps-offline-dest');
  const statusEl = document.getElementById('maps-nav-status');
  const clearBtn = document.getElementById('btn-maps-clear');
  const isOnline = typeof navigator === 'undefined' || navigator.onLine !== false;

  if (clearBtn) {
    clearBtn.classList.toggle('hidden', !mapState.query);
  }

  if (offlineBox) {
    offlineBox.classList.toggle('hidden', isOnline);
  }
  if (offlineCoords) {
    offlineCoords.textContent = `พิกัดรถล่าสุด: ${mapState.lat.toFixed(4)}° N, ${mapState.lng.toFixed(4)}° E`;
  }
  if (offlineDest) {
    offlineDest.textContent = mapState.query
      ? `จุดหมายที่เลือก: "${mapState.query}" (เปิดในแอป Google Maps ได้ทันที)`
      : 'กำลังรอสัญญาณอินเทอร์เน็ต — แสดงโหมด GPS Standby';
  }

  if (statusEl) {
    if (!isOnline) {
      statusEl.textContent = mapState.query
        ? `📡 ออฟไลน์ • จุดหมาย "${mapState.query}" (${mapState.lat.toFixed(4)}, ${mapState.lng.toFixed(4)})`
        : `📡 ออฟไลน์ • พิกัดล่าสุด (${mapState.lat.toFixed(4)}, ${mapState.lng.toFixed(4)})`;
    } else if (mapState.query && mapState.routeMode) {
      statusEl.textContent = `🧭 พร้อมส่ง Intent นำทาง "${mapState.query}" ไป Google Maps จริง`;
    } else if (mapState.query) {
      statusEl.textContent = `🔎 จุดหมาย: "${mapState.query}" (แตะเปิด Google Maps จริงเพื่อดูเส้นทาง)`;
    } else {
      const srcLabel = mapState.hasGps ? 'พิกัด GPS รถปัจจุบัน' : 'พิกัดกรุงเทพฯ';
      statusEl.textContent = `📍 OSM Dark Fallback (ไม่มีลายน้ำ) • ${srcLabel}`;
    }
  }

  if (iframe && isOnline) {
    if (!iframe.getAttribute('src') || !iframe.getAttribute('src').includes('cockpit_map.html')) {
      iframe.setAttribute('src', 'cockpit_map.html');
    }
    syncCockpitMapFrame(Boolean(reloadIframe));
  }
}

(function initCenterMapsController() {
  const zoneEl = document.getElementById('maps-center-zone');
  const formEl = document.getElementById('maps-search-form');
  const inputEl = document.getElementById('maps-search-input');
  const clearBtn = document.getElementById('btn-maps-clear');
  const chipBtns = document.querySelectorAll('.maps-chip-btn');
  const myLocBtn = document.getElementById('btn-maps-my-loc');
  const routeBtn = document.getElementById('btn-maps-route-nav');
  const expandBtn = document.getElementById('btn-maps-expand');
  const embedNativeBtn = document.getElementById('btn-maps-embed-native');
  const splitNativeBtn = document.getElementById('btn-maps-split-native');
  const returnHomeBtn = document.getElementById('btn-maps-return-home');
  const openAppBtn = document.getElementById('btn-maps-open-app');
  const offlineOpenBtn = document.getElementById('btn-maps-offline-open');
  const stageFrame = document.getElementById('maps-stage-frame');

  function runMapSearch(rawQuery, route = false) {
    const q = String(rawQuery || '').trim();
    mapState.query = q;
    mapState.routeMode = Boolean(route && q);
    if (inputEl && inputEl.value !== q) inputEl.value = q;
    chipBtns.forEach((b) => {
      b.classList.toggle('active', Boolean(q) && b.dataset.mapQuery === q);
    });
    refreshCenterMapsView(true);
  }

  if (formEl) {
    formEl.addEventListener('submit', (e) => {
      e.preventDefault();
      const q = inputEl ? inputEl.value.trim() : '';
      if (!q) {
        runMapSearch('', false);
        showToast('รีเซ็ตแผนที่กลับไปยังตำแหน่งปัจจุบันแล้ว');
        return;
      }
      runMapSearch(q, false);
      showToast(`ค้นหา "${q}" บนแผนที่ Google Maps แล้ว`);
    });
  }

  if (clearBtn) {
    clearBtn.addEventListener('click', () => {
      runMapSearch('', false);
      showToast('ล้างจุดหมายและกลับสู่พิกัดปัจจุบันแล้ว');
    });
  }

  chipBtns.forEach((chip) => {
    chip.addEventListener('click', () => {
      const q = chip.dataset.mapQuery || '';
      runMapSearch(q, false);
      showToast(`ค้นหา "${q}" ใกล้ตำแหน่งรถแล้ว`);
    });
  });

  if (myLocBtn) {
    myLocBtn.addEventListener('click', () => {
      runMapSearch('', false);
      if ('geolocation' in navigator) {
        navigator.geolocation.getCurrentPosition(
          (pos) => {
            mapState.lat = pos.coords.latitude;
            mapState.lng = pos.coords.longitude;
            mapState.hasGps = true;
            refreshCenterMapsView(true);
            showToast('ปรับแผนที่มาที่พิกัด GPS รถปัจจุบันแล้ว');
          },
          () => {
            refreshCenterMapsView(true);
            showToast('แสดงแผนที่ตำแหน่งอ้างอิงปัจจุบันแล้ว');
          },
          { timeout: 3500 }
        );
      } else {
        refreshCenterMapsView(true);
      }
    });
  }

  if (routeBtn) {
    routeBtn.addEventListener('click', () => {
      const typed = inputEl ? inputEl.value.trim() : '';
      const q = typed || mapState.query;
      if (!q) {
        if (inputEl) inputEl.focus();
        showToast('กรุณาพิมพ์จุดหมายหรือเลือกหมวดด้านบนก่อนเริ่มนำทาง');
        return;
      }
      runMapSearch(q, true);
      if (androidBridge.isNativeApk) {
        const res = androidBridge.launchMapsFullscreen({ query: q, startNavigation: true });
        if (res && res.message) showToast(res.message);
      } else {
        showToast(`แสดงเส้นทางนำทางไปยัง "${q}" บนแผนที่แล้ว`);
      }
    });
  }

  if (expandBtn && zoneEl) {
    expandBtn.addEventListener('click', () => {
      mapState.fullscreen = !mapState.fullscreen;
      zoneEl.classList.toggle('maps-fullscreen-mode', mapState.fullscreen);
      expandBtn.textContent = mapState.fullscreen ? '✕ ย่อจอ' : '⛶ เต็มจอ';
      expandBtn.title = mapState.fullscreen ? 'ย่อแผนที่กลับสู่เลย์เอาต์ 3 คอลัมน์' : 'ขยายแผนที่เต็มหน้าจอ';
    });
  }

  if (embedNativeBtn && stageFrame) {
    embedNativeBtn.addEventListener('click', () => {
      const rect = stageFrame.getBoundingClientRect();
      const q = (inputEl ? inputEl.value.trim() : '') || mapState.query;
      const res = androidBridge.launchMapsInBounds(rect, {
        query: q,
        startNavigation: mapState.routeMode,
      });
      if (res && res.message) {
        showToast(res.message);
      }
    });
  }

  if (splitNativeBtn) {
    splitNativeBtn.addEventListener('click', () => {
      const q = (inputEl ? inputEl.value.trim() : '') || mapState.query;
      const res = androidBridge.launchMapsSplitScreen({
        query: q,
        startNavigation: Boolean(q && mapState.routeMode),
      });
      if (res && res.message) showToast(res.message);
    });
  }

  if (returnHomeBtn) {
    returnHomeBtn.addEventListener('click', () => {
      const res = androidBridge.returnToLauncherHome();
      if (res && res.message) showToast(res.message);
    });
  }

  const handleOpenApp = () => {
    const q = (inputEl ? inputEl.value.trim() : '') || mapState.query;
    const res = androidBridge.launchMapsFullscreen({
      query: q,
      startNavigation: Boolean(q && mapState.routeMode),
    });
    if (res && res.message) showToast(res.message);
  };
  if (openAppBtn) openAppBtn.addEventListener('click', handleOpenApp);
  if (offlineOpenBtn) offlineOpenBtn.addEventListener('click', handleOpenApp);

  window.addEventListener('online', () => refreshCenterMapsView(true));
  window.addEventListener('offline', () => refreshCenterMapsView(false));
  refreshCenterMapsView(false);
})();

// Start real GPS watcher (works automatically on Android AI Box!)
if ('geolocation' in navigator) {
  navigator.geolocation.watchPosition(
    (pos) => {
      mapState.lat = pos.coords.latitude;
      mapState.lng = pos.coords.longitude;
      if (!mapState.hasGps) {
        mapState.hasGps = true;
        refreshCenterMapsView(!mapState.query);
      } else {
        refreshCenterMapsView(false);
      }
      if (speedState.simRunning) return;
      const mps = pos.coords.speed;
      const kmh = typeof mps === 'number' && mps > 0 ? mps * 3.6 : 0;
      const heading = typeof pos.coords.heading === 'number' && !Number.isNaN(pos.coords.heading) ? pos.coords.heading : 0;
      document.getElementById('gps-status-sub').textContent = `สัญญาณ GPS สด (±${Math.round(pos.coords.accuracy)} ม.)`;

      const nowMs = Date.now();
      let deltaKm = 0;
      let deltaSec = 0;
      if (lastGpsFix) {
        const dist = haversineKm(lastGpsFix.lat, lastGpsFix.lon, pos.coords.latitude, pos.coords.longitude);
        deltaSec = Math.max(0, (nowMs - lastGpsFix.ts) / 1000);
        if (dist >= 0.005 && dist <= 0.5) {
          deltaKm = dist;
        }
      }
      lastGpsFix = { lat: pos.coords.latitude, lon: pos.coords.longitude, ts: nowMs };
      if (deltaKm > 0 || kmh > 1) {
        accumulateTripSample(deltaKm, kmh, deltaSec);
      }

      if (kmh > 1 && gac.state.gear === 'P') {
        gac.state.gear = 'D';
        gac.notify();
      }
      updateSpeedometerUI(kmh, heading, kmh * 0.22);
    },
    () => {
      document.getElementById('gps-status-sub').textContent = 'พร้อมรับ GPS บน AI Box (กด "ทดสอบขับ" เพื่อจำลอง)';
    },
    { enableHighAccuracy: true, maximumAge: 1000 }
  );
}

// Interactive Drive Simulation for testing on PC or parked car
let simInterval = null;
document.getElementById('btn-drive-sim').addEventListener('click', () => {
  speedState.simRunning = !speedState.simRunning;
  const btn = document.getElementById('btn-drive-sim');
  btn.classList.toggle('running', speedState.simRunning);
  btn.textContent = speedState.simRunning ? '■ หยุดจำลอง' : '▶ ทดสอบขับ';

  if (speedState.simRunning) {
    gac.state.isCharging = false;
    gac.state.gear = 'D';
    gac.state.isLocked = true;
    gac.notify();
    document.getElementById('gps-status-sub').textContent = 'กำลังจำลองการขับขี่ AION V บนทางด่วน';

    simInterval = setInterval(() => {
      speedState.simPhase += 0.08;
      // Smooth realistic highway cruise between 42 and 108 km/h
      const target = 74 + Math.sin(speedState.simPhase) * 32 + Math.cos(speedState.simPhase * 2.3) * 8;
      const delta = target - speedState.speedKmh;
      speedState.speedKmh += delta * 0.25;
      speedState.headingDeg = (speedState.headingDeg + 1.4) % 360;
      const deltaKm = (speedState.speedKmh / 3600) * 0.25;
      accumulateTripSample(deltaKm, speedState.speedKmh, 0.25);

      // Positive kW when accelerating, negative regen kW when decelerating
      const powerKw = delta >= -0.3 ? speedState.speedKmh * 0.24 + delta * 6 : delta * 7.5;
      updateSpeedometerUI(speedState.speedKmh, speedState.headingDeg, powerKw);
    }, 250);
  } else {
    clearInterval(simInterval);
    speedState.speedKmh = 0;
    gac.state.gear = 'P';
    gac.notify();
    persistTripData(true);
    updateSpeedometerUI(0, speedState.headingDeg, 0);
    document.getElementById('gps-status-sub').textContent = 'จอดนิ่ง (Gear P)';
  }
});

// ==================== GAC CLOUD SETTINGS & NATIVE CAPTCHA / SMS OTP LOGIN MODAL ====================
const settingsModal = document.getElementById('gac-settings-modal');
let openedGacFromWi = false;
let activeGacAuthTab = 'otp';
let otpCooldownTimer = null;
let currentPuzzleX = 0;

function switchGacAuthTab(tabName) {
  activeGacAuthTab = tabName === 'token' ? 'token' : 'otp';
  const otpTabBtn = document.getElementById('tab-btn-gac-otp');
  const tokenTabBtn = document.getElementById('tab-btn-gac-token');
  const otpPanel = document.getElementById('gac-panel-otp');
  const tokenPanel = document.getElementById('gac-panel-token');

  if (otpTabBtn) otpTabBtn.classList.toggle('active', activeGacAuthTab === 'otp');
  if (tokenTabBtn) tokenTabBtn.classList.toggle('active', activeGacAuthTab === 'token');
  if (otpPanel) otpPanel.classList.toggle('hidden', activeGacAuthTab !== 'otp');
  if (tokenPanel) tokenPanel.classList.toggle('hidden', activeGacAuthTab !== 'token');
}

document.getElementById('tab-btn-gac-otp').addEventListener('click', () => {
  switchGacAuthTab('otp');
});
const _tabBtnToken = document.getElementById('tab-btn-gac-token');
if (_tabBtnToken) _tabBtnToken.addEventListener('click', () => switchGacAuthTab('token'));

function updatePuzzleSliderPosition(xVal) {
  const clamped = Math.max(0, Math.min(263, Math.round(Number(xVal) || 0)));
  currentPuzzleX = clamped;
  const slider = document.getElementById('gac-puzzle-slider');
  const piece = document.getElementById('gac-puzzle-piece');
  const label = document.getElementById('gac-puzzle-x-label');
  if (slider && Number(slider.value) !== clamped) slider.value = String(clamped);
  if (piece) piece.style.left = `${clamped}px`;
  if (label) label.textContent = `X = ${clamped} px`;
}

function renderGacPuzzleData(res) {
  const stage = document.getElementById('gac-puzzle-stage');
  const bg = document.getElementById('gac-puzzle-bg');
  const piece = document.getElementById('gac-puzzle-piece');
  if (!stage || !bg || !piece) return;
  bg.src = `data:image/png;base64,${res.background || ''}`;
  piece.src = `data:image/png;base64,${res.piece || ''}`;
  updatePuzzleSliderPosition(0);
  stage.classList.remove('hidden');
}

function renderVehiclePickerOptions() {
  const row = document.getElementById('gac-vehicle-picker-row');
  const sel = document.getElementById('cfg-gac-vehicle-select');
  if (!row || !sel) return;
  const vehicles = Array.isArray(gac.config.vehicles) ? gac.config.vehicles : [];
  if (vehicles.length === 0) {
    row.classList.add('hidden');
    sel.innerHTML = '';
    return;
  }
  sel.innerHTML = '';
  vehicles.forEach((v) => {
    const opt = document.createElement('option');
    opt.value = v.vin;
    const plate = v.plate ? ` (${v.plate})` : '';
    opt.textContent = `${v.model || 'AION'}${plate} • ${v.vin}`;
    if (v.vin === gac.config.vin) opt.selected = true;
    sel.appendChild(opt);
  });
  row.classList.remove('hidden');
}

function startOtpCooldown(seconds = 60) {
  const verifyPuzzleBtn = document.getElementById('btn-verify-puzzle-sms');
  if (!verifyPuzzleBtn) return;
  if (otpCooldownTimer) clearInterval(otpCooldownTimer);
  let left = seconds;
  verifyPuzzleBtn.disabled = true;
  verifyPuzzleBtn.textContent = `⏳ ส่งแล้ว (${left}s)`;
  otpCooldownTimer = setInterval(() => {
    left -= 1;
    if (left <= 0) {
      clearInterval(otpCooldownTimer);
      otpCooldownTimer = null;
      verifyPuzzleBtn.disabled = false;
      verifyPuzzleBtn.textContent = '📨 ตรวจสอบจิ๊กซอว์และส่ง SMS OTP';
    } else {
      verifyPuzzleBtn.textContent = `⏳ ส่งแล้ว (${left}s)`;
    }
  }, 1000);
}

function populateSettingsForm() {
  const c = gac.config;
  switchGacAuthTab(c.authMethod === 'token' ? 'token' : 'otp');

  const regSel = document.getElementById('cfg-gac-region');
  if (regSel) regSel.value = c.region || 'TH';
  document.getElementById('cfg-otp-phone').value = c.phone || '';

  const ns = gac.getNativeSessionStatus();
  const isAuthed = gac.isAuthenticated();
  const banner = document.getElementById('gac-session-banner');
  const sessionInfo = document.getElementById('gac-session-info');
  const logoutBtn = document.getElementById('btn-gac-logout');
  if (banner && sessionInfo) {
    if (isAuthed) {
      const mobileDisp = (ns && ns.mobile) || c.accountId || c.phone || 'Connected';
      const activeVin = (ns && ns.vin) || gac.state.spec.vin || c.vin;
      const activeReg = (ns && ns.region) || c.region || 'TH';
      sessionInfo.textContent = `✅ เชื่อมต่อ GAC (${activeReg}) • ${mobileDisp} • VIN: ${activeVin}`;
      banner.classList.remove('hidden');
    } else {
      banner.classList.add('hidden');
    }
  }
  if (logoutBtn) logoutBtn.classList.toggle('hidden', !isAuthed);
  renderVehiclePickerOptions();

  const loginResBox = document.getElementById('cfg-login-result');
  if (loginResBox) {
    if (isAuthed) {
      loginResBox.classList.remove('hidden', 'error');
      loginResBox.textContent =
        '✅ บัญชี GAC AION เชื่อมต่ออยู่แล้ว' +
        (c.accountId ? ` (${c.accountId})` : '') +
        ` • VIN: ${gac.state.spec.vin || c.vin}`;
    } else {
      loginResBox.classList.add('hidden');
    }
  }

  const _setVal = (id, v) => { const el = document.getElementById(id); if (el) el.value = v; };
  _setVal('cfg-mode', c.mode);
  _setVal('cfg-vin', gac.state.spec.vin || c.vin);
  _setVal('cfg-model', gac.state.spec.modelId || c.selectedModelId || 'AION_V_602');
  _setVal('cfg-color', gac.state.spec.colorCode || c.selectedColorCode || 'VOLCANO_ORANGE');
  _setVal('cfg-baseurl', c.baseUrl);
  _setVal('cfg-list-ep', c.endpoints.vehicleList || '/app/api/v1/vehicle/list');
  _setVal('cfg-status-ep', c.endpoints.vehicleStatus);
  _setVal('cfg-token', c.accessToken);
  const _useProxy = document.getElementById('cfg-use-proxy');
  if (_useProxy) _useProxy.checked = Boolean(c.useLocalProxy);
  _setVal('cfg-poll', c.pollIntervalSec);
  const _testRes = document.getElementById('cfg-test-result');
  if (_testRes) _testRes.classList.add('hidden');
}

function openGacSettingsModal(fromWi = false) {
  openedGacFromWi = Boolean(fromWi);
  populateSettingsForm();
  const backBtn = document.getElementById('btn-back-to-wi');
  if (backBtn) {
    backBtn.classList.toggle('hidden', !openedGacFromWi);
  }
  if (openedGacFromWi && permModal) {
    permModal.classList.add('hidden');
  }
  settingsModal.classList.remove('hidden');
}

async function closeGacSettingsModalAndReturnIfNeeded() {
  settingsModal.classList.add('hidden');
  if (openedGacFromWi) {
    openedGacFromWi = false;
    await androidBridge.refreshPermissionsStatus();
    const gacIdx = AI_BOX_PERMISSION_STEPS.findIndex((s) => s.key === 'gacLogin');
    if (gacIdx >= 0) activePermStepIdx = gacIdx;
    renderPermissionsUI();
    permModal.classList.remove('hidden');
  }
}

function readSettingsForm() {
  const phoneVal = document.getElementById('cfg-otp-phone').value.trim();
  const regEl = document.getElementById('cfg-gac-region');
  const regVal = regEl ? regEl.value : (gac.config.region || 'TH');
  const telMap = { TH: '66', SG: '65', MY: '60', ID: '62', PH: '63', VN: '84', AU: '61', NZ: '64' };
  const countryVal = telMap[regVal] || gac.config.countryCode || '66';
  return {
    mode: document.getElementById('cfg-mode').value,
    authMethod: activeGacAuthTab,
    region: regVal,
    countryCode: countryVal,
    phone: phoneVal,
    accountId: phoneVal ? `+${countryVal} ${phoneVal}` : gac.config.accountId,
    vin: document.getElementById('cfg-vin').value.trim() || 'LGWEE4A50R0088168',
    selectedModelId: document.getElementById('cfg-model').value,
    selectedColorCode: document.getElementById('cfg-color').value,
    baseUrl: document.getElementById('cfg-baseurl').value.trim() || 'https://sg-app-api.gac-international.com',
    accessToken: document.getElementById('cfg-token').value.trim(),
    useLocalProxy: document.getElementById('cfg-use-proxy').checked,
    pollIntervalSec: Number(document.getElementById('cfg-poll').value) || 30,
    endpoints: {
      ...gac.config.endpoints,
      vehicleList: document.getElementById('cfg-list-ep').value.trim() || '/app/api/v1/vehicle/list',
      vehicleStatus: document.getElementById('cfg-status-ep').value.trim() || '/app/api/v1/vehicle/status',
    },
  };
}

document.getElementById('btn-gac-settings').addEventListener('click', () => {
  openGacSettingsModal(false);
});

document.getElementById('btn-close-settings').addEventListener('click', () => {
  closeGacSettingsModalAndReturnIfNeeded();
});

document.getElementById('btn-back-to-wi').addEventListener('click', () => {
  closeGacSettingsModalAndReturnIfNeeded();
});

const openOfficialAionBtn = document.getElementById('btn-open-official-aion-app');
if (openOfficialAionBtn) {
  openOfficialAionBtn.addEventListener('click', () => {
    handleLoadCaptchaClick();
  });
}

async function handleLoadCaptchaClick() {
  const loginResBox = document.getElementById('cfg-login-result');
  const regEl = document.getElementById('cfg-gac-region');
  const regionCode = regEl ? regEl.value : 'TH';
  loginResBox.classList.remove('hidden', 'error');
  loginResBox.textContent = `⏳ กำลังโหลดภาพจิ๊กซอว์ Captcha จาก GAC (${regionCode})...`;

  const res = await gac.startGacCaptcha(regionCode);
  if (res && res.ok) {
    renderGacPuzzleData(res);
    loginResBox.classList.remove('hidden', 'error');
    loginResBox.textContent = res.isMock
      ? '🧩 โหลดจิ๊กซอว์จำลอง (PC Preview) แล้ว — ลากชิ้นจิ๊กซอว์ให้ตรงช่องว่างแล้วกดตรวจสอบ'
      : '🧩 โหลดจิ๊กซอว์จาก GAC International สำเร็จ — ลากชิ้นจิ๊กซอว์ให้ตรงช่องว่างแล้วกดส่ง SMS OTP';
  } else {
    loginResBox.classList.remove('hidden');
    loginResBox.classList.add('error');
    loginResBox.textContent = `⚠️ ${(res && res.error) ? res.error : 'โหลดจิ๊กซอว์ไม่สำเร็จ'}`;
  }
}

document.getElementById('btn-start-captcha').addEventListener('click', handleLoadCaptchaClick);
document.getElementById('btn-puzzle-reload').addEventListener('click', handleLoadCaptchaClick);

document.getElementById('gac-puzzle-slider').addEventListener('input', (e) => {
  updatePuzzleSliderPosition(e.target.value);
});
document.getElementById('btn-puzzle-left').addEventListener('click', () => {
  updatePuzzleSliderPosition(currentPuzzleX - 1);
});
document.getElementById('btn-puzzle-right').addEventListener('click', () => {
  updatePuzzleSliderPosition(currentPuzzleX + 1);
});

document.getElementById('btn-verify-puzzle-sms').addEventListener('click', async () => {
  const loginResBox = document.getElementById('cfg-login-result');
  const regEl = document.getElementById('cfg-gac-region');
  const regionCode = regEl ? regEl.value : 'TH';
  const phoneVal = document.getElementById('cfg-otp-phone').value;
  loginResBox.classList.remove('hidden', 'error');
  loginResBox.textContent = '⏳ กำลังตรวจสอบจิ๊กซอว์และขอรับรหัส SMS OTP...';

  const res = await gac.submitGacPuzzleAndRequestSms(regionCode, phoneVal, currentPuzzleX);
  if (res && res.ok) {
    loginResBox.classList.remove('hidden', 'error');
    loginResBox.textContent = `✅ ${res.message}`;
    startOtpCooldown(60);
    showToast('ส่งรหัส SMS OTP แล้ว');
  } else {
    loginResBox.classList.remove('hidden');
    loginResBox.classList.add('error');
    loginResBox.textContent = `⚠️ ${(res && res.error) ? res.error : 'ตรวจสอบจิ๊กซอว์ไม่สำเร็จ'}`;
    if (res && res.retryPuzzle) {
      if (res.newCaptcha && res.newCaptcha.ok) {
        renderGacPuzzleData(res.newCaptcha);
      } else {
        const fresh = await gac.startGacCaptcha(regionCode);
        if (fresh && fresh.ok) renderGacPuzzleData(fresh);
      }
    }
  }
});

document.getElementById('btn-verify-otp').addEventListener('click', async () => {
  const loginResBox = document.getElementById('cfg-login-result');
  const regEl = document.getElementById('cfg-gac-region');
  const regionCode = regEl ? regEl.value : 'TH';
  const phoneVal = document.getElementById('cfg-otp-phone').value;
  const otpVal = document.getElementById('cfg-otp-code').value;

  loginResBox.classList.remove('hidden', 'error');
  loginResBox.textContent = '⏳ กำลังยืนยัน OTP, แลก SSO Ticket และดึงข้อมูลรถของคุณ...';

  const res = await gac.completeGacSmsLogin(regionCode, phoneVal, otpVal, { forceMock: false });
  if (res && res.ok) {
    populateSettingsForm();
    const puzzleStage = document.getElementById('gac-puzzle-stage');
    if (puzzleStage) puzzleStage.classList.add('hidden');
    await androidBridge.refreshPermissionsStatus();
    renderPermissionsUI();
    loginResBox.classList.remove('hidden', 'error');
    loginResBox.textContent =
      `✅ ${res.message || 'ล็อกอินสำเร็จ!'} (WI-09 ผ่านแล้ว)` +
      (openedGacFromWi ? " — กด '← กลับหน้าคู่มือ Step WI' เพื่อเสร็จสิ้น" : '');
    showToast('เชื่อมต่อ GAC International และซิงค์รถสำเร็จแล้ว');
  } else {
    loginResBox.classList.remove('hidden');
    loginResBox.classList.add('error');
    loginResBox.textContent = `⚠️ ${(res && res.error) ? res.error : 'ยืนยัน OTP ไม่สำเร็จ'}`;
  }
});

document.getElementById('btn-gac-demo-otp').addEventListener('click', async () => {
  const phoneEl = document.getElementById('cfg-otp-phone');
  const codeEl = document.getElementById('cfg-otp-code');
  const regEl = document.getElementById('cfg-gac-region');
  if (phoneEl && !phoneEl.value.trim()) phoneEl.value = '0812345678';
  if (codeEl) codeEl.value = '123456';
  const res = await gac.completeGacSmsLogin(
    regEl ? regEl.value : 'TH',
    phoneEl ? phoneEl.value : '0812345678',
    '123456',
    { forceMock: true }
  );
  populateSettingsForm();
  await androidBridge.refreshPermissionsStatus();
  renderPermissionsUI();

  const loginResBox = document.getElementById('cfg-login-result');
  loginResBox.classList.remove('hidden', 'error');
  loginResBox.textContent =
    `✅ ${res.message} • ผ่านขั้นตอน WI-09 แล้ว!` +
    (openedGacFromWi ? " (กด '← กลับหน้าคู่มือ Step WI' ด้านบนเพื่อตรวจสอบ)" : '');
  showToast('ทดสอบล็อกอินจำลองสำเร็จ (WI-09 ผ่านแล้ว)');
});

document.getElementById('btn-gac-logout').addEventListener('click', async () => {
  await gac.logoutGacNative();
  populateSettingsForm();
  await androidBridge.refreshPermissionsStatus();
  renderPermissionsUI();
  showToast('ออกจากระบบ GAC Cloud แล้ว');
});

document.getElementById('cfg-gac-vehicle-select').addEventListener('change', (e) => {
  gac.selectVehicle(e.target.value);
  populateSettingsForm();
  gac.fetchVehicleStatus();
  showToast(`เลือกใช้งานรถ VIN: ${e.target.value}`);
});

document.getElementById('btn-refresh-vehicles').addEventListener('click', async () => {
  const res = await gac.fetchNativeVehicles();
  renderVehiclePickerOptions();
  if (res && res.ok) {
    showToast(`อัปเดตรายชื่อรถจาก GAC แล้ว (${(res.vehicles || []).length} คัน)`);
  } else {
    showToast((res && res.error) ? res.error : 'ดึงรายชื่อรถไม่สำเร็จ');
  }
});

const _btnTestGac = document.getElementById('btn-test-gac');
if (_btnTestGac) _btnTestGac.addEventListener('click', async () => {
  const resBox = document.getElementById('cfg-test-result');
  gac.saveConfig(readSettingsForm());
  resBox.classList.remove('hidden', 'error');
  resBox.textContent = 'กำลังทดสอบเชื่อมต่อไปยัง GAC AION Cloud...';

  const result = await gac.fetchVehicleStatus();
  if (result.ok) {
    resBox.textContent =
      result.source === 'demo'
        ? '✅ โหมดจำลอง AION V พร้อมทำงานครบทุกฟังก์ชัน (แบตเตอรี่ 82%, TPMS 4 ล้อ, สั่งล็อก/แอร์ได้ทันที)'
        : '✅ เชื่อมต่อ GAC AION Cloud API สำเร็จ! ดึงข้อมูลรถเข้าสู่หน้าจอแล้ว';
  } else {
    resBox.classList.add('error');
    resBox.textContent = `⚠️ ${result.error}`;
  }
});

// Simulate receiving a live GAC TSP /vehicle/list + /vehicle/status payload to verify auto-model/image detection
let simPayloadIdx = 0;
const SAMPLE_GAC_API_PAYLOADS = [
  {
    data: {
      vehicle: {
        vin: 'LGWEE4A50R0099602',
        seriesCode: 'AY5',
        modelName: 'AION V 602 Luxury',
        colorName: 'Iceland Grey',
        odometer: 5120,
      },
      battery: { soc: 88, remainRange: 530, temperature: 30.5, voltage: 398.2 },
    },
  },
  {
    data: {
      vehicle: {
        vin: 'LGWEE4A50R0077500',
        seriesCode: 'AY5',
        modelName: 'AION V 500 Premium',
        colorName: 'Sahara Sand',
        odometer: 2840,
      },
      battery: { soc: 76, remainRange: 380, temperature: 31.0, voltage: 389.5 },
    },
  },
  {
    data: {
      vehicle: {
        vin: 'LGWEE4A50R0055490',
        seriesCode: 'AY2',
        modelName: 'AION Y Plus 490 Premium',
        odometer: 11240,
      },
      battery: { soc: 91, remainRange: 446, temperature: 30.8, voltage: 394.0 },
    },
  },
  {
    data: {
      vehicle: {
        vin: 'LGWEE4A50R0088168',
        seriesCode: 'AY5',
        modelName: 'AION V 602 Luxury',
        colorName: 'Volcano Orange',
        odometer: 4286,
      },
      battery: { soc: 82, remainRange: 494, temperature: 31.2, voltage: 396.4 },
    },
  },
];

const _btnSimPayload = document.getElementById('btn-sim-api-payload');
if (_btnSimPayload) _btnSimPayload.addEventListener('click', () => {
  const sample = SAMPLE_GAC_API_PAYLOADS[simPayloadIdx % SAMPLE_GAC_API_PAYLOADS.length];
  simPayloadIdx += 1;
  gac.state.spec.apiImageUrl34 = '';
  gac.state.spec.apiImageUrlSide = '';
  gac.extractVehicleIdentityFromApi(sample);
  gac.applyRemotePayload(sample);
  gac.notify();
  populateSettingsForm();

  const resBox = document.getElementById('cfg-test-result');
  resBox.classList.remove('hidden', 'error');
  resBox.textContent = `✅ จำลองรับ JSON จาก GAC API สำเร็จ: ตรวจพบรุ่น "${sample.data.vehicle.modelName}" (${sample.data.vehicle.colorName || 'Official Cutout'}) -> อัปเดตรูปรถและความจุแบตเตอรี่อัตโนมัติแล้ว!`;
  showToast(`ซิงค์รุ่นรถจาก API: ${sample.data.vehicle.modelName}`);
});

const _btnSaveGac = document.getElementById('btn-save-gac');
if (_btnSaveGac) _btnSaveGac.addEventListener('click', async () => {
  gac.state.spec.apiImageUrl34 = '';
  gac.state.spec.apiImageUrlSide = '';
  const nextCfg = readSettingsForm();
  if (nextCfg.selectedColorCode) {
    androidBridge.saveVehicleColor(nextCfg.selectedColorCode);
  }
  gac.saveConfig(nextCfg);
  showToast('บันทึกการตั้งค่าและอัปเดตรุ่น/สีรถเรียบร้อยแล้ว');
  await closeGacSettingsModalAndReturnIfNeeded();
});

// ==================== AI BOX STEP WI PERMISSIONS & GAC LOGIN WIZARD ====================
const permModal = document.getElementById('permissions-wizard-modal');
let activePermStepIdx = 0;

function selectFirstPendingStep() {
  const firstPending = AI_BOX_PERMISSION_STEPS.findIndex(
    (s) => !androidBridge.permissionsState[s.key]
  );
  activePermStepIdx = firstPending >= 0 ? firstPending : 0;
}

function showPermJumpFeedback(message, isWarn = false) {
  const box = document.getElementById('perm-jump-feedback');
  if (!box) return;
  if (!message) {
    box.className = 'perm-jump-feedback hidden';
    box.textContent = '';
    return;
  }
  box.className = `perm-jump-feedback${isWarn ? ' warn' : ''}`;
  box.textContent = message;
}

function renderPermissionsUI() {
  const perms = androidBridge.permissionsState;
  const grantedCount = androidBridge.getGrantedCount();
  const totalCount = AI_BOX_PERMISSION_STEPS.length;
  const allDone = grantedCount === totalCount;

  // Update Topbar Pill
  const topPill = document.getElementById('btn-permissions-menu');
  const topPillText = document.getElementById('perm-pill-text');
  topPill.classList.toggle('pending', !allDone);
  topPillText.textContent = allDone
    ? `สิทธิ์ AI Box ครบ ${grantedCount}/${totalCount}`
    : `สิทธิ์ AI Box ${grantedCount}/${totalCount}`;

  // Update Modal Header Counter
  const counterChip = document.getElementById('perm-wizard-counter');
  counterChip.textContent = allDone
    ? `✅ อนุญาตครบทั้ง ${totalCount} ขั้นตอนแล้ว`
    : `อนุญาตแล้ว ${grantedCount} / ${totalCount}`;
  counterChip.classList.toggle('all-done', allDone);

  // Environment Note & Mute Checkbox
  document.getElementById('perm-env-note').textContent = androidBridge.isNativeApk
    ? 'เชื่อมต่อกับระบบ Android ของกล่อง AI Box โดยตรง — อ่าน Step WI ก่อนกดเปิดหน้าตั้งค่าแต่ละขั้น'
    : `โหมดพรีวิว: แสดง Step WI ครบทั้ง ${totalCount} ขั้นตอนและจำลองการกดขอสิทธิ์/ล็อกอินเหมือนบนกล่อง AI Box จริง`;

  const muteChk = document.getElementById('chk-mute-perm-autopopup');
  if (muteChk) muteChk.checked = androidBridge.isAutoPopupMuted();

  const grantAllBtn = document.getElementById('btn-grant-all-perms');
  if (grantAllBtn) {
    grantAllBtn.classList.toggle('hidden', androidBridge.isNativeApk);
  }

  // Render Left 6-Step WI Sidebar
  const sidebar = document.getElementById('perm-steps-sidebar');
  sidebar.innerHTML = '';
  AI_BOX_PERMISSION_STEPS.forEach((step, idx) => {
    const isGranted = Boolean(perms[step.key]);
    const item = document.createElement('button');
    item.className = `perm-step-item${idx === activePermStepIdx ? ' active' : ''}${
      isGranted ? ' granted' : ''
    }`;
    item.innerHTML = `
      <div class="perm-step-num">${isGranted ? '✓' : step.stepNum}</div>
      <div class="perm-step-meta">
        <strong>${step.wiCode || ('WI-0' + step.stepNum)}: ${step.shortLabel}</strong>
        <span>${isGranted ? 'อนุญาตเรียบร้อยแล้ว' : 'อ่าน Step WI และตั้งค่า'}</span>
      </div>
    `;
    item.addEventListener('click', () => {
      activePermStepIdx = idx;
      showPermJumpFeedback('');
      renderPermissionsUI();
    });
    sidebar.appendChild(item);
  });

  // Render Active Step WI Detail Card
  const curStep = AI_BOX_PERMISSION_STEPS[activePermStepIdx] || AI_BOX_PERMISSION_STEPS[0];
  const curGranted = Boolean(perms[curStep.key]);

  document.getElementById('perm-detail-stepnum').textContent =
    `STEP ${curStep.wiCode || ('WI-0' + curStep.stepNum)} • ขั้นตอนที่ ${curStep.stepNum} จาก ${totalCount}`;
  const stateBadge = document.getElementById('perm-detail-status-badge');
  if (curStep.key === 'location' && curGranted && perms.locationServiceOn === false) {
    stateBadge.textContent = '⚠ แอปผ่านแล้ว แต่ GPS กล่องปิดอยู่';
    stateBadge.className = 'perm-state-badge waiting';
  } else {
    stateBadge.textContent = curGranted ? '✓ อนุญาตแล้ว' : 'รออนุญาตสิทธิ์';
    stateBadge.className = `perm-state-badge ${curGranted ? 'done' : 'waiting'}`;
  }

  document.getElementById('perm-detail-icon').textContent = curStep.icon;
  document.getElementById('perm-detail-title').textContent = curStep.title;
  document.getElementById('perm-detail-code').textContent = curStep.androidPerm;
  document.getElementById('perm-detail-target').textContent = curStep.targetScreen || 'Android System Settings';
  document.getElementById('perm-detail-why').textContent = curStep.whyNeeded;
  document.getElementById('perm-detail-howto').textContent = curStep.howToGrant;

  const wiList = document.getElementById('perm-wi-steps-list');
  if (wiList) {
    wiList.innerHTML = '';
    const stepsArr = Array.isArray(curStep.wiSteps) && curStep.wiSteps.length > 0
      ? curStep.wiSteps
      : [curStep.howToGrant];
    stepsArr.forEach((txt) => {
      const li = document.createElement('li');
      li.textContent = txt;
      wiList.appendChild(li);
    });
  }

  const grantBtn = document.getElementById('btn-grant-current-step');
  const fallbackBtn = document.getElementById('btn-open-appinfo-fallback');

  if (curStep.key === 'gacLogin') {
    if (curGranted) {
      grantBtn.classList.add('already-granted');
      grantBtn.textContent = '✓ ล็อกอิน GAC แล้ว — เปิดตั้งค่าบัญชีรถอีกครั้ง';
    } else {
      grantBtn.classList.remove('already-granted');
      grantBtn.textContent = `🚀 เข้าใจขั้นตอน — เปิดหน้าล็อกอิน GAC AION (${curStep.wiCode || 'WI-09'})`;
    }
    if (fallbackBtn) {
      fallbackBtn.textContent = '🔄 รีเฟรชสถานะ GAC';
      fallbackBtn.title = 'ตรวจสอบสถานะการเชื่อมต่อบัญชี GAC International';
    }
  } else {
    if (curStep.key === 'location' && curGranted && perms.locationServiceOn === false) {
      grantBtn.classList.remove('already-granted');
      grantBtn.textContent = '📍 เปิดหน้าตั้งค่า GPS ของกล่อง AI Box';
    } else if (curGranted) {
      grantBtn.classList.add('already-granted');
      grantBtn.textContent = `✓ อนุญาตแล้ว — เปิดหน้าตั้งค่า ${curStep.wiCode || ''} อีกครั้ง`;
    } else {
      grantBtn.classList.remove('already-granted');
      grantBtn.textContent = `🚀 เข้าใจขั้นตอน — เปิดหน้าตั้งค่า (${curStep.wiCode || ('Step ' + curStep.stepNum)})`;
    }
    if (fallbackBtn) {
      fallbackBtn.textContent = '⚙️ เปิดหน้า App Info ของระบบ (ทางสำรอง)';
      fallbackBtn.title = 'ใช้เมื่อปุ่มหลักไม่เด้งหรือกล่องบล็อกหน้าต่างขอสิทธิ์';
    }
  }

  // Footer finish button transforms into Primary Start button once all steps are complete
  const finishBtn = document.getElementById('btn-finish-perms');
  if (allDone) {
    finishBtn.className = 'primary-action-btn';
    finishBtn.textContent = '🚀 เริ่มใช้งาน AION V Launcher';
  } else {
    finishBtn.className = 'secondary-action-btn';
    finishBtn.textContent = 'ข้ามไปหน้าใช้งานก่อน';
  }
}

async function openPermissionsWizard(preferredStepKey) {
  showPermJumpFeedback('');
  await androidBridge.refreshPermissionsStatus();
  if (preferredStepKey) {
    const idx = AI_BOX_PERMISSION_STEPS.findIndex((s) => s.key === preferredStepKey);
    if (idx >= 0) {
      activePermStepIdx = idx;
    } else {
      selectFirstPendingStep();
    }
  } else {
    selectFirstPendingStep();
  }
  renderPermissionsUI();
  permModal.classList.remove('hidden');
}

document.getElementById('btn-permissions-menu').addEventListener('click', () => {
  openPermissionsWizard();
});

document.getElementById('btn-close-perms').addEventListener('click', () => {
  permModal.classList.add('hidden');
});

document.getElementById('btn-grant-current-step').addEventListener('click', async () => {
  const curStep = AI_BOX_PERMISSION_STEPS[activePermStepIdx] || AI_BOX_PERMISSION_STEPS[0];
  if (curStep.key === 'gacLogin') {
    openGacSettingsModal(true);
    return;
  }
  await androidBridge.requestPermissionStep(curStep.key);
  const res = androidBridge.getLastJumpResult();
  if (res && res.message) {
    showPermJumpFeedback(res.message, !res.opened);
    showToast(res.message);
  } else {
    showToast(`ดำเนินการขั้นตอน ${curStep.wiCode || curStep.stepNum}: ${curStep.shortLabel}`);
  }
  renderPermissionsUI();
});

document.getElementById('btn-open-appinfo-fallback').addEventListener('click', () => {
  const curStep = AI_BOX_PERMISSION_STEPS[activePermStepIdx] || AI_BOX_PERMISSION_STEPS[0];
  if (curStep.key === 'gacLogin') {
    await androidBridge.refreshPermissionsStatus();
    renderPermissionsUI();
    showPermJumpFeedback('เชื่อมต่อ GAC International โดยตรงได้ทันทีโดยไม่ต้องติดตั้งแอป AION บนกล่อง');
    return;
  }
  const ok = androidBridge.openAppDetailsFallback();
  const msg = ok
    ? 'เปิดหน้า App Info ของ AION V Launcher แล้ว (เข้า Permissions / Battery / Display over apps ได้จากหน้านี้)'
    : 'ไม่สามารถเปิดหน้า App Info ได้ กรุณาเข้า Settings > Apps > AION V Launcher ด้วยตนเอง';
  showPermJumpFeedback(msg, !ok);
  showToast(msg);
});

document.getElementById('btn-next-wi-step').addEventListener('click', () => {
  activePermStepIdx = (activePermStepIdx + 1) % AI_BOX_PERMISSION_STEPS.length;
  showPermJumpFeedback('');
  renderPermissionsUI();
});

document.getElementById('chk-mute-perm-autopopup').addEventListener('change', (e) => {
  androidBridge.setAutoPopupMuted(Boolean(e.target.checked));
});

document.getElementById('btn-grant-all-perms').addEventListener('click', async () => {
  const totalCount = AI_BOX_PERMISSION_STEPS.length;
  await androidBridge.grantAllStepsForPreview();
  activePermStepIdx = totalCount - 1;
  renderPermissionsUI();
  showPermJumpFeedback(`จำลองการอนุญาตสิทธิ์และล็อกอิน GAC ครบทั้ง ${totalCount} ขั้นตอนเรียบร้อยแล้ว`);
  showToast(`อนุญาตสิทธิ์กล่อง AI Box ครบทั้ง ${totalCount} ขั้นตอนเรียบร้อยแล้ว`);
});

document.getElementById('btn-reset-perms').addEventListener('click', () => {
  const totalCount = AI_BOX_PERMISSION_STEPS.length;
  androidBridge.resetWebPermissions();
  activePermStepIdx = 0;
  showPermJumpFeedback('');
  renderPermissionsUI();
  showToast(`รีเซ็ตสถานะสิทธิ์เพื่อทดสอบ Step WI-01 ถึง WI-0${totalCount} ใหม่`);
});

document.getElementById('btn-finish-perms').addEventListener('click', () => {
  androidBridge.markOnboardingSeen();
  permModal.classList.add('hidden');
});

window.addEventListener('aion-gac-auth-changed', async () => {
  await androidBridge.refreshPermissionsStatus();
  renderPermissionsUI();
});

// Listen for native Android callback when user returns from Android System Settings
window.addEventListener('aion-permissions-updated', async () => {
  await androidBridge.refreshPermissionsStatus();
  selectFirstPendingStep();
  renderPermissionsUI();
});

window.addEventListener('aion-permission-jump-result', (ev) => {
  const detail = ev && ev.detail;
  if (detail && detail.message) {
    showPermJumpFeedback(detail.message, Boolean(detail.suppressed));
    showToast(detail.message);
  }
});

// Startup permission check: notify Android WebReady and open Step WI automatically when APK needs setup (or ?wi=1 preview)
(async function initPermissionsOnboarding() {
  androidBridge.notifyWebReady();
  await androidBridge.refreshPermissionsStatus();
  renderPermissionsUI();
  if (androidBridge.shouldAutoOpenPermissionWizard()) {
    selectFirstPendingStep();
    renderPermissionsUI();
    permModal.classList.remove('hidden');
  }
})();

// ==================== NETWORK STATUS HUD & CONNECTION SWITCHER ====================
const NETWORK_ICONS_SVG = {
  wifi: `<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M5 12.55a11 11 0 0 1 14.08 0"/><path d="M8.53 16.11a6 6 0 0 1 6.95 0"/><circle cx="12" cy="19.5" r="1" fill="currentColor"/></svg>`,
  cellular: `<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M12 20v-7m-4 7v-4m8 4V9m4 11V5"/><circle cx="4" cy="19" r="1" fill="currentColor"/></svg>`,
  ethernet: `<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="4" y="4" width="16" height="12" rx="2"/><path d="M8 16v4m8-4v4m-4-4v4"/></svg>`,
  offline: `<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><line x1="2" y1="2" x2="22" y2="22"/><path d="M8.5 16.5a5 5 0 0 1 7 0"/><path d="M5 13a10 10 0 0 1 5.17-2.69M19 13a10 10 0 0 0-2.08-1.56"/></svg>`,
  online: `<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="9"/><path d="M3.6 9h16.8M3.6 15h16.8M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18"/></svg>`,
};

const FEEDBACK_ICONS = {
  switching: '⏳',
  success: '✅',
  settings: '⚙️',
  error: '⚠️',
};

function renderNetworkUI(status, switchState) {
  const isOffline = !status.online || status.transport === 'none';
  const isUnvalidated = !isOffline && status.source === 'native' && status.validated === false;
  const isSwitching = switchState.phase === 'switching';

  let hudType = 'Online';
  let modalType = 'เชื่อมต่ออินเทอร์เน็ต';
  let iconKey = 'online';

  if (isOffline) {
    hudType = 'Offline';
    modalType = 'ไม่ได้เชื่อมต่อ (Offline)';
    iconKey = 'offline';
  } else if (status.transport === 'wifi') {
    hudType = 'Wi-Fi';
    modalType = 'Wi-Fi';
    iconKey = 'wifi';
  } else if (status.transport === 'cellular') {
    hudType = status.cellularGen || '4G/5G';
    modalType = status.cellularGen ? `Cellular ${status.cellularGen}` : 'Cellular';
    iconKey = 'cellular';
  } else if (status.transport === 'ethernet') {
    hudType = 'LAN';
    modalType = 'Ethernet';
    iconKey = 'ethernet';
  }

  const subtitle = isOffline
    ? 'ออฟไลน์'
    : status.networkName
    ? status.networkName
    : status.ssidHidden
    ? 'Wi-Fi (ต้องเปิด GPS เพื่อดูชื่อ)'
    : 'เชื่อมต่อแล้ว';

  // Top-bar HUD Pill
  const pill = document.getElementById('btn-network-menu');
  pill.classList.toggle('offline', isOffline);
  pill.classList.toggle('unvalidated', isUnvalidated);
  pill.classList.toggle('switching', isSwitching);
  pill.classList.toggle('online', !isOffline && !isUnvalidated);

  document.getElementById('net-hud-icon').innerHTML = NETWORK_ICONS_SVG[iconKey];
  document.getElementById('net-hud-type').textContent = isSwitching ? 'กำลังสลับ...' : hudType;
  document.getElementById('net-hud-name').textContent = subtitle;

  const bars = document.querySelectorAll('#net-signal-bars span');
  bars.forEach((bar, idx) => {
    bar.classList.toggle('active', !isOffline && status.signalLevel >= 0 && idx < status.signalLevel);
  });

  // Modal Header Badge & Telemetry Cards
  const modalBadge = document.getElementById('net-modal-badge');
  modalBadge.classList.remove('offline', 'unvalidated');
  if (isOffline) {
    modalBadge.classList.add('offline');
    modalBadge.textContent = 'ออฟไลน์';
  } else if (isUnvalidated) {
    modalBadge.classList.add('unvalidated');
    modalBadge.textContent = 'เชื่อมต่อแล้ว (รอตรวจสอบเน็ต)';
  } else {
    modalBadge.textContent = 'เชื่อมต่ออินเทอร์เน็ตแล้ว';
  }

  document.getElementById('net-stat-type').textContent = modalType;
  document.getElementById('net-stat-name').textContent = subtitle;

  const sigLabels = ['อ่อนมาก', 'อ่อน', 'ปานกลาง', 'ดี', 'ดีมาก'];
  let sigText = isOffline ? 'ไม่มีสัญญาณ' : 'เชื่อมต่อปกติ';
  if (!isOffline && status.signalLevel >= 0) {
    sigText = `${sigLabels[status.signalLevel] || 'ปกติ'} (${status.signalLevel}/4)`;
  }
  if (!isOffline && status.linkDownMbps > 0) {
    sigText += ` • ${status.linkDownMbps.toFixed(1)} Mbps`;
  }
  document.getElementById('net-stat-signal').textContent = sigText;

  const routeMap = {
    wifi: 'บังคับใช้ Wi-Fi',
    cellular: 'บังคับใช้ Cellular',
    ethernet: 'Ethernet',
    none: 'อัตโนมัติตามระบบ Android',
  };
  document.getElementById('net-stat-route').textContent =
    routeMap[status.boundTransport] || 'อัตโนมัติตามระบบ Android';

  // Availability tags on mode cards
  document.getElementById('net-wifi-avail-tag').textContent = status.wifiAvailable
    ? 'พร้อมใช้'
    : status.wifiEnabled
    ? 'เปิดอยู่'
    : 'ปิดอยู่';

  const cellTag = document.getElementById('net-cell-avail-tag');
  if (!status.hasTelephony) cellTag.textContent = 'ไม่มีซิมโมดูล';
  else if (!status.simReady) cellTag.textContent = 'ไม่พบซิม';
  else cellTag.textContent = status.cellularGen || 'พร้อมใช้';

  // Mode cards active & busy states
  document.querySelectorAll('.net-mode-card').forEach((card) => {
    card.classList.toggle('active', card.dataset.netMode === status.preferredMode);
    card.disabled = isSwitching;
  });

  // Switch Feedback Banner
  const feedbackEl = document.getElementById('net-switch-feedback');
  if (switchState.phase && switchState.phase !== 'idle' && switchState.message) {
    feedbackEl.className = `net-feedback-banner ${switchState.phase}`;
    document.getElementById('net-feedback-icon').textContent = FEEDBACK_ICONS[switchState.phase] || 'ℹ️';
    document.getElementById('net-feedback-text').textContent = switchState.message;
  } else {
    feedbackEl.className = 'net-feedback-banner hidden';
  }

  // Environment / Android SDK note
  const envNote = document.getElementById('net-env-note');
  if (status.source === 'native') {
    const ver = status.androidRelease ? `Android ${status.androidRelease}` : 'Android';
    envNote.textContent = status.canToggleWifi
      ? `เชื่อมต่อ ${ver} บนกล่อง AI Box โดยตรง — สามารถสั่งเปิด Wi-Fi หรือสลับเส้นทางข้อมูลได้`
      : `${ver} ไม่อนุญาตให้แอปเปิด-ปิดสวิตช์ Wi-Fi หรือ Mobile Data ของทั้งระบบโดยตรง แอปจะสลับเส้นทางข้อมูลของ Launcher และเปิดหน้าตั้งค่าระบบให้เมื่อจำเป็น`;
  } else {
    envNote.textContent =
      'โหมดพรีวิวบนเบราว์เซอร์ (ไม่มี window.AionAndroid): แสดงสถานะจาก Browser และจำลองการสลับ Wi-Fi / Cellular สำหรับทดสอบหน้าจอ';
  }
}

const networkModal = document.getElementById('network-switcher-modal');
document.getElementById('btn-network-menu').addEventListener('click', () => {
  netManager.refresh();
  networkModal.classList.remove('hidden');
});
document.getElementById('btn-close-network').addEventListener('click', () => {
  networkModal.classList.add('hidden');
});

document.querySelectorAll('.net-mode-card').forEach((card) => {
  card.addEventListener('click', () => {
    netManager.requestMode(card.dataset.netMode);
  });
});

document.getElementById('btn-open-wifi-settings').addEventListener('click', () => {
  netManager.openSettings('WIFI_PANEL');
});
document.getElementById('btn-open-mobile-settings').addEventListener('click', () => {
  netManager.openSettings('MOBILE_DATA');
});
document.getElementById('btn-open-internet-panel').addEventListener('click', () => {
  netManager.openSettings('INTERNET_PANEL');
});
document.getElementById('btn-refresh-network').addEventListener('click', () => {
  netManager.refresh();
  showToast('อัปเดตสถานะเครือข่ายแล้ว');
});

netManager.subscribe(renderNetworkUI);
netManager.start();

// ==================== GIT APP UPDATER (OTA CHECK, DOWNLOAD & INSTALL) ====================
const updaterModal = document.getElementById('git-updater-modal');
const updaterPillBtn = document.getElementById('btn-app-updater');
const updaterBadgeDot = document.getElementById('updater-badge-dot');
const updaterStatusChip = document.getElementById('updater-status-chip');
const updaterCurrentVerEl = document.getElementById('updater-current-ver');
const updaterLatestVerEl = document.getElementById('updater-latest-ver');
const updaterLatestCard = document.getElementById('updater-latest-card');
const updaterEnvMetaEl = document.getElementById('updater-env-meta');
const updaterSourceMetaEl = document.getElementById('updater-source-meta');
const updaterNotesBody = document.getElementById('updater-notes-body');
const updaterApkMeta = document.getElementById('updater-apk-meta');
const updaterPermBanner = document.getElementById('updater-perm-banner');
const updaterProgressWrap = document.getElementById('updater-progress-wrap');
const updaterProgressLabel = document.getElementById('updater-progress-label');
const updaterProgressPct = document.getElementById('updater-progress-pct');
const updaterProgressFill = document.getElementById('updater-progress-fill');
const updaterProgressBytes = document.getElementById('updater-progress-bytes');
const btnCheckGitUpdate = document.getElementById('btn-check-git-update');
const btnDownloadInstallApk = document.getElementById('btn-download-install-apk');
const btnInstallReadyApk = document.getElementById('btn-install-ready-apk');
const btnOpenGitRelease = document.getElementById('btn-open-git-release');
const btnMockGitUpdate = document.getElementById('btn-mock-git-update');

let lastGitUpdateInfo = null;
let gitAutoCheckTimer = null;

function formatBytesMb(bytes) {
  const n = Number(bytes) || 0;
  if (n <= 0) return '';
  return `${(n / (1024 * 1024)).toFixed(2)} MB`;
}

function populateUpdaterConfigForm() {
  const cfg = androidBridge.loadGitUpdaterConfig();
  document.getElementById('upd-owner').value = cfg.owner || 'PramateP';
  document.getElementById('upd-repo').value = cfg.repo || 'Aion_Launcher_by_Maze';
  document.getElementById('upd-branch').value = cfg.branch || 'main';
  document.getElementById('upd-token').value = cfg.token || '';
  document.getElementById('upd-autocheck').value = String(cfg.autoCheckIntervalMin || 0);
}

function readUpdaterConfigForm() {
  return {
    owner: document.getElementById('upd-owner').value.trim() || 'PramateP',
    repo: document.getElementById('upd-repo').value.trim() || 'Aion_Launcher_by_Maze',
    branch: document.getElementById('upd-branch').value.trim() || 'main',
    token: document.getElementById('upd-token').value.trim(),
    autoCheckIntervalMin: Number(document.getElementById('upd-autocheck').value) || 0,
  };
}

function refreshUpdaterEnvironmentUI() {
  if (updaterCurrentVerEl) updaterCurrentVerEl.textContent = `v${APP_VERSION}`;
  if (updaterEnvMetaEl) {
    updaterEnvMetaEl.textContent = androidBridge.isNativeApk
      ? 'Android AI Box Native APK (FileProvider)'
      : 'โหมดพรีวิว PC / Browser (Mock Installer)';
  }
  const st = androidBridge.getGitUpdaterStatus();
  const needsPerm = androidBridge.isNativeApk && !st.canInstallPackages;
  if (updaterPermBanner) {
    updaterPermBanner.classList.toggle('hidden', !needsPerm);
  }
  if (btnInstallReadyApk) {
    btnInstallReadyApk.classList.toggle('hidden', !(androidBridge.isNativeApk && st.hasDownloadedApk));
    if (st.downloadedApkName) {
      btnInstallReadyApk.textContent = `📦 ติดตั้ง ${st.downloadedApkName}`;
    }
  }
}

function setUpdaterChip(mode, text) {
  if (!updaterStatusChip) return;
  updaterStatusChip.className = `updater-status-chip ${mode}`;
  updaterStatusChip.textContent = text;
}

function renderGitUpdateResult(res) {
  lastGitUpdateInfo = res;
  refreshUpdaterEnvironmentUI();

  if (!res || !res.ok) {
    setUpdaterChip('error', 'ตรวจสอบไม่สำเร็จ');
    if (updaterLatestVerEl) updaterLatestVerEl.textContent = '—';
    if (updaterLatestCard) updaterLatestCard.classList.remove('has-update');
    if (updaterPillBtn) updaterPillBtn.classList.remove('has-update');
    if (updaterBadgeDot) updaterBadgeDot.classList.add('hidden');
    if (updaterSourceMetaEl) {
      updaterSourceMetaEl.textContent = (res && res.message) || 'ไม่สามารถติดต่อ Git ได้';
    }
    if (updaterNotesBody) {
      updaterNotesBody.textContent =
        (res && res.message) || 'ตรวจสอบการเชื่อมต่ออินเทอร์เน็ต หรือลองกด "จำลองพบเวอร์ชันใหม่ (Mock)"';
    }
    if (updaterApkMeta) updaterApkMeta.textContent = '';
    if (btnDownloadInstallApk) btnDownloadInstallApk.disabled = true;
    return;
  }

  const sourceLabelMap = {
    github_release: 'GitHub Releases API',
    branch_metadata: `version.json (${res.branch || 'main'})`,
    gradle_fallback: `build.gradle.kts (${res.branch || 'main'})`,
    mock_preview: 'โหมดจำลอง (Mock Preview)',
  };

  if (updaterLatestVerEl) updaterLatestVerEl.textContent = `v${res.latestVersion}`;
  if (updaterLatestCard) updaterLatestCard.classList.toggle('has-update', Boolean(res.hasUpdate));
  if (updaterPillBtn) updaterPillBtn.classList.toggle('has-update', Boolean(res.hasUpdate));
  if (updaterBadgeDot) updaterBadgeDot.classList.toggle('hidden', !res.hasUpdate);

  const datePart = res.publishedAt
    ? ` • ${new Date(res.publishedAt).toLocaleDateString('th-TH')}`
    : '';
  if (updaterSourceMetaEl) {
    updaterSourceMetaEl.textContent = `${sourceLabelMap[res.source] || res.source}${datePart}`;
  }

  if (updaterNotesBody) {
    updaterNotesBody.textContent =
      res.releaseNotes || res.message || 'ไม่มีรายละเอียด Release Notes สำหรับเวอร์ชันนี้';
  }

  const apkInfoParts = [];
  if (res.apkFileName) apkInfoParts.push(res.apkFileName);
  const sz = formatBytesMb(res.apkSizeBytes);
  if (sz) apkInfoParts.push(sz);
  if (updaterApkMeta) updaterApkMeta.textContent = apkInfoParts.join(' • ');

  if (res.hasUpdate) {
    setUpdaterChip('update_available', `พบเวอร์ชันใหม่ v${res.latestVersion}`);
  } else if (res.status === 'ahead') {
    setUpdaterChip('ahead', 'ใหม่กว่าบน Git');
  } else {
    setUpdaterChip('up_to_date', 'เป็นเวอร์ชันล่าสุดแล้ว');
  }

  if (btnDownloadInstallApk) {
    btnDownloadInstallApk.disabled = !(res.apkDownloadUrl || res.apkApiAssetUrl);
    btnDownloadInstallApk.textContent = res.hasUpdate
      ? `⬇️ ดาวน์โหลดและติดตั้ง v${res.latestVersion}`
      : '⬇️ ดาวน์โหลดและติดตั้งซ้ำ';
  }
}

function handleUpdaterProgress(p) {
  if (!p) return;
  if (updaterProgressWrap) updaterProgressWrap.classList.remove('hidden');
  const pct = Number(p.percent);
  const safePct = Number.isFinite(pct) && pct >= 0 ? Math.min(100, pct) : 0;
  if (updaterProgressLabel) updaterProgressLabel.textContent = p.message || 'กำลังดาวน์โหลด...';
  if (updaterProgressPct) updaterProgressPct.textContent = pct >= 0 ? `${safePct}%` : '...';
  if (updaterProgressFill) updaterProgressFill.style.width = `${pct >= 0 ? safePct : 35}%`;
  if (updaterProgressBytes) {
    const dl = formatBytesMb(p.downloadedBytes);
    const tot = formatBytesMb(p.totalBytes);
    updaterProgressBytes.textContent = tot ? `${dl || '0.00 MB'} / ${tot}` : dl || '';
  }

  if (p.state === 'needs_install_permission') {
    setUpdaterChip('needs_perm', 'รออนุญาตติดตั้ง APK');
    refreshUpdaterEnvironmentUI();
    showToast(p.message || 'กรุณาอนุญาตติดตั้งแอปจากแหล่งนี้');
  } else if (p.state === 'installer_launched') {
    setUpdaterChip('up_to_date', 'เปิดหน้าติดตั้งแล้ว');
    refreshUpdaterEnvironmentUI();
    showToast(p.message || 'เปิดหน้าติดตั้ง APK แล้ว');
  } else if (p.state === 'mock_complete') {
    setUpdaterChip('up_to_date', 'จำลองดาวน์โหลดสำเร็จ');
    showToast(p.message || 'ดาวน์โหลดเสร็จสิ้น (โหมดพรีวิว)');
  } else if (p.state === 'cancelled') {
    setUpdaterChip('idle', 'ยกเลิกดาวน์โหลด');
    showToast('ยกเลิกการดาวน์โหลดไฟล์อัปเดตแล้ว');
  } else if (p.state === 'error') {
    setUpdaterChip('error', 'ดาวน์โหลดผิดพลาด');
    showToast(p.message || 'ดาวน์โหลดไฟล์ .apk ไม่สำเร็จ');
  }

  const isBusy = p.state === 'starting' || p.state === 'downloading';
  if (btnCheckGitUpdate) btnCheckGitUpdate.disabled = isBusy;
  if (btnDownloadInstallApk) btnDownloadInstallApk.disabled = isBusy;
}

async function runGitUpdateCheck({ silent = false } = {}) {
  const cfg = silent ? androidBridge.loadGitUpdaterConfig() : readUpdaterConfigForm();
  if (!silent) {
    setUpdaterChip('checking', 'กำลังตรวจสอบ...');
    if (btnCheckGitUpdate) btnCheckGitUpdate.disabled = true;
    if (updaterSourceMetaEl) {
      updaterSourceMetaEl.textContent = `กำลังเช็ก ${cfg.owner}/${cfg.repo} (${cfg.branch})...`;
    }
  }
  const res = await androidBridge.checkGitUpdate(cfg);
  if (!silent && btnCheckGitUpdate) btnCheckGitUpdate.disabled = false;
  renderGitUpdateResult(res);

  if (silent) {
    if (res && res.ok && res.hasUpdate) {
      showToast(`พบอัปเดตใหม่ v${res.latestVersion} — แตะปุ่ม v${APP_VERSION} ด้านบนเพื่อติดตั้ง`);
    }
  } else {
    showToast((res && res.message) || 'ตรวจสอบอัปเดตเสร็จสิ้น');
  }
}

function scheduleGitAutoCheck() {
  if (gitAutoCheckTimer) {
    clearInterval(gitAutoCheckTimer);
    gitAutoCheckTimer = null;
  }
  const cfg = androidBridge.loadGitUpdaterConfig();
  const intervalMin = Number(cfg.autoCheckIntervalMin) || 0;
  if (intervalMin === -1) {
    setTimeout(() => runGitUpdateCheck({ silent: true }), 4500);
  } else if (intervalMin > 0) {
    setTimeout(() => runGitUpdateCheck({ silent: true }), 6000);
    gitAutoCheckTimer = setInterval(() => runGitUpdateCheck({ silent: true }), intervalMin * 60 * 1000);
  }
}

if (updaterPillBtn) {
  updaterPillBtn.addEventListener('click', () => {
    populateUpdaterConfigForm();
    refreshUpdaterEnvironmentUI();
    updaterModal.classList.remove('hidden');
  });
}
document.getElementById('btn-close-updater')?.addEventListener('click', () => {
  updaterModal.classList.add('hidden');
});
btnCheckGitUpdate?.addEventListener('click', () => runGitUpdateCheck({ silent: false }));
btnMockGitUpdate?.addEventListener('click', () => {
  const mock = androidBridge.buildMockUpdateResult(readUpdaterConfigForm());
  renderGitUpdateResult(mock);
  showToast(mock.message);
});
btnDownloadInstallApk?.addEventListener('click', () => {
  if (!lastGitUpdateInfo) return;
  const res = androidBridge.startGitApkDownload(lastGitUpdateInfo, handleUpdaterProgress);
  if (!res || !res.ok) {
    showToast((res && res.message) || 'ไม่สามารถเริ่มดาวน์โหลดได้');
  }
});
document.getElementById('btn-cancel-apk-download')?.addEventListener('click', () => {
  androidBridge.cancelGitApkDownload(handleUpdaterProgress);
});
btnInstallReadyApk?.addEventListener('click', () => {
  const res = androidBridge.installPendingGitApk();
  showToast((res && res.message) || 'กำลังเปิดหน้าติดตั้ง...');
  refreshUpdaterEnvironmentUI();
});
document.getElementById('btn-grant-install-perm')?.addEventListener('click', () => {
  const ok = androidBridge.openInstallUnknownAppsSettings();
  if (!ok) {
    showToast('โหมดพรีวิว PC: บนกล่อง AI Box จะเปิดหน้าตั้งค่า Install unknown apps');
  }
});
btnOpenGitRelease?.addEventListener('click', () => {
  const cfg = readUpdaterConfigForm();
  const url =
    (lastGitUpdateInfo && lastGitUpdateInfo.htmlUrl) ||
    `https://github.com/${cfg.owner}/${cfg.repo}/releases`;
  androidBridge.openExternalUrl(url);
});
document.getElementById('btn-save-updater-cfg')?.addEventListener('click', () => {
  const saved = androidBridge.saveGitUpdaterConfig(readUpdaterConfigForm());
  scheduleGitAutoCheck();
  showToast(`บันทึกตั้งค่า Git (${saved.owner}/${saved.repo} • ${saved.branch}) แล้ว`);
});

window.addEventListener('aion-git-update-progress', (ev) => {
  handleUpdaterProgress(ev.detail);
});
window.addEventListener('aion-updater-status', () => {
  refreshUpdaterEnvironmentUI();
});

refreshUpdaterEnvironmentUI();
scheduleGitAutoCheck();

// ==================== v2.0.0 QUICK RAIL, MEDIA EXPAND & HOME/WORK SHORTCUTS ====================
document.getElementById('rail-btn-home')?.addEventListener('click', () => {
  document.querySelectorAll('.modal-backdrop').forEach((m) => m.classList.add('hidden'));
  showToast('กลับสู่หน้าแรก AION V Cockpit');
});
document.getElementById('rail-btn-apps')?.addEventListener('click', () => {
  document.getElementById('app-drawer-modal')?.classList.remove('hidden');
});
document.getElementById('rail-btn-add-app')?.addEventListener('click', () => {
  document.getElementById('quick-app-picker-modal')?.classList.remove('hidden');
});
document.getElementById('rail-btn-a11y')?.addEventListener('click', () => {
  document.getElementById('btn-floating-assist-toggle')?.click();
});
document.getElementById('btn-media-expand')?.addEventListener('click', () => {
  const pkg = mediaState && mediaState.packageName ? mediaState.packageName : 'com.spotify.music';
  androidBridge.launchApp({ name: 'Media App', packageName: pkg }, showToast);
});

const hwModal = document.getElementById('home-work-modal');
const loadHwLocations = () => {
  try {
    return JSON.parse(localStorage.getItem('aion_v_hw_locations') || '{}');
  } catch (_) {
    return {};
  }
};
const openHwModal = () => {
  const hw = loadHwLocations();
  const hIn = document.getElementById('input-hw-home');
  const wIn = document.getElementById('input-hw-work');
  if (hIn) hIn.value = hw.home || '';
  if (wIn) wIn.value = hw.work || '';
  hwModal?.classList.remove('hidden');
};
document.getElementById('btn-open-hw-config')?.addEventListener('click', openHwModal);
document.getElementById('btn-close-hw-modal')?.addEventListener('click', () => hwModal?.classList.add('hidden'));
document.getElementById('btn-hw-use-gps')?.addEventListener('click', () => {
  const hIn = document.getElementById('input-hw-home');
  if (hIn) hIn.value = `${mapState.lat.toFixed(5)},${mapState.lng.toFixed(5)}`;
  showToast('ใส่พิกัด GPS ปัจจุบันลงช่องบ้านแล้ว');
});
document.getElementById('btn-hw-save')?.addEventListener('click', () => {
  const home = (document.getElementById('input-hw-home')?.value || '').trim();
  const work = (document.getElementById('input-hw-work')?.value || '').trim();
  localStorage.setItem('aion_v_hw_locations', JSON.stringify({ home, work }));
  hwModal?.classList.add('hidden');
  showToast('บันทึกพิกัดบ้าน / ที่ทำงานแล้ว');
});
document.getElementById('btn-map-home')?.addEventListener('click', () => {
  const hw = loadHwLocations();
  if (!hw.home) {
    openHwModal();
    showToast('กรุณาตั้งค่าพิกัดบ้านก่อนใช้งานปุ่มนำทางด่วน');
    return;
  }
  const res = androidBridge.launchMapsFullscreen({ query: hw.home, startNavigation: true });
  if (res && res.message) showToast(res.message);
});
document.getElementById('btn-map-work')?.addEventListener('click', () => {
  const hw = loadHwLocations();
  if (!hw.work) {
    openHwModal();
    showToast('กรุณาตั้งค่าพิกัดที่ทำงานก่อนใช้งานปุ่มนำทางด่วน');
    return;
  }
  const res = androidBridge.launchMapsFullscreen({ query: hw.work, startNavigation: true });
  if (res && res.message) showToast(res.message);
});
