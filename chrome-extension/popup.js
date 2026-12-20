const API_BASE = 'https://wardrobe-fit-ai.onrender.com';

function escapeHtml(val) {
    return String(val ?? '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

function getStoredAuth() {
    return new Promise(resolve => {
        chrome.storage.local.get(['wardrobeVisitorId', 'wardrobeAccessPin'], res => {
            if (res.wardrobeVisitorId) {
                resolve({
                    visitorId: res.wardrobeVisitorId,
                    pin: (res.wardrobeAccessPin || '').trim()
                });
                return;
            }
            const id = (crypto && crypto.randomUUID)
                ? crypto.randomUUID()
                : 'ext-' + Math.random().toString(36).slice(2) + Date.now().toString(36);
            chrome.storage.local.set({ wardrobeVisitorId: id }, () => {
                resolve({ visitorId: id, pin: (res.wardrobeAccessPin || '').trim() });
            });
        });
    });
}

function buildHeaders(auth, includeJson = false) {
    const headers = { 'X-Wardrobe-Visitor': auth.visitorId };
    if (auth.pin) {
        headers['X-Wardrobe-Pin'] = auth.pin;
    }
    if (includeJson) {
        headers['Content-Type'] = 'application/json';
    }
    return headers;
}

const SIZE_LABELS_BY_GENDER = {
    WOMEN: {
        XS: 'XS (34)',
        S: 'S (36)',
        M: 'M (38)',
        L: 'L (40)',
        XL: 'XL (42)',
        XXL: 'XXL (44)'
    },
    MEN: {
        XS: 'XS (44)',
        S: 'S (46)',
        M: 'M (48)',
        L: 'L (50)',
        XL: 'XL (52)',
        XXL: 'XXL (54)'
    }
};

let sizeLabels = { ...SIZE_LABELS_BY_GENDER.WOMEN };

getStoredAuth().then(async auth => {
    const link = document.getElementById('wardrobeLink');
    if (link) {
        link.href = `${API_BASE}/?visitor=${encodeURIComponent(auth.visitorId)}`;
    }
    const pinInput = document.getElementById('pinInput');
    if (pinInput && auth.pin) {
        pinInput.value = auth.pin;
    }
    try {
        const res = await fetch(`${API_BASE}/api/profile`, {
            headers: buildHeaders(auth)
        });
        if (res.ok) {
            const profile = await res.json();
            if (profile.genderMode === 'MEN') {
                sizeLabels = { ...SIZE_LABELS_BY_GENDER.MEN };
            }
        }
    } catch {
        // Ignore offline/network errors on popup open
    }
});

document.getElementById('savePinBtn')?.addEventListener('click', () => {
    const pin = (document.getElementById('pinInput')?.value || '').trim();
    const status = document.getElementById('pinStatus');
    chrome.storage.local.set({ wardrobeAccessPin: pin }, () => {
        if (status) {
            status.textContent = pin ? '✓ PIN zapisany lokalnie.' : 'Usunięto PIN.';
        }
    });
});

function extractProductTextFromPage() {
    const host = window.location.hostname.replace(/^www\./, '');
    const h1 = document.querySelector('h1')?.innerText?.trim() || '';
    const title = document.title?.trim() || '';
    const metaDesc = document.querySelector('meta[name="description"]')?.content?.trim() || '';

    const bodyText = document.body?.innerText || '';
    const compositionLines = bodyText
        .split(/\r?\n/)
        .map(line => line.trim())
        .filter(line => /elastan|bawełn|wiskoz|poliester|len|krój|skład|oversize|slim/i.test(line))
        .slice(0, 4)
        .join(', ');

    return [host, h1 || title, metaDesc, compositionLines]
        .filter(Boolean)
        .join(' — ')
        .slice(0, 600);
}

async function prefillFromActiveTab() {
    const textarea = document.getElementById('productText');
    try {
        const [tab] = await chrome.tabs.query({ active: true, currentWindow: true });
        if (!tab?.id || !tab.url?.startsWith('http')) {
            return;
        }
        const results = await chrome.scripting.executeScript({
            target: { tabId: tab.id },
            func: extractProductTextFromPage
        });
        if (results?.[0]?.result) {
            textarea.value = results[0].result;
        }
    } catch {
        // Ignore pages where scripting is restricted
    }
}

document.getElementById('checkBtn').addEventListener('click', async () => {
    const errorBox = document.getElementById('errorBox');
    const resultBox = document.getElementById('resultBox');
    const rawDescription = document.getElementById('productText').value.trim();
    const preference = document.getElementById('preference').value;

    errorBox.textContent = '';
    resultBox.innerHTML = '';

    if (!rawDescription) {
        errorBox.textContent = 'Wpisz lub otwórz opis produktu na stronie sklepu.';
        return;
    }

    try {
        const auth = await getStoredAuth();
        const response = await fetch(`${API_BASE}/api/recommendations`, {
            method: 'POST',
            headers: buildHeaders(auth, true),
            body: JSON.stringify({ rawDescription, preference })
        });
        const data = await response.json().catch(() => ({}));

        if (!response.ok) {
            if (response.status === 401) {
                const details = document.getElementById('pinDetails');
                if (details) details.open = true;
                errorBox.textContent = 'Serwer wymaga kodu dostępu (PIN). Wpisz go powyżej i spróbuj ponownie.';
                return;
            }
            errorBox.textContent = data.error || 'Nie udało się obliczyć rekomendacji.';
            return;
        }

        const rec = data.recommendation;
        const sizeLabel = sizeLabels[rec.recommendedSize] || rec.recommendedSize;
        const verdictLabels = {
            BUY: 'BEZPIECZNY ZAKUP',
            TRY_TWO_SIZES: 'NA GRANICY',
            SKIP_HIGH_RISK: 'RYZYKO ZWROTU — ODPUŚĆ'
        };
        const verdictText = verdictLabels[rec.decisionVerdict] || '';
        const altBlock = rec.alternativeFitDescription
            ? `<p class="fit-note alt">${escapeHtml(rec.alternativeFitDescription)}</p>`
            : '';
        const styleBlock = rec.styleMatchAdvice
            ? `<p class="fit-note">${escapeHtml(rec.styleMatchAdvice)}</p>`
            : '';
        const lengthBlock = rec.lengthAdvice
            ? `<p class="fit-note">${escapeHtml(rec.lengthAdvice)}</p>`
            : '';
        const colorBlock = rec.colorAdvice
            ? `<p class="fit-note">${escapeHtml(rec.colorAdvice)}</p>`
            : '';
        const notes = Array.isArray(rec.riskNotes) && rec.riskNotes.length
            ? `<ul>${rec.riskNotes.map(n => `<li>${escapeHtml(n)}</li>`).join('')}</ul>`
            : '';

        resultBox.innerHTML = `
            <div class="result">
                <div class="size-row">
                    <span class="size-big">${escapeHtml(sizeLabel)}</span>
                    <span class="badge ${escapeHtml(rec.confidenceLevel)}">${escapeHtml(rec.confidencePercent)}%</span>
                </div>
                <p class="muted">${escapeHtml(data.analyzedProduct?.brand)} · ${escapeHtml(data.analyzedProduct?.category)}${verdictText ? ` · <strong>${escapeHtml(verdictText)}</strong>` : ''}</p>
                <p class="fit-note primary">${escapeHtml(rec.verdictHeadline || rec.primaryFitDescription)}</p>
                ${altBlock}
                ${styleBlock}
                ${lengthBlock}
                ${colorBlock}
                ${notes}
            </div>
        `;
    } catch {
        errorBox.textContent = 'Brak połączenia z serwerem Wardrobe Fit AI (serwer może się chwilowo wybudzać — spróbuj za chwilę).';
    }
});

prefillFromActiveTab();
