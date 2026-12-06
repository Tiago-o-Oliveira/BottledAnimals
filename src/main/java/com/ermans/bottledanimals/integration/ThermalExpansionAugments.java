package com.ermans.bottledanimals.integration;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public final class ThermalExpansionAugments {

    public static final int SERVO_MECHANISM = 0;
    public static final int HOPPER_APPARATUS = 1;
    public static final int MODULAR_FRAMEWORK = 16;
    public static final int REDSTONE_CIRCUIT = 32;
    public static final int TRANSMISSION_COIL_DUCTING = 48;
    public static final int EXCITATION_FIELD_LIMITER = 49;
    public static final int SECONDARY_GEARBOX = 64;
    public static final int FLUX_LINKAGE_OPTIMIZATION = 65;
    public static final int CRYOCOIL_REGULATOR = 66;
    public static final int SECONDARY_TRANSMISSION_COIL = 80;
    public static final int FLUX_MODULATION_BOOSTER = 81;
    public static final int CRYOCOIL_FLUX_AMPLIFIER = 82;
    public static final int SECONDARY_RECEPTION_COIL = 128;
    public static final int OVERCLOCKED_MODULAR_GEARBOX = 129;
    public static final int SPACE_TIME_FLUX_UNIFIER = 130;

    private static Item augmentItem;

    private ThermalExpansionAugments() {
    }

    private static Item getAugmentItem() {
        if (augmentItem == null) {
            augmentItem = GameRegistry.findItem("ThermalExpansion", "augment");
        }
        return augmentItem;
    }

    public static boolean isAugment(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        Item augment = getAugmentItem();
        return augment != null && stack.getItem() == augment;
    }

    public static int getMetadata(ItemStack stack) {
        return stack == null ? -1 : stack.getItemDamage();
    }

    public static boolean isMachineAugment(ItemStack stack) {
        int metadata = getMetadata(stack);
        return isAugment(stack) && (metadata == SERVO_MECHANISM || metadata == HOPPER_APPARATUS
                || metadata == REDSTONE_CIRCUIT || isSpeedAugment(metadata));
    }

    public static boolean isDynamoAugment(ItemStack stack) {
        int metadata = getMetadata(stack);
        return isAugment(stack) && (metadata == REDSTONE_CIRCUIT || metadata == TRANSMISSION_COIL_DUCTING
                || metadata == EXCITATION_FIELD_LIMITER || metadata == SECONDARY_GEARBOX
                || metadata == FLUX_LINKAGE_OPTIMIZATION || metadata == CRYOCOIL_REGULATOR
                || metadata == SECONDARY_TRANSMISSION_COIL || metadata == FLUX_MODULATION_BOOSTER
                || metadata == CRYOCOIL_FLUX_AMPLIFIER);
    }

    public static boolean isSpeedAugment(int metadata) {
        return metadata >= SECONDARY_RECEPTION_COIL && metadata <= SPACE_TIME_FLUX_UNIFIER;
    }

    public static boolean isAutomationAugment(int metadata) {
        return metadata == SERVO_MECHANISM || metadata == HOPPER_APPARATUS
                || metadata == MODULAR_FRAMEWORK || metadata == REDSTONE_CIRCUIT;
    }

    public static String getAugmentName(int metadata) {
        switch (metadata) {
            case SERVO_MECHANISM:
                return "Integrated Servo Mechanism";
            case HOPPER_APPARATUS:
                return "Integrated Hopper Apparatus";
            case MODULAR_FRAMEWORK:
                return "Integrated Modular Framework";
            case REDSTONE_CIRCUIT:
                return "Integrated Redstone Circuit";
            case TRANSMISSION_COIL_DUCTING:
                return "Transmission Coil Ducting";
            case EXCITATION_FIELD_LIMITER:
                return "Excitation Field Limiter";
            case SECONDARY_GEARBOX:
                return "Secondary Gearbox";
            case FLUX_LINKAGE_OPTIMIZATION:
                return "Flux Linkage Optimization";
            case CRYOCOIL_REGULATOR:
                return "CryoCoil Regulator";
            case SECONDARY_TRANSMISSION_COIL:
                return "Secondary Transmission Coil";
            case FLUX_MODULATION_BOOSTER:
                return "Flux Modulation Booster";
            case CRYOCOIL_FLUX_AMPLIFIER:
                return "CryoCoil Flux Amplifier";
            case SECONDARY_RECEPTION_COIL:
                return "Secondary Reception Coil";
            case OVERCLOCKED_MODULAR_GEARBOX:
                return "Overclocked Modular Gearbox";
            case SPACE_TIME_FLUX_UNIFIER:
                return "Space-Time Flux Unifier";
            default:
                return "Thermal Expansion Augment";
        }
    }
}
