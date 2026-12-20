const API_BASE = 'https://wardrobe-fit-ai.onrender.com';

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

chrome.runtime.onMessage.addListener((message, _sender, sendResponse) => {
    if (!message || message.type !== 'WARDROBE_API_FETCH') {
        return false;
    }

    (async () => {
        try {
            const path = String(message.path || '');
            if (!path.startsWith('/api/')) {
                sendResponse({ ok: false, status: 400, data: { error: 'Nieprawidłowa ścieżka API.' } });
                return;
            }
            const { visitorId, pin } = await getStoredAuth();
            const headers = {
                'X-Wardrobe-Visitor': visitorId
            };
            if (pin) {
                headers['X-Wardrobe-Pin'] = pin;
            }
            const options = {
                method: message.method || 'GET',
                headers
            };
            if (message.body !== undefined) {
                headers['Content-Type'] = 'application/json';
                options.body = JSON.stringify(message.body);
            }

            const res = await fetch(`${API_BASE}${path}`, options);
            const data = await res.json().catch(() => ({}));
            sendResponse({ ok: res.ok, status: res.status, data });
        } catch {
            sendResponse({ ok: false, status: 0, data: { error: 'Brak połączenia z serwerem Wardrobe Fit AI.' } });
        }
    })();

    return true; // keep message channel open for async response
});
