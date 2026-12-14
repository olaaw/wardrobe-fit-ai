package com.olaaw.wardrobefit.ai;

import com.olaaw.wardrobefit.model.TargetProduct;

/**
 * Extracts structured TargetProduct attributes from raw e-commerce product text.
 */
public interface ProductDescriptionParser {
    TargetProduct parse(String rawDescription);
}
