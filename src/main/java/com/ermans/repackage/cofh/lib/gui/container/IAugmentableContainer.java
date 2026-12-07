package com.ermans.repackage.cofh.lib.gui.container;

import net.minecraft.inventory.Slot;

public interface IAugmentableContainer {

    void setAugmentLock(boolean lock);

    Slot[] getAugmentSlots();
}
