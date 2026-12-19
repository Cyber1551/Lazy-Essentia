package com.cyber.lazyessentia.endpoint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.cyber.lazyessentia.endpoint.EndpointRules.EmitterMode;
import com.cyber.lazyessentia.endpoint.EndpointRules.ReceiverMode;

import thaumic.tinkerer.common.block.tile.TileRepairer;

class EndpointRulesTest {

    static class Base {
    }

    static class Child extends Base {
    }

    static class Other {
    }

    static class RepairerChild extends TileRepairer {
    }

    @Test
    void alembicBelowIsColumnMode() {
        assertEquals(EmitterMode.COLUMN, EndpointRules.emitterMode(true, true, false, false));
        assertEquals(EmitterMode.COLUMN, EndpointRules.emitterMode(true, true, false, true));
    }

    @Test
    void alembicFromTheSideIsGenericWhenItOutputs() {
        assertEquals(EmitterMode.GENERIC, EndpointRules.emitterMode(true, false, false, true));
        assertEquals(EmitterMode.UNSUPPORTED, EndpointRules.emitterMode(true, false, false, false));
    }

    @Test
    void outputMachineIsGenericInAnyDirection() {
        assertEquals(EmitterMode.GENERIC, EndpointRules.emitterMode(false, true, false, true));
        assertEquals(EmitterMode.GENERIC, EndpointRules.emitterMode(false, false, false, true));
    }

    @Test
    void deniedOrNonOutputIsUnsupported() {
        assertEquals(EmitterMode.UNSUPPORTED, EndpointRules.emitterMode(false, true, true, true));
        assertEquals(EmitterMode.UNSUPPORTED, EndpointRules.emitterMode(false, false, true, true));
        assertEquals(EmitterMode.UNSUPPORTED, EndpointRules.emitterMode(false, false, false, false));
    }

    @Test
    void thaumatoriumBelowIsThaumatoriumMode() {
        assertEquals(ReceiverMode.THAUMATORIUM, EndpointRules.receiverMode(true, true, false, false, false));
        assertEquals(ReceiverMode.THAUMATORIUM, EndpointRules.receiverMode(true, true, false, false, true));
    }

    @Test
    void thaumatoriumNotBelowFallsBackToGenericRules() {
        assertEquals(ReceiverMode.GENERIC, EndpointRules.receiverMode(true, false, false, false, true));
        assertEquals(ReceiverMode.NONE, EndpointRules.receiverMode(true, false, false, false, false));
    }

    @Test
    void connectableMachineIsGeneric() {
        assertEquals(ReceiverMode.GENERIC, EndpointRules.receiverMode(false, true, false, false, true));
        assertEquals(ReceiverMode.GENERIC, EndpointRules.receiverMode(false, false, false, false, true));
    }

    @Test
    void deniedOrUnconnectableIsNone() {
        assertEquals(ReceiverMode.NONE, EndpointRules.receiverMode(false, false, true, false, true));
        assertEquals(ReceiverMode.NONE, EndpointRules.receiverMode(false, true, true, false, true));
        assertEquals(ReceiverMode.NONE, EndpointRules.receiverMode(false, false, false, false, false));
    }

    @Test
    void connectableMachineIsAttached() {
        var mode = EndpointRules.receiverMode(false, false, false, false, true);

        assertEquals(ReceiverMode.GENERIC, mode);
        assertTrue(EndpointRules.isAttached(mode));
    }

    @Test
    void machineThatTakesAnyAspectNeverAttaches() {
        assertEquals(ReceiverMode.NONE, EndpointRules.receiverMode(false, false, false, true, true));
        assertEquals(ReceiverMode.NONE, EndpointRules.receiverMode(false, true, false, true, true));
        assertFalse(EndpointRules.isAttached(EndpointRules.receiverMode(false, true, false, true, true)));
    }

