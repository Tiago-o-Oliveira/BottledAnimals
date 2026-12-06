package com.ermans.bottledanimals.block.generator;

import cofh.api.energy.IEnergyReceiver;
import com.ermans.api.IEnergyInfoProvider;
import com.ermans.bottledanimals.helper.BlockPos;
import com.ermans.bottledanimals.helper.BlockPosHelper;
import com.ermans.bottledanimals.helper.TargetPointHelper;
import com.ermans.bottledanimals.integration.ThermalExpansionAugments;
import com.ermans.bottledanimals.network.PacketHandler;
import com.ermans.bottledanimals.network.message.MessageTile;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

public abstract class TileGenerator extends TileEnergyProvider implements IEnergyInfoProvider {

    private static final int AUGMENT_SLOTS = 4;

    protected int remaining;
    protected int totalFuel;
    protected int actualRate;
    protected boolean isActive;

    protected int lastEnergyOut;


    protected STATE state;

    public enum STATE {
        LOW_GEN,
        BALANCING,
        RIGHT_GEN,
        OFF
    }


    @Override
    public void initTile() {
        super.initTile();
        actualRate = 0;
        state = STATE.OFF;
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
        return ThermalExpansionAugments.isDynamoAugment(stack);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        if (side == facing && hasAugment(ThermalExpansionAugments.TRANSMISSION_COIL_DUCTING)) {
            return machineSlots;
        }
        return super.getAccessibleSlotsFromSide(side);
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack itemStack, int side) {
        if (side == facing && hasAugment(ThermalExpansionAugments.TRANSMISSION_COIL_DUCTING)) {
            return invHelper.isInput(slot) && isItemValidForSlot(slot, itemStack);
        }
        return super.canInsertItem(slot, itemStack, side);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack itemStack, int side) {
        if (side == facing && hasAugment(ThermalExpansionAugments.TRANSMISSION_COIL_DUCTING)) {
            return invHelper.isOutput(slot);
        }
        return super.canExtractItem(slot, itemStack, side);
    }

