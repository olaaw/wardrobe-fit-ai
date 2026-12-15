(() => {
    if (document.getElementById('wardrobe-fit-ai-widget')) {
        return;
    }

    const API_BASE = 'https://wardrobe-fit-ai.onrender.com';
    const sizeLabels = { XS: 'XS (34)', S: 'S (36)', M: 'M (38)', L: 'L (40)', XL: 'XL (42)', XXL: 'XXL (44)' };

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
                background: #1d4d3e;
                color: #fff;
                border: none;
                border-radius: 999px;
                padding: 12px 18px;
                font-size: 13px;
                font-weight: 700;
                cursor: pointer;
                box-shadow: 0 8px 24px rgba(0,0,0,0.22);
                display: flex;
                align-items: center;
                gap: 8px;
            }
            .fab:hover { background: #14382d; }
            .panel {
                display: none;
                width: 330px;
                background: #ffffff;
                color: #18201c;
                border: 1px solid #e4e0d8;
                border-radius: 14px;
                padding: 16px;
                box-shadow: 0 14px 36px rgba(0,0,0,0.2);
                margin-bottom: 10px;
                font-size: 13px;
                line-height: 1.45;
            }
            .panel.open { display: block; }
            .top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
            .title { font-weight: 800; color: #1d4d3e; font-size: 14px; }
            .close { background: none; border: none; font-size: 16px; cursor: pointer; color: #616a65; }
            .btn {
                width: 100%;
                background: #1d4d3e;
                color: #fff;
                border: none;
                border-radius: 8px;
                padding: 9px 12px;
                font-weight: 600;
                cursor: pointer;
                margin-top: 8px;
            }
            .btn.secondary { background: #efede8; color: #18201c; }
            .size { font-size: 22px; font-weight: 800; color: #1d4d3e; }
            .badge {
                display: inline-block;
                background: #1f7a4c;
                color: #fff;
                border-radius: 999px;
                padding: 2px 8px;
                font-size: 11px;
                font-weight: 700;
                margin-left: 6px;
            }
            .note { background: #faf8f4; border: 1px solid #e4e0d8; border-radius: 8px; padding: 8px; margin-top: 8px; font-size: 12px; }
            .err { color: #b63b3b; margin-top: 8px; font-size: 12px; }
            a { color: #1d4d3e; font-weight: 600; text-decoration: none; font-size: 12px; }
        </style>
        <div class="panel" id="panel">
            <div class="top">
                <span class="title">Wardrobe Fit AI</span>
                <button class="close" id="closeBtn">✕</button>
            </div>
            <div id="body">Kliknij poniżej, aby dobrać rozmiar tego produktu na podstawie Twojej szafy.</div>
            <button class="btn" id="checkBtn">Dobierz mój rozmiar</button>
            <div style="margin-top:10px;text-align:right;">
                <a id="wardrobeLink" href="${API_BASE}" target="_blank">Moja szafa →</a>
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
        const visitorId = await getOrCreateVisitorId();
        const rawDescription = extractStoreProductDescription();
        body.innerHTML = 'Analizuję produkt i dopasowanie...';
        try {
            const res = await fetch(`${API_BASE}/api/recommendations`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'X-Wardrobe-Visitor': visitorId
                },
                body: JSON.stringify({ rawDescription, preference: 'REGULAR' })
            });
            const data = await res.json();
            if (!res.ok) {
                if (res.status === 400 && (data.error || '').includes('szafy')) {
                    body.innerHTML = `
                        <div class="err">${data.error}</div>
                        <button class="btn secondary" id="seedQuickBtn">Załaduj przykładową szafę (1 klik)</button>
                    `;
                    shadow.getElementById('seedQuickBtn').addEventListener('click', async () => {
                        await fetch(`${API_BASE}/api/wardrobe`, {
                            method: 'POST',
                            headers: { 'Content-Type': 'application/json', 'X-Wardrobe-Visitor': visitorId },
                            body: JSON.stringify({ brand: 'Zara', category: 'DRESS', size: 'M', fitFeedback: 'PERFECT' })
                        });
                        checkBtn.click();
                    });
                    return;
                }
                body.innerHTML = `<div class="err">${data.error || 'Nie udało się pobrać rekomendacji.'}</div>`;
                return;
            }
            const rec = data.recommendation;
            const sizeLabel = sizeLabels[rec.recommendedSize] || rec.recommendedSize;
            body.innerHTML = `
                <div>
                    <span class="size">${sizeLabel}</span>
                    <span class="badge">${rec.confidencePercent}%</span>
                </div>
                <div style="color:#616a65;font-size:12px;">${data.analyzedProduct.brand} · ${data.analyzedProduct.category}</div>
                <div class="note">${rec.primaryFitDescription}</div>
                ${rec.alternativeFitDescription ? `<div class="note">${rec.alternativeFitDescription}</div>` : ''}
            `;
        } catch {
            body.innerHTML = `<div class="err">Brak połączenia z serwerem Wardrobe Fit AI.</div>`;
        }
    });
})();
