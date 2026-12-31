import { GacCloudClient } from './gac-client.js';
import {
  AION_V_COLORS,
  GAC_THAILAND_MODELS,
  THAI_PROVINCES,
  M3_THEME_SWATCHES,
  renderGacModelLogoSvg,
  renderModelSilhouetteSvg,
  matchGacModelFromApi,
  matchGacColorFromApi,
} from './vehicle-catalog.js';
import {
  AndroidBoxBridge,
  AI_BOX_PERMISSION_STEPS,
  SELF_LAUNCHER_PKG,
  SELF_LAUNCHER_APP,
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

// ==================== CLOCK & THAI FULL DATE (INLINE HORIZONTAL) ====================
const THAI_FULL_DAYS = ['อาทิตย์', 'จันทร์', 'อังคาร', 'พุธ', 'พฤหัสบดี', 'ศุกร์', 'เสาร์'];
const THAI_FULL_MONTHS = [
  'มกราคม', 'กุมภาพันธ์', 'มีนาคม', 'เมษายน', 'พฤษภาคม', 'มิถุนายน',
  'กรกฎาคม', 'สิงหาคม', 'กันยายน', 'ตุลาคม', 'พฤศจิกายน', 'ธันวาคม',
];

function updateClock() {
  const now = new Date();
  const hh = String(now.getHours()).padStart(2, '0');
  const mm = String(now.getMinutes()).padStart(2, '0');
  const timeEl = document.getElementById('hud-time');
  const dateEl = document.getElementById('hud-date');
  if (timeEl) timeEl.textContent = `${hh}:${mm}`;
  if (dateEl) {
    dateEl.textContent = `วัน${THAI_FULL_DAYS[now.getDay()]}ที่ ${now.getDate()} ${THAI_FULL_MONTHS[now.getMonth()]} ${now.getFullYear() + 543}`;
  }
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

// ==================== COLLAPSIBLE BOTTOM SHORTCUTS DOCK ====================
(function initBottomDockToggle() {
  const DOCK_VIS_KEY = 'aion_v_bottom_dock_visible';
  const dockEl = document.getElementById('bottom-apps-dock');
  const toggleBtn = document.getElementById('btn-toggle-dock');
  const arrowEl = document.getElementById('dock-toggle-arrow');
  const labelEl = document.getElementById('dock-toggle-label');
  if (!dockEl || !toggleBtn) return;

  let visible = true;
  try {
    const saved = localStorage.getItem(DOCK_VIS_KEY);
    if (saved === '0') visible = false;
  } catch (_) {}

  function applyDockVisibility() {
    dockEl.classList.toggle('hidden', !visible);
    toggleBtn.classList.toggle('active', !visible);
    toggleBtn.setAttribute('aria-pressed', visible ? 'false' : 'true');
    if (arrowEl) arrowEl.textContent = visible ? '▾' : '▴';
    if (labelEl) labelEl.textContent = visible ? 'ซ่อนทางลัด' : 'ทางลัด';
  }

  toggleBtn.addEventListener('click', () => {
    visible = !visible;
    try {
      localStorage.setItem(DOCK_VIS_KEY, visible ? '1' : '0');
    } catch (_) {}
    applyDockVisibility();
  });

  applyDockVisibility();
})();

// ==================== MEDIA WIDGET CONTROLLER (REAL ANDROID MEDIA + PC MOCK) ====================
const MEDIA_SOURCES = ['SPOTIFY • AI BOX', 'YOUTUBE MUSIC', 'ADiGO BLUETOOTH'];
const PLAYLIST = [
  {
    title: 'Midnight City Cruise',
    artist: 'Synthwave EV Drive • ADiGO Spatial Audio',
    durSec: 228,
    artSvg: "data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 600 600'><defs><linearGradient id='g' x1='0' y1='0' x2='1' y2='1'><stop offset='0' stop-color='%23064A5C'/><stop offset='0.5' stop-color='%2310212E'/><stop offset='1' stop-color='%230A0F14'/></linearGradient><radialGradient id='r' cx='50%25' cy='45%25' r='45%25'><stop offset='0' stop-color='%2367D4F0' stop-opacity='0.55'/><stop offset='1' stop-color='%2367D4F0' stop-opacity='0'/></radialGradient></defs><rect width='600' height='600' fill='url(%23g)'/><circle cx='300' cy='270' r='220' fill='url(%23r)'/><circle cx='300' cy='270' r='112' fill='none' stroke='%2367D4F0' stroke-width='5' stroke-opacity='0.75'/><circle cx='300' cy='270' r='74' fill='none' stroke='%235EE094' stroke-width='3' stroke-opacity='0.55'/><text x='300' y='470' font-family='sans-serif' font-size='38' font-weight='800' fill='%23E6ECF2' text-anchor='middle' letter-spacing='6'>MIDNIGHT EV</text><text x='300' y='514' font-family='sans-serif' font-size='20' fill='%2367D4F0' text-anchor='middle' letter-spacing='4'>SPATIAL AUDIO</text></svg>",
  },
  {
    title: 'Bangkok Neon Expressway',
    artist: 'AION Lounge Beats • Lossless Hi-Res',
    durSec: 204,
    artSvg: "data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 600 600'><defs><linearGradient id='g' x1='0' y1='0' x2='1' y2='1'><stop offset='0' stop-color='%23103A24'/><stop offset='0.55' stop-color='%230D1B24'/><stop offset='1' stop-color='%230A0F14'/></linearGradient></defs><rect width='600' height='600' fill='url(%23g)'/><polygon points='300,110 470,400 130,400' fill='none' stroke='%235EE094' stroke-width='6' stroke-opacity='0.7'/><polygon points='300,165 425,380 175,380' fill='none' stroke='%2367D4F0' stroke-width='3' stroke-opacity='0.6'/><text x='300' y='476' font-family='sans-serif' font-size='36' font-weight='800' fill='%23E6ECF2' text-anchor='middle' letter-spacing='5'>NEON DRIVE</text><text x='300' y='518' font-family='sans-serif' font-size='20' fill='%235EE094' text-anchor='middle' letter-spacing='4'>LOSSLESS HI-RES</text></svg>",
  },
  {
    title: 'Horizon Zero Emission',
    artist: 'Future Pop Collective • Dolby Atmos',
    durSec: 245,
    artSvg: "data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 600 600'><defs><linearGradient id='g' x1='0' y1='0' x2='1' y2='1'><stop offset='0' stop-color='%2327476A'/><stop offset='0.55' stop-color='%23121E2A'/><stop offset='1' stop-color='%230A0F14'/></linearGradient></defs><rect width='600' height='600' fill='url(%23g)'/><path d='M90 320 Q300 120 510 320' fill='none' stroke='%23A7C8F0' stroke-width='6'/><path d='M90 360 Q300 220 510 360' fill='none' stroke='%2367D4F0' stroke-width='4' stroke-opacity='0.65'/><text x='300' y='476' font-family='sans-serif' font-size='36' font-weight='800' fill='%23E6ECF2' text-anchor='middle' letter-spacing='5'>HORIZON EV</text><text x='300' y='518' font-family='sans-serif' font-size='20' fill='%23A7C8F0' text-anchor='middle' letter-spacing='4'>DOLBY ATMOS</text></svg>",
  },
];

let mediaState = {
  playing: true,
  sourceIdx: 0,
  trackIdx: 0,
  elapsedSec: 102,
  volumePercent: 72,
  shuffle: (() => {
    try { return localStorage.getItem('aion_v_media_shuffle') === '1'; } catch (_) { return false; }
  })(),
};

function pickNextTrackIndex(curIdx, len, shuffleOn) {
  if (len <= 1) return 0;
  if (!shuffleOn) return (curIdx + 1) % len;
  let next = curIdx;
  while (next === curIdx) {
    next = Math.floor(Math.random() * len);
  }
  return next;
}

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
    const shuffleBtn = document.getElementById('btn-media-shuffle');
    if (shuffleBtn) {
      const shOn = Boolean(nativeMediaSnapshot.shuffleEnabled);
      shuffleBtn.classList.toggle('active', shOn);
      shuffleBtn.setAttribute('aria-pressed', shOn ? 'true' : 'false');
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

    if (artworkImg && track.artSvg) {
      artworkImg.src = track.artSvg;
      artworkImg.classList.remove('hidden');
      if (eq) eq.classList.add('hidden');
    } else if (artworkImg) {
      artworkImg.classList.add('hidden');
      if (eq) {
        eq.classList.remove('hidden');
        eq.classList.toggle('paused', !mediaState.playing);
      }
    }

    document.querySelectorAll('.media-src-tab').forEach((tab) => {
      const idx = Number(tab.dataset.srcIdx);
      tab.classList.toggle('active', idx === mediaState.sourceIdx);
    });

    if (playSvg) {
      playSvg.innerHTML = mediaState.playing
        ? '<path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/>'
        : '<path d="M8 5v14l11-7z"/>';
    }
    const shuffleBtn = document.getElementById('btn-media-shuffle');
    if (shuffleBtn) {
      const shOn = Boolean(mediaState.shuffle);
      shuffleBtn.classList.toggle('active', shOn);
      shuffleBtn.setAttribute('aria-pressed', shOn ? 'true' : 'false');
    }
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
      mediaState.trackIdx = pickNextTrackIndex(mediaState.trackIdx, PLAYLIST.length, mediaState.shuffle);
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
  mediaState.trackIdx = pickNextTrackIndex(mediaState.trackIdx, PLAYLIST.length, mediaState.shuffle);
  mediaState.elapsedSec = 0;
  mediaState.playing = true;
  renderMedia();
});

document.getElementById('btn-media-shuffle')?.addEventListener('click', () => {
  if (androidBridge.isNativeApk && androidBridge.mediaControl('shuffle')) {
    if (nativeMediaSnapshot && nativeMediaSnapshot.hasSession) {
      nativeMediaSnapshot.shuffleEnabled = !nativeMediaSnapshot.shuffleEnabled;
    }
    renderMedia();
    return;
  }
  mediaState.shuffle = !mediaState.shuffle;
  try { localStorage.setItem('aion_v_media_shuffle', mediaState.shuffle ? '1' : '0'); } catch (_) {}
  renderMedia();
  showToast(mediaState.shuffle ? '🔀 เปิดสุ่มเพลง (Shuffle ON)' : '➡️ ปิดสุ่มเพลง (เล่นตามลำดับ)');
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

document.getElementById('btn-cycle-source')?.addEventListener('click', () => {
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

document.querySelectorAll('.media-src-tab').forEach((tab) => {
  tab.addEventListener('click', () => {
    const idx = Number(tab.dataset.srcIdx) || 0;
    mediaState.sourceIdx = idx;
    mediaState.trackIdx = idx % PLAYLIST.length;
    mediaState.elapsedSec = 89;
    renderMedia();
  });
});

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
    : app.iconUrl
    ? `<img src="${app.iconUrl}" alt="${app.name || ''}" style="width:100%;height:100%;object-fit:cover;border-radius:8px;" />`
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
  if (app && app.iconBase64) {
    return `<img src="data:image/png;base64,${app.iconBase64}" alt="${app.name || ''}" />`;
  }
  if (app && app.iconUrl) {
    return `<img src="${app.iconUrl}" alt="${app.name || ''}" style="width:100%;height:100%;object-fit:cover;border-radius:7px;" />`;
  }
  return (app && app.iconSvg) ? app.iconSvg : '';
}

function renderSplitPresetsBar() {
  const splitContainer = document.getElementById('split-combos-list');
  if (!splitContainer) return;
  splitContainer.innerHTML = '';
  const presets = androidBridge.loadSplitPresets();

  presets.forEach((preset) => {
    const eff = androidBridge.resolvePresetForLayout(preset, currentLayout);
    const leftApp = androidBridge.getAppByPackage(eff.effectiveLeftPkg);
    const rightApp = androidBridge.getAppByPackage(eff.effectiveRightPkg);
    const nextRatioPct = eff.effectiveLeftPercent === 50 ? 60 : eff.effectiveLeftPercent === 60 ? 40 : 50;

    const btn = document.createElement('button');
    btn.className = 'split-combo-btn';
    btn.title = `${eff.label}: ${eff.effectiveLeftName} + ${eff.effectiveRightName} (${eff.effectiveRatio})`;
    btn.innerHTML = `
      <div class="combo-dual-frame" aria-hidden="true">
        <span class="combo-mini-icon">${renderMiniAppIcon(leftApp)}</span>
        <span class="combo-split-bar"></span>
        <span class="combo-mini-icon">${renderMiniAppIcon(rightApp)}</span>
      </div>
      <span class="combo-ratio-chip" role="button" tabindex="0" title="แตะสลับสัดส่วน 50/50 · 60/40 · 40/60">${eff.effectiveRatio}</span>
      <span class="combo-card-swap" role="button" tabindex="0" title="สลับแอปซ้าย ↔ ขวา">⇄</span>
    `;

    btn.querySelector('.combo-ratio-chip').addEventListener('click', (e) => {
      e.stopPropagation();
      androidBridge.updateSplitPresetRatio(preset.id, nextRatioPct);
      renderSplitPresetsBar();
      showToast(`ปรับสัดส่วน "${eff.label}" เป็น ${nextRatioPct}/${100 - nextRatioPct} แล้ว`);
    });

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

  if (presets.length < 6) {
    const addBtn = document.createElement('button');
    addBtn.className = 'split-combo-btn add-new-tile';
    addBtn.title = 'เพิ่มหรือจัดการคู่แอป Split-Screen';
    addBtn.innerHTML = `<span class="split-add-plus">+</span>`;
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
  if (eff.effectiveLeftPkg === SELF_LAUNCHER_PKG || eff.effectiveRightPkg === SELF_LAUNCHER_PKG) {
    const launcherOnRight = eff.effectiveRightPkg === SELF_LAUNCHER_PKG;
    const partnerPkg = launcherOnRight ? eff.effectiveLeftPkg : eff.effectiveRightPkg;
    if (typeof window.__enterSelfSplitMode === 'function') {
      window.__enterSelfSplitMode({
        partnerPkg,
        launcherOnRight,
        leftPercent: eff.effectiveLeftPercent !== undefined ? eff.effectiveLeftPercent : 60,
      });
      return;
    }
  }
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
  const apps = androidBridge.getSplitSelectableApps();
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
document.getElementById('btn-quick-swap-split')?.addEventListener('click', () => {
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
document.getElementById('btn-test-preset')?.addEventListener('click', () => {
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

// ==================== STRUCTURAL CHASSIS & TPMS (READ-ONLY TELEMETRY) ====================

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

// ==================== CUSTOM VEHICLE CUTOUT (NO COLOR SWITCHING) ====================
function renderVehicleTelemetry(state, conn) {
  // Connection bar — distinct 4-state GAC session indicator (connected / offline / auth_expired / demo)
  const gacState = conn.authExpired
    ? 'auth_expired'
    : conn.mode === 'demo'
    ? 'demo'
    : conn.connected
    ? 'connected'
    : 'offline';
  const gacPillEl = document.getElementById('btn-gac-settings');
  if (gacPillEl) {
    gacPillEl.classList.toggle('expired', gacState === 'auth_expired');
    gacPillEl.classList.toggle('net-wait', gacState === 'offline');
  }
  const reauthBtn = document.getElementById('btn-gac-reauth');
  if (reauthBtn) reauthBtn.classList.toggle('hidden', gacState !== 'auth_expired');

  const dot = document.getElementById('gac-dot');
  dot.classList.toggle('online', gacState === 'connected');
  dot.classList.toggle('offline', gacState !== 'connected');

  const gacLabels = {
    demo: 'GAC (Demo)',
    connected: 'GAC Cloud',
    offline: 'GAC (รอเน็ต)',
    auth_expired: 'GAC ยืนยันใหม่!',
  };
  const gacLabelEl = document.getElementById('gac-mode-label');
  if (gacLabelEl) gacLabelEl.textContent = gacLabels[gacState] || 'GAC (Demo)';
  const plateEl = document.getElementById('vehicle-plate');
  if (plateEl) plateEl.textContent = state.spec.vin.slice(-8);
  const vinShortEl = document.getElementById('vehicle-vin-short');
  if (vinShortEl) vinShortEl.textContent = state.spec.vin.slice(-6);

  // Normalized Model Display Name ("AION V 602 Luxury") matching Android APK
  const rawModelName = (state.spec && state.spec.modelName ? state.spec.modelName : '').trim();
  const normModelUpper = rawModelName.toUpperCase().replace(/-/g, ' ').replace(/\s+/g, ' ');
  const displayModelName =
    !rawModelName || normModelUpper === 'AION V' || normModelUpper === 'GAC AION V' || normModelUpper === 'AIONV'
      ? 'AION V 602 Luxury'
      : normModelUpper.startsWith('602')
      ? `AION V ${rawModelName}`
      : rawModelName;
  const modelTitleEl = document.getElementById('car-model-title');
  if (modelTitleEl) modelTitleEl.textContent = displayModelName;

  const eyebrowEl = document.getElementById('model-eyebrow');
  if (eyebrowEl) eyebrowEl.textContent = state.spec.tagline || '';
  const srcChip = document.getElementById('visual-source-chip');
  if (srcChip) srcChip.textContent = 'ผังโครงสร้างตัวรถ & ลมยาง TPMS 4 ล้อ';

  const svgKwh = document.getElementById('svg-bat-kwh-text');
  if (svgKwh) svgKwh.textContent = `${state.spec.batteryCapacityKwh.toFixed(1)} kWh`;

  const syncDot = document.getElementById('veh-sync-dot');
  if (syncDot) {
    syncDot.classList.toggle('online', conn.connected);
    syncDot.classList.toggle('offline', !conn.connected);
  }
  const batModeEl = document.getElementById('battery-mode-label');
  if (batModeEl) {
    const socNum = Number(state.soc) || 0;
    batModeEl.textContent = state.isCharging
      ? `⚡ ชาร์จ ${state.chargePowerKw.toFixed(1)} kW`
      : socNum >= 35
      ? '🟢 พร้อมวิ่ง'
      : socNum >= 20
      ? '🟡 ควรชาร์จ'
      : '🔴 แบตต่ำ!';
    batModeEl.style.color = state.isCharging || socNum >= 35 ? 'var(--md-success)' : socNum >= 20 ? 'var(--md-warning)' : 'var(--md-error)';
  }

  if (conn.lastSync) {
    const t = conn.lastSync.toLocaleTimeString('th-TH', { hour: '2-digit', minute: '2-digit', second: '2-digit' });
    const lsync = document.getElementById('last-sync-text');
    if (lsync) lsync.textContent = conn.mode === 'demo' ? 'โหมดจำลอง (Demo)' : `อัปเดต ${t}`;
    const rsync = document.getElementById('right-last-sync-text');
    if (rsync) rsync.textContent = `อัปเดตข้อมูลรถล่าสุด: ${t} • ${conn.mode === 'demo' ? 'Demo' : 'GAC Cloud'}`;
  }

  // 4 Sub-Metrics (clean numbers + user-friendly Thai hints)
  const consNum = Number(state.consumptionKwh100 || 14.2);
  const kmPerUnit = 100 / Math.max(1, consNum);
  const odoEl = document.getElementById('hud-odometer');
  if (odoEl) odoEl.textContent = state.odometerKm.toLocaleString();
  const consEl = document.getElementById('hud-consumption');
  if (consEl) consEl.textContent = consNum.toFixed(1);
  const consHintEl = document.getElementById('hud-cons-hint');
  if (consHintEl) consHintEl.textContent = `${getEfficiencyBadgeInfo(consNum).icon} ${kmPerUnit.toFixed(1)} กม./kWh`;
  const cabEl = document.getElementById('hud-cabin-temp');
  if (cabEl) cabEl.textContent = state.hvac.cabinTempC.toFixed(1);
  const cabHintEl = document.getElementById('hud-cabin-hint');
  if (cabHintEl) cabHintEl.textContent = getCabinFeelText(state.hvac.cabinTempC);
  const outsideEl = document.getElementById('hud-outside-temp');
  const outsideVal =
    state.hvac && typeof state.hvac.outsideTempC === 'number'
      ? state.hvac.outsideTempC
      : typeof latestOutsideTempC === 'number'
      ? latestOutsideTempC
      : null;
  if (outsideEl && outsideVal !== null) {
    outsideEl.textContent = `${Math.round(outsideVal)}`;
  }
  const outsideHintEl = document.getElementById('hud-outside-hint');
  if (outsideHintEl && outsideVal !== null) {
    outsideHintEl.textContent = getOutsideFeelText(outsideVal);
  }

  // Battery Circular SoC Ring & Inline Stats
  const socRounded = Math.round(state.soc);
  const socEl = document.getElementById('bat-soc-val');
  if (socEl) socEl.textContent = socRounded;
  const socArc = document.getElementById('bat-soc-arc');
  const socGlow = document.getElementById('bat-soc-glow');
  if (socArc) {
    const circ = 289.03;
    const clamped = Math.max(0, Math.min(100, Number(state.soc) || 0));
    const dash = (clamped / 100) * circ;
    const ringColor = clamped < 20 ? '#FF8A80' : clamped < 35 ? '#FFB74D' : '#5EE094';
    socArc.setAttribute('stroke-dasharray', `${dash.toFixed(2)} ${circ}`);
    socArc.setAttribute('stroke', ringColor);
    if (socGlow) {
      socGlow.setAttribute('stroke-dasharray', `${dash.toFixed(2)} ${circ}`);
      socGlow.setAttribute('stroke', ringColor);
    }
  }
  const rangeEl = document.getElementById('bat-range-val');
  if (rangeEl) rangeEl.textContent = state.rangeKm;
  const batTempEl = document.getElementById('bat-temp-val');
  if (batTempEl) batTempEl.textContent = `${state.batteryTempC.toFixed(1)}°C`;
  const batVoltEl = document.getElementById('bat-volt-val');
  if (batVoltEl) batVoltEl.textContent = `${Math.round(state.hvVoltage)}V`;
  const bat12vEl = document.getElementById('bat-12v-val');
  if (bat12vEl) {
    const v12 = typeof state.auxVoltage === 'number' ? state.auxVoltage.toFixed(1) : '12.6';
    bat12vEl.textContent = `${v12}V`;
  }

  // Live Magazine Battery Floor Pack inside SVG SUV
  const svgBatFill = document.getElementById('svg-bat-fill');
  const svgBatBorder = document.getElementById('svg-bat-border');
  const svgBatTrack = document.getElementById('svg-bat-track');
  if (svgBatFill) {
    const maxH = 130;
    const topY = 179;
    const frac = Math.max(0.05, Math.min(1, (Number(state.soc) || 0) / 100));
    const fillH = maxH * frac;
    const batHex = state.soc < 20 ? '255,138,128' : state.soc < 35 ? '255,183,77' : '94,224,148';
    svgBatFill.setAttribute('y', (topY + (maxH - fillH)).toFixed(1));
    svgBatFill.setAttribute('height', fillH.toFixed(1));
    svgBatFill.setAttribute('fill', `rgba(${batHex},0.62)`);
    if (svgBatTrack) svgBatTrack.setAttribute('fill', `rgba(${batHex},0.20)`);
    if (svgBatBorder) svgBatBorder.setAttribute('stroke', `rgba(${batHex},0.90)`);
  }

  // Status Chips (friendly Thai labels)
  const anyDoorOpen = state.doors.fl || state.doors.fr || state.doors.rl || state.doors.rr;
  const lockBtn = document.getElementById('badge-lock-status');
  if (lockBtn) lockBtn.classList.toggle('warn', anyDoorOpen || !state.isLocked);
  const lockText = document.getElementById('badge-lock-text');
  if (lockText) {
    lockText.textContent = anyDoorOpen ? '🚪 ประตูเปิด!' : state.isLocked ? '🔒 รถล็อกอยู่' : '🔓 ยังไม่ล็อก';
  }

  const acBtn = document.getElementById('badge-ac-status');
  if (acBtn) acBtn.classList.toggle('hidden', !state.hvac.acOn);
  const acText = document.getElementById('badge-ac-text');
  if (acText) acText.textContent = state.hvac.acOn ? '❄️ แอร์เย็น' : 'แอร์ปิด';

  const trunkBtn = document.getElementById('badge-trunk-status');
  if (trunkBtn) trunkBtn.classList.toggle('hidden', !state.doors.trunk);
  const chargeBtn = document.getElementById('badge-chargeport-status');
  if (chargeBtn) chargeBtn.classList.toggle('hidden', !(state.isCharging || state.doors.chargePort));
  const chargeText = document.getElementById('badge-charge-text');
  if (chargeText) {
    chargeText.textContent = state.isCharging
      ? `⚡ กำลังชาร์จ ${state.chargePowerKw.toFixed(1)} kW`
      : '🔌 เสียบสายชาร์จ';
  }

  // SVG Door Accent Bars, Trunk Bar & Charge Port Dot
  const isLightTheme = currentTheme === 'light';
  const doorColorLocked = isLightTheme ? '#00677E' : '#67D4F0';
  const doorColorOpen = isLightTheme ? '#9C5400' : '#FFB74D';
  const doorColorUnlocked = isLightTheme ? '#6C7B85' : '#7D8C9B';
  for (const pos of ['fl', 'fr', 'rl', 'rr']) {
    const pEl = document.querySelector(`#svg-door-${pos} path`);
    if (pEl) {
      const open = state.doors[pos];
      const col = open ? doorColorOpen : state.isLocked ? doorColorLocked : doorColorUnlocked;
      pEl.setAttribute('fill', col);
      pEl.setAttribute('stroke', col);
    }
  }
  const trunkRect = document.querySelector('#svg-trunk rect');
  if (trunkRect) {
    const tCol = state.doors.trunk ? doorColorOpen : isLightTheme ? '#B3261E' : '#FF8A80';
    trunkRect.setAttribute('fill', tCol);
    trunkRect.setAttribute('stroke', tCol);
  }
  const cpCircle = document.querySelector('#svg-charge-port circle');
  if (cpCircle) {
    const showCp = state.isCharging || state.doors.chargePort;
    cpCircle.setAttribute('fill', showCp ? (state.isCharging ? '#5EE094' : '#FFB74D') : 'transparent');
  }

  // TPMS 4 Wheels (pressure + temp + wheel bar coloring)
  const unit = state.tpmsUnit;
  document.querySelectorAll('.tpms-unit').forEach((u) => (u.textContent = unit));

  for (const pos of ['fl', 'fr', 'rl', 'rr']) {
    const tire = state.tpms[pos];
    const formatted = gac.formatPressure(tire.psi);
    const valEl = document.getElementById(`tpms-${pos}-val`);
    const healthEl = document.getElementById(`tpms-${pos}-health`);
    const tempEl = document.getElementById(`tpms-${pos}-temp`);
    const cardEl = document.getElementById(`tpms-card-${pos}`);
    const wheelEl = document.getElementById(`svg-wheel-${pos}`);
    if (valEl) valEl.textContent = formatted;
    if (tempEl) tempEl.textContent = `${tire.tempC}°C`;
    const healthText = getTireHealthText(tire.psi, tire.tempC);
    if (healthEl) healthEl.textContent = healthText;
    const alert = tire.psi < 31.0 || tire.psi > 42.0 || tire.tempC >= 60;
    if (cardEl) cardEl.classList.toggle('warn', alert);
    if (wheelEl) wheelEl.setAttribute('fill', alert ? '#FFB74D' : '#5EE094');
  }
  const tpmsBtn = document.getElementById('btn-tpms-unit');
  if (tpmsBtn) tpmsBtn.textContent = `🔄 หน่วย: ${unit}`;

  if (typeof reconcileWebTripWithSoc === 'function' && conn && conn.mode !== 'demo') {
    reconcileWebTripWithSoc(Number(state.soc), Boolean(state.isCharging));
  }
}

const persistedVehicleColor = androidBridge.loadVehicleColor();
if (persistedVehicleColor && AION_V_COLORS[persistedVehicleColor]) {
  gac.applyLocalModelAndColor(gac.state.spec.modelId, persistedVehicleColor, false);
}

gac.subscribe(renderVehicleTelemetry);
gac.startPolling();

// ==================== GPS SPEEDOMETER, DRIVE SIMULATOR & TRIP A / TRIP B ====================
const MAX_GAUGE_SPEED = 180; // km/h full 250-deg sweep (r=74 -> 322.89px arc of 464.96px circumference)
const ARC_MAX_LEN = 322.89;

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

const AION_V_BATTERY_KWH = 75.3;

function getEfficiencyBadgeInfo(kwh100) {
  if (!kwh100 || kwh100 <= 0) return { text: '🌱 เริ่มทริป', icon: '🌱', cls: 'idle' };
  if (kwh100 <= 14.5) return { text: '🌿 ประหยัด', icon: '🌿', cls: '' };
  if (kwh100 <= 18.0) return { text: '👍 ปกติ', icon: '👍', cls: 'normal' };
  return { text: '🔥 กินไฟสูง', icon: '🔥', cls: 'high' };
}

function getCabinFeelText(tempC) {
  if (tempC <= 23.0) return '🧊 เย็นฉ่ำ';
  if (tempC <= 26.0) return '😊 เย็นสบาย';
  return '🌤️ อุ่น';
}

function getOutsideFeelText(tempC) {
  if (tempC >= 34.0) return '🔥 ร้อน';
  if (tempC >= 29.0) return '☀️ อบอุ่น';
  return '🍃 เย็น';
}

function getActiveTariffInfo() {
  const cfg = androidBridge.loadElectricityTariff();
  if (cfg.mode === 'tou_offpeak') {
    return { mode: 'tou_offpeak', rate: 3.00, label: 'TOU Off-Peak', shortChip: '🌙 3.00฿', customRate: cfg.customRate };
  }
  if (cfg.mode === 'tou_onpeak') {
    return { mode: 'tou_onpeak', rate: 6.38, label: 'TOU On-Peak', shortChip: '☀️ 6.38฿', customRate: cfg.customRate };
  }
  if (cfg.mode === 'dc_fast') {
    return { mode: 'dc_fast', rate: 8.00, label: 'DC Fast Charge', shortChip: '⚡ 8.00฿', customRate: cfg.customRate };
  }
  const r = Number(cfg.customRate || 4.5);
  return { mode: 'custom', rate: r, label: 'กำหนดเอง', shortChip: `✏️ ${r.toFixed(2)}฿`, customRate: r };
}

function getTireHealthText(psi, tempC) {
  if (tempC >= 60) return '🔥 ยางร้อน!';
  if (psi < 31.0) return '⚠️ ลมอ่อน!';
  if (psi > 42.0) return '⚠️ ลมแข็ง';
  return '✅ ปกติ';
}

function getSlotEnergyMetrics(slot) {
  const dist = Number(slot?.distanceKm || 0);
  const kwh = Number(slot?.usedEnergyKwh || 0) > 0.001
    ? Number(slot.usedEnergyKwh)
    : (dist * 14.2) / 100;
  const soc = Number(slot?.usedSocPct || 0) > 0.001
    ? Number(slot.usedSocPct)
    : (kwh / AION_V_BATTERY_KWH) * 100;
  const kwh100 = dist >= 0.1 && kwh > 0.001 ? Math.min(60, Math.max(5, (kwh / dist) * 100)) : 0;
  const kmPerKwh = dist >= 0.1 && kwh > 0.005 ? Math.min(20, Math.max(1, dist / kwh)) : 0;
  return { dist, kwh, soc, kwh100, kmPerKwh };
}

function reconcileWebTripWithSoc(newSoc, isCharging) {
  if (!Number.isFinite(newSoc) || newSoc <= 0 || !tripData) return;
  let changed = false;
  ['tripA', 'tripB'].forEach((k) => {
    const slot = tripData[k];
    if (!slot) return;
    const prev = Number(slot.lastObservedSocPct);
    if (!Number.isFinite(prev) || prev < 0) {
      slot.lastObservedSocPct = newSoc;
      changed = true;
    } else if (!isCharging && newSoc < prev) {
      const drop = prev - newSoc;
      if (drop >= 0.1 && drop <= 25.0) {
        const extraKwh = (drop / 100) * AION_V_BATTERY_KWH;
        const cur = getSlotEnergyMetrics(slot);
        slot.usedSocPct = Number((cur.soc + drop).toFixed(2));
        slot.usedEnergyKwh = Number((cur.kwh + extraKwh).toFixed(2));
      }
      slot.lastObservedSocPct = newSoc;
      changed = true;
    } else if (newSoc > prev) {
      slot.lastObservedSocPct = newSoc;
      changed = true;
    }
  });
  if (changed) {
    persistTripData(false);
    renderTripUI();
  }
}

function accumulateTripSample(deltaKm, currentKmh, deltaSec, forceSave = false) {
  const safeKm = Math.max(0, Number(deltaKm) || 0);
  const safeKmh = Math.max(0, Math.round(Number(currentKmh) || 0));
  const safeSec = Math.max(0, Number(deltaSec) || 0);
  const rate = Math.min(45, Math.max(5, Number(gac?.state?.consumptionKwh100) || 14.2));
  const deltaKwh = safeKm * (rate / 100);
  const deltaSoc = (deltaKwh / AION_V_BATTERY_KWH) * 100;

  ['tripA', 'tripB'].forEach((slotKey) => {
    const slot = tripData[slotKey];
    if (!slot) return;
    const cur = getSlotEnergyMetrics(slot);
    slot.distanceKm = Number((cur.dist + safeKm).toFixed(2));
    slot.usedEnergyKwh = Number((cur.kwh + deltaKwh).toFixed(3));
    slot.usedSocPct = Number((cur.soc + deltaSoc).toFixed(3));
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

  const tInfo = getActiveTariffInfo();
  const applyTripCard = (prefix, slot) => {
    const m = getSlotEnergyMetrics(slot);
    const badge = getEfficiencyBadgeInfo(m.kwh100);
    const costBaht = m.kwh * tInfo.rate;
    const costPerKm = m.dist >= 0.1 ? costBaht / m.dist : 0;
    const distEl = document.getElementById(`${prefix}-dist`);
    const metaEl = document.getElementById(`${prefix}-meta`);
    const energyEl = document.getElementById(`${prefix}-energy`);
    const costEl = document.getElementById(`${prefix}-cost`);
    const rateEl = document.getElementById(`${prefix}-rate`);
    const badgeEl = document.getElementById(`${prefix}-eff-badge`);
    const tariffBtn = document.getElementById(`btn-${prefix}-tariff`);
    if (distEl) distEl.textContent = m.dist.toFixed(1);
    if (metaEl) metaEl.textContent = `⏱ ${formatDriveTime(slot.driveSec)} • 🚀 ${Math.round(slot.maxSpeedKmh || 0)}`;
    if (energyEl) {
      energyEl.textContent = `🔋 ${m.soc.toFixed(1)}% • ⚡ ${m.kwh.toFixed(1)} kWh` +
        (m.dist >= 0.1 ? ` • ${m.kmPerKwh.toFixed(1)} กม./kWh` : '');
    }
    if (costEl) {
      costEl.textContent = `💰 ค่าไฟ ${costBaht.toFixed(2)} บาท` +
        (m.dist >= 0.1 ? ` (${costPerKm.toFixed(2)} ฿/กม.)` : ` (${tInfo.label})`);
    }
    if (rateEl) {
      rateEl.textContent = m.dist >= 0.1
        ? `📊 กินไฟ ${m.kmPerKwh.toFixed(1)} กม./kWh (${m.kwh100.toFixed(1)} kWh/100)`
        : '🌱 พร้อมคำนวณการใช้ไฟเมื่อรถเริ่มวิ่ง';
    }
    if (badgeEl) {
      badgeEl.textContent = badge.text;
      badgeEl.className = `trip-eff-chip${badge.cls ? ' ' + badge.cls : ''}`;
    }
    if (tariffBtn) tariffBtn.textContent = tInfo.shortChip;
  };

  applyTripCard('trip-a', a);
  applyTripCard('trip-b', b);

  const histCountEl = document.getElementById('trip-history-count');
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
    usedSocPct: 0,
    usedEnergyKwh: 0,
    lastObservedSocPct: Number(gac?.state?.soc ?? -1),
    startedAt: new Date().toISOString(),
  };
  if (slotKey === 'tripA') {
    speedState.tripKm = 0;
    speedState.maxSpeedKmh = 0;
  }
  persistTripData(true);
  renderTripUI();
  showToast(`รีเซ็ต${label} เป็น 0.0 กม. / 0.0% แล้ว`);
}

function saveTripSlotToArchive(slotKey, label) {
  const slot = tripData[slotKey] || { distanceKm: 0, maxSpeedKmh: 0, driveSec: 0 };
  const m = getSlotEnergyMetrics(slot);
  const tInfo = getActiveTariffInfo();
  const costBaht = m.kwh * tInfo.rate;
  if (!Array.isArray(tripData.history)) tripData.history = [];
  const entry = {
    id: `hist_${Date.now()}_${slotKey}`,
    label,
    distanceKm: Number(m.dist.toFixed(1)),
    maxSpeedKmh: Math.round(slot.maxSpeedKmh || 0),
    driveSec: Math.round(slot.driveSec || 0),
    usedSocPct: Number(m.soc.toFixed(1)),
    usedEnergyKwh: Number(m.kwh.toFixed(1)),
    consumptionKwh100: Number((m.kwh100 || gac?.state?.consumptionKwh100 || 14.2).toFixed(1)),
    tripCostBaht: Number(costBaht.toFixed(2)),
    rateBahtPerKwh: Number(tInfo.rate.toFixed(2)),
    tariffLabel: tInfo.label,
    savedAt: new Date().toISOString(),
  };
  tripData.history.unshift(entry);
  if (tripData.history.length > 50) {
    tripData.history = tripData.history.slice(0, 50);
  }
  persistTripData(true);
  renderTripUI();
  showToast(`บันทึก${label} (${entry.distanceKm.toFixed(1)} กม. • ⚡ ${entry.usedEnergyKwh.toFixed(1)} kWh • 💰 ${entry.tripCostBaht.toFixed(2)}฿) แล้ว`);
}

function renderTripHistoryModal() {
  const listEl = document.getElementById('trip-history-list');
  if (!listEl) return;
  const hist = Array.isArray(tripData.history) ? tripData.history : [];
  if (hist.length === 0) {
    listEl.innerHTML =
      '<div class="trip-history-empty">ยังไม่มีประวัติทริปที่บันทึก — กดปุ่ม "💾 บันทึก" บนการ์ดทริป A หรือทริป B เพื่อเก็บสถิติระยะทาง การใช้ไฟ และค่าเดินทาง</div>';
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
      const dist = Number(item.distanceKm || 0);
      const cons = Number(item.consumptionKwh100 || 14.2);
      const kwh = Number(item.usedEnergyKwh || (dist * cons) / 100);
      const soc = Number(item.usedSocPct || (kwh / AION_V_BATTERY_KWH) * 100);
      const rate = Number(item.rateBahtPerKwh || 3.0);
      const cost = Number(item.tripCostBaht || kwh * rate);
      const perKm = dist >= 0.1 ? cost / dist : 0;
      const tLabel = item.tariffLabel || 'TOU Off-Peak';
      const kmPerKwh = kwh > 0.005 ? dist / kwh : 0;
      const badge = getEfficiencyBadgeInfo(cons);
      return `
        <div class="trip-history-row">
          <div class="trip-history-main">
            <span class="trip-badge-tag">🛣️ ${item.label || 'ทริป'}</span>
            <div>
              <strong>${dist.toFixed(1)} กม. (${badge.text}) • <span style="color:var(--md-success)">💰 ${cost.toFixed(2)} บาท</span></strong>
              <span>🔋 ${soc.toFixed(1)}% (⚡ ${kwh.toFixed(1)} kWh) • 📊 ${kmPerKwh.toFixed(1)} กม./kWh • ${perKm.toFixed(2)} ฿/กม. [${tLabel} ${rate.toFixed(2)}฿] • ⏱ ${formatDriveTime(item.driveSec)}</span>
            </div>
          </div>
          <span class="trip-history-date">${dateStr}</span>
        </div>
      `;
    })
    .join('');
}

document.getElementById('btn-trip-a-reset').addEventListener('click', () => resetTripSlot('tripA', 'ทริป A'));
document.getElementById('btn-trip-a-save').addEventListener('click', () => saveTripSlotToArchive('tripA', 'ทริป A'));
document.getElementById('btn-trip-b-reset').addEventListener('click', () => resetTripSlot('tripB', 'ทริป B'));
document.getElementById('btn-trip-b-save').addEventListener('click', () => saveTripSlotToArchive('tripB', 'ทริป B'));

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
  const dirs = ['เหนือ N', 'ตอ.เหนือ NE', 'ตะวันออก E', 'ตอ.ใต้ SE', 'ใต้ S', 'ตต.ใต้ SW', 'ตะวันตก W', 'ตต.เหนือ NW'];
  const norm = ((deg % 360) + 360) % 360;
  const idx = Math.round(norm / 45) % 8;
  return `🧭 ทิศ${dirs[idx]}`;
}

const SEVEN_SEG_MASKS = [
  0b0111111, // 0
  0b0000110, // 1
  0b1011011, // 2
  0b1001111, // 3
  0b1100110, // 4
  0b1101101, // 5
  0b1111101, // 6
  0b0000111, // 7
  0b1111111, // 8
  0b1101111, // 9
];

function buildSevenSegPolygon(segIdx, ox, oy, dw, dh, tRatio = 0.205) {
  const t = dw * tRatio;
  const r = t * 0.5;
  const g = t * 0.16;
  const midY = dh * 0.5;
  const pt = (x, y) => `${(ox + x + ((midY - y) / dh) * (dw * 0.11)).toFixed(1)},${(oy + y).toFixed(1)}`;
  let pts;
  if (segIdx === 0) {
    const x1 = r + g, x2 = dw - r - g, cy = r;
    pts = [[x1, cy], [x1 + r, 0], [x2 - r, 0], [x2, cy], [x2 - r, t], [x1 + r, t]];
  } else if (segIdx === 1) {
    const y1 = r + g, y2 = midY - g, cx = dw - r;
    pts = [[cx, y1], [dw, y1 + r], [dw, y2 - r], [cx, y2], [dw - t, y2 - r], [dw - t, y1 + r]];
  } else if (segIdx === 2) {
    const y1 = midY + g, y2 = dh - r - g, cx = dw - r;
    pts = [[cx, y1], [dw, y1 + r], [dw, y2 - r], [cx, y2], [dw - t, y2 - r], [dw - t, y1 + r]];
  } else if (segIdx === 3) {
    const x1 = r + g, x2 = dw - r - g, cy = dh - r;
    pts = [[x1, cy], [x1 + r, dh - t], [x2 - r, dh - t], [x2, cy], [x2 - r, dh], [x1 + r, dh]];
  } else if (segIdx === 4) {
    const y1 = midY + g, y2 = dh - r - g;
    pts = [[r, y1], [t, y1 + r], [t, y2 - r], [r, y2], [0, y2 - r], [0, y1 + r]];
  } else if (segIdx === 5) {
    const y1 = r + g, y2 = midY - g;
    pts = [[r, y1], [t, y1 + r], [t, y2 - r], [r, y2], [0, y2 - r], [0, y1 + r]];
  } else {
    const x1 = r + g, x2 = dw - r - g, cy = midY;
    pts = [[x1, cy], [x1 + r, cy - r], [x2 - r, cy - r], [x2, cy], [x2 - r, cy + r], [x1 + r, cy + r]];
  }
  return pts.map(([x, y]) => pt(x, y)).join(' ');
}

function renderDigitalSevenSegSpeedo(kmh) {
  const segLayer = document.getElementById('dig-7seg-layer');
  const barLayer = document.getElementById('dig-led-bar-layer');
  const unitEl = document.getElementById('dig-unit-kmh');
  if (!segLayer || !barLayer) return;

  const val = Math.max(0, Math.min(999, Math.round(Number(kmh) || 0)));
  const sw = document.documentElement.getAttribute('data-swatch') || 'aero_glass';
  const isNeon = sw === 'cyber_neon';
  const isSport = sw === 'sport_carbon';
  const isLux = sw === 'luxury_gold';
  const isAero = sw === 'aero_glass';
  const isLight = document.documentElement.getAttribute('data-theme') === 'light';
  const activeColor = val >= 150
    ? 'var(--md-error)'
    : isNeon
    ? '#00F5FF'
    : isAero && val >= 125
    ? 'var(--md-warning)'
    : isAero
    ? (isLight ? '#0369A1' : '#7EE8FF')
    : isSport && val >= 120
    ? '#FFB800'
    : isSport
    ? '#F3F6FA'
    : isLux
    ? '#F5D061'
    : val >= 125
    ? 'var(--md-warning)'
    : 'var(--md-primary)';
  if (unitEl) unitEl.style.fill = activeColor;

  const slots = [
    val >= 100 ? Math.floor(val / 100) % 10 : -1,
    val >= 10 ? Math.floor(val / 10) % 10 : -1,
    val % 10,
  ];
  const dw = 48;
  const dh = 88;
  const oy = 10;
  let segHtml = '';
  for (let i = 0; i < 3; i += 1) {
    const ox = 38 + i * 66;
    for (let s = 0; s < 7; s += 1) {
      segHtml += `<polygon points="${buildSevenSegPolygon(s, ox, oy, dw, dh)}" class="dig-seg-ghost"/>`;
    }
    const digit = slots[i];
    if (digit >= 0) {
      const mask = SEVEN_SEG_MASKS[digit];
      for (let s = 0; s < 7; s += 1) {
        if ((mask & (1 << s)) !== 0) {
          segHtml += `<polygon points="${buildSevenSegPolygon(s, ox, oy, dw, dh)}" class="dig-seg-lit" style="fill:${activeColor}"/>`;
          if (isLux) {
            segHtml += `<polygon points="${buildSevenSegPolygon(s, ox, oy, dw, dh, 0.085)}" fill="rgba(254,243,199,0.52)"/>`;
          }
        }
      }
    }
  }
  segLayer.innerHTML = segHtml;

  const segCount = 30;
  const barLeft = 18;
  const barRight = 342;
  const barTop = 112;
  const barH = 14;
  const barW = barRight - barLeft;
  const segGap = 3.2;
  const segW = (barW - segGap * (segCount - 1)) / segCount;
  const slant = 3.8;
  const litCount = val === 0 ? 0 : Math.min(segCount, Math.max(1, Math.round((Math.min(180, val) / 180) * segCount)));
  let barHtml = '';
  for (let i = 0; i < segCount; i += 1) {
    const x0 = barLeft + i * (segW + segGap);
    const segKmh = ((i + 1) / segCount) * 180;
    const lit = i < litCount;
    let fill = segKmh > 150 ? 'rgba(255, 138, 128, 0.24)' : 'var(--md-track)';
    if (lit) {
      if (isSport) {
        fill = segKmh > 144 ? '#FF1E1E' : segKmh > 90 ? '#FFB800' : '#22C55E';
      } else if (segKmh > 150) {
        fill = 'var(--md-error)';
      } else if (isNeon && segKmh > 105) {
        fill = '#78FCFF';
      } else if (isNeon) {
        fill = '#00F5FF';
      } else if (isLux) {
        fill = segKmh > 120 ? '#FDE68A' : '#D4AF37';
      } else {
        fill = segKmh > 125 ? 'var(--md-warning)' : activeColor;
      }
    }
    const poly = `${(x0 + slant).toFixed(1)},${barTop} ${(x0 + segW + slant).toFixed(1)},${barTop} ${(x0 + segW).toFixed(1)},${barTop + barH} ${x0.toFixed(1)},${barTop + barH}`;
    barHtml += `<polygon points="${poly}" fill="${fill}"/>`;
  }
  barLayer.innerHTML = barHtml;
}

function updateSpeedometerUI(kmh, heading = 0, powerKw = 0) {
  renderDigitalSevenSegSpeedo(kmh);
  const speedEl = document.getElementById('speed-value');
  if (speedEl) speedEl.textContent = Math.round(kmh);
  const drivePill = document.getElementById('drive-state-pill');
  if (drivePill) {
    const moving = kmh >= 1.5;
    drivePill.textContent = moving ? '🟢 กำลังขับ' : '🅿️ จอดนิ่ง';
    drivePill.classList.toggle('driving', moving);
  }
  const maxEl = document.getElementById('hero-max-speed');
  if (maxEl) maxEl.textContent = `🚀 สูงสุดทริป ${Math.max(speedState.maxSpeedKmh || 0, Math.round(kmh))} กม./ชม.`;
  const avgEl = document.getElementById('hero-avg-cons');
  const consSrc = document.getElementById('hud-consumption');
  if (avgEl && consSrc) avgEl.textContent = `⚡ เฉลี่ย ${consSrc.textContent} kWh/100`;
  const compEl = document.getElementById('compass-badge');
  if (compEl) compEl.textContent = headingToCompass(heading);
  const kwEl = document.getElementById('power-kw-val');
  if (kwEl) kwEl.textContent = powerKw.toFixed(1);

  if (kmh > speedState.maxSpeedKmh) {
    speedState.maxSpeedKmh = Math.round(kmh);
  }
  renderTripUI();
}

renderDigitalSevenSegSpeedo(speedState.speedKmh || 0);

// ==================== GPS LOCATION STATE (FOR SPEEDOMETER, TRIP & WEATHER) ====================
const gpsState = {
  lat: 13.7563,
  lng: 100.5018,
  hasGps: false,
};

// Start real GPS watcher (works automatically on Android AI Box!)
if ('geolocation' in navigator) {
  navigator.geolocation.watchPosition(
    (pos) => {
      gpsState.lat = pos.coords.latitude;
      gpsState.lng = pos.coords.longitude;
      gpsState.hasGps = true;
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
      const gpsSub = document.getElementById('gps-status-sub');
      if (gpsSub) gpsSub.textContent = 'พร้อมรับสัญญาณ GPS จาก AI Box';
    },
    { enableHighAccuracy: true, maximumAge: 1000 }
  );
}

// Drive simulation UI button removed in v2.5.1 (keep listener safely guarded)
let simInterval = null;
document.getElementById('btn-drive-sim')?.addEventListener('click', () => {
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
    if (typeof window.__openVehiclePersonalizeIfUnconfirmed === 'function') {
      window.__openVehiclePersonalizeIfUnconfirmed();
    }
  } else {
    loginResBox.classList.remove('hidden');
    loginResBox.classList.add('error');
    loginResBox.textContent = `⚠️ ${(res && res.error) ? res.error : 'ยืนยัน OTP ไม่สำเร็จ'}`;
  }
});

document.getElementById('btn-gac-demo-otp')?.addEventListener('click', async () => {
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
  if (typeof window.__openVehiclePersonalizeIfUnconfirmed === 'function') {
    window.__openVehiclePersonalizeIfUnconfirmed();
  }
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

  // Update Topbar Pill (1:1 Compose WI X/9 pill)
  const topPill = document.getElementById('btn-permissions-menu');
  const topPillText = document.getElementById('perm-pill-text');
  const permDot = document.getElementById('perm-dot');
  if (topPill) topPill.classList.toggle('pending', !allDone);
  if (permDot) {
    permDot.classList.toggle('online', allDone);
    permDot.classList.toggle('offline', !allDone);
  }
  if (topPillText) topPillText.textContent = `WI ${grantedCount}/${totalCount}`;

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

document.getElementById('btn-grant-all-perms')?.addEventListener('click', async () => {
  const totalCount = AI_BOX_PERMISSION_STEPS.length;
  await androidBridge.grantAllStepsForPreview();
  activePermStepIdx = totalCount - 1;
  renderPermissionsUI();
  showPermJumpFeedback(`อนุญาตสิทธิ์และล็อกอิน GAC ครบทั้ง ${totalCount} ขั้นตอนเรียบร้อยแล้ว`);
  showToast(`อนุญาตสิทธิ์กล่อง AI Box ครบทั้ง ${totalCount} ขั้นตอนเรียบร้อยแล้ว`);
});

document.getElementById('btn-reset-perms')?.addEventListener('click', () => {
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
        (res && res.message) || 'ไม่สามารถตรวจสอบเวอร์ชันได้ กรุณาตรวจสอบการเชื่อมต่ออินเทอร์เน็ต';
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
  if (hIn) hIn.value = `${gpsState.lat.toFixed(5)},${gpsState.lng.toFixed(5)}`;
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

// ==================== v2.7.0 AUTO-REFRESH, CELLULAR DATA-SAVER, RECOVERY & BACKUP/RESTORE ====================
(function initV270Tools() {
  const SYNC_KEY = 'aion_v_sync_settings_v1';
  const loadSyncCfg = () => {
    try {
      const raw = localStorage.getItem(SYNC_KEY);
      if (raw) return { autoRefreshOnReconnect: true, cellularPollIntervalSec: 90, ...JSON.parse(raw) };
    } catch (_) {}
    return { autoRefreshOnReconnect: true, cellularPollIntervalSec: 90 };
  };
  let syncCfg = loadSyncCfg();
  const saveSyncCfg = () => {
    try { localStorage.setItem(SYNC_KEY, JSON.stringify(syncCfg)); } catch (_) {}
  };

  const chkAuto = document.getElementById('chk-auto-refresh-reconnect');
  const noteEl = document.getElementById('auto-refresh-last-note');
  const syncPollChips = () => {
    document.querySelectorAll('.cellular-poll-chip').forEach((btn) => {
      btn.classList.toggle('active', Number(btn.dataset.sec) === syncCfg.cellularPollIntervalSec);
    });
  };
  if (chkAuto) {
    chkAuto.checked = Boolean(syncCfg.autoRefreshOnReconnect);
    chkAuto.addEventListener('change', () => {
      syncCfg.autoRefreshOnReconnect = Boolean(chkAuto.checked);
      saveSyncCfg();
      showToast(syncCfg.autoRefreshOnReconnect ? 'เปิดรีเฟรชอัตโนมัติหลังต่อเน็ตแล้ว' : 'ปิดรีเฟรชอัตโนมัติแล้ว');
    });
  }
  document.querySelectorAll('.cellular-poll-chip').forEach((btn) => {
    btn.addEventListener('click', () => {
      syncCfg.cellularPollIntervalSec = Number(btn.dataset.sec);
      saveSyncCfg();
      syncPollChips();
      const lbl = btn.textContent.trim();
      showToast(`ตั้งค่าซิงค์บน Cellular: ${lbl}`);
    });
  });
  syncPollChips();

  let lastAutoMs = 0;
  const triggerWebAutoRefresh = async (reason) => {
    if (!syncCfg.autoRefreshOnReconnect) return;
    const now = Date.now();
    if (now - lastAutoMs < 10000) return;
    lastAutoMs = now;
    const t = new Date().toLocaleTimeString('th-TH', { hour: '2-digit', minute: '2-digit', second: '2-digit' });
    if (noteEl) noteEl.textContent = `ล่าสุด: ${reason} • ${t}`;
    refreshWeather();
    if (gac.conn && gac.conn.mode !== 'demo') {
      await gac.fetchVehicleStatus();
    }
  };
  window.addEventListener('online', () => triggerWebAutoRefresh('ต่อเน็ตสำเร็จ'));
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'visible' && navigator.onLine) {
      triggerWebAutoRefresh('ฟื้นจากพักเครื่อง');
    }
  });

  // GAC Re-Auth Shortcut in Vehicle Header
  document.getElementById('btn-gac-reauth')?.addEventListener('click', () => {
    document.getElementById('gac-settings-modal')?.classList.remove('hidden');
  });

  // App Action Sheet: Restart / Force-Stop
  document.getElementById('btn-action-restart-app')?.addEventListener('click', () => {
    if (!activeActionSheetApp) return;
    androidBridge.restartApp(activeActionSheetApp, showToast);
    document.getElementById('app-action-sheet-modal')?.classList.add('hidden');
  });
  document.getElementById('btn-action-forcestop-app')?.addEventListener('click', () => {
    if (!activeActionSheetApp) return;
    androidBridge.forceStopApp(activeActionSheetApp, showToast);
    document.getElementById('app-action-sheet-modal')?.classList.add('hidden');
  });

  // System Tools Modal (Quick Home Recovery + App Recovery + Backup/Restore)
  const toolsModal = document.getElementById('system-tools-modal');
  const recoveryListEl = document.getElementById('recovery-apps-list');
  const backupStatusEl = document.getElementById('backup-status-text');

  const renderRecoveryApps = () => {
    if (!recoveryListEl) return;
    const quick = androidBridge.loadQuickApps().filter(Boolean);
    const allApps = androidBridge.loadInstalledApps();
    const items = [];
    const seen = new Set();
    quick.forEach((pkg) => {
      if (seen.has(pkg)) return;
      seen.add(pkg);
      const found = allApps.find((a) => a.packageName === pkg) || androidBridge.getAppByPackage(pkg);
      if (found) items.push(found);
    });
    recoveryListEl.innerHTML = '';
    items.slice(0, 6).forEach((app) => {
      const row = document.createElement('div');
      row.className = 'recovery-app-row';
      row.innerHTML = `
        <div class="combo-mini-icon">${renderMiniAppIcon(app)}</div>
        <div class="recovery-app-meta">
          <strong>${app.name}</strong>
          <span>${app.packageName}</span>
        </div>
        <button type="button" class="mini-ghost-btn rec-restart">🔄 เปิดใหม่</button>
        <button type="button" class="mini-ghost-btn rec-stop">⛔ Force Stop</button>
      `;
      row.querySelector('.rec-restart').addEventListener('click', () => androidBridge.restartApp(app, showToast));
      row.querySelector('.rec-stop').addEventListener('click', () => androidBridge.forceStopApp(app, showToast));
      recoveryListEl.appendChild(row);
    });
  };

  document.getElementById('btn-system-tools')?.addEventListener('click', () => {
    renderRecoveryApps();
    toolsModal?.classList.remove('hidden');
  });
  document.getElementById('btn-close-system-tools')?.addEventListener('click', () => {
    toolsModal?.classList.add('hidden');
  });
  document.getElementById('btn-recover-home')?.addEventListener('click', () => {
    document.querySelectorAll('.modal-backdrop').forEach((m) => m.classList.add('hidden'));
    androidBridge.returnToLauncherHome(showToast);
  });

  // Backup Export (JSON file download)
  document.getElementById('btn-backup-export')?.addEventListener('click', () => {
    const payload = {
      schemaVersion: 1,
      appVersion: APP_VERSION,
      exportedAt: new Date().toISOString(),
      quickAppSlots: androidBridge.loadQuickApps(),
      splitPresets: androidBridge.loadSplitPresets(),
      tripData: androidBridge.loadTripData(),
      syncSettings: syncCfg,
      selfSplitPrefs: androidBridge.loadSelfSplitPrefs(),
      electricityTariff: androidBridge.loadElectricityTariff(),
      darkTheme: currentTheme === 'dark',
    };
    const json = JSON.stringify(payload, null, 2);
    const blob = new Blob([json], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'AION_V_Launcher_Backup.json';
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    const msg = 'ส่งออกไฟล์ AION_V_Launcher_Backup.json สำเร็จแล้ว';
    if (backupStatusEl) backupStatusEl.textContent = msg;
    showToast(msg);
  });

  // Backup Import (FileReader)
  const fileInput = document.getElementById('input-backup-file');
  document.getElementById('btn-backup-import')?.addEventListener('click', () => {
    fileInput?.click();
  });
  fileInput?.addEventListener('change', (ev) => {
    const file = ev.target.files && ev.target.files[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const data = JSON.parse(String(reader.result || '{}'));
        if (Array.isArray(data.quickAppSlots)) androidBridge.saveQuickApps(data.quickAppSlots);
        if (Array.isArray(data.splitPresets)) androidBridge.saveSplitPresets(data.splitPresets);
        if (data.tripData && typeof data.tripData === 'object') {
          tripData = data.tripData;
          androidBridge.saveTripData(tripData);
          renderTripUI();
        }
        if (data.syncSettings && typeof data.syncSettings === 'object') {
          syncCfg = { ...syncCfg, ...data.syncSettings };
          saveSyncCfg();
          if (chkAuto) chkAuto.checked = Boolean(syncCfg.autoRefreshOnReconnect);
          syncPollChips();
        }
        if (data.selfSplitPrefs && typeof data.selfSplitPrefs === 'object') {
          androidBridge.saveSelfSplitPrefs(data.selfSplitPrefs);
        }
        if (data.electricityTariff && typeof data.electricityTariff === 'object') {
          androidBridge.saveElectricityTariff(data.electricityTariff);
          renderTripUI();
        }
        renderAppsAndSplitPresets();
        const msg = `กู้คืนค่าตั้งค่าจาก "${file.name}" สำเร็จแล้ว`;
        if (backupStatusEl) backupStatusEl.textContent = msg;
        showToast(msg);
      } catch (err) {
        const msg = `ไฟล์สำรองไม่ถูกต้อง: ${err.message}`;
        if (backupStatusEl) backupStatusEl.textContent = msg;
        showToast(msg);
      }
      fileInput.value = '';
    };
    reader.readAsText(file);
  });
})();

// ==================== v2.8.0 SELF SPLIT-SCREEN & ONE-TAP PARTNER PICKER ====================
(function initSelfSplitMode() {
  const appRoot = document.getElementById('cockpit-app');
  const modal = document.getElementById('self-split-modal');
  const partnerPane = document.getElementById('self-split-partner-pane');
  const activeBar = document.getElementById('self-split-active-bar');
  const recGrid = document.getElementById('ss-recommended-grid');
  const allWrap = document.getElementById('ss-all-apps-wrap');
  const allGrid = document.getElementById('ss-all-apps-grid');
  const searchInput = document.getElementById('input-ss-search');
  const btnToggleAll = document.getElementById('btn-ss-toggle-all');
  const btnToggleSingle = document.getElementById('btn-split-toggle-single');

  let ssPrefs = androidBridge.loadSelfSplitPrefs();
  let splitActive = false;
  let singlePaneOnly = false;
  let showAll = false;

  const persistPrefs = () => {
    ssPrefs = androidBridge.saveSelfSplitPrefs(ssPrefs);
  };

  const syncConfigUI = () => {
    document.querySelectorAll('.ss-side-chip').forEach((btn) => {
      btn.classList.toggle('active', String(ssPrefs.launcherOnRight) === btn.dataset.onRight);
    });
    document.querySelectorAll('.ss-ratio-chip').forEach((btn) => {
      btn.classList.toggle('active', Number(btn.dataset.leftPct) === Number(ssPrefs.leftPercent));
    });
    const lastApp = androidBridge.getAppByPackage(ssPrefs.lastPartnerPkg);
    const lastIcon = document.getElementById('ss-last-icon');
    const lastTitle = document.getElementById('ss-last-title');
    const lastSub = document.getElementById('ss-last-sub');
    if (lastIcon) lastIcon.innerHTML = renderMiniAppIcon(lastApp);
    if (lastTitle) lastTitle.textContent = `⚡ แอปคู่ล่าสุด: ${lastApp.name || ssPrefs.lastPartnerName}`;
    if (lastSub) {
      lastSub.textContent = `${formatSplitRatio(ssPrefs.leftPercent, '/')} • ${ssPrefs.launcherOnRight ? 'ข้อมูลรถอยู่ขวา (RHD)' : 'ข้อมูลรถอยู่ซ้าย'}`;
    }
    const ratioBtn = document.getElementById('btn-split-cycle-ratio');
    if (ratioBtn) ratioBtn.textContent = formatSplitRatio(ssPrefs.leftPercent, '/');
  };

  const renderPartnerPreview = () => {
    const app = androidBridge.getAppByPackage(ssPrefs.lastPartnerPkg);
    const pIcon = document.getElementById('split-partner-icon');
    const pName = document.getElementById('split-partner-name');
    const pPkg = document.getElementById('split-partner-pkg');
    const pBody = document.getElementById('split-partner-body');
    if (pIcon) pIcon.innerHTML = renderMiniAppIcon(app);
    if (pName) pName.textContent = app.name;
    if (pPkg) pPkg.textContent = app.packageName;
    if (pBody) {
      const sidePct = ssPrefs.launcherOnRight ? ssPrefs.leftPercent : (100 - ssPrefs.leftPercent);
      pBody.innerHTML = `
        <div style="width:68px;height:68px;display:grid;place-items:center;">${renderMiniAppIcon(app)}</div>
        <h3 style="margin:0;font-size:1.25rem;">${app.name}</h3>
        <code class="mock-pkg-chip">${app.packageName}</code>
        <p class="mock-pane-sub">หน้าต่างจำลองโหมด Split-Screen (${sidePct}% ของจอ 14.6 นิ้ว)<br/>บนกล่อง Android AI Box จะเปิดแอป <strong>${app.name}</strong> จริงคู่กับหน้าข้อมูลรถ GAC</p>
      `;
    }
  };

  const applySplitLayoutClasses = () => {
    if (!appRoot) return;
    appRoot.classList.toggle('self-split-active', splitActive);
    appRoot.classList.toggle('split-single-only', splitActive && singlePaneOnly);
    appRoot.classList.toggle('launcher-right', ssPrefs.launcherOnRight);
    appRoot.classList.toggle('launcher-left', !ssPrefs.launcherOnRight);
    appRoot.style.setProperty('--split-left-fr', `${ssPrefs.leftPercent}fr`);
    appRoot.style.setProperty('--split-right-fr', `${100 - ssPrefs.leftPercent}fr`);
    partnerPane?.classList.toggle('hidden', !splitActive || singlePaneOnly);
    activeBar?.classList.toggle('hidden', !splitActive);
    if (btnToggleSingle) {
      btnToggleSingle.textContent = singlePaneOnly ? 'แสดงคู่แอปจำลอง' : 'ดูเฉพาะข้อมูลรถ';
    }
    syncConfigUI();
    if (splitActive) renderPartnerPreview();
  };

  const enterSelfSplitMode = ({ partnerPkg, launcherOnRight, leftPercent } = {}) => {
    const targetPkg = (partnerPkg && partnerPkg !== SELF_LAUNCHER_PKG) ? partnerPkg : ssPrefs.lastPartnerPkg;
    const app = androidBridge.getAppByPackage(targetPkg);
    ssPrefs = {
      ...ssPrefs,
      lastPartnerPkg: targetPkg,
      lastPartnerName: app.name || targetPkg,
      launcherOnRight: typeof launcherOnRight === 'boolean' ? launcherOnRight : ssPrefs.launcherOnRight,
      leftPercent: [40, 50, 60].includes(Number(leftPercent)) ? Number(leftPercent) : ssPrefs.leftPercent,
    };
    persistPrefs();
    splitActive = true;
    modal?.classList.add('hidden');
    applySplitLayoutClasses();
    showToast(`เข้าโหมด Split-Screen: ${ssPrefs.lastPartnerName} + AION V ข้อมูลรถ (${formatSplitRatio(ssPrefs.leftPercent, '/')})`);
  };

  const exitSelfSplitMode = () => {
    splitActive = false;
    singlePaneOnly = false;
    applySplitLayoutClasses();
    showToast('ออกจากโหมด Split-Screen กลับหน้า Cockpit เต็มจอแล้ว');
  };

  window.__enterSelfSplitMode = enterSelfSplitMode;

  const renderPartnerPickerModal = () => {
    syncConfigUI();
    const allApps = androidBridge.loadInstalledApps().filter((a) => a.packageName !== SELF_LAUNCHER_PKG);
    const priority = [
      'com.google.android.apps.maps',
      'com.spotify.music',
      'com.google.android.apps.youtube.music',
      'com.google.android.youtube',
    ];
    const quickPkgs = androidBridge.loadQuickApps().filter((p) => p && p !== SELF_LAUNCHER_PKG);
    const seen = new Set();
    const recommended = [];
    [...priority, ...quickPkgs].forEach((pkg) => {
      if (seen.has(pkg) || recommended.length >= 8) return;
      seen.add(pkg);
      recommended.push(androidBridge.getAppByPackage(pkg));
    });

    if (recGrid) {
      recGrid.innerHTML = '';
      recommended.forEach((app) => {
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = `ss-rec-tile${app.packageName === ssPrefs.lastPartnerPkg ? ' active' : ''}`;
        btn.innerHTML = `
          <span class="combo-mini-icon">${renderMiniAppIcon(app)}</span>
          <div style="min-width:0;flex:1;">
            <strong>${app.name}</strong>
            <span>แตะแบ่งจอทันที</span>
          </div>
        `;
        btn.addEventListener('click', () => enterSelfSplitMode({ partnerPkg: app.packageName }));
        recGrid.appendChild(btn);
      });
    }

    if (allWrap && btnToggleAll) {
      allWrap.classList.toggle('hidden', !showAll);
      btnToggleAll.textContent = showAll ? 'ซ่อนรายการทั้งหมด' : `ดูแอปทั้งหมดบนกล่อง (${allApps.length})`;
    }

    if (allGrid) {
      const q = (searchInput?.value || '').trim().toLowerCase();
      const filtered = q ? allApps.filter((a) => a.name.toLowerCase().includes(q) || a.packageName.toLowerCase().includes(q)) : allApps;
      allGrid.innerHTML = '';
      filtered.forEach((app) => {
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = 'ss-all-tile';
        btn.innerHTML = `
          <span class="combo-mini-icon">${renderMiniAppIcon(app)}</span>
          <span>${app.name}</span>
        `;
        btn.addEventListener('click', () => enterSelfSplitMode({ partnerPkg: app.packageName }));
        allGrid.appendChild(btn);
      });
    }
  };

  const openModal = () => {
    renderPartnerPickerModal();
    modal?.classList.remove('hidden');
  };

  document.getElementById('btn-self-split-picker')?.addEventListener('click', openModal);
  document.getElementById('btn-close-self-split')?.addEventListener('click', () => modal?.classList.add('hidden'));
  document.getElementById('btn-split-change-partner')?.addEventListener('click', openModal);
  document.getElementById('btn-split-partner-change')?.addEventListener('click', openModal);
  document.getElementById('btn-ss-launch-last')?.addEventListener('click', () => enterSelfSplitMode({ partnerPkg: ssPrefs.lastPartnerPkg }));
  document.getElementById('btn-split-exit')?.addEventListener('click', exitSelfSplitMode);

  document.getElementById('btn-split-swap-side')?.addEventListener('click', () => {
    ssPrefs = {
      ...ssPrefs,
      launcherOnRight: !ssPrefs.launcherOnRight,
      leftPercent: 100 - ssPrefs.leftPercent,
    };
    persistPrefs();
    applySplitLayoutClasses();
    showToast(ssPrefs.launcherOnRight ? 'สลับฝั่ง: ข้อมูลรถอยู่ขวา (RHD)' : 'สลับฝั่ง: ข้อมูลรถอยู่ซ้าย');
  });

  document.getElementById('btn-split-cycle-ratio')?.addEventListener('click', () => {
    ssPrefs = {
      ...ssPrefs,
      leftPercent: ssPrefs.leftPercent === 60 ? 50 : ssPrefs.leftPercent === 50 ? 40 : 60,
    };
    persistPrefs();
    applySplitLayoutClasses();
    showToast(`เปลี่ยนสัดส่วนหน้าจอเป็น ${formatSplitRatio(ssPrefs.leftPercent, '/')}`);
  });

  btnToggleSingle?.addEventListener('click', () => {
    singlePaneOnly = !singlePaneOnly;
    applySplitLayoutClasses();
  });

  document.getElementById('btn-ss-save-preset')?.addEventListener('click', () => {
    const partnerApp = androidBridge.getAppByPackage(ssPrefs.lastPartnerPkg);
    const leftPkg = ssPrefs.launcherOnRight ? ssPrefs.lastPartnerPkg : SELF_LAUNCHER_PKG;
    const rightPkg = ssPrefs.launcherOnRight ? SELF_LAUNCHER_PKG : ssPrefs.lastPartnerPkg;
    androidBridge.upsertSplitPreset({
      id: `self_${ssPrefs.lastPartnerPkg.replace(/\./g, '_')}`,
      label: `${partnerApp.name} + ข้อมูลรถ`,
      leftPkg,
      rightPkg,
      leftName: ssPrefs.launcherOnRight ? partnerApp.name : SELF_LAUNCHER_APP.name,
      rightName: ssPrefs.launcherOnRight ? SELF_LAUNCHER_APP.name : partnerApp.name,
      leftPercent: ssPrefs.leftPercent,
      ratio: formatSplitRatio(ssPrefs.leftPercent, ':'),
    });
    renderSplitPresetsBar();
    showToast(`บันทึก "${partnerApp.name} + ข้อมูลรถ" (${formatSplitRatio(ssPrefs.leftPercent, '/')}) ลงแถบคู่แอปแล้ว`);
  });

  document.querySelectorAll('.ss-side-chip').forEach((btn) => {
    btn.addEventListener('click', () => {
      ssPrefs = { ...ssPrefs, launcherOnRight: btn.dataset.onRight === 'true' };
      persistPrefs();
      syncConfigUI();
      if (splitActive) applySplitLayoutClasses();
    });
  });

  document.querySelectorAll('.ss-ratio-chip').forEach((btn) => {
    btn.addEventListener('click', () => {
      ssPrefs = { ...ssPrefs, leftPercent: Number(btn.dataset.leftPct) };
      persistPrefs();
      syncConfigUI();
      if (splitActive) applySplitLayoutClasses();
    });
  });

  btnToggleAll?.addEventListener('click', () => {
    showAll = !showAll;
    renderPartnerPickerModal();
  });

  searchInput?.addEventListener('input', () => renderPartnerPickerModal());

  // Support `?split=1` URL query for instant PC Preview testing
  try {
    const params = new URLSearchParams(window.location.search);
    if (params.get('split') === '1') {
      singlePaneOnly = params.get('single') === '1';
      enterSelfSplitMode({ partnerPkg: ssPrefs.lastPartnerPkg });
    }
  } catch (_) {}
})();

// ==================== v2.10.0 ELECTRICITY TARIFF MODAL (2569 / 2026) ====================
(function initTariffSettingsModal() {
  const modal = document.getElementById('tariff-settings-modal');
  const inputCustom = document.getElementById('input-tariff-custom');
  const customCard = document.getElementById('tariff-custom-card');
  const previewEl = document.getElementById('tariff-live-preview');

  const syncTariffModalUI = () => {
    const tInfo = getActiveTariffInfo();
    document.querySelectorAll('.tariff-option-card').forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.tariffMode === tInfo.mode);
    });
    customCard?.classList.toggle('active', tInfo.mode === 'custom');
    if (inputCustom) inputCustom.value = Number(tInfo.customRate || 4.5).toFixed(2);
    if (previewEl) {
      const mA = getSlotEnergyMetrics(tripData.tripA);
      const mB = getSlotEnergyMetrics(tripData.tripB);
      const cA = mA.kwh * tInfo.rate;
      const cB = mB.kwh * tInfo.rate;
      const pKmA = mA.dist >= 0.1 ? cA / mA.dist : 0;
      previewEl.textContent =
        `ตัวอย่างคำนวณตอนนี้ (${tInfo.label} ${tInfo.rate.toFixed(2)}฿): ทริป A = ${cA.toFixed(2)} บาท (${pKmA.toFixed(2)} ฿/กม.) • ทริป B = ${cB.toFixed(2)} บาท`;
    }
  };

  const openTariffModal = () => {
    syncTariffModalUI();
    modal?.classList.remove('hidden');
  };

  ['btn-trip-a-tariff', 'btn-trip-b-tariff', 'trip-a-energy-box', 'trip-b-energy-box'].forEach((id) => {
    document.getElementById(id)?.addEventListener('click', openTariffModal);
  });
  document.getElementById('btn-close-tariff-modal')?.addEventListener('click', () => {
    modal?.classList.add('hidden');
  });

  document.querySelectorAll('.tariff-option-card').forEach((btn) => {
    btn.addEventListener('click', () => {
      const mode = btn.dataset.tariffMode;
      androidBridge.saveElectricityTariff({ mode });
      renderTripUI();
      syncTariffModalUI();
      const info = getActiveTariffInfo();
      showToast(`ตั้งเรทค่าไฟ: ${info.label} (${info.rate.toFixed(2)} บาท/kWh)`);
    });
  });

  const applyCustomStep = (delta) => {
    const cur = Number(inputCustom?.value || 4.5);
    const next = Math.min(30, Math.max(0.5, cur + delta));
    if (inputCustom) inputCustom.value = next.toFixed(2);
    androidBridge.saveElectricityTariff({ mode: 'custom', customRate: next });
    renderTripUI();
    syncTariffModalUI();
  };

  document.getElementById('btn-tariff-minus')?.addEventListener('click', () => applyCustomStep(-0.25));
  document.getElementById('btn-tariff-plus')?.addEventListener('click', () => applyCustomStep(0.25));
  document.getElementById('btn-tariff-apply-custom')?.addEventListener('click', () => {
    const val = Math.min(30, Math.max(0.5, Number(inputCustom?.value || 4.5) || 4.5));
    if (inputCustom) inputCustom.value = val.toFixed(2);
    androidBridge.saveElectricityTariff({ mode: 'custom', customRate: val });
    renderTripUI();
    syncTariffModalUI();
    showToast(`ตั้งเรทค่าไฟกำหนดเอง: ${val.toFixed(2)} บาท/kWh`);
  });
})();

// ==================== v2.11.0 UNIVERSAL GAC, M3 THEME SWATCHES, SHOWROOM STAGE & SETTINGS HUB ====================
(function initUniversalGacAndM3Engine() {
  const PROFILES_KEY = 'aion_v_owner_profiles_v1';
  const BRIGHTNESS_KEY = 'aion_v_brightness_mode';

  const MODEL_LIST = [
    { id: 'AION_V_602', baseName: 'AION V', defaultTrim: '602 Luxury', trims: ['602 Luxury', '500 Premium'], defaultSwatch: 'sunset_orange' },
    { id: 'AION_Y_PLUS', baseName: 'AION Y Plus', defaultTrim: '490 Premium', trims: ['490 Premium', '490 Elite', '410 Premium'], defaultSwatch: 'aion_cyan' },
    { id: 'AION_UT', baseName: 'AION UT', defaultTrim: '500 Ultra', trims: ['500 Ultra', '420 Standard'], defaultSwatch: 'emerald_mint' },
    { id: 'AION_ES', baseName: 'AION ES', defaultTrim: '442 Sedan', trims: ['442 Sedan', 'Executive'], defaultSwatch: 'titanium_slate' },
    { id: 'HYPTEC_HT', baseName: 'HYPTEC HT', defaultTrim: '620 Gullwing', trims: ['620 Gullwing', '620 Luxury'], defaultSwatch: 'hyptec_champagne' },
    { id: 'HYPTEC_SSR', baseName: 'HYPTEC SSR', defaultTrim: 'Ultimate Track', trims: ['Ultimate Track', 'Sprint'], defaultSwatch: 'sunset_orange' },
    { id: 'GAC_M8', baseName: 'GAC M8', defaultTrim: 'PHEV Master', trims: ['PHEV Master', 'GX Lounge'], defaultSwatch: 'hyptec_champagne' },
  ];

  const loadProfilesMap = () => {
    try { return JSON.parse(localStorage.getItem(PROFILES_KEY) || '{}') || {}; } catch (_) { return {}; }
  };
  let profilesMap = loadProfilesMap();
  const persistProfilesMap = () => {
    try { localStorage.setItem(PROFILES_KEY, JSON.stringify(profilesMap)); } catch (_) {}
  };

  let brightnessMode = (() => {
    try { return localStorage.getItem(BRIGHTNESS_KEY) || (currentTheme === 'light' ? 'light' : 'dark'); } catch (_) { return 'dark'; }
  })();

  const evaluateEffectiveTheme = (mode) => {
    if (mode === 'light') return 'light';
    if (mode === 'dark') return 'dark';
    const d = new Date();
    const mins = d.getHours() * 60 + d.getMinutes();
    return (mins >= 6 * 60 + 30 && mins <= 18 * 60 + 29) ? 'light' : 'dark';
  };

  const getActiveVinKey = () => {
    const v = gac.config?.vin || '';
    return gac.config?.gacAuthenticated && v ? v : 'DEMO_LOCAL';
  };

  const getProfileForVin = (vinKey) => {
    return profilesMap[vinKey] || {
      vin: vinKey,
      confirmed: vinKey === 'DEMO_LOCAL',
      modelId: 'AION_V_602',
      trimBadge: '602 Luxury',
      colorCode: 'VOLCANO_ORANGE',
      logoStyle: 'official_lockup',
      themeSwatch: 'auto_model',
      carNickname: '',
      licensePlate: '',
      plateProvince: 'กรุงเทพมหานคร',
      plateMasked: false,
      customCarDataUrl: '',
    };
  };

  let activeProfile = getProfileForVin(getActiveVinKey());
  let cmdState = { cmd: null, phase: 'idle' };

  const resolveSwatchId = (swatchId, modelId) => {
    const raw = String(swatchId || '').toLowerCase();
    const migrated =
      raw === 'pure_minimal' || raw === 'titanium_slate' ? 'm3_minimal'
      : raw === 'nebula_purple' ? 'cyber_neon'
      : raw === 'hyptec_champagne' ? 'luxury_gold'
      : raw === 'sunset_orange' ? 'sport_carbon'
      : raw === 'aion_cyan' || raw === 'emerald_mint' ? 'aero_glass'
      : raw;
    if (!migrated || migrated === 'auto_model') {
      const m = MODEL_LIST.find((x) => x.id === modelId) || MODEL_LIST[0];
      return m.defaultSwatch || 'aero_glass';
    }
    return migrated;
  };

  const applyThemeAndSwatch = () => {
    const resolved = resolveSwatchId(activeProfile.themeSwatch, activeProfile.modelId);
    const meta = M3_THEME_SWATCHES.find((s) => s.id === resolved);
    const effTheme = meta && meta.forcesDark ? 'dark' : evaluateEffectiveTheme(brightnessMode);
    applyThemeMode(effTheme);
    document.documentElement.setAttribute('data-swatch', resolved);
    try { localStorage.setItem(BRIGHTNESS_KEY, brightnessMode); } catch (_) {}
    if (typeof renderDigitalSevenSegSpeedo === 'function') {
      renderDigitalSevenSegSpeedo(speedState.speedKmh || 0);
    }
  };

  const renderBlueprintPreviewSvg = () => `
    <svg viewBox="0 0 220 450" style="height:142px;width:auto;position:relative;z-index:2;" aria-label="Top-Down Structural Blueprint">
      <polygon points="48,40 16,2 84,2 78,40" style="fill:var(--stage-glow, rgba(56,189,248,0.16))" />
      <polygon points="142,40 136,2 204,2 172,40" style="fill:var(--stage-glow, rgba(56,189,248,0.16))" />
      <rect x="14" y="96" width="24" height="60" rx="10" fill="var(--md-success)"/>
      <rect x="182" y="96" width="24" height="60" rx="10" fill="var(--md-success)"/>
      <rect x="14" y="306" width="24" height="60" rx="10" fill="var(--md-success)"/>
      <rect x="182" y="306" width="24" height="60" rx="10" fill="var(--md-success)"/>
      <rect x="29" y="38" width="162" height="385" rx="48" fill="var(--md-surface-high)" stroke="var(--md-primary)" stroke-opacity="0.8" stroke-width="3"/>
      <polygon points="50,115 170,115 162,162 58,162" fill="var(--md-surface-lowest)"/>
      <rect x="55" y="168" width="110" height="154" rx="14" fill="var(--md-surface-lowest)"/>
      <polygon points="58,328 162,328 168,374 52,374" fill="var(--md-surface-lowest)"/>
      <rect x="65" y="179" width="90" height="130" rx="10" fill="rgba(52,211,153,0.22)" stroke="var(--md-success)" stroke-width="2.5"/>
      <line x1="52" y1="43" x2="87" y2="43" stroke="var(--md-primary)" stroke-width="4" stroke-linecap="round"/>
      <line x1="133" y1="43" x2="168" y2="43" stroke="var(--md-primary)" stroke-width="4" stroke-linecap="round"/>
      <rect x="55" y="412" width="110" height="7" rx="3.5" fill="var(--md-error)"/>
    </svg>`;

  const renderCockpitBranding = () => {
    const logoSlot = document.getElementById('veh-brand-logo-slot');
    if (logoSlot) {
      logoSlot.innerHTML = renderGacModelLogoSvg({
        modelId: activeProfile.modelId,
        trimBadge: activeProfile.trimBadge,
        logoStyle: activeProfile.logoStyle,
      });
    }
    const nickPill = document.getElementById('veh-nickname-pill');
    if (nickPill) {
      const nick = (activeProfile.carNickname || '').trim();
      nickPill.textContent = nick;
      nickPill.classList.toggle('hidden', !nick);
    }

    const plateBtn = document.getElementById('thai-plate-badge');
    const plateNum = document.getElementById('plate-num-text');
    const plateProv = document.getElementById('plate-prov-text');
    if (plateBtn && plateNum && plateProv) {
      const clean = (activeProfile.licensePlate || '').trim();
      plateBtn.classList.toggle('hidden', !clean);
      plateNum.textContent = activeProfile.plateMasked ? '••• ••••' : clean;
      plateProv.textContent = activeProfile.plateProvince || 'กรุงเทพมหานคร';
    }

    applyThemeAndSwatch();
  };

  document.getElementById('thai-plate-badge')?.addEventListener('click', () => {
    activeProfile = { ...activeProfile, plateMasked: !activeProfile.plateMasked };
    profilesMap[activeProfile.vin] = activeProfile;
    persistProfilesMap();
    renderCockpitBranding();
  });

  // ==================== SETTINGS HUB MODAL ====================
  const shModal = document.getElementById('settings-hub-modal');
  const renderSettingsHub = () => {
    const logoPrev = document.getElementById('sh-model-logo-preview');
    if (logoPrev) {
      logoPrev.innerHTML = renderGacModelLogoSvg({
        modelId: activeProfile.modelId,
        trimBadge: activeProfile.trimBadge,
        logoStyle: activeProfile.logoStyle,
      });
    }
    const summary = document.getElementById('sh-vehicle-summary');
    if (summary) {
      const parts = [];
      if (activeProfile.carNickname) parts.push(`“${activeProfile.carNickname}”`);
      parts.push(`VIN ${String(activeProfile.vin).slice(-6)}`);
      if (activeProfile.licensePlate) parts.push(activeProfile.plateMasked ? '••• ••••' : activeProfile.licensePlate);
      summary.textContent = parts.join(' · ');
    }
    document.querySelectorAll('#sh-brightness-group [data-brightness]').forEach((b) => {
      b.classList.toggle('active', b.dataset.brightness === brightnessMode);
    });
    const swWrap = document.getElementById('sh-swatch-picker');
    if (swWrap) {
      swWrap.className = 'theme-studio-grid';
      swWrap.innerHTML = '';
      M3_THEME_SWATCHES.forEach((sw) => {
        const btn = document.createElement('button');
        btn.type = 'button';
        const isSel = activeProfile.themeSwatch === sw.id;
        btn.className = `theme-studio-card${isSel ? ' active' : ''}`;
        btn.style.borderColor = isSel ? sw.dark : '';
        btn.innerHTML = `<div class="ts-bars"><span class="ts-bar-a" style="background:${sw.dark}"></span><span class="ts-bar-b" style="background:${sw.secondary || sw.light}"></span></div><strong>${sw.labelTh}</strong><small>${sw.subtitleTh || ''}</small>`;
        btn.addEventListener('click', () => {
          activeProfile = { ...activeProfile, themeSwatch: sw.id };
          profilesMap[activeProfile.vin] = activeProfile;
          persistProfilesMap();
          renderCockpitBranding();
          renderSettingsHub();
        });
        swWrap.appendChild(btn);
      });
    }
    const gacLbl = document.getElementById('gac-mode-label')?.textContent || 'GAC (Demo)';
    const netLbl = document.getElementById('net-hud-name')?.textContent || 'Online';
    const updLbl = document.getElementById('app-version-tag')?.textContent || 'v2.11.0';
    const wiLbl = document.getElementById('perm-pill-text')?.textContent || 'WI 0/9';
    const gSub = document.getElementById('sh-gac-sub'); if (gSub) gSub.textContent = gacLbl;
    const nSub = document.getElementById('sh-net-sub'); if (nSub) nSub.textContent = netLbl;
    const uSub = document.getElementById('sh-updater-sub'); if (uSub) uSub.textContent = updLbl;
    const wSub = document.getElementById('sh-wizard-sub'); if (wSub) wSub.textContent = wiLbl;
  };

  document.getElementById('btn-settings-hub')?.addEventListener('click', () => {
    renderSettingsHub();
    shModal?.classList.remove('hidden');
  });
  document.getElementById('btn-close-settings-hub')?.addEventListener('click', () => shModal?.classList.add('hidden'));
  document.querySelectorAll('#sh-brightness-group [data-brightness]').forEach((b) => {
    b.addEventListener('click', () => {
      brightnessMode = b.dataset.brightness;
      applyThemeAndSwatch();
      renderSettingsHub();
    });
  });

  const wireJump = (tileId, targetBtnId) => {
    document.getElementById(tileId)?.addEventListener('click', () => {
      shModal?.classList.add('hidden');
      document.getElementById(targetBtnId)?.click();
    });
  };
  wireJump('sh-tile-gac', 'btn-gac-settings');
  wireJump('sh-tile-net', 'btn-network-menu');
  wireJump('sh-tile-tariff', 'btn-trip-a-tariff');
  wireJump('sh-tile-updater', 'btn-app-updater');
  wireJump('sh-tile-wizard', 'btn-permissions-menu');
  wireJump('sh-tile-tools', 'btn-system-tools');

  // ==================== POST-LOGIN VEHICLE CONFIRMATION & PERSONALIZATION MODAL ====================
  const vpModal = document.getElementById('vehicle-personalize-modal');
  let vpDraft = { ...activeProfile };

  const provinceSelect = document.getElementById('vp-select-province');
  if (provinceSelect && provinceSelect.options.length === 0) {
    THAI_PROVINCES.forEach((prov) => {
      const opt = document.createElement('option');
      opt.value = prov;
      opt.textContent = prov;
      provinceSelect.appendChild(opt);
    });
  }

  const renderVpPreview = () => {
    const logoBox = document.getElementById('vp-preview-logo');
    if (logoBox) {
      logoBox.innerHTML = renderGacModelLogoSvg({
        modelId: vpDraft.modelId,
        trimBadge: vpDraft.trimBadge,
        logoStyle: vpDraft.logoStyle,
      });
    }
    const nickBox = document.getElementById('vp-preview-nick');
    if (nickBox) nickBox.textContent = vpDraft.carNickname ? `“${vpDraft.carNickname}”` : '';
    const mediaBox = document.getElementById('vp-preview-media');
    if (mediaBox) mediaBox.innerHTML = renderBlueprintPreviewSvg();
    const plateBtn = document.getElementById('vp-preview-plate');
    if (plateBtn) {
      const clean = (vpDraft.licensePlate || '').trim();
      plateBtn.classList.toggle('hidden', !clean);
      plateBtn.innerHTML = `<span>${vpDraft.plateMasked ? '••• ••••' : clean}</span><span>·</span><small>${vpDraft.plateProvince || 'กรุงเทพมหานคร'}</small>`;
    }
    const swObj = M3_THEME_SWATCHES.find((s) => s.id === vpDraft.themeSwatch) || M3_THEME_SWATCHES[0];
    const swLbl = document.getElementById('vp-preview-swatch-label');
    if (swLbl) swLbl.textContent = `ธีมที่เลือก: ${swObj.labelTh}`;
    const card = document.getElementById('vp-live-preview-card');
    if (card) card.setAttribute('data-swatch', resolveSwatchId(vpDraft.themeSwatch, vpDraft.modelId));
  };

  const renderVpForm = () => {
    const modelWrap = document.getElementById('vp-model-chips');
    if (modelWrap) {
      modelWrap.innerHTML = '';
      MODEL_LIST.forEach((m) => {
        const b = document.createElement('button');
        b.type = 'button';
        b.className = `swatch-chip-btn${vpDraft.modelId === m.id ? ' active' : ''}`;
        b.textContent = m.baseName;
        b.addEventListener('click', () => {
          vpDraft.modelId = m.id;
          vpDraft.trimBadge = m.defaultTrim;
          const trimInput = document.getElementById('vp-input-trim');
          if (trimInput) trimInput.value = m.defaultTrim;
          renderVpForm();
          renderVpPreview();
        });
        modelWrap.appendChild(b);
      });
    }

    const activeModelMeta = MODEL_LIST.find((x) => x.id === vpDraft.modelId) || MODEL_LIST[0];
    const trimWrap = document.getElementById('vp-trim-chips');
    if (trimWrap) {
      trimWrap.innerHTML = '';
      activeModelMeta.trims.forEach((tr) => {
        const b = document.createElement('button');
        b.type = 'button';
        b.className = `swatch-chip-btn${vpDraft.trimBadge === tr ? ' active' : ''}`;
        b.textContent = tr;
        b.addEventListener('click', () => {
          vpDraft.trimBadge = tr;
          const trimInput = document.getElementById('vp-input-trim');
          if (trimInput) trimInput.value = tr;
          renderVpForm();
          renderVpPreview();
        });
        trimWrap.appendChild(b);
      });
    }

    document.querySelectorAll('#vp-logo-style-chips [data-logo-style]').forEach((b) => {
      b.classList.toggle('active', b.dataset.logoStyle === vpDraft.logoStyle);
    });

    const swWrap = document.getElementById('vp-swatch-chips');
    if (swWrap) {
      swWrap.className = 'theme-studio-grid';
      swWrap.style.gridTemplateColumns = 'repeat(2, minmax(0, 1fr))';
      swWrap.innerHTML = '';
      M3_THEME_SWATCHES.forEach((sw) => {
        const b = document.createElement('button');
        b.type = 'button';
        const isSel = vpDraft.themeSwatch === sw.id;
        b.className = `theme-studio-card${isSel ? ' active' : ''}`;
        b.style.borderColor = isSel ? sw.dark : '';
        b.innerHTML = `<div class="ts-bars"><span class="ts-bar-a" style="background:${sw.dark}"></span><span class="ts-bar-b" style="background:${sw.secondary || sw.light}"></span></div><strong>${sw.labelTh}</strong><small>${sw.subtitleTh || ''}</small>`;
        b.addEventListener('click', () => {
          vpDraft.themeSwatch = sw.id;
          renderVpForm();
          renderVpPreview();
        });
        swWrap.appendChild(b);
      });
    }
  };

  const openVehiclePersonalizeModal = (prefillFromGac = false) => {
    const vinKey = getActiveVinKey();
    vpDraft = { ...getProfileForVin(vinKey), vin: vinKey };
    if (prefillFromGac && !vpDraft.confirmed && Array.isArray(gac.config?.vehicles) && gac.config.vehicles.length > 0) {
      const matchedVeh = gac.config.vehicles.find((v) => v.vin === vinKey) || gac.config.vehicles[0];
      const m = matchGacModelFromApi(matchedVeh.model || matchedVeh.modelName || '');
      if (m) {
        vpDraft.modelId = m.id;
        vpDraft.trimBadge = (m.defaultTrimBadges && m.defaultTrimBadges[0]) || vpDraft.trimBadge;
      }
      const cCode = matchGacColorFromApi(matchedVeh.color || '');
      if (cCode) vpDraft.colorCode = cCode;
      if (matchedVeh.plate) vpDraft.licensePlate = matchedVeh.plate;
    }
    const trimInput = document.getElementById('vp-input-trim'); if (trimInput) trimInput.value = vpDraft.trimBadge || '';
    const nickInput = document.getElementById('vp-input-nickname'); if (nickInput) nickInput.value = vpDraft.carNickname || '';
    const plateInput = document.getElementById('vp-input-plate'); if (plateInput) plateInput.value = vpDraft.licensePlate || '';
    if (provinceSelect) provinceSelect.value = vpDraft.plateProvince || 'กรุงเทพมหานคร';
    const titleEl = document.getElementById('vp-modal-title');
    if (titleEl) titleEl.textContent = vpDraft.confirmed ? 'ปรับแต่งข้อมูลรถ โลโก้ & ทะเบียน' : 'ยืนยันข้อมูลรถ GAC ของคุณ';
    renderVpForm();
    renderVpPreview();
    vpModal?.classList.remove('hidden');
  };

  window.__openVehiclePersonalizeIfUnconfirmed = () => {
    const vinKey = getActiveVinKey();
    const prof = getProfileForVin(vinKey);
    if (!prof.confirmed) openVehiclePersonalizeModal(true);
  };

  document.getElementById('btn-open-personalize-from-hub')?.addEventListener('click', () => {
    shModal?.classList.add('hidden');
    openVehiclePersonalizeModal(false);
  });
  document.getElementById('btn-close-vp-modal')?.addEventListener('click', () => vpModal?.classList.add('hidden'));
  document.getElementById('vp-btn-cancel')?.addEventListener('click', () => vpModal?.classList.add('hidden'));
  document.getElementById('vp-preview-plate')?.addEventListener('click', () => {
    vpDraft.plateMasked = !vpDraft.plateMasked;
    renderVpPreview();
  });
  document.getElementById('vp-input-trim')?.addEventListener('input', (e) => { vpDraft.trimBadge = e.target.value; renderVpPreview(); });
  document.getElementById('vp-input-nickname')?.addEventListener('input', (e) => { vpDraft.carNickname = e.target.value; renderVpPreview(); });
  document.getElementById('vp-input-plate')?.addEventListener('input', (e) => { vpDraft.licensePlate = e.target.value; renderVpPreview(); });
  provinceSelect?.addEventListener('change', (e) => { vpDraft.plateProvince = e.target.value; renderVpPreview(); });
  document.querySelectorAll('#vp-logo-style-chips [data-logo-style]').forEach((b) => {
    b.addEventListener('click', () => { vpDraft.logoStyle = b.dataset.logoStyle; renderVpForm(); renderVpPreview(); });
  });
  document.getElementById('vp-btn-save')?.addEventListener('click', () => {
    activeProfile = { ...vpDraft, confirmed: true, vin: getActiveVinKey() };
    profilesMap[activeProfile.vin] = activeProfile;
    persistProfilesMap();
    renderCockpitBranding();
    vpModal?.classList.add('hidden');
    showToast(`บันทึกข้อมูลรถ ${activeProfile.trimBadge || ''} เรียบร้อยแล้ว`);
  });

  // Periodic Auto time-based Light/Dark check
  setInterval(() => {
    if (brightnessMode === 'auto') applyThemeAndSwatch();
  }, 60000);

  renderCockpitBranding();
})();