    @Override
    public void updateEntity() {
        super.updateEntity();

        boolean sendUpdate = false;
        boolean hasChanged = isActive;
        STATE stateChanged = state;
        int actualRateVar = actualRate;
        int lastEnergyOutVar = lastEnergyOut;

        if (!worldObj.isRemote) {

            if (remaining > 0) {

                int outputRate = maxRF * getOutputMultiplier();
                int energyGenerated = outputRate;

                if (lastEnergyOut == 0) {
                    if (isStorageHalfFull()) {
                        actualRate--;
                        if (actualRate <= 0) {
                            actualRate = 1;
                        }
                        energyGenerated = actualRate;
                        state = STATE.LOW_GEN;
                    } else {
                        actualRate = energyGenerated;
                        state = STATE.BALANCING;
                    }
                } else {
                    if (isStorageHalfFull()) {

                        if (actualRate > lastEnergyOut) {
                            actualRate--;
                            if (actualRate < lastEnergyOut) {
                                actualRate = lastEnergyOut;
                            }
                        } else {
                            actualRate++;
                            if (actualRate > lastEnergyOut) {
                                actualRate = lastEnergyOut;
                            }
                        }
                        state = STATE.RIGHT_GEN;
                        energyGenerated = actualRate;
                    } else {
                        actualRate = energyGenerated;
                        state = STATE.BALANCING;
                    }
                }

                if (isStorageFull()) {
                    energyGenerated = hasExcitationFieldLimiter() ? 0 : Math.max(1, outputRate / 10);
                }

                if (energyGenerated > 0) {
                    int generated = Math.min(energyGenerated, remaining);
                    float penalty = getOutputEfficiencyPenalty();
                    if (penalty > 0F) {
                        int maxGenerated = (int) Math.floor(remaining * (1F - penalty));
                        if (generated > maxGenerated) {
                            generated = maxGenerated;
                        }
                        if (generated <= 0) {
                            generated = 1;
                        }
                        int consumed = (int) Math.ceil(generated / (1F - penalty));
                        if (consumed > remaining) {
                            consumed = remaining;
                        }
                        remaining -= Math.max(1, Math.min(consumed, remaining));
                    } else {
                        remaining -= generated;
                    }
                    if (generated > 0) {
                        modifyEnergyStored(generated);
                    }
                }

                if (remaining <= 0) {
                    isActive = false;
                    sendUpdate = true;
                }

            }

            if (remaining <= 0) {
                if (hasPassedRedstoneTest()) {
                    if (!isStorageFull() && canStart()) {
                        int baseFuel = startProcess();
                        remaining = totalFuel = Math.max(1, (int) (baseFuel * (1F + getFuelEfficiencyBonus())));
                        sendUpdate = true;
                        isActive = true;
                    }
                }
                if (!isActive) {
                    state = STATE.OFF;
                    if (actualRate != 0) {
                        actualRate = 0;
                    }
                }
            }


            int outputCap = maxRF * getOutputMultiplier();
            storage.setMaxExtract(outputCap);
            lastEnergyOut = 0;
            if (hasPassedRedstoneTest() && !isStorageEmpty()) {

                for (int i = 0; !isStorageEmpty() && lastEnergyOut < outputCap && i < ForgeDirection.VALID_DIRECTIONS.length; i++) {
                    ForgeDirection fd = ForgeDirection.VALID_DIRECTIONS[i];
                    if (canConnectEnergy(fd)) {
                        BlockPos bp = BlockPosHelper.getBlockAdjacent(xCoord, yCoord, zCoord, fd);
                        if (bp != null) {
                            TileEntity tile = worldObj.getTileEntity(bp.x, bp.y, bp.z);
                            if (tile instanceof IEnergyReceiver) {
                                int energy = ((IEnergyReceiver) tile).receiveEnergy(fd, extractEnergy(fd, Math.min(outputCap, outputCap - lastEnergyOut), true), false);
                                lastEnergyOut += extractEnergy(fd, energy, false);
                            }
                        }
                    }
                }
            }
        }

        if (isActive && checkTick(4) || actualRateVar != actualRate || stateChanged != state || lastEnergyOut != lastEnergyOutVar) {
            this.worldObj.addBlockEvent(xCoord, yCoord, zCoord, getBlockType(), 1, actualRate);
            this.worldObj.addBlockEvent(xCoord, yCoord, zCoord, getBlockType(), 2, state.ordinal());
            this.worldObj.addBlockEvent(xCoord, yCoord, zCoord, getBlockType(), 3, lastEnergyOut);
            this.worldObj.addBlockEvent(xCoord, yCoord, zCoord, getBlockType(), 4, remaining);
        }

        if (sendUpdate) {
            syncMachine(hasChanged != isActive);
            this.worldObj.addBlockEvent(xCoord, yCoord, zCoord, getBlockType(), 5, totalFuel);
        }
    }


    protected void syncMachine(boolean updateTexture) {

        PacketHandler.INSTANCE.sendToAllAround(new MessageTile(this, updateTexture), TargetPointHelper.getTargetPoint(this));
        markDirty();

        if (updateTexture) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }


    protected boolean isStorageHalfFull() {
        return getEnergyStored(null) * 2 >= getMaxEnergyStored(null);
    }

    protected boolean isStorageFull() {
        return getMaxEnergyStored(null) == getEnergyStored(null);
    }

    protected boolean isStorageEmpty() {
        return getEnergyStored(null) <= 0;
    }

    private int getOutputMultiplier() {
        if (hasAugmentChain(ThermalExpansionAugments.CRYOCOIL_FLUX_AMPLIFIER)) {
            return 8;
        }
        if (hasAugmentChain(ThermalExpansionAugments.FLUX_MODULATION_BOOSTER)) {
            return 4;
        }
        if (hasAugment(ThermalExpansionAugments.SECONDARY_TRANSMISSION_COIL)) {
            return 2;
        }
        return 1;
    }

