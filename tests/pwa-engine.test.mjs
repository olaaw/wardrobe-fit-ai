import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const engine = require('../pwa/engine.js');
const __dirname = path.dirname(fileURLToPath(import.meta.url));

test('brand offsets match backend registry', () => {
  assert.equal(engine.getBrandOffset('Zara'), 0.25);
  assert.equal(engine.getBrandOffset('H&M'), -0.2);
  assert.equal(engine.getBrandOffset('Mohito'), 0.0);
  assert.equal(engine.getKnownBrands().length, 22);
});

test('color tone detection prioritizes explicit cool and warm modifiers', () => {
  const coolSummer = engine.normalizeProfile({ colorUndertone: 'COOL', colorSeason: 'SUMMER' });
  const warmAutumn = engine.normalizeProfile({ colorUndertone: 'WARM', colorSeason: 'AUTUMN' });

  assert.equal(engine.scoreColorMatch('chłodny beż', coolSummer), 1);
  assert.equal(engine.scoreColorMatch('chłodny beż', warmAutumn), -1);
  assert.equal(engine.scoreColorMatch('chłodny brąz', coolSummer), 1);
  assert.equal(engine.scoreColorMatch('ciepły róż', warmAutumn), 1);
  assert.equal(engine.scoreColorMatch('ciepły szary', coolSummer), -1);
  assert.equal(engine.scoreColorMatch('beżowy', warmAutumn), 1);
  assert.equal(engine.scoreColorMatch('czarny', warmAutumn), 0);
});

test('recommends size with men EU labels (+10) in verdict and descriptions', () => {
  const result = engine.recommend({
    wardrobe: [
      { brand: 'Reserved', category: 'SHIRT', size: 'M', fitFeedback: 'PERFECT', fitArea: 'GENERAL' },
      { brand: 'Vistula', category: 'BLAZER', size: 'M', fitFeedback: 'PERFECT', fitArea: 'GENERAL' }
    ],
    profile: { heightCm: 182, bodyType: 'RECTANGLE', genderMode: 'MEN' },
    preference: 'REGULAR',
    target: {
      brand: 'Reserved',
      name: 'Koszula bawełniana',
      category: 'SHIRT',
      cut: 'REGULAR',
      stretch: 'LOW',
      silhouette: 'STRAIGHT'
    }
  });

  assert.equal(result.recommendation.recommendedSize, 'M');
  assert.match(result.recommendation.verdictHeadline, /M \(48\)/);
  assert.match(result.recommendation.primaryFitDescription, /M \(48\)/);
});

test('warns SKIP_HIGH_RISK on rigid slim garment conflicting with full bust', () => {
  const result = engine.recommend({
    wardrobe: [
      { brand: 'Mohito', category: 'BLOUSE', size: 'M', fitFeedback: 'PERFECT', fitArea: 'GENERAL' },
      { brand: 'Zara', category: 'SHIRT', size: 'M', fitFeedback: 'SLIGHTLY_TIGHT', fitArea: 'BUST' }
    ],
    profile: { heightCm: 166, braBandEu: 75, braCup: 'E', genderMode: 'WOMEN' },
    preference: 'REGULAR',
    target: {
      brand: 'Zara',
      name: 'Koszula dopasowana',
      category: 'SHIRT',
      cut: 'SLIM',
      stretch: 'NONE',
      silhouette: 'FITTED_PENCIL'
    }
  });

  assert.equal(result.recommendation.decisionVerdict, 'SKIP_HIGH_RISK');
  assert.ok(result.recommendation.riskNotes.some(n => n.includes('miseczce E')));
});

test('honest measurement risk note distinguishes body-type inference vs reference-only', () => {
  const inferred = engine.recommend({
    wardrobe: [{ brand: 'Zara', category: 'BLAZER', size: 'M', fitFeedback: 'PERFECT' }],
    profile: { heightCm: 164, bodyType: 'UNKNOWN', bustCm: 90, waistCm: 68, hipsCm: 98 },
    target: { brand: 'Mango', name: 'Marynarka', category: 'BLAZER', cut: 'REGULAR', stretch: 'LOW' }
  });
  assert.ok(
    inferred.recommendation.riskNotes.some(n => n.includes('do wyznaczenia proporcji sylwetki')),
    'Should state measurements were used to infer body proportions'
  );

  const partial = engine.recommend({
    wardrobe: [{ brand: 'Zara', category: 'BLAZER', size: 'M', fitFeedback: 'PERFECT' }],
    profile: { heightCm: 164, bodyType: 'HOURGLASS', waistCm: 68 },
    target: { brand: 'Mango', name: 'Marynarka', category: 'BLAZER', cut: 'REGULAR', stretch: 'LOW' }
  });
  assert.ok(
    partial.recommendation.riskNotes.some(n => n.includes('pomocnicze odniesienie')),
    'Should honestly state partial measurements are reference-only'
  );
});

test('compares two products and prefers safer option or better color match', () => {
  const cmp = engine.compareProducts({
    wardrobe: [
      { brand: 'Mohito', category: 'DRESS', size: 'M', fitFeedback: 'PERFECT' },
      { brand: 'Reserved', category: 'DRESS', size: 'M', fitFeedback: 'PERFECT' }
    ],
    profile: { colorUndertone: 'WARM', colorSeason: 'AUTUMN' },
    targetA: { brand: 'Zara', name: 'Sukienka', category: 'DRESS', cut: 'REGULAR', stretch: 'LOW', color: 'granatowy' },
    targetB: { brand: 'Zara', name: 'Sukienka', category: 'DRESS', cut: 'REGULAR', stretch: 'LOW', color: 'oliwkowy' }
  });

  assert.equal(cmp.winner, 'B');
  assert.match(cmp.summary, /Opcja B/);
});

