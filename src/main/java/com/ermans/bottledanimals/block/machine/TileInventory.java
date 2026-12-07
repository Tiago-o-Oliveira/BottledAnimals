package com.ermans.bottledanimals.block.machine;

import cofh.api.tileentity.IRedstoneControl;
import com.ermans.bottledanimals.integration.ThermalExpansionAugments;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.ForgeDirection;

public abstract class TileInventory extends TileReconfigurable implements ISidedInventory {

    protected ItemStack[] inventory;
    protected int[] allSlot;
    protected int[] machineSlots;
    protected InventoryHelper invHelper;


    @Override
    public void initTile() {
        super.initTile();
        this.invHelper = new InventoryHelper(getNumInput(), getNumOutput());
        this.inventory = new ItemStack[getNumInput() + getNumOutput() + getNumExtraSlots()];

        this.allSlot = new int[this.inventory.length];
        for (int i = 0; i < allSlot.length; i++) {
            allSlot[i] = i;
        }
        this.machineSlots = new int[this.invHelper.getTotalSlotCount()];
        for (int i = 0; i < machineSlots.length; i++) {
            machineSlots[i] = i;
        }
    }

    public void increaseStackSize(int slot, ItemStack stack) {
        ItemStack fromStack = this.inventory[slot];
        if (fromStack == null) {
            inventory[slot] = stack.copy();
            return;
        }

        if (!fromStack.isItemEqual(stack)){
            return;
        }

        int maxAllowed = fromStack.getMaxStackSize() - fromStack.stackSize;
        if (stack.stackSize > maxAllowed) {
            this.inventory[slot].stackSize = fromStack.getMaxStackSize();
            return;
        }
        inventory[slot].stackSize += stack.stackSize;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        if (ForgeDirection.getOrientation(side).ordinal() == this.facing)
            return new int[]{};
        return machineSlots;
    }


