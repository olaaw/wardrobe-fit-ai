package com.olaaw.wardrobefit.model;

/**
 * Represents standard clothing sizes ordered from smallest to largest.
 */
public enum StandardSize {
    XS(1),
    S(2),
    M(3),
    L(4),
    XL(5);

    private static final StandardSize[] VALUES = values();

    private final int rank;

    StandardSize(int rank) {
        this.rank = rank;
    }

    public int getRank() {
        return rank;
    }

    /**
     * Returns a size shifted by the given number of steps,
     * clamped to the available size range [XS..XL].
     */
    public StandardSize shift(int steps) {
        int targetIndex = Math.clamp((long) ordinal() + steps, 0, VALUES.length - 1);
        return VALUES[targetIndex];
    }

    /**
     * Resolves a numeric rank (1..5) to the nearest StandardSize,
     * clamped to [XS..XL].
     */
    public static StandardSize fromRank(int rank) {
        int index = Math.clamp((long) rank - 1, 0, VALUES.length - 1);
        return VALUES[index];
    }
}
