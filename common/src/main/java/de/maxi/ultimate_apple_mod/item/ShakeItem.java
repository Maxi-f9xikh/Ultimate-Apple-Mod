package de.maxi.ultimate_apple_mod.item;

import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import de.maxi.ultimate_apple_mod.ModTab;
import de.maxi.ultimate_apple_mod.util.EffectText;
import de.maxi.ultimate_apple_mod.DragonChargesCache;
import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.ShakeBook;
import de.maxi.ultimate_apple_mod.block.PuddleBlock;
import de.maxi.ultimate_apple_mod.RewindPositionCache;
import de.maxi.ultimate_apple_mod.util.Give;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;
import java.util.List;

/**
 * Result of mixing two apple items in the Mixer.
 * Effects and special flags are stored in NBT and applied when drunk.
 * After drinking, an empty Cup is returned to the player's inventory.
 */
public class ShakeItem extends Item {

    /** @param cup what stays in the fuel slot after a coal shake has burnt in a furnace */
    public ShakeItem(Item cup) {
        super(new Item.Properties().tab(ModTab.TAB)
            .craftRemainder(cup)
            .food(new FoodProperties.Builder()
                .nutrition(4)
                .saturationMod(0.5f)
                .alwaysEat()
                .build())
            .stacksTo(1));   // shakes never stack — each has unique NBT
    }

    // ── Furnace fuel (coal-infused shake) ────────────────────────────────────

