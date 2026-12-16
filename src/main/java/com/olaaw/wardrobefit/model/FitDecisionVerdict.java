package com.olaaw.wardrobefit.model;

/**
 * Radical-honesty purchase verdict for the user:
 * BUY (safe fit), TRY_TWO_SIZES (borderline), or SKIP_HIGH_RISK (high return risk).
 */
public enum FitDecisionVerdict {
    BUY("BEZPIECZNY ZAKUP", 3),
    TRY_TWO_SIZES("NA GRANICY — WEŹ 2 ROZMIARY", 2),
    SKIP_HIGH_RISK("RYZYKO ZWROTU — LEPIEJ ODPUŚĆ", 1);

    private final String polishLabel;
    private final int safetyScore;

    FitDecisionVerdict(String polishLabel, int safetyScore) {
        this.polishLabel = polishLabel;
        this.safetyScore = safetyScore;
    }

    public String getPolishLabel() {
        return polishLabel;
    }

    public int getSafetyScore() {
        return safetyScore;
    }
}
