package com.cyber.lazyessentia.jar;

import net.minecraftforge.common.util.ForgeDirection;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.tiles.TileJarFillable;

/**
 * A warded stack jar. Container methods act on the whole {@link StackRun}, but each jar's own {@code aspect} and
 * {@code amount} stay accurate because golems and the renderer read them directly.
 * <p>
 * The body is the same as {@link TileStackJarVoid}'s on purpose: the two extend different Thaumcraft classes, so the
 * shared part lives in {@link StackJarLogic} and only these one-line delegations are repeated.
 */
public class TileStackJar extends TileJarFillable implements IStackJar {

    private int stackTicks;

    @Override
    public Aspect getLabel() {
        return aspectFilter;
    }

    @Override
    public Aspect getContentAspect() {
        return StackJarLogic.contentAspect(this);
    }

    @Override
    public int getAmount() {
        return amount;
    }

    @Override
    public int getCapacity() {
        return maxAmount;
    }

    @Override
    public boolean isVoid() {
        return false;
    }

    @Override
    public void setContents(Aspect aspect, int amount) {
        StackJarLogic.setContents(this, aspect, amount);
    }

    @Override
    public IStackJar getJarAbove() {
        return StackJarLogic.neighbour(this, 1);
    }

    @Override
    public IStackJar getJarBelow() {
        return StackJarLogic.neighbour(this, -1);
    }

    @Override
    public int addToContainer(Aspect aspect, int amount) {
        return StackJarLogic.add(this, aspect, amount);
    }

    @Override
    public boolean takeFromContainer(Aspect aspect, int amount) {
        return StackJarLogic.take(this, aspect, amount);
    }

    @Override
    public int containerContains(Aspect aspect) {
        return StackJarLogic.containerContains(this, aspect);
    }

    @Override
    public boolean doesContainerContainAmount(Aspect aspect, int amount) {
        return StackJarLogic.doesContainerContainAmount(this, aspect, amount);
    }

    @Override
    public boolean doesContainerContain(AspectList aspects) {
        return StackJarLogic.doesContainerContain(this, aspects);
    }

    @Override
    public boolean doesContainerAccept(Aspect aspect) {
        return StackJarLogic.doesContainerAccept(this, aspect);
    }

    @Override
    public AspectList getAspects() {
        return StackJarLogic.aspects(this, this);
    }

    @Override
    public int getSuctionAmount(ForgeDirection face) {
        return StackRun.of(this).suctionAmount();
    }

    @Override
    public Aspect getSuctionType(ForgeDirection face) {
        return StackRun.of(this).suctionType();
    }

    @Override
    public int getMinimumSuction() {
        return StackRun.of(this).minimumSuction();
    }

    @Override
    public int getEssentiaAmount(ForgeDirection face) {
        return StackRun.of(this).total();
    }

    @Override
    public Aspect getEssentiaType(ForgeDirection face) {
        return StackRun.of(this).contentAspect();
    }

    /** No super call: the stock jar's tube pull can lose essentia in a stack. */
    @Override
    public void updateEntity() {
        if (worldObj == null || worldObj.isRemote) {
            return;
        }
        StackJarLogic.tick(this, this, ++stackTicks);
    }
}
