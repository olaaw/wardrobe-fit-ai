let activeMode = 'VISION';
let analyzedTargetFromVision = null;
const compareVisionState = { A: null, B: null };
let lastRecommendationId = null;

function switchView(view) {
    const views = { STUDIO: 'viewStudio', WARDROBE: 'viewWardrobe', HISTORY: 'viewHistory' };
    const pills = { STUDIO: 'navStudio', WARDROBE: 'navWardrobe', HISTORY: 'navHistory' };
    Object.keys(views).forEach(k => {
        document.getElementById(views[k]).classList.toggle('hidden', k !== view);
        document.getElementById(pills[k]).classList.toggle('active', k === view);
    });
    document.getElementById('dnaStrip').classList.toggle('hidden', view !== 'STUDIO');
    const hero = document.getElementById('conciergeHero');
    if (hero) hero.classList.toggle('hidden', view !== 'STUDIO');
}

function getVisitorId() {
    const key = 'wardrobeVisitorId';
    const fromUrl = new URLSearchParams(window.location.search).get('visitor');
    if (fromUrl && fromUrl.trim()) {
        const cleaned = fromUrl.trim().slice(0, 64);
        localStorage.setItem(key, cleaned);
        return cleaned;
    }
    let id = localStorage.getItem(key);
    if (!id) {
        id = (window.crypto && crypto.randomUUID)
            ? crypto.randomUUID()
            : 'v-' + Math.random().toString(36).slice(2) + Date.now().toString(36);
        localStorage.setItem(key, id);
    }
    return id;
}

const PIN_STORAGE_KEY = 'wardrobeAccessPin';
let privatePinRequired = false;

function getStoredPin() {
    return localStorage.getItem(PIN_STORAGE_KEY) || '';
}

function setStoredPin(pin) {
    if (pin && pin.trim()) {
        localStorage.setItem(PIN_STORAGE_KEY, pin.trim());
    } else {
        localStorage.removeItem(PIN_STORAGE_KEY);
    }
}

function showPinOverlay(errorMessage = '') {
    const overlay = document.getElementById('pinLockOverlay');
    const errEl = document.getElementById('pinErrorMsg');
    const input = document.getElementById('pinInput');
    if (overlay) overlay.classList.remove('hidden');
    if (errEl) {
        if (errorMessage) {
            errEl.textContent = errorMessage;
            errEl.classList.remove('hidden');
        } else {
            errEl.textContent = '';
            errEl.classList.add('hidden');
        }
    }
    if (input) {
        input.value = '';
        setTimeout(() => input.focus(), 50);
    }
}

function hidePinOverlay() {
    const overlay = document.getElementById('pinLockOverlay');
    if (overlay) overlay.classList.add('hidden');
}

function lockPrivateApp() {
    setStoredPin('');
    showPinOverlay('');
}

async function apiFetch(url, options = {}) {
    const headers = new Headers(options.headers || {});
    headers.set('X-Wardrobe-Visitor', getVisitorId());
    const pin = getStoredPin();
    if (pin) {
        headers.set('X-Wardrobe-Pin', pin);
    }
    const res = await fetch(url, { ...options, headers });
    if (res.status === 401 && !url.startsWith('/api/auth/')) {
        setStoredPin('');
        showPinOverlay('Sesja wygasła lub kod dostępu się zmienił. Wpisz PIN ponownie.');
    }
    return res;
}

let genderMode = localStorage.getItem('wardrobeGenderMode') || 'WOMEN';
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
        { label: 'Zara · Marynarka', brand: 'Zara', name: 'Marynarka wełniana oversize', category: 'BLAZER', silhouette: 'OVERSIZE', cut: 'OVERSIZE', stretch: 'NONE' },
        { label: 'H&M · Jeansy', brand: 'H&M', name: 'Jeansy straight fit', category: 'TROUSERS', silhouette: 'STRAIGHT', cut: 'REGULAR', stretch: 'LOW' },
        { label: 'Mango · Sukienka', brand: 'Mango', name: 'Sukienka kopertowa', category: 'DRESS', silhouette: 'WRAP', cut: 'SLIM', stretch: 'LOW' }
    ],
    MEN: [
        { label: 'Zara · Marynarka', brand: 'Zara', name: 'Marynarka slim fit', category: 'BLAZER', silhouette: 'FITTED_PENCIL', cut: 'SLIM', stretch: 'LOW' },
        { label: "Levi's · Jeansy", brand: "Levi's", name: 'Jeansy 501 regular', category: 'TROUSERS', silhouette: 'STRAIGHT', cut: 'REGULAR', stretch: 'NONE' },
        { label: 'COS · Koszula', brand: 'COS', name: 'Koszula bawełniana oversize', category: 'TOP', silhouette: 'OVERSIZE', cut: 'OVERSIZE', stretch: 'NONE' }
    ]
};

let sizeLabels = { ...SIZE_LABELS_BY_GENDER[genderMode] };
const categoryLabels = {
    DRESS: 'Sukienka', TOP: 'T-shirt / Top', BLOUSE: 'Bluzka', SHIRT: 'Koszula', BLAZER: 'Marynarka',
    TROUSERS: 'Spodnie', SKIRT: 'Spódnica', COAT: 'Płaszcz'
};
const cutLabels = { SLIM: 'dopasowany', REGULAR: 'standardowy', OVERSIZE: 'luźny' };
const stretchLabels = { NONE: 'bez elastanu', LOW: 'niska elastyczność', HIGH: 'elastyczny materiał' };
const confidenceLabels = { HIGH: 'wysoka pewność', MEDIUM: 'dobra pewność', LOW: 'niższa pewność' };
const feedbackLabels = {
    TOO_TIGHT: 'za ciasne', SLIGHTLY_TIGHT: 'lekko za ciasne', PERFECT: 'idealne',
    SLIGHTLY_LOOSE: 'lekko za luźne', TOO_LOOSE: 'za luźne'
};
const areaLabels = {
    GENERAL: '', BUST: ' · w biuście', SHOULDERS: ' · w ramionach',
    WAIST: ' · w talii', HIPS: ' · w biodrach', LENGTH: ' · na długość'
};

function renderQuickExamples() {
    const container = document.getElementById('quickExampleChips');
    const examples = QUICK_EXAMPLES_BY_GENDER[genderMode];
    container.innerHTML = examples.map((ex, idx) =>
        `<button type="button" class="example-chip" onclick="runQuickExample(${idx})">${ex.label}</button>`
    ).join('');
}

async function runQuickExample(idx) {
    const ex = QUICK_EXAMPLES_BY_GENDER[genderMode][idx];
    if (!ex) return;
    document.querySelectorAll('.example-chip').forEach((c, i) => c.classList.toggle('active', i === idx));
    setTab('MANUAL');
    setBrandValue('tBrandSelect', 'tBrandCustom', ex.brand);
    document.getElementById('tName').value = ex.name;
    document.getElementById('tCategory').value = ex.category;
    document.getElementById('tSilhouette').value = ex.silhouette;
    document.getElementById('tCut').value = ex.cut;
    document.getElementById('tStretch').value = ex.stretch;
    document.getElementById('recommendForm').requestSubmit();
}

const tabVision = document.getElementById('tabVision');
const tabAi = document.getElementById('tabAi');
const tabManual = document.getElementById('tabManual');
const tabCompare = document.getElementById('tabCompare');
const visionFields = document.getElementById('visionFields');
const aiFields = document.getElementById('aiFields');
const manualFields = document.getElementById('manualFields');
const compareFields = document.getElementById('compareFields');

function setTab(mode) {
    activeMode = mode;
    document.getElementById('recommendError').textContent = '';
    [tabVision, tabAi, tabManual, tabCompare].forEach(b => b.classList.remove('active'));
    [visionFields, aiFields, manualFields, compareFields].forEach(f => f.classList.add('hidden'));
    if (mode === 'VISION') {
        tabVision.classList.add('active');
        visionFields.classList.remove('hidden');
    } else if (mode === 'AI') {
        tabAi.classList.add('active');
        aiFields.classList.remove('hidden');
    } else if (mode === 'COMPARE') {
        tabCompare.classList.add('active');
        compareFields.classList.remove('hidden');
    } else {
        tabManual.classList.add('active');
        manualFields.classList.remove('hidden');
    }
}

tabVision.addEventListener('click', () => setTab('VISION'));
tabAi.addEventListener('click', () => setTab('AI'));
tabManual.addEventListener('click', () => setTab('MANUAL'));
tabCompare.addEventListener('click', () => setTab('COMPARE'));

