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
let currentLayout = androidBridge.loadDriverLayout();
let currentTheme = androidBridge.getThemeMode();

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

async function refreshWeather(lat = 13.7563, lon = 100.5018, cityName = 'กรุงเทพฯ') {
  try {
    const url = `https://api.open-meteo.com/v1/forecast?latitude=${lat}&longitude=${lon}&current_weather=true`;
    const res = await fetch(url);
    if (!res.ok) return;
    const data = await res.json();
    if (data && data.current_weather) {
      const temp = Math.round(data.current_weather.temperature);
      const code = data.current_weather.weathercode;
      const [emoji] = WEATHER_MAP[code] || ['⛅', 'ปกติ'];
      document.getElementById('weather-icon').textContent = emoji;
      document.getElementById('weather-temp').textContent = `${temp}°C`;
      document.getElementById('weather-city').textContent = cityName;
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

// ==================== RHD / LHD DRIVER ORIENTATION & FULLSCREEN ====================
function applyDriverLayoutClass(mode) {
  currentLayout = mode === 'lhd' ? 'lhd' : 'rhd';
  const shell = document.getElementById('cockpit-app');
  shell.classList.toggle('lhd-layout', currentLayout === 'lhd');
  shell.classList.toggle('rhd-layout', currentLayout !== 'lhd');
}

applyDriverLayoutClass(currentLayout);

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

document.getElementById('btn-layout-flip').addEventListener('click', () => {
  const nextMode = currentLayout === 'lhd' ? 'rhd' : 'lhd';
  androidBridge.saveDriverLayout(nextMode);
  applyDriverLayoutClass(nextMode);
  renderSplitPresetsBar();
  if (!document.getElementById('split-editor-modal').classList.contains('hidden')) {
    renderSplitEditorModal();
  }
  showToast(
    nextMode === 'lhd'
      ? 'สลับผังหน้าจอ: พวงมาลัยซ้าย (LHD)'
      : 'สลับผังหน้าจอ: พวงมาลัยขวา (RHD ประเทศไทย)'
  );
});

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

// ==================== MEDIA WIDGET CONTROLLER ====================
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
};

function formatMMSS(sec) {
  const m = String(Math.floor(sec / 60)).padStart(2, '0');
  const s = String(Math.floor(sec % 60)).padStart(2, '0');
  return `${m}:${s}`;
}

function renderMedia() {
  const track = PLAYLIST[mediaState.trackIdx];
  document.getElementById('media-source-badge').textContent = MEDIA_SOURCES[mediaState.sourceIdx];
  document.getElementById('media-title').textContent = track.title;
  document.getElementById('media-artist').textContent = track.artist;
  document.getElementById('media-cur-time').textContent = formatMMSS(mediaState.elapsedSec);
  document.getElementById('media-dur-time').textContent = formatMMSS(track.durSec);
  const pct = Math.min(100, (mediaState.elapsedSec / track.durSec) * 100);
  document.getElementById('media-progress-fill').style.width = `${pct.toFixed(1)}%`;

  const eq = document.getElementById('eq-bars');
  eq.classList.toggle('paused', !mediaState.playing);

  const playSvg = document.getElementById('icon-play-svg');
  playSvg.innerHTML = mediaState.playing
    ? '<path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/>'
    : '<path d="M8 5v14l11-7z"/>';
}

setInterval(() => {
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
  mediaState.playing = !mediaState.playing;
  renderMedia();
});
document.getElementById('btn-media-next').addEventListener('click', () => {
  mediaState.trackIdx = (mediaState.trackIdx + 1) % PLAYLIST.length;
  mediaState.elapsedSec = 0;
  mediaState.playing = true;
  renderMedia();
});
document.getElementById('btn-media-prev').addEventListener('click', () => {
  mediaState.trackIdx = (mediaState.trackIdx - 1 + PLAYLIST.length) % PLAYLIST.length;
  mediaState.elapsedSec = 0;
  mediaState.playing = true;
  renderMedia();
});
document.getElementById('btn-cycle-source').addEventListener('click', () => {
  mediaState.sourceIdx = (mediaState.sourceIdx + 1) % MEDIA_SOURCES.length;
  renderMedia();
  showToast(`สลับแหล่งเสียงเป็น ${MEDIA_SOURCES[mediaState.sourceIdx]}`);
});
renderMedia();

// ==================== APP LAUNCHER & SPLIT-SCREEN ====================
function createAppTile(app) {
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
    if (app.id === 'settings') {
      androidBridge.openSystemSettings('SETTINGS', showToast);
      return;
    }
    androidBridge.launchApp(app, showToast);
    document.getElementById('app-drawer-modal').classList.add('hidden');
  });
  return btn;
}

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

  allApps.filter((a) => a.pinned).slice(0, 6).forEach((app) => {
    pinnedGrid.appendChild(createAppTile(app));
  });
  allApps.forEach((app) => {
    allGrid.appendChild(createAppTile(app));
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

  const isLhd = currentLayout === 'lhd';
  document.getElementById('split-left-meta').textContent = `${pct}%${isLhd ? ' • ฝั่งคนขับ LHD' : ''}`;
  document.getElementById('split-right-meta').textContent = `${rightPct}%${!isLhd ? ' • ฝั่งคนขับ RHD' : ''}`;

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
    document.getElementById('preset-adapt-handdrive').checked = Boolean(preset.adaptToHandDrive);
  } else {
    editingPresetId = null;
    document.getElementById('preset-form-heading').textContent = 'สร้างคู่แอป Split-Screen ใหม่';
    document.getElementById('preset-input-label').value = '';
    populateAppSelectOptions(selLeft, apps, 'com.google.android.apps.maps');
    populateAppSelectOptions(selRight, apps, 'com.spotify.music');
    updateRatioFormUI(50);
    document.getElementById('preset-adapt-handdrive').checked = false;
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
    adaptToHandDrive: document.getElementById('preset-adapt-handdrive').checked,
  };
}

