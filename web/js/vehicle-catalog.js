/**
 * Official GAC AION Thailand Vehicle & Color Catalog
 * Uses authentic transparent cutouts from GAC Thailand Official CDN (sg-www-resouce-cdn.gacgroup.com)
 * and matches modelCode / seriesCode / colorCode returned by GAC International Cloud API.
 */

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
    brandLine: 'AION',
    series: 'AION_V',
    displayName: 'AION V 602 Luxury',
    defaultTrimBadges: ['602 Luxury', '500 Premium'],
    defaultTrimText: '602 Luxury',
    defaultAccentPalette: '#38BDF8',
    supportedFeatures: { remoteClimate: true, charging: true, smartFridge: true, tpms: true, doors: true, trunk: true },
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
    brandLine: 'AION',
    series: 'AION_V',
    displayName: 'AION V 500 Premium',
    defaultTrimBadges: ['500 Premium', '602 Luxury'],
    defaultTrimText: '500 Premium',
    defaultAccentPalette: '#38BDF8',
    supportedFeatures: { remoteClimate: true, charging: true, smartFridge: false, tpms: true, doors: true, trunk: true },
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
    brandLine: 'AION',
    series: 'AION_Y',
    displayName: 'AION Y Plus 490 Premium',
    defaultTrimBadges: ['490 Premium', '410 Premium'],
    defaultTrimText: '490 Premium',
    defaultAccentPalette: '#38BDF8',
    supportedFeatures: { remoteClimate: true, charging: true, smartFridge: false, tpms: true, doors: true, trunk: true },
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
    brandLine: 'AION',
    series: 'AION_UT',
    displayName: 'AION UT Hatchback',
    defaultTrimBadges: ['Premium', 'Standard'],
    defaultTrimText: 'Premium',
    defaultAccentPalette: '#38BDF8',
    supportedFeatures: { remoteClimate: true, charging: true, smartFridge: false, tpms: true, doors: true, trunk: true },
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
    brandLine: 'HYPTEC',
    series: 'HYPTEC_HT',
    displayName: 'HYPTEC HT 620 Luxury',
    defaultTrimBadges: ['620 Luxury', 'Gullwing'],
    defaultTrimText: '620 Luxury',
    defaultAccentPalette: '#D4AF37',
    supportedFeatures: { remoteClimate: true, charging: true, smartFridge: false, tpms: true, doors: true, trunk: true },
    tagline: '800V ARCHITECTURE • 83.3 kWh • GULLWING SUV',
    batteryCapacityKwh: 83.3,
    maxRangeNEDC: 620,
    maxRangeWLTP: 520,
    maxDcChargeKw: 250,
    hasSmartFridge: false,
    logoImg: null,
    defaultImg34: 'assets/vehicles/hyptec-ht-34.png',
    defaultImgSide: 'https://sg-www-resouce-cdn.gacgroup.com/static/TH/tenant/operation/ncar/page/202601/1768209203169-HYPTEC_HT_Side_Moonstone_Grey.png',
    apiKeywords: ['hyptec', 'hyper ht', 'ht 620', 'ah8'],
  },
  AION_ES: {
    id: 'AION_ES',
    brandLine: 'AION',
    series: 'AION_ES',
    displayName: 'AION ES',
    defaultTrimBadges: ['Standard', 'Premium'],
    defaultTrimText: 'Standard',
    defaultAccentPalette: '#38BDF8',
    supportedFeatures: { remoteClimate: true, charging: true, smartFridge: false, tpms: true, doors: true, trunk: true },
    batteryCapacityKwh: 55.0,
    maxRangeNEDC: 442,
    maxRangeWLTP: 350,
    maxDcChargeKw: 60,
    hasSmartFridge: false,
    logoImg: null,
    defaultImg34: createFallbackVehicleImage('AION ES'),
    defaultImgSide: createFallbackVehicleImage('AION ES'),
    apiKeywords: ['aion es', 'es'],
  },
  HYPTEC_SSR: {
    id: 'HYPTEC_SSR',
    brandLine: 'HYPTEC',
    series: 'HYPTEC_SSR',
    displayName: 'HYPTEC SSR',
    defaultTrimBadges: ['Ultimate', 'Gullwing'],
    defaultTrimText: 'Ultimate',
    defaultAccentPalette: '#D4AF37',
    supportedFeatures: { remoteClimate: true, charging: true, smartFridge: false, tpms: true, doors: true, trunk: false },
    batteryCapacityKwh: 74.7,
    maxRangeNEDC: 506,
    maxRangeWLTP: 400,
    maxDcChargeKw: 180,
    hasSmartFridge: false,
    logoImg: null,
    defaultImg34: createFallbackVehicleImage('HYPTEC SSR'),
    defaultImgSide: createFallbackVehicleImage('HYPTEC SSR'),
    apiKeywords: ['hyptec ssr', 'ssr'],
  },
  GAC_M8: {
    id: 'GAC_M8',
    brandLine: 'GAC',
    series: 'GAC_M8',
    displayName: 'GAC M8',
    defaultTrimBadges: ['Luxury', 'Premium'],
    defaultTrimText: 'Luxury',
    defaultAccentPalette: '#94A3B8',
    supportedFeatures: { remoteClimate: true, charging: false, smartFridge: false, tpms: true, doors: true, trunk: true },
    batteryCapacityKwh: 0,
    maxRangeNEDC: 0,
    maxRangeWLTP: 0,
    maxDcChargeKw: 0,
    hasSmartFridge: false,
    logoImg: null,
    defaultImg34: createFallbackVehicleImage('GAC M8'),
    defaultImgSide: createFallbackVehicleImage('GAC M8'),
    apiKeywords: ['gac m8', 'gn8', 'm8'],
  },
};

