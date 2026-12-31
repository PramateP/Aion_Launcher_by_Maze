/**
 * Official GAC AION Thailand Vehicle & Color Catalog
 * Uses authentic transparent cutouts from GAC Thailand Official CDN (sg-www-resouce-cdn.gacgroup.com)
 * and matches modelCode / seriesCode / colorCode returned by GAC International Cloud API.
 */

export const THAI_PROVINCES = [
  'กรุงเทพมหานคร', 'นนทบุรี', 'ปทุมธานี', 'สมุทรปราการ', 'สมุทรสาคร', 'นครปฐม',
  'ชลบุรี', 'ระยอง', 'ฉะเชิงเทรา', 'พระนครศรีอยุธยา', 'เชียงใหม่', 'เชียงราย',
  'ขอนแก่น', 'นครราชสีมา', 'อุดรธานี', 'อุบลราชธานี', 'ภูเก็ต', 'สงขลา',
  'สุราษฎร์ธานี', 'ประจวบคีรีขันธ์', 'กาญจนบุรี', 'ราชบุรี', 'เพชรบุรี', 'นครสวรรค์',
  'พิษณุโลก', 'ลำปาง', 'สระบุรี', 'ลพบุรี', 'สุพรรณบุรี', 'จันทบุรี', 'ตรัง', 'กระบี่',
];

export const M3_THEME_SWATCHES = [
  { id: 'auto_model', labelTh: 'ตามรุ่นรถ (Auto)', subtitleTh: 'เลือกสไตล์ห้องโดยสารตามรุ่นรถอัตโนมัติ', dark: '#38BDF8', secondary: '#818CF8', light: '#0284C7', forcesDark: false },
  { id: 'm3_minimal', labelTh: 'M3 Minimal', subtitleTh: 'Material 3 แท้ เรียบคลีน รองรับสว่าง/มืด', dark: '#E4E4E7', secondary: '#52525B', light: '#18181B', forcesDark: false },
  { id: 'cyber_neon', labelTh: 'Cyber Neon', subtitleTh: 'หลอดนีออนฟ้า Cyan เรืองแสงคมชัด + ตารางเลเซอร์', dark: '#00F5FF', secondary: '#00B8E6', light: '#00B8E6', forcesDark: true },
  { id: 'luxury_gold', labelTh: 'Executive Gold', subtitleTh: 'ออบซิเดียนขัดเงา ขอบทองแชมเปญ 24K สองชั้น', dark: '#D4AF37', secondary: '#FDE68A', light: '#D4AF37', forcesDark: true },
  { id: 'sport_carbon', labelTh: 'RS Track Carbon', subtitleTh: 'ลายคาร์บอนไฟเบอร์ มุมตัด 45° สปอร์ตเรซซิ่ง', dark: '#FF3B1D', secondary: '#FFB800', light: '#FF3B1D', forcesDark: true },
  { id: 'aero_glass', labelTh: 'Aero Glass HUD', subtitleTh: 'กระจกฝ้าโปร่งแสง ออโรร่าโฮโลแกรม สว่าง/มืด', dark: '#38BDF8', secondary: '#818CF8', light: '#0284C7', forcesDark: false },
];

