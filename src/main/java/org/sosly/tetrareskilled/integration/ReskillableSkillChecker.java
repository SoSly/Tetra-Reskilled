package org.sosly.tetrareskilled.integration;

import net.bandit.reskillable.common.capabilities.SkillModel;
import net.bandit.reskillable.common.commands.skills.Requirement;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.sosly.tetrareskilled.TetraReskilled;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ReskillableSkillChecker {

    public static boolean hasRequiredSkills(Player player, Requirement[] requirements) {
        if (requirements == null || requirements.length == 0) {
            TetraReskilled.LOGGER.debug("hasRequiredSkills: no requirements");
            return true;
        }

        if (player.isCreative()) {
            TetraReskilled.LOGGER.debug("hasRequiredSkills: player is creative, bypassing");
            return true;
        }

        SkillModel model = SkillModel.get(player);
        if (model == null) {
            TetraReskilled.LOGGER.debug("hasRequiredSkills: SkillModel is null, failing open");
            return true;
        }

        for (Requirement req : requirements) {
            int playerLevel = model.getSkillLevel(req.skill);
            TetraReskilled.LOGGER.debug("hasRequiredSkills: checking {} - player has {}, needs {}",
                    req.skill.name(), playerLevel, req.level);
            if (playerLevel < req.level) {
                return false;
            }
        }

        return true;
    }

    public static List<Requirement> getUnmetRequirements(Player player, Requirement[] requirements) {
        List<Requirement> unmet = new ArrayList<>();

        if (requirements == null || requirements.length == 0) {
            return unmet;
        }

        SkillModel model = SkillModel.get(player);
        if (model == null) {
            return unmet;
        }

        for (Requirement req : requirements) {
            if (model.getSkillLevel(req.skill) < req.level) {
                unmet.add(req);
            }
        }

        return unmet;
    }

    public static void sendFailureMessage(Player player, List<Requirement> unmet) {
        if (unmet.isEmpty()) {
            return;
        }

        List<Component> formattedRequirements = new ArrayList<>();
        for (Requirement req : unmet) {
            Component skillName = Component.translatable("skill." + req.skill.name().toLowerCase());
            formattedRequirements.add(
                    Component.literal("")
                            .append(skillName)
                            .append(" level " + req.level)
            );
        }

        String joinedRequirements = formattedRequirements.stream()
                .map(Component::getString)
                .collect(Collectors.joining(", "));

        Component message = Component.translatable(
                "message.reskillable.requirement.use",
                joinedRequirements
        );

        player.displayClientMessage(message, true);
    }
}