    @Test
    void deniedMachineNeverAttaches() {
        assertFalse(EndpointRules.isAttached(EndpointRules.receiverMode(false, false, true, false, true)));
        assertFalse(EndpointRules.isAttached(EndpointRules.receiverMode(false, true, true, false, true)));
    }

    @Test
    void unconnectableMachineDoesNotAttach() {
        assertFalse(EndpointRules.isAttached(EndpointRules.receiverMode(false, false, false, false, false)));
        assertFalse(EndpointRules.isAttached(EndpointRules.receiverMode(false, true, false, false, false)));
    }

    @Test
    void thaumatoriumAttachesEvenWhenItNamesNothing() {
        var mode = EndpointRules.receiverMode(true, true, false, false, false);

        assertEquals(ReceiverMode.THAUMATORIUM, mode);
        assertTrue(EndpointRules.isAttached(mode));
        assertEquals(ReceiverMode.THAUMATORIUM, EndpointRules.receiverMode(true, true, false, true, false));
    }

    @Test
    void nullModeIsNotAttached() {
        assertFalse(EndpointRules.isAttached(null));
        assertFalse(EndpointRules.isAttached(ReceiverMode.NONE));
    }

    @Test
    void takesAnyListNamesTheThreeMachines() {
        var names = Arrays.asList(EndpointRules.TAKES_ANY_ASPECT);

        assertEquals(3, names.size());
        assertTrue(names.contains("thaumcraft.common.tiles.TileEssentiaCrystalizer"));
        assertTrue(names.contains("thaumcraft.common.tiles.TileCentrifuge"));
        assertTrue(names.contains("com.kentington.thaumichorizons.common.tiles.TileEssentiaDynamo"));
    }

    @Test
    void ordinaryClassDoesNotTakeAny() {
        assertFalse(EndpointRules.takesAnyAspect(Child.class));
        assertFalse(EndpointRules.takesAnyAspect(Object.class));
        assertFalse(EndpointRules.takesAnyAspect(null));
    }

    @Test
    void repairerIsAcceptedWithoutReporting() {
        assertEquals("thaumic.tinkerer.common.block.tile.TileRepairer", TileRepairer.class.getName());
        assertTrue(EndpointRules.acceptsWithoutReporting(TileRepairer.class));
        assertTrue(EndpointRules.acceptsWithoutReporting(RepairerChild.class));
    }

    @Test
    void ordinaryClassIsNotAcceptedWithoutReporting() {
        assertFalse(EndpointRules.acceptsWithoutReporting(Other.class));
        assertFalse(EndpointRules.acceptsWithoutReporting(Object.class));
        assertFalse(EndpointRules.acceptsWithoutReporting(null));
    }

    @Test
    void exactClassNameMatches() {
        assertTrue(EndpointRules.isListed(Child.class, new String[] { Child.class.getName() }));
    }

    @Test
    void superclassNameMatchesSubclasses() {
        assertTrue(EndpointRules.isListed(Child.class, new String[] { Base.class.getName() }));
        assertFalse(EndpointRules.isListed(Base.class, new String[] { Child.class.getName() }));
    }

    @Test
    void entriesAreTrimmedAndBlanksIgnored() {
        assertTrue(EndpointRules.isListed(Child.class, new String[] { "", "  " + Child.class.getName() + "  " }));
        assertFalse(EndpointRules.isListed(Child.class, new String[] { "", "   ", null }));
    }

    @Test
    void unrelatedOrEmptyListDoesNotMatch() {
        assertFalse(EndpointRules.isListed(Other.class, new String[] { Base.class.getName() }));
        assertFalse(EndpointRules.isListed(Child.class, new String[0]));
        assertFalse(EndpointRules.isListed(Child.class, null));
        assertFalse(EndpointRules.isListed(null, new String[] { Base.class.getName() }));
    }

    @Test
    void simpleNameDoesNotMatch() {
        assertFalse(EndpointRules.isListed(Child.class, new String[] { Child.class.getSimpleName() }));
    }
}