    /**
     * A shake made with a Coal Apple can be used as furnace fuel.
     * Burn time: {@value CoalAppleItem#SHAKE_BURN_TIME} ticks (100 items).
     * Note: Forge calls this hook via its own extension; the @Override annotation is omitted
     * because vanilla Item does not declare this method.
     */
    public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) {
        return burnTimeOf(stack.getTag());
    }

    /** Burn time in ticks stored in a shake's tag, 0 when the shake is no fuel. */
    public static int burnTimeOf(@Nullable CompoundTag tag) {
        if (tag == null || !tag.getBoolean("isCoalFuel")) return 0;
        // coalFuelBurnTime is set by the Mixer (longer when mixed with Longevity Apple)
        int burnTime = tag.contains("coalFuelBurnTime")
            ? tag.getInt("coalFuelBurnTime")
            : CoalAppleItem.SHAKE_BURN_TIME;
        // Shakes brewed before the limit existed may still carry a higher value
        return Math.min(burnTime, CoalAppleItem.MAX_BURN_TIME);
    }

    // ── Use animation ───────────────────────────────────────────────────────

    /** Shows the potion-drinking animation instead of the eating-bite animation. */
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    // ── Throw (bomb shake) ───────────────────────────────────────────────────

    /**
     * If the shake has {@code isBomb=true}, throw it as a ShakeBombEntity
     * instead of drinking it. Returns the empty cup as the replacement item.
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CompoundTag tag = stack.getTag();

        if (tag != null && tag.getBoolean("isBomb")) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SNOWBALL_THROW, SoundSource.NEUTRAL,
                0.5f, 0.4f / (level.getRandom().nextFloat() * 0.4f + 0.8f));

            if (!level.isClientSide()) {
                ShakeBombEntity bomb = new ShakeBombEntity(player, level, stack.copy());
                bomb.shootFromRotation(player, player.xRot, player.yRot, 0.0f, 1.5f, 1.0f);
                level.addFreshEntity(bomb);
            }

            // Consuming the shake always leaves a cup in hand (like drinking does)
            if (player.abilities.instabuild) {
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
            }
            return InteractionResultHolder.sidedSuccess(
                new ItemStack(ModRegistries.CUP_ITEM.get()), level.isClientSide());
        }

        // Not a bomb — drink normally
        return super.use(level, player, hand);
    }

    // ── Shake Book ──────────────────────────────────────────────────────────

    /** Writes the shake down for the Shake Book, no matter how the player got it. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean held) {
        if (entity instanceof ServerPlayer && (level.getGameTime() + slot) % 10 == 0) {
            ServerPlayer player = (ServerPlayer) entity;
            ShakeBook.discover(player, stack.getTag());
        }
    }

    // ── Consumption ─────────────────────────────────────────────────────────

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        // Save NBT before super() decrements / empties the stack
        CompoundTag savedTag = stack.hasTag() ? stack.getTag().copy() : null;

        // Super handles: hunger/saturation restore, eat sound, stack decrement
        ItemStack result = super.finishUsingItem(stack, level, entity);

        // Apply the shake's custom effects on the server
        if (!level.isClientSide && entity instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer) entity;
            applyShakeEffects(savedTag, player, level);
            if (savedTag != null && savedTag.getBoolean("appleCore")) {
                // The cup comes into the hand below, so the core must not go there
                if (result.isEmpty()) player.setItemInHand(player.getUsedItemHand(), new ItemStack(ModRegistries.CUP_ITEM.get()));
                Give.orDrop(player, AppleCoreItem.empty());
            }
        }

        // Creative players don't consume the shake — keep it instead of
        // swapping in a cup (which would silently destroy the shake)
        if (entity instanceof Player && ((Player) entity).abilities.instabuild) {
            return result;
        }

        // Return an empty cup so it stays in the player's hand / inventory
        return new ItemStack(ModRegistries.CUP_ITEM.get());
    }

    private void applyShakeEffects(@Nullable CompoundTag tag, ServerPlayer player, Level level) {
        if (tag == null) return;

        PuddleBlock.spill(player, tag);

        // Cleanse: remove all active effects first (Honey Apple behaviour)
        if (tag.getBoolean("clearsEffects")) {
            player.removeAllEffects();
        }

        // Regular mob effects
        ListTag effectsList = tag.getList("effects", 10);
        for (int i = 0; i < effectsList.size(); i++) {
            CompoundTag et = effectsList.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(et.getString("id"));
            if (id == null) continue;
            MobEffect effect = Registry.MOB_EFFECT.get(id);
            if (effect != null) {
                player.addEffect(new MobEffectInstance(
                    effect, et.getInt("duration"), et.getInt("amplifier")));
            }
        }

        // Dragon breath charges
        int dragonCharges = tag.getInt("dragonCharges");
        if (dragonCharges > 0) {
            DragonChargesCache.addCharges(player.getUUID(), dragonCharges);
            player.displayClientMessage(
                new TranslatableComponent("message.ultimate_apple_mod.dragon_charges_added", dragonCharges),
                true);
        }

        // Lifesteal effect (60 s)
        if (tag.getBoolean("lifesteal")) {
            player.addEffect(new MobEffectInstance(
                ModRegistries.LIFESTEAL.get(), 20 * 60, 0));
        }

        // Wither curse — applies Wither II to nearby hostile mobs (like the Wither Apple)
        if (tag.getBoolean("witherCurse")) {
            AABB area = player.getBoundingBox().inflate(8.0);
            List<LivingEntity> mobs = level.getEntitiesOfClass(
                LivingEntity.class, area, e -> e != player && e instanceof Enemy);
            for (LivingEntity mob : mobs) {
                mob.addEffect(new MobEffectInstance(MobEffects.WITHER, 20 * 60, 1));
            }
            if (!mobs.isEmpty()) {
                player.displayClientMessage(
                    new TranslatableComponent("message.ultimate_apple_mod.wither_curse_applied"),
                    true);
            }
        }

        // Void launch — same upward burst as eating the Void Apple directly
        if (tag.getBoolean("voidLaunch")) {
            Vec3 motion = player.getDeltaMovement();
            boolean falling = VoidAppleItem.isFalling(player);
            if (falling) {
                player.setDeltaMovement(motion.x * 0.2, 6.5, motion.z * 0.2);
            } else {
                player.setDeltaMovement(motion.x, 2.5, motion.z);
            }
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 15, 0));
            player.connection.send(new ClientboundSetEntityMotionPacket(
                player.getId(), player.getDeltaMovement()));
        }

        // Rewind: teleport back 10 seconds in position history
        if (tag.getBoolean("rewindEffect")) {
            Vec3 oldPos = RewindPositionCache.getPositionTenSecondsAgo(player);
            if (oldPos != null) {
                player.teleportTo(oldPos.x, oldPos.y, oldPos.z);
                // Forget the fall that happened before the rewind
                player.fallDistance = 0;
                player.setDeltaMovement(player.getDeltaMovement().x, 0,
                    player.getDeltaMovement().z);
                player.displayClientMessage(
                    new TranslatableComponent("message.ultimate_apple_mod.rewind"), true);
            } else {
                player.displayClientMessage(
                    new TranslatableComponent("message.ultimate_apple_mod.rewind_no_history"), true);
            }
        }

        // Orchard spawn: plant trees at the player's current location
        if (tag.getBoolean("orchardSpawn")) {
            if (level instanceof ServerLevel) {
                ServerLevel serverLevel = (ServerLevel) level;
                OrchardCallerItem.plantTrees(
                    serverLevel, player.blockPosition(), serverLevel.getRandom(), 6);
            }
        }

        // Ender teleport: look-direction teleport (range from NBT, default 256; 512 with Longevity)
        // + 0.3 % chance of an Endermite spawning at the new position (mixing dilutes the effect)
        if (tag.getBoolean("enderTeleport")) {
            int range = tag.contains("enderTeleportRange") ? tag.getInt("enderTeleportRange") : 256;
            ShakeBombEntity.performEnderTeleport(player, range);
            if (level instanceof net.minecraft.server.level.ServerLevel
                    && level.getRandom().nextFloat() < 0.003f) {
                net.minecraft.server.level.ServerLevel serverLevel = (net.minecraft.server.level.ServerLevel) level;
                Endermite endermite = new Endermite(EntityType.ENDERMITE, serverLevel);
                endermite.moveTo(player.getX(), player.getY(), player.getZ(),
                    level.getRandom().nextFloat() * 360.0f, 0.0f);
                serverLevel.addFreshEntity(endermite);
            }
        }
    }

    // ── Tooltip ─────────────────────────────────────────────────────────────

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> components, TooltipFlag flag) {
        CompoundTag tag = stack.getTag();
        if (tag == null || tag.isEmpty()) {
            components.add(new TranslatableComponent("tooltip.ultimate_apple_mod.shake.no_effects")
                .withStyle(ChatFormatting.GRAY));
            return;
        }

        ShakeBook.names(tag).ifPresent(names -> components.add(names.withStyle(ChatFormatting.GRAY)));

        ListTag effectsList = tag.getList("effects", 10);
        if (!effectsList.isEmpty()) {
            components.add(new TranslatableComponent("tooltip.ultimate_apple_mod.shake.effects")
                .withStyle(ChatFormatting.GOLD));
            for (int i = 0; i < effectsList.size(); i++) {
                CompoundTag et = effectsList.getCompound(i);
                ResourceLocation id = ResourceLocation.tryParse(et.getString("id"));
                if (id == null) continue;
                MobEffect effect = Registry.MOB_EFFECT.get(id);
                if (effect == null) continue;

                int amp = et.getInt("amplifier");
                int dur = et.getInt("duration");
                components.add(EffectText.line(effect, amp, dur));
            }
        }

        int dragonCharges = tag.getInt("dragonCharges");
        if (dragonCharges > 0)                components.add(line(ChatFormatting.GOLD, "", "dragon_charges", dragonCharges));
        if (tag.getBoolean("lifesteal")) {
            components.add(EffectText.line(ModRegistries.LIFESTEAL.get(), 0, 20 * 60));
        }
        if (tag.getBoolean("witherCurse"))    components.add(line(ChatFormatting.DARK_PURPLE, "", "wither_curse"));
        if (tag.getBoolean("clearsEffects"))  components.add(line(ChatFormatting.AQUA, "", "clears_effects"));
        if (tag.getBoolean("voidLaunch"))     components.add(line(ChatFormatting.BLUE, "⬆ ", "void_launch"));
        if (tag.getBoolean("rewindEffect"))   components.add(line(ChatFormatting.AQUA, "⏪ ", "rewind"));
        if (tag.getBoolean("orchardSpawn"))   components.add(line(ChatFormatting.DARK_GREEN, "🌳 ", "orchard"));
        if (tag.getBoolean("enderTeleport"))  components.add(line(ChatFormatting.DARK_PURPLE, "⚡ ", "ender_teleport"));
        if (tag.getBoolean("isCoalFuel")) {
            int items = burnTimeOf(tag) / 200; // furnace: 200 ticks per item
            components.add(line(ChatFormatting.GOLD, "🔥 ", "fuel", items));
        }
        if (tag.getBoolean("appleCore"))      components.add(line(ChatFormatting.GOLD, "", "apple_core"));
        if (tag.getBoolean("isTntExplosion")) components.add(line(ChatFormatting.RED, "💥 ", "tnt"));
        if (tag.getBoolean("isBomb")) {
            components.add(line(ChatFormatting.RED, "⚠ ", "throw"));
            components.add(line(ChatFormatting.GRAY, "", "impact"));
        } else {
            components.add(line(ChatFormatting.DARK_GRAY, "", "bonus"));
        }
    }

    private static Component line(ChatFormatting color, String icon, String key, Object... args) {
        return new TextComponent(icon).withStyle(color)
            .append(new TranslatableComponent("tooltip.ultimate_apple_mod.shake." + key, args));
    }
}
