package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.util.Give;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStainedGlass;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ITeleporter;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * The stone that holds the inventory of a dead player, see {@link de.maxi.ultimate_apple_mod.Amber}.
 * It never moves and nothing can destroy it. Only its owner can open it. After half an hour of
 * world time it breaks and everything falls out, also with /kill.
 */
public class AmberEntity extends Entity {
    /** One stack and where it was in the inventory. */
    public static final class Kept {
        public final int slot;
        public final ItemStack stack;

        public Kept(int slot, ItemStack stack) {
            this.slot = slot;
            this.stack = stack;
        }
    }

    /** For things that were not in a slot of the inventory. */
    public static final int NO_SLOT = -1;
    public static final int LIFETIME = 20 * 60 * 30;
    /** Height of the beam in blocks. */
    public static final int BEAM = 128;
    private static final double VIEW_DISTANCE = 256;

    /** Some of the things inside, only for the renderer. */
    private static final List<DataParameter<ItemStack>> SHOWN = Arrays.asList(shown(), shown(), shown(), shown(), shown());

    private final List<Kept> things = new ArrayList<>();
    @Nullable private UUID owner;
    private String ownerName = "";
    private long until;

    private static DataParameter<ItemStack> shown() {
        return EntityDataManager.createKey(AmberEntity.class, DataSerializers.ITEM_STACK);
    }

    public AmberEntity(World world) {
        super(world);
        setSize(0.95f, 1.35f);
        setNoGravity(true);
        isImmuneToFire = true;
        ignoreFrustumCheck = true; // because of the beam
    }

    public AmberEntity(EntityPlayerMP owner, Vec3d place, List<Kept> things) {
        this(owner.world);
        this.owner = owner.getUniqueID();
        this.ownerName = owner.getGameProfile().getName();
        this.until = world.getTotalWorldTime() + LIFETIME;
        this.things.addAll(things);
        setLocationAndAngles(place.x, place.y, place.z, rand.nextFloat() * 360, 0);
        showThings();
    }

    @Override
    protected void entityInit() {
        for (DataParameter<ItemStack> shown : SHOWN) dataManager.register(shown, ItemStack.EMPTY);
    }

    // -- What is inside ---------------------------------------------------------------

    /** The things for the renderer, on both sides. */
    public List<ItemStack> shownThings() {
        List<ItemStack> result = new ArrayList<>();
        for (DataParameter<ItemStack> shown : SHOWN) {
            if (!dataManager.get(shown).isEmpty()) result.add(dataManager.get(shown));
        }
        return result;
    }

    /** Different kinds, the hotbar first. */
    private void showThings() {
        List<ItemStack> kinds = new ArrayList<>();
        for (Kept kept : things) {
            boolean fresh = kinds.stream().noneMatch(kind -> kind.getItem() == kept.stack.getItem());
            if (kinds.size() >= SHOWN.size() || !fresh) continue;
            ItemStack one = kept.stack.copy();
            one.setCount(1);
            kinds.add(one);
        }
        for (int i = 0; i < SHOWN.size(); i++) {
            dataManager.set(SHOWN.get(i), i < kinds.size() ? kinds.get(i) : ItemStack.EMPTY);
        }
    }

