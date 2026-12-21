package com.olaaw.wardrobefit.api;

import com.olaaw.wardrobefit.service.BrandSizingRegistry;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Exposes the list of brands with calibrated sizing offsets.
 */
@RestController
@RequestMapping("/api/brands")
public class BrandController {

    private final BrandSizingRegistry brandSizingRegistry;

    public BrandController(BrandSizingRegistry brandSizingRegistry) {
        this.brandSizingRegistry = brandSizingRegistry;
    }

    @GetMapping
    public List<String> listKnownBrands() {
        return brandSizingRegistry.getKnownBrands();
    }

    @GetMapping("/offsets")
    public Map<String, Double> listBrandOffsets() {
        return brandSizingRegistry.getBrandOffsets();
    }

    @GetMapping("/calibration")
    public Map<String, BrandSizingRegistry.BrandCalibrationEntry> listGlobalCalibration() {
        return brandSizingRegistry.getGlobalCalibrationSummary();
    }
}