test('parses order import lines with EU 44 according to gender mode', () => {
  const women = engine.parseWardrobeImportLines('Zara sukienka 44\nMango marynarka M (za ciasna, zwrot)', 'WOMEN');
  assert.equal(women.length, 2);
  assert.equal(women[0].size, 'XXL');
  assert.equal(women[1].fitFeedback, 'TOO_TIGHT');
  assert.equal(women[1].returnedDueToFit, true);

  const men = engine.parseWardrobeImportLines('Vistula marynarka 44', 'MEN');
  assert.equal(men[0].brand, 'Vistula');
  assert.equal(men[0].size, 'XS');
});

test('rule-based description parser extracts brand, silhouette, stretch, and model height', () => {
  const parsed = engine.parseDescriptionRuleBased(
    'Levi\'s jeansy slim 98% bawełna 2% elastan, modelka ma 177 cm'
  );
  assert.equal(parsed.brand, "Levi's");
  assert.equal(parsed.category, 'TROUSERS');
  assert.equal(parsed.cut, 'SLIM');
  assert.equal(parsed.stretch, 'LOW');
  assert.equal(parsed.modelHeightCm, 177);
});

test('matches shared Java <-> PWA golden parity fixtures', () => {
  const cases = JSON.parse(fs.readFileSync(path.join(__dirname, 'engine-parity-cases.json'), 'utf8'));
  assert.ok(cases.length > 0);

  for (const tc of cases) {
    const { recommendation: rec } = engine.recommend({
      wardrobe: tc.wardrobe,
      profile: tc.profile,
      preference: tc.preference || 'REGULAR',
      target: tc.target
    });
    const exp = tc.expected;
    if (exp.recommendedSize !== undefined) {
      assert.equal(rec.recommendedSize, exp.recommendedSize, tc.name);
    }
    if ('alternativeSize' in exp) {
      assert.equal(rec.alternativeSize, exp.alternativeSize, tc.name);
    }
    if (exp.confidenceLevel !== undefined) {
      assert.equal(rec.confidenceLevel, exp.confidenceLevel, tc.name);
    }
    if (exp.decisionVerdict !== undefined) {
      assert.equal(rec.decisionVerdict, exp.decisionVerdict, tc.name);
    }
    if (exp.lengthAdviceContains !== undefined) {
      assert.ok(rec.lengthAdvice && rec.lengthAdvice.includes(exp.lengthAdviceContains),
        `${tc.name}: expected lengthAdvice to include "${exp.lengthAdviceContains}", got "${rec.lengthAdvice}"`);
    }
    if (exp.riskNoteContains !== undefined) {
      assert.ok(rec.riskNotes.some(n => n.includes(exp.riskNoteContains)),
        `${tc.name}: expected riskNotes to include "${exp.riskNoteContains}", got ${JSON.stringify(rec.riskNotes)}`);
    }
  }
});

test('global brand calibration uses identical Bayesian shrinkage, threshold, and clamping as Java', () => {
  try {
    engine.clearGlobalBrandCalibration();
    const belowThreshold = engine.computeGlobalBrandCalibration([
      { brand: 'NewBoutique', outcome: 'ZA_CIASNE', returned: true },
      { brand: 'NewBoutique', outcome: 'ZA_CIASNE', returned: true }
    ]);
    assert.deepEqual(belowThreshold, {});

    const computed = engine.computeGlobalBrandCalibration([
      { brand: 'NewBoutique', outcome: 'ZA_CIASNE', returned: false },
      { brand: 'newboutique', outcome: 'ZA_CIASNE', returned: false },
      { brand: 'NewBoutique', outcome: 'ZA_CIASNE', returned: false },
      { brand: 'Zara', outcome: 'ZA_CIASNE', returned: true },
      { brand: 'Zara', outcome: 'ZA_CIASNE', returned: true },
      { brand: 'Zara', outcome: 'ZA_CIASNE', returned: true },
      { brand: 'Mohito', outcome: 'ZA_CIASNE', returned: false },
      { brand: 'Mohito', outcome: 'PASUJE', returned: false },
      { brand: 'Mohito', outcome: 'PASUJE', returned: false },
      { brand: 'Mohito', outcome: 'PASUJE', returned: false }
    ]);

    engine.applyGlobalBrandCalibration(computed);
    assert.equal(engine.isKnownBrand('NewBoutique'), true);
    assert.equal(engine.getLearnedBrandDelta('NewBoutique'), 0.33);
    assert.equal(engine.getBrandOffset('NewBoutique'), 0.33);

    assert.equal(engine.getBaseBrandOffset('Zara'), 0.25);
    assert.equal(engine.getLearnedBrandDelta('Zara'), 0.35);
    assert.equal(engine.getBrandOffset('Zara'), 0.60);

    assert.equal(engine.getLearnedBrandDelta('Mohito'), 0.10);
    assert.equal(engine.getBrandOffset('Mohito'), 0.10);
  } finally {
    engine.clearGlobalBrandCalibration();
  }
});
