package com.cyber.lazyessentia.jar;

import thaumcraft.api.aspects.Aspect;

/** One jar in a column of stack jars, as seen by {@link StackRun}; free of world access so it can be unit tested. */
public interface IStackJar {

    /** Thaumcraft's {@code aspectFilter}, or null. */
    Aspect getLabel();

    /** Null when the jar is empty. */
    Aspect getContentAspect();

    int getAmount();

    int getCapacity();

    boolean isVoid();

    /** An amount of 0 stores a null aspect. Marks the jar dirty only when the value changes. */
    void setContents(Aspect aspect, int amount);

    /** The stack jar directly above, or null. */
    IStackJar getJarAbove();

    IStackJar getJarBelow();
}
