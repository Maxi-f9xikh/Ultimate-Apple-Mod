package de.maxi.ultimate_apple_mod.block;

import de.maxi.ultimate_apple_mod.ShakeBook;
import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.item.CoalAppleItem;
import de.maxi.ultimate_apple_mod.item.CupItem;
import de.maxi.ultimate_apple_mod.item.RainbowAppleItem;
import de.maxi.ultimate_apple_mod.item.ShakeColors;
import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.client.MixerSounds;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

/** The Mixer: cup + two apples become a shake. Hoppers may fill it and take the shake out. */
public class MixerTileEntity extends TileEntity implements ITickable {
    public static final int SLOT_CUP = 0;
    public static final int SLOT_ING1 = 1;
    public static final int SLOT_ING2 = 2;
    public static final int SLOT_OUTPUT = 3;

    /** The four slots. Slot rules are checked here, so hoppers and the GUI follow the same ones. */
    public class Handler extends ItemStackHandler {
        public Handler() {
            super(4);
        }

        /** Without a cup there is nothing the ingredients could be put into. */
        boolean hasCup() {
            return getStackInSlot(SLOT_CUP).getItem() instanceof CupItem;
        }

        public boolean canPlace(int slot, ItemStack stack) {
            switch (slot) {
                case SLOT_CUP:
                    return stack.getItem() instanceof CupItem && getStackInSlot(SLOT_CUP).isEmpty()
                        && getStackInSlot(SLOT_OUTPUT).isEmpty() && pendingShakeTag == null;
                case SLOT_ING1:
                    return canPlaceIngredient(stack, getStackInSlot(SLOT_ING2));
                case SLOT_ING2:
                    return canPlaceIngredient(stack, getStackInSlot(SLOT_ING1));
                default:
                    return false;
            }
        }

        private boolean canPlaceIngredient(ItemStack stack, ItemStack other) {
            if (!hasCup() || !MixerRecipes.getContribution(stack).isPresent()) return false;
            return other.isEmpty() || (!MixerRecipes.key(other).equals(MixerRecipes.key(stack))
                && !MixerRecipes.areIncompatible(stack, other));
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            return canPlace(slot, stack);
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            if (!canPlace(slot, stack)) return stack;
            return super.insertItem(slot, stack, simulate);
        }

        @Override
        protected void onContentsChanged(int slot) {
            stateDirty = true;
            markDirty();
        }
    }