async function compressImageForVision(file, maxDim = 1024, quality = 0.82) {
    if (!file || !file.type || !file.type.startsWith('image/') || file.size < 180 * 1024) {
        return file;
    }
    try {
        const bitmap = await createImageBitmap(file);
        const scale = Math.min(1, maxDim / Math.max(bitmap.width, bitmap.height));
        const width = Math.max(1, Math.round(bitmap.width * scale));
        const height = Math.max(1, Math.round(bitmap.height * scale));
        const canvas = document.createElement('canvas');
        canvas.width = width;
        canvas.height = height;
        const ctx = canvas.getContext('2d');
        ctx.drawImage(bitmap, 0, 0, width, height);
        bitmap.close();
        const blob = await new Promise(resolve => canvas.toBlob(resolve, 'image/jpeg', quality));
        if (!blob || blob.size >= file.size) {
            return file;
        }
        return new File([blob], (file.name || 'photo').replace(/\.[^.]+$/, '') + '.jpg', { type: 'image/jpeg' });
    } catch {
        return file;
    }
}

async function analyzeImageFile(file, hint) {
    const optimizedFile = await compressImageForVision(file);
    const formData = new FormData();
    formData.append('image', optimizedFile);
    if (hint && hint.trim()) {
        formData.append('hint', hint.trim());
    }
    const res = await apiFetch('/api/vision/analyze', { method: 'POST', body: formData });
    const data = await res.json();
    if (!res.ok) {
        throw new Error(data.error || 'Nie udało się przeanalizować zdjęcia');
    }
    return data;
}

async function handleWardrobePhotoFile(file) {
    if (!file) return;
    const thumb = document.getElementById('wardrobePhotoThumb');
    thumb.src = URL.createObjectURL(file);
    thumb.classList.remove('hidden');

    const box = document.getElementById('wardrobeVisionStatus');
    box.classList.remove('hidden');
    box.innerHTML = 'Analizuję zdjęcie metki...';
    try {
        const hint = document.getElementById('wardrobePhotoHint').value;
        const res = await analyzeImageFile(file, hint);
        if (res.analysisMode === 'OFFLINE_FALLBACK' && !res.category) {
            box.innerHTML = `<span class="error">Tryb offline (brak klucza AI Vision) — uzupełnij formularz ręcznie poniżej.</span>`;
            return;
        }
        if (res.brand && res.brand !== 'Unknown') {
            setBrandValue('wBrandSelect', 'wBrandCustom', res.brand);
        }
        if (res.category) {
            document.getElementById('wCategory').value = res.category;
        }
        if (res.size) {
            selectSizePill(res.size);
        }
        box.innerHTML = `
            <strong>Rozpoznano (${res.analysisMode}):</strong>
            ${res.brand || 'Nieznana marka'} · ${categoryLabels[res.category] || res.category || ''}
            ${res.size ? '· rozmiar <strong>' + res.size + '</strong>' : ''}
            ${res.materialNote ? '<br><span class="muted">' + res.materialNote + '</span>' : ''}
            <br><span class="muted">Formularz uzupełniony — kliknij „Dodaj do szafy”.</span>
        `;
    } catch (err) {
        box.innerHTML = `<span class="error">${err.message}</span>`;
    }
}

document.getElementById('wardrobePhotoInput').addEventListener('change', (e) => {
    handleWardrobePhotoFile(e.target.files[0]);
});

const wardrobeVisionDrop = document.getElementById('wardrobeVisionDrop');
wardrobeVisionDrop.addEventListener('dragover', (e) => { e.preventDefault(); wardrobeVisionDrop.classList.add('dragover'); });
wardrobeVisionDrop.addEventListener('dragleave', () => wardrobeVisionDrop.classList.remove('dragover'));
wardrobeVisionDrop.addEventListener('drop', (e) => {
    e.preventDefault();
    wardrobeVisionDrop.classList.remove('dragover');
    const file = e.dataTransfer?.files?.[0];
    if (file && file.type.startsWith('image/')) handleWardrobePhotoFile(file);
});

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

async function handleTargetPhotoFile(file) {
    if (!file) return;
    const thumb = document.getElementById('targetPhotoThumb');
    if (thumb) {
        thumb.src = URL.createObjectURL(file);
        thumb.classList.remove('hidden');
    }
    const box = document.getElementById('targetVisionStatus');
    box.classList.remove('hidden');
    box.innerHTML = 'Kompresuję i analizuję zdjęcie...';
    try {
        const brandHint = (document.getElementById('targetPhotoBrand')?.value || '').trim();
        const colorHint = (document.getElementById('targetPhotoColor')?.value || '').trim();
        const combinedHint = [brandHint, colorHint].filter(Boolean).join(' ');
        const res = await analyzeImageFile(file, combinedHint);
        if (res.analysisMode === 'OFFLINE_FALLBACK' && !res.category) {
            analyzedTargetFromVision = { brand: brandHint || 'Unknown', name: 'Produkt ze zdjęcia', category: 'TOP', cut: 'REGULAR', stretch: 'LOW', silhouette: 'STRAIGHT', color: colorHint };
            const detailsEl = document.getElementById('targetVisionDetails');
            if (detailsEl) detailsEl.open = true;
            box.innerHTML = `<span class="muted">Tryb offline (brak klucza AI Vision) — wpisz sklep, kolor i wybierz szczegóły poniżej.</span>`;
            return;
        }
        analyzedTargetFromVision = res;
        if (res.brand && res.brand !== 'Unknown' && !brandHint) {
            const brandInput = document.getElementById('targetPhotoBrand');
            if (brandInput) brandInput.value = res.brand;
        }
        if (res.color && !colorHint) {
            const colorInput = document.getElementById('targetPhotoColor');
            if (colorInput) colorInput.value = res.color;
        }
        if (res.category) {
            document.getElementById('vCategory').value = res.category;
            syncSilhouetteOptionsForCategory('vCategory', 'vSilhouette');
        }
        if (res.silhouette) document.getElementById('vSilhouette').value = res.silhouette;
        if (res.cut) document.getElementById('vCut').value = res.cut;
        if (res.stretch) document.getElementById('vStretch').value = res.stretch;

        setBrandValue('tBrandSelect', 'tBrandCustom', res.brand || brandHint || 'Unknown');
        document.getElementById('tName').value = res.name || 'Produkt ze zdjęcia';
        document.getElementById('tCategory').value = res.category || 'TOP';
        document.getElementById('tCut').value = res.cut || 'REGULAR';
        document.getElementById('tStretch').value = res.stretch || 'LOW';
        const colorPart = (res.color || colorHint) ? ` · kolor: <strong>${res.color || colorHint}</strong>` : '';
        box.innerHTML = `
            <strong>Rozpoznano:</strong>
            ${res.brand || brandHint || 'Sklep'} — ${res.name || 'Ubranie'} (${categoryLabels[res.category] || res.category}, krój ${cutLabels[res.cut] || res.cut})${colorPart}
            ${res.materialNote ? '<br><span class="muted">' + res.materialNote + '</span>' : ''}
        `;
    } catch (err) {
        box.innerHTML = `<span class="error">${err.message}</span>`;
    }
}

document.getElementById('vCategory')?.addEventListener('change', () => syncSilhouetteOptionsForCategory('vCategory', 'vSilhouette'));
document.getElementById('compareCategoryA')?.addEventListener('change', () => syncSilhouetteOptionsForCategory('compareCategoryA', 'compareSilhouetteA'));
document.getElementById('compareCategoryB')?.addEventListener('change', () => syncSilhouetteOptionsForCategory('compareCategoryB', 'compareSilhouetteB'));

