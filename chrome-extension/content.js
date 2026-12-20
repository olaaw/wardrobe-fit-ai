(() => {
    if (document.getElementById('wardrobe-fit-ai-widget')) {
        return;
    }

    const API_BASE = 'https://wardrobe-fit-ai.onrender.com';
    const SIZE_LABELS_BY_GENDER = {
        WOMEN: { XS: 'XS (34)', S: 'S (36)', M: 'M (38)', L: 'L (40)', XL: 'XL (42)', XXL: 'XXL (44)' },
        MEN: { XS: 'XS (44)', S: 'S (46)', M: 'M (48)', L: 'L (50)', XL: 'XL (52)', XXL: 'XXL (54)' }
    };
    const VERDICT_LABELS = {
        BUY: 'Bezpieczny zakup',
        TRY_TWO_SIZES: 'Na granicy',
        SKIP_HIGH_RISK: 'Ryzyko zwrotu — odpuść'
    };

    let sizeLabels = { ...SIZE_LABELS_BY_GENDER.WOMEN };

    function escapeHtml(val) {
        return String(val ?? '')
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function getOrCreateVisitorId() {
        return new Promise(resolve => {
            chrome.storage.local.get(['wardrobeVisitorId'], res => {
                if (res.wardrobeVisitorId) {
                    resolve(res.wardrobeVisitorId);
                    return;
                }
                const id = (crypto && crypto.randomUUID)
                    ? crypto.randomUUID()
                    : 'ext-' + Math.random().toString(36).slice(2) + Date.now().toString(36);
                chrome.storage.local.set({ wardrobeVisitorId: id }, () => resolve(id));
            });
        });
    }

    function apiRequest(path, method = 'GET', body = undefined) {
        return new Promise(resolve => {
            chrome.runtime.sendMessage(
                { type: 'WARDROBE_API_FETCH', path, method, body },
                response => {
                    if (chrome.runtime.lastError || !response) {
                        resolve({ ok: false, status: 0, data: { error: 'Brak połączenia z wtyczką Wardrobe Fit AI.' } });
                        return;
                    }
                    resolve(response);
                }
            );
        });
    }

    function extractStoreProductDescription() {
        const host = window.location.hostname.replace(/^www\./, '').split('.')[0];
        const h1 = document.querySelector('h1')?.innerText?.trim() || '';
        const title = document.title?.trim() || '';
        const metaDesc = document.querySelector('meta[name="description"]')?.content?.trim() || '';

        let ldBrand = '';
        let ldName = '';
        for (const script of document.querySelectorAll('script[type="application/ld+json"]')) {
            try {
                const parsed = JSON.parse(script.textContent || '{}');
                const items = Array.isArray(parsed) ? parsed : [parsed];
                const product = items.find(i => i && (i['@type'] === 'Product' || (Array.isArray(i['@type']) && i['@type'].includes('Product'))));
                if (product) {
                    ldName = product.name || '';
                    ldBrand = typeof product.brand === 'string' ? product.brand : (product.brand?.name || '');
                    break;
                }
            } catch {
                // ignore invalid JSON-LD
            }
        }

        const bodyText = document.body?.innerText || '';
        const compositionLines = bodyText
            .split(/\r?\n/)
            .map(l => l.trim())
            .filter(l => /elastan|bawełn|wiskoz|poliester|len|krój|skład|oversize|slim|modelk/i.test(l))
            .slice(0, 4)
            .join(', ');

        return [ldBrand || host, ldName || h1 || title, metaDesc, compositionLines]
            .filter(Boolean)
            .join(' — ')
            .slice(0, 650);
    }

    const root = document.createElement('div');
    root.id = 'wardrobe-fit-ai-widget';
    root.style.cssText = 'position:fixed;bottom:20px;right:20px;z-index:2147483647;font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif;';

    const shadow = root.attachShadow({ mode: 'open' });
    shadow.innerHTML = `
        <style>
            .fab {
                background: #24201C;
                color: #F4EFE6;
                border: 1px solid #D6B588;
                border-radius: 999px;
                padding: 11px 18px;
                font-size: 13px;
                font-weight: 700;
                cursor: pointer;
                box-shadow: 0 8px 24px rgba(0,0,0,0.28);
                display: flex;
                align-items: center;
                gap: 8px;
            }
            .fab:hover { background: #1A1715; }
            .panel {
                display: none;
                width: 330px;
                background: #1A1715;
                color: #F4EFE6;
                border: 1px solid #3B342D;
                border-radius: 14px;
                padding: 16px;
                box-shadow: 0 14px 36px rgba(0,0,0,0.36);
                margin-bottom: 10px;
                font-size: 13px;
                line-height: 1.45;
            }
            .panel.open { display: block; }
            .top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
            .title { font-weight: 800; color: #D6B588; font-size: 14px; }
            .close { background: none; border: none; font-size: 16px; cursor: pointer; color: #B8AEA0; }
            .btn {
                width: 100%;
                background: #D6B588;
                color: #1A1715;
                border: none;
                border-radius: 8px;
                padding: 9px 12px;
                font-weight: 700;
                cursor: pointer;
                margin-top: 8px;
            }
            .btn.secondary { background: #2E2924; color: #F4EFE6; border: 1px solid #3B342D; }
            .size { font-size: 22px; font-weight: 800; color: #D6B588; }
            .badge {
                display: inline-block;
                background: #2E2924;
                color: #D6B588;
                border: 1px solid #D6B588;
                border-radius: 999px;
                padding: 2px 8px;
                font-size: 11px;
                font-weight: 700;
                margin-left: 6px;
            }
            .verdict { font-size: 12px; font-weight: 700; color: #D4896A; margin-top: 4px; }
            .note { background: #24201C; border: 1px solid #3B342D; border-radius: 8px; padding: 8px; margin-top: 8px; font-size: 12px; color: #E8E0D5; }
            .err { color: #E88B7D; margin-top: 8px; font-size: 12px; }
            .muted { color: #B8AEA0; font-size: 12px; }
            a { color: #D6B588; font-weight: 600; text-decoration: none; font-size: 12px; }
        </style>
        <div class="panel" id="panel">
            <div class="top">
                <span class="title">Wardrobe Fit AI</span>
                <button class="close" id="closeBtn">✕</button>
            </div>
            <div id="body">Kliknij poniżej, aby dobrać rozmiar tego produktu na podstawie Twojej szafy.</div>
            <button class="btn" id="checkBtn">Dobierz mój rozmiar</button>
            <div style="margin-top:10px;text-align:right;">
                <a id="wardrobeLink" href="${API_BASE}" target="_blank" rel="noopener noreferrer">Moja szafa →</a>
            </div>
        </div>
        <button class="fab" id="fabBtn">Sprawdź mój rozmiar</button>
    `;

    document.body.appendChild(root);

    const panel = shadow.getElementById('panel');
    const body = shadow.getElementById('body');
    const checkBtn = shadow.getElementById('checkBtn');
    const wardrobeLink = shadow.getElementById('wardrobeLink');

    getOrCreateVisitorId().then(id => {
        wardrobeLink.href = `${API_BASE}/?visitor=${encodeURIComponent(id)}`;
    });

    shadow.getElementById('fabBtn').addEventListener('click', () => {
        panel.classList.toggle('open');
    });

    shadow.getElementById('closeBtn').addEventListener('click', () => {
        panel.classList.remove('open');
    });

    checkBtn.addEventListener('click', async () => {
        const rawDescription = extractStoreProductDescription();
        body.textContent = 'Analizuję produkt i dopasowanie...';

        const profileRes = await apiRequest('/api/profile', 'GET');
        if (profileRes.ok && profileRes.data?.genderMode === 'MEN') {
            sizeLabels = { ...SIZE_LABELS_BY_GENDER.MEN };
        } else {
            sizeLabels = { ...SIZE_LABELS_BY_GENDER.WOMEN };
        }

        const res = await apiRequest('/api/recommendations', 'POST', { rawDescription, preference: 'REGULAR' });
        const data = res.data || {};
        if (!res.ok) {
            if (res.status === 401) {
                body.innerHTML = `<div class="err">Wymagany kod dostępu (PIN). Otwórz ikonę wtyczki Wardrobe Fit AI na pasku przeglądarki i zapisz swój PIN.</div>`;
                return;
            }
            if (res.status === 400 && String(data.error || '').includes('szafy')) {
                body.innerHTML = `
                    <div class="err">${escapeHtml(data.error)}</div>
                    <button class="btn secondary" id="seedQuickBtn">Załaduj przykładową szafę (1 klik)</button>
                `;
                shadow.getElementById('seedQuickBtn').addEventListener('click', async () => {
                    await apiRequest('/api/wardrobe', 'POST', {
                        brand: 'Zara',
                        category: 'DRESS',
                        size: 'M',
                        fitFeedback: 'PERFECT'
                    });
                    checkBtn.click();
                });
                return;
            }
            body.innerHTML = `<div class="err">${escapeHtml(data.error || 'Nie udało się pobrać rekomendacji.')}</div>`;
            return;
        }

        const rec = data.recommendation;
        const sizeLabel = sizeLabels[rec.recommendedSize] || rec.recommendedSize;
        const verdictText = VERDICT_LABELS[rec.decisionVerdict] || '';
        body.innerHTML = `
            <div>
                <span class="size">${escapeHtml(sizeLabel)}</span>
                <span class="badge">${escapeHtml(rec.confidencePercent)}%</span>
            </div>
            <div class="muted">${escapeHtml(data.analyzedProduct?.brand)} · ${escapeHtml(data.analyzedProduct?.category)}</div>
            ${verdictText ? `<div class="verdict">${escapeHtml(verdictText)}</div>` : ''}
            <div class="note">${escapeHtml(rec.verdictHeadline || rec.primaryFitDescription)}</div>
            ${rec.alternativeFitDescription ? `<div class="note">${escapeHtml(rec.alternativeFitDescription)}</div>` : ''}
        `;
    });
})();