export const AION_V_COLORS = {
  VOLCANO_ORANGE: {
    code: 'VOLCANO_ORANGE',
    nameTh: 'สีส้ม Volcano Orange',
    nameEn: 'Volcano Orange',
    swatch: '#E04F26',
    aliases: ['orange', 'volcano', 'sunset', 'ส้ม', '落日橙', '橙'],
    img34: 'assets/vehicles/aion-v-orange-34.png',
    imgSide: 'assets/vehicles/aion-v-grey-side.webp',
    cssFilter34: 'none',
    cssFilterSide: 'sepia(0.82) saturate(3.4) hue-rotate(-26deg) brightness(0.95)',
  },
  ICELAND_GREY: {
    code: 'ICELAND_GREY',
    nameTh: 'สีเทา Iceland Grey',
    nameEn: 'Iceland Grey',
    swatch: '#697B94',
    aliases: ['iceland', 'grey', 'gray', 'blue', 'เทา', 'ฟ้า', '星河', '灰', '蓝'],
    img34: 'assets/vehicles/aion-v-grey-34.webp',
    imgSide: 'assets/vehicles/aion-v-grey-side.webp',
    cssFilter34: 'none',
    cssFilterSide: 'none',
  },
  SAHARA_SAND: {
    code: 'SAHARA_SAND',
    nameTh: 'สีน้ำตาลทราย Sahara Sand',
    nameEn: 'Sahara Sand',
    swatch: '#B9A793',
    aliases: ['sahara', 'sand', 'brown', 'beige', 'gold', 'น้ำตาล', 'ทราย', '旷野沙', '沙'],
    img34: 'assets/vehicles/aion-v-grey-34.webp',
    imgSide: 'assets/vehicles/aion-v-grey-side.webp',
    cssFilter34: 'sepia(0.55) hue-rotate(-8deg) saturate(0.85) brightness(1.08)',
    cssFilterSide: 'sepia(0.55) hue-rotate(-8deg) saturate(0.85) brightness(1.08)',
  },
  AURORA_SILVER: {
    code: 'AURORA_SILVER',
    nameTh: 'สีเงิน Aurora Silver',
    nameEn: 'Aurora Silver',
    swatch: '#C4CCD4',
    aliases: ['aurora', 'silver', 'holographic', 'เงิน', '全息银', '银'],
    img34: 'assets/vehicles/aion-v-grey-34.webp',
    imgSide: 'assets/vehicles/aion-v-grey-side.webp',
    cssFilter34: 'saturate(0.18) brightness(1.18) contrast(1.05)',
    cssFilterSide: 'saturate(0.18) brightness(1.18) contrast(1.05)',
  },
  ALPINE_WHITE: {
    code: 'ALPINE_WHITE',
    nameTh: 'สีขาว Alpine White',
    nameEn: 'Alpine White',
    swatch: '#F1F5F9',
    aliases: ['alpine', 'white', 'arctic', 'ขาว', '极地白', '白'],
    img34: 'assets/vehicles/aion-v-grey-34.webp',
    imgSide: 'assets/vehicles/aion-v-grey-side.webp',
    cssFilter34: 'saturate(0.08) brightness(1.36) contrast(1.08)',
    cssFilterSide: 'saturate(0.08) brightness(1.36) contrast(1.08)',
  },
  ONYX_BLACK: {
    code: 'ONYX_BLACK',
    nameTh: 'สีดำ Onyx Black',
    nameEn: 'Onyx Black',
    swatch: '#1E242B',
    aliases: ['onyx', 'black', 'shadow', 'ดำ', '夜影黑', '黑'],
    img34: 'assets/vehicles/aion-v-grey-34.webp',
    imgSide: 'assets/vehicles/aion-v-grey-side.webp',
    cssFilter34: 'saturate(0.12) brightness(0.56) contrast(1.22)',
    cssFilterSide: 'saturate(0.12) brightness(0.56) contrast(1.22)',
  },
};

