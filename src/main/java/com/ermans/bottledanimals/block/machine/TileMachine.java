package com.ermans.bottledanimals.block.machine;

import com.ermans.api.IMachineInfo;
import com.ermans.bottledanimals.helper.TargetPointHelper;
import com.ermans.bottledanimals.network.PacketHandler;
import com.ermans.bottledanimals.network.message.MessageTile;
import com.ermans.bottledanimals.recipe.IRecipe;
import com.ermans.bottledanimals.integration.ThermalExpansionAugments;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

public abstract class TileMachine extends TilePowered implements IMachineInfo {

    private static final int AUGMENT_SLOTS = 3;
    private static final int AUTOMATION_TRANSFER_LIMIT = 8;

    protected byte powerMult;
    //greater timeMult, lesser the operation total time
    protected byte timeMult;
    //remaining time
    public int remaining;
    public int operationTime;
    public int recipeCode;

    public boolean isActive;
    public boolean checkForRecipes;


    @Override
    public void initTile() {
        super.initTile();
        this.powerMult = 1;
        this.timeMult = 1;
        this.checkForRecipes = true;
    }

    @Override
    public void updateEntity() {
        super.updateEntity();

        if (checkForRecipes) {
            if (worldObj.isRemote) {
                return;
            }

            boolean sendUpdate = false;
            //To track if the state changes
            boolean isChanged = isActive;

            if (isActive) {
                //We don't need to check energy because the operation starts only if there is enough energy for the operation
                if (remaining > 0) {
                    //if i'm here the right stack are still here otherwise 'decrStackSize' or 'setInventorySlotContents' set remaining to 0
                    if (updateMachine()) {  //We call this method if someone wants to do some stuff when machine works
                        sendUpdate = true;
                    }
                    this.modifyEnergyStored(-1 * calculateEnergy());
                    remaining -= getSpeedMultiplier();
                }

                if (remaining <= 0 && canStillProcess(this.recipeCode)) {
                    finishProcess();
                    sendUpdate = true;
                    isActive = false;
                }
            }
            //If we can start cooking again, we just do it so we haven't to mess with blinking value/texture
            if (remaining <= 0 && hasPassedRedstoneTest()) {
                IRecipe recipe = getRecipeIfCanStart();
                if (recipe != null) {
                    operationTime = recipe.getRecipeTime();
                    if (enoughEnergyOperation()) {
                        startProcess();
                        remaining = operationTime;
                        recipeCode = recipe.getCode();
                        isActive = true;
                        sendUpdate = true;
                    }
                }
            }

            if (hasAugment(ThermalExpansionAugments.SERVO_MECHANISM) && checkTick(8)) {
                autoOutputItems();
                autoOutputFluids();
            }
            if (hasAugment(ThermalExpansionAugments.HOPPER_APPARATUS) && checkTick(8)) {
                autoInputItems();
            }

            //If there is a update or each 4 tick, sync the machine
            if (sendUpdate || (isActive && checkTick(4))) {
                syncMachine(isChanged != isActive);
            }
        }
    }


    //if true updateTexture will call markBlockForRenderUpdate
    protected void syncMachine(boolean updateTexture) {
        //this is called clientside (I mean the message) to update the texture
        PacketHandler.INSTANCE.sendToAllAround(new MessageTile(this, updateTexture), TargetPointHelper.getTargetPoint(this));
        markDirty();
        //This is called server side to update light
        if (updateTexture) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }


    protected boolean updateMachine() {
        return false;
    }

    protected void operationStopped() {
    }

    protected void startProcess() {
    }

    abstract protected boolean canStillProcess(int recipeCode);

    abstract protected IRecipe getRecipeIfCanStart();

    abstract protected void finishProcess();


    private boolean enoughEnergyOperation() {
        return this.getEnergyStored(null) >= getTotalOperationEnergy();
    }

    protected int getTotalOperationEnergy() {
        return ((operationTime + getSpeedMultiplier() - 1) / getSpeedMultiplier()) * calculateEnergy();
    }

    private int calculateEnergy() {
        return RFTick * powerMult * getAugmentEnergyMultiplier();
    }

    private int getSpeedMultiplier() {
        return timeMult * getAugmentSpeedMultiplier();
    }

    // TE4 speed augments are a tier chain; only the highest fully-chained tier applies.
    private int getAugmentSpeedMultiplier() {
        if (hasAugmentChain(ThermalExpansionAugments.SPACE_TIME_FLUX_UNIFIER)) {
            return 8;
        }
        if (hasAugmentChain(ThermalExpansionAugments.OVERCLOCKED_MODULAR_GEARBOX)) {
            return 4;
        }
        if (hasAugment(ThermalExpansionAugments.SECONDARY_RECEPTION_COIL)) {
            return 2;
        }
        return 1;
    }

