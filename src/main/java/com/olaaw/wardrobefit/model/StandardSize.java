package com.olaaw.wardrobefit.model;

/**
 * Represents standard clothing sizes ordered from smallest to largest,
 * mapped to Polish/EU numeric equivalents (women 34..44, men 44..54).
 */
public enum StandardSize {
    XS(1, 34),
    S(2, 36),
    M(3, 38),
    L(4, 40),
    XL(5, 42),
    XXL(6, 44);

    private static final StandardSize[] VALUES = values();

    private final int rank;
    private final int euSize;

    StandardSize(int rank, int euSize) {
        this.rank = rank;
        this.euSize = euSize;
    }

    public int getRank() {
        return rank;
    }

    public int getEuSize() {
        return euSize;
    }

    public String displayLabel() {
        return displayLabel(GenderMode.WOMEN);
    }

    public String displayLabel(GenderMode genderMode) {
        int eu = genderMode == GenderMode.MEN ? euSize + 10 : euSize;
        return name() + " (" + eu + ")";
    }

    /**
     * Returns a size shifted by the given number of steps,
     * clamped to the available size range [XS..XXL].
     */
    public StandardSize shift(int steps) {
        int targetIndex = Math.clamp((long) ordinal() + steps, 0, VALUES.length - 1);
        return VALUES[targetIndex];
    }

    /**
     * Resolves a numeric rank (1..6) to the nearest StandardSize,
     * clamped to [XS..XXL].
     */
    public static StandardSize fromRank(int rank) {
        int index = Math.clamp((long) rank - 1, 0, VALUES.length - 1);
        return VALUES[index];
    }
}