export const GAC_THAILAND_MODELS = {
  AION_V_602: {
    id: 'AION_V_602',
    series: 'AION_V',
    displayName: 'AION V 602 Luxury',
    tagline: 'MAGAZINE BATTERY 2.0 • 75.3 kWh • MAX DC 180 kW',
    batteryCapacityKwh: 75.26,
    maxRangeNEDC: 602,
    maxRangeWLTP: 520,
    maxDcChargeKw: 180,
    hasSmartFridge: true,
    logoImg: 'assets/vehicles/aion-v-logo-white.png',
    defaultColor: 'VOLCANO_ORANGE',
    supportedColors: Object.keys(AION_V_COLORS),
    apiKeywords: ['aion v 602', '602 luxury', 'ay5', 'aion v', 'aion_v', 'v luxury'],
    cdnFallback34: 'https://sg-www-resouce-cdn.gacgroup.com/static/TH/tenant/operation/ncar/page/202509/1758247830910-aion-v330%C2%B0.png',
  },
  AION_V_500: {
    id: 'AION_V_500',
    series: 'AION_V',
    displayName: 'AION V 500 Premium',
    tagline: 'MAGAZINE BATTERY 2.0 • 64.5 kWh • MAX DC 150 kW',
    batteryCapacityKwh: 64.5,
    maxRangeNEDC: 500,
    maxRangeWLTP: 430,
    maxDcChargeKw: 150,
    hasSmartFridge: false,
    logoImg: 'assets/vehicles/aion-v-logo-white.png',
    defaultColor: 'ICELAND_GREY',
    supportedColors: Object.keys(AION_V_COLORS),
    apiKeywords: ['aion v 500', '500 premium', 'v 500'],
    cdnFallback34: 'https://sg-www-resouce-cdn.gacgroup.com/static/TH/tenant/operation/ncar/page/202609/1789977809203-32.webp',
  },
  AION_Y_PLUS: {
    id: 'AION_Y_PLUS',
    series: 'AION_Y',
    displayName: 'AION Y Plus 490 Premium',
    tagline: 'MAGAZINE BATTERY • 63.2 kWh • 490 KM NEDC',
    batteryCapacityKwh: 63.2,
    maxRangeNEDC: 490,
    maxRangeWLTP: 410,
    maxDcChargeKw: 80,
    hasSmartFridge: false,
    logoImg: null,
    defaultImg34: 'assets/vehicles/aion-y-plus-34.png',
    defaultImgSide: 'https://sg-www-resouce-cdn.gacgroup.com/static/TH/tenant/operation/ncar/page/202609/1789978630680-2.png',
    apiKeywords: ['aion y', 'y plus', 'ay2', '490', '410'],
  },
  AION_UT: {
    id: 'AION_UT',
    series: 'AION_UT',
    displayName: 'AION UT Hatchback',
    tagline: 'MAGAZINE BATTERY 2.0 • URBAN EV',
    batteryCapacityKwh: 60.0,
    maxRangeNEDC: 500,
    maxRangeWLTP: 420,
    maxDcChargeKw: 100,
    hasSmartFridge: false,
    logoImg: null,
    defaultImg34: 'assets/vehicles/aion-ut-34.png',
    defaultImgSide: 'https://sg-www-resouce-cdn.gacgroup.com/static/TH/tenant/operation/ncar/page/202609/1789977380853-10000.webp',
    apiKeywords: ['aion ut', 'ut'],
  },
  HYPTEC_HT: {
    id: 'HYPTEC_HT',
    series: 'HYPTEC_HT',
    brandLine: 'HYPTEC',
    shortCode: 'HT',
    displayName: 'HYPTEC HT 620 Luxury',
    baseName: 'HYPTEC HT',
    defaultTrimBadges: ['620 Gullwing', '620 Luxury'],
    defaultAccentPalette: 'luxury_gold',
    tagline: '800V ARCHITECTURE • 83.3 kWh • GULLWING SUV',
    batteryCapacityKwh: 83.3,
    maxRangeNEDC: 620,
    maxRangeWLTP: 520,
    maxDcChargeKw: 250,
    hasSmartFridge: false,
    supportedFeatures: {
      hasRemoteLock: true,
      hasClimateControl: true,
      hasTailgateControl: true,
      hasSmartFridge: false,
      hasGullwingDoors: true,
      hasSlidingDoors: false,
      hasTpms: true,
      hasChargePortControl: true,
    },
    logoImg: null,
    defaultImg34: 'assets/vehicles/hyptec-ht-34.png',
    defaultImgSide: 'https://sg-www-resouce-cdn.gacgroup.com/static/TH/tenant/operation/ncar/page/202601/1768209203169-HYPTEC_HT_Side_Moonstone_Grey.png',
    apiKeywords: ['hyptec ht', 'hyper ht', 'ht 620', 'ah8', 'gullwing'],
  },
  AION_ES: {
    id: 'AION_ES',
    series: 'AION_ES',
    brandLine: 'AION',
    shortCode: 'ES',
    displayName: 'AION ES 442 Sedan',
    baseName: 'AION ES',
    defaultTrimBadges: ['442 Sedan', 'Executive'],
    defaultAccentPalette: 'm3_minimal',
    tagline: 'EXECUTIVE SEDAN • 55.2 kWh • 442 KM NEDC',
    batteryCapacityKwh: 55.2,
    maxRangeNEDC: 442,
    maxRangeWLTP: 380,
    maxDcChargeKw: 75,
    hasSmartFridge: false,
    supportedFeatures: {
      hasRemoteLock: true,
      hasClimateControl: true,
      hasTailgateControl: true,
      hasSmartFridge: false,
      hasGullwingDoors: false,
      hasSlidingDoors: false,
      hasTpms: true,
      hasChargePortControl: true,
    },
    logoImg: null,
    defaultImg34: null,
    apiKeywords: ['aion es', 'es 442', 'es'],
  },
  HYPTEC_SSR: {
    id: 'HYPTEC_SSR',
    series: 'HYPTEC_SSR',
    brandLine: 'HYPTEC',
    shortCode: 'SSR',
    displayName: 'HYPTEC SSR Ultimate Track',
    baseName: 'HYPTEC SSR',
    defaultTrimBadges: ['Ultimate Track', 'Sprint'],
    defaultAccentPalette: 'sport_carbon',
    tagline: 'TRI-MOTOR SUPERCAR • 74.7 kWh • 1.9s 0-100',
    batteryCapacityKwh: 74.7,
    maxRangeNEDC: 506,
    maxRangeWLTP: 430,
    maxDcChargeKw: 200,
    hasSmartFridge: false,
    supportedFeatures: {
      hasRemoteLock: true,
      hasClimateControl: true,
      hasTailgateControl: false,
      hasSmartFridge: false,
      hasGullwingDoors: true,
      hasSlidingDoors: false,
      hasTpms: true,
      hasChargePortControl: true,
    },
    logoImg: null,
    defaultImg34: null,
    apiKeywords: ['hyptec ssr', 'hyper ssr', 'ssr'],
  },
  GAC_M8: {
    id: 'GAC_M8',
    series: 'GAC_M8',
    brandLine: 'GAC',
    shortCode: 'M8',
    displayName: 'GAC M8 PHEV Master',
    baseName: 'GAC M8',
    defaultTrimBadges: ['PHEV Master', 'GX Lounge'],
    defaultAccentPalette: 'luxury_gold',
    tagline: 'FLAGSHIP MPV • 25.6 kWh PHEV • FIRST CLASS',
    batteryCapacityKwh: 25.6,
    maxRangeNEDC: 1032,
    maxRangeWLTP: 900,
    maxDcChargeKw: 40,
    hasSmartFridge: false,
    supportedFeatures: {
      hasRemoteLock: true,
      hasClimateControl: true,
      hasTailgateControl: true,
      hasSmartFridge: false,
      hasGullwingDoors: false,
      hasSlidingDoors: true,
      hasTpms: true,
      hasChargePortControl: true,
    },
    logoImg: null,
    defaultImg34: null,
    apiKeywords: ['gac m8', 'trumpchi m8', 'm8 phev', 'm8'],
  },
};

