package com.cyber.lazyessentia.jar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import thaumcraft.api.aspects.Aspect;

class StackRunTest {

    private static final Aspect IGNIS = Aspect.FIRE;
    private static final Aspect AQUA = Aspect.WATER;

    @BeforeEach
    @AfterEach
    void resetMaxHeight() {
        StackRun.setMaxHeight(StackRun.DEFAULT_MAX_HEIGHT);
    }

    /** A jar with no world. Neighbours are wired by {@link #column(FakeJar...)}. */
    static final class FakeJar implements IStackJar {

        Aspect label;
        Aspect aspect;
        int amount;
        int capacity = 64;
        boolean isVoid;
        FakeJar above;
        FakeJar below;
        int writes;

        FakeJar label(Aspect a) {
            label = a;
            return this;
        }

        FakeJar holding(Aspect a, int am) {
            aspect = a;
            amount = am;
            return this;
        }

        FakeJar voidJar() {
            isVoid = true;
            return this;
        }

        @Override
        public Aspect getLabel() {
            return label;
        }

        @Override
        public Aspect getContentAspect() {
            return amount > 0 ? aspect : null;
        }

        @Override
        public int getAmount() {
            return amount;
        }

        @Override
        public int getCapacity() {
            return capacity;
        }

        @Override
        public boolean isVoid() {
            return isVoid;
        }

        @Override
        public void setContents(Aspect a, int am) {
            var na = am > 0 ? a : null;
            if (na != aspect || am != amount) {
                writes++;
            }
            aspect = na;
            amount = am;
        }

        @Override
        public IStackJar getJarAbove() {
            return above;
        }

        @Override
        public IStackJar getJarBelow() {
            return below;
        }
    }

    private static FakeJar jar() {
        return new FakeJar();
    }

    /** Wires jars bottom to top. */
    private static FakeJar[] column(FakeJar... jars) {
        for (int i = 0; i < jars.length; i++) {
            jars[i].below = i > 0 ? jars[i - 1] : null;
            jars[i].above = i < jars.length - 1 ? jars[i + 1] : null;
        }
        return jars;
    }

    /** {@code n} empty unlabelled jars, wired bottom to top. */
    private static FakeJar[] tower(int n) {
        var jars = new FakeJar[n];
        for (int i = 0; i < n; i++) {
            jars[i] = jar();
        }
        return column(jars);
    }

    private static int runSize(FakeJar j) {
        return StackRun.of(j).jars().size();
    }

    private static int[] amounts(FakeJar... jars) {
        var out = new int[jars.length];
        for (int i = 0; i < jars.length; i++) {
            out[i] = jars[i].amount;
        }
        return out;
    }

    private static void assertAmounts(FakeJar[] jars, int... expected) {
        assertEquals(Arrays.toString(expected), Arrays.toString(amounts(jars)));
    }

    @Test
    void singleJarIsAValidRun() {
        var j = jar();
        var run = StackRun.of(j);

        assertEquals(1, run.jars().size());
        assertEquals(64, run.capacity());
        assertEquals(0, run.add(IGNIS, 10));
        assertEquals(10, j.amount);
        assertSame(IGNIS, j.aspect);
    }

    @Test
    void addFillsBottomUpFromAnyJar() {
        var c = column(jar(), jar(), jar());

        assertEquals(0, StackRun.of(c[2]).add(IGNIS, 100));
        assertAmounts(c, 64, 36, 0);
        assertSame(IGNIS, c[0].aspect);
        assertSame(IGNIS, c[1].aspect);
        assertNull(c[2].aspect);
    }

    @Test
    void addReturnsLeftoverWhenFull() {
        var c = column(jar(), jar());

        assertEquals(10, StackRun.of(c[0]).add(IGNIS, 138));
        assertAmounts(c, 64, 64);
    }

    @Test
    void addRefusesOtherAspect() {
        var c = column(jar().holding(IGNIS, 5), jar());

        assertEquals(7, StackRun.of(c[1]).add(AQUA, 7));
        assertAmounts(c, 5, 0);
    }

    @Test
    void takeComesOffTheTop() {
        var c = column(jar().holding(IGNIS, 64), jar().holding(IGNIS, 64), jar().holding(IGNIS, 10));

        assertTrue(StackRun.of(c[0]).take(IGNIS, 20));
        assertAmounts(c, 64, 54, 0);
        assertNull(c[2].aspect);
    }

    @Test
    void takeIsAllOrNothing() {
        var c = column(jar().holding(IGNIS, 64), jar().holding(IGNIS, 6));

        assertFalse(StackRun.of(c[1]).take(IGNIS, 71));
        assertAmounts(c, 64, 6);
        assertFalse(StackRun.of(c[1]).take(AQUA, 1));
        assertTrue(StackRun.of(c[1]).take(IGNIS, 70));
        assertAmounts(c, 0, 0);
        assertNull(c[0].aspect);
    }

