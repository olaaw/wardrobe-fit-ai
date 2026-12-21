(() => {
  'use strict';

  const STATE_STORAGE_KEY = 'wardrobe_pwa_state_v1';
  const THEME_STORAGE_KEY = 'wardrobeTheme';
  const INTRO_SEEN_SESSION_KEY = 'wardrobe_intro_opened_v1';
  const SHARE_SIGNALS_STORAGE_KEY = 'wardrobe_share_signals_v1';
  const CUSTOM_BRAND_VALUE = '__CUSTOM__';

  const SIZE_ORDER = ['XS', 'S', 'M', 'L', 'XL', 'XXL'];
  const FEEDBACK_RANK_SHIFT = {
    TOO_TIGHT: 1.0, SLIGHTLY_TIGHT: 0.5, PERFECT: 0.0, SLIGHTLY_LOOSE: -0.5, TOO_LOOSE: -1.0
  };

  const SIZE_LABELS_BY_GENDER = {
    WOMEN: { XS: 'XS (34)', S: 'S (36)', M: 'M (38)', L: 'L (40)', XL: 'XL (42)', XXL: 'XXL (44)' },
    MEN: { XS: 'XS (44)', S: 'S (46)', M: 'M (48)', L: 'L (50)', XL: 'XL (52)', XXL: 'XXL (54)' }
  };

  const CATEGORY_OPTIONS_BY_GENDER = {
    WOMEN: [
      { value: 'DRESS', label: 'Sukienka' },
      { value: 'TOP', label: 'T-shirt / Top' },
      { value: 'BLOUSE', label: 'Bluzka' },
      { value: 'SHIRT', label: 'Koszula' },
      { value: 'BLAZER', label: 'Marynarka' },
      { value: 'TROUSERS', label: 'Spodnie' },
      { value: 'SKIRT', label: 'Spódnica' },
      { value: 'COAT', label: 'Płaszcz' }
    ],
    MEN: [
      { value: 'TOP', label: 'T-shirt / Polo' },
      { value: 'SHIRT', label: 'Koszula' },
      { value: 'BLAZER', label: 'Marynarka' },
      { value: 'TROUSERS', label: 'Spodnie / Jeansy' },
      { value: 'COAT', label: 'Kurtka / Płaszcz' }
    ]
  };

  const QUICK_EXAMPLES_BY_GENDER = {
    WOMEN: [
      { label: 'Zara · Marynarka', brand: 'Zara', name: 'Marynarka wełniana oversize', category: 'BLAZER', silhouette: 'OVERSIZE', cut: 'OVERSIZE', stretch: 'NONE', color: 'beżowy' },
      { label: 'H&M · Jeansy', brand: 'H&M', name: 'Jeansy straight fit', category: 'TROUSERS', silhouette: 'STRAIGHT', cut: 'REGULAR', stretch: 'LOW', color: 'niebieski denim' },
      { label: 'Mango · Sukienka', brand: 'Mango', name: 'Sukienka kopertowa', category: 'DRESS', silhouette: 'WRAP', cut: 'SLIM', stretch: 'LOW', color: 'oliwkowy' }
    ],
    MEN: [
      { label: 'Zara · Marynarka', brand: 'Zara', name: 'Marynarka slim fit', category: 'BLAZER', silhouette: 'FITTED_PENCIL', cut: 'SLIM', stretch: 'LOW', color: 'granatowy' },
      { label: "Levi's · Jeansy", brand: "Levi's", name: 'Jeansy 501 regular', category: 'TROUSERS', silhouette: 'STRAIGHT', cut: 'REGULAR', stretch: 'NONE', color: 'denim' },
      { label: 'COS · Koszula', brand: 'COS', name: 'Koszula bawełniana oversize', category: 'SHIRT', silhouette: 'OVERSIZE', cut: 'OVERSIZE', stretch: 'NONE', color: 'ecru' }
    ]
  };

  const categoryLabels = {
    DRESS: 'Sukienka', TOP: 'T-shirt / Top', BLOUSE: 'Bluzka', SHIRT: 'Koszula', BLAZER: 'Marynarka',
    TROUSERS: 'Spodnie', SKIRT: 'Spódnica', COAT: 'Płaszcz'
  };
  const cutLabels = { SLIM: 'dopasowany', REGULAR: 'standardowy', OVERSIZE: 'luźny' };
  const stretchLabels = { NONE: 'bez elastanu', LOW: 'niska elastyczność', HIGH: 'elastyczny materiał' };
  const feedbackLabels = {
    TOO_TIGHT: 'za ciasne', SLIGHTLY_TIGHT: 'lekko za ciasne', PERFECT: 'idealne',
    SLIGHTLY_LOOSE: 'lekko za luźne', TOO_LOOSE: 'za luźne'
  };
  const areaLabels = {
    GENERAL: '', BUST: ' · w biuście', SHOULDERS: ' · w ramionach',
    WAIST: ' · w talii', HIPS: ' · w biodrach', LENGTH: ' · na długość'
  };
  const trouserFitLabels = {
    SKINNY: 'Skinny / Rurki',
    SLIM: 'Slim / Tapered',
    STRAIGHT: 'Proste',
    MOM_CARROT: 'Mom fit / Carrot',
    WIDE_LEG: 'Wide-leg / Palazzo',
    CHINO_TAILORED: 'Chino / Garniturowe'
  };
  const silhouetteShortLabels = {
    FITTED_PENCIL: 'Dopasowany',
    FLARED_A_LINE: 'Rozkloszowany',
    WRAP: 'Kopertowy',
    STRAIGHT: 'Prosty',
    OVERSIZE: 'Oversize'
  };
  const fabricTypeShortLabels = {
    COTTON_RIGID: 'Bawełna',
    LINEN: 'Len',
    DENIM_RIGID: 'Jeans 100%',
    DENIM_STRETCH: 'Jeans stretch',
    VISCOSE_FLOWY: 'Wiskoza/satyna',
    WOOL_STRUCTURED: 'Wełna/garnit.',
    POLYESTER_BLEND: 'Z elastanem',
    KNIT_ELASTIC: 'Dzianina',
    LEATHER_FAUX: 'Skóra'
  };
  const stretchShortLabels = { NONE: 'Sztywny', LOW: 'Lekki stretch', HIGH: 'Elastyczny' };
  const lengthShortLabels = { SHORT: 'Krótka', REGULAR: 'Midi/Std', LONG: 'Długa' };
  const bodyTypeLabels = {
    UNKNOWN: 'Dobierana z Twojej szafy',
    HOURGLASS: 'Klepsydra',
    PEAR: 'Gruszka',
    APPLE: 'Jabłko',
    INVERTED_TRIANGLE: 'Szersze ramiona / biust',
    RECTANGLE: 'Prosta / atletyczna'
  };
  const colorUndertoneLabels = { UNKNOWN: 'Nie podano', WARM: 'Ciepła', COOL: 'Chłodna', NEUTRAL: 'Neutralna' };
  const colorSeasonLabels = { UNKNOWN: '', SPRING: 'Wiosna', SUMMER: 'Lato', AUTUMN: 'Jesień', WINTER: 'Zima' };

  // =========================================================================
  // Persistent App State (instant load from localStorage + Supabase sync)
  // =========================================================================

  function createDefaultState() {
    return {
      wardrobe: [],
      profile: window.WardrobeEngine.normalizeProfile({ genderMode: 'WOMEN' }),
      history: [],
      customBrands: [],
      deletedWardrobeIds: [],
      genderMode: 'WOMEN'
    };
  }

  function sanitizeLoadedState(raw) {
    const base = createDefaultState();
    if (!raw || typeof raw !== 'object') return base;
    const genderMode = raw.genderMode === 'MEN' || raw.profile?.genderMode === 'MEN' ? 'MEN' : 'WOMEN';
    return {
      wardrobe: Array.isArray(raw.wardrobe) ? raw.wardrobe : [],
      profile: window.WardrobeEngine.normalizeProfile({ ...(raw.profile || {}), genderMode }),
      history: Array.isArray(raw.history) ? raw.history : [],
      customBrands: Array.isArray(raw.customBrands) ? raw.customBrands.filter(Boolean) : [],
      deletedWardrobeIds: Array.isArray(raw.deletedWardrobeIds) ? raw.deletedWardrobeIds.filter(Boolean).slice(0, 60) : [],
      genderMode
    };
  }

  function loadLocalState() {
    try {
      const raw = localStorage.getItem(STATE_STORAGE_KEY);
      if (!raw) return createDefaultState();
      return sanitizeLoadedState(JSON.parse(raw));
    } catch {
      return createDefaultState();
    }
  }

  let state = loadLocalState();
  let activeMode = 'VISION';
  let analyzedTargetFromVision = null;
  const compareVisionState = { A: null, B: null };
  let lastRecommendationId = state.history[0]?.id || null;
  let initialRouteApplied = false;

  const baseBrands = window.WardrobeEngine.getKnownBrands();
  const brandOffsets = window.WardrobeEngine.getBrandOffsetsMap();
  let sizeLabels = { ...SIZE_LABELS_BY_GENDER[state.genderMode] };

  function saveState({ syncCloud = true } = {}) {
    try {
      localStorage.setItem(STATE_STORAGE_KEY, JSON.stringify(state));
    } catch (err) {
      console.error('localStorage save error:', err);
    }
    if (syncCloud && window.WardrobeCloud) {
      window.WardrobeCloud.schedulePush();
    }
  }

  function generateId() {
    return `${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`;
  }

  function escapeHtml(val) {
    return String(val ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  // =========================================================================
  // Navigation & Theme
  // =========================================================================

  function switchView(view) {
    const views = { STUDIO: 'viewStudio', WARDROBE: 'viewWardrobe', HISTORY: 'viewHistory' };
    const pills = { STUDIO: 'navStudio', WARDROBE: 'navWardrobe', HISTORY: 'navHistory' };
    Object.keys(views).forEach(k => {
      document.getElementById(views[k])?.classList.toggle('hidden', k !== view);
      document.getElementById(pills[k])?.classList.toggle('active', k === view);
    });
    document.getElementById('dnaStrip')?.classList.toggle('hidden', view !== 'STUDIO');
    document.getElementById('conciergeHero')?.classList.toggle('hidden', view !== 'STUDIO');
  }

  function applyTheme(theme) {
    const isDark = theme === 'dark';
    document.documentElement.setAttribute('data-theme', isDark ? 'dark' : 'light');
    localStorage.setItem(THEME_STORAGE_KEY, isDark ? 'dark' : 'light');
    const btn = document.getElementById('themeToggleBtn');
    if (btn) btn.textContent = isDark ? '☀️' : '🌙';
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) metaTheme.setAttribute('content', isDark ? '#1A1715' : '#D8CDBC');
  }

  function toggleTheme() {
    const current = document.documentElement.getAttribute('data-theme') === 'dark' ? 'dark' : 'light';
    applyTheme(current === 'dark' ? 'light' : 'dark');
  }

  // =========================================================================
  // Brands
  // =========================================================================

  function mergeBrands(primary, custom) {
    const seen = new Set();
    const merged = [];
    [...primary, ...custom].forEach(b => {
      const trimmed = (b || '').trim();
      if (!trimmed) return;
      const key = trimmed.toLowerCase();
      if (!seen.has(key)) {
        seen.add(key);
        merged.push(trimmed);
      }
    });
    return merged.sort((a, b) => a.localeCompare(b, 'pl', { sensitivity: 'base' }));
  }

  function refreshBrandDropdowns() {
    const allBrands = mergeBrands(baseBrands, state.customBrands);
    const currentTarget = getBrandValue('tBrandSelect', 'tBrandCustom') || 'Zara';
    const currentWardrobe = getBrandValue('wBrandSelect', 'wBrandCustom') || '';
    populateBrandSelect('wBrandSelect', 'wBrandCustom', allBrands, currentWardrobe);
    populateBrandSelect('tBrandSelect', 'tBrandCustom', allBrands, currentTarget);
    const datalist = document.getElementById('brandSuggestionsList');
    if (datalist) {
      datalist.innerHTML = allBrands.map(b => `<option value="${escapeHtml(b)}">`).join('');
    }
  }

  function saveCustomBrand(brand) {
    const trimmed = (brand || '').trim();
    if (!trimmed || trimmed.toLowerCase() === 'unknown') return;
    if (baseBrands.some(b => b.toLowerCase() === trimmed.toLowerCase())) return;
    if (!state.customBrands.some(b => b.toLowerCase() === trimmed.toLowerCase())) {
      state.customBrands.push(trimmed);
      refreshBrandDropdowns();
    }
  }

  function updateBrandBadge() {
    const badgeBox = document.getElementById('wBrandBadge');
    const select = document.getElementById('wBrandSelect');
    if (!badgeBox || !select) return;
    if (!select.value) {
      badgeBox.innerHTML = '';
      return;
    }
    if (select.value === CUSTOM_BRAND_VALUE) {
      badgeBox.innerHTML = '<span class="brand-badge custom">Użyjemy standardowej rozmiarówki</span>';
      return;
    }
    const isCalibrated = baseBrands.some(b => b.toLowerCase() === select.value.toLowerCase());
    badgeBox.innerHTML = isCalibrated
      ? '<span class="brand-badge calibrated">✓ Znamy rozmiarówkę tej marki</span>'
      : '<span class="brand-badge custom">Użyjemy standardowej rozmiarówki</span>';
  }

  function setupBrandSelector(selectId, customInputId) {
    const select = document.getElementById(selectId);
    const customInput = document.getElementById(customInputId);
    if (!select || !customInput) return;
    select.addEventListener('change', () => {
      const isCustom = select.value === CUSTOM_BRAND_VALUE;
      customInput.classList.toggle('hidden', !isCustom);
      customInput.required = isCustom && select.required;
      if (isCustom) customInput.focus();
      else customInput.value = '';
      if (selectId === 'wBrandSelect') updateBrandBadge();
    });
  }

  function populateBrandSelect(selectId, customInputId, brands, defaultValue) {
    const select = document.getElementById(selectId);
    if (!select) return;
    select.innerHTML = '';
    if (!defaultValue) {
      const placeholder = document.createElement('option');
      placeholder.value = '';
      placeholder.disabled = true;
      placeholder.selected = true;
      placeholder.textContent = 'Wybierz markę...';
      select.appendChild(placeholder);
    }
    brands.forEach(brand => {
      const opt = document.createElement('option');
      opt.value = brand;
      opt.textContent = brand;
      select.appendChild(opt);
    });
    const customOpt = document.createElement('option');
    customOpt.value = CUSTOM_BRAND_VALUE;
    customOpt.textContent = '+ Dodaj swoją markę...';
    select.appendChild(customOpt);
    if (defaultValue) setBrandValue(selectId, customInputId, defaultValue);
  }

  function getBrandValue(selectId, customInputId) {
    const select = document.getElementById(selectId);
    if (!select) return '';
    return select.value === CUSTOM_BRAND_VALUE
      ? (document.getElementById(customInputId)?.value || '').trim()
      : select.value;
  }

  function setBrandValue(selectId, customInputId, brand) {
    const select = document.getElementById(selectId);
    const customInput = document.getElementById(customInputId);
    if (!select || !customInput) return;
    if (!brand) {
      select.value = '';
      customInput.classList.add('hidden');
      customInput.required = false;
      customInput.value = '';
      if (selectId === 'wBrandSelect') updateBrandBadge();
      return;
    }
    const normalized = brand.trim().toLowerCase();
    const match = Array.from(select.options).find(
      opt => opt.value !== CUSTOM_BRAND_VALUE && opt.value.toLowerCase() === normalized
    );
    if (match) {
      select.value = match.value;
      customInput.classList.add('hidden');
      customInput.required = false;
      customInput.value = '';
    } else {
      select.value = CUSTOM_BRAND_VALUE;
      customInput.classList.remove('hidden');
      customInput.required = select.required;
      customInput.value = brand;
    }
    if (selectId === 'wBrandSelect') updateBrandBadge();
  }

  function getBrandOffsetValue(brandName) {
    if (!brandName) return 0;
    const key = Object.keys(brandOffsets).find(k => k.toLowerCase() === brandName.trim().toLowerCase());
    return key ? brandOffsets[key] : 0;
  }

  function formatRankToSizeRange(rank) {
    const clamped = Math.max(1, Math.min(SIZE_ORDER.length, rank));
    const lowerIdx = Math.floor(clamped) - 1;
    const upperIdx = Math.ceil(clamped) - 1;
    const frac = clamped - Math.floor(clamped);
    if (frac >= 0.3 && frac <= 0.7 && lowerIdx !== upperIdx) {
      return `${SIZE_ORDER[lowerIdx]}/${SIZE_ORDER[upperIdx]}`;
    }
    return SIZE_ORDER[Math.round(clamped) - 1];
  }

  function buildCrossBrandHint(item) {
    const idx = SIZE_ORDER.indexOf(item.size);
    if (idx < 0) return '';
    const itemRank = idx + 1;
    const itemOffset = getBrandOffsetValue(item.brand);
    const feedbackShift = FEEDBACK_RANK_SHIFT[item.fitFeedback] || 0;
    const userBaseRank = itemRank - itemOffset + feedbackShift;

    const compareCandidates = ['H&M', 'Zara', 'Mohito', 'Reserved'];
    const parts = [];
    for (const targetBrand of compareCandidates) {
      if (targetBrand.toLowerCase() === (item.brand || '').trim().toLowerCase()) continue;
      const targetOffset = getBrandOffsetValue(targetBrand);
      const equivalentSize = formatRankToSizeRange(userBaseRank + targetOffset);
      parts.push(`${targetBrand} ${equivalentSize}`);
      if (parts.length === 2) break;
    }
    return parts.length ? `Odpowiednik: ${parts.join(' · ')}` : '';
  }

  // =========================================================================
  // Gender Mode & Dynamic Selectors
  // =========================================================================

  function populateCategorySelect(selectId, options) {
    const select = document.getElementById(selectId);
    if (!select) return;
    const current = select.value;
    select.innerHTML = '';
    options.forEach(o => {
      const opt = document.createElement('option');
      opt.value = o.value;
      opt.textContent = o.label;
      select.appendChild(opt);
    });
    if (options.some(o => o.value === current)) select.value = current;
  }

  function syncSilhouetteOptionsForCategory(catSelectId, silSelectId) {
    const catEl = document.getElementById(catSelectId);
    const silEl = document.getElementById(silSelectId);
    if (!catEl || !silEl) return;
    const cat = catEl.value;
    if (cat === 'DRESS' || cat === 'SKIRT') {
      populateCategorySelect(silSelectId, [
        { value: 'STRAIGHT', label: 'Prosty / klasyczny' },
        { value: 'FITTED_PENCIL', label: 'Dopasowany / ołówkowy' },
        { value: 'FLARED_A_LINE', label: 'Rozkloszowany / linia A' },
        { value: 'WRAP', label: 'Kopertowy / wiązany' },
        { value: 'OVERSIZE', label: 'Luźny / oversize' }
      ]);
    } else if (cat === 'TROUSERS') {
      populateCategorySelect(silSelectId, [
        { value: 'STRAIGHT', label: 'Proste (straight / regular)' },
        { value: 'FITTED_PENCIL', label: 'Dopasowane (slim / skinny)' },
        { value: 'FLARED_A_LINE', label: 'Szersze / wide-leg' },
        { value: 'OVERSIZE', label: 'Luźne / relaxed' }
      ]);
    } else {
      populateCategorySelect(silSelectId, [
        { value: 'STRAIGHT', label: 'Klasyczny (regular)' },
        { value: 'FITTED_PENCIL', label: 'Dopasowany (slim)' },
        { value: 'WRAP', label: 'Kopertowy / wiązany' },
        { value: 'OVERSIZE', label: 'Luźny / oversize' }
      ]);
    }
  }

  function toggleTrouserFitVisibility() {
    const cat = document.getElementById('wCategory')?.value || 'DRESS';
    const isTrousers = cat === 'TROUSERS';
    const showLength = cat === 'DRESS' || cat === 'SKIRT' || cat === 'TROUSERS' || cat === 'COAT';

    document.getElementById('wTrouserFitGroup')?.classList.toggle('hidden', !isTrousers);
    document.getElementById('wSilhouetteGroup')?.classList.toggle('hidden', isTrousers);
    document.getElementById('wLengthGroup')?.classList.toggle('hidden', !showLength);

    if (!isTrousers) {
      if (cat === 'DRESS' || cat === 'SKIRT') {
        populateCategorySelect('wSilhouette', [
          { value: 'STRAIGHT', label: 'Prosty / klasyczny' },
          { value: 'FITTED_PENCIL', label: 'Dopasowany / ołówkowy' },
          { value: 'FLARED_A_LINE', label: 'Rozkloszowany / linia A' },
          { value: 'WRAP', label: 'Kopertowy / wiązany' },
          { value: 'OVERSIZE', label: 'Luźny / oversize' }
        ]);
      } else {
        populateCategorySelect('wSilhouette', [
          { value: 'STRAIGHT', label: 'Klasyczny (regular)' },
          { value: 'FITTED_PENCIL', label: 'Dopasowany (slim)' },
          { value: 'OVERSIZE', label: 'Luźny / oversize' }
        ]);
      }
    }
  }

  function renderQuickExamples() {
    const container = document.getElementById('quickExampleChips');
    if (!container) return;
    const examples = QUICK_EXAMPLES_BY_GENDER[state.genderMode];
    container.innerHTML = examples.map((ex, idx) =>
      `<button type="button" class="example-chip" onclick="runQuickExample(${idx})">${escapeHtml(ex.label)}</button>`
    ).join('');
  }

  function setGenderMode(mode, persist = false) {
    const next = mode === 'MEN' ? 'MEN' : 'WOMEN';
    state.genderMode = next;
    state.profile.genderMode = next;
    if (next === 'MEN') {
      state.profile.braBandEu = null;
      state.profile.braCup = null;
    }

    document.getElementById('genderWomenBtn')?.classList.toggle('active', next === 'WOMEN');
    document.getElementById('genderMenBtn')?.classList.toggle('active', next === 'MEN');

    sizeLabels = { ...SIZE_LABELS_BY_GENDER[next] };
    document.querySelectorAll('#wSizePills .size-pill').forEach(btn => {
      btn.textContent = sizeLabels[btn.dataset.size] || btn.dataset.size;
    });

    const catOptions = CATEGORY_OPTIONS_BY_GENDER[next];
    populateCategorySelect('wCategory', catOptions);
    populateCategorySelect('tCategory', catOptions);
    populateCategorySelect('vCategory', catOptions);
    const compareCatOptions = [{ value: '', label: 'Auto (z AI/opisu)' }, ...catOptions];
    populateCategorySelect('compareCategoryA', compareCatOptions);
    populateCategorySelect('compareCategoryB', compareCatOptions);
    renderQuickExamples();

    document.getElementById('pBraCard')?.classList.toggle('hidden', next === 'MEN');
    const bustLabelEl = document.getElementById('pBustLabel');
    if (bustLabelEl) bustLabelEl.textContent = next === 'MEN' ? 'Klatka (cm)' : 'Biust (cm)';

    if (next === 'MEN') {
      trouserFitLabels.SKINNY = 'Skinny / Bardzo wąskie';
      trouserFitLabels.WIDE_LEG = 'Relaxed / Szerokie';
      populateCategorySelect('wTrouserFit', [
        { value: 'STRAIGHT', label: 'Proste (Regular / Straight)' },
        { value: 'SLIM', label: 'Slim / Tapered' },
        { value: 'SKINNY', label: 'Skinny / Bardzo wąskie' },
        { value: 'WIDE_LEG', label: 'Relaxed / Szerokie' },
        { value: 'CHINO_TAILORED', label: 'Chino / Garniturowe' }
      ]);
      categoryLabels.TOP = 'T-shirt / Polo';
      categoryLabels.SHIRT = 'Koszula';
      categoryLabels.TROUSERS = 'Spodnie / Jeansy';
      categoryLabels.COAT = 'Kurtka / Płaszcz';
      areaLabels.BUST = ' · w klatce piersiowej';
      const bustOpt = document.getElementById('wFitAreaBustOption');
      if (bustOpt) bustOpt.textContent = 'W klatce piersiowej';
      const wHint = document.getElementById('wardrobePhotoHint');
      if (wHint) wHint.placeholder = 'Opcjonalna podpowiedź, np. Zara koszula M';
      const rawDesc = document.getElementById('rawDescription');
      if (rawDesc) rawDesc.placeholder = 'np. Zara koszula slim fit, 98% bawełna, 2% elastan, model ma 184 cm i nosi L';
      populateCategorySelect('tSilhouette', [
        { value: 'FITTED_PENCIL', label: 'Slim Fit / Dopasowany' },
        { value: 'STRAIGHT', label: 'Regular / Klasyczny' },
        { value: 'OVERSIZE', label: 'Oversize / Luźny' },
        { value: 'FLARED_A_LINE', label: 'Relaxed / Szerszy dół' }
      ]);
      populateCategorySelect('pBodyType', [
        { value: 'UNKNOWN', label: 'Nie znam (z szafy / wymiarów)' },
        { value: 'RECTANGLE', label: 'Klasyczna / Prosta' },
        { value: 'INVERTED_TRIANGLE', label: 'Atletyczna / Szerokie ramiona (V)' },
        { value: 'APPLE', label: 'Pełniejsza w pasie' },
        { value: 'PEAR', label: 'Szersze biodra / uda' },
        { value: 'HOURGLASS', label: 'Proporcjonalna' }
      ]);
    } else {
      trouserFitLabels.SKINNY = 'Skinny / Rurki';
      trouserFitLabels.WIDE_LEG = 'Wide-leg / Palazzo';
      populateCategorySelect('wTrouserFit', [
        { value: 'STRAIGHT', label: 'Proste (Straight / Regular)' },
        { value: 'SKINNY', label: 'Skinny / Rurki' },
        { value: 'SLIM', label: 'Slim / Tapered' },
        { value: 'MOM_CARROT', label: 'Mom fit / Carrot' },
        { value: 'WIDE_LEG', label: 'Wide-leg / Palazzo' },
        { value: 'CHINO_TAILORED', label: 'Chino / Garniturowe' }
      ]);
      categoryLabels.TOP = 'T-shirt / Top';
      categoryLabels.BLOUSE = 'Bluzka';
      categoryLabels.SHIRT = 'Koszula';
      categoryLabels.TROUSERS = 'Spodnie';
      categoryLabels.COAT = 'Płaszcz';
      areaLabels.BUST = ' · w biuście';
      const bustOpt = document.getElementById('wFitAreaBustOption');
      if (bustOpt) bustOpt.textContent = 'W biuście';
      const wHint = document.getElementById('wardrobePhotoHint');
      if (wHint) wHint.placeholder = 'Opcjonalna podpowiedź, np. Zara sukienka M';
      const rawDesc = document.getElementById('rawDescription');
      if (rawDesc) rawDesc.placeholder = 'np. Mohito sukienka rozkloszowana, 98% bawełna, 2% elastan, modelka ma 176 cm i nosi S';
      populateCategorySelect('tSilhouette', [
        { value: 'FITTED_PENCIL', label: 'Ołówkowy / dopasowany' },
        { value: 'FLARED_A_LINE', label: 'Rozkloszowany / trapezowy' },
        { value: 'WRAP', label: 'Kopertowy / wiązany' },
        { value: 'STRAIGHT', label: 'Prosty' },
        { value: 'OVERSIZE', label: 'Oversize / luźny' }
      ]);
      populateCategorySelect('pBodyType', [
        { value: 'UNKNOWN', label: 'Nie znam (z szafy / wymiarów)' },
        { value: 'HOURGLASS', label: 'Klepsydra' },
        { value: 'PEAR', label: 'Gruszka' },
        { value: 'APPLE', label: 'Jabłko' },
        { value: 'INVERTED_TRIANGLE', label: 'Szersze ramiona / biust' },
        { value: 'RECTANGLE', label: 'Prosta / atletyczna' }
      ]);
    }

    toggleTrouserFitVisibility();
    renderAll();
    if (persist) {
      saveState();
    }
  }

  // =========================================================================
  // Rendering: Wardrobe, Profile, History
  // =========================================================================

  function renderDnaStrip() {
    const items = state.wardrobe;
    const navW = document.getElementById('navWardrobe');
    if (navW) navW.textContent = `Moja szafa (${items.length})`;
    const chips = document.getElementById('dnaChips');
    const sub = document.getElementById('dnaSubtitle');
    if (!chips || !sub) return;

    if (!items.length) {
      sub.textContent = 'Brak bazy odniesienia — załaduj przykład lub dodaj ulubione ubranie.';
      chips.innerHTML = '';
      return;
    }
    sub.textContent = 'Twoja baza odniesienia:';
    chips.innerHTML = items.slice(0, 4).map(item => {
      const isPerfect = item.fitFeedback === 'PERFECT';
      const fbText = feedbackLabels[item.fitFeedback] || item.fitFeedback;
      return `<span class="dna-chip"><span class="dna-dot ${isPerfect ? '' : 'warn'}"></span>${escapeHtml(item.brand)} · ${escapeHtml(sizeLabels[item.size] || item.size)} (${escapeHtml(fbText)})</span>`;
    }).join('') + (items.length > 4 ? `<span class="dna-chip">+${items.length - 4} więcej</span>` : '');
  }

  function renderWardrobeCoverage() {
    const box = document.getElementById('wardrobeCoverage');
    if (!box) return;
    const items = state.wardrobe;
    const hasUpper = items.some(i => ['TOP', 'BLOUSE', 'SHIRT', 'BLAZER', 'COAT', 'DRESS'].includes(i.category));
    const hasLower = items.some(i => ['TROUSERS', 'SKIRT', 'DRESS'].includes(i.category));
    const hint = hasUpper && hasLower
      ? 'Świetnie — pokrywasz górę i dół sylwetki.'
      : 'Dodaj górę i dół, aby zwiększyć pewność.';
    box.innerHTML = `
      <span class="coverage-pill ${hasUpper ? 'ok' : ''}">Góra ${hasUpper ? '✓' : '○'}</span>
      <span class="coverage-pill ${hasLower ? 'ok' : ''}">Dół ${hasLower ? '✓' : '○'}</span>
      <span class="muted">${hint}</span>
    `;
  }

  function renderWardrobe() {
    const items = state.wardrobe;
    renderDnaStrip();
    renderWardrobeCoverage();
    document.getElementById('goToStudioBtn')?.classList.toggle('hidden', items.length === 0);

    if (!initialRouteApplied) {
      initialRouteApplied = true;
      switchView(items.length === 0 ? 'WARDROBE' : 'STUDIO');
    }

    const container = document.getElementById('wardrobeList');
    if (!container) return;
    if (!items.length) {
      container.innerHTML = `
        <div style="text-align:center; padding: 16px 0;">
          <p class="muted" style="margin: 0 0 10px;">Brak ubrań w szafie. Użyj formularza obok lub załaduj przykładową szafę:</p>
          <button type="button" class="secondary" onclick="seedDemoWardrobe()">+ Załaduj przykładową szafę (1 klik)</button>
        </div>
      `;
      return;
    }

    container.innerHTML = '';
    items.forEach(item => {
      const div = document.createElement('div');
      div.className = 'item';
      const area = areaLabels[item.fitArea || 'GENERAL'] || '';
      const details = [];
      if (item.category === 'TROUSERS' && item.trouserFit && trouserFitLabels[item.trouserFit]) {
        details.push(trouserFitLabels[item.trouserFit]);
      } else if (item.silhouette && silhouetteShortLabels[item.silhouette]) {
        details.push(silhouetteShortLabels[item.silhouette]);
      }
      if (item.length && lengthShortLabels[item.length]) details.push(lengthShortLabels[item.length]);
      if (item.fabricType && fabricTypeShortLabels[item.fabricType]) details.push(fabricTypeShortLabels[item.fabricType]);
      else if (item.stretch && stretchShortLabels[item.stretch]) details.push(stretchShortLabels[item.stretch]);

      const detailTag = details.length ? ` (${escapeHtml(details.join(' · '))})` : '';
      const returnBadge = item.returnedDueToFit ? '<span class="return-pill">Zwrot</span>' : '';
      const crossHint = buildCrossBrandHint(item);
      const feedbackOptions = Object.entries(feedbackLabels)
        .map(([val, lbl]) => `<option value="${val}" ${item.fitFeedback === val ? 'selected' : ''}>${escapeHtml(lbl)}</option>`)
        .join('');
      const safeId = escapeHtml(item.id);
      div.innerHTML = `
        <div>
          <span><strong>${escapeHtml(item.brand)}</strong> · ${escapeHtml(categoryLabels[item.category] || item.category)}${detailTag} · <strong>${escapeHtml(sizeLabels[item.size] || item.size)}</strong>${escapeHtml(area)}${returnBadge}</span>
          ${crossHint ? `<span class="cross-brand-hint">${escapeHtml(crossHint)}</span>` : ''}
        </div>
        <div class="item-actions">
          <select class="inline-feedback-select" onchange="updateWardrobeFeedback('${safeId}', this.value)" aria-label="Zmień dopasowanie">
            ${feedbackOptions}
          </select>
          <button type="button" class="secondary" onclick="deleteWardrobe('${safeId}')">Usuń</button>
        </div>
      `;
      container.appendChild(div);
    });
  }

  function renderProfileSummary() {
    const box = document.getElementById('wardrobeProfileSummary');
    if (!box) return;
    const data = state.profile;
    const parts = [];
    parts.push(`Wzrost: <strong>${data.heightCm ? data.heightCm + ' cm' : 'Nie podano'}</strong>`);
    parts.push(`Sylwetka: <strong>${escapeHtml(bodyTypeLabels[data.bodyType || 'UNKNOWN'] || 'Z szafy')}</strong>`);
    if (state.genderMode === 'WOMEN' && data.braBandEu && data.braCup) {
      parts.push(`Biustonosz: <strong>${data.braBandEu}${escapeHtml(data.braCup)}</strong>`);
    }
    if (data.bustCm || data.waistCm || data.hipsCm) {
      const dims = [
        data.bustCm ? `${state.genderMode === 'MEN' ? 'klatka' : 'biust'} ${data.bustCm}` : null,
        data.waistCm ? `talia ${data.waistCm}` : null,
        data.hipsCm ? `biodra ${data.hipsCm}` : null
      ].filter(Boolean).join(' / ');
      parts.push(`Wymiary: <strong>${escapeHtml(dims)} cm</strong>`);
    }
    const tone = data.colorUndertone && data.colorUndertone !== 'UNKNOWN' ? colorUndertoneLabels[data.colorUndertone] : '';
    const season = data.colorSeason && data.colorSeason !== 'UNKNOWN' ? colorSeasonLabels[data.colorSeason] : '';
    if (tone || season) {
      parts.push(`Kolorystyka: <strong>${escapeHtml([tone, season].filter(Boolean).join(' · '))}</strong>`);
    }
    box.innerHTML = parts.join(' · ');
  }

  function renderProfileFields() {
    const data = state.profile;
    const setVal = (id, val) => { const el = document.getElementById(id); if (el) el.value = val; };
    setVal('pHeight', data.heightCm || '');
    setVal('pBodyType', data.bodyType || 'UNKNOWN');
    setVal('pBraBand', data.braBandEu ? String(data.braBandEu) : '');
    setVal('pBraCup', data.braCup || '');
    setVal('pBust', data.bustCm || '');
    setVal('pWaist', data.waistCm || '');
    setVal('pHips', data.hipsCm || '');
    setVal('pColorUndertone', data.colorUndertone || 'UNKNOWN');
    setVal('pColorSeason', data.colorSeason || 'UNKNOWN');

    renderProfileSummary();
    const choices = window.WardrobeEngine.suggestBestClothingChoices(state.wardrobe, state.profile);
    const list = document.getElementById('bestCutsList');
    if (list) list.innerHTML = choices.map(c => `<li>${escapeHtml(c)}</li>`).join('');
  }

  function renderHistory() {
    const items = state.history;
    if (items.length > 0) lastRecommendationId = items[0].id;
    const container = document.getElementById('historyList');
    if (!container) return;
    if (!items.length) {
      container.innerHTML = '<p class="muted">Brak zapisanych rekomendacji.</p>';
      return;
    }
    container.innerHTML = '';
    items.forEach(item => {
      const div = document.createElement('div');
      div.className = 'item';
      const outcome = item.actualOutcome ? ` · Wynik: <strong>${escapeHtml(item.actualOutcome)}</strong>` : '';
      const safeId = escapeHtml(item.id);
      div.innerHTML = `
        <span>
          <strong>${escapeHtml(item.targetBrand)}</strong> — ${escapeHtml(item.targetName)}
          → <strong>${escapeHtml(sizeLabels[item.recommendedSize] || item.recommendedSize)}</strong> (${item.confidencePercent}%)${outcome}
        </span>
        <span class="item-actions">
          <button type="button" class="secondary outcome-btn ${item.actualOutcome === 'PASUJE' ? 'active' : ''}" onclick="markOutcome('${safeId}', 'PASUJE')">Pasuje ✓</button>
          <button type="button" class="secondary outcome-btn ${item.actualOutcome === 'ZA_CIASNE' ? 'active' : ''}" onclick="markOutcome('${safeId}', 'ZA_CIASNE')">Za małe</button>
          <button type="button" class="secondary outcome-btn ${item.actualOutcome === 'ZA_LUZNE' ? 'active' : ''}" onclick="markOutcome('${safeId}', 'ZA_LUZNE')">Za duże</button>
          <button type="button" class="secondary outcome-btn ${item.actualOutcome === 'ZWROT' ? 'active' : ''}" onclick="markOutcome('${safeId}', 'ZWROT')">Zwrot</button>
        </span>
      `;
      container.appendChild(div);
    });
  }

  function renderAll() {
    refreshBrandDropdowns();
    renderWardrobe();
    renderProfileFields();
    renderHistory();
  }

  // =========================================================================
  // Wardrobe Actions
  // =========================================================================

  function seedDemoWardrobe() {
    const samples = state.genderMode === 'MEN'
      ? [
          { brand: 'Zara', category: 'TOP', size: 'L', fitFeedback: 'PERFECT', fitArea: 'GENERAL' },
          { brand: "Levi's", category: 'TROUSERS', size: 'M', fitFeedback: 'PERFECT', fitArea: 'GENERAL' }
        ]
      : [
          { brand: 'COS', category: 'BLAZER', size: 'S', fitFeedback: 'PERFECT', fitArea: 'GENERAL' },
          { brand: 'Zara', category: 'DRESS', size: 'M', fitFeedback: 'PERFECT', fitArea: 'GENERAL' },
          { brand: 'Mango', category: 'TROUSERS', size: 'M', fitFeedback: 'PERFECT', fitArea: 'GENERAL' }
        ];
    samples.forEach(s => {
      state.wardrobe.unshift({
        id: generateId(),
        ...s,
        returnedDueToFit: false,
        trouserFit: null,
        silhouette: null,
        fabricType: null,
        stretch: null,
        length: null,
        createdAt: new Date().toISOString()
      });
    });
    saveState();
    renderAll();
  }

  function updateWardrobeFeedback(id, fitFeedback) {
    const item = state.wardrobe.find(i => i.id === id);
    if (!item) return;
    item.fitFeedback = fitFeedback;
    if (fitFeedback === 'TOO_TIGHT' || fitFeedback === 'TOO_LOOSE') {
      item.returnedDueToFit = true;
    } else if (fitFeedback === 'PERFECT') {
      item.returnedDueToFit = false;
    }
    saveState();
    renderAll();
  }

  function deleteWardrobe(id) {
    state.wardrobe = state.wardrobe.filter(i => i.id !== id);
    if (id) {
      const prev = Array.isArray(state.deletedWardrobeIds) ? state.deletedWardrobeIds : [];
      state.deletedWardrobeIds = [id, ...prev.filter(x => x !== id)].slice(0, 60);
    }
    saveState();
    renderAll();
  }

  function setWardrobeInputTab(tab) {
    const isManual = tab === 'MANUAL';
    const isScan = tab === 'SCAN';
    const isImport = tab === 'IMPORT';
    document.getElementById('wTabManual')?.classList.toggle('active', isManual);
    document.getElementById('wTabScan')?.classList.toggle('active', isScan);
    document.getElementById('wTabImport')?.classList.toggle('active', isImport);
    document.getElementById('wardrobeVisionDrop')?.classList.toggle('hidden', !isScan);
    document.getElementById('wardrobeImportBox')?.classList.toggle('hidden', !isImport);
    document.getElementById('wardrobeForm')?.classList.toggle('hidden', isImport);
  }

  function importWardrobeOrder() {
    const rawText = (document.getElementById('wardrobeImportText')?.value || '').trim();
    const statusBox = document.getElementById('wardrobeImportStatus');
    if (!statusBox) return;
    statusBox.classList.remove('hidden');
    if (!rawText) {
      statusBox.innerHTML = '<span class="error">Wklej przynajmniej jedną pozycję zamówienia, np. „Zara marynarka M”.</span>';
      return;
    }
    try {
      const parsed = window.WardrobeEngine.parseWardrobeImportLines(rawText, state.genderMode);
      parsed.forEach(item => {
        saveCustomBrand(item.brand);
        state.wardrobe.unshift({
          id: generateId(),
          ...item,
          createdAt: new Date().toISOString()
        });
      });
      document.getElementById('wardrobeImportText').value = '';
      saveState();
      renderAll();
      statusBox.innerHTML = `<strong>✓ Zaimportowano ${parsed.length} ${parsed.length === 1 ? 'ubranie' : 'ubrania/ubrań'} do szafy.</strong>`;
    } catch (err) {
      statusBox.innerHTML = `<span class="error">${escapeHtml(err.message)}</span>`;
    }
  }

  function selectSizePill(size) {
    const input = document.getElementById('wSize');
    if (input) input.value = size;
    document.querySelectorAll('#wSizePills .size-pill').forEach(btn => btn.classList.toggle('active', btn.dataset.size === size));
  }

  function selectFeedbackPill(feedback) {
    const input = document.getElementById('wFeedback');
    if (input) input.value = feedback;
    document.querySelectorAll('#wFeedbackPills .feedback-pill').forEach(btn => btn.classList.toggle('active', btn.dataset.feedback === feedback));
    toggleFitAreaVisibility();
  }

  function toggleFitAreaVisibility() {
    const feedback = document.getElementById('wFeedback')?.value || 'PERFECT';
    const wrapper = document.getElementById('wFitAreaWrapper');
    if (!wrapper) return;
    const isPerfect = feedback === 'PERFECT';
    wrapper.classList.toggle('hidden', isPerfect);
    if (isPerfect) {
      const areaEl = document.getElementById('wFitArea');
      if (areaEl) areaEl.value = 'GENERAL';
      const retEl = document.getElementById('wReturnedDueToFit');
      if (retEl) retEl.checked = false;
    } else if (feedback === 'TOO_TIGHT' || feedback === 'TOO_LOOSE') {
      const retEl = document.getElementById('wReturnedDueToFit');
      if (retEl) retEl.checked = true;
    } else {
      const retEl = document.getElementById('wReturnedDueToFit');
      if (retEl) retEl.checked = false;
    }
  }

  // =========================================================================
  // Profile & History Actions
  // =========================================================================

  function saveProfile() {
    const bandVal = document.getElementById('pBraBand')?.value || '';
    const cupVal = document.getElementById('pBraCup')?.value || '';
    const heightVal = document.getElementById('pHeight')?.value || '';
    const bodyTypeVal = document.getElementById('pBodyType')?.value || 'UNKNOWN';
    const bustVal = document.getElementById('pBust')?.value || '';
    const waistVal = document.getElementById('pWaist')?.value || '';
    const hipsVal = document.getElementById('pHips')?.value || '';
    const undertoneVal = document.getElementById('pColorUndertone')?.value || 'UNKNOWN';
    const seasonVal = document.getElementById('pColorSeason')?.value || 'UNKNOWN';
    const status = document.getElementById('pProfileSaved');

    if (state.genderMode === 'WOMEN' && ((bandVal && !cupVal) || (!bandVal && cupVal))) {
      if (status) status.innerHTML = '<span class="error">Wybierz obwód i miseczkę</span>';
      return;
    }

    state.profile = window.WardrobeEngine.normalizeProfile({
      heightCm: heightVal ? parseInt(heightVal, 10) : null,
      bodyType: bodyTypeVal,
      braBandEu: (state.genderMode === 'WOMEN' && bandVal) ? parseInt(bandVal, 10) : null,
      braCup: (state.genderMode === 'WOMEN' && cupVal) ? cupVal : null,
      genderMode: state.genderMode,
      bustCm: bustVal ? parseInt(bustVal, 10) : null,
      waistCm: waistVal ? parseInt(waistVal, 10) : null,
      hipsCm: hipsVal ? parseInt(hipsVal, 10) : null,
      colorUndertone: undertoneVal,
      colorSeason: seasonVal
    });

    saveState();
    renderProfileFields();
    if (status) {
      status.textContent = '✓ Zapisano w profilu!';
      clearTimeout(window._profileSavedTimer);
      window._profileSavedTimer = setTimeout(() => { status.textContent = 'Zapisuje się automatycznie'; }, 2500);
    }
  }

  function isShareBrandSignalsEnabled() {
    try {
      return localStorage.getItem(SHARE_SIGNALS_STORAGE_KEY) === '1';
    } catch {
      return false;
    }
  }

  function refreshGlobalCalibrationUi() {
    const toggle = document.getElementById('shareBrandSignalsToggle');
    if (toggle) toggle.checked = isShareBrandSignalsEnabled();
    const badge = document.getElementById('globalCalibrationBadge');
    if (badge && window.WardrobeEngine?.getGlobalCalibrationSummary) {
      const count = Object.keys(window.WardrobeEngine.getGlobalCalibrationSummary()).length;
      if (count > 0) {
        badge.textContent = `Kalibracja: ${count} ${count === 1 ? 'marka' : (count < 5 ? 'marki' : 'marek')}`;
        badge.className = 'cloud-badge synced';
      } else {
        badge.textContent = 'Baza startowa';
        badge.className = 'cloud-badge local';
      }
    }
  }

  function toggleShareBrandSignals(enabled) {
    try {
      if (enabled) localStorage.setItem(SHARE_SIGNALS_STORAGE_KEY, '1');
      else localStorage.removeItem(SHARE_SIGNALS_STORAGE_KEY);
    } catch {}
    refreshGlobalCalibrationUi();
    const msg = document.getElementById('shareSignalsStatusMsg');
    if (msg) {
      const signedIn = Boolean(window.WardrobeCloud && window.WardrobeCloud.getUser());
      msg.textContent = enabled
        ? (signedIn
            ? '✓ Włączono — kolejne potwierdzenia w historii pomogą skalibrować marki.'
            : '✓ Włączono — zaloguj się wyżej w chmurze, aby przesyłać anonimowe wyniki.')
        : 'Wyłączono — Twoje potwierdzenia zostają wyłącznie prywatne.';
    }
  }

  function markOutcome(id, outcome) {
    const entry = state.history.find(h => h.id === id);
    if (!entry) return;
    entry.actualOutcome = outcome;
    saveState();
    renderHistory();

    if (isShareBrandSignalsEnabled() && window.WardrobeCloud?.submitBrandFitSignal) {
      window.WardrobeCloud.submitBrandFitSignal({
        sourceEntryId: entry.id,
        brand: entry.targetBrand,
        category: entry.category,
        size: entry.recommendedSize,
        outcome,
        returned: outcome !== 'PASUJE'
      });
    }
  }

  function confirmLatestFit(btn) {
    if (!lastRecommendationId) {
      switchView('HISTORY');
      return;
    }
    markOutcome(lastRecommendationId, 'PASUJE');
    if (btn) {
      btn.textContent = '✓ Potwierdzono: Pasuje!';
      btn.disabled = true;
    }
  }

  // =========================================================================
  // Studio Tabs, Vision & Recommendation Execution
  // =========================================================================

  function setTab(mode) {
    activeMode = mode;
    const err = document.getElementById('recommendError');
    if (err) err.textContent = '';
    const map = {
      VISION: ['tabVision', 'visionFields'],
      AI: ['tabAi', 'aiFields'],
      MANUAL: ['tabManual', 'manualFields'],
      COMPARE: ['tabCompare', 'compareFields']
    };
    Object.entries(map).forEach(([k, [tabId, fieldId]]) => {
      document.getElementById(tabId)?.classList.toggle('active', k === mode);
      document.getElementById(fieldId)?.classList.toggle('hidden', k !== mode);
    });
  }

  function runQuickExample(idx) {
    const ex = QUICK_EXAMPLES_BY_GENDER[state.genderMode][idx];
    if (!ex) return;
    if (!state.wardrobe.length) {
      seedDemoWardrobe();
    }
    document.querySelectorAll('.example-chip').forEach((c, i) => c.classList.toggle('active', i === idx));
    setTab('MANUAL');
    setBrandValue('tBrandSelect', 'tBrandCustom', ex.brand);
    document.getElementById('tName').value = ex.name;
    document.getElementById('tCategory').value = ex.category;
    document.getElementById('tSilhouette').value = ex.silhouette;
    document.getElementById('tCut').value = ex.cut;
    document.getElementById('tStretch').value = ex.stretch;
    const colorEl = document.getElementById('tColor');
    if (colorEl) colorEl.value = ex.color || '';
    document.getElementById('recommendForm').requestSubmit();
  }

  function setThumbPreview(thumbEl, file) {
    if (!thumbEl) return;
    if (thumbEl.dataset.blobUrl) {
      URL.revokeObjectURL(thumbEl.dataset.blobUrl);
    }
    const url = URL.createObjectURL(file);
    thumbEl.dataset.blobUrl = url;
    thumbEl.src = url;
    thumbEl.classList.remove('hidden');
  }

  async function handleWardrobePhotoFile(file) {
    if (!file) return;
    setThumbPreview(document.getElementById('wardrobePhotoThumb'), file);
    const box = document.getElementById('wardrobeVisionStatus');
    box.classList.remove('hidden');
    box.textContent = 'Kompresuję i analizuję zdjęcie metki...';
    try {
      const hint = document.getElementById('wardrobePhotoHint')?.value || '';
      const res = await window.WardrobeAI.analyzeGarmentImage(file, hint);
      if (res.analysisMode === 'OFFLINE_FALLBACK' && !res.category) {
        box.innerHTML = `<span class="muted">${escapeHtml(res.materialNote)}</span> <button type="button" class="footer-link" onclick="openSettingsModal()">Ustaw klucz AI</button>`;
        return;
      }
      if (res.brand && res.brand !== 'Unknown') setBrandValue('wBrandSelect', 'wBrandCustom', res.brand);
      if (res.category) {
        document.getElementById('wCategory').value = res.category;
        toggleTrouserFitVisibility();
      }
      if (res.size) selectSizePill(res.size);
      box.innerHTML = `
        <strong>Rozpoznano (${escapeHtml(res.analysisMode)}):</strong>
        ${escapeHtml(res.brand || 'Nieznana marka')} · ${escapeHtml(categoryLabels[res.category] || res.category || '')}
        ${res.size ? '· rozmiar <strong>' + escapeHtml(res.size) + '</strong>' : ''}
        ${res.materialNote ? '<br><span class="muted">' + escapeHtml(res.materialNote) + '</span>' : ''}
        <br><span class="muted">Formularz uzupełniony — kliknij „Dodaj do szafy”.</span>
      `;
    } catch (err) {
      box.innerHTML = `<span class="error">${escapeHtml(err.message)}</span>`;
    }
  }

  async function handleTargetPhotoFile(file) {
    if (!file) return;
    setThumbPreview(document.getElementById('targetPhotoThumb'), file);
    const box = document.getElementById('targetVisionStatus');
    box.classList.remove('hidden');
    box.textContent = 'Kompresuję i analizuję zdjęcie...';
    try {
      const brandHint = (document.getElementById('targetPhotoBrand')?.value || '').trim();
      const colorHint = (document.getElementById('targetPhotoColor')?.value || '').trim();
      const combinedHint = [brandHint, colorHint].filter(Boolean).join(' ');
      const res = await window.WardrobeAI.analyzeGarmentImage(file, combinedHint);
      if (res.analysisMode === 'OFFLINE_FALLBACK' && !res.category) {
        analyzedTargetFromVision = {
          brand: brandHint || 'Unknown',
          name: 'Produkt ze zdjęcia',
          category: 'TOP',
          cut: 'REGULAR',
          stretch: 'LOW',
          silhouette: 'STRAIGHT',
          color: colorHint
        };
        const detailsEl = document.getElementById('targetVisionDetails');
        if (detailsEl) detailsEl.open = true;
        box.innerHTML = `<span class="muted">${escapeHtml(res.materialNote)}</span> <button type="button" class="footer-link" onclick="openSettingsModal()">Dodaj klucz AI</button>`;
        return;
      }
      analyzedTargetFromVision = res;
      if (res.brand && res.brand !== 'Unknown' && !brandHint) {
        document.getElementById('targetPhotoBrand').value = res.brand;
      }
      if (res.color && !colorHint) {
        document.getElementById('targetPhotoColor').value = res.color;
      }
      if (res.category) {
        document.getElementById('vCategory').value = res.category;
        syncSilhouetteOptionsForCategory('vCategory', 'vSilhouette');
      }
      if (res.silhouette) document.getElementById('vSilhouette').value = res.silhouette;
      if (res.cut) document.getElementById('vCut').value = res.cut;
      if (res.stretch) document.getElementById('vStretch').value = res.stretch;

      const colorPart = (res.color || colorHint) ? ` · kolor: <strong>${escapeHtml(res.color || colorHint)}</strong>` : '';
      box.innerHTML = `
        <strong>Rozpoznano:</strong>
        ${escapeHtml(res.brand || brandHint || 'Sklep')} — ${escapeHtml(res.name || 'Ubranie')} (${escapeHtml(categoryLabels[res.category] || res.category)}, krój ${escapeHtml(cutLabels[res.cut] || res.cut)})${colorPart}
        ${res.materialNote ? '<br><span class="muted">' + escapeHtml(res.materialNote) + '</span>' : ''}
      `;
    } catch (err) {
      box.innerHTML = `<span class="error">${escapeHtml(err.message)}</span>`;
    }
  }

  async function handleComparePhotoFile(slot, file) {
    if (!file) return;
    setThumbPreview(document.getElementById(`compareThumb${slot}`), file);
    const statusBox = document.getElementById(`compareStatus${slot}`);
    const modeTag = document.getElementById(`compareModeTag${slot}`);
    statusBox.classList.remove('hidden');
    statusBox.textContent = 'Kompresuję i analizuję zdjęcie...';
    if (modeTag) modeTag.textContent = 'Analizuję AI...';

    try {
      const brandVal = (document.getElementById(`compareBrand${slot}`)?.value || '').trim();
      const colorVal = (document.getElementById(`compareColor${slot}`)?.value || '').trim();
      const descVal = (document.getElementById(`compareDesc${slot}`)?.value || '').trim();
      const hint = [brandVal, colorVal, descVal].filter(Boolean).join(' ');
      const res = await window.WardrobeAI.analyzeGarmentImage(file, hint);
      if (res.analysisMode === 'OFFLINE_FALLBACK' && !res.category) {
        compareVisionState[slot] = {
          brand: brandVal || 'Unknown',
          name: `Opcja ${slot}`,
          category: null,
          cut: 'REGULAR',
          stretch: 'LOW',
          silhouette: 'STRAIGHT',
          color: colorVal
        };
        const detailsEl = document.getElementById(`compareDetails${slot}`);
        if (detailsEl) detailsEl.open = true;
        if (modeTag) modeTag.textContent = 'Uzupełnij szczegóły';
        statusBox.innerHTML = `<span class="muted">${escapeHtml(res.materialNote)}</span>`;
        return;
      }
      compareVisionState[slot] = res;
      if (res.brand && res.brand !== 'Unknown' && !brandVal) {
        document.getElementById(`compareBrand${slot}`).value = res.brand;
      }
      if (res.color && !colorVal) {
        document.getElementById(`compareColor${slot}`).value = res.color;
      }
      if (res.category) {
        document.getElementById(`compareCategory${slot}`).value = res.category;
        syncSilhouetteOptionsForCategory(`compareCategory${slot}`, `compareSilhouette${slot}`);
      }
      if (res.silhouette) document.getElementById(`compareSilhouette${slot}`).value = res.silhouette;
      if (res.cut) document.getElementById(`compareCut${slot}`).value = res.cut;
      if (res.stretch) document.getElementById(`compareStretch${slot}`).value = res.stretch;
      if (modeTag) modeTag.textContent = '✓ Rozpoznano AI';
      const detectedColor = res.color || colorVal;
      statusBox.innerHTML = `
        <strong>${escapeHtml(res.name || categoryLabels[res.category] || 'Ubranie')}</strong>
        (${escapeHtml(categoryLabels[res.category] || res.category)}, ${escapeHtml(cutLabels[res.cut] || res.cut)}${detectedColor ? ', ' + escapeHtml(detectedColor) : ''})
        ${res.materialNote ? '<br><span class="muted">' + escapeHtml(res.materialNote) + '</span>' : ''}
      `;
    } catch (err) {
      if (modeTag) modeTag.textContent = 'Błąd analizy';
      statusBox.innerHTML = `<span class="error">${escapeHtml(err.message)}</span>`;
    }
  }

  function buildFitRadarData(prod, rec) {
    const isOversize = prod.cut === 'OVERSIZE' || prod.silhouette === 'OVERSIZE';
    const isSlim = prod.cut === 'SLIM' || prod.silhouette === 'FITTED_PENCIL';
    const isFlared = prod.silhouette === 'FLARED_A_LINE' || prod.silhouette === 'WRAP';
    const isLower = prod.category === 'TROUSERS' || prod.category === 'SKIRT';
    const isDress = prod.category === 'DRESS';

    const lengthNote = (rec.lengthAdvice || '').toLowerCase();
    let lenPct = 50, lenText = 'W sam raz', lenWarn = false;
    if (lengthNote.includes('krót')) { lenPct = 34; lenText = 'Może być krótsza'; lenWarn = true; }
    else if (lengthNote.includes('dłuż')) { lenPct = 66; lenText = 'Nieco dłuższa'; lenWarn = true; }

    if (isLower) {
      const waist = {
        label: 'Talia',
        pct: isOversize ? 62 : (isSlim ? 42 : 50),
        text: isOversize ? 'Lekki luz' : (isSlim ? 'Dopasowana' : 'W sam raz'),
        warn: isOversize || isSlim
      };
      const hips = {
        label: 'Biodra / uda',
        pct: (isOversize || isFlared) ? 64 : (isSlim ? 38 : 50),
        text: (isOversize || isFlared) ? 'Swobodnie' : (isSlim ? 'Blisko ciała' : 'Komfortowo'),
        warn: isSlim && prod.stretch === 'NONE'
      };
      return [waist, hips, { label: 'Długość', pct: lenPct, text: lenText, warn: lenWarn }];
    }

    if (isDress) {
      const upper = {
        label: 'Biust / góra',
        pct: isOversize ? 60 : (isSlim ? 42 : 50),
        text: isOversize ? 'Lekki luz' : (isSlim ? 'Dopasowana' : 'Idealnie'),
        warn: isSlim && prod.stretch === 'NONE'
      };
      const hips = {
        label: 'Talia / biodra',
        pct: (isOversize || isFlared) ? 64 : (isSlim ? 40 : 50),
        text: isFlared ? 'Swobodnie' : (isOversize ? 'Lekko luźna' : (isSlim ? 'Dopasowana' : 'W sam raz')),
        warn: isSlim && prod.stretch === 'NONE'
      };
      return [upper, hips, { label: 'Długość', pct: lenPct, text: lenText, warn: lenWarn }];
    }

    const shoulders = { label: 'Ramiona', pct: isOversize ? 58 : 50, text: isOversize ? 'Lekki luz' : 'Idealnie', warn: isOversize };
    const waist = { label: 'Talia', pct: isOversize ? 66 : (isSlim ? 42 : 50), text: isOversize ? 'Lekko luźna' : (isSlim ? 'Dopasowana' : 'W sam raz'), warn: isOversize || isSlim };
    return [shoulders, waist, { label: 'Długość', pct: lenPct, text: lenText, warn: lenWarn }];
  }

  function scrollVerdictIntoViewOnMobile(resultBox) {
    if (!resultBox) return;
    if (window.innerWidth <= 900) {
      requestAnimationFrame(() => {
        resultBox.scrollIntoView({ behavior: 'smooth', block: 'start' });
      });
    }
  }

  function renderComparisonResult(resultBox, cmp) {
    const verdictShort = {
      BUY: 'Bezpieczny wybór',
      TRY_TWO_SIZES: 'Na granicy',
      SKIP_HIGH_RISK: 'Lepiej odpuścić'
    };
    const renderOpt = (label, opt, isWinner) => {
      const rec = opt.recommendation;
      const prod = opt.analyzedProduct;
      const size = sizeLabels[rec.recommendedSize] || rec.recommendedSize;
      const badge = isWinner ? '<span class="compare-winner-badge">★ Lepszy wybór</span>' : '';
      const colorTag = prod.color ? ` · ${escapeHtml(prod.color)}` : '';
      const colorNote = rec.colorAdvice ? `<div class="compare-color-note"><strong>Kolor:</strong> ${escapeHtml(rec.colorAdvice)}</div>` : '';
      return `
        <div class="compare-option ${isWinner ? 'winner' : ''}">
          <div class="compare-option-header">
            <strong>Opcja ${label}: ${escapeHtml(prod.brand)} · ${escapeHtml(prod.name || categoryLabels[prod.category])}${colorTag}</strong>
            ${badge}
          </div>
          <div class="compare-meta">
            Rozmiar: <strong>${escapeHtml(size)}</strong> · ${escapeHtml(verdictShort[rec.decisionVerdict] || rec.decisionVerdict)} · ${rec.confidencePercent}% pewności
          </div>
          <div class="compare-note">${escapeHtml(rec.verdictHeadline || rec.primaryFitDescription)}</div>
          ${colorNote}
        </div>
      `;
    };

    resultBox.innerHTML = `
      <div>
        <div class="verdict-eyebrow">Porównanie A vs B</div>
        <h2 class="verdict-product" style="margin:6px 0 14px;">${escapeHtml(cmp.summary)}</h2>
        ${renderOpt('A', cmp.optionA, cmp.winner === 'A')}
        ${renderOpt('B', cmp.optionB, cmp.winner === 'B')}
      </div>
    `;
    scrollVerdictIntoViewOnMobile(resultBox);
  }

  function renderRecommendationResult(resultBox, data) {
    const rec = data.recommendation;
    const prod = data.analyzedProduct;
    const sizeLabel = sizeLabels[rec.recommendedSize] || rec.recommendedSize;
    const radarRows = buildFitRadarData(prod, rec).map(r => `
      <div class="radar-row">
        <span class="radar-label">${r.label}</span>
        <div class="radar-track"><div class="radar-dot ${r.warn ? 'warn' : ''}" style="left: ${r.pct}%;"></div></div>
        <span class="radar-val ${r.warn ? 'warn' : ''}">${r.text}</span>
      </div>
    `).join('');

    const extraParts = [];
    if (rec.alternativeFitDescription) extraParts.push(escapeHtml(rec.alternativeFitDescription));
    if (rec.styleMatchAdvice) extraParts.push(`<strong>Fason:</strong> ${escapeHtml(rec.styleMatchAdvice)}`);
    if (rec.lengthAdvice) extraParts.push(`<strong>Długość:</strong> ${escapeHtml(rec.lengthAdvice)}`);
    if (rec.colorAdvice) extraParts.push(`<strong>Kolor:</strong> ${escapeHtml(rec.colorAdvice)}`);
    const notesHtml = rec.riskNotes && rec.riskNotes.length
      ? `<ul>${rec.riskNotes.map(n => `<li>${escapeHtml(n)}</li>`).join('')}</ul>`
      : '';

    const verdictLabels = {
      BUY: 'Bezpieczny wybór',
      TRY_TWO_SIZES: 'Na granicy — warto rozważyć dwa rozmiary',
      SKIP_HIGH_RISK: 'Ryzyko zwrotu — lepiej odpuścić'
    };
    const verdictKey = verdictLabels[rec.decisionVerdict] ? rec.decisionVerdict : 'TRY_TWO_SIZES';
    const colorMeta = prod.color ? ` · kolor ${escapeHtml(prod.color)}` : '';

    resultBox.innerHTML = `
      <div>
        <div class="verdict-banner ${verdictKey}">
          <div class="verdict-banner-label">${verdictLabels[verdictKey]}</div>
          <div class="verdict-banner-headline">${escapeHtml(rec.verdictHeadline || '')}</div>
        </div>
        <div class="verdict-top">
          <div>
            <div class="verdict-eyebrow">Moja rekomendacja</div>
            <h2 class="verdict-product">${escapeHtml(prod.brand)} · ${escapeHtml(prod.name || categoryLabels[prod.category] || prod.category)}</h2>
            <div class="verdict-meta">${escapeHtml(categoryLabels[prod.category] || prod.category)} · krój ${escapeHtml(cutLabels[prod.cut] || prod.cut)} · ${escapeHtml(stretchLabels[prod.stretch] || prod.stretch)}${colorMeta}</div>
          </div>
          <span class="confidence-pill ${rec.confidenceLevel}">✓ ${rec.confidencePercent}% pewności</span>
        </div>

        <div class="size-centerpiece">
          <div class="size-bracket">
            <span class="size-hero">${escapeHtml(sizeLabel)}</span>
          </div>
          <div class="size-caption">Najlepszy rozmiar dla Twojej sylwetki</div>
        </div>

        <div class="radar-box">
          <div class="radar-title">Jak będzie leżeć?</div>
          ${radarRows}
        </div>

        <div class="why-box">
          <strong>✦ Dlaczego ${escapeHtml(sizeLabel)}?</strong>
          ${escapeHtml(rec.primaryFitDescription)}
          ${(extraParts.length || notesHtml) ? `<div class="why-extra">${extraParts.join('<br>')}${notesHtml}</div>` : ''}
        </div>
      </div>

      <div class="verdict-actions">
        <button type="button" class="mirror-btn-ghost" onclick="switchView('HISTORY')">Zobacz w historii</button>
        <button type="button" class="mirror-btn-primary" onclick="confirmLatestFit(this)">✓ Kupione · potwierdź dopasowanie</button>
      </div>
    `;
    scrollVerdictIntoViewOnMobile(resultBox);
  }

  function resetVerdictCard() {
    const resultBox = document.getElementById('recommendResult');
    if (!resultBox) return;
    resultBox.innerHTML = `
      <div class="verdict-empty">
        <span class="stylist-note-tag">✦ Notatka doradczyni</span>
        <h3>Czekam na pierwszą rzecz do sprawdzenia</h3>
        <p>Pokaż mi produkt po lewej, a przygotuję dla Ciebie krótką konsultację — jak z osobistą stylistką przed kliknięciem „Kup”.</p>
        <ul class="concierge-steps">
          <li><span class="concierge-step-num">1</span><span>Przeliczę rozmiarówkę marki na podstawie ubrań z Twojej szafy.</span></li>
          <li><span class="concierge-step-num">2</span><span>Sprawdzę materiał, krój i potencjalne ryzyko zwrotu.</span></li>
          <li><span class="concierge-step-num">3</span><span>Powiem wprost: brać jeden rozmiar, przymierzyć dwa czy lepiej odpuścić.</span></li>
        </ul>
        <button type="button" class="mirror-btn-primary" onclick="runQuickExample(0)">Zobacz przykładową konsultację →</button>
      </div>
    `;
  }

  async function resolveCompareSlotTarget(slot) {
    const vision = compareVisionState[slot];
    const brand = (document.getElementById(`compareBrand${slot}`)?.value || '').trim();
    const color = (document.getElementById(`compareColor${slot}`)?.value || '').trim();
    const category = document.getElementById(`compareCategory${slot}`)?.value || '';
    const silhouette = document.getElementById(`compareSilhouette${slot}`)?.value || '';
    const cut = document.getElementById(`compareCut${slot}`)?.value || '';
    const stretch = document.getElementById(`compareStretch${slot}`)?.value || '';
    const desc = (document.getElementById(`compareDesc${slot}`)?.value || '').trim();

    if (!vision && !brand && !desc && !category) return null;

    if (desc && !vision && !category) {
      const { target } = await window.WardrobeAI.parseProductDescription(desc);
      return {
        ...target,
        brand: brand || target.brand,
        color: color || target.color
      };
    }

    return {
      brand: brand || (vision && vision.brand && vision.brand !== 'Unknown' ? vision.brand : 'Unknown'),
      name: (vision && vision.name) ? vision.name : (category ? (categoryLabels[category] || 'Produkt') : `Opcja ${slot}`),
      category: category || (vision ? vision.category : 'TOP') || 'TOP',
      silhouette: silhouette || (vision ? vision.silhouette : 'STRAIGHT') || 'STRAIGHT',
      cut: cut || (vision ? vision.cut : 'REGULAR') || 'REGULAR',
      stretch: stretch || (vision ? vision.stretch : 'LOW') || 'LOW',
      color: color || (vision ? vision.color : null) || null
    };
  }

  // =========================================================================
  // Cloud, AI Settings & JSON Backup Modal
  // =========================================================================

  function refreshAiBadge() {
    const badge = document.getElementById('aiKeyStatusBadge');
    const keyInput = document.getElementById('geminiApiKeyInput');
    const modelSel = document.getElementById('geminiModelSelect');
    const enabled = window.WardrobeAI.isAiEnabled();
    if (badge) {
      badge.textContent = enabled ? '✓ Aktywne AI' : 'Tryb offline';
      badge.className = `cloud-badge ${enabled ? 'active' : 'local'}`;
    }
    if (keyInput) keyInput.value = window.WardrobeAI.getApiKey();
    if (modelSel) modelSel.value = window.WardrobeAI.getPreferredModel();
  }

  function updateCloudUi(info) {
    const dot = document.getElementById('cloudStatusDot');
    const modalBadge = document.getElementById('cloudModalStatusBadge');
    const loggedOutBox = document.getElementById('cloudLoggedOutBox');
    const loggedInBox = document.getElementById('cloudLoggedInBox');
    const userEmailEl = document.getElementById('cloudUserEmail');
    const lastSyncEl = document.getElementById('cloudLastSyncText');
    const profileSummary = document.getElementById('profileCloudSummary');

    const status = info?.status || 'local';
    const user = info?.user || null;

    if (dot) dot.className = `cloud-dot ${status}`;

    const labels = {
      local: 'Tylko lokalnie',
      syncing: 'Synchronizuję...',
      synced: '✓ Zsynchronizowano',
      offline: 'Offline (zapis lokalny)',
      error: 'Błąd synchronizacji'
    };

    if (modalBadge) {
      modalBadge.textContent = labels[status] || status;
      modalBadge.className = `cloud-badge ${status}`;
    }

    if (user) {
      loggedOutBox?.classList.add('hidden');
      loggedInBox?.classList.remove('hidden');
      if (userEmailEl) userEmailEl.textContent = user.email || 'Zalogowano';
      if (lastSyncEl) {
        const timeStr = info.lastSyncAt
          ? info.lastSyncAt.toLocaleTimeString('pl-PL', { hour: '2-digit', minute: '2-digit' })
          : '';
        lastSyncEl.textContent = status === 'error'
          ? (info.extra || 'Błąd synchronizacji')
          : (timeStr ? `Ostatnia synchronizacja: ${timeStr}` : labels[status]);
      }
      if (profileSummary) {
        profileSummary.textContent = `☁️ Połączono z chmurą (${user.email}) — telefon i komputer synchronizują się na żywo.`;
      }
    } else {
      loggedOutBox?.classList.remove('hidden');
      loggedInBox?.classList.add('hidden');
      if (profileSummary) {
        profileSummary.textContent = 'Zaloguj się w chmurze, aby mieć tę samą szafę na telefonie i komputerze.';
      }
    }
  }

  function openSettingsModal() {
    refreshAiBadge();
    refreshGlobalCalibrationUi();
    if (window.WardrobeCloud) updateCloudUi(window.WardrobeCloud.getStatus());
    const authMsg = document.getElementById('cloudAuthMsg');
    if (authMsg) authMsg.textContent = '';
    const backupMsg = document.getElementById('backupStatusMsg');
    if (backupMsg) backupMsg.textContent = '';
    const shareMsg = document.getElementById('shareSignalsStatusMsg');
    if (shareMsg) shareMsg.textContent = '';
    document.getElementById('settingsModal')?.classList.remove('hidden');
  }

  function closeSettingsModal() {
    document.getElementById('settingsModal')?.classList.add('hidden');
  }

  function saveAiSettings() {
    const key = document.getElementById('geminiApiKeyInput')?.value || '';
    const model = document.getElementById('geminiModelSelect')?.value || 'gemini-2.5-flash';
    window.WardrobeAI.setApiKey(key);
    window.WardrobeAI.setPreferredModel(model);
    refreshAiBadge();
    const toast = document.getElementById('aiSettingsToast');
    if (toast) {
      toast.textContent = key.trim() ? '✓ Zapisano klucz i model AI!' : 'Zapisano model (bez klucza AI).';
      setTimeout(() => { toast.textContent = ''; }, 3000);
    }
  }

  function clearAiKey() {
    window.WardrobeAI.setApiKey('');
    refreshAiBadge();
    const toast = document.getElementById('aiSettingsToast');
    if (toast) {
      toast.textContent = 'Usunięto klucz Gemini z tego urządzenia.';
      setTimeout(() => { toast.textContent = ''; }, 3000);
    }
  }

  async function forceCloudSync() {
    if (!window.WardrobeCloud) return;
    await window.WardrobeCloud.pushStateNow();
  }

  async function handleCloudSignOut() {
    if (!window.WardrobeCloud) return;
    await window.WardrobeCloud.signOut();
  }

  function exportBackupJson() {
    const exportPayload = {
      version: 1,
      exportedAt: new Date().toISOString(),
      wardrobe: state.wardrobe,
      profile: state.profile,
      history: state.history,
      customBrands: state.customBrands,
      genderMode: state.genderMode
    };
    const blob = new Blob([JSON.stringify(exportPayload, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `wardrobe-fit-backup-${new Date().toISOString().slice(0, 10)}.json`;
    a.click();
    URL.revokeObjectURL(url);
    const msg = document.getElementById('backupStatusMsg');
    if (msg) msg.textContent = '✓ Pobrano kopię zapasową (bez klucza Gemini API).';
  }

  // =========================================================================
  // Event Listeners & Instant Boot
  // =========================================================================

  function bindEvents() {
    document.getElementById('tabVision')?.addEventListener('click', () => setTab('VISION'));
    document.getElementById('tabAi')?.addEventListener('click', () => setTab('AI'));
    document.getElementById('tabManual')?.addEventListener('click', () => setTab('MANUAL'));
    document.getElementById('tabCompare')?.addEventListener('click', () => setTab('COMPARE'));

    document.getElementById('seedDemoBtn')?.addEventListener('click', seedDemoWardrobe);
    document.getElementById('wCategory')?.addEventListener('change', toggleTrouserFitVisibility);
    document.getElementById('vCategory')?.addEventListener('change', () => syncSilhouetteOptionsForCategory('vCategory', 'vSilhouette'));
    document.getElementById('compareCategoryA')?.addEventListener('change', () => syncSilhouetteOptionsForCategory('compareCategoryA', 'compareSilhouetteA'));
    document.getElementById('compareCategoryB')?.addEventListener('change', () => syncSilhouetteOptionsForCategory('compareCategoryB', 'compareSilhouetteB'));

    document.querySelectorAll('#wSizePills .size-pill').forEach(btn =>
      btn.addEventListener('click', () => selectSizePill(btn.dataset.size))
    );
    document.querySelectorAll('#wFeedbackPills .feedback-pill').forEach(btn =>
      btn.addEventListener('click', () => selectFeedbackPill(btn.dataset.feedback))
    );

    ['pHeight', 'pBodyType', 'pBust', 'pWaist', 'pHips', 'pColorUndertone', 'pColorSeason'].forEach(id => {
      document.getElementById(id)?.addEventListener('change', saveProfile);
    });
    ['pBraBand', 'pBraCup'].forEach(id => {
      document.getElementById(id)?.addEventListener('change', () => {
        const band = document.getElementById('pBraBand')?.value;
        const cup = document.getElementById('pBraCup')?.value;
        if ((band && cup) || (!band && !cup)) saveProfile();
      });
    });

    // Photo inputs & drag-drop
    document.getElementById('wardrobePhotoInput')?.addEventListener('change', e => handleWardrobePhotoFile(e.target.files[0]));
    document.getElementById('wardrobeCameraInput')?.addEventListener('change', e => handleWardrobePhotoFile(e.target.files[0]));
    const wDrop = document.getElementById('wardrobeVisionDrop');
    if (wDrop) {
      wDrop.addEventListener('dragover', e => { e.preventDefault(); wDrop.classList.add('dragover'); });
      wDrop.addEventListener('dragleave', () => wDrop.classList.remove('dragover'));
      wDrop.addEventListener('drop', e => {
        e.preventDefault();
        wDrop.classList.remove('dragover');
        const file = e.dataTransfer?.files?.[0];
        if (file && file.type.startsWith('image/')) handleWardrobePhotoFile(file);
      });
    }

    document.getElementById('targetPhotoInput')?.addEventListener('change', e => handleTargetPhotoFile(e.target.files[0]));
    document.getElementById('targetCameraInput')?.addEventListener('change', e => handleTargetPhotoFile(e.target.files[0]));
    const tDrop = document.getElementById('targetVisionDrop');
    if (tDrop) {
      tDrop.addEventListener('dragover', e => { e.preventDefault(); tDrop.classList.add('dragover'); });
      tDrop.addEventListener('dragleave', () => tDrop.classList.remove('dragover'));
      tDrop.addEventListener('drop', e => {
        e.preventDefault();
        tDrop.classList.remove('dragover');
        const file = e.dataTransfer?.files?.[0];
        if (file && file.type.startsWith('image/')) handleTargetPhotoFile(file);
      });
    }

    ['A', 'B'].forEach(slot => {
      const input = document.getElementById(`comparePhoto${slot}`);
      const drop = document.getElementById(`compareDrop${slot}`);
      if (input) input.addEventListener('change', e => handleComparePhotoFile(slot, e.target.files[0]));
      if (drop) {
        drop.addEventListener('dragover', e => { e.preventDefault(); drop.classList.add('dragover'); });
        drop.addEventListener('dragleave', () => drop.classList.remove('dragover'));
        drop.addEventListener('drop', e => {
          e.preventDefault();
          drop.classList.remove('dragover');
          const file = e.dataTransfer?.files?.[0];
          if (file && file.type.startsWith('image/')) handleComparePhotoFile(slot, file);
        });
      }
    });

    // Ctrl+V paste support for screenshots in Studio Vision mode
    document.addEventListener('paste', (e) => {
      if (activeMode !== 'VISION') return;
      const studioVisible = !document.getElementById('viewStudio')?.classList.contains('hidden');
      const modalOpen = !document.getElementById('settingsModal')?.classList.contains('hidden');
      if (!studioVisible || modalOpen) return;
      const items = e.clipboardData?.items || [];
      for (const item of items) {
        if (item.type && item.type.startsWith('image/')) {
          const file = item.getAsFile();
          if (file) {
            e.preventDefault();
            handleTargetPhotoFile(file);
          }
          break;
        }
      }
    });

    // Wardrobe form submit
    document.getElementById('wardrobeForm')?.addEventListener('submit', (e) => {
      e.preventDefault();
      const selectedBrand = getBrandValue('wBrandSelect', 'wBrandCustom');
      const selectedCategory = document.getElementById('wCategory').value;
      const selectedSize = document.getElementById('wSize').value;
      const toast = document.getElementById('wardrobeAddedToast');

      if (!selectedBrand) {
        if (toast) {
          toast.innerHTML = '<span class="error">Wybierz lub wpisz markę ubrania.</span>';
          toast.classList.remove('hidden');
        }
        return;
      }

      const fabricType = document.getElementById('wFabricType').value || null;
      const stretch = fabricType && window.WardrobeEngine.FABRIC_TYPES[fabricType]
        ? window.WardrobeEngine.FABRIC_TYPES[fabricType].stretch
        : null;

      state.wardrobe.unshift({
        id: generateId(),
        brand: selectedBrand,
        category: selectedCategory,
        size: selectedSize,
        fitFeedback: document.getElementById('wFeedback').value,
        fitArea: document.getElementById('wFitArea').value,
        returnedDueToFit: document.getElementById('wReturnedDueToFit').checked,
        trouserFit: selectedCategory === 'TROUSERS' ? (document.getElementById('wTrouserFit').value || null) : null,
        silhouette: selectedCategory !== 'TROUSERS' ? (document.getElementById('wSilhouette').value || null) : null,
        fabricType,
        stretch,
        length: !document.getElementById('wLengthGroup').classList.contains('hidden')
          ? (document.getElementById('wLength').value || null)
          : null,
        createdAt: new Date().toISOString()
      });

      saveCustomBrand(selectedBrand);
      setBrandValue('wBrandSelect', 'wBrandCustom', '');
      selectFeedbackPill('PERFECT');
      toggleTrouserFitVisibility();
      saveState();
      renderAll();

      if (toast) {
        toast.textContent = `✓ Dodano ${selectedBrand} · ${categoryLabels[selectedCategory] || selectedCategory} ${sizeLabels[selectedSize] || selectedSize} do szafy`;
        toast.classList.remove('hidden');
        clearTimeout(window._wardrobeToastTimer);
        window._wardrobeToastTimer = setTimeout(() => toast.classList.add('hidden'), 2800);
      }
    });

    // Recommendation form submit
    document.getElementById('recommendForm')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const errorBox = document.getElementById('recommendError');
      const resultBox = document.getElementById('recommendResult');
      const submitBtn = document.getElementById('recommendSubmitBtn');
      const originalBtnText = submitBtn ? submitBtn.textContent : 'Sprawdź, czy będzie pasować →';
      errorBox.textContent = '';

      if (!state.wardrobe.length) {
        errorBox.textContent = 'Najpierw dodaj przynajmniej 1 ubranie ze swojej szafy (albo kliknij „Załaduj przykład” powyżej).';
        return;
      }

      const setLoading = (loading) => {
        if (!submitBtn) return;
        submitBtn.disabled = loading;
        submitBtn.textContent = loading ? 'Analizuję dopasowanie...' : originalBtnText;
      };

      try {
        const preference = document.getElementById('preference').value;

        if (activeMode === 'COMPARE') {
          setLoading(true);
          const [targetA, targetB] = await Promise.all([
            resolveCompareSlotTarget('A'),
            resolveCompareSlotTarget('B')
          ]);
          if (!targetA || !targetB) {
            errorBox.textContent = 'Dodaj zdjęcie albo wpisz sklep / opis dla obu opcji (A i B), aby je porównać.';
            return;
          }
          const cmp = window.WardrobeEngine.compareProducts({
            wardrobe: state.wardrobe,
            history: state.history,
            profile: state.profile,
            preference,
            targetA,
            targetB
          });
          renderComparisonResult(resultBox, cmp);
          return;
        }

        let target;
        if (activeMode === 'AI') {
          const rawDescription = document.getElementById('rawDescription').value.trim();
          if (!rawDescription) {
            errorBox.textContent = 'Wklej opis produktu ze sklepu przed sprawdzeniem rozmiaru.';
            return;
          }
          setLoading(true);
          const parsed = await window.WardrobeAI.parseProductDescription(rawDescription);
          target = parsed.target;
        } else if (activeMode === 'VISION') {
          const brandInput = (document.getElementById('targetPhotoBrand')?.value || '').trim();
          const colorInput = (document.getElementById('targetPhotoColor')?.value || '').trim();
          if (!analyzedTargetFromVision && !brandInput) {
            errorBox.textContent = 'Najpierw wybierz zdjęcie/zrzut ekranu produktu (albo wpisz sklep / kliknij przykład poniżej).';
            return;
          }
          target = {
            brand: brandInput || (analyzedTargetFromVision ? analyzedTargetFromVision.brand : 'Unknown'),
            name: (analyzedTargetFromVision && analyzedTargetFromVision.name) ? analyzedTargetFromVision.name : 'Produkt ze zdjęcia',
            category: document.getElementById('vCategory')?.value || (analyzedTargetFromVision ? analyzedTargetFromVision.category : 'TOP'),
            silhouette: document.getElementById('vSilhouette')?.value || (analyzedTargetFromVision ? analyzedTargetFromVision.silhouette : 'STRAIGHT'),
            cut: document.getElementById('vCut')?.value || (analyzedTargetFromVision ? analyzedTargetFromVision.cut : 'REGULAR'),
            stretch: document.getElementById('vStretch')?.value || (analyzedTargetFromVision ? analyzedTargetFromVision.stretch : 'LOW'),
            color: colorInput || (analyzedTargetFromVision ? analyzedTargetFromVision.color : null) || null
          };
        } else {
          const modelHeightVal = document.getElementById('tModelHeight')?.value || '';
          const manualBrand = getBrandValue('tBrandSelect', 'tBrandCustom');
          saveCustomBrand(manualBrand);
          target = {
            brand: manualBrand || 'Unknown',
            name: document.getElementById('tName').value,
            category: document.getElementById('tCategory').value,
            silhouette: document.getElementById('tSilhouette').value,
            cut: document.getElementById('tCut').value,
            stretch: document.getElementById('tStretch').value,
            color: (document.getElementById('tColor')?.value || '').trim() || null,
            modelHeightCm: modelHeightVal ? parseInt(modelHeightVal, 10) : null
          };
        }

        const data = window.WardrobeEngine.recommend({
          wardrobe: state.wardrobe,
          history: state.history,
          profile: state.profile,
          preference,
          target
        });

        const historyEntry = {
          id: generateId(),
          targetBrand: data.analyzedProduct.brand,
          targetName: data.analyzedProduct.name,
          category: data.analyzedProduct.category,
          cut: data.analyzedProduct.cut,
          stretch: data.analyzedProduct.stretch,
          recommendedSize: data.recommendation.recommendedSize,
          alternativeSize: data.recommendation.alternativeSize,
          confidencePercent: data.recommendation.confidencePercent,
          confidenceLevel: data.recommendation.confidenceLevel,
          actualOutcome: null,
          createdAt: new Date().toISOString()
        };
        state.history.unshift(historyEntry);
        if (state.history.length > 100) state.history = state.history.slice(0, 100);
        lastRecommendationId = historyEntry.id;

        saveState();
        renderHistory();
        renderRecommendationResult(resultBox, data);
      } catch (err) {
        errorBox.textContent = err.message || 'Wystąpił błąd podczas analizy.';
      } finally {
        setLoading(false);
      }
    });

    // Clear session
    document.getElementById('clearSessionBtn')?.addEventListener('click', () => {
      if (!confirm('Czy na pewno chcesz wyczyścić zapisaną szafę, profil i historię rekomendacji?')) return;
      state = createDefaultState();
      analyzedTargetFromVision = null;
      compareVisionState.A = null;
      compareVisionState.B = null;
      lastRecommendationId = null;
      document.getElementById('recommendError').textContent = '';
      document.getElementById('rawDescription').value = '';
      document.getElementById('wardrobeImportText').value = '';
      document.getElementById('wardrobePhotoHint').value = '';
      document.getElementById('targetPhotoBrand').value = '';
      document.getElementById('targetPhotoColor').value = '';
      document.getElementById('wardrobePhotoThumb')?.classList.add('hidden');
      document.getElementById('targetPhotoThumb')?.classList.add('hidden');
      document.getElementById('wardrobeVisionStatus')?.classList.add('hidden');
      document.getElementById('targetVisionStatus')?.classList.add('hidden');
      ['A', 'B'].forEach(slot => {
        const b = document.getElementById(`compareBrand${slot}`); if (b) b.value = '';
        const c = document.getElementById(`compareColor${slot}`); if (c) c.value = '';
        const d = document.getElementById(`compareDesc${slot}`); if (d) d.value = '';
        document.getElementById(`compareThumb${slot}`)?.classList.add('hidden');
        document.getElementById(`compareStatus${slot}`)?.classList.add('hidden');
      });
      resetVerdictCard();
      saveState();
      setGenderMode('WOMEN', false);
    });

    // Cloud auth form (Sign In + Sign Up)
    document.getElementById('cloudAuthForm')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const email = document.getElementById('cloudEmail').value.trim();
      const password = document.getElementById('cloudPassword').value;
      const msg = document.getElementById('cloudAuthMsg');
      const btn = document.getElementById('cloudSignInBtn');
      msg.textContent = 'Loguję...';
      btn.disabled = true;
      try {
        await window.WardrobeCloud.signIn(email, password);
        msg.textContent = '✓ Zalogowano i zsynchronizowano!';
        document.getElementById('cloudPassword').value = '';
      } catch (err) {
        msg.innerHTML = `<span class="error">${escapeHtml(err.message || 'Błąd logowania')}</span>`;
      } finally {
        btn.disabled = false;
      }
    });

    document.getElementById('cloudSignUpBtn')?.addEventListener('click', async () => {
      const email = document.getElementById('cloudEmail').value.trim();
      const password = document.getElementById('cloudPassword').value;
      const msg = document.getElementById('cloudAuthMsg');
      if (!email || password.length < 6) {
        msg.innerHTML = '<span class="error">Podaj poprawny e-mail i hasło (min. 6 znaków).</span>';
        return;
      }
      msg.textContent = 'Tworzę konto...';
      try {
        const res = await window.WardrobeCloud.signUp(email, password);
        if (res.needsEmailConfirm) {
          msg.textContent = '✓ Konto utworzone! Sprawdź skrzynkę e-mail i kliknij link aktywacyjny, a potem zaloguj się.';
        } else {
          msg.textContent = '✓ Konto utworzone i zalogowane!';
          document.getElementById('cloudPassword').value = '';
        }
      } catch (err) {
        msg.innerHTML = `<span class="error">${escapeHtml(err.message || 'Nie udało się utworzyć konta')}</span>`;
      }
    });

    // Backup import
    document.getElementById('importBackupInput')?.addEventListener('change', async (e) => {
      const file = e.target.files?.[0];
      const msg = document.getElementById('backupStatusMsg');
      if (!file) return;
      try {
        const text = await file.text();
        const parsed = JSON.parse(text);
        if (!parsed || typeof parsed !== 'object' || !Array.isArray(parsed.wardrobe)) {
          throw new Error('Nieprawidłowy plik kopii zapasowej Wardrobe Fit.');
        }
        state = sanitizeLoadedState(parsed);
        saveState();
        setGenderMode(state.genderMode, false);
        if (msg) msg.textContent = `✓ Wczytano kopię zapasową (${state.wardrobe.length} ubrań, ${state.history.length} wpisów historii).`;
      } catch (err) {
        if (msg) msg.innerHTML = `<span class="error">${escapeHtml(err.message)}</span>`;
      } finally {
        e.target.value = '';
      }
    });
  }

  function registerServiceWorker() {
    if ('serviceWorker' in navigator && (location.protocol === 'https:' || location.hostname === 'localhost' || location.hostname === '127.0.0.1')) {
      const hadController = Boolean(navigator.serviceWorker.controller);
      let refreshing = false;
      navigator.serviceWorker.addEventListener('controllerchange', () => {
        if (hadController && !refreshing) {
          refreshing = true;
          try { sessionStorage.setItem(INTRO_SEEN_SESSION_KEY, '1'); } catch {}
          window.location.reload();
        }
      });
      navigator.serviceWorker.register('./sw.js', { updateViaCache: 'none' }).catch(() => {});
    }
  }

  function hasIncomingShareParams() {
    try {
      const params = new URLSearchParams(window.location.search);
      return Boolean(params.get('title') || params.get('text') || params.get('url') || params.get('skipIntro') === '1');
    } catch {
      return false;
    }
  }

  function extractSlugDescriptionFromUrl(rawUrl) {
    if (!rawUrl) return '';
    try {
      const u = new URL(rawUrl);
      const hostBrand = u.hostname
        .replace(/^www\./i, '')
        .split('.')[0]
        .replace(/[-_]+/g, ' ');
      const slug = decodeURIComponent(u.pathname)
        .replace(/\.(html?|php|aspx?)$/i, '')
        .split('/')
        .filter(Boolean)
        .filter(seg => seg.length > 2 && !/^(pl|en|de|kobieta|mezczyzna|p|product|item|items)$/i.test(seg))
        .join(' ')
        .replace(/[-_]+/g, ' ')
        .replace(/\b[a-z]*\d{3,}[a-z0-9]*\b/gi, ' ')
        .replace(/\s+/g, ' ')
        .trim();
      return [hostBrand, slug].filter(Boolean).join(' ').trim();
    } catch {
      return '';
    }
  }

  function consumeIncomingShareTarget() {
    try {
      const params = new URLSearchParams(window.location.search);
      const title = (params.get('title') || '').trim();
      const text = (params.get('text') || '').trim();
      const directUrl = (params.get('url') || '').trim();
      if (!title && !text && !directUrl) return;

      const urlMatch = `${text} ${directUrl}`.match(/https?:\/\/\S+/i);
      const detectedUrl = directUrl || (urlMatch ? urlMatch[0] : '');
      const cleanText = text.replace(/https?:\/\/\S+/gi, ' ').replace(/\s+/g, ' ').trim();
      const urlHints = extractSlugDescriptionFromUrl(detectedUrl);

      const parts = [];
      if (title) parts.push(title);
      if (cleanText && cleanText.toLowerCase() !== title.toLowerCase()) parts.push(cleanText);
      if (urlHints && !parts.join(' ').toLowerCase().includes(urlHints.toLowerCase())) {
        parts.push(urlHints);
      }

      const combined = parts.join(' · ').trim();
      if (combined) {
        switchView('STUDIO');
        setTab('AI');
        const descEl = document.getElementById('rawDescription');
        if (descEl) {
          descEl.value = combined;
        }
      }

      const cleanUrl = window.location.pathname + (window.location.hash || '');
      window.history.replaceState({}, '', cleanUrl);
    } catch {
      // ignore malformed URL params
    }
  }

  function playWardrobeIntro() {
    const intro = document.getElementById('wardrobeIntro');
    if (!intro) return;

    let alreadySeen = false;
    try {
      alreadySeen = sessionStorage.getItem(INTRO_SEEN_SESSION_KEY) === '1';
    } catch {}

    if (alreadySeen || hasIncomingShareParams()) {
      try { sessionStorage.setItem(INTRO_SEEN_SESSION_KEY, '1'); } catch {}
      intro.remove();
      return;
    }

    const prefersReduced = Boolean(
      window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches
    );
    let opened = false;
    let removed = false;

    const cleanup = () => {
      if (removed) return;
      removed = true;
      intro.remove();
    };

    const openDoors = () => {
      if (opened) return;
      opened = true;
      try { sessionStorage.setItem(INTRO_SEEN_SESSION_KEY, '1'); } catch {}
      intro.classList.add('is-open');
      setTimeout(() => {
        intro.classList.add('is-done');
        setTimeout(cleanup, 280);
      }, prefersReduced ? 160 : 1280);
    };

    intro.addEventListener('click', openDoors);
    intro.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        openDoors();
      }
    });
  }

  function initApp() {
    applyTheme(localStorage.getItem(THEME_STORAGE_KEY) || 'dark');
    playWardrobeIntro();
    setupBrandSelector('wBrandSelect', 'wBrandCustom');
    setupBrandSelector('tBrandSelect', 'tBrandCustom');
    bindEvents();
    toggleFitAreaVisibility();
    setGenderMode(state.genderMode, false);
    consumeIncomingShareTarget();
    refreshAiBadge();
    registerServiceWorker();

    // Hydrate cached global brand calibration instantly before first paint/interaction
    if (window.WardrobeCloud?.getCachedGlobalCalibration && window.WardrobeEngine?.applyGlobalBrandCalibration) {
      window.WardrobeEngine.applyGlobalBrandCalibration(window.WardrobeCloud.getCachedGlobalCalibration());
    }
    refreshGlobalCalibrationUi();

    // Non-blocking background cloud sync (app is already interactive!)
    if (window.WardrobeCloud) {
      window.WardrobeCloud.init({
        getState: () => state,
        applyRemoteState: (remoteState) => {
          state = sanitizeLoadedState(remoteState);
          saveState({ syncCloud: false });
          setGenderMode(state.genderMode, false);
        },
        onStatusChange: (info) => updateCloudUi(info),
        onGlobalCalibrationLoaded: (rows) => {
          if (window.WardrobeEngine?.applyGlobalBrandCalibration) {
            window.WardrobeEngine.applyGlobalBrandCalibration(rows);
            refreshBrandDropdowns();
            refreshGlobalCalibrationUi();
          }
        }
      });
    }
  }

  // Expose handlers referenced by inline HTML attributes
  window.switchView = switchView;
  window.setGenderMode = setGenderMode;
  window.toggleTheme = toggleTheme;
  window.runQuickExample = runQuickExample;
  window.seedDemoWardrobe = seedDemoWardrobe;
  window.setWardrobeInputTab = setWardrobeInputTab;
  window.importWardrobeOrder = importWardrobeOrder;
  window.updateWardrobeFeedback = updateWardrobeFeedback;
  window.deleteWardrobe = deleteWardrobe;
  window.saveProfile = saveProfile;
  window.markOutcome = markOutcome;
  window.confirmLatestFit = confirmLatestFit;
  window.openSettingsModal = openSettingsModal;
  window.closeSettingsModal = closeSettingsModal;
  window.saveAiSettings = saveAiSettings;
  window.clearAiKey = clearAiKey;
  window.forceCloudSync = forceCloudSync;
  window.handleCloudSignOut = handleCloudSignOut;
  window.toggleShareBrandSignals = toggleShareBrandSignals;
  window.exportBackupJson = exportBackupJson;

  initApp();
})();
