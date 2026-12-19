package com.cyber.lazyessentia.endpoint;

import net.minecraftforge.common.util.ForgeDirection;

/**
 * Endpoint boxes per stem direction, as block-local {minX, minY, minZ, maxX, maxY, maxZ}. Invalid directions count
 * as DOWN.
 */
public final class EndpointShape {

    public static final float CUBE_MIN = 3F / 16F;
    public static final float CUBE_MAX = 13F / 16F;
    public static final float STEM_MIN = 6F / 16F;
    public static final float STEM_MAX = 10F / 16F;

    private static final double EDGE_MIN = 0.0D;
    private static final double EDGE_MAX = 1.0D;

    private EndpointShape() {}

    public static double[] cube() {
        return new double[] { CUBE_MIN, CUBE_MIN, CUBE_MIN, CUBE_MAX, CUBE_MAX, CUBE_MAX };
    }

    /** The stem alone, from the cube to the block edge on the facing side. */
    public static double[] stem(ForgeDirection facing) {
        switch (orDown(facing)) {
            case UP:
                return new double[] { STEM_MIN, CUBE_MAX, STEM_MIN, STEM_MAX, EDGE_MAX, STEM_MAX };
            case NORTH:
                return new double[] { STEM_MIN, STEM_MIN, EDGE_MIN, STEM_MAX, STEM_MAX, CUBE_MIN };
            case SOUTH:
                return new double[] { STEM_MIN, STEM_MIN, CUBE_MAX, STEM_MAX, STEM_MAX, EDGE_MAX };
            case WEST:
                return new double[] { EDGE_MIN, STEM_MIN, STEM_MIN, CUBE_MIN, STEM_MAX, STEM_MAX };
            case EAST:
                return new double[] { CUBE_MAX, STEM_MIN, STEM_MIN, EDGE_MAX, STEM_MAX, STEM_MAX };
            default:
                return new double[] { STEM_MIN, EDGE_MIN, STEM_MIN, STEM_MAX, CUBE_MIN, STEM_MAX };
        }
    }

    /** The cube stretched to the block edge on the facing side. */
    public static double[] bounds(ForgeDirection facing) {
        var box = cube();
        switch (orDown(facing)) {
            case UP:
                box[4] = EDGE_MAX;
                break;
            case NORTH:
                box[2] = EDGE_MIN;
                break;
            case SOUTH:
                box[5] = EDGE_MAX;
                break;
            case WEST:
                box[0] = EDGE_MIN;
                break;
            case EAST:
                box[3] = EDGE_MAX;
                break;
            default:
                box[1] = EDGE_MIN;
                break;
        }
        return box;
    }

    private static ForgeDirection orDown(ForgeDirection facing) {
        return facing == null ? ForgeDirection.DOWN : facing;
    }
}