export function renderGacModelLogoSvg({ modelId = 'AION_V', trimBadge = '', logoStyle = 'official_lockup' } = {}) {
  const m = GAC_THAILAND_MODELS[modelId] || GAC_THAILAND_MODELS.AION_V_602;
  const brand = m.brandLine || (m.series === 'HYPTEC_HT' ? 'HYPTEC' : m.series === 'GAC_M8' ? 'GAC' : 'AION');
  const shortCode = m.shortCode || (m.series === 'AION_Y' ? 'Y PLUS' : m.series === 'AION_UT' ? 'UT' : 'V');
  const trim = (trimBadge || (m.defaultTrimBadges && m.defaultTrimBadges[0]) || '').trim();
  const isOfficialAionV602 = (m.id === 'AION_V_602' || m.id === 'AION_V') && logoStyle === 'official_lockup' && trim.toLowerCase() === '602 luxury';
  if (isOfficialAionV602) {
    return `<img src="assets/gac-aion-v-602-luxury-logo.png?v=2.17.0" alt="GAC AION V 602 LUXURY" class="veh-brand-logo" />`;
  }
  const emblem = brand === 'GAC'
    ? `<svg viewBox="0 0 28 20" class="dyn-emblem"><ellipse cx="14" cy="10" rx="11.5" ry="7.4" fill="none" stroke="currentColor" stroke-width="2.1"/><line x1="14" y1="10" x2="24" y2="10" stroke="currentColor" stroke-width="2.1" stroke-linecap="round"/><line x1="14" y1="10" x2="14" y2="14" stroke="currentColor" stroke-width="1.9" stroke-linecap="round"/></svg>`
    : brand === 'HYPTEC'
    ? `<svg viewBox="0 0 26 20" class="dyn-emblem"><path d="M3 4 L13 17 L23 4" fill="none" stroke="var(--md-primary)" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/><line x1="8" y1="5" x2="18" y2="5" stroke="currentColor" stroke-width="1.9" stroke-linecap="round"/></svg>`
    : `<svg viewBox="0 0 26 20" class="dyn-emblem"><path d="M2.5 16.5 L13 2.5 L23.5 16.5" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"/><polygon points="13,10.2 16.2,14 13,17.8 9.8,14" fill="var(--md-primary)"/></svg>`;
  const showEmb = logoStyle !== 'minimal_badge';
  const showSep = logoStyle === 'official_lockup';
  const italic = ['AION_V_602', 'AION_V_500', 'AION_ES', 'HYPTEC_SSR'].includes(m.id);
  const trimParts = trim.split(' ');
  const stacked = logoStyle === 'official_lockup' && trimParts.length >= 2 && /^\d+$/.test(trimParts[0]);
  const trimHtml = !trim ? '' : stacked
    ? `<span class="dyn-trim-stack"><b>${trimParts[0]}</b><small>${trimParts.slice(1).join(' ').toUpperCase()}</small></span>`
    : `<span class="dyn-trim-pill">${trim}</span>`;
  return `<span class="dyn-model-logo">${showEmb ? emblem : ''}${showEmb && showSep ? '<i class="dyn-logo-sep"></i>' : ''}<span class="dyn-brand">${brand}</span><span class="dyn-code${italic ? ' italic' : ''}">${shortCode}</span>${trimHtml}</span>`;
}

