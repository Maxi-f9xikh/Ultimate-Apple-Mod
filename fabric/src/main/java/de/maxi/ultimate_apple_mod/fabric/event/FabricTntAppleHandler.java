package de.maxi.ultimate_apple_mod.fabric.event;

import de.maxi.ultimate_apple_mod.item.TntAppleEntity;
import de.maxi.ultimate_apple_mod.item.TntAppleItem;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Ghast;

public class FabricTntAppleHandler {

    public static void register() {
        FabricLivingEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (!(entity instanceof Ghast)) return;
            Entity directEntity = damageSource.getDirectEntity();
            if (!(directEntity instanceof TntAppleEntity)) return;
            TntAppleEntity tntApple = (TntAppleEntity) directEntity;
            Entity owner = tntApple.getOwner();
            if (!(owner instanceof ServerPlayer)) return;
            ServerPlayer player = (ServerPlayer) owner;
            TntAppleItem.grantAdvancement(player, "tnt_apple_ghast");
        });
    }
}
