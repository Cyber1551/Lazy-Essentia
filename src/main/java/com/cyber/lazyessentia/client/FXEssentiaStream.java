package com.cyber.lazyessentia.client;

import net.minecraft.world.World;

import thaumcraft.client.fx.particles.FXEssentiaTrail;

/**
 * Thaumcraft's trail particle on a fixed arc from source to target with no collision, so it flows into the target
 * instead of orbiting it.
 */
public class FXEssentiaStream extends FXEssentiaTrail {

    private static final int TICKS_PER_BLOCK = 10;
    private static final int MIN_AGE = 12;
    private static final double MAX_ARC = 0.6D;
    private static final double ARC_PER_BLOCK = 0.15D;
    private static final double WOBBLE = 0.05D;
    /** How fast the wobble turns, in radians per tick, and how much faster it bobs up and down than sideways. */
    private static final double WOBBLE_SPIN = 0.5D;
    private static final double WOBBLE_BOB = 1.3D;
    /** Fraction of the lifetime after which the particle shrinks to nothing. */
    private static final float SHRINK_FROM = 0.8F;

    private final double sx;
    private final double sy;
    private final double sz;
    private final double tx;
    private final double ty;
    private final double tz;
    private final double arc;
    private final double phase;
    private final float baseScale;

    public FXEssentiaStream(World world, double sx, double sy, double sz, double tx, double ty, double tz, int count,
        int color) {
        super(world, sx, sy, sz, tx, ty, tz, count, color, 1.0F);
        // The super constructor sets max age 0 when the viewer is too far away; keep such a particle dead.
        var tooFar = particleMaxAge <= 0;

        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
        this.tx = tx;
        this.ty = ty;
        this.tz = tz;

        var dx = tx - sx;
        var dy = ty - sy;
        var dz = tz - sz;
        var distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        this.arc = Math.min(MAX_ARC, ARC_PER_BLOCK * distance);
        this.phase = rand.nextDouble() * Math.PI * 2.0D;
        this.baseScale = particleScale;

        this.noClip = true;
        this.motionX = 0.0D;
        this.motionY = 0.0D;
        this.motionZ = 0.0D;

        if (tooFar) {
            this.particleMaxAge = 0;
            setDead();
        } else {
            this.particleMaxAge = Math.max(MIN_AGE, (int) Math.round(distance * TICKS_PER_BLOCK));
        }
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;

        if (particleAge++ >= particleMaxAge) {
            setDead();
            return;
        }

        var progress = Math.min(1.0F, (float) particleAge / (float) particleMaxAge);
        var bump = Math.sin(Math.PI * progress);
        var wobble = WOBBLE * bump;
        var angle = phase + particleAge * WOBBLE_SPIN;
        var x = sx + (tx - sx) * progress + Math.cos(angle) * wobble;
        var y = sy + (ty - sy) * progress + bump * arc + Math.sin(angle * WOBBLE_BOB) * wobble * 0.5D;
        var z = sz + (tz - sz) * progress + Math.sin(angle) * wobble;
        setPosition(x, y, z);

        if (progress > SHRINK_FROM) {
            particleScale = baseScale * Math.max(0.0F, (1.0F - progress) / (1.0F - SHRINK_FROM));
        } else {
            particleScale = baseScale;
        }
    }
}