    // -- Opening ----------------------------------------------------------------------

    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        // Always true, so the item in the hand is not used as well
        if (!world.isRemote && hand == EnumHand.MAIN_HAND) open(player);
        return true;
    }

    /** A hit opens it as well. */
    @Override
    public boolean hitByEntity(Entity attacker) {
        if (!world.isRemote && attacker instanceof EntityPlayer) open((EntityPlayer) attacker);
        return true;
    }

    private void open(EntityPlayer player) {
        // A dead player can still click until the respawn, the things would be gone
        if (isDead || !player.isEntityAlive() || player.isSpectator()) return;
        if (!player.getUniqueID().equals(owner)) {
            player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.amber_not_yours", ownerName), true);
            return;
        }
        giveBack(player);
        if (things.isEmpty()) {
            breakEffects();
            setDead();
        } else {
            showThings();
            world.playSound(null, new BlockPos(this), SoundEvents.BLOCK_GLASS_HIT, SoundCategory.PLAYERS, 1, 0.7f);
            player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.amber_full"), true);
        }
    }

    /** First everything whose old slot is free, armour included, then the rest wherever there is space. */
    private void giveBack(EntityPlayer player) {
        InventoryPlayer inventory = player.inventory;
        for (Iterator<Kept> all = things.iterator(); all.hasNext(); ) {
            Kept kept = all.next();
            if (kept.slot >= 0 && kept.slot < inventory.getSizeInventory() && inventory.getStackInSlot(kept.slot).isEmpty()) {
                all.remove();
                inventory.setInventorySlotContents(kept.slot, kept.stack);
            }
        }
        for (Kept kept : things) Give.insert(player, kept.stack);
        things.removeIf(kept -> kept.stack.isEmpty());
    }

    // -- Breaking ---------------------------------------------------------------------

    private void shatter() {
        if (isDead) return;
        for (Kept kept : things) {
            EntityItem item = new EntityItem(world, posX, posY + 0.4, posZ, kept.stack.copy());
            item.setDefaultPickupDelay();
            // Someone poured lava over the amber
            if (world.getBlockState(new BlockPos(this)).getMaterial().isLiquid()) item.setEntityInvulnerable(true);
            world.spawnEntity(item);
        }
        things.clear();
        breakEffects();
        setDead();
    }

    private void breakEffects() {
        if (!(world instanceof WorldServer)) return;
        int glass = Block.getStateId(Blocks.STAINED_GLASS.getDefaultState().withProperty(BlockStainedGlass.COLOR, EnumDyeColor.ORANGE));
        ((WorldServer) world).spawnParticle(EnumParticleTypes.BLOCK_CRACK, posX, posY + 0.7, posZ, 60, 0.25, 0.4, 0.25, 0.1, glass);
        world.playSound(null, new BlockPos(this), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 1, 0.7f);
    }

    /** /kill opens it, so nothing gets lost. */
    @Override
    public void onKillCommand() {
        if (!world.isRemote) shatter();
    }

    // -- Standing still -----------------------------------------------------------------

    /** Without the vanilla tick there is no fire, no portal, no current and no void. */
    @Override
    public void onUpdate() {
        if (world.isRemote) sparkle();
        else if (world.getTotalWorldTime() >= until) shatter();
    }

    private void sparkle() {
        if (rand.nextInt(12) != 0) return;
        // The colour of redstone dust is given as its speed
        world.spawnParticle(EnumParticleTypes.REDSTONE, posX + rand.nextGaussian() * 0.35, posY + 0.3 + rand.nextDouble(),
            posZ + rand.nextGaussian() * 0.35, 1, 0.72, 0.2);
    }

    @Override public void move(MoverType type, double x, double y, double z) {}
    @Override public EnumPushReaction getPushReaction() { return EnumPushReaction.IGNORE; }
    @Override public boolean isPushedByWater() { return false; }
    @Override protected void outOfWorld() {}
    @Override public Entity changeDimension(int dimension, ITeleporter teleporter) { return null; }
    @Override protected boolean canBeRidden(Entity vehicle) { return false; }
    @Override public void addVelocity(double x, double y, double z) {}

    // -- Cannot be hurt -------------------------------------------------------------------

    /** For the clicks. */
    @Override public boolean canBeCollidedWith() { return !isDead; }
    @Override public boolean isEntityInvulnerable(DamageSource source) { return true; }
    @Override public boolean attackEntityFrom(DamageSource source, float amount) { return false; }
    @Override public boolean isImmuneToExplosions() { return true; }

    // -- Visible from far away --------------------------------------------------------------

    @Override
    public boolean isInRangeToRenderDist(double distance) {
        return distance < VIEW_DISTANCE * VIEW_DISTANCE;
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return getEntityBoundingBox().expand(0, BEAM, 0);
    }

    // -- Saving -----------------------------------------------------------------------------

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        if (owner != null) tag.setUniqueId("Owner", owner);
        tag.setString("OwnerName", ownerName);
        tag.setLong("Until", until);
        NBTTagList list = new NBTTagList();
        for (Kept kept : things) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setInteger("Slot", kept.slot);
            entry.setTag("Item", kept.stack.writeToNBT(new NBTTagCompound()));
            list.appendTag(entry);
        }
        tag.setTag("Things", list);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        owner = tag.hasUniqueId("Owner") ? tag.getUniqueId("Owner") : null;
        ownerName = tag.getString("OwnerName");
        until = tag.getLong("Until");
        things.clear();
        NBTTagList list = tag.getTagList("Things", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            ItemStack stack = new ItemStack(entry.getCompoundTag("Item"));
            if (!stack.isEmpty()) things.add(new Kept(entry.getInteger("Slot"), stack));
        }
        showThings();
    }
}
