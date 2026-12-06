package com.ermans.bottledanimals.client.container.slot;

import com.ermans.bottledanimals.block.machine.TileInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class SlotMachineAugment extends Slot {

    private final TileInventory machine;

    public SlotMachineAugment(TileInventory machine, int slot, int x, int y) {
        super(machine, slot, x, y);
        this.machine = machine;
    }

    @Override
    public boolean isItemValid(ItemStack stack) {
        return machine.isAugmentValid(getSlotIndex(), stack);
    }

    @Override
    public int getSlotStackLimit() {
        return 1;
    }
}
