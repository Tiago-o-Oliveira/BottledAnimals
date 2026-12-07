package com.ermans.bottledanimals.client.gui.tab;

import com.ermans.bottledanimals.helper.ColorHelper;
import com.ermans.bottledanimals.reference.Textures;
import com.ermans.repackage.cofh.lib.gui.GuiBase;
import com.ermans.repackage.cofh.lib.gui.container.IAugmentableContainer;
import com.ermans.repackage.cofh.lib.gui.element.TabBase;
import net.minecraft.inventory.Slot;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.util.List;

public class TabAugment extends TabBase {

    private static final ResourceLocation GRID_TEXTURE = new ResourceLocation(Textures.PATH_ELEMENTS + "Slot_Grid_Augment.png");

    private final IAugmentableContainer container;
    private final int slotCount;

    private int slotsBorderX1 = 18;
    private int slotsBorderX2 = 78;
    private int slotsBorderY1 = 20;
    private int slotsBorderY2 = 62;

    public TabAugment(GuiBase gui, IAugmentableContainer container) {
        super(gui, RIGHT);

        this.container = container;
        this.slotCount = container.getAugmentSlots().length;

        this.headerColor = ColorHelper.rgb(225, 201, 47);
        this.subheaderColor = ColorHelper.rgb(170, 175, 184);
        this.textColor = 0;
        this.backgroundColor = ColorHelper.rgb(8, 158, 76);

        this.maxHeight = 92;
        this.maxWidth = 100;

        hideSlots();
        container.setAugmentLock(true);

        switch (this.slotCount) {
            case 4:
                this.slotsBorderX1 += 9;
                break;
            case 5:
            case 6:
                break;
            default:
                this.slotsBorderX1 += 9 * (3 - this.slotCount);
                this.slotsBorderX2 = this.slotsBorderX1 + 18 * this.slotCount + 6;
                this.slotsBorderY1 += 9;
                this.slotsBorderY2 -= 9;
                break;
        }
    }

    @Override
    public void addTooltip(List<String> list) {
        super.addTooltip(list);
        if (!isFullyOpened()) {
            list.add("Augmentation");
        }
    }

    @Override
    public boolean onMousePressed(int mouseX, int mouseY, int mouseButton) {
        if (!isFullyOpened()) {
            return false;
        }
        if (side == LEFT) {
            mouseX += currentWidth;
        }
        mouseX -= currentShiftX;
        mouseY -= currentShiftY;

        if (mouseX < slotsBorderX1 + sideOffset() || mouseX >= slotsBorderX2 + sideOffset()
                || mouseY < slotsBorderY1 || mouseY >= slotsBorderY2) {
            return false;
        }
        return true;
    }

    @Override
    protected void drawBackground() {
        super.drawBackground();

        if (!isFullyOpened()) {
            return;
        }

        gui.drawSizedModalRect(posXOffset() + slotsBorderX1, posY + slotsBorderY1,
                posXOffset() + slotsBorderX2, posY + slotsBorderY2, 0xCC066B36);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

        gui.bindTexture(GRID_TEXTURE);
        switch (slotCount) {
            case 4:
                drawSlots(0, 0, 2);
                drawSlots(0, 1, 2);
                break;
            case 5:
                drawSlots(0, 0, 3);
                drawSlots(1, 1, 2);
                break;
            case 6:
                drawSlots(0, 0, 3);
                drawSlots(0, 1, 3);
                break;
            default:
                drawSlots(0, 0, slotCount);
                break;
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    protected void drawForeground() {
        drawTabIcon("IconAugment");
        if (!isFullyOpened()) {
            return;
        }

        getFontRenderer().drawStringWithShadow("Augmentation", posXOffset() + 18, posY + 6, headerColor);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public void setFullyOpen() {
        super.setFullyOpen();

        switch (slotCount) {
            case 4:
                for (int i = 0; i < slotCount; i++) {
                    getSlot(i).xDisplayPosition = posXOffset() + slotsBorderX1 + 4 + 18 * (i % 2);
                    getSlot(i).yDisplayPosition = posY + slotsBorderY1 + 4 + 18 * (i / 2);
                }
                break;
            case 5:
                for (int i = 0; i < slotCount; i++) {
                    getSlot(i).xDisplayPosition = posXOffset() + slotsBorderX1 + 4 + 18 * (i % 3) + 9 * (i / 3);
                    getSlot(i).yDisplayPosition = posY + slotsBorderY1 + 4 + 18 * (i / 3);
                }
                break;
            default:
                for (int i = 0; i < slotCount; i++) {
                    getSlot(i).xDisplayPosition = posXOffset() + slotsBorderX1 + 4 + 18 * (i % 3);
                    getSlot(i).yDisplayPosition = posY + slotsBorderY1 + 4 + 18 * (i / 3);
                }
                break;
        }
        container.setAugmentLock(false);
    }

    @Override
    public void toggleOpen() {
        if (open) {
            hideSlots();
            container.setAugmentLock(true);
        }
        super.toggleOpen();
    }

    private void drawSlots(int xOffset, int yOffset, int slots) {
        gui.drawSizedTexturedModalRect(posXOffset() + slotsBorderX1 + 3 + 9 * xOffset,
                posY + slotsBorderY1 + 3 + 18 * yOffset, 0, 0, 18 * slots, 18, 96, 32);
    }

    private Slot getSlot(int index) {
        return container.getAugmentSlots()[index];
    }

    private void hideSlots() {
        for (int i = 0; i < slotCount; i++) {
            getSlot(i).xDisplayPosition = -gui.getGuiLeft() - 16;
            getSlot(i).yDisplayPosition = -gui.getGuiTop() - 16;
        }
    }
}
