package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.RewindPositionCache;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.function.Consumer;

public class RewindAppleItem extends Item {

    public RewindAppleItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            Vec3 oldPos = RewindPositionCache.getPositionTenSecondsAgo(player);
            if (oldPos != null) {
                player.teleportTo(oldPos.x, oldPos.y, oldPos.z);
                // Reset fall state so the player doesn't take damage from the fall
                // that happened before the rewind (e.g. falling into the void).
                player.fallDistance = 0;
                player.setDeltaMovement(player.getDeltaMovement().x, 0, player.getDeltaMovement().z);
                player.displayClientMessage(
                    Component.translatable("message.ultimate_apple_mod.rewind"), true);
            } else {
                player.displayClientMessage(
                    Component.translatable("message.ultimate_apple_mod.rewind_no_history"), true);
            }
        }
        return super.finishUsingItem(stack, level, entity);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> components, TooltipFlag flag) {
        components.accept(Component.translatable("tooltip.ultimate_apple_mod.rewind_apple.line1"));
        components.accept(Component.translatable("tooltip.ultimate_apple_mod.rewind_apple.line2"));
    }
}
