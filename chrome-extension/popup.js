const API_BASE = 'https://wardrobe-fit-ai.onrender.com';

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

getOrCreateVisitorId().then(async id => {
    const link = document.getElementById('wardrobeLink');
    if (link) {
        link.href = `${API_BASE}/?visitor=${encodeURIComponent(id)}`;
    }
    try {
        const res = await fetch(`${API_BASE}/api/profile`, {
            headers: { 'X-Wardrobe-Visitor': id }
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
        const visitorId = await getOrCreateVisitorId();
        const response = await fetch(`${API_BASE}/api/recommendations`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'X-Wardrobe-Visitor': visitorId
            },
            body: JSON.stringify({ rawDescription, preference })
        });
        const data = await response.json();

        if (!response.ok) {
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
            ? `<p class="fit-note alt">${rec.alternativeFitDescription}</p>`
            : '';
        const styleBlock = rec.styleMatchAdvice
            ? `<p class="fit-note">${rec.styleMatchAdvice}</p>`
            : '';
        const lengthBlock = rec.lengthAdvice
            ? `<p class="fit-note">${rec.lengthAdvice}</p>`
            : '';
        const notes = rec.riskNotes.length
            ? `<ul>${rec.riskNotes.map(n => `<li>${n}</li>`).join('')}</ul>`
            : '';

        resultBox.innerHTML = `
            <div class="result">
                <div class="size-row">
                    <span class="size-big">${sizeLabel}</span>
                    <span class="badge ${rec.confidenceLevel}">${rec.confidencePercent}%</span>
                </div>
                <p class="muted">${data.analyzedProduct.brand} · ${data.analyzedProduct.category}${verdictText ? ` · <strong>${verdictText}</strong>` : ''}</p>
                <p class="fit-note primary">${rec.verdictHeadline || rec.primaryFitDescription}</p>
                ${altBlock}
                ${styleBlock}
                ${lengthBlock}
                ${notes}
            </div>
        `;
    } catch {
        errorBox.textContent = 'Brak połączenia z backendem. Uruchom serwer (mvn spring-boot:run) na porcie 8080.';
    }
});

prefillFromActiveTab();