async function handleComparePhotoFile(slot, file) {
    if (!file) return;
    const thumb = document.getElementById(`compareThumb${slot}`);
    if (thumb) {
        thumb.src = URL.createObjectURL(file);
        thumb.classList.remove('hidden');
    }
    const statusBox = document.getElementById(`compareStatus${slot}`);
    const modeTag = document.getElementById(`compareModeTag${slot}`);
    statusBox.classList.remove('hidden');
    statusBox.innerHTML = 'Kompresuję i analizuję zdjęcie...';
    if (modeTag) modeTag.textContent = 'Analizuję AI...';

    try {
        const brandVal = (document.getElementById(`compareBrand${slot}`)?.value || '').trim();
        const colorVal = (document.getElementById(`compareColor${slot}`)?.value || '').trim();
        const descVal = (document.getElementById(`compareDesc${slot}`)?.value || '').trim();
        const hint = [brandVal, colorVal, descVal].filter(Boolean).join(' ');
        const res = await analyzeImageFile(file, hint);
        if (res.analysisMode === 'OFFLINE_FALLBACK' && !res.category) {
            compareVisionState[slot] = { brand: brandVal || 'Unknown', name: `Opcja ${slot}`, category: null, cut: 'REGULAR', stretch: 'LOW', silhouette: 'STRAIGHT', color: colorVal };
            const detailsEl = document.getElementById(`compareDetails${slot}`);
            if (detailsEl) detailsEl.open = true;
            if (modeTag) modeTag.textContent = 'Uzupełnij szczegóły';
            statusBox.innerHTML = `<span class="muted">Zdjęcie dodane (tryb offline) — wpisz sklep, kolor i wybierz kategorię poniżej.</span>`;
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
            <strong>${res.name || categoryLabels[res.category] || 'Ubranie'}</strong>
            (${categoryLabels[res.category] || res.category}, ${cutLabels[res.cut] || res.cut}${detectedColor ? ', ' + detectedColor : ''})
            ${res.materialNote ? '<br><span class="muted">' + res.materialNote + '</span>' : ''}
        `;
    } catch (err) {
        if (modeTag) modeTag.textContent = 'Błąd analizy';
        statusBox.innerHTML = `<span class="error">${err.message}</span>`;
    }
}

['A', 'B'].forEach(slot => {
    const input = document.getElementById(`comparePhoto${slot}`);
    const drop = document.getElementById(`compareDrop${slot}`);
    if (input) {
        input.addEventListener('change', (e) => handleComparePhotoFile(slot, e.target.files[0]));
    }
    if (drop) {
        drop.addEventListener('dragover', (e) => { e.preventDefault(); drop.classList.add('dragover'); });
        drop.addEventListener('dragleave', () => drop.classList.remove('dragover'));
        drop.addEventListener('drop', (e) => {
            e.preventDefault();
            drop.classList.remove('dragover');
            const file = e.dataTransfer?.files?.[0];
            if (file && file.type.startsWith('image/')) handleComparePhotoFile(slot, file);
        });
    }
});

document.getElementById('targetPhotoInput').addEventListener('change', (e) => {
    handleTargetPhotoFile(e.target.files[0]);
});
const targetVisionDrop = document.getElementById('targetVisionDrop');
targetVisionDrop.addEventListener('dragover', (e) => { e.preventDefault(); targetVisionDrop.classList.add('dragover'); });
targetVisionDrop.addEventListener('dragleave', () => targetVisionDrop.classList.remove('dragover'));
targetVisionDrop.addEventListener('drop', (e) => {
    e.preventDefault();
    targetVisionDrop.classList.remove('dragover');
    const file = e.dataTransfer?.files?.[0];
    if (file && file.type.startsWith('image/')) handleTargetPhotoFile(file);
});

document.getElementById('clearSessionBtn').addEventListener('click', async () => {
    if (!confirm('Czy na pewno chcesz wyczyścić zapisaną szafę, profil i historię rekomendacji?')) return;
    await apiFetch('/api/session', { method: 'DELETE' });
    localStorage.removeItem('wardrobeVisitorId');
    localStorage.removeItem('wardrobeCustomBrands');
    analyzedTargetFromVision = null;
    compareVisionState.A = null;
    compareVisionState.B = null;
    lastRecommendationId = null;
    document.getElementById('recommendError').textContent = '';
    document.getElementById('rawDescription').value = '';
    document.getElementById('wardrobeImportText').value = '';
    document.getElementById('wardrobePhotoHint').value = '';
    const targetBrandEl = document.getElementById('targetPhotoBrand');
    if (targetBrandEl) targetBrandEl.value = '';
    const targetColorEl = document.getElementById('targetPhotoColor');
    if (targetColorEl) targetColorEl.value = '';
    document.getElementById('wardrobePhotoInput').value = '';
    document.getElementById('targetPhotoInput').value = '';
    document.getElementById('wardrobeVisionStatus').classList.add('hidden');
    document.getElementById('wardrobeImportStatus').classList.add('hidden');
    document.getElementById('wardrobePhotoThumb').classList.add('hidden');
    document.getElementById('targetPhotoThumb')?.classList.add('hidden');
    document.getElementById('targetVisionStatus').classList.add('hidden');
    ['A', 'B'].forEach(slot => {
        const b = document.getElementById(`compareBrand${slot}`); if (b) b.value = '';
        const c = document.getElementById(`compareColor${slot}`); if (c) c.value = '';
        const d = document.getElementById(`compareDesc${slot}`); if (d) d.value = '';
        const p = document.getElementById(`comparePhoto${slot}`); if (p) p.value = '';
        document.getElementById(`compareThumb${slot}`)?.classList.add('hidden');
        document.getElementById(`compareStatus${slot}`)?.classList.add('hidden');
    });
    resetVerdictCard();
    await Promise.all([loadBrands(), loadWardrobe(), loadProfile(), loadHistory()]);
});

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
        const colorTag = prod.color ? ` · ${prod.color}` : '';
        const colorNote = rec.colorAdvice ? `<div class="compare-color-note"><strong>Kolor:</strong> ${rec.colorAdvice}</div>` : '';
        return `
            <div class="compare-option ${isWinner ? 'winner' : ''}">
                <div class="compare-option-header">
                    <strong>Opcja ${label}: ${prod.brand} · ${prod.name || categoryLabels[prod.category]}${colorTag}</strong>
                    ${badge}
                </div>
                <div class="compare-meta">
                    Rozmiar: <strong>${size}</strong> · ${verdictShort[rec.decisionVerdict] || rec.decisionVerdict} · ${rec.confidencePercent}% pewności
                </div>
                <div class="compare-note">${rec.verdictHeadline || rec.primaryFitDescription}</div>
                ${colorNote}
            </div>
        `;
    };

    resultBox.innerHTML = `
        <div>
            <div class="verdict-eyebrow">Porównanie A vs B</div>
            <h2 class="verdict-product" style="margin:6px 0 14px;">${cmp.summary}</h2>
            ${renderOpt('A', cmp.optionA, cmp.winner === 'A')}
            ${renderOpt('B', cmp.optionB, cmp.winner === 'B')}
        </div>
    `;
    scrollVerdictIntoViewOnMobile(resultBox);
}

function resetVerdictCard() {
    document.getElementById('recommendResult').innerHTML = `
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

async function seedDemoWardrobe() {
    const samples = genderMode === 'MEN'
        ? [
            { brand: 'Zara', category: 'TOP', size: 'L', fitFeedback: 'PERFECT', fitArea: 'GENERAL' },
            { brand: "Levi's", category: 'TROUSERS', size: 'M', fitFeedback: 'PERFECT', fitArea: 'GENERAL' }
        ]
        : [
            { brand: 'COS', category: 'BLAZER', size: 'S', fitFeedback: 'PERFECT', fitArea: 'GENERAL' },
            { brand: 'Zara', category: 'DRESS', size: 'M', fitFeedback: 'PERFECT', fitArea: 'GENERAL' },
            { brand: 'Mango', category: 'TROUSERS', size: 'M', fitFeedback: 'PERFECT', fitArea: 'GENERAL' }
        ];
    for (const item of samples) {
        await apiFetch('/api/wardrobe', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(item)
        });
    }
    await loadWardrobe();
}

document.getElementById('seedDemoBtn').addEventListener('click', seedDemoWardrobe);

function renderBestCuts(choices) {
    const list = document.getElementById('bestCutsList');
    list.innerHTML = choices.map(c => `<li>${c}</li>`).join('');
}

const bodyTypeLabels = {
    UNKNOWN: 'Dobierana z Twojej szafy',
    HOURGLASS: 'Klepsydra',
    PEAR: 'Gruszka',
    APPLE: 'Jabłko',
    INVERTED_TRIANGLE: 'Szersze ramiona / biust',
    RECTANGLE: 'Prosta / atletyczna'
};

const colorUndertoneLabels = {
    UNKNOWN: 'Nie podano',
    WARM: 'Ciepła',
    COOL: 'Chłodna',
    NEUTRAL: 'Neutralna'
};
const colorSeasonLabels = {
    UNKNOWN: '',
    SPRING: 'Wiosna',
    SUMMER: 'Lato',
    AUTUMN: 'Jesień',
    WINTER: 'Zima'
};

function renderProfileSummary(data) {
    const box = document.getElementById('wardrobeProfileSummary');
    if (!box) return;
    const parts = [];
    parts.push(`Wzrost: <strong>${data.heightCm ? data.heightCm + ' cm' : 'Nie podano'}</strong>`);
    parts.push(`Sylwetka: <strong>${bodyTypeLabels[data.bodyType || 'UNKNOWN'] || 'Z szafy'}</strong>`);
    if (genderMode === 'WOMEN' && data.braBandEu && data.braCup) {
        parts.push(`Biustonosz: <strong>${data.braBandEu}${data.braCup}</strong>`);
    }
    if (data.bustCm || data.waistCm || data.hipsCm) {
        const dims = [
            data.bustCm ? `${genderMode === 'MEN' ? 'klatka' : 'biust'} ${data.bustCm}` : null,
            data.waistCm ? `talia ${data.waistCm}` : null,
            data.hipsCm ? `biodra ${data.hipsCm}` : null
        ].filter(Boolean).join(' / ');
        parts.push(`Wymiary: <strong>${dims} cm</strong>`);
    }
    const tone = data.colorUndertone && data.colorUndertone !== 'UNKNOWN' ? colorUndertoneLabels[data.colorUndertone] : '';
    const season = data.colorSeason && data.colorSeason !== 'UNKNOWN' ? colorSeasonLabels[data.colorSeason] : '';
    if (tone || season) {
        parts.push(`Kolorystyka: <strong>${[tone, season].filter(Boolean).join(' · ')}</strong>`);
    }
    box.innerHTML = parts.join(' · ');
}

async function copyWardrobeSyncLink() {
    const url = `${window.location.origin}/?visitor=${encodeURIComponent(getVisitorId())}`;
    const status = document.getElementById('syncLinkStatus');
    try {
        await navigator.clipboard.writeText(url);
        status.textContent = '✓ Skopiowano link! Otwórz go na telefonie, aby połączyć tę samą szafę.';
    } catch {
        status.textContent = `Otwórz na telefonie: ${url}`;
    }
    setTimeout(() => { status.textContent = ''; }, 4000);
}

async function saveProfile() {
    const bandVal = document.getElementById('pBraBand').value;
    const cupVal = document.getElementById('pBraCup').value;
    const heightVal = document.getElementById('pHeight').value;
    const bodyTypeVal = document.getElementById('pBodyType').value;
    const bustVal = document.getElementById('pBust').value;
    const waistVal = document.getElementById('pWaist').value;
    const hipsVal = document.getElementById('pHips').value;
    const undertoneVal = document.getElementById('pColorUndertone').value;
    const seasonVal = document.getElementById('pColorSeason').value;
    const status = document.getElementById('pProfileSaved');
    if (genderMode === 'WOMEN' && ((bandVal && !cupVal) || (!bandVal && cupVal))) {
        status.innerHTML = '<span class="error">Wybierz obwód i miseczkę</span>';
        return;
    }
    const res = await apiFetch('/api/profile', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            heightCm: heightVal ? parseInt(heightVal, 10) : null,
            bodyType: bodyTypeVal,
            braBandEu: (genderMode === 'WOMEN' && bandVal) ? parseInt(bandVal, 10) : null,
            braCup: (genderMode === 'WOMEN' && cupVal) ? cupVal : null,
            genderMode,
            bustCm: bustVal ? parseInt(bustVal, 10) : null,
            waistCm: waistVal ? parseInt(waistVal, 10) : null,
            hipsCm: hipsVal ? parseInt(hipsVal, 10) : null,
            colorUndertone: undertoneVal || 'UNKNOWN',
            colorSeason: seasonVal || 'UNKNOWN'
        })
    });
    if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        status.innerHTML = `<span class="error">${err.error || 'Błąd zapisu'}</span>`;
        return;
    }
    const data = await res.json();
    if (data.colorUndertone) document.getElementById('pColorUndertone').value = data.colorUndertone;
    renderProfileSummary(data);
    renderBestCuts(data.bestClothingChoices || []);
    status.textContent = '✓ Zapisano w profilu!';
    setTimeout(() => { status.textContent = 'Zapisuje się automatycznie'; }, 2500);
}