    private float getOutputEfficiencyPenalty() {
        if (hasAugmentChain(ThermalExpansionAugments.CRYOCOIL_FLUX_AMPLIFIER)) {
            return 0.30F;
        }
        if (hasAugmentChain(ThermalExpansionAugments.FLUX_MODULATION_BOOSTER)) {
            return 0.25F;
        }
        if (hasAugment(ThermalExpansionAugments.SECONDARY_TRANSMISSION_COIL)) {
            return 0.15F;
        }
        return 0F;
    }

    private float getFuelEfficiencyBonus() {
        if (hasAugmentChain(ThermalExpansionAugments.CRYOCOIL_REGULATOR)) {
            return 0.85F;
        }
        if (hasAugmentChain(ThermalExpansionAugments.FLUX_LINKAGE_OPTIMIZATION)) {
            return 0.35F;
        }
        if (hasAugment(ThermalExpansionAugments.SECONDARY_GEARBOX)) {
            return 0.10F;
        }
        return 0F;
    }

    private boolean hasExcitationFieldLimiter() {
        return hasAugment(ThermalExpansionAugments.EXCITATION_FIELD_LIMITER)
                && hasAugment(ThermalExpansionAugments.REDSTONE_CIRCUIT);
    }

    abstract protected boolean canStart();

    //Return the fuelValue
    abstract protected int startProcess();


    public STATE getState() {
        return state;
    }

    @Override
    public boolean isActive() {
        return isActive;
    }

    @Override
    public int getInfoFuelPercentage() {
        if (!isActive || remaining == 0 || totalFuel == 0) return 0;
        return remaining * 100 / totalFuel;
    }

    @Override
    public int getInfoEnergyPerTick() {
        return actualRate;
    }

    @Override
    public int getInfoMaxEnergyPerTick() {
        return maxRF * getOutputMultiplier();
    }

    @Override
    public int getInfoEnergyStored() {
        return storage.getEnergyStored();
    }

    @Override
    public int getInfoMaxEnergyStored() {
        return storage.getMaxEnergyStored();
    }

    @Override
    public int getEnergyDrainPerTick() {
        return lastEnergyOut;
    }

    @SideOnly(Side.CLIENT)
    public int getFuelScaled(int scale) {
        if (!isActive || remaining == 0 || totalFuel == 0) return 0;
        return remaining * scale / totalFuel;
    }


    ////DATA SYNC

    @Override
    public boolean receiveClientEvent(int action, int value) {
        switch (action) {
            case 1:
                actualRate = value;
                return true;
            case 2:
                state = STATE.values()[value];
                return true;
            case 3:
                lastEnergyOut = value;
                return true;
            case 4:
                remaining = value;
                return true;
            case 5:
                totalFuel = value;
                return true;
            default:
                return super.receiveClientEvent(action, value);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        remaining = nbt.getInteger("remaining");
        totalFuel = nbt.getInteger("totalFuel");
        actualRate = nbt.getInteger("actualRate");
        state = STATE.values()[nbt.getByte("state")];
        isActive = nbt.getBoolean("isActive");
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setInteger("remaining", remaining);
        nbt.setInteger("totalFuel", totalFuel);
        nbt.setInteger("actualRate", actualRate);
        nbt.setByte("state", (byte) state.ordinal());
        nbt.setBoolean("isActive", isActive);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        super.toBytes(buf);
//        buf.writeInt(remaining);
//        buf.writeInt(totalFuel);
//        buf.writeInt(actualRate);
//        buf.writeInt(lastEnergyOut);
//        buf.writeByte(state.ordinal());
        buf.writeBoolean(isActive);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        super.fromBytes(buf);
//        remaining = buf.readInt();
//        totalFuel = buf.readInt();
//        actualRate = buf.readInt();
//        lastEnergyOut = buf.readInt();
//        state = STATE.values()[buf.readByte()];
        isActive = buf.readBoolean();
    }


}

