package de.maxi.ultimate_apple_mod.block;

import com.mojang.serialization.Codec;
import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.item.ShakeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Colour and effects of a puddle, and who is standing in it. */
public class PuddleBlockEntity extends BlockEntity {

    private static final int EFFECT_TICKS = 20 * 5;
    private static final int LIFETIME     = 20 * 60;
    private static final AABB LIQUID = new AABB(0.15, 0, 0.15, 0.85, 0.1, 0.85);

    private static final Codec<List<CompoundTag>> EFFECT_LIST = CompoundTag.CODEC.listOf();

    private int color = ShakeColors.DEFAULT_TOP;
    private ListTag effects = new ListTag();
    private long driesAt = Long.MAX_VALUE;

    /** It works again only after somebody has left it, so the drinker has to come back for it. */
    private Set<UUID> inside = new HashSet<>();

    public PuddleBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.PUDDLE_BLOCK_ENTITY.get(), pos, state);
    }

    static boolean isRainbow(String ingredient) {
        return ShakeColors.isRainbow(colorOf(ingredient));
    }

    private static int colorOf(String ingredient) {
        Integer color = ShakeColors.of(stack(ingredient));
        return color == null ? ShakeColors.DEFAULT_TOP : color;
    }

    private static ItemStack stack(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        return key == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(key));
    }

    void fill(CompoundTag shake, String other, Entity drinker) {
        color   = ShakeColors.plain(colorOf(other));
        effects = effectsOf(shake, other);
        driesAt = drinker.level().getGameTime() + LIFETIME;
        inside.add(drinker.getUUID());
        setChanged();
        drinker.level().sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    /** The effects of the shake without those of the banana, unless there are no others. */
    private static ListTag effectsOf(CompoundTag shake, String other) {
        Set<String> banana = ids(new ItemStack(ModRegistries.BANANA.get()));
        banana.removeAll(ids(stack(other)));
        ListTag all = shake.getListOrEmpty("effects");
        ListTag result = new ListTag();
        for (int i = 0; i < all.size(); i++) {
            if (!banana.contains(all.getCompoundOrEmpty(i).getStringOr("id", ""))) result.add(all.getCompoundOrEmpty(i).copy());
        }
        return result.isEmpty() ? all.copy() : result;
    }

    private static Set<String> ids(ItemStack ingredient) {
        return MixerRecipes.getContribution(ingredient).map(MixerRecipes.ShakeContribution::effects).orElse(List.of())
            .stream().map(effect -> effect.id().toString()).collect(Collectors.toCollection(HashSet::new));
    }

    // ── Walking through ──────────────────────────────────────────────────────

    void tick(Level level, BlockPos pos, BlockState state) {
        if (level.getGameTime() >= driesAt) {
            level.removeBlock(pos, false);
            return;
        }
        Set<UUID> now = new HashSet<>();
        int uses = state.getValue(PuddleBlock.USES);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, LIQUID.move(pos),
                entity -> !entity.isSpectator() && entity.isAffectedByPotions())) {
            now.add(entity.getUUID());
            if (uses > 0 && !inside.contains(entity.getUUID()) && apply(entity)) {
                uses--;
                splash((ServerLevel) level, pos);
            }
        }
        inside = now;
        if (uses == 0) level.removeBlock(pos, false);
        else if (uses != state.getValue(PuddleBlock.USES)) level.setBlock(pos, state.setValue(PuddleBlock.USES, uses), 3);
    }

    /** False if the entity already had everything for longer; that does not use the puddle up. */
    private boolean apply(LivingEntity entity) {
        boolean changed = false;
        for (int i = 0; i < effects.size(); i++) {
            CompoundTag effect = effects.getCompoundOrEmpty(i);
            ResourceLocation id = ResourceLocation.tryParse(effect.getStringOr("id", ""));
            var type = id == null ? null : BuiltInRegistries.MOB_EFFECT.get(id).orElse(null);
            if (type != null) {
                changed |= entity.addEffect(new MobEffectInstance(type, EFFECT_TICKS, effect.getIntOr("amplifier", 0)));
            }
        }
        return changed;
    }

    private static void splash(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, 12, 0.25, 0, 0.25, 0.1);
        level.playSound(null, pos, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.7f, 1.4f);
    }

    // ── Colour ───────────────────────────────────────────────────────────────

    /** Block tint: 0 is the liquid, everything else stays as it is. */
    public static int tint(@Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int tintIndex) {
        if (tintIndex != 0) return -1;
        return 0xFF000000 | (level != null && pos != null && level.getBlockEntity(pos) instanceof PuddleBlockEntity puddle
            ? puddle.color : ShakeColors.DEFAULT_TOP);
    }

    // ── Saving and sending ───────────────────────────────────────────────────

    @Override
    public void saveAdditional(ValueOutput tag) {
        super.saveAdditional(tag);
        tag.putInt("Color", color);
        tag.store("Effects", EFFECT_LIST, effects.stream().map(CompoundTag.class::cast).toList());
        tag.putLong("DriesAt", driesAt);
    }

    @Override
    public void loadAdditional(ValueInput tag) {
        super.loadAdditional(tag);
        color = tag.getIntOr("Color", 0);
        effects = new ListTag();
        tag.read("Effects", EFFECT_LIST).ifPresent(effects::addAll);
        driesAt = tag.getLongOr("DriesAt", 0);
        // Draw it again in its colour
        if (level != null && level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putInt("Color", color);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