['pHeight', 'pBodyType', 'pBust', 'pWaist', 'pHips', 'pColorUndertone', 'pColorSeason'].forEach(id => {
    document.getElementById(id)?.addEventListener('change', saveProfile);
});
document.getElementById('pBraBand')?.addEventListener('change', () => {
    const band = document.getElementById('pBraBand').value;
    const cup = document.getElementById('pBraCup').value;
    if ((band && cup) || (!band && !cup)) saveProfile();
});
document.getElementById('pBraCup')?.addEventListener('change', () => {
    const band = document.getElementById('pBraBand').value;
    const cup = document.getElementById('pBraCup').value;
    if ((band && cup) || (!band && !cup)) saveProfile();
});

async function loadProfile() {
    const res = await apiFetch('/api/profile');
    if (!res.ok) return;
    const data = await res.json();
    if (data.genderMode && data.genderMode !== genderMode) {
        setGenderMode(data.genderMode, false, false);
    }
    document.getElementById('pHeight').value = data.heightCm || '';
    document.getElementById('pBodyType').value = data.bodyType || 'UNKNOWN';
    document.getElementById('pBraBand').value = data.braBandEu ? String(data.braBandEu) : '';
    document.getElementById('pBraCup').value = data.braCup || '';
    document.getElementById('pBust').value = data.bustCm || '';
    document.getElementById('pWaist').value = data.waistCm || '';
    document.getElementById('pHips').value = data.hipsCm || '';
    document.getElementById('pColorUndertone').value = data.colorUndertone || 'UNKNOWN';
    document.getElementById('pColorSeason').value = data.colorSeason || 'UNKNOWN';
    renderProfileSummary(data);
    renderBestCuts(data.bestClothingChoices || []);
}

function renderDnaStrip(items) {
    document.getElementById('navWardrobe').textContent = `Moja szafa (${items.length})`;
    const chips = document.getElementById('dnaChips');
    const sub = document.getElementById('dnaSubtitle');
    if (!items.length) {
        sub.textContent = 'Brak bazy odniesienia — załaduj przykład lub dodaj ulubione ubranie.';
        chips.innerHTML = '';
        return;
    }
    sub.textContent = 'Twoja baza odniesienia:';
    chips.innerHTML = items.slice(0, 4).map(item => {
        const isPerfect = item.fitFeedback === 'PERFECT';
        const fbText = feedbackLabels[item.fitFeedback] || item.fitFeedback;
        return `<span class="dna-chip"><span class="dna-dot ${isPerfect ? '' : 'warn'}"></span>${item.brand} · ${sizeLabels[item.size] || item.size} (${fbText})</span>`;
    }).join('') + (items.length > 4 ? `<span class="dna-chip">+${items.length - 4} więcej</span>` : '');
}

