package com.cyber.lazyessentia.endpoint;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.cyber.lazyessentia.LazyEssentia;
import com.cyber.lazyessentia.ModBlocks;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.wands.IWandable;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.lib.network.PacketHandler;
import thaumcraft.common.lib.network.fx.PacketFXBlockSparkle;

/**
 * Base block of the Essentia Emitter and Receiver. Metadata is the tier; the stem direction lives in the tile, so
 * collision and selection boxes are computed from it rather than from the block bounds.
 */
public abstract class BlockEssentiaEndpoint extends BlockContainer implements IWandable {

    public static final int TIERS = 4;

    private static final float HARDNESS = 2.0F;
    private static final float RESISTANCE = 10.0F;

    /** Thaumcraft's mnemonic matrix ({@code blockMetalDevice} meta 12); its icon is reused and tinted. */
    private static final int BRAINBOX_META = 12;

    /** Ordo and Perditio vis each for a wand conversion. */
    private static final int CONVERSION_VIS = 10;
    /** Thaumcraft's default sparkle colour, as when a bookshelf becomes a Thaumonomicon. */
    private static final int DEFAULT_SPARKLE = -9999;
    private static final double SPARKLE_RADIUS = 32.0D;
    /** {@code setBlock} flags: notify neighbours and send to clients. */
    private static final int NOTIFY_AND_SYNC = 3;

    /** {@link IWandable#onWandRightClick} results. */
    private static final int WAND_IGNORED = -1;
    private static final int WAND_PASSED_ON = 0;
    private static final int WAND_HANDLED = 1;

    protected BlockEssentiaEndpoint(String name) {
        super(Material.iron);
        setHardness(HARDNESS);
        setResistance(RESISTANCE);
        setStepSound(soundTypeMetal);
        setBlockName(LazyEssentia.MODID + "." + name);
        setCreativeTab(LazyEssentia.TAB);

        // Never changed: shared by every instance, so per-facing boxes come from EndpointShape instead.
        var min = EndpointShape.CUBE_MIN;
        var max = EndpointShape.CUBE_MAX;
        setBlockBounds(min, 0.0F, min, max, max, max);
    }

    public abstract boolean hasSupport(World world, int x, int y, int z);

    public abstract boolean canStandFacing(World world, int x, int y, int z, ForgeDirection facing);

    /** Lets a placed block turn its stem before the support check. */
    public void refreshFacing(World world, int x, int y, int z) {}

    public abstract int tint(int meta);

    /** How far the drawn stem reaches into the block it points at, to meet a base smaller than a full block. */
    public float stemOverhang(IBlockAccess world, int x, int y, int z, ForgeDirection facing) {
        return 0.0F;
    }

    /** DOWN when there is no tile. */
    public static ForgeDirection facingAt(IBlockAccess world, int x, int y, int z) {
        if (world.getTileEntity(x, y, z) instanceof TileEssentiaEndpoint endpoint) {
            return endpoint.getFacing();
        }
        return ForgeDirection.DOWN;
    }

    /** True when there is no tile. */
    public static boolean stemShownAt(IBlockAccess world, int x, int y, int z) {
        if (world.getTileEntity(x, y, z) instanceof TileEssentiaEndpoint endpoint) {
            return endpoint.showsStem();
        }
        return true;
    }

    /** Drops the endpoint as an item if it has lost its support; returns true if it was dropped. */
    public static boolean dropIfUnsupported(World world, int x, int y, int z) {
        if (world.isRemote || !(world.getBlock(x, y, z) instanceof BlockEssentiaEndpoint endpoint)) {
            return false;
        }

        endpoint.refreshFacing(world, x, y, z);
        var facing = facingAt(world, x, y, z);
        if (!world.blockExists(x + facing.offsetX, y + facing.offsetY, z + facing.offsetZ)) {
            // Pointing into an unloaded chunk: support is unknown, so keep it.
            return false;
        }
        if (endpoint.hasSupport(world, x, y, z)) {
            return false;
        }

        endpoint.dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
        world.setBlockToAir(x, y, z);
        return true;
    }

    public static int tierOf(int meta) {
        return Math.max(0, Math.min(TIERS - 1, meta));
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        if (!super.canPlaceBlockAt(world, x, y, z)) {
            return false;
        }

        for (var direction : ForgeDirection.VALID_DIRECTIONS) {
            if (canStandFacing(world, x, y, z, direction)) {
                return true;
            }
        }
        return false;
    }