    @Test
    void onlyChangedJarsAreWritten() {
        var c = column(jar().holding(IGNIS, 64), jar().holding(IGNIS, 10), jar());

        StackRun.of(c[0]).add(IGNIS, 1);
        assertEquals(0, c[0].writes);
        assertEquals(1, c[1].writes);
        assertEquals(0, c[2].writes);
    }

    @Test
    void unlabelledJoinsLabelled() {
        var c = column(jar().label(IGNIS), jar());
        var run = StackRun.of(c[1]);

        assertEquals(2, run.jars().size());
        assertSame(IGNIS, run.label());
        assertEquals(5, run.add(AQUA, 5));
        assertEquals(0, run.add(IGNIS, 70));
        assertAmounts(c, 64, 6);
    }

    @Test
    void labelledOnUnlabelledSplits() {
        var c = column(jar(), jar().label(IGNIS));
        var bottom = StackRun.of(c[0]);
        var top = StackRun.of(c[1]);

        assertEquals(1, bottom.jars().size());
        assertEquals(1, top.jars().size());
        assertNull(bottom.label());
        assertSame(IGNIS, top.label());
    }

    @Test
    void sameLabelsMerge() {
        var c = column(jar().label(IGNIS), jar().label(IGNIS), jar());

        assertEquals(3, StackRun.of(c[0]).jars().size());
    }

    @Test
    void differentLabelsSplit() {
        var c = column(jar().label(IGNIS), jar().label(AQUA), jar());

        assertEquals(1, StackRun.of(c[0]).jars().size());

        var upper = StackRun.of(c[2]);
        assertEquals(2, upper.jars().size());
        assertSame(AQUA, upper.label());
        assertTrue(upper.isBottom(c[1]));
    }

    @Test
    void unlabelledAboveLabelledRefusesOtherAspects() {
        var c = column(jar().label(IGNIS), jar());

        assertFalse(StackRun.of(c[1]).accepts(AQUA));
        assertTrue(StackRun.of(c[1]).accepts(IGNIS));
    }

    @Test
    void conflictingContentsSplit() {
        var c = column(jar().holding(IGNIS, 64), jar().holding(AQUA, 3));
        var bottom = StackRun.of(c[0]);
        var top = StackRun.of(c[1]);

        assertNotSame(bottom.bottom(), top.bottom());
        assertSame(IGNIS, bottom.contentAspect());
        assertSame(AQUA, top.contentAspect());
    }

    @Test
    void emptyingRejoins() {
        var c = column(jar().holding(IGNIS, 64), jar().holding(AQUA, 3));

        assertTrue(StackRun.of(c[1]).take(AQUA, 3));

        var run = StackRun.of(c[1]);
        assertEquals(2, run.jars().size());
        assertEquals(0, run.add(IGNIS, 10));
        assertAmounts(c, 64, 10);
    }

    @Test
    void voidCapEndsRun() {
        var c = column(jar(), jar().voidJar(), jar());
        var lower = StackRun.of(c[0]);

        assertEquals(2, lower.jars().size());
        assertTrue(lower.hasVoidCap());

        var upper = StackRun.of(c[2]);
        assertEquals(1, upper.jars().size());
        assertTrue(upper.isBottom(c[2]));
        assertFalse(upper.hasVoidCap());
    }

    @Test
    void voidCapSwallowsOnlyWhenFull() {
        var c = column(jar(), jar().voidJar());
        var run = StackRun.of(c[0]);

        assertEquals(0, run.add(IGNIS, 100));
        assertAmounts(c, 64, 36);

        run = StackRun.of(c[0]);
        assertFalse(run.isFull());
        assertEquals(StackRun.SUCTION_UNLABELLED, run.suctionAmount());
        assertEquals(0, run.add(IGNIS, 40));
        assertAmounts(c, 64, 64);

        run = StackRun.of(c[0]);
        assertTrue(run.isFull());
        assertEquals(0, run.add(IGNIS, 500));
        assertAmounts(c, 64, 64);
        assertEquals(9, StackRun.of(c[0]).add(AQUA, 9));
    }

    @Test
    void voidCapSuction() {
        var c = column(jar().label(IGNIS).holding(IGNIS, 64), jar().voidJar().holding(IGNIS, 64));
        var run = StackRun.of(c[0]);

        assertTrue(run.isFull());
        assertEquals(StackRun.SUCTION_VOID_LABELLED, run.suctionAmount());
        assertEquals(StackRun.SUCTION_VOID_LABELLED, run.minimumSuction());

        var plain = column(jar().label(IGNIS).holding(IGNIS, 64));
        assertEquals(0, StackRun.of(plain[0]).suctionAmount());
        assertEquals(StackRun.SUCTION_LABELLED, StackRun.of(plain[0]).minimumSuction());
    }

    @Test
    void jarAboveVoidCapStartsNewRun() {
        var c = column(jar().voidJar(), jar());

        assertEquals(1, StackRun.of(c[1]).jars().size());
        assertEquals(0, StackRun.of(c[1]).add(AQUA, 5));
        assertAmounts(c, 0, 5);
    }

