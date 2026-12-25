package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.DragonChargesCache;
import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.ShakeBook;
import de.maxi.ultimate_apple_mod.block.PuddleBlock;
import de.maxi.ultimate_apple_mod.RewindPositionCache;
import de.maxi.ultimate_apple_mod.util.EffectText;
import de.maxi.ultimate_apple_mod.util.Give;
import de.maxi.ultimate_apple_mod.util.NbtCompat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

/**
 * Result of mixing two apple items in the Mixer.
 * Effects and special flags are stored in NBT and applied when drunk.
 * After drinking, an empty Cup is returned to the player's inventory.
 */
public class ShakeItem extends Item {

    /** @param cup what stays in the fuel slot after a coal shake has burnt in a furnace */
    public ShakeItem(Identifier id, Item cup) {
        super(new AppleProperties(id)
            .drink(new AppleFood()
                .nutrition(4)
                .saturationModifier(0.5f)
                .alwaysEdible())
            .craftRemainder(cup)
            .stacksTo(1));   // shakes never stack — each has unique NBT
    }

    // ── Furnace fuel (coal-infused shake) ────────────────────────────────────

    /**
     * A shake made with a Coal Apple can be used as furnace fuel. 26.3 has no getBurnTime hook any more:
     * fuel is the item component cooking_fuel, set by {@link #syncFuel} from the tag (burn time: {@value CoalAppleItem#SHAKE_BURN_TIME}).
     */
    public static void syncFuel(ItemStack stack) {
        int burnTime = burnTimeOf(NbtCompat.getTag(stack));
        if (burnTime > 0) {
            if (!stack.has(DataComponents.COOKING_FUEL)) stack.set(DataComponents.COOKING_FUEL, CoalAppleItem.fuel(burnTime));
        } else if (stack.has(DataComponents.COOKING_FUEL)) {
            stack.remove(DataComponents.COOKING_FUEL);
        }
    }

    /** Burn time in ticks stored in a shake's tag, 0 when the shake is no fuel. */
    public static int burnTimeOf(@Nullable CompoundTag tag) {
        if (tag == null || !tag.getBooleanOr("isCoalFuel", false)) return 0;
        // coalFuelBurnTime is set by the Mixer (longer when mixed with Longevity Apple)
        int burnTime = tag.getIntOr("coalFuelBurnTime", CoalAppleItem.SHAKE_BURN_TIME);
        // Shakes brewed before the limit existed may still carry a higher value
        return Math.min(burnTime, CoalAppleItem.MAX_BURN_TIME);
    }

    // ── Throw (bomb shake) ───────────────────────────────────────────────────

    /**
     * If the shake has {@code isBomb=true}, throw it as a ShakeBombEntity
     * instead of drinking it. Returns the empty cup as the replacement item.
     */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CompoundTag tag = NbtCompat.getTag(stack);