    /** The stem points at the block that was clicked. */
    @Override
    public boolean canPlaceBlockOnSide(World world, int x, int y, int z, int side) {
        var facing = ForgeDirection.getOrientation(side).getOpposite();
        if (facing == ForgeDirection.UNKNOWN) {
            return canPlaceBlockAt(world, x, y, z);
        }
        return super.canPlaceBlockAt(world, x, y, z) && canStandFacing(world, x, y, z, facing);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        return hasSupport(world, x, y, z);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        dropIfUnsupported(world, x, y, z);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        if (!world.isRemote && world.getTileEntity(x, y, z) instanceof TileEssentiaEndpoint endpoint) {
            endpoint.onBroken();
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    /**
     * Turns an emitter into a receiver of the same tier and back. The client only checks the cost and swings,
     * returning 0 ("not handled") so the click still reaches the server, which pays the vis and swaps the block.
     */
    @Override
    public int onWandRightClick(World world, ItemStack wand, EntityPlayer player, int x, int y, int z, int side,
        int md) {
        var other = convertsTo();
        if (other == null || player == null || player.isSneaking()) {
            return WAND_IGNORED;
        }
        if (!payConversion(wand, player, false)) {
            return WAND_IGNORED;
        }

        if (world.isRemote) {
            player.swingItem();
            return WAND_PASSED_ON;
        }
        if (!payConversion(wand, player, true)) {
            return WAND_IGNORED;
        }

        convert(world, x, y, z, other);
        return WAND_HANDLED;
    }

    /** Keeps the wand's focus from firing at an endpoint unless sneaking. */
    @Override
    public ItemStack onWandRightClick(World world, ItemStack wand, EntityPlayer player) {
        return player != null && !player.isSneaking() && convertsTo() != null ? wand : null;
    }

    @Override
    public void onUsingWandTick(ItemStack wand, EntityPlayer player, int count) {}

    @Override
    public void onWandStoppedUsing(ItemStack wand, World world, EntityPlayer player, int count) {}

    private Block convertsTo() {
        if (this == ModBlocks.emitter) {
            return ModBlocks.receiver;
        }
        if (this == ModBlocks.receiver) {
            return ModBlocks.emitter;
        }
        return null;
    }

    private static boolean payConversion(ItemStack wand, EntityPlayer player, boolean doit) {
        var cost = new AspectList().add(Aspect.ORDER, CONVERSION_VIS).add(Aspect.ENTROPY, CONVERSION_VIS);
        return ThaumcraftApiHelper.consumeVisFromWandCrafting(wand, player, cost, doit);
    }

    /** Server side. setBlock runs breakBlock with the old tile in place, so held essentia is handled as on a break. */
    private static void convert(World world, int x, int y, int z, Block other) {
        var meta = world.getBlockMetadata(x, y, z);
        var facing = facingAt(world, x, y, z);
        world.setBlock(x, y, z, other, meta, NOTIFY_AND_SYNC);
        if (world.getTileEntity(x, y, z) instanceof TileEssentiaEndpoint endpoint) {
            endpoint.setFacing(facing);
        }
        world.markBlockForUpdate(x, y, z);

        world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, "thaumcraft:wand", 1.0F, 1.0F);
        var sparkle = new PacketFXBlockSparkle(x, y, z, DEFAULT_SPARKLE);
        var around = new NetworkRegistry.TargetPoint(world.provider.dimensionId, x, y, z, SPARKLE_RADIUS);
        PacketHandler.INSTANCE.sendToAllAround(sparkle, around);

        dropIfUnsupported(world, x, y, z);
    }

    private static AxisAlignedBB box(IBlockAccess world, int x, int y, int z) {
        var shape = stemShownAt(world, x, y, z) ? EndpointShape.bounds(facingAt(world, x, y, z)) : EndpointShape.cube();
        return AxisAlignedBB.getBoundingBox(x + shape[0], y + shape[1], z + shape[2], x + shape[3], y + shape[4],
            z + shape[5]);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return box(world, x, y, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
        return box(world, x, y, z);
    }

    @Override
    public MovingObjectPosition collisionRayTrace(World world, int x, int y, int z, Vec3 start, Vec3 end) {
        var hit = box(world, x, y, z).calculateIntercept(start, end);
        if (hit == null) {
            return null;
        }
        return new MovingObjectPosition(x, y, z, hit.sideHit, hit.hitVec);
    }

    @Override
    public int damageDropped(int meta) {
        return tierOf(meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int tier = 0; tier < TIERS; tier++) {
            list.add(new ItemStack(item, 1, tier));
        }
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return ModBlocks.endpointRenderId;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {}

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return ConfigBlocks.blockMetalDevice.getIcon(side, BRAINBOX_META);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderColor(int meta) {
        return tint(meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
        return tint(world.getBlockMetadata(x, y, z));
    }
}
