package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.Amber;
import de.maxi.ultimate_apple_mod.util.Give;
import de.maxi.ultimate_apple_mod.DragonChargesCache;
import de.maxi.ultimate_apple_mod.Magnet;
import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.config.ModOption;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A thrown shake: the whole stack, with its tag, is kept in the entity.
 *
 * A shake with a Magnet Apple stays where it landed for a moment and pulls the items around
 * it there. The Magnet effect itself is only for those who drink such a shake.
 */
public class ShakeBombEntity extends EntityThrowable {
    private static final DataParameter<ItemStack> STACK = EntityDataManager.createKey(ShakeBombEntity.class, DataSerializers.ITEM_STACK);

    private static final int MAGNET_TICKS = 60;
    private static final int MAX_DROP = 16;

    /** Above 0: it has landed and pulls items. On the client such a shake only has no gravity. */
    private int magnetTicks = 0;

    public ShakeBombEntity(World world) {
        super(world);
    }

    public ShakeBombEntity(World world, EntityLivingBase thrower, ItemStack shake) {
        super(world, thrower);
        setItem(shake);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(STACK, ItemStack.EMPTY);
    }

    public void setItem(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        dataManager.set(STACK, copy);
    }

    public ItemStack getItem() {
        ItemStack stack = dataManager.get(STACK);
        return stack.isEmpty() ? new ItemStack(ModRegistries.SHAKE_ITEM.get()) : stack;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setTag("Shake", getItem().writeToNBT(new NBTTagCompound()));
        tag.setInteger("MagnetTicks", magnetTicks);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (tag.hasKey("Shake")) setItem(new ItemStack(tag.getCompoundTag("Shake")));
        magnetTicks = tag.getInteger("MagnetTicks");
    }

    // -- Magnet on the ground ---------------------------------------------------

    @Override
    public void onUpdate() {
        if (!hasNoGravity()) {
            super.onUpdate();
        } else if (!world.isRemote) {
            Magnet.pullTo(world, getPositionVector(), getThrower());
            if (--magnetTicks <= 0) setDead();
        }
    }

    /** Puts the shake on the ground below the impact, which may be a crater by now. */
    private void becomeMagnet(Vec3d impact) {
        Vec3d start = impact.add(0, 0.1, 0);
        RayTraceResult ground = world.rayTraceBlocks(start, start.add(0, -MAX_DROP, 0), false, true, false);
        Vec3d place = ground != null && ground.typeOfHit == RayTraceResult.Type.BLOCK ? ground.hitVec : start;
        setNoGravity(true);
        motionX = 0;
        motionY = 0;
        motionZ = 0;
        setPosition(place.x, place.y + 0.1, place.z);
        isAirBorne = true;
        magnetTicks = MAGNET_TICKS;
    }

    @Override
    protected void onImpact(RayTraceResult result) {
        if (world.isRemote) return;
        NBTTagCompound tag = shakeTag();
        if (result.entityHit instanceof EntityLivingBase) {
            applyToTarget((EntityLivingBase) result.entityHit, tag);
            applyOnImpact(tag, result.hitVec);
        } else {
            for (EntityLivingBase e : world.getEntitiesWithinAABB(EntityLivingBase.class, getEntityBoundingBox().grow(4.0))) {
                applyToTarget(e, tag);
            }
            applyOnImpact(tag, result.hitVec);
        }
        explode(tag, result.hitVec);
    }

    private void applyToTarget(EntityLivingBase target, @Nullable NBTTagCompound tag) {
        if (tag == null) return;
        ShakeEffects.applyPotionEffects(tag, target, Magnet.ID, target instanceof EntityPlayerMP ? null : Amber.ID); // useless for mobs
        if (tag.getBoolean("witherCurse")) target.addPotionEffect(new PotionEffect(MobEffects.WITHER, 20 * 30, 1));
        if (tag.getBoolean("voidLaunch")) VoidAppleItem.launch(target, 20 * 15, true);
        if (target instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) target;
            if (tag.getBoolean("rewindEffect") && ShakeEffects.rewind(player)) {
                player.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation("message.ultimate_apple_mod.rewind"), true);
            }
            if (tag.getBoolean("enderTeleport")) {
                ShakeEffects.enderTeleport(player, tag.hasKey("enderTeleportRange") ? tag.getInteger("enderTeleportRange") : 256);
            }
        }
    }

    private void applyOnImpact(@Nullable NBTTagCompound tag, Vec3d impact) {
        if (tag == null || !(world instanceof WorldServer)) return;
        if (tag.getBoolean("orchardSpawn")) {
            OrchardCallerItem.plantTrees((WorldServer) world, new BlockPos(impact.x, impact.y, impact.z), world.rand, 6);
        }
        Entity owner = getThrower();
        if (owner instanceof EntityPlayerMP) {
            EntityPlayerMP thrower = (EntityPlayerMP) owner;
            int dragonCharges = tag.getInteger("dragonCharges");
            if (dragonCharges > 0) DragonChargesCache.addCharges(thrower.getUniqueID(), dragonCharges);
            if (tag.getBoolean("appleCore")) Give.orDrop(thrower, AppleCoreItem.empty());
            if (tag.getBoolean("lifesteal")) thrower.addPotionEffect(new PotionEffect(ModRegistries.LIFESTEAL.get(), 20 * 60, 0));
        }
    }

    private void explode(@Nullable NBTTagCompound tag, Vec3d impact) {
        if (!(world instanceof WorldServer)) return;
        WorldServer sl = (WorldServer) world;
        boolean isMagnet = Magnet.isIn(tag);
        if (tag != null && tag.getBoolean("isTntExplosion")) {
            float power = tag.hasKey("tntExplosionPower") ? tag.getFloat("tntExplosionPower") : 4.8f;
            // What lies there already is attracted as well, so the explosion must not destroy it
            List<Entity> attracted = isMagnet ? Magnet.around(world, impact, getThrower()) : new ArrayList<>();
            attracted.removeIf(Entity::getIsInvulnerable);
            for (Entity entity : attracted) entity.setEntityInvulnerable(true);
            world.createExplosion(this, posX, posY, posZ, power, ModOption.TNT_BLOCK_DAMAGE.isOn());
            for (Entity entity : attracted) entity.setEntityInvulnerable(false);
        } else {
            sl.spawnParticle(EnumParticleTypes.WATER_SPLASH, posX, posY, posZ, 40, 0.5, 0.5, 0.5, 0.15);
            sl.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, posX, posY, posZ, 12, 0.4, 0.4, 0.4, 0.08);
            world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_SPLASH_POTION_BREAK, SoundCategory.PLAYERS, 1.0f, 1.0f);
        }
        if (isMagnet) becomeMagnet(impact);
        else setDead();
    }

    @Nullable
    private NBTTagCompound shakeTag() {
        ItemStack stack = getItem();
        return stack.hasTagCompound() ? stack.getTagCompound() : null;
    }
}