export function renderModelSilhouetteSvg(modelId = 'AION_ES', colorHex = '#64748B') {
  if (modelId === 'HYPTEC_SSR') {
    return `<svg viewBox="0 0 360 150" class="silhouette-svg"><defs><linearGradient id="silBody" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="${colorHex}" stop-opacity="0.95"/><stop offset="100%" stop-color="${colorHex}" stop-opacity="0.45"/></linearGradient></defs><path d="M28 106 C50 82 108 72 158 68 C202 44 259 41 302 66 C331 75 342 90 335 108 L28 109 Z" fill="url(#silBody)" stroke="var(--md-primary)" stroke-width="2.2"/><path d="M162 69 C198 50 248 48 284 69 Z" fill="rgba(9,13,20,0.82)" stroke="var(--md-primary)" stroke-opacity="0.4"/><rect x="44" y="83" width="40" height="5" rx="2.5" fill="var(--md-primary)"/><circle cx="94" cy="110" r="20" fill="#0B0F14" stroke="#94A3B8" stroke-width="3"/><circle cx="266" cy="110" r="20" fill="#0B0F14" stroke="#94A3B8" stroke-width="3"/></svg>`;
  }
  if (modelId === 'GAC_M8') {
    return `<svg viewBox="0 0 360 150" class="silhouette-svg"><defs><linearGradient id="silBody" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="${colorHex}" stop-opacity="0.95"/><stop offset="100%" stop-color="${colorHex}" stop-opacity="0.45"/></linearGradient></defs><path d="M32 108 L40 65 C58 55 94 50 119 26 L299 24 C328 25 335 50 335 107 Z" fill="url(#silBody)" stroke="var(--md-primary)" stroke-width="2.2"/><path d="M108 53 L130 33 L310 32 L321 53 Z" fill="rgba(9,13,20,0.82)" stroke="var(--md-primary)" stroke-opacity="0.4"/><rect x="46" y="72" width="38" height="5" rx="2.5" fill="var(--md-primary)"/><circle cx="96" cy="109" r="20" fill="#0B0F14" stroke="#94A3B8" stroke-width="3"/><circle cx="268" cy="109" r="20" fill="#0B0F14" stroke="#94A3B8" stroke-width="3"/></svg>`;
  }
  return `<svg viewBox="0 0 360 150" class="silhouette-svg"><defs><linearGradient id="silBody" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="${colorHex}" stop-opacity="0.95"/><stop offset="100%" stop-color="${colorHex}" stop-opacity="0.45"/></linearGradient></defs><path d="M25 107 C43 78 97 70 133 64 C173 37 252 37 302 65 C331 73 338 88 335 107 Z" fill="url(#silBody)" stroke="var(--md-primary)" stroke-width="2.2"/><path d="M140 64 L173 44 L281 45 L295 65 Z" fill="rgba(9,13,20,0.82)" stroke="var(--md-primary)" stroke-opacity="0.4"/><rect x="42" y="81" width="40" height="5" rx="2.5" fill="var(--md-primary)"/><circle cx="94" cy="109" r="20" fill="#0B0F14" stroke="#94A3B8" stroke-width="3"/><circle cx="266" cy="109" r="20" fill="#0B0F14" stroke="#94A3B8" stroke-width="3"/></svg>`;
}

/**
 * Matches raw modelCode / seriesName / modelName returned from GAC Cloud API to our Thailand catalog
 */
