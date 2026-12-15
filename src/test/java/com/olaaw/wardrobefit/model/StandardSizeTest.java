package com.olaaw.wardrobefit.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StandardSizeTest {

    @Test
    void shiftMovesUpAndDownWithinBounds() {
        assertEquals(StandardSize.M, StandardSize.S.shift(1));
        assertEquals(StandardSize.S, StandardSize.L.shift(-2));
    }

    @Test
    void shiftClampsAtMinimumAndMaximum() {
        assertEquals(StandardSize.XS, StandardSize.XS.shift(-1));
        assertEquals(StandardSize.XXL, StandardSize.XXL.shift(5));
        assertEquals(StandardSize.XXL, StandardSize.M.shift(Integer.MAX_VALUE));
    }

    @Test
    void fromRankClampsOutOfRangeValues() {
        assertEquals(StandardSize.XS, StandardSize.fromRank(0));
        assertEquals(StandardSize.M, StandardSize.fromRank(3));
        assertEquals(StandardSize.XXL, StandardSize.fromRank(99));
    }
}
