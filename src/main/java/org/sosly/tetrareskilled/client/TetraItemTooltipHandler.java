package org.sosly.tetrareskilled.client;

import net.bandit.reskillable.common.capabilities.SkillModel;
import net.bandit.reskillable.common.commands.skills.Requirement;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.sosly.tetrareskilled.TetraReskilled;
import org.sosly.tetrareskilled.config.MaterialSkillConfig;
import org.sosly.tetrareskilled.integration.TetraModuleInspector;
import se.mickelus.tetra.items.modular.IModularItem;

import java.util.List;
import java.util.Set;

@Mod.EventBusSubscriber(modid = TetraReskilled.MOD_ID, value = Dist.CLIENT)
public class TetraItemTooltipHandler {

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();

        if (stack.isEmpty()) {
            return;
        }
        if (!(stack.getItem() instanceof IModularItem)) {
            return;
        }

        int toolLevel = TetraModuleInspector.getHighestToolLevel(stack);
        Set<String> toolTypes = TetraModuleInspector.detectAllToolTypes(stack);
        Requirement[] requirements = MaterialSkillConfig.getRequirementsForTypes(null, toolLevel, toolTypes);

        if (requirements.length == 0) {
            return;
        }

        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }

        SkillModel skillModel = SkillModel.get(player);
        List<Component> tooltips = event.getToolTip();

        tooltips.add(Component.literal(""));
        tooltips.add(Component.translatable("tooltip.requirements").append(":").withStyle(ChatFormatting.GRAY));

        for (Requirement req : requirements) {
            ChatFormatting color = skillModel.getSkillLevel(req.skill) >= req.level
                    ? ChatFormatting.GREEN : ChatFormatting.RED;
            tooltips.add(Component.translatable(req.skill.displayName)
                    .append(" " + req.level).withStyle(color));
        }
    }
}
