(function () {
    const script = document.currentScript;
    const apiBase = (script && script.getAttribute('data-api-base')) || window.location.origin;
    const brand = (script && script.getAttribute('data-brand')) || 'Zara';
    const category = (script && script.getAttribute('data-category')) || 'DRESS';
    const targetId = (script && script.getAttribute('data-target')) || null;

    const container = targetId ? document.getElementById(targetId) : document.createElement('div');
    if (!targetId && script && script.parentNode) {
        script.parentNode.insertBefore(container, script.nextSibling);
    }
    if (!container) return;

    const btn = document.createElement('button');
    btn.type = 'button';
    btn.textContent = 'Sprawdź mój rozmiar · Wardrobe Fit AI';
    btn.style.cssText = 'padding:10px 16px;border-radius:8px;border:1px solid #1d4d3e;background:#1d4d3e;color:#fff;font-weight:600;cursor:pointer;font-family:sans-serif;';

    const out = document.createElement('div');
    out.style.cssText = 'margin-top:8px;font-size:13px;font-family:sans-serif;color:#18201c;';

    btn.addEventListener('click', async () => {
        out.textContent = 'Dobieram rozmiar...';
        try {
            const visitorId = localStorage.getItem('wardrobeVisitorId') || 'widget-guest';
            const res = await fetch(apiBase + '/api/recommendations', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'X-Visitor-Id': visitorId
                },
                body: JSON.stringify({
                    brand: brand,
                    category: category,
                    cut: 'REGULAR',
                    stretch: 'LOW',
                    preference: 'REGULAR'
                })
            });
            const data = await res.json();
            if (!res.ok) throw new Error(data.error || 'Błąd API');
            const rec = data.recommendation;
            out.innerHTML = 'Rekomendowany rozmiar: <strong>' + rec.recommendedSize + '</strong> (' + rec.confidencePercent + '% pewności) — ' + rec.primaryFitDescription;
        } catch (err) {
            out.textContent = 'Dodaj ubrania w Wardrobe Fit AI, aby otrzymać rekomendację (' + err.message + ').';
        }
    });

    container.appendChild(btn);
    container.appendChild(out);
})();
