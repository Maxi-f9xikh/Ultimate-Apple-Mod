package de.maxi.ultimate_apple_mod.block;

import de.maxi.ultimate_apple_mod.item.CupItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nullable;

/** Slots of the Mixer window: cup, two ingredients, result, and the player's inventory. */
public class MixerContainer extends Container {
    public static final int OUT_X = 130, OUT_Y = 35;

    @Nullable
    private final MixerTileEntity mixer;
    private int shownProgress = -1, shownMax = -1;
    /** Filled on the client by {@link #updateProgressBar(int, int)}. */
    private int progress, maxProgress = MixerTileEntity.maxProgress();

    private final MixerTileEntity.Handler handler;

    private static class MixerSlot extends SlotItemHandler {
        private final MixerTileEntity.Handler handler;
        private final boolean client;

        MixerSlot(MixerTileEntity.Handler handler, int index, int x, int y, boolean client) {
            super(handler, index, x, y);
            this.handler = handler;
            this.client = client;
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            if (getSlotIndex() == MixerTileEntity.SLOT_OUTPUT) return false;
            // The client has no running mix to ask; the server decides anyway
            if (client) {
                return getSlotIndex() == MixerTileEntity.SLOT_CUP
                    ? stack.getItem() instanceof CupItem : handler.hasCup() && MixerRecipes.getContribution(stack).isPresent();
            }
            return handler.canPlace(getSlotIndex(), stack);
        }
    }

    /** Server side. */
    public MixerContainer(InventoryPlayer playerInv, MixerTileEntity mixer) {
        this(playerInv, mixer, mixer.handler(), false);
    }

    /** Client side: an own set of four slots, the server fills them. */
    public MixerContainer(InventoryPlayer playerInv, MixerTileEntity mixer, MixerTileEntity.Handler handler, boolean client) {
        this.mixer = mixer;
        this.handler = handler;
        addSlotToContainer(new MixerSlot(handler, MixerTileEntity.SLOT_CUP, 26, 35, client));
        addSlotToContainer(new MixerSlot(handler, MixerTileEntity.SLOT_ING1, 62, 17, client));
        addSlotToContainer(new MixerSlot(handler, MixerTileEntity.SLOT_ING2, 62, 53, client));
        addSlotToContainer(new MixerSlot(handler, MixerTileEntity.SLOT_OUTPUT, OUT_X, OUT_Y, client));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(playerInv, col, 8 + col * 18, 142));
        }
    }

    public int getProgress()    { return mixer != null && !mixer.getWorld().isRemote ? mixer.getProgress() : progress; }
    public int getMaxProgress() { return maxProgress; }

    @Override
    public void addListener(IContainerListener listener) {
        super.addListener(listener);
        shownProgress = -1;
        shownMax = -1;
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (mixer == null || mixer.getWorld().isRemote) return;
        int now = mixer.getProgress();
        int max = MixerTileEntity.maxProgress();
        for (IContainerListener listener : listeners) {
            if (now != shownProgress) listener.sendWindowProperty(this, 0, now);
            if (max != shownMax) listener.sendWindowProperty(this, 1, max);
        }
        shownProgress = now;
        shownMax = max;
    }

    @Override
    public void updateProgressBar(int id, int data) {
        if (id == 0) progress = data;
        else if (id == 1) maxProgress = data;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        if (mixer == null) return true;
        return mixer.getWorld().getTileEntity(mixer.getPos()) == mixer
            && player.getDistanceSq(mixer.getPos().getX() + 0.5, mixer.getPos().getY() + 0.5, mixer.getPos().getZ() + 0.5) <= 64.0;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return result;
        ItemStack slotStack = slot.getStack();
        result = slotStack.copy();
        if (index < 4) {
            if (!mergeItemStack(slotStack, 4, inventorySlots.size(), true)) return ItemStack.EMPTY;
        } else if (slotStack.getItem() instanceof CupItem) {
            if (!mergeItemStack(slotStack, 0, 1, false)) return ItemStack.EMPTY;
        } else if (!handler.hasCup() || !mergeItemStack(slotStack, 1, 3, false)) {
            return ItemStack.EMPTY;
        }
        if (slotStack.isEmpty()) slot.putStack(ItemStack.EMPTY); else slot.onSlotChanged();
        if (slotStack.getCount() == result.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, slotStack);
        return result;
    }
}
