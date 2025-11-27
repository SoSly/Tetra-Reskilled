package org.sosly.tetrareskilled.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.bandit.reskillable.common.commands.skills.Requirement;
import net.bandit.reskillable.common.commands.skills.Skill;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Tier;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraftforge.fml.loading.FMLPaths;
import org.sosly.tetrareskilled.TetraReskilled;
import se.mickelus.tetra.util.TierHelper;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MaterialSkillConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String CONFIG_DIR = "tetra-reskilled";
    private static final String CONFIG_FILE = "material_locks.json";

    private static Map<String, Requirement[]> materialRequirements = new HashMap<>();
    private static Map<String, Map<String, Requirement[]>> tierDefaultsByToolType = new HashMap<>();

    public static void load() {
        Path configDir = FMLPaths.CONFIGDIR.get().resolve(CONFIG_DIR);
        Path configFile = configDir.resolve(CONFIG_FILE);

        try {
            Files.createDirectories(configDir);
        } catch (IOException e) {
            TetraReskilled.LOGGER.error("Failed to create config directory: {}", e.getMessage());
            return;
        }

        if (!Files.exists(configFile)) {
            createDefaultConfig(configFile);
        }

        loadConfig(configFile);
    }

    private static void createDefaultConfig(Path configFile) {
        ConfigData defaults = new ConfigData();

        defaults.toolTypes.put("pickaxe", createToolDefaults("mining"));
        defaults.toolTypes.put("axe", createToolDefaults("gathering"));
        defaults.toolTypes.put("shovel", createToolDefaults("gathering"));
        defaults.toolTypes.put("hoe", createToolDefaults("farming"));
        defaults.toolTypes.put("sword", createToolDefaults("attack"));
        defaults.toolTypes.put("bow", createToolDefaults("attack"));
        defaults.toolTypes.put("shield", createToolDefaults("defense"));
        defaults.toolTypes.put("armor", createToolDefaults("defense"));

        try (Writer writer = Files.newBufferedWriter(configFile)) {
            GSON.toJson(defaults, writer);
            TetraReskilled.LOGGER.info("Created default config at {}", configFile);
        } catch (IOException e) {
            TetraReskilled.LOGGER.error("Failed to create default config: {}", e.getMessage());
        }
    }

    private static Map<String, List<String>> createToolDefaults(String skill) {
        Map<String, List<String>> tierMap = new HashMap<>();
        tierMap.put("minecraft:netherite", List.of(skill + ":30"));
        tierMap.put("minecraft:diamond", List.of(skill + ":15"));
        tierMap.put("minecraft:iron", List.of(skill + ":5"));
        tierMap.put("minecraft:gold", List.of(skill + ":5"));
        tierMap.put("minecraft:stone", List.of());
        tierMap.put("minecraft:wood", List.of());
        return tierMap;
    }

    private static void loadConfig(Path configFile) {
        try (Reader reader = Files.newBufferedReader(configFile)) {
            Type type = new TypeToken<ConfigData>() {}.getType();
            ConfigData data = GSON.fromJson(reader, type);

            if (data == null) {
                TetraReskilled.LOGGER.warn("Config file was empty or invalid, using defaults");
                return;
            }

            materialRequirements = parseRequirements(data.materials, "materials");

            tierDefaultsByToolType.clear();
            if (data.toolTypes != null) {
                for (Map.Entry<String, Map<String, List<String>>> entry : data.toolTypes.entrySet()) {
                    String toolType = entry.getKey();
                    Map<String, Requirement[]> tierReqs = parseRequirements(entry.getValue(), "toolTypes." + toolType);
                    tierDefaultsByToolType.put(toolType, tierReqs);
                }
            }

            TetraReskilled.LOGGER.info("Loaded {} material requirements and {} tool type configurations",
                    materialRequirements.size(), tierDefaultsByToolType.size());
        } catch (IOException e) {
            TetraReskilled.LOGGER.error("Failed to load config: {}", e.getMessage());
        }
    }

    private static Map<String, Requirement[]> parseRequirements(Map<String, List<String>> raw, String section) {
        Map<String, Requirement[]> result = new HashMap<>();

        if (raw == null) {
            return result;
        }

        for (Map.Entry<String, List<String>> entry : raw.entrySet()) {
            String key = entry.getKey();
            List<String> reqStrings = entry.getValue();

            if (reqStrings == null || reqStrings.isEmpty()) {
                result.put(key, new Requirement[0]);
                continue;
            }

            List<Requirement> parsed = new ArrayList<>();
            for (String reqString : reqStrings) {
                Requirement req = parseRequirement(reqString, section, key);
                if (req != null) {
                    parsed.add(req);
                }
            }

            result.put(key, parsed.toArray(new Requirement[0]));
        }

        return result;
    }

    private static Requirement parseRequirement(String reqString, String section, String key) {
        String[] parts = reqString.split(":");
        if (parts.length != 2) {
            TetraReskilled.LOGGER.warn("Invalid requirement format '{}' for {} in {}", reqString, key, section);
            return null;
        }

        String skillName = parts[0].toUpperCase();
        int level;

        try {
            level = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            TetraReskilled.LOGGER.warn("Invalid level '{}' for {} in {}", parts[1], key, section);
            return null;
        }

        try {
            Skill skill = Skill.valueOf(skillName);
            return new Requirement(skill, level);
        } catch (IllegalArgumentException e) {
            TetraReskilled.LOGGER.warn("Unknown skill '{}' for {} in {}", skillName, key, section);
            return null;
        }
    }

    public static Requirement[] getRequirements(String materialKey, int toolLevel) {
        return getRequirements(materialKey, toolLevel, "pickaxe");
    }

    public static Requirement[] getRequirements(String materialKey, int toolLevel, String toolType) {
        if (materialKey != null && materialRequirements.containsKey(materialKey)) {
            return materialRequirements.get(materialKey);
        }

        String tierKey = getTierKey(toolLevel);
        TetraReskilled.LOGGER.debug("Looking up requirements - toolLevel: {}, toolType: {}, tierKey: {}",
                toolLevel, toolType, tierKey);

        if (tierKey == null) {
            TetraReskilled.LOGGER.debug("tierKey is null, returning empty requirements");
            return new Requirement[0];
        }

        Map<String, Requirement[]> toolTierDefaults = tierDefaultsByToolType.get(toolType);
        TetraReskilled.LOGGER.debug("toolTierDefaults for {}: {}", toolType,
                toolTierDefaults != null ? toolTierDefaults.size() + " entries" : "null");

        if (toolTierDefaults != null && toolTierDefaults.containsKey(tierKey)) {
            Requirement[] reqs = toolTierDefaults.get(tierKey);
            TetraReskilled.LOGGER.debug("Found {} requirements for tierKey {}", reqs.length, tierKey);
            return reqs;
        }

        Map<String, Requirement[]> pickaxeDefaults = tierDefaultsByToolType.get("pickaxe");
        if (pickaxeDefaults != null && pickaxeDefaults.containsKey(tierKey)) {
            return pickaxeDefaults.get(tierKey);
        }

        TetraReskilled.LOGGER.debug("No requirements found, returning empty");
        return new Requirement[0];
    }

    public static Requirement[] getRequirementsForTypes(String materialKey, int toolLevel, Set<String> toolTypes) {
        Set<Requirement> allReqs = new HashSet<>();
        for (String toolType : toolTypes) {
            Requirement[] reqs = getRequirements(materialKey, toolLevel, toolType);
            Collections.addAll(allReqs, reqs);
        }
        return allReqs.toArray(new Requirement[0]);
    }

    private static String getTierKey(int toolLevel) {
        if (toolLevel <= 0) {
            return null;
        }

        Tier tier = TierHelper.getTier(toolLevel - 1);
        if (tier == null) {
            return null;
        }

        ResourceLocation tierName = TierSortingRegistry.getName(tier);
        if (tierName == null) {
            return null;
        }

        return tierName.toString();
    }

    private static class ConfigData {
        Map<String, List<String>> materials = new HashMap<>();
        Map<String, Map<String, List<String>>> toolTypes = new HashMap<>();
    }
}
