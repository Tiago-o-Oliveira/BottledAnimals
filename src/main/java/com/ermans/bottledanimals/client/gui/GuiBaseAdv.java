package com.ermans.bottledanimals.client.gui;

import com.ermans.bottledanimals.IconRegistry;
import com.ermans.bottledanimals.block.TileBottledAnimals;
import com.ermans.bottledanimals.block.generator.TileGenerator;
import com.ermans.bottledanimals.block.machine.TileInventory;
import com.ermans.bottledanimals.block.machine.TileMachine;
import com.ermans.bottledanimals.client.gui.tab.TabEnergyProvider;
import com.ermans.bottledanimals.client.gui.tab.TabEnergyReceiver;
import com.ermans.bottledanimals.client.gui.tab.TabRedstone;
import com.ermans.bottledanimals.integration.ThermalExpansionAugments;
import com.ermans.repackage.cofh.lib.gui.GuiBase;
import com.ermans.repackage.cofh.lib.gui.element.TabBase;
import com.ermans.repackage.cofh.lib.util.helpers.StringHelper;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;

import java.util.List;

public class GuiBaseAdv extends GuiBase {

    protected TileBottledAnimals tileBA;

    public GuiBaseAdv(Container container, ResourceLocation texture, TileBottledAnimals entity) {
        super(container, texture);
        this.tileBA = entity;
        if (entity.getTileName() != null) {
            this.name = StringHelper.getFancyNameFromCamel(entity.getTileName());
        }
    }

    @Override
    public void initGui() {
        super.initGui();
        addTab(new TabRedstone(this, tileBA, TabBase.RIGHT));
        if (tileBA instanceof TileMachine) {
            addTab(new TabEnergyReceiver(this, (TileMachine) tileBA, TabBase.LEFT));
        }else if (tileBA instanceof TileGenerator){
            addTab(new TabEnergyProvider(this, (TileGenerator) tileBA, TabBase.LEFT));
        }
    }

    @Override
    public IIcon getIcon(String iconName) {
        return IconRegistry.getIcon(iconName);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTick, int x, int y) {
        super.drawGuiContainerBackgroundLayer(partialTick, x, y);
        if (tileBA instanceof TileInventory) {
            TileInventory inventory = (TileInventory) tileBA;
            for (int i = 0; i < inventory.getAugmentSlotCount(); i++) {
                int left = guiLeft + 179;
                int top = guiTop + 58 + i * 21;
                drawRect(left, top, left + 20, top + 20, 0xFF373737);
                drawRect(left + 1, top + 1, left + 19, top + 19, 0xFF8B8B8B);
                drawRect(left + 2, top + 2, left + 18, top + 18, 0xFF202020);
            }
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int x, int y) {
        super.drawGuiContainerForegroundLayer(x, y);
        if (tileBA instanceof TileInventory && ((TileInventory) tileBA).getAugmentSlotCount() > 0) {
            fontRendererObj.drawString("Augments", 179, 48, 0x404040);
        }
    }

    @Override
    public void addTooltips(List<String> tooltip) {
        super.addTooltips(tooltip);
        if (!(tileBA instanceof TileInventory)) {
            return;
        }
        TileInventory inventory = (TileInventory) tileBA;
        for (int i = 0; i < inventory.getAugmentSlotCount(); i++) {
            int left = 179;
            int top = 58 + i * 21;
            if (mouseX < left || mouseX >= left + 20 || mouseY < top || mouseY >= top + 20) {
                continue;
            }
            ItemStack augment = inventory.getStackInSlot(inventory.getAugmentSlot(i));
            if (augment == null) {
                tooltip.add("Thermal Expansion Augments");
                tooltip.add("Machines: Servo, Hopper, Redstone, Speed");
                tooltip.add("Dynamos: Efficiency, Output, Redstone, Ducting");
            } else {
                tooltip.add(ThermalExpansionAugments.getAugmentName(augment.getItemDamage()));
            }
        }
    }

}
