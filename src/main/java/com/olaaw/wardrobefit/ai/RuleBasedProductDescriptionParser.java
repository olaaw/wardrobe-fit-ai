package com.olaaw.wardrobefit.ai;

import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.TargetProduct;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic offline parser for Polish and English store descriptions.
 * Ensures the application works reliably without an external LLM API key.
 */
@Component
public class RuleBasedProductDescriptionParser implements ProductDescriptionParser {

    private static final List<String> KNOWN_BRANDS = List.of(
            "Mohito", "Reserved", "Zara", "Mango", "H&M", "House", "Cropp"
    );

    private static final Pattern ELASTANE_PATTERN =
            Pattern.compile("(\\d{1,2})\\s*%\\s*(?:elastan|elastane|spandex|lycra)");

    @Override
    public TargetProduct parse(String rawDescription) {
        if (rawDescription == null || rawDescription.isBlank()) {
            throw new IllegalArgumentException("Product description cannot be blank");
        }

        String normalized = rawDescription.toLowerCase(Locale.ROOT);
        String brand = detectBrand(normalized);
        GarmentCategory category = detectCategory(normalized);
        GarmentCut cut = detectCut(normalized);
        FabricStretch stretch = detectStretch(normalized);
        String name = summarizeName(rawDescription);

        return new TargetProduct(brand, name, category, cut, stretch);
    }

    private String detectBrand(String text) {
        for (String brand : KNOWN_BRANDS) {
            if (text.contains(brand.toLowerCase(Locale.ROOT))) {
                return brand;
            }
        }
        return "Unknown";
    }

    private GarmentCategory detectCategory(String text) {
        if (containsAny(text, "sukienk", "dress")) {
            return GarmentCategory.DRESS;
        }
        if (containsAny(text, "marynark", "żakiet", "zakiet", "blazer")) {
            return GarmentCategory.BLAZER;
        }
        if (containsAny(text, "spodnie", "jeans", "dżins", "trousers", "pants")) {
            return GarmentCategory.TROUSERS;
        }
        if (containsAny(text, "spódnic", "spodnic", "skirt")) {
            return GarmentCategory.SKIRT;
        }
        if (containsAny(text, "płaszcz", "plaszcz", "kurtk", "coat", "jacket")) {
            return GarmentCategory.COAT;
        }
        return GarmentCategory.TOP;
    }

    private GarmentCut detectCut(String text) {
        if (containsAny(text, "oversize", "luźny", "luzny", "boxy", "relaxed", "swobodn")) {
            return GarmentCut.OVERSIZE;
        }
        if (containsAny(text, "dopasowan", "ołówkow", "olowkow", "slim", "fitted", "obcis", "taliowan")) {
            return GarmentCut.SLIM;
        }
        return GarmentCut.REGULAR;
    }

    private FabricStretch detectStretch(String text) {
        Matcher matcher = ELASTANE_PATTERN.matcher(text);
        if (matcher.find()) {
            int elastanePercent = Integer.parseInt(matcher.group(1));
            return elastanePercent >= 5 ? FabricStretch.HIGH : FabricStretch.LOW;
        }
        if (containsAny(text, "dzianin", "jersey", "elastyczn", "stretch", "ściągacz")) {
            return FabricStretch.HIGH;
        }
        if (containsAny(text, "100% bawełna", "100% bawelna", "100% len", "100% wiskoza", "bez elastanu", "sztywn")) {
            return FabricStretch.NONE;
        }
        return FabricStretch.LOW;
    }

    private String summarizeName(String rawDescription) {
        String singleLine = rawDescription.replaceAll("\\s+", " ").trim();
        return singleLine.length() <= 60 ? singleLine : singleLine.substring(0, 57) + "...";
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}
