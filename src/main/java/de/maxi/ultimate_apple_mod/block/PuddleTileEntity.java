package de.maxi.ultimate_apple_mod.block;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.item.ShakeColors;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ITickable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Colour and effects of a puddle, and who is standing in it. */
public class PuddleTileEntity extends TileEntity implements ITickable {
    private static final int EFFECT_TICKS = 20 * 5;
    private static final int LIFETIME     = 20 * 60;
    private static final AxisAlignedBB LIQUID = new AxisAlignedBB(0.15, 0, 0.15, 0.85, 0.1, 0.85);

    private int color = ShakeColors.DEFAULT_TOP;
    private NBTTagList effects = new NBTTagList();
    private long driesAt = Long.MAX_VALUE;
    /** It works again only after somebody has left it, so the drinker has to come back for it. */
    private Set<UUID> inside = new HashSet<>();

    static boolean isRainbow(String ingredient) {
        return ShakeColors.isRainbow(colorOf(ingredient));
    }

    private static int colorOf(String ingredient) {
        Integer color = ShakeColors.of(MixerRecipes.stackOf(new ResourceLocation(ingredient)));
        return color == null ? ShakeColors.DEFAULT_TOP : color;
    }

    void fill(NBTTagCompound shake, String other, Entity drinker) {
        color   = ShakeColors.plain(colorOf(other));
        effects = effectsOf(shake, other);
        driesAt = world.getTotalWorldTime() + LIFETIME;
        inside.add(drinker.getUniqueID());
        markDirty();
        IBlockState state = world.getBlockState(pos);
        world.notifyBlockUpdate(pos, state, state, 2);
    }

    /** The effects of the shake without those of the banana, unless there are no others. */
    private static NBTTagList effectsOf(NBTTagCompound shake, String other) {
        Set<String> banana = ids(new ItemStack(ModRegistries.BANANA.get()));
        banana.removeAll(ids(MixerRecipes.stackOf(new ResourceLocation(other))));
        NBTTagList all = shake.getTagList("effects", 10);
        NBTTagList result = new NBTTagList();
        for (int i = 0; i < all.tagCount(); i++) {
            if (!banana.contains(all.getCompoundTagAt(i).getString("id"))) result.appendTag(all.getCompoundTagAt(i).copy());
        }
        return result.isEmpty() ? all.copy() : result;
    }

    private static Set<String> ids(ItemStack ingredient) {
        Set<String> ids = new HashSet<>();
        MixerRecipes.getContribution(ingredient).ifPresent(contribution ->
            contribution.effects().forEach(effect -> ids.add(effect.id().toString())));
        return ids;
    }

    // -- Walking through --------------------------------------------------------

    @Override
    public void update() {
        if (world.isRemote) return;
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof PuddleBlock)) return;
        if (world.getTotalWorldTime() >= driesAt) {
            world.setBlockToAir(pos);
            return;
        }
        Set<UUID> now = new HashSet<>();
        int uses = state.getValue(PuddleBlock.USES);
        for (EntityLivingBase entity : world.getEntitiesWithinAABB(EntityLivingBase.class, LIQUID.offset(pos))) {
            if (entity instanceof EntityPlayer && ((EntityPlayer) entity).isSpectator() || !entity.canBeHitWithPotion()) continue;
            now.add(entity.getUniqueID());
            if (uses > 0 && !inside.contains(entity.getUniqueID()) && apply(entity)) {
                uses--;
                splash((WorldServer) world, pos);
            }
        }
        inside = now;
        if (uses == 0) world.setBlockToAir(pos);
        else if (uses != state.getValue(PuddleBlock.USES)) world.setBlockState(pos, state.withProperty(PuddleBlock.USES, uses), 3);
    }

    /** False if the entity already had everything for longer; that does not use the puddle up. */
    private boolean apply(EntityLivingBase entity) {
        boolean changed = false;
        for (int i = 0; i < effects.tagCount(); i++) {
            NBTTagCompound effect = effects.getCompoundTagAt(i);
            Potion potion = ForgeRegistries.POTIONS.getValue(new ResourceLocation(effect.getString("id")));
            if (potion == null) continue;
            PotionEffect added = new PotionEffect(potion, EFFECT_TICKS, effect.getInteger("amplifier"));
            if (!isBetter(added, entity.getActivePotionEffect(potion)) || !entity.isPotionApplicable(added)) continue;
            entity.addPotionEffect(added);
            changed = true;
        }
        return changed;
    }

    private static boolean isBetter(PotionEffect added, @Nullable PotionEffect old) {
        return old == null || added.getAmplifier() > old.getAmplifier()
            || added.getAmplifier() == old.getAmplifier() && added.getDuration() > old.getDuration();
    }

    private static void splash(WorldServer world, BlockPos pos) {
        world.spawnParticle(EnumParticleTypes.WATER_SPLASH, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, 12, 0.25, 0, 0.25, 0.1);
        world.playSound(null, pos, SoundEvents.ENTITY_SMALL_SLIME_SQUISH, SoundCategory.BLOCKS, 0.7f, 1.4f);
    }

    /** The puddle only gets smaller, so it keeps its colour and effects. */
    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    // -- Colour -----------------------------------------------------------------

    /** Block tint: 0 is the liquid, everything else stays as it is. */
    public static int tint(@Nullable IBlockAccess world, @Nullable BlockPos pos, int tintIndex) {
        if (tintIndex != 0) return -1;
        TileEntity tile = world == null || pos == null ? null : world.getTileEntity(pos);
        return 0xFF000000 | (tile instanceof PuddleTileEntity ? ((PuddleTileEntity) tile).color : ShakeColors.DEFAULT_TOP);
    }

    // -- Saving and sending -----------------------------------------------------

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Color", color);
        tag.setTag("Effects", effects.copy());
        tag.setLong("DriesAt", driesAt);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        color = tag.getInteger("Color");
        effects = tag.getTagList("Effects", 10).copy();
        driesAt = tag.getLong("DriesAt");
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound tag = super.writeToNBT(new NBTTagCompound());
        tag.setInteger("Color", color);
        return tag;
    }

    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        color = tag.getInteger("Color");
        // Draw it again in its colour
        if (world != null && world.isRemote) world.markBlockRangeForRenderUpdate(pos, pos);
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
        handleUpdateTag(packet.getNbtCompound());
    }
}
