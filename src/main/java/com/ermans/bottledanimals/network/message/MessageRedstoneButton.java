package com.ermans.bottledanimals.network.message;


import cofh.api.tileentity.IRedstoneControl;
import com.ermans.bottledanimals.block.TileBottledAnimals;
import com.ermans.bottledanimals.block.machine.ContainerTile;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;

public class MessageRedstoneButton implements IMessage{
    private int x;
    private int y;
    private int z;
    private byte state;

    public MessageRedstoneButton() {
    }

    public MessageRedstoneButton(TileBottledAnimals entity) {
        this.x = entity.xCoord;
        this.y = entity.yCoord;
        this.z = entity.zCoord;
        this.state = (byte) entity.getControl().ordinal();
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.x = buf.readInt();
        this.y = buf.readInt();
        this.z = buf.readInt();
        this.state = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.x);
        buf.writeInt(this.y);
        buf.writeInt(this.z);
        buf.writeByte(this.state);
    }

    public static class Handler implements IMessageHandler<MessageRedstoneButton, IMessage> {
        @Override
        public IMessage onMessage(MessageRedstoneButton message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            IRedstoneControl.ControlMode[] modes = IRedstoneControl.ControlMode.values();
            if (message.state < 0 || message.state >= modes.length) {
                return null;
            }

            TileEntity entity = player.worldObj.getTileEntity(message.x, message.y, message.z);
            if (!(entity instanceof TileBottledAnimals)
                    || !(player.openContainer instanceof ContainerTile)
                    || ((ContainerTile) player.openContainer).baseTile != entity
                    || !((TileBottledAnimals) entity).canPlayerAccess(player)
                    || !((TileBottledAnimals) entity).hasRedstoneControl()) {
                return null;
            }
            ((TileBottledAnimals) entity).setControl(modes[message.state]);
            return null;
        }
    }
}
