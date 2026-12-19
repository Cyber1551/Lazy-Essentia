package com.cyber.lazyessentia.jar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import thaumcraft.api.aspects.Aspect;

/**
 * A run of touching stack jars that behave as one tall jar. The bottom jar sets the label; the next jar up joins when
 * the run doesn't end in a void jar, the jar's label is absent or the same, the jar is empty or holds the run's
 * aspect, and the run is below the height cap. Otherwise it starts a new run.
 * <p>
 * Every change refills the run's new total from the bottom up.
 */
public final class StackRun {

    /** Guards the walk down to the bottom jar against a broken neighbour chain. */
    private static final int MAX_WALK = 256;
    /** Guards the walk up from the bottom jar, which may pass the starting jar. */
    private static final int MAX_COLUMN = MAX_WALK * 2;

    public static final int SUCTION_LABELLED = 64;
    public static final int SUCTION_UNLABELLED = 32;
    public static final int SUCTION_VOID_LABELLED = 48;
    public static final int SUCTION_VOID_UNLABELLED = 32;

    public static final int DEFAULT_MAX_HEIGHT = 8;

    /** 0 means no cap. */
    private static int maxHeight = DEFAULT_MAX_HEIGHT;

    private final List<IStackJar> jars;
    private final Aspect label;
    private final Aspect aspect;
    private final int total;
    private final int capacity;
    private final boolean voidCap;

    private StackRun(List<IStackJar> jars, Aspect label, Aspect aspect) {
        this.jars = Collections.unmodifiableList(jars);
        this.label = label;
        this.aspect = aspect;

        var sumAmount = 0;
        var sumCapacity = 0;
        for (var jar : jars) {
            sumAmount += Math.max(0, jar.getAmount());
            sumCapacity += Math.max(0, jar.getCapacity());
        }
        this.total = sumAmount;
        this.capacity = sumCapacity;
        this.voidCap = jars.get(jars.size() - 1).isVoid();
    }

    public static StackRun of(IStackJar jar) {
        var column = columnAbove(bottomOf(jar));
        if (!containsSame(column, jar)) {
            // Inconsistent neighbours: treat the jar as a run of its own.
            return single(jar);
        }
        return fromColumn(column, jar);
    }

    private static IStackJar bottomOf(IStackJar jar) {
        var bottom = jar;
        for (int i = 0; i < MAX_WALK; i++) {
            var below = bottom.getJarBelow();
            if (below == null || below == jar) {
                break;
            }
            bottom = below;
        }
        return bottom;
    }

    private static List<IStackJar> columnAbove(IStackJar bottom) {
        List<IStackJar> column = new ArrayList<>();
        var current = bottom;
        for (int i = 0; i < MAX_COLUMN && current != null; i++) {
            column.add(current);
            current = current.getJarAbove();
        }
        return column;
    }

    /** Splits a bottom-to-top column of touching jars into runs and returns the one containing {@code jar}. */
    public static StackRun fromColumn(List<IStackJar> column, IStackJar jar) {
        List<IStackJar> run = new ArrayList<>();
        Aspect runLabel = null;
        Aspect runAspect = null;

        for (var next : column) {
            if (joins(run, runLabel, runAspect, next)) {
                if (runAspect == null && next.getAmount() > 0) {
                    runAspect = contentOf(next);
                }
            } else {
                if (containsSame(run, jar)) {
                    return new StackRun(run, runLabel, runAspect);
                }
                run = new ArrayList<>();
                runLabel = next.getLabel();
                runAspect = startingAspect(next);
            }
            run.add(next);
        }

        if (containsSame(run, jar)) {
            return new StackRun(run, runLabel, runAspect);
        }
        return single(jar);
    }

    /** Whether {@code next} joins the run below it rather than starting a new one. */
    private static boolean joins(List<IStackJar> run, Aspect runLabel, Aspect runAspect, IStackJar next) {
        if (run.isEmpty() || run.get(run.size() - 1).isVoid()) {
            return false;
        }

        var labelFits = next.getLabel() == null || next.getLabel() == runLabel;
        var contentFits = next.getAmount() <= 0 || runAspect == null || contentOf(next) == runAspect;
        var belowCap = maxHeight <= 0 || run.size() < maxHeight;
        return labelFits && contentFits && belowCap;
    }

