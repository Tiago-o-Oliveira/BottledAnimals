package com.ermans.bottledanimals.block.machine;


import com.ermans.bottledanimals.client.container.slot.SlotMachineAugment;
import com.ermans.bottledanimals.integration.ThermalExpansionAugments;
import com.ermans.bottledanimals.network.PacketHandler;
import com.ermans.bottledanimals.network.message.MessageAugmentLock;
import com.ermans.repackage.cofh.lib.gui.container.ContainerBase;
import com.ermans.repackage.cofh.lib.gui.container.IAugmentableContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public abstract class ContainerTile extends ContainerBase implements IAugmentableContainer {

    public TileInventory baseTile;
    protected boolean hasPlayerInvSlots = true;
    protected Slot[] augmentSlots = new Slot[0];
    protected boolean augmentLock = true;


    public ContainerTile(InventoryPlayer player, TileInventory entity) {
        this(player, entity, true);
    }

    public ContainerTile(InventoryPlayer player, TileInventory entity, boolean setInvPlayer) {
        this.baseTile = entity;

        this.hasPlayerInvSlots = setInvPlayer;
        if (this.hasPlayerInvSlots) {
            bindPlayerInventory(player);
        }

        this.augmentSlots = new Slot[entity.getAugmentSlotCount()];
        for (int i = 0; i < this.augmentSlots.length; i++) {
            this.augmentSlots[i] = addSlotToContainer(new SlotMachineAugment(entity, entity.getAugmentSlot(i), 0, 0));
        }
    }

    @Override
    protected boolean performMerge(int slotIndex, ItemStack stack) {
        int playerStart = 0;
        int playerEnd = this.hasPlayerInvSlots ? 36 : 0;
        int augmentStart = playerEnd;
        int augmentEnd = augmentStart + this.augmentSlots.length;
        int tileStart = augmentEnd;
        int tileEnd = this.inventorySlots.size();

        if (slotIndex < playerEnd) {
            if (!this.augmentLock && ThermalExpansionAugments.isAugment(stack)) {
                return mergeItemStack(stack, augmentStart, augmentEnd, false);
            }
            return mergeItemStack(stack, tileStart, tileEnd, false);
        }
        return mergeItemStack(stack, playerStart, playerEnd, true);
    }

    @Override
    public void setAugmentLock(boolean lock) {
        if (this.augmentLock == lock) {
            return;
        }
        this.augmentLock = lock;
        if (this.baseTile != null && this.baseTile.getWorldObj() != null && this.baseTile.getWorldObj().isRemote) {
            PacketHandler.INSTANCE.sendToServer(new MessageAugmentLock(this.baseTile, lock));
        }
    }

    @Override
    public Slot[] getAugmentSlots() {
        return this.augmentSlots;
    }

    @Override
    protected int getPlayerInventoryVerticalOffset() {
        return 84;
    }

    @Override
    protected int getSizeInventory() {
        return this.baseTile.getSizeInventory();
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return this.baseTile.isUseableByPlayer(player);
    }



}