function renderWardrobeCoverage(items) {
    const box = document.getElementById('wardrobeCoverage');
    const hasUpper = items.some(i => ['TOP', 'BLAZER', 'COAT', 'DRESS'].includes(i.category));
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

const trouserFitLabels = {
    SKINNY: 'Skinny / Rurki',
    SLIM: 'Slim / Tapered',
    STRAIGHT: 'Proste',
    MOM_CARROT: 'Mom fit / Carrot',
    WIDE_LEG: 'Wide-leg / Relaxed',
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
const stretchShortLabels = {
    NONE: 'Sztywny',
    LOW: 'Lekki stretch',
    HIGH: 'Elastyczny'
};
const lengthShortLabels = {
    SHORT: 'Krótka',
    REGULAR: 'Midi/Std',
    LONG: 'Długa'
};

function toggleTrouserFitVisibility() {
    const cat = document.getElementById('wCategory').value;
    const isTrousers = cat === 'TROUSERS';
    const showLength = cat === 'DRESS' || cat === 'SKIRT' || cat === 'TROUSERS' || cat === 'COAT';

    document.getElementById('wTrouserFitGroup').classList.toggle('hidden', !isTrousers);
    document.getElementById('wSilhouetteGroup').classList.toggle('hidden', isTrousers);
    document.getElementById('wLengthGroup').classList.toggle('hidden', !showLength);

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

document.getElementById('wCategory').addEventListener('change', toggleTrouserFitVisibility);

let initialRouteApplied = false;

async function loadWardrobe() {
    const res = await apiFetch('/api/wardrobe');
    const items = await res.json();
    renderDnaStrip(items);
    renderWardrobeCoverage(items);
    document.getElementById('goToStudioBtn').classList.toggle('hidden', items.length === 0);
    if (!initialRouteApplied) {
        initialRouteApplied = true;
        switchView(items.length === 0 ? 'WARDROBE' : 'STUDIO');
    }
    const container = document.getElementById('wardrobeList');
    container.innerHTML = items.length ? '' : `
        <div style="text-align:center; padding: 16px 0;">
            <p class="muted" style="margin: 0 0 10px;">Brak ubrań w szafie. Użyj formularza obok lub załaduj przykładową szafę:</p>
            <button type="button" class="secondary" onclick="seedDemoWardrobe()">+ Załaduj przykładową szafę (1 klik)</button>
        </div>
    `;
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
        if (item.length && lengthShortLabels[item.length]) {
            details.push(lengthShortLabels[item.length]);
        }
        if (item.fabricType && fabricTypeShortLabels[item.fabricType]) {
            details.push(fabricTypeShortLabels[item.fabricType]);
        } else if (item.stretch && stretchShortLabels[item.stretch]) {
            details.push(stretchShortLabels[item.stretch]);
        }
        const trouserTag = details.length ? ` (${details.join(' · ')})` : '';
        const returnBadge = item.returnedDueToFit ? '<span class="return-pill">Zwrot</span>' : '';
        const crossHint = buildCrossBrandHint(item);
        const feedbackOptions = Object.entries(feedbackLabels)
            .map(([val, lbl]) => `<option value="${val}" ${item.fitFeedback === val ? 'selected' : ''}>${lbl}</option>`)
            .join('');
        div.innerHTML = `
            <div>
                <span><strong>${item.brand}</strong> · ${categoryLabels[item.category] || item.category}${trouserTag} · <strong>${sizeLabels[item.size] || item.size}</strong>${area}${returnBadge}</span>
                ${crossHint ? `<span class="cross-brand-hint">${crossHint}</span>` : ''}
            </div>
            <div class="item-actions">
                <select class="inline-feedback-select" onchange="updateWardrobeFeedback(${item.id}, this.value)" aria-label="Zmień dopasowanie">
                    ${feedbackOptions}
                </select>
                <button class="secondary" onclick="deleteWardrobe(${item.id})">Usuń</button>
            </div>
        `;
        container.appendChild(div);
    });
}

async function updateWardrobeFeedback(id, fitFeedback) {
    await apiFetch(`/api/wardrobe/${id}`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ fitFeedback })
    });
    await Promise.all([loadWardrobe(), loadProfile()]);
}

async function deleteWardrobe(id) {
    await apiFetch(`/api/wardrobe/${id}`, { method: 'DELETE' });
    await Promise.all([loadWardrobe(), loadProfile()]);
}

async function loadHistory() {
    const res = await apiFetch('/api/recommendations/history');
    const items = await res.json();
    if (items.length > 0) {
        lastRecommendationId = items[0].id;
    }
    const container = document.getElementById('historyList');
    container.innerHTML = items.length ? '' : '<p class="muted">Brak zapisanych rekomendacji.</p>';
    items.forEach(item => {
        const div = document.createElement('div');
        div.className = 'item';
        const outcome = item.actualOutcome ? ` · Wynik: <strong>${item.actualOutcome}</strong>` : '';
        div.innerHTML = `
            <span>
                <strong>${item.targetBrand}</strong> — ${item.targetName}
                → <strong>${sizeLabels[item.recommendedSize] || item.recommendedSize}</strong> (${item.confidencePercent}%)${outcome}
            </span>
            <span>
                <button class="secondary outcome-btn ${item.actualOutcome === 'PASUJE' ? 'active' : ''}" onclick="markOutcome(${item.id}, 'PASUJE')">Pasuje ✓</button>
                <button class="secondary outcome-btn ${item.actualOutcome === 'ZA_CIASNE' ? 'active' : ''}" onclick="markOutcome(${item.id}, 'ZA_CIASNE')">Za małe</button>
                <button class="secondary outcome-btn ${item.actualOutcome === 'ZA_LUZNE' ? 'active' : ''}" onclick="markOutcome(${item.id}, 'ZA_LUZNE')">Za duże</button>
                <button class="secondary outcome-btn ${item.actualOutcome === 'ZWROT' ? 'active' : ''}" onclick="markOutcome(${item.id}, 'ZWROT')">Zwrot</button>
            </span>
        `;
        container.appendChild(div);
    });
}

async function markOutcome(id, outcome) {
    await apiFetch(`/api/recommendations/${id}/outcome`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ outcome })
    });
    loadHistory();
}

async function confirmLatestFit(btn) {
    if (!lastRecommendationId) {
        switchView('HISTORY');
        return;
    }
    await markOutcome(lastRecommendationId, 'PASUJE');
    btn.textContent = '✓ Potwierdzono: Pasuje!';
    btn.disabled = true;
}

document.getElementById('wardrobeForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const selectedBrand = getBrandValue('wBrandSelect', 'wBrandCustom');
    const selectedCategory = document.getElementById('wCategory').value;
    const selectedSize = document.getElementById('wSize').value;
    const res = await apiFetch('/api/wardrobe', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            brand: selectedBrand,
            category: selectedCategory,
            size: selectedSize,
            fitFeedback: document.getElementById('wFeedback').value,
            fitArea: document.getElementById('wFitArea').value,
            returnedDueToFit: document.getElementById('wReturnedDueToFit').checked,
            trouserFit: selectedCategory === 'TROUSERS' ? (document.getElementById('wTrouserFit').value || null) : null,
            silhouette: selectedCategory !== 'TROUSERS' ? (document.getElementById('wSilhouette').value || null) : null,
            fabricType: document.getElementById('wFabricType').value || null,
            length: !document.getElementById('wLengthGroup').classList.contains('hidden')
                ? (document.getElementById('wLength').value || null)
                : null
        })
    });
    const toast = document.getElementById('wardrobeAddedToast');
    if (!res.ok) {
        const errData = await res.json().catch(() => ({}));
        toast.innerHTML = `<span class="error">Nie udało się zapisać: ${errData.error || 'Błąd serwera'}</span>`;
        toast.classList.remove('hidden');
        return;
    }
    saveCustomBrand(selectedBrand);
    setBrandValue('wBrandSelect', 'wBrandCustom', '');
    selectFeedbackPill('PERFECT');
    toggleTrouserFitVisibility();
    await Promise.all([loadWardrobe(), loadProfile()]);

    toast.textContent = `✓ Dodano ${selectedBrand} · ${categoryLabels[selectedCategory] || selectedCategory} ${sizeLabels[selectedSize] || selectedSize} do szafy`;
    toast.classList.remove('hidden');
    clearTimeout(window._wardrobeToastTimer);
    window._wardrobeToastTimer = setTimeout(() => toast.classList.add('hidden'), 2800);
});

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

function buildCompareSlotPayload(slot, preference) {
    const vision = compareVisionState[slot];
    const brand = (document.getElementById(`compareBrand${slot}`)?.value || '').trim();
    const color = (document.getElementById(`compareColor${slot}`)?.value || '').trim();
    const category = document.getElementById(`compareCategory${slot}`)?.value || '';
    const silhouette = document.getElementById(`compareSilhouette${slot}`)?.value || '';
    const cut = document.getElementById(`compareCut${slot}`)?.value || '';
    const stretch = document.getElementById(`compareStretch${slot}`)?.value || '';
    const desc = (document.getElementById(`compareDesc${slot}`)?.value || '').trim();

    if (!vision && !brand && !desc && !category) {
        return null;
    }

    if (desc && !vision && !category) {
        return {
            rawDescription: desc,
            brand: brand || null,
            color: color || null,
            preference
        };
    }

    return {
        rawDescription: desc || null,
        brand: brand || (vision && vision.brand && vision.brand !== 'Unknown' ? vision.brand : 'Unknown'),
        name: (vision && vision.name) ? vision.name : (category ? (categoryLabels[category] || 'Produkt') : `Opcja ${slot}`),
        category: category || (vision ? vision.category : 'TOP') || 'TOP',
        silhouette: silhouette || (vision ? vision.silhouette : 'STRAIGHT') || 'STRAIGHT',
        cut: cut || (vision ? vision.cut : 'REGULAR') || 'REGULAR',
        stretch: stretch || (vision ? vision.stretch : 'LOW') || 'LOW',
        color: color || (vision ? vision.color : null) || null,
        preference
    };
}

