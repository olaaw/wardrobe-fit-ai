(() => {
  'use strict';

  // =========================================================================
  // 1. Domain Enums & Constants (1:1 port of com.olaaw.wardrobefit.model)
  // =========================================================================

  const STANDARD_SIZE_LIST = [
    { name: 'XS', rank: 1, euSize: 34 },
    { name: 'S', rank: 2, euSize: 36 },
    { name: 'M', rank: 3, euSize: 38 },
    { name: 'L', rank: 4, euSize: 40 },
    { name: 'XL', rank: 5, euSize: 42 },
    { name: 'XXL', rank: 6, euSize: 44 }
  ];

  const STANDARD_SIZES = Object.fromEntries(STANDARD_SIZE_LIST.map(s => [s.name, s]));

  function getSize(name) {
    return STANDARD_SIZES[String(name || '').trim().toUpperCase()] || STANDARD_SIZES.M;
  }

  function sizeDisplayLabel(sizeName, genderMode = 'WOMEN') {
    const s = typeof sizeName === 'string' ? getSize(sizeName) : sizeName;
    if (!s) return String(sizeName || '');
    const eu = genderMode === 'MEN' ? s.euSize + 10 : s.euSize;
    return `${s.name} (${eu})`;
  }

  function sizeFromRank(rank) {
    const idx = Math.max(0, Math.min(STANDARD_SIZE_LIST.length - 1, rank - 1));
    return STANDARD_SIZE_LIST[idx];
  }

  function shiftSize(sizeObj, steps) {
    const curIdx = STANDARD_SIZE_LIST.findIndex(s => s.name === sizeObj.name);
    const idx = Math.max(0, Math.min(STANDARD_SIZE_LIST.length - 1, curIdx + steps));
    return STANDARD_SIZE_LIST[idx];
  }

  const BODY_ZONE = {
    UPPER: 'UPPER',
    LOWER: 'LOWER',
    FULL_BODY: 'FULL_BODY'
  };

  const GARMENT_CATEGORIES = {
    DRESS: { bodyZone: BODY_ZONE.FULL_BODY },
    TOP: { bodyZone: BODY_ZONE.UPPER },
    BLOUSE: { bodyZone: BODY_ZONE.UPPER },
    SHIRT: { bodyZone: BODY_ZONE.UPPER },
    BLAZER: { bodyZone: BODY_ZONE.UPPER },
    TROUSERS: { bodyZone: BODY_ZONE.LOWER },
    SKIRT: { bodyZone: BODY_ZONE.LOWER },
    COAT: { bodyZone: BODY_ZONE.UPPER }
  };

  function getBodyZone(category) {
    return (GARMENT_CATEGORIES[category] || GARMENT_CATEGORIES.TOP).bodyZone;
  }

  const GARMENT_CUTS = {
    SLIM: { cutOffset: 0.35 },
    REGULAR: { cutOffset: 0.0 },
    OVERSIZE: { cutOffset: -0.4 }
  };

  const FABRIC_STRETCH = {
    NONE: { stretchOffset: 0.25, uncertaintyPenalty: 15 },
    LOW: { stretchOffset: 0.0, uncertaintyPenalty: 5 },
    HIGH: { stretchOffset: -0.15, uncertaintyPenalty: 0 }
  };

  const FABRIC_TYPES = {
    COTTON_RIGID: { label: 'Bawełna / koszulowa (sztywna)', stretch: 'NONE' },
    LINEN: { label: 'Len (sztywny, bez elastanu)', stretch: 'NONE' },
    DENIM_RIGID: { label: 'Jeans / denim sztywny (100% bawełna)', stretch: 'NONE' },
    DENIM_STRETCH: { label: 'Jeans / denim ze stretchem', stretch: 'LOW' },
    VISCOSE_FLOWY: { label: 'Wiskoza / satyna / lejąca', stretch: 'NONE' },
    WOOL_STRUCTURED: { label: 'Wełna / garniturowa / płaszczowa', stretch: 'NONE' },
    POLYESTER_BLEND: { label: 'Mieszanka z elastanem (lekki stretch)', stretch: 'LOW' },
    KNIT_ELASTIC: { label: 'Dzianina / jersey / prążek (elastyczna)', stretch: 'HIGH' },
    LEATHER_FAUX: { label: 'Skóra / eko-skóra', stretch: 'NONE' }
  };

  const FIT_AREAS = {
    GENERAL: { polishLabel: 'ogólnie' },
    BUST: { polishLabel: 'w biuście / klatce' },
    SHOULDERS: { polishLabel: 'w ramionach' },
    WAIST: { polishLabel: 'w talii' },
    HIPS: { polishLabel: 'w biodrach' },
    LENGTH: { polishLabel: 'na długość' }
  };

  const FIT_FEEDBACK = {
    TOO_TIGHT: { sizeOffset: 1.0 },
    SLIGHTLY_TIGHT: { sizeOffset: 0.5 },
    PERFECT: { sizeOffset: 0.0 },
    SLIGHTLY_LOOSE: { sizeOffset: -0.5 },
    TOO_LOOSE: { sizeOffset: -1.0 }
  };

  const FIT_PREFERENCE = {
    FITTED: { preferenceOffset: -0.2 },
    REGULAR: { preferenceOffset: 0.0 },
    RELAXED: { preferenceOffset: 0.3 }
  };

  const TROUSER_FIT = {
    SKINNY: { polishLabel: 'Skinny / Rurki', baselineOffset: -0.15, isRoomy: false },
    SLIM: { polishLabel: 'Slim / Tapered', baselineOffset: -0.1, isRoomy: false },
    STRAIGHT: { polishLabel: 'Proste (Straight / Regular)', baselineOffset: 0.0, isRoomy: false },
    MOM_CARROT: { polishLabel: 'Mom fit / Carrot', baselineOffset: 0.2, isRoomy: true },
    WIDE_LEG: { polishLabel: 'Wide-leg / Relaxed', baselineOffset: 0.25, isRoomy: true },
    CHINO_TAILORED: { polishLabel: 'Chino / Garniturowe', baselineOffset: 0.05, isRoomy: false }
  };

  const BODY_TYPES = {
    UNKNOWN: { polishLabel: 'Nie znam (dobierz z mojej szafy)' },
    HOURGLASS: { polishLabel: 'Klepsydra (proporcjonalna)' },
    PEAR: { polishLabel: 'Gruszka (szersze biodra)' },
    APPLE: { polishLabel: 'Jabłko (pełniejsza talia)' },
    INVERTED_TRIANGLE: { polishLabel: 'Szersze ramiona / pełniejszy biust' },
    RECTANGLE: { polishLabel: 'Prosta / atletyczna' }
  };

  const COLOR_UNDERTONES = {
    UNKNOWN: { polishLabel: 'Nie wiem' },
    WARM: { polishLabel: 'Ciepła' },
    COOL: { polishLabel: 'Chłodna' },
    NEUTRAL: { polishLabel: 'Neutralna' }
  };

  const COLOR_SEASONS = {
    UNKNOWN: { polishLabel: 'Nie znam', defaultUndertone: 'UNKNOWN' },
    SPRING: { polishLabel: 'Wiosna', defaultUndertone: 'WARM' },
    SUMMER: { polishLabel: 'Lato', defaultUndertone: 'COOL' },
    AUTUMN: { polishLabel: 'Jesień', defaultUndertone: 'WARM' },
    WINTER: { polishLabel: 'Zima', defaultUndertone: 'COOL' }
  };

  const FIT_DECISION_VERDICTS = {
    BUY: { polishLabel: 'BEZPIECZNY ZAKUP', safetyScore: 3 },
    TRY_TWO_SIZES: { polishLabel: 'NA GRANICY — WEŹ 2 ROZMIARY', safetyScore: 2 },
    SKIP_HIGH_RISK: { polishLabel: 'RYZYKO ZWROTU — LEPIEJ ODPUŚĆ', safetyScore: 1 }
  };

  const BRA_CUP_ORDER = ['A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'I', 'J'];

  function isFullBust(cup) {
    const idx = BRA_CUP_ORDER.indexOf(String(cup || '').toUpperCase());
    return idx >= 3; // D+
  }

  function isVeryFullBust(cup) {
    const idx = BRA_CUP_ORDER.indexOf(String(cup || '').toUpperCase());
    return idx >= 5; // F+
  }

  function estimatedUpperRankFromBra(bandEu, cup) {
    let bandRank = 6.0;
    if (bandEu === 60 || bandEu === 65) bandRank = 1.0;
    else if (bandEu === 70) bandRank = 2.0;
    else if (bandEu === 75) bandRank = 3.0;
    else if (bandEu === 80) bandRank = 4.0;
    else if (bandEu === 85) bandRank = 5.0;
    const cupAdj = isVeryFullBust(cup) ? 0.5 : (isFullBust(cup) ? 0.25 : 0.0);
    return Math.min(6.0, bandRank + cupAdj);
  }

  function confidenceLevelFromPercent(pct) {
    if (pct >= 80) return 'HIGH';
    if (pct >= 60) return 'MEDIUM';
    return 'LOW';
  }

  function defaultSilhouetteFor(cut) {
    if (cut === 'SLIM') return 'FITTED_PENCIL';
    if (cut === 'OVERSIZE') return 'OVERSIZE';
    return 'STRAIGHT';
  }

  // =========================================================================
  // 2. BrandSizingRegistry
  // =========================================================================

  const DEFAULT_BRAND_OFFSETS = {
    'MOHITO': 0.0,
    'RESERVED': 0.0,
    'ZARA': 0.25,
    'MANGO': 0.15,
    'STRADIVARIUS': 0.20,
    'BERSHKA': 0.25,
    'PULL&BEAR': 0.10,
    'SINSAY': -0.05,
    'H&M': -0.20,
    'HOUSE': -0.10,
    'CROPP': -0.10,
    'MASSIMO DUTTI': 0.10,
    'MEDICINE': 0.0,
    "LEVI'S": 0.0,
    'NIKE': -0.05,
    'ADIDAS': -0.05,
    'TOMMY HILFIGER': -0.10,
    'RALPH LAUREN': -0.05,
    'JACK & JONES': 0.05,
    'VISTULA': 0.05,
    'BYTOM': 0.0,
    'LANCERTO': 0.05
  };

  function formatBrandName(raw) {
    let out = '';
    let capNext = true;
    for (let i = 0; i < raw.length; i++) {
      const ch = raw[i];
      if (/[A-Za-zÀ-ž]/.test(ch)) {
        out += capNext ? ch.toUpperCase() : ch.toLowerCase();
        capNext = false;
      } else {
        out += ch;
        capNext = (ch === ' ' || ch === '&' || ch === '-');
      }
    }
    return out;
  }

  const MIN_GLOBAL_SIGNALS = 3;
  const GLOBAL_PRIOR_WEIGHT = 6.0;
  const MAX_LEARNED_DELTA = 0.35;
  const MAX_TOTAL_OFFSET = 0.60;

  let learnedBrandCalibration = {};

  function round2(value) {
    return Math.round(value * 100.0) / 100.0;
  }

  function normalizeBrandKey(brand) {
    return String(brand || '').trim().toUpperCase();
  }

  /**
   * Computes Bayesian-shrunk global calibration deltas from anonymized fit signals.
   * Matches Java BrandSizingRegistry.computeGlobalCalibration and Postgres trigger 1:1.
   */
  function computeGlobalBrandCalibration(signals) {
    if (!Array.isArray(signals) || signals.length === 0) return {};
    const accByBrand = {};
    for (const signal of signals) {
      if (!signal || !signal.brand || !signal.outcome) continue;
      const key = normalizeBrandKey(signal.brand);
      if (!key || key === 'UNKNOWN') continue;
      const out = String(signal.outcome).trim().toUpperCase();
      let score;
      if (out === 'ZA_CIASNE') score = 1.0;
      else if (out === 'ZA_LUZNE') score = -1.0;
      else if (out === 'PASUJE') score = 0.0;
      else continue;

      const weight = signal.returned ? 1.5 : 1.0;
      if (!accByBrand[key]) {
        accByBrand[key] = { signalsCount: 0, returnsCount: 0, weightedScoreSum: 0.0, totalWeight: 0.0 };
      }
      const acc = accByBrand[key];
      acc.signalsCount += 1;
      if (signal.returned) acc.returnsCount += 1;
      acc.weightedScoreSum += score * weight;
      acc.totalWeight += weight;
    }

    const result = {};
    Object.keys(accByBrand)
      .filter(k => accByBrand[k].signalsCount >= MIN_GLOBAL_SIGNALS)
      .sort((a, b) => a.localeCompare(b, 'en', { sensitivity: 'base' }))
      .forEach(key => {
        const acc = accByBrand[key];
        const rawDelta = acc.weightedScoreSum / (acc.totalWeight + GLOBAL_PRIOR_WEIGHT);
        const clampedDelta = round2(Math.max(-MAX_LEARNED_DELTA, Math.min(MAX_LEARNED_DELTA, rawDelta)));
        result[key] = {
          brand: formatBrandName(key),
          signalsCount: acc.signalsCount,
          returnsCount: acc.returnsCount,
          learnedDelta: clampedDelta
        };
      });
    return result;
  }

  function applyGlobalBrandCalibration(entriesOrRows) {
    const next = {};
    if (Array.isArray(entriesOrRows)) {
      for (const row of entriesOrRows) {
        if (!row) continue;
        const key = normalizeBrandKey(row.brand_key || row.brand);
        const signalsCount = Number(row.signals_count ?? row.signalsCount ?? 0);
        const returnsCount = Number(row.returns_count ?? row.returnsCount ?? 0);
        const delta = Number(row.calibrated_delta ?? row.learnedDelta ?? 0);
        if (!key || key === 'UNKNOWN' || !Number.isFinite(delta) || signalsCount < MIN_GLOBAL_SIGNALS) continue;
        next[key] = {
          brand: formatBrandName(key),
          signalsCount,
          returnsCount,
          learnedDelta: round2(Math.max(-MAX_LEARNED_DELTA, Math.min(MAX_LEARNED_DELTA, delta)))
        };
      }
    } else if (entriesOrRows && typeof entriesOrRows === 'object') {
      Object.entries(entriesOrRows).forEach(([rawKey, val]) => {
        if (!val) return;
        const key = normalizeBrandKey(rawKey);
        const signalsCount = Number(val.signalsCount ?? val.signals_count ?? 0);
        const returnsCount = Number(val.returnsCount ?? val.returns_count ?? 0);
        const delta = Number(val.learnedDelta ?? val.calibrated_delta ?? 0);
        if (!key || key === 'UNKNOWN' || !Number.isFinite(delta) || signalsCount < MIN_GLOBAL_SIGNALS) return;
        next[key] = {
          brand: formatBrandName(key),
          signalsCount,
          returnsCount,
          learnedDelta: round2(Math.max(-MAX_LEARNED_DELTA, Math.min(MAX_LEARNED_DELTA, delta)))
        };
      });
    }
    learnedBrandCalibration = next;
    return getGlobalCalibrationSummary();
  }

  function clearGlobalBrandCalibration() {
    learnedBrandCalibration = {};
  }

  function getGlobalCalibrationSummary() {
    return { ...learnedBrandCalibration };
  }

  function isKnownBrand(brand) {
    if (!brand) return false;
    const key = normalizeBrandKey(brand);
    return Object.prototype.hasOwnProperty.call(DEFAULT_BRAND_OFFSETS, key)
      || Object.prototype.hasOwnProperty.call(learnedBrandCalibration, key);
  }

  function getBaseBrandOffset(brand) {
    if (!brand) return 0.0;
    const key = normalizeBrandKey(brand);
    return Object.prototype.hasOwnProperty.call(DEFAULT_BRAND_OFFSETS, key)
      ? DEFAULT_BRAND_OFFSETS[key]
      : 0.0;
  }

  function getLearnedBrandDelta(brand) {
    if (!brand) return 0.0;
    const key = normalizeBrandKey(brand);
    const entry = learnedBrandCalibration[key];
    return entry ? entry.learnedDelta : 0.0;
  }

  function getBrandOffset(brand) {
    if (!brand) return 0.0;
    const key = normalizeBrandKey(brand);
    const base = Object.prototype.hasOwnProperty.call(DEFAULT_BRAND_OFFSETS, key)
      ? DEFAULT_BRAND_OFFSETS[key]
      : 0.0;
    const entry = learnedBrandCalibration[key];
    if (!entry) return base;
    return round2(Math.max(-MAX_TOTAL_OFFSET, Math.min(MAX_TOTAL_OFFSET, base + entry.learnedDelta)));
  }

  function getKnownBrands() {
    const allKeys = new Set([...Object.keys(DEFAULT_BRAND_OFFSETS), ...Object.keys(learnedBrandCalibration)]);
    return Array.from(allKeys)
      .map(formatBrandName)
      .sort((a, b) => a.localeCompare(b, 'en', { sensitivity: 'base' }));
  }

  function getBrandOffsetsMap() {
    const allKeys = new Set([...Object.keys(DEFAULT_BRAND_OFFSETS), ...Object.keys(learnedBrandCalibration)]);
    const result = {};
    Array.from(allKeys)
      .sort((a, b) => a.localeCompare(b, 'en', { sensitivity: 'base' }))
      .forEach(k => {
        result[formatBrandName(k)] = getBrandOffset(k);
      });
    return result;
  }

  // =========================================================================
  // 3. Profile Normalization & Body Type Inference
  // =========================================================================

  function normalizeProfile(raw) {
    const p = raw || {};
    const genderMode = p.genderMode === 'MEN' ? 'MEN' : 'WOMEN';
    const heightCm = Number.isFinite(Number(p.heightCm)) && Number(p.heightCm) >= 130 && Number(p.heightCm) <= 220
      ? Math.round(Number(p.heightCm))
      : null;
    const bustCm = Number.isFinite(Number(p.bustCm)) && Number(p.bustCm) >= 60 && Number(p.bustCm) <= 170
      ? Math.round(Number(p.bustCm))
      : null;
    const waistCm = Number.isFinite(Number(p.waistCm)) && Number(p.waistCm) >= 45 && Number(p.waistCm) <= 160
      ? Math.round(Number(p.waistCm))
      : null;
    const hipsCm = Number.isFinite(Number(p.hipsCm)) && Number(p.hipsCm) >= 65 && Number(p.hipsCm) <= 180
      ? Math.round(Number(p.hipsCm))
      : null;

    const bodyType = BODY_TYPES[p.bodyType] ? p.bodyType : 'UNKNOWN';
    const colorSeason = COLOR_SEASONS[p.colorSeason] ? p.colorSeason : 'UNKNOWN';
    let colorUndertone = COLOR_UNDERTONES[p.colorUndertone] ? p.colorUndertone : 'UNKNOWN';
    if (colorUndertone === 'UNKNOWN' && colorSeason !== 'UNKNOWN') {
      colorUndertone = COLOR_SEASONS[colorSeason].defaultUndertone;
    }

    let braBandEu = null;
    let braCup = null;
    if (genderMode === 'WOMEN') {
      const bandNum = Number(p.braBandEu);
      const cupStr = String(p.braCup || '').toUpperCase();
      if (Number.isInteger(bandNum) && bandNum >= 60 && bandNum <= 105 && bandNum % 5 === 0 && BRA_CUP_ORDER.includes(cupStr)) {
        braBandEu = bandNum;
        braCup = cupStr;
      }
    }

    return {
      heightCm,
      bodyType,
      braBandEu,
      braCup,
      genderMode,
      bustCm,
      waistCm,
      hipsCm,
      colorUndertone,
      colorSeason
    };
  }

  function hasAnyMeasurements(profile) {
    return profile && (profile.bustCm != null || profile.waistCm != null || profile.hipsCm != null);
  }

  function inferBodyTypeFromMeasurements(profile) {
    if (!profile || profile.bustCm == null || profile.waistCm == null || profile.hipsCm == null) {
      return 'UNKNOWN';
    }
    const { bustCm, waistCm, hipsCm } = profile;
    const waistToHip = waistCm / hipsCm;
    if (hipsCm - bustCm >= 6 && waistCm <= hipsCm - 15) return 'PEAR';
    if (bustCm - hipsCm >= 6) return 'INVERTED_TRIANGLE';
    if (Math.abs(bustCm - hipsCm) <= 6 && waistCm <= Math.min(bustCm, hipsCm) - 18) return 'HOURGLASS';
    if (waistToHip >= 0.85) return 'APPLE';
    return 'RECTANGLE';
  }

  // =========================================================================
  // 4. ColorStylistAdvisor
  // =========================================================================

  const EXPLICIT_COOL_MODIFIERS = ['chłodn', 'chlodn', 'zimn'];
  const EXPLICIT_WARM_MODIFIERS = ['ciepł', 'ciepl'];

  const WARM_KEYWORDS = [
    'beż', 'bez', 'karmel', 'camel', 'brąz', 'braz', 'czekolad', 'espresso', 'koniak',
    'oliwk', 'khaki', 'musztard', 'miod', 'złot', 'zlot', 'terakot', 'rdz', 'koral',
    'łososi', 'lososi', 'brzoskwini', 'morel', 'ecru', 'krem', 'śmietank', 'smietank',
    'pomarańcz', 'pomarancz', 'żółt', 'zolt', 'ciepła zieleń', 'butelkow'
  ];

  const COOL_KEYWORDS = [
    'granat', 'błękit', 'blekit', 'niebiesk', 'kobalt', 'chabr',
    'fiolet', 'lawend', 'śliwk', 'sliwk', 'burgund', 'bord', 'malin', 'fuksj', 'róż', 'roz',
    'pudrow', 'szar', 'grafit', 'stalow', 'srebr', 'śnieżn', 'sniezn', 'czysta biel',
    'mięt', 'miet', 'szmaragd', 'turkus', 'petrol', 'jeans', 'denim', 'antracyt'
  ];

  const UNIVERSAL_KEYWORDS = [
    'czarn', 'biał', 'bial', 'kości słoniowej', 'ivory', 'taupe', 'piaskow', 'wielokolor'
  ];

  function detectColorTone(rawColor) {
    const normalized = String(rawColor || '').toLowerCase();
    for (const kw of EXPLICIT_COOL_MODIFIERS) if (normalized.includes(kw)) return 'COOL';
    for (const kw of EXPLICIT_WARM_MODIFIERS) if (normalized.includes(kw)) return 'WARM';
    for (const kw of WARM_KEYWORDS) if (normalized.includes(kw)) return 'WARM';
    for (const kw of COOL_KEYWORDS) if (normalized.includes(kw)) return 'COOL';
    for (const kw of UNIVERSAL_KEYWORDS) if (normalized.includes(kw)) return 'UNIVERSAL';
    return 'UNKNOWN';
  }

  function resolveUserUndertone(profile) {
    if (!profile) return 'UNKNOWN';
    if (profile.colorUndertone && profile.colorUndertone !== 'UNKNOWN') return profile.colorUndertone;
    return profile.colorSeason && COLOR_SEASONS[profile.colorSeason]
      ? COLOR_SEASONS[profile.colorSeason].defaultUndertone
      : 'UNKNOWN';
  }

  function formatProfileColorLabel(undertone, season) {
    const uLabel = (COLOR_UNDERTONES[undertone] || COLOR_UNDERTONES.UNKNOWN).polishLabel.toLowerCase();
    if (season && season !== 'UNKNOWN' && COLOR_SEASONS[season]) {
      return `${uLabel} · ${COLOR_SEASONS[season].polishLabel}`;
    }
    return `${uLabel} tonacja`;
  }

  function scoreColorMatch(rawColor, profile) {
    if (!rawColor || !String(rawColor).trim() || !profile) return 0;
    const userUndertone = resolveUserUndertone(profile);
    if (userUndertone === 'UNKNOWN') return 0;
    const garmentTone = detectColorTone(rawColor);
    if (garmentTone === 'UNIVERSAL' || garmentTone === 'UNKNOWN') return 0;
    if (userUndertone === 'NEUTRAL') return 1;
    if ((userUndertone === 'WARM' && garmentTone === 'WARM') ||
        (userUndertone === 'COOL' && garmentTone === 'COOL')) {
      return 1;
    }
    return -1;
  }

  function buildColorAdvice(rawColor, profile) {
    if (!rawColor || !String(rawColor).trim()) return null;
    const color = String(rawColor).trim();
    const garmentTone = detectColorTone(color);
    const userUndertone = resolveUserUndertone(profile);
    const season = profile ? (profile.colorSeason || 'UNKNOWN') : 'UNKNOWN';
    const profileLabel = formatProfileColorLabel(userUndertone, season);

    if (userUndertone === 'UNKNOWN') {
      if (garmentTone === 'WARM') {
        return `Kolor „${color}” ma ciepły odcień — świetnie ociepla stylizację (uzupełnij tonację w Profilu, aby ocenić dopasowanie do Twojej urody).`;
      }
      if (garmentTone === 'COOL') {
        return `Kolor „${color}” ma chłodny odcień — daje elegancki, czysty efekt (uzupełnij tonację w Profilu, aby ocenić dopasowanie do Twojej urody).`;
      }
      if (garmentTone === 'UNIVERSAL') {
        return `Kolor „${color}” jest bardzo uniwersalny i łatwo połączy się z większością bazy w szafie.`;
      }
      return `Wybrany kolor: „${color}”. Uzupełnij swoją tonację w Profilu, aby otrzymywać spersonalizowane porady kolorystyczne.`;
    }

    if (garmentTone === 'UNIVERSAL') {
      return `Kolor „${color}” to bezpieczna, uniwersalna baza — dobrze zagra przy Twoim profilu (${profileLabel}).`;
    }

    const score = scoreColorMatch(color, profile);
    if (score > 0) {
      if (userUndertone === 'NEUTRAL') {
        return `Kolor „${color}” ładnie współgra z Twoją neutralną tonacją — bezpieczny i twarzowy wybór.`;
      }
      return `Kolor „${color}” świetnie pasuje do Twojego profilu kolorystycznego (${profileLabel}) — podkreśli urodę i będzie łatwy w stylizacji.`;
    }
    if (score < 0) {
      const opposite = garmentTone === 'WARM' ? 'ciepły' : 'chłodny';
      const tip = userUndertone === 'WARM'
        ? 'cieplejszych odcieni (beż, karmel, oliwka, ecru, ciepły brąz)'
        : 'chłodniejszych odcieni (granat, chłodny beż/taupe, grafit, bordo, pudrowy róż)';
      return `Kolor „${color}” jest dość ${opposite} przy Twoim profilu (${profileLabel}) — blisko twarzy może lekko gasić cerę; jeśli masz wybór, rozważ wariant w ${tip}.`;
    }
    return `Kolor „${color}” ma neutralny charakter — łatwo dopasujesz go do reszty stylizacji.`;
  }

  // =========================================================================
  // 5. FitAdviceFormatter
  // =========================================================================

  function suggestMenClothingChoices(effectiveBodyType, profile) {
    const suggestions = [];
    if (effectiveBodyType === 'INVERTED_TRIANGLE') {
      suggestions.push('Koszule i T-shirty z dodatkiem elastanu (min. 2%) lub w kroju athletic/regular — dają swobodę w klatce i barkach.');
      suggestions.push('Marynarki o miękkiej konstrukcji ramion zamiast sztywnych, mocno watowanych fasonów.');
      suggestions.push('Spodnie chino lub jeansy regular/tapered dla zachowania dobrych proporcji.');
    } else if (effectiveBodyType === 'APPLE') {
      suggestions.push('Koszule o kroju regular lub lekko luźniejszym z przewiewnej bawełny/lnu — nie opinają pasa.');
      suggestions.push('Spodnie z średnim stanem i dodatkiem elastanu (2–3%) dla wygody w talii.');
      suggestions.push('Dzianinowe swetry i T-shirty o prostym kroju (straight) bez mocnego zwężenia.');
    } else if (effectiveBodyType === 'PEAR') {
      suggestions.push('Spodnie o kroju relaxed, straight lub athletic taper z elastanem — zapewniają komfort w udach i biodrach.');
      suggestions.push('Kurtki i marynarki z wyraźniejszą linią ramion, które równoważą proporcje.');
      suggestions.push('Koszule i swetry o klasycznej długości kończącej się w połowie bioder.');
    } else if (effectiveBodyType === 'HOURGLASS' || effectiveBodyType === 'RECTANGLE') {
      suggestions.push('Klasyczne kroje regular lub lekko dopasowane (tailored) w koszulach i marynarkach.');
      suggestions.push('Spodnie chino i jeansy straight lub slim-straight o równym dopasowaniu.');
      suggestions.push('Warstwowe zestawy (overshirt, lekka kurtka, T-shirt) świetnie budują proporcje.');
    } else {
      suggestions.push('Najbezpieczniejszy wybór bez ryzyka zwrotu: koszule i T-shirty regular z 2–3% elastanu.');
      suggestions.push('Spodnie straight lub tapered z domieszką elastanu — najlepiej dopasowują się do różnych sylwetek.');
      suggestions.push('Dodaj do szafy choć jedno ubranie, które było za ciasne lub idealne (z zaznaczeniem miejsca), a doprecyzujemy fasony.');
    }

    if (profile.heightCm != null) {
      if (profile.heightCm < 172) {
        suggestions.push(`Przy wzroście ${profile.heightCm} cm zwracaj uwagę na długość rękawów i nogawek (szukaj krótszych nogawek L30).`);
      } else if (profile.heightCm > 186) {
        suggestions.push(`Przy wzroście ${profile.heightCm} cm sprawdzaj długość rękawów oraz nogawek (szukaj linii Tall lub długości L34/L36).`);
      }
    }
    return suggestions;
  }

  function suggestBestClothingChoicesFromType(effectiveBodyType, profile) {
    if (profile.genderMode === 'MEN') {
      return suggestMenClothingChoices(effectiveBodyType, profile);
    }
    const suggestions = [];
    if (effectiveBodyType === 'PEAR') {
      suggestions.push('Sukienki i spódnice rozkloszowane (litera A) lub kopertowe — dają komfort w biodrach i podkreślają talię.');
      suggestions.push('Spodnie z wyższym stanem i dodatkiem elastanu (min. 2%) lub fason wide-leg / mom fit.');
      suggestions.push('Góry z ciekawym dekoltem, bufkami lub marynarki z zaznaczonymi ramionami dla wyrównania proporcji.');
    } else if (effectiveBodyType === 'INVERTED_TRIANGLE') {
      suggestions.push('Dekolty w serek (V-neck) i kopertowe bluzki — optycznie wysmuklają górę i dają zapas w biuście.');
      suggestions.push('Sukienki i spódnice o kroju trapezowym lub plisowanym, które dodają lekkości w biodrach.');
      suggestions.push('Unikaj sztywnych marynarek bez elastanu przy dopasowanym kroju — szukaj miękkich tkanin lub wiązania w talii.');
    } else if (effectiveBodyType === 'APPLE') {
      suggestions.push('Sukienki kopertowe, odcinane pod biustem (empire) lub o kroju litery A — nie opinają talii.');
      suggestions.push('Bluzki o luźniejszym kroju (regular/oversize) z lejącej wiskozy lub dzianiny.');
      suggestions.push('Spodnie z elastycznym pasem lub średnim stanem i prostą nogawką.');
    } else if (effectiveBodyType === 'HOURGLASS') {
      suggestions.push('Fasony podkreślające talię: sukienki kopertowe, z paskiem lub dopasowane z dodatkiem elastanu.');
      suggestions.push('Spodnie z wysokim stanem i marynarki lekko taliowane.');
      suggestions.push('Unikaj bardzo sztywnych fasonów oversize bez zaznaczonej talii, jeśli chcesz podkreślić proporcje.');
    } else if (effectiveBodyType === 'RECTANGLE') {
      suggestions.push('Sukienki z wiązaniem w talii, falbaną lub rozkloszowanym dołem, które budują linię talii.');
      suggestions.push('Marynarki dwurzędowe i koszule wkładane w spodnie z wyższym stanem.');
      suggestions.push('Fasony pudełkowe i proste świetnie leżą na Twojej sylwetce bez poprawek.');
    } else {
      suggestions.push('Najbezpieczniejszy wybór bez ryzyka zwrotu: sukienki kopertowe lub rozkloszowane z 2–5% elastanu.');
      suggestions.push('Bluzki o kroju regularnym lub lekko luźnym — łatwiej dopasowują się do różnych proporcji.');
      suggestions.push('Dodaj do szafy choć jedno ubranie, które było za ciasne lub idealne (z zaznaczeniem miejsca), a zawęzimy fasony jeszcze dokładniej.');
    }

    if (profile.braBandEu && profile.braCup && isFullBust(profile.braCup)) {
      suggestions.push(`Przy miseczce ${profile.braCup} (${profile.braBandEu}${profile.braCup}) świetnie sprawdzają się dekolty V-neck, fasony kopertowe oraz koszule i marynarki z min. 2% elastanu.`);
    }

    if (profile.heightCm != null) {
      if (profile.heightCm < 162) {
        suggestions.push(`Przy wzroście ${profile.heightCm} cm szukaj długości mini/midi (maxi często wymagają skrócenia) oraz spodni typu ankle / 7/8.`);
      } else if (profile.heightCm > 174) {
        suggestions.push(`Przy wzroście ${profile.heightCm} cm zwracaj uwagę na długość rękawów i nogawek (szukaj linii Tall lub fasonów midi/maxi).`);
      }
    }
    return suggestions;
  }

  function buildPrimaryFitDescription(recommendedSize, alternativeSize, confidenceLevel, target, tightAreaHint, genderMode) {
    const label = sizeDisplayLabel(recommendedSize, genderMode);
    if (!alternativeSize) {
      if (confidenceLevel === 'LOW') {
        return `${label}: najbardziej prawdopodobny wybór przy obecnych danych (sprawdź uwagi poniżej).`;
      }
      return `${label}: pewne, komfortowe dopasowanie do Twojej szafy i stylu.`;
    }
    const primaryIsSmaller = recommendedSize.rank < alternativeSize.rank;
    const areaNote = tightAreaHint ? ` (szczególnie ${tightAreaHint})` : '';
    if (primaryIsSmaller) {
      const stretchNote = target.stretch === 'NONE'
        ? ' — przy braku elastanu będzie bardziej obcisłe w ruchu'
        : ' — będzie wyraźniej dopasowane do sylwetki';
      return `${label}: bardziej dopasowane${areaNote}${stretchNote}.`;
    }
    return `${label}: swobodniejsze i bezpieczniejsze pod kątem komfortu${areaNote}, bez ryzyka opięcia.`;
  }

  function buildAlternativeFitDescription(recommendedSize, alternativeSize, target, tightAreaHint, genderMode) {
    if (!alternativeSize) return null;
    const altLabel = sizeDisplayLabel(alternativeSize, genderMode);
    const altIsLarger = alternativeSize.rank > recommendedSize.rank;
    const areaNote = tightAreaHint ? ` (${tightAreaHint})` : '';
    if (altIsLarger) {
      return `${altLabel}: będzie luźniejsze i wygodniejsze na co dzień${areaNote} — wybierz je, jeśli cenisz większy zapas i swobodę.`;
    }
    const cutNote = target.cut === 'OVERSIZE'
      ? ' — przy kroju oversize nadal zachowa luz, ale mniej objętości'
      : ' — będzie bardziej obcisłe i blisko ciała';
    return `${altLabel}${cutNote} — wybierz je, jeśli wolisz mocniej dopasowany efekt.`;
  }

  function buildStyleMatchAdvice(declaredBodyType, effectiveBodyType, target, genderMode) {
    const silhouette = target.silhouette;
    const prefix = (declaredBodyType === 'UNKNOWN' && effectiveBodyType !== 'UNKNOWN')
      ? `Na podstawie Twojej szafy (${BODY_TYPES[effectiveBodyType].polishLabel}): `
      : '';
    const isMen = genderMode === 'MEN';

    if (effectiveBodyType === 'PEAR') {
      if (silhouette === 'FLARED_A_LINE' || silhouette === 'WRAP') {
        return prefix + (isMen
          ? 'korzystny, swobodniejszy krój — daje komfort w udach i biodrach.'
          : 'bardzo dobry fason — daje swobodę w biodrach i podkreśla talię.');
      }
      if (silhouette === 'FITTED_PENCIL' && target.stretch === 'NONE') {
        return prefix + (isMen
          ? 'krój slim bez elastanu może być ciasny w udach i biodrach — bezpieczniejszy będzie fason regular lub z elastanem.'
          : 'fason ołówkowy bez elastanu jest wymagający w biodrach — bezpieczniejszy będzie krój rozkloszowany lub kopertowy.');
      }
    }

    if (effectiveBodyType === 'INVERTED_TRIANGLE') {
      if (silhouette === 'WRAP') {
        return prefix + (isMen
          ? 'wygodny krój zapewniający swobodę w klatce piersiowej i ramionach.'
          : 'świetny fason kopertowy — dobrze układa się w biuście i równoważy ramiona.');
      }
      if (silhouette === 'FITTED_PENCIL' && target.stretch === 'NONE') {
        return prefix + (isMen
          ? 'dopasowany fason bez elastanu może ciągnąć w klatce i ramionach — bezpieczniejszy będzie krój regular lub z elastanem.'
          : 'dopasowany fason bez elastanu może być wymagający w biuście — bezpieczniejszy będzie krój kopertowy lub z dodatkiem elastanu.');
      }
    }

    if (effectiveBodyType === 'APPLE' && (silhouette === 'WRAP' || silhouette === 'FLARED_A_LINE')) {
      return `${prefix}korzystny fason — nie opina talii i ładnie układa się na sylwetce.`;
    }

    if (!isMen && (silhouette === 'WRAP' || silhouette === 'FLARED_A_LINE')) {
      return 'Uniwersalny, bezpieczny fason — dobrze dopasowuje się do różnych sylwetek.';
    }
    return null;
  }

  function buildHeightLengthAdvice(userHeightCm, target, genderMode) {
    if (userHeightCm == null) return null;
    const isMen = genderMode === 'MEN';
    const defaultModelHeight = isMen ? 183 : 175;
    const referenceModelHeight = target.modelHeightCm != null ? target.modelHeightCm : defaultModelHeight;
    const diff = referenceModelHeight - userHeightCm;
    const modelLabel = target.modelHeightCm != null
      ? `${isMen ? 'Model ze sklepu ma ' : 'Modelka ze sklepu ma '}${referenceModelHeight} cm`
      : `${isMen ? 'Standardowy model w sklepie ma ok. ' : 'Standardowa modelka w sklepie ma ok. '}${referenceModelHeight} cm`;

    if (diff >= 10) {
      const approxExtraCm = Math.max(4, Math.trunc(diff / 2));
      const parts = isMen ? 'spodni/marynarki i rękawów' : 'spódnicy/sukienki i rękawów';
      return `${modelLabel}, a Ty ${userHeightCm} cm — ubranie będzie na Tobie ok. ${approxExtraCm} cm dłuższe (zwróć uwagę na długość ${parts}).`;
    }
    if (diff <= -5) {
      return `${modelLabel}, a Ty ${userHeightCm} cm — przy Twoim wzroście długość może wypaść nieco krócej niż na zdjęciu.`;
    }
    const modelWord = isMen ? 'modela' : 'modelki';
    return `Twój wzrost (${userHeightCm} cm) jest zbliżony do wzrostu ${modelWord} — długość powinna wypaść podobnie jak na zdjęciu.`;
  }

  function buildWardrobeLengthHint(wardrobe, target, genderMode) {
    if (!Array.isArray(wardrobe) || wardrobe.length === 0) return null;
    const sameCategory = wardrobe.filter(g => g.category === target.category);
    const pool = sameCategory.length > 0
      ? sameCategory
      : wardrobe.filter(g => getBodyZone(g.category) === getBodyZone(target.category));
    if (pool.length === 0) return null;

    const hadTooShort = pool.some(g =>
      g.fitArea === 'LENGTH' && (g.fitFeedback === 'TOO_TIGHT' || g.fitFeedback === 'SLIGHTLY_TIGHT')
    );
    if (hadTooShort) {
      return 'W Twojej szafie podobne ubrania bywały przykrótkie — sprawdź długość rękawów/nogawek (lub szukaj linii Tall).';
    }

    const hadTooLong = pool.some(g =>
      g.fitArea === 'LENGTH' && (g.fitFeedback === 'TOO_LOOSE' || g.fitFeedback === 'SLIGHTLY_LOOSE')
    );
    if (hadTooLong) {
      return 'W Twojej szafie podobne ubrania bywały za długie — sprawdź długość całkowitą lub nogawki (np. Petite, 7/8 lub L30).';
    }

    const shortCount = pool.filter(g => g.length === 'SHORT').length;
    const regularCount = pool.filter(g => g.length === 'REGULAR').length;
    const longCount = pool.filter(g => g.length === 'LONG').length;
    const isMen = genderMode === 'MEN';

    if (shortCount > 0 && shortCount > longCount && shortCount >= regularCount) {
      return isMen
        ? 'W szafie wybierasz w tej strefie krótsze fasony — sprawdź długość nogawki (np. L30) lub korpusu.'
        : 'W szafie wybierasz w tej kategorii głównie krótsze fasony (Krótka / Mini / 7/8) — przy pełnej długości sprawdź wymiary w tabeli.';
    }
    if (longCount > 0 && longCount > shortCount && longCount >= regularCount) {
      return isMen
        ? 'W szafie nosisz wydłużone fasony (Długa / Tall) — upewnij się, że rękawy lub nogawki (np. L34) nie będą za krótkie.'
        : 'W szafie wybierasz w tej kategorii dłuższe fasony (Długa / Maxi / Tall) — sprawdź długość rękawów lub nogawki, aby nie wypadły za krótko.';
    }
    return null;
  }

  function buildLengthAdvice(userHeightCm, wardrobe, target, genderMode) {
    const heightAdvice = buildHeightLengthAdvice(userHeightCm, target, genderMode);
    const wardrobeHint = buildWardrobeLengthHint(wardrobe, target, genderMode);
    if (heightAdvice && wardrobeHint) return `${heightAdvice} ${wardrobeHint}`;
    return heightAdvice || wardrobeHint || null;
  }

  function buildRiskNotes(wardrobe, historySignals, target, tightAreaHint, profile) {
    const notes = [];
    if (target.stretch === 'NONE' && target.cut === 'SLIM') {
      const area = tightAreaHint || 'w newralgicznych miejscach';
      notes.push(`Brak elastanu i dopasowany krój — ${area} materiał nie ustąpi w ruchu.`);
    } else if (target.stretch === 'NONE') {
      notes.push('Sztywny materiał bez elastanu — mniejsza tolerancja na różnice w wymiarach.');
    }

    if (!isKnownBrand(target.brand)) {
      notes.push(`Nieznana marka (${target.brand}) — brak kalibracji rozmiarówki dla tego sklepu.`);
    }

    const hasSameCategory = wardrobe.some(g => g.category === target.category)
      || historySignals.some(g => g.category === target.category);
    if (!hasSameCategory) {
      notes.push('Brak ubrań z tej samej kategorii w Twojej szafie referencyjnej.');
    }

    const targetZone = getBodyZone(target.category);
    if (targetZone === BODY_ZONE.UPPER && wardrobe.every(g => getBodyZone(g.category) === BODY_ZONE.LOWER)) {
      if (profile && profile.braBandEu && profile.braCup) {
        notes.push(`W szafie masz tylko dół — wynik dla góry został wsparty Twoim rozmiarem biustonosza (${profile.braBandEu}${profile.braCup}).`);
      } else {
        notes.push('W szafie masz na razie tylko dół (spodnie/spódnice) — wynik dla góry może być mniej dokładny.');
      }
    } else if (targetZone === BODY_ZONE.LOWER && wardrobe.every(g => getBodyZone(g.category) === BODY_ZONE.UPPER)) {
      notes.push('W szafie masz na razie tylko górę (bluzki/marynarki) — wynik dla dołu może być mniej dokładny.');
    }

    if (profile && profile.braBandEu && profile.braCup && isFullBust(profile.braCup)
        && targetZone !== BODY_ZONE.LOWER
        && target.stretch !== 'HIGH'
        && (target.cut === 'SLIM' || target.silhouette === 'FITTED_PENCIL' || target.stretch === 'NONE')) {
      const reason = target.stretch === 'NONE' ? 'braku elastanu' : 'dopasowanym fasonie';
      notes.push(`Przy miseczce ${profile.braCup} i ${reason} zwróć uwagę na zapas w biuście (ryzyko opięcia lub rozchodzenia się zapięcia).`);
    }

    if (target.category === 'TROUSERS'
        && (target.cut === 'SLIM' || target.silhouette === 'FITTED_PENCIL')
        && wardrobe.some(g => g.trouserFit && TROUSER_FIT[g.trouserFit]?.isRoomy)) {
      notes.push('W szafie masz luźniejsze spodnie (wide-leg / mom fit) — przy fasonie slim/skinny zwróć uwagę na obwód ud i bioder.');
    }

    const wardrobeMostlyStretchyOrRoomy = wardrobe.length > 0 && wardrobe.every(g =>
      g.stretch === 'HIGH' || g.silhouette === 'FLARED_A_LINE' || g.silhouette === 'OVERSIZE'
    );
    if (wardrobeMostlyStretchyOrRoomy && target.stretch === 'NONE'
        && (target.cut === 'SLIM' || target.silhouette === 'FITTED_PENCIL')) {
      notes.push('W szafie masz głównie elastyczne lub luźniejsze fasony — ten model nie ma elastanu i jest dopasowany.');
    }

    if (wardrobe.length + historySignals.length < 3) {
      notes.push('Mała liczba ubrań w profilu — dodaj jeszcze 1–2 sztuki, aby zmniejszyć margines błędu.');
    }

    if (profile && profile.waistCm != null && profile.hipsCm != null) {
      const lowerOrFittedDress = target.category === 'TROUSERS'
        || target.category === 'SKIRT'
        || (target.category === 'DRESS' && target.silhouette === 'FITTED_PENCIL');
      if (lowerOrFittedDress) {
        const hipWaistDiff = profile.hipsCm - profile.waistCm;
        const isMen = profile.genderMode === 'MEN';
        if (!isMen && hipWaistDiff >= 28) {
          notes.push(`Duża różnica między talią a biodrami (${hipWaistDiff} cm) — dobieraj rozmiar pod biodra, a w sztywnych spodniach/spódnicach szukaj kroju curvy, wyższego stanu z elastanem lub zakładki w pasie.`);
        } else if (target.stretch === 'NONE' && ((!isMen && hipWaistDiff <= 14) || (isMen && hipWaistDiff <= 6))) {
          notes.push('Niewielka różnica między talią a biodrami — przy sztywnym pasie bez elastanu sprawdź obwód talii (wygodniejszy będzie średni stan, elastyczny pas lub krój regular/straight).');
        }
      }
    }

    if (profile && hasAnyMeasurements(profile)) {
      const dims = [];
      if (profile.bustCm != null) dims.push(`${profile.genderMode === 'MEN' ? 'klatka' : 'biust'} ${profile.bustCm} cm`);
      if (profile.waistCm != null) dims.push(`talia ${profile.waistCm} cm`);
      if (profile.hipsCm != null) dims.push(`biodra ${profile.hipsCm} cm`);
      if (dims.length) {
        const usedForBodyType = profile.bodyType === 'UNKNOWN'
          && inferBodyTypeFromMeasurements(profile) !== 'UNKNOWN';
        if (usedForBodyType) {
          notes.push(`Uwzględniono Twoje wymiary z profilu (${dims.join(' / ')}) do wyznaczenia proporcji sylwetki.`);
        } else {
          notes.push(`Zapisane wymiary z profilu (${dims.join(' / ')}) — pomocnicze odniesienie (rozmiar wyliczany z Twojej szafy).`);
        }
      }
    }

    if (historySignals.length > 0) {
      notes.push(`Uwzględniono historię wcześniejszych dopasowań (${historySignals.length} potwierdzonych).`);
    }
    return notes;
  }

  // =========================================================================
  // 6. FitRecommendationEngine
  // =========================================================================

  const BASE_CONFIDENCE = 92;
  const MIN_CONFIDENCE = 35;
  const MAX_CONFIDENCE = 95;
  const BORDERLINE_THRESHOLD = 0.25;

  function effectiveSizeRank(garment) {
    const sizeObj = getSize(garment.size);
    if (garment.fitArea === 'LENGTH') {
      return sizeObj.rank;
    }
    const fb = FIT_FEEDBACK[garment.fitFeedback] || FIT_FEEDBACK.PERFECT;
    return sizeObj.rank + fb.sizeOffset;
  }

  function normalizeGarment(raw) {
    const category = GARMENT_CATEGORIES[raw.category] ? raw.category : 'TOP';
    const fabricType = raw.fabricType && FABRIC_TYPES[raw.fabricType] ? raw.fabricType : null;
    const stretch = raw.stretch && FABRIC_STRETCH[raw.stretch]
      ? raw.stretch
      : (fabricType ? FABRIC_TYPES[fabricType].stretch : null);
    return {
      brand: String(raw.brand || 'Unknown').trim() || 'Unknown',
      category,
      size: getSize(raw.size).name,
      fitFeedback: FIT_FEEDBACK[raw.fitFeedback] ? raw.fitFeedback : 'PERFECT',
      fitArea: FIT_AREAS[raw.fitArea] ? raw.fitArea : 'GENERAL',
      trouserFit: category === 'TROUSERS' && TROUSER_FIT[raw.trouserFit] ? raw.trouserFit : null,
      silhouette: raw.silhouette || null,
      stretch,
      fabricType,
      length: raw.length || null
    };
  }

  function normalizeTargetProduct(raw) {
    const category = GARMENT_CATEGORIES[raw.category] ? raw.category : 'TOP';
    const cut = GARMENT_CUTS[raw.cut] ? raw.cut : 'REGULAR';
    const stretch = FABRIC_STRETCH[raw.stretch] ? raw.stretch : 'LOW';
    const silhouette = raw.silhouette || defaultSilhouetteFor(cut);
    let modelHeightCm = raw.modelHeightCm != null ? Number(raw.modelHeightCm) : null;
    if (!Number.isFinite(modelHeightCm) || modelHeightCm < 140 || modelHeightCm > 210) {
      modelHeightCm = null;
    } else {
      modelHeightCm = Math.round(modelHeightCm);
    }
    const color = (raw.color && String(raw.color).trim()) ? String(raw.color).trim() : null;
    return {
      brand: (raw.brand && String(raw.brand).trim()) ? String(raw.brand).trim() : 'Unknown',
      name: (raw.name && String(raw.name).trim()) ? String(raw.name).trim() : 'Produkt ze sklepu',
      category,
      cut,
      stretch,
      silhouette,
      modelHeightCm,
      color
    };
  }

  function toLearnedSignals(historyList) {
    if (!Array.isArray(historyList)) return [];
    const signals = [];
    for (const entry of historyList) {
      if (!entry || !entry.actualOutcome) continue;
      const out = String(entry.actualOutcome).toUpperCase();
      let fitFeedback = null;
      if (out === 'PASUJE') fitFeedback = 'PERFECT';
      else if (out === 'ZA_CIASNE') fitFeedback = 'TOO_TIGHT';
      else if (out === 'ZA_LUZNE') fitFeedback = 'TOO_LOOSE';
      if (!fitFeedback) continue;
      signals.push(normalizeGarment({
        brand: entry.targetBrand,
        category: entry.category,
        size: entry.recommendedSize,
        fitFeedback,
        fitArea: 'GENERAL'
      }));
    }
    return signals;
  }

  function resolveEffectiveBodyType(profile, wardrobe) {
    if (profile.bodyType && profile.bodyType !== 'UNKNOWN') return profile.bodyType;
    const fromMeas = inferBodyTypeFromMeasurements(profile);
    if (fromMeas !== 'UNKNOWN') return fromMeas;

    const isTight = g => g.fitFeedback === 'TOO_TIGHT' || g.fitFeedback === 'SLIGHTLY_TIGHT';
    if (wardrobe.some(g => g.fitArea === 'HIPS' && isTight(g))) return 'PEAR';
    if (wardrobe.some(g => (g.fitArea === 'BUST' || g.fitArea === 'SHOULDERS') && isTight(g))) return 'INVERTED_TRIANGLE';
    if (wardrobe.some(g => g.fitArea === 'WAIST' && isTight(g))) return 'APPLE';
    return 'UNKNOWN';
  }

  function calculateSilhouetteBodyOffset(bodyType, target) {
    const silhouette = target.silhouette;
    const lowerBodyGarment = target.category === 'DRESS' || target.category === 'SKIRT' || target.category === 'TROUSERS';

    if (bodyType === 'PEAR' && lowerBodyGarment) {
      if (silhouette === 'FLARED_A_LINE' || silhouette === 'WRAP') return -0.25;
      if (silhouette === 'FITTED_PENCIL' && target.stretch === 'NONE') return 0.25;
    }

    if (bodyType === 'INVERTED_TRIANGLE'
        && ['TOP', 'BLOUSE', 'SHIRT', 'BLAZER'].includes(target.category)) {
      if (silhouette === 'FITTED_PENCIL' && target.stretch === 'NONE') return 0.25;
    }

    if (bodyType === 'APPLE' && silhouette === 'WRAP') return -0.15;
    return 0.0;
  }

  function calculateBraBustOffset(profile, target) {
    if (!profile.braBandEu || !profile.braCup || getBodyZone(target.category) === BODY_ZONE.LOWER) {
      return 0.0;
    }
    const fittedOrRigid = target.cut === 'SLIM' || target.silhouette === 'FITTED_PENCIL';
    if (isVeryFullBust(profile.braCup)) {
      if (target.stretch === 'NONE' && fittedOrRigid) return 0.5;
      if (target.stretch !== 'HIGH' && target.cut !== 'OVERSIZE') return 0.25;
    } else if (isFullBust(profile.braCup) && target.stretch === 'NONE' && fittedOrRigid) {
      return 0.25;
    }
    return 0.0;
  }

  function calculateWaistHipMeasurementOffset(profile, effectiveBodyType, target) {
    if (!profile || profile.waistCm == null || profile.hipsCm == null) {
      return 0.0;
    }
    const lowerOrFittedDress = target.category === 'TROUSERS'
      || target.category === 'SKIRT'
      || (target.category === 'DRESS' && target.silhouette === 'FITTED_PENCIL');
    if (!lowerOrFittedDress || target.stretch !== 'NONE') {
      return 0.0;
    }
    const fittedLower = target.cut === 'SLIM' || target.silhouette === 'FITTED_PENCIL';
    if (!fittedLower) {
      return 0.0;
    }
    const hipWaistDiff = profile.hipsCm - profile.waistCm;
    const alreadyAdjustedByPearPencil = effectiveBodyType === 'PEAR' && target.silhouette === 'FITTED_PENCIL';
    if (hipWaistDiff >= 28 && !alreadyAdjustedByPearPencil) {
      return 0.15;
    }
    return 0.0;
  }

  function computeZoneFactor(garmentZone, targetZone, hasMatchingZoneOrDress) {
    if (!hasMatchingZoneOrDress) return 1.0;
    if (targetZone === BODY_ZONE.FULL_BODY) {
      return garmentZone === BODY_ZONE.FULL_BODY ? 1.5 : 1.0;
    }
    if (garmentZone === targetZone) return 1.5;
    if (garmentZone === BODY_ZONE.FULL_BODY) return 0.6;
    return 0.0;
  }

  function computeWeight(garment, target, baseWeight) {
    let weight = baseWeight;
    if (garment.category === target.category) weight += 1.0;
    if (garment.brand.toLowerCase() === target.brand.toLowerCase()) weight += 1.0;
    return weight;
  }

  function averageZoneRank(items, zone) {
    const filtered = items.filter(g => getBodyZone(g.category) === zone);
    if (!filtered.length) return 0.0;
    const sum = filtered.reduce((acc, g) => acc + (effectiveSizeRank(g) - getBrandOffset(g.brand)), 0.0);
    return sum / filtered.length;
  }

  function calculateWeightedBaseline(wardrobe, historySignals, target, profile) {
    const targetZone = getBodyZone(target.category);
    const allSignals = [...wardrobe, ...historySignals];

    let hasMatchingZoneOrDress = true;
    if (targetZone === BODY_ZONE.UPPER) {
      hasMatchingZoneOrDress = allSignals.some(g => {
        const z = getBodyZone(g.category);
        return z === BODY_ZONE.UPPER || z === BODY_ZONE.FULL_BODY;
      });
    } else if (targetZone === BODY_ZONE.LOWER) {
      hasMatchingZoneOrDress = allSignals.some(g => {
        const z = getBodyZone(g.category);
        return z === BODY_ZONE.LOWER || z === BODY_ZONE.FULL_BODY;
      });
    }

    if (targetZone === BODY_ZONE.UPPER && !hasMatchingZoneOrDress && profile.braBandEu && profile.braCup) {
      return estimatedUpperRankFromBra(profile.braBandEu, profile.braCup);
    }

    let weightedSum = 0.0;
    let totalWeight = 0.0;

    for (const garment of wardrobe) {
      const zoneFactor = computeZoneFactor(getBodyZone(garment.category), targetZone, hasMatchingZoneOrDress);
      if (zoneFactor === 0.0) continue;
      const weight = computeWeight(garment, target, 1.0) * zoneFactor;
      const trouserOffset = garment.trouserFit && TROUSER_FIT[garment.trouserFit]
        ? TROUSER_FIT[garment.trouserFit].baselineOffset
        : 0.0;
      const stretchNorm = garment.stretch === 'HIGH'
        ? 0.15
        : (garment.stretch === 'NONE' ? -0.15 : 0.0);
      let silhouetteNorm = 0.0;
      if (garment.category !== 'TROUSERS' && garment.silhouette) {
        if (garment.silhouette === 'OVERSIZE') silhouetteNorm = 0.2;
        else if (garment.silhouette === 'FLARED_A_LINE' || garment.silhouette === 'WRAP') silhouetteNorm = 0.1;
        else if (garment.silhouette === 'FITTED_PENCIL') silhouetteNorm = -0.1;
      }
      const normalizedRank = effectiveSizeRank(garment)
        - getBrandOffset(garment.brand)
        + trouserOffset
        + stretchNorm
        + silhouetteNorm;
      weightedSum += normalizedRank * weight;
      totalWeight += weight;
    }

    for (const historical of historySignals) {
      const zoneFactor = computeZoneFactor(getBodyZone(historical.category), targetZone, hasMatchingZoneOrDress);
      if (zoneFactor === 0.0) continue;
      const weight = computeWeight(historical, target, 1.3) * zoneFactor;
      const normalizedRank = effectiveSizeRank(historical) - getBrandOffset(historical.brand);
      weightedSum += normalizedRank * weight;
      totalWeight += weight;
    }

    if (targetZone === BODY_ZONE.FULL_BODY && target.silhouette === 'FITTED_PENCIL') {
      const upperAvg = averageZoneRank(allSignals, BODY_ZONE.UPPER);
      const lowerAvg = averageZoneRank(allSignals, BODY_ZONE.LOWER);
      const maxZone = Math.max(upperAvg, lowerAvg);
      if (maxZone > 0.0 && totalWeight > 0.0) {
        const currentAvg = weightedSum / totalWeight;
        return Math.max(currentAvg, maxZone);
      }
    }

    return totalWeight > 0.0 ? weightedSum / totalWeight : 3.0;
  }

  function resolveAlternativeSize(adjustedRank, recommendedSize) {
    const distance = adjustedRank - recommendedSize.rank;
    if (Math.abs(distance) < BORDERLINE_THRESHOLD) return null;
    const step = distance > 0 ? 1 : -1;
    const candidate = shiftSize(recommendedSize, step);
    return candidate.name === recommendedSize.name ? null : candidate;
  }

  function normalizedVarianceRank(garment) {
    const trouserOffset = garment.trouserFit && TROUSER_FIT[garment.trouserFit]
      ? TROUSER_FIT[garment.trouserFit].baselineOffset
      : 0.0;
    return effectiveSizeRank(garment) - getBrandOffset(garment.brand) + trouserOffset;
  }

  function computeNormalizedSpread(items) {
    if (items.length < 2) return 0.0;
    const ranks = items.map(normalizedVarianceRank);
    return Math.max(...ranks) - Math.min(...ranks);
  }

  function hasHighWardrobeVariance(wardrobe, target) {
    if (wardrobe.length < 2) return false;
    const targetZone = getBodyZone(target.category);
    if (targetZone === BODY_ZONE.UPPER) {
      const upper = wardrobe.filter(g => getBodyZone(g.category) === BODY_ZONE.UPPER);
      const pool = upper.length >= 2
        ? upper
        : wardrobe.filter(g => getBodyZone(g.category) !== BODY_ZONE.LOWER);
      return computeNormalizedSpread(pool) >= 1.5;
    }
    if (targetZone === BODY_ZONE.LOWER) {
      const lower = wardrobe.filter(g => getBodyZone(g.category) === BODY_ZONE.LOWER);
      const pool = lower.length >= 2
        ? lower
        : wardrobe.filter(g => getBodyZone(g.category) !== BODY_ZONE.UPPER);
      return computeNormalizedSpread(pool) >= 1.5;
    }
    if (target.silhouette === 'FITTED_PENCIL') {
      return computeNormalizedSpread(wardrobe) >= 1.5;
    }
    const fullBody = wardrobe.filter(g => getBodyZone(g.category) === BODY_ZONE.FULL_BODY);
    if (fullBody.length >= 2) {
      return computeNormalizedSpread(fullBody) >= 1.5;
    }
    const upper = wardrobe.filter(g => getBodyZone(g.category) === BODY_ZONE.UPPER);
    const lower = wardrobe.filter(g => getBodyZone(g.category) === BODY_ZONE.LOWER);
    return Math.max(computeNormalizedSpread(upper), computeNormalizedSpread(lower)) >= 1.5;
  }

  function calculateConfidence(wardrobe, historySignals, target, adjustedRank, recommendedSize) {
    let confidence = BASE_CONFIDENCE;
    const totalSamples = wardrobe.length + historySignals.length;

    if (totalSamples === 1) confidence -= 15;
    else if (totalSamples === 2) confidence -= 7;

    const hasSameCategory = wardrobe.some(g => g.category === target.category)
      || historySignals.some(g => g.category === target.category);
    if (!hasSameCategory) confidence -= 10;

    if (!isKnownBrand(target.brand)) confidence -= 10;

    confidence -= (FABRIC_STRETCH[target.stretch] || FABRIC_STRETCH.LOW).uncertaintyPenalty;

    if (Math.abs(adjustedRank - recommendedSize.rank) >= BORDERLINE_THRESHOLD) {
      confidence -= 10;
    }

    if (hasHighWardrobeVariance(wardrobe, target)) confidence -= 10;

    if (historySignals.length > 0) {
      confidence += Math.min(6, historySignals.length * 2);
    }

    return Math.max(MIN_CONFIDENCE, Math.min(MAX_CONFIDENCE, confidence));
  }

  function findTightAreaHint(wardrobe) {
    const seen = new Set();
    const parts = [];
    for (const g of wardrobe) {
      if ((g.fitFeedback === 'TOO_TIGHT' || g.fitFeedback === 'SLIGHTLY_TIGHT')
          && g.fitArea && g.fitArea !== 'GENERAL' && g.fitArea !== 'LENGTH' && FIT_AREAS[g.fitArea]) {
        const label = FIT_AREAS[g.fitArea].polishLabel;
        if (!seen.has(label)) {
          seen.add(label);
          parts.push(label);
        }
      }
    }
    return parts.join(', ');
  }

  function resolveDecisionVerdict(wardrobe, profile, effectiveBodyType, target, alternativeSize, confidencePercent, confidenceLevel) {
    const rigidFitted = target.stretch === 'NONE'
      && (target.cut === 'SLIM' || target.silhouette === 'FITTED_PENCIL');

    const isTight = g => g.fitFeedback === 'TOO_TIGHT' || g.fitFeedback === 'SLIGHTLY_TIGHT';

    const upperConflict = getBodyZone(target.category) !== BODY_ZONE.LOWER
      && ((profile.braBandEu && profile.braCup && isFullBust(profile.braCup))
        || wardrobe.some(g => (g.fitArea === 'BUST' || g.fitArea === 'SHOULDERS') && isTight(g))
        || effectiveBodyType === 'INVERTED_TRIANGLE');

    const lowerConflict = (target.category === 'TROUSERS' || target.category === 'DRESS')
      && ((target.category === 'TROUSERS' && wardrobe.some(g => g.trouserFit && TROUSER_FIT[g.trouserFit]?.isRoomy))
        || wardrobe.some(g => g.fitArea === 'HIPS' && isTight(g))
        || effectiveBodyType === 'PEAR');

    if (confidencePercent < 50 || (rigidFitted && (confidencePercent < 62 || upperConflict || lowerConflict))) {
      return 'SKIP_HIGH_RISK';
    }
    if (alternativeSize != null || confidenceLevel !== 'HIGH' || hasHighWardrobeVariance(wardrobe, target)) {
      return 'TRY_TWO_SIZES';
    }
    return 'BUY';
  }

  function buildVerdictHeadline(verdict, recommendedSize, alternativeSize, genderMode) {
    const recLabel = sizeDisplayLabel(recommendedSize, genderMode);
    if (verdict === 'BUY') return `Bezpieczny zakup — bierz ${recLabel}`;
    if (verdict === 'TRY_TWO_SIZES') {
      return alternativeSize
        ? `Na granicy — zamów ${recLabel} i ${sizeDisplayLabel(alternativeSize, genderMode)}`
        : `Warto przymierzyć — weź ${recLabel} (umiarkowana pewność)`;
    }
    return `Wysokie ryzyko zwrotu — lepiej odpuść ten model (ew. przymierz ${recLabel})`;
  }

  function recommend({ wardrobe, history = [], profile = null, preference = 'REGULAR', target }) {
    if (!Array.isArray(wardrobe) || wardrobe.length === 0) {
      throw new Error('Najpierw dodaj przynajmniej 1 ubranie ze swojej szafy.');
    }
    const normWardrobe = wardrobe.map(normalizeGarment);
    const historySignals = toLearnedSignals(history);
    const normProfile = normalizeProfile(profile);
    const normTarget = normalizeTargetProduct(target);
    const prefObj = FIT_PREFERENCE[preference] || FIT_PREFERENCE.REGULAR;

    const effectiveBodyType = resolveEffectiveBodyType(normProfile, normWardrobe);
    const baselineRank = calculateWeightedBaseline(normWardrobe, historySignals, normTarget, normProfile);
    const targetBrandOffset = getBrandOffset(normTarget.brand);
    const silhouetteOffset = calculateSilhouetteBodyOffset(effectiveBodyType, normTarget);
    const braBustOffset = calculateBraBustOffset(normProfile, normTarget);
    const waistHipOffset = calculateWaistHipMeasurementOffset(normProfile, effectiveBodyType, normTarget);

    const adjustedRank = baselineRank
      + targetBrandOffset
      + (GARMENT_CUTS[normTarget.cut] || GARMENT_CUTS.REGULAR).cutOffset
      + (FABRIC_STRETCH[normTarget.stretch] || FABRIC_STRETCH.LOW).stretchOffset
      + silhouetteOffset
      + braBustOffset
      + waistHipOffset
      + prefObj.preferenceOffset;

    const roundedRank = Math.round(adjustedRank);
    const recommendedSize = sizeFromRank(roundedRank);
    const alternativeSize = resolveAlternativeSize(adjustedRank, recommendedSize);

    const confidencePercent = calculateConfidence(normWardrobe, historySignals, normTarget, adjustedRank, recommendedSize);
    const confidenceLevel = confidenceLevelFromPercent(confidencePercent);
    const tightAreaHint = findTightAreaHint(normWardrobe);

    const primaryFitDescription = buildPrimaryFitDescription(
      recommendedSize, alternativeSize, confidenceLevel, normTarget, tightAreaHint, normProfile.genderMode
    );
    const alternativeFitDescription = buildAlternativeFitDescription(
      recommendedSize, alternativeSize, normTarget, tightAreaHint, normProfile.genderMode
    );
    const styleMatchAdvice = buildStyleMatchAdvice(
      normProfile.bodyType, effectiveBodyType, normTarget, normProfile.genderMode
    );
    const lengthAdvice = buildLengthAdvice(normProfile.heightCm, normWardrobe, normTarget, normProfile.genderMode);
    const colorAdvice = buildColorAdvice(normTarget.color, normProfile);
    const riskNotes = buildRiskNotes(normWardrobe, historySignals, normTarget, tightAreaHint, normProfile);
    const decisionVerdict = resolveDecisionVerdict(
      normWardrobe, normProfile, effectiveBodyType, normTarget, alternativeSize, confidencePercent, confidenceLevel
    );
    const verdictHeadline = buildVerdictHeadline(
      decisionVerdict, recommendedSize, alternativeSize, normProfile.genderMode
    );

    return {
      analyzedProduct: normTarget,
      recommendation: {
        recommendedSize: recommendedSize.name,
        alternativeSize: alternativeSize ? alternativeSize.name : null,
        confidencePercent,
        confidenceLevel,
        decisionVerdict,
        verdictHeadline,
        primaryFitDescription,
        alternativeFitDescription,
        styleMatchAdvice,
        lengthAdvice,
        colorAdvice,
        riskNotes
      }
    };
  }

  function suggestBestClothingChoices(wardrobe, profile) {
    const normProfile = normalizeProfile(profile);
    const normWardrobe = Array.isArray(wardrobe) ? wardrobe.map(normalizeGarment) : [];
    const effectiveBodyType = resolveEffectiveBodyType(normProfile, normWardrobe);
    return suggestBestClothingChoicesFromType(effectiveBodyType, normProfile);
  }

  function scoreForComparison(rec, colorScore) {
    const safety = (FIT_DECISION_VERDICTS[rec.decisionVerdict] || FIT_DECISION_VERDICTS.TRY_TWO_SIZES).safetyScore;
    return safety * 1000 + rec.confidencePercent * 10 + colorScore * 35 - (rec.riskNotes?.length || 0);
  }

  function buildWinnerSummary(winnerLabel, win, lose, winColorScore, loseColorScore, genderMode) {
    const colorTag = win.analyzedProduct.color ? ` (${win.analyzedProduct.color})` : '';
    const reason = (winColorScore > loseColorScore
        && win.recommendation.decisionVerdict === lose.recommendation.decisionVerdict
        && Math.abs(win.recommendation.confidencePercent - lose.recommendation.confidencePercent) <= 3)
      ? `lepiej dobrany kolor do Twojego profilu i pewne dopasowanie (${win.recommendation.confidencePercent}%)`
      : `mniejsze ryzyko zwrotu (${win.recommendation.confidencePercent}% vs ${lose.recommendation.confidencePercent}%)`;
    return `Wygrywa Opcja ${winnerLabel} (${win.analyzedProduct.brand}${colorTag} · ${sizeDisplayLabel(win.recommendation.recommendedSize, genderMode)}) — ${reason}.`;
  }

  function compareProducts({ wardrobe, history = [], profile = null, preference = 'REGULAR', targetA, targetB }) {
    const normProfile = normalizeProfile(profile);
    const optionA = recommend({ wardrobe, history, profile: normProfile, preference, target: targetA });
    const optionB = recommend({ wardrobe, history, profile: normProfile, preference, target: targetB });

    const colorScoreA = scoreColorMatch(optionA.analyzedProduct.color, normProfile);
    const colorScoreB = scoreColorMatch(optionB.analyzedProduct.color, normProfile);
    const scoreA = scoreForComparison(optionA.recommendation, colorScoreA);
    const scoreB = scoreForComparison(optionB.recommendation, colorScoreB);

    let winner = 'TIE';
    let summary = 'Remis — oba produkty mają bardzo podobny poziom dopasowania i ryzyka.';
    if (scoreA > scoreB) {
      winner = 'A';
      summary = buildWinnerSummary('A', optionA, optionB, colorScoreA, colorScoreB, normProfile.genderMode);
    } else if (scoreB > scoreA) {
      winner = 'B';
      summary = buildWinnerSummary('B', optionB, optionA, colorScoreB, colorScoreA, normProfile.genderMode);
    }

    return { optionA, optionB, winner, summary };
  }

  // =========================================================================
  // 7. RuleBasedProductDescriptionParser + Wardrobe Order Importer
  // =========================================================================

  const PARSER_KNOWN_BRANDS = [
    'Mohito', 'Reserved', 'Zara', 'Mango', 'Stradivarius', 'Bershka',
    'Pull&Bear', 'Sinsay', 'H&M', 'House', 'Cropp', 'Massimo Dutti', 'Medicine',
    "Levi's", 'Nike', 'Adidas', 'Tommy Hilfiger', 'Ralph Lauren',
    'Jack & Jones', 'Vistula', 'Bytom', 'Lancerto', 'COS'
  ];

  const ELASTANE_REGEX = /(\d{1,2})\s*%\s*(?:elastan|elastane|spandex|lycra)/i;
  const MODEL_HEIGHT_REGEX = /model[a-ząćęłńóśźż]*\s*(?:ma\s*|wzrost[a-ząćęłńóśźż]*\s*)?(\d{3})\s*cm/i;
  const SIZE_TOKEN_REGEX = /\b(XXL|XL|XS|S|M|L|34|36|38|40|42|44|46|48|50|52|54)\b/i;

  function containsAny(text, keywords) {
    return keywords.some(kw => text.includes(kw));
  }

  function parseDescriptionRuleBased(rawDescription) {
    if (!rawDescription || !String(rawDescription).trim()) {
      throw new Error('Wklej opis produktu ze sklepu przed sprawdzeniem rozmiaru.');
    }
    const text = String(rawDescription).toLowerCase();

    let brand = 'Unknown';
    for (const b of PARSER_KNOWN_BRANDS) {
      if (text.includes(b.toLowerCase())) {
        brand = b;
        break;
      }
    }

    let category = 'TOP';
    if (containsAny(text, ['sukienk', 'dress'])) category = 'DRESS';
    else if (containsAny(text, ['marynark', 'żakiet', 'zakiet', 'blazer'])) category = 'BLAZER';
    else if (containsAny(text, ['spodnie', 'jeans', 'dżins', 'trousers', 'pants'])) category = 'TROUSERS';
    else if (containsAny(text, ['spódnic', 'spodnic', 'skirt'])) category = 'SKIRT';
    else if (containsAny(text, ['płaszcz', 'plaszcz', 'kurtk', 'coat', 'jacket'])) category = 'COAT';
    else if (containsAny(text, ['bluzk', 'blouse'])) category = 'BLOUSE';
    else if (containsAny(text, ['t-shirt', 'tshirt', 'koszulk', 'polo', 'sweter', 'golf', 'bluza', 'bluzę', 'top'])) category = 'TOP';
    else if (containsAny(text, ['koszul', 'shirt'])) category = 'SHIRT';

    let cut = 'REGULAR';
    if (containsAny(text, ['oversize', 'luźny', 'luzny', 'boxy', 'relaxed', 'swobodn'])) cut = 'OVERSIZE';
    else if (containsAny(text, ['dopasowan', 'ołówkow', 'olowkow', 'slim', 'fitted', 'obcis', 'taliowan'])) cut = 'SLIM';

    let silhouette = 'STRAIGHT';
    if (containsAny(text, ['kopertow', 'wiązana', 'wiazana', 'wrap'])) silhouette = 'WRAP';
    else if (containsAny(text, ['rozkloszowan', 'trapezow', 'litera a', 'a-line', 'flared', 'plisowan'])) silhouette = 'FLARED_A_LINE';
    else if (containsAny(text, ['ołówkow', 'olowkow', 'dopasowan', 'slim', 'fitted'])) silhouette = 'FITTED_PENCIL';
    else if (cut === 'OVERSIZE') silhouette = 'OVERSIZE';

    let stretch = 'LOW';
    const elMatch = text.match(ELASTANE_REGEX);
    if (elMatch) {
      stretch = parseInt(elMatch[1], 10) >= 5 ? 'HIGH' : 'LOW';
    } else if (containsAny(text, ['dzianin', 'jersey', 'elastyczn', 'stretch', 'ściągacz'])) {
      stretch = 'HIGH';
    } else if (containsAny(text, ['100% bawełna', '100% bawelna', '100% len', '100% wiskoza', 'bez elastanu', 'sztywn'])) {
      stretch = 'NONE';
    }

    let modelHeightCm = null;
    const hMatch = text.match(MODEL_HEIGHT_REGEX);
    if (hMatch) {
      const h = parseInt(hMatch[1], 10);
      if (h >= 145 && h <= 200) modelHeightCm = h;
    }

    const singleLine = String(rawDescription).replace(/\s+/g, ' ').trim();
    const name = singleLine.length <= 60 ? singleLine : `${singleLine.slice(0, 57)}...`;

    return normalizeTargetProduct({
      brand, name, category, cut, stretch, silhouette, modelHeightCm, color: null
    });
  }

  function extractSizeToken(text, genderMode = 'WOMEN') {
    const match = String(text || '').match(SIZE_TOKEN_REGEX);
    if (!match) return 'M';
    const token = match[1].toUpperCase();
    if (token === 'XS' || token === '34') return 'XS';
    if (token === 'S' || token === '36' || token === '46') return 'S';
    if (token === 'M' || token === '38' || token === '48') return 'M';
    if (token === 'L' || token === '40' || token === '50') return 'L';
    if (token === 'XL' || token === '42' || token === '52') return 'XL';
    if (token === 'XXL' || token === '54') return 'XXL';
    if (token === '44') return genderMode === 'MEN' ? 'XS' : 'XXL';
    return 'M';
  }

  function parseWardrobeImportLines(rawText, genderMode = 'WOMEN') {
    const segments = String(rawText || '').split(/[\r\n;]+/);
    const imported = [];
    for (const rawSeg of segments) {
      const seg = rawSeg.trim();
      if (!seg) continue;
      const parsed = parseDescriptionRuleBased(seg);
      const hasKnownBrand = parsed.brand && parsed.brand.toLowerCase() !== 'unknown';
      const hasExplicitSize = SIZE_TOKEN_REGEX.test(seg);
      if (!hasKnownBrand && !hasExplicitSize) continue;

      let brand = hasKnownBrand ? parsed.brand : '';
      if (!brand) {
        const cleaned = seg.replace(/^[-*•\d.)\s]+/, '').trim();
        brand = (cleaned.split(/[:\-–,\s]+/)[0] || '').trim();
      }
      if (!brand) continue;

      const lower = seg.toLowerCase();
      let fitFeedback = 'PERFECT';
      if (lower.includes('lekko ciasn')) fitFeedback = 'SLIGHTLY_TIGHT';
      else if (lower.includes('za ciasn') || lower.includes('opina') || lower.includes('za mał')) fitFeedback = 'TOO_TIGHT';
      else if (lower.includes('lekko luźn') || lower.includes('lekko luzn')) fitFeedback = 'SLIGHTLY_LOOSE';
      else if (lower.includes('za luźn') || lower.includes('za luzn') || lower.includes('za duż')) fitFeedback = 'TOO_LOOSE';

      const returnedDueToFit = lower.includes('zwrot') || lower.includes('odesł') || lower.includes('odesl');
      imported.push({
        brand,
        category: parsed.category,
        size: extractSizeToken(seg, genderMode),
        fitFeedback,
        fitArea: 'GENERAL',
        returnedDueToFit,
        trouserFit: null,
        silhouette: null,
        fabricType: null,
        stretch: null,
        length: null
      });
    }
    if (!imported.length) {
      throw new Error('Nie rozpoznano żadnej marki ani rozmiaru. Wpisz np. „Zara marynarka M”.');
    }
    return imported;
  }

  const api = {
    STANDARD_SIZES,
    STANDARD_SIZE_LIST,
    FABRIC_TYPES,
    FIT_DECISION_VERDICTS,
    getKnownBrands,
    getBrandOffsetsMap,
    getBrandOffset,
    getBaseBrandOffset,
    getLearnedBrandDelta,
    isKnownBrand,
    computeGlobalBrandCalibration,
    applyGlobalBrandCalibration,
    clearGlobalBrandCalibration,
    getGlobalCalibrationSummary,
    normalizeProfile,
    inferBodyTypeFromMeasurements,
    sizeDisplayLabel,
    scoreColorMatch,
    buildColorAdvice,
    recommend,
    compareProducts,
    suggestBestClothingChoices,
    parseDescriptionRuleBased,
    parseWardrobeImportLines
  };

  if (typeof window !== 'undefined') {
    window.WardrobeEngine = api;
  }
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  }
})();
