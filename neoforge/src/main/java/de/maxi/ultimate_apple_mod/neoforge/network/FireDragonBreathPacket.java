package de.maxi.ultimate_apple_mod.neoforge.network;

import de.maxi.ultimate_apple_mod.DragonChargesCache;
import de.maxi.ultimate_apple_mod.network.FireDragonBreathPayload;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.PlayPayloadContext;

/**
 * Sent client → server when the player presses the "Fire Dragon Breath" keybind
 * while holding a Dragon Apple with at least 1 charge.
 */
public record FireDragonBreathPacket() implements CustomPacketPayload {

    public static final ResourceLocation ID = FireDragonBreathPayload.CHANNEL;

    public FireDragonBreathPacket(FriendlyByteBuf buf) {
        this();   // no payload
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        // no payload
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    public static void handle(FireDragonBreathPacket msg, PlayPayloadContext ctx) {
        ctx.workHandler().submitAsync(() -> {
            if (!(ctx.player().orElse(null) instanceof ServerPlayer player)) return;

            int charges = DragonChargesCache.getCharges(player.getUUID());
            if (charges <= 0) return;

            // Fire the dragon fireball in the direction the player is looking
            Vec3 look = player.getLookAngle();
            DragonFireball fireball = new DragonFireball(player.level(), player,
                look.x, look.y, look.z);
            fireball.setPos(
                player.getX() + look.x * 1.5,
                player.getEyeY() - 0.1,
                player.getZ() + look.z * 1.5
            );
            player.level().addFreshEntity(fireball);

            int remaining = charges - 1;
            DragonChargesCache.setCharges(player.getUUID(), remaining);
            player.displayClientMessage(
                Component.translatable("message.ultimate_apple_mod.dragon_breath_remaining", remaining),
                true);
        });
    }
}
