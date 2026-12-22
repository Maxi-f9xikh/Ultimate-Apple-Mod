package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.config.ModOption;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.Item;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

public class TntAppleEntity extends EntityThrowable {
    public TntAppleEntity(World world) {
        super(world);
    }

    public TntAppleEntity(World world, EntityLivingBase thrower) {
        super(world, thrower);
    }

    public Item item() {
        return ModRegistries.TNT_APPLE.get();
    }

    @Override
    protected void onImpact(RayTraceResult result) {
        if (world.isRemote) return;
        // Power 4.0 = vanilla TNT, breaks blocks (setting) and hurts entities
        world.createExplosion(this, posX, posY, posZ, 4.0f, ModOption.TNT_BLOCK_DAMAGE.isOn());
        setDead();
    }
}