    /** What the outside (hoppers) sees: everything can go in, only the shake can come out. */
    private class OutsideView implements IItemHandler {
        @Override public int getSlots() { return items.getSlots(); }
        @Nonnull @Override public ItemStack getStackInSlot(int slot) { return items.getStackInSlot(slot); }
        @Nonnull @Override public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            return items.insertItem(slot, stack, simulate);
        }
        @Nonnull @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == SLOT_OUTPUT ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }
        @Override public int getSlotLimit(int slot) { return items.getSlotLimit(slot); }
    }

    final Handler items = new Handler();
    private final IItemHandler outside = new OutsideView();

    @Nullable
    NBTTagCompound pendingShakeTag = null;
    /** The two ingredients the running mix was started with. */
    private String pendingFirst = "", pendingSecond = "";
    int progress = 0;
    boolean stateDirty = false;

    private int liquidTop = ShakeColors.DEFAULT_TOP;
    private int liquidBottom = ShakeColors.DEFAULT_BOTTOM;
    private NBTTagCompound sentLook = new NBTTagCompound();

    // Only on the client, filled by the update packet:
    private int mixTime = 0;
    private ItemStack shownFirst = ItemStack.EMPTY;
    private ItemStack shownSecond = ItemStack.EMPTY;
    private int ticksSinceMixing = 1000;
    private boolean humming = false;

    public Handler handler() { return items; }

    /** Ticks one shake takes (setting "mixerSeconds", default 5 s). */
    public static int maxProgress() {
        return ModOption.MIXER_SECONDS.get() * 20;
    }

    @Override
    public boolean shouldRefresh(World world, net.minecraft.util.math.BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override
    public void update() {
        if (world == null) return;
        if (world.isRemote) clientTick(); else serverTick();
    }

    private String keyOf(int slot) {
        ResourceLocation key = MixerRecipes.key(items.getStackInSlot(slot));
        return key == null ? "" : key.toString();
    }

    private void serverTick() {
        if (pendingShakeTag != null) {
            boolean same = keyOf(SLOT_ING1).equals(pendingFirst) && keyOf(SLOT_ING2).equals(pendingSecond);
            if (!items.hasCup() || !same || pendingFirst.isEmpty() || pendingSecond.isEmpty()) {
                pendingShakeTag = null;
                progress = 0;
                stateDirty = true;
                markDirty();
                syncNow();
                return;
            }
            progress++;
            if (progress >= maxProgress()) {
                consume(SLOT_CUP);
                consume(SLOT_ING1);
                consume(SLOT_ING2);
                ItemStack shake = new ItemStack(ModRegistries.SHAKE_ITEM.get());
                shake.setTagCompound(pendingShakeTag.copy());
                items.setStackInSlot(SLOT_OUTPUT, shake);
                pendingShakeTag = null;
                progress = 0;
                stateDirty = true;
            }
            markDirty();
        } else {
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof MixerBlock && (state.getValue(MixerBlock.MIXING)
                || state.getValue(MixerBlock.HAS_JAR) != (items.hasCup() && items.getStackInSlot(SLOT_OUTPUT).isEmpty()))) stateDirty = true;
            if (canStartMix()) {
                pendingShakeTag = mix(items.getStackInSlot(SLOT_ING1), items.getStackInSlot(SLOT_ING2), world.rand);
                pendingFirst = keyOf(SLOT_ING1);
                pendingSecond = keyOf(SLOT_ING2);
                progress = 0;
                stateDirty = true;
                markDirty();
            }
        }
        if (stateDirty) {
            syncNow();
        }
    }

    private void syncNow() {
        stateDirty = false;
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof MixerBlock)) return;
        boolean hasShake = !items.getStackInSlot(SLOT_OUTPUT).isEmpty();
        // The world only has room for one of them, and the shake hides the next cup anyway
        boolean hasJar = items.hasCup() && !hasShake;
        IBlockState newState = state.withProperty(MixerBlock.HAS_JAR, hasJar)
            .withProperty(MixerBlock.HAS_SHAKE, hasShake).withProperty(MixerBlock.MIXING, pendingShakeTag != null);
        if (!newState.equals(state)) world.setBlockState(pos, newState, 3);
        NBTTagCompound look = look();
        if (!look.equals(sentLook)) {
            sentLook = look;
            world.notifyBlockUpdate(pos, newState, newState, 2);
        }
    }

    private void clientTick() {
        IBlockState state = world.getBlockState(pos);
        if (progress < mixTime) progress++;
        if (state.getBlock() instanceof MixerBlock && state.getValue(MixerBlock.MIXING)) ticksSinceMixing = 0;
        else if (ticksSinceMixing < 1000) ticksSinceMixing++;
        if (mixTime > 0 && !humming) MixerSounds.start(this);
        humming = mixTime > 0;
    }

    public boolean isMixing()         { return mixTime > 0; }
    public boolean hasAfterglow()     { return ticksSinceMixing < 5; }
    public int getTicksSinceMixing()  { return ticksSinceMixing; }
    public ItemStack getShownFirst()  { return shownFirst; }
    public ItemStack getShownSecond() { return shownSecond; }
    public int getLiquidTop()         { return ShakeColors.plain(liquidTop); }
    public int getLiquidBottom()      { return ShakeColors.plain(liquidBottom); }
    public boolean isTopRainbow()     { return ShakeColors.isRainbow(liquidTop); }
    public boolean isBottomRainbow()  { return ShakeColors.isRainbow(liquidBottom); }
    public int getProgress()          { return progress; }

    public MixerMotion motion(float partialTick) {
        return new MixerMotion(Math.min(progress + partialTick, mixTime), mixTime);
    }

    private boolean canStartMix() {
        if (pendingShakeTag != null) return false;
        if (!items.getStackInSlot(SLOT_OUTPUT).isEmpty()) return false;
        ItemStack ing1 = items.getStackInSlot(SLOT_ING1);
        ItemStack ing2 = items.getStackInSlot(SLOT_ING2);
        if (!items.hasCup()) return false;
        if (ing1.isEmpty() || ing2.isEmpty()) return false;
        if (MixerRecipes.key(ing1).equals(MixerRecipes.key(ing2))) return false;
        if (MixerRecipes.areIncompatible(ing1, ing2)) return false;
        return MixerRecipes.getContribution(ing1).isPresent() && MixerRecipes.getContribution(ing2).isPresent();
    }

    /**
     * The tag of the shake made of two mixable items. Without {@code random} the
     * effects a Quantum or Rainbow Apple would add stay out (preview in the Shake Book).
     */
    public static NBTTagCompound mix(ItemStack first, ItemStack second, @Nullable Random random) {
        MixerRecipes.ShakeContribution c1 = MixerRecipes.getContribution(first).get();
        MixerRecipes.ShakeContribution c2 = MixerRecipes.getContribution(second).get();

        ResourceLocation quantumId = new ResourceLocation("ultimate_apple_mod", "quantum_apple");
        List<MixerRecipes.ShakeContribution> pool = random == null
            ? Collections.singletonList(emptyContribution()) : MixerRecipes.getRandomizableContributions();
        ResourceLocation id1 = MixerRecipes.key(first);
        ResourceLocation id2 = MixerRecipes.key(second);
        if (quantumId.equals(id1)) c1 = pool.get(random == null ? 0 : random.nextInt(pool.size()));
        if (quantumId.equals(id2)) c2 = pool.get(random == null ? 0 : random.nextInt(pool.size()));

        ResourceLocation compressed = new ResourceLocation("ultimate_apple_mod", "compressed_apple");
        boolean appleCore = compressed.equals(id1) || compressed.equals(id2) || random != null
            && (quantumId.equals(id1) && MixerRecipes.givesAppleCore(c1) || quantumId.equals(id2) && MixerRecipes.givesAppleCore(c2));

        if (random == null && first.getItem() instanceof RainbowAppleItem) c1 = emptyContribution();
        if (random == null && second.getItem() instanceof RainbowAppleItem) c2 = emptyContribution();

        ResourceLocation coal = new ResourceLocation("ultimate_apple_mod", "coal_apple");
        ResourceLocation tnt = new ResourceLocation("ultimate_apple_mod", "tnt_apple");
        ResourceLocation bomb = new ResourceLocation("ultimate_apple_mod", "apple_bomb");

        boolean coalTnt = (coal.equals(id1) && tnt.equals(id2)) || (tnt.equals(id1) && coal.equals(id2));
        boolean coalBomb = (coal.equals(id1) && bomb.equals(id2)) || (bomb.equals(id1) && coal.equals(id2));
        boolean coalMix = coal.equals(id1) || coal.equals(id2);

        if (coalTnt) {
            if (coal.equals(id1)) c1 = emptyContribution(); else c2 = emptyContribution();
        } else if (coalBomb) {
            if (coal.equals(id1)) c1 = withDoubledDuration(c1); else c2 = withDoubledDuration(c2);
        }

        double rawMultiplier = Math.max(c1.durationMultiplier(), c2.durationMultiplier());
        NBTTagCompound shakeTag = buildShakeNbt(c1, c2);
        ShakeColors.store(shakeTag, first, second);
        shakeTag.setString(ShakeBook.INGREDIENTS, ShakeBook.pair(id1, id2));
        if (appleCore) shakeTag.setBoolean("appleCore", true);
        if (coalMix && !coalTnt) {
            shakeTag.setBoolean("isCoalFuel", true);
            int burnTime = rawMultiplier >= 2.0
                ? Math.min(CoalAppleItem.SHAKE_BURN_TIME * 2, CoalAppleItem.MAX_BURN_TIME)
                : CoalAppleItem.SHAKE_BURN_TIME;
            shakeTag.setInteger("coalFuelBurnTime", burnTime);
        }
        return shakeTag;
    }

    private static NBTTagCompound buildShakeNbt(MixerRecipes.ShakeContribution c1, MixerRecipes.ShakeContribution c2) {
        boolean clearsEffects = c1.clearsEffects() || c2.clearsEffects();
        Map<ResourceLocation, MixerRecipes.EffectData> merged = new LinkedHashMap<>();
        if (clearsEffects) {
            if (c1.clearsEffects()) for (MixerRecipes.EffectData e : c1.effects()) mergeEffect(merged, e);
            if (c2.clearsEffects()) for (MixerRecipes.EffectData e : c2.effects()) mergeEffect(merged, e);
        } else {
            for (MixerRecipes.EffectData e : c1.effects()) mergeEffect(merged, e);
            for (MixerRecipes.EffectData e : c2.effects()) mergeEffect(merged, e);
        }
        int dragonCharges = clearsEffects ? 0 : (c1.dragonCharges() + c2.dragonCharges());
        boolean lifesteal = !clearsEffects && (c1.lifesteal() || c2.lifesteal());
        boolean witherCurse = !clearsEffects && (c1.witherCurse() || c2.witherCurse());
        boolean voidLaunch = !clearsEffects && (c1.voidLaunch() || c2.voidLaunch());
        boolean rewindEffect = !clearsEffects && (c1.rewindEffect() || c2.rewindEffect());
        boolean orchardSpawn = !clearsEffects && (c1.orchardSpawn() || c2.orchardSpawn());
        boolean enderTeleport = !clearsEffects && (c1.enderTeleport() || c2.enderTeleport());
        boolean isBomb = c1.isBomb() || c2.isBomb();
        boolean isTntExplosion = c1.isTntExplosion() || c2.isTntExplosion();
        double rawMultiplier = Math.max(c1.durationMultiplier(), c2.durationMultiplier());
        final double durationFactor;
        if (clearsEffects && rawMultiplier >= 2.0) { merged.clear(); durationFactor = 1.0; }
        else if (clearsEffects) { durationFactor = 0.80; }
        else { durationFactor = 1.20 * rawMultiplier; }

        if (!clearsEffects && rawMultiplier >= 2.0 && dragonCharges > 0) dragonCharges *= 2;

        float tntExplosionPower = 0.0f;
        if (isTntExplosion) tntExplosionPower = rawMultiplier >= 2.0 ? 8.0f : 4.8f;

        int enderTeleportRange = 256;
        if (enderTeleport && rawMultiplier >= 2.0) enderTeleportRange = 512;

        NBTTagCompound tag = new NBTTagCompound();
        NBTTagList effectsList = new NBTTagList();
        for (MixerRecipes.EffectData e : merged.values()) {
            NBTTagCompound et = new NBTTagCompound();
            et.setString("id", e.id().toString());
            et.setInteger("duration", (int) (e.duration() * durationFactor));
            et.setInteger("amplifier", e.amplifier());
            effectsList.appendTag(et);
        }
        tag.setTag("effects", effectsList);
        tag.setInteger("dragonCharges", dragonCharges);
        tag.setBoolean("lifesteal", lifesteal);
        tag.setBoolean("witherCurse", witherCurse);
        tag.setBoolean("clearsEffects", clearsEffects);
        tag.setBoolean("voidLaunch", voidLaunch);
        tag.setBoolean("rewindEffect", rewindEffect);
        tag.setBoolean("orchardSpawn", orchardSpawn);
        tag.setBoolean("enderTeleport", enderTeleport);
        tag.setBoolean("isBomb", isBomb);
        tag.setBoolean("isTntExplosion", isTntExplosion);
        tag.setFloat("tntExplosionPower", tntExplosionPower);
        tag.setInteger("enderTeleportRange", enderTeleportRange);
        return tag;
    }

    private static MixerRecipes.ShakeContribution emptyContribution() {
        return MixerRecipes.contributionOf(Collections.<MixerRecipes.EffectData>emptyList());
    }

    private static MixerRecipes.ShakeContribution withDoubledDuration(MixerRecipes.ShakeContribution c) {
        List<MixerRecipes.EffectData> doubled = c.effects().stream()
            .map(e -> new MixerRecipes.EffectData(e.id(), e.duration() * 2, e.amplifier()))
            .collect(Collectors.toList());
        return new MixerRecipes.ShakeContribution(doubled, c.dragonCharges(), c.lifesteal(), c.witherCurse(),
            c.clearsEffects(), c.durationMultiplier(), c.voidLaunch(), c.rewindEffect(), c.orchardSpawn(),
            c.enderTeleport(), c.isBomb(), c.isTntExplosion());
    }

    private static void mergeEffect(Map<ResourceLocation, MixerRecipes.EffectData> map, MixerRecipes.EffectData e) {
        MixerRecipes.EffectData ex = map.get(e.id());
        if (ex != null) {
            map.put(e.id(), new MixerRecipes.EffectData(e.id(), Math.max(ex.duration(), e.duration()),
                Math.max(ex.amplifier(), e.amplifier())));
        } else {
            map.put(e.id(), e);
        }
    }

    private void consume(int slot) {
        ItemStack stack = items.getStackInSlot(slot);
        stack.shrink(1);
        if (stack.isEmpty()) items.setStackInSlot(slot, ItemStack.EMPTY);
    }

    /** What can be seen in the jar: the two ingredients, the colours, and whether it is running. */
    private NBTTagCompound look() {
        NBTTagCompound shake = pendingShakeTag != null ? pendingShakeTag : items.getStackInSlot(SLOT_OUTPUT).getTagCompound();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger(ShakeColors.TOP, ShakeColors.top(shake));
        tag.setInteger(ShakeColors.BOTTOM, ShakeColors.bottom(shake));
        tag.setString("First", keyOf(SLOT_ING1));
        tag.setString("Second", keyOf(SLOT_ING2));
        tag.setInteger("MixTime", pendingShakeTag != null ? maxProgress() : 0);
        tag.setBoolean("Finished", !items.getStackInSlot(SLOT_OUTPUT).isEmpty());
        return tag;
    }

    private void readLook(NBTTagCompound tag) {
        boolean wasMixing = mixTime > 0;
        liquidTop = tag.getInteger(ShakeColors.TOP);
        liquidBottom = tag.getInteger(ShakeColors.BOTTOM);
        shownFirst = shown(tag.getString("First"));
        shownSecond = shown(tag.getString("Second"));
        mixTime = tag.getInteger("MixTime");
        if (world != null && world.isRemote) {
            if (wasMixing && mixTime == 0 && tag.getBoolean("Finished")) MixerSounds.finished(this);
            world.markBlockRangeForRenderUpdate(pos, pos);
        }
    }

    private static ItemStack shown(String id) {
        if (id.isEmpty()) return ItemStack.EMPTY;
        return MixerRecipes.stackOf(new ResourceLocation(id));
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("Items", items.serializeNBT());
        tag.setInteger("Progress", progress);
        tag.setString("PendingFirst", pendingFirst);
        tag.setString("PendingSecond", pendingSecond);
        if (pendingShakeTag != null) tag.setTag("PendingShake", pendingShakeTag.copy());
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        items.deserializeNBT(tag.getCompoundTag("Items"));
        progress = tag.getInteger("Progress");
        pendingFirst = tag.getString("PendingFirst");
        pendingSecond = tag.getString("PendingSecond");
        pendingShakeTag = tag.hasKey("PendingShake", 10) ? tag.getCompoundTag("PendingShake").copy() : null;
        if (tag.hasKey(ShakeColors.TOP)) {
            readLook(tag);
        } else {
            NBTTagCompound shake = items.getStackInSlot(SLOT_OUTPUT).getTagCompound();
            liquidTop = ShakeColors.top(shake);
            liquidBottom = ShakeColors.bottom(shake);
        }
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound tag = super.writeToNBT(new NBTTagCompound());
        for (String key : look().getKeySet()) tag.setTag(key, look().getTag(key));
        tag.setInteger("Progress", progress);
        return tag;
    }

    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        super.readFromNBT(tag);
        progress = tag.getInteger("Progress");
        readLook(tag);
    }

    @Nullable
    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
        handleUpdateTag(packet.getNbtCompound());
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(capability, facing);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            // The GUI and the block break code (facing == null) see everything, pipes only their side
            return (T) (facing == null ? items : outside);
        }
        return super.getCapability(capability, facing);
    }
}