    @Override
    public ItemStack getStackInSlot(int slot) {
        if ((slot < 0) || (slot >= this.inventory.length)) {
            return null;
        }
        return this.inventory[slot];
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        ItemStack fromStack = this.inventory[slot];
        if (fromStack == null) {
            return null;
        }
        boolean hadRedstoneCircuit = isAugmentSlot(slot) && hasAugment(ThermalExpansionAugments.REDSTONE_CIRCUIT);
        ItemStack result;
        if (fromStack.stackSize <= amount) {
            this.inventory[slot] = null;
            result = fromStack;
        } else {
            result = fromStack.copy();
            result.stackSize = amount;
            fromStack.stackSize -= amount;
        }
        if (isAugmentSlot(slot)) {
            onAugmentSlotChanged(hadRedstoneCircuit);
        }
        return result;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int p_70304_1_) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack contents) {
        boolean hadRedstoneCircuit = isAugmentSlot(slot) && hasAugment(ThermalExpansionAugments.REDSTONE_CIRCUIT);
        if (isAugmentSlot(slot) && contents != null && contents.stackSize > 1) {
            contents.stackSize = 1;
        }
        this.inventory[slot] = contents;
        if (isAugmentSlot(slot)) {
            onAugmentSlotChanged(hadRedstoneCircuit);
        }
    }

    protected void onAugmentSlotChanged(boolean hadRedstoneCircuit) {
        if (hadRedstoneCircuit && !hasAugment(ThermalExpansionAugments.REDSTONE_CIRCUIT)
                && this.rsControlMode != IRedstoneControl.ControlMode.DISABLED) {
            this.rsControlMode = IRedstoneControl.ControlMode.DISABLED;
            if (this.worldObj != null && !this.worldObj.isRemote) {
                markDirty();
            }
        }
    }

    @Override
    public String getInventoryName() {
        return tileName;
    }

    @Override
    public boolean hasCustomInventoryName() {
        return true;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        if (canPlayerAccess(player)) {
            if (this.worldObj.getTileEntity(this.xCoord, this.yCoord, this.zCoord) != this) {
                return false;
            }
            return player.getDistanceSq(this.xCoord + 0.5D, this.yCoord + 0.5D, this.zCoord + 0.5D) <= 64.0D;
        }
        return false;
    }

    @Override
    public void openInventory() {
    }

    @Override
    public void closeInventory() {
    }

    @Override
    public void readFromNBT(NBTTagCompound nbtTagCompound) {
        super.readFromNBT(nbtTagCompound);

        this.inventory = new ItemStack[this.inventory.length];
        NBTTagList itemList = (NBTTagList) nbtTagCompound.getTag("Items");
        if (itemList != null) {
            for (int i = 0; i < itemList.tagCount(); i++) {
                NBTTagCompound itemStack = itemList.getCompoundTagAt(i);
                byte slot = itemStack.getByte("Slot");
                if ((slot >= 0) && (slot < this.inventory.length)) {
                    this.inventory[slot] = ItemStack.loadItemStackFromNBT(itemStack);
                }
            }
        }
        if (!hasRedstoneControl() && this.rsControlMode != IRedstoneControl.ControlMode.DISABLED) {
            this.rsControlMode = IRedstoneControl.ControlMode.DISABLED;
            if (this.worldObj != null && !this.worldObj.isRemote) {
                markDirty();
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbtTagCompound) {
        super.writeToNBT(nbtTagCompound);
        NBTTagList itemList = new NBTTagList();
        for (int i = 0; i < this.inventory.length; i++) {
            if (this.inventory[i] != null) {
                NBTTagCompound itemStackNBT = new NBTTagCompound();
                itemStackNBT.setByte("Slot", (byte) i);
                this.inventory[i].writeToNBT(itemStackNBT);
                itemList.appendTag(itemStackNBT);
            }
            nbtTagCompound.setTag("Items", itemList);
        }
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack itemStack, int side) {
        return side != facing && invHelper.isInput(slot) && this.isItemValidForSlot(slot, itemStack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack itemStack, int side) {
        return side != facing && invHelper.isOutput(slot);
    }

    abstract protected int getNumInput();

    abstract protected int getNumOutput();

    protected int getNumExtraSlots() {
        return 0;
    }

    @Override
    public int getSizeInventory() {
        return inventory.length;
    }

    public int getAugmentSlotCount() {
        return 0;
    }

    public int getAugmentSlot(int index) {
        return invHelper.getTotalSlotCount() + index;
    }

    public boolean isAugmentSlot(int slot) {
        return slot >= invHelper.getTotalSlotCount() && slot < inventory.length;
    }

    protected boolean isAugmentStackValid(ItemStack stack) {
        return false;
    }

    public boolean isAugmentValid(int slot, ItemStack stack) {
        if (!isAugmentSlot(slot) || !ThermalExpansionAugments.isAugment(stack) || !isAugmentStackValid(stack)) {
            return false;
        }
        for (int i = 0; i < getAugmentSlotCount(); i++) {
            ItemStack installed = inventory[getAugmentSlot(i)];
            if (installed != null && installed.getItemDamage() == stack.getItemDamage()
                    && !ThermalExpansionAugments.isAutomationAugment(installed.getItemDamage())) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean hasRedstoneControl() {
        return hasAugment(ThermalExpansionAugments.REDSTONE_CIRCUIT);
    }

    public boolean hasAugment(int metadata) {
        for (int i = 0; i < getAugmentSlotCount(); i++) {
            ItemStack augment = inventory[getAugmentSlot(i)];
            if (augment != null && augment.getItemDamage() == metadata && ThermalExpansionAugments.isAugment(augment)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasAugmentChain(int metadata) {
        switch (metadata) {
            case ThermalExpansionAugments.OVERCLOCKED_MODULAR_GEARBOX:
                return hasAugment(ThermalExpansionAugments.SECONDARY_RECEPTION_COIL)
                        && hasAugment(ThermalExpansionAugments.OVERCLOCKED_MODULAR_GEARBOX);
            case ThermalExpansionAugments.SPACE_TIME_FLUX_UNIFIER:
                return hasAugment(ThermalExpansionAugments.SECONDARY_RECEPTION_COIL)
                        && hasAugment(ThermalExpansionAugments.OVERCLOCKED_MODULAR_GEARBOX)
                        && hasAugment(ThermalExpansionAugments.SPACE_TIME_FLUX_UNIFIER);
            case ThermalExpansionAugments.FLUX_LINKAGE_OPTIMIZATION:
                return hasAugment(ThermalExpansionAugments.SECONDARY_GEARBOX)
                        && hasAugment(ThermalExpansionAugments.FLUX_LINKAGE_OPTIMIZATION);
            case ThermalExpansionAugments.CRYOCOIL_REGULATOR:
                return hasAugment(ThermalExpansionAugments.SECONDARY_GEARBOX)
                        && hasAugment(ThermalExpansionAugments.FLUX_LINKAGE_OPTIMIZATION)
                        && hasAugment(ThermalExpansionAugments.CRYOCOIL_REGULATOR);
            case ThermalExpansionAugments.FLUX_MODULATION_BOOSTER:
                return hasAugment(ThermalExpansionAugments.SECONDARY_TRANSMISSION_COIL)
                        && hasAugment(ThermalExpansionAugments.FLUX_MODULATION_BOOSTER);
            case ThermalExpansionAugments.CRYOCOIL_FLUX_AMPLIFIER:
                return hasAugment(ThermalExpansionAugments.SECONDARY_TRANSMISSION_COIL)
                        && hasAugment(ThermalExpansionAugments.FLUX_MODULATION_BOOSTER)
                        && hasAugment(ThermalExpansionAugments.CRYOCOIL_FLUX_AMPLIFIER);
            default:
                return hasAugment(metadata);
        }
    }

    //Don't mess with inventory or Itemstack here
    public class InventoryHelper {
        public int inputCount;
        public int outputCount;

        public InventoryHelper(int inputCount, int outputCount) {
            this.inputCount = inputCount;
            this.outputCount = outputCount;
        }

        public boolean isInput(int slot) {
            return slot < inputCount;
        }

        public boolean isOutput(int slot) {
            return slot >= inputCount && slot < inputCount + outputCount;
        }

        public int getInputCount() {
            return inputCount;
        }

        public int getOutputCount() {
            return outputCount;
        }

        public int getTotalSlotCount() {
            return inputCount + outputCount;
        }
    }
}
