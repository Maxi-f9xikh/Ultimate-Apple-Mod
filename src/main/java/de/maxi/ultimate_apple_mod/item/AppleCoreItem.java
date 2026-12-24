package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.ModTab;
import de.maxi.ultimate_apple_mod.util.Give;
import net.minecraft.block.BlockShulkerBox;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Holds up to {@value #MAX} blocks of one kind. Comes from a {@link CompressedAppleItem}; an empty
 * one, which takes the first kind it gets, from a shake with that apple.
 *
 * Right click takes out a stack, with sneaking the same blocks from the inventory go in.
 * When the last block is taken out, the core is gone (in creative mode it stays, empty).
 *
 * A box full of cores would hold far too much, so they must not go into shulker boxes. In 1.12.2
 * vanilla only keeps items of shulker boxes out of them, everywhere by asking for the block of the
 * item. So the core pretends to belong to one. That block is not registered and never placed.
 */
public class AppleCoreItem extends ItemBlock {
    public static final int MAX = 1024;
    private static final int COOLDOWN = 5;
    private static final int OFFHAND_SLOT = 40;
    private static final String BLOCK = "Block", META = "Meta", COUNT = "Count";

    private static final class NoBlock extends BlockShulkerBox {
        NoBlock() {
            super(EnumDyeColor.PURPLE);
        }
    }

    public AppleCoreItem() {
        super(new NoBlock());
        UamItem.setup(this, "apple_core", 1);
    }

    // -- No block -----------------------------------------------------------------

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing,
                                      float hitX, float hitY, float hitZ) {
        return EnumActionResult.PASS;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side, EntityPlayer player, ItemStack stack) {
        return true; // do not get in the way of chests
    }

    @Override
    public String getTranslationKey() {
        return "item.ultimate_apple_mod.apple_core";
    }

    @Override
    public String getTranslationKey(ItemStack stack) {
        return getTranslationKey();
    }

    @Override
    public CreativeTabs getCreativeTab() {
        return ModTab.TAB;
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (tab == CreativeTabs.SEARCH) items.add(new ItemStack(this));
    }

    // -- Content --------------------------------------------------------------------

    /** A block without any data of its own, because only kind and number are stored. No shulker boxes. */
    public static boolean isSimpleBlock(ItemStack stack) {
        return stack.getItem() instanceof ItemBlock && !stack.hasTagCompound()
            && !(((ItemBlock) stack.getItem()).getBlock() instanceof BlockShulkerBox);
    }

    public static int count(ItemStack core) {
        NBTTagCompound tag = core.getTagCompound();
        return tag == null ? 0 : tag.getInteger(COUNT);
    }

    /** One of the blocks. Empty if the core is empty, or if the block belongs to a mod that is missing. */
    public static ItemStack kind(ItemStack core) {
        NBTTagCompound tag = core.getTagCompound();
        if (tag == null || count(core) <= 0) return ItemStack.EMPTY;
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(tag.getString(BLOCK)));
        return item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item, 1, tag.getInteger(META));
    }

    private static void set(ItemStack core, ItemStack kind, int count) {
        NBTTagCompound tag = core.hasTagCompound() ? core.getTagCompound() : new NBTTagCompound();
        if (count <= 0) {
            tag.removeTag(BLOCK);
            tag.removeTag(META);
            tag.removeTag(COUNT);
        } else {
            tag.setString(BLOCK, String.valueOf(kind.getItem().getRegistryName()));
            tag.setInteger(META, kind.getMetadata());
            tag.setInteger(COUNT, count);
        }
        core.setTagCompound(tag.isEmpty() ? null : tag);
    }

    /** Moves as many blocks as possible from the stack into the core. */
    private static int fill(ItemStack core, ItemStack blocks) {
        int before = count(core);
        if (!isSimpleBlock(blocks) || before > 0 && !blocks.isItemEqual(kind(core))) return 0;
        int moved = Math.min(blocks.getCount(), MAX - before);
        if (moved <= 0) return 0;
        set(core, blocks, before + moved);
        blocks.shrink(moved);
        return moved;
    }

    /** Fills the core with all blocks of its kind, first from the hand, then from the rest of the inventory. */
    static int fillFrom(EntityPlayer player, ItemStack core, ItemStack first) {
        int moved = fill(core, first);
        InventoryPlayer inventory = player.inventory;
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            if (isArmor(inventory, slot)) continue;
            moved += fill(core, inventory.getStackInSlot(slot));
        }
        return moved;
    }

    private static boolean isArmor(InventoryPlayer inventory, int slot) {
        return slot >= inventory.mainInventory.size() && slot != OFFHAND_SLOT;
    }

    /** Mined blocks of a player with the Magnet effect: into cores with the same kind, then into empty ones. */
    public static void collect(EntityPlayer player, ItemStack blocks) {
        InventoryPlayer inventory = player.inventory;
        for (int round = 0; round < 2; round++) {
            for (int slot = 0; slot < inventory.getSizeInventory() && !blocks.isEmpty(); slot++) {
                ItemStack core = inventory.getStackInSlot(slot);
                if (core.getItem() instanceof AppleCoreItem && (count(core) == 0) == (round == 1)) fill(core, blocks);
            }
        }
    }

    // -- Using ------------------------------------------------------------------------

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack core = player.getHeldItem(hand);
        // The inventory is only changed on the server
        if (world.isRemote) return new ActionResult<>(EnumActionResult.SUCCESS, core);

        player.getCooldownTracker().setCooldown(this, COOLDOWN);
        String problem = player.isSneaking() ? putIn(player, core, other(player, hand)) : takeOut(player, core, hand);
        if (problem == null) {
            world.playSound(null, player.getPosition(), SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.4f, 0.8f);
        } else {
            message(player, problem);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    /** Null, or the message that says why nothing happened. */
    @Nullable
    private static String putIn(EntityPlayer player, ItemStack core, ItemStack otherHand) {
        if (count(core) >= MAX) return "core_full";
        if (fillFrom(player, core, otherHand) > 0) return null;
        return count(core) == 0 ? "core_needs_block" : "core_wrong_block";
    }

    @Nullable
    private static String takeOut(EntityPlayer player, ItemStack core, EnumHand hand) {
        int count = count(core);
        if (count <= 0) return "core_empty";
        ItemStack blocks = kind(core);
        if (blocks.isEmpty()) return "core_wrong_block";
        ItemStack kind = blocks.copy();
        int taken = Math.min(count, blocks.getMaxStackSize());
        blocks.setCount(taken);

        // The core makes room for its last blocks. In creative mode the game sets the count of whatever
        // is in the hand afterwards back to that of the core, so there the empty core stays.
        if (taken == count && !player.capabilities.isCreativeMode) {
            player.setHeldItem(hand, ItemStack.EMPTY);
            Give.insert(player, blocks);
            if (!blocks.isEmpty() && player.getHeldItem(hand).isEmpty()) player.setHeldItem(hand, blocks);
            else if (!blocks.isEmpty()) player.dropItem(blocks, false);
            return null;
        }
        Give.insert(player, blocks);
        if (blocks.getCount() == taken) return "core_no_space";
        set(core, kind, count - taken + blocks.getCount());
        return null;
    }

    static ItemStack other(EntityPlayer player, EnumHand hand) {
        return player.getHeldItem(hand == EnumHand.MAIN_HAND ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND);
    }

    static void message(EntityPlayer player, String key) {
        player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod." + key), true);
    }

    /** From a shake: a core for the first kind of block that comes along. */
    public static ItemStack empty() {
        return new ItemStack(ModRegistries.APPLE_CORE.get());
    }

    // -- Look -------------------------------------------------------------------------

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return count(stack) > 0;
    }

    @Override
    public double getDurabilityForDisplay(ItemStack stack) {
        return 1 - Math.min(1, count(stack) / (double) MAX);
    }

    @Override
    public int getRGBDurabilityForDisplay(ItemStack stack) {
        return 0xF0B93C;
    }

    /** The first line is always shown, the others only with Shift (see AppleTooltips). */
    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        String key = "tooltip.ultimate_apple_mod.apple_core.";
        tooltip.add(count(stack) > 0
            ? UamItem.tr(TextFormatting.GOLD, key + "content", count(stack), kind(stack).getDisplayName())
            : UamItem.tr(TextFormatting.GOLD, key + "empty"));
        tooltip.add(UamItem.tr(TextFormatting.GRAY, key + "line1"));
        tooltip.add(UamItem.tr(TextFormatting.GRAY, key + "line2"));
    }
}
