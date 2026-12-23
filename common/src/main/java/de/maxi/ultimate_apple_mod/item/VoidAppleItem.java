package de.maxi.ultimate_apple_mod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * Void Apple — emergency aerial rescue.
 *
 * While falling: massive upward velocity burst (~55+ blocks) + 25 s Slow Falling.
 * While on ground: moderate kick + 8 s Slow Falling for intentional cliff-diving.
 *
 * No per-tick glide handler — Slow Falling handles the descent naturally.
 */
public class VoidAppleItem extends Item {

    public VoidAppleItem(ResourceLocation id) {
        super(new AppleProperties(id)
            .food(new AppleFood()
                .nutrition(2)
                .saturationModifier(0.2f)
                .alwaysEdible())
            .stacksTo(64));
    }

    /**
     * True while the entity is falling through the air.
     *
     * The server keeps a downward velocity of about -0.08 even for an entity that
     * stands still, so the vertical speed alone would report everybody as falling.
     */
    static boolean isFalling(LivingEntity entity) {
        return !entity.onGround() && entity.getDeltaMovement().y < -0.05;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);

        if (!level.isClientSide() && entity instanceof ServerPlayer player) {
            Vec3 motion = player.getDeltaMovement();
            boolean falling = isFalling(player);

            if (falling) {
                // Emergency rescue: ~60 blocks upward, horizontal dampened. Any faster and
                // Slow Falling ends before the player is back on the ground.
                player.setDeltaMovement(motion.x * 0.2, 3.9, motion.z * 0.2);
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 25, 0));
                player.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 10, 1));
            } else {
                // Intentional ground launch
                player.setDeltaMovement(motion.x, 2.5, motion.z);
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 8, 0));
            }

            // Force-sync velocity to client immediately
            player.connection.send(
                new ClientboundSetEntityMotionPacket(player.getId(), player.getDeltaMovement()));
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> components, TooltipFlag flag) {
        components.accept(Component.translatable("tooltip.ultimate_apple_mod.void_apple.line1")
            .withStyle(ChatFormatting.GOLD));
        components.accept(Component.translatable("tooltip.ultimate_apple_mod.void_apple.line2")
            .withStyle(ChatFormatting.GRAY));
    }
}
