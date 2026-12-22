package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.util.Advancements;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

/**
 * Flies like a snowball; on impact it clears a whole chunk column from the sky to the bottom,
 * 32 layers per tick, so the server does not freeze. Bedrock only breaks with the setting.
 */
public class NuclearAppleEntity extends EntityThrowable {
    private static final int FLAG_MASS_REMOVE = 2 | 16;
    private static final int LAYERS_PER_TICK = 32;

    private boolean hasDetonated = false;
    private int wipeY;      // next Y layer to clear (counts down)
    private int wipeMinY;   // lowest layer (inclusive)
    private int originX;    // west edge of the chunk
    private int originZ;    // north edge of the chunk

    public NuclearAppleEntity(World world) {
        super(world);
    }

    public NuclearAppleEntity(World world, EntityLivingBase thrower) {
        super(world, thrower);
    }

    public Item item() {
        return ModRegistries.NUCLEAR_APPLE.get();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (world.isRemote || isDead) return;
        if (hasDetonated) {
            motionX = motionY = motionZ = 0;
            wipeStep();
        } else if (isInWater() || isInLava()) {
            startDetonation();
        }
    }

    @Override
    protected void onImpact(RayTraceResult result) {
        startDetonation();
    }

    private void startDetonation() {
        if (world.isRemote || hasDetonated) return;
        hasDetonated = true;
        setNoGravity(true);
        motionX = motionY = motionZ = 0;
        originX = ((int) Math.floor(posX) >> 4) << 4;
        originZ = ((int) Math.floor(posZ) >> 4) << 4;
        wipeMinY = 0;
        wipeY = world.getHeight() - 1;
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 5.0f, 0.6f);
        if (getThrower() instanceof EntityPlayerMP) Advancements.grant((EntityPlayerMP) getThrower(), "nuclear_apple");
    }

    private void wipeStep() {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean breakBedrock = ModOption.NUCLEAR_BEDROCK.isOn();
        int target = Math.max(wipeMinY, wipeY - LAYERS_PER_TICK + 1);
        for (int y = wipeY; y >= target; y--) {
            for (int x = originX; x < originX + 16; x++) {
                for (int z = originZ; z < originZ + 16; z++) {
                    pos.setPos(x, y, z);
                    IBlockState state = world.getBlockState(pos);
                    if (!world.isAirBlock(pos) && (breakBedrock || !isUnbreakable(state, pos))) {
                        world.setBlockState(pos, Blocks.AIR.getDefaultState(), FLAG_MASS_REMOVE);
                    }
                }
            }
        }
        wipeY = target - 1;
        if (wipeY < wipeMinY) setDead();
    }

    /** Bedrock and other blocks without a hardness; the nether portal does not count. */
    private boolean isUnbreakable(IBlockState state, BlockPos pos) {
        return state.getBlockHardness(world, pos) < 0 && state.getBlock() != Blocks.PORTAL;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("uamDetonated", hasDetonated);
        tag.setInteger("uamWipeY", wipeY);
        tag.setInteger("uamWipeMinY", wipeMinY);
        tag.setInteger("uamOriginX", originX);
        tag.setInteger("uamOriginZ", originZ);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        hasDetonated = tag.getBoolean("uamDetonated");
        wipeY = tag.getInteger("uamWipeY");
        wipeMinY = tag.getInteger("uamWipeMinY");
        originX = tag.getInteger("uamOriginX");
        originZ = tag.getInteger("uamOriginZ");
    }
}
