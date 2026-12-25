package de.maxi.ultimate_apple_mod.fabric.event;

import de.maxi.ultimate_apple_mod.event.LootRolls;
import de.maxi.ultimate_apple_mod.ModRegistries;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.illager.Evoker;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class FabricMobDropHandler {

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof WitherBoss) {
                if (entity.getRandom().nextDouble() < LootRolls.mobDropChance(0.5)) {
                    spawnAt(entity, new ItemStack(ModRegistries.WITHER_APPLE.get()));
                    spawnAt(entity, new ItemStack(ModRegistries.NETHER_STAR_APPLE.get()));
                }
            } else if (entity instanceof EnderDragon) {
                LootRolls.dropFromDragon(entity);
            } else if (entity instanceof Evoker) {
                // The vanilla loot table has just dropped a Totem of Undying.
                // 30 % chance: turn that totem into a Totem Apple.
                if (entity.getRandom().nextDouble() < LootRolls.mobDropChance(0.3)) {
                    entity.level().getEntitiesOfClass(ItemEntity.class, entity.getBoundingBox().inflate(1.0),
                            drop -> drop.tickCount == 0 && drop.getItem().is(Items.TOTEM_OF_UNDYING))
                        .stream().findFirst()
                        .ifPresent(drop -> drop.setItem(new ItemStack(ModRegistries.TOTEM_APPLE.get())));
                }
            }
        });
    }

    private static void spawnAt(net.minecraft.world.entity.LivingEntity entity, ItemStack stack) {
        entity.level().addFreshEntity(new ItemEntity(
            entity.level(), entity.getX(), entity.getY(), entity.getZ(), stack));
    }
}
