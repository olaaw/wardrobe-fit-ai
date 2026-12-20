package com.olaaw.wardrobefit.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.olaaw.wardrobefit.model.BodyType;
import com.olaaw.wardrobefit.model.BraCup;
import com.olaaw.wardrobefit.model.BraSize;
import com.olaaw.wardrobefit.model.ColorSeason;
import com.olaaw.wardrobefit.model.ColorUndertone;
import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.FitArea;
import com.olaaw.wardrobefit.model.FitFeedback;
import com.olaaw.wardrobefit.model.FitPreference;
import com.olaaw.wardrobefit.model.FitRecommendation;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.GarmentLength;
import com.olaaw.wardrobefit.model.GarmentSilhouette;
import com.olaaw.wardrobefit.model.GenderMode;
import com.olaaw.wardrobefit.model.ReferenceGarment;
import com.olaaw.wardrobefit.model.StandardSize;
import com.olaaw.wardrobefit.model.TargetProduct;
import com.olaaw.wardrobefit.model.TrouserFit;
import com.olaaw.wardrobefit.model.UserProfile;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EngineParityContractTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private final FitRecommendationEngine engine = new FitRecommendationEngine(new BrandSizingRegistry());

    @Test
    void matchesSharedGoldenParityFixtures() throws Exception {
        String raw = Files.readString(Path.of("tests/engine-parity-cases.json"));
        List<JsonNode> cases = mapper.readValue(raw, new TypeReference<>() {});
        assertTrue(!cases.isEmpty(), "Parity fixture list must not be empty");

        for (JsonNode tc : cases) {
            String caseName = tc.get("name").asText();
            List<ReferenceGarment> wardrobe = new ArrayList<>();
            for (JsonNode g : tc.get("wardrobe")) {
                wardrobe.add(new ReferenceGarment(
                        g.get("brand").asText(),
                        GarmentCategory.valueOf(g.get("category").asText()),
                        StandardSize.valueOf(g.get("size").asText()),
                        g.hasNonNull("fitFeedback") ? FitFeedback.valueOf(g.get("fitFeedback").asText()) : FitFeedback.PERFECT,
                        g.hasNonNull("fitArea") ? FitArea.valueOf(g.get("fitArea").asText()) : FitArea.GENERAL,
                        g.hasNonNull("trouserFit") ? TrouserFit.valueOf(g.get("trouserFit").asText()) : null,
                        g.hasNonNull("silhouette") ? GarmentSilhouette.valueOf(g.get("silhouette").asText()) : null,
                        g.hasNonNull("stretch") ? FabricStretch.valueOf(g.get("stretch").asText()) : null,
                        g.hasNonNull("length") ? GarmentLength.valueOf(g.get("length").asText()) : null
                ));
            }

            JsonNode p = tc.get("profile");
            BraSize braSize = (p != null && p.hasNonNull("braBandEu") && p.hasNonNull("braCup"))
                    ? new BraSize(p.get("braBandEu").asInt(), BraCup.valueOf(p.get("braCup").asText()))
                    : null;
            UserProfile profile = p == null ? UserProfile.defaultProfile() : new UserProfile(
                    p.hasNonNull("heightCm") ? p.get("heightCm").asInt() : null,
                    p.hasNonNull("bodyType") ? BodyType.valueOf(p.get("bodyType").asText()) : BodyType.UNKNOWN,
                    braSize,
                    p.hasNonNull("genderMode") ? GenderMode.valueOf(p.get("genderMode").asText()) : GenderMode.WOMEN,
                    p.hasNonNull("bustCm") ? p.get("bustCm").asInt() : null,
                    p.hasNonNull("waistCm") ? p.get("waistCm").asInt() : null,
                    p.hasNonNull("hipsCm") ? p.get("hipsCm").asInt() : null,
                    p.hasNonNull("colorUndertone") ? ColorUndertone.valueOf(p.get("colorUndertone").asText()) : ColorUndertone.UNKNOWN,
                    p.hasNonNull("colorSeason") ? ColorSeason.valueOf(p.get("colorSeason").asText()) : ColorSeason.UNKNOWN
            );

            FitPreference preference = tc.hasNonNull("preference")
                    ? FitPreference.valueOf(tc.get("preference").asText())
                    : FitPreference.REGULAR;

            JsonNode t = tc.get("target");
            TargetProduct target = new TargetProduct(
                    t.get("brand").asText(),
                    t.get("name").asText(),
                    GarmentCategory.valueOf(t.get("category").asText()),
                    GarmentCut.valueOf(t.get("cut").asText()),
                    FabricStretch.valueOf(t.get("stretch").asText()),
                    t.hasNonNull("silhouette") ? GarmentSilhouette.valueOf(t.get("silhouette").asText()) : null,
                    t.hasNonNull("modelHeightCm") ? t.get("modelHeightCm").asInt() : null,
                    t.hasNonNull("color") ? t.get("color").asText() : null
            );

            FitRecommendation rec = engine.recommend(wardrobe, List.of(), profile, preference, target);
            JsonNode exp = tc.get("expected");

            if (exp.hasNonNull("recommendedSize")) {
                assertEquals(exp.get("recommendedSize").asText(), rec.recommendedSize().name(), caseName);
            }
            if (exp.has("alternativeSize")) {
                if (exp.get("alternativeSize").isNull()) {
                    assertNull(rec.alternativeSize(), caseName);
                } else {
                    assertNotNull(rec.alternativeSize(), caseName);
                    assertEquals(exp.get("alternativeSize").asText(), rec.alternativeSize().name(), caseName);
                }
            }
            if (exp.hasNonNull("confidenceLevel")) {
                assertEquals(exp.get("confidenceLevel").asText(), rec.confidenceLevel().name(), caseName);
            }
            if (exp.hasNonNull("decisionVerdict")) {
                assertEquals(exp.get("decisionVerdict").asText(), rec.decisionVerdict().name(), caseName);
            }
            if (exp.hasNonNull("lengthAdviceContains")) {
                assertNotNull(rec.lengthAdvice(), caseName);
                assertTrue(rec.lengthAdvice().contains(exp.get("lengthAdviceContains").asText()),
                        caseName + " -> actual lengthAdvice: " + rec.lengthAdvice());
            }
            if (exp.hasNonNull("riskNoteContains")) {
                String needle = exp.get("riskNoteContains").asText();
                assertTrue(rec.riskNotes().stream().anyMatch(n -> n.contains(needle)),
                        caseName + " -> actual riskNotes: " + rec.riskNotes());
            }
        }
    }
}
