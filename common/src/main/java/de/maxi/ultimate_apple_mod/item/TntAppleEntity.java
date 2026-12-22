package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.ModRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public class TntAppleEntity extends ThrowableItemProjectile {

    /** In 1.16 kennt der Client nur die Spawn-Pakete der Vanilla-Arten; Architectury baut das passende Paket fuer Fabric und Forge. */
    @Override
    public net.minecraft.network.protocol.Packet<?> getAddEntityPacket() {
        return me.shedaniel.architectury.networking.NetworkManager.createAddEntityPacket(this);
    }

    public TntAppleEntity(EntityType<? extends TntAppleEntity> type, Level level) {
        super(type, level);
    }

    public TntAppleEntity(LivingEntity thrower, Level level) {
        super(ModRegistries.TNT_APPLE_ENTITY.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModRegistries.TNT_APPLE.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        detonate();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        detonate();
    }

    private void detonate() {
        if (level.isClientSide()) return;
        // Power 4.0 = vanilla TNT explosion strength, breaks blocks and damages entities
        level.explode(this, getX(), getY(), getZ(), 4.0f, ModOption.tntInteraction());
        remove();
    }
}
