package com.olaaw.wardrobefit;

import com.olaaw.wardrobefit.service.BrandSizingRegistry;
import com.olaaw.wardrobefit.service.FitRecommendationEngine;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * Spring Boot entry point for Wardrobe Fit AI web application and REST API.
 */
@SpringBootApplication
public class WardrobeFitApplication {

    public static void main(String[] args) {
        SpringApplication.run(WardrobeFitApplication.class, args);
    }

    @Bean
    public BrandSizingRegistry brandSizingRegistry() {
        return new BrandSizingRegistry();
    }

    @Bean
    public FitRecommendationEngine fitRecommendationEngine(BrandSizingRegistry brandSizingRegistry) {
        return new FitRecommendationEngine(brandSizingRegistry);
    }
}
