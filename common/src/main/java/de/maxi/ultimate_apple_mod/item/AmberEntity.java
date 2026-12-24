package de.maxi.ultimate_apple_mod.item;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import de.maxi.ultimate_apple_mod.util.Give;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.InteractionResult;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.EntityType;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.MoverType;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.level.Level;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.phys.AABB;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import org.jetbrains.annotations.Nullable;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import com.mojang.math.Vector3f;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import java.util.ArrayList;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import java.util.Iterator;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import java.util.List;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import java.util.UUID;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import java.util.stream.Stream;

/**
 * The stone that holds the inventory of a dead player, see {@link de.maxi.ultimate_apple_mod.Amber}.
 * It never moves and nothing can destroy it. Only its owner can open it. After half an hour of
 * world time it breaks and everything falls out, also with /kill.
 */
public class AmberEntity extends Entity {

    /** One stack and where it was in the inventory. */
    public record Kept(int slot, ItemStack stack) {}

    /** For things that were not in a slot of the inventory. */
    public static final int NO_SLOT = -1;

    public static final int LIFETIME = 20 * 60 * 30;
    /** Height of the beam in blocks. */
    public static final int BEAM = 128;
    private static final double VIEW_DISTANCE = 256;

    /** Some of the things inside, only for the renderer. */
    private static final List<EntityDataAccessor<ItemStack>> SHOWN = Stream.generate(() ->
        SynchedEntityData.defineId(AmberEntity.class, EntityDataSerializers.ITEM_STACK)).limit(5).toList();

    private final List<Kept> things = new ArrayList<>();
    @Nullable private UUID owner;
    private String ownerName = "";
    private long until;

    public AmberEntity(EntityType<? extends AmberEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public AmberEntity(ServerPlayer owner, Vec3 place, List<Kept> things) {
        this(ModRegistries.AMBER_ENTITY.get(), owner.level);
        this.owner = owner.getUUID();
        this.ownerName = owner.getGameProfile().getName();
        this.until = owner.level.getGameTime() + LIFETIME;
        this.things.addAll(things);
        setPos(place);
        setYRot(random.nextFloat() * 360);
        showThings();
    }

    @Override
    protected void defineSynchedData() {
        for (EntityDataAccessor<ItemStack> shown : SHOWN) entityData.define(shown, ItemStack.EMPTY);
    }

    // ── What is inside ─────────────────────────────────────────────────────

    /** The things for the renderer, on both sides. */
    public List<ItemStack> shownThings() {
        return SHOWN.stream().map(entityData::get).filter(stack -> !stack.isEmpty()).toList();
    }

    /** Different kinds, the hotbar first. */
    private void showThings() {
        List<ItemStack> kinds = new ArrayList<>();
        for (Kept kept : things) {
            if (kinds.size() < SHOWN.size() && kinds.stream().noneMatch(kind -> kind.is(kept.stack.getItem()))) {
                ItemStack one = kept.stack.copy();
                one.setCount(1);
                kinds.add(one);
            }
        }
        for (int i = 0; i < SHOWN.size(); i++) {
            entityData.set(SHOWN.get(i), i < kinds.size() ? kinds.get(i) : ItemStack.EMPTY);
        }
    }

    // ── Opening ────────────────────────────────────────────────────────────

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        // Always "success", so the item in the hand is not used as well
        if (this.level.isClientSide || hand != InteractionHand.MAIN_HAND) return InteractionResult.sidedSuccess(this.level.isClientSide);
        open(player);
        return InteractionResult.CONSUME;
    }