document.getElementById('recommendForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const errorBox = document.getElementById('recommendError');
    const resultBox = document.getElementById('recommendResult');
    const submitBtn = document.getElementById('recommendSubmitBtn');
    const originalBtnText = submitBtn ? submitBtn.textContent : 'Sprawdź, czy będzie pasować →';
    errorBox.textContent = '';

    const setLoading = (loading) => {
        if (!submitBtn) return;
        submitBtn.disabled = loading;
        submitBtn.textContent = loading ? 'Analizuję dopasowanie...' : originalBtnText;
    };

    try {
        if (activeMode === 'COMPARE') {
            const preference = document.getElementById('preference').value;
            const productA = buildCompareSlotPayload('A', preference);
            const productB = buildCompareSlotPayload('B', preference);
            if (!productA || !productB) {
                errorBox.textContent = 'Dodaj zdjęcie albo wpisz sklep / opis dla obu opcji (A i B), aby je porównać.';
                return;
            }
            setLoading(true);
            const res = await apiFetch('/api/recommendations/compare', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ productA, productB })
            });
            const cmp = await res.json();
            if (!res.ok) {
                errorBox.textContent = cmp.error || 'Nie udało się porównać produktów.';
                return;
            }
            renderComparisonResult(resultBox, cmp);
            return;
        }

        let payload;
        if (activeMode === 'AI') {
            const rawDescription = document.getElementById('rawDescription').value.trim();
            if (!rawDescription) {
                errorBox.textContent = 'Wklej opis produktu ze sklepu przed sprawdzeniem rozmiaru.';
                return;
            }
            payload = { rawDescription, preference: document.getElementById('preference').value };
        } else if (activeMode === 'VISION') {
            const brandInput = (document.getElementById('targetPhotoBrand')?.value || '').trim();
            const colorInput = (document.getElementById('targetPhotoColor')?.value || '').trim();
            if (!analyzedTargetFromVision && !brandInput) {
                errorBox.textContent = 'Najpierw wybierz zdjęcie/zrzut ekranu produktu (albo wpisz sklep / kliknij przykład poniżej).';
                return;
            }
            payload = {
                brand: brandInput || (analyzedTargetFromVision ? analyzedTargetFromVision.brand : 'Unknown'),
                name: (analyzedTargetFromVision && analyzedTargetFromVision.name) ? analyzedTargetFromVision.name : 'Produkt ze zdjęcia',
                category: document.getElementById('vCategory')?.value || (analyzedTargetFromVision ? analyzedTargetFromVision.category : 'TOP'),
                silhouette: document.getElementById('vSilhouette')?.value || (analyzedTargetFromVision ? analyzedTargetFromVision.silhouette : 'STRAIGHT'),
                cut: document.getElementById('vCut')?.value || (analyzedTargetFromVision ? analyzedTargetFromVision.cut : 'REGULAR'),
                stretch: document.getElementById('vStretch')?.value || (analyzedTargetFromVision ? analyzedTargetFromVision.stretch : 'LOW'),
                color: colorInput || (analyzedTargetFromVision ? analyzedTargetFromVision.color : null) || null,
                preference: document.getElementById('preference').value
            };
        } else {
            const modelHeightVal = document.getElementById('tModelHeight').value;
            const manualBrand = getBrandValue('tBrandSelect', 'tBrandCustom');
            saveCustomBrand(manualBrand);
            payload = {
                brand: manualBrand,
                name: document.getElementById('tName').value,
                category: document.getElementById('tCategory').value,
                silhouette: document.getElementById('tSilhouette').value,
                cut: document.getElementById('tCut').value,
                stretch: document.getElementById('tStretch').value,
                modelHeightCm: modelHeightVal ? parseInt(modelHeightVal, 10) : null,
                preference: document.getElementById('preference').value
            };
        }

        setLoading(true);
        const res = await apiFetch('/api/recommendations', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        const data = await res.json();
        if (!res.ok) {
            errorBox.textContent = data.error || 'Wystąpił błąd';
            return;
        }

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
        if (rec.alternativeFitDescription) extraParts.push(rec.alternativeFitDescription);
        if (rec.styleMatchAdvice) extraParts.push(`<strong>Fason:</strong> ${rec.styleMatchAdvice}`);
        if (rec.lengthAdvice) extraParts.push(`<strong>Długość:</strong> ${rec.lengthAdvice}`);
        if (rec.colorAdvice) extraParts.push(`<strong>Kolor:</strong> ${rec.colorAdvice}`);
        const notesHtml = rec.riskNotes && rec.riskNotes.length
            ? `<ul>${rec.riskNotes.map(n => `<li>${n}</li>`).join('')}</ul>`
            : '';

        const verdictLabels = {
            BUY: 'Bezpieczny wybór',
            TRY_TWO_SIZES: 'Na granicy — warto rozważyć dwa rozmiary',
            SKIP_HIGH_RISK: 'Ryzyko zwrotu — lepiej odpuścić'
        };
        const verdictKey = verdictLabels[rec.decisionVerdict] ? rec.decisionVerdict : 'TRY_TWO_SIZES';
        const colorMeta = prod.color ? ` · kolor ${prod.color}` : '';

        resultBox.innerHTML = `
            <div>
                <div class="verdict-banner ${verdictKey}">
                    <div class="verdict-banner-label">${verdictLabels[verdictKey]}</div>
                    <div class="verdict-banner-headline">${rec.verdictHeadline || ''}</div>
                </div>
                <div class="verdict-top">
                    <div>
                        <div class="verdict-eyebrow">Moja rekomendacja</div>
                        <h2 class="verdict-product">${prod.brand} · ${prod.name || categoryLabels[prod.category] || prod.category}</h2>
                        <div class="verdict-meta">${categoryLabels[prod.category] || prod.category} · krój ${cutLabels[prod.cut] || prod.cut} · ${stretchLabels[prod.stretch] || prod.stretch}${colorMeta}</div>
                    </div>
                    <span class="confidence-pill ${rec.confidenceLevel}">✓ ${rec.confidencePercent}% pewności</span>
                </div>

                <div class="size-centerpiece">
                    <div class="size-bracket">
                        <span class="size-hero">${sizeLabel}</span>
                    </div>
                    <div class="size-caption">Najlepszy rozmiar dla Twojej sylwetki</div>
                </div>

                <div class="radar-box">
                    <div class="radar-title">Jak będzie leżeć?</div>
                    ${radarRows}
                </div>

                <div class="why-box">
                    <strong>✦ Dlaczego ${sizeLabel}?</strong>
                    ${rec.primaryFitDescription}
                    ${(extraParts.length || notesHtml) ? `<div class="why-extra">${extraParts.join('<br>')}${notesHtml}</div>` : ''}
                </div>
            </div>

            <div class="verdict-actions">
                <button type="button" class="mirror-btn-ghost" onclick="switchView('HISTORY')">Zobacz w historii</button>
                <button type="button" class="mirror-btn-primary" onclick="confirmLatestFit(this)">✓ Kupione · potwierdź dopasowanie</button>
            </div>
        `;
        scrollVerdictIntoViewOnMobile(resultBox);
        await loadHistory();
    } finally {
        setLoading(false);
    }
});

const CUSTOM_BRAND_VALUE = '__CUSTOM__';
const CUSTOM_BRANDS_KEY = 'wardrobeCustomBrands';
const FALLBACK_BRANDS = [
    'Bershka', 'COS', 'Cropp', 'H&M', 'House', "Levi's", 'Mango', 'Massimo Dutti',
    'Medicine', 'Mohito', 'Pull&Bear', 'Reserved', 'Sinsay', 'Stradivarius', 'Zara'
];
let baseBrands = [...FALLBACK_BRANDS];
let brandOffsets = {};
const SIZE_ORDER = ['XS', 'S', 'M', 'L', 'XL', 'XXL'];
const FEEDBACK_RANK_SHIFT = {
    TOO_TIGHT: 1.0, SLIGHTLY_TIGHT: 0.5, PERFECT: 0.0, SLIGHTLY_LOOSE: -0.5, TOO_LOOSE: -1.0
};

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

function setWardrobeInputTab(tab) {
    const isManual = tab === 'MANUAL';
    const isScan = tab === 'SCAN';
    const isImport = tab === 'IMPORT';
    document.getElementById('wTabManual').classList.toggle('active', isManual);
    document.getElementById('wTabScan').classList.toggle('active', isScan);
    document.getElementById('wTabImport').classList.toggle('active', isImport);
    document.getElementById('wardrobeVisionDrop').classList.toggle('hidden', !isScan);
    document.getElementById('wardrobeImportBox').classList.toggle('hidden', !isImport);
    document.getElementById('wardrobeForm').classList.toggle('hidden', isImport);
}