export function matchGacModelFromApi(rawModelText = '', rawRangeKm = 0) {
  const norm = String(rawModelText || '').toLowerCase().trim();
  if (!norm) return null;

  // Exact keyword priority check (check specific trims like 500 vs 602 first)
  if (norm.includes('500') && norm.includes('v')) return GAC_THAILAND_MODELS.AION_V_500;
  if (norm.includes('602') && norm.includes('v')) return GAC_THAILAND_MODELS.AION_V_602;
  if (norm.includes('ssr')) return GAC_THAILAND_MODELS.HYPTEC_SSR;
  if (norm.includes('hyptec') || norm.includes('hyper')) return GAC_THAILAND_MODELS.HYPTEC_HT;
  if (norm.includes('m8')) return GAC_THAILAND_MODELS.GAC_M8;
  if (norm.includes('aion es') || norm === 'es') return GAC_THAILAND_MODELS.AION_ES;
  if (norm.includes('y plus') || norm.includes('aion y') || norm === 'ay2') return GAC_THAILAND_MODELS.AION_Y_PLUS;
  if (norm.includes('aion ut') || norm === 'ut') return GAC_THAILAND_MODELS.AION_UT;

  if (norm.includes('aion v') || norm.includes('ay5') || norm === 'v') {
    return rawRangeKm > 0 && rawRangeKm <= 510
      ? GAC_THAILAND_MODELS.AION_V_500
      : GAC_THAILAND_MODELS.AION_V_602;
  }

  for (const model of Object.values(GAC_THAILAND_MODELS)) {
    if (model.apiKeywords.some((kw) => norm.includes(kw))) {
      return model;
    }
  }
  return null;
}

/**
 * Matches raw colorName / colorCode returned from GAC Cloud API to official AION V color finishes
 */
export function matchGacColorFromApi(rawColorText = '') {
  const norm = String(rawColorText || '').toLowerCase().trim();
  if (!norm) return null;

  for (const color of Object.values(AION_V_COLORS)) {
    if (
      color.code.toLowerCase() === norm ||
      color.aliases.some((alias) => norm.includes(alias.toLowerCase()))
    ) {
      return color.code;
    }
  }
  return null;
}

/**
 * Computes the final image URL, CSS paint finish filter, and visual source label
 * Priority:
 *  1) Direct vehicleImg / sideImgUrl returned by GAC API for the user's VIN
 *  2) Matched Model + Color official GAC Thailand transparent cutout
 */
export function resolveVehicleVisual({
  modelId = 'AION_V_602',
  colorCode = 'VOLCANO_ORANGE',
  cameraAngle = '34', // '34' | 'side'
  apiImageUrl34 = '',
  apiImageUrlSide = '',
}) {
  const model = GAC_THAILAND_MODELS[modelId] || GAC_THAILAND_MODELS.AION_V_602;

  // Priority 1: Direct CDN image URL returned by GAC Cloud API for this VIN
  if (cameraAngle === 'side' && apiImageUrlSide) {
    return {
      imgSrc: apiImageUrlSide,
      cssFilter: 'none',
      sourceBadge: 'รูปตรงจาก GAC Cloud API (VIN)',
      model,
      colorObj: AION_V_COLORS[colorCode] || null,
    };
  }
  if (cameraAngle === '34' && apiImageUrl34) {
    return {
      imgSrc: apiImageUrl34,
      cssFilter: 'none',
      sourceBadge: 'รูปตรงจาก GAC Cloud API (VIN)',
      model,
      colorObj: AION_V_COLORS[colorCode] || null,
    };
  }
  if (apiImageUrl34) {
    return {
      imgSrc: apiImageUrl34,
      cssFilter: 'none',
      sourceBadge: 'รูปตรงจาก GAC Cloud API (VIN)',
      model,
      colorObj: AION_V_COLORS[colorCode] || null,
    };
  }

  // Priority 2: Official GAC Thailand Model + Exterior Color Cutout
  if (model.series === 'AION_V') {
    const cObj = AION_V_COLORS[colorCode] || AION_V_COLORS[model.defaultColor];
    const isSide = cameraAngle === 'side';
    return {
      imgSrc: isSide ? cObj.imgSide : cObj.img34,
      cssFilter: isSide ? cObj.cssFilterSide : cObj.cssFilter34,
      sourceBadge: `Official GAC Thailand • ${model.displayName} (${cObj.nameTh})`,
      model,
      colorObj: cObj,
    };
  }

  // Other GAC Thailand models (AION Y Plus, AION UT, HYPTEC HT)
  const isSide = cameraAngle === 'side';
  return {
    imgSrc: isSide ? (model.defaultImgSide || model.defaultImg34) : model.defaultImg34,
    cssFilter: 'none',
    sourceBadge: `Official GAC Thailand • ${model.displayName}`,
    model,
    colorObj: null,
  };
}