    /** A hit opens it as well. */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (!this.level.isClientSide && attacker instanceof Player player) open(player);
        return true;
    }

    private void open(Player player) {
        // A dead player can still click until the respawn, the things would be gone
        if (isRemoved() || !player.isAlive()) return;
        if (!player.getUUID().equals(owner)) {
            player.displayClientMessage(
                new TranslatableComponent("message.ultimate_apple_mod.amber_not_yours", ownerName), true);
            return;
        }
        giveBack(player);
        if (things.isEmpty()) {
            breakEffects();
            discard();
        } else {
            showThings();
            this.level.playSound(null, blockPosition(), SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 1, 0.7f);
            player.displayClientMessage(new TranslatableComponent("message.ultimate_apple_mod.amber_full"), true);
        }
    }

    /** First everything whose old slot is free, armour included, then the rest wherever there is space. */
    private void giveBack(Player player) {
        Inventory inventory = player.getInventory();
        for (Iterator<Kept> all = things.iterator(); all.hasNext(); ) {
            Kept kept = all.next();
            if (kept.slot >= 0 && kept.slot < inventory.getContainerSize() && inventory.getItem(kept.slot).isEmpty()) {
                all.remove();
                inventory.setItem(kept.slot, kept.stack);
            }
        }
        for (Kept kept : things) Give.insert(player, kept.stack);
        things.removeIf(kept -> kept.stack.isEmpty());
    }

    // ── Breaking ───────────────────────────────────────────────────────────

    private void shatter() {
        if (isRemoved()) return;
        for (Kept kept : things) {
            ItemEntity item = new ItemEntity(this.level, getX(), getY() + 0.4, getZ(), kept.stack.copy());
            item.setDefaultPickUpDelay();
            // Someone poured lava over the amber
            if (!this.level.getFluidState(blockPosition()).isEmpty()) item.setInvulnerable(true);
            this.level.addFreshEntity(item);
        }
        things.clear();
        breakEffects();
        discard();
    }

    private void breakEffects() {
        if (!(this.level instanceof ServerLevel level)) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ORANGE_STAINED_GLASS.defaultBlockState()),
            getX(), getY() + 0.7, getZ(), 60, 0.25, 0.4, 0.25, 0.1);
        level.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1, 0.7f);
    }

    /** /kill opens it, so nothing gets lost. */
    @Override
    public void kill() {
        if (!this.level.isClientSide) shatter();
    }

    // ── Standing still ─────────────────────────────────────────────────────

    /** Without the vanilla tick there is no fire, no portal, no current and no void. */
    @Override
    public void tick() {
        if (this.level.isClientSide) {
            sparkle();
        } else if (this.level.getGameTime() >= until) {
            shatter();
        }
    }

    private void sparkle() {
        if (random.nextInt(12) != 0) return;
        this.level.addParticle(new DustParticleOptions(new Vector3f(1, 0.72f, 0.2f), 0.6f),
            getX() + random.nextGaussian() * 0.35, getY() + 0.3 + random.nextDouble(), getZ() + random.nextGaussian() * 0.35, 0, 0.03, 0);
    }

    @Override public void move(MoverType type, Vec3 way) {}
    @Override public PushReaction getPistonPushReaction() { return PushReaction.IGNORE; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override protected void outOfWorld() {}
    @Override public boolean canChangeDimensions() { return false; }
    @Override protected boolean canRide(Entity vehicle) { return false; }

    // ── Cannot be hurt ─────────────────────────────────────────────────────

    /** For the clicks. */
    @Override public boolean isPickable() { return true; }
    // Before 1.19 there is no canBeHitByProjectile, AmberArrowMixin does that
    @Override public Packet<?> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
    @Override public boolean isInvulnerableTo(DamageSource source) { return true; }
    @Override public boolean hurt(DamageSource source, float amount) { return false; }
    @Override public boolean ignoreExplosion() { return true; }

    // ── Visible from far away ──────────────────────────────────────────────

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < VIEW_DISTANCE * VIEW_DISTANCE;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().expandTowards(0, BEAM, 0);
    }

    // ── Saving ─────────────────────────────────────────────────────────────

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putString("OwnerName", ownerName);
        tag.putLong("Until", until);
        ListTag list = new ListTag();
        for (Kept kept : things) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("Slot", kept.slot);
            entry.put("Item", kept.stack.save(new CompoundTag()));
            list.add(entry);
        }
        tag.put("Things", list);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        until = tag.getLong("Until");
        things.clear();
        ListTag list = tag.getList("Things", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ItemStack stack = ItemStack.of(entry.getCompound("Item"));
            if (!stack.isEmpty()) things.add(new Kept(entry.getInt("Slot"), stack));
        }
        showThings();
    }
}
