package de.maxi.ultimate_apple_mod.block;

import java.util.Collections;
import java.util.Arrays;
import net.minecraft.network.chat.TranslatableComponent;
import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.ShakeBook;
import de.maxi.ultimate_apple_mod.client.MixerSounds;
import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.item.CoalAppleItem;
import de.maxi.ultimate_apple_mod.item.CupItem;
import de.maxi.ultimate_apple_mod.item.RainbowAppleItem;
import de.maxi.ultimate_apple_mod.item.ShakeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import java.util.Random;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TickableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public abstract class MixerBlockEntityBase extends BlockEntity implements WorldlyContainer, MenuProvider, TickableBlockEntity {

    public static final int SLOT_CUP    = 0;
    public static final int SLOT_ING1   = 1;
    public static final int SLOT_ING2   = 2;
    public static final int SLOT_OUTPUT = 3;

    private static final int[] ALL_SLOTS = {SLOT_CUP, SLOT_ING1, SLOT_ING2, SLOT_OUTPUT};

    protected final NonNullList<ItemStack> items =
            NonNullList.withSize(4, ItemStack.EMPTY);

    @Nullable
    protected CompoundTag pendingShakeTag = null;

    int progress = 0;
    protected boolean stateDirty = false;

    /** Colours of the finished shake in the jar — on the client filled by the update packet. */
    private int liquidTop    = ShakeColors.DEFAULT_TOP;
    private int liquidBottom = ShakeColors.DEFAULT_BOTTOM;

    /** What the players nearby were told last, see {@link #look()}. */
    private CompoundTag sentLook = new CompoundTag();

    // Only on the client, filled by the update packet:
    /** Ticks the running shake takes, 0 while the Mixer stands still. */
    private int mixTime = 0;
    private ItemStack shownFirst  = ItemStack.EMPTY;
    private ItemStack shownSecond = ItemStack.EMPTY;
    /** Ticks the renderer goes on after the end, until the block itself is drawn again. */
    private int ticksSinceMixing = 1000;
    private boolean humming = false;

    final ContainerData data = new ContainerData() {
        @Override public int get(int i)         { return i == 0 ? progress : maxProgress(); }
        @Override public void set(int i, int v) { if (i == 0) progress = v; }
        @Override public int getCount()         { return 2; }
    };

    protected MixerBlockEntityBase() {
        super(ModRegistries.MIXER_BLOCK_ENTITY.get());
    }

    /** The running Mixer has no block model, so it has to be drawn at any distance (256 blocks). */
    @Override
    public double getViewDistance() {
        return 256.0 * 256.0;
    }

    @Override
    public void tick() {
        Level level = getLevel();
        if (level == null) return;
        if (level.isClientSide) clientTick(level, getBlockPos(), getBlockState(), this);
        else serverTick(level, getBlockPos(), getBlockState(), this);
    }

    /** Ticks one shake takes (setting "mixerSeconds", default 5 s). */
    public static int maxProgress() {
        return ModOption.MIXER_SECONDS.get() * 20;
    }

    @Override
    public Component getDisplayName() {
        return new TranslatableComponent("container.ultimate_apple_mod.mixer");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new MixerMenu(id, inv, this, this.data);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MixerBlockEntityBase be) {
        if (be.pendingShakeTag != null) {
            boolean cupPresent  = be.hasCup();
            boolean ing1Present = !be.items.get(SLOT_ING1).isEmpty();
            boolean ing2Present = !be.items.get(SLOT_ING2).isEmpty();
            if (!cupPresent || !ing1Present || !ing2Present) {
                be.pendingShakeTag = null;
                be.progress = 0;
                be.stateDirty = true;
                be.setChanged();
                return;
            }

            be.progress++;
            if (be.progress >= maxProgress()) {
                be.consumeSlot(SLOT_CUP);
                be.consumeSlot(SLOT_ING1);
                be.consumeSlot(SLOT_ING2);

                ItemStack shake = new ItemStack(ModRegistries.SHAKE_ITEM.get());
                shake.setTag(be.pendingShakeTag.copy());
                be.items.set(SLOT_OUTPUT, shake);
                be.pendingShakeTag = null;
                be.progress = 0;
                be.stateDirty = true;
            }
            be.setChanged();
        } else {
            if (state.getValue(MixerBlock.MIXING) || state.getValue(MixerBlock.HAS_JAR) != be.hasCup()) be.stateDirty = true;
            if (be.canStartMix()) {
                be.pendingShakeTag = mix(be.items.get(SLOT_ING1), be.items.get(SLOT_ING2), level.getRandom());
                be.progress = 0;
                be.stateDirty = true;
                be.setChanged();
            }
        }

        if (be.stateDirty) {
            be.syncBlockState(level, pos, state);
            be.stateDirty = false;
            be.setChanged();
        }
    }

    /** Lets the animation and the sound run along; the result comes from the server. */
    public static void clientTick(Level level, BlockPos pos, BlockState state, MixerBlockEntityBase be) {
        if (be.progress < be.mixTime) be.progress++;
        if (state.getValue(MixerBlock.MIXING)) be.ticksSinceMixing = 0;
        else if (be.ticksSinceMixing < 1000) be.ticksSinceMixing++;

        if (be.mixTime > 0 && !be.humming) MixerSounds.start(be);
        be.humming = be.mixTime > 0;
    }

    public boolean isMixing()         { return mixTime > 0; }
    public boolean hasAfterglow()     { return ticksSinceMixing < 5; }
    public int getTicksSinceMixing()  { return ticksSinceMixing; }
    public ItemStack getShownFirst()  { return shownFirst; }
    public ItemStack getShownSecond() { return shownSecond; }
    public int getLiquidTop()         { return ShakeColors.plain(liquidTop); }
    public boolean isTopRainbow()     { return ShakeColors.isRainbow(liquidTop); }
    public boolean isBottomRainbow()  { return ShakeColors.isRainbow(liquidBottom); }
    public int getLiquidBottom()      { return ShakeColors.plain(liquidBottom); }

    public MixerMotion motion(float partialTick) {
        return new MixerMotion(Math.min(progress + partialTick, mixTime), mixTime);
    }

    private boolean hasCup() {
        return hasCup(this);
    }

    /** Without a cup there is nothing the ingredients could be put into. */
    static boolean hasCup(Container mixer) {
        return mixer.getItem(SLOT_CUP).getItem() instanceof CupItem;
    }

    private boolean canStartMix() {
        if (pendingShakeTag != null) return false;
        if (!items.get(SLOT_OUTPUT).isEmpty()) return false;
        ItemStack ing1 = items.get(SLOT_ING1);
        ItemStack ing2 = items.get(SLOT_ING2);
        if (!hasCup()) return false;
        if (ing1.isEmpty() || ing2.isEmpty()) return false;
        if (ing1.getItem() == ing2.getItem()) return false;
        if (MixerRecipes.areIncompatible(ing1, ing2)) return false;
        return MixerRecipes.getContribution(ing1).isPresent()
                && MixerRecipes.getContribution(ing2).isPresent();
    }

    /**
     * The tag of the shake made of two mixable items. Without {@code random} the
     * effects a Quantum or Rainbow Apple would add stay out (preview in the Shake Book).
     */
    public static CompoundTag mix(ItemStack first, ItemStack second, @Nullable Random random) {
        MixerRecipes.ShakeContribution c1 =
                MixerRecipes.getContribution(first).get();
        MixerRecipes.ShakeContribution c2 =
                MixerRecipes.getContribution(second).get();

        ResourceLocation quantumId = new ResourceLocation("ultimate_apple_mod", "quantum_apple");
        List<MixerRecipes.ShakeContribution> pool = random == null
            ? Arrays.asList(emptyContribution()) : MixerRecipes.getRandomizableContributions();
        boolean quantumCore = false;
        if (quantumId.equals(Registry.ITEM.getKey(first.getItem()))) {
            c1 = pool.get(random == null ? 0 : random.nextInt(pool.size()));
            quantumCore = random != null && MixerRecipes.givesAppleCore(c1);
        }
        if (quantumId.equals(Registry.ITEM.getKey(second.getItem()))) {
            c2 = pool.get(random == null ? 0 : random.nextInt(pool.size()));
            quantumCore |= random != null && MixerRecipes.givesAppleCore(c2);
        }
        if (random == null && first.getItem()  instanceof RainbowAppleItem) c1 = emptyContribution();
        if (random == null && second.getItem() instanceof RainbowAppleItem) c2 = emptyContribution();

        ResourceLocation COAL_ID = new ResourceLocation("ultimate_apple_mod", "coal_apple");
        ResourceLocation TNT_ID  = new ResourceLocation("ultimate_apple_mod", "tnt_apple");
        ResourceLocation BOMB_ID = new ResourceLocation("ultimate_apple_mod", "apple_bomb");
        ResourceLocation id1 = Registry.ITEM.getKey(first.getItem());
        ResourceLocation id2 = Registry.ITEM.getKey(second.getItem());

        boolean coalTnt  = (COAL_ID.equals(id1) && TNT_ID.equals(id2)) || (TNT_ID.equals(id1) && COAL_ID.equals(id2));
        boolean coalBomb = (COAL_ID.equals(id1) && BOMB_ID.equals(id2)) || (BOMB_ID.equals(id1) && COAL_ID.equals(id2));
        boolean coalMix  = COAL_ID.equals(id1) || COAL_ID.equals(id2);

        if (coalTnt) {
            if (COAL_ID.equals(id1)) c1 = emptyContribution();
            else                     c2 = emptyContribution();
        } else if (coalBomb) {
            if (COAL_ID.equals(id1)) c1 = withDoubledDuration(c1);
            else                     c2 = withDoubledDuration(c2);
        }

        double rawMultiplier = Math.max(c1.durationMultiplier(), c2.durationMultiplier());
        CompoundTag shakeTag = buildShakeNbt(c1, c2);
        ShakeColors.store(shakeTag, first, second);
        shakeTag.putString(ShakeBook.INGREDIENTS, ShakeBook.pair(first.getItem(), second.getItem()));
        if (coalMix && !coalTnt) {
            shakeTag.putBoolean("isCoalFuel", true);
            // Coal + Longevity doubles the burn time (as far as a furnace can handle it)
            int burnTime = (rawMultiplier >= 2.0)
                ? Math.min(CoalAppleItem.SHAKE_BURN_TIME * 2, CoalAppleItem.MAX_BURN_TIME)
                : CoalAppleItem.SHAKE_BURN_TIME;
            shakeTag.putInt("coalFuelBurnTime", burnTime);
        }
        ResourceLocation compressedId = new ResourceLocation("ultimate_apple_mod", "compressed_apple");
        if (compressedId.equals(id1) || compressedId.equals(id2) || quantumCore) shakeTag.putBoolean("appleCore", true);
        return shakeTag;
    }

    private static CompoundTag buildShakeNbt(MixerRecipes.ShakeContribution c1,
                                             MixerRecipes.ShakeContribution c2) {
        boolean clearsEffects = c1.clearsEffects() || c2.clearsEffects();
        Map<ResourceLocation, MixerRecipes.EffectData> merged = new LinkedHashMap<>();
        if (clearsEffects) {
            if (c1.clearsEffects()) for (MixerRecipes.EffectData e : c1.effects()) mergeEffect(merged, e);
            if (c2.clearsEffects()) for (MixerRecipes.EffectData e : c2.effects()) mergeEffect(merged, e);
        } else {
            for (MixerRecipes.EffectData e : c1.effects()) mergeEffect(merged, e);
            for (MixerRecipes.EffectData e : c2.effects()) mergeEffect(merged, e);
        }
        int dragonCharges  = clearsEffects ? 0 : (c1.dragonCharges() + c2.dragonCharges());
        boolean lifesteal    = !clearsEffects && (c1.lifesteal()    || c2.lifesteal());
        boolean witherCurse  = !clearsEffects && (c1.witherCurse()  || c2.witherCurse());
        boolean voidLaunch   = !clearsEffects && (c1.voidLaunch()   || c2.voidLaunch());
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

        // ── Dragon + Longevity: double the charges ─────────────────────────────
        if (!clearsEffects && rawMultiplier >= 2.0 && dragonCharges > 0) {
            dragonCharges *= 2;
        }

        // ── TNT explosion power ────────────────────────────────────────────────
        // Base: 4.0.  TNT + Longevity: ×2 = 8.0.  TNT + any other: ×1.2 = 4.8.
        float tntExplosionPower = 0.0f;
        if (isTntExplosion) {
            tntExplosionPower = (rawMultiplier >= 2.0) ? 8.0f : 4.8f;
        }

        // ── Ender teleport range ──────────────────────────────────────────────
        // Base: 256 blocks.  Ender Pearl + Longevity: ×2 = 512 blocks.
        int enderTeleportRange = 256;
        if (enderTeleport && rawMultiplier >= 2.0) {
            enderTeleportRange = 512;
        }

        CompoundTag tag = new CompoundTag();
        ListTag effectsList = new ListTag();
        for (MixerRecipes.EffectData e : merged.values()) {
            CompoundTag et = new CompoundTag();
            et.putString("id", e.id().toString());
            et.putInt("duration", (int)(e.duration() * durationFactor));
            et.putInt("amplifier", e.amplifier());
            effectsList.add(et);
        }
        tag.put("effects", effectsList);
        tag.putInt("dragonCharges", dragonCharges);
        tag.putBoolean("lifesteal", lifesteal);
        tag.putBoolean("witherCurse", witherCurse);
        tag.putBoolean("clearsEffects", clearsEffects);
        tag.putBoolean("voidLaunch", voidLaunch);
        tag.putBoolean("rewindEffect", rewindEffect);
        tag.putBoolean("orchardSpawn", orchardSpawn);
        tag.putBoolean("enderTeleport", enderTeleport);
        tag.putBoolean("isBomb", isBomb);
        tag.putBoolean("isTntExplosion", isTntExplosion);
        tag.putFloat("tntExplosionPower", tntExplosionPower);
        tag.putInt("enderTeleportRange", enderTeleportRange);
        return tag;
    }

    private static MixerRecipes.ShakeContribution emptyContribution() {
        return MixerRecipes.contributionOf(Collections.emptyList());
    }

    private static MixerRecipes.ShakeContribution withDoubledDuration(MixerRecipes.ShakeContribution c) {
        List<MixerRecipes.EffectData> doubled = c.effects().stream()
                .map(e -> new MixerRecipes.EffectData(e.id(), e.duration() * 2, e.amplifier()))
                .collect(java.util.stream.Collectors.toList());
        return new MixerRecipes.ShakeContribution(doubled,
                c.dragonCharges(), c.lifesteal(), c.witherCurse(),
                c.clearsEffects(), c.durationMultiplier(),
                c.voidLaunch(), c.rewindEffect(), c.orchardSpawn(),
                c.enderTeleport(), c.isBomb(), c.isTntExplosion());
    }

    private static void mergeEffect(Map<ResourceLocation, MixerRecipes.EffectData> map,
                                    MixerRecipes.EffectData e) {
        if (map.containsKey(e.id())) {
            MixerRecipes.EffectData ex = map.get(e.id());
            map.put(e.id(), new MixerRecipes.EffectData(e.id(),
                    Math.max(ex.duration(), e.duration()), Math.max(ex.amplifier(), e.amplifier())));
        } else {
            map.put(e.id(), e);
        }
    }

    protected void consumeSlot(int slot) {
        ItemStack stack = items.get(slot);
        stack.shrink(1);
        if (stack.isEmpty()) items.set(slot, ItemStack.EMPTY);
    }

    private void syncBlockState(Level level, BlockPos pos, BlockState state) {
        boolean hasJar   = hasCup();
        boolean hasShake = !items.get(SLOT_OUTPUT).isEmpty();
        BlockState newState = state
                .setValue(MixerBlock.HAS_JAR,   hasJar)
                .setValue(MixerBlock.HAS_SHAKE, hasShake)
                .setValue(MixerBlock.MIXING,    pendingShakeTag != null);
        if (!newState.equals(state)) level.setBlock(pos, newState, 3);

        CompoundTag look = look();
        if (!look.equals(sentLook)) {
            sentLook = look;
            level.sendBlockUpdated(pos, newState, newState, 2);
        }
    }

    /** What can be seen in the jar: the two ingredients, the colours, and whether it is running. */
    private CompoundTag look() {
        CompoundTag shake = pendingShakeTag != null ? pendingShakeTag
                : items.get(SLOT_OUTPUT).getTag();
        CompoundTag tag = new CompoundTag();
        tag.putInt(ShakeColors.TOP,    ShakeColors.top(shake));
        tag.putInt(ShakeColors.BOTTOM, ShakeColors.bottom(shake));
        tag.putString("First",  Registry.ITEM.getKey(items.get(SLOT_ING1).getItem()).toString());
        tag.putString("Second", Registry.ITEM.getKey(items.get(SLOT_ING2).getItem()).toString());
        tag.putInt("MixTime", pendingShakeTag != null ? maxProgress() : 0);
        tag.putBoolean("Finished", !items.get(SLOT_OUTPUT).isEmpty());
        return tag;
    }

    private void readLook(CompoundTag tag) {
        boolean wasMixing = mixTime > 0;
        liquidTop    = tag.getInt(ShakeColors.TOP);
        liquidBottom = tag.getInt(ShakeColors.BOTTOM);
        shownFirst   = shown(tag.getString("First"));
        shownSecond  = shown(tag.getString("Second"));
        mixTime      = tag.getInt("MixTime");
        if (level != null && level.isClientSide) {
            if (wasMixing && mixTime == 0 && tag.getBoolean("Finished")) MixerSounds.finished(this);
            // Draw the jar again in the new colours
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
        }
    }

    private static ItemStack shown(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        return key == null ? ItemStack.EMPTY : new ItemStack(Registry.ITEM.get(key));
    }

    /**
     * Block tint for the liquid in the jar. Tint index 1 is the upper layer, 2 the
     * lower one; everything else stays untinted.
     */
    public static int liquidTint(@Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int tintIndex) {
        if (tintIndex != 1 && tintIndex != 2) return -1;
        BlockEntity found = level != null && pos != null ? level.getBlockEntity(pos) : null;
        MixerBlockEntityBase mixer = found instanceof MixerBlockEntityBase ? (MixerBlockEntityBase) found : null;
        int color = tintIndex == 1
                ? (mixer != null ? mixer.getLiquidTop()    : ShakeColors.DEFAULT_TOP)
                : (mixer != null ? mixer.getLiquidBottom() : ShakeColors.DEFAULT_BOTTOM);
        return 0xFF000000 | color;
    }

    @Override public int  getContainerSize()           { return items.size(); }
    @Override public boolean isEmpty()                 { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot)       { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack r = ContainerHelper.removeItem(items, slot, count);
        if (!r.isEmpty()) { stateDirty = true; setChanged(); }
        return r;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) {
        // The result is fixed when mixing starts, so a swapped ingredient must restart it
        if (pendingShakeTag != null && slot != SLOT_OUTPUT && items.get(slot).getItem() != stack.getItem()) {
            pendingShakeTag = null;
            progress = 0;
        }
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        stateDirty = true; setChanged();
    }
    @Override public boolean stillValid(Player player) {
        if (level == null || level.getBlockEntity(worldPosition) != this) return false;
        return player.distanceToSqr(worldPosition.getX()+0.5, worldPosition.getY()+0.5, worldPosition.getZ()+0.5) <= 64.0;
    }
    // ── Hoppers and pipes ──────────────────────────────────────────────────

    @Override public int[] getSlotsForFace(Direction side) { return ALL_SLOTS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }
    /** Only finished shakes leave the Mixer; cup and apples stay until they are mixed. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == SLOT_OUTPUT;
    }

    @Override public void clearContent() { items.clear(); stateDirty = true; setChanged(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_CUP) {
            return stack.getItem() instanceof CupItem && items.get(SLOT_CUP).isEmpty()
                && items.get(SLOT_OUTPUT).isEmpty() && pendingShakeTag == null;
        }
        if (slot == SLOT_ING1) {
            if (!hasCup() || !MixerRecipes.getContribution(stack).isPresent()) return false;
            ItemStack ing2 = items.get(SLOT_ING2);
            return ing2.isEmpty() || (ing2.getItem() != stack.getItem() && !MixerRecipes.areIncompatible(stack, ing2));
        }
        if (slot == SLOT_ING2) {
            if (!hasCup() || !MixerRecipes.getContribution(stack).isPresent()) return false;
            ItemStack ing1 = items.get(SLOT_ING1);
            return ing1.isEmpty() || (ing1.getItem() != stack.getItem() && !MixerRecipes.areIncompatible(stack, ing1));
        }
        return false;
    }

    @Override public CompoundTag save(CompoundTag tag) {
        super.save(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("Progress", progress);
        if (pendingShakeTag != null) tag.put("PendingShake", pendingShakeTag.copy());
        return tag;
    }
    @Override public void load(BlockState state, CompoundTag tag) {
        super.load(state, tag);
        ContainerHelper.loadAllItems(tag, items);
        progress = tag.getInt("Progress");
        pendingShakeTag = tag.contains("PendingShake", 10)
                ? tag.getCompound("PendingShake").copy() : null;
        if (tag.contains(ShakeColors.TOP)) {
            readLook(tag);
        } else {
            CompoundTag shake = items.get(SLOT_OUTPUT).getTag();
            liquidTop    = ShakeColors.top(shake);
            liquidBottom = ShakeColors.bottom(shake);
        }
    }

    // ── Client sync: what can be seen in the jar ───────────────────────────

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.merge(look());
        tag.putInt("Progress", progress);
        // In 1.16 liest BlockEntity.load die Position aus dem Tag; ohne x/y/z springt die Block-Entity auf 0/0/0
        tag.putInt("x", worldPosition.getX());
        tag.putInt("y", worldPosition.getY());
        tag.putInt("z", worldPosition.getZ());
        return tag;
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return new ClientboundBlockEntityDataPacket(getBlockPos(), 0, getUpdateTag());
    }
}
