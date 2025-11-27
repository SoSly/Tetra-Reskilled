package org.sosly.tetrareskilled.integration;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolActions;
import se.mickelus.tetra.data.DataManager;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.items.modular.ItemModularHandheld;
import se.mickelus.tetra.items.modular.impl.ModularBladedItem;
import se.mickelus.tetra.items.modular.impl.ModularDoubleHeadedItem;
import se.mickelus.tetra.items.modular.impl.ModularSingleHeadedItem;
import se.mickelus.tetra.items.modular.impl.bow.ModularBowItem;
import se.mickelus.tetra.items.modular.impl.crossbow.ModularCrossbowItem;
import se.mickelus.tetra.items.modular.impl.shield.ModularShieldItem;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.data.MaterialData;
import se.mickelus.tetra.module.data.VariantData;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public class TetraModuleInspector {

    public static int getHighestToolLevel(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }

        if (!(stack.getItem() instanceof IModularItem modularItem)) {
            return 0;
        }

        int highest = 0;
        Collection<ItemModule> modules = modularItem.getAllModules(stack);

        for (ItemModule module : modules) {
            VariantData variant = module.getVariantData(stack);
            if (variant == null || variant.key == null) {
                continue;
            }

            String materialKey = extractMaterialKey(variant.key);
            if (materialKey == null) {
                continue;
            }

            Optional<MaterialData> materialData = lookupMaterial(materialKey);
            if (materialData.isPresent() && materialData.get().toolLevel > highest) {
                highest = materialData.get().toolLevel;
            }
        }

        return highest;
    }

    public static String detectToolType(ItemStack stack) {
        if (stack.isEmpty()) {
            return "pickaxe";
        }

        String itemClass = stack.getItem().getClass().getName();
        org.sosly.tetrareskilled.TetraReskilled.LOGGER.debug("detectToolType: item class = {}", itemClass);

        if (stack.getItem() instanceof ModularBladedItem) {
            org.sosly.tetrareskilled.TetraReskilled.LOGGER.debug("detectToolType: matched ModularBladedItem -> sword");
            return "sword";
        }

        if (stack.getItem() instanceof ModularDoubleHeadedItem doubleHeaded) {
            org.sosly.tetrareskilled.TetraReskilled.LOGGER.debug("detectToolType: matched ModularDoubleHeadedItem");
            return detectToolTypeFromActions(doubleHeaded, stack, "pickaxe");
        }

        if (stack.getItem() instanceof ModularSingleHeadedItem singleHeaded) {
            org.sosly.tetrareskilled.TetraReskilled.LOGGER.debug("detectToolType: matched ModularSingleHeadedItem");
            return detectToolTypeFromActions(singleHeaded, stack, "axe");
        }

        if (stack.getItem() instanceof ModularBowItem) {
            org.sosly.tetrareskilled.TetraReskilled.LOGGER.debug("detectToolType: matched ModularBowItem -> bow");
            return "bow";
        }

        if (stack.getItem() instanceof ModularCrossbowItem) {
            org.sosly.tetrareskilled.TetraReskilled.LOGGER.debug("detectToolType: matched ModularCrossbowItem -> bow");
            return "bow";
        }

        if (stack.getItem() instanceof ModularShieldItem) {
            org.sosly.tetrareskilled.TetraReskilled.LOGGER.debug("detectToolType: matched ModularShieldItem -> shield");
            return "shield";
        }

        if (stack.getItem() instanceof ItemModularHandheld handheld) {
            org.sosly.tetrareskilled.TetraReskilled.LOGGER.debug("detectToolType: matched ItemModularHandheld (fallback)");
            return detectToolTypeFromActions(handheld, stack, "pickaxe");
        }

        org.sosly.tetrareskilled.TetraReskilled.LOGGER.warn(
                "Could not determine tool type for item class: {}. Defaulting to pickaxe.", itemClass);

        return "pickaxe";
    }

    public static List<MaterialData> getInstalledMaterials(ItemStack stack) {
        List<MaterialData> materials = new ArrayList<>();

        if (stack.isEmpty()) {
            return materials;
        }

        if (!(stack.getItem() instanceof IModularItem modularItem)) {
            return materials;
        }

        Collection<ItemModule> modules = modularItem.getAllModules(stack);

        for (ItemModule module : modules) {
            VariantData variant = module.getVariantData(stack);
            if (variant == null || variant.key == null) {
                continue;
            }

            String materialKey = extractMaterialKey(variant.key);
            if (materialKey == null) {
                continue;
            }

            lookupMaterial(materialKey).ifPresent(materials::add);
        }

        return materials;
    }

    private static String detectToolTypeFromActions(ItemModularHandheld item, ItemStack stack, String defaultType) {
        if (item.canPerformAction(stack, ToolActions.HOE_DIG)) {
            org.sosly.tetrareskilled.TetraReskilled.LOGGER.debug("detectToolType: can HOE_DIG -> hoe");
            return "hoe";
        }
        if (item.canPerformAction(stack, ToolActions.SHOVEL_DIG)) {
            org.sosly.tetrareskilled.TetraReskilled.LOGGER.debug("detectToolType: can SHOVEL_DIG -> shovel");
            return "shovel";
        }
        if (item.canPerformAction(stack, ToolActions.AXE_DIG)) {
            org.sosly.tetrareskilled.TetraReskilled.LOGGER.debug("detectToolType: can AXE_DIG -> axe");
            return "axe";
        }
        if (item.canPerformAction(stack, ToolActions.PICKAXE_DIG)) {
            org.sosly.tetrareskilled.TetraReskilled.LOGGER.debug("detectToolType: can PICKAXE_DIG -> pickaxe");
            return "pickaxe";
        }
        org.sosly.tetrareskilled.TetraReskilled.LOGGER.debug("detectToolType: defaulting to {}", defaultType);
        return defaultType;
    }

    private static String extractMaterialKey(String variantKey) {
        if (variantKey == null || variantKey.isEmpty()) {
            return null;
        }

        int lastSlash = variantKey.lastIndexOf('/');
        if (lastSlash < 0 || lastSlash >= variantKey.length() - 1) {
            return null;
        }

        return variantKey.substring(lastSlash + 1);
    }

    private static Optional<MaterialData> lookupMaterial(String materialKey) {
        if (DataManager.instance == null || DataManager.instance.materialData == null) {
            return Optional.empty();
        }

        return DataManager.instance.materialData.getData().values().stream()
                .filter(data -> materialKey.equals(data.key))
                .findFirst();
    }
}