async function importWardrobeOrder() {
    const rawText = document.getElementById('wardrobeImportText').value.trim();
    const statusBox = document.getElementById('wardrobeImportStatus');
    if (!rawText) {
        statusBox.classList.remove('hidden');
        statusBox.innerHTML = '<span class="error">Wklej przynajmniej jedną pozycję zamówienia, np. „Zara marynarka M”.</span>';
        return;
    }
    statusBox.classList.remove('hidden');
    statusBox.textContent = 'Importuję ubrania...';
    try {
        const res = await apiFetch('/api/wardrobe/import', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ rawText })
        });
        const data = await res.json();
        if (!res.ok) throw new Error(data.error || 'Nie udało się zaimportować');
        document.getElementById('wardrobeImportText').value = '';
        statusBox.innerHTML = `<strong>✓ Zaimportowano ${data.length} ${data.length === 1 ? 'ubranie' : 'ubrania/ubrań'} do szafy.</strong>`;
        await loadWardrobe();
    } catch (err) {
        statusBox.innerHTML = `<span class="error">${err.message}</span>`;
    }
}

function getCustomBrands() {
    try {
        const parsed = JSON.parse(localStorage.getItem(CUSTOM_BRANDS_KEY) || '[]');
        return Array.isArray(parsed) ? parsed : [];
    } catch (_) { return []; }
}

function mergeBrands(primary, custom) {
    const seen = new Set();
    const merged = [];
    [...primary, ...custom].forEach(b => {
        const trimmed = (b || '').trim();
        if (!trimmed) return;
        const key = trimmed.toLowerCase();
        if (!seen.has(key)) { seen.add(key); merged.push(trimmed); }
    });
    return merged.sort((a, b) => a.localeCompare(b, 'pl', { sensitivity: 'base' }));
}

function saveCustomBrand(brand) {
    const trimmed = (brand || '').trim();
    if (!trimmed) return;
    if (baseBrands.some(b => b.toLowerCase() === trimmed.toLowerCase())) return;
    const custom = getCustomBrands();
    if (!custom.some(b => b.toLowerCase() === trimmed.toLowerCase())) {
        custom.push(trimmed);
        localStorage.setItem(CUSTOM_BRANDS_KEY, JSON.stringify(custom));
        const allBrands = mergeBrands(baseBrands, custom);
        const currentTargetBrand = getBrandValue('tBrandSelect', 'tBrandCustom') || 'Zara';
        populateBrandSelect('wBrandSelect', 'wBrandCustom', allBrands, '');
        populateBrandSelect('tBrandSelect', 'tBrandCustom', allBrands, currentTargetBrand);
    }
}

function updateBrandBadge() {
    const badgeBox = document.getElementById('wBrandBadge');
    if (!badgeBox) return;
    const select = document.getElementById('wBrandSelect');
    if (!select.value) { badgeBox.innerHTML = ''; return; }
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
    select.addEventListener('change', () => {
        const isCustom = select.value === CUSTOM_BRAND_VALUE;
        customInput.classList.toggle('hidden', !isCustom);
        customInput.required = isCustom && select.required;
        if (isCustom) customInput.focus(); else customInput.value = '';
        if (selectId === 'wBrandSelect') updateBrandBadge();
    });
}

function populateBrandSelect(selectId, customInputId, brands, defaultValue) {
    const select = document.getElementById(selectId);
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
    return select.value === CUSTOM_BRAND_VALUE ? document.getElementById(customInputId).value.trim() : select.value;
}

function setBrandValue(selectId, customInputId, brand) {
    const select = document.getElementById(selectId);
    const customInput = document.getElementById(customInputId);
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
        select.value = CUSTOM_BRAND_VALUE;
        customInput.classList.remove('hidden');
        customInput.required = select.required;
        customInput.value = brand;
    }
    if (selectId === 'wBrandSelect') updateBrandBadge();
}

async function loadBrands() {
    baseBrands = [...FALLBACK_BRANDS];
    try {
        const [brandsRes, offsetsRes] = await Promise.all([apiFetch('/api/brands'), apiFetch('/api/brands/offsets')]);
        if (brandsRes.ok) {
            const data = await brandsRes.json();
            if (Array.isArray(data) && data.length > 0) baseBrands = data;
        }
        if (offsetsRes.ok) brandOffsets = await offsetsRes.json();
    } catch (_) {}
    const allBrands = mergeBrands(baseBrands, getCustomBrands());
    populateBrandSelect('wBrandSelect', 'wBrandCustom', allBrands, '');
    populateBrandSelect('tBrandSelect', 'tBrandCustom', allBrands, 'Zara');
    const datalist = document.getElementById('brandSuggestionsList');
    if (datalist) {
        datalist.innerHTML = allBrands.map(b => `<option value="${b}">`).join('');
    }
}

function selectSizePill(size) {
    document.getElementById('wSize').value = size;
    document.querySelectorAll('#wSizePills .size-pill').forEach(btn => btn.classList.toggle('active', btn.dataset.size === size));
}
document.querySelectorAll('#wSizePills .size-pill').forEach(btn => btn.addEventListener('click', () => selectSizePill(btn.dataset.size)));

function selectFeedbackPill(feedback) {
    document.getElementById('wFeedback').value = feedback;
    document.querySelectorAll('#wFeedbackPills .feedback-pill').forEach(btn => btn.classList.toggle('active', btn.dataset.feedback === feedback));
    toggleFitAreaVisibility();
}
document.querySelectorAll('#wFeedbackPills .feedback-pill').forEach(btn => btn.addEventListener('click', () => selectFeedbackPill(btn.dataset.feedback)));

function toggleFitAreaVisibility() {
    const feedback = document.getElementById('wFeedback').value;
    const wrapper = document.getElementById('wFitAreaWrapper');
    const isPerfect = feedback === 'PERFECT';
    wrapper.classList.toggle('hidden', isPerfect);
    if (isPerfect) {
        document.getElementById('wFitArea').value = 'GENERAL';
        document.getElementById('wReturnedDueToFit').checked = false;
    } else if (feedback === 'TOO_TIGHT' || feedback === 'TOO_LOOSE') {
        document.getElementById('wReturnedDueToFit').checked = true;
    } else {
        document.getElementById('wReturnedDueToFit').checked = false;
    }
}