    private int getAugmentEnergyMultiplier() {
        if (hasAugmentChain(ThermalExpansionAugments.SPACE_TIME_FLUX_UNIFIER)) {
            return 20;
        }
        if (hasAugmentChain(ThermalExpansionAugments.OVERCLOCKED_MODULAR_GEARBOX)) {
            return 8;
        }
        if (hasAugment(ThermalExpansionAugments.SECONDARY_RECEPTION_COIL)) {
            return 3;
        }
        return 1;
    }

    @Override
    protected int getNumExtraSlots() {
        return AUGMENT_SLOTS;
    }

    @Override
    public int getAugmentSlotCount() {
        return AUGMENT_SLOTS;
    }

    @Override
    protected boolean isAugmentStackValid(ItemStack stack) {
        return ThermalExpansionAugments.isMachineAugment(stack);
    }

    protected void autoOutputFluids() {
    }

    private void autoOutputItems() {
        int budget = AUTOMATION_TRANSFER_LIMIT;
        for (int slot = 0; slot < invHelper.getTotalSlotCount() && budget > 0; slot++) {
            if (!invHelper.isOutput(slot)) {
                continue;
            }
            for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
                if (budget <= 0 || inventory[slot] == null) {
                    break;
                }
                if (direction.ordinal() == facing) {
                    continue;
                }
                TileEntity tile = getAdjacentTile(direction);
                if (!(tile instanceof IInventory) || tile == this) {
                    continue;
                }
                budget -= pushIntoInventory(slot, (IInventory) tile, direction, budget);
            }
        }
    }

    private int pushIntoInventory(int sourceSlot, IInventory target, ForgeDirection direction, int budget) {
        int moved = 0;
        int targetSide = direction.getOpposite().ordinal();
        for (int targetSlot : getAccessibleSlots(target, targetSide)) {
            ItemStack source = inventory[sourceSlot];
            if (source == null || budget <= 0) {
                break;
            }
            if (target instanceof ISidedInventory && !((ISidedInventory) target).canInsertItem(targetSlot, source, targetSide)) {
                continue;
            }
            if (!target.isItemValidForSlot(targetSlot, source)) {
                continue;
            }
            int maxStack = Math.min(source.getMaxStackSize(), target.getInventoryStackLimit());
            ItemStack existing = target.getStackInSlot(targetSlot);
            if (existing == null) {
                int amount = Math.min(source.stackSize, Math.min(maxStack, budget));
                if (amount <= 0) {
                    continue;
                }
                ItemStack copy = source.copy();
                copy.stackSize = amount;
                target.setInventorySlotContents(targetSlot, copy);
                decrStackSize(sourceSlot, amount);
                moved += amount;
                budget -= amount;
            } else if (existing.isItemEqual(source) && ItemStack.areItemStackTagsEqual(existing, source)) {
                int amount = Math.min(source.stackSize, Math.min(maxStack - existing.stackSize, budget));
                if (amount <= 0) {
                    continue;
                }
                existing.stackSize += amount;
                decrStackSize(sourceSlot, amount);
                target.markDirty();
                moved += amount;
                budget -= amount;
            }
        }
        if (moved > 0) {
            markDirty();
        }
        return moved;
    }

    private void autoInputItems() {
        int budget = AUTOMATION_TRANSFER_LIMIT;
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            if (budget <= 0) {
                return;
            }
            if (direction.ordinal() == facing) {
                continue;
            }
            TileEntity tile = getAdjacentTile(direction);
            if (!(tile instanceof IInventory) || tile == this) {
                continue;
            }
            budget -= pullFromInventory((IInventory) tile, direction, budget);
        }
    }

    private int pullFromInventory(IInventory source, ForgeDirection direction, int budget) {
        int moved = 0;
        int sourceSide = direction.getOpposite().ordinal();
        for (int sourceSlot : getAccessibleSlots(source, sourceSide)) {
            ItemStack stack = source.getStackInSlot(sourceSlot);
            if (stack == null || budget <= 0) {
                continue;
            }
            if (source instanceof ISidedInventory && !((ISidedInventory) source).canExtractItem(sourceSlot, stack, sourceSide)) {
                continue;
            }
            int targetSlot = findInputSlotFor(stack);
            if (targetSlot < 0) {
                continue;
            }
            int maxStack = Math.min(stack.getMaxStackSize(), getInventoryStackLimit());
            ItemStack existing = inventory[targetSlot];
            int space = existing == null ? maxStack : maxStack - existing.stackSize;
            int amount = Math.min(stack.stackSize, Math.min(space, budget));
            if (amount <= 0) {
                continue;
            }
            if (existing == null) {
                ItemStack copy = stack.copy();
                copy.stackSize = amount;
                setInventorySlotContents(targetSlot, copy);
            } else {
                existing.stackSize += amount;
                markDirty();
            }
            source.decrStackSize(sourceSlot, amount);
            moved += amount;
            budget -= amount;
        }
        if (moved > 0) {
            source.markDirty();
            markDirty();
        }
        return moved;
    }

    private int findInputSlotFor(ItemStack stack) {
        for (int slot = 0; slot < invHelper.getInputCount(); slot++) {
            if (!isItemValidForSlot(slot, stack)) {
                continue;
            }
            ItemStack existing = inventory[slot];
            int maxStack = Math.min(stack.getMaxStackSize(), getInventoryStackLimit());
            if (existing == null) {
                return slot;
            }
            if (existing.isItemEqual(stack) && ItemStack.areItemStackTagsEqual(existing, stack)
                    && existing.stackSize < maxStack) {
                return slot;
            }
        }
        return -1;
    }

    private int[] getAccessibleSlots(IInventory inventory, int side) {
        if (inventory instanceof ISidedInventory) {
            int[] slots = ((ISidedInventory) inventory).getAccessibleSlotsFromSide(side);
            return slots == null ? new int[0] : slots;
        }
        int[] slots = new int[inventory.getSizeInventory()];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = i;
        }
        return slots;
    }

    private TileEntity getAdjacentTile(ForgeDirection direction) {
        return worldObj.getTileEntity(xCoord + direction.offsetX, yCoord + direction.offsetY, zCoord + direction.offsetZ);
    }

    @SideOnly(Side.CLIENT)
    public int getProgressScaled(int scale) {
        if (!isActive || operationTime == 0) return 0;
        return scale * (operationTime - remaining) / operationTime;
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        ItemStack stack = super.decrStackSize(slot, amount);
        if (!worldObj.isRemote && remaining > 0 && isActive && shouldStopIfChangeSlot(slot, 0) && !canStillProcess(this.recipeCode)) {
            stopOperation();
        }
        return stack;
    }


    @Override
    public void setInventorySlotContents(int slot, ItemStack contents) {
        super.setInventorySlotContents(slot, contents);
        if (!worldObj.isRemote && remaining > 0 && isActive && shouldStopIfChangeSlot(slot, 0) && !canStillProcess(this.recipeCode)) {
            stopOperation();
        }
    }

    protected final void stopOperation(){
        remaining = 0;
        isActive = false;
        operationStopped();
        syncMachine(true);
        recipeCode = -1;
    }

    protected boolean shouldStopIfChangeSlot(int slotIndex, int mode) {
        return invHelper.isInput(slotIndex);
    }


    //////////////IEnergyInfo///////////
    @Override
    public int getInfoMaxEnergyStored() {
        return storage.getMaxEnergyStored();
    }

    @Override
    public int getInfoEnergyStored() {
        return storage.getEnergyStored();
    }

    @Override
    public int getInfoMaxEnergyPerTick() {
        return getInfoEnergyPerTick();
    }

    @Override
    public int getInfoEnergyPerTick() {
        if (!isActive) return 0;
        return calculateEnergy();
    }

    @Override
    public int getInfoTimePercentage() {
        if (!isActive) return 0;
        return (operationTime - remaining) * 100 / operationTime;
    }

    @Override
    public int getInfoMaxEnergyInput() {
        return storage.getMaxReceive();
    }

    @Override
    public boolean isActive() {
        return isActive;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbtTagCompound) {
        super.writeToNBT(nbtTagCompound);
        nbtTagCompound.setBoolean("active", isActive);
        nbtTagCompound.setInteger("remaining", remaining);
        nbtTagCompound.setInteger("operationTime", operationTime);
        nbtTagCompound.setInteger("recipeCode", recipeCode);

    }

    @Override
    public void readFromNBT(NBTTagCompound nbtTagCompound) {
        super.readFromNBT(nbtTagCompound);
        isActive = nbtTagCompound.getBoolean("active");
        remaining = nbtTagCompound.getInteger("remaining");
        operationTime = nbtTagCompound.getInteger("operationTime");
        recipeCode = nbtTagCompound.getInteger("recipeCode");
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        super.fromBytes(buf);
        this.remaining = buf.readInt();
        this.isActive = buf.readBoolean();
        this.operationTime = buf.readInt();
        this.recipeCode = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        super.toBytes(buf);
        buf.writeInt(this.remaining);
        buf.writeBoolean(this.isActive);
        buf.writeInt(this.operationTime);
        buf.writeInt(this.recipeCode);
    }
}