function createFallbackVehicleImage(label) {
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 720 320">
    <defs><linearGradient id="body" x2="0" y2="1"><stop stop-color="#dbe4ec"/><stop offset="1" stop-color="#718096"/></linearGradient></defs>
    <ellipse cx="360" cy="258" rx="260" ry="24" fill="#111827" opacity=".16"/>
    <path d="M111 216l35-68q13-24 42-31l88-21q27-7 54-7h124q36 0 62 22l57 47 63 20q22 7 28 29l4 28H99z" fill="url(#body)" stroke="#65758b" stroke-width="5" stroke-linejoin="round"/>
    <path d="M219 143l73-22q20-6 42-6h117q23 0 40 14l43 37H190z" fill="#334155" opacity=".86"/>
    <circle cx="220" cy="235" r="38" fill="#17202b"/><circle cx="220" cy="235" r="17" fill="#a8b4c3"/>
    <circle cx="520" cy="235" r="38" fill="#17202b"/><circle cx="520" cy="235" r="17" fill="#a8b4c3"/>
    <text x="360" y="292" text-anchor="middle" fill="#475569" font-family="Arial,sans-serif" font-size="18" font-weight="700">${label}</text>
  </svg>`;
  return `data:image/svg+xml,${encodeURIComponent(svg)}`;
}

export function createVehicleWordmark(model) {
  const safeBrand = String(model.brandLine || 'GAC').replace(/[<>&"']/g, '');
  const safeName = String(model.displayName || 'GAC').replace(/[<>&"']/g, '');
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 720 100">
    <circle cx="42" cy="50" r="33" fill="none" stroke="#94a3b8" stroke-width="3"/>
    <text x="42" y="62" text-anchor="middle" fill="#94a3b8" font-family="Arial,sans-serif" font-size="34" font-weight="700">${safeBrand.slice(0, 1)}</text>
    <text x="94" y="43" fill="#94a3b8" font-family="Arial,sans-serif" font-size="18" font-weight="700" letter-spacing="3">${safeBrand}</text>
    <text x="94" y="73" fill="#94a3b8" font-family="Arial,sans-serif" font-size="26" font-weight="700">${safeName}</text>
  </svg>`;
  return `data:image/svg+xml,${encodeURIComponent(svg)}`;
}

/**
 * Matches raw modelCode / seriesName / modelName returned from GAC Cloud API to our Thailand catalog
 */
export function matchGacModelFromApi(rawModelText = '', rawRangeKm = 0) {
  const norm = String(rawModelText || '').toLowerCase().trim();
  if (!norm) return null;

  // Exact keyword priority check (check specific trims like 500 vs 602 first)
  if (norm.includes('ssr')) return GAC_THAILAND_MODELS.HYPTEC_SSR;
  if (norm.includes('m8') || norm.includes('gn8')) return GAC_THAILAND_MODELS.GAC_M8;
  if (norm.includes('aion es')) return GAC_THAILAND_MODELS.AION_ES;
  if (norm.includes('500') && norm.includes('v')) return GAC_THAILAND_MODELS.AION_V_500;
  if (norm.includes('602') && norm.includes('v')) return GAC_THAILAND_MODELS.AION_V_602;
  if (norm.includes('hyptec') || norm.includes('hyper')) return GAC_THAILAND_MODELS.HYPTEC_HT;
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