        if (tag != null && tag.getBooleanOr("isBomb", false)) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SNOWBALL_THROW, SoundSource.NEUTRAL,
                0.5f, 0.4f / (level.getRandom().nextFloat() * 0.4f + 0.8f));

            if (!level.isClientSide()) {
                ShakeBombEntity bomb = new ShakeBombEntity(player, level, stack.copy());
                bomb.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 1.5f, 1.0f);
                level.addFreshEntity(bomb);
            }

            // Consuming the shake always leaves a cup in hand (like drinking does)
            if (player.getAbilities().instabuild) {
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.SUCCESS.heldItemTransformedTo(
                new ItemStack(ModRegistries.CUP_ITEM.get()));
        }

        // Not a bomb — drink normally
        return super.use(level, player, hand);
    }

    // ── Shake Book ──────────────────────────────────────────────────────────

    /** Writes the shake down for the Shake Book, no matter how the player got it. */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        if (!stack.has(DataComponents.COOKING_FUEL)) syncFuel(stack); // shakes from older versions
        if (entity instanceof ServerPlayer player && level.getGameTime() % 10 == 0) {
            ShakeBook.discover(player, NbtCompat.getTag(stack));
        }
    }

    // ── Consumption ─────────────────────────────────────────────────────────

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        // Save NBT before super() decrements / empties the stack
        CompoundTag savedTag = NbtCompat.getTag(stack);
        if (savedTag != null) savedTag = savedTag.copy();

        // Super handles: hunger/saturation restore, eat sound, stack decrement
        ItemStack result = super.finishUsingItem(stack, level, entity);

        // Apply the shake's custom effects on the server
        if (!level.isClientSide() && entity instanceof ServerPlayer player) {
            applyShakeEffects(savedTag, player, level);
            if (savedTag != null && savedTag.getBooleanOr("appleCore", false)) {
                // The cup comes into the hand below, so the core must not go there
                if (result.isEmpty()) player.setItemInHand(player.getUsedItemHand(), new ItemStack(ModRegistries.CUP_ITEM.get()));
                Give.orDrop(player, AppleCoreItem.empty());
            }
        }

        // Creative players don't consume the shake — keep it instead of
        // swapping in a cup (which would silently destroy the shake)
        if (entity instanceof Player p && p.getAbilities().instabuild) {
            return result;
        }

        // Return an empty cup so it stays in the player's hand / inventory
        return new ItemStack(ModRegistries.CUP_ITEM.get());
    }

    private void applyShakeEffects(@Nullable CompoundTag tag, ServerPlayer player, Level level) {
        if (tag == null) return;

        PuddleBlock.spill(player, tag);

        // Cleanse: remove all active effects first (Honey Apple behaviour)
        if (tag.getBooleanOr("clearsEffects", false)) {
            player.removeAllEffects();
        }

        // Regular mob effects
        ListTag effectsList = tag.getListOrEmpty("effects");
        for (int i = 0; i < effectsList.size(); i++) {
            CompoundTag et = effectsList.getCompoundOrEmpty(i);
            Identifier id = Identifier.tryParse(et.getStringOr("id", ""));
            if (id == null) continue;
            Holder<MobEffect> effectHolder = BuiltInRegistries.MOB_EFFECT.get(id).orElse(null);
            if (effectHolder != null) {
                player.addEffect(new MobEffectInstance(
                    effectHolder, et.getIntOr("duration", 0), et.getIntOr("amplifier", 0)));
            }
        }

        // Dragon breath charges
        int dragonCharges = tag.getIntOr("dragonCharges", 0);
        if (dragonCharges > 0) {
            DragonChargesCache.addCharges(player.getUUID(), dragonCharges);
            player.sendOverlayMessage(
                Component.translatable("message.ultimate_apple_mod.dragon_charges_added", dragonCharges));
        }

        // Lifesteal effect (60 s)
        if (tag.getBooleanOr("lifesteal", false)) {
            player.addEffect(new MobEffectInstance(
                ModRegistries.LIFESTEAL.get(), 20 * 60, 0));
        }

        // Wither curse — applies Wither II to nearby hostile mobs (like the Wither Apple)
        if (tag.getBooleanOr("witherCurse", false)) {
            AABB area = player.getBoundingBox().inflate(8.0);
            List<LivingEntity> mobs = level.getEntitiesOfClass(
                LivingEntity.class, area, e -> e != player && e instanceof Enemy);
            for (LivingEntity mob : mobs) {
                mob.addEffect(new MobEffectInstance(MobEffects.WITHER, 20 * 60, 1));
            }
            if (!mobs.isEmpty()) {
                player.sendOverlayMessage(
                    Component.translatable("message.ultimate_apple_mod.wither_curse_applied"));
            }
        }

        // Void launch — same upward burst as eating the Void Apple directly
        if (tag.getBooleanOr("voidLaunch", false)) {
            Vec3 motion = player.getDeltaMovement();
            boolean falling = VoidAppleItem.isFalling(player);
            if (falling) {
                player.setDeltaMovement(motion.x * 0.2, 3.9, motion.z * 0.2);
            } else {
                player.setDeltaMovement(motion.x, 2.5, motion.z);
            }
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 15, 0));
            player.connection.send(new ClientboundSetEntityMotionPacket(
                player.getId(), player.getDeltaMovement()));
        }

        // Rewind: teleport back 10 seconds in position history
        if (tag.getBooleanOr("rewindEffect", false)) {
            Vec3 oldPos = RewindPositionCache.getPositionTenSecondsAgo(player);
            if (oldPos != null) {
                player.teleportTo(oldPos.x, oldPos.y, oldPos.z);
                // Forget the fall that happened before the rewind
                player.resetFallDistance();
                player.setDeltaMovement(player.getDeltaMovement().x, 0,
                    player.getDeltaMovement().z);
                player.sendOverlayMessage(
                    Component.translatable("message.ultimate_apple_mod.rewind"));
            } else {
                player.sendOverlayMessage(
                    Component.translatable("message.ultimate_apple_mod.rewind_no_history"));
            }
        }

        // Orchard spawn: plant trees at the player's current location
        if (tag.getBooleanOr("orchardSpawn", false)) {
            if (level instanceof ServerLevel serverLevel) {
                OrchardCallerItem.plantTrees(
                    serverLevel, player.blockPosition(), serverLevel.getRandom(), 6);
            }
        }

        // Ender teleport: look-direction teleport (range from NBT, default 256; 512 with Longevity)
        // + 0.3 % chance of an Endermite spawning at the new position (mixing dilutes the effect)
        if (tag.getBooleanOr("enderTeleport", false)) {
            int range = tag.getIntOr("enderTeleportRange", 256);
            ShakeBombEntity.performEnderTeleport(player, range);
            if (level instanceof net.minecraft.server.level.ServerLevel serverLevel
                    && level.getRandom().nextFloat() < 0.003f) {
                Endermite endermite = new Endermite(EntityTypes.ENDERMITE, serverLevel);
                endermite.snapTo(player.getX(), player.getY(), player.getZ(),
                    level.getRandom().nextFloat() * 360.0f, 0.0f);
                serverLevel.addFreshEntity(endermite);
            }
        }
    }

    // ── Tooltip ─────────────────────────────────────────────────────────────

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> components, TooltipFlag flag) {
        CompoundTag tag = NbtCompat.getTag(stack);
        if (tag == null || tag.isEmpty()) {
            components.accept(Component.translatable("tooltip.ultimate_apple_mod.shake.no_effects")
                .withStyle(ChatFormatting.GRAY));
            return;
        }

        ShakeBook.names(tag).ifPresent(names -> components.accept(names.withStyle(ChatFormatting.GRAY)));

        ListTag effectsList = tag.getListOrEmpty("effects");
        if (!effectsList.isEmpty()) {
            components.accept(Component.translatable("tooltip.ultimate_apple_mod.shake.effects")
                .withStyle(ChatFormatting.GOLD));
            for (int i = 0; i < effectsList.size(); i++) {
                CompoundTag et = effectsList.getCompoundOrEmpty(i);
                Identifier id = Identifier.tryParse(et.getStringOr("id", ""));
                if (id == null) continue;
                MobEffect effect = BuiltInRegistries.MOB_EFFECT.getValue(id);
                if (effect == null) continue;

                int amp = et.getIntOr("amplifier", 0);
                int dur = et.getIntOr("duration", 0);
                components.accept(EffectText.line(effect, amp, dur));
            }
        }

        int dragonCharges = tag.getIntOr("dragonCharges", 0);
        if (dragonCharges > 0)                components.accept(line(ChatFormatting.GOLD, "", "dragon_charges", dragonCharges));
        if (tag.getBooleanOr("lifesteal", false)) {
            components.accept(EffectText.line(ModRegistries.LIFESTEAL.get().value(), 0, 20 * 60));
        }
        if (tag.getBooleanOr("witherCurse", false))    components.accept(line(ChatFormatting.DARK_PURPLE, "", "wither_curse"));
        if (tag.getBooleanOr("clearsEffects", false))  components.accept(line(ChatFormatting.AQUA, "", "clears_effects"));
        if (tag.getBooleanOr("voidLaunch", false))     components.accept(line(ChatFormatting.BLUE, "⬆ ", "void_launch"));
        if (tag.getBooleanOr("rewindEffect", false))   components.accept(line(ChatFormatting.AQUA, "⏪ ", "rewind"));
        if (tag.getBooleanOr("orchardSpawn", false))   components.accept(line(ChatFormatting.DARK_GREEN, "🌳 ", "orchard"));
        if (tag.getBooleanOr("enderTeleport", false))  components.accept(line(ChatFormatting.DARK_PURPLE, "⚡ ", "ender_teleport"));
        if (tag.getBooleanOr("isCoalFuel", false)) {
            int items = burnTimeOf(tag) / 200; // furnace: 200 ticks per item
            components.accept(line(ChatFormatting.GOLD, "🔥 ", "fuel", items));
        }
        if (tag.getBooleanOr("appleCore", false)) components.accept(line(ChatFormatting.GOLD, "", "apple_core"));
        if (tag.getBooleanOr("isTntExplosion", false)) components.accept(line(ChatFormatting.RED, "💥 ", "tnt"));
        if (tag.getBooleanOr("isBomb", false)) {
            components.accept(line(ChatFormatting.RED, "⚠ ", "throw"));
            components.accept(line(ChatFormatting.GRAY, "", "impact"));
        } else {
            components.accept(line(ChatFormatting.DARK_GRAY, "", "bonus"));
        }
    }

    private static Component line(ChatFormatting color, String icon, String key, Object... args) {
        return Component.literal(icon).withStyle(color)
            .append(Component.translatable("tooltip.ultimate_apple_mod.shake." + key, args));
    }
}