function populateCategorySelect(selectId, options) {
    const select = document.getElementById(selectId);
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

async function setGenderMode(mode, syncBackend = false, reloadWardrobe = true) {
    genderMode = mode === 'MEN' ? 'MEN' : 'WOMEN';
    localStorage.setItem('wardrobeGenderMode', genderMode);
    document.getElementById('genderWomenBtn').classList.toggle('active', genderMode === 'WOMEN');
    document.getElementById('genderMenBtn').classList.toggle('active', genderMode === 'MEN');

    sizeLabels = { ...SIZE_LABELS_BY_GENDER[genderMode] };
    document.querySelectorAll('#wSizePills .size-pill').forEach(btn => {
        btn.textContent = sizeLabels[btn.dataset.size] || btn.dataset.size;
    });

    const catOptions = CATEGORY_OPTIONS_BY_GENDER[genderMode];
    populateCategorySelect('wCategory', catOptions);
    populateCategorySelect('tCategory', catOptions);
    if (document.getElementById('vCategory')) populateCategorySelect('vCategory', catOptions);
    const compareCatOptions = [{ value: '', label: 'Auto (z AI/opisu)' }, ...catOptions];
    if (document.getElementById('compareCategoryA')) populateCategorySelect('compareCategoryA', compareCatOptions);
    if (document.getElementById('compareCategoryB')) populateCategorySelect('compareCategoryB', compareCatOptions);
    renderQuickExamples();

    document.getElementById('pBraCard')?.classList.toggle('hidden', genderMode === 'MEN');
    const bustLabelEl = document.getElementById('pBustLabel');
    if (bustLabelEl) bustLabelEl.textContent = genderMode === 'MEN' ? 'Klatka (cm)' : 'Biust (cm)';

    if (genderMode === 'MEN') {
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
        document.getElementById('wFitAreaBustOption').textContent = 'W klatce piersiowej';
        document.getElementById('wardrobePhotoHint').placeholder = 'Opcjonalna podpowiedź, np. Zara koszula M';
        document.getElementById('rawDescription').placeholder = 'np. Zara koszula slim fit, 98% bawełna, 2% elastan, model ma 184 cm i nosi L';
        populateCategorySelect('tSilhouette', [
            { value: 'FITTED_PENCIL', label: 'Slim Fit / Dopasowany' },
            { value: 'STRAIGHT', label: 'Regular / Klasyczny' },
            { value: 'OVERSIZE', label: 'Oversize / Luźny' },
            { value: 'FLARED_A_LINE', label: 'Relaxed / Szerszy dół' }
        ]);
        const menBodyTypes = [
            { value: 'UNKNOWN', label: 'Nie znam (z szafy / wymiarów)' },
            { value: 'RECTANGLE', label: 'Klasyczna / Prosta' },
            { value: 'INVERTED_TRIANGLE', label: 'Atletyczna / Szerokie ramiona (V)' },
            { value: 'APPLE', label: 'Pełniejsza w pasie' },
            { value: 'PEAR', label: 'Szersze biodra / uda' },
            { value: 'HOURGLASS', label: 'Proporcjonalna' }
        ];
        populateCategorySelect('pBodyType', menBodyTypes);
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
        document.getElementById('wFitAreaBustOption').textContent = 'W biuście';
        document.getElementById('wardrobePhotoHint').placeholder = 'Opcjonalna podpowiedź, np. Zara sukienka M';
        document.getElementById('rawDescription').placeholder = 'np. Mohito sukienka rozkloszowana, 98% bawełna, 2% elastan, modelka ma 176 cm i nosi S';
        populateCategorySelect('tSilhouette', [
            { value: 'FITTED_PENCIL', label: 'Ołówkowy / dopasowany' },
            { value: 'FLARED_A_LINE', label: 'Rozkloszowany / trapezowy' },
            { value: 'WRAP', label: 'Kopertowy / wiązany' },
            { value: 'STRAIGHT', label: 'Prosty' },
            { value: 'OVERSIZE', label: 'Oversize / luźny' }
        ]);
        const womenBodyTypes = [
            { value: 'UNKNOWN', label: 'Nie znam (z szafy / wymiarów)' },
            { value: 'HOURGLASS', label: 'Klepsydra' },
            { value: 'PEAR', label: 'Gruszka' },
            { value: 'APPLE', label: 'Jabłko' },
            { value: 'INVERTED_TRIANGLE', label: 'Szersze ramiona / biust' },
            { value: 'RECTANGLE', label: 'Prosta / atletyczna' }
        ];
        populateCategorySelect('pBodyType', womenBodyTypes);
    }
    toggleTrouserFitVisibility();
    if (reloadWardrobe) {
        loadWardrobe();
    }
    if (syncBackend) {
        await saveProfile();
    }
}

async function openB2bModal() {
    const modal = document.getElementById('b2bModal');
    const content = document.getElementById('b2bContent');
    modal.classList.remove('hidden');
    content.innerHTML = '<p class="muted">Ładowanie statystyk Data Flywheel...</p>';
    try {
        const res = await apiFetch('/api/b2b/insights');
        const data = await res.json();
        const rows = (data.brandInsights || []).map(b => `
            <tr>
                <td><strong>${b.brand}</strong></td>
                <td>${b.signalsCount}</td>
                <td>${b.returnsCount}</td>
                <td>${b.baseOffset >= 0 ? '+' : ''}${b.baseOffset.toFixed(2)} → <strong>${b.calibratedOffset >= 0 ? '+' : ''}${b.calibratedOffset.toFixed(2)}</strong></td>
                <td>${b.topIssueArea}</td>
            </tr>
        `).join('');
        const snippet = `<script src="${window.location.origin}/widget.js" data-brand="Zara" data-category="DRESS"><\/script>`;
        content.innerHTML = `
            <div class="b2b-kpi-grid">
                <div class="b2b-kpi"><strong>${data.totalWardrobeItems}</strong><span class="muted">Ubrań w szafach</span></div>
                <div class="b2b-kpi"><strong>${data.totalRecommendations}</strong><span class="muted">Rekomendacji</span></div>
                <div class="b2b-kpi"><strong>${data.totalReturnsReported}</strong><span class="muted">Zgłoszonych zwrotów</span></div>
            </div>
            <table class="b2b-table">
                <thead><tr><th>Marka</th><th>Sygnały</th><th>Zwroty</th><th>Kalibracja (baza → live)</th><th>Najczęstszy problem</th></tr></thead>
                <tbody>${rows || '<tr><td colspan="5" class="muted">Brak sygnałów — dodaj ubrania lub oceń rekomendacje w historii.</td></tr>'}</tbody>
            </table>
            <label>Gotowy widget JS do wklejenia na kartę produktu w sklepie:</label>
            <textarea class="b2b-code" rows="2" readonly onclick="this.select()">${snippet.replace(/</g, '&lt;')}</textarea>
        `;
    } catch (err) {
        content.innerHTML = `<p class="error">Nie udało się pobrać danych B2B: ${err.message}</p>`;
    }
}

function closeB2bModal() {
    document.getElementById('b2bModal').classList.add('hidden');
}

function applyTheme(theme) {
    const isDark = theme === 'dark';
    document.documentElement.setAttribute('data-theme', isDark ? 'dark' : 'light');
    localStorage.setItem('wardrobeTheme', isDark ? 'dark' : 'light');
    const btn = document.getElementById('themeToggleBtn');
    if (btn) btn.textContent = isDark ? '☀️' : '🌙';
}

function toggleTheme() {
    const current = document.documentElement.getAttribute('data-theme') === 'dark' ? 'dark' : 'light';
    applyTheme(current === 'dark' ? 'light' : 'dark');
}

function bootAppData() {
    setGenderMode(genderMode, false, false);
    toggleFitAreaVisibility();
    Promise.all([loadBrands(), loadWardrobe(), loadProfile(), loadHistory()]);
}

const INTRO_SEEN_SESSION_KEY = 'wardrobe_intro_opened_v1';

function playWardrobeIntro() {
    const intro = document.getElementById('wardrobeIntro');
    if (!intro) return;

    let alreadySeen = false;
    try {
        alreadySeen = sessionStorage.getItem(INTRO_SEEN_SESSION_KEY) === '1';
    } catch {}
    if (alreadySeen) {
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

async function initApp() {
    applyTheme(localStorage.getItem('wardrobeTheme') || 'dark');
    playWardrobeIntro();
    setupBrandSelector('wBrandSelect', 'wBrandCustom');
    setupBrandSelector('tBrandSelect', 'tBrandCustom');

    const pinForm = document.getElementById('pinUnlockForm');
    if (pinForm) {
        pinForm.addEventListener('submit', async e => {
            e.preventDefault();
            const input = document.getElementById('pinInput');
            const submitBtn = document.getElementById('pinSubmitBtn');
            const errEl = document.getElementById('pinErrorMsg');
            const candidate = (input.value || '').trim();
            if (!candidate) return;

            submitBtn.disabled = true;
            submitBtn.textContent = 'Sprawdzam...';
            try {
                const res = await fetch('/api/auth/verify', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ pin: candidate })
                });
                if (res.ok) {
                    setStoredPin(candidate);
                    hidePinOverlay();
                    const lockBtn = document.getElementById('lockAppBtn');
                    if (lockBtn) lockBtn.classList.remove('hidden');
                    bootAppData();
                } else {
                    errEl.textContent = 'Nieprawidłowy kod dostępu. Spróbuj ponownie.';
                    errEl.classList.remove('hidden');
                    input.select();
                }
            } catch {
                errEl.textContent = 'Nie udało się połączyć z serwerem. Spróbuj za chwilę.';
                errEl.classList.remove('hidden');
            } finally {
                submitBtn.disabled = false;
                submitBtn.textContent = 'Odblokuj szafę';
            }
        });
    }

    try {
        const headers = {};
        const storedPin = getStoredPin();
        if (storedPin) headers['X-Wardrobe-Pin'] = storedPin;
        const res = await fetch('/api/auth/status', { headers });
        if (res.ok) {
            const auth = await res.json();
            privatePinRequired = Boolean(auth.pinRequired);
            if (auth.unifiedWardrobe) {
                const syncStatus = document.getElementById('syncLinkStatus');
                if (syncStatus) {
                    syncStatus.textContent = 'Tryb osobisty: telefon i komputer automatycznie korzystają z tej samej szafy.';
                }
            }
            if (privatePinRequired) {
                const lockBtn = document.getElementById('lockAppBtn');
                if (lockBtn) lockBtn.classList.remove('hidden');
            }
            if (privatePinRequired && !auth.authenticated) {
                showPinOverlay('');
                return;
            }
        }
    } catch {
        // Fallback to standard boot if auth status check is unavailable
    }

    bootAppData();
}

initApp();
