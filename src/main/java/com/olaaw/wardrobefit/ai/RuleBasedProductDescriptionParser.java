package com.olaaw.wardrobefit.ai;

import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.GarmentSilhouette;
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
            "Mohito", "Reserved", "Zara", "Mango", "Stradivarius", "Bershka",
            "Pull&Bear", "Sinsay", "H&M", "House", "Cropp", "Massimo Dutti", "Medicine",
            "Levi's", "Nike", "Adidas", "Tommy Hilfiger", "Ralph Lauren",
            "Jack & Jones", "Vistula", "Bytom", "Lancerto", "COS"
    );

    private static final Pattern ELASTANE_PATTERN =
            Pattern.compile("(\\d{1,2})\\s*%\\s*(?:elastan|elastane|spandex|lycra)");

    private static final Pattern MODEL_HEIGHT_PATTERN =
            Pattern.compile("model[a-ząćęłńóśźż]*\\s*(?:ma\\s*|wzrost[a-ząćęłńóśźż]*\\s*)?(\\d{3})\\s*cm");

    @Override
    public TargetProduct parse(String rawDescription) {
        if (rawDescription == null || rawDescription.isBlank()) {
            throw new IllegalArgumentException("Product description cannot be blank");
        }

        String normalized = rawDescription.toLowerCase(Locale.ROOT);
        String brand = detectBrand(normalized);
        GarmentCategory category = detectCategory(normalized);
        GarmentCut cut = detectCut(normalized);
        GarmentSilhouette silhouette = detectSilhouette(normalized, cut);
        FabricStretch stretch = detectStretch(normalized);
        Integer modelHeightCm = detectModelHeight(normalized);
        String name = summarizeName(rawDescription);

        return new TargetProduct(brand, name, category, cut, stretch, silhouette, modelHeightCm);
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
        if (containsAny(text, "bluzk", "blouse")) {
            return GarmentCategory.BLOUSE;
        }
        if (containsAny(text, "t-shirt", "tshirt", "koszulk", "polo", "sweter", "golf", "bluza", "bluzę", "top")) {
            return GarmentCategory.TOP;
        }
        if (containsAny(text, "koszul", "shirt")) {
            return GarmentCategory.SHIRT;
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

    private GarmentSilhouette detectSilhouette(String text, GarmentCut cut) {
        if (containsAny(text, "kopertow", "wiązana", "wiazana", "wrap")) {
            return GarmentSilhouette.WRAP;
        }
        if (containsAny(text, "rozkloszowan", "trapezow", "litera a", "a-line", "flared", "plisowan")) {
            return GarmentSilhouette.FLARED_A_LINE;
        }
        if (containsAny(text, "ołówkow", "olowkow", "dopasowan", "slim", "fitted")) {
            return GarmentSilhouette.FITTED_PENCIL;
        }
        if (cut == GarmentCut.OVERSIZE) {
            return GarmentSilhouette.OVERSIZE;
        }
        return GarmentSilhouette.STRAIGHT;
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

    private Integer detectModelHeight(String text) {
        Matcher matcher = MODEL_HEIGHT_PATTERN.matcher(text);
        if (matcher.find()) {
            int height = Integer.parseInt(matcher.group(1));
            if (height >= 145 && height <= 200) {
                return height;
            }
        }
        return null;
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
