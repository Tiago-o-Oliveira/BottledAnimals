package com.ermans.bottledanimals.network.message;

import com.ermans.bottledanimals.block.machine.ContainerTile;
import com.ermans.bottledanimals.block.machine.TileInventory;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;

public class MessageAugmentLock implements IMessage {

    private int x;
    private int y;
    private int z;
    private boolean lock;

    public MessageAugmentLock() {
    }

    public MessageAugmentLock(TileInventory tile, boolean lock) {
        this.x = tile.xCoord;
        this.y = tile.yCoord;
        this.z = tile.zCoord;
        this.lock = lock;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.x = buf.readInt();
        this.y = buf.readInt();
        this.z = buf.readInt();
        this.lock = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.x);
        buf.writeInt(this.y);
        buf.writeInt(this.z);
        buf.writeBoolean(this.lock);
    }

    public static class Handler implements IMessageHandler<MessageAugmentLock, IMessage> {
        @Override
        public IMessage onMessage(MessageAugmentLock message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            TileEntity entity = player.worldObj.getTileEntity(message.x, message.y, message.z);
            if (!(entity instanceof TileInventory)
                    || !(player.openContainer instanceof ContainerTile)
                    || ((ContainerTile) player.openContainer).baseTile != entity
                    || !((TileInventory) entity).canPlayerAccess(player)) {
                return null;
            }
            ((ContainerTile) player.openContainer).setAugmentLock(message.lock);
            return null;
        }
    }
}