    /** A labelled jar holding something else is ruled by what it holds. */
    private static Aspect startingAspect(IStackJar jar) {
        var content = contentOf(jar);
        return content != null ? content : jar.getLabel();
    }

    private static StackRun single(IStackJar jar) {
        return new StackRun(Collections.singletonList(jar), jar.getLabel(), startingAspect(jar));
    }

    public static void setMaxHeight(int height) {
        maxHeight = Math.max(0, height);
    }

    private static Aspect contentOf(IStackJar jar) {
        return jar.getAmount() > 0 ? jar.getContentAspect() : null;
    }

    private static boolean containsSame(List<IStackJar> list, IStackJar jar) {
        for (var other : list) {
            if (other == jar) {
                return true;
            }
        }
        return false;
    }

    /** Jars bottom to top. */
    public List<IStackJar> jars() {
        return jars;
    }

    public IStackJar bottom() {
        return jars.get(0);
    }

    public IStackJar top() {
        return jars.get(jars.size() - 1);
    }

    public boolean isBottom(IStackJar jar) {
        return jars.get(0) == jar;
    }

    public boolean contains(IStackJar jar) {
        return containsSame(jars, jar);
    }

    /** The lowest jar that isn't full, or the top jar when all are full. */
    public IStackJar fillingJar() {
        for (var jar : jars) {
            if (Math.max(0, jar.getAmount()) < Math.max(0, jar.getCapacity())) {
                return jar;
            }
        }
        return top();
    }

    /** The highest jar holding anything, or the bottom jar when the run is empty. */
    public IStackJar drainingJar() {
        for (int i = jars.size() - 1; i >= 0; i--) {
            if (jars.get(i).getAmount() > 0) {
                return jars.get(i);
            }
        }
        return bottom();
    }

    public Aspect label() {
        return label;
    }

    /** Null when the run is empty. */
    public Aspect contentAspect() {
        return total > 0 ? aspect : null;
    }

    public int total() {
        return total;
    }

    public int capacity() {
        return capacity;
    }

    public int space() {
        return Math.max(0, capacity - total);
    }

    public boolean isFull() {
        return total >= capacity;
    }

    public boolean hasVoidCap() {
        return voidCap;
    }

    /** Whether the run takes this aspect at all, ignoring space. */
    public boolean accepts(Aspect a) {
        if (a == null || (label != null && a != label)) {
            return false;
        }
        return aspect == null || a == aspect;
    }

    /** Counts a void cap as endless room. */
    public boolean canFit(Aspect a, int amount) {
        return accepts(a) && (voidCap || space() >= amount);
    }

    public int suctionAmount() {
        if (!isFull()) {
            return label != null ? SUCTION_LABELLED : SUCTION_UNLABELLED;
        }
        if (voidCap) {
            return label != null ? SUCTION_VOID_LABELLED : SUCTION_VOID_UNLABELLED;
        }
        return 0;
    }

    public int minimumSuction() {
        if (label != null) {
            return voidCap ? SUCTION_VOID_LABELLED : SUCTION_LABELLED;
        }
        return SUCTION_UNLABELLED;
    }

    public Aspect suctionType() {
        return label != null ? label : contentAspect();
    }

    /** Returns the leftover: 0 when a void cap swallowed it, all of {@code amount} for an aspect the run refuses. */
    public int add(Aspect a, int amount) {
        if (amount <= 0 || !accepts(a)) {
            return amount;
        }

        var added = Math.min(amount, space());
        if (added > 0) {
            redistribute(a, total + added);
        }

        var leftover = amount - added;
        return voidCap ? 0 : leftover;
    }

    /** All or nothing against the run total. */
    public boolean take(Aspect a, int amount) {
        if (a == null || a != contentAspect() || total < amount) {
            return false;
        }

        if (amount > 0) {
            redistribute(a, total - amount);
        }
        return true;
    }

    /** Re-lays the contents bottom-up, fixing gaps, overfilled jars and stale aspects. */
    public void settle() {
        redistribute(contentAspect(), total);
    }

    private void redistribute(Aspect a, int newTotal) {
        var remaining = Math.max(0, Math.min(newTotal, capacity));
        for (var jar : jars) {
            var put = Math.min(Math.max(0, jar.getCapacity()), remaining);
            remaining -= put;
            jar.setContents(put > 0 ? a : null, put);
        }
    }
}