    @Test
    void gapInTheMiddleSettles() {
        var c = column(jar().holding(IGNIS, 64), jar(), jar().holding(IGNIS, 20));
        var run = StackRun.of(c[2]);

        assertEquals(3, run.jars().size());
        run.settle();
        assertAmounts(c, 64, 20, 0);
        assertNull(c[2].aspect);
    }

    @Test
    void settleClearsStaleAspectOnEmptyJar() {
        var c = column(jar().label(IGNIS), jar());
        c[0].aspect = IGNIS; // a pre-written label leaves an aspect with amount 0

        StackRun.of(c[0]).settle();
        assertNull(c[0].aspect);
    }

    @Test
    void fillingJarIsLowestNotFull() {
        var c = column(jar().holding(IGNIS, 64), jar().holding(IGNIS, 10), jar());

        assertSame(c[1], StackRun.of(c[0]).fillingJar());
    }

    @Test
    void fillingJarIsBottomWhenEmpty() {
        var c = column(jar(), jar(), jar());

        assertSame(c[0], StackRun.of(c[2]).fillingJar());
    }

    @Test
    void fillingJarIsTopWhenFull() {
        var c = column(jar().holding(IGNIS, 64), jar().holding(IGNIS, 64), jar().holding(IGNIS, 64));

        assertSame(c[2], StackRun.of(c[0]).fillingJar());
    }

    @Test
    void fillingJarSkipsTwoFullJarsBelow() {
        var c = column(jar().holding(IGNIS, 64), jar().holding(IGNIS, 64), jar());

        assertSame(c[2], StackRun.of(c[0]).fillingJar());
    }

    @Test
    void drainingJarIsHighestWithContents() {
        var c = column(jar().holding(IGNIS, 64), jar().holding(IGNIS, 3), jar());

        assertSame(c[1], StackRun.of(c[2]).drainingJar());
    }

    @Test
    void drainingJarIsBottomWhenEmpty() {
        var c = column(jar(), jar());

        assertSame(c[0], StackRun.of(c[1]).drainingJar());
    }

    @Test
    void containsOnlyJarsOfTheRun() {
        var c = column(jar().label(IGNIS), jar(), jar().label(AQUA));
        var run = StackRun.of(c[0]);

        assertTrue(run.contains(c[0]));
        assertTrue(run.contains(c[1]));
        assertFalse(run.contains(c[2]));
    }

    @Test
    void fromColumnFindsRunByIndex() {
        var a = jar().label(IGNIS);
        var b = jar().label(AQUA);
        List<IStackJar> col = new ArrayList<>();
        col.add(a);
        col.add(b);

        assertSame(b, StackRun.fromColumn(col, b).bottom());
    }

    @Test
    void ninthJarStartsNewRunAtCapEight() {
        var c = tower(9);

        assertEquals(8, runSize(c[0]));
        assertEquals(8, runSize(c[7]));
        assertEquals(1, runSize(c[8]));
        assertTrue(StackRun.of(c[8]).isBottom(c[8]));
    }

    @Test
    void seventeenJarsSplitEightEightOne() {
        var c = tower(17);

        assertEquals(8, runSize(c[0]));
        assertTrue(StackRun.of(c[8]).isBottom(c[8]));
        assertEquals(8, runSize(c[8]));
        assertEquals(8, runSize(c[15]));
        assertTrue(StackRun.of(c[16]).isBottom(c[16]));
        assertEquals(1, runSize(c[16]));
    }

    @Test
    void capZeroIsUncapped() {
        StackRun.setMaxHeight(0);
        var c = tower(17);

        assertEquals(17, runSize(c[0]));
        assertEquals(17, runSize(c[16]));
    }

    @Test
    void capOneMakesEveryJarItsOwnRun() {
        StackRun.setMaxHeight(1);
        var c = tower(4);

        for (var j : c) {
            assertEquals(1, runSize(j));
            assertTrue(StackRun.of(j).isBottom(j));
        }
    }

    @Test
    void voidJarAsEighthCapsNormally() {
        var c = tower(9);
        c[7].voidJar();
        var lower = StackRun.of(c[0]);

        assertEquals(8, lower.jars().size());
        assertTrue(lower.hasVoidCap());

        var upper = StackRun.of(c[8]);
        assertEquals(1, upper.jars().size());
        assertFalse(upper.hasVoidCap());
    }

    @Test
    void fullCappedRunDoesNotSpillIntoNextRun() {
        var c = tower(9);
        var run = StackRun.of(c[0]);

        assertEquals(8 * 64, run.capacity());
        assertEquals(10, run.add(IGNIS, 8 * 64 + 10));
        assertEquals(0, c[8].amount);
        assertNull(c[8].aspect);
        assertTrue(StackRun.of(c[0]).isFull());
        assertEquals(5, StackRun.of(c[0]).add(IGNIS, 5));
        assertEquals(0, c[8].amount);
    }
}