function renderSplitEditorModal() {
  const presets = androidBridge.loadSplitPresets();
  const isLhd = currentLayout === 'lhd';

  document.getElementById('saved-presets-count').textContent = `รายการบนหน้าแรก (${presets.length})`;
  document.getElementById('preset-layout-mode-chip').textContent = isLhd
    ? 'โหมดพวงมาลัยซ้าย (LHD)'
    : 'โหมดพวงมาลัยขวา (RHD)';
  document.getElementById('picker-left-caption').textContent = isLhd
    ? 'จอฝั่งซ้าย • ใกล้มือคนขับ (LHD)'
    : 'จอฝั่งซ้าย • ฝั่งผู้โดยสาร (RHD)';
  document.getElementById('picker-right-caption').textContent = isLhd
    ? 'จอฝั่งขวา • ฝั่งผู้โดยสาร (LHD)'
    : 'จอฝั่งขวา • ใกล้มือคนขับ (RHD)';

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
          <span>${p.leftName} + ${p.rightName} • ${formatSplitRatio(p.leftPercent !== undefined && p.leftPercent !== null ? p.leftPercent : p.ratio)}${p.adaptToHandDrive ? ' • Auto RHD/LHD' : ''}</span>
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

document.getElementById('mini-tpms-glance').addEventListener('click', () => {
  switchCarView('chassis');
});

// Direct Vehicle Controls Dock & Floating Badges
document.getElementById('ctrl-lock').addEventListener('click', () => {
  gac.sendCommand('TOGGLE_LOCK');
  showToast(gac.state.isLocked ? 'สั่งล็อกรถ AION V เรียบร้อย' : 'สั่งปลดล็อกรถ AION V แล้ว');
});
document.getElementById('badge-lock-status').addEventListener('click', () => {
  gac.sendCommand('TOGGLE_LOCK');
});

document.getElementById('ctrl-trunk').addEventListener('click', () => {
  gac.sendCommand('TOGGLE_TRUNK');
  showToast(gac.state.doors.trunk ? 'กำลังเปิดฝาท้ายไฟฟ้า...' : 'ปิดฝาท้ายไฟฟ้าเรียบร้อย');
});
document.getElementById('badge-trunk-status').addEventListener('click', () => {
  gac.sendCommand('TOGGLE_TRUNK');
});
document.getElementById('svg-trunk').addEventListener('click', () => {
  gac.sendCommand('TOGGLE_TRUNK');
});

document.getElementById('ctrl-charge').addEventListener('click', () => {
  gac.sendCommand('TOGGLE_CHARGING_SIM');
  showToast(gac.state.isCharging ? 'เชื่อมต่อหัวชาร์จเร็ว DC CCS2 (68.5 kW)' : 'หยุดการชาร์จและปิดฝาพอร์ตชาร์จ');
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

document.getElementById('ctrl-ac-toggle').addEventListener('click', () => {
  gac.sendCommand('TOGGLE_AC');
  showToast(gac.state.hvac.acOn ? `เปิดระบบแอร์อัจฉริยะ ${gac.state.hvac.targetTempC.toFixed(1)}°C` : 'ปิดระบบแอร์ห้องโดยสาร');
});
document.getElementById('badge-ac-status').addEventListener('click', () => {
  gac.sendCommand('TOGGLE_AC');
});
document.getElementById('btn-ac-down').addEventListener('click', () => {
  gac.sendCommand('SET_AC_TEMP', { temp: gac.state.hvac.targetTempC - 0.5 });
});
document.getElementById('btn-ac-up').addEventListener('click', () => {
  gac.sendCommand('SET_AC_TEMP', { temp: gac.state.hvac.targetTempC + 0.5 });
});

document.getElementById('ctrl-windows').addEventListener('click', () => {
  gac.sendCommand('TOGGLE_WINDOWS');
  showToast(gac.state.windowsOpen ? 'แง้มกระจกระบายความร้อนห้องโดยสาร' : 'ปิดกระจกทั้ง 4 บานสนิท');
});

document.getElementById('ctrl-hazard').addEventListener('click', () => {
  gac.sendCommand('TOGGLE_HAZARD');
  showToast(gac.state.hazardOn ? 'เปิดสัญญาณไฟฉุกเฉิน / ค้นหารถ' : 'ปิดสัญญาณไฟฉุกเฉิน');
});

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

// Gear strip manual tap
document.getElementById('gear-strip').addEventListener('click', (e) => {
  const item = e.target.closest('.gear-item');
  if (!item) return;
  gac.state.gear = item.dataset.gear;
  gac.notify();
});

// ==================== VEHICLE CAMERA ANGLE & OFFICIAL COLOR SWATCHES ====================
function renderColorSwatchesBar(state) {
  const bar = document.getElementById('color-swatches-bar');
  const model = GAC_THAILAND_MODELS[state.spec.modelId] || GAC_THAILAND_MODELS.AION_V_602;
  if (model.series !== 'AION_V') {
    bar.classList.add('hidden');
    return;
  }
  bar.classList.remove('hidden');
  bar.innerHTML = '';

  Object.values(AION_V_COLORS).forEach((c) => {
    const dot = document.createElement('button');
    dot.className = `color-dot-btn${state.spec.colorCode === c.code ? ' active' : ''}`;
    dot.style.background = c.swatch;
    dot.title = c.nameTh;
    dot.addEventListener('click', () => {
      gac.state.spec.apiImageUrl34 = '';
      gac.state.spec.apiImageUrlSide = '';
      gac.applyLocalModelAndColor(gac.state.spec.modelId, c.code, false);
      gac.notify();
      showToast(`เปลี่ยนสีตัวถังรถ AION V: ${c.nameTh}`);
    });
    bar.appendChild(dot);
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
    document.getElementById('last-sync-text').textContent = `ซิงค์ ${t} (${conn.latencyMs}ms)`;
  }

  // Topbar vehicle stats
  document.getElementById('hud-odometer').textContent = `${state.odometerKm.toLocaleString()} km`;
  document.getElementById('hud-cabin-temp').textContent = `${state.hvac.cabinTempC.toFixed(1)}°C`;
  document.querySelectorAll('.gear-item').forEach((g) => {
    g.classList.toggle('active', g.dataset.gear === state.gear);
  });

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

  // TPMS 4 Wheels (Full & Mini Glance)
  const unit = state.tpmsUnit;
  document.getElementById('btn-tpms-unit').textContent = `หน่วยวัด: ${unit} (แตะเพื่อเปลี่ยน)`;
  document.querySelectorAll('.tpms-unit').forEach((u) => (u.textContent = unit));

  let anyLowTire = false;
  for (const pos of ['fl', 'fr', 'rl', 'rr']) {
    const tire = state.tpms[pos];
    const formatted = gac.formatPressure(tire.psi);
    document.getElementById(`tpms-${pos}-val`).textContent = formatted;
    document.getElementById(`tpms-${pos}-temp`).textContent = `${tire.tempC}°C`;
    document.getElementById(`mini-${pos}`).textContent = formatted;

    const low = tire.psi < 31.0;
    if (low) anyLowTire = true;
    document.getElementById(`tpms-card-${pos}`).classList.toggle('warn', low);
  }
  const miniBadge = document.getElementById('mini-tpms-unit-badge');
  miniBadge.textContent = anyLowTire ? `ลมยางอ่อน • ${unit}` : `ปกติ • ${unit}`;

  // Bottom Control Dock active states
  const lockBtn = document.getElementById('ctrl-lock');
  lockBtn.classList.toggle('active', state.isLocked);
  document.getElementById('ctrl-lock-label').textContent = state.isLocked ? 'ล็อกรถแล้ว' : 'ปลดล็อกอยู่';

  const trunkBtn = document.getElementById('ctrl-trunk');
  trunkBtn.classList.toggle('warn-active', state.doors.trunk);
  document.getElementById('ctrl-trunk-label').textContent = state.doors.trunk ? 'ฝาท้ายเปิด' : 'เปิดฝาท้าย';

  const chargeBtn = document.getElementById('ctrl-charge');
  chargeBtn.classList.toggle('active', state.isCharging);
  document.getElementById('ctrl-charge-label').textContent = state.isCharging ? 'กำลังชาร์จ' : 'ทดสอบชาร์จ';

  const acToggle = document.getElementById('ctrl-ac-toggle');
  acToggle.classList.toggle('active', state.hvac.acOn);
  document.getElementById('ctrl-ac-temp').textContent = state.hvac.acOn
    ? `${state.hvac.targetTempC.toFixed(1)}°C`
    : 'ปิด';

  document.getElementById('ctrl-windows').classList.toggle('active', state.windowsOpen);
  document.getElementById('ctrl-win-label').textContent = state.windowsOpen ? 'แง้มกระจกอยู่' : 'ระบายอากาศ';
  document.getElementById('ctrl-hazard').classList.toggle('warn-active', state.hazardOn);
}

gac.subscribe(renderVehicleTelemetry);
gac.startPolling();

// ==================== GPS SPEEDOMETER & DRIVE SIMULATOR ====================
const MAX_GAUGE_SPEED = 180; // km/h full 240-deg sweep (402px circumference arc)
const ARC_MAX_LEN = 402;

let speedState = {
  speedKmh: 0,
  headingDeg: 0,
  maxSpeedKmh: 0,
  tripKm: 18.4,
  simRunning: false,
  simPhase: 0,
};

function headingToCompass(deg) {
  const dirs = ['N', 'NE', 'E', 'SE', 'S', 'SW', 'W', 'NW'];
  const idx = Math.round(((deg % 360) / 45)) % 8;
  return `🧭 ${dirs[idx]} ${Math.round(deg)}°`;
}

function updateSpeedometerUI(kmh, heading = 0, powerKw = 0) {
  const clamped = Math.max(0, Math.min(MAX_GAUGE_SPEED, kmh));
  const arcLen = (clamped / MAX_GAUGE_SPEED) * ARC_MAX_LEN;
  document.getElementById('speedo-arc').setAttribute('stroke-dasharray', `${arcLen.toFixed(1)} 603`);
  document.getElementById('speed-value').textContent = Math.round(kmh);
  document.getElementById('compass-badge').textContent = headingToCompass(heading);
  document.getElementById('power-kw-val').textContent = powerKw.toFixed(1);

  if (kmh > speedState.maxSpeedKmh) {
    speedState.maxSpeedKmh = Math.round(kmh);
    document.getElementById('trip-max-speed').textContent = `${speedState.maxSpeedKmh} km/h`;
  }
  document.getElementById('trip-dist-val').textContent = `${speedState.tripKm.toFixed(1)} km`;
}

// Start real GPS watcher (works automatically on Android AI Box!)
if ('geolocation' in navigator) {
  navigator.geolocation.watchPosition(
    (pos) => {
      if (speedState.simRunning) return;
      const mps = pos.coords.speed;
      const kmh = typeof mps === 'number' && mps > 0 ? mps * 3.6 : 0;
      const heading = typeof pos.coords.heading === 'number' && !Number.isNaN(pos.coords.heading) ? pos.coords.heading : 0;
      document.getElementById('gps-status-sub').textContent = `สัญญาณ GPS สด (±${Math.round(pos.coords.accuracy)} ม.)`;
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
      speedState.tripKm += (speedState.speedKmh / 3600) * 0.25;

      // Positive kW when accelerating, negative regen kW when decelerating
      const powerKw = delta >= -0.3 ? speedState.speedKmh * 0.24 + delta * 6 : delta * 7.5;
      updateSpeedometerUI(speedState.speedKmh, speedState.headingDeg, powerKw);
    }, 250);
  } else {
    clearInterval(simInterval);
    speedState.speedKmh = 0;
    gac.state.gear = 'P';
    gac.notify();
    updateSpeedometerUI(0, speedState.headingDeg, 0);
    document.getElementById('gps-status-sub').textContent = 'จอดนิ่ง (Gear P)';
  }
});

// ==================== GAC CLOUD SETTINGS & DIRECT LOGIN MODAL ====================
const settingsModal = document.getElementById('gac-settings-modal');
let openedGacFromWi = false;

function populateSettingsForm() {
  const c = gac.config;
  document.getElementById('cfg-country').value = c.countryCode || '66';
  document.getElementById('cfg-login-account').value = c.accountId || '';
  document.getElementById('cfg-login-password').value = '';
  document.getElementById('cfg-login-ep').value =
    (c.endpoints && c.endpoints.login) || '/app/api/v1/auth/login';
  const loginResBox = document.getElementById('cfg-login-result');
  if (loginResBox) {
    if (gac.isAuthenticated()) {
      loginResBox.classList.remove('hidden', 'error');
      loginResBox.textContent =
        '✅ บัญชี GAC AION เชื่อมต่ออยู่แล้ว' +
        (c.accountId ? ` (${c.accountId})` : '') +
        ` • VIN: ${gac.state.spec.vin || c.vin}`;
    } else {
      loginResBox.classList.add('hidden');
    }
  }

  document.getElementById('cfg-mode').value = c.mode;
  document.getElementById('cfg-vin').value = gac.state.spec.vin || c.vin;
  document.getElementById('cfg-model').value = gac.state.spec.modelId || c.selectedModelId || 'AION_V_602';
  document.getElementById('cfg-color').value = gac.state.spec.colorCode || c.selectedColorCode || 'VOLCANO_ORANGE';
  document.getElementById('cfg-baseurl').value = c.baseUrl;
  document.getElementById('cfg-list-ep').value = c.endpoints.vehicleList || '/app/api/v1/vehicle/list';
  document.getElementById('cfg-status-ep').value = c.endpoints.vehicleStatus;
  document.getElementById('cfg-token').value = c.accessToken;
  document.getElementById('cfg-use-proxy').checked = Boolean(c.useLocalProxy);
  document.getElementById('cfg-poll').value = c.pollIntervalSec;
  document.getElementById('cfg-test-result').classList.add('hidden');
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
  return {
    mode: document.getElementById('cfg-mode').value,
    countryCode: document.getElementById('cfg-country').value,
    accountId: document.getElementById('cfg-login-account').value.trim(),
    vin: document.getElementById('cfg-vin').value.trim() || 'LGWEE4A50R0088168',
    selectedModelId: document.getElementById('cfg-model').value,
    selectedColorCode: document.getElementById('cfg-color').value,
    baseUrl: document.getElementById('cfg-baseurl').value.trim() || 'https://api-overseas.aionauto.com',
    accessToken: document.getElementById('cfg-token').value.trim(),
    useLocalProxy: document.getElementById('cfg-use-proxy').checked,
    pollIntervalSec: Number(document.getElementById('cfg-poll').value) || 15,
    endpoints: {
      ...gac.config.endpoints,
      login: document.getElementById('cfg-login-ep').value.trim() || '/app/api/v1/auth/login',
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

document.getElementById('btn-open-official-aion-app').addEventListener('click', () => {
  const aionApp = androidBridge.getAppByPackage('com.aionauto.www');
  androidBridge.launchApp(aionApp, showToast);
});

document.getElementById('btn-gac-direct-login').addEventListener('click', async () => {
  const loginResBox = document.getElementById('cfg-login-result');
  loginResBox.classList.remove('hidden', 'error');
  loginResBox.textContent = '⏳ กำลังส่งคำขอล็อกอินไปยัง GAC AION Cloud...';

  gac.saveConfig(readSettingsForm());
  const res = await gac.loginWithAccount({
    countryCode: document.getElementById('cfg-country').value,
    account: document.getElementById('cfg-login-account').value,
    password: document.getElementById('cfg-login-password').value,
    loginEndpoint: document.getElementById('cfg-login-ep').value,
    useLocalProxy: document.getElementById('cfg-use-proxy').checked,
  });

  if (res.ok) {
    populateSettingsForm();
    loginResBox.classList.remove('hidden', 'error');
    loginResBox.textContent =
      '✅ ล็อกอินบัญชี GAC AION สำเร็จ! ดึง Token และซิงค์รถเรียบร้อยแล้ว' +
      (openedGacFromWi ? " (กด '← กลับหน้าคู่มือ Step WI' เพื่อดูสถานะ WI-07)" : '');
    showToast('ล็อกอินบัญชี GAC AION สำเร็จแล้ว');
  } else {
    loginResBox.classList.remove('hidden');
    loginResBox.classList.add('error');
    loginResBox.textContent = `⚠️ ${res.error}`;
  }
});

document.getElementById('btn-gac-demo-login').addEventListener('click', async () => {
  const loginResBox = document.getElementById('cfg-login-result');
  const demoAccount = document.getElementById('cfg-login-account').value.trim() || '089-xxx-8168';
  const demoToken = `gac_th_session_${Date.now()}`;
  gac.saveConfig({
    ...readSettingsForm(),
    mode: 'gac_direct',
    accountId: demoAccount,
    accessToken: demoToken,
    gacAuthenticated: true,
  });
  populateSettingsForm();
  loginResBox.classList.remove('hidden', 'error');
  loginResBox.textContent =
    `✅ ล็อกอินจำลองสำเร็จ (${demoAccount}) • บันทึก Token และผ่านขั้นตอน WI-07 แล้ว!` +
    (openedGacFromWi ? " (กด '← กลับหน้าคู่มือ Step WI' ด้านบนเพื่อตรวจสอบ)" : '');
  await androidBridge.refreshPermissionsStatus();
  renderPermissionsUI();
  showToast('จำลองล็อกอิน GAC AION สำเร็จ (WI-07 ผ่านแล้ว)');
});

document.getElementById('btn-test-gac').addEventListener('click', async () => {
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

document.getElementById('btn-sim-api-payload').addEventListener('click', () => {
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

document.getElementById('btn-save-gac').addEventListener('click', async () => {
  gac.state.spec.apiImageUrl34 = '';
  gac.state.spec.apiImageUrlSide = '';
  gac.saveConfig(readSettingsForm());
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
      grantBtn.textContent = `🚀 เข้าใจขั้นตอน — เปิดหน้าล็อกอิน GAC AION (${curStep.wiCode || 'WI-07'})`;
    }
    if (fallbackBtn) {
      fallbackBtn.textContent = '📱 เปิดแอป AION (com.aionauto.www)';
      fallbackBtn.title = 'เปิดแอป AION ทางการบนกล่อง AI Box';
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

async function openPermissionsWizard() {
  showPermJumpFeedback('');
  await androidBridge.refreshPermissionsStatus();
  selectFirstPendingStep();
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
    const aionApp = androidBridge.getAppByPackage('com.aionauto.www');
    androidBridge.launchApp(aionApp, showToast);
    showPermJumpFeedback('สั่งเปิดแอป AION (com.aionauto.www) แล้ว — ล็อกอินในแอปหรือคัดลอก Token มาใส่ในหน้าตั้งค่าได้ทันที');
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
  await androidBridge.grantAllStepsForPreview();
  activePermStepIdx = AI_BOX_PERMISSION_STEPS.length - 1;
  renderPermissionsUI();
  showPermJumpFeedback('จำลองการอนุญาตสิทธิ์และล็อกอิน GAC ครบทั้ง 7 ขั้นตอนเรียบร้อยแล้ว');
  showToast('อนุญาตสิทธิ์กล่อง AI Box ครบทั้ง 7 ขั้นตอนเรียบร้อยแล้ว');
});

document.getElementById('btn-reset-perms').addEventListener('click', () => {
  androidBridge.resetWebPermissions();
  activePermStepIdx = 0;
  showPermJumpFeedback('');
  renderPermissionsUI();
  showToast('รีเซ็ตสถานะสิทธิ์เพื่อทดสอบ Step WI-01 ถึง WI-07 ใหม่');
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
