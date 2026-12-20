(() => {
  'use strict';

  const GEMINI_KEY_STORAGE = 'wardrobe_gemini_key';
  const GEMINI_MODEL_STORAGE = 'wardrobe_gemini_model';
  const DEFAULT_MODEL_CHAIN = [
    'gemini-2.5-flash',
    'gemini-2.5-flash-lite',
    'gemini-2.0-flash',
    'gemini-flash-latest'
  ];

  const VISION_PROMPT = `Analyze the clothing photo (garment tag, care label, or online store screenshot).
Return ONLY valid JSON with keys:
brand (string, e.g. "Zara", or "Unknown" if not visible),
name (short Polish product name, e.g. "Koszula lniana" or "Sukienka midi"),
category (one of DRESS, TOP, BLOUSE, SHIRT, BLAZER, TROUSERS, SKIRT, COAT),
size (one of XS, S, M, L, XL, XXL if a size like XS..XXL or EU 34..44 is visible on a tag, otherwise null),
cut (one of SLIM, REGULAR, OVERSIZE),
silhouette (one of FITTED_PENCIL, FLARED_A_LINE, WRAP, STRAIGHT, OVERSIZE),
stretch (one of NONE, LOW, HIGH — infer from fabric composition if visible, e.g. elastane = HIGH/LOW, 100% cotton/linen = NONE),
color (short Polish color name visible on garment, e.g. "beżowy", "granatowy", "czarny", "oliwkowy", "ecru", or empty string if unclear),
materialNote (short Polish summary of visible fabric/tag info, or empty string).`;

  const PARSE_PROMPT = `Extract clothing attributes from the product description and return ONLY valid JSON with keys:
brand (string, or "Unknown"),
name (short Polish product name),
category (one of DRESS, TOP, BLOUSE, SHIRT, BLAZER, TROUSERS, SKIRT, COAT),
cut (one of SLIM, REGULAR, OVERSIZE),
silhouette (one of FITTED_PENCIL, FLARED_A_LINE, WRAP, STRAIGHT, OVERSIZE),
stretch (one of NONE, LOW, HIGH),
modelHeightCm (integer 145..200 if mentioned, else null),
color (short Polish color name if mentioned, else null).`;

  const VALID_CATEGORIES = new Set(['DRESS', 'TOP', 'BLOUSE', 'SHIRT', 'BLAZER', 'TROUSERS', 'SKIRT', 'COAT']);
  const VALID_CUTS = new Set(['SLIM', 'REGULAR', 'OVERSIZE']);
  const VALID_SILHOUETTES = new Set(['FITTED_PENCIL', 'FLARED_A_LINE', 'WRAP', 'STRAIGHT', 'OVERSIZE']);
  const VALID_STRETCH = new Set(['NONE', 'LOW', 'HIGH']);

  function getApiKey() {
    return (localStorage.getItem(GEMINI_KEY_STORAGE) || '').trim();
  }

  function setApiKey(key) {
    const cleaned = String(key || '').trim();
    if (cleaned) localStorage.setItem(GEMINI_KEY_STORAGE, cleaned);
    else localStorage.removeItem(GEMINI_KEY_STORAGE);
  }

  function getPreferredModel() {
    return (localStorage.getItem(GEMINI_MODEL_STORAGE) || DEFAULT_MODEL_CHAIN[0]).trim();
  }

  function setPreferredModel(model) {
    const cleaned = String(model || '').trim();
    if (cleaned) localStorage.setItem(GEMINI_MODEL_STORAGE, cleaned);
    else localStorage.removeItem(GEMINI_MODEL_STORAGE);
  }

  function getModelChain() {
    const pref = getPreferredModel();
    return [pref, ...DEFAULT_MODEL_CHAIN.filter(m => m !== pref)];
  }

  function isAiEnabled() {
    return getApiKey().length > 0;
  }

  function sleep(ms) {
    return new Promise(resolve => setTimeout(resolve, ms));
  }

  function extractJsonObject(rawText) {
    const trimmed = String(rawText || '').trim();
    try {
      return JSON.parse(trimmed);
    } catch {
      const stripped = trimmed.replace(/^```(?:json)?/i, '').replace(/```$/i, '').trim();
      try {
        return JSON.parse(stripped);
      } catch {
        const first = stripped.indexOf('{');
        const last = stripped.lastIndexOf('}');
        if (first >= 0 && last > first) {
          return JSON.parse(stripped.slice(first, last + 1));
        }
        throw new Error('AI zwróciło niepoprawny format JSON');
      }
    }
  }

  async function callGeminiJson(parts, { temperature = 0.0, fast = true } = {}) {
    const apiKey = getApiKey();
    if (!apiKey) {
      throw new Error('Brak klucza Gemini API w Ustawieniach');
    }

    const models = getModelChain();
    let lastError = 'Nie udało się połączyć z Gemini API';

    for (let idx = 0; idx < models.length; idx++) {
      const model = models[idx];
      let useNoThinking = fast && /^gemini-2\.5-/i.test(model);

      for (let attempt = 0; attempt < 2; attempt++) {
        const body = {
          contents: [{ parts }],
          generationConfig: {
            temperature,
            responseMimeType: 'application/json',
            ...(useNoThinking ? { thinkingConfig: { thinkingBudget: 0 } } : {})
          }
        };

        let resp;
        try {
          resp = await fetch(
            `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`,
            {
              method: 'POST',
              headers: {
                'Content-Type': 'application/json',
                'x-goog-api-key': apiKey
              },
              body: JSON.stringify(body)
            }
          );
        } catch {
          lastError = 'Brak połączenia z internetem lub zablokowane żądanie';
          break;
        }

        if (resp.status === 404) {
          lastError = `Model ${model} niedostępny`;
          break;
        }

        if (resp.status === 400 && useNoThinking) {
          useNoThinking = false;
          continue;
        }

        if (resp.status === 401 || resp.status === 403) {
          throw new Error('Nieprawidłowy klucz Gemini API (sprawdź go w Ustawieniach)');
        }

        if (resp.status === 429 || resp.status === 500 || resp.status === 503) {
          lastError = `Serwer Gemini chwilowo przeciążony (${resp.status})`;
          if (attempt === 0) {
            await sleep(750);
            continue;
          }
          break; // try next model in chain
        }

        if (!resp.ok) {
          const errBody = await resp.json().catch(() => ({}));
          lastError = errBody?.error?.message || `Błąd Gemini API (${resp.status})`;
          break;
        }

        const data = await resp.json();
        const text = data?.candidates?.[0]?.content?.parts
          ?.map(p => p.text || '')
          .join('')
          .trim();

        if (!text) {
          lastError = 'AI zwróciło pustą odpowiedź';
          break;
        }

        return extractJsonObject(text);
      }
    }

    throw new Error(lastError);
  }

  async function compressImageToDataUrl(file, maxDim = 1024, quality = 0.82) {
    if (!file || !file.type || !file.type.startsWith('image/')) {
      throw new Error('Obsługiwane są wyłącznie pliki graficzne (JPG, PNG, WEBP).');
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
      return canvas.toDataURL('image/jpeg', quality);
    } catch {
      return new Promise((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(String(reader.result || ''));
        reader.onerror = () => reject(new Error('Nie udało się odczytać pliku zdjęcia'));
        reader.readAsDataURL(file);
      });
    }
  }

  function parseSizeToken(raw) {
    const norm = String(raw || '').trim().toUpperCase();
    const map = {
      XS: 'XS', '34': 'XS',
      S: 'S', '36': 'S',
      M: 'M', '38': 'M',
      L: 'L', '40': 'L',
      XL: 'XL', '42': 'XL',
      XXL: 'XXL', '44': 'XXL'
    };
    return map[norm] || null;
  }

  function inferSizeFromText(text) {
    if (!text) return null;
    for (const token of String(text).split(/[\s,;:/()]+/)) {
      const s = parseSizeToken(token);
      if (s) return s;
    }
    return null;
  }

  function fallbackVisionResult(hint, note) {
    const safeHint = String(hint || '').trim();
    if (!safeHint) {
      return {
        brand: null,
        name: null,
        category: null,
        size: null,
        cut: null,
        stretch: null,
        silhouette: null,
        color: '',
        materialNote: note,
        analysisMode: 'OFFLINE_FALLBACK'
      };
    }
    const parsed = window.WardrobeEngine.parseDescriptionRuleBased(safeHint);
    return {
      brand: parsed.brand,
      name: parsed.name,
      category: parsed.category,
      size: inferSizeFromText(safeHint),
      cut: parsed.cut,
      stretch: parsed.stretch,
      silhouette: parsed.silhouette,
      color: '',
      materialNote: note,
      analysisMode: 'OFFLINE_FALLBACK'
    };
  }

  async function analyzeGarmentImage(file, hint = '') {
    if (!isAiEnabled()) {
      return fallbackVisionResult(hint, 'Tryb offline — dodaj klucz Gemini API w Ustawieniach (⚙️), aby AI samo rozpoznawało zdjęcia.');
    }

    const dataUrl = await compressImageToDataUrl(file);
    const match = dataUrl.match(/^data:(image\/[a-zA-Z0-9.+-]+);base64,(.+)$/);
    if (!match) {
      throw new Error('Nie udało się przetworzyć obrazu');
    }

    const userText = hint && hint.trim()
      ? `${VISION_PROMPT}\nAdditional user context: ${hint.trim()}`
      : `${VISION_PROMPT}\nExtract garment attributes from this image.`;

    try {
      const parsed = await callGeminiJson(
        [
          { text: userText },
          { inline_data: { mime_type: match[1], data: match[2] } }
        ],
        { temperature: 0.0, fast: true }
      );

      const cut = VALID_CUTS.has(String(parsed.cut || '').toUpperCase())
        ? String(parsed.cut).toUpperCase()
        : 'REGULAR';
      const defaultSil = cut === 'SLIM' ? 'FITTED_PENCIL' : (cut === 'OVERSIZE' ? 'OVERSIZE' : 'STRAIGHT');
      const silhouette = VALID_SILHOUETTES.has(String(parsed.silhouette || '').toUpperCase())
        ? String(parsed.silhouette).toUpperCase()
        : defaultSil;
      const category = VALID_CATEGORIES.has(String(parsed.category || '').toUpperCase())
        ? String(parsed.category).toUpperCase()
        : 'TOP';
      const stretch = VALID_STRETCH.has(String(parsed.stretch || '').toUpperCase())
        ? String(parsed.stretch).toUpperCase()
        : 'LOW';

      return {
        brand: (parsed.brand && String(parsed.brand).trim()) ? String(parsed.brand).trim() : 'Unknown',
        name: (parsed.name && String(parsed.name).trim()) ? String(parsed.name).trim() : 'Ubranie ze zdjęcia',
        category,
        size: parseSizeToken(parsed.size),
        cut,
        stretch,
        silhouette,
        color: (parsed.color && String(parsed.color).trim()) ? String(parsed.color).trim() : '',
        materialNote: (parsed.materialNote && String(parsed.materialNote).trim()) ? String(parsed.materialNote).trim() : '',
        analysisMode: 'AI_VISION'
      };
    } catch (err) {
      console.warn('Gemini Vision failed, using offline fallback:', err);
      return fallbackVisionResult(hint, `${err.message} — użyto trybu awaryjnego.`);
    }
  }

  async function parseProductDescription(rawDescription) {
    const ruleParsed = window.WardrobeEngine.parseDescriptionRuleBased(rawDescription);
    if (!isAiEnabled()) {
      return { target: ruleParsed, parserMode: 'RULE_BASED' };
    }
    try {
      const parsed = await callGeminiJson(
        [{ text: `${PARSE_PROMPT}\n\nProduct description:\n${rawDescription}` }],
        { temperature: 0.0, fast: true }
      );
      const cut = VALID_CUTS.has(String(parsed.cut || '').toUpperCase())
        ? String(parsed.cut).toUpperCase()
        : ruleParsed.cut;
      const silhouette = VALID_SILHOUETTES.has(String(parsed.silhouette || '').toUpperCase())
        ? String(parsed.silhouette).toUpperCase()
        : ruleParsed.silhouette;
      const category = VALID_CATEGORIES.has(String(parsed.category || '').toUpperCase())
        ? String(parsed.category).toUpperCase()
        : ruleParsed.category;
      const stretch = VALID_STRETCH.has(String(parsed.stretch || '').toUpperCase())
        ? String(parsed.stretch).toUpperCase()
        : ruleParsed.stretch;
      const mh = Number(parsed.modelHeightCm);
      const modelHeightCm = Number.isFinite(mh) && mh >= 145 && mh <= 200 ? Math.round(mh) : ruleParsed.modelHeightCm;

      return {
        target: {
          brand: (parsed.brand && String(parsed.brand).trim() && String(parsed.brand).trim().toLowerCase() !== 'unknown')
            ? String(parsed.brand).trim()
            : ruleParsed.brand,
          name: (parsed.name && String(parsed.name).trim()) ? String(parsed.name).trim() : ruleParsed.name,
          category,
          cut,
          silhouette,
          stretch,
          modelHeightCm,
          color: (parsed.color && String(parsed.color).trim()) ? String(parsed.color).trim() : null
        },
        parserMode: 'AI_LLM'
      };
    } catch (err) {
      console.warn('Gemini description parse failed, falling back to rule-based:', err);
      return { target: ruleParsed, parserMode: 'RULE_BASED' };
    }
  }

  window.WardrobeAI = {
    DEFAULT_MODEL_CHAIN,
    getApiKey,
    setApiKey,
    getPreferredModel,
    setPreferredModel,
    isAiEnabled,
    compressImageToDataUrl,
    analyzeGarmentImage,
    parseProductDescription
  };
})();
