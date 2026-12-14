const API_BASE = 'http://localhost:8080';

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
        // Ignore pages where scripting is restricted (e.g. chrome:// URLs)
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
        const response = await fetch(`${API_BASE}/api/recommendations`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ rawDescription, preference })
        });
        const data = await response.json();

        if (!response.ok) {
            errorBox.textContent = data.error || 'Nie udało się obliczyć rekomendacji.';
            return;
        }

        const rec = data.recommendation;
        const alt = rec.alternativeSize ? ` (lub ${rec.alternativeSize})` : '';
        const notes = rec.riskNotes.length
            ? `<ul>${rec.riskNotes.map(n => `<li>${n}</li>`).join('')}</ul>`
            : '<p class="muted">Brak dodatkowych ryzyk.</p>';

        resultBox.innerHTML = `
            <div class="result">
                <div class="size-row">
                    <span class="size-big">${rec.recommendedSize}${alt}</span>
                    <span class="badge ${rec.confidenceLevel}">${rec.confidencePercent}% ${rec.confidenceLevel}</span>
                </div>
                <p class="muted">${data.analyzedProduct.brand} · ${data.analyzedProduct.category} · ${data.analyzedProduct.cut} · ${data.analyzedProduct.stretch}</p>
                ${notes}
            </div>
        `;
    } catch {
        errorBox.textContent = 'Brak połączenia z backendem. Uruchom serwer (mvn spring-boot:run) na porcie 8080.';
    }
});

prefillFromActiveTab();
