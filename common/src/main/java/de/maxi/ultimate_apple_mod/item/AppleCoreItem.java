package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.util.Give;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Holds up to {@value #MAX} blocks of one kind. Comes from a {@link CompressedAppleItem}; an empty
 * one, which takes the first kind it gets, from a shake with that apple.
 *
 * Right click takes out a stack, with sneaking the same blocks from the inventory go in.
 * When the last block is taken out, the core is gone.
 */
public class AppleCoreItem extends Item {

    public static final int MAX = 1024;
    private static final int COOLDOWN = 5;
    private static final String BLOCK = "Block", COUNT = "Count";

    public AppleCoreItem() {
        super(new Item.Properties().stacksTo(1));
    }

    // ── Content ────────────────────────────────────────────────────────────

    /** A block without any data of its own, because only kind and number are stored. No shulker boxes. */
    public static boolean isSimpleBlock(ItemStack stack) {
        return stack.getItem() instanceof BlockItem && !stack.hasTag()
            && !(((BlockItem) stack.getItem()).getBlock() instanceof ShulkerBoxBlock);
    }

    public static int count(ItemStack core) {
        CompoundTag tag = core.getTag();
        return tag == null ? 0 : tag.getInt(COUNT);
    }

    /** Air if the core is empty, or if the block belongs to a mod that is missing. */
    public static Item kind(ItemStack core) {
        CompoundTag tag = core.getTag();
        ResourceLocation id = tag == null ? null : ResourceLocation.tryParse(tag.getString(BLOCK));
        return id == null || count(core) <= 0 ? Items.AIR : Registry.ITEM.get(id);
    }

    private static void set(ItemStack core, Item kind, int count) {
        CompoundTag tag = core.getOrCreateTag();
        if (count <= 0) {
            tag.remove(BLOCK);
            tag.remove(COUNT);
        } else {
            tag.putString(BLOCK, Registry.ITEM.getKey(kind).toString());
            tag.putInt(COUNT, count);
        }
        if (tag.isEmpty()) core.setTag(null);
    }

    /** Moves as many blocks as possible from the stack into the core. */
    private static int fill(ItemStack core, ItemStack blocks) {
        int before = count(core);
        if (!isSimpleBlock(blocks) || before > 0 && blocks.getItem() != kind(core)) return 0;
        int moved = Math.min(blocks.getCount(), MAX - before);
        if (moved <= 0) return 0;
        set(core, blocks.getItem(), before + moved);
        blocks.shrink(moved);
        return moved;
    }

    /** Fills the core with all blocks of its kind, first from the hand, then from the rest of the inventory. */
    static int fillFrom(Player player, ItemStack core, ItemStack first) {
        int moved = fill(core, first);
        Inventory inventory = player.inventory;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (isArmor(slot)) continue;
            moved += fill(core, inventory.getItem(slot));
        }
        return moved;
    }

    private static boolean isArmor(int slot) {
        return slot >= 36 && slot != 40;
    }

    /** Mined blocks of a player with the Magnet effect: into cores with the same kind, then into empty ones. */
    public static void collect(Player player, ItemStack blocks) {
        Inventory inventory = player.inventory;
        for (int round = 0; round < 2; round++) {
            for (int slot = 0; slot < inventory.getContainerSize() && !blocks.isEmpty(); slot++) {
                ItemStack core = inventory.getItem(slot);
                if (core.getItem() instanceof AppleCoreItem && (count(core) == 0) == (round == 1)) fill(core, blocks);
            }
        }
    }

    // ── Using ──────────────────────────────────────────────────────────────

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack core = player.getItemInHand(hand);
        // The inventory is only changed on the server
        if (level.isClientSide) return InteractionResultHolder.success(core);
        player.getCooldowns().addCooldown(this, COOLDOWN);
        String problem = player.isShiftKeyDown() ? putIn(player, core, other(player, hand)) : takeOut(player, core, hand);
        if (problem == null) {
            level.playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4f, 0.8f);
        } else {
            message(player, problem);
        }
        // In creative mode the game sets the count of the returned stack back to that of the core.
        // This must not happen to blocks that took the place of the core.
        return InteractionResultHolder.consume(player.abilities.instabuild ? core : player.getItemInHand(hand));
    }

    /** Null, or the message that says why nothing happened. */
    private static String putIn(Player player, ItemStack core, ItemStack otherHand) {
        if (count(core) >= MAX) return "core_full";
        if (fillFrom(player, core, otherHand) > 0) return null;
        return count(core) == 0 ? "core_needs_block" : "core_wrong_block";
    }

    private static String takeOut(Player player, ItemStack core, InteractionHand hand) {
        int count = count(core);
        Item kind = kind(core);
        if (count <= 0) return "core_empty";
        if (kind == Items.AIR) return "core_wrong_block";

        ItemStack blocks = new ItemStack(kind);
        int taken = Math.min(count, blocks.getMaxStackSize());
        blocks.setCount(taken);
        boolean last = taken == count;
        // The core makes room for its last blocks. Its count stays 1: in creative mode the game would
        // otherwise see a used up core and put it back into the hand, over the blocks.
        if (last) {
            set(core, kind, 0);
            player.setItemInHand(hand, ItemStack.EMPTY);
            Give.insert(player, blocks);
            if (!blocks.isEmpty() && player.getItemInHand(hand).isEmpty()) player.setItemInHand(hand, blocks);
            else if (!blocks.isEmpty()) player.drop(blocks, false);
            return null;
        }
        Give.insert(player, blocks);
        if (blocks.getCount() == taken) return "core_no_space";
        set(core, kind, count - taken + blocks.getCount());
        return null;
    }

    static ItemStack other(Player player, InteractionHand hand) {
        return player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
    }

    static void message(Player player, String key) {
        player.displayClientMessage(new TranslatableComponent("message.ultimate_apple_mod." + key), true);
    }

    /** From a shake: a core for the first kind of block that comes along. */
    public static ItemStack empty() {
        return new ItemStack(ModRegistries.APPLE_CORE.get());
    }

    // ── Look ───────────────────────────────────────────────────────────────

    /** Drawn below the item where other items show their damage, see AppleCoreBarMixin. */
    public static final int BAR_COLOR = 0xF0B93C;

    /** 0 to 13 pixels, 0 for an empty core. */
    public static int barWidth(ItemStack stack) {
        int count = count(stack);
        return count <= 0 ? 0 : Math.max(1, Math.min(13, Math.round(13f * count / MAX)));
    }

    /** The first line is always shown, the others only with Shift (see AppleTooltips). */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> components, TooltipFlag flag) {
        String key = "tooltip.ultimate_apple_mod.apple_core.";
        components.add((count(stack) > 0
            ? new TranslatableComponent(key + "content", count(stack), new ItemStack(kind(stack)).getHoverName())
            : new TranslatableComponent(key + "empty")).withStyle(ChatFormatting.GOLD));
        components.add(new TranslatableComponent(key + "line1").withStyle(ChatFormatting.GRAY));
        components.add(new TranslatableComponent(key + "line2").withStyle(ChatFormatting.GRAY));
    }
}
