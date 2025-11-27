package org.sosly.tetrareskilled.events;

import net.bandit.reskillable.common.commands.skills.Requirement;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.sosly.tetrareskilled.TetraReskilled;
import org.sosly.tetrareskilled.config.MaterialSkillConfig;
import org.sosly.tetrareskilled.integration.ReskillableSkillChecker;
import org.sosly.tetrareskilled.integration.TetraModuleInspector;
import se.mickelus.tetra.items.modular.IModularItem;

import java.util.List;
import java.util.Set;

@Mod.EventBusSubscriber(modid = TetraReskilled.MOD_ID)
public class TetraItemUsageHandler {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (shouldBlockUsage(event.getEntity(), event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (shouldBlockUsage(event.getEntity(), event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (shouldBlockUsage(event.getEntity(), event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (shouldBlockUsage(event.getEntity(), event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        ItemStack mainHand = player.getMainHandItem();

        if (shouldBlockUsage(player, mainHand)) {
            event.setCanceled(true);
        }
    }

    private static boolean shouldBlockUsage(Player player, ItemStack stack) {
        if (player.isCreative()) {
            return false;
        }

        if (stack.isEmpty()) {
            return false;
        }

        if (!isTetraItem(stack)) {
            return false;
        }

        int toolLevel = TetraModuleInspector.getHighestToolLevel(stack);
        Set<String> toolTypes = TetraModuleInspector.detectAllToolTypes(stack);

        TetraReskilled.LOGGER.debug("Checking Tetra item usage - toolLevel: {}, toolTypes: {}", toolLevel, toolTypes);

        Requirement[] requirements = MaterialSkillConfig.getRequirementsForTypes(null, toolLevel, toolTypes);

        TetraReskilled.LOGGER.debug("Got {} requirements for usage check", requirements.length);

        if (requirements.length == 0) {
            return false;
        }

        if (ReskillableSkillChecker.hasRequiredSkills(player, requirements)) {
            return false;
        }

        List<Requirement> unmet = ReskillableSkillChecker.getUnmetRequirements(player, requirements);
        ReskillableSkillChecker.sendFailureMessage(player, unmet);
        return true;
    }

    private static boolean isTetraItem(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof IModularItem;
    }
}
